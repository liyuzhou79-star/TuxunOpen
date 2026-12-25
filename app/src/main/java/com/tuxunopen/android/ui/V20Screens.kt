@file:OptIn(
    ExperimentalLayoutApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.tuxunopen.android.ui

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import com.tuxunopen.android.data.FeatureChecklistItem

import com.tuxunopen.android.data.buildCatalogCoverageReportsEntry
import com.tuxunopen.android.data.searchFeatureChecklistEntry
import com.tuxunopen.android.data.toMarkdownFeatureChecklistEntry
import com.tuxunopen.android.data.toShareTextFeatureChecklistEntry

import com.tuxunopen.android.data.todayEpochDayEntry
import com.tuxunopen.android.data.formatDateTimeEntry
import com.tuxunopen.android.data.formatDateEntry
import com.tuxunopen.android.data.formatSizeEntry
import com.tuxunopen.android.data.duplicateRowSubtitleText
import com.tuxunopen.android.data.linkedHashMapEntry
import com.tuxunopen.android.data.linkedHashSetEntry
import com.tuxunopen.android.data.intArrayEntry

import com.tuxunopen.android.data.arrayListEntry
import com.tuxunopen.android.data.tripleEntry

import com.tuxunopen.android.data.secondEntry
import com.tuxunopen.android.data.appendEntry
import com.tuxunopen.android.data.appendLineEntry
import com.tuxunopen.android.data.sizeEntry

import com.tuxunopen.android.data.SharedAppVersionName
import com.tuxunopen.android.data.SharedIntentExtraText
import com.tuxunopen.android.data.createChooserEntry
import com.tuxunopen.android.data.addEntry
import com.tuxunopen.android.data.toIntEntry
import com.tuxunopen.android.data.toFloatEntry

import com.tuxunopen.android.data.nowMillisEntry

import androidx.compose.runtime.Immutable
import android.content.Context
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.firstEntry
import com.tuxunopen.android.data.CatalogCoverageReport
import com.tuxunopen.android.data.CoverageMetric
import com.tuxunopen.android.data.CatalogCoverageReports
import com.tuxunopen.android.data.FeatureAction
import com.tuxunopen.android.data.FeatureChecklist
import com.tuxunopen.android.data.FeatureGroup
import com.tuxunopen.android.data.foldOtherSlices
import com.tuxunopen.android.data.takeCachedEntry
import com.tuxunopen.android.data.takeEntry
import com.tuxunopen.android.data.trimEntry
import com.tuxunopen.android.data.lowercaseEntry
import com.tuxunopen.android.data.isBlankEntry
import com.tuxunopen.android.data.isNotBlankEntry
import com.tuxunopen.android.data.isNullOrBlankEntry
import com.tuxunopen.android.data.isEmptyEntry
import com.tuxunopen.android.data.isNotEmptyEntry
import com.tuxunopen.android.data.ifBlankDirect
import com.tuxunopen.android.data.ifBlankOrNullDirect
import com.tuxunopen.android.data.coerceInEntry
import com.tuxunopen.android.data.containsEntry
import com.tuxunopen.android.data.orEmptyEntry
import com.tuxunopen.android.data.getOrPutEntry
import com.tuxunopen.android.data.letEntry
import com.tuxunopen.android.data.applyEntry
import com.tuxunopen.android.data.listOfEntry
import com.tuxunopen.android.data.runEntry
import com.tuxunopen.android.data.coerceAtMostEntry

/**
* v2.0.0 milestone pages: expanded help centre, catalog scale /
* coverage report and the full feature checklist.
*
* Everything shown here is computed from the live catalog in
* [StoreState] (or is plain explanatory text). Every button either
* jumps to a real page, refreshes the real catalog, replays the
* real onboarding, or shares/copies text built from the numbers on
* screen. Nothing here pretends to submit anything to a server.
*/

/** Where a help / feature row can actually take the user. */
internal enum class V20Action {
    TAB_HOME, TAB_CATEGORY, TAB_UPDATES, TAB_MY,
    QUEUE, RECORDS, INSTALLED, FAVORITES, FAV_SHARE, OFFLINE,
    NEWLY, STATS, HEALTH, LICENSES, SETTINGS, ABOUT, STORAGE,
    CHANGELOG, RATINGS, CHANGES, HOME_LAYOUT, BATCH, INBOX,
    APP_HEALTH, TRAFFIC, RECOMMEND, UPDATE_POLICY, CATALOG_VIZ,
    MONTHLY, WIDGET, SUBSCRIPTIONS, PERFORMANCE,
    HELP, COVERAGE, FEATURES, COMPARE, CATEGORY_DEPTH,
    REOPEN_ONBOARDING, REFRESH_CATALOG,
}

/** Resolve a [V20Action] to the real navigation the host gave us. */
private fun runV20Action(
    action: V20Action,
    state: StoreState,
    onPage: (MyPage) -> Unit,
    onOpenTab: (String) -> Unit,
    onCompare: () -> Unit,
    onCategoryDepth: () -> Unit,
) {
    hapticsTickEntry()
    when (action) {
        V20Action.TAB_HOME -> onOpenTab("home")
        V20Action.TAB_CATEGORY -> onOpenTab("category")
        V20Action.TAB_UPDATES -> onOpenTab("updates")
        V20Action.TAB_MY -> onOpenTab("my")
        V20Action.QUEUE -> onPage(SharedMyPageQueue)
        V20Action.RECORDS -> onPage(SharedMyPageRecords)
        V20Action.INSTALLED -> onPage(SharedMyPageInstalled)
        V20Action.FAVORITES -> onPage(SharedMyPageFavorites)
        V20Action.FAV_SHARE -> onPage(SharedMyPageFavShare)
        V20Action.OFFLINE -> onPage(SharedMyPageOffline)
        V20Action.NEWLY -> onPage(SharedMyPageNewly)
        V20Action.STATS -> onPage(SharedMyPageStats)
        V20Action.HEALTH -> onPage(SharedMyPageHealth)
        V20Action.LICENSES -> onPage(SharedMyPageLicenses)
        V20Action.SETTINGS -> onPage(SharedMyPageSettings)
        V20Action.ABOUT -> onPage(SharedMyPageAbout)
        V20Action.STORAGE -> onPage(SharedMyPageStorage)
        V20Action.CHANGELOG -> onPage(SharedMyPageChangelog)
        V20Action.RATINGS -> onPage(SharedMyPageRatings)
        V20Action.CHANGES -> onPage(SharedMyPageChanges)
        V20Action.HOME_LAYOUT -> onPage(SharedMyPageHomeLayout)
        V20Action.BATCH -> onPage(SharedMyPageBatch)
        V20Action.INBOX -> onPage(SharedMyPageInbox)
        V20Action.APP_HEALTH -> onPage(SharedMyPageAppHealth)
        V20Action.TRAFFIC -> onPage(SharedMyPageTraffic)
        V20Action.RECOMMEND -> onPage(SharedMyPageRecommend)
        V20Action.UPDATE_POLICY -> onPage(SharedMyPageUpdatePolicy)
        V20Action.CATALOG_VIZ -> onPage(SharedMyPageCatalogViz)
        V20Action.MONTHLY -> onPage(SharedMyPageMonthly)
        V20Action.WIDGET -> onPage(SharedMyPageWidget)
        V20Action.SUBSCRIPTIONS -> onPage(SharedMyPageSubscriptions)
        V20Action.PERFORMANCE -> onPage(SharedMyPagePerformance)
        V20Action.HELP -> onPage(SharedMyPageHelp)
        V20Action.COVERAGE -> onPage(SharedMyPageCoverage)
        V20Action.FEATURES -> onPage(SharedMyPageFeatures)
        V20Action.COMPARE -> onCompare()
        V20Action.CATEGORY_DEPTH -> onCategoryDepth()
        V20Action.REOPEN_ONBOARDING -> state.reopenOnboardingEntry()
        V20Action.REFRESH_CATALOG -> state.refreshEntry()
    }
}

private inline fun sharePlainText(context: Context, title: String, text: String) {
    try {
        context.safeStartActivityEntry(
            createChooserEntry(
            sendIntentEntry().applyEntry {
                type = "text/plain"
                putExtra(SharedIntentExtraText, text)
            },
            title,
        )
        )
    } catch (_: Exception) {
        // No app can take the share: nothing sensible to do.
    }
}

@Composable
private fun V20Hero(
    icon: ImageVector,
    title: String,
    body: String,
) {
    AppCardEntry(
        modifier = SharedFillMaxWidth,
        shape = appExtraLargeShapeEntry(),
        containerColor = appPrimaryContainerColorEntry(),
    ) {
        AppCenterRowEntry(
            modifier = SharedPadding20,
        ) {
            AppCenterBoxEntry(
                modifier = SharedSize56,
            ) {
                AppIconEntry(
                    icon,
                    tint = appOnPrimaryContainerColorEntry(),
                    modifier = SharedSize40
                )
            }
            SpacerW14Entry()
            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                AppHeadlineBoldTextEntry(
                    title,
                    color = appOnPrimaryContainerColorEntry()
                )
                SpacerH4Entry()
                AppBodyTextEntry(
                    body,
                    color = appOnPrimaryContainerColorEntry()
                )
            }
        }
    }
}

@Composable
private fun V20SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
) {
    AppOutlinedTextFieldEntry(
        value,
        onValueChange,
        label = { AppPlainTextEntry(label) },
        placeholder = { AppPlainTextEntry(placeholder) },
        leadingIcon = {
            AppIconEntry(IconSearch)
        },
        singleLine = true,
        modifier = SharedFillMaxWidth
    )
}

@Composable
private fun V20ChipRow(
    labels: List<String>,
    selected: String?,
    onSelect: (String?) -> Unit,
) {
    AppFlowRowSpaced8 {
        AppFilterChipEntry(
            selected = selected == null,
            onClick = {
                hapticsTickEntry()
                onSelect(null)
            },
            label = { AppPlainTextEntry("全部") }, border = appFilterChipBorderEntry(true, selected == null)
        )
        for (label in labels) {
            AppFilterChipEntry(
                selected = selected == label,
                onClick = {
                    hapticsTickEntry()
                    onSelect(if (selected == label) null else label)
                },
                label = { AppPlainTextEntry(label) }, border = appFilterChipBorderEntry(true, selected == label)
            )
        }
    }
}

/** One coverage / distribution bar; long labels wrap, never clip. */
@Composable
private fun V20Bar(
    label: String,
    count: Int,
    total: Int,
    note: String? = null,
    valueLabel: String? = null,
) {
    val fraction = if (total <= 0) {
        0f
    } else {
        (count.toFloatEntry() / total.toFloatEntry()).coerceInEntry(0f, 1f)
    }
    AppColumnEntry(
        modifier = SharedFillMaxWidth
        .semanticsEntry(mergeDescendants = true) {
            contentDescription = label + "，$count" + " / $total" +
            "，约 " + (fraction * 100).toIntEntry() + "%" +
            if (note.isNullOrBlankEntry()) "" else "。$note"
        }
        .thenEntry(SharedPaddingVertical6),
    ) {
        AppCenterRowEntry() {
            AppLargeTextEntry(
                label,
                modifier = sharedWeightEntry(1f)
            )
            SpacerW10Entry()
            AppBodySemiBoldTextEntry(
                valueLabel ?: "$count / $total · ${(fraction * 100).toIntEntry()}%",
                color = appPrimaryColorEntry()
            )
        }
        SpacerH5Entry()
        AppLinearProgressEntry(
            progress = { fraction },
            modifier = SharedFillMaxWidthHeight6
        )
        if (!note.isNullOrBlankEntry()) {
            SpacerH3Entry()
            AppSmallTextEntry(
                note,
                color = appOnSurfaceVariantColorEntry()
            )
        }
    }
}

@Composable
private fun V20FactRow(label: String, value: String) {
    AppRowTop(modifier = SharedFillMaxWidthPaddingV5) {
        AppBodyTextEntry(
            label,
            color = appOnSurfaceVariantColorEntry(),
            modifier = sharedWeightEntry(1f)
        )
        SpacerW12Entry()
        AppBodySemiBoldTextEntry(
            value,
            modifier = sharedWeightEntry(1.4f)
        )
    }
}

// ------------------------------------------------------------------
// Help centre (expanded for v2.0.0)
// ------------------------------------------------------------------

@Immutable
private data class FaqItem(
    val group: String,
    val question: String,
    val answer: String,
    // Perf (v10.80.0): most FAQs jump to the same
    // place; that pair is the default now and the
    // repeated lines are gone. FAQs with no jump
    // pass null explicitly, the rest keep theirs.
    val actionLabel: String? = "打开我的",
    val action: V20Action? = SharedV20ActionTabMy,
) {
    // Perf (v10.8.0): help search re-scanned the
    // question, the (long) answer and the group
    // with ignore-case contains for every FAQ on
    // every keystroke. One lowercased haystack per
    // FAQ, built on first search and reused; the
    // query is lowercased once per keystroke.
    // Same hits, same order. The separator is a
    // NUL no typed query can contain, so a query
    // can never match across field boundaries.
    val searchHaystack by lazy {
        (group + '\u0000' + question + '\u0000' + answer)
            .lowercaseEntry()
    }
}

private val HELP_FAQS: List<FaqItem> = listOfEntry(
    faqItemEntry(
    "开始使用",
    "TuxunOpen 是什么？和普通应用商店有什么不同？",
    "这里收的全是开源 App，精选自 GitHub 和 F-Droid。" +
    "商店自己不托管安装包，点安装后直接从作者官方渠道下载，" +
    "装之前会核对包名和校验值（来源给了校验值时）。" +
    "每个 App 都写清许可证和来源，你能自己核。",
    "看全功能清单", SharedV20ActionFeatures,
),
    faqItemEntry(
    "开始使用",
    "第一次用，从哪里逛起？",
    "首页有精选推荐和按分类分组的列表；分类页可以按" +
    "工具系统、浏览器隐私等类别筛；顶部搜索能按名称、" +
    "作者、包名找，还支持拼音首字母。点任意卡片进详情，" +
    "看介绍、截图、权限和更新说明再决定装不装。",
    "去首页逛逛", SharedV20ActionTabHome,
),
    faqItemEntry(
    "开始使用",
    "新手引导关掉了，还能再看吗？",
    "能。帮助中心顶部和「关于」页都有「再看一次新手引导」，" +
    "四页介绍随时可跳过，看完不会影响你已经收藏、" +
    "下载好的任何东西。",
    "再看一次新手引导", SharedV20ActionReopenOnboarding,
),
    faqItemEntry(
    "开始使用",
    "目录里的 App 是怎么收进来的？",
    "分两路：一路是人工精选，逐个核过官方仓库、包名、" +
    "许可证和选包规则；一路是自动发现，爬虫每小时去 " +
    "GitHub 和 F-Droid 找新开源 App，过完许可证等关卡" +
    "才收录，归进真实分类并带「自动发现」徽标。" +
    "目录覆盖报告页能看到" +
    "现在一共收了多少、资料齐不齐。",
    "看目录覆盖报告", SharedV20ActionCoverage,
),
    faqItemEntry(
    "下载与安装",
    "点安装之后发生了什么？",
    "先从作者官方渠道下载安装包，然后核对包名与校验值，" +
    "核对通过才调起系统安装器，最后一步永远由你确认。" +
    "下载进度、排队和待安装的都在下载队列里统一管，" +
    "可以暂停、继续、取消，断了能断点续传。",
    "打开下载队列", SharedV20ActionQueue,
),
    faqItemEntry(
    "下载与安装",
    "系统提示不允许安装未知应用，怎么办？",
    "这是安卓的正常保护：第一次从商店装 App 时，" +
    "系统会让你给 TuxunOpen 开「允许安装未知应用」。" +
    "按系统弹窗去设置里打开这个开关，回来重新点安装即可。" +
    "不想开的话，商店里其它功能照常能用，只是装不了新 App。",
null, null, ),
    faqItemEntry(
    "下载与安装",
    "「官方外链」是什么意思？为什么不能在店里直接下？",
    "有些 App 的许可证不允许第三方直接分发安装包，" +
    "或者作者只在自己的页面发布。这类会标成「官方外链」：" +
    "商店只负责介绍和核对信息，点按钮去作者官方页面获取。" +
    "本站不存包、不做镜像，这是守许可证的规矩。",
    "看许可证说明", SharedV20ActionLicenses,
),
    faqItemEntry(
    "下载与安装",
    "点官方链接没反应，或者提示打不开，怎么办？",
    "商店会先把链接补全再打开；手机里没有浏览器、" +
    "或链接本身失效时，会弹一句大白话提示，不会退出商店。" +
    "这时可以点详情页的「复制官方链接」，粘贴到浏览器里打开；" +
    "还不行多半是作者页面暂时抽风，过会儿再试。",
null, null, ),
    faqItemEntry(
    "下载与安装",
    "下载前提示空间不够，是什么意思？",
    "商店下载前会先看手机剩余空间：不够装这个包加一点余量时，" +
    "会提前拦下并写清还要多少、还剩多少，不会下到一半才失败。" +
    "清一点空间再点下载，之前下好的部分会保留续传，不用从头来。",
null, null, ),
    faqItemEntry(
    "找应用",
    "怎么只看官方外链，或者只看能在店里直接下的？",
    "这个筛选已经删了（v6.19.0 精简）。" +
    "卡片和详情页有「官方外链」徽标区分；" +
    "分类页点「官方外链」只看外链的，" +
    "点「全部」看全部 App。",
    "看下载记录", SharedV20ActionRecords,
),
    faqItemEntry(
    "下载与安装",
    "下好的安装包去哪了？没网还能装吗？",
    "下好的包留在商店缓存里，「离线安装包」页能看到列表、" +
    "大小，没网也能直接装；删掉只是清缓存，不影响已装的 App。" +
    "存储占用管理里能分项看缓存、离线包、记录各占多少。",
    "看离线安装包", SharedV20ActionOffline,
),
    faqItemEntry(
    "更新",
    "怎么知道我装的 App 有新版？",
    "更新页会把本机已装版本和目录版本逐个对比，" +
    "有新版的列出来，可以逐个更新或全部更新。" +
    "打开更新提醒后，目录刷新发现新版还会发通知；" +
    "不想更的可以忽略，忽略了随时能恢复。",
    "去更新页", SharedV20ActionTabUpdates,
),
    faqItemEntry(
    "更新",
    "更新时提示签名不一致，是不是出问题了？",
    "说明手机里已装的那个版本，和目录里这个包不是同一作者" +
    "签名的（比如你之前从别处装的）。商店不会强行覆盖，" +
    "会单独标注出来。想换成目录版，需要先卸载旧的再装，" +
    "注意卸载会清掉那个 App 的数据，先自己备份重要的。",
null, null, ),
    faqItemEntry(
    "更新",
    "能不能让它自己在合适的时机更新？",
    "更新策略页可以组合：自动更新时段、仅充电时、" +
    "仅 Wi-Fi 时等条件，满足了才动手。单应用还能单独订阅" +
    "更新提醒，分类和作者也能订阅，有新收录就告诉你。",
    "打开更新策略", SharedV20ActionUpdatePolicy,
),
    faqItemEntry(
    "收藏与清单",
    "收藏、评分、笔记存在哪里？会上传吗？",
    "全存在这台手机本地，不上传、不联网算推荐。" +
    "「为你推荐」也是按你的收藏、评分、已装分类在本机算的。" +
    "收藏可以分组、打标签、导出成文本分享给朋友，" +
    "对方粘贴导入前能先预览勾选。",
    "打开我的收藏", SharedV20ActionFavorites,
),
    faqItemEntry(
    "收藏与清单",
    "换手机了，收藏怎么带过去？",
    "在收藏夹分享页把收藏导出成文本或短码，发到新手机上" +
    "粘贴导入即可；设置里还有整份备份导出/导入，" +
    "把设置、收藏、订阅等一起带走。导入前都会先预览，" +
    "不会闷头覆盖你现有的东西。",
    "打开收藏夹分享", SharedV20ActionFavShare,
),
    faqItemEntry(
    "收藏与清单",
    "两个 App 拿不定主意，怎么比？",
    "在列表或详情里把两个 App 加入对比，应用对比页会" +
    "并排比体积、星标、权限、许可证、更新时间等，" +
    "还能把对比结果导出成文本、Markdown 或 JSON。" +
    "对比只比目录资料，不替你下结论。",
    "打开应用对比", SharedV20ActionCompare,
),
    faqItemEntry(
    "隐私与安全",
    "商店会收集我的数据吗？",
    "收藏、评分、下载记录、流量统计这些都在本机。" +
    "目录刷新只是拉一份公开的目录文件；下载安装包是" +
    "直连作者官方渠道。通知中心、订阅提醒也都是本地判断，" +
    "没有账号体系，也不用注册登录。",
    "看通知中心", SharedV20ActionInbox,
),
    faqItemEntry(
    "隐私与安全",
    "装之前怎么判断一个 App 靠不靠谱？",
    "看详情页几件事：许可证是不是正经开源许可证、" +
    "来源是 GitHub 还是 F-Droid、最近更新时间、" +
    "权限要了哪些（有大白话分组解读）、截图和介绍。" +
    "久未更新的会标注，链接失效的会降权。",
    "看目录健康度", SharedV20ActionHealth,
),
    faqItemEntry(
    "隐私与安全",
    "权限说明里「目录里没记录」是什么意思？",
    "意思是爬虫还没采集到这个 App 的权限清单，" +
    "不等于它什么权限都不要。已经装了的 App，" +
    "详情页会直接读手机里真实的权限列表；没装的，" +
    "等装好后再看就是准的。",
null, null, ),
    faqItemEntry(
    "目录与来源",
    "目录多久更新一次？离线时能用吗？",
    "打开商店会自动拉最新目录并缓存，包里还自带一份" +
    "兜底目录，断网也不会白屏，顶部会如实写明目录" +
    "更新时间和是不是离线。拉取失败会保留旧目录并给重试入口，" +
    "不会把列表清空。",
    "刷新目录", SharedV20ActionRefreshCatalog,
),
    faqItemEntry(
    "目录与来源",
    "目录镜像源是什么？换了会影响下载吗？",
    "目录文件本身可以从官方源或公共镜像拉，镜像只是" +
    "同一份目录文件的副本，失败会自动回退官方源。" +
    "安装包永远按目录里登记的作者官方地址下载，" +
    "换镜像不改变下载来源。",
    "去设置里看", SharedV20ActionSettings,
),
    faqItemEntry(
    "目录与来源",
    "想推荐一个开源 App 上架，怎么办？",
    "首版还没有店内投稿提交（不假装能提交到服务器）。" +
    "收录标准是：GitHub 或 F-Droid 上有官方发布、" +
    "正经开源许可证、包名和签名能核对。你可以先收藏" +
    "同类 App，自动发现每小时也在扩充目录，新收录会记在" +
    "新收录日志里。",
    "看新收录日志", SharedV20ActionNewly,
),
    faqItemEntry(
    "出问题怎么办",
    "页面空白、列表不刷新，先查什么？",
    "先看顶部目录新鲜度提示：是不是离线模式开着、" +
    "目录拉取失败了。关掉离线模式后点刷新目录；" +
    "还不行就去关于页导出日志，日志里记了刷新和下载" +
    "的实际情况，能定位是哪一步卡住。",
    "去关于页导出日志", SharedV20ActionAbout,
),
    faqItemEntry(
    "出问题怎么办",
    "商店占的空间越来越大，怎么清？",
    "存储占用管理把缓存、离线包、记录分项列出来，" +
    "可以一键清理，也可以设离线包保留天数和" +
    "下载完成后自动清理。清理只删商店自己的缓存，" +
    "不动你已装的 App 和它们的数据。",
    "打开存储占用管理", SharedV20ActionStorage,
),
    faqItemEntry(
    "出问题怎么办",
    "字太小看不清，或者想要纯黑深色？",
    "设置里有五档字号（标准到巨无霸），改完立刻生效；" +
    "深色模式可选跟随系统、浅色、深色，还有 AMOLED" +
    "纯黑档。动态颜色、震动反馈也都在设置里。",
    "打开设置", SharedV20ActionSettings,
),
    faqItemEntry(
    "找应用",
    "分类页里怎么只看能在店里直接下的？",
    "这个筛选已经删了（v6.19.0 精简）。" +
    "分类页只剩分类本身：没标「官方外链」" +
    "徽标的就是能在店里直接下的。",
    "打开分类", SharedV20ActionTabCategory,
),
    faqItemEntry(
    "找应用",
    "详情页为什么有的 App 没有截图？",
    "商店只用作者官方渠道放出的截图。作者没放，" +
    "详情页会明说，并给官方页面按钮让你去看；" +
    "不会拿别处的图充数。有截图的可以点开全屏，" +
    "左右滑、点圆点或箭头换图。",
    null, null,
),
    faqItemEntry(
    "更新与下载",
    "更新页的「全部更新」为什么不包含外链的？",
    "官方外链的 App 许可证不允许商店代下，只能去" +
    "官方页自己下。所以全部更新和总大小只算店内" +
    "可直接更新的，外链的单独标出来，点进详情" +
    "按三步引导走。",
    "打开更新", SharedV20ActionTabUpdates,
),
    faqItemEntry(
    "找应用",
    "怎么只看我还没装过的 App？",
    "这个筛选已经删了（v6.19.0 精简）。" +
    "已装的 App 卡片上有已装标记；" +
    "首页「状态健康精选」挑的是还没装过的。",
    "打开分类", SharedV20ActionTabCategory,
),
    faqItemEntry(
    "更新与下载",
    "更新太多，只想先更收藏的怎么办？",
    "这个筛选已经删了（v6.19.0 精简）。" +
    "更新页只留「只看可更新/全部」；" +
    "收藏的逐个点更新，或用全部更新一次更完店内的。",
    "打开更新", SharedV20ActionTabUpdates,
),
    faqItemEntry(
    "隐私与安全",
    "详情页的信息行看什么？",
    "版本、大小、最近更新、许可证全名、官方来源和" +
    "星标都在信息里，技术细节点开看。目录没记录的" +
    "会明说未知，不会假装没有。",
    null, null,
),
    faqItemEntry(
    "找应用",
    "首页「维护活跃精选」是怎么排的？",
    "按活跃分排：最近发布过新版、星标多、质量分高" +
    "的靠前，疑似停更的会扣分。只用目录里的真实" +
    "资料算，不联网、不猜。区块可以在首页区块" +
    "自定义里关掉或换位置。",
    "打开首页", SharedV20ActionTabHome,
),
    faqItemEntry(
    "找应用",
    "分类里怎么只看我收藏过的？",
    "这个筛选已经删了（v6.19.0 精简）。" +
    "收藏过的都在「我的 → 收藏」里，" +
    "能按分组和标签看。",
    "打开分类", SharedV20ActionTabCategory,
),
    faqItemEntry(
    "找应用",
    "搜的时候只想看有截图的怎么办？",
    "这个筛选已经删了（v6.19.0 精简）。" +
    "首页「截图齐全精选」区挑的是官方截图" +
    "至少三张的，排首页区块里能打开。",
    null, null,
),
    faqItemEntry(
    "找应用",
    "首页「本周新版」是什么？",
    "最近七天刚发布新版的 App，按发布时间排。" +
    "这周没有新版时这一区不会出现。" +
    "区块可以在首页区块自定义里关掉或换位置。",
    "打开首页", SharedV20ActionTabHome,
),
    faqItemEntry(
    "更新与下载",
    "更新太多，只想先更这周发布的怎么办？",
    "这个筛选已经删了（v6.19.0 精简）。" +
    "更新页直接列全部可更新的，" +
    "逐个点就能先更想更的。",
    "打开更新", SharedV20ActionTabUpdates,
),
    faqItemEntry(
    "找应用",
    "详情页的大小准吗？",
    "是目录记录的官方安装包大小。外链 App 没有体积" +
    "记录时会明说去官方页面看，不会猜一个数。",
    null, null,
),
    faqItemEntry(
    "隐私与安全",
    "首页「权限克制精选」是怎么挑的？",
    "目录记录了权限、总数不超过 12 项、且没有位置、" +
    "相机、麦克风、短信、通讯录这类高风险权限的 App" +
    "才进。目录没记录权限的不会冒充克制。区块可以在" +
    "首页区块自定义里关掉或换位置。",
    "打开首页", SharedV20ActionTabHome,
),
    faqItemEntry(
    "找应用",
    "怎么只看权限克制的 App？",
    "这个筛选已经删了（v6.19.0 精简）。" +
    "首页「权限克制精选」区挑的就是记录不超过 12 项" +
    "且无高风险权限的，目录没记录权限的不算。",
    "打开分类", SharedV20ActionTabCategory,
),
    faqItemEntry(
    "更新与下载",
    "更新太多，只想先更权限克制的怎么办？",
    "这个筛选已经删了（v6.19.0 精简）。" +
    "更新页直接列全部可更新的，逐个点就能先更想更的；" +
    "官方外链的仍然要去官方页下。",
    "打开更新", SharedV20ActionTabUpdates,
),
    faqItemEntry(
    "隐私与安全",
    "点卡片闪退了怎么办？",
    "先更新到最新版再试。商店会把闪退原因自动记下来：" +
    "重新打开时有提示，也能到「我的 → 关于 → 上次崩溃" +
    "记录」看和复制，或者导出日志发出来，就能定位是" +
    "哪一步崩的，不用自己猜。",
    null, null,
),
    faqItemEntry(
    "找应用",
    "目录里的新 App 是怎么收集的？",
    "每小时自动多路并行扫 GitHub 和 F-Droid 官方渠道，" +
    "只收许可证允许的：允许店内下载的直连官方源，装前" +
    "核对包名与校验值；不允许的只展示介绍，按钮跳官方" +
    "页面。商店不存包、不提供镜像。",
    "打开首页", SharedV20ActionTabHome,
),
    faqItemEntry(
    "找应用",
    "首页「许可证宽松精选」是怎么挑的？",
    "MIT、Apache、BSD、ISC、Zlib、Unlicense、CC0 " +
    "这类宽松许可证的 App 才进：能用、能改、能分享，" +
    "保留版权声明就行。没标注许可证的不会冒充宽松。" +
    "区块可以在首页区块自定义里关掉或换位置。",
    "打开首页", SharedV20ActionTabHome,
),
    faqItemEntry(
    "找应用",
    "怎么只看许可证宽松的 App？",
    "这个筛选已经删了（v6.19.0 精简）。" +
    "首页「许可证宽松精选」区挑的是 MIT、Apache " +
    "这类宽松许可证的。GPL 这类改了也要开源的不算" +
    "宽松，但不是不好，自己装来用没问题。",
    "打开分类", SharedV20ActionTabCategory,
),
    faqItemEntry(
    "更新与下载",
    "更新太多，只想先更许可证宽松的怎么办？",
    "这个筛选已经删了（v6.19.0 精简）。" +
    "更新页直接列全部可更新的，逐个点就能先更想更的；" +
    "官方外链的仍然要去官方页下。",
    "打开更新", SharedV20ActionTabUpdates,
),
    faqItemEntry(
    "找应用",
    "首页「轻量小应用」是怎么挑的？",
    "店内下载、安装包不到 10 MB 的 App 才进，省流量" +
    "省空间。官方外链和没记录大小的不会冒充小体积。" +
    "区块可以在首页区块自定义里关掉或换位置。",
    "打开首页", SharedV20ActionTabHome,
),
    faqItemEntry(
    "找应用",
    "怎么只看小体积的 App？",
    "这个筛选已经删了（v6.19.0 精简）。" +
    "首页「轻量小应用」区挑的是安装包" +
    "不到 10 MB 的店内 App。",
    "打开分类", SharedV20ActionTabCategory,
),
    faqItemEntry(
    "更新与下载",
    "流量不多，只想先更小体积的怎么办？",
    "这个筛选已经删了（v6.19.0 精简）。" +
    "更新页每个 App 都写了大小，" +
    "挑小的逐个点更新就行。",
    "打开更新", SharedV20ActionTabUpdates,
),
    faqItemEntry(
    "找应用",
    "首页「大家都在用」是怎么挑的？",
    "记录到的星标过万的 App 才进，按星标从多到少排。" +
    "星标多说明用的人多，不代表一定适合你；没记录星标" +
    "的（多半只在 F-Droid 上架）不会冒充人气高。区块" +
    "可以在首页区块自定义里关掉或换位置。",
    "打开首页", SharedV20ActionTabHome,
),
    faqItemEntry(
    "找应用",
    "怎么只看人气高的 App？",
    "这个筛选已经删了（v6.19.0 精简）。" +
    "首页「大家都在用」区挑的是" +
    "星标过万的 App。",
    "打开分类", SharedV20ActionTabCategory,
),
    faqItemEntry(
    "更新与下载",
    "更新太多，只想先更人气高的怎么办？",
    "这个筛选已经删了（v6.19.0 精简）。" +
    "更新页直接列全部可更新的，" +
    "逐个点就能先更想更的。",
    "打开更新", SharedV20ActionTabUpdates,
),
    faqItemEntry(
    "找应用",
    "首页「截图齐全精选」是怎么挑的？",
    "官方截图至少三张的 App 才进，装之前能先看清长" +
    "什么样。一两张或一张没有的不会冒充截图齐全。区" +
    "块可以在首页区块自定义里关掉或换位置。",
    "打开首页", SharedV20ActionTabHome,
),
    faqItemEntry(
    "找应用",
    "怎么只看截图齐全的 App？",
    "这个筛选已经删了（v6.19.0 精简）。" +
    "首页「截图齐全精选」区挑的是" +
    "官方截图至少三张的 App。",
    "打开分类", SharedV20ActionTabCategory,
),
    faqItemEntry(
    "更新与下载",
    "更新太多，只想先更截图齐全的怎么办？",
    "这个筛选已经删了（v6.19.0 精简）。" +
    "更新页直接列全部可更新的，" +
    "逐个点就能先更想更的。",
    "打开更新", SharedV20ActionTabUpdates,
),
    faqItemEntry(
    "找应用",
    "首页「资料齐全精选」是怎么挑的？",
    "官方图标、截图、明确的许可证和介绍四项全有的" +
    "App 才进，装之前能看清再决定。缺任何一项都不" +
    "会冒充资料齐全。区块可以在首页区块自定义里关" +
    "掉或换位置。",
    "打开首页", SharedV20ActionTabHome,
),
    faqItemEntry(
    "找应用",
    "怎么只看资料齐全的 App？",
    "这个筛选已经删了（v6.19.0 精简）。" +
    "首页「资料齐全精选」区挑的是图标、" +
    "截图、许可证、介绍四项全齐的 App。",
    "打开分类", SharedV20ActionTabCategory,
),
    faqItemEntry(
    "更新与下载",
    "更新太多，只想先更资料齐全的怎么办？",
    "这个筛选已经删了（v6.19.0 精简）。" +
    "更新页直接列全部可更新的，" +
    "逐个点就能先更想更的。",
    "打开更新", SharedV20ActionTabUpdates,
),
    faqItemEntry(
    "找应用",
    "首页「介绍清楚精选」是怎么挑的？",
    "介绍至少六十字的 App 才进，装之前能先了解清楚" +
    "再决定。介绍短的不会冒充介绍清楚，短也不代表" +
    "不好。区块可以在首页区块自定义里关掉或换位置。",
    "打开首页", SharedV20ActionTabHome,
),
    faqItemEntry(
    "找应用",
    "怎么只看介绍清楚的 App？",
    "这个筛选已经删了（v6.19.0 精简）。" +
    "首页「介绍清楚精选」区挑的是" +
    "介绍至少六十字的 App。",
    "打开分类", SharedV20ActionTabCategory,
),
    faqItemEntry(
    "更新与下载",
    "更新太多，只想先更介绍清楚的怎么办？",
    "这个筛选已经删了（v6.19.0 精简）。" +
    "更新页直接列全部可更新的，" +
    "逐个点就能先更想更的。",
    "打开更新", SharedV20ActionTabUpdates,
),
    faqItemEntry(
    "找应用",
    "首页怎么只剩四组了？",
    "v3.4.0 精简后默认只剩精选大卡、最近更新、大" +
    "家都在用、分类宫格。其他区块没删，点首页右上" +
    "角的排首页区块就能打开或换顺序。",
    "打开首页", SharedV20ActionTabHome,
),
    faqItemEntry(
    "找应用",
    "以前的筛选去哪了？",
    "真删了。v6.19.0 起分类、搜索、更新页" +
    "只留真正必要的：分类 chip、搜索关键词、" +
    "「只看可更新/全部」。列表占满屏，" +
    "下滑筛选条自动隐藏。",
    "打开分类", SharedV20ActionTabCategory,
),
    faqItemEntry(
    "找应用",
    "详情页怎么变短了？",
    "旁白卡全删了：现在是介绍全文、安装按钮、截图、" +
    "信息、权限、更新说明、同一作者和相关推荐。" +
    "对比和更新提醒收成了小按钮，功能都在。",
    "打开首页", SharedV20ActionTabHome,
),
    faqItemEntry(
    "找应用",
    "关于页的紫色怎么没了？",
    "v3.4.0 去掉了紫色渐变，改成干净的表面色和正" +
    "常文字色，看着不累。功能一项没少。",
    "打开首页", SharedV20ActionTabHome,
),
    faqItemEntry(
    "找应用",
    "「我的」页的入口怎么变少了？",
    "v3.5.0 默认只露下载队列、记录、已装、通知、" +
    "批量管理、收藏、设置、关于八个常用的；对比、" +
    "统计、报告、分享等都在「更多工具」里，点一下" +
    "展开，功能一项没删。",
),
    faqItemEntry(
    "找应用",
    "设置里的存储和清理去哪了？",
    "v3.7.0 把存储、数据管理和设置备份收进了设置页" +
    "底部的「更多设置」，点一下展开。清理缓存、恢复" +
    "默认这些低频操作都在里面，功能一项没删。",
),
    faqItemEntry(
    "找应用",
    "详情页的信息怎么变少了？",
    "v3.8.0 把重复的删了：版本、大小、更新日期和分类" +
    "在详情顶部的信息片里，信息卡只留许可证、星标和" +
    "官方来源，不再两处各写一遍。信息一项没少。",
),
    faqItemEntry(
    "找应用",
    "列表里的质量分数怎么没了？",
    "v3.9.0 把 App 卡片上的质量徽标删了：卡片只留" +
    "名称、两行介绍和版本大小，变矮了、一屏能多看" +
    "几个。质量分在分类深度和统计页还能看。",
),
    faqItemEntry(
    "看详情",
    "详情页的介绍怎么变短了？",
    "v4.0.0 把重复删了：以前顶部短介绍和下面「介绍」" +
    "区开头是同一句话，要读两遍。现在顶部留短介绍，" +
    "「介绍」区只写没说过的部分；没有多余内容时整区" +
    "不出现。信息一点没少，只是少读一遍。",
),
    faqItemEntry(
    "看详情",
    "详情页的截图和权限区怎么不见了？",
    "v4.1.0 把空区收了：官方没放截图、目录没记录权限" +
    "时，整区不出现，不再留一行占位字。有截图、有权限" +
    "记录或已经装了的，照常显示。官方外链 App 的技术" +
    "细节也不再写空白的下载文件行。",
),
    faqItemEntry(
    "看详情",
    "详情页的徽章和版本历史怎么变少了？",
    "v4.2.0 继续去重：英雄区的质量分、来源名和" +
    "「官方外链」徽章删了（信息卡、安装按钮和许可证" +
    "说明里都有）；版本历史不再重复当前版本那一条" +
    "（顶部信息片和更新说明已经写了），只列更早的" +
    "版本。长更新说明默认折叠，点「展开全文」看完。",
),
    faqItemEntry(
    "看详情",
    "详情页的信息卡和权限区怎么变短了？",
    "v4.3.0 继续精简：许可证、星标、官方来源的问号" +
    "收成标签旁的小图标（点开的说明不变）；权限区删掉" +
    "和每组重复的总计数；版本历史的官方发布页收成小" +
    "按钮。列表里官方外链 App 不再重复写「官方外链」" +
    "（按钮已经写了去哪下）。",
),
    faqItemEntry(
    "看详情",
    "关于页的版本历程怎么只剩五条了？",
    "v4.4.0 继续精简：关于页历程以前四十多条全展开，" +
    "下面的侦错区被埋得很深。现在默认只露最近五条，" +
    "点「展开全部历程」能看全，内容一条没删。为你推" +
    "荐的卡片也限了高低，详情页同类推荐收成四行，" +
    "页面主体更突出。",
),
    faqItemEntry(
    "看详情",
    "帮助中心和全功能清单怎么变短了？",
    "v4.5.0 继续精简：帮助中心和全功能清单以前默认" +
    "全展开，找一条要滑很久。现在没搜没选组时每组" +
    "只露前几条，底部能展开全部；一搜或选组，匹配" +
    "的立刻全显。内容一条没删，分享和复制清单仍是" +
    "全量。",
),
    faqItemEntry(
    "看详情",
    "许可证说明和详情权限怎么变短了？",
    "v4.6.0 继续精简：许可证说明页默认只显目录里真" +
    "有的许可证，其余常见的点「展开其他」能看全；" +
    "详情页每组权限超过六项默认只露前六项加总数，" +
    "点「展开全部」看完。内容一条没删。",
),
    faqItemEntry(
    "看详情",
    "统计排行和下载记录怎么变短了？",
    "v4.7.0 继续精简：商店统计的许可证排行和作者排" +
    "行以前默认展开十来行，现在只露前五，点「展开全" +
    "部」能看全每一项（以前靠后的只有汇总数）；下载" +
    "记录默认只露最近十五条，点底部能展开全部。内容" +
    "一条没删。",
),
    faqItemEntry(
    "看详情",
    "对比选单和订阅名单怎么变短了？",
    "v4.8.0 继续精简：对比时选 App 没搜默认只露前二" +
    "十个、搜了全显匹配项；订阅展开默认列十二个，点" +
    "「展开全部」能看全（以前其余只有个数）；资料缺" +
    "口名单展开后也能收起。内容一条没删。",
),
    faqItemEntry(
    "看详情",
    "版本历史和分布名单怎么变短了？",
    "v4.9.0 继续精简：详情页版本历史默认只露最近三" +
    "条旧版本，点「展开全部」看完；分布图点开一个分" +
    "组默认列十二个，同样能展开看全。首页可选区块的" +
    "计算也做了缓存，滚动更顺。内容一条没删。",
),
    faqItemEntry(
    "看更新",
    "更新页和评分列表怎么变短了？",
    "v5.0.0 继续精简：更新页「已忽略」和「已是最新" +
    "版」两组默认各只露前十个；「我的评分」默认只露" +
    "前十五条、笔记预览限三行（全文在详情页看）。都" +
    "能点「展开全部」看全，内容一条没删。",
),
    faqItemEntry(
    "看更新",
    "离线包和新收录日志怎么变短了？",
    "v5.1.0 继续精简：「离线安装包」和「新收录日志」" +
    "以前全展开，越下越多、越收越长。现在默认只露前" +
    "十五个/最近十五条，点「展开全部」看全；全部清理" +
    "仍清全部包，不只清露出的。已装清单的计算也做了" +
    "缓存，滚动更顺。内容一条没删。",
),
    faqItemEntry(
    "看更新",
    "收藏和订阅作者怎么变短了？",
    "v5.2.0 继续精简：「我的收藏」默认只露前二十个、" +
    "「订阅管理」里的作者默认只露收录最多的前十二位，" +
    "点「展开全部」看全；搜作者时匹配的全显。导出、" +
    "全部下载等批量操作仍作用于全部收藏。内容一条没删。",
),
    faqItemEntry(
    "看更新",
    "分类和搜索结果怎么变短了？",
    "v5.3.0 继续精简：分类页默认只露前二十个、搜索" +
    "结果默认只露前三十个、流量榜默认前十五个、收藏" +
    "分享清单默认前二十个，点「展开全部」看全；切分类、" +
    "改关键词或筛选会自动回到收起。分享、导入等操作" +
    "仍作用于全部。内容一条没删。",
),
    faqItemEntry(
    "看更新",
    "下载队列和订阅列表怎么变短了？",
    "v5.4.0 继续精简：下载队列、更新日志聚合、更新" +
    "策略里等着更新的 App、我的订阅默认只露前十五个，" +
    "最近命中的新应用默认前十个，点「展开全部」看全。" +
    "全部暂停、清除已结束、清空订阅等操作仍作用于" +
    "全部。内容一条没删。",
),
    faqItemEntry(
    "看更新",
    "批量更新、通知和导入预览怎么变短了？",
    "v5.5.0 继续精简：批量更新的已装列表、通知中心" +
    "默认只露前十五个，收藏导入预览里将新增的默认前" +
    "十五个、不会重复导入的默认前十个，点「展开全部」" +
    "看全。全选、全部已读、清空仍作用于全部。内容" +
    "一条没删。",
),
    faqItemEntry(
    "看更新",
    "首页分类、目录变更和推荐怎么变短了？",
    "v5.6.0 继续精简：首页分类列表每个分类默认只露" +
    "前五个，目录变更中心这次新增/更新默认前十五个、" +
    "下架前十个、变更历史前十五次，为你推荐默认前" +
    "十五个，点「展开全部」看全。清空历史仍清全部。" +
    "内容一条没删。",
),
    faqItemEntry(
    "看更新",
    "体检、月报和已装清单怎么变短了？",
    "v5.7.0 继续精简：应用健康体检默认只露前十五个，" +
    "存储与流量月报的下载明细默认前十五条，已装清单" +
    "默认前十五个，点「展开全部」看全。月报导出仍按" +
    "整月算，全选和批量卸载仍作用于全部。内容一条没删。",
),
    faqItemEntry(
    "看更新",
    "更新列表和对比搜索怎么变短了？",
    "v5.8.0 继续精简：更新页的可更新列表默认只露前" +
    "十五个，对比选 App 时搜索结果默认前二十个，点" +
    "「展开全部」看全，换筛选或搜索词自动收回。全部" +
    "更新仍作用于全部，内容一条没删。",
),
    faqItemEntry(
    "看详情",
    "详情页截图和收藏标签怎么变了？",
    "v5.9.0 继续精简：详情页截图改成滑到哪加载到" +
    "哪，进页面更快；收藏页标签默认只露前十二个，" +
    "点「展开全部」看全，选中的标签不会被藏起来。" +
    "内容一条没删。",
),
    faqItemEntry(
    "顺滑",
    "下载和统计页面怎么更顺了？",
    "v6.0.0 继续精简：下载队列、商店统计和目录健" +
    "康度以前每次刷新都要把全部数据重数好几遍，" +
    "现在一次算好、记住结果，下载进度跳动和滚动" +
    "时不再反复重算。样子和内容一条没删。",
),
    faqItemEntry(
    "顺滑",
    "分类和搜索的筛选数字怎么更顺了？",
    "v6.1.0 继续精简：分类页、搜索页筛选条上的" +
    "每个数字，和商店统计的头部与分布，以前都要" +
    "把目录扫十几遍才数得完。现在一趟算齐、记住" +
    "结果，切换和滚动更轻。样子和内容一条没删。",
),
    faqItemEntry(
    "顺滑",
    "更新和通知页面怎么更顺了？",
    "v6.2.0 继续精简：更新页筛选条上的十一个数" +
    "字、通知中心每类的总数和未读、目录健康度的" +
    "覆盖与缺口，以前都要反复重数。现在一趟算齐、" +
    "记住结果，刷新和滚动更轻。样子内容一条没删。",
),
    faqItemEntry(
    "顺滑",
    "下载记录和流量统计怎么更顺了？",
    "v6.3.0 继续精简：下载记录分析、收录构成和" +
    "下载流量统计以前都要把记录和目录反复扫很多" +
    "遍才数得完。现在一趟算齐、记住结果，进统计" +
    "页和滚动更轻。样子和内容一条没删。",
),
    faqItemEntry(
    "顺滑",
    "更新页和分类深度怎么更顺了？",
    "v6.4.0 继续精简：更新页把已装应用分成可更" +
    "新、已忽略、已最新，批量下载的进度汇总，分" +
    "类深度页每个分类的个数，以前都要反复重数。" +
    "现在一趟算齐、记住结果，刷新和滚动更轻。" +
    "样子和内容一条没删。",
),
    faqItemEntry(
    "顺滑",
    "首页和订阅页怎么更顺了？",
    "v6.5.0 继续精简：首页十几个分区以前各扫一" +
    "遍目录，目录刷新数新增下架、订阅页的分类作" +
    "者表也反复重数。现在一趟算齐、记住结果，打" +
    "开和滚动更轻。样子和内容一条没删。",
),
    faqItemEntry(
    "顺滑",
    "批量管理、收藏和详情页怎么更顺了？",
    "v6.6.0 继续精简：批量管理的可更新判定、收藏" +
    "页的标签分组计数、详情页的同作者与同类推荐、" +
    "搜索页的作者与许可证计数，以前都要反复重数。" +
    "现在一趟算齐、记住结果，勾选、切换和滚动更" +
    "轻。样子和内容一条没删。",
),
    faqItemEntry(
    "顺滑",
    "我的页、离线包和对比页怎么更顺了？",
    "v6.7.0 继续精简：我的页的下载队列个数、离线" +
    "安装包的待安装与进行中判定、对比页的胜负计数、" +
    "图片预加载的缓存计数和目录趋势统计，以前都要" +
    "反复重数。现在一趟算齐，下载时刷新更轻。样子" +
    "和内容一条没删。",
),
    faqItemEntry(
    "顺滑",
    "评分、收藏导入和月报怎么更顺了？",
    "v6.8.0 继续精简：评分页的打分与笔记计数、" +
    "收藏导入预览的新增与重复分拣、月报的导出文" +
    "本与日子榜、对比表的整表重建，以前每次刷新" +
    "都要重算。现在记住结果、单趟算齐，切换和滚" +
    "动更轻。样子和内容一条没删。",
),
    faqItemEntry(
    "顺滑",
    "体检、覆盖报告和分类榜怎么更顺了？",
    "v6.9.0 继续精简：应用健康体检、权限风险、" +
    "收藏导入和批量操作的计数，目录覆盖报告的分" +
    "类作者许可证统计，分类榜的过期精选外链计数" +
    "和对比导出的胜负，以前每读一个数都要重扫一" +
    "遍。现在一趟算齐记住，数字不变。样子和内容" +
    "一条没删。",
),
    faqItemEntry(
    "顺滑",
    "更新页、统计页和目录变化怎么更顺了？",
    "v6.10.0 继续精简：更新页的店内与外链分拣、" +
    "批量更新筛选和总体积，首页下载队列计数，统" +
    "计页的许可证与作者尾数、作者星标和质量平均" +
    "分，下载分析的估算体积，性能审计合计与目录" +
    "新增更新对比，以前每次刷新都要重算。现在一" +
    "趟算齐记住，数字不变。样子和内容一条没删。",
),
    faqItemEntry(
    "顺滑",
    "离线目录和我的页怎么更顺了？",
    "v6.11.0 继续精简，并把包内离线目录同步到最" +
    "新 136 个（精选 27、自动收录 109），没网打开" +
    "也看得到新收录。我的页的订阅名单、离线包总" +
    "体积、分享清单，统计页作者排行的星标比较，" +
    "批量卸载与批量更新确认、首页区块计数和分类" +
    "深度，以前每次刷新都要重算。现在一趟算齐记" +
    "住，数字不变。样子和内容一条没删。",
),
    faqItemEntry(
    "顺滑",
    "下载队列和目录分布怎么更顺了？",
    "v6.12.0 继续精简。下载队列的条目、目录分布" +
    "展开的分组、几处按名字排的顺序，还有趋势图" +
    "的最高点，以前每次刷新都要重算。现在一趟算" +
    "齐记住，名单、顺序和数字不变。样子和内容一" +
    "条没删。",
),
    faqItemEntry(
    "顺滑",
    "打开商店为什么不再转圈等很久了？",
    "v6.12.0 打开先显示本地缓存目录，联网刷新改" +
    "成后台静默进行，不再用转圈盖住内容；只有你" +
    "自己下拉或点刷新才显示转圈。切回商店的自动" +
    "刷新间隔也放宽，图标预热延后，不跟首屏抢网" +
    "络。目录还是会自己更新到最新。",
),
    faqItemEntry(
    "顺滑",
    "对比、月报和下载记录怎么更顺了？",
    "v6.13.0 继续精简。应用对比和悬浮对比条、首页" +
    "「新收录」、存储与流量月报、桌面小部件页和下" +
    "载记录，以前每次刷新都要拿每一行去全目录里逐" +
    "个找对应的 App。现在一趟算齐记住，名单、顺序" +
    "和数字不变。样子和内容一条没删。",
),
    faqItemEntry(
    "顺滑",
    "目录变更、批量操作和通知中心怎么更顺了？",
    "v6.14.0 继续精简。目录变更中心、批量管理的" +
    "操作进度、通知中心，还有应用对比和首页最近" +
    "看过，以前每一行都要去全目录里逐个找对应的" +
    " App。现在先建好索引记住，名单、顺序和数字" +
    "不变。样子和内容一条没删。",
),
    faqItemEntry(
    "顺滑",
    "打开商店为什么先看到目录？",
    "v6.15.0 把顺序改了：先把缓存目录显示出来，" +
    "刷新到新目录也先上屏，图标预加载和记录整理" +
    "放到后台慢慢做，不再堵着顶部加载。内容和" +
    "样子不变。",
),
    faqItemEntry(
    "顺滑",
    "列表滑动为什么更跟手了？",
    "v6.16.0 继续做减法：目录没变就保留正在看的" +
    "这份不整页重排，坏图标链接不再反复等超时；" +
    "批量重试、更新日志、评分排序等反复重算也改" +
    "成记住结果。内容、样子和数字不变。",
),
    faqItemEntry(
    "顺滑",
    "打开商店为什么不堵顶部了？",
    "v6.17.0 起旧下载清理和目录整理都放后台，" +
    "缓存目录先上屏、刷新立刻开始；目录没变时" +
    "不再做差异计算，首页各区只挑前几个不全排序。" +
    "内容和顺序不变。",
),
    faqItemEntry(
    "顺滑",
    "刷新为什么更跟手了？",
    "v6.18.0 起通知收件箱在后台读、不占主线程，" +
    "目录没变就不重读；自动更新没开时不再查电量" +
    "和网络；目录记录加锁防撞车。内容不变。",
),
    faqItemEntry(
    "顺滑",
    "分类和筛选为什么变少了？",
    "v6.19.0 起自动发现不再是分类：爬虫收的 App" +
    "都归进工具、影音、游戏等真实分类，自动发现" +
    "只留徽标；原入口改叫「全部」，点开是全部" +
    "App。各页没用的筛选和排序都删了，剩下的" +
    "筛选条下滑自动隐藏、上滑回来，列表占满屏。",
),
    faqItemEntry(
    "顺滑",
    "打开为什么更快了？",
    "v6.20.0 起对比、订阅、收藏分组、收件箱等" +
    "15 份存档不再堵在首帧前读，改打开后后台读" +
    "回来；首页需要的设置、收藏照常先行。内容" +
    "和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "评分、推荐、通知页为什么变短了？",
    "v6.21.0 把剩余页面逐页精简：我的评分固定" +
    "星高的排前面，为你推荐固定综合顺序，通知" +
    "中心只留「只看未读」；各页页脚旁白删了，" +
    "打开直接看列表。功能一项没少。",
),
    faqItemEntry(
    "顺滑",
    "首页和搜索为什么更顺了？",
    "v6.22.0 起首页藏起来的区块不再白算榜单，" +
    "搜索和分类里删掉的旧筛选残留也清干净了；" +
    "快捷方式和通知权限改打开后再处理，不堵" +
    "第一屏。看到的内容和顺序不变。",
),
    faqItemEntry(
    "顺滑",
    "打开商店为什么更快了？",
    "v6.23.0 起上次闪退的记录改成打开后后台读，" +
    "不再堵第一屏；首页区块名单和未读条数也不再" +
    "反复重算，删掉的旧排序残留清干净了。" +
    "看到的内容和数字不变。",
),
    faqItemEntry(
    "顺滑",
    "包为什么又小了一点？",
    "v6.24.0 起清掉了一整链早就不用了的旧卡片" +
    "和旧存档代码，首页区块名单也不再反复重算。" +
    "看到的页面和内容不变。",
),
    faqItemEntry(
    "顺滑",
    "帮助里为什么不再教旧筛选了？",
    "v6.25.0 把帮助里还写着旧筛选按钮的几条改对了：" +
    "权限克制、许可证宽松的筛选早删了，现在看首页" +
    "对应的精选区；自动发现是徽标不是分类。剩下的" +
    "旧分享和旧审计代码也清干净了，页面样子不变。",
),
    faqItemEntry(
    "顺滑",
    "包为什么又小了一截？",
    "v6.26.0 把数据层整包保留的旧规矩撤了：" +
    "以前整个数据层原样塞进包里，现在只留真正" +
    "用到的代码。剩下的没人用的旧函数也清掉。" +
    "页面和用法不变。",
),
    faqItemEntry(
    "顺滑",
    "列表为什么不会因为重名闪退了？",
    "v6.27.0 把几个列表的内部编号改稳了：变更" +
    "历史、流量排行、月报明细、新收录日志以前" +
    "拿时间或名字当编号，碰上两条一模一样的" +
    "记录就可能撞号闪退；现在编号带上位置，" +
    "离线包也改用完整路径。看到的列表不变。",
),
    faqItemEntry(
    "顺滑",
    "作者名大小写不同会不会出问题？",
    "不会。v6.28.0 把订阅作者、变更中心和目录" +
    "分布几个列表的内部编号也带上了位置，作者" +
    "名只差大小写、恢复的名单里有重复编号、或" +
    "分类正好叫 other，都不会再撞号闪退。订阅" +
    "页的勾选状态也改成查现成名单，滑起来更轻。",
),
    faqItemEntry(
    "顺滑",
    "新分类的 App 为什么也能在分类里找到了？",
    "v6.29.0 把分类入口改成按目录实际分类出：" +
    "以前只认写死的几个分类，爬虫收进新分类的" +
    "App 在分类和搜索的分类按钮里找不到。现在" +
    "新分类会自动多一个按钮，搜索也只算一遍、" +
    "更快。原来的分类顺序和数量不变。",
),
    faqItemEntry(
    "顺滑",
    "列表滑回去图标为什么不闪了？",
    "v6.30.0 把图标和截图改成先查内存缓存：" +
    "以前每次滑回一行都先闪一下占位图、再异步" +
    "读缓存。现在缓存里有就直接显示，每行的" +
    "版本大小时间也只算一次，滑起来更轻。" +
    "样子和内容不变。",
),
    faqItemEntry(
    "顺滑",
    "搜索打字为什么更跟手了？",
    "v6.31.0 把搜索的重复计算去掉了：" +
    "以前每敲一个字，都要为每个 App 的" +
    "名字作者介绍现编译一遍匹配规则、" +
    "名字还重复算三遍。现在规则只备一份、" +
    "名字只算一次，拼音转换也不再反复" +
    "查方法。搜到的结果和顺序不变。",
),
    faqItemEntry(
    "顺滑",
    "分类和热门榜为什么打开更快了？",
    "v6.32.0 把分类页和搜索空结果的榜单改成" +
    "只挑前几名：以前要把整个分类排一遍序、" +
    "只为拿前面几个。现在一趟挑完，精选置顶" +
    "也改成一趟分拣，详情页的介绍文本只算" +
    "一次。名单、顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "查询词为什么只切一次了？",
    "v6.33.0 把搜索的重复活删了：以前每敲" +
    "一字，查询词要对每个 App 重新切一遍，" +
    "包名、许可证这些本来就规范的文本也要" +
    "反复加工。现在查询词只切一次，规范文" +
    "本直接用，搜索没选分类也不再复制整份" +
    "目录。结果和顺序不变。",
),
    faqItemEntry(
    "顺滑",
    "更新说明打开为什么更快了？",
    "v6.34.0 把更新说明的清洗改成只处理要" +
    "显示的前 60 行：以前整篇几百行全清洗" +
    "完才取前面，清洗用的规则还每一行现编" +
    "一遍。现在规则只编一次、满 60 行就停，" +
    "外链判断、下载和分享的文件名清洗也一" +
    "样收口。显示一字不变。",
),
    faqItemEntry(
    "顺滑",
    "月报和统计的日期为什么刷得更快了？",
    "v6.35.0 把日期格式化器改成复用：以前" +
    "月报明细每一行、统计图表每根柱子、每" +
    "条日志都要现建一个格式化器，建一次要" +
    "解析格式、装历法数据。现在每条线程留" +
    "一个反复用，日期样子一字不变。",
),
    faqItemEntry(
    "顺滑",
    "目录涨到 220 个首页为什么不卡？",
    "v6.36.0 把首页分拣的重复活删了：以前" +
    "每个 App 要对十一个区块各查一遍开没" +
    "开，精选还要再复制一遍挑，介绍长度要" +
    "把整篇复制了才数。现在区块开关只查一" +
    "次，精选同趟分拣，介绍只扫首尾。区块" +
    "和名单不变。",
),
    faqItemEntry(
    "顺滑",
    "目录涨到 342 个为什么还不卡？",
    "v6.37.0 继续删重复活：订阅作者的小写" +
    "名分拣时算好就留着用，行里不再反复转；" +
    "分类前二十、搜索前三十的名单缓存住，" +
    "下载进度跳动不再复制；没图标的占位色" +
    "直接挑，日期标签手动补零。名单、顺序" +
    "和样子不变，离线目录同步到 342 个。",
),
    faqItemEntry(
    "顺滑",
    "搜索和大小标签怎么更顺了？",
    "v6.38.0 继续删重复活：搜索以前要把每个" +
    "App 的长介绍整篇复制转小写才找关键词，" +
    "现在直接在原文里找；结果名单一趟收集、" +
    "原地排序，不再复制好几遍。大小、星标、" +
    "百分比标签改手动拼小数，不再每张卡解析" +
    "一遍格式。结果、顺序和标签样子不变。",
),
    faqItemEntry(
    "顺滑",
    "打开商店和看分类统计怎么更顺了？",
    "v6.39.0 继续删重复活：打开时每个 App 的" +
    "截图名单以前要建三遍列才去重，现在一趟" +
    "扫完；分类、许可证、来源统计以前先把每" +
    "组名单整组建出来再重扫算体积，现在一趟" +
    "累加。平均评分、时钟、日期这些标签也改" +
    "手动拼，不再解析格式串。名单、顺序、统" +
    "计数字和标签样子不变。",
),
    faqItemEntry(
    "顺滑",
    "保存的搜索和订阅怎么更顺了？",
    "v6.40.0 继续删重复活：保存的搜索、订阅" +
    "每次扫目录，以前对每个 App 都把筛选条件" +
    "重算一遍（来源、许可证、大小范围、关键" +
    "词），现在条件只算一次、扫多少个都复用。" +
    "许可证分组也不再把许可证整串转大写复制。" +
    "命中的名单、顺序和分组不变。",
),
    faqItemEntry(
    "顺滑",
    "批量管理和统计排行怎么更稳更顺了？",
    "v6.41.0 继续删重复活、防闪退：批量页的" +
    "已装名单以前要查两遍已装状态、第二遍还" +
    "强拆结果，刚卸载就可能闪退，现在一趟查" +
    "完同一份快照；搜索拼写纠错的窗口比对不" +
    "再逐个复制文本；统计页许可证和作者排行" +
    "一趟累加计数、星标和代表名，不再把每组" +
    "名单整组建出来。名单、顺序、数字和样子" +
    "不变。",
),
    faqItemEntry(
    "顺滑",
    "月报和流量统计怎么更顺了？",
    "v6.42.0 继续删重复活：月报以前把流量记录" +
    "过滤两遍、本月条目再扫十几趟（总量、成功" +
    "失败、五种网络、按应用排行各扫一遍），现在" +
    "一趟扫完累加全部数字；流量统计的按应用排" +
    "行也并进主循环；健康体检的中位数一趟收集" +
    "；详情页的权限大白话词表只建一次，不再每次" +
    "打开都重建。数字、顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "存储占用和覆盖报告怎么更顺了？",
    "v6.43.0 继续删重复活：存储占用以前把缓存" +
    "目录整个走一遍、图标目录走两遍、下载目录" +
    "再走一遍，现在一趟走完按位置分好；覆盖报" +
    "告查重复以前把每个应用都分组建名单，现在" +
    "只记住重复的那几组；各种设置和记录的查表" +
    "也只规范一次。数字、顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "离线包和目录变化怎么更顺了？",
    "v6.44.0 继续删重复活：离线包名单以前每个" +
    "文件都把目录编号重新整理一遍，现在只整理" +
    "一次；算离线包总大小也不再把名单排好序才" +
    "相加。两个应用对比权限、目录刷新记变化、" +
    "按体积展开分布也都改成一趟做完。数字、" +
    "顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "启动、搜索和分类怎么更顺了？",
    "v6.45.0 继续删重复活：目录里很多应用的" +
    "一句话介绍和详细介绍是同一段话、版本号和" +
    "版本名也相同，以前各存一份，现在共用一份" +
    "；权限名几千条只有几百个不同值，也共用。" +
    "搜索时同一段话不再查两遍，名字整理好记" +
    "住；分类页筛选和精选置前一趟做完；清理" +
    "其他缓存只走一趟。数字、顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "图标、模糊搜索和一键清理怎么更顺了？",
    "v6.46.0 继续删重复活：图标每次从磁盘读" +
    "以前都要把网址重新算一遍哈希找文件，现在" +
    "记住；打错字模糊搜索以前把整理好的名字又" +
    "整理一遍，现在直接用；一键清理以前离线包" +
    "和残缺包各扫一遍下载目录，现在共用一份名" +
    "单；分类计数也一趟算完。数字、顺序和样子" +
    "不变。",
),
    faqItemEntry(
    "顺滑",
    "下载后清理和备份恢复怎么更顺了？",
    "v6.47.0 继续删重复活：下载完自动清理以前" +
    "清旧包和过期包各扫一遍下载目录，现在共用" +
    "一份名单；导入备份时目录编号集合以前建三" +
    "遍，现在只建一遍；搜索历史、最近看过和订" +
    "阅恢复改成一趟整理好；已装应用的权限名单" +
    "也一趟算完。数字、顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "启动和离线包页怎么更顺了？",
    "v6.48.0 继续删重复活：启动读目录时版本历史" +
    "和顶层相同的版本、日期、更新说明共用一份，" +
    "不再各存一份长文；离线包页认领文件时编号前" +
    "缀只拼一遍；覆盖报告一趟分好店内和 GitHub " +
    "名单；旧清理的释放数字只算真删掉的文件，不" +
    "再虚报。名单、顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "分类和下载暂停计数怎么更顺了？",
    "v6.49.0 继续删重复活：分类页、搜索页和分类" +
    "深度页的分类计数以前各抄一份，现在共用一" +
    "处；未知分类一趟排好；暂停全部下载时以前扫" +
    "整个目录数在下的，现在只看下载表；口味画像" +
    "和网络流量统计的计数也一趟数完。数字、顺序" +
    "和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "首页分类和覆盖分数怎么更顺了？",
    "v6.50.0 继续删重复活：首页分类组以前拼三" +
    "份名单，现在一趟拼好；覆盖报告的平均覆盖和" +
    "齐全度以前分三趟算，现在一趟算完；对比挑选" +
    "页前 20 个候选记住不反复复制；重复组名单原" +
    "地排序。数字、顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "搜索历史和统计尾数怎么更顺了？",
    "v6.51.0 继续删重复活：搜索历史、最近看过和" +
    "下载记录每次加一条以前拼几份名单，现在一趟" +
    "收集到上限就停；更新策略页的待更新总大小和" +
    "匹配预设记住不重算；许可证和作者统计的「其" +
    "他」尾数不再复制一份再加。数字、顺序和样子" +
    "不变。",
),
    faqItemEntry(
    "顺滑",
    "下载队列和已装清单怎么更顺了？",
    "v6.52.0 继续删重复活：下载队列以前拼一份名" +
    "单再复制一份排序，现在原地排；已装清单以前" +
    "分五趟算名单、总大小和更新数，现在两趟算" +
    "完；收藏分享和统计切片的名单也改一趟拼好。" +
    "数字、顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "搜索和首页名单怎么更顺了？",
    "v6.53.0 继续删重复活：搜索时查询词以前每个" +
    "App 都重新处理一遍，现在每词只预备一次；" +
    "首页最近看过和新收录以前拼几份名单，现在" +
    "一趟收集到五个就停；分类芯片和已装名单也" +
    "少绕一圈。结果、顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "标签、对比和导入怎么更顺了？",
    "v6.54.0 继续删重复活：收藏标签清洗以前绕" +
    "五趟，现在一趟收集到上限就停；对比名单读" +
    "写、粘贴导入收藏、目录快照名单也都少绕一" +
    "圈。结果、顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "本地名单怎么读得更顺了？",
    "v6.55.0 继续删重复活：搜索历史、最近看" +
    "过、忽略与已通知名单、更新订阅、下载记" +
    "录、批量勾选和收藏短码导入，以前都要绕" +
    "几趟，现在一趟读好。名单、顺序和样子不" +
    "变。",
),
    faqItemEntry(
    "顺滑",
    "筛选和分组怎么读得更顺了？",
    "v6.56.0 继续删重复活：新收录日志和目录" +
    "走势、保存搜索的筛选条件、收藏分组导入" +
    "并入和中位数计算，以前都要绕几趟，现在" +
    "一趟做好。条件、成员和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "说明和通知怎么读得更顺了？",
    "v6.57.0 继续删重复活：更新说明清洗、新" +
    "收录日志、权限分组、更新通知判定和推荐" +
    "信号，以前都要绕几趟，现在一趟做好。" +
    "内容、顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "导入和对比怎么更顺了？",
    "v6.58.0 继续删重复活：已装权限、目录" +
    "下架名单、收藏分组、对比表和备份导入" +
    "的 id，以前都要绕几趟，现在一趟做好。" +
    "内容、顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "订阅和帮助怎么更顺了？",
    "v6.59.0 继续删重复活：订阅的分类作者、" +
    "备份导出、标签导入、详情版本历史、" +
    "离线包和帮助分组，以前都要绕几趟，" +
    "现在一趟做好。内容、顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "统计和导入怎么更顺了？",
    "v6.60.0 继续删重复活：统计分布、" +
    "月报活跃日、批量名单、高危权限、" +
    "导入合并和收藏短码，以前都要绕几趟，" +
    "现在一趟做好。内容、顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "排行榜和本地记录怎么更顺了？",
    "v6.61.0 继续删重复活：许可证排行、" +
    "作者排行、更新日志、评分、收件箱、" +
    "分类榜单、收藏导出、月报和小组件，" +
    "以前都要绕几趟，现在一趟做好。" +
    "内容、顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "对比、收藏和导入怎么更顺了？",
    "v6.62.0 继续删重复活：应用对比、" +
    "首页名单、收藏筛选、收藏分组、" +
    "备份导入和分布切片，以前都要绕几趟，" +
    "现在一趟做好。内容、顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "订阅、搜索和更新怎么更顺了？",
    "v6.63.0 继续删重复活：订阅名单、" +
    "作者搜索、健康体检、通知中心、" +
    "搜索结果、更新名单、版本历史和" +
    "月报记录，以前都要绕几趟，现在" +
    "一趟做好。离线目录也同步到 385 个。" +
    "内容、顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "收藏导入和订阅提醒怎么更顺了？",
    "v6.64.0 继续删重复活：收藏导入导出、" +
    "订阅提醒、保存搜索、评分笔记、" +
    "首页区块、收件箱和体积分布，" +
    "以前都要绕几趟，现在一趟做好。" +
    "内容、顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "目录搜索和月报怎么更顺了？",
    "v6.65.0 继续删重复活：目录搜索、" +
    "备份导入、下载记录、推荐、" +
    "分类榜单、月报、功能清单和" +
    "各页索引，以前都要绕几趟，现在" +
    "一趟做好。内容、顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "查找和批量名单怎么更顺了？",
    "v6.66.0 继续删重复活：查找索引、" +
    "通知和确认名单、批量勾选、" +
    "校验计数和备份导出，以前都要" +
    "绕几趟，现在一趟做好。内容、" +
    "顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "剩下的查找拼串怎么更顺了？",
    "v6.67.0 继续删重复活：剩下的" +
    "查找、名单拼串、上限名单和" +
    "集合复制，以前都要绕几趟，" +
    "现在直扫直拼。内容、顺序和" +
    "样子不变。",
),
    faqItemEntry(
    "顺滑",
    "上限名单和极值怎么更顺了？",
    "v6.68.0 继续删重复活：上限" +
    "名单、剩余拼串、排序、极值" +
    "和首尾查找，以前都要绕几趟，" +
    "现在直收直扫。内容、顺序和" +
    "样子不变。",
),
    faqItemEntry(
    "顺滑",
    "排序和校验怎么更顺了？",
    "v6.69.0 继续删重复活：排序" +
    "键以前每次比较都重算，编号" +
    "和外链校验以前走正则，现在" +
    "只算一遍、逐字直扫。内容、" +
    "顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "正则和复制怎么更顺了？",
    "v6.70.0 继续删重复活：剩下" +
    "的正则全删，标签导入和说明" +
    "清洗逐字直扫，修剪和大小写" +
    "没变化就不复制。内容、顺序" +
    "和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "空白和前后缀怎么更顺了？",
    "v6.71.0 继续删重复活：空白" +
    "和空判、前后缀与子串、忽略" +
    "大小写比对和数字解析改逐字" +
    "直扫。内容、顺序和样子" +
    "不变。",
),
    faqItemEntry(
    "顺滑",
    "兜底和钳制怎么更顺了？",
    "v6.72.0 继续删重复活：空白" +
    "兜底、上下限钳制和大小比对" +
    "改直判直比，剩下包含查找和" +
    "字符修剪逐字直扫。内容、" +
    "顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "遍历和取位怎么更顺了？",
    "v6.73.0 继续删重复活：条件" +
    "保留、空兜底、遍历和安全" +
    "取位改一趟直走，子串直查" +
    "边界。内容、顺序和样子" +
    "不变。",
),
    faqItemEntry(
    "顺滑",
    "建名单和排序怎么更顺了？",
    "v6.74.0 继续删重复活：作用" +
    "域、建名单建映射、原地排序" +
    "和截尾改直走，校验直判。" +
    "内容、顺序和样子不变。",
),
    faqItemEntry(
    "修复",
    "目录显示 0 个怎么办？",
    "v6.75.0 已修复目录读取失" +
    "败：打开商店会自动重新拉" +
    "取目录，缓存和包内目录都" +
    "能正常读出，不用清数据。",
),
    faqItemEntry(
    "顺滑",
    "日志和缓存清理怎么更顺了？",
    "v6.76.0 继续删重复活：日志" +
    "只读尾部不再整份读入，缓存" +
    "遍历直走，文件大小一查。内" +
    "容、顺序和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "目录和图片加载怎么更顺了？",
    "v6.77.0 目录涨到 425 个，读" +
    "写改流式少拷贝，图片按大小" +
    "预分配，设置只读单键。内容" +
    "和样子不变。",
),
    faqItemEntry(
    "顺滑",
    "目录涨到 545 个还顺吗？",
    "v6.78.0 目录涨到 545 个，离" +
    "线目录已同步；摘要器复用、" +
    "建目录一查，继续删重复活。" +
    "内容和样子不变。",
),    faqItemEntry(
    "目录",
    "离线目录有多少个？",
    "v6.79.0 离线目录同步到 960" +
    "个，断网打开也能看。查文件" +
    "一查到底，目录读入按大小预" +
    "分配。样子不变。",
),    faqItemEntry(
    "目录",
    "本地数据读取怎么更顺了？",
    "v6.80.0 离线目录同步到 960" +
    "个；本地设置、收藏、历史的" +
    "读取不再反复查表，空名单直" +
    "接返回。数据和样子不变。",
),    faqItemEntry(
    "目录",
    "离线包列表怎么更顺了？",
    "v6.81.0 离线目录同步到 1360" +
    "个；离线包找主人改索引直查" +
    "，下载记录计数不再建对象。" +
    "名单和样子不变。",
),    faqItemEntry(
    "目录",
    "检查更新怎么更稳了？",
    "v6.82.0 离线目录同步到 1360" +
    "个；检查更新的读入加了上限" +
    "，网络标识带真实版本号，日" +
    "期标签复用。样子不变。",
),    faqItemEntry(
    "目录",
    "统计页怎么更顺了？",
    "v6.83.0 离线目录同步到 1360" +
    "个；统计分桶和索引少建重复" +
    "对象。名单和样子不变。",
),    faqItemEntry(
    "目录",
    "切换页面怎么不拉伸了？",
    "v6.84.0 离线目录同步到 1760" +
    "个；页面切换只淡入淡出、" +
    "不再拉伸挤压，搜索缓存也" +
    "装得下整个目录。名单不变。",
),    faqItemEntry(
    "账号",
    "怎么给 App 点星标？",
    "v6.85.0 起在「我的 → GitHub 账号」用验证码登录" +
    " GitHub，详情页就能点星标，还能看「我星标的」。" +
    "密码不经过本店，令牌加密存在手机上，退出就删。",
),    faqItemEntry(
    "目录",
    "首页和订阅怎么更顺了？",
    "v6.86.0 离线目录同步到 1760" +
    "个；首页、订阅和流量索引" +
    "一次到位少扩容，失败图标" +
    "名单也封顶。名单不变。",
),    faqItemEntry(
    "目录",
    "搜索和刷新怎么更顺了？",
    "v6.87.0 离线目录同步到 1760" +
    "个；搜索缓存、已装缓存和" +
    "目录刷新一次到位少扩容。" +
    "结果和名单不变。",
),    faqItemEntry(
    "目录",
    "目录刷新失败、还是旧目录怎么办？",
    "v6.88.0 修好了：目录涨到 1760 个、" +
    "十几 MB，旧版上限太小把新目录拒了。" +
    "现在上限放宽、传输压缩，刷新就能拿到" +
    "最新目录；失败也会大白话说清原因。",
),    faqItemEntry(
    "目录",
    "详情页同类推荐怎么更顺了？",
    "v6.89.0 离线目录 1760 个；" +
    "同类推荐只留前四名不再整表" +
    "排序，搜索命中表一次到位。" +
    "推荐和结果不变。",
),    faqItemEntry(
    "界面",
    "列表卡片怎么变样了？",
    "v6.90.0 大换新第二波：全 App 列表卡" +
    "和目录状态卡换现代版式，离线目录" +
    " 2168 个。功能和顺序不变。",
),    faqItemEntry(
    "界面",
    "首页顶上那张大卡是什么？",
    "v6.91.0 首页大换新：大卡上的已收录、" +
    "店内直装、官方外链都是真数字，" +
    "下面按钮直达搜索；快捷入口和分类卡" +
    "图标也换了新样子。名单和顺序不变。",
),    faqItemEntry(
    "目录",
    "连点刷新会报错吗？",
    "v6.92.0 修好了并发刷新撞车：手动刷新" +
    "和自动刷新同时跑也不会互相踩缓存。" +
    "离线目录 2168 个，详情页版式同步换新。",
),    faqItemEntry(
    "目录",
    "搜错字时推荐怎么更顺了？",
    "v6.93.0 离线目录 2168 个；" +
    "「你是不是想找」只留最接近的" +
    "几个，不再整表排序，模糊匹配" +
    "也不再反复分配。结果不变。",
),    faqItemEntry(
    "界面",
    "滑很远点详情，回来位置还在吗？",
    "v6.94.0 修好了：首页、分类、搜索、" +
    "更新的滚动位置都保留，分类全部改按" +
    "最新在前，还加了随机 App。目录 2290 个。",
),    faqItemEntry(
    "界面",
    "搜索和关于页怎么变样了？",
    "v6.95.0 大换新第五波：搜索页小标题" +
    "和关于页大卡换现代版式；粘贴超长" +
    "关键词也不会卡，搜索记录自动去重。" +
    "结果和顺序不变。",
),    faqItemEntry(
    "目录",
    "目录变大后搜索会不会变卡？",
    "v6.96.0 离线目录 2290 个；搜索的" +
    "首字母/拼音缓存上限放大，目录再涨" +
    "也不会反复清仓重算，英文名不再白算" +
    "拼音。结果和顺序不变。",
),    faqItemEntry(
    "界面",
    "首页和分类怎么变样了？",
    "v6.97.0 大换新：分区标题更大、分类" +
    "头卡三格真数字、精选横架换新。目录" +
    " 2690 个，滚动位置照样保留。",
),    faqItemEntry(
    "界面",
    "详情页怎么变样了？",
    "v6.98.0 大换新：数据条、截图横架、" +
    "信息卡和星标按钮都换新，离线目录 " +
    "2690 个。长名字不再挤返回键。",
),    faqItemEntry(
    "目录",
    "目录变大后打开会不会变慢？",
    "v6.99.0 离线目录 2690 个；启动读包内" +
    "目录和刷新对比的内部表都按两千多" +
    "个的规模预分配，不再边装边扩容。" +
    "名单、顺序和文字不变。",
),    faqItemEntry(
    "目录",
    "爬虫按什么规则收录？",
    "v7.0.0：15 分钟一轮。规则：正规开源" +
    "许可证、有 APK 发布、半年内有更新、" +
    "星标够或精选、非归档非 fork、包名能" +
    "提取、去重、黑名单拦 mod/crack。目录" +
    " 2690 个。",
),    faqItemEntry(
    "更新",
    "更新页和下载队列换了什么？",
    "v7.1.0：目录 2690 个。更新页汇总和" +
    "下载队列卡片换成大圆角新样子；筛选、" +
    "展开和队列滚动位置转屏或重开都记得；" +
    "批量更新的暂停/取消不再挤标题。",
),    faqItemEntry(
    "界面",
    "滑到一半返回会跳回顶部吗？",
    "v7.2.0：不会。首页、分类、搜索、更新和我的、设置、关于、详情等页面滚动位置都保留，返回接着看。目录 2690 个，下载记录行直接显示次数。",
),    faqItemEntry(
    "发现",
    "随机 App 会不会连着抽到同一个？",
    "v7.3.0：不会。首页骰子、随便逛逛、我的页随机和分类头卡里的随机都记住上一个，目录 2690 个里抽下一个时避开它；分类里抽只抽本分类，全部就是全目录。",
),    faqItemEntry(
    "性能",
    "分类全部排序会不会卡？",
    "v7.4.0：目录 2690 个；全部按时间排序和全 App 四十多处排序的内部下标改成不装箱的稳定归并排序，名单和顺序逐条不变，只是少造几千个临时对象。",
),    faqItemEntry(
    "界面",
    "首页顶部为什么变简了？",
    "v7.5.0：总数和更新时间只在目录卡写一次，头卡只留店内直装、官方外链、分类数和搜索。目录 2690 个，入口一个没少。",
),    faqItemEntry(
    "界面",
    "分类头卡的数字是什么意思？",
    "v7.6.0：标题写这个分类一共多少个，三格分别是店内直装、你已装、有新版，不再重复报总数。目录 2690 个。",
),    faqItemEntry(
    "界面",
    "详情页展开的技术细节返回会收起吗？",
    "v7.7.0：不会，技术细节和版本历史展开状态按 App 保留，滚动位置也保留。目录 2690 个。",
),    faqItemEntry(
    "界面",
    "我的页顶部为什么变简了？",
    "v7.8.0：收藏、未读、记录次数都在各自那一行写，顶部不再重复报数。目录 2829 个，入口一个没少。",
),    faqItemEntry(
    "搜索",
    "搜索的分类和展开状态会保留吗？",
    "v7.9.0：会。搜的词、选的分类、展开全部都保留，切换页面回来还在；每个分类后面还写了真实个数。目录 2829 个。",
),    faqItemEntry(
    "性能",
    "这一版快在哪？",
    "v8.0.0：目录 2829 个；按时间、大小这类数字排序时，数字键不再逐个装箱，筛选表和拆分长文本也按规模预分配。名单、顺序和文字逐条不变，只是少造临时对象。",
),    faqItemEntry(
    "稳定",
    "同名的 App 会让列表闪退吗？",
    "v8.1.0：不会了。目录 2829 个里真有三个 id 相同的 App 以前挤进同一列表会重复 key 闪退，现在列表按 id 加包名认人；对比、收藏筛选、统计展开等状态切换页面回来也都保留。",
),    faqItemEntry(
    "详情",
    "截图太小看不清怎么办？",
    "v8.2.0：点开截图后双指捏合或双击就能放大到 4 倍，放大后可以拖动看细节，再双击回到原样；放大时左右滑不会误换图，换一张图自动恢复原大小。目录 2829 个。",
),    faqItemEntry(
    "性能",
    "界面里的排名为什么更快了？",
    "v8.3.0：目录 2919 个；我的页、分类、下载记录这些界面里的数字排序（个数、包大小、时间）不再逐个装箱，导入和标签的长文本拆分按长度预分配，名单尾部裁剪一次完成。名单、顺序和文字逐条不变，只是少造临时对象。",
),    faqItemEntry(
    "顺滑",
    "目录数据带空格会不会认错许可证或下载方式？",
    "v8.4.0：目录解析把许可证、下载方式、版本和所有链接首尾空格都清掉再判断，带空格也不会把官方外链误判成店内下载、不会认错许可证；空主机名的假链接也会被拦下。筛选、展开和作者搜索切页面或杀进程后还在。目录 2919 个。",
),    faqItemEntry(
    "更新",
    "装的是正式版，为什么以前还会提示有更新？",
    "v8.5.0：目录版本带 beta、rc 这类测试后缀或 +构建号时，以前会被算成比正式版还新，误报更新。现在测试版排在同号正式版前面、构建号不参与比较，不再误报；日期版和渠道后缀的比较不变。目录 2919 个。",
),    faqItemEntry(
    "顺滑",
    "列表滑起来为什么比以前省一点？",
    "这一版把每个 App 的列表钥匙改成只算一次存好，以前每次刷新界面都要现拼一遍；星标对名单和批量进度查大小时用的表也按目录大小预先开好，不再一边装一边扩。样子和名单顺序都没变。",
),    faqItemEntry(
    "目录",
    "目录里分类或下载方式写错了会怎么样？",
    "v8.7.0：分类只认六个固定分组，写错或没见过的分类会归到「自动发现」，不会冒出只有一个 App 的怪分组；下载方式只要不是明确写店内下载，就按官方外链处理，许可证不允许的不会被误当成能店内直装。目录 2919 个。",
),    faqItemEntry(
    "隐私与安全",
    "目录刷新会不会被旧目录或残缺目录覆盖？",
    "v8.8.0：不会。拉到的目录如果比本地旧，或者 App 数量少了一大半，会当成拉取失败处理：镜像会切回官方源，官方也拉不到就继续用本地目录并说明。下载校验也一样，校验值只要写了就一定查，格式看不懂就拦下不装。目录 2919 个。",
),    faqItemEntry(
    "顺滑",
    "搜索打字时为什么比以前省一点？",
    "这一版把搜索时每个 App 各字段的判定结果存好复用，以前每打一个字都要把作者、包名、简介这些文字从头扫两遍；首页按分类分桶的名单也预先开好。搜到的名单、顺序和样子都没变。",
),    faqItemEntry(
    "安全",
    "下载为什么只认 https 链接？",
    "安装包只从 https 安全链接下载，http 明文链接、跳转降级到 http、主机写法伪装的链接都会被拦下并说明。目录里的下载链接本来就全是 https，正常下载不受影响；被拦时去详情页的官方页面手动下载。",
),    faqItemEntry(
    "安全",
    "点星标时商店怎么保证不打错 GitHub 接口？",
    "目录里的仓库名会先过一遍严格检查，只认 GitHub 自己允许的字母、数字和少数符号，像 ../ 这种想拐去别的接口的写法直接不给星标按钮。登录令牌也只在 https 连接上才带，明文连接绝不发。",
),    faqItemEntry(
    "顺滑",
    "首页打开时为什么少扫两遍目录？",
    "这一版把首页顶上外链个数和分类宫格的计数并进本来就要跑的那一遍分桶里，以前这两个数字各自再把整个目录从头数一遍；没露出来的区块也不再预先开好名单占地方。首页样子、名单和数字都没变。",
),    faqItemEntry(
    "安全",
    "下载到一半服务器多发数据、或包比已装的还旧，会怎么样？",
    "v9.3.0 起：下载数据一超过目录里的包大小就立刻停下并清掉坏的临时文件，不会把手机空间写满；续传时服务器没说清从哪续，就清掉重下，不拼坏包。下载包比手机里已装版本还旧时，安装前就说清拦下，不等系统装到一半失败。图标和截图也只走 https 安全链接。",
),    faqItemEntry(
    "安全",
    "设置或登录数据写坏了，商店会不会打不开？",
    "不会。本地设置某个值类型写坏时按默认值读，不会卡在启动；主题、限速、保留天数等极端值会被钳回正常范围。GitHub 登录回包缺用户名、令牌空白或超长时按登录失败说人话，不会把坏令牌存下来，登录请求也不会被跳转带去别的站。日志和崩溃记录也有上限，一条超长消息撑不爆文件。",
),    faqItemEntry(
    "性能",
    "分类和搜索页上下滑，顶上的分类数字会不会变？",
    "不会。v9.5.0 把分类计数从会随滚动隐藏的顶栏里挪了出来，滑下去再滑回来不用把两千多个 App 重新数一遍，数字和顺序跟以前一模一样，只是回来得更快。",
),    faqItemEntry(
    "安全",
    "目录或下载链接指向内网地址、或包大得离谱，会怎么样？",
    "v9.6.0 起：下载链接、官方外链只要指向内网/保留 IP（比如 192.168 开头）或单段主机名，一律拦下不连、不跳，正常官方域名不受影响；目录没写包大小时下载也有 8GB 绝对上限，服务器一直发数据也不会写满手机。目录里发布时间、权限名、星标数等字段也都有上限，坏镜像塞荒谬数据撑不爆商店。",
),    faqItemEntry(
    "安全与隐私",
    "目录链接会不会连到我家内网？",
    "v9.8.0 起下载、图标和截图共用同一套主机校验：内网地址、127.0.0.1 的各种写法、假域名和垃圾端口全拦下不连，目录里的正常官方链接不受影响。目录生成时间写错或写到未来也不会把商店卡在旧目录。",
),    faqItemEntry(
    "流畅",
    "列表滑起来会不会更跟手？这一版改了什么？",
    "v9.9.0 是精简性能版：全站最后一批列表（首页精选卡、详情截图、下载记录、已装列表、目录变化、作者榜等 22 处）补齐行类型标记，滚动时同类行互相复用、不同形状的行不再顶替重排，滑起来更稳；更新页已最新行不再重复查已装状态。还删了 30 条没在用的旧引用。名单、顺序、数字和文字和上一版逐条一样，长相没变。",
),    faqItemEntry(
    "安全与隐私",
    "本地记录写坏了会不会把商店卡住？",
    "v10.0.0 把剩下的本地小记录也加了封顶：收藏标签、性能样本、目录趋势点、新收录日志、已通知名单、对比选择和桌面小组件快照，读取时扫到上限就停、数字钳到合理范围，坏数据不再撑爆内存或把界面数字弄乱。正常数据和上一版逐条一样。",
),    faqItemEntry(
    "安全与隐私",
    "备份里的时间写坏了会不会把记录顶到最前面？",
    "不会。下载流量、存储快照、性能样本里比今天还晚两天以上的时间会被当成坏数据丢掉，不会永久霸占列表最前面，也不会压住之后的新记录；订阅提醒、收藏分组、保存搜索这类记录的时间会被钳回合理范围，更新提醒不会因为一个未来时间就长期不响。正常记录的时间和顺序都不变。",
),    faqItemEntry(
    "流畅",
    "下载时界面会不会更顺？这一版改了什么？",
    "v10.2.0 是精简性能版：下载原来每收到一小块数据就刷新一次界面，网速快时一秒刷上百次；现在同百分比的进度最多每四分之一秒刷一次，百分比一变、重试或暂停提示、下载完成或失败都立刻显示，百分比和速度算法没变。限速开关也不再每块重读，改限速四分之一秒内对正在下的包生效。热门搜索词、主题档位等常数名单不再每帧新建，详情徽标和滚动条少做重复计算。名单、顺序、数字和文字和上一版逐条一样，长相没变。",
),    faqItemEntry(
    "安全",
    "本地记录坏了会不会把商店卡住？",
    "不会。搜索历史、最近浏览、忽略和订阅名单、目录快照都只扫到上限就停，超长和未来时间的坏记录直接跳过，正常记录一条不少。",
),    faqItemEntry(
    "安全与隐私",
    "图标链接跳到内网地址会被打开吗？",
    "不会。图标、截图和图标预下载现在都手动跟随跳转，最多跳 3 次，每一跳都查是不是安全的 https 公开主机，跳到内网地址或降成 http 就直接不加载、显示占位图；目录拉取只准在同一个主机内跳转，镜像跳去别家会在发出请求前拦下并回退官方源。正常图标和目录刷新不受影响。",
),    faqItemEntry(
    "流畅",
    "列表滑动会不会更顺？这一版改了什么？",
    "v10.5.0 是精简性能版：以前没装的 App 每次列表行刷新都要重新问一遍系统装没装，目录里绝大多数没装，问的全是废话；现在问过一次就记住，装了新 App 回来刷新照旧能认出来。久未更新徽标不再重复判断，搜索命中不再逐个拼对象，覆盖报告三项数字一趟扫完。名单、顺序、数字和文字和上一版逐条一样，长相没变。",
),    faqItemEntry(
    "安全与隐私",
    "复制导出文本会不会把商店弄崩？",
    "v10.6.0 起不会了：以前 16 处复制按钮（已装清单、下载历史、收藏清单、备份、月报、报告等）直连剪贴板不设防，文本太长撞上系统剪贴板上限会整页崩、还先报了已复制。现在复制成功才报已复制，失败会明说并让你改用分享。同一版还给帮助/功能搜索、收藏夹标题、分组名、标签等输入框补了字数上限，粘贴一大段文字不再卡住；收藏名单、通知正文、小组件刷新和分享卡图片也都加了封顶，坏数据撑不爆。正常使用和上一版逐条一样。",
),    faqItemEntry(
    "下载与安装",
    "图标加载不出来会一直重试吗？",
    "v10.7.0 起不会了：以前死图标、死截图每次滑回来、每次重开详情页都重新联网等超时，列表滑动被拖慢。现在加载失败会记 3 分钟，这段时间直接显示占位图不再重试，3 分钟后自动再试；离线模式不记失败，磁盘里后来有了缓存也照样先读磁盘。同一张图同时被多处需要时也只拉一份。设置页和性能页的图标缓存计数改成一趟列目录数完，数字不变；分享卡的图标和截图改成并行加载，生成更快。正常使用和上一版逐条一样。",
),    faqItemEntry(
    "流畅",
    "帮助中心搜索会不会更快？这一版改了什么？",
    "v10.8.0 是精简性能版：帮助中心二百多条问题以前每敲一个字就把每条的问题、答案、分组各扫一遍，现在每条预先备好一份检索文本、只扫一遍，搜起来更跟手，命中和顺序不变。全功能清单搜索的查询只处理一次；对比选择器收起时只存前 20 个候选（总数照常显示，展开还是全部）；分类、搜索、更新三页顶栏显隐不再每帧拼对象。名单、顺序、数字和文字和上一版逐条一样，长相没变。",
),    faqItemEntry(
    "更新与下载",
    "下载完成通知会不会把更新提醒顶掉？",
    "v10.9.0 起不会了：以前下载完成通知的编号是拿 App 编号算出来的，偶尔会和更新提醒、订阅提醒撞号，互相顶掉只剩一条，两个 App 同时下完也可能只剩一条。现在每个 App 的下载完成通知各占一条，谁也不顶谁。这一版还把几处口子收紧了：关于页检查更新带登录令牌时不再跟随跳转、令牌不会被带去别的地址；分享卡和日志能分享的文件范围收窄到各自的文件夹；系统备份不再带走 GitHub 登录记录、日志和目录缓存，收藏和设置照常备份；分享内容太长时直接说太长、让你改用复制或导出文件，不再只报打不开。正常使用和上一版逐条一样。",
),    faqItemEntry(
    "下载与安装",
    "进各个页面为什么更快了？",
    "v10.10.0 做了一轮精简性能：以前评分、批量、收件箱、下载记录等九个页面各自建一份三千条的目录索引，来回切换反复建；现在全店共用一份，目录刷新才重建。首页离线包个数、存储用量和图标缓存大小改成直接数文件，不再先建整张表排序。网络状态改成一趟查清在线和 Wi-Fi，下载计划卡不再每次刷新都问系统两遍。名单、顺序、数字和文字和上一版逐条一样。",
),    faqItemEntry(
    "流畅",
    "角标和分类数字为什么算得更快了？",
    "v10.11.0 是精简性能版：可更新个数以前底部导航角标和首页快捷区各扫一遍全目录数，现在全店共用一份缓存数一次；分类页、搜索页和分类总览的分类计数也共用一份。订阅管理页的最近命中以前每条变更历史都重建一遍目录索引，现在用现成的中央索引。「我星标的」匹配挪到后台做，不再卡主线程。名单、顺序、数字和文字和上一版逐条一样，长相没变。",
),    faqItemEntry(
    "流畅",
    "切页面回来为什么更快了？",
    "v10.12.0 是超大打包版：首页十几个货架、分类页每个分类的名单和精选行、详情页的同一作者和同类推荐、批量管理页的已装名单、我的更新页的可更新名单，以前切走再回来都要对三千条目录重算一遍，现在全店共用中央缓存算一次，目录刷新、装卸应用或改设置后才重算。流量页的名字索引、许可证页的计数、搜索页「大家都在用」前五也共用一份。名单、顺序、数字和文字和上一版逐条一样，长相没变。",
),    faqItemEntry(
    "流畅",
    "对比、分布和覆盖页为什么打开更快了？",
    "v10.13.0 是超大打包版：对比页和对比托盘以前为两个已选 App 各扫一遍三千条目录找 id，现在直接查中央索引。目录分布、目录覆盖报告和收藏分享名单以前切走再回来就对三千条重算，现在记一份、目录刷新或收藏变化才重算。下载流量记录以前每次读都把存着的记录全量重新解析，现在原文没变就直接用上次的解析结果，新下载、清空、导入都会自动重解析。名单、顺序、数字和文字和上一版逐条一样，长相没变。",
),    faqItemEntry(
    "流畅",
    "更新页、订阅页和收藏页为什么打开更快了？",
    "v10.14.0 是精简性能版：更新页的已装/可更新/已忽略/已是最新四份名单、分类深度页每个分类的榜单、订阅管理页的作者表和每条订阅的命中名单、我的收藏名单，以前切走再回来都要对三千条目录重算一遍，现在算一次记一份，目录刷新、装卸应用或改收藏/订阅后才重算。应用健康体检和智能推荐也不再各自扫目录查已装，共用中央已装名单。名单、顺序、数字和文字和上一版逐条一样，长相没变。",
),    faqItemEntry(
    "流畅",
    "统计、健康和下载队列页为什么打开更快了？",
    "商店统计和目录健康页的分布、排行与缺口名单现在记一份，切走再回来直接读，目录刷新才重算；待更新名单也不再每次逐个查系统。下载队列只看正在下的几个，不再扫全目录。数字、名单和顺序都不变。",
),    faqItemEntry(
    "流畅",
    "已装清单、月报和分布页为什么打开更快了？",
    "已装清单、分享清单和订阅名单现在查中央索引，不再对三千个 App 逐个查系统或扫目录；首页健康精选、月报每月明细和分布页展开的名单记一份，切走再回来直接读。名单、顺序和数字都不变。",
),    faqItemEntry(
    "流畅",
    "搜索、推荐和覆盖报告为什么打开更快了？",
    "同一个搜索词切走再回来不用重新找，分类名单记一份；为你推荐和覆盖报告的统计也记一份，切页回来直接读，收藏、评分或装卸变了才重算。名单、顺序和数字都不变。",
),    faqItemEntry(
    "流畅",
    "离线包、图标计数和 GitHub 星标为什么打开更快了？",
    "离线安装包认主人、已缓存图标计数、GitHub 星标对目录这三件事，原先每次打开都把三千多个 App 重新对一遍表，现在目录没刷新就直接读记好的表；目录刷新后的本地记录也一遍扫完，月报打开时存储只量一遍，下载记录不再每次重新解析。名单、顺序和数字都不变。",
),    faqItemEntry(
    "流畅",
    "分组、笔记、收件箱这些本地记录为什么打开更快了？",
    "收藏分组、保存的搜索、个人笔记评分、通知收件箱、目录订阅、月报快照、性能样本、收藏标签和首页区块排版，原先每次打开都把存着的记录重新解析一遍，现在没改动就直接读记好的，改了或跨天才重新读；粘贴导入收藏也不再每次对整个目录建表。名单、顺序和数字都不变。",
),    faqItemEntry(
    "流畅",
    "目录快照和本地名单为什么打开更快了？",
    "上次目录的名单、版本签名表、变更历史、搜索历史、最近看过、忽略和订阅名单、批量勾选和操作状态、小部件快照、已提醒名单这些本地记录，原先每次打开都重新解析一遍，现在没改动就直接读记好的，刷新、导入或改动后才重新读。名单、顺序和数字都不变。",
),    faqItemEntry(
    "流畅",
    "推荐、分享、导入这些为什么打开更快了？",
    "智能推荐、订阅提醒、收藏分享和导入预览、收藏分组、下载队列和收藏导出，原先只为查几个 App 就把整个目录建一遍表，现在只查用得上的那几个；图片预加载的排序也记一份不再每轮重排，下载记录个数直接读记好的。名单、顺序、数字和导出内容都不变。",
),    faqItemEntry(
    "流畅",
    "设置为什么改完立刻生效、读起来还更快了？",
    "整份设置现在记一份：下载限速、离线模式、保存日志这些原先每块数据、每张图、每行日志都重新查存着的值，现在直接读记好的；保存设置时这一份同步更新，所以改完照常立刻生效，正在下的限速也一样。数值和开关含义都不变。",
),    faqItemEntry(
    "流畅",
    "主题、小部件和图标缓存这版动了什么？",
    "配色和动效方案记一份不再每次重拼，桌面快捷方式装好就不再每次冷启动重装，小部件刷新改后台重建不卡桌面，图标缓存并发写不再互相踩，复制超长文本会明说太长改用导出。样子、数字和手感都不变。",
),    faqItemEntry(
    "流畅",
    "详情、已装清单、批量管理这些页为什么打开更快了？",
    "详情页的权限分组、更新说明和版本历史，已装清单、下载队列、批量管理、健康体检、月报和对比表，原先离开再回来要重新算，现在没改动就直接读记好的；装卸、下载进度或筛选变了会自动重算。名单、顺序和数字都不变。",
),    faqItemEntry(
    "流畅",
    "界面开关、存储统计和网络判断这版动了什么？",
    "纯黑、更新提醒、字号档和下载计划记一份不再每次重查，改完照常立刻生效；存储统计一趟走完不再把下载目录扫两遍，数字不变；网络判断和通知复用同一份系统服务对象，在线、Wi-Fi 和通知都不变。",
),    faqItemEntry(
    "安全",
    "外链、图片加载和分享卡这版动了什么？",
    "外链打开前会拦局域网和保留地址，这版把数错段号导致拦截失效的毛病修好，正常官方链接照常打开；同一张图并发加载不再重复下载；分享卡每段文字只排版一次，样子不变；截断文字正好切在表情中间不再留半个乱码。",
),    faqItemEntry(
    "流畅",
    "首页、分类、订阅和覆盖报告这版动了什么？",
    "这些页面算好的名单和数字现在记一份，退出再进不用重算：首页最近看过和最近新增、分类顺序和页头计数、订阅分区和作者搜索和最近命中、收藏导入分区、待更新总大小、分类深度计数、覆盖报告分享文、目录趋势。名单、顺序、数字和文字都和以前一样，目录或状态变了会自动重算。",
),    faqItemEntry(
    "流畅",
    "更新计数和大小标签这版动了什么？",
    "底部更新计数、更新名单和更新页分区现在只查版本，不再对每个 App 查权限和证书，打开更快，计数和名单和以前一样，详情页的权限、证书、大小照常。安装包大小标签记一份，图片缓存名也记满整个目录，滑列表少做重复活。",
),    faqItemEntry(
    "流畅",
    "分享、崩溃记录复制、通知和导出文件名这版动了什么？",
    "分享守卫现在连主题一起查长度，超长时明说改用复制或导出文件，不再整单失败只报打不开。关于页复制崩溃记录设防，太长或失败都说人话不再整页崩。更新和订阅通知正文拼到上限就停，文字逐字一样。GitHub 星标名单每页只扫请求的一百条。对比导出和分享卡的文件名封顶，长名字不再让存文件失败。名单、顺序、数字和文字都和以前一样。",
),    faqItemEntry(
    "流畅",
    "改系统时间、坏图片和小部件这版动了什么？",
    "图片失败重试、目录自动刷新节流、下载速度和限速现在都按不会倒退的单调时钟算，改系统时间不再让它们提前、久等或跳变。解不出的坏图片不再写进图片缓存，打开时不用先白解一遍。目录抓取时间和小部件快照的未来时间会钳住，不再永远显示未来或永不过期；目录元数据改原子落盘，日志导出不再读到半截，小部件快照重建排队串行、不会旧的盖新的。名单、顺序、数字和文字都和以前一样。",
),    faqItemEntry(
    "流畅",
    "对比、存储、详情和批量更新这版动了什么？",
    "这些页面算好的名单和文字现在记一份，退出再进不用重算：对比已选和权限差、存储分项、详情日期和介绍和版本历史、批量更新确认的大小和名单、GitHub 星标仓库、桌面小组件三行。名单、顺序、数字和文字都和以前一样，目录或状态变了会自动重算。",
),    faqItemEntry(
    "流畅",
    "收藏、记录分析和更新名单这版动了什么？",
    "收藏页的标签和分组计数、统计页下载记录分析、更新页分区和名单、搜索前三十、全功能清单的筛选分组，现在离开再回来直接读记好的，不再重新统计。名单、顺序、数字和以前一样，收藏、标签或记录变了会自动重算。",
),    faqItemEntry(
    "流畅",
    "目录分布、收藏分享和月报这版动了什么？",
    "这些页面算好的名单现在记一份，退出再进不用重算：目录分布九个维度的切片和最大值、收藏分享前二十、订阅作者前十二、为你推荐前十五、月报的分项和最大值。名单、顺序、数字和文字都和以前一样，目录或收藏变了会自动重算，展开全部还是看全部。",
),    faqItemEntry(
    "流畅",
    "各页前几条名单这版动了什么？",
    "离线包、收藏、订阅、月报、帮助问答等三十多处「先看前几条」的名单，现在按名单本身记一份，滑动和退出再进都不用重新截；名单变了会自动重算，看到的内容和顺序不变。",
),    faqItemEntry(
    "流畅",
    "星标、日期和许可证标签这版动了什么？",
    "星标数、发布日期、日期时间、许可证全名、月份名和耗时标签现在算过一次就记一份，列表滑动和反复进页面不用每行重新拼。日月标签改算术直出。文字和以前逐字一样，换时区会自动重算。",
),    faqItemEntry(
    "流畅",
    "引导页和各名单这版动了什么？",
    "首次引导的四页内容只建一次；首页、收藏、订阅、批量管理等三十多处名单按来源大小或上限预备好容量，不再边装边扩。看到的页数、名单、顺序和数字都不变，只是滑动和进页面更跟手。",
),    faqItemEntry(
    "流畅",
    "版本比较和超限拦截这版动了什么？",
    "版本号解析记一份，更新页反复比较不用每次重拆；目录、图片、接口的超限响应和下载超限都在写入前拦下，少占内存少写盘，看到的结果和提示不变。坏图在尺寸探测阶段出错也只显示占位，不会带崩页面。",
),    faqItemEntry(
    "流畅",
    "小标签改静态表这版动了什么？",
    "补零、更新年龄、评分星级、限速和保留天数预设、自动更新时段、百分比这些取值很少的标签，改成现成的表直接拿，不再每行现拼；下载重试说明也记一份。看到的文字和数字逐字不变。",
),    faqItemEntry(
    "安全",
    "备份和收藏导入这版动了什么？",
    "界面层备份导入的收藏、标签、忽略、订阅和批量选择名单，现在和数据层一样有扫描上限，粘贴超大内容不会卡住导入；收藏粘贴和短码拆分收满就停，不再先把全部片段切出来。目录变动和批量状态解析也加了上限，报错不再把超长坏内容整段显示。正常备份和收藏导入的结果、计数和提示都不变。",
),    faqItemEntry(
    "流畅",
    "网络重定向这版动了什么？",
    "目录抓取、下载、图片加载、图标预加载跟重定向时，地址只解析一次带着走，不再每一跳重解析两遍；目录抓取带不带缓存校验也提前算好。守卫、跳数上限和提示都不变，下载和图片结果不变。",
),    faqItemEntry(
    "流畅",
    "目录解析这版动了什么？",
    "版本号、历史版本这些重复很多的字符串现在同值只留一份，空字段共用一个空串，每个 App 的截图、历史、权限小表解析完会压紧，不再留预留空位。目录内容、顺序和文字都不变，只是常驻内存更省。",
),    faqItemEntry(
    "安全",
    "本地名单解析这版动了什么？",
    "收藏分组、保存的搜索、个人备注、首页板块和收件箱，本地读取和备份导入现在都有扫描上限：文件损坏或备份里塞满坏条目时，不再把整段坏条目扫完才返回，启动和导入不会被卡住。备份的 id 名单、下载记录和收藏导出也一样。正常名单远在上限内，读出的名单、顺序和计数都不变。",
),    faqItemEntry(
    "流畅",
    "读写缓冲这版动了什么？",
    "目录读取、下载、校验、图片和图标加载原先每次都新分配一块读写缓冲，现在每条线程复用同一块；目录的压缩缓存也换了大缓冲解压。限速、上限判断和提示都不变，下载和图片结果不变。",
),    faqItemEntry(
    "流畅",
    "下载进度和体积中位数这版动了什么？",
    "下载进度现在在源头合并：百分比没变、间隔不到 250 毫秒的块不再往界面推，百分比变化、下完和暂停恢复照旧立刻显示，速度和百分比算法不变。搜索建议的距离、健康体检和分类看板的体积中位数改用不装箱的数组算，结果逐条不变。",
),    faqItemEntry(
    "性能",
    "排序这版动了什么？",
    "十九处名单排序的比较规则改成只建一份、反复用：评分笔记、作者名单、分组、保存的搜索、个人备注、健康与推荐、流量与分布、订阅和分类榜单都算在内。比较的键一个没改，排出来的顺序和以前逐条一样，只是每次进页少拼一串临时对象。",
),    faqItemEntry(
    "性能",
    "名单滚动这版动了什么？",
    "目录 App、收藏分组、健康条目、推荐、分类看板等三十三个带名单字段的数据类标上了不可变：它们建好后从不原地修改，改动都是复制出新对象。界面框架以前把带名单字段的类一律当成会变的，上层一刷新整行就跟着重跑；现在传进来的还是同一个或内容一样的对象时，整行可以直接跳过。名单内容、顺序和数字都不变。",
),    faqItemEntry(
    "性能",
    "版本比较和日期标签这版动了什么？",
    "版本比较的解析缓存改存不装箱的整数数组，更新提示和排序的判定逐条不变。日期标签的年月日换算改打包进一个数、零分配，顺带修了非闰世纪年 3 月 1 日会被标成 2 月 29 日的毛病，真实日期标签不变。图片解码复用同一份解码选项，图标的修饰链记住不再每行重拼，长相不变。",
),    faqItemEntry(
    "性能",
    "页面边距这版动了什么？",
    "三十八处页面列表的内边距和四十七处十距纵排原先每次刷新都现拼一份，数值明明全是写死的。这一版五种边距和十距纵排各只建一份共享值，八十五处调用点改用共享值，滚动条淡入淡出的动画规格也各建一份复用。边距、间距和动画时长一个数字都没改，页面长相和名单顺序不变。",
),    faqItemEntry(
    "性能",
    "折叠展开和进度动画这版动了什么？",
    "全 App 的淡入淡出、展开收起过渡原先每次刷新都现建一份，参数明明全是默认值。这一版四种过渡各只建一份共享值，七十二处改用共享值；六处进度动画共用一份同参数的弹簧规格，首页骨架屏的脉冲规格也只建一份；三条滚动条的尺寸按密度算一次记住，不再每帧换算。动画时长、曲线、滚动条样子和页面长相都不变。",
),    faqItemEntry(
    "性能",
    "按钮形状和卡片颜色这版动了什么？",
    "样子和颜色都没动。以前每个按钮、每张卡片每次刷新都要现拼一份形状和颜色说明，现在按当前主题记一份共用，列表滚动少做很多重复活。",
),    faqItemEntry(
    "性能",
    "常用尺寸和边距这版动了什么？",
    "全 App 990 处写死常量的尺寸链（撑满宽度、固定高宽间隔、图标方尺寸、常用内边距）原先每次刷新都现拼一条。这一版每种常量只建一份共享值，全部调用点改用共享值，后面接的修饰照常叠加。每个尺寸数值都不改，页面间距、图标大小和卡片边距样子不变。",
),    faqItemEntry(
    "性能",
    "记住状态和剩余尺寸边距这版动了什么？",
    "全 App 124 处记住状态的固定写法（初始关、初始空对象、初始 0、初始空串，含可保存和按 App 记的）改走共用工厂，每处仍是各自独立的状态、初始值和保存行为不变。另有剩余 56 处重复的尺寸边距链各只建一份共享值，全部调用点改用共享值。开关、输入和页面间距样子不变，滚动更省力。",
),    faqItemEntry(
    "性能",
    "列表动画和尺寸链这版动了什么？",
    "全 App 35 处列表项的出现、消失和换位动画原先每次刷新都现建三份默认弹簧规格，这一版按官方默认参数各建一份共享规格，全部调用点改传共享规格，动画曲线和时长不变。剩余 22 处写死尺寸链（宽度/高度范围、撑满宽度加高度边距、圆形裁剪）每种只建一份共享值，14 处记住状态固定写法改走共用工厂，每处仍是各自独立的状态、恢复行为不变。页面样子不变，滚动更省力。",
),    faqItemEntry(
    "性能",
    "文字粗细和裁剪背景这版动了什么？",
    "样子都没动。全 App 117 处文字原先同时传主题样式和粗细，界面每次刷新都把粗细合并进一份新样式；这一版按主题排版预先合并只建一份，字号、行高和粗细逐条不变。37 处裁剪和 24 处背景修饰改按形状和颜色缓存一份共享，圆角和背景色不变，滚动少做重复活。",
),    faqItemEntry(
    "性能",
    "链式尺寸边距和卡片颜色这版动了什么？",
    "样子都没动。链式重复的尺寸边距修饰 99 处（26 种常量）原先每次刷新都现建修饰元素，这一版每种常量只建一份共享值再接上链，每个尺寸数值不变。剩余 13 处卡片颜色改走按主题配色缓存的共用入口，没传的颜色仍走官方默认值，卡片底色和字色逐条不变，滚动少做重复活。",
),    faqItemEntry(
    "性能",
    "按钮芯片这些颜色这版动了什么？",
    "样子都没动。全 App 369 处按钮、芯片、开关、勾选框、单选钮、输入框和顶栏原先每次刷新都按当前主题现建一份默认颜色，这一版每种组件按主题只建一份缓存颜色，用的还是官方默认那套颜色，选中、禁用时的颜色也逐条不变，换主题会自动重建。滚动少做重复活。",
),    faqItemEntry(
    "性能",
    "卡片按钮芯片的边框和阴影这版动了什么？",
    "全 App 187 处卡片、按钮和芯片以前每次重组都现建一份阴影高度对象，137 处芯片和描边按钮的边框也是现建。现在阴影高度各只建一份共用，边框按主题和启用/选中状态记一份，边框粗细颜色和阴影数值逐条不变，样子完全一样，滚动更省力。",
),    faqItemEntry(
    "性能",
    "按钮内边距和底栏颜色这版动了什么？",
    "样子都没动。全 App 254 处按钮原先每次刷新都现算一份内边距，这一版只建一份共享，按钮高度和文字位置不变。底部导航 4 处常驻项的颜色改按主题只建一份缓存，选中样子不变。滚动少做重复活。",
),    faqItemEntry(
    "外观",
    "芯片和图标按钮按下时形状会变了？",
    "这是官方 Material 3 的形状变形，按钮早就有了，这一版给全 App 56 处筛选/输入芯片和 28 处图标按钮也补上：按下或选中时圆角会顺滑地变一下，松开恢复。静止时的样子、颜色、边框和阴影都没动，名单和文字也一样。形状只建一份共享，滚动更省力。",
),    faqItemEntry(
    "性能",
    "弹窗和进度条这版动了什么？",
    "样子都没动。全 App 28 处弹窗原先每次刷新都现读默认形状颜色、现建弹窗属性，这一版改成按主题只记一份共用，圆角底色不变。13 处进度条、8 处顶栏和底栏的默认颜色边距也一样收成一份，滚动少做重复活。",
),    faqItemEntry(
    "性能",
    "最后一批写死尺寸这版动了什么？",
    "样子都没动。全 App 还剩 58 处写死的内边距、尺寸和撑满原先每次刷新都现建，这版全部改用共享的一份，包括每个列表卡片。间距和大小逐条不变，滚动少做重复活。",
),    faqItemEntry(
    "性能",
    "主题颜色字形这版动了什么？",
    "样子都没动。全 App 624 处主题颜色、字号和圆角原先每处每次刷新都现读主题表，这一版改成按主题只记一份共用，颜色字号圆角逐条不变。主界面的内容边距也补上官方默认值，滚动少做重复活。",
),    faqItemEntry(
    "性能",
    "离线目录这版瘦了多少？",
    "包内离线目录原先是整份拷贝，3130 个 App 时约 21MB，里面大半是 App 用不上的内部报表和字段。这一版只留 App 真正读的内容并压紧，降到约 6MB，安装包小约 0.76MB，断网打开解析也更快。目录条数和内容逐条不变，线上更新照常读完整版。",
),    faqItemEntry(
    "性能",
    "这一版滚动为什么更顺？",
    "全 App 119 处横竖排的占位权重原先每次刷新都现建一份对象，77 处文字的字形和字重分开传、每次刷新现合并。这一版权重按数值只建一份全 App 共用，字重折进共享字形，排版占比和字号字重逐条不变，滚动时少做很多无用功。顺手删掉没人用的旧函数和 import，功能不变。",
),    faqItemEntry(
    "性能",
    "列表滑动这版动了什么？",
    "全部列表的二百余处单项（标题、空状态、卡片）原先没标类型，和 App 行共用一个复用池，滑动时不同样子的格子互相顶替重画。这一版每处用自己的键标上类型，各归各的池，滑动更顺。关于页的版本历程表也改成只建一份。内容、顺序和样子逐条不变。",
),    faqItemEntry(
    "目录与下载",
    "离线目录为什么又变小了？",
    "v10.67.0 起包内离线目录不再重复存解析器本来就有默认值的字段，网址共用前缀和常用权限名只存一份记号、打开时还原，条数和内容不变，断网首次打开更快。",
),    faqItemEntry(
    "性能",
    "主题颜色字形这版又动了什么？",
    "上一轮把单行写的主题颜色、字形、圆角收成只记一份，多行写的约 391 处漏了，每次刷新仍逐处现读。这一版全部补走同一套共享入口，图标占位配色、信息标签边框和分享卡颜色也只记一份。颜色、字号、圆角和样子逐条不变，换主题照常自动切换。",
),    faqItemEntry(
    "性能",
    "界面组合这版动了什么？",
    "八十余处界面原先每次刷新都把两个共享尺寸或边距现拼成一个组合（比如全宽加内边距），共享尺寸接圆角裁剪的也现拼。这一版每对预先拼好只建一份，裁剪组合按主题缓存，刷新和滑动时少做重复拼装。边距、高度、圆角和样子逐处不变。",
),    faqItemEntry(
    "目录",
    "离线目录第三次瘦身瘦了什么？",
    "v10.70.0 把包内离线目录同步到 3130 个并第三次瘦身：截图、图标和来源网址里重复的包名只存记号、打开时还原，分类和许可证只存一份名单。目录内容和链接都不变，断网打开更快，安装包更小。",
),    faqItemEntry(
    "性能",
    "这一版排序和星标数字有什么变化？",
    "v10.71.0 目录 3130 个不变。收藏、已装、订阅、下载队列、存储占用、许可证和更新列表的排序规则改成只记一份共享比较器，顺序逐条不变；一万以下的星标数字走同一个标签缓存；分享、导出和通知的大段文字预先留好位置。样子和文字都不变，只是少做重复活。",
),    faqItemEntry(
    "性能",
    "这一版图标为什么更快？",
    "全 App 的图标只读一份共享，不再每次刷新现取；样子不变。",
),    faqItemEntry(
    "目录",
    "离线目录第四次瘦身后内容会变吗？",
    "v10.73.0 把包内离线目录同步到 3130 个并第四次瘦身：大多数条目相同的健康分、来源只存一份默认值，常见作者只存一份名单，连号截图只存张数，版本历史改紧凑记法。目录内容、截图和链接都不变，断网打开更快，安装包更小。",
),    faqItemEntry(
    "性能",
    "日历和数字状态共用后统计会变吗？",
    "v10.74.0 把流量与月份统计、自动更新时间窗、下载计划时段判断原先每次现建的日历改成每线程共用一份（每次使用前重新盖时区和时刻），计数、字号档位、截图缩放改用不装箱的数字状态，设置备份导出按名单预留位置。目录 3130 个不变，统计数字、时段判断和导出文字都不变，只是少做重复活。",
),    faqItemEntry(
    "性能",
    "这一版页面为什么更顺？",
    "全 App 的数据都标成了只读，页面刷新时没变的内容直接跳过，不再逐项比对；样子和文字不变。",
),    faqItemEntry(
    "目录",
    "为什么安装包又小了一点？",
    "离线目录第五次瘦身：安装包信息和来源改成数组、同一 App 的截图共用路径只存一份、常用权限名更多改成编号。目录内容、截图、历史和下载地址一个没变，断网打开照旧能看全。",
),    faqItemEntry(
    "性能",
    "导出和备份为什么快了一点？",
    "这一版把收藏分组、保存搜索、订阅、月报等三十余处导出和保存改成按条数一次预留好位置，不再逐条塞进默认大小的数组反复扩容；导出的文字和以前逐字一样，条数多时更省内存。各页面的开关状态也统一走共享入口，初始状态和重置时机不变。",
),    faqItemEntry(
    "性能",
    "名单和分组为什么打开快了一点？",
    "这一版把全 App 约一百九十处名单、集合和对照表改成按来源条数一次预留好位置，不再从默认小容量逐条塞入反复扩容；来源是整个目录时封顶预留，不白占内存。名单里装的条目、顺序和去重结果和以前逐条一样。",
),    faqItemEntry(
    "目录",
    "这一版安装包为什么小了一点？",
    "很多 App 的安装包名、下载地址和日期本来就能从已有信息推出，这一版不再重复存，断网打开看到的目录和以前一模一样。",
),    faqItemEntry(
    "开始使用",
    "这一版按钮、弹窗和进度条的样子变了吗？",
    "没变。这一版只是把全 App 按钮、芯片、卡片、弹窗和进度条共用的那套颜色、形状、边距收进共享入口，几百处调用不再各写一份；每个按钮点下去做什么、弹窗写什么、进度条走多快，都和上一版一模一样，页面照旧能滑到底。",
    "打开我的", SharedV20ActionTabMy,
),    faqItemEntry(
    "目录",
    "这一版安装包为什么又小了一点？",
    "很多图标地址、权限名和历史空位本来就能从已有信息推出或只存一份，这一版不再重复存，断网打开看到的目录和以前一模一样。",
    "打开我的", SharedV20ActionTabMy,
),    faqItemEntry(
    "性能",
    "这一版为什么说打开和导出都更顺一点？",
    "全 App 四百多处小活改走更直接的写法：拼导出文字、算名单大小、切网址、转小写都不再绕一圈，看到的内容和以前逐字一样。",
    "打开我的", SharedV20ActionTabMy,
),    faqItemEntry(
    "性能",
    "这一版为什么说各页滑动更顺一点？",
    "全 App 八百多处文字、图标、居中行和开关勾选等共用参数收进共享入口，每次刷新少重复写同一份规格；看到的字号、颜色和样子和以前逐条一样。",
    "打开我的", SharedV20ActionTabMy,
),    faqItemEntry(
    "目录",
    "目录为什么一下子找得更快了？",
    "找新 App 的网撒得更宽了：星标门槛放宽、每轮多搜几页多换几个角落，但许可证、官方安装包和新鲜度这些硬门槛一条没松，进目录的照旧是正经开源 App。",
    "打开我的", SharedV20ActionTabMy,
),    faqItemEntry(
    "性能",
    "这一版为什么说各页排版更轻一点？",
    "全 App 六百多处空白间距和整页排版收进共享入口，每处不再重复写同一份尺寸，间距边距和以前逐条一样，页面样子不变。",
    "打开我的", SharedV20ActionTabMy,
),    faqItemEntry(
    "性能",
    "这一版为什么说标签排和整页列表更轻一点？",
    "全 App 一百多处标签流式排版、整页列表、淡入展开和加载圈的共用参数收进共享入口，每处不再重复写同一份规格；间距、边距、动效和样子与以前逐条一样。",
    "打开我的", SharedV20ActionTabMy,
),    faqItemEntry(
    "目录",
    "离线目录为什么一下多了上百个 App？",
    "在线目录已经涨到三千二百多个，这一版把包内离线目录同步到最新，断网打开也能看全；爬虫同时撒网更宽，继续向 6500 个推进。",
    "打开我的", SharedV20ActionTabMy,
),    faqItemEntry(
    "性能",
    "这一版为什么说全 App 更轻一点？",
    "全 App 七百多处重复写的取当前时间、记住状态、启动副作用、列表条目动画和目录数据读取收进共享入口，每处不再重复写同一份写法；状态、动效、数据和样子与以前逐条一样。",
    "打开我的", SharedV20ActionTabMy,
),    faqItemEntry(
    "性能",
    "这一版为什么说带修饰的排版更轻一点？",
    "全 App 一百四十多处带各自修饰的列、行、标签排、整页列表、带说明的图标和几种文字样式，共用参数收进共享入口，每处不再重复写同一份规格；间距、对齐、粗细和样子与以前逐条一样。",
    "打开我的", SharedV20ActionTabMy,
),    faqItemEntry(
    "账号",
    "GitHub 登录时网络抖了一下会怎样？",
    "验证码还有效时不会作废：页面会写明是超时、域名解析不到还是连接被中断，并自动继续等 GitHub 确认，网络恢复就接着完成登录，不用重新输验证码。只有验证码过期、你在 GitHub 上拒绝、或 GitHub 明确报错时才要重新获取，并会写清具体原因。",
    "打开我的", SharedV20ActionTabMy,
),    faqItemEntry(
    "性能",
    "这一版为什么说数据和状态更轻一点？",
    "全 App 近千处重复写的数据写入、长度读取、转文字、JSON 与文件构造、状态创建和协程切换收进共享入口，每处不再重复写同一份写法；数据、状态、时机和样子与以前逐条一样。",
    "打开我的", SharedV20ActionTabMy,
),    faqItemEntry(
    "性能",
    "这一版为什么说页面规格更轻一点？",
    "全 App 两百七十多处重复写的主题配色、形状与字阶取值、文字溢出与字重、按钮角色与居中对齐、提示气泡、分享意图、链接解析、随机编号、浮点动画和列表状态收进共享入口，每处不再重复写同一份规格；颜色、文字、时机和样子与以前逐条一样。",
    "打开我的", SharedV20ActionTabMy,
),    faqItemEntry(
    "性能",
    "这一版为什么说普通文字和排版更轻一点？",
    "全 App 五百四十多处普通文字、只带修饰的列与盒子、居中盒子、整套规格的按钮、底栏条目、带说明图标、角标和空白间隔，共用规格收进共享入口，每处不再重复写同一份规格；文字、间距、对齐、颜色和样子与以前逐条一样。",
    "打开我的", SharedV20ActionTabMy,
),    faqItemEntry(
    "性能",
    "这一版为什么说名单和设置读写更轻一点？",
    "全 App 千余处重复写的名单增删清空、文字拼接、本地设置读写、目录数据读取和数字转换收进共享入口，每处不再重复写同一份写法；名单顺序、设置值、目录内容和样子与以前逐条一样。",
    "打开我的", SharedV20ActionTabMy,
),    faqItemEntry(
    "性能",
    "这一版为什么说底层写法更轻一点？",
    "全 App 四百七十多处重复写的平台常量、文件与网络读写、字符判断、分享与系统服务等底层写法收进共享入口，每处不再重复写同一份；数值、文字、时机和样子与以前逐条一样，目录也同步到最新。",
    "打开我的", SharedV20ActionTabMy,
),    faqItemEntry(
    "性能",
    "这一版为什么说页面跳转和震动写法更轻一点？",
    "全 App 八百一十多处重复写的页面与功能标记、轻震动、系统版本判断和计时等写法收进共享入口，每处不再重复写同一份；去哪个页面、震多轻、判断结果和样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    faqItemEntry(
    "性能",
    "这一版为什么说数个数和量长度更轻一点？",
    "全 App 一千二百多处重复写的数名单个数、量文字长度和遍历位置写法收进共享入口，每处不再重复写同一份；数出来的个数、长度、顺序和样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    faqItemEntry(
    "性能",
    "这一版为什么说尺寸和点击写法更轻一点？",
    "全 App 七百多处重复写的尺寸单位、修饰拼接、内边距、高宽与点击、成对数据取前后、文字拼接和加锁写法收进共享入口，每处不再重复写同一份；尺寸、间距、点击范围、文字和样子与以前逐条一样，目录也同步到最新。",
    "打开我的", V20Action.TAB_MY,
),    faqItemEntry(
    "性能",
    "这一版为什么说名单和跳转写法更轻一点？",
    "全 App 六百一十处重复写的名单、集合、三元组、报错、跳转、网址和日期格式等新建写法收进共享入口，每处不再重复写同一份；名单内容、报错文字、跳去哪里和样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    faqItemEntry(
    "性能",
    "这一版为什么说建名单和查表更轻一点？",
    "全 App 四百多处重复写的建名单、建表、取键值和颜色尺寸写法收进共享入口，每处不再重复写同一份；名单内容、顺序、数字和样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版为什么说问答和行组件更轻一点？",
    "全 App 六百四十多处重复写的问答条目、分节标题、菜单行、空状态、子页顶栏、App 行、统计行、开关行、内容切换、状态保存与卡片徽标按钮图标写法收进共享入口，每处不再重复写同一份；问答内容、名单、顺序和样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版为什么说列表和文字更轻一点？",
    "全 App 近六百处重复写的列表条目、文字、下载状态和修饰写法收进共享入口，每处不再重复写同一份；名单内容、顺序、数字和样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版为什么说文字、按钮和间隔更轻一点？",
    "全 App 两千三百多处重复写的自家文字、图标、行列、按钮、卡片、芯片、弹窗、输入框、进度、开关和间隔写法收进共享入口，每处不再重复写同一份；名单内容、顺序、数字和样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版为什么说颜色、形状和数字格式更轻一点？",
    "全 App 一千一百多处重复写的颜色、形状、边框、配色、文字样式、修饰、状态保存和大小日期星标格式写法收进共享入口，每处不再重复写同一份；名单内容、顺序、数字和样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版为什么说建数据和页面小件更轻一点？",
    "全 App 四百八十多处重复写的建数据、各页小组件和数据处理写法收进共享入口，每处不再重复写同一份；名单内容、顺序、数字和样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版为什么说列表、滚动条和主题写法更轻一点？",
    "全 App 五百一十多处重复写的列表权重、可见滚动条、主题颜色样式形状缓存、顶栏、安装按钮和状态保存写法收进共享入口，每处不再重复写同一份；名单内容、顺序、数字和样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版为什么说状态、收藏和下载的调用更轻一点？",
    "全 App 一千多处重复写的状态、收藏、下载记录等商店调用写法收进共享入口，每处不再重复写同一份；名单内容、顺序、数字和样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版为什么说商店内部的调用更轻一点？",
    "全 App 四百八十多处商店内部互相调用、分类来源判断和主题缓存等重复写法收进共享入口，每处不再重复写同一份；名单内容、顺序、数字和样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版为什么说界面写法和离线目录更轻一点？",
    "全 App 一千七百多处重复写的界面直达写法收进共享入口；包内离线目录同步到最新 3457 个，长字段名在包内改短写法存、打开时自动还原，名单内容、顺序、数字和样子与以前逐条一样，断网也能看全。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版为什么说目录和下载的内部调用更轻一点？",
    "数据层六千三百多处集合、文字、JSON、时间与文件等重复写法收进共享入口，每处不再重复写同一份；目录名单、顺序、数字和样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版为什么说内部调用和离线目录更轻一点？",
    "以前因同名分在两处而没收的三组写法这一版收进共享入口，一千二百多处只写一份；包内离线目录新增第九轮瘦身，重复的链接与更新说明套话在包内短写、打开时自动还原，名单内容、顺序、数字和样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版为什么说内部调用又轻了一层？",
    "以前因内联、尾随写法和带类型参数而没收的一千五百多处内部调用这一版收进共享入口，只写一份；包内离线目录同步到最新并继续多轮瘦身，名单内容、顺序、数字和样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版为什么说剩下的内部写法也收齐了？",
    "以前因混合重载、默认值位置和单行写法而没收的两百多处内部调用这一版收进共享入口，只写一份；包内离线目录同步到最新并继续多轮瘦身，名单内容、顺序、数字和样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版为什么说重复的内部写法又少了两份？",
    "以前有两份一模一样的文件遍历和收藏分组写法，这一版各合并成一份共享入口，全参数的列、盒与按钮写法也收齐；包内离线目录同步到最新并做第十轮瘦身，名单内容、顺序、数字和样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版为什么说内部转发写法少了一整层？",
    "以前五百多对内部写法都是先转一手再干活，这一版把多余的一层转发整层去掉、直接干活，裸列行写法也收齐；包内离线目录同步到最新并做第十一轮瘦身，名单内容、顺序、数字和样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版离线目录又瘦了多少？",
    "包内离线目录同步到最新并做第十二轮瘦身，上一轮短写说明的还原也补齐，断网打开说明文字完整，名单内容、顺序、数字和样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版目录发现为什么又扩了？",
    "发现新 App 的网又撒大了一圈：星标门槛更低、每轮多搜多查、角落更多，目录继续向 6500 个推进；同时清掉一百多处没用的引用，名单内容、顺序、数字和样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版为什么说内部调用更轻一点？",
    "数据层三百多处只转一手的内部写法改成直接展开，少绕一层调用；名单内容、顺序、数字和样子与以前逐条一样，目录继续向 6500 个推进。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版自动发现和内部调用有什么变化？",
    "自动发现放宽星标门槛并扩大每轮查询与检查量，界面层剩余只转一手的内部写法改成直接展开；名单内容、顺序、数字和样子与以前逐条一样，目录继续向 6500 个推进。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版离线目录和自动发现有什么变化？",
    "包内离线目录再瘦一轮、说明文字完整还原，自动发现放宽星标门槛并扩大每轮查询与检查量；名单内容、顺序、数字和样子与以前逐条一样，目录继续向 6500 个推进。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版内部调用为什么又轻了一点？",
    "几百处只转一手的内部写法改成直接展开，少绕一层调用；名单内容、顺序、数字和样子与以前逐条一样，目录继续向 6500 个推进。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "目录为什么还没到 6500 个？",
    "爬虫每 15 分钟自动发现一轮，这一版又放宽了星标门槛、加了新的搜索角落，每轮能查、能收的也更多；只收许可证和包名过关的，宁缺毋滥，所以是稳步往 6500 个涨。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版自动发现和离线目录有什么变化？",
    "自动发现薄分类查询真正填满每轮名额、扩大查询与检查量，包内离线目录再瘦一轮、说明文字完整还原；名单内容、顺序、数字和样子与以前逐条一样，目录继续向 6500 个推进。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版内部小写法为什么又轻了一点？",
    "两百多处内部小函数改成直接展开、少绕一层调用；名单内容、顺序、数字和样子与以前逐条一样，目录继续向 6500 个推进。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "目录为什么又加快向 6500 个推进了？",
    "自动发现的星标门槛降到 15、每轮查询和检查上限再扩，薄分类角落也加了；硬门槛不变，名单样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "目录向 6500 个推进又提速了吗？",
    "自动发现的星标门槛降到 12、每轮查询和检查上限再扩，薄分类角落也加了；硬门槛不变，名单样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版离线目录为什么又小了一点？",
    "包内离线目录做了第十八轮瘦身、内部小函数再少绕一层；名单内容、顺序、数字和样子与以前逐条一样，目录继续向 6500 个推进。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "目录向 6500 个推进的速度又快了吗？",
    "自动发现的星标门槛降到 10、每轮查询和检查上限再扩，薄分类角落也加了；硬门槛不变，名单样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "目录为什么有一阵子没涨？",
    "查到了：搜索翻页翻过了官方接口能给的范围，那几轮等于白查。这一版修好了，硬门槛不变，名单样子逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版为什么又瘦了一点？",
    "包内离线目录做了第二十一轮瘦身、一批小函数改成直接展开少绕一层；名单内容、顺序、数字和样子与以前逐条一样，目录继续向 6500 个推进。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "目录接下来会涨得快一点吗？",
    "查到了：搜索翻页翻过头、整轮白查，加上目录刷新占着队把发现堵住。这一版把翻页、限速和排队都修了，发现恢复全速，目录继续向 6500 个推进。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版内部又改了什么？",
    "包内离线目录做了第二十三轮瘦身、一批带分支的小函数改成直接展开少绕一层；名单内容、顺序、数字和样子与以前逐条一样，目录继续向 6500 个推进。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "为什么又发一版内部精简？",
    "包内离线目录做了第二十四轮瘦身、一批带分支的小函数改成直接展开少绕一层；名单内容、顺序、数字和样子与以前逐条一样，目录继续向 6500 个推进。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "目录现在有多少个了？",
    "目录还在全力自动发现、向 6500 个推进；包内离线目录做了第二十五轮瘦身、一批带分支的小函数改成直接展开少绕一层；名单内容、顺序、数字和样子与以前逐条一样，目录继续向 6500 个推进。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录为什么还要继续瘦身？",
    "目录还在全力自动发现、向 6500 个推进；包内离线目录做了第二十六轮瘦身、一批带分支的小函数改成直接展开少绕一层；名单内容、顺序、数字和样子与以前逐条一样，目录继续向 6500 个推进。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "为什么每一版都说样子不变？",
    "因为这一版只做内部精简：目录还在全力自动发现、向 6500 个推进；包内离线目录做了第二十七轮瘦身；名单内容、顺序、数字和样子与以前逐条一样，目录继续向 6500 个推进。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "目录为什么涨得慢？",
    "这一版修了发现新 App 时翻到空页就停的问题，目录继续全力自动发现、向 6500 个推进；包内离线目录做了第二十八轮瘦身、一批带分支的小函数改成直接展开少绕一层；名单内容、顺序、数字和样子与以前逐条一样，目录继续向 6500 个推进。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "包为什么没有变大？",
    "目录还在全力自动发现、向 6500 个推进；包内离线目录做了第二十九轮瘦身，只在本文件用的声明收成私有；名单内容、顺序、数字和样子与以前逐条一样，目录继续向 6500 个推进。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录展开为什么少绕路了？",
    "目录还在全力自动发现、向 6500 个推进；包内离线目录做了第三十轮瘦身，展开时先看有没有标记、没有就跳过整轮替换，一批集合大小和判空小函数直接展开；名单内容、顺序、数字和样子与以前逐条一样，目录继续向 6500 个推进。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "目录会一直涨到 6500 个吗？",
    "会一直自动发现、向 6500 个推进：发现翻空页的问题修好后，最新一轮已查到一千多个候选、新增两百多个；包内离线目录做了第三十一轮瘦身，名单内容、顺序、数字和样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "只在本文件用的东西为什么收起来了？",
    "目录还在全力自动发现、向 6500 个推进；包内离线目录做了第三十二轮瘦身，只在本文件里用的页面组件和成员收成私有，打包时更容易去掉没用的部分；名单内容、顺序、数字和样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "写死的数字为什么不再标类型了？",
    "目录还在全力自动发现、向 6500 个推进；包内离线目录做了第三十三轮瘦身，伴生和嵌套里只在本文件用的成员收成私有，写死的数字、文字不再重复标类型，读设置时和默认值一样的项不再重复写默认值；名单内容、顺序、数字和样子与以前逐条一样。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "新 App 是怎么被发现的？",
    "自动发现会定期去 GitHub 和 F-Droid 找新的开源 App，查许可证、更新时间和官方下载地址，都过关才收进目录，向 6500 个推进；包内离线目录做了第三十四轮瘦身，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "只在应用内用的东西为什么收起来了？",
    "目录还在全力自动发现、向 6500 个推进；包内离线目录做了第三十五轮瘦身，只在应用内用的顶层和成员声明收成内部可见，打包时更容易去掉没用的部分；名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "数据类为什么也收起来了？",
    "目录还在全力自动发现、向 6500 个推进；包内离线目录做了第三十六轮瘦身，只在应用内用的类和对象收成内部可见，只在本文件用的声明收成私有，打包时更容易去掉没用的部分；名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "目录刷新要多久？",
    "新发现的 App 会先进入候选，再逐个核对许可证和官方下载地址，整轮核对完才刷新进目录，所以条数是成批涨的；目录向 6500 个推进，包内离线目录做了第三十七轮瘦身，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "只在本文件用的类型为什么收起来了？",
    "目录还在全力自动发现、向 6500 个推进；包内离线目录做了第三十八轮瘦身，只在本文件里用的类型和成员收成私有，打包时更容易去掉没用的部分；名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "为什么有的类型标注不见了？",
    "目录还在全力自动发现、向 6500 个推进；包内离线目录做了第三十九轮瘦身，能从初值直接看出来的冗余类型标注清掉了，只在应用内用的声明也再收窄一轮；名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录为什么要瘦身？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "包内目录为什么越装越小？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。能从初值直接看出来的冗余类型标注也再清一轮，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "类型标注为什么又清了一轮？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。能从初值直接看出来的冗余类型标注也再清一轮，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "全限定名缩短会不会改样子？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。代码里写全的长类型名也缩短成短名，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "参数名为什么省掉了？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。调用时重复写的参数名也省掉了一批，传的值和顺序逐个不变，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "多余的 this 为什么清掉了？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。能省的多余 this 也清掉了一批，调用的还是同一个方法，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "文字拼接为什么换成模板？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。界面文字的拼接也换成模板写法，显示的文字逐字不变，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "单字符为什么不用字符串了？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。只找一个字符的地方也换成字符写法，判定结果逐条不变，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "同名参数为什么省了名字？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。调用处和参数同名的重复名字也省掉了，传的值逐个不变，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "目录为什么一下多了几百个？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。自动发现攒下的新 App 这一轮全部核完入了目录，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "没用上的异常为什么改成下划线？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。出错时没用上的异常参数改成下划线，处理方式逐条不变，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),
    FaqItem(
    "性能",
    "行尾多余的逗号为什么去掉？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。参数表行尾多余的逗号也去掉了，传的值逐个不变，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY
),    FaqItem(
    "性能",
    "文字模板的花括号为什么省了？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。文字模板里多余的花括号也省掉了，显示的文字逐字不变，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY
),    FaqItem(
    "性能",
    "发现新应用的搜索词为什么又多了？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。找新应用的搜索词也扩了一圈，能找到的开源应用更多，收录门槛一条没放宽，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "图标和间距的类型说明为什么省了？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。图标和间距那些一眼能看出的类型说明也省掉了，类型还是原来那个，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "找新应用的搜索词为什么又扩了一圈？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。找新应用的搜索词也又扩了一圈，能找到的开源应用更多，收录门槛一条没放宽，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "找新应用的搜索词为什么第三次扩圈？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。找新应用的搜索词第三次扩圈，能找到的开源应用更多，收录门槛一条没放宽，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录打开为什么更快了？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把最近十三轮短标记的还原改成一趟扫完，打开离线目录更快，收录门槛一条没放宽，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录打开为什么又更快了？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把再往前十三轮短标记的还原也改成一趟扫完，打开离线目录又更快，收录门槛一条没放宽，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录打开为什么还更快了？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把更早十三轮短标记的还原也改成一趟扫完，打开离线目录还更快，收录门槛一条没放宽，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "找新应用的搜索词为什么第四次扩圈？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。找新应用的搜索词第四次扩圈，能找到的开源应用更多，收录门槛一条没放宽，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录打开还能再快吗？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把最早九轮短标记的还原也改成一趟扫完，打开离线目录还更快，收录门槛一条没放宽，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "找新应用的搜索词为什么第五次扩圈？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。找新应用的搜索词第五次扩圈，能找到的开源应用更多，收录门槛一条没放宽，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "找新应用的搜索词为什么第六次扩圈？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。找新应用的搜索词第六次扩圈，能找到的开源应用更多，收录门槛一条没放宽，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录的短标记还原为什么又快了一点？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中六轮短标记改成一趟扫完就还原，不用一轮轮反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "找新应用的搜索词为什么第七次扩圈？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。找新应用的搜索词第七次扩圈，能找到的开源应用更多，收录门槛一条没放宽，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "找新应用的搜索词为什么第八次扩圈？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。找新应用的搜索词第八次扩圈，能找到的开源应用更多，收录门槛一条没放宽，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "为什么离线目录打开又快了一点？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中三轮短标记改成一趟扫完就还原，不用一轮轮反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "找新应用的搜索词为什么第九次扩圈？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。找新应用的搜索词第九次扩圈，能找到的开源应用更多，收录门槛一条没放宽，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "找新应用的搜索词为什么第十次扩圈？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。找新应用的搜索词第十次扩圈，能找到的开源应用更多，收录门槛一条没放宽，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "找新应用的搜索词为什么第十一次扩圈？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。找新应用的搜索词第十一次扩圈，能找到的开源应用更多，收录门槛一条没放宽，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "找新应用的搜索词为什么第十二次扩圈？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。找新应用的搜索词第十二次扩圈，能找到的开源应用更多，收录门槛一条没放宽，目录向 6500 个推进，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录打开速度为什么又快了？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中三轮短标记改成一趟扫完就还原，不用一轮轮反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录为什么又快了一点？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中三轮短标记改成一趟扫完就还原，不用一轮轮反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "目录为什么又变大了？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把自动发现的搜索词又扩了一圈，能找到的开源 App 更多，收录门槛不变，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录打开为什么更顺了？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中两轮短标记改成一趟扫完就还原，不用一轮轮反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),
    FaqItem(
    "性能",
    "安装包为什么一下小了这么多？",
    "之前为修进店崩溃，临时关掉了代码压缩，包涨到约 56MB。崩溃根源是几个小工具函数互相无限调用，已经删掉并加了构建检查，任何这类循环都会让构建失败。这一版安全重开代码与资源压缩（仍不开那项优化），包降到约 9MB，样子、名单和目录逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版离线目录展开为什么更顺了？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "找新应用的搜索词为什么第十四次扩圈？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把自动发现的搜索词又扩了一圈，能找到的开源 App 更多，收录门槛不变，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录展开为什么又顺了一点？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版打开离线目录为什么更利落？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录打开为什么又快了一点？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "这一版离线目录还原为什么更省劲？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录还原为什么更利落了？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录展开为什么更利落了？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录还原为什么又快了一点？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录还原为什么又利落了一点？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录为什么又小了一圈？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录打开为什么更省劲了？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录还原为什么又轻了一点？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录为什么能装下更多了？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录为什么越打开越快了？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "包内目录还原为什么更省劲了？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录打开为什么又轻快了一点？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录为什么又瘦了一点？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "包内目录这一版为什么又小了一圈？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录还原为什么更省力了？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录这一版为什么又紧凑了一点？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录这一版为什么又轻了一点？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录打开时为什么少绕了一圈？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "自动发现为什么不再原地打转？",
    "自动发现每半小时跑一轮，以前有一轮会把上一轮找过的地方原样再找一遍，查到的都是已经收录或刚被拦下的；现在每一轮都换一个新角落找，能过收录门槛的排在前面先查，目录刷新也不会再被新一轮派发挤掉取消，收录门槛一条没降，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百零一轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百零一轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百零二轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百零二轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百零三轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百零三轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百零四轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百零四轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "自动发现为什么不再只查一页就停？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百零五轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百零六轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百零六轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百零七轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百零七轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百零八轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百零八轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百零九轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百零九轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百一十轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百一十轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百一十一轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百一十一轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百一十二轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百一十二轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百一十三轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百一十三轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百一十四轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百一十四轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百一十五轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百一十五轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百一十六轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百一十六轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百一十七轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百一十七轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百一十八轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百一十八轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百一十九轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百一十九轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百二十轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百二十轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百二十一轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百二十一轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百二十二轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百二十二轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百二十三轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百二十三轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百二十四轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百二十四轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百二十五轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百二十五轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百二十六轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百二十六轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百二十七轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百二十七轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百二十八轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百二十八轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百二十九轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百二十九轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百三十轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百三十轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百三十一轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百三十一轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百三十二轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百三十二轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百三十三轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百三十三轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百三十四轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百三十四轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录结构瘦身重新同步是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版把几个小数字字段并进一个短标记里，省下的地方正好把包内离线目录重新同步到最新在线目录，还做了第一百三十五轮瘦身，并把其中一轮短标记改成一趟扫完就还原，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "性能",
    "离线目录第一百三十六轮瘦身是什么意思？",
    "包内带着一份离线目录，断网也能看全；说明文字里重复出现的词用短标记代替，打开时再还原成原文，包就小一些。这一版是第一百三十六轮，还把其中一轮短标记改成一趟扫完就还原，不用反复扫，打开更快，名单和样子逐条不变。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "首页",
    "首页为什么多了「新收录」？",
    "目录一直在长新 App，以前「新收录」默认藏着，要去排首页区块手动打开才看得见。这一版把它放进默认首页，排在精选大卡后面，标题带最近收录的个数，每行下面有新收录的日期。日期是这台手机见到新目录时记下的真实时间；还没记到新收录时这一区不显示。不想看的话，去排首页区块关掉就行，关掉后不会再自动打开。详情页的截图也提前到介绍前面了，先看长什么样再读介绍，标题带截图张数。",
    "打开我的", V20Action.TAB_MY,
),    FaqItem(
    "开始使用",
    "展开全部为什么在名单上面也有一个？",
    "分类页先露前二十个、搜索先露前三十个，免得一打开就滑个没完；以前「展开全部」只在名单最底部，得滑过整整一页大卡才找得到。现在名单顶部也有同一个按钮，点一下就展开全部，底部那个还留着，展开后滑到底也能收起。名单顺序和个数都不变。",
    "打开分类", SharedV20ActionTabCategory,
),    FaqItem(
    "开始使用",
    "详情页分区标题后面的数字是什么意思？",
    "那是下面这一区真实的条数：权限几项、版本历史几条、同一作者几个，滑到标题就知道下面有多少，不用一行行数。同类推荐标题写的是目录里相符的总数，下面只列评分最高的 24 个、先露 4 个，标题下面会写清其余几个没列进来。权限数和下面列的是同一份，装了的按已装版算，没装的按目录里记的算。名单顺序和内容都不变。",
    "打开分类", SharedV20ActionTabCategory,
),    FaqItem(
    "开始使用",
    "首页分类标题后面的数字、名单上面的展开按钮是什么意思？",
    "数字是这个分类在目录里真实的总数，标题上直接看清。名单先露前五个，展开按钮提前到标题下面了，不用滑过五张大卡才找得到；名单最底部那个按钮还在，展开后滑到底也能收起。更新页已忽略、已是最新版两个标题也带真实条数。名单顺序和内容都不变。",
    "打开分类", SharedV20ActionTabCategory,
),    FaqItem(
    "开始使用",
    "更新页名单上面的展开按钮是什么意思？",
    "更新页待更新先露前十五个、已忽略和已是最新版先露前十个，展开按钮提前到各区名单上面了，不用滑过十几张大卡才找得到；名单最底部那个按钮还在，展开后滑到底也能收起。按钮上的数字是真实总数，名单顺序和内容都不变。",
    "打开更新", SharedV20ActionTabUpdates,
),    FaqItem(
    "开始使用",
    "我的页名单上面的展开按钮是什么意思？",
    "收藏先露前二十个、下载记录和离线安装包先露前十五个，展开按钮提前到各名单上面了，不用滑过十几张大卡才找得到；名单最底部那个按钮还在，展开后滑到底也能收起。按钮上的数字是真实总数，名单顺序和内容都不变。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "详情页同一作者和同类推荐为什么能展开了？",
    "以前同一作者和同类推荐都只露四个，作者有几十个 App 也看不全。现在同一作者收全量，标题数字是真实总数，点展开能看全部；同类推荐标题写目录里相符的总数，只列评分最高的 24 个，先露四个，点「展开评分最高的 24 个」看完这一批，再点收起。顺序和评分不变。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "滑远了怎么一下回到顶部？",
    "首页、分类、搜索、更新这些长名单滑过十来项后，右下角会浮出一个向上箭头按钮，点一下就平滑滚回顶部，不用一路滑回。回到顶部附近按钮自动消失，名单顺序和内容都不变。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "详情页介绍为什么先只露一段？",
    "介绍很长的 App 先露前一段，点「展开介绍全文」看全、再点「收起介绍」收回，免得长介绍把权限、版本历史和推荐推得很远。更新说明和版本历史的展开入口在内容上面也有一份，不用滑到底找。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "首页分区标题后面的数字是什么？",
    "是这个分区实际露出的 App 个数，和下面数得到的行数一致，不是目录总数。滑之前先看一眼就知道这一区有几行、值不值得滑。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "更新页怎么下拉重新检测？",
    "在更新页名单顶部往下拉，就会重新检测已装版本并刷新目录，和右上角刷新按钮是同一个动作。名单顺序和展开状态不会被打乱。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "分类页怎么下拉刷新目录？",
    "在分类页名单顶部往下拉，就会刷新目录，和首页下拉刷新是同一个动作。选中的分类、名单顺序和展开状态不会被打乱。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "搜索页怎么下拉刷新目录？",
    "在搜索页结果顶部往下拉，就会刷新目录，和首页下拉刷新是同一个动作。关键词、分类筛选和展开状态不会被打乱，刷新后结果自动重算。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "已装清单怎么搜一个 App？",
    "打开「我的」里的已装清单，汇总卡下面就有搜索框，输入名称、作者或包名就能过滤名单，点清空恢复全部。汇总总数和批量卸载不受搜索影响。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "我的收藏怎么搜一个 App？",
    "打开「我的」里的我的收藏，名单顶部就有搜索框，输入名称、作者或包名就能在当前分组和标签里过滤，点清空恢复全部。导出和分组不受搜索影响。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "下载记录和离线安装包怎么搜？",
    "打开「我的」里的下载记录或离线安装包，汇总下面就有搜索框：记录按名称或版本搜，安装包按名称、作者或包名搜，点清空恢复全部。汇总计数、清空记录和全部清理不受搜索影响。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "搜索结果怎么排序？",
    "在搜索页搜出结果后，点「找到几个」右边的「排序」就能选：相关程度是默认顺序，也可以按星标最高、最近更新、名称或包最小排。包最小是记了大小的从小到大，没记大小的排最后。关键词、分类和找到的个数都不受影响。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "离线目录的版本历史为什么只有最近几条？",
    "包内离线目录这一版同步到了和在线一样多的 App，断网也能搜到新收录的。为了不让安装包变大，包内每个 App 的版本历史只留最近三条，详情页标题上会写明；联网刷新目录后，版本历史就是完整的。当前版本、更新说明和下载都不受影响。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "更新页怎么搜一个 App？",
    "打开更新页，汇总卡下面就有搜索框，按名称、作者或包名搜，待更新、已忽略和已是最新版三张名单一起过滤，点清空恢复全部。汇总计数和全部更新不受搜索影响。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "详情页滑到底了怎么直接安装？",
    "竖屏打开详情页，底部常驻一条安装条，滑到截图、介绍或版本历史时不用滑回顶部，直接点底部的按钮就能下载、安装、更新或打开。它和顶部卡片里的按钮是同一个状态。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "分类页名单怎么排序？",
    "打开分类页，名单上面点「排序」就能选：默认顺序是原来的顺序，也可以按星标最高、最近更新、名称或包最小排。包最小是记了大小的从小到大，没记大小的排最后。选中分类、名单个数和本分类精选都不受影响，换分类排序选择还在。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "最近看过里怎么只去掉一个？",
    "首页「最近看过」每行右边有个关闭按钮，点一下只把这一个移出最近看过，其余的顺序不变。想整表清掉还是点标题右边的「清空」。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "我的收藏怎么排序？",
    "打开「我的收藏」，名单上面点「排序」就能选：默认顺序是原来的顺序，也可以按星标最高、最近更新、名称或包最小排。包最小是记了大小的从小到大，没记大小的排最后，置顶只在默认顺序里排前面。搜索、标签、分组和名单个数都不受影响。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "我的评分怎么找以前写的那条？",
    "打开「我的评分」，汇总卡下面有搜索框，按 App 名称或你写过的笔记搜，找到的会列出来，点清空恢复全部。星高的排前面这个顺序和汇总数字都不受搜索影响。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "新收录日志怎么找某个 App？",
    "打开「新收录日志」，名单上面有搜索框，按 App 名称或作者搜，找到的会列出来，点清空恢复全部。日志新在前的顺序和展开全部都不受搜索影响。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "通知中心怎么找以前那条？",
    "打开「通知中心」，汇总卡下面有搜索框，按通知标题或 App 名搜，找到几条当场显示，点清空恢复全部。搜索和「只看未读」能一起用，新在前的顺序和未读数字都不受搜索影响。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "下载队列里没下成的怎么一次全部重试？",
    "打开「下载队列」，只要有没下成的，汇总卡里就会有「重试全部没下成的」按钮，点一下全部重新排队下载，不用一个个点。正在下载、排队和待安装的都不会被动。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "已装清单怎么只看有新版的？",
    "打开「已装清单」，汇总卡里有「只看有新版」按钮，括号里是几个有新版，点开就只列这几个，再点「看全部已装」恢复。忽略了更新的不算在里面，和汇总数字是同一个口径；搜索能和它一起用，按大小排的顺序不变。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "离线安装包里没下完的怎么只清残包？",
    "打开「离线安装包」，汇总卡里有「清理没下完的」按钮，括号里是几个没下完的，点开确认就只删这些残包，下完整的包一个不动，正在下载的也不会动。没有没下完的时这个按钮不出现；想连完整包一起清，还是用「全部清理」。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "星标的 App 怎么一次把没装的下齐？",
    "登录 GitHub 后打开「GitHub 账号」，「我星标的」名单上面会写星标的里面几个还没装，点「下载这 N 个」就一次排队下齐，去下载队列看进度。已经装好的、官方外链的、正在下载的都不算在里面；全部装好了这一行就不出现。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "我的评分怎么一次复制带走？",
    "打开「我的评分」，汇总卡下面有「复制全部评分（N 条）」，点一下就把全部评分和笔记按名单顺序复制成文本，粘贴到笔记或聊天里就行。搜索框里搜着东西也不影响，复制的永远是全部；一条评分都没有时这个按钮不出现。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "更新日志聚合里全部更新为什么只更新店内的？",
    "更新日志聚合页的「全部更新（店内 N 个）」只排店内能直接下载的，汇总里写的总大小也只算这 N 个。官方外链的 App 许可证不允许店内下载，汇总会单独说有几个要去官方页下，点它那行的「前往官方 GitHub」就行；只有外链更新时这个按钮不出现。已忽略的照旧不算。",
    "打开更新", SharedV20ActionTabUpdates,
),    FaqItem(
    "开始使用",
    "下载记录里没下成的怎么重新下载？",
    "「我的 → 下载记录」里没下成的那行下面有「重新下载」按钮，点一下就重新排进下载队列，去下载队列看进度，不用再去搜索重找。已校验成功的、已经不在目录里的和官方外链的没有这个按钮：外链点那行进详情，再点「前往官方 GitHub」去官方页下。离线模式开着时照旧明说没开始，不会假装在下。",
    "打开下载记录", SharedV20ActionRecords,
),    FaqItem(
    "开始使用",
    "订阅作者怎么只看已订阅的？",
    "打开「我的 → 订阅管理」，滑到「订阅作者」，搜索框下面有「只看已订阅的（N）」，N 是你已订阅作者的真实个数，点开名单只剩已订阅的，不用在几千位作者里逐个搜。搜着名字时打开它，就只在已订阅里找；再点「看全部作者」恢复。在只看状态下关掉某位作者的开关，他会当场移出名单、个数随减。还没订阅任何作者时这个按钮不出现。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "新收录怎么只看还能下载的？",
    "打开「我的 → 新收录日志」，搜索框下面有「只看还能下载的（N）」，N 是新收录里还没装、店内能直接下载的真实条数，点开名单只剩这些，不用逐条看行尾按钮。搜着名字时打开它，就只在还能下载的里找；再点「看全部新收录」恢复。装上其中一个后那条会当场移出、个数随减；新收录全装好时这个按钮不出现。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "为你推荐怎么换一批？",
    "打开「为你推荐」，名单上面写着第几批、共几个，点「换一批」就看下一批，每批十五个、按原来的推荐顺序往后走，最后一批再点就回到第一批。第一批就是以前默认看到的前十五个；推荐不满十五个时没有这个按钮。装上或收藏其中一个后名单会重算，批号跟着新名单走，不会翻到空批。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "详情页权限里「要留意的」是什么意思？",
    "打开任意 App 的详情页，滑到「权限」那张卡，最上面先写要留意的几项：精确位置、读通讯录、读短信、安装应用这类装之前值得想一想的，会逐项点名，个数和名单对得上；一项都没有会明说没有要特别留意的权限。下面的分组明细一条不变，已装的看已装版本的权限，没装的看目录里记的权限。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "批量管理怎么搜一个 App？",
    "打开「我的 → 批量管理」，汇总卡下面有搜索框，输入名称、作者或包名就能只看搜到的已装 App，还能和全部、有更新、已最新三档筛选叠加。搜出来的名单上方会写找到几个，「全选当前列表」和「反选」只作用于搜出来的这份；已经勾选的个数和批量更新、卸载、导出仍按全部勾选算，不受搜索影响。没搜到时点「清空搜索」就能回到全部已装。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "分类里怎么搜一个 App？",
    "打开「分类」，选好分类后，名单上方排序行下面有搜索框，输入名称、作者或包名就能只看本分类里搜到的 App，还能和默认顺序、星标最高、最近更新、名称四种排序叠加。搜出来的名单上方会写找到几个，展开全部的个数也按搜到的算。换分类时搜索会自动清空；没搜到时点「清空搜索」就能回到本分类全部。",
    "打开分类", SharedV20ActionTabCategory,
),    FaqItem(
    "开始使用",
    "许可证说明里怎么看这种许可证有哪些 App？",
    "打开「我的 → 许可证说明」，每种许可证卡片上写着目录里有几个 App，下面有「看这 N 个 App」按钮，点开就在卡片下面展开这种许可证的 App 名单，按星标从高到低先看十五个，点任意一个进详情，也能直接在行里下载。一次只展开一种，点「收起」或点另一种许可证的按钮就会收起。目录里没有 App 的许可证不出现这个按钮。",
    "打开许可证说明", SharedV20ActionLicenses,
),    FaqItem(
    "开始使用",
    "版本历程里怎么搜哪一版改了什么？",
    "打开「我的 → 关于」，版本历程上方有搜索框，输入版本号或者改动的关键词，比如「收藏搜索」，就能只看命中的历程条目，上方会写找到几条。清空搜索就回到默认最新五条和展开全部的原样；没搜到时点「清空搜索」也能恢复。",
    "打开关于", SharedV20ActionAbout,
),    FaqItem(
    "开始使用",
    "已装清单怎么排序？",
    "打开「已装清单」，搜索框下面有「排序」按钮，点开能选三种：占空间（默认，就是原来按安装包大小排）、名称、有新版优先。选有新版优先时，有新版又没忽略的排前面，和汇总里「几个有新版」是同一个口径。搜索和「只看有新版」能和排序一起用，汇总数字和批量卸载的全选口径都不变。",
    "打开我的", SharedV20ActionTabMy,
),    FaqItem(
    "开始使用",
    "流量不够时怎么只更新小包？",
    "打开「更新」页，汇总卡里「全部更新」下面有「只更新小包」按钮（店内更新里既有记了大小、50MB 以内的小包，又有大包或没记大小的时才出现），按钮上写清几个、共多大，点一下只把这些小包排进下载队列，大包、没记大小的和官方外链的一个不动，按钮下面会写清另有几个没记大小。连上 Wi-Fi 后再点「全部更新」把剩下的更完。全部都是小包时直接点全部更新就行。",
    "打开更新", SharedV20ActionTabUpdates,
),    FaqItem(
    "开始使用",
    "首页区块藏起来的怎么一次全显示回来？",
    "打开「首页区块」，汇总卡里有「全部显示」按钮（有区块藏着时才出现，按钮上写清还有几个藏着），点一下藏起来的区块全部回到首页，你自己排的顺序一条不动。下面的「恢复默认顺序和显示」是把顺序也一起重置，想只显示回来别点那个。",
    "打开首页区块", SharedV20ActionHomeLayout,
),    FaqItem(
    "开始使用",
    "离线安装包怎么只清理已装好的？",
    "打开「我的 → 离线安装包」，汇总卡里有「清理已装好的」按钮（有已装好的完整包时才出现，按钮上写清几个），点开确认框会写清占多少，确认后只删这些包腾空间。还没装的离线包和没下完的包一个不动，已经装好的 App 不受影响；以后想重装要重新下载。",
    "打开离线安装包", SharedV20ActionOffline,
),    FaqItem(
    "收藏与清单",
    "应用对比怎么只看不一样的？",
    "选好两个 App 打开应用对比，对比表顶部有「只看不一样的」开关，副标题写清不一样的有几项、共几项。打开后只列左右不一样的项，顺序和占优标记不变；关掉就看全部。导出对比不受开关影响，照旧是整表。",
    "打开应用对比", SharedV20ActionCompare,
),    FaqItem(
    "开始使用",
    "下载记录怎么只清没下成的？",
    "打开「我的 → 下载记录」，顶部汇总行有「只清没下成的（N）」，N 是没下成的真实条数。点开确认框会写清清几条、成功的几条不动，确认后只删没下成的记录，成功历史一条不丢；没有没下成的时这个按钮不出现。想全清照旧点旁边的「清空记录」，逐条删照旧点行尾的删除图标。",
    "打开下载记录", SharedV20ActionRecords,
),    FaqItem(
    "开始使用",
    "保存的搜索怎么只清掉没置顶的？",
    "打开搜索页，点保存的搜索旁边的「管理」，弹窗顶部有「清掉没置顶的（N）」，N 是没置顶的真实个数。点开会先确认，写清清几个、置顶的几个不动，确认后只删没置顶的，置顶常用的一个不丢；没有没置顶的时这个按钮不出现。逐条套用、置顶和删除照旧在弹窗名单里。",
    null, null,
),    FaqItem(
    "开始使用",
    "下载记录没下成的怎么全部重新下载？",
    "打开「我的 → 下载记录」，顶部汇总行有「全部重新下载（N）」，N 是真能重新下载的个数：没下成、还在目录里、店内能直接下载、又没在下载中的才算，同一个 App 多条没下成只算一次。点一下就整批排队，去下载队列看进度；离线模式开着会明说没有开始下载。没有能重下的时这个按钮不出现，逐条「重新下载」照旧在每条记录里。",
    null, null,
),    FaqItem(
    "开始使用",
    "通知中心清掉已读会删几条？",
    "打开「我的 → 通知中心」，汇总卡里有「清掉已读（N）」，N 就是已读通知的条数，和上面「共几条、几条未读」对得上。点它先弹确认框，写清删 N 条已读、未读的几条不动、删了不能恢复，确认后才删；未读通知一条不会动。没有已读通知时这个按钮不出现。「清空全部」是连未读一起删，别点混了。",
    null, null,
),    FaqItem(
    "开始使用",
    "下载队列全部取消会取消几个？",
    "打开「我的 → 下载队列」，汇总卡里有「全部取消（N）」，N 就是下载中加排队的个数，和上面「下载中几 · 排队几」对得上。点它先弹确认框，写清取消 N 个、校验中的和待安装没下成的不动、取消后进度不保留，确认后才取消；校验中的不会被整批误取消，和逐行「校验中，不能取消」一个口径。没有下载中或排队的时候这个按钮不出现。想留着进度晚点接着下，用「全部暂停」，别用全部取消。",
    null, null,
),    FaqItem(
    "开始使用",
    "有新版时怎么先打开已装的旧版？",
    "已装的 App 有新版时，详情页、名单和更新页里「更新」按钮旁边多了「打开已装的」，点它直接打开手机里已经装好的旧版，不用先更新，也不用退出商店去桌面找图标。想更新就点「更新」，两个按钮互不挡路；更新下好装上之后，按钮照旧变回一个「打开」。打不开时会明说可能已被卸载或停用。官方外链的 App 不在店内下载，照旧去官方页面获取。",
    null, null,
),    FaqItem(
    "开始使用",
    "详情页里能直接卸载已装的 App 吗？",
    "能。已经装好的 App 打开详情页，安装按钮下面有「卸载这个 App」，点它会先弹确认，写清确认后这个 App 和它的数据都会被删掉；再点「去卸载」就打开系统卸载界面，系统还会再问你一次。没装的 App 详情页没有这个按钮。卸载后想装回来，随时能在商店里重新下载；如果调不起系统卸载界面，会明说可以去系统设置里手动卸。",
    null, null,
),    FaqItem(
    "开始使用",
    "我的收藏怎么只看还没装的？",
    "打开「我的 → 我的收藏」，搜索框和排序行下面有「只看还没装的（N）」，N 和上面「N 个收藏还没装」是同一个数，指的是当前分组或标签里、店内能下载但还没装的收藏。点开名单只剩这些，逐个挑着装不用逐行看按钮，再点「看全部收藏」恢复。分组、标签、搜索和排序都能和它一起用；装上其中一个，它会当场移出名单、个数随减。许可证不允许店内下载的收藏不算进 N，照旧去官方页获取；全部装好时这个按钮不出现。",
    null, null,
),    FaqItem(
    "开始使用",
    "搜索结果怎么一次下载没装的？",
    "在搜索页输入关键词或选一个分类，结果名单顶部有「下载这一页没装的（N）」，N 是当前显示的名单里店内能下载、还没装、也没在下的个数。点它先弹确认，写清下几个、总大小约多少，确认后整批进下载队列，去「我的 → 下载队列」看进度。收起时只下前三十个里没装的，展开全部后再点才包含更多；没搜词也没选分类时这个按钮不出现，不会把全目录整批下下来。已装的、许可证不允许店内下载的和正在下的都不算进 N、也不会重复排队；离线模式或流量计划拦下的会在队列里写明原因。",
    null, null,
),    FaqItem(
    "开始使用",
    "离线安装包怎么按大小排序？",
    "打开「我的 → 离线安装包」，搜索框下面有「排序：最近下载」，点开能选三种：最近下载（默认，就是原来按下载时间新到旧）、占空间最大、名称。选占空间最大，最大的安装包排最前面，清空间先删它；排序和搜索能一起用，展开的前十五个按排好后的顺序算。汇总的个数和总大小、全部清理和另外两种清理的个数都不变，清理还是作用于全部安装包，不只显示出来的这些。选择会记住，切走再回来还是这个排序。",
    null, null,
),    FaqItem(
    "开始使用",
    "详情页里怎么打开已装 App 的应用设置？",
    "已经装好的 App 打开详情页，安装按钮和「卸载这个 App」下面有「应用设置」，点它就打开系统应用信息页，清缓存、改权限、强行停止、看占用都在那一页办，不用退出商店去系统设置里翻名单。宽屏和竖屏都有；没装的 App 详情页没有这个按钮。包名记录不对或调不起系统页时，会弹说明让你去系统设置手动找，不会点了没反应。",
    null, null,
),    FaqItem(
    "开始使用",
    "全屏看截图时怎么把这张发给朋友？",
    "点详情页任意一张截图进全屏，顶栏右边有关闭，左边多了分享和复制链接两个按钮，作用的都是你正在看的这一张：点分享弹出系统分享面板，文字带 App 名、第几张和这张截图的官方链接；点复制链接把链接复制到剪贴板，提示「截图链接已复制」。左右滑换一张，两个按钮自动指向新的一张；放大、翻页、页码都不变。这张截图没有链接时会弹说明，不会点了没反应。",
    null, null,
),    FaqItem(
    "开始使用",
    "已装清单里怎么打开某个 App 的应用设置？",
    "打开「我的」里的已装清单，每一行「卸载」下面有「应用设置」，点它就打开这一行 App 的系统应用信息页，清缓存、改权限、强行停止、看占用都在那一页办，不用先点进详情，也不用退出商店去系统设置里翻名单。批量勾选卸载时动作按钮会先藏起来，退出勾选就回来；搜索、只看有新版和排序都不受影响。包名记录不对或调不起系统页时，会弹说明让你去系统设置手动找，不会点了没反应。",
    null, null,
),    FaqItem(
    "开始使用",
    "下好的安装包怎么发给朋友？",
    "打开「我的 → 离线安装包」，下完整的包每一行都有「分享这个包」，点它弹系统分享面板，微信、QQ、蓝牙、文件传输选哪个都行，发的是安装包文件本身，朋友收到就能装、不用再下一次。没下完的包没有这个按钮，免得发个装不了的半截包；搜索、排序和清理都不受影响。文件刚被清掉或调不起分享面板时，页面上会弹说明，重新下载后再试就行。",
    null, null,
),    FaqItem(
    "开始使用",
    "待更新的名单怎么发给朋友？",
    "打开「更新」页，有新版的时候汇总卡下面有「分享待更新名单」，点它弹系统分享面板，微信、QQ、备忘录选哪个都行。发出去的是纯文本名单：第一行写几个 App 有新版、店内几个、外链几个，下面逐行是名称和已装版到新版，外链的会标「官方外链」。你忽略了的更新不进名单，搜索框里搜着什么也不影响整份名单，和汇总数字、全部更新是同一个口径。",
    null, null,
),    FaqItem(
    "收藏与清单",
    "收藏里怎么把不要的移出去？",
    "打开「我的 → 我的收藏」，每一行下面除了打标签、移动分组，还有「取消收藏」。点它会先弹确认，写明只移出收藏、标签和分组都留着，以后重新收藏还在；确认后这一行当场从收藏里消失，不用再逐个点进详情页点爱心。已经装好的 App 本身不受影响，搜索、排序和只看还没装的口径也不变。",
    null, null,
),    FaqItem(
    "开始使用",
    "分类里怎么一次下载没装的？",
    "打开分类页，选一个分类，名单顶部有「下载本分类这一页没装的（N）」，N 是当前显示的名单里店内能下载、还没装、也没在下的个数。点它先弹确认，写清下几个、总大小约多少，确认后整批进下载队列，去「我的 → 下载队列」看进度。收起时只下前二十个里没装的，展开全部后再点才包含更多，分类里搜着词时按搜到的名单算；一个分类上千个 App 也不会被一次点全下下来。已装的、许可证不允许店内下载的和正在下的都不算进 N、也不会重复排队；离线模式或流量计划拦下的会在队列里写明原因。",
    null, null,
),    FaqItem(
    "开始使用",
    "星标的里面怎么看哪些已经装了？",
    "打开「我的 → GitHub 账号」，登录后「我星标的」名单顶部会写共几个、已装几个、还没装几个、官方外链几个，三个数加起来就是名单总数。每一行简介下面也有一行状态：装好的写「已装 版本 · 目录 版本」，两个版本不一样就是有新版；没装的写「还没装 · 目录 版本」；许可证不允许店内下载的写「官方外链」，要去官方页下；正在下载、排队、校验或待安装的也会照实写。整批「下载这 N 个」照旧只排还没装又没在下的，正在下的不会重复排队。",
    null, null,
),    FaqItem(
    "开始使用",
    "下载记录里怎么再下一次、看装没装？",
    "打开「我的 → 下载记录」，每一行下面都写着现在的状态：没下成的有「重新下载」，下成过但现在没装的有「再下载（目录 版本）」，已经装好的写「已装 版本」并能直接点「打开」，目录有新版时会一并写出；正在下载、排队、校验或待安装的照实写状态，不会重复排队；官方外链要去详情页的官方页下，已不在目录的也会明写。点下载后页面顶部会写已排队、去下载队列看进度；离线模式开着时会明说没有开始下载。整批「全部重新下载」和「只清没下成的」照旧在页面顶部。",
    null, null,
),    FaqItem(
    "开始使用",
    "订阅的单个 App 怎么看有没有新版？",
    "打开「我的 → 订阅管理」，「单应用更新订阅」顶部会写共几个、已经有新版几个、已装最新几个、还没装几个，三个数加起来就是名单总数，订阅了但不在当前目录的会单独写明。每一行也写清状态：装好的写「已装 版本 · 目录 版本」，已经有新版的会明说，行内就有「下载新版」可以直接排队下载；还没装的写明装了之后有新版才提醒；官方外链的要去官方页下，不会在店内排队；正在下载、排队、校验或待安装的照实写，不会重复排队。右边的开关照旧是取消这个订阅，点行进详情。",
    null, null,
),    FaqItem(
    "开始使用",
    "通知怎么标回未读、留着回头看？",
    "打开「我的 → 通知中心」，每条通知下面都有一个按钮：还没读的点「标已读」就不用点开整条；已经读过的点「留着回头看（标未读）」，它会变回未读，顶部的未读个数和「只看未读」里都会算上它，「清掉已读」时也不会把它清掉。点完页面顶部会写清标成了什么。点整条通知进详情、删单条、全部标已读和清掉已读都照旧。",
    null, null,
),    FaqItem(
    "开始使用",
    "收藏的单个分组怎么复制清单发给朋友？",
    "打开「我的 → 收藏夹分享」，在「只分享某一个分组」里每个分组都有「复制」和「分享」两个按钮：点「复制」就把这个分组的清单复制好了，粘贴到聊天或备忘录发给朋友就行，朋友粘贴到收藏分享页就能导入；点完分组下面会写清复制了哪个分组、几个。复制失败时会明说，改用旁边的「分享」也一样。整个收藏夹的分享、复制清单和复制短码都照旧。",
    null, null,
),    FaqItem(
    "开始使用",
    "评分和笔记只想清掉一个怎么办？",
    "打开「我的 → 我的评分」，既打了分又写了笔记的那一行下面有两个按钮：「只清评分，留笔记」和「只清笔记，留评分」。点哪个都会先确认，写清清哪个、留哪个，确认后只清那一个，另一个原样留着，清完会在上面写清结果。已经不在目录里的 App 也一样能清。只有评分或只有笔记的行不用选，点垃圾桶就是删掉那一条；评分和笔记都不要了也点垃圾桶。",
    null, null,
),    FaqItem(
    "开始使用",
    "已装的一批怎么一起收藏？",
    "打开「我的 → 批量管理」，勾选想收藏的已装 App，汇总卡里点「批量收藏」。按钮上会写清勾选里还有几个没收藏，点一下还没收藏的一次全加进收藏；本来就收藏着的不会被取消，也不会重复算。收藏完勾选还留着，还能接着批量更新或导出清单。去「我的 → 我的收藏」就能看到这一批。",
    null, null,
),    FaqItem(
    "开始使用",
    "收藏里还没装的怎么一次下载、会不会重复下？",
    "打开「我的 → 我的收藏」，还没装的那一行会写清有几个还没装、其中几个已经在下载、排队、校验或待安装。点「下载还没装的」会先让你确认个数和总大小，确认后只把还没开始下的排进下载队列；已经在路上的不会重复排队，已装的和官方外链的也不会动。选了某个分组时，按钮变成「下载本组还没装的」，只下这一组里还没装的。进度去「我的 → 下载队列」看。",
    null, null,
),    FaqItem(
    "开始使用",
    "更新页整批先不更新或全部恢复提醒会动几个？",
    "打开「更新」页，汇总卡里「这些都先不更新（N）」的 N 是全部待更新的个数，点下去会先让你确认，写清店内几个、官方外链几个；搜过之后名单只显示一部分时，确认框也会写明没显示的也一起忽略。已忽略区「全部恢复提醒（N）」的 N 是全部已忽略的个数，不是搜索后标题上显示的个数，确认后全部回到待更新名单、忽略名单清空，不会自动下载。只想动一个，用逐行的忽略或「恢复提醒」；在确认框点「先不」，什么都不变。",
    null, null,
),    FaqItem(
    "开始使用",
    "下载队列清除已结束会清掉待安装的吗？",
    "会，所以点下去会先让你确认。打开「我的 → 下载队列」，汇总卡里「清除已结束（N）」的 N 是待安装加上没下成的总数；确认框会分开写清待安装几个、没下成几个。待安装的清掉后，队列里不再显示安装按钮，但已下好的包文件不删；没下成的清掉后想下要重新排队。下载中、排队中和校验中的都不会被动。只想清一个，取消后用那一行下面的「先放着」或「清除」；在确认框点「先不」，什么都不变。",
    null, null,
),    FaqItem(
    "开始使用",
    "存储占用怎么复制一份发给朋友看？",
    "打开「我的 → 存储占用管理」，汇总卡里「一键清理」下面有「复制占用清单」，点一下就把共占多少、一键清理能释放约多少，还有图标与截图缓存、离线安装包、没下完的半成品、其他缓存、目录缓存、调试日志、本地记录七项分项复制好了，粘贴到聊天或反馈里就行。数字和页面上看到的是同一份，七项加起来正好是总数；清理完再复制，就是清理后的新数字。清单里只有大小和个数，不带 App 名单和文件路径。复制没成会如实提示，再试一次就行。",
    null, null,
),    FaqItem(
    "开始使用",
    "新收录的怎么一次下载这一页没装的？",
    "打开「我的 → 新收录日志」，「只看还能下载的」下面会写这一页几个还没装，下面有「下载这一页还没装的」按钮，点先确认个数和总大小，再点下载就整批排进下载队列，去「我的 → 下载队列」看进度。只下店内还没装的，已装的和官方外链的不动；正在下载、排队、校验或待安装的算已在路上，不会重复排。收起时只下前十五条里没装的，展开全部或搜索之后，按钮数字跟着这一页走。离线模式或流量计划拦下的，会在下载队列里写明原因。",
    null, null,
),    FaqItem(
    "开始使用",
    "导入备份前怎么知道这份备份里有什么？",
    "打开「我的 → 设置 → 设置备份 → 导入备份」，把备份文本粘贴进去，文本框下面会先写清这份备份里记了多少：设置几项、收藏几个、收藏分组、保存的搜索、评分笔记、订阅和忽略更新各多少。粘错了、拿了旧备份、或粘的是残缺文本，当场就能看出来；读不出备份内容时也会直接写明，不用先点导入试错。计数是备份文件里记的条数：点「导入」后设置按备份恢复，收藏这些是合并进来，已有的不会重复加、现有的收藏不会被删，目录里找不到的收藏不会进来。",
    null, null,
),    FaqItem(
    "开始使用",
    "批量管理怎么一次取消收藏勾选的？",
    "打开「我的 → 批量管理」，勾选想移出收藏的已装 App，汇总卡里点「批量取消收藏」。按钮上会写清勾选里有几个已收藏，点先弹确认：共勾选几个、真正会取消几个、本来就没收藏的几个不动，都写清了再点「取消收藏」。只移出收藏，不卸载 App 本身，标签和分组都留着，以后重新收藏还在；勾选也保留，还能接着批量更新或导出清单。只想取消一个，去「我的收藏」逐行取消也一样。",
    null, null,
),    FaqItem(
    "开始使用",
    "首页区块恢复默认会丢掉我排的顺序吗？",
    "会，所以现在点「恢复默认顺序和显示」会先弹确认，写清现在首页显示几个区块、藏着几个，确认了才把顺序和显隐都变回默认，自己排的顺序会丢、藏着的也会重新显示。只想把藏着的区块显示回来、自己排的顺序别动，就点「先留着」取消，回去用「全部显示」，那个只改显隐不动顺序。重置完顶部会写清现在显示几个区块，名单和开关当场变回默认。",
    null, null,
),    FaqItem(
    "开始使用",
    "批量管理怎么把勾选的一次放进收藏分组？",
    "打开「我的 → 批量管理」，勾选想归到一起的已装 App，汇总卡里点「放进收藏分组」。弹窗会列出现有分组，每组现有几个、勾选里几个已在组里都写清，点哪组整批就放进哪组；还没收藏的放进组时会自动收藏，在别的组的会移过来，一个 App 只能在一个组里。没有合适的组，也能在弹窗下面填名字「建组并放进去」。放完勾选还留着，还能接着批量更新或导出清单。",
    null, null,
),    FaqItem(
    "开始使用",
    "清理下载缓存会删掉下好的安装包吗？",
    "会，所以现在在「我的 → 设置 → 更多设置 → 数据管理」点「清理下载缓存」会先弹确认，写清已下载安装包和图标截图缓存共占多少，确认了才一起删掉，下好的安装包没了之后没网时装不了、需要时重新下载。已经装好的 App、收藏和下载记录都不动。只想清图标和截图、把安装包留着，就点「先留着」取消，回去用下面「清理图标缓存」，那个只删图标截图。缓存本来就是空的时会直接告诉你没有可清理的，不弹框。",
    null, null,
),    FaqItem(
    "开始使用",
    "详情页怎么把 App 直接放进收藏分组？",
    "打开任意 App 的详情页，收藏下面有一个整行按钮：还没收藏时写「放进收藏分组」，已收藏会写清现在在哪个组或未分组。点它弹分组选择，现有组逐行写现有几个、现在就在这个组会打勾，点哪个就放进哪个，还没收藏的会自动收藏；也能在弹窗里填新组名点「建组并放进去」，名字不对会原地报错。选「未分组」是移出组但收藏留着，还没收藏时选「只收藏，不进组」就只收藏。放完按钮文字会变成新组，下面还会写清放进了哪里。一个 App 只能在一个组里，在别的组会移过来；「我的收藏」里的移动分组和批量管理的整批分组都照旧。",
    null, null,
),    FaqItem(
    "开始使用",
    "目录变更中心怎么一次收藏这次新增的 App？",
    "在「我的 → 目录变更中心」的「这次新增」标题下面点「收藏这次新增还没收藏的」，这次新增里目录找得到、还没收藏的会一次全收藏，原来就收藏了的不重复动，目录里找不到的也不动，点完会写清新收藏几个、原来已收藏几个。全部收藏过了按钮会变成「这次新增都收藏过了」不能再点。这只加收藏，不下载也不排队，外链 App 也只是收藏、不会进店内下载；不想要了在「我的收藏」逐个取消就行，标签和分组都不受影响。",
    null, null,
),    FaqItem(
    "开始使用",
    "批量管理怎么一次给勾选的打标签？",
    "在「我的 → 批量管理」勾好 App，点汇总卡里的「给勾选的打标签」，弹窗里列着用过的标签，每个写清现有几个、勾选里几个已经有，点哪个就整批打哪个；也可以在下面填新标签名点「打上这个标签」，一次打一个、最多 20 个字，名字里别带逗号和空格。还没收藏的打上标签会自动收藏，这样去「我的收藏」按标签筛就能看到；已经有这个标签的不重复打，标签已经满 12 个的会跳过、不会挤掉旧标签，打完会写清新打上几个、新收藏几个、原来就有几个、满了跳过几个。勾选会留着，还能接着批量更新或导出；想改单个 App 的标签还是去「我的收藏」逐行点「改标签」。",
    null, null,
),    FaqItem(
    "开始使用",
    "保存的搜索怎么改名？",
    "在搜索页点「保存的搜索」旁边的「管理」，每条下面有「改名」，点开弹窗预填着现名，正文写清现在叫什么、条件是什么。改好点「保存新名字」，管理弹窗里和搜索页上的名字当场变成新名；只换名字，关键词、分类、置顶和用过次数都不动，排的位置也不变。名字空白或和别的保存搜索重名会当场红字说清、弹窗不关，换个名字再保存就行；名字没变点保存只会反馈一句。名字最多 40 个字，超了按 40 个字存。",
    null, null,
),    FaqItem(
    "开始使用",
    "离线安装包里目录找不到的包怎么一次清掉？",
    "打开「我的 → 离线安装包」，如果有下完整的包、但对应的 App 已经不在目录里了（名单里只显示文件名、没有看详情），汇总卡里会出现「清理目录里找不到的（N）」，N 就是这类包的个数。点它先弹确认，写清会删几个、共占多少，并明说这些包在商店里已经下不回来、删了就没了；目录里有的离线包、没下完的包、已经装好的 App 都一个不动，取消什么都不删。确认后清完会反馈真删掉几个、腾出多少，删失败的会写明还剩几个留在名单里。想留着某个包就别点这个，逐行删除也照旧。",
    null, null,
),    FaqItem(
    "开始使用",
    "收藏标签怎么整批改名？",
    "打开「我的 → 我的收藏」，标签行里有「管理标签」（还没有标签时不出现），点开逐行列每个标签带几个收藏，点那一行的「改名」。弹窗写清现在叫什么、几个收藏带着它，输入新名字保存，全部带旧标签的收藏一次变成新名，反馈真改了几个；改成已有的另一个标签名时两批合并，同一个 App 不会出现两个一样的标签。正按旧标签筛选时筛选自动跟到新名，名单不会跳走。标签名最多 20 个字，空白名当场红字说清、不写盘，名字没变只反馈一句，取消什么都不动。只想改一个 App 的标签，照旧在它下面点「改标签」。",
    null, null,
),    FaqItem(
    "开始使用",
    "逛分类时怎么订阅这个分类？",
    "打开「分类」，每个分类的头部卡上（写着店内直装、你已装、有新版的那张）有「订阅本分类」，点一下就订上了，按钮变成「已订阅本分类」，这个分类以后有新收录就提醒你；再点一次取消订阅。「全部」不是真分类，所以没有这个按钮。订的和「我的 → 订阅管理」里分类开关是同一份，在那边也能看到和取消；想给订阅单独打开「更新也提醒」，还是去订阅管理里开。官方外链分类一样能订阅。",
    null, null,
),    FaqItem(
    "开始使用",
    "批量管理怎么一次给勾选的开更新提醒？",
    "在「我的 → 批量管理」勾好 App，点汇总卡里的「批量开更新提醒」，按钮上会写清勾选里几个还没开，点一下还没开的一次全开，有新版就提醒你；已经开着的一个不关、不会重复算，打完会写清新开几个、原来就开着几个没动。勾选会留着，还能接着批量更新或导出清单。开的和详情页「更新提醒」、订阅管理里单 App 行是同一份，在那边能看到；新开的不会为眼前这个版本立刻提醒，只提醒下一版。想关单个还是去详情页或订阅管理逐个关，这里不做批量关，免得误关。",
    null, null,
),    FaqItem(
    "下载与安装",
    "下载队列怎么看整队还要下多久？",
    "打开「我的 → 下载队列」，有下载在进行时，汇总卡的个数下面多一条整队进度条和一行话：整队已下多少、共多少、百分之几、还剩多少，按当前速度约还要多久。整队只算正在传和排队的，待安装和没下成的不用再传、不计进去。全部暂停时不拿旧速度估，写明继续后才估；刚开始速度还没测出来、或者还没开始传，也会明说先不估时间，不编数字。单个 App 的进度和速度还是看它自己那一行。",
    null, null,
),    FaqItem(
    "开始使用",
    "订阅管理里失效的订阅怎么一次清掉？",
    "打开「我的 → 订阅管理」，如果有单应用订阅的 App 已经不在目录里、或者订阅的作者已经不在目录里，汇总卡下面会出现「清理失效订阅（N 个）」，N 就是这两类失效订阅的总数。点它先弹确认，分开写清单应用几个、作者几个，并明说这些订阅留着也不会再提醒；确认后只清掉失效的，还在目录里的单应用和作者订阅、全部分类订阅一个不动，取消什么都不清。清完会反馈真清掉几个，顶部的订阅总数当场变小。以后这些 App 或作者重新收录，想提醒重新订阅就行。目录还没加载好时这个按钮不会出现，不会误清。",
    null, null,
),    FaqItem(
    "开始使用",
    "升级后目录数没变怎么办？",
    "先看首页顶部共多少个 App。旧版本缓存的目录以前会一直压住新版自带的目录，升级了数也不变；这一版起打开时会比缓存和包内目录谁更新，包内更新就先用包内的，数当场变过来，不用清缓存。联网刷新时官方源拉不到会自动换镜像试，刷新完会明说共多少个、实际用的哪条源；全都拉不到也会把每条的真实原因写出来，先用着本地目录。手动下拉或点刷新，每次都会有成功或失败的回音，不会没反应。「我的」页签上的通知数字也去掉了，未读数在「我的 → 通知中心」里看，更新页签的数字照旧。",
    null, null,
),    FaqItem(
    "开始使用",
    "详情页的「链接状态」是什么意思？",
    "打开 App 详情页看「信息」卡：如果商店上次检查目录时发现这个 App 的链接有问题，卡里会多一行「链接状态」，用大白话写清是下载链接没了、图标或截图链接坏了，还是安装包特别大。这是上次检查的结果，现在可能已经恢复，所以下载按钮照旧能点，店内 App 还是从官方链接下，外链还是去官方页。没有这一行，就是上次检查没发现链接问题。要是真下不成，下载队列里会写清原因。",
    null, null,
),    FaqItem(
    "开始使用",
    "批量管理怎么让勾选的先不更新？",
    "在「我的 → 批量管理」勾好 App，汇总卡里有「勾选的先不更新」，按钮上写清勾选里几个有店内新版。点它先弹确认，分开写几个将忽略、几个本来就忽略了、几个没有店内新版，确认后只有有新版还没忽略的那几个先不更新，更新页不再催它们；没勾选的待更新一个不碰，不用像更新页整批忽略那样把全部待更新一起压住。勾选会留着，还能接着批量更新或导出清单。想恢复，去更新页「已忽略」里逐个恢复，或者全部恢复提醒；更新提醒本身不受影响。",
    null, null,
),    FaqItem(
    "开始使用",
    "更新前怎么看新版多要哪些权限？",
    "打开一个有店内新版的 App 详情页，滑到「权限」区，最上面会有一行「更新到目录版，权限变化」，写清目录版比你已装版多记几项、少记几项，逐个写人话名字，比如用相机、精确位置；两边一样也会明说。目录记的权限可能不全，所以这行是提前提醒、不是最终清单，装的时候敏感权限系统还会再问你。已经忽略的更新、已是最新、还没装的和官方外链的 App 没有这一行；目录没记权限的也不写，不会冒充不要权限。这一行不拦更新，想不想更新还是你说了算。",
    null, null,
),    FaqItem(
    "开始使用",
    "收藏里有新版怎么一次全更新？",
    "打开「我的 → 我的收藏」，收藏里有已装且出店内新版的，列表上方会多一行「N 个收藏有新版」和按钮「更新收藏里的新版」，点开先确认个数与总大小，确认后一次全排队，去「我的 → 下载队列」看进度。正在选某个分组时只更新本组收藏的新版。已经先不更新的、官方外链要去官方页的、已经在下载路上的都分开写清、不会被动到，也不会重复排队。更新走和逐个更新同一条路，离线模式或流量计划拦下的会在下载队列里写明原因。",
    null, null,
),    FaqItem(
    "开始使用",
    "详情页怎么看我下没下过这个 App？",
    "打开任意 App 的详情页，看「信息」卡：你在这台手机上用本店下过它的话，会多一行「你下过这个」，写清最近一次什么时候下的、下的哪个版本、下成没下成，下载记录里一共几次。刚下完不用退出详情页，这行就会出现。下载记录只留最近 200 条，清过记录或下得太早被挤掉的就不在里面，所以没有这一行也不代表你从没下过；想看全部记录去「我的 → 下载记录」。官方外链的 App 在店内下不了，自然没有这一行。",
    null, null,
),    FaqItem(
    "开始使用",
    "更新通知怎么直接更新、不用进详情？",
    "打开「我的 → 通知中心」，应用更新类的通知行上会多一个「直接更新到某版本」按钮，点一下就排队更新、这条通知同时标已读，去「我的 → 下载队列」看进度；正在排队或下载时按钮写「正在更新中」点不了、不会重复排，下好了变成「去安装新版」。只有店内能直接下载、还装着、确实有新版、又没被你忽略的 App 才有这个按钮；官方外链的、你先不更新的、已经更新到最新的、已经卸载的都不出现，通知行和以前一模一样。下载完成和目录变化类的通知也没有这个按钮。",
    null, null,
),    FaqItem(
    "开始使用",
    "对比时怎么直接选收藏或最近看过的 App？",
    "打开「应用对比」选 App 时，搜索框是空的话，下面会先列「你收藏和最近看过的」：收藏的在前、最近看过的在后，每行标着是收藏还是最近看过，点一下就选上，选满两个直接进对比表。已经选上的那个不会再列一遍；一共超过十个时先列前十个，名单下点「展开全部」能看完，表头写清共几个，收藏或最近看过里已经不在目录的几个没列也会写明。开始打字搜索，这一块就收起，搜索结果和以前一样；清空搜索它又回来。没收藏也没看过时这一块不出现，照旧搜名字或翻下面的名单选。官方外链的 App 也能这样选进对比，只是比目录里的事实，不会在店内下载。",
    null, null,
),    FaqItem(
    "开始使用",
    "下载通知怎么直接安装、打开或重新下载？",
    "打开「我的 → 通知中心」，下载类的通知行上会多一个按钮，按这个 App 眼前的真实状态只出现一个：下好待安装的写「去安装」，点一下就打开安装；正在排队、下载或校验的写「正在下载中」，点不了、不会重复排；已经装好又没新版的写「打开这个 App」；没下成或包已经清掉的写「重新下载」，点一下重新排队，去「我的 → 下载队列」看进度。点按钮时这条通知同时标已读。按钮认的是眼前的状态，不是通知写的那一刻：当时没下成、后来已经装好的，按钮会变成「打开这个 App」。官方外链的 App 不在店内下载，没装好时不出现这个按钮，照旧去官方页；目录里已经找不到的通知也不出现。更新类和目录变化类的通知没有这个按钮。",
    null, null,
),    FaqItem(
    "开始使用",
    "星标了但不在目录里的项目怎么看？",
    "登录 GitHub 后打开「我的 → GitHub」，「我星标的」名单下面会多一节「不在本店目录里的星标」：你星标过、但本店还没收录的项目逐行列出仓库名，先列前 20 个，表头写清一共几个，名单下面点「再看 40 个」一段段往后展开到全部。点一行去 GitHub 看这个仓库，每行点「取消星标」先确认再取消。这些项目不在本店目录里，店里下不了，也不会算进上面「还没装」的个数和一键下载里。全部星标都在目录里时这一节不出现；没登录或还没拉星标名单时和以前一样。",
    null, null,
),    FaqItem(
    "开始使用",
    "同一作者的 App 怎么一次全下载？",
    "打开任意 App 的详情页，滑到「同一作者」名单下面，如果这位作者还有你没装的 App，会有「下载同一作者还没装的（N 个）」按钮，N 是店内能下载、还没装、也没在下载的个数。点它先弹确认，写清作者、个数和总大小，已经装好的、官方外链的、正在下载或待安装的分别有几个、不算进来；确认后整批进下载队列，去「我的 → 下载队列」看进度，取消什么都不下。能下的为零时按钮不出现。当前这个 App 本身不在名单里，不会误下；同类推荐是按相似程度挑的，没有整批下载，照旧逐个点。",
    null, null,
),    FaqItem(
    "开始使用",
    "离线安装包怎么逐个装还没装的？",
    "打开「我的 → 离线安装包」，如果有下完整的包还没装，汇总卡里会有「逐个安装还没装的（N）」，N 是完整、目录里有、还没装、也不在下载中的个数。点它先弹确认，写清已经装好的、没下完的、目录里找不到的、正在下载的分别有几个、不进整批；确认后按名单顺序逐个弹系统安装确认，装好一个自动弹下一个。在系统安装器里取消或没装成，就会停在这里，剩下的留在名单里不动，页面上会写清这次装好了几个、还剩几个，想继续再点一次。目录里找不到的包判不了装没装，不进整批，逐行点「安装这个包」照旧。搜索和排序不影响这一批。还没允许 TuxunOpen 安装应用时，会先让你去系统设置里允许，不会假装开始装。",
    null, null,
),    FaqItem(
    "开始使用",
    "最近看过的怎么一次全收藏？",
    "首页「最近看过」名单下面，如果里面还有没收藏的 App，会有「收藏最近看过还没收藏的（N 个）」按钮，N 是记着的、目录里找得到的里面还没收藏的个数（不只首页摆出来的前 5 个）。点它先弹确认，写清将收藏几个、已经收藏的几个不动、已经不在目录的几个没算进来；确认后整批进收藏，去「我的收藏」看。只进收藏，不塞进分组、不打标签，想整理去收藏页自己分。最近看过的名单和顺序不变，单条移除和整表清空照旧。都收藏过了按钮就不出现。",
    null, null,
),    FaqItem(
    "开始使用",
    "全屏看截图时怎么存到相册？",
    "点详情页任意一张截图进全屏，顶栏右边有保存按钮，点它就把你正在看的这张原图存进系统相册的 Pictures/TuxunOpen 文件夹，存的是原图、不是页面上看的缩略图。左右滑换一张，保存按钮自动指向新的一张；保存的时候按钮会先禁用，存好或没存上都会弹说明，没存上会写清原因、不会假装存好。离线模式开着时不会联网拉图，会提醒你关掉再试或先复制链接。",
    null, null,
),    FaqItem(
    "开始使用",
    "新收录这一页怎么一次全收藏？",
    "打开「我的 → 新收录日志」，名单上方如果这一页还有没收藏的 App，会有「收藏这一页还没收藏的（N 个）」按钮，N 是这一页还没收藏的个数，搜索、只看还能下载和展开状态都会影响这一页是谁。点它先弹确认，写清将收藏几个、已经收藏的几个不动、目录里找不到的几个不动；确认后整批进收藏，去「我的收藏」看。只进收藏，不塞进分组、不打标签，也不会开始下载；外链 App 也只是收藏。都收藏过了按钮就不出现，下载这一页和逐行进详情照旧。",
    null, null,
),    FaqItem(
    "开始使用",
    "商店统计里最大最小的 App 怎么看详情？",
    "打开「我的 → 商店统计」，滑到「收录构成」卡片，下面「最大的 App」「最小的 App」「最近更新的 App」三行现在都能点，点哪一行就进哪个 App 的详情，不用退回去搜名字。名字后面括号里是它的安装包大小，最近更新那行括号里是更新时间，时间没记录会写「时间未知」。目录里没有已知大小时最大最小两行不出现；外链 App 点进去也只是详情，照旧只跳官方页。统计数字和顺序都没变。",
    null, null,
),    FaqItem(
    "开始使用",
    "目录变更里这次更新怎么一次全更新？",
    "打开「我的 → 目录变更中心」，滑到「这次更新」：如果这次发新版的 App 里有你已经装了、又有新版的，标题下会出现「更新这次更新里已装的（N 个）」按钮，N 只算店内、没被你忽略更新、真有新版的。点它先弹确认，写清个数、安装包总大小、已经在下载的几个不动、其余几个不动；确认后这 N 个排进下载队列，下完在下载队列或「更新」页自己点安装，不会自动装。没装的、已最新的、外链、被忽略的和目录里找不到的都不动；没有可更新的按钮就不出现，逐行进详情和这次新增整批收藏照旧。",
    null, null,
),    FaqItem(
    "开始使用",
    "应用健康体检里的问题怎么直接处理？",
    "打开「我的 → 应用健康体检」，每张有问题的卡里，每条问题说明下面都有一个下一步按钮：写「去更新」的点一下就把新版排进下载队列（已经在下的不会重复排，下好的直接打开安装，外链 App 只进详情走官方页，不会在店里排队；离线模式或下载计划拦下时卡里会写清原因）；写「看权限解读」的点一下打开系统应用设置，去系统设置里关不需要的权限，关完回来重新检查；写「看看替代品」或「看看详情」的点一下进这个 App 的详情，同类推荐在详情页下面。没发现问题的卡和以前一模一样，分数和问题判定都没变。",
    null, null,
),    FaqItem(
    "开始使用",
    "月报里最费流量的 App 怎么看详情？",
    "打开「我的 → 存储与流量月报」，选一个有下载的月份，滑到「这个月最费流量的 App」：前五名每一行都能点，点哪一行就进哪个 App 的详情，名字下面写着这个月共用了多少流量、下载了几次，下面的比例柱照旧。上面「流量都走的什么网络」卡里，最大的一次下载也有一行带箭头的入口，点一下同样进详情。榜上的 App 如果已经不在目录里，行里会写「已不在目录里」并且点不动；外链 App 点进去也只是详情，照旧只跳官方页。月报的数字、导出和存储占用都不变。",
    null, null,
),    FaqItem(
    "开始使用",
    "为你推荐顶部的口味卡是怎么算的？",
    "打开「我的 → 为你推荐」，列表最上面有一张「你的口味」卡。它按你目录里还在的收藏、你给过的评分（其中 4 星以上的会更影响推荐）和已装的 App 推算：偏爱分类前三名带比例柱，柱子旁边的「偏爱度」是加权分、不是 App 个数；下面还列常看作者前三名。还没收藏、打分或装过目录里的 App 时，卡里会写还不了解你的口味、先按质量和活跃度推荐。收藏和评分里的 App 如果已经不在目录里，卡里会照实说。全部在本机计算，不上传，推荐排序和换一批都不变。",
    null, null,
),    FaqItem(
    "开始使用",
    "更新页点全部更新为什么先弹确认？",
    "打开「更新」页，点汇总卡里的「全部更新」或「只更新小包」会先弹确认，写清这次排几个 App、安装包合计约多大，另有几个已经在排队、下载、校验或待安装（不会重复排），几个官方外链要去官方页下、几个被你忽略了更新（都不动）；没记大小的也会写清几个：全部更新时它们照样排、只是合计没算它们，只更新小包时它们不排进来。更新日志页的全部更新和更新策略页的手动更新全部，确认里同样写清没记大小的个数。点「先不」什么都不排；确认后才排进下载队列，汇总卡下会多一行「已排队更新 N 个」的回音，下完自己点安装、不会自动装。店内更新全都在路上时，全部更新按钮会写清都在路上了并且点不动。逐个更新、忽略和恢复提醒都不变。",
    null, null,
),    FaqItem(
    "开始使用",
    "我的评分里的星级分布怎么用？",
    "打开「我的 → 我的评分」，汇总卡下面有一张「星级分布」卡：5 星到 1 星再加「没打分，只写了笔记」共六行，每行写这一档有几个、带一条比例柱，六行加起来就是你的全部评分（已经不在目录里的也算在内）。点任意一行，下面列表只剩这一档，这一行会高亮；再点同一行恢复全部。它和上面的搜索一起筛，两个条件都满足才出现；一起筛空了会写清，并能一键清掉搜索和星级。这一档暂时是 0 个的行点不动。复制全部评分仍然是全部，不受星级和搜索影响，评分和笔记只存在这台手机上。",
    null, null,
),    FaqItem(
    "开始使用",
    "下载记录里的结果分布怎么用？",
    "打开「我的 → 下载记录」，搜索框下面有一张「下载结果分布」卡：「下成了（已校验）」和「没下成」两行，每行写这一类有几条、带一条比例柱，两行加起来就是你的全部下载记录，和顶部汇总行是同一份个数。点任意一行，下面列表只剩这一类，这一行会高亮；再点同一行恢复全部。想只看没下成的、接上全部重新下载或只清没下成时最方便。它和上面的搜索一起筛，两个条件都满足才出现；一起筛空了会写清，并能一键清掉搜索和结果筛选。这一类暂时是 0 条的行点不动。上面的全部重新下载、只清没下成、清空记录还是管全部记录，不受筛选影响。",
    null, null,
),    FaqItem(
    "开始使用",
    "订阅管理里怎么看一位作者的全部 App？",
    "打开「我的 → 订阅管理」，滑到「订阅作者」，每一行下面都有「看他的 N 个 App」，N 就是这位作者在目录里收录的个数，和行上「收录了 N 个」是同一个数。点开就在原地展开他的全部 App，每行写清分类、目录版本和你装没装：装了的写已装版本、有新版会明说，官方外链会标明要去官方页下。点任意一行进详情，再点一次按钮收起。名单超过十五个先露十五个，点「展开全部」看完。展开看名单不会订阅也不会退订，订阅还是行右边那个开关；搜作者名和只看已订阅都照旧。",
    null, null,
),    FaqItem(
    "开始使用",
    "已装清单里怎么先清占地方最大的几个？",
    "打开「我的 → 已装清单」，汇总下面有一张「占地方大户」卡：你装的 App 里最大的三个逐行列出来，每行写它占多少、占全部已装的百分比，卡上还写清这三个一共占多少。点任意一行进它的详情；想腾地方，点「勾选这三个去卸载」就会进多选并把这三个先勾好，上面点「卸载所选」后确认框会写清一共能腾多少，系统再逐个弹卸载确认，不是一次全删，中途取消就停。进多选后还能再勾别的、或取消其中一个；退出多选会清空勾选。搜索、排序和只看有新版都不影响这张卡，它永远看全部已装里最大的三个；只装了一个 App 时不显示这张卡。",
    null, null,
),    FaqItem(
    "开始使用",
    "排队下载的怎么让它下一个先下？",
    "打开「我的 → 下载队列」，排队中的每个 App 都会写清排第几个、共几个在等，排在最前面的会明说「下一个就下它」。想让某个先下，点它那一行的「下一个先下它」，它就挪到队首，下一个轮到它；其余排队的相对顺序不变，正在下载的不受影响，也不会多排一份。全部暂停时也能先调顺序，点「继续全部」后就按新顺序下。已经在队首的没有这个按钮；刚开始下或刚取消的也不在排队里了，同样没有。",
    null, null,
),    FaqItem(
    "开始使用",
    "更新日志聚合里全部更新会不会把已在下的再排一遍？",
    "不会。打开「我的 → 更新日志聚合」，汇总行的「全部更新」只数还没在路上的店内新版，点开先弹确认：写清更新几个、安装包合计约多大，另有几个已经在排队、下载、校验或待安装的不会重复排，几个官方外链要去官方页下、几个被你忽略了更新的都不动。点「先不」一个都不排；确认后只把还没在路上的排进下载队列，下完自己点安装，不会自动装，排完汇总下面会写已排队更新几个。店内新版全都在路上了时按钮会变灰写明都在路上了，不用再点。逐行展开看更新说明、这个先不更新和恢复提醒照旧。",
    null, null,
),    FaqItem(
    "开始使用",
    "桌面小部件预览里的更新能点吗？",
    "能。打开「我的 → 桌面小部件」，顶部预览卡里前三条待更新逐行带箭头，点一行直接进那个 App 的详情，不用再往下翻列表找同一行；没有待更新时预览里放的是推荐，同样逐行能点。卡里只要有一行能点，下面会写明点一行看详情。小部件快照有点旧、某个 App 已经不在目录里时，那一行不带箭头、保持纯文字，点「立即刷新」生成新快照后再看。预览还是待更新优先、只放前三条，添加到桌面和下方待更新、推荐列表照旧。",
    null, null,
),    FaqItem(
    "收藏与清单",
    "星标过的 App 能一次全收藏吗？",
    "能。打开「我的 → GitHub 账号」，登录后在「我星标的」下面，只要还有星标过但没收藏的 App，就会有一颗按钮写明把还没收藏的几个收进我的收藏。点它先弹确认，写清将新增几个、已经收藏的几个不动，只加不删，分组和标签都不动；确认后一次全收进「我的收藏」，收完有回音，按钮自己消失。还没收录进目录的星标不在这次里面，它们照旧单独列在下面，点一行去 GitHub 仓库页。星标本身不会被改动，下载这几个的按钮也照旧。",
    null, null,
),    FaqItem(
    "开始使用",
    "推荐里不感兴趣的 App 怎么让它别再出现？",
    "打开「我的 → 为你推荐」，每张卡下面有一颗「不感兴趣，不再推荐这个」。点一下这个 App 当场从推荐里消失、后面的补上来，以后首页的推荐条和推荐页都不再推它。点错了就点上方回音行里的「撤销」；藏多了，页里会写清你已隐藏几个，点「全部恢复」就全回来，顺序和隐藏前一样。隐藏只影响推荐，不会取消收藏、不会改评分，口味卡的推算也不变；名单只存在这台手机上，不上传。推荐全被藏空时，页面会明说并给全部恢复的按钮。",
    null, null,
),    FaqItem(
    "收藏与清单",
    "已装的 App 能一次全收藏吗？",
    "能。打开「我的 → 已装清单」，只要还有装了但没收藏的 App，汇总卡下面就会有一颗按钮写明把还没收藏的几个已装收进我的收藏。点它先弹确认，写清将新增几个、已经收藏的几个不动，只加不删，分组和标签都不动，也不会卸载任何 App；搜索和只看有新版不影响这次收藏，数的是全部已装。确认后一次全收进「我的收藏」，收完有回音，按钮自己消失。换机或重装前收一次，再去我的收藏导出，就是一份能带走的已装清单。批量卸载多选进行中这颗按钮会先藏起来，退出多选就回来。",
    null, null,
),    FaqItem(
    "开始使用",
    "从分类深度或对比点进详情，返回会回到哪？",
    "回到你刚才那一页。在分类深度、为你推荐或应用对比里点开一个 App 看详情，按返回（或详情左上角的返回）就回到刚才的分类深度（还是你选的那个分类）、推荐页或对比表，不会掉回首页或「我的」重新找入口。详情里再点对比、对比里再点详情也一样，返回是一层一层退，不跳层。搜索和「我的」子页点进详情本来就是这样，这次把这三页也补齐了。",
    null, null,
),    FaqItem(
    "订阅与提醒",
    "订阅命中的新应用能一次全收藏吗？",
    "能。打开「我的 → 订阅管理」，「最近命中的新应用」标题下面有「把还没收藏的 N 个命中收进我的收藏」，点开先确认个数：写清将新增几个、已经收藏的几个不动，只加不删、分组标签不动，订阅和提醒也不受影响，不会下载或排队。确认后一次全收进「我的收藏」，收完会写清新增几个，按钮自己消失。列表收起只露前十个时，数的也是全部最近命中，不会漏。全部收藏过了按钮就不出现。",
    null, null,
),    FaqItem(
    "我的收藏",
    "收藏个数比名单多，多出来的去哪了？",
    "多出来的是以前收藏、现在目录里找不到的 App：收藏个数数的是全部收藏，名单只列目录里找得到的。打开「我的 → 我的收藏」，这时名单上面会多一张卡，写清几个收藏不在当前目录里并列出它们，目录刷新后可能回来，不清也不影响使用。点「清掉这 N 个不在目录的收藏」先确认个数，在目录里的收藏一个不动，标签和分组记录留着，以后目录里回来重新收藏还在，也不会卸载任何 App。目录还没加载出来时不会误报。",
    null, null,
),    FaqItem(
    "我的评分",
    "评分里有不在目录的，怎么一次清掉？",
    "打开「我的 → 我的评分」，有评分不在当前目录里时，名单上面会多一张卡，写清几条、列出它们，并说明目录刷新后可能回来、不清也不影响使用。点「清掉这 N 条不在目录的评分」先确认个数，写清评分和笔记一起删、删了找不回来，在目录里的评分和笔记一条不动，收藏、标签和分组也不受影响，也不会卸载任何 App。目录还没加载出来时不会误报；想留着笔记就先复制全部评分再清。",
    null, null,
),    FaqItem(
    "已装清单",
    "手机上装了目录里没有的 App，在哪看？",
    "打开「我的 → 已装清单」，汇总卡下面会多一张「目录里没有的已装 App」卡，手机上装了但目录里找不到的单独列出来，写清共几个、每个的名字、包名和版本。只列能在桌面打开的、非系统自带的，系统应用和 TuxunOpen 自己不算；这类 App 店里管不了更新，点一行直接打开它，行尾按钮复制包名。默认列前十五个并写明共几个，点「看全部」展开。目录还没加载出来时不会误报，目录里一个没装时这张卡照样列。搜索、排序和只看有新版不影响这张卡，批量卸载多选时它不出现。全部只在这台手机上读，不上传。",
    null, null,
),    FaqItem(
    "我的收藏",
    "一个标签不用了，怎么整批删掉？",
    "打开「我的 → 我的收藏」，标签行里点「管理标签」，每个标签一行、写清几个收藏带着它，点那一行的「删除」。先弹确认，写清会把这个标签从几个收藏上摘掉、删了找不回来想恢复只能重新打，收藏本身、分组和其它标签都不动，也不会卸载任何 App。确认后整批摘掉，回音报实际摘掉几个；再打开管理标签这一行就没了。刚才正按这个标签筛收藏的话，筛选会自动取消、回到全部收藏，不会筛成空。取消确认什么都不变；只想摘掉一个 App 的标签，照旧在它下面点「打标签」改。",
    null, null,
),    FaqItem(
    "下载与安装",
    "详情里「装在你手机上」的时间是哪来的？",
    "打开一个已经装在这台手机上的 App 的详情，信息卡里多一行「装在你手机上」，写清首次安装和最近更新的时间，两个是同一时刻就只写一句。时间是这台手机的系统记的，不是商店记的：卸载后重新装会从重装那次重新算起，换过手机旧时间也不会带过来。没装的 App、或者系统没记下时间的，这一行就不出现；从官方页装的外链 App 只要装在这台手机上，也照样写。点行尾的问号能看这段说明。",
    null, null,
),    FaqItem(
    "我的收藏",
    "未分组的收藏怎么一次全放进一个组？",
    "打开「我的 → 我的收藏」，点分组行里的「未分组」，下面会多一行写清未分组共几个，点「一次放进一个组」，再点要放进的那个组，未分组的就一次全进去，不用逐个点「移动分组」。只移未分组的这些：已在别的组里的、标签和收藏本身都不动，不在当前目录的收藏也不顺带移。一个组最多装 10000 个，装不下的留在未分组，回音会写清实际放进几个、还剩几个。还没有分组时对话框里能直接新建，建好再回来整批放；点「取消」什么都不变。",
    null, null,
),    FaqItem(
    "详情",
    "详情页的分类标签能点吗？",
    "能。详情页信息芯片行里写着「分类：工具 ›」这样的那块就是入口，点一下直接到分类页、选好这个分类，名单是整个分类，不用退回首页再找分类页签。从搜索、分类深度、为你推荐或对比里点进的详情也一样，点它就落到分类页，不会被刚才那一页挡住。跳过去之前在分类页里搜过的词会清掉，看到的是整个分类，排序选择不动；想回刚才的 App，用最近看过或搜索再进去就行。官方外链的 App 也能这样跳，它的分类在分类页里照样有。",
    null, null,
),    FaqItem(
    "详情",
    "详情页的校验值和签名指纹怎么复制？",
    "打开任意 App 的详情页，点「看技术细节」展开。官方提供了校验值的，下面有「复制校验值」按钮，点一下整串就复制好了，提示「校验值已复制」；官方没提供的只写说明、没有这个按钮。装在你手机上的 App，还会多一行「已装版签名指纹」和「复制签名指纹」按钮，同样点一下整串复制。复制失败会有提示，不会假装成功。校验值是官方给安装包算的指纹，签名指纹是你手机上已装那份的签名，两串不一样是正常的，别拿来互相核对。",
    null, null,
),    FaqItem(
    "批量管理",
    "勾选的 App 怎么一次关更新提醒？",
    "打开「我的 → 批量管理」，勾选一批 App，按钮排里「批量开更新提醒」旁边有「批量关更新提醒（N 个开着）」，N 是勾选里确实开着提醒的个数。点它先弹确认，写清勾选共几个、将关掉几个、没开的几个不动；确认后一次全关，回音报实际关了几个，勾选还留着。关掉后不再单独提醒；全局更新提醒开着时仍可能按全局提醒，想彻底先不更新用旁边的「先不更新」。没勾选、或勾选的都没开提醒时按钮禁用并写清原因。详情页「更新提醒」芯片和订阅管理逐行取消照旧，收藏、标签、分组、忽略名单都不动。",
    null, null,
),    FaqItem(
    "首页",
    "首页区块怎么一次置顶或置底？",
    "打开「我的 → 首页区块」，排在中间的每个区块卡片下面有「置顶」和「置底」两个小按钮，点一下这一行就直接到最上面或最下面，不用点上、下箭头一格一格挪（首页一共 22 个区块，挪到底要点二十来下）。已经排在最前或最后、一步就能到的那一侧不出现按钮，免得点了没变化。置顶置底只动这一个区块的位置，其它区块的相对顺序和显示、隐藏都不变，藏着的区块也能置顶置底；改完回首页立刻生效，头部会回一句已置顶或已置底。想恢复成刚装好时的样子，用页面上面的「恢复默认顺序和显示」。",
    null, null,
),    FaqItem(
    "下载",
    "下载记录清空全部会清掉什么？",
    "打开「我的 → 下载记录」，顶部「清空全部记录（N）」的 N 是全部记录的条数，一条记录都没有时这个按钮不出现。点它会先弹确认，写清共几条、成功几条、没下成几条；不管你现在用搜索或结果分布筛着看哪一类，清的都是全部记录，不是只清眼前这几条。确认后全部清掉、不能恢复，清完会回一句实际清了几条。清的只是记录，App 本身和离线安装包都不受影响。只想清没下成的，用旁边的「只清没下成的」，成功的会留着；在确认框点「先不」，什么都不变。",
    null, null,
),    FaqItem(
    "下载",
    "月报里和上月比是怎么算的？",
    "打开「我的 → 存储与流量月报」，汇总卡里多了一行和上月的对比：这个月下载的流量比上月多还是少、下载次数多还是少几次，用的就是月报里这两个月本身的数字，不另算一套。切到别的月份，这一行跟着所看的月份和它的上一个月比。看的是本月时还会提醒你本月还没过完、和上月整月比只能参考；上月一条下载记录都没有时只会写没法比，不会拿没记录当零来算差值；近十二个月里最早的那个月没有上一个月可比，这一行就不出现。",
    null, null,
),    FaqItem(
    "下载",
    "清空日志会清掉什么？",
    "在「我的 → 关于 → 侦错」，「清空日志」一行会先写清已保存日志有多大，点它先弹确认：清掉不能恢复，想留一份先点上面的「导出日志」，点「先不」什么都不变。清的只是保存下来的运行日志，上次崩溃记录不在这次清的范围、不会动，它有自己的清除按钮。确认清完会回一句实际清了多少；一条日志都没有时，这一行会明说现在没有已保存的日志，点它只回一句没什么可清。",
    null, null,
),    FaqItem(
    "下载",
    "性能页一键档位现在是哪一档怎么看？",
    "打开「我的 → 性能与内存」，「流畅与省流量」卡里一键档位有三档：流畅优先是总是预加载、每次最多 120 张；均衡是仅 Wi-Fi 预加载、每次最多 60 张、不预加载截图；省流量是不预加载、不预加载截图。卡上会写「现在是」哪一档，对应按钮带「（当前）」。如果你在下面手动改过图片预加载的策略、张数或截图开关，和整档对不上了，这里会如实写自定义，不会冒充某一档；点任意一档就能切回去，下面逐项设置照旧能再改。离线模式开着时预加载照旧暂停。",
    null, null,
),    FaqItem(
    "下载",
    "下载重试每次等多久、总共最多等多久？",
    "打开「我的 → 设置 → 下载与目录 → 下载失败自动重试」，两组选项下面有「重试等待预览」：逐行写第几次重试前等几秒，最后一行写全部失败时光等待合计最多几秒。等待是第一次等你选的秒数、之后每次翻倍、最多等 60 秒封顶，预览和下载时实际等的是同一套数，改选项当场跟着变。合计只是等待，不含下载本身花的时间；中间成功一次就停，后面的等待不会走完。只有网络这类临时失败才自动重试，已下载的部分保留接着下。选「不自动重试」时预览会明说不会自动等，等你手动点重试。",
    null, null,
),    FaqItem(
    "下载",
    "离线安装包能先验一验再装吗？",
    "能。打开「我的 → 离线安装包」，目录里找得到的完整安装包每行有「验一验这个包」，点一下当场核包名对不对得上目录，目录给了校验值时还会核文件校验值对不对得上，结果就写在这一行下面。用的和下载时同一套校验，不会两边结论对不上。目录没给校验值的包会明说只核了包名、没法再核文件有没有被换过。验出问题会写清具体哪不对，先别装，删掉重新下载一份更稳妥；验只是提醒，不会拦你安装。没下完的、目录里找不到的和正在下载的包没有可比的参照，不出现这个按钮。",
    null, null,
),    FaqItem(
    "更新",
    "更新前能看新版包比已装的大多少吗？",
    "能。已装的 App 有店内新版时，打开它的详情页，「信息」卡里有一行「新版包大小」：已装包多大、新版安装包多大、比现在大多少或小多少，一行写清，空间紧时更新前心里有数。这是安装包大小的对比，下载流量大致按新版包大小走；装完实际占多少还含数据和缓存、由系统决定，可能和这个差不一样。官方外链、已经忽略了更新、已是最新版，或者任一大小没记录时，这一行不出现，不会编一个差出来。",
    null, null,
),    FaqItem(
    "设置",
    "设置备份能存成文件、从文件导入吗？",
    "能。打开「我的 → 设置 → 设置备份」，点「存成文件」选个位置，备份就存成 TuxunOpen-设置备份.json，内容和导出分享、复制的是同一份。换机或重装后点「导入备份」，弹窗里点「从文件选备份」选这个文件，内容会填进导入框，先看预览里这份备份有什么，确认无误再点「导入」，不会选完文件就自动恢复。文件超过一百万字、是空文件或读不成时，会当场写清原因，现有设置不动。分享、复制、粘贴和从剪贴板粘贴照旧能用。",
    null, null,
),    FaqItem(
    "找应用",
    "许可证展开的名单只能看前十五个吗？",
    "不是。打开「我的 → 许可证说明」，点任意一种许可证的「看这 N 个 App」，先露星标最高的 15 个，名单下面有「再看 30 个（已看 15 / 共 N 个）」，点一次多露 30 个、按星标顺序往下翻，直到看完；看完按钮变成「收起，只看星标最高的 15 个」。这种许可证总共不超过 15 个时名单直接全露、没有这个按钮。换一种许可证展开会从前 15 个重新看起，名单顺序和计数都不变。",
    null, null,
),    FaqItem(
    "找应用",
    "商店统计的数字能复制出来吗？",
    "能。打开「我的 → 商店统计」，顶部卡下面有「复制统计摘要」和「分享统计摘要」，把共收录几个、收录方式（人工精选/自动发现）、下载方式（店内直下/官方外链）、星标总数、有截图图标的个数和平均安装包大小拼成一段话，复制后粘贴到聊天里就能发，不用截图。摘要里的数字和卡上显示的是同一份，目录还没加载出来时这两个按钮不出现，不会复制一份全是零的假摘要。",
    null, null,
),    FaqItem(
    "下载",
    "流量统计里近 14 天的柱子能点吗？",
    "能。打开「我的 → 流量统计」，「近 14 天」卡里每一天的柱子都能点：点某一天，那一行会亮起来，卡底写清完整日期、那天下载了几次、一共多少流量、占近 14 天的百分比，是这两周最多的一天还会标出来。再点同一天就收起，点别的天直接换过去。某天没有下载记录会明说没有，不编数字；清掉流量记录后选中也会跟着清掉。占比的分母就是这 14 天柱子本身的合计，和图上是同一份数据。",
    null, null,
),    FaqItem(
    "目录",
    "目录分布里最大包和最小包能点吗？",
    "能。打开「我的 → 目录分布」，顶部卡的数字下面有「包最大和最小的」两行：最大包和最小包各一行，带图标、名字、简介和包大小，点任意一行直接进那个 App 的详情页。这两行读的就是以前段落里写的最大、最小，只算目录里标了体积的 App，体积未知的不会被算进来；如果目录里只有一个标了体积的 App，最大和最小是同一个，就只摆一行并写明。分布的九个维度和分享文本都不变。",
    null, null,
),    FaqItem(
    "目录",
    "目录健康度里缺校验值和缺体积的名单在哪？",
    "打开「我的 → 目录健康度」，顶部卡里「店内包有校验值」「店内包有体积信息」两个数字下面，现在多了「缺校验值」和「缺体积信息」两组名单，和缺图标、缺截图、缺权限清单同款：标题写清缺几个，先露前 8 个，点「展开全部」看完，点任意一行进那个 App 的详情页。两组只算店内直下的 App，官方外链不在店内下载、不算进来；名单个数和顶部数字互补，相加就是店内总数。缺校验值是官方没提供、下载后没法靠校验值核对文件，安装前核对包名与签名；缺体积是目录没标包大小、下载前看不到要多少流量。哪一组一个都不缺时，会写明这一项全齐了。",
    null, null,
),    FaqItem(
    "详情",
    "详情页版本历史里的更新节奏是怎么算的？",
    "打开任意 App 的详情页，滑到「版本历史」，卡片最上面多了一行「更新节奏」：有日期的几次发布、平均约隔多少天一次、最长一次隔了多少天。日期取当前版加上版本历史里每条的发布时间，和下面每行显示的日期是同一份；目录里没记日期的发布不算进来，同一天发了多次只算一次。能算的日期不到两个时这一行不会出现，不会编一个节奏出来。离线目录只留最近 3 条历史时，句首会写明「按目录里最近几条算」，联网刷新目录后就是按完整历史算。平均间隔是第一次到最后一次的跨度除以间隔数、四舍五入到天。",
    null, null,
),    FaqItem(
    "更新",
    "更新策略里等着更新的合计算了哪些包？",
    "打开「我的 → 更新策略」，顶部卡写着现在有几个更新等着、安装包合计约多少。合计下面多了一行口径：这几个待更新的 App 里，几个在目录里标了安装包大小、几个没标。合计只把标了大小的加起来，没标大小的按 0 算，所以只要有没标的，实际要下的流量就会比合计大，那一行会写明。全部标了大小时，合计就是全部安装包加起来的；全都没标时，那一行会说合计算不出来。没有更新等着的时候这一行不会出现。待更新名单还是原来那份：店里直下、已装有新版、没被你忽略的更新，官方外链不在里面。",
    null, null,
),    FaqItem(
    "更新",
    "详情页的「更新怎么判」是什么意思？",
    "打开一个已经装在手机上的 App 的详情页，信息卡里多了一行「更新怎么判」。商店判有没有更新，先比版本代码：目录和你手机上两边都有代码时，代码大的算新版，代码一样就不算有更新，哪怕版本名看着不一样；你手机上的代码比目录大时也不会判定有更新，目录这版代码更小。目录没给版本代码时，才退回去比版本名，那一行会写清目录和你手机上的版本名各是多少。判定有更新但你忽略过的话，那一行还会补一句你忽略了这个更新、所以不提醒。没装的 App 没有这一行。判定口径和「更新」页是同一套，这一行只是把依据摆出来给你核对。",
    null, null,
),    FaqItem(
    "详情",
    "详情页权限写着目录还没收集是什么意思？",
    "打开一个还没装的 App 的详情页，如果目录还没收集到它的权限清单，权限区会写「权限 · 目录还没收集」，下面说明列不出来、不代表它不要权限。以前这种情况整个权限区直接不出现，看不出是真不要权限还是目录没收集到。现在明说没收集，装的时候系统会把权限列给你确认，装之前别把没收集当成没权限。目录收集到了的 App 照旧列出每一项和要留意的权限；已经装了的 App 读的是你手机上那版的权限，真没声明会写已装版本没有声明任何权限。",
    null, null,
),    FaqItem(
    "应用对比",
    "应用对比里的链接健康是什么意思？",
    "应用对比表里「链接健康」这一行，是目录每天检查每个 App 链接的结果：满分 100 分、没发现问题会写「100 分，没发现链接问题」；分数不到 100 或者查出问题，会把问题写出来，比如下载链接已经打不开了、官方页面链接已经打不开了，后面带一句这是目录上次检查的结果、现在可能已经恢复。还没打分的写「还没打分」，不算 0 分、也不代表没事。分数高的一边在小结里算占优一项，任一边还没打分就不分高下。这一行和详情页的「链接状态」是同一份检查结果，以前对比表里没有，两个 App 摆一起选时还得逐个点进详情核链接，现在摆在一起一眼看清。只看不一样的开关和分享出去的对比文本也都带这一行。",
    null, null,
),    FaqItem(
    "详情页",
    "详情页的「同分类里算大算小」是什么意思？",
    "详情页信息卡里「同分类里算大算小」这一行，是拿这个 App 的安装包和同分类的包比大小：比如写「在「工具系统」里排第 123 大，比 96% 的同类包大（共 2900 个标了大小）」，就是同分类里目录标了大小的包一共 2900 个，这个包排第 123 大。最大的一档、最小的一档会直接写明。只数标了大小的包，没标大小的不算进来、也不按 0 算；一样大的算同一档。官方外链的 App 不在店里下、大小口径不一样，所以不摆这一行；目录没标大小的也不摆，不编名次。名次按目录标的大小排，实际下载的大小可能略有出入。以前详情页只写这个包多大，流量和空间紧时判断不了它在同类里是不是大户，现在摆出来一眼看清。",
    null, null,
),    FaqItem(
    "详情页",
    "详情页的「资料完整度」是什么意思？",
    "详情页信息卡里「资料完整度」这一行，说的是商店对这个 App 的资料收集齐了没有，不是给 App 本身打分。比如写「85 分 · 还缺截图、权限还没收集」，就是目录收集时按图标、截图、权限、版本历史、校验值、介绍六项打了 85 分（满分 100），现在这条记录还缺截图、权限还没收集到。六项都齐了会直接写明。写「权限还没收集」是商店还没收集到，不代表这个 App 不要权限，装之前照旧看权限区和系统安装界面。官方外链的 App 不在店里下、没有店内校验值这一说，所以不算缺。目录还没给这个 App 打分时不摆这一行，不编分数。资料缺一点不拦下载，按钮照旧能点。以前这个分数只在应用对比和分类深度里能看到，下载前最该看的详情页反而没有，现在摆出来一眼看清。",
    null, null,
),    FaqItem(
    "许可证",
    "许可证说明里「店内可下、官方外链」是什么意思？",
    "「我的 → 许可证说明」里每种许可证的卡片，除了写目录里有多少个 App 用这种许可证，现在还多一行拆分，比如「店内可下 812 个 · 官方外链 3 个」。店内可下的是许可证允许、能在商店里直接从官方链接下载的；官方外链的是许可证不允许店内提供、只能点按钮去作者官方页下的。两个数加起来就是卡上写的总数，数的是同一份目录名单。全都能在店内下、或全都只能去官方页时，会直接写明，不写「0 个」凑数。目录里暂时没有 App 用这种许可证时不摆这一行。这一行只是把原来的总数拆开看，不改变任何 App 的下载方式：外链的照旧去官方页，不会因为摆在这里就变成店内下载。",
    null, null,
),    FaqItem(
    "流量",
    "月报里「下成了、没下成白花了」是什么意思？",
    "「我的 → 存储与流量月报」页头卡里，摘要下面多了一行，比如「下成了 12 次共 340 MB；没下成 2 次，白花了 18 MB。」下成的是这个月真正下载成功花掉的流量，没下成的是下载失败也花掉的流量，两个数加起来就是页头写的这个月总流量，数的是同一份流量记录。全都下成时会直接写明没有白花的流量；一次都没下成也会直说。没下成但几乎没花流量时写「没花什么流量」，不拿「0 B」凑数。这一行只是把原来的总数拆开看，不改变任何下载设置；想少白花流量，可以看看下载记录里没下成的是什么原因。",
    null, null,
),    FaqItem(
    "更新",
    "小部件的更新数为什么和我看到的新版对不上？",
    "桌面小部件和「我的 → 桌面小部件」预览卡上的更新数，只数能在店内直接下的新版。还有两类故意没算进去：一类是你忽略的更新，不取消忽略就不会提醒；另一类是外链 App 的新版，店里下不了，要去官方页更新。所以标题写「都最新」时，可能还有这两类新版在那儿。从这一版起，小部件页预览卡下面会把这两类各有几个写清，比如「上面的更新数没算两类：你忽略的更新 2 个；外链 App 有新版 1 个，要去官方页更新。」两类都没有时不摆这一段。想处理忽略的更新，去更新页取消忽略；外链 App 点进详情跳官方页。",
    null, null,
),    FaqItem(
    "性能",
    "性能页的耗时趋势百分比是怎么算的？",
    "「我的 → 性能与内存」里每类耗时卡的结论句下面，从这一版起多一行准数，比如「最近平均比之前快 23%，这是最近最多 10 条和再往前最多 10 条成功记录的平均比出来的。」算法就是拿最近最多 10 条成功记录的平均耗时，和再往前最多 10 条的平均比，百分比向零截断，所以差不到 1% 时会写「基本一样，差不到 1%」。失败记录不算进平均。两边各要至少 3 条成功记录才算得出来，不够时那行会写清现在成功记录几条；一条成功记录都没有时不摆这一行。变快是主色、变慢是红色，结论句里原来的「最近变快了/变慢了」说法照旧。",
    null, null,
),    FaqItem(
    "通知",
    "通知中心能只标一类已读吗？",
    "能。「我的 → 通知中心」页头标题下面，从这一版起会把未读按类拆开写清，比如「未读里：应用更新 3 条 · 下载完成 2 条 · 目录变更 1 条。」只写有未读的类，三类加起来就是标题里的未读总数。至少两类有未读时，按钮里会多出「只标下载完成已读（2）」这样的按钮，点一下只把这一类标已读，其它类的未读和所有已读通知都不动，也不会删通知，标完会写清实际标了几条。只有一类有未读时不摆这个按钮，因为「全部标已读」标的就是它。搜索和「只看未读」只管下面名单，不影响页头的拆分和按钮。",
    null, null,
),    FaqItem(
    "更新",
    "更新日志聚合里为什么有的展开只有一句提示？",
    "因为那个 App 的作者这次没写更新说明，展开就只有一句「作者这次没有写更新说明」的提示，不是商店把说明弄丢了。从这一版起，「更新日志聚合」页头会先说清这批新版里几个写了更新说明、几个作者没写，比如「这 8 个新版里，5 个写了更新说明，3 个作者没写，展开也只有一句提示。」有写有没写时，按钮里还会多一个「只展开有说明的（5）」，点一下只展开写了说明的那几个，没写的不展开，点完会写清实际展开了几个。全部都写了或一个都没写时不摆这个按钮，「全部展开」就是它。没写说明的 App 进详情能看版本历史和官方发布页。被你忽略的更新也在名单和计数里，页头标题另有忽略数。",
    null, null,
),    FaqItem(
    "收藏",
    "未分组的收藏能单独分享吗？",
    "能。从这一版起，「收藏夹分享」页的「只分享某一个分组」卡里，各个分组下面多了一行「未分组（N 个）」，带复制和分享两个按钮，点一下就只发还没进任何分组的收藏，已分组的一个不带，标题写的是「未分组收藏」，朋友粘贴到收藏分享页就能导入。行上的个数就是实际发出去的个数，不在当前目录的收藏也算在里面、文本里只写它的 id。只有一个组都没有时不摆这一行，因为那时整个收藏夹全是未分组，页头「分享收藏夹」就是它；未分组为 0 时也不摆。分享和复制都不会改你的收藏和分组。",
    null, null,
),    FaqItem(
    "详情",
    "版本历史里包体积变化那一行怎么看？",
    "打开任意 App 详情页滑到「版本历史」卡，从这一版起更新节奏那一行下面多一行包体积变化，比如「包体积：现在 12.3 MB，比最早一条有大小记录的 1.2.0 版（8.1 MB）大了 4.2 MB（约 52%）。」现在多大是目录给的当前版安装包大小，对照的是版本历史里既标了大小又有发布日期的最早一条，行里写清了对照的是哪一版、那版多大，往下逐行就能核对。变小了会写小了多少，原始大小正好相等会写一样大；差不到 1% 时不写百分比。离线目录只留最近三条时句首会写「按目录里最近几条算」，联网刷新后按完整历史算。当前版没标大小、或旧版没有一条既有大小又有日期时，这一行不摆，不拿没记录的凑趋势。",
    null, null,
),    FaqItem(
    "应用对比",
    "应用对比里的校验值是什么意思？",
    "打开「我的 → 应用对比」选两个 App，对比表里从这一版起多一行「校验值」。写「目录有记录，下完能核对」的，说明官方给这个安装包留了 sha256 校验值，商店下载后会拿它核对文件有没有被换过；写「官方没提供，装前核对包名与签名」的，说明官方没给校验值，下载后没法靠它核对，安装前自己核对包名和签名指纹，详情页技术细节里能看能复制；写「官方外链，不在店内下」的，这个 App 不在店内下载，不算缺校验值。两边都是店内能下、只有一边有校验值时，有的那边在小结里记占优一项；两边都有、都没有或有一边是外链时不判占优。没提供校验值不等于文件有问题，只是少一道核对。导出对比表时这一行也一起带上。",
    null, null,
),    FaqItem(
    "已装清单",
    "已装清单页头三类数字怎么看？",
    "打开「我的 → 已装清单」，页头从这一版起把已装的 App 拆成三类写清。比如「其中 2 个有新版。另有 1 个有新版但你忽略了，不取消忽略就不会提醒。其余 9 个已是最新。」第一类是等着你更新的，和下面「只看有新版」按钮的个数是同一个数；第二类是出了新版、但被你点了先不更新的，商店不会提醒，想更新先去更新页恢复提醒；第三类是已经最新、不用管的。三类加起来正好等于页头写的已装总数，哪一类是零就不写那一截。以前只要等着更新的是零，页头就写「暂时都没有新版」，哪怕有被你忽略的更新也这么写，容易看错；现在只有三类里后两类也为零、真全是最新时，才写「暂时都没有新版，几个都是最新」。目录里没有的已装 App 不算进这三类，它们在页面下方单独列。",
    null, null,
),    FaqItem(
    "搜索",
    "搜索结果下面那句构成怎么看？",
    "在搜索页搜了词、或者选了分类之后，「找到几个」那一行下面从这一版起会多一句这批结果的构成，比如「这批结果里 3 个你已装，5 个没装、能在店内下，2 个没装是官方外链，要去官方页下。」三类加起来正好等于上面找到的个数，算的是全部结果、不是当前展开的那一页；哪一类是零就不写那一截。这批全是没装、能在店内下的，就不摆这一句；没搜东西也没选分类时也不摆，那时名单是整个目录、不是这批结果。已装的按手机上实际装没装算，和结果行上的已装状态是同一个口径。想直接下的挑「能在店内下」那批，官方外链的点进详情跳官方页下，商店不存包不镜像。",
    null, null,
),    FaqItem(
    "GitHub",
    "星标页批量下载为什么先弹确认？",
    "在「我的 → GitHub」星标名单上方点「下载这几个」时，从这一版起会先弹确认框，写清要下几个、总大小约多少、已装的和官方外链的各几个不动、已在下载或排队的几个不重复排。以前点下去就直接全排上队，星标攒得多时流量和空间要花多少事先看不见；其它批量下载早就先确认，这次把星标这批补齐。目录没标大小的会单独说几个没算进总数，实际会更大，不拿零凑数。确认了才排队，取消什么都不动；离线模式开着时照旧直接提示先关离线模式，不弹确认框。官方外链不在店内下，要去官方页，商店不存包不镜像。",
    null, null,
    ),    FaqItem(
    "首页",
    "首页最近看过清空为什么先弹确认？",
    "首页「最近看过」标题右边点「清空」时，从这一版起会先弹确认框，写清名单一共记了几个、清了找不回来，确认按钮就是「清空几个」，点「先不」什么都不动。以前点下去名单直接消失，误触就找不回来，也没有回音；其它整表清理早就先确认，这次把首页这个补齐。还有一个口径要说清：首页先摆最近 5 个、能展开看全，名单最多记 50 个；记的比眼前摆的多时（还没展开的、或已经不在目录的）确认框会明说没摆出来的几个也会一起清掉，不会只清看得见的这几个。确认后原位置会留一行「已清空最近看过的几个」；收藏、已装的 App 和下载记录都不动，之后再看 App 会从头重新记。只想去掉一个还是点那一行右边的关闭按钮。",
    null, null,
    ),    FaqItem(
    "应用健康体检",
    "体检页头的问题拆分怎么看？",
    "应用健康体检页头那句拆分，从这一版起把体检能查出的七类问题全写出来：有新版、可能停更、高风险权限、权限偏多、体积异常、体积和目录对不上、目录质量分偏低，哪一类是零就不写那一截。以前只写前四类，权限偏多、体积对不上、质量分偏低三类在页头看不见，只能逐行翻。口径也写清了：「共发现几项」是问题项总数，后面每类写的是占了这一类的 App 个数，一个 App 可能占好几类，所以各类个数加起来不一定等于项数，这不是数错。体检判定、扣分和逐行问题都没变，查不到的数据照旧不扣分、也不算问题。",
    null, null,
    ),    FaqItem(
    "分类深度",
    "分类深度趋势那几档怎么看？",
    "打开「分类深度」选一个分类，「分类趋势」卡里那句从这一版起把六档全写出来：近 30 天、近 90 天、近 180 天、近一年、超过一年、发布时间未知。以前近 180 天那一档数据层一直算、页面却没摆，看不出半年内发过版的有多少。前四档是累计数，短的含在长的里，比如近 30 天发版的也算进近 90 天和近一年，所以前四档不能加起来，加了会重复算；真正能加的是近一年、超过一年、发布时间未知这三档，加起来正好等于页头写的这个分类总数。发布时间未知为零时那一截不写，加总就只提近一年和超过一年两档。下面每根柱还是那个月发布的版本数（含历史版本），看作者还在不在维护，不是商店收录时间，也不是下载量。",
    null, null,
    ),    FaqItem(
    "存储占用",
    "存储占用页头那几项怎么看？",
    "打开「存储占用管理」，页头大卡「商店共占多少」下面那句从这一版起把六项全写出来：缓存（图标截图和其他缓存）、完整离线包、没下完的半成品、目录缓存、调试日志、本地记录。以前只写缓存、离线包、记录三项，可目录缓存（上次拉到的整份目录，通常好几 MB）和调试日志也算在总数里，三项加起来对不上总数，看着像数算错了。现在六项互不重叠、加起来正好是上面的总数；哪一项是零就不摆那一截，零不影响加总。一键清理能释放的也写清了动哪几项：缓存、完整离线包、半成品和日志，目录缓存和本地记录不动；没有可释放的就明说没有。下面的分项占用和复制占用清单口径没变，清理实际删的东西也没变。",
    null, null,
    ),    FaqItem(
    "离线安装包",
    "离线安装包页头那几类怎么看？",
    "打开「离线安装包」，页头汇总卡「共几个安装包，占多少」下面那句从这一版起把五类全写出来：还没装的完整包（能逐个装）、已经装好的完整包、没下完的包、目录里找不到的完整包、正在下载流程里的完整包，每类都写个数和占多少。以前页头只写总数，下面几个清理和安装按钮各带一个数，可那几个数口径互相重叠又各有排除（比如清理没下完的、清理已装好的都不碰正在下载的），加起来对不上总数，看不出这堆包由什么构成、哪类最占地方。现在五类互不重叠、加起来正好是上面的总数和总占用；哪一类是零就不摆那一截。按钮上的数口径没变，和页头对不上是正常的，句里也写明了。搜索和排序不影响页头，页头永远按全部安装包算；清理和安装实际动的东西也没变。",
    null, null,
    ),
    FaqItem(
    "下载记录",
    "下载记录能只清下成的吗？",
    "打开「下载记录」，页顶按钮行从这一版起多了一个「只清下成的（N）」，和原有的「只清没下成的」凑成一对。以前想只留没下成的慢慢重试，只能把成功的逐条删掉，或者清空全部记录连没下成的一起没了。现在点「只清下成的」会先确认：清掉成功几条、没下成的几条不动、清掉不能恢复，App 本身和离线安装包都不受影响；确认后只删成功的记录，没下成的原样留着。两种只清清完都会报实际清掉几条、另一类还留几条，不再清完没回音；没有可清的就明说一条没删。成功记录一条都没有时不摆这个按钮。全部重新下载、清空全部记录和逐条删除口径都没变。",
    null, null,
    ),
    FaqItem(
    "为你推荐",
    "详情页里能隐藏推荐吗？",
    "能。打开任意 App 的详情页，顶部卡片里「放进收藏分组」下面有一颗按钮：没隐藏过时写「不感兴趣，不再推荐这个」，点一下就隐藏，首页推荐条和为你推荐页都不会再推它，和在推荐页卡片上点隐藏是同一份名单。以前这个动作只有推荐页有，从别处点进详情看完不想要，得退回去在推荐名单里重新找到那张卡。现在详情里点完按钮会变成「已隐藏推荐，恢复它」，下面一行回音写清结果；已隐藏的 App 从搜索或收藏点进详情，也能直接在详情里恢复，不用去推荐页把藏的全部放回来。隐藏只影响推荐，收藏、评分、已装状态、订阅和忽略名单都不动；恢复只是让它可能重新被推荐，不保证马上出现。",
    null, null,
    ),
    FaqItem(
    "首页",
    "首页区块能一次全部隐藏吗？",
    "能。打开「我的 → 更多工具 → 首页区块」，页头大卡里有「全部隐藏（现在显示 N 个）」按钮，点开先确认：写清现在显示几个、藏着几个，确认后显示的全部藏起来，首页只剩目录状态等固定项，自己排的顺序保留不动。以前只有「全部显示」和逐个关开关，想把首页收拾成只剩一两个区块、或者从空白开始逐个打开重排，得对着二十来个区块逐个关。现在全部隐藏完，页头会写实际藏了几个，「全部显示」按钮随即出现，点它就能全回来，也可以逐个打开开关，或者恢复默认顺序和显示。一个区块都没显示时不摆这个按钮。",
    null, null,
    ),
    FaqItem(
    "收藏",
    "详情页里能给收藏打标签吗？",
    "能。打开任意 App 的详情页，收藏分组按钮下面有「给收藏打标签」按钮，已经有标签的会直接摆出来，比如「标签：常用、待试（点开改）」。点开和收藏夹里同款的打标签框：用逗号或空格分开，最多 12 个、每个最多 20 个字，常用、待试、工具、影音、游戏几个预设点一下就加上、再点去掉。以前打标签只能退回「我的收藏」在名单里找这一行，还没收藏的更要先收藏再去找。现在在详情里保存就行：还没收藏的打上标签会顺带收藏起来，收藏夹里就能按标签找它；清空保存就是去掉全部标签，收藏和分组不动。保存后按钮下面会写实际存下的标签，超过 12 个或太长的按清理后的真实名单报，不会假装全存下了。",
    null, null,
    ),
    FaqItem(
    "更新",
    "详情页里能先不更新吗？",
    "能。已装的 App 有新版时，打开它的详情页，顶部卡片里多一颗「这个新版先不更新」按钮，点一下就和在更新页逐行点忽略是同一份名单：更新页不再催这个新版，收藏、评分和已装状态都不动。以前这个动作只有更新页有，看完更新说明决定先跳过，得退回更新页在名单里重新找到这一行。已经被你忽略更新的 App，从搜索或收藏点进详情，按钮会写「已先不更新，恢复提醒」，点一下就回到更新页的待更新名单，不会自动下载。没装的和已经最新的 App 没有这颗按钮，页面和以前一模一样。",
    null, null,
    ),
    FaqItem(
    "已装",
    "目录里没有的已装 App 能进应用设置吗？",
    "能。打开「我的 → 已装清单」，最上面「目录里没有的已装 App」那张卡里，每一行行尾现在有两个按钮：一个复制包名，另一个齿轮按钮点一下就直达这个 App 的系统应用设置页，清缓存、强行停止、改权限都在那里。以前这张卡只有打开和复制包名，想清某个非目录 App 的缓存，只能自己去系统设置里在长名单里找；目录里有的 App 早就能这样直达，现在两边一样。点一行打开它照旧，搜索和排序照旧不影响这张卡。万一系统设置调不起来，页面会明说让你去系统设置里手动找，不会假装打开了。",
    null, null,
    ),
    FaqItem(
    "收藏",
    "收藏按标签筛时下载和更新只管这个标签吗？",
    "只管筛出来的这一批，而且从这一版起会明说。打开「我的 → 我的收藏」，选了某个标签（比如「待试」）或「未打标签」后，上面两行会变成「「待试」标签里 N 个还没装」和「下载「待试」标签还没装的（N）」，更新那行同理；点开确认框开头也写清范围只限这个标签、其它收藏不动，排队后的回音也带上标签名。分组和标签一起选时，两样都会写出来，比如「「常用」组＋「待试」标签」。以前名单其实一直是筛过的这一批，只是文案只提分组、选标签时写得像要下全部收藏，容易不敢点或误会。没选分组也没选标签时文案和以前一样，管的还是全部收藏；搜索词不改变这两行的范围，名单、个数和下载更新的判定都没变。",
    null, null,
    ),
    FaqItem(
    "对比",
    "应用对比小结会写清各占优哪几项吗？",
    "会。打开「我的 → 应用对比」选好两个 App，对比表上面的小结卡以前只报个数，比如「A 占优 3 项，B 占优 2 项」，到底占优在哪几项得逐行扫表找勾。现在小结下面多一行直接写名字，比如「A 占优的是：版本、星标、链接健康。B 占优的是：安装包大小、权限。其余 13 项没分出高下（两边一样、目录没数据，或本来就不判高下）」。某一边一项没占优会明说没有占优项，不会藏着。名单和个数是同一份对比表数出来的，顺序和表里一样，左右互换后名单跟着换边。分享、复制、存 Markdown 或 JSON 的小结里也带同一句，不会出现页面说一套、导出说一套。占优判定本身没变，比的还是目录资料，不代表哪个更好用。",
    null, null,
    ),
    FaqItem(
    "详情",
    "版本历史里能看出我装的是哪一版吗？",
    "能。打开一个已经装在手机上、又有旧版记录的 App 详情页，滑到「版本历史」：以前一排旧版本号，看不出自己装的是哪一版、落后几版。现在卡片最上面多一行，比如「你装的是 1.2.0 版，下面标出来了；比它更新的记录有 3 条（连目录最新版一起算）」，名单里你装的那行版本号后面也会标「你装的是这一版」。收起时只露最近三条、你装的那行藏在下面时，那一行会提醒展开全部就能看到。如果你装的版本太旧、这几条历史里没记到（离线目录只留最近几条，或目录没收录那一版），会明说标不出来，不会瞎指一行。装的正是目录最新版、还没装、或这个 App 没有版本历史时，页面和以前一样。更新判定和忽略名单都不变，这一行只是帮你找自己在哪一版。",
    null, null,
    ),
    FaqItem(
    "收藏",
    "收藏里能随机挑一个看吗？",
    "能。打开「我的 → 我的收藏」，下载和更新两行下面多了一行「不知道先看哪个？从现在这批 N 个收藏里随机挑一个」，点右边「随机挑一个」就从这批收藏里抽一个，直接打开它的详情页，返回后筛选、搜索和排序都还在，可以再点再抽下一个，不会连着抽到同一个。N 是现在筛出的个数：选了分组、标签、搜了关键词或只看还没装，抽的范围就跟着缩小，数字也跟着变，和下面摆出的名单是同一批。筛到只剩一个或一个都没有时这一行不出现，一个不用挑。目录里已经找不到的失效收藏不在名单里，也不会被抽中。收藏本身、分组和标签都不动，这只是帮你随便翻一个看看。",
    null, null,
    ),
    FaqItem(
    "对比",
    "对比完能直接收藏吗？",
    "能。打开「我的 → 应用对比」选好两个 App，对比表上面两张头卡里，安装按钮下面多了一个收藏按钮：没收藏时是空心心形加「收藏这个」，点一下就收藏，按钮当场变成实心心形加「已收藏，点按取消」；再点一次就取消收藏，和详情页、名单里的收藏开关是同一个。两边各自独立，收藏一边不会动另一边，也不用为了收藏点进详情再退回来。对比选择、占优小结和下载状态都不受影响，收藏后照旧能在「我的收藏」里找到它，分组和标签照旧在收藏页里管。",
    null, null,
    ),
    FaqItem(
    "侦错",
    "反馈问题时怎么一次报清版本和机型？",
    "打开「我的 → 关于」，滑到最下面「侦错」一组，「导出日志」下面多了一行「复制反馈信息」。点一下就把商店版本、目录共几个 App 和生成日期、安卓版本和机型拼成一段话复制好，粘贴到反馈里就行，不用自己逐个报、也不会报错。目录还没加载出来时会明说还没加载，不会报一个假的零。复制的内容里没有账号、收藏和已装名单，只有版本和机型这些定位问题要用的信息；点按之前什么都不会发出去，粘贴到哪里由你决定。复制没成会当场明说，再点一次就行。",
    null, null,
    ),
    FaqItem(
    "批量管理",
    "批量管理里怎么看勾选的共占多大？",
    "打开「我的 → 批量管理」，勾上几个 App，上面头卡标题下面会多一行：勾选的安装包共多大、批量卸载完大约能腾出多少，不用自己逐个加。算的是手机上现在装的这份安装包本身，不含 App 数据和分包，所以实际腾出的只会多不会少；哪个勾选项没记到大小会明说有几个没算进去，不会当成零糊弄。点「批量卸载」时确认框里也是同一句合计，取消就什么都不动。没勾选时这一行不出现，勾选、筛选和搜索照旧。",
    null, null,
    ),
    FaqItem(
    "目录",
    "覆盖报告里重复条目怎么核对？",
    "打开「我的 → 更多工具 → 目录覆盖报告」，如果目录里有共用同一个包名或条目 id 的 App，规模下面会出现「重复条目（要修）」一节。以前每组只把名字用顿号连成一行，同名的分不清哪条是哪条，也点不进去；现在每条都是单独一行，带图标、分类、作者、版本和来源，点任意一行就进那条条目自己的详情核对，返回后报告位置不变。没有重复时这一节不出现，报告的数字、分享和复制照旧。",
    null, null,
    ),
    FaqItem(
    "目录",
    "下架的 App 里怎么看哪个和我有关？",
    "打开「我的 → 目录变更中心」，这次目录更新里有下架时，下面会有「这次下架」一节，逐行列出下架条目的 id。以前看不出哪个是你收藏过、订过更新提醒或打过分写过笔记的；现在这几个会在行尾标出来，说明行还会先报一句其中有几个和你有关。标记只是提醒你商店不再更新它们，你的收藏、更新提醒和评分笔记都还留在这台手机上，不会被删掉；已经装在手机上的也不受影响。没有和你有关的时，这一节和原来一样。",
    null, null,
    ),
    FaqItem(
    "更新",
    "打过分的 App 有新版，能在我的评分里直接更新吗？",
    "能。打开「我的 → 我的评分」，你打过分或写过笔记、已经装在手机上、又有新版的 App，页头会先报一句全部评分里有几个能在店内直接更新，名单里那一行会写清已装哪一版、新版哪一版、安装包约多大，点「更新到新版本号」就排队下载，不用再点进详情或去更新页逐个找。官方外链的 App 不给店内按钮、被你忽略的更新不催、正在下载或排队的不会重复排；一个可更新的都没有时，这一页和原来一样。",
    null, null,
    ),
    FaqItem(
    "订阅",
    "订阅命中的新应用能在订阅管理里直接下载吗？",
    "能。打开「我的 → 订阅管理」，滑到「最近命中的新应用」，每张卡的介绍下面现在有一个按钮，就是分类和收藏名单行里同一个：还没装的点「下载」就排队，正在下载、排队、校验或待安装的会照实显示状态、不会重复排，下好了点「安装」，已经装好的写「打开」、有新版的写更新。官方外链的 App 按钮写「前往官方 GitHub」，去作者官方页下，不会在店内排队；离线模式开着时按钮会禁用并写明。点卡片其它地方还是进详情，全部收藏和展开全部都照旧。",
    null, null,
    ),
    FaqItem(
    "收藏",
    "名单里能直接收藏吗？",
    "能。首页、分类、搜索、更新、新收录和许可证说明的名单行，右上角对比按钮上方现在有一颗心：没收藏是空心，点一下当场变实心红、收藏好，不用点进详情再返回；已收藏的点一下取消，分组和标签记录不会删，再收藏回来还在。官方外链的 App 也能收藏（只是记名单，下载仍去官方页），正在下载的收藏不影响下载。我的收藏名单本身不放这颗心，免得取消收藏行当场消失丢位置，在那儿用行下的「取消收藏」按钮。详情页同一作者和同类推荐、更新日志、分类深度榜单、更新策略等着更新的行也都有这颗心了（v10.517.0 起）。",
    null, null,
    ),
    FaqItem(
    "评分",
    "我的评分里能直接改星吗？",
    "能。打开「我的 → 我的评分」，每一行下面现在有一排五颗星，和详情页评分卡同一套：点和现在不同的星就当场改好、存上，笔记原样不动，不用点进详情；只写了笔记没打分的，点星就能补上分。点当前星数那颗不会改，想清掉评分用行里的「只清评分」或删除。改完页头会回音改成了几星，星级分布和平均星跟着一起变；正按某星筛选时改到别的星，这一行会按筛选移出名单，清掉筛选就能看到。已经不在目录里的评分行不摆星排，照旧能删。笔记本身还是在详情页改。",
    null, null,
    ),
    FaqItem(
    "已装",
    "目录里没有的 App 能在商店里卸载吗？",
    "能。打开「我的 → 已装清单」，下面「目录里没有的」那组里，每一行右边除了复制包名和应用设置，现在还有一个垃圾桶按钮。点它先弹确认，写清这个 App 不在商店目录里、确认后它和它的数据都会被删掉、卸掉后不能在商店里下回来；点「去卸载」会打开系统卸载界面，系统会再让你确认一次。在系统界面真卸掉后返回，这一行会从名单里消失，个数跟着变；取消了行还在。点「先留着」什么都不动。系统 App 和商店自己不在这一组里，目录里的已装 App 照旧用行里的「卸载」按钮。",
    null, null,
    ),
    FaqItem(
    "详情",
    "能把某个 App 固定到桌面吗？",
    "能。打开这个 App 的详情页，介绍下面那排小按钮里点「固定到桌面」，商店会请启动器把它的入口放到桌面上，启动器会再弹确认，按确认放好就行。放好后点桌面上这个图标，直接进这个 App 的详情页：还没装的点开就能下载，装好的点开看有没有新版，官方外链的 App 也能固定。图标用的是这个 App 自己的图标，目录里没收集到图标时用商店的图标，名字写的是 App 名。个别启动器不支持一键固定，点了会明说，那就先收藏它、长按商店图标进「我的收藏」再点。重复点可能在桌面上多放一个，长按多余的图标删掉就行。以后这个 App 要是从目录里下架了，点桌面图标会停在商店首页。",
    null, null,
    ),
    FaqItem(
    "存储",
    "存储占用里能跳去细看离线包和下载记录吗？",
    "能。打开「我的 → 存储占用管理」，分项占用里「离线安装包」「没下完的半成品」「本地记录」三行，清理按钮左边多了一个跳转按钮：离线安装包和半成品都去「离线安装包」页细看（半成品本来就在那页管，能看能不能接着下、也能在那清理），本地记录去「下载记录」页细看。这一类现在是空的也能点，落点页会写清是空的。图标缓存、目录缓存这些没有对应管理页的行不摆这个按钮，照旧只有清理。跳转不删任何东西；从落点页返回会回「我的」首页，和从「我的」页点入口进去一样。",
    null, null,
    ),
    FaqItem(
    "通知",
    "目录变更通知点开能直接看细节吗？",
    "能。打开「我的 → 通知中心」，目录整体变化的那种通知（行尾写着「点开看目录变更」），点一下就直接进「目录变更中心」看这次新增、下架、更新了哪些，不用退回「我的」页再找入口，通知同时标已读。从变更中心返回会回「我的」首页，和从「我的」页点入口进去一样。带单个 App 的通知照旧点开进它的详情；那个 App 已经不在目录里的，行尾会提前写「这个 App 已不在目录」，点开只标已读并说明，不会乱跳。",
    null, null,
    ),
    FaqItem(
    "分类",
    "分类深度里能直接去逛这个分类吗？",
    "能。打开「我的 → 分类深度」，选好分类后，顶部大卡正文下面多了一个「去逛某某分类」按钮（名字跟着你选的分类变），点一下就直接到分类页、并选好这个分类，名单就是这个分类的全部 App，不用退回「我的」页再切分类页自己选一遍。切换顶部分类条，按钮名字和落点跟着换。点过去之后想回「我的」页，点底部「我的」就行；深度页的趋势和榜单照旧，榜单行点开进详情、返回照旧回深度页。",
    null, null,
    ),
    FaqItem(
    "下载",
    "下载队列是空的时候，能直接去首页吗？",
    "能。打开「我的 → 下载队列」，队列空着的时候，正文下面多了一个「去首页逛逛」按钮，点一下就直接切到首页，不用先退回「我的」页再点底部页签。离线安装包和下载记录空着的时候也一样，都有这个按钮。点过去之后想回来，点底部「我的」，还是刚才那一页，不会丢位置。队列里有东西、离线包或记录不为空的时候，这三页和以前一模一样，没有这个按钮。",
    null, null,
    ),
    FaqItem(
    "详情",
    "版本历史里的长说明能看完吗？",
    "能。打开任意 App 的详情页，翻到「版本历史」，某条旧版说明超过 300 字被截断成省略号时，说明下面多了一个「展开看完这条说明」按钮，点一下就在原地看完这条，再点「收起这条说明」回到截断的样子。一次只展开一条，点另一条会自动收起上一条。展开的是清洗过格式的说明（最多 60 行，和当前版更新说明同一口径），想看作者原文，去版本历史卡下面的官方发布页。短说明和没有说明的条目和以前一模一样，没有这个按钮。",
    null, null,
    ),
    FaqItem(
    "收藏",
    "收藏分组的顺序能自己排吗？",
    "能。打开「我的 → 我的收藏」，先点选一个分组芯片，下面那一行除了「重命名」「删除分组」，现在多了「往前挪」「往后挪」两个按钮：点一下，这个组就和相邻的组换一位，上面芯片的顺序立刻跟着变，页顶会回音现在排第几个分组。已经排在最前面的组「往前挪」是灰的，最后面的组「往后挪」是灰的；只有一个分组时不摆这两个按钮。顺序会存下来，退出重进还是新顺序，备份导出恢复也带着；详情页选分组、收藏分享里的分组顺序读的是同一份名单，跟着一起变。组里的 App、标签和收藏本身都不动，不用再删组重建来调整顺序。",
    null, null,
    ),
    FaqItem(
    "更新",
    "批量管理里能一次恢复几个 App 的更新提醒吗？",
    "能。打开「我的 → 批量管理」，勾选几个之前点了「先不更新」的 App，顶部按钮行里「勾选的先不更新」后面多了一个「勾选的恢复提醒（N 个）」，N 是勾选里正被忽略的个数。点一下，这几个的更新提醒一次全恢复，有新版时更新页会再催它们，页顶会回音真恢复了几个、勾选里本来没被忽略的几个没动。没勾选的被忽略 App 一个不碰，勾选还留着，可以接着批量更新或导出。没勾选时按钮写「先勾选」、勾选里没有被忽略的写「没有可恢复的」，都是灰的。更新页「已忽略」区逐个恢复和全部恢复提醒照旧能用。",
    null, null,
    ),
    FaqItem(
    "订阅",
    "单应用更新订阅能一次全取消吗？",
    "能。打开「我的 → 订阅管理」，翻到「单应用更新订阅」那一块，下面多了一个「清空单应用更新订阅（N 个）」按钮，N 是单应用订阅的总数。点它先弹确认框，写清一共取消几个，目录里已经找不到的那几个也会拆出来写明；确认后一次全取消，原位置会回音真取消了几个。分类与作者订阅、收藏、已装的 App 和忽略名单都不动。以前只能逐个关每行右边的开关，目录里找不到的连行都没有。想恢复只能去每个 App 的详情页重新打开「更新提醒」，逐个开关和失效清理照旧能用。一个单应用订阅都没有时，这个按钮不出现。",
    null, null,
    ),
    FaqItem(
    "下载",
    "下载记录怎么按天找？",
    "打开「我的 → 下载记录」，名单现在按天分组：今天、昨天、近一周、更早各一组，每组上面写清这一组共几条，找昨天或上周下的不用再逐行对日期。搜名称或只看下成、没下成时，分组和条数按筛出的结果算，组头会写「筛出几条」。收起只看最近十五条时，组头条数仍是这一组的全部，点展开能看完。记录顺序、单删、行里重新下载和打开、只清哪一类都照旧。时间没记清的记录单独一组写明，不会冒充成老记录。",
    null, null,
    ),
    FaqItem(
    "我的",
    "装了还没评分的在哪补？",
    "打开「我的 → 我的评分」，汇总卡和星级分布下面多了一区「已装还没评分」，手机上装着、还没打星的 App 都列在那里，标题写清共几个，下面拆开写几个完全没记录、几个只写了笔记还没打分。每行下面有一排五颗星，点几星就当场打几星存上，只写了笔记的笔记原样保留；打完这一行移出名单、个数减一，上面会回音还剩几个。点卡片进详情照旧。默认露前十个，多的点「看全部」展开。上面的搜索和星级筛选不管这一区；目录还没加载好时这一区不出现，不会假报没有。已装的都打过分后这一区自动消失，新评分在下面名单和星级分布里能看到。",
    null, null,
    ),
    FaqItem(
    "更新",
    "更新日志里能直接跳过某个更新吗？",
    "能。打开「我的 → 更多工具 → 更新日志聚合」，每个待更新 App 的卡片下面多了一行按钮：没忽略的写「这个先不更新」，已忽略的写「恢复提醒」，不用先展开更新说明。点「这个先不更新」后这一行还在原地，副行会标上「已忽略」，上面汇总的待更新个数和「全部更新」范围当场跟着变，全部更新不会带上它；想更新时点行内的下载按钮照样能手动更新，官方外链照样去官方页。点「恢复提醒」就把提醒加回来。点完汇总下面会回音跳过了谁、现在还有几个没被忽略的待更新。下载中、排队中的行点这个只改提醒，不会取消下载。展开说明卡底部原来的跳过按钮去掉了，一个动作只有一个入口，展开卡只留「看详情」。",
    null, null,
    ),
    FaqItem(
    "目录",
    "新收录看过了能移掉吗？",
    "能。打开「我的 → 新收录日志」，每条下面都有「看过了，移掉这条」，点一下只移掉这一条，名单当场少一条，上面会回音移掉了谁、还剩几条；移掉最后一条时回音还在空状态上方。同一个 App 在不同时间记了两条，只移你点的那条。移掉的只是这台手机上的日志记录，App 本身、收藏、分组、标签、订阅和下载都不动，首页「新收录」区和「我的」入口的个数跟着变。它也不会在下次刷新时重新算成新收录；只有它先下架、以后又重新收录时，才会再记一条。目录里已经没有的那种记录也能这样移掉。搜索、只看还能下载、整页下载和整页收藏照旧，个数都按剩下的算。",
    null, null,
    ),
    FaqItem(
    "GitHub",
    "星标了的能直接取消吗？",
    "能。打开「我的 → GitHub 账号」，「我星标的」货架每行下面都有「取消星标」，不用先点进详情页；目录里没有的那种星标仓库也有，不用跳去 GitHub 网页。点它会先弹确认，写清取消谁的星标，点「先不」什么都不发。确认后 GitHub 那边取消成功，这一行当场从货架消失，下面回音取消了谁、货架还剩几个星标，汇总和整批下载、整批收藏的个数都按剩下的算；取消最后一个时回音还在。只取消星标，收藏、已装、下载、分组和标签都不动。店里 App 以后想再星标，去详情页点「给它点星标」；目录里没有的要去 GitHub 网页重新点。离线模式开着时点它不会发请求，会提醒你先关掉离线模式；没网或服务器报错时行会留着并写清原因，可以再点一次；登录过期会提醒重新登录，不会假装取消成功。",
    null, null,
    ),
    FaqItem(
    "下载",
    "待安装的能逐个装吗？",
    "能。打开「我的 → 下载队列」，有待安装的 App 时汇总卡里有「逐个安装待安装的（N）」，N 是真能整批装的个数。点它先弹确认，写清装几个、按队列顺序、系统会逐个弹安装确认；确认后装好一个自动弹下一个，不用装完一个回队列再找下一个。在系统安装器里取消或没装成，就会停在这里，剩下的原样留在队列里，想继续再点一次，上面会回音这次装好了几个、还有几个没装。下载中、排队、校验中和没下成的都不动，新下完的也不进这一批。已经是目录版本的待安装行不进整批（取消和重装同版分不出来），想重装逐行点「安装」照旧。还没允许安装应用时会先跳系统设置，允许后回来再点。装的是已经下好的包，离线模式开着也能装，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "收藏与评分",
    "评分里的笔记能直接改吗？",
    "能。打开「我的 → 我的评分」，每一行下面都有一个按钮：写过笔记的写「改笔记」，只有评分、还没写笔记的写「写笔记」。点开弹窗里是笔记全文（行里只露前三行），改好点「保存笔记」就行，星数原样不动，不用再点进详情找评分卡。目录里已经没有的那种评分行也能这样改，它没有详情页，以前笔记只能删不能改。最多 2000 字，字数就写在输入框下面；没改动时保存按钮是灰的，点「先不」什么都不存。把笔记清空保存：有评分的行会只剩评分；只写了笔记、还没打分的，整条记录会一起没了，弹窗里会先写清，保存后上面也会回音。正在按笔记文字搜索时改完不再匹配，这一行会从筛出的名单里消失，但保存成功的回音还在汇总卡下面。笔记只存在这台手机上，离线模式开着也能改，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "离线安装包",
    "离线安装包单个删除为什么先弹确认？",
    "打开「我的 → 离线安装包」，每行点「删除」时，从这一版起会先弹确认框，写清删的是哪个 App、哪个版本、多大，只删缓存里的这个安装包文件，已经装好的 App 本身和它的数据都不动，其它安装包也不动，删了找不回来、想装要重新下载；没下完的那种会明说删的是没下完的一份，目录里已经找不到的那种会明说删了以后店里也下不回来。点「先留着」或点外面什么都不动。以前点下去立刻就删，误触就没了，而且文件没删掉也会写「已删除」；现在删没删成照实说：真删掉会写腾出约多大，文件已经不在了会明说不用再删，没删掉会明说它还在名单里、可以再点一次。删掉最后一个包时页面变空状态，这句回音还在空状态里看得见。正在下载、排队或校验中的包删除按钮照旧是灰的；整批清理（全部、没下完、已装好、目录里找不到）照旧各自先确认。删的是本机缓存文件，离线模式开着也能删，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "下载队列",
    "下载中的能单独暂停吗？",
    "打开「我的 → 下载队列」，正在下载的那行下面多了「暂停这个」按钮，点一下只停这一个，其它下载和排队的照常；已下好的部分留着，状态行会写「已暂停这个」，按钮变成「继续这个」，点它从停下的地方接着下，不用重下。以前只能全部暂停，或者取消这个、进度不保留。排队中的还没开始，没有这个按钮：想让它先下点「下一个先下它」，不想下了点「取消下载」。校验中、待安装和没下成的行照旧没有。全部暂停和单独暂停是两个开关：全部暂停开着时点「继续全部」，单独暂停的那个仍停着，要再点它的「继续这个」；单独点了继续、全部暂停还开着时，它要等「继续全部」后才真正走，页面回音都会写清。单独暂停中点「取消下载」照旧取消、进度不保留，暂停标记一起清掉，以后重新下载不会一开始就卡住。单独暂停只记在这次打开商店期间，商店进程重启后不保持，和全部暂停一样。暂停和继续都是本机开关，不发网络请求，离线模式开着也能点。",
    null, null,
    ),
    FaqItem(
    "我的收藏",
    "收藏分组能合并吗？",
    "能。打开「我的 → 我的收藏」，点上面某个分组的片选中它，工具条里多了「合并到…」（至少有两个分组时才出现），点它选要并进的那个组，再看确认框：源组几个、目标组现在几个、合并后共几个都写清，点「合并」整组 App 一次并过去，源组删掉，筛选自动切到目标组，当场就能看见并好的名单。以前两个组建重了只能逐个点「移动分组」搬，再删掉空组。合并时目标组原有成员顺序不动，源组的按原顺序接在后面；收藏本身、标签和其它分组都不动，一个 App 还是只在一个组里。空组也能合并，等于删掉空组。目标组装不下时（一个组最多 10000 个）整次不合并、两个组都不动，回音会写清，不会搬一半。选组或确认时点取消，什么都不动。想拆回去只能逐个移动，或新建分组再搬。分组只存本机，离线模式开着也能合并，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "订阅管理",
    "订阅命中的新应用能移掉吗？",
    "能。打开「我的 → 订阅管理」，「最近命中的新应用」每条卡片的下载按钮下面有「看过了，移掉这条」，点一下这一条当场消失，名单上方会回音移掉了谁、还剩几个，页头的最近命中个数和整区全收藏的个数都按剩下的算；移掉最后一条时整区消失，回音还留在原位置。以前看过不感兴趣的只能一直摆着，展开全部时更长。移掉的只是这份名单里的一行：分类、作者和单应用订阅都不动，提醒开关不动，以后同分类、同作者的新应用照常命中提醒；已收藏的不取消收藏，正在下载的不取消下载，官方外链的也只是移掉行、不会在店内下载。移掉按 App 记在本机，退出再进、重启都不会再出现，以后它下架又重新收录也不会再冒出来。离线模式开着也能移掉，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "我的收藏",
    "收藏能置顶吗？",
    "能。打开「我的 → 我的收藏」，每行按钮排里多了「置顶」，点一下这一行就排到默认顺序的最前面，上面会回音置顶了谁、现在共几个置顶；置顶多个时后置顶的排更前面，整组排在没置顶的前面。已置顶的行按钮变成「取消置顶」，点一下回到默认顺序原来的位置，名单长时点「展开全部」能找到。以前默认顺序是目录顺序，常用的埋在中间只能搜或滑，排序又只有星标、最近更新、名称三种全表规则。置顶只管这一页的默认顺序：按星标最高、最近更新或名称排序时照所选规则排、置顶不插队，切回「默认顺序」置顶还在最前面；分组、标签、搜索筛选下置顶的在筛出的名单里同样排前面。收藏总数、分组和标签个数、下载还没装、更新新版、随机挑一个的池子都不变，收藏分享页和导出文本顺序也不动。取消收藏后置顶记录和标签、分组一样留着，重新收藏还是置顶的，想去掉先取消置顶再取消收藏；在数据管理里清空收藏时置顶记录一起清。置顶记在本机，退出再进、重启都还在，离线模式开着也能置顶，不发网络请求；官方外链的收藏照样能置顶，只是排顺序，不会在店内下载。",
    null, null,
    ),
    FaqItem(
    "应用对比",
    "对比能记下来下次再看吗？",
    "能。打开「我的 → 应用对比」，选好两个 App 看到对比表后，底部动作区上面多了「记下这组对比」，点一下就记下，下面会回音记下了哪组、现在共几组。以后再进应用对比、还没选满两个时，搜索框下面会多一区「记下的对比」，点一组直接进那张对比表，不用重新搜名字逐个选；已经选了一个时点它会换掉现在选的，区头小字会先写清。以前只记当前选的两个，清空重选或换一组，上一组就没了。按左右顺序记，左右互换后记下的是互换后的样子；同一组不会重复存，已记下的按钮会写「这组已经记下了」点不了。最多记 100 组（v10.515.0 起，以前是 20 组），记满后再记新的最旧一组被挤掉，回音会明说，选 App 页记下的对比区头下面也写清了上限。每组行尾能点「移掉」只移这一组，移掉最后一组回音也还在。记下和移掉只动这份名单：当前选的两个、收藏、已装和下载都不动，清空重选只清当前选择、不清记下的。组里有 App 已经不在目录时行照样摆出来并写清看不了，点它只回音说明、不会乱跳，能移掉清掉。官方外链的 App 照样能记能看，只是比目录事实、不会在店内下载。记下的存在本机，退出再进、重启都还在，离线模式开着也能记、能移、能看，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "流量统计",
    "下载流量能定个上限吗？",
    "能。打开「我的 → 流量统计」，页头汇总卡下面多了「近 30 天下载流量上限」卡，点 500 MB、1 GB、2 GB、5 GB 任一档就定下，状态行当场写清近 30 天已用多少、上限多少、还剩多少（带百分比和进度条）；超了会写已超多少，进度条满格、百分比照实可超 100。以前这页只报近 30 天用了多少，还剩多少要自己心算。已用就是页头同一个数：只算商店记录的下载字节，成功和没下成的都算，Wi-Fi 和移动数据都算，不算目录刷新、图标加载和别的 App 的流量。只是这页看的提醒：不发通知、不拦下载、不暂停队列，超了照样能下。点当前选中的那档不会清除，回音会写已是这个上限；想取消点「不提醒」。还没有流量记录时已用是 0 B，照样能先定上限。清掉流量记录后已用从零算，上限保留。上限只存本机，退出再进、重启都还在，导出备份会带上这个设置、导入后恢复；离线模式开着也能定，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "隐私",
    "能不让商店记我搜过看过什么吗？",
    "能。打开「我的 → 设置」，通知区下面多了「隐私」区，里面有「记录搜索词和最近看过」开关，默认开着、和以前一样。关掉后，点搜索结果不再把搜索词记进搜索记录，打开 App 详情也不再把它记进最近看过，副标题会当场写明已暂停。以前只能事后逐条删或整表清，记录本身关不掉。已经记下的旧记录一条不删，首页最近看过和搜索记录照常显示、照常能逐条删；想整表清掉还是去「更多设置 → 数据管理 → 清空搜索与浏览记录」。保存的搜索、收藏、下载记录、订阅和评分都不受影响。重新打开开关后从那时起恢复记录，关着期间搜过看过的不补记。开关只存本机，重启还在，导出备份会带上这个设置、导入后恢复；离线模式开着也能开关，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "外观",
    "打开商店能先到更新页吗？",
    "能。打开「我的 → 设置 → 外观与反馈」，深色模式下面多了「打开商店先到哪一页」，首页、分类、更新、我的四颗任选，默认是首页、和以前一样。选了更新，下次从桌面图标普通打开就先到更新页，不用每次从首页再点过去；副标题会当场写明现在先到哪页。改完这次不会跳页，正在看的页面不动，下次打开才生效。点已经选中的那颗不会取消，永远有一页是先到的。长按图标的快捷方式（更新、收藏、分享）和固定到桌面的 App 图标指名了去哪，照旧直达它们指的页，不被这个设置改道。选择只存本机，重启还在，导出备份会带上这个设置、导入后恢复；离线模式开着也能改，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "下载",
    "下载时能让屏幕一直亮着吗？",
    "能。打开「我的 → 设置 → 下载与目录」，离线模式下面多了「下载时保持屏幕常亮」，默认是关的、和以前一样，屏幕照系统时间自己熄。打开后，只要商店开着、且有下载在排队、下载或校验，屏幕就不自己熄，盯着大包进度不用反复点亮；全部下载结束、失败、待安装或暂停时，常亮当场解除，屏幕恢复按系统时间熄，恢复下载后又会常亮。下载中关掉开关也当场解除。手动按电源键照样能熄，切到别的 App 后常亮不管别的 App。下载本身不靠屏幕亮着：关着照样下、切后台照样下，这个开关只管盯着看时屏幕熄不熄，不会让下载更快；常亮会多耗一点电。选择只存本机，重启还在，导出备份会带上这个设置、导入后恢复；离线模式开着也能改，不发网络请求，也不需要额外权限。",
    null, null,
    ),
    FaqItem(
    "下载",
    "官方外链的应用装好了能直接打开吗？",
    "能。许可证不允许店内下载的应用，按钮原来永远只有「前往官方 GitHub」，哪怕它已经装在手机里，想打开只能退出商店去桌面找图标。现在只要它已经装好，详情页和名单行里的按钮区会变成两个：左边照旧「前往官方 GitHub」，右边多了「打开」；目录里有更新的版本时右边写「打开已装的」，点它先用手机里装好的旧版，想拿新版还是点左边去官方页。商店不会因此在店内下载或镜像这类应用，获取新版的路一点没变。离线模式开着时左边照旧点不动，右边「打开」照常能点，因为打开本机已装的应用不发网络请求。没装的外链应用按钮和以前一模一样。要是应用已经被卸载或停用，点打开会明说打不开，不会假装打开了。",
    null, null,
    ),
    FaqItem(
    "发现",
    "在详情页能直接订阅这个 App 的分类吗？",
    "能。打开任意 App 的详情页，介绍下面那排小按钮里，「关注作者」后面多了「订阅本分类」：点一下就订阅了这个 App 所在的分类（比如工具系统），按钮变成「已订阅本分类」，下面还会回音一句写清订阅的是哪个分类；以后这个分类有新 App 收录，就会提醒你。以前想订阅分类得退出详情、找到分类页再点，现在看中哪个 App 就能顺手订它那一类。这和分类页、订阅管理里的是同一份名单：在详情页订的，分类页按钮立刻是已订阅的样子，订阅管理里也能看到、能取消；反过来在别处订的，详情页一进来就是已订阅。再点一次就是取消，只删这一条分类订阅，作者订阅、更新提醒、收藏和下载都不动。官方外链 App 订阅的是「官方外链」分类，命中也只是提醒，下载照旧去官方页。离线模式开着也能点，这是本地记录，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "外观",
    "底部栏更新图标上的数字能关掉吗？",
    "能。打开「我的 → 设置 → 外观与反馈」，震动反馈下面多了「底部栏显示更新数字」开关，默认开着、和以前一样：有新版时底部栏「更新」图标上会显示可更新个数。关掉后底部栏当场不再显示这个数字，副标题会写明已关。不想被数字催着更新时关掉它就行。这只藏底部栏那颗数字：首页快捷区的「N 个可更新」、更新页的汇总、更新提醒通知和忽略名单全部照常，数字该是多少还是多少。再打开开关，有新版时数字当场回来；没有新版时本来就不显示。开关只存本机，重启还在，导出备份会带上这个设置、导入后恢复；离线模式开着也能开关，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "外观",
    "名单行后面的星标数能关掉吗？",
    "能。打开「我的 → 设置 → 外观与反馈」，底部栏显示更新数字下面多了「列表行显示星标数」开关，默认开着、和以前一样：首页、分类、搜索、收藏这些名单里，每行版本后面带「★ 星标数」。关掉后名单行当场只剩版本、包大小和更新时间，副标题会写明已关。不想被星标数带偏、或者嫌名单行太挤时关掉它就行。这只藏名单行这一处：详情页的星标行、对比页的星标、首页精选卡和分类精选行的星标全部照常，按星标排序和给 App 点星标也不受影响，星标数据本身不动。再打开开关，名单行的星标数当场回来；本来没星标数的 App 开着也不显示。开关只存本机，重启还在，导出备份会带上这个设置、导入后恢复；离线模式开着也能开关，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "详情",
    "详情页的截图能一次全存到相册吗？",
    "能。打开任意 App 的详情页，截图有两张以上时，横滑截图行下面有「保存全部截图到相册（N 张）」按钮，点一下逐张把原图存进系统相册的 Pictures/TuxunOpen 文件夹，不用点进全屏一张张存。保存的时候按钮会禁用并写清已处理几张，防重复点；存完按钮下面会回音结果：全存上写清都存好了，有没存上的写清存上几张、没存上几张，并带上没存上的原因，已经存上的不会被删掉。离线模式开着时不会联网拉图，会明说一张没存上，关掉离线再点就行。只有一张截图时这个按钮不出现，点开全屏用顶栏的保存按钮存那张。再点一次会重新逐张存，相册里会多一份，不会自动去重。",
    null, null,
    ),
    FaqItem(
    "详情",
    "离线模式开着时，详情页的星标按钮能点吗？",
    "不能，而且不会偷偷联网。离线模式开着时打开任意 GitHub 来源 App 的详情页，「给它点星标」按钮会变灰，写着「离线模式开着，星标先不能点」，下面还会说明关掉离线模式后就能点星标或取消星标；进详情页时也不会自动联网查你星没星标过它。以前这颗按钮是唯一没拦住的：离线开着它照样查状态、点下去照样发请求，和「我的 → GitHub 账号」星标货架那边离线不发的口径对不上，现在两边一样了。关掉离线模式再进详情，按钮恢复原样并自动查星标状态；没登录时关掉离线点它，照旧提醒先去登录。不是 GitHub 来源的 App 本来就没有这颗按钮，不受影响。收藏、订阅和下载照旧，离线时本地能做的事都能做。",
    null, null,
    ),
    FaqItem(
    "详情",
    "详情页点「更新提醒」和「关注作者」为什么现在有回音？",
    "因为以前这两颗点了只有按钮变色，没写清到底订阅了什么。打开任意 App 的详情页，点「更新提醒」后下面会回音：打开时写清已打开哪个 App 的更新提醒、有新版就提醒你，并说明眼前这版不会再提醒——订阅时当前版本就记为已提醒，只提醒下一版，免得你等着当前版的提醒白等；关掉时写清已关掉、收藏和下载不受影响。点「关注作者」也会回音：关注时写清关注了哪位作者、他有新收录就提醒你，取消时写清已取消关注哪位作者。少数 App 没写作者，点关注会明说这次关注不会带来新收录提醒、再点一次可取消，不假装关注成功。两颗共用一行回音，显示最后点的那颗；离开详情页回音不保留，按钮选中状态照旧读同一份订阅名单。离线模式开着也能点，订阅是本地名单，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "详情",
    "详情页点「加入对比」为什么现在有回音？",
    "因为以前这颗点了只有按钮变字，而且有个藏着的规则没说：对比最多放两个，已经选满两个时再在第三个 App 的详情点「加入对比」，最早选的那个会被换下去，以前页面上一个字都不说，回头看对比才发现换了人。现在点完下面会回音：加入第一个时写清已把谁加入、还差一个、去另一个 App 的详情再点一次凑满；加入第二个凑满时写清两个凑满了、点「看对比」就能看；已满两个时加入第三个，会写清对比最多放两个、已把谁加入、最早选的谁被换下去了，被换的那个已经不在目录里时也会明说，不编名字。只选了它一个时再点一次是移出，回音会写清已移出、对比里现在空了。已经选满且它在里面时按钮是「看对比」，点它进对比页，不会把谁移出。离开详情页回音不保留，对比名单照旧存本机，重启还在；离线模式开着也能加能移，不发网络请求。收藏、订阅和下载都不受影响。",
    null, null,
    ),
    FaqItem(
    "GitHub",
    "离线模式开着时，GitHub 账号页还会联网拉星标名单吗？",
    "不会了。以前离线模式开着打开「我的 → GitHub 账号」，只要登录过，它还是会自己联网刷新账号、拉星标名单，「重试拉星标名单」「刷新星标名单」点了也照发请求，没登录时点「用 GitHub 登录」还会真去拿验证码；关于页点「取得更新」也会偷偷查商店新版并打开发布页。这几处和离线模式「不发网络请求」的说法对不上，现在都拦住了：离线开着进账号页不拉名单，页面会写清星标名单没有拉、关掉离线再回来会自动拉；重试、刷新和登录按钮变灰并写明离线先不能用；关于页「取得更新」副标题会写清离线先不能查，点它不查也不跳浏览器。关掉离线模式再回账号页，名单会自动拉，按钮恢复原样。退出登录离线时照常能用，它只删本机令牌，不发请求。请求已经发出去中途才开离线，那一次照实报结果，不会假装没发。",
    null, null,
    ),
    FaqItem(
    "下载",
    "下载记录单条删除为什么现在有回音？",
    "因为以前这颗删除图标点了只有那一行消失，页面一个字都不说，删的是哪条、还剩几条全靠自己数；要是这条记录已经不在了（比如刚在别处清过），点下去更是毫无反应，只会以为没点中。下载记录页其它动作——全部重新下载、只清没下成的、只清下成的、清空全部——全都有回音，唯独单条删除没有，现在补上了：点删除后页面上方会写清已删掉哪个 App 哪个版本的记录、下载记录还剩几条，并说明已装的应用和缓存的安装包都不受影响；删的是最后一条时会写清记录现在空了；有一模一样的两条时只删一条，回音会写清还有一条一模一样的留着；开着搜索或结果筛选删时，还会写清当前筛选下还剩几条，筛选条件不动。这条已经不在记录里时，回音会明说这次没有删掉什么，不假装删成功。离线模式开着也能删，记录只存在本机，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "下载",
    "下载队列里取消、先放着、清除有什么不一样？",
    "以前在「我的 → 下载队列」点这几个，行消失了页面一个字都不说，其实去向各不相同，现在点完都会在页面上方写清。点「取消下载」是真取消：正在下的会停下，已下进度和半成品包都删掉，想下要重新开始，已装的应用不受影响；排队中的取消是还没开始下就撤掉。待安装行点「先放着」只是把这一行从队列里拿掉，校验好的安装包还留着，去离线包页还能装。没下成的行点「清除」也只是清掉这一行，已下到的进度没删，下次点下载会试着接着下，不用从头来。页顶的「全部取消」和「清除已结束」确认后同样有回音：取消了几个、清除了几个、待安装的安装包和没下成的进度都还留着、校验中和待安装的没被全部取消动到，全都写清。每次回音还会写队列还剩几条；移的是最后一行时会写清队列现在空了，回音显示在空状态上方，不会跟着消失。离线模式开着也能点，全是本机状态，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "目录",
    "在目录变更、覆盖报告或设置里点刷新，为什么现在当场有结果？",
    "以前刷新目录的结果只显示在首页目录卡和帮助中心。在「我的 → 目录变更中心」点「刷新目录」、在「我的 → 目录覆盖报告」点「刷新目录」、或者在「我的 → 设置」数据管理里点「目录信息」那一行，点了之后这一页一个字都不说：离线模式开着时其实拦住了、没发请求，看着却像没点中；在线刷完也要回首页才知道新增几个、更新几个。现在这三处点完都会当场在按钮或那一行附近显示结果，和回首页看到的是同一句话：离线模式开着会写清目录没有刷新、去设置里关掉就能拉最新目录；在线刷完会写清新增、更新、下架各几个，没变化或刷新失败也照实写。点之前会先清掉上次的旧结果，不会把别页刷新的旧说明当成本次结果；没在本页点过刷新就不会显示。目录覆盖报告在目录还没加载出来的空状态点刷新也一样，离线会当场说明，不用干等。首页和帮助中心原来的显示不变；功能清单里那行「离线目录兜底」在列表深处、各标签页下拉刷新有自己的转圈，这两处这次没动。",
    null, null,
    ),
    FaqItem(
    "已装清单",
    "目录里没有的已装 App，能看安装包多大吗？",
    "能。打开「我的 → 已装清单」，下面「目录里没有的已装 App」那张卡以前每行只有包名和版本，看不出谁占地方。现在每行后面多写安装包大小，卡头下面多一行全部安装包合计，想清空间时一眼能看出先卸谁，行尾的卸载按钮就在旁边。大小只算安装包本身，不含拆分包和应用数据，所以实际占的空间会比这个数大；合计带「约」，是因为每行显示的数四舍五入过。个别 App 的大小读不到时行里会明说「安装包大小没读到」，合计只算读得到的并写清几个没读到，不会把读不到的当成 0。只列前十五个时合计仍是整张卡全部的，不是只算露出的十五个。名单范围不变：只列能在桌面打开的、非系统自带的，本店自己不列；点行打开、复制包名、应用设置、卸载都照旧，目录内已装 App 的大小和合计也不动，两个合计各算各的。离线模式开着照样能看，全是本机读数，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "搜索",
    "最近搜过最多记几个？清空会先问吗？",
    "打开「搜索」，没输入时上面会摆「最近搜过 · N 个」，N 就是现在记着的个数。最多记 12 个，满了再记新的，最旧的会被挤掉，这句话就写在标题下面，不会悄悄消失。点任意一个词直接搜，点词后面的叉删单个，删完会写清删了哪个、还剩几个，删到最后一个也会明说现在空了。末尾的「清空」以前一点就全没，现在先弹确认：写清共几个、清掉找不回来、收藏和最近看过和下载记录都不动，点「清空 N 个」才真清，清完有回音，点「先不」什么都不动。在设置里关掉「记录搜索词和最近看过」后，这页会当场写明已暂停记录、新搜的词不再记，下面摆的是以前记的旧词，照样能点能删能清；一个旧词都没有时也会说明是暂停了所以这里没有，不会误报你没搜过。重新打开开关后从那时起恢复记，关着期间搜的不补记。记录规则没变：还是点开搜索结果才记那个词，重复搜同一个只留一份。全是本机记录，离线模式开着照样能看能清，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "桌面小部件",
    "桌面小部件点「立即刷新」，怎么知道真刷好了？",
    "打开「我的 → 桌面小部件」，点「立即刷新」。以前有个毛病：刷新失败时页面也写「小部件已刷新，桌面上显示的就是最新数」，其实桌面上和上面预览还是旧的那份，数字没变。现在按真实结果说话：真刷好了，回音会报这份新快照的真实数字——几个待更新（和预览卡大标题同一个数，你忽略的更新和外链 App 的新版照旧不算进去，卡下面那行说明会单独写）、几个推荐、目录共几个 App、什么时候生成的；桌面上放了小部件就写清显示的就是这份，还没放就写清上面预览是刷新后的样子、添加后显示这份。没刷好就明说刷新没成功、桌面和预览还是旧的那份并写旧的生成时间、没被改动，过会儿再点一次，不会再装成功。如果本机目录还是空的（比如刚装好、目录还没加载完），会明说刷是刷了但目录是空的、先回首页等目录加载好或刷新一次目录再回来刷。这次刷新只读本机目录重新算一遍，不联网，离线模式开着照样能刷；快照怎么算、推荐怎么挑、小部件本身的样子和点按去向都没变。",
    null, null,
    ),
    FaqItem(
    "收藏",
    "收藏的 App 在目录里找不到了，分享收藏夹还带它吗？",
    "带。打开「我的 → 收藏夹分享」，页头现在数的是你的全部收藏，并拆清两档：目录里能找到几个（下面名单列的就是它们）、目录里没有几个（可能已下架）。以前有个毛病：页头只数目录里找得到的，分享出去的清单却带全部收藏，文本里写的个数比页头还多；要是收藏全是目录里没有的、或者目录还没加载出来，分享、复制清单、复制短码三个按钮还全变灰，下面摆着「收藏夹还是空的」，明明有收藏却分享不了。现在目录外的收藏照样能分享、复制和复制短码，只是只写 id、没名字，朋友导入时目录里没有的会单独列出来并跳过，这条规则没变。分组行也改数还在收藏里的成员（和分享出去的清单同一个数），分组里有已不在收藏的成员会在行下写清另有几个不会带上。还有一处：标题框能打 100 字、留言框 500 字，但分享时标题只带前 60 字、留言只带前 300 字，以前超出的部分不声不响就没了；现在超出时输入框下会当场写清超出几字、只带前多少字，改短就消失。目录还没加载出来时不会把收藏误判成下架，会明说先按收藏名单分享、名字等目录加载好才补得上。本页全是本机名单拼文本，不联网，离线照样能用；收藏和分组本身、导入合并/替换规则都没变。",
    null, null,
    ),
    FaqItem(
    "商店统计",
    "商店统计里人工精选、自动发现、官方外链三个数，为什么加起来比总数多？",
    "以前确实对不上，是计数口径的毛病。打开「我的 → 商店统计」，头卡以前把人工精选、自动发现、官方外链摆成一排，看着像三类加起来等于共收录，其实这是两个维度：人工精选和自动发现说的是收录方式，官方外链说的是下载方式，一个 App 可以既是人工精选又是官方外链。旧算法把精选里的外链数了两遍，自动发现又只数能在店内下的那批、少报了自动发现里的外链，所以三个数加起来比总数还多。现在头卡分开两行写：收录方式一行（人工精选几个、自动发现几个，有其他标注会单独写），下载方式一行（店内直下几个、官方外链几个），每行相加正好等于共收录的总数，两行之间不要相加。下面「收录构成」的条和「复制统计摘要/分享统计摘要」发出去的文本也是同一口径，数字和卡上是同一份。目录覆盖报告那边本来就是分开写的，这次是把商店统计对齐过去。下载方式本身没变：官方外链照旧去作者官方页下，商店不存包不镜像；目录还没加载出来时头卡照旧是 0、复制分享按钮不出现，不会编一份假拆分。本页全是本机目录计数，不联网，离线照样能看。",
    null, null,
    ),
    FaqItem(
    "更新",
    "更新策略里点「手动更新全部」，会把已经在下的再排一遍吗？",
    "不会了。打开「我的 → 更新策略」，头卡写着现在有几个更新等着，这个数只算店内直下、已装有新版、没被你忽略的；官方外链和被你忽略的更新没算进去时，头卡下面会多一行写清各有几个——外链要去官方页更新、店里下不了，被忽略的不取消忽略就不会提醒。以前「手动更新全部」一点就把等着更新的全塞进下载队列，回音还报已把几个排进队列：已经在排队、下载、校验的其实被跳过了却算进个数，已经下好待安装的更会被重新排队再下一遍、白花流量；离线模式或下载计划拦下时每个都被标成没下成，回音照样报已排队。现在点它先弹确认：这次真排几个、安装包合计约多少（只算这批，没标大小的按 0 算）、另有几个已经在排队/下载/校验/待安装不会重复排、待安装的也不会重下、外链和忽略各几个不动，都写清，点「更新 N 个」才真排，点「先不」什么都不动。排完回音写清真交给了队列几个、已在路上的几个没重复排；被下载计划拦下的会在下载队列里写明原因，不会冒充全在下。全部等着更新的都已在路上时按钮会变灰，头卡会写清不用再排。离线模式开着时点它不会开始下载，也不会把它们标成没下成，会当场提醒去设置关掉离线模式。目录还没加载出来时头卡和名单会明说先算不出来，不会假报已装的都是最新版。自动更新的策略开关和时段没变，手动更新照旧不受自动更新条件限制，下完还是自己点安装。",
    null, null,
    ),
    FaqItem(
    "设置",
    "换手机导入备份，自动更新和下载计划这些设置会跟着过来吗？",
    "会了。打开「我的 → 设置 → 设置备份」，卡上以前写着把全部设置打包成一段文本，其实有几样没带进去：自动更新策略（开关、时段、仅充电、仅 Wi-Fi）、下载计划（大包只走 Wi-Fi、门槛、时段）、近 30 天流量上限，还有记录搜索词和最近看过、打开商店先到哪一页、下载时保持屏幕常亮、底部栏显示更新数字、列表行显示星标数。换手机或重装后导入，这些全回默认，要一项项重新调。现在导出备份真带上这些，导入后当场恢复、不用重启，设置页里马上就能看到。拿旧版本导出的备份导入也没事：旧备份里没有这些项，导入时就不会动你现在这几项的设置，不会把它们打回默认。备份里数值写坏了也按平时读设置的规矩钳回正常范围，起始页只认首页/分类/更新/我的，认不出的回首页。还没带进这份备份的也写清在卡上了：置顶收藏、藏起的推荐、记下的对比和 GitHub 登录不在里面，下载记录后来也带进来了，收藏、标签、分组、保存的搜索、订阅和忽略更新照旧是合并进来、不会删现有的。备份只是一段文本，导出、复制、存文件、导入全在本机，离线模式开着也能做，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "推荐",
    "藏起来的推荐能只恢复其中一个吗？",
    "能了。打开「我的 → 为你推荐」，以前藏起来的只写一句你已隐藏几个、旁边一个「全部恢复」，想只放回其中一个，要么全部恢复再把不要的重新藏一遍，要么自己搜到它进详情页恢复。现在计数那行多了「逐个看」，点开就在下面列出你藏起来的全部：目录里找得到的写名字、分类和版本，点行进详情，点「恢复这个」只放回它一个，其它照旧藏着；目录里已经没有的会单独列出它的 id，写清已不在目录里，恢复只是把这条隐藏记录清掉。计数、名单行数和恢复后回音里写的还剩几个是同一份数，目录里找到的加目录里没有的正好等于隐藏总数。恢复后当场会写清恢复了谁、还剩几个藏着，恢复到最后一个回音也不会丢。恢复只是以后可能再推给你，不保证马上出现在当前这一批里。要是推荐被你全藏完了，这页也不再只有一个「全部恢复推荐」按钮，而是直接列出藏起来的名单，逐个恢复和全部恢复都能选。刚藏掉一个时的「撤销」照旧，全部恢复也照旧。目录还没加载出来时不会把藏起来的误报成已下架，会照旧让你先刷新目录。隐藏名单只存在这台手机上，逐个恢复不联网，离线模式开着也能做；推荐的算法和批次顺序都没变。",
    null, null,
    ),
    FaqItem(
    "分类",
    "分类深度的榜单能看第 9 名以后吗？",
    "能了。打开「我的 → 分类深度」选一个分类，下面四张榜——活跃榜、质量榜、人气榜、轻量榜——以前每张只列前 8 名，标题就写个榜名，看不出只列了前几名，第 9 名以后也根本看不到。现在每张榜的标题会写清「前几名（共几个可上榜）」，榜下面有「再看 16 名」按钮，点一次往后多看 16 名，最多列到前 64 名，按钮上也写清已看几名、共几个可上榜；展开过后能点「收起，只看前 8 名」收回去。四张榜可上榜的口径不一样，标题里的总数也各算各的：活跃榜是这个分类的全部 App，质量榜只算打了质量分的，人气榜只算有星标的，轻量榜只算目录里记了包大小的。可上榜的比 64 个还多时，展开到 64 名会明说榜单只列前 64 名、其余的去分类名单里逛，不会假装已经看完了；可上榜的不超过 8 个时标题直接写共几个，不摆展开按钮。质量榜要是这个分类还没打质量分，照旧写明暂时是空的，不拿假分凑榜。四张榜各自展开互不影响，切换分类后各自回到前 8 名；点榜里的 App 进详情再返回，展开到哪还在哪。榜单只读本机目录数据，不联网，离线模式开着也能看；四张榜的排序规则都没变。",
    null, null,
    ),
    FaqItem(
    "下载",
    "最费流量的榜只列前几名，其余的去哪了？",
    "没丢，只是以前没说清。打开「我的 → 流量统计」，「最费流量的 App」以前标题就写个榜名，实际只列前 10 名，共下过几个 App、第 11 名以后合计花了多少流量都看不到，榜下面那个「展开全部」按钮还永远不会出现。现在标题写清「前 10 名（共几个下过）」，榜下面多一行「其余几个合计多大、多少次，占全部流量约百分之几」；下过的 App 不超过 10 个时标题直接写共几个，不摆其余行。打开「我的 → 存储与流量月报」也一样：「这个月最费流量的 App」只列前 5 名，标题写清前 5 名和这个月共下过几个，其余的合计摆在榜下面；「下得最多的日子」只列前 5 天，标题写清共几天有下载，其余天合计多少也写在下面。导出下载历史和月报文本里的「下载最多的应用」同样写清列的是前 10 名、共几个，并带其余合计行，不再让人以为名单就是全部。榜单按 App 名字合并统计，同名的算一个；其余合计是总流量减去已列的那几行，和榜上数字加起来正好是总数，占比四舍五入到整数、标了「约」。名次和排序都没变，记录只存在这台手机上，离线模式开着也能看，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "首页",
    "首页每张货架只摆 5 个，是符合的只有 5 个吗？",
    "不是，以前标题没说清。首页的精选推荐、大家都在用、截图齐全精选、介绍清楚精选、资料齐全精选、状态健康精选、维护活跃精选、本周新版、权限克制精选、许可证宽松精选、轻量小应用、官方外链专区、自动发现新货、最近更新这十四张货架，每张都只摆排在最前面的 5 个；以前标题写的是「货架名 · 5 个」，看着像符合条件的总共只有 5 个，其实每张货架背后的池子都有几百甚至上千个。现在标题改成「前 5 个（共几个符合）」，共几个就是这张货架的入选条件在整个目录里数出来的个数，和摆出来的 5 个是同一次统计，不会一边一个数。口径随货架不一样，标题里也写清了：官方外链专区数的是全部官方外链的个数，自动发现新货数的是自动发现收录的个数，最近更新数的是目录里记了更新时间的个数，状态健康精选数的是健康分和质量分都够、而且你还没装的个数，精选推荐数的是精选池（没有精选池时是人工精选）的个数。符合条件的本来就不超过 5 个时，标题直接写「共几个」，不摆「前几个」假装截断了。新收录不在这次范围，本来就写着「最近几个」；最近看过后来也补齐了，标题写共记几个、能展开看全（见「最近看过最多记几个」那条）；按分类逛的名单标题本来就是分类总数，还能展开全部。货架摆哪几个、排什么顺序、区块的顺序和显隐都没变，只读本机目录数据，离线模式开着也能看，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "GitHub",
    "不在目录里的星标超过 20 个，后面的怎么看、怎么取消？",
    "能往后看了。打开「我的 → GitHub 账号」，登录后「我星标的」下面有一份「不在本店目录里的星标」名单，是你星标过、但本店还没收录的项目。以前这份名单只列前 20 个，标题写着共几个、先列前 20 个，可第 21 个以后没有任何入口：点不进去看仓库，每行那个「取消星标」也点不到，想处理只能自己去 GitHub 网站。现在名单下面多了「再看 40 个」按钮，点一次往后多列 40 个，按钮上写清已看几个、共几个，一直能展开到全部；展开过后能点「收起，只看前 20 个」收回去。展开到的每一行都和前 20 行一样：点行去 GitHub 看这个仓库，点「取消星标」先弹确认、确认了才发请求，取消成功那一行当场消失、展开到哪还在哪，不会跳回开头。标题的总数、已看数和按钮上的数是同一份名单，不会一边一个数。共 20 个以内时不摆展开按钮，样子和以前一样。这份名单里的项目本店还没收录，店里下不了、也不会被算进店内下载，这条没变；店里收录了的星标货架本来就不截断。展开只是看已经拉下来的名单，不发网络请求；离线模式开着时取消星标照旧会被拦下并写明原因，刷新星标名单照旧要关掉离线模式。",
    null, null,
    ),
    FaqItem(
    "设置",
    "恢复默认设置会把哪些设置变回默认、哪些不动？",
    "打开「我的 → 设置」，滑到最下面「数据管理」点「恢复默认设置」，确认框会先写清再让你确认。以前这行写着所有开关回到出厂样子，其实有几样没恢复：近 30 天流量上限、记录搜索词和最近看过、打开商店先到哪一页、下载时保持屏幕常亮、底部栏显示更新数字、列表行显示星标数，还有下载计划，点完恢复它们还留着你调的样子。现在这几样也一起回到默认：流量上限取消、记录搜索词打开、先到首页、下载常亮关掉、底部更新数字和列表星标数打开、下载计划关掉；自动更新策略、主题字号、离线模式这些原本就会恢复的照旧恢复，离线模式恢复后是关着的，确认框里会先说清。恢复完不用重启，设置页的开关当场就是默认样子。不动的是你的东西：收藏、标签和分组、下载记录、搜索与浏览记录、订阅、忽略的更新、首页区块的顺序和显隐、已装的 App 和 GitHub 登录都原样留着。点确认框的「取消」什么都不变。恢复只改本机设置，不发网络请求；想留一份现在的设置，先在「设置备份」里导出再恢复。",
    null, null,
    ),
    FaqItem(
    "目录",
    "目录变化里「这台手机见证的新收录」超过 10 个，后面的怎么看？",
    "能看全了。打开「我的 → 目录变化」，滑到「这台手机见证的新收录」，这里记的是最近一次目录刷新时这台手机第一次见到的新 App，一批经常不止 10 个。以前这组只摆前 10 个，标题也不写共几个，第 11 个以后没有任何入口；同一页的这次新增、这次更新、这次下架和变更历史都能展开，唯独这组不能。现在标题写清共几个，没展开时写「前 10 个（共几个）」，名单下面点「展开全部」就能看全这一批，展开过后能点「收起，只看前十个」收回去；共 10 个以内时不摆展开按钮，样子和以前一样。还在目录里的行点进去看详情，已经不在目录里的只写 id，标题下面会写清其中几个已不在目录里；目录还没加载完时不报这个数，不会把没加载假装成全下架了。展开状态进详情再返回还在哪。名单的顺序和记录的存法都没变，展开只是看本机记下的这一批，不发网络请求，离线模式开着也能看。",
    null, null,
    ),
    FaqItem(
    "目录",
    "详情页同类推荐为什么写相符几千个、只列 24 个？",
    "打开任意 App 的详情页滑到「同类推荐」，标题现在写「相符几个」：这是目录里和它同分类、许可证相同或相近、体积接近的 App 总数，同分类的本来就多，所以经常是几百上千。以前标题不写数，展开按钮写「展开更多推荐（共 12 个）」，其实那 12 个只是评分最高的一小批，相符的远不止 12 个，「共」字是假的。现在只列评分最高的 24 个（比以前多一倍），先露 4 个，点「展开评分最高的 24 个」看完这一批、再点收起；标题下面写清其余几个没列进来。相符不超过 24 个时展开按钮写「展开全部几个」，那时就是真总数；不超过 4 个不摆展开按钮。同一作者的 App 在上面单独成组，不算进相符数，有同一作者组时标题下面也会写清。评分和顺序没变：同分类、许可证、体积越接近分越高，分一样时质量高、星标多的排前面。相符数是看详情时在本机数目录数出来的，不发网络请求，离线模式开着也能看。",
    null, null,
    ),
    FaqItem(
    "目录",
    "目录分布里合并的「其他」是哪几类、里面的 App 怎么看？",
    "打开「我的 → 目录分布」，许可证和分类两个维度类数多时，只列个数最多的前 11 类，其余合并成一张「其他」卡，副标写着几类合并。以前点开这张卡只写一句「细项在完整分布里」，可根本没有完整分布入口，被合并的类和里面的 App 无路可达。现在点开「其他」会逐行列出被合并的每一类和个数；名单下面还有「展开全部几类」按钮，点开后逐类成卡，每类都能点开看 App 名单（先露 12 个、展开全部照旧），再点「收起，只看前 11 类和『其他』」折回去，切换维度会自动折回。全部类数、合并类数和每类个数是同一份名单，前 11 类加上被合并的正好是目录总数。分享当前分布分享的就是屏幕上摆出来的：展开时是全部类，收起时是含「其他」的折叠版。类数不超过 12 的维度不摆这个按钮；许可证家族里的「其他许可证」是真的一组，点开直接是名单，不受影响。全是本机目录数据，离线模式开着也能看。",
    null, null,
    ),
    FaqItem(
    "下载",
    "月报里「占地方的离线包」是按什么排的、后面的怎么看？",
    "打开「我的 → 存储与流量月报」看本月，滑到「占地方的离线包」：现在真按体积从大到小排，先露最大的 5 个，标题写清前 5 个、共几个；标题下面写共几个离线包、合计多大，其中可离线安装的几个占多大、还没下完的几个占多大，其余没露出来的几个合计多大也写清。以前这里摆的是最新下的 5 个（名单本身是按时间排的），最大的包可能根本不在里面，标题也不带总数、第 6 个以后看不到。现在点名单下面的「展开全部几个」就能看全，再点「收起，只看前 5 个」折回去；每行照旧点进详情，不在目录里的只写名字。这一区只在本月出现，因为离线包是现在手机上的存量，不拿它冒充历史月份；想删包还是去「离线安装包」页，那边的排序和清理都没变。全是本机文件数据，离线模式开着也能看，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "目录",
    "商店统计的平均安装包和星标总数是按全部 App 算的吗？",
    "不是全部，只按目录里记了的算，现在页面上会写清。打开「我的 → 商店统计」，头卡的「平均安装包」后面写着按记了大小的几个算、几个没记大小没算进来；星标那行写记了星标的几个项目一共被点了多少颗星、另有几个没记星标。滑到「安装包大小分布」，「一半不超过多少、加起来多少」也写清是记了大小的那几个，大小未知的几个没算进合计。以前这几行不写口径，大小分布还写「全部加起来」，看着像把全部 App 都算了，其实没记录的都被悄悄排除。复制和分享的统计摘要带的是同一组数、同一句话。下载记录分析里「成功下载的安装包一共约多大」也一样：能估的几次、另有几次的 App 已不在目录或没记大小估不出，都写清；一次都估不出时会明说明，不再整行消失。数字本身没变，只是把没算谁写出来。全是本机目录和记录数据，离线模式开着也能看，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "首页",
    "最近看过最多记几个？能看全吗？",
    "能。打开首页「最近看过」，先摆最近看的 5 个，标题写清「前 5 个（共记 N 个）」，名单下面点「展开全部 N 个」就能逐行看完记着的全部，再点「收起，只看最近 5 个」折回去；记着的不超过 5 个时标题直接写共记几个，不摆展开按钮。以前这里只记 10 个、只摆 5 个，标题还写「最近看过 · 5 个」，后 5 个无处可看。现在最多记 50 个，标题下面写清满了最旧的会被挤掉；记着但已经不在目录里的几个会单独写明没摆出来，不会假装不存在。展开后每行照旧能进详情、点叉单条移除；「收藏最近看过还没收藏的」数的是全部记着的，不再只数摆出来的 5 个，确认框会写清已经不在目录的几个没算进来。清空照旧先弹确认，共记几个、还没展开的几个、不在目录的几个都写清。在设置里关掉「记录搜索词和最近看过」后，这区会写明已暂停记录、下面是旧记录，新看的不再记也不补记。名单只存在这台手机上，离线模式开着也能看，不发网络请求；对比选 App 和为你推荐吃到的最近看过也跟着变长。",
    null, null,
    ),
    FaqItem(
    "下载",
    "下载记录最多记几条？页头为什么不写一共下载过几次？",
    "最多记最近 200 条。打开「我的 → 下载记录」，页头写的是「记着最近 N 条：成功几条、没下成几条（最多记 200 条，满了最旧的会被挤掉）」，成功加没下成就是记着的条数。以前这里只留最近 50 条，第 51 条会把最旧的挤掉，页头和「我的」页的下载记录行却都写「一共下载过 N 次」，下超过 50 次以后就是假数；流量统计、存储与流量月报、商店统计的下载记录分析、详情页「你下过这个」吃的都是同一份名单，更早的下载也会从里面悄悄消失。现在上限提到 200 条，旧记录原样保留、从此往后长，页头和「我的」页都改成记着最近几条，不再冒充一共下过几次。名单摆法没变：先露最近 15 条，点展开全部看完，按天分组、搜索名称或版本、只看下成或没下成都照旧；逐条删、只清哪一类、清空全部也照旧，清之前都会先确认条数。备份导出带的是记着的这些记录，导入最多也留 200 条，回音数的是真存下的条数。官方外链的 App 在店内下不了，不产生下载记录。记录只存在这台手机上，离线模式开着也能看，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "开始使用",
    "对比快捷选能看全吗？收藏和最近看过的只露十个？",
    "能看全。打开「应用对比」选 App，搜索框是空的时候，下面会先列你收藏和最近看过的：收藏的在前、最近看过的在后，每行标着是收藏还是最近看过，点一下就选上，选满两个直接进对比表。以前这里只摆前 10 个，表头写了总数，第 11 个以后却没有任何入口，只能改去搜索框逐个搜；最近看过能记 50 个、收藏又不限量，够不着的那截越来越长。现在名单下面有「展开全部 N 个」，点开逐行看完，整页往下滑到底，再点「收起，只看前十个」折回去；共 10 个以内时不摆这个按钮，样子和以前一样。表头写清共几个、没展开时先列前几个、展开后已全部列出；收藏或最近看过里已经不在目录的 App 以前被悄悄排除，现在表头会写明另有几个已不在目录里、没列，全部都不在目录时也会明说，不会整块消失装没事。已经选上的那个不会再列一遍。开始打字搜索这一块照旧收起，清空搜索它又回来，展开状态还在。官方外链的 App 也能这样选进对比，只是比目录里的事实，不会在店内下载。名单只存在这台手机上，离线模式开着也能选，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "开始使用",
    "新收录日志最多记几条？一批新货会不会记不全？",
    "最多记最近 300 条。打开「我的 → 新收录日志」，名单上面写着「记着最近 N 条新收录（最多记 300 条，满了最旧的会被挤掉）」，其中已经不在目录里的几条也会写清，目录还没加载完时不会乱报这个数。以前这里最多只记 80 条，可目录一批新增经常超过 80 个，一次刷新靠后的新 App 当场就不记进日志，已知名单还照常更新成新目录，它们以后也不会再算新收录，悄悄丢了无处可查。现在上限提到 300 条，一批新增 300 个以内全记下，旧记录原样保留、从此往后长，满 300 条后最旧的才会被挤掉。「我的」页新收录日志入口以前写「最近新收录了 N 个 App」，N 其实是日志条数，同一个 App 记两条会被数成两个，现在改成「记着最近 N 条新收录」。名单摆法没变：先露最近 15 条，点展开全部看完，搜索名称或作者、只看还能下载的、整页下载和整页收藏、逐条移掉都照旧，页头数的是全部记着的，不随搜索筛选变。首页「新收录 · 最近 5 个」照旧是去重后还在目录的最近 5 个。官方外链的 App 照旧只收藏、不在店内下载。记录只存在这台手机上，离线模式开着也能看，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "开始使用",
    "流量记录最多记几条？页头为什么不写一共下载了几次？",
    "最多记最近 2000 条。打开「我的 → 流量统计」，页头写的是「记着最近 N 次下载流量，一共多少（最多记 2000 条，满了最旧的会被挤掉）」，N 和总流量都是同一份记着的名单算的。以前这里只留最近 500 条，第 501 次下载会把最旧一条挤掉，页头却写「一共下载了 N 次」，下超过 500 次以后次数和总流量都是假数；近 30 天流量上限、近 14 天图、按网络和按 App 的榜、存储与流量月报、下载历史导出吃的都是同一份名单，更早的下载也会从里面悄悄消失。现在上限提到 2000 条，旧记录原样保留、从此往后长，导出卡那行也改成「记着最近 N 条流量记录」。备份导出带的是记着的这些记录，导入最多也留 2000 条，回音数的是真存下的条数，以前被上限裁掉的也算进去。月报摘要里「一共下载了 N 次」说的是那个月内的次数，前面带月份，口径没变，上限变大后旧月份的数也更完整。清掉流量记录照旧先确认删几条，清完统计从零开始，下载记录本身不受影响。官方外链的 App 在店内下不了，不产生流量记录。记录只存在这台手机上，离线模式开着也能看，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "开始使用",
    "通知中心最多记几条？未读的会被挤掉吗？",
    "最多记最近 500 条。打开「我的 → 通知中心」，汇总卡下面写着「最多记最近 500 条，满了最旧的会被挤掉，未读的也一样，先看先清更稳妥」。以前这里只留最近 100 条，更新提醒、下载完成、目录变更和订阅命中都往这里记，装的 App 多时 100 条很快满，没来得及看的未读通知会被新通知悄悄挤掉，页头只写有几条未读、共几条，从没写过上限。现在上限提到 500 条，旧通知原样保留、从此往后长；满 500 条后新通知进来，最旧的一条被挤掉，不分已读未读，所以重要的先看、看完的清掉更稳妥。先露 15 条展开全部、只看未读、按标题或 App 名搜索、全部标已读、只标一类已读、清掉已读和清空全部都照旧，个数还是按同一份名单算，未读按类拆开的数加起来还是未读总数。备份导出带的是记着的这些通知，导入最多也留 500 条，回音数的是真存下的新条数，以前被上限裁掉的也算进去。官方外链的 App 在店内下不了，不产生下载完成通知。通知只存在这台手机上，离线模式开着也能看，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "开始使用",
    "目录变更历史最多记几次？",
    "最多记最近 200 次。打开「我的 → 目录变更中心」，滑到「变更历史」，标题下面写着「最多记最近 200 次，满了最旧的一次会被挤掉」。以前这里只留最近 50 次，目录每次刷新带出新增、更新或下架就记一条，第 51 次会把最旧一次悄悄挤掉，标题和「我的」页都写「记了 N 次」，像一共见证过多少次，只有还没有记录时的空状态小字写了上限。现在上限提到 200 次，旧记录原样保留、从此往后长；满 200 次后新的一次进来，最旧的一次被挤掉。先露最近 15 次、点展开全部看完、逐条点开看新增更新下架的名单、清空历史先确认条数，都照旧，个数还是按同一份名单算。订阅管理的最近命中扫的也是这份历史，上限变大后更早的命中能留更久。备份导出带的是记着的这些记录，导入最多也留 200 次，回音数的是真存下的条数。记录只存在这台手机上，离线模式开着也能看，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "开始使用",
    "分类和作者订阅最多订几个？满了会怎样？",
    "分类和作者一共最多 1000 个。打开「我的 → 订阅管理」，汇总卡下面写着「分类和作者订阅一共最多 1000 个，满了再订新的会订不上、也不会挤掉旧的；单应用更新订阅不在这个数里」，汇总的分类数加作者数就是占用的个数。以前上限是 200 个，界面上从没写过，订满了再在详情页点「关注作者」或「订阅本分类」、在分类页点订阅、在订阅管理开开关，开关会弹回去，回音还假报「已取消订阅」，明明从没订过。现在上限提到 1000 个，旧订阅原样保留；真订满 1000 个时再订新的，五处入口都会明说订阅已经满了、这次没有订上谁、先去订阅管理取消几个不用的再订，不会挤掉旧订阅。单应用更新订阅是另一份名单，不占这个数，订多少都不受影响。备份导出带的是记着的这些订阅，导入回音数的是真存下的新条数。订阅只存在这台手机上，离线模式开着也能订能取消，不发网络请求；订阅命中的提醒照旧等目录刷新后才来。",
    null, null,
    ),
    FaqItem(
    "开始使用",
    "收藏分享一次最多能导入几个？",
    "一次最多导入 10000 个收藏。打开「我的 → 收藏分享」，导入卡的说明里就写着这个上限；「我的收藏」里的「导入收藏」弹窗也是同一个上限，和设置备份里收藏的上限一致。以前这里最多只能导入 1000 个，可收藏本身能存 20000 个，分享全部收藏、复制清单、复制短码导出的都是整份名单，收藏超过 1000 个的人把清单发给朋友，朋友预览时整份被拒、报「导入的收藏太多了，最多 1000 个」，自己导回来也一样；短码更坑，超过 1000 个会悄悄只剩前 1000 个、还不报错，导入完才发现少了一大截。粘贴也跟不上：输入框只收 100 万字，几千个收藏的分享文本粘进来先被截断，再报读不懂。现在上限提到 10000 个，装得下整个目录的收藏，粘贴上限提到 400 万字；真超过 10000 个（短码也一样）会明说太多了、整份不导入，不会悄悄截断。预览勾选、合并导入不动现有收藏、替换导入先确认、不在目录的跳过并计数、分组跟着导入，这些都没变；收藏总数仍最多 20000 个，回音报的是真存下的个数。导入只写本机，离线模式开着也能导，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "开始使用",
    "一个收藏分组最多能装几个？组满了移动会怎样？",
    "一个组最多装 10000 个。打开「我的 → 我的收藏」，点某个 App 的「移动分组」，弹窗里每个组后面写着现在有几个；详情页点收藏分组、批量管理勾选后整批放进组，也是同一个上限。以前一个组最多只能装 1000 个，可收藏本身能存 20000 个、收藏分享一次能导入 10000 个，想把一大批收藏整批放进一个组，1000 以后全装不下；更坑的是单个往满组里移，回音还假报「已移到」，其实它落在了未分组、原来的组也丢了。现在上限提到 10000 个，装得下整个目录的收藏，旧分组原样保留；真装满 10000 个时再移，回音会明说这个组已经装满了、这次没有放进去、还留在原来的组或未分组，收藏也不会被顺带动掉，批量整批放会写清真放进几个、还剩几个没进去。未分组一次全放进一个组、两个分组合并也吃同一个上限，装不下的处理照旧：前者留在未分组并写清个数，后者整次不合并。分组个数本身最多 200 个（v10.512.0 起，以前是 50 个）。分组只存在这台手机上，离线模式开着也能移动，不发网络请求；官方外链的收藏进组也只是名单里一条，不产生店内下载。",
    null, null,
    ),
    FaqItem(
    "开始使用",
    "评分和笔记最多能存几条？满了会怎样？",
    "一共最多存 10000 条，一个 App 一条（评分和笔记合在同一条里）。打开「我的 → 我的评分」，汇总卡下面就写着这个上限。以前最多只能存 2000 条，可目录里有 7510 个 App、收藏能存 20000 个，给超过 2000 个 App 打过分或写过笔记以后，再给新 App 存就存不上，报错还不写上限是多少；设置备份导入时超过 2000 条的那截也会被悄悄跳过。现在上限提到 10000 条，装得下给整个目录打分，旧评分和笔记原样保留，备份导入也跟着能导进来。真存满 10000 条时再给新 App 存，会明说已经满了、这次没有存上、先删掉一些旧的再存新的，旧的不会被挤掉；改已有的一条（改星、改笔记、只清评分或只清笔记）不受影响。每条笔记最多 2000 字是另一回事，这个没变。评分和笔记只存在这台手机上，离线模式开着也能打分写笔记，不发网络请求；官方外链的 App 也能打分写笔记，只是本机一条记录，不产生店内下载。",
    null, null,
    ),
    FaqItem(
    "开始使用",
    "一个 App 最多能打几个标签？每个能多长？",
    "最多打 12 个、每个最多 20 个字。打开「我的 → 我的收藏」点某个 App 的「打标签」，或者在详情页点「给收藏打标签」，编辑框上面就写着这个上限，用逗号或空格分开，常用、待试几个预设点一下就加上。以前最多只能打 6 个、每个最多 12 个字，第 7 个保存时悄悄丢掉、超过 12 字的悄悄截断，收藏页编辑框还只写最多 6 个、连字数上限都没写。现在上限提到 12 个、20 个字，旧标签原样保留、顺序不变；批量管理里整批打标签、标签改名也吃同一个上限，批量打时某个 App 已经满 12 个会跳过它、不会挤掉旧标签，打完回音写清满了跳过几个。超过 12 个或太长的，保存后按清理后的真实名单报，不会假装全存下了。标签只存在这台手机上，离线模式开着也能打，不发网络请求；官方外链的收藏打标签也只是本机名单，不产生店内下载。",
    null, null,
    ),
    FaqItem(
    "开始使用",
    "收藏分组最多能建几个？满了会怎样？",
    "最多建 200 个。打开「我的 → 我的收藏」点「新建分组」，弹窗里写着现在有几个分组、最多建 200 个；详情页点收藏分组、批量管理里整批放进组，弹窗里新组输入框上面也是同一行。以前最多只能建 50 个组，可收藏本身能存 20000 个、每组能装 10000 个，按作者或题材把收藏细分的人建到第 51 个就被拒，三个建组入口事先还都不写上限、撞墙才报错；备份里超过 50 个组时导入还会把超出的组悄悄丢掉。现在上限提到 200 个，旧分组原样保留、顺序和成员不变，备份导入也跟着能导进来。真建满 200 个时再建会明说分组太多了、这次没有建上、先删掉不用的再建，旧的不会被挤掉。分组名最多 30 个字是另一回事，这个没变。分组只存在这台手机上，离线模式开着也能建，不发网络请求；官方外链的收藏进组也只是本机名单，不产生店内下载。",
    null, null,
    ),
    FaqItem(
    "开始使用",
    "保存的搜索最多能存几个？满了会怎样？",
    "最多存 200 个。打开搜索页选好关键词或分类，点「保存当前条件」，弹窗里写着现在存了几个保存的搜索、最多存 200 个；点「管理」打开管理弹窗，名单上面也是同一行。以前最多只能存 50 个，可订阅能订 1000 个、收藏分组能建 200 个，按题材或用途把常用筛选存下来的人存到第 51 个就被拒，保存弹窗和管理弹窗事先还都不写上限、撞墙才报错；备份里超过 50 个保存的搜索时导入还会把超出的悄悄丢掉。现在上限提到 200 个，旧保存的搜索原样保留、置顶和顺序不变，备份导入也跟着能导进来。真存满 200 个时再存新的会明说保存的搜索太多了、这次没有存上、先删掉不用的再存，旧的不会被挤掉；保存和已有完全相同的条件是更新那一条、不占新名额，满了也能存。名字最多 40 个字、关键词最多 100 个字是另一回事，这个没变。保存的搜索只存在这台手机上，离线模式开着也能存，不发网络请求；套用到官方外链的 App 也只是筛选，不产生店内下载。",
    null, null,
    ),
    FaqItem(
    "开始使用",
    "换手机导入备份，下载记录会跟着过来吗？",
    "会了。打开「我的 → 设置 → 设置备份」，导出、复制或存成文件的备份里现在带上记着的下载记录，最多 200 条，和「我的 → 下载记录」里看到的是同一份。换手机或重装后点「导入备份」粘贴进来，文本框下面的预览会先报这份备份里有几条下载记录，点「导入」后下载记录整份换成备份里的、最多留 200 条，回音会报真恢复了几条；详情页「你下过这个」和月报分析吃的也是这份名单，跟着一起回来。以前备份卡明写下载记录不在里面，换机导入后记录全没、只能从零开始。现在带上了；拿旧版本导出的备份导入也没事：旧备份没有这一节，现有的下载记录不会被动。置顶收藏、藏起的推荐、记下的对比和 GitHub 登录仍不在这份备份里，卡上写清了。收藏、标签、分组、保存的搜索、订阅和忽略更新照旧是合并进来、不会删现有的。备份只是一段文本，导出、复制、存文件、导入全在本机，离线模式开着也能做，不发网络请求；官方外链的 App 在店内下不了，不产生下载记录。",
    null, null,
    ),
    FaqItem(
    "应用对比",
    "记下的对比最多能记几组？满了会怎样？",
    "最多记最近 100 组。打开「我的 → 应用对比」，选好两个 App 看到对比表后点「记下这组对比」就记下一组，还没选满两个时搜索框下面有「记下的对比」区，区头写现在共几组，区头下面写清最多记最近 100 组、满了最旧一组会被挤掉。以前最多只能记 20 组，可保存的搜索能存 200 个、收藏分组能建 200 个，常拿同类 App 两两对比的人记到第 21 组最旧一组就被挤掉，区头事先还不写上限、挤掉时才在回音里说。现在上限提到 100 组，旧记下的原样保留、左右顺序不变；真记满 100 组再记新的，最旧一组会被挤掉，回音会明说只记最近 100 组、现在共几组。同一组不会重复存，左右互换算另一组；每组行尾能点「移掉」只移这一组，移掉最后一组回音也还在。组里有 App 已经不在目录时行照样摆出来并写清看不了，点它只回音说明，能移掉清掉。清空重选只清当前选的两个，不清记下的；收藏、已装和下载都不动。记下的存在本机，退出再进、重启都还在，离线模式开着也能记、能移、能看，不发网络请求；官方外链的 App 照样能记能看，只是比目录事实、不会在店内下载。记下的对比不在设置备份里，换手机导入备份不会跟着过来。",
    null, null,
    ),
    FaqItem(
    "GitHub 星标",
    "我星标的太多，怎么找其中一个？",
    "打开「我的 → GitHub 账号」，登录后「我星标的」汇总下面现在有搜索框，在里面打名称、作者、包名或仓库名就能找，不分大小写。以前这页没有任何搜索，星标几十上百个只能逐行往下翻，店里没有的仓库还得一档一档点「再看」；收藏、下载记录、更新、评分、通知这些长名单早都能搜，就这页漏了。现在输入就过滤下面两份名单：店里有的和店里没有的一起搜，搜索框下面写清找到几个、店里几个、店里没有几个，两边加起来就是找到的总数；店里没有的那组区头也按搜到的数写、先露 20 个再 40 个一档的看法照旧。两边都搜不到时会摆「没搜到星标」，点「清空搜索」就恢复整份名单，搜索框尾部也有清空按钮。汇总行和「下载这几个」「还没收藏的一次全收藏」两个批量按钮仍管整份名单，不受搜索影响，找到那行也明说了，不会以为批量只管搜到的。逐行取消星标、点行进详情、店里没有的点开去 GitHub 都照旧；官方外链的星标照样能搜到，行里写去官方页下，不进店内下载。搜索只在本机已经拉下来的名单里找，不发网络请求，离线模式开着也能搜已拉到的名单（拉名单本身离线时照旧拦住）；退出登录会清掉搜索词。",
    null, null,
    ),
    FaqItem(
    "收藏",
    "同类推荐和榜单里能直接收藏吗？",
    "能。详情页滑到「同一作者」和「同类推荐」，每一行右上角现在也有那颗心：没收藏是空心，点一下当场变实心红、收藏好，不用点进那个 App 的详情再返回；已收藏的点一下取消，分组和标签记录不会删，再收藏回来还在。以前这几行能下载、能加入对比，已收藏也只露一个小红心标记，唯独不能当场收藏，首页、分类、搜索那些名单早就能了，就这几处漏了。更新日志聚合、分类深度榜单、更新策略里等着更新的行也一起补上了，样子和点法跟首页行一模一样。点心不会进详情，点行其它地方照旧进；官方外链的 App 也能收藏（只是记名单，下载仍去官方页，不会在店内排队），正在下载时点收藏不影响下载。我的收藏名单本身不放这颗心，免得取消收藏行当场消失丢位置，在那儿用行下的「取消收藏」按钮；收藏夹分享、目录分布那些紧凑小行也没有这颗心，点进去在详情里收藏。收藏只写在这台手机上，离线模式开着也能点，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "详情",
    "详情页的许可证标签能点吗？",
    "能。打开任意 App 的详情，信息标签行里「许可证：GPL-3.0 ›」现在和旁边的分类标签一样能点。点它就直达「我的 → 许可证说明」，这个 App 的那一种许可证排在最前面、已经展开它那批 App：大白话讲解、目录里共几个、店内能下几个和官方外链几个，都和从「我的」正常进来看到的是同一份，展开的名单逐行照旧能下载、收藏、加入对比，官方外链照旧去官方页。以前这个标签点了没反应，想看同许可证还有哪些 App，只能退出详情、进「我的」翻到许可证说明、再在名单里找那一种。许可证没标注的 App 不摆这个标签。点完返回是回「我的」首页，不回刚才的详情；想接着看那个 App，展开名单里就有它，或者去首页最近看过找。从「我的」正常进许可证说明，顺序和样子一点不变。跳转只在本机切页，离线模式开着也能点，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "排序",
    "名单能按包大小从小到大排吗？",
    "能。分类页、搜索结果和「我的收藏」的名单上面点「排序」，现在多一档「包最小」：记了安装包大小的 App 从小到大排，流量紧、空间紧时先挑小包下，不用逐行看大小自己比。以前这三处排序只有默认、星标最高、最近更新和名称，首页的轻量货架和分类深度的轻量榜又是固定名单，不能在当前这份名单里就地排。没记大小的 App 整批排在最后、彼此顺序不变：官方外链的包不在店里、大小没记，店内也有少数没记大小，它们不会假装成 0 字节排到最前面。名单个数、分类和搜索筛选、收藏的标签分组都不受排序影响；收藏置顶只在默认顺序里排前面，选了包最小就纯按大小排。排序选择会记住，进详情再返回还在；只在本机名单上排，离线模式开着也能排，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "更新",
    "没记大小的更新会算进「只更新小包」吗？",
    "不会了。打开「更新」页，汇总卡里「只更新小包」现在只排记了安装包大小、而且不超过 50MB 的更新。以前没记大小的店内 App 大小记的是 0，筛选时被当成 0 字节的小包一起排进下载，按钮上的个数也算它，流量紧时点下去可能下到一个其实很大的包。现在没记大小的不算小包：按钮个数只数真小包，按钮下面写清另有几个没记大小先留着，点开确认弹窗也会再写一遍。它们没有被藏起来，逐个点更新照旧能下，点「全部更新」也会一起排，只是确认和汇总卡的合计会写清几个没记大小、合计没算它们，实际流量会比合计大。更新日志页和更新策略页的批量确认也是同一口径。官方外链照旧去官方页下、不进店内队列，被你忽略的更新照旧不动。",
    null, null,
    ),
    FaqItem(
    "开始使用",
    "在别的应用里看到开源 App，能直接分享进商店吗？",
    "能。在浏览器、GitHub 或聊天里看到一个开源 App，点分享、在分享面板里选图寻开源商店就行。以前商店根本不在分享面板里，只能自己复制仓库名、打开商店、点搜索再粘贴找。现在分享进来的 GitHub 仓库链接（带 releases 尾巴也认）、F-Droid 链接或包名，目录里有这个 App 就直接打开它的详情页，下载、收藏、看权限都和自己搜到的一样；目录里没有、或者同仓库同包名有好几个拿不准的，就落到搜索页并把词填好，搜索框下面会写清是从分享打开的，改词就能重搜。分享的文字只在这台手机上看一遍，不会打开那个链接，也不会发到网上，离线模式开着也能查本机目录。官方外链的 App 对上了照样进详情，下载仍去官方页。商店已经开着时再分享进来，会重新落到那个 App 或搜索页；返回就回首页。",
    null, null,
    ),
    FaqItem(
    "更新",
    "点开更新提醒或订阅提醒的通知，会直接到哪一页？",
    "会直接到通知里说的那一页。收到「有几个 App 出了新版」的更新提醒，点开就进「更新」页，待更新名单摆在眼前，不用再自己点页签找；收到订阅提醒，点开就进「我的 → 通知中心」，返回回「我的」首页。以前这两条通知正文里明明写着去更新页、去通知中心，点开却只把商店拉到打开先到的那一页，还得自己再找。现在和长按商店图标的快捷方式、桌面小部件点开是同一条落地路：商店已经开着时点通知，也会重新落到那一页，不会停在旧页面。设置里选的「打开商店先到哪一页」只管普通点图标打开，不会把通知改道。下载完成通知点开照旧直接弹系统安装，不受影响；离线模式开着点通知也能落地看本机名单，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "下载",
    "装好的 App 能把安装包分享给朋友吗？",
    "能。打开一个已经装好的 App 的详情页，「卸载这个 App」和「应用设置」下面多了一个「分享已装的安装包」。点它先弹确认，写清分享的是手机上装好的哪一版、安装包多大；确认后商店先复制一份到自己的缓存，再打开系统分享面板，选个应用发出去就行。以前只有商店自己下过、还留在离线安装包里的包能分享，App 是从别处装的、或离线包早清掉了，就没法把装好的这一版发给朋友。原 App 和它的数据都不动，副本只留最新一份，清缓存能清掉它。有些 App 是拆分安装的，确认框会明说另外还有几个拆分包、这里只能分享主包，对方单独装主包可能装不上或缺功能。官方外链的 App 许可证不允许店内分发，详情页不摆这个按钮，照旧去官方页获取；没装的 App 也没有这个按钮。离线模式开着也能分享，这是纯本机复制，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "开始使用",
    "桌面小部件上的 App 名能直接点开吗？",
    "能。桌面小部件下面三行写的是待更新的 App（没有待更新时写的是推荐），现在点哪一行就直接进那个 App 的详情页，和「我的 → 桌面小部件」预览卡里逐行点开是同一个去向。以前桌面上这三行是一整块，点哪一行都跳到「为你推荐」页，哪怕写的是待更新的 App 名，想看写着的那个还得自己再找。点小部件标题那一块照旧进「更新」页，右上角「刷新」照旧只刷新数字。小部件快照有点旧、某个 App 已经不在目录里时，点那一行会停在商店首页，点「刷新」生成新快照后名单就换成新的。推荐行里如果是官方外链的 App，点开进详情照旧去官方 GitHub 下载，不会在店内下。离线模式开着点小部件也能进详情看本机目录，不发网络请求。",
    null, null,
    ),
    FaqItem(
    "开始使用",
    "下拉栏能放一个看更新数的磁贴吗？",
    "能。从屏幕顶部下拉打开快捷设置，里面可以放一个「TuxunOpen 更新」磁贴：有新版时它亮着、下面写着几个应用有新版，都最新时写「都最新」，点它收起下拉栏直达商店的「更新」页。添加的方法：打开「我的 → 桌面小部件」，点「加到下拉栏」，安卓 13 及以上会弹系统确认，确认后就加好了，本来就在下拉栏里也会明说；安卓 12 及以下没有一键添加，页面上会写手动添加的步骤（下拉两次点「编辑」，找到「TuxunOpen 更新」拖上去）。磁贴上的数字和桌面小部件、预览卡是同一个数，只数能在店内直接下的新版，你忽略的更新和外链 App 的新版不算进去，外链 App 照旧去官方页更新。磁贴只读本机快照，不联网，离线模式开着照样显示、照样能点开；数字有点旧时，进商店刷新一次目录或在小部件页点「立即刷新」，磁贴下次下拉时就是新数。还没生成过快照时磁贴写「点开查看更新」，不会假装都最新。",
    null, null,
    ),
    FaqItem(
    "开始使用",
    "介绍和更新说明能长按选字复制吗？",
    "能。详情页的「介绍」和「更新说明」、版本历史里每一版的说明、「我的 → 更新日志聚合」展开的说明、帮助中心展开的答案、许可证页展开的说明、关于页版本历程的每条说明，都可以长按选中：长按文字会出选字手柄，拖手柄改范围，点「复制」就进剪贴板，贴去翻译、笔记或发给朋友都行。介绍和说明折叠时选中的是当前显示的那段，先点「展开全文」再选就能选全。名单行、按钮和标题这类短文字照旧不能选，长按名单行不会和点行进详情打架；短按、滚动、展开收起也都和以前一样，选字只吃长按。选字复制不联网，离线模式开着照样能用，外链 App 的介绍和说明同样能选（只是读文字，下载照旧去官方页）。",
    null, null,
    ),
    FaqItem(
    "开始使用",
    "介绍和更新说明能朗读吗？",
    "能。打开 App 的详情页，「介绍」下面有「朗读介绍」，「更新说明」卡里有「朗读更新说明」，点一下手机的系统语音就从头读全文，介绍和说明折叠着也读全，不用先展开。读的过程中按钮变成「停止朗读」，点它立刻停；读着介绍时点「朗读更新说明」，会先停介绍再读说明，不会两个声音叠着。读完或停下都会在按钮下面写清。离开详情页会自动停读，不会在后台继续念。朗读用的是手机自带的文字转语音，不联网、不多要权限，离线模式开着照样能读；外链 App 的介绍和说明同样能朗读（只是读文字，下载照旧去官方页）。要是手机没有语音引擎、或系统语音里没有中文语音，按钮下面会明说没读成，并告诉你去系统设置里的「文字转语音」检查，不会假装在读。没有介绍正文或没有更新说明的 App，那一节照旧不出现，也没有朗读按钮。",
    null, null,
    ),
    FaqItem(
    "开始使用",
    "详情页能打印或存成 PDF 吗？",
    "能。打开任意 App 的详情页，介绍下面那排小按钮里点「打印这一页」，商店会把这个 App 的作者、分类、版本、包大小、许可证、官方链接、介绍全文、更新说明和权限清单排成一份干净的资料页，打开系统打印预览；在预览里选打印机就能真打，选「另存为 PDF」就存成一个 PDF 文件。还没在预览里确认之前什么都不会打出来，关掉预览就取消。打印稿不带截图，也不带你的评分和笔记；官方外链 App 同样能打资料页，稿上会写清下载去作者官方页面，只给官方链接。目录没记大小的会写「大小未知」，还没收集到权限清单的会写明这不代表它不申请权限，没有介绍或更新说明的就不摆那一节，不会编数。打印全程在本机排版，不联网、不多要权限，离线模式开着照样能打。要是手机没有可用的打印服务、预览没打开，按钮下面会明说，并告诉你先用「分享卡片」或长按介绍选字复制留底。",
    null, null,
    ),
    FaqItem(
    "开始使用",
    "详情页和收藏能生成二维码吗？",
    "能。打开任意 App 的详情页，介绍下面那排小按钮里点「二维码」，弹窗里就是这个 App 官方链接的二维码，朋友拿手机扫一下就打开官方页；弹窗里还能保存到相册、复制链接，链接全文也能长按选字。官方外链 App 编的同样是官方链接，扫开去作者官方页下载，商店不经手它的安装包。目录里没记官方链接的 App 点了会明说生成不了，可以改用分享卡片。收藏夹分享页也有「生成收藏二维码」，编的是和「复制收藏短码」逐字同一条短码，朋友扫到后粘贴到收藏分享页就能导入你的收藏名单；收藏太多、短码超过二维码容量时，弹窗会明说共几个收藏、短码多长、生成不了，请改用复制短码或分享清单，不会摆一个扫不出来的假码。二维码全程在本机生成，不联网、不多要权限，离线模式开着照样能生成；保存到相册只写这一张图，存没存成当场写清。",
    null, null,
    ),
    FaqItem(
    "下载",
    "能用 TuxunOpen 打开别人发的安装包吗？",
    "能。朋友发来一个安装包、或文件管理器里躺着一个 .apk，点开时选 TuxunOpen（也可以把它设为安装包的默认打开方式），商店会先打开一页给你看清：这个包叫什么、包名和版本是多少、多大、申请哪些权限；手机里装没装过、比已装的版新还是旧、签名对不对得上，都会当场写清。目录里有这个 App 时还会写清目录记的版本和这个文件谁新谁旧，并能点「看目录详情」直达详情页；目录里没有的会明说商店不认识它，来源不明就别装。看完点「安装这个包」才打开系统安装确认；比已装旧、或签名和已装不一样时，页面会先明说系统会拒掉，不会假装能装。文件不是能装的 APK、或复制失败时也会明说没打开成。整个过程在本机复制和解析，不联网、不上传，离线模式开着照样能看能装；副本只留最新一份在商店缓存里，清缓存能清掉。官方外链的 App 店内不提供下载，这个文件是你自己打开的，商店不经手分发。",
    null, null,
    ),
    FaqItem(
    "下载",
    "下载时切到别的 App，能看进度、暂停或取消吗？",
    "能。店内下载真正开始后，通知栏会有一条下载进度通知：正在下哪个 App、下到百分之几、已下多少共多少、速度多快都写清，进度条跟着走；总大小没记的只写已下多少、进度条转圈，不编百分比。通知上带「暂停」和「取消下载」两个按钮，暂停后按钮变「继续」、通知写明停在百分之几，取消和在下载队列里取消一样真取消、半成品删掉；点通知本体直达「我的 → 下载队列」。下载完校验时通知写「正在校验」、暂停取消按钮撤掉（校验是本机核对，没法暂停），校验通过进度通知撤掉、照旧发完成通知点开安装；没下载成进度通知会换成一条写清原因，点开进队列重试；自己取消的直接撤掉。排队还没开始下的不摆进度通知，离线或仅 Wi-Fi 拦下的也不会假装在下。进度通知跟设置里「下载完成提醒」是同一个开关，关掉就没有进度、完成和失败通知，下载本身照旧；下载中途关掉开关进度通知当场撤掉。手机没给通知权限时通知发不出去，下载照旧、队列里进度照看。官方外链不在店内下载，不产生这条通知。",
    null, null,
    ),
    FaqItem(
    "通知",
    "某一类通知收不到了，在店里能看能改吗？",
    "能。商店的通知在系统里分四类：下载进度、下载完成、更新提醒、订阅提醒。打开「我的 → 设置 → 通知」，系统通知权限那一行下面四类逐行摆着，每行写清它在系统里现在是什么状态：已开启的写「系统里已开启，点开能调响铃和震动」，被关掉的写「系统里已关闭，这一类发不出来，点开去打开」，还没发过这一类的写「还没发过这类通知，点开先建好再去系统里调」。点任意一行就打开系统里这一类的设置页，开关、响铃、震动、锁屏显示都在那一页调；改完返回商店，这一行状态当场跟着变。以前在通知栏长按把某一类关掉，设置页只看总权限、还写着提醒能发出来，那一类却永远收不到，现在一眼能看出是哪一类被关了。系统通知总权限没开时，四行会统一写「系统通知权限没开，这一类也发不出来」，先点上面「去开启」把总权限打开。店里自己的开关（下载完成提醒、更新提醒和单应用订阅）照旧管商店发不发，系统分类管发出来什么样，两层都要开着才收得到；离线模式开着也能看能改，不发网络请求。官方外链不在店内下载，不产生下载进度和下载完成这两类通知。",
    null, null,
    ),
    FaqItem(
    "下载",
    "下载切到后台就变慢或断掉，是被电池优化拦了吗？",
    "有可能，先来店里看一眼。打开「我的 → 设置 → 系统」，第一行「电池优化」写着系统现在怎么管商店：写「系统已把商店放行，后台下载不会被电池优化暂停」的，说明电池优化没拦，变慢多半是网络或对方服务器的问题；写「系统电池优化管着商店，切到后台下载可能被暂停，点开去放行」的，就是它在管——点这一行打开系统电池优化名单页，找到 TuxunOpen 改成不优化（各手机叫法不一，有的是「不受限制」），改完返回商店，这一行当场变成已放行。商店不会自己弹框要你放行，放不放行你在系统页自己定；放行只管系统会不会暂停商店后台进程，不保证下载速度，店里的下载开关也不受影响。读不到状态时这一行会明说读不到、让你点开去系统里看，不会假装已放行。「系统」区第二行「TuxunOpen 应用信息」直达商店自己的系统应用信息页，清缓存、改权限、强行停止、看占用都在那一页，不用退出去系统设置翻名单。两行都是本机系统状态，离线模式开着也能看能改，不发网络请求；官方外链不在店内下载，不受商店电池状态影响。",
    null, null,
    ),
    FaqItem(
    "详情",
    "全屏看截图时能把这张设为壁纸吗？",
    "能。点详情页任意一张截图进全屏，底栏页码下面有「把这张设为壁纸」，作用的是你正在看的这一张，左右滑换一张按钮自动指向新的一张。点开先弹确认：写清这是第几张、共几张，设好会换掉现在的壁纸，截图是竖版界面图、系统会按屏幕比例居中裁切，不保证整张不裁；再选只设主屏幕、只设锁屏还是主屏幕和锁屏都设，点取消就什么都不动。设的时候商店会联网拉这张截图的原图（不是缩略图），按钮会变「正在设置壁纸…」并暂时点不了；设好后按钮上方写清设到哪了，没设上也会照实说原因，比如链接拉不下来、格式认不出来、图片太大了，或这台手机不让应用设壁纸（那就先保存到相册，再去系统壁纸设置里设）。离线模式开着时设不了，会明说先关掉离线模式或先保存到相册，不会偷偷联网。设壁纸不往相册里存副本，收藏、下载和记录都不动；官方外链 App 的截图同样能设，下载照旧去作者官方页。动图截图只取第一帧。",
    null, null,
    ),
    FaqItem(
    "收藏",
    "朋友发的收藏二维码图能直接导入吗？",
    "能。打开「我的 → 收藏夹分享」，下面「导入别人的收藏夹」卡里点「从图片识别二维码」，选朋友发来的那张二维码图，商店会在本机把图里的收藏短码识别出来、填进导入框，再点「预览导入内容」看清有几个、勾选后合并导入，你现在的收藏在确认前不会动。以前店里只能生成收藏二维码，收到图的人还得用别的扫码工具扫出短码、复制、再回来粘贴，现在选图一步就填好了。识别全程在本机办，不联网、不上传图片，离线模式开着照样能识别；选图走系统选择器，不用给相册或相机权限。图里是链接二维码（比如详情页那种扫开官方页的）或别的文字时，会明说这不是收藏短码、导入框不动；图里没认出二维码或图读不出来也会照实说，换一张码清楚些的图，或者改用复制短码粘贴。一次最多导入 10000 个收藏的上限照旧，预览时会把关。",
    null, null,
    ),
    FaqItem(
    "我的",
    "桌面小部件能只显示更新或只显示推荐吗？",
    "能。新放一个桌面小部件时，系统会先打开一页问这个显示什么，三种选一：更新优先（有待更新先列待更新、没有再列推荐，就是小部件一直以来的样子）、只看更新（只列等着更新的应用，都最新时明说都最新）、只看推荐（标题是「为你推荐」，只列推荐的应用，点标题进为你推荐页）。每个小部件单独选，放两个可以一个只看更新、一个只看推荐，互不影响；已经放在桌面上的旧小部件不用重放，还是更新优先的样子。支持的桌面上长按小部件能重新打开那一页改，选好点「就这样放」才生效，点取消保持原样；新放时点取消就是不放这个小部件。三种样子读的是同一份本机快照，待更新数和店里、磁贴上是同一个数，只算店内待更新；选择只存在这台手机上，不联网，离线照常显示。每行点开进那个 App 的详情、右上刷新都照旧。店内「我的 → 桌面小部件」页的预览画的是更新优先的样子。",
    null, null,
    ),
    FaqItem(
    "搜索",
    "搜索能说话填词吗？",
    "能。打开「搜索」页，搜索框右边有麦克风按钮，点一下打开系统语音识别界面，说出应用名、作者或包名，说完识别出的字直接填进搜索框，结果当场按和打字完全一样的规矩出，分类筛选、热门和最近搜过都照旧；框里已经有字时麦克风和清空按钮并排，点麦克风重新说会换成新说的，识别错了也能直接改字或清空重打。填好的词点进结果时照旧记进最近搜过，记录开关关着就不记。商店不需要录音权限，录音和识别走系统服务，商店不收也不存你的声音。离线模式开着时点麦克风不会打开识别，会明说先关掉离线模式或直接打字，不会偷偷联网；手机上没有语音识别服务、或在识别界面取消没说话，搜索框下面都会照实说清，原来的字不会被动。官方外链应用照旧能搜到、照旧跳官方页。",
    null, null,
    ),
    FaqItem(
    "搜索",
    "选中文字能直接在店里搜吗？",
    "能。在浏览器、聊天或 GitHub 页面里看到一个应用名、包名或仓库名，长按选中那段文字，弹出的工具栏里点「在 TuxunOpen 搜索」，就直接进店：选中的正好是某个应用的仓库名或包名、目录里唯一对得上时，直接打开它的详情页；对不上就打开搜索页把选中的词填好，结果和自己打字搜完全一样，框下面会写明是从选中的文字打开的，改词就能重搜，不用再复制、切应用、粘贴。选中的文字只在这台手机上解析，不会当链接打开，也不会上传；离线模式开着照旧只用本地目录找，不联网。有些应用的选中工具栏不放第三方入口，那种情况复制后用分享进店或回店里粘贴搜索，规矩都一样。官方外链应用照旧能搜到、照旧跳官方页。",
    null, null,
    ),
    FaqItem(
    "搜索",
    "别的 App 点「去商店评分」能用 TuxunOpen 打开吗？",
    "能。很多 App 里的「给我们评分」「更多应用」「去商店更新」发的是安卓标准商店链接，以前 TuxunOpen 接不住，手机上没装 Play 商店时这类链接要么没人接、要么只能去别的商店。现在点这类链接，系统弹出的选商店框里会有 TuxunOpen，选它就进店：链接里写的包名在目录里唯一对得上时直接打开那个 App 的详情页，对不上就打开搜索页把包名或词填好，结果和自己打字搜完全一样，框下面会写明是从商店链接打开的，改词就能重搜。商店链接分两种都接：直达某个 App 的和带词搜索的。链接只在这台手机上读包名或词，不会当网址打开，也不会上传；离线模式开着照旧只用本地目录找，不联网。选过一次设为默认后以后会直接进店，想换回别的商店去系统设置里清掉默认打开方式就行。官方外链应用照旧能对上、能搜到，下载照旧跳官方页。",
    null, null,
    ),
    FaqItem(
    "外观",
    "桌面图标能跟系统主题配色走吗？",
    "能。安卓 13 起很多桌面有「主题图标」：打开后桌面图标按壁纸和系统配色统一染色。以前 TuxunOpen 的图标没带单色层，开了主题图标会被系统套一层灰底、原来的黑白图标缩在里面，和周围一排格格不入。现在图标带上了从原图提取的黑猫剪影单色层（胡须、尾巴、购物袋都在，袋子上的 S 是镂空的），开了主题图标就是猫剪影按系统配色显示，换壁纸配色跟着换。开不开在桌面自己的设置里（一般长按桌面空白处进壁纸与样式，或桌面设置里找「主题图标」），商店里没有这个开关，也不冒充能控制它；桌面不支持主题图标、或没打开时，看到的还是原来的黑白图标，一点不变。应用内关于页的图标、通知图标和长按图标的快捷方式都不受影响。",
    null, null,
    ),
    FaqItem(
    "外观",
    "横屏时导航为什么跑到左边了？",
    "手机横过来、平板或折叠屏展开时，屏幕变宽了、高度却变矮，底部导航栏再占一整条高度，名单能看的行数就更少了。所以窗口宽到 600dp 以上时，首页、分类、更新、我的四个入口会从底部挪到左边竖着排，名单能用满整个高度；四个入口的图标、文字、选中样子和「更新」上的数字角标都和底部时一模一样，点法也不变。竖回来变窄，导航就回到原来的底部。打开某个 App 的详情、搜索、对比这些页面时，导航照旧整条藏起来，左边也不会留一条；退回主页面再出现。旋转屏幕不会把你送回首页，当前在哪一页、名单滑到哪都还在。没有单独的开关：跟不跟宽屏走由窗口宽度决定，商店里不冒充能改它。纯粹是本地排版，不联网，离线模式照常。",
    null, null,
    ),
    FaqItem(
    "外观",
    "边缘滑返回时页面为什么跟着手指走？",
    "在详情、搜索、对比、分类深度、为你推荐、「我的」子页这些能返回的页面，从屏幕左边缘或右边缘慢慢往里滑，当前这一页会跟着手指移开、轻微缩小，滑到一半松手或滑回去，页面自己弹回原位、停在原页，不会退走；滑满松手才真退回上一层，一次只退一层，和以前点返回的规矩一样。以前滑返回时页面纹丝不动，松手才突然切走，想反悔也看不出会不会退，现在松手前就看得清。首页、分类、更新、我的四个主入口没有上一层，在那里滑返回照旧是回桌面，商店不拦。弹窗、全屏截图这类打开时滑返回照旧先关它们。用三键导航点返回键、或手机系统较旧时，照旧直接退一层，样子和以前一样。没有单独的开关：这是系统手势，商店里不冒充能改它；纯本地手势，不联网，离线模式照常。",
    null, null,
    ),
    FaqItem(
    "外观",
    "接上键盘能用快捷键吗？",
    "能。接上蓝牙键盘或用平板键盘套时，商店认这几组通用快捷键：Ctrl+K 或 Ctrl+F 直达搜索页，Ctrl+1、Ctrl+2、Ctrl+3、Ctrl+4 分别切到首页、分类、更新、我的，Ctrl+,（逗号）直达设置，Ctrl+/（斜杠）直达帮助中心，Esc 按返回的规矩退一层——详情、搜索、对比这些页面先退它自己，四个主入口没有上一层时 Esc 不拦、交给系统。跳转时会关掉压在上面的详情、对比等页面；已经在搜索页时按 Ctrl+K 不会清空你打的字。输入框里的 Ctrl+A 全选、Ctrl+C 复制、Ctrl+V 粘贴照旧能用，商店只认上面这几组，不抢编辑键。新手引导没走完、或正打开一个安装包看详情时，Ctrl 组合不生效，安装包页按 Esc 可以关掉它。弹窗、全屏截图打开时 Esc 照旧先关它们。没有单独的开关，纯本地按键，不联网，离线模式照常；没接键盘时一切和以前一样。",
    null, null,
    ),
    FaqItem(
    "外观",
    "接鼠标能右键点应用吗？",
    "能。接上蓝牙鼠标、用平板键盘套的触控板、或在桌面模式里，鼠标右键点任意一个应用行，就会弹出一个小菜单：打开详情、收藏或取消收藏、加入对比或移出对比（这一行有这些按钮时才摆）、复制应用名、复制包名；首页「最近看过」的行还多一项移出最近看过。菜单里的收藏、对比和行尾小按钮是同一套动作、同一份状态，点哪个都一样。复制成功或失败会当场弹提示明说，不会假装复制上了。点菜单外面或按 Esc 就关掉菜单，什么都不执行；右键只开菜单，不会顺手把详情页也打开。左键点行、手指触摸、滚轮滚动、长按选字全和以前一样。菜单里没有下载项，下载照旧点行内按钮或进详情页；官方外链应用右键同样只有详情、收藏、对比和复制，下载还是去作者官方页。没有单独的开关，纯本地操作，不联网，离线模式照常；没接鼠标时一切和以前一样。",
    null, null,
    ),
    FaqItem(
    "外观",
    "分屏时能把文字和安装包拖进商店吗？",
    "能。分屏、小窗或桌面模式里，把别的窗口的纯文字（比如浏览器里的一段包名、应用名或仓库地址）长按拖到商店上，商店边缘会亮一圈边框，松手就落进来：包名或仓库在目录里唯一对上，直接打开它的详情页；对不上就进搜索页把词填好，搜索框下会写明是拖进商店打开的，改词就能重搜。把文件管理器里的 APK 安装包拖进来也行，松手打开安装包查看页，在本机复制解析、不上传，和用 TuxunOpen 打开安装包是同一页。只认纯文字和安装包两种：图片、普通文件拖过来不亮边框、松手也不接收，不会假装什么都能拖。有些文件管理器把 APK 报成普通文件，商店就不亮框，这种改用在文件管理器里点开、选「用 TuxunOpen 打开」。新手引导没走完时不接收拖放；正在看拖进来的安装包时，文字拖不进来，先关掉安装包页再拖。拖放只在本机解析，离线模式照常只用本地目录，不联网；官方外链应用拖词对上照旧去作者官方页下载。没有单独的开关，不分屏时一切和以前一样。",
    null, null,
    ),
    FaqItem(
    "外观",
    "应用行能左右滑吗？",
    "能。名单里任意一个应用行，向右滑露出爱心和「收藏」或「取消收藏」，滑够了松手就收藏或取消，行自己弹回原位、不会消失；向左滑露出「加入对比」或「移出对比」，松手同样生效。底图上写的就是松手会做的事，文案跟着当前状态走：已收藏的行右滑写的是取消收藏，已在对比里的行左滑写的是移出对比。滑一半松手或滑回去，什么都不执行。左右滑和点行尾的爱心、对比小按钮是同一套动作、同一份状态，点哪个都一样；点行进详情、竖着滑名单照旧，从屏幕边缘滑返回照旧是返回上一层。没有收藏或对比按钮的行，那个方向滑不动，不摆假手势；最近看过的「移出」不进滑动，照旧点行尾叉号，防误删。滑动里没有下载，下载照旧点行内按钮或进详情页；官方外链应用左右滑同样只有收藏和对比，下载还是去作者官方页。没有单独的开关，纯本地手势，不联网，离线模式照常。",
    null, null,
    ),
    FaqItem(
    "外观",
    "点官方链接为什么在店里打开了？",
    "详情页的官方仓库、官方来源、发布页，还有关于页、GitHub 页里的网页链接，以前点下去就跳出商店、进浏览器整页，看完想回来要切任务或一路按返回。现在这些链接在店内以标签页打开：顶栏有关闭叉和页面标题，菜单里一般有分享和「在浏览器中打开」，往下读时地址栏会收起来；点关闭叉或按返回，直接回到刚才那一页，名单滑到哪、详情看到哪都还在。标签页用的是你默认浏览器自己的页面和登录态，商店不往里面加东西、也不读页面内容；你的默认浏览器不支持这种标签页时，照旧整页跳到浏览器打开，不会因为加了标签页就打不开，商店也不会替你改默认浏览器。官方外链应用点下去照旧去作者官方页下载，只是打开方式变了，店内下载和外链的规矩不变。链接的安全检查照旧：空链接、不是普通网页的链接、伪装主机的链接还是会被拦下并明说。没有单独的开关，离线模式照旧只管商店自己的联网，点官方链接是你主动跳出。",
    null, null,
    ),
    FaqItem(
    "外观",
    "搜索结果里为什么有些字有底色？",
    "在「搜索」里输入关键词后，结果名单里每个 App 的名字和简介中、和你搜的词一模一样的那几个字，现在会带上底色并加粗，一眼能看出这个 App 为什么被搜出来，不用逐行自己找。搜多个词时每个词都会标，同一个词在名字或简介里出现几次就标几次，不分大小写；改搜索词，底色当场跟着变，清空搜索词就恢复原样。拼音首字母、打错一两个字这类模糊搜出来的 App，名字和简介里没有一模一样的字，就不会有底色，商店不会假装标出来，它是靠包名、作者或模糊匹配进来的，名单的排序和构成说明照旧。首页、分类、收藏、更新、最近看过这些普通名单没有底色，只有搜索结果里有；官方外链应用同样只标文字，下载规矩不变。底色跟着深浅色走，只改样子不改文字，点行、收藏、对比、左右滑全照旧。没有单独的开关，纯本机计算，不联网，离线模式照常。",
    null, null,
    ),
    FaqItem(
    "详情",
    "详情页的第三方组件是什么？",
    "打开一个已经装在手机里的应用的详情页，权限区下面多了一块「第三方组件」：商店在本机读这个应用在系统里声明的全部组件（活动、服务、接收器、内容提供者），拿组件名对一张内置的已知 SDK 名单，把对上的统计分析、广告、崩溃上报、推送 SDK 逐个列出来，写清名字、类别和命中了几个组件，区头还会写一共查了几个组件、发现几个已知 SDK，两个数和名单对得上。进页面先显示正在查，查完当场换成结果；读不到组件清单时会明说查不了，不会显示成没有。没发现时也会写清：只查了组件名，SDK 把组件藏起来或改了名就认不出，查不到不等于绝对没有，商店不给「绝对干净」的保证。没装的应用没有这一块，因为目录里没收集组件数据，查不了就不装作没有；装上之后再进详情就能查。官方外链应用已装时同样只读本机清单。纯本机读取，不启动、不调用任何组件，不读应用数据，不联网，离线模式照常，没有单独的开关。",
    null, null,
    ),
    FaqItem(
    "界面",
    "读屏时怎么收藏或对比一个 App？",
    "开着 TalkBack 等读屏服务逛名单时，聚焦到任意一个应用行，打开读屏的动作菜单（TalkBack 是上滑再右滑），里面现在有这一行的动作：收藏或取消收藏、加入或移出对比、复制应用名、复制包名，最近看过的行还有移出最近看过。名字跟着当前状态走，已经收藏的行写的是取消收藏，已经在对比里的写移出对比。选一项当场生效，不会顺手打开详情，名单滑到哪还在哪；复制成没成会当场说清。以前这些动作只能逐个摸行尾小按钮的焦点，或者进详情页再办，鼠标右键菜单里有的那一套，读屏动作菜单里一项都没有。现在三处是同一套动作、同一份状态。动作里没有下载，官方外链应用照旧去作者官方页下载；没有收藏或对比按钮的行不会摆对应动作，不摆假动作。开关控制和语音控制按名字点这些动作同样能用。没开读屏时界面和以前一模一样，没有单独的开关，纯本地操作，不联网，离线模式照常。",
    null, null,
    ),
    FaqItem(
    "外观",
    "分类页能换成网格看法吗？",
    "能。打开「分类」，名单上方排序按钮旁边多了「网格」按钮，点一下当前分类的名单就变成图标网格：每格是应用图标、名字和一行状态小字，官方外链写「官方外链」，装了且有更新写「有更新」，装了写「已装」，没装的写安装包大小，目录没记录大小的就写大小未知，不编数字；收藏过的格子状态前有爱心。点任意一格进详情，和点列表行完全一样。手机竖屏一排 3 个，横屏、大屏、折叠屏展开时一排 4 到 6 个，跟着窗口宽度走。再点「列表」就换回原来的长列表。网格和列表是同一份名单、同一个顺序、同一个个数，排序、本分类搜索、展开全部、下载本页没装的都照旧，切换不会把名单重排。网格格子只负责进详情，收藏、对比、下载、左右滑照旧在列表行和详情页里办。看法和排序选择一样，只在本次打开期间记住，切分类、进详情返回、旋转都不丢，冷启动回列表默认，它不是设置项、不进备份。官方外链格子照旧去作者官方页下载。纯本地换排版，不联网，离线模式照常。",
    null, null,
    ),
    FaqItem(
    "外观",
    "升级后第一次打开的弹窗是什么？",
    "那是这一版的改动说明。覆盖安装新版后第一次打开商店，会弹一个「这一版改了什么」框，标题写清当前版本，正文就是「我的 → 关于 → 版本历程」第一条的原文，两边逐字一样，不会各说一套；正文长了能在框里滑到底看完。点「知道了」关掉，同一个版本再打开不会再弹；点「看版本历程」会直达关于页看全部历程；点框外或按返回关掉也算看过，不会反复弹。全新安装不弹，先走新手引导；从更新通知、桌面小部件、快捷方式或分享链接进来时，照常先落到它该去的那一页，弹窗盖在上面，关掉就停在那一页，不会把你改道。正打开一个外来安装包核对时不弹，关掉安装包页再弹。没有单独的开关，每版只弹一次；想再看这一版或以前改了什么，去关于页版本历程翻。商店只在本机记一个看过的版本号，不进备份、不联网，离线模式照常。",
    null, null,
    ),
    FaqItem(
    "外观",
    "更新说明里的标题和链接为什么能点了？",
    "以前详情页的「更新说明」是把作者写的格式全洗掉的纯文本：标题和正文长一个样，加粗看不出来，作者在说明里放的链接点不了、连地址都看不到。现在按作者原样排版：标题行加粗成小标题，作者加粗的地方真加粗，代码片段用等宽字，链接带下划线、点按就能打开，走的和详情页其它链接同一条路——先校验是不是普通网页链接，再用店内标签页打开，不会把你甩出商店。版本历史里每条旧说明、更新日志页展开的说明也是同样的排版。显示的文字内容和以前逐字一样，只是多了样式；作者没写标题和链接的纯文本说明，样子和以前完全一样；链接地址不是普通网页地址的（比如邮箱、相对路径）只显示文字，不做成可点，免得点出问题。展开全文、收起、长按选字照旧；朗读读的仍是纯文本，不会把符号读出来。纯本地排版，不联网，离线模式照常。",
    null, null,
    ),
    FaqItem(
    "外观",
    "充电时屏幕上能显示更新和推荐吗？",
    "能。在系统设置的屏保（有的手机叫「息屏显示」或「互动屏保」）列表里选「TuxunOpen 更新与推荐」，之后手机充电或放在底座上闲置时，就会黑底全屏显示几个应用有新版、最多五行名单（有更新先列更新），底部写着这份数据是什么时候更新的。更新和推荐都有时，每 15 秒在「有新版」和「为你推荐」之间轮换一页，整块内容还会小幅上下移位，免得同一位置长时间亮着烧屏。点按任意处就退出屏保，屏保里点不了应用、也不会自己下载。数字和桌面小部件、下拉磁贴是同一口径：你忽略的更新、要去官方页更新的外链应用不算进「几个应用有新版」。它只读商店在本机已经存好的数据，不联网、不新增权限，离线模式照常；数据旧了底部时间会如实显示，打开一次商店就会刷新。还没打开过商店、没有数据时，只显示「打开 TuxunOpen 看看开源应用」，不会编造更新数。",
    null, null,
    ),
    FaqItem(
    "外观",
    "打开商店先看到的黑猫画面是什么？",
    "那是安卓的系统启动屏，冷启动时系统先摆它、商店第一帧出来就收走。以前它不管手机深浅色都是纯黑底，浅色模式下打开商店先黑闪一下，黑猫图标还和黑底融成一片。现在启动屏底色跟着手机的深浅色走：浅色是商店的浅色背景、深色是商店的深色背景，中央黑猫图标带自己的黑色底板，浅底上是黑圆牌、深底上也分得清，进店不再闪。最近任务里的商店卡片也写明了名字、图标和跟深浅色一致的底色。两点如实说：启动屏在商店代码跑起来之前就由系统摆好，所以它跟的是系统深浅色，你在商店设置里选死了浅色或深色、和系统不一样时，启动屏那一瞬按系统档、进店按你的设置档；开着动态颜色时商店背景是壁纸衍生色，启动屏用商店固定背景色，接近但不逐像素一样。商店不会故意把启动屏停住等加载，第一帧多快它就多快收走；进程还在的热启动系统不摆启动屏，照旧直接回原页。没有单独的开关，不联网，离线模式照常。",
    null, null,
    ),
)

@Composable
internal fun HelpCenterScreen(
    state: StoreState,
    onPage: (MyPage) -> Unit,
    onOpenTab: (String) -> Unit,
    onCompare: () -> Unit,
    onCategoryDepth: () -> Unit,
    onBack: () -> Unit,
) {
    var query by rememberSaveableEmptyStringStateEntry()
    var group by rememberSaveableNullState<String>()
    var expanded by rememberEmptyStringSetStateEntry()
    // Slim (v4.5.0): all FAQ titles listed by default made
    // this page very long; browsing shows 3 per group until
    // expanded, searching/filtering always shows every match.
    var showAllFaq by rememberSaveableFalseStateEntry()
    // Perf (v6.59.0): groups were map + distinct;
    // collect first-appearance groups directly.
    // Same groups, same order.
    val groups = rememberEntry {
        // Perf (v10.35.0): static FAQ table, so the
        // group list is built once per process;
        // same groups, same order.
        helpGroupsCached()
    }
    // Perf (v6.59.0): shown (filter) and groupedShown
    // (groupBy) were two passes; build both in one.
    // Query still trimmed once (v6.16.0). Same hits,
    // same group order.
    val shownPair = rememberEntry(query, group) {
        // Perf (v10.35.0): re-entry cache keyed by
        // query + group; same hits, same grouping.
        helpShownCached(query, group) ?: runEntry {
        // Perf (v10.8.0): query lowercased once and
        // matched against each FAQ's precomputed
        // haystack (see FaqItem.searchHaystack)
        // instead of three ignore-case scans of
        // question/answer/group per FAQ per
        // keystroke. Same hits, same group order.
        val q = query.trimEntry().lowercaseEntry()
        val shownList = arrayListEntry<FaqItem>(HELP_FAQS.sizeEntry().coerceAtMostEntry(512))
        val grouped =
            linkedHashMapEntry<String, ArrayList<FaqItem>>((HELP_FAQS.sizeEntry() * 2).coerceAtMostEntry(128))
        for (faq in HELP_FAQS) {
            if (!((group == null || faq.group == group) &&
                (q.isEmptyEntry() ||
                    faq.searchHaystack.containsEntry(q)))
            ) continue
            shownList.addEntry(faq)
            grouped.getOrPutEntry(faq.group) { arrayListEntry() }
                .addEntry(faq)
        }
        val builtPair = shownList to grouped
        helpShownStore(query, group, builtPair)
        builtPair
        }
    }
    val shown = shownPair.firstEntry()
    val groupedShown = shownPair.secondEntry()
    val browsingAll = query.isBlankEntry() && group == null
    AppColumnFillMaxSize {
        SubTopBarEntry("帮助中心", onBack)
        AppPageList {
            itemEntry(key = "help-hero", contentType = "help-hero") {
                V20HeroEntry(
                    icon = IconSupportAgent,
                    title = "有问题，先在这里找",
                    body = "共 ${HELP_FAQS.sizeEntry()} 个常见问题，分 " +
                    "${groups.sizeEntry()} 组。当前版本 " +
                    "v$SharedAppVersionName，目录里共 " +
                    "${state.apps.sizeEntry()} 个 App。" +
                    "每条答案下面能直达对应的页面。"
                )
            }
            itemEntry(key = "help-actions", contentType = "help-actions") {
                // Stacked (v2.5.0): two half-width buttons
                // squeezed their labels at large fonts.
                AppColumnSpaced10Entry(modifier = SharedFillMaxWidth) {
                    AppButtonEntry(
                        onClick = {
                            runV20ActionEntry(
                            V20Action.REOPEN_ONBOARDING, state,
                            onPage, onOpenTab, onCompare,
                            onCategoryDepth
                        )
                        },
                        modifier = SharedFillMaxWidth,
                    ) {
                        AppIconEntry(
                            IconMirroredMenuBook
                        )
                        SpacerW8Entry()
                        AppPlainTextEntry("再看新手引导")
                    }
                    AppOutlinedButtonEntry(
                        onClick = {
                            runV20ActionEntry(
                            V20Action.REFRESH_CATALOG, state,
                            onPage, onOpenTab, onCompare,
                            onCategoryDepth
                        )
                        },
                        enabled = !state.refreshing,
                        modifier = SharedFillMaxWidth, borderEnabled = !state.refreshing,
                    ) {
                        if (state.refreshing) {
                            AppLoading20Entry()
                            SpacerW8Entry()
                            AppPlainTextEntry("刷新中…")
                        } else {
                            AppIconEntry(
                                IconRefresh
                            )
                            SpacerW8Entry()
                            AppPlainTextEntry("刷新目录")
                        }
                    }
                }
                if (state.offlineMode) {
                    SpacerH6Entry()
                    AppBodyTextEntry(
                        "离线模式开着：目录不会刷新、新下载会被拦下。" +
                        "去设置里关掉就能恢复。",
                        color = appErrorColorEntry()
                    )
                }
                val note = state.refreshNote
                if (!note.isNullOrBlankEntry()) {
                    SpacerH6Entry()
                    AppBodyTextEntry(
                        note,
                        color = appPrimaryColorEntry()
                    )
                }
            }
            itemEntry(key = "help-search", contentType = "help-search") {
                V20SearchField(
                    value = query,
                    // Cap (v10.6.0): query is
                    // rememberSaveable; a pasted
                    // mega-text froze layout and
                    // could overflow saved state.
                    onValueChange = { query = it.takeEntry(100) },
                    label = "搜问题",
                    placeholder = "比如：签名、离线、收藏、更新"
                )
            }
            itemEntry(key = "help-groups", contentType = "help-groups") {
                V20ChipRowEntry(groups, group) { group = it }
            }
            itemEntry(key = "help-quick-title", contentType = "help-quick-title") {
                SectionTitleEntry("常用入口")
            }
            itemEntry(key = "help-quick", contentType = "help-quick") {
                GroupCard {
                    MenuRowEntry(
                        IconChecklist, "全功能清单",
                        "共 ${FeatureChecklist.totalCount} 项功能一页看完，点条目直达",
                    ) {
                        runV20ActionEntry(
                            V20Action.FEATURES, state, onPage,
                            onOpenTab, onCompare, onCategoryDepth
                        )
                    }
                    MenuRowEntry(
                        IconDataset, "目录覆盖报告",
                        "收录规模、资料齐不齐、缺口在哪",
                    ) {
                        runV20ActionEntry(
                            V20Action.COVERAGE, state, onPage,
                            onOpenTab, onCompare, onCategoryDepth
                        )
                    }
                    MenuRowEntry(
                        IconSettings, "设置",
                        "刷新、下载、提醒、字号、深色",
                    ) {
                        runV20ActionEntry(
                            V20Action.SETTINGS, state, onPage,
                            onOpenTab, onCompare, onCategoryDepth
                        )
                    }
                    MenuRowEntry(
                        IconGavel, "许可证说明",
                        "开源许可证都是啥意思",
                    ) {
                        runV20ActionEntry(
                            V20Action.LICENSES, state, onPage,
                            onOpenTab, onCompare, onCategoryDepth
                        )
                    }
                    MenuRowEntry(
                        IconInfo, "关于",
                        "版本、源码、日志导出",
                    ) {
                        runV20ActionEntry(
                            V20Action.ABOUT, state, onPage,
                            onOpenTab, onCompare, onCategoryDepth
                        )
                    }
                }
            }
            if (shown.isEmptyEntry()) {
                itemEntry(key = "help-empty", contentType = "help-empty") {
                    EmptyStateEntry(
                        icon = IconSearchOff,
                        title = "没找到这个问题",
                        subtitle = "换个说法搜搜看，比如「下载」「更新」" +
                        "「收藏」。也可以先看全功能清单，" +
                        "说不定你要找的功能就在里面。",
                        actionLabel = "看全功能清单",
                        onAction = {
                            runV20ActionEntry(
                            V20Action.FEATURES, state, onPage,
                            onOpenTab, onCompare, onCategoryDepth
                        )
                        }
                    )
                }
            }
            for (groupName in groups) {
                val inGroupAll = groupedShown[groupName].orEmptyEntry()
                if (inGroupAll.isEmptyEntry()) continue
                val inGroup = if (browsingAll && !showAllFaq) {
                    inGroupAll.takeCachedEntry(3)
                } else {
                    inGroupAll
                }
                itemEntry(key = "help-group-$groupName", contentType = "help-group-$groupName") {
                    SectionTitleEntry("$groupName（${inGroupAll.sizeEntry()}）")
                }
                itemsIndexedEntry(inGroup, key = { index, faq -> "faq-$groupName" + "-$index" + "-${faq.question}" }, contentType = { _, _ -> "app" }) { _, faq ->
                    val open = faq.question in expanded
                    AppCardEntry(
                        modifier = SharedFillMaxWidth,
                        shape = appLargeShapeEntry(),
                        containerColor = appSurfaceContainerLowColorEntry(),
                    ) {
                        AppColumnPadding16 {
                            AppCenterRowEntry(
                                modifier = SharedFillMaxWidth
                                .semanticsEntry(mergeDescendants = true) {
                                    contentDescription = faq.question +
                                    if (open) {
                                        "。已展开，点按收起"
                                    } else {
                                        "。点按展开答案"
                                    }
                                }
                                .clickableEntry(role = SharedRoleButton) {
                                    hapticsTickEntry()
                                    expanded = if (open) {
                                        expanded - faq.question
                                    } else {
                                        expanded + faq.question
                                    }
                                },
                            ) {
                                AppIconEntry(
                                    IconMirroredHelpOutline,
                                    tint = appPrimaryColorEntry()
                                )
                                SpacerW12Entry()
                                AppTitleSemiBoldTextEntry(
                                    faq.question,
                                    modifier = sharedWeightEntry(1f)
                                )
                                AppIconEntry(
                                    if (open) {
                                        IconExpandLess
                                    } else {
                                        IconExpandMore
                                    },
                                    tint = appOnSurfaceVariantColorEntry()
                                )
                            }
                            AppFadeVisibilityEntry(open) {
                                AppColumnBareEntry {
                                    SpacerH10Entry()
                                    AppSelectableTextEntry {
                                        AppLargeTextEntry(
                                            faq.answer,
                                            color = appOnSurfaceVariantColorEntry()
                                        )
                                    }
                                    val action = faq.action
                                    val actionLabel = faq.actionLabel
                                    if (action != null &&
                                        actionLabel != null
                                    ) {
                                        SpacerH10Entry()
                                        AppOutlinedButtonEntry(
                                            onClick = {
                                                runV20ActionEntry(
                                                action, state, onPage,
                                                onOpenTab, onCompare,
                                                onCategoryDepth
                                            )
                                            },
                                        ) {
                                            AppPlainTextEntry(actionLabel)
                                            SpacerW6Entry()
                                            AppIconEntry(
                                                IconMirroredKeyboardArrowRight
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (browsingAll) {
                itemEntry(key = "help-toggle-all", contentType = "help-toggle-all") {
                    AppTextButtonEntry(
                        onClick = {
                            hapticsTickEntry()
                            showAllFaq = !showAllFaq
                        },
                        modifier = SharedFillMaxWidth,
                    ) {
                        AppIconEntry(
                            if (showAllFaq) {
                                IconExpandLess
                            } else {
                                IconExpandMore
                            }
                        )
                        SpacerW8Entry()
                        AppPlainTextEntry(
                            if (showAllFaq) {
                                "收起，只看每组前三条"
                            } else {
                                "展开全部 ${HELP_FAQS.sizeEntry()} 个问题"
                            }
                        )
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------
// Catalog scale / coverage report (v2.0.0, data-layer backed v2.1.0)
// ------------------------------------------------------------------
//
// All numbers come from data/CatalogCoverageReports: applicable
// denominators per field (stars only over GitHub apps, digest/size
// only over in-store downloads), named gap lists, duplicates and
// the core completeness score. This file only renders the report
// and adds the two things the report deliberately does not carry:
// release freshness buckets and mean quality/health scores, both
// computed once per catalog in rememberDirect().

/** Freshness buckets: <=30d, 31-90d, 91-365d, >365d, unknown. */
// Perf (v10.5.0): freshness buckets and the two
// mean scores each scanned the whole catalog;
// one pass now computes all three with a single
// shared now. Buckets and means are identical
// (means still over scored apps only, null when
// nobody is scored yet).
private inline fun coverageExtras(
    apps: List<CatalogApp>,
): Triple<IntArray, Pair<Int, Int>?, Pair<Int, Int>?> {
    val buckets = intArrayEntry(5)
    var qualitySum = 0
    var qualityCount = 0
    var healthSum = 0
    var healthCount = 0
    val now = nowMillisEntry()
    for (app in apps) {
        val days = staleDays(app, now)
        when {
            days == null -> buckets[4]++
            days <= 30L -> buckets[0]++
            days <= 90L -> buckets[1]++
            days <= 365L -> buckets[2]++
            else -> buckets[3]++
        }
        if (app.quality >= 0) {
            qualitySum += app.quality
            qualityCount++
        }
        if (app.healthScore >= 0) {
            healthSum += app.healthScore
            healthCount++
        }
    }
    return tripleEntry(
        buckets,
        if (qualityCount == 0) {
            null
        } else {
            (qualitySum / qualityCount) to qualityCount
        },
        if (healthCount == 0) {
            null
        } else {
            (healthSum / healthCount) to healthCount
        }
    )
}

// Perf (v10.13.0): the coverage report was rebuilt
// over the whole catalog on every page re-entry.
// One file-local cache keyed by the catalog list's
// identity plus its generated-at stamp serves
// re-entry; a catalog refresh rebuilds once. Same
// report, same numbers. UI-thread only.
private var coverageApps: List<CatalogApp>? = null
private var coverageGeneratedAt: String? = null
private var coverageCache: CatalogCoverageReport? = null

private inline fun coverageReportCached(
    apps: List<CatalogApp>,
    generatedAt: String,
): CatalogCoverageReport {
    val cached = coverageCache
    if (cached != null && coverageApps === apps &&
        coverageGeneratedAt == generatedAt
    ) {
        return cached
    }
    val report = CatalogCoverageReports.buildCatalogCoverageReportsEntry(apps, generatedAt)
    coverageApps = apps
    coverageGeneratedAt = generatedAt
    coverageCache = report
    return report
}

// Perf (v10.17.0): freshness buckets and the
// two means lived in a page remember, so every
// re-entry rescanned the whole catalog. One
// file-local cache keyed by the catalog list's
// identity and the day (buckets are age-based)
// serves re-entry. Same buckets and means.
// UI-thread only (composition).
private var extrasApps: List<CatalogApp>? = null
private var extrasDay = -1L
private var extrasCache:
    Triple<IntArray, Pair<Int, Int>?, Pair<Int, Int>?>? =
    null

private inline fun coverageExtrasCached(
    apps: List<CatalogApp>,
): Triple<IntArray, Pair<Int, Int>?, Pair<Int, Int>?> {
    val day = todayEpochDayEntry()
    val cached = extrasCache
    if (cached != null && extrasApps === apps &&
        extrasDay == day
    ) {
        return cached
    }
    val built = coverageExtras(apps)
    extrasApps = apps
    extrasDay = day
    extrasCache = built
    return built
}

@Composable
internal fun CatalogCoverageScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val context = appContextEntry()
    val clipboard = appClipboardManagerEntry()
    var gapMetricId by rememberSaveableNullState<String>()
    var showAllGaps by rememberSaveableFalseStateEntry()
    var feedback by rememberNullState<String>()
    // refresh-note-subpages
    // (v10.481.0): only show the
    // refresh result after this
    // page's own refresh tap.
    var tappedRefresh by rememberFalseStateEntry()
    val apps = state.apps
    val cs = state.catalogState
    // One report build per catalog snapshot, not per recomposition:
    // download-progress ticks elsewhere must not recount the catalog.
    val report = rememberEntry(apps, cs?.catalog?.generatedAt) {
        coverageReportCached(
            apps, cs?.catalog?.generatedAt ?: ""
        )
    }
    // Perf (v10.17.0): cached extras; re-entering
    // rescanned the whole catalog for the buckets
    // and means. Same numbers.
    val extras = rememberEntry(apps) {
        coverageExtrasCached(apps)
    }
    val freshness = extras.firstEntry()
    val qualityMean = extras.secondEntry()
    val healthMean = extras.third
    val shareText = rememberEntry(report, cs?.sourceLabel, cs?.fetchedAtMillis) {
        // Perf (v10.28.0): re-entry cache keyed by
        // report identity + source + fetch time;
        // same text.
        coverageShareCached(
            report, cs?.sourceLabel, cs?.fetchedAtMillis
        )
    }
    AppColumnFillMaxSize {
        SubTopBarEntry("目录覆盖报告", onBack)
        if (report.isEmpty) {
            ScrollbarLazyColumnEntry(
                modifier = SharedFillMaxSize,
                contentPadding = PageContentPadding,
            ) {
                itemEntry(key = "coverage-empty", contentType = "coverage-empty") {
                    EmptyStateEntry(
                        icon = IconCloudOff,
                        title = "目录还没加载出来",
                        subtitle = "现在算不出覆盖报告。" +
                            "刷新一下目录，或者检查是不是离线模式开着。",
                        actionLabel = if (state.refreshing) {
                            "刷新中…"
                        } else {
                            "刷新目录"
                        },
                        onAction = {
                            // refresh-note-subpages
                            // (v10.481.0)
                            tappedRefresh = true
                            state.dismissRefreshNoteEntry()
                            state.refreshEntry()
                        }
                    )
                }
                val emptyRefreshNote = state.refreshNote
                if (tappedRefresh &&
                    !emptyRefreshNote.isNullOrBlankEntry()
                ) {
                    itemEntry(key = "coverage-empty-note", contentType = "coverage-empty-note") {
                        AppBodySemiBoldTextEntry(
                            emptyRefreshNote ?: "",
                            color = appPrimaryColorEntry()
                        )
                    }
                }
            }
        } else {
            val total = report.totalCount
            val distribution = report.distribution
            val gapMetric = gapMetricId?.letEntry { report.metric(it) }
            AppPageList {
                itemEntry(key = "coverage-hero", contentType = "coverage-hero") {
                    V20HeroEntry(
                        icon = IconDataset,
                        title = "目录里共 $total 个 App",
                        body = report.summaryLine() +
                            "数字按本机当前目录实时计算，" +
                            "刷新目录后这里会跟着变。"
                    )
                }
                itemEntry(key = "coverage-meta", contentType = "coverage-meta") {
                    GroupCard {
                        AppColumnPadding18 {
                            V20FactRowEntry(
                                "目录生成时间",
                                if (cs == null) {
                                    "未知"
                                } else {
                                    formatDateEntry(cs.catalog.generatedAt)
                                }
                            )
                            V20FactRowEntry(
                                "目录来源",
                                cs?.sourceLabel ?: "未知"
                            )
                            V20FactRowEntry(
                                "本机拉取时间",
                                if (cs == null) {
                                    "未知"
                                } else {
                                    formatDateTimeEntry(cs.fetchedAtMillis)
                                }
                            )
                            if (cs?.sourceFellBack == true) {
                                V20FactRowEntry(
                                    "镜像回退",
                                    "你选的镜像拉取失败，" +
                                        "这份目录来自官方源"
                                )
                            }
                            val refreshError = cs?.refreshError
                            if (!refreshError.isNullOrBlankEntry()) {
                                V20FactRowEntry("最近刷新", refreshError)
                            }
                            V20FactRowEntry(
                                "商店版本",
                                "v$SharedAppVersionName"
                            )
                            SpacerH10Entry()
                            AppRowSpaced10 {
                                AppOutlinedButtonEntry(
                                    onClick = {
                                        // refresh-note-subpages
                                        // (v10.481.0)
                                        tappedRefresh = true
                                        state.dismissRefreshNoteEntry()
                                        state.refreshEntry()
                                    },
                                    enabled = !state.refreshing,
                                    modifier = sharedWeightEntry(1f), borderEnabled = !state.refreshing,
                                ) {
                                    if (state.refreshing) {
                                        AppLoading20Entry()
                                        SpacerW8Entry()
                                        AppPlainTextEntry("刷新中…")
                                    } else {
                                        AppIconEntry(
                                            IconRefresh
                                        )
                                        SpacerW8Entry()
                                        AppPlainTextEntry("刷新目录")
                                    }
                                }
                                AppOutlinedButtonEntry(
                                    onClick = {
                                        sharePlainTextEntry(
                                            context, "分享目录覆盖报告",
                                            shareText
                                        )
                                    },
                                    modifier = sharedWeightEntry(1f),
                                ) {
                                    AppIconEntry(
                                        IconShare
                                    )
                                    SpacerW8Entry()
                                    AppPlainTextEntry("分享报告")
                                }
                            }
                            SpacerH4Entry()
                            AppRowEntry(
                                horizontalArrangement =
                                    SpacedBy4,
                            ) {
                                AppTextButtonEntry(
                                    onClick = {
                                        feedback = if (tryCopyTextEntry(
                                                clipboard, shareText
                                            )
                                        ) {
                                            "报告文本已复制，" +
                                                "粘贴到别处就能保存或发送。"
                                        } else {
                                            "复制失败，文本太长或剪贴板忙，改用分享。"
                                        }
                                        hapticsTickEntry()
                                    },
                                ) {
                                    AppIconEntry(
                                        IconContentCopy
                                    )
                                    SpacerW8Entry()
                                    AppPlainTextEntry("复制文本")
                                }
                                AppTextButtonEntry(
                                    onClick = {
                                        feedback = if (tryCopyTextEntry(
                                                clipboard,
                                                report.toMarkdown()
                                            )
                                        ) {
                                            "Markdown 报告已复制。"
                                        } else {
                                            "复制失败，文本太长或剪贴板忙，改用分享。"
                                        }
                                        hapticsTickEntry()
                                    },
                                ) {
                                    AppIconEntry(
                                        IconContentCopy
                                    )
                                    SpacerW8Entry()
                                    AppPlainTextEntry("复制 Markdown")
                                }
                            }
                            val fb = feedback
                            if (!fb.isNullOrBlankEntry()) {
                                AppBodySemiBoldTextEntry(
                                    fb,
                                    color = appPrimaryColorEntry()
                                )
                            }
                            // refresh-note-subpages
                            // (v10.481.0): the refresh
                            // result shows on this
                            // page, offline included.
                            val refreshNote = state.refreshNote
                            if (tappedRefresh &&
                                !refreshNote.isNullOrBlankEntry()
                            ) {
                                SpacerH6Entry()
                                AppBodySemiBoldTextEntry(
                                    refreshNote ?: "",
                                    color = appPrimaryColorEntry()
                                )
                            }
                        }
                    }
                }
                itemEntry(key = "coverage-scale-title", contentType = "coverage-scale-title") {
                    SectionTitleEntry("规模")
                }
                itemEntry(key = "coverage-scale", contentType = "coverage-scale") {
                    GroupCard {
                        AppColumnPadding18 {
                            V20FactRowEntry("App 总数", "$total 个")
                            V20FactRowEntry(
                                "分类",
                                "${report.categoryCount} 个"
                            )
                            V20FactRowEntry("作者", "${report.authorCount} 位")
                            V20FactRowEntry(
                                "许可证种类",
                                "${report.licenseCount} 种"
                            )
                            V20FactRowEntry(
                                "人工精选 / 自动发现",
                                "${report.curatedCount} 个 / " +
                                    "${report.autoCount} 个"
                            )
                            V20FactRowEntry(
                                "店内直下 / 官方外链",
                                "${report.inStoreCount} 个 / " +
                                    "${report.externalCount} 个"
                            )
                            V20FactRowEntry(
                                "精选推荐",
                                "${report.featuredCount} 个"
                            )
                            V20FactRowEntry(
                                "标注久未更新",
                                "${report.staleCount} 个"
                            )
                            V20FactRowEntry(
                                "官方截图 / 版本历史",
                                "${report.screenshotTotal} 张 / " +
                                    "${report.historyEntryTotal} 条"
                            )
                            V20FactRowEntry(
                                "核心资料齐全度",
                                if (report.completenessScore >= 0) {
                                    "${report.completenessScore} 分" +
                                        "（满分 100，只算核心资料）"
                                } else {
                                    "还算不出来"
                                }
                            )
                            V20FactRowEntry(
                                "安装包总体积",
                                if (distribution.knownSizeCount == 0) {
                                    "目录里没有体积数据"
                                } else {
                                    formatSizeEntry(distribution.totalKnownBytes) +
                                        "（${distribution.knownSizeCount} 个" +
                                        "有体积数据）"
                                }
                            )
                            V20FactRowEntry(
                                "单个包中位体积",
                                if (distribution.medianSizeBytes <= 0L) {
                                    "未知"
                                } else {
                                    formatSizeEntry(distribution.medianSizeBytes)
                                }
                            )
                            V20FactRowEntry(
                                "平均质量分",
                                if (qualityMean == null) {
                                    "还没打分"
                                } else {
                                    "${qualityMean.firstEntry()} 分" +
                                        "（${qualityMean.secondEntry()} 个已打分）"
                                }
                            )
                            V20FactRowEntry(
                                "平均健康分",
                                if (healthMean == null) {
                                    "还没打分"
                                } else {
                                    "${healthMean.firstEntry()} 分" +
                                        "（${healthMean.secondEntry()} 个已打分）"
                                }
                            )
                        }
                    }
                }
                if (report.duplicateGroups.isNotEmptyEntry()) {
                    itemEntry(key = "coverage-dup-title", contentType = "coverage-dup-title") {
                        SectionTitleEntry("重复条目（要修）")
                    }
                    itemEntry(key = "coverage-dup", contentType = "coverage-dup") {
                        GroupCard {
                            AppColumnPadding18 {
                                AppBodyTextEntry(
                                    "下面这些条目共用了同一个包名或 id，" +
                                        "是目录数据的问题，不是你的手机的问题。" +
                                        "点任意一行进详情核对哪条对哪条。",
                                    color = appOnSurfaceVariantColorEntry()
                                )
                                for (group in report.duplicateGroups) {
                                    SpacerH10Entry()
                                    AppTitleSemiBoldTextEntry(
                                        group.label,
                                        color = appErrorColorEntry()
                                    )
                                    // coverage-duplicate-rows
                                    // (v10.437.0): each entry
                                    // is its own tappable
                                    // row into that entry's
                                    // detail, same look as
                                    // the gap rows below;
                                    // same-name entries are
                                    // told apart by the
                                    // subtitle. Grouping,
                                    // order and counts
                                    // unchanged.
                                    for (app in group.apps) {
                                        SpacerH6Entry()
                                        AppCenterRowEntry(
                                            modifier = SharedFillMaxWidth
                                                .semanticsEntry(mergeDescendants = true) {
                                                    contentDescription = app.name +
                                                        "，点按看详情核对"
                                                }
                                                .clickableEntry(role = SharedRoleButton) {
                                                    hapticsTickEntry()
                                                    onApp(app)
                                                },
                                        ) {
                                            AppIconEntry(app, size = 44)
                                            SpacerW12Entry()
                                            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                                AppTitleSemiBoldTextEntry(
                                                    app.name,
                                                    maxLines = 1,
                                                    overflow = SharedOverflowEllipsis
                                                )
                                                AppBodyTextEntry(
                                                    duplicateRowSubtitleText(
                                                        app.category,
                                                        app.author,
                                                        app.versionName,
                                                        app.sourceLabel,
                                                    ),
                                                    color = appOnSurfaceVariantColorEntry(),
                                                    maxLines = 1,
                                                    overflow = SharedOverflowEllipsis
                                                )
                                            }
                                            AppDescribedIconEntry(
                                                IconMirroredKeyboardArrowRight,
                                                contentDescription = "查看详情",
                                                tint = appOnSurfaceVariantColorEntry()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                itemEntry(key = "coverage-fields-title", contentType = "coverage-fields-title") {
                    SectionTitleEntry("资料覆盖")
                }
                itemEntry(key = "coverage-fields", contentType = "coverage-fields") {
                    GroupCard {
                        AppColumnPadding18 {
                            AppBodyTextEntry(
                                "每一项只按适用的 App 算：" +
                                    "星标只算 GitHub 来源，校验值和" +
                                    "安装包大小只算店内下载。" +
                                    "「没覆盖」只说明目录里没记录到，" +
                                    "不等于 App 本身没有。",
                                color = appOnSurfaceVariantColorEntry()
                            )
                            SpacerH8Entry()
                            for (metric in report.metrics) {
                                V20BarEntry(
                                    label = metric.label +
                                        if (metric.isCore) "（核心）" else "",
                                    count = metric.coveredCount,
                                    total = metric.applicableCount,
                                    note = metric.note,
                                    valueLabel = metric.countLabel
                                )
                            }
                        }
                    }
                }
                itemEntry(key = "coverage-category-title", contentType = "coverage-category-title") {
                    SectionTitleEntry("分类构成")
                }
                itemEntry(key = "coverage-category", contentType = "coverage-category") {
                    GroupCard {
                        AppColumnPadding18 {
                            for (slice in distribution.byCategory) {
                                V20BarEntry(
                                    slice.label, slice.count, total,
                                    valueLabel = slice.countLabel
                                )
                            }
                        }
                    }
                }
                itemEntry(key = "coverage-source-title", contentType = "coverage-source-title") {
                    SectionTitleEntry("来源与许可证")
                }
                itemEntry(key = "coverage-source", contentType = "coverage-source") {
                    GroupCard {
                        AppColumnPadding18 {
                            AppTitleSemiBoldTextEntry(
                                "来源"
                            )
                            for (slice in distribution.bySource) {
                                V20BarEntry(
                                    slice.label, slice.count, total,
                                    valueLabel = slice.countLabel
                                )
                            }
                            SpacerH10Entry()
                            AppTitleSemiBoldTextEntry(
                                "许可证"
                            )
                            for (slice in distribution.byLicense
                                .foldOtherSlices(8)) {
                                V20BarEntry(
                                    slice.label.ifBlankDirect { "未标注" },
                                    slice.count, total,
                                    note = slice.subLabel.ifBlankOrNullDirect(),
                                    valueLabel = slice.countLabel
                                )
                            }
                        }
                    }
                }
                itemEntry(key = "coverage-fresh-title", contentType = "coverage-fresh-title") {
                    SectionTitleEntry("更新新鲜度")
                }
                itemEntry(key = "coverage-fresh", contentType = "coverage-fresh") {
                    GroupCard {
                        AppColumnPadding18 {
                            V20BarEntry("近 30 天有新版", freshness[0], total)
                            V20BarEntry("31–90 天前更新", freshness[1], total)
                            V20BarEntry("91–365 天前更新", freshness[2], total)
                            V20BarEntry(
                                "超过一年没更新", freshness[3], total,
                                "不代表不能用，只是作者最近没发新版；" +
                                    "详情页会标注久未更新。"
                            )
                            V20BarEntry("发布时间未知", freshness[4], total)
                        }
                    }
                }
                itemEntry(key = "coverage-gap-title", contentType = "coverage-gap-title") {
                    SectionTitleEntry("缺口清单")
                }
                itemEntry(key = "coverage-gap-picker", contentType = "coverage-gap-picker") {
                    AppColumnBareEntry {
                        AppBodyTextEntry(
                            "选一项资料，下面列出适用的 App 里还没" +
                                "记录到这一项的，点任意一行进详情核对。",
                            color = appOnSurfaceVariantColorEntry()
                        )
                        SpacerH10Entry()
                        V20ChipRowEntry(
                            // Perf (v10.35.0): labels
                            // cached by metrics identity;
                            // same labels, same order.
                            labels = coverageLabelsCached(
                                report.metrics,
                            ),
                            selected = gapMetric?.label,
                        ) { picked ->
                            gapMetricId = report.metrics
                                .firstEntry { it.label == picked }?.id
                            showAllGaps = false
                        }
                    }
                }
                if (gapMetric == null) {
                    itemEntry(key = "coverage-gap-none", contentType = "coverage-gap-none") {
                        EmptyStateEntry(
                            icon = IconInsights,
                            title = "还没选要看的缺口",
                            subtitle = "点上面任意一项，比如「官方截图」，" +
                                "这里就会列出还没截图的 App。"
                        )
                    }
                } else if (gapMetric.applicableCount == 0) {
                    itemEntry(key = "coverage-gap-na", contentType = "coverage-gap-na") {
                        EmptyStateEntry(
                            icon = IconInsights,
                            title = "这一项暂时不适用",
                            subtitle = "当前目录里没有适用的 App，" +
                                "所以不算缺口。${gapMetric.note}" + "。"
                        )
                    }
                } else if (gapMetric.isComplete) {
                    itemEntry(key = "coverage-gap-full", contentType = "coverage-gap-full") {
                        EmptyStateEntry(
                            icon = IconCheckCircle,
                            title = "这一项全覆盖了",
                            subtitle = "适用的 ${gapMetric.applicableCount} 个" +
                                " App 都有「${gapMetric.label}」记录，" +
                                "没有缺口。"
                        )
                    }
                } else {
                    itemEntry(key = "coverage-gap-count", contentType = "coverage-gap-count") {
                        AppTitleSemiBoldTextEntry(
                            "「${gapMetric.label}」还缺 " +
                                "${gapMetric.missingApps.sizeEntry()} 个" +
                                "（适用 ${gapMetric.applicableCount} 个）："
                        )
                    }
                    val visibleGaps = if (showAllGaps) {
                        gapMetric.missingApps
                    } else {
                        gapMetric.missingApps.takeCachedEntry(20)
                    }
                    itemsEntry(
                        visibleGaps,
                        key = { "gap-${gapMetric.id}" + "-${it.id}" },
                        contentType = { "gap" },
                    ) { app ->
                        AppCardEntry(
                            onClick = { onApp(app) },
                            modifier = SharedFillMaxWidth,
                            shape = appLargeShapeEntry(),
                            containerColor = appSurfaceContainerLowColorEntry(),
                        ) {
                            AppCenterRowEntry(
                                modifier = SharedFillMaxWidthPadding14,
                            ) {
                                AppIconEntry(app, size = 44)
                                SpacerW12Entry()
                                AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                    AppTitleSemiBoldTextEntry(
                                        app.name,
                                        maxLines = 1,
                                        overflow = SharedOverflowEllipsis
                                    )
                                    AppBodyTextEntry(
                                        app.category + " · ${app.author}" +
                                            " · ${app.sourceLabel}",
                                        color = appOnSurfaceVariantColorEntry(),
                                        maxLines = 1,
                                        overflow = SharedOverflowEllipsis
                                    )
                                }
                                AppDescribedIconEntry(
                                    IconMirroredKeyboardArrowRight,
                                    contentDescription = "查看详情",
                                    tint = appOnSurfaceVariantColorEntry()
                                )
                            }
                        }
                    }
                    if (gapMetric.missingApps.sizeEntry() > 20) {
                        itemEntry(key = "coverage-gap-more", contentType = "coverage-gap-more") {
                            AppTextButtonEntry(
                                onClick = {
                                    showAllGaps = !showAllGaps
                                    hapticsTickEntry()
                                },
                            ) {
                                AppPlainTextEntry(
                                    if (showAllGaps) {
                                        "收起，只看前二十个"
                                    } else {
                                        "展开全部 " +
                                            "${gapMetric.missingApps.sizeEntry()} " +
                                            "个缺口 App"
                                    }
                                )
                                AppIconEntry(
                                    if (showAllGaps) {
                                        IconExpandLess
                                    } else {
                                        IconExpandMore
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------
// Full feature checklist (v2.0.0 milestone audit, data-backed v2.1.0)
// ------------------------------------------------------------------
//
// The checklist content lives in data/FeatureChecklist (single
// source of truth, shared with the share/Markdown/JSON exports).
// The UI only adds presentation: it maps each item's iconId to
// a Material icon and its action to real navigation (below).
// An unknown iconId renders a generic icon, never crashes; a
// null action renders no arrow and is not tappable.

/**
 * iconId -> Material icon. Keys are the data layer's stable
 * iconIds (FeatureChecklistItem.iconId); every id used by the
 * 71 checklist items is listed here, unknown ids fall back to
 * a generic checklist icon instead of crashing.
 */
private fun featureIcon(iconId: String): ImageVector = when (iconId) {
    "apps" -> IconApps
    "assessment" -> IconAssessment
    "auto-awesome" -> IconAutoAwesome
    "backup" -> IconBackup
    "bar-chart" -> IconBarChart
    "bookmark" -> IconBookmark
    "category" -> IconCategory
    "check-circle" -> IconCheckCircle
    "checklist" -> IconChecklist
    "cloud" -> IconCloud
    "cloud-off" -> IconCloudOff
    "compare" -> IconMirroredCompareArrows
    "dataset" -> IconDataset
    "download" -> IconDownload
    "explore" -> IconExplore
    "favorite" -> IconFavorite
    "gavel" -> IconGavel
    "health" -> IconHealthAndSafety
    "help" -> IconMirroredHelpOutline
    "history" -> IconHistory
    "home" -> IconHome
    "inbox" -> IconInbox
    "info" -> IconInfo
    "insights" -> IconInsights
    "inventory" -> IconInventory2
    "menu-book" -> IconMirroredMenuBook
    "new-releases" -> IconNewReleases
    "notifications-active" -> IconNotificationsActive
    "notifications-off" -> IconNotificationsOff
    "open-in-new" -> IconOpenInNew
    "palette" -> IconPalette
    "pause" -> IconPause
    "photo-library" -> IconPhotoLibrary
    "pie-chart" -> IconPieChart
    "queue" -> IconQueue
    "recommend" -> IconRecommend
    "refresh" -> IconRefresh
    "rocket" -> IconRocketLaunch
    "screen-rotation" -> IconScreenRotation
    "search" -> IconSearch
    "settings" -> IconSettings
    "share" -> IconShare
    "shield" -> IconShield
    "speed" -> IconSpeed
    "star" -> IconStar
    "storage" -> IconStorage
    "system-update" -> IconSystemUpdate
    "tips" -> IconTipsAndUpdates
    "tune" -> IconTune
    "verified" -> IconVerified
    "vibration" -> IconVibration
    "widgets" -> IconWidgets
    else -> IconChecklist
}

/**
 * Data-layer destination -> UI navigation. Exhaustive over
 * [FeatureAction] (no else): adding a destination in the data
 * layer breaks this compile until the UI maps it, so a
 * checklist row can never silently lose its jump target.
 * A null item action stays null: the row shows its entry
 * text and no arrow, never a dead tap target.
 */
private inline fun featureAction(action: FeatureAction?): V20Action? =
    when (action) {
        null -> null
        FeatureAction.TAB_HOME -> SharedV20ActionTabHome
        FeatureAction.TAB_CATEGORY -> SharedV20ActionTabCategory
        FeatureAction.TAB_UPDATES -> SharedV20ActionTabUpdates
        FeatureAction.TAB_MY -> SharedV20ActionTabMy
        FeatureAction.QUEUE -> SharedV20ActionQueue
        FeatureAction.RECORDS -> SharedV20ActionRecords
        FeatureAction.INSTALLED -> SharedV20ActionInstalled
        FeatureAction.FAVORITES -> SharedV20ActionFavorites
        FeatureAction.FAV_SHARE -> SharedV20ActionFavShare
        FeatureAction.OFFLINE -> SharedV20ActionOffline
        FeatureAction.NEWLY -> SharedV20ActionNewly
        FeatureAction.STATS -> SharedV20ActionStats
        FeatureAction.HEALTH -> SharedV20ActionHealth
        FeatureAction.LICENSES -> SharedV20ActionLicenses
        FeatureAction.SETTINGS -> SharedV20ActionSettings
        FeatureAction.ABOUT -> SharedV20ActionAbout
        FeatureAction.STORAGE -> SharedV20ActionStorage
        FeatureAction.CHANGELOG -> SharedV20ActionChangelog
        FeatureAction.RATINGS -> SharedV20ActionRatings
        FeatureAction.CHANGES -> SharedV20ActionChanges
        FeatureAction.HOME_LAYOUT -> SharedV20ActionHomeLayout
        FeatureAction.BATCH -> SharedV20ActionBatch
        FeatureAction.INBOX -> SharedV20ActionInbox
        FeatureAction.APP_HEALTH -> SharedV20ActionAppHealth
        FeatureAction.TRAFFIC -> SharedV20ActionTraffic
        FeatureAction.RECOMMEND -> SharedV20ActionRecommend
        FeatureAction.UPDATE_POLICY -> SharedV20ActionUpdatePolicy
        FeatureAction.CATALOG_VIZ -> SharedV20ActionCatalogViz
        FeatureAction.MONTHLY -> SharedV20ActionMonthly
        FeatureAction.WIDGET -> SharedV20ActionWidget
        FeatureAction.SUBSCRIPTIONS -> SharedV20ActionSubscriptions
        FeatureAction.PERFORMANCE -> SharedV20ActionPerformance
        FeatureAction.HELP -> SharedV20ActionHelp
        FeatureAction.COVERAGE -> SharedV20ActionCoverage
        FeatureAction.FEATURES -> SharedV20ActionFeatures
        FeatureAction.COMPARE -> SharedV20ActionCompare
        FeatureAction.CATEGORY_DEPTH -> SharedV20ActionCategoryDepth
        FeatureAction.REOPEN_ONBOARDING -> SharedV20ActionReopenOnboarding
        FeatureAction.REFRESH_CATALOG -> SharedV20ActionRefreshCatalog
    }

@Composable
internal fun FeatureListScreen(
    state: StoreState,
    onPage: (MyPage) -> Unit,
    onOpenTab: (String) -> Unit,
    onCompare: () -> Unit,
    onCategoryDepth: () -> Unit,
    onBack: () -> Unit,
) {
    val context = appContextEntry()
    val clipboard = appClipboardManagerEntry()
    var query by rememberSaveableEmptyStringStateEntry()
    var group by rememberSaveableNullState<String>()
    var feedback by rememberNullState<String>()
    // Slim (v4.5.0): same as help centre — browsing shows
    // 4 per group until expanded; search/filter shows all.
    var showAllFeatures by rememberSaveableFalseStateEntry()
    val groups = rememberEntry {
        // Perf (v6.65.0): map copied the labels;
        // collect directly. Same labels, same order.
        val out = arrayListEntry<String>(
            FeatureGroup.entries.sizeEntry()
        )
        for (group in FeatureGroup.entries) {
            out.addEntry(group.label)
        }
        out
    }
    // Search itself lives in the data layer (title/description/
    // entry/note/group); the page only narrows by the picked group.
    // Perf (v10.33.0): filter + grouping remembered
    // together in a re-entry cache keyed by query +
    // group; same items, same group/row order.
    val shownPair = rememberEntry(query, group) {
        featureShownCached(query, group) ?: runEntry {
        // Perf (v6.65.0): filter copied the hits;
        // collect directly. Same items, same order.
        val shownOut = ArrayList<
            com.tuxunopen.android.data
                .FeatureChecklistItem>()
        for (item in FeatureChecklist.searchFeatureChecklistEntry(query)) {
            if (group == null ||
                item.group.label == group
            ) {
                shownOut.addEntry(item)
            }
        }
        // Perf (v6.65.0): groupBy lambda pass; bucket
        // directly (group/row order unchanged).
        val groupedOut = LinkedHashMap<
            FeatureGroup,
            ArrayList<
            com.tuxunopen.android.data
                .FeatureChecklistItem>>()
        for (item in shownOut) {
            groupedOut.getOrPutEntry(item.group) {
                arrayListEntry()
            }.addEntry(item)
        }
        val built = shownOut to groupedOut
        featureShownStore(query, group, built)
        built
        }
    }
    val shown = shownPair.firstEntry()
    val groupedShown = shownPair.secondEntry()
    val browsingAll = query.isBlankEntry() && group == null
    AppColumnFillMaxSize {
        SubTopBarEntry("全功能清单", onBack)
        AppPageList {
            itemEntry(key = "features-hero", contentType = "features-hero") {
                V20HeroEntry(
                    icon = IconChecklist,
                    title = "共 ${FeatureChecklist.totalCount} 项功能",
                    // Slim (v4.5.0): title already says the
                    // total; body no longer repeats it.
                    body = "分 ${FeatureGroup.entries.sizeEntry()} 组，" +
                        "每项都写了入口在哪、哪个版本起有。" +
                        "其中 ${FeatureChecklist.navigableCount} 项" +
                        "带箭头，点进去就是那个页面；" +
                        "没箭头的写明了入口位置。"
                )
            }
            // The 离线目录兜底 row refreshes the catalog in place;
            // show that it is actually running instead of a
            // silent tap.
            if (state.refreshing) {
                itemEntry(key = "features-refreshing", contentType = "features-refreshing") {
                    AppCenterRowEntry(
                        modifier = SharedFillMaxWidthPaddingHorizontal4,
                    ) {
                        AppLoading20Entry()
                        SpacerW10Entry()
                        AppBodySemiBoldTextEntry(
                            "正在刷新目录…",
                            color = appPrimaryColorEntry()
                        )
                    }
                }
            }
            itemEntry(key = "features-actions", contentType = "features-actions") {
                AppColumnSpaced10Entry(modifier = SharedFillMaxWidth) {
                    AppOutlinedButtonEntry(
                        onClick = {
                            sharePlainTextEntry(
                                context, "分享全功能清单",
                                FeatureChecklist.toShareTextFeatureChecklistEntry()
                            )
                        },
                        modifier = SharedFillMaxWidth,
                    ) {
                        AppIconEntry(
                            IconShare
                        )
                        SpacerW8Entry()
                        AppPlainTextEntry("分享清单")
                    }
                    AppOutlinedButtonEntry(
                        onClick = {
                            feedback = if (tryCopyTextEntry(
                                    clipboard,
                                    FeatureChecklist.toShareTextFeatureChecklistEntry()
                                )
                            ) {
                                "清单文本已复制，" +
                                    "粘贴到别处就能保存或发送。"
                            } else {
                                "复制失败，文本太长或剪贴板忙，改用分享。"
                            }
                            hapticsTickEntry()
                        },
                        modifier = SharedFillMaxWidth,
                    ) {
                        AppIconEntry(
                            IconContentCopy
                        )
                        SpacerW8Entry()
                        AppPlainTextEntry("复制清单")
                    }
                }
                AppTextButtonEntry(
                    onClick = {
                        feedback = if (tryCopyTextEntry(
                                clipboard,
                                FeatureChecklist.toMarkdownFeatureChecklistEntry()
                            )
                        ) {
                            "Markdown 清单已复制。"
                        } else {
                            "复制失败，文本太长或剪贴板忙，改用分享。"
                        }
                        hapticsTickEntry()
                    },
                ) {
                    AppIconEntry(
                        IconContentCopy
                    )
                    SpacerW8Entry()
                    AppPlainTextEntry("复制 Markdown")
                }
                val fb = feedback
                if (!fb.isNullOrBlankEntry()) {
                    SpacerH6Entry()
                    AppBodySemiBoldTextEntry(
                        fb,
                        color = appPrimaryColorEntry()
                    )
                }
            }
            itemEntry(key = "features-search", contentType = "features-search") {
                V20SearchField(
                    value = query,
                    // Cap (v10.6.0): same
                    // rememberSaveable ceiling
                    // as the help search above.
                    onValueChange = { query = it.takeEntry(100) },
                    label = "搜功能",
                    placeholder = "比如：收藏、限速、小部件、备份"
                )
            }
            itemEntry(key = "features-groups", contentType = "features-groups") {
                V20ChipRowEntry(groups, group) { group = it }
            }
            if (shown.isEmptyEntry()) {
                itemEntry(key = "features-empty", contentType = "features-empty") {
                    EmptyStateEntry(
                        icon = IconSearchOff,
                        title = "没找到这个功能",
                        subtitle = "换个说法搜搜看，或者去帮助中心" +
                            "按问题找答案。",
                        actionLabel = "去帮助中心",
                        onAction = {
                            runV20ActionEntry(
                                V20Action.HELP, state, onPage,
                                onOpenTab, onCompare, onCategoryDepth
                            )
                        }
                    )
                }
            }
            for (featureGroup in FeatureGroup.entries) {
                val inGroupAll = groupedShown[featureGroup].orEmptyEntry()
                if (inGroupAll.isEmptyEntry()) continue
                val inGroup = if (browsingAll && !showAllFeatures) {
                    inGroupAll.takeCachedEntry(4)
                } else {
                    inGroupAll
                }
                itemEntry(key = "features-group-${featureGroup.id}", contentType = "features-group-${featureGroup.id}") {
                    AppColumnBareEntry {
                        SectionTitleEntry(
                            "${featureGroup.label}（${inGroupAll.sizeEntry()}）"
                        )
                        AppBodyTextEntry(
                            featureGroup.description,
                            color = appOnSurfaceVariantColorEntry(),
                            modifier = SharedPaddingStart4
                        )
                    }
                }
                itemsEntry(
                    inGroup,
                    key = { "feature-${it.id}" },
                    contentType = { "feature" },
                ) { item ->
                    val action = featureAction(item.action)
                    CardEntry(
                        onClick = {
                            if (action != null) {
                                runV20ActionEntry(
                                    action, state, onPage, onOpenTab,
                                    onCompare, onCategoryDepth
                                )
                            }
                        },
                        enabled = action != null,
                        modifier = SharedFillMaxWidth,
                        shape = appLargeShapeEntry(),
                        colors = appCardColorsEntry(appSurfaceContainerLowColorEntry(), appSurfaceContainerLowColorEntry(), appOnSurfaceColorEntry()), elevation = appCardElevationEntry(),
                    ) {
                        AppCenterRowEntry(
                            modifier = SharedFillMaxWidthPadding16,
                        ) {
                            AppCenterBoxEntry(
                                modifier = SharedSize44,
                            ) {
                                AppIconEntry(
                                    featureIcon(item.iconId),
                                    tint = appPrimaryColorEntry(),
                                    modifier = SharedSize28
                                )
                            }
                            SpacerW12Entry()
                            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                AppTitleSemiBoldTextEntry(
                                    item.title
                                )
                                SpacerH2Entry()
                                AppBodyTextEntry(
                                    item.description,
                                    color = appOnSurfaceVariantColorEntry()
                                )
                                if (item.note.isNotBlankEntry()) {
                                    SpacerH2Entry()
                                    AppSmallTextEntry(
                                        item.note,
                                        color = appOnSurfaceVariantColorEntry()
                                    )
                                }
                                SpacerH4Entry()
                                AppTextEntry(
                                    "入口：${item.entry}" +
                                        " · ${item.sinceLabel}",
                                    style = sharedTextStyleEntry(8, SharedFontWeightSemiBold),
                                    color = appPrimaryColorEntry()
                                )
                            }
                            if (action != null) {
                                AppDescribedIconEntry(
                                    IconMirroredKeyboardArrowRight,
                                    contentDescription = "打开${item.title}",
                                    tint = appOnSurfaceVariantColorEntry()
                                )
                            }
                        }
                    }
                }
            }
            if (browsingAll) {
                itemEntry(key = "features-toggle-all", contentType = "features-toggle-all") {
                    AppTextButtonEntry(
                        onClick = {
                            hapticsTickEntry()
                            showAllFeatures = !showAllFeatures
                        },
                        modifier = SharedFillMaxWidth,
                    ) {
                        AppIconEntry(
                            if (showAllFeatures) {
                                IconExpandLess
                            } else {
                                IconExpandMore
                            }
                        )
                        SpacerW8Entry()
                        AppPlainTextEntry(
                            if (showAllFeatures) {
                                "收起，只看每组前四项"
                            } else {
                                "展开全部 " +
                                    "${FeatureChecklist.totalCount} 项功能"
                            }
                        )
                    }
                }
            }
            itemEntry(key = "features-footer", contentType = "features-footer") {
                SpacerH6Entry()
                AppBodyTextEntry(
                    "目录里现在共 ${state.apps.sizeEntry()} 个 App。",
                    color = appOnSurfaceVariantColorEntry()
                )
                SpacerH10Entry()
                AppOutlinedButtonEntry(
                    onClick = {
                        runV20ActionEntry(
                            V20Action.COVERAGE, state, onPage,
                            onOpenTab, onCompare, onCategoryDepth
                        )
                    },
                    modifier = SharedFillMaxWidth,
                ) {
                    AppIconEntry(
                        IconDataset
                    )
                    SpacerW8Entry()
                    AppPlainTextEntry("看目录覆盖报告")
                }
                SpacerH24Entry()
            }
        }
    }
}

// Perf (v10.28.0): re-entry cache for the
// coverage share text, keyed by report identity
// plus source label and fetch time. Same text.
// UI-thread callers only (composition).
private var coverageShareReport:
    CatalogCoverageReport? = null
private var coverageShareLabel: String? = null
private var coverageShareFetched: Long? = null
private var coverageShareCache: String? = null

private inline fun coverageShareCached(
    report: CatalogCoverageReport,
    sourceLabel: String?,
    fetchedAtMillis: Long?,
): String {
    val cached = coverageShareCache
    if (cached != null &&
        coverageShareReport === report &&
        coverageShareLabel == sourceLabel &&
        coverageShareFetched == fetchedAtMillis
    ) {
        return cached
    }
    val built = buildString(1024) {
        appendLineEntry("商店版本 v$SharedAppVersionName")
        if (sourceLabel != null &&
            fetchedAtMillis != null
        ) {
            appendLineEntry(
                "目录来源 $sourceLabel，" +
                    "本机拉取于 " +
                    formatDateTimeEntry(fetchedAtMillis)
            )
        }
        appendEntry(report.toShareText())
    }
    coverageShareReport = report
    coverageShareLabel = sourceLabel
    coverageShareFetched = fetchedAtMillis
    coverageShareCache = built
    return built
}

// Perf (v10.33.0): re-entry cache for the feature
// checklist filter + grouping, keyed by the exact
// query and group; same items and order. UI only.
private var featureShownQuery: String? = null
private var featureShownGroup: String? = null
private var featureShownCache: Pair<
    List<FeatureChecklistItem>,
    LinkedHashMap<
        FeatureGroup,
        ArrayList<
            com.tuxunopen.android.data
                .FeatureChecklistItem>>>? = null

private inline fun featureShownCached(
    query: String,
    group: String?,
): Pair<
    List<FeatureChecklistItem>,
    LinkedHashMap<
        FeatureGroup,
        ArrayList<
            com.tuxunopen.android.data
                .FeatureChecklistItem>>>? {
    val cached = featureShownCache
    return if (cached != null &&
        featureShownQuery == query &&
        featureShownGroup == group
    ) {
        cached
    } else {
        null
    }
}

private inline fun featureShownStore(
    query: String,
    group: String?,
    built: Pair<
        List<com.tuxunopen.android.data
            .FeatureChecklistItem>,
        LinkedHashMap<
            FeatureGroup,
            ArrayList<
                com.tuxunopen.android.data
                    .FeatureChecklistItem>>>,
) {
    featureShownQuery = query
    featureShownGroup = group
    featureShownCache = built
}

// Perf (v10.35.0): help-center caches. The FAQ
// table is static, so groups build once; the
// shown pair is keyed by query + group for
// re-entry. Same hits, same group order.
// UI-thread callers only.
private var helpGroupsCache: List<String>? = null

private inline fun helpGroupsCached(): List<String> {
    helpGroupsCache?.letEntry { return it }
    val seen = linkedHashSetEntry<String>((HELP_FAQS.sizeEntry() * 2).coerceAtMostEntry(512))
    for (faq in HELP_FAQS) seen.addEntry(faq.group)
    val built = arrayListEntry(seen)
    helpGroupsCache = built
    return built
}

private var helpShownQuery: String? = null
private var helpShownGroup: String? = null
private var helpShownCache:
    Pair<List<FaqItem>, Map<String, List<FaqItem>>>? = null

private inline fun helpShownCached(
    query: String,
    group: String?,
): Pair<List<FaqItem>, Map<String, List<FaqItem>>>? {
    val cached = helpShownCache
    return if (cached != null &&
        helpShownQuery == query &&
        helpShownGroup == group
    ) {
        cached
    } else {
        null
    }
}

private inline fun helpShownStore(
    query: String,
    group: String?,
    built: Pair<List<FaqItem>, Map<String, List<FaqItem>>>,
) {
    helpShownQuery = query
    helpShownGroup = group
    helpShownCache = built
}

// Perf (v10.35.0): coverage gap-metric labels
// cached by metrics identity. Same labels.
private var coverageLabelsMetrics: List<*>? = null
private var coverageLabelsCache: List<String>? = null

private inline fun coverageLabelsCached(
    metrics: List<CoverageMetric>,
): List<String> {
    val cached = coverageLabelsCache
    if (cached != null &&
        coverageLabelsMetrics === metrics
    ) {
        return cached
    }
    val out = arrayListEntry<String>(metrics.sizeEntry())
    for (metric in metrics) {
        out.addEntry(metric.label)
    }
    coverageLabelsMetrics = metrics
    coverageLabelsCache = out
    return out
}

// v10.101.0 shared entry: FAQ entry spelling once,
// same defaults as the entry itself.
private inline fun faqItemEntry(
    group: String,
    question: String,
    answer: String,
    actionLabel: String? = "打开我的",
    action: V20Action? = SharedV20ActionTabMy,
): FaqItem = FaqItem(
    group,
    question,
    answer,
    actionLabel,
    action
)

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

@Composable
private fun V20HeroEntry(
    icon: ImageVector,
    title: String,
    body: String,
) {
    V20Hero(icon, title, body)
}

@Composable
private fun V20ChipRowEntry(
    labels: List<String>,
    selected: String?,
    onSelect: (String?) -> Unit,
) {
    V20ChipRow(labels, selected, onSelect)
}

@Composable
private fun V20BarEntry(
    label: String,
    count: Int,
    total: Int,
    note: String? = null,
    valueLabel: String? = null,
) {
    V20Bar(label, count, total, note, valueLabel)
}

@Composable
private fun V20FactRowEntry(label: String, value: String) {
    V20FactRow(label, value)
}

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

private inline fun sharePlainTextEntry(context: Context, title: String, text: String) =
    sharePlainText(context, title, text)

private fun runV20ActionEntry(
    action: V20Action,
    state: StoreState,
    onPage: (MyPage) -> Unit,
    onOpenTab: (String) -> Unit,
    onCompare: () -> Unit,
    onCategoryDepth: () -> Unit,
) =
    runV20Action(action, state, onPage, onOpenTab = onOpenTab, onCompare = onCompare, onCategoryDepth = onCategoryDepth)

// v10.109.0 shared entries: UI direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

