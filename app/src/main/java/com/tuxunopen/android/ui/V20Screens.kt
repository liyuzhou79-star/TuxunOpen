@file:OptIn(
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tuxunopen.android.BuildConfig
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.formatDate
import com.tuxunopen.android.data.formatDateTime
import com.tuxunopen.android.data.formatSize
import java.text.SimpleDateFormat
import java.util.Locale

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
enum class V20Action {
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
    Haptics.tick()
    when (action) {
        V20Action.TAB_HOME -> onOpenTab("home")
        V20Action.TAB_CATEGORY -> onOpenTab("category")
        V20Action.TAB_UPDATES -> onOpenTab("updates")
        V20Action.TAB_MY -> onOpenTab("my")
        V20Action.QUEUE -> onPage(MyPage.QUEUE)
        V20Action.RECORDS -> onPage(MyPage.RECORDS)
        V20Action.INSTALLED -> onPage(MyPage.INSTALLED)
        V20Action.FAVORITES -> onPage(MyPage.FAVORITES)
        V20Action.FAV_SHARE -> onPage(MyPage.FAV_SHARE)
        V20Action.OFFLINE -> onPage(MyPage.OFFLINE)
        V20Action.NEWLY -> onPage(MyPage.NEWLY)
        V20Action.STATS -> onPage(MyPage.STATS)
        V20Action.HEALTH -> onPage(MyPage.HEALTH)
        V20Action.LICENSES -> onPage(MyPage.LICENSES)
        V20Action.SETTINGS -> onPage(MyPage.SETTINGS)
        V20Action.ABOUT -> onPage(MyPage.ABOUT)
        V20Action.STORAGE -> onPage(MyPage.STORAGE)
        V20Action.CHANGELOG -> onPage(MyPage.CHANGELOG)
        V20Action.RATINGS -> onPage(MyPage.RATINGS)
        V20Action.CHANGES -> onPage(MyPage.CHANGES)
        V20Action.HOME_LAYOUT -> onPage(MyPage.HOME_LAYOUT)
        V20Action.BATCH -> onPage(MyPage.BATCH)
        V20Action.INBOX -> onPage(MyPage.INBOX)
        V20Action.APP_HEALTH -> onPage(MyPage.APP_HEALTH)
        V20Action.TRAFFIC -> onPage(MyPage.TRAFFIC)
        V20Action.RECOMMEND -> onPage(MyPage.RECOMMEND)
        V20Action.UPDATE_POLICY -> onPage(MyPage.UPDATE_POLICY)
        V20Action.CATALOG_VIZ -> onPage(MyPage.CATALOG_VIZ)
        V20Action.MONTHLY -> onPage(MyPage.MONTHLY)
        V20Action.WIDGET -> onPage(MyPage.WIDGET)
        V20Action.SUBSCRIPTIONS -> onPage(MyPage.SUBSCRIPTIONS)
        V20Action.PERFORMANCE -> onPage(MyPage.PERFORMANCE)
        V20Action.HELP -> onPage(MyPage.HELP)
        V20Action.COVERAGE -> onPage(MyPage.COVERAGE)
        V20Action.FEATURES -> onPage(MyPage.FEATURES)
        V20Action.COMPARE -> onCompare()
        V20Action.CATEGORY_DEPTH -> onCategoryDepth()
        V20Action.REOPEN_ONBOARDING -> state.reopenOnboarding()
        V20Action.REFRESH_CATALOG -> state.refresh()
    }
}

private fun sharePlainText(context: Context, title: String, text: String) {
    try {
        context.startActivity(
            Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            },
            title,
        ),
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.primaryContainer,
    ),
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(56.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(40.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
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
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        leadingIcon = {
            Icon(Icons.Filled.Search, contentDescription = null)
        },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun V20ChipRow(
    labels: List<String>,
    selected: String?,
    onSelect: (String?) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = selected == null,
            onClick = {
                Haptics.tick()
                onSelect(null)
            },
            label = { Text("全部") },
        )
        for (label in labels) {
            FilterChip(
                selected = selected == label,
                onClick = {
                    Haptics.tick()
                    onSelect(if (selected == label) null else label)
                },
                label = { Text(label) },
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
) {
    val fraction = if (total <= 0) {
        0f
    } else {
        (count.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }
    Column(
        modifier = Modifier.fillMaxWidth()
        .semantics(mergeDescendants = true) {
            contentDescription = label + "，" + count + " / " + total +
            "，约 " + (fraction * 100).toInt() + "%" +
            if (note.isNullOrBlank()) "" else "。" + note
        }
        .padding(vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                "$count / $total · ${(fraction * 100).toInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(5.dp))
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier.fillMaxWidth().height(6.dp),
        )
        if (!note.isNullOrBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(
                note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun V20FactRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1.4f),
        )
    }
}

// ------------------------------------------------------------------
// Help centre (expanded for v2.0.0)
// ------------------------------------------------------------------

private data class FaqItem(
    val group: String,
    val question: String,
    val answer: String,
    val actionLabel: String? = null,
    val action: V20Action? = null,
)

private val HELP_FAQS: List<FaqItem> = listOf(
    FaqItem(
    "开始使用",
    "TuxunOpen 是什么？和普通应用商店有什么不同？",
    "这里收的全是开源 App，精选自 GitHub 和 F-Droid。" +
    "商店自己不托管安装包，点安装后直接从作者官方渠道下载，" +
    "装之前会核对包名和校验值（来源给了校验值时）。" +
    "每个 App 都写清许可证和来源，你能自己核。",
    "看全功能清单", V20Action.FEATURES,
),
    FaqItem(
    "开始使用",
    "第一次用，从哪里逛起？",
    "首页有精选推荐和按分类分组的列表；分类页可以按" +
    "工具系统、浏览器隐私等类别筛；顶部搜索能按名称、" +
    "作者、包名找，还支持拼音首字母。点任意卡片进详情，" +
    "看介绍、截图、权限和更新说明再决定装不装。",
    "去首页逛逛", V20Action.TAB_HOME,
),
    FaqItem(
    "开始使用",
    "新手引导关掉了，还能再看吗？",
    "能。帮助中心顶部和「关于」页都有「再看一次新手引导」，" +
    "四页介绍随时可跳过，看完不会影响你已经收藏、" +
    "下载好的任何东西。",
    "再看一次新手引导", V20Action.REOPEN_ONBOARDING,
),
    FaqItem(
    "开始使用",
    "目录里的 App 是怎么收进来的？",
    "分两路：一路是人工精选，逐个核过官方仓库、包名、" +
    "许可证和选包规则；一路是自动发现，爬虫每天去 " +
    "GitHub 找新开源 App，过完许可证白名单等关卡才进" +
    "「自动发现」分类并带徽标。目录覆盖报告页能看到" +
    "现在一共收了多少、资料齐不齐。",
    "看目录覆盖报告", V20Action.COVERAGE,
),
    FaqItem(
    "下载与安装",
    "点安装之后发生了什么？",
    "先从作者官方渠道下载安装包，然后核对包名与校验值，" +
    "核对通过才调起系统安装器，最后一步永远由你确认。" +
    "下载进度、排队和待安装的都在下载队列里统一管，" +
    "可以暂停、继续、取消，断了能断点续传。",
    "打开下载队列", V20Action.QUEUE,
),
    FaqItem(
    "下载与安装",
    "系统提示不允许安装未知应用，怎么办？",
    "这是安卓的正常保护：第一次从商店装 App 时，" +
    "系统会让你给 TuxunOpen 开「允许安装未知应用」。" +
    "按系统弹窗去设置里打开这个开关，回来重新点安装即可。" +
    "不想开的话，商店里其它功能照常能用，只是装不了新 App。",
),
    FaqItem(
    "下载与安装",
    "「官方外链」是什么意思？为什么不能在店里直接下？",
    "有些 App 的许可证不允许第三方直接分发安装包，" +
    "或者作者只在自己的页面发布。这类会标成「官方外链」：" +
    "商店只负责介绍和核对信息，点按钮去作者官方页面获取。" +
    "本站不存包、不做镜像，这是守许可证的规矩。",
    "看许可证说明", V20Action.LICENSES,
),
    FaqItem(
    "下载与安装",
    "下载失败了怎么办？",
    "先看失败原因的大白话说明：没网、仅 Wi-Fi 下载开着、" +
    "离线模式开着、限速太低，都会明说。网络抖动造成的" +
    "失败会自动重试几次并断点续传，不用从头下。" +
    "一直失败就去下载记录里看是哪一步出的错。",
    "看下载记录", V20Action.RECORDS,
),
    FaqItem(
    "下载与安装",
    "下好的安装包去哪了？没网还能装吗？",
    "下好的包留在商店缓存里，「离线安装包」页能看到列表、" +
    "大小，没网也能直接装；删掉只是清缓存，不影响已装的 App。" +
    "存储占用管理里能分项看缓存、离线包、记录各占多少。",
    "看离线安装包", V20Action.OFFLINE,
),
    FaqItem(
    "更新",
    "怎么知道我装的 App 有新版？",
    "更新页会把本机已装版本和目录版本逐个对比，" +
    "有新版的列出来，可以逐个更新或全部更新。" +
    "打开更新提醒后，目录刷新发现新版还会发通知；" +
    "不想更的可以忽略，忽略了随时能恢复。",
    "去更新页", V20Action.TAB_UPDATES,
),
    FaqItem(
    "更新",
    "更新时提示签名不一致，是不是出问题了？",
    "说明手机里已装的那个版本，和目录里这个包不是同一作者" +
    "签名的（比如你之前从别处装的）。商店不会强行覆盖，" +
    "会单独标注出来。想换成目录版，需要先卸载旧的再装，" +
    "注意卸载会清掉那个 App 的数据，先自己备份重要的。",
),
    FaqItem(
    "更新",
    "能不能让它自己在合适的时机更新？",
    "更新策略页可以组合：自动更新时段、仅充电时、" +
    "仅 Wi-Fi 时等条件，满足了才动手。单应用还能单独订阅" +
    "更新提醒，分类和作者也能订阅，有新收录就告诉你。",
    "打开更新策略", V20Action.UPDATE_POLICY,
),
    FaqItem(
    "收藏与清单",
    "收藏、评分、笔记存在哪里？会上传吗？",
    "全存在这台手机本地，不上传、不联网算推荐。" +
    "「为你推荐」也是按你的收藏、评分、已装分类在本机算的。" +
    "收藏可以分组、打标签、导出成文本分享给朋友，" +
    "对方粘贴导入前能先预览勾选。",
    "打开我的收藏", V20Action.FAVORITES,
),
    FaqItem(
    "收藏与清单",
    "换手机了，收藏怎么带过去？",
    "在收藏夹分享页把收藏导出成文本或短码，发到新手机上" +
    "粘贴导入即可；设置里还有整份备份导出/导入，" +
    "把设置、收藏、订阅等一起带走。导入前都会先预览，" +
    "不会闷头覆盖你现有的东西。",
    "打开收藏夹分享", V20Action.FAV_SHARE,
),
    FaqItem(
    "收藏与清单",
    "两个 App 拿不定主意，怎么比？",
    "在列表或详情里把两个 App 加入对比，应用对比页会" +
    "并排比体积、星标、权限、许可证、更新时间等，" +
    "还能把对比结果导出成文本、Markdown 或 JSON。" +
    "对比只比目录资料，不替你下结论。",
    "打开应用对比", V20Action.COMPARE,
),
    FaqItem(
    "隐私与安全",
    "商店会收集我的数据吗？",
    "收藏、评分、下载记录、流量统计这些都在本机。" +
    "目录刷新只是拉一份公开的目录文件；下载安装包是" +
    "直连作者官方渠道。通知中心、订阅提醒也都是本地判断，" +
    "没有账号体系，也不用注册登录。",
    "看通知中心", V20Action.INBOX,
),
    FaqItem(
    "隐私与安全",
    "装之前怎么判断一个 App 靠不靠谱？",
    "看详情页几件事：许可证是不是正经开源许可证、" +
    "来源是 GitHub 还是 F-Droid、最近更新时间、" +
    "权限要了哪些（有大白话分组解读）、质量分和健康分。" +
    "久未更新的会标注，链接失效的会降权并在健康度里列出来。",
    "看目录健康度", V20Action.HEALTH,
),
    FaqItem(
    "隐私与安全",
    "权限说明里「目录里没记录」是什么意思？",
    "意思是爬虫还没采集到这个 App 的权限清单，" +
    "不等于它什么权限都不要。已经装了的 App，" +
    "详情页会直接读手机里真实的权限列表；没装的，" +
    "等装好后再看就是准的。",
),
    FaqItem(
    "目录与来源",
    "目录多久更新一次？离线时能用吗？",
    "打开商店会自动拉最新目录并缓存，包里还自带一份" +
    "兜底目录，断网也不会白屏，顶部会如实写明目录" +
    "更新时间和是不是离线。拉取失败会保留旧目录并给重试入口，" +
    "不会把列表清空。",
    "刷新目录", V20Action.REFRESH_CATALOG,
),
    FaqItem(
    "目录与来源",
    "目录镜像源是什么？换了会影响下载吗？",
    "目录文件本身可以从官方源或公共镜像拉，镜像只是" +
    "同一份目录文件的副本，失败会自动回退官方源。" +
    "安装包永远按目录里登记的作者官方地址下载，" +
    "换镜像不改变下载来源。",
    "去设置里看", V20Action.SETTINGS,
),
    FaqItem(
    "目录与来源",
    "想推荐一个开源 App 上架，怎么办？",
    "首版还没有店内投稿提交（不假装能提交到服务器）。" +
    "收录标准是：GitHub 或 F-Droid 上有官方发布、" +
    "正经开源许可证、包名和签名能核对。你可以先收藏" +
    "同类 App，自动发现每天也在扩充目录，新收录会记在" +
    "新收录日志里。",
    "看新收录日志", V20Action.NEWLY,
),
    FaqItem(
    "出问题怎么办",
    "页面空白、列表不刷新，先查什么？",
    "先看顶部目录新鲜度提示：是不是离线模式开着、" +
    "目录拉取失败了。关掉离线模式后点刷新目录；" +
    "还不行就去关于页导出日志，日志里记了刷新和下载" +
    "的实际情况，能定位是哪一步卡住。",
    "去关于页导出日志", V20Action.ABOUT,
),
    FaqItem(
    "出问题怎么办",
    "商店占的空间越来越大，怎么清？",
    "存储占用管理把缓存、离线包、记录分项列出来，" +
    "可以一键清理，也可以设离线包保留天数和" +
    "下载完成后自动清理。清理只删商店自己的缓存，" +
    "不动你已装的 App 和它们的数据。",
    "打开存储占用管理", V20Action.STORAGE,
),
    FaqItem(
    "出问题怎么办",
    "字太小看不清，或者想要纯黑深色？",
    "设置里有五档字号（标准到巨无霸），改完立刻生效；" +
    "深色模式可选跟随系统、浅色、深色，还有 AMOLED" +
    "纯黑档。动态颜色、震动反馈也都在设置里。",
    "打开设置", V20Action.SETTINGS,
),
)

@Composable
fun HelpCenterScreen(
    state: StoreState,
    onPage: (MyPage) -> Unit,
    onOpenTab: (String) -> Unit,
    onCompare: () -> Unit,
    onCategoryDepth: () -> Unit,
    onBack: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var group by remember { mutableStateOf<String?>(null) }
    var expanded by remember { mutableStateOf<Set<String>>(emptySet()) }
    val groups = remember { HELP_FAQS.map { it.group }.distinct() }
    val shown = HELP_FAQS.filter { faq ->
        (group == null || faq.group == group) &&
        (query.isBlank() ||
            faq.question.contains(query.trim(), ignoreCase = true) ||
            faq.answer.contains(query.trim(), ignoreCase = true) ||
            faq.group.contains(query.trim(), ignoreCase = true))
    }
    Column(modifier = Modifier.fillMaxSize()) {
        SubTopBar("帮助中心", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
            horizontal = 16.dp, vertical = 12.dp,
        ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "help-hero") {
                V20Hero(
                    icon = Icons.Filled.SupportAgent,
                    title = "有问题，先在这里找",
                    body = "共 ${HELP_FAQS.size} 个常见问题，分 " +
                    "${groups.size} 组。当前版本 " +
                    "v${BuildConfig.VERSION_NAME}，目录里共 " +
                    "${state.apps.size} 个 App。" +
                    "每条答案下面能直达对应的页面。",
                )
            }
            item(key = "help-actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            runV20Action(
                            V20Action.REOPEN_ONBOARDING, state,
                            onPage, onOpenTab, onCompare,
                            onCategoryDepth,
                        )
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("再看新手引导")
                    }
                    OutlinedButton(
                        onClick = {
                            runV20Action(
                            V20Action.REFRESH_CATALOG, state,
                            onPage, onOpenTab, onCompare,
                            onCategoryDepth,
                        )
                        },
                        enabled = !state.refreshing,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f),
                    ) {
                        if (state.refreshing) {
                            LoadingIndicator(
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("刷新中…")
                        } else {
                            Icon(
                                Icons.Filled.Refresh,
                                contentDescription = null,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("刷新目录")
                        }
                    }
                }
                if (state.offlineMode) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "离线模式开着：目录不会刷新、新下载会被拦下。" +
                        "去设置里关掉就能恢复。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                val note = state.refreshNote
                if (!note.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            item(key = "help-search") {
                V20SearchField(
                    value = query,
                    onValueChange = { query = it },
                    label = "搜问题",
                    placeholder = "比如：签名、离线、收藏、更新",
                )
            }
            item(key = "help-groups") {
                V20ChipRow(groups, group) { group = it }
            }
            item(key = "help-quick-title") {
                SectionTitle("常用入口")
            }
            item(key = "help-quick") {
                GroupCard {
                    MenuRow(
                        Icons.Filled.Checklist, "全功能清单",
                        "商店所有功能一页看完，点条目直达",
                    ) {
                        runV20Action(
                            V20Action.FEATURES, state, onPage,
                            onOpenTab, onCompare, onCategoryDepth,
                        )
                    }
                    MenuRow(
                        Icons.Filled.Dataset, "目录覆盖报告",
                        "收录规模、资料齐不齐、缺口在哪",
                    ) {
                        runV20Action(
                            V20Action.COVERAGE, state, onPage,
                            onOpenTab, onCompare, onCategoryDepth,
                        )
                    }
                    MenuRow(
                        Icons.Filled.Settings, "设置",
                        "刷新、下载、提醒、字号、深色",
                    ) {
                        runV20Action(
                            V20Action.SETTINGS, state, onPage,
                            onOpenTab, onCompare, onCategoryDepth,
                        )
                    }
                    MenuRow(
                        Icons.Filled.Gavel, "许可证说明",
                        "开源许可证都是啥意思",
                    ) {
                        runV20Action(
                            V20Action.LICENSES, state, onPage,
                            onOpenTab, onCompare, onCategoryDepth,
                        )
                    }
                    MenuRow(
                        Icons.Filled.Info, "关于",
                        "版本、源码、日志导出",
                    ) {
                        runV20Action(
                            V20Action.ABOUT, state, onPage,
                            onOpenTab, onCompare, onCategoryDepth,
                        )
                    }
                }
            }
            if (shown.isEmpty()) {
                item(key = "help-empty") {
                    EmptyState(
                        icon = Icons.Filled.SearchOff,
                        title = "没找到这个问题",
                        subtitle = "换个说法搜搜看，比如「下载」「更新」" +
                        "「收藏」。也可以先看全功能清单，" +
                        "说不定你要找的功能就在里面。",
                        actionLabel = "看全功能清单",
                        onAction = {
                            runV20Action(
                            V20Action.FEATURES, state, onPage,
                            onOpenTab, onCompare, onCategoryDepth,
                        )
                        },
                    )
                }
            }
            for (groupName in groups) {
                val inGroup = shown.filter { it.group == groupName }
                if (inGroup.isEmpty()) continue
                item(key = "help-group-$groupName") {
                    SectionTitle("$groupName（${inGroup.size}）")
                }
                items(inGroup, key = { "faq-" + it.question }) { faq ->
                    val open = faq.question in expanded
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme
                        .surfaceContainerLow,
                    ),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                .semantics(mergeDescendants = true) {
                                    contentDescription = faq.question +
                                    if (open) {
                                        "。已展开，点按收起"
                                    } else {
                                        "。点按展开答案"
                                    }
                                }
                                .clickable(role = Role.Button) {
                                    Haptics.tick()
                                    expanded = if (open) {
                                        expanded - faq.question
                                    } else {
                                        expanded + faq.question
                                    }
                                },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.HelpOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    faq.question,
                                    style = MaterialTheme.typography
                                    .titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    if (open) {
                                        Icons.Filled.ExpandLess
                                    } else {
                                        Icons.Filled.ExpandMore
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                                )
                            }
                            AnimatedVisibility(visible = open) {
                                Column {
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        faq.answer,
                                        style = MaterialTheme.typography
                                        .bodyLarge,
                                        color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                    )
                                    val action = faq.action
                                    val actionLabel = faq.actionLabel
                                    if (action != null &&
                                        actionLabel != null
                                    ) {
                                        Spacer(Modifier.height(10.dp))
                                        OutlinedButton(
                                            onClick = {
                                                runV20Action(
                                                action, state, onPage,
                                                onOpenTab, onCompare,
                                                onCategoryDepth,
                                            )
                                            },
                                            shapes = ButtonDefaults.shapes(),
                                        ) {
                                            Text(actionLabel)
                                            Spacer(Modifier.width(6.dp))
                                            Icon(
                                                Icons.AutoMirrored.Filled
                                                .KeyboardArrowRight,
                                                contentDescription = null,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item(key = "help-footer") {
                Spacer(Modifier.height(6.dp))
                Text(
                    "还是解决不了？去「关于」页导出日志，" +
                    "日志里有刷新和下载的实际情况。" +
                    "商店源码和目录爬虫都是公开的，" +
                    "关于页里能打开查看。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

// ------------------------------------------------------------------
// Catalog scale / coverage report (v2.0.0)
// ------------------------------------------------------------------

private data class CoverageSlice(val label: String, val count: Int)

private fun countBy(
    apps: List<CatalogApp>,
    key: (CatalogApp) -> String,
): List<CoverageSlice> = apps.groupingBy(key).eachCount()
.entries.sortedWith(
    compareByDescending<Map.Entry<String, Int>> { it.value}
    .thenBy { it.key},
)
.map { CoverageSlice(it.key, it.value)}

private fun publishedAgeDays(app: CatalogApp): Long? {
    val raw = app.publishedAt?.substringBefore('T')?: return null
    val date = try {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(raw)
    } catch (_: Exception) {
        null
    }?: return null
    return ((System.currentTimeMillis() - date.time) / 86_400_000L)
    .coerceAtLeast(0L)
}

/** Field-completeness checks, in the order the report shows them. */
private fun coverageChecks(
    apps: List<CatalogApp>,
): List<Triple<String, Int, (CatalogApp) -> Boolean>> = listOf(
    Triple("有图标", apps.count {!it.iconUrl.isNullOrBlank()}) {
        app: CatalogApp ->!app.iconUrl.isNullOrBlank()
    },
    Triple("有截图", apps.count { it.screenshots.isNotEmpty()}) {
        app: CatalogApp -> app.screenshots.isNotEmpty()
    },
    Triple("有一句话介绍", apps.count { it.intro.isNotBlank()}) {
        app: CatalogApp -> app.intro.isNotBlank()
    },
    Triple(
    "有完整介绍",
    apps.count { it.description.isNotBlank()},
) { app: CatalogApp -> app.description.isNotBlank()},
    Triple(
    "许可证已确认",
    apps.count {
        it.license.isNotBlank() &&
        !it.license.equals("NOASSERTION", ignoreCase = true)
    },
) { app: CatalogApp ->
        app.license.isNotBlank() &&
        !app.license.equals("NOASSERTION", ignoreCase = true)
    },
    Triple("有包名", apps.count { it.packageName.isNotBlank()}) {
        app: CatalogApp -> app.packageName.isNotBlank()
    },
    Triple("有版本号", apps.count { it.versionCode!= null}) {
        app: CatalogApp -> app.versionCode!= null
    },
    Triple(
    "有发布时间",
    apps.count {!it.publishedAt.isNullOrBlank()},
) { app: CatalogApp ->!app.publishedAt.isNullOrBlank()},
    Triple(
    "有更新说明",
    apps.count { it.releaseNotes.isNotBlank()},
) { app: CatalogApp -> app.releaseNotes.isNotBlank()},
    Triple(
    "店内可直接下载",
    apps.count {!it.isExternal && it.downloadUrl.isNotBlank()},
) { app: CatalogApp ->!app.isExternal && app.downloadUrl.isNotBlank()},
    Triple(
    "有校验值",
    apps.count {!it.digest.isNullOrBlank()},
) { app: CatalogApp ->!app.digest.isNullOrBlank()},
    Triple(
    "有权限清单",
    apps.count { it.permissions.isNotEmpty()},
) { app: CatalogApp -> app.permissions.isNotEmpty()},
    Triple(
    "有版本历史",
    apps.count { it.history.isNotEmpty()},
) { app: CatalogApp -> app.history.isNotEmpty()},
    Triple("有星标数", apps.count { it.stars!= null}) {
        app: CatalogApp -> app.stars!= null
    },
    Triple("已打质量分", apps.count { it.quality >= 0}) {
        app: CatalogApp -> app.quality >= 0
    },
    Triple("已打健康分", apps.count { it.healthScore >= 0}) {
        app: CatalogApp -> app.healthScore >= 0
    },
)

private fun coverageReportText(state: StoreState): String {
    val apps = state.apps
    val cs = state.catalogState
    return buildString {
        appendLine("TuxunOpen 目录覆盖报告")
        appendLine(
            "商店版本 v${BuildConfig.VERSION_NAME}，" +
            "目录共 ${apps.size} 个 App",
        )
        if (cs!= null) {
            appendLine(
                "目录生成于 ${formatDate(cs.catalog.generatedAt)}，" +
                "来源 ${cs.sourceLabel}，" +
                "本机拉取于 ${formatDateTime(cs.fetchedAtMillis)}",
            )
        }
        appendLine()
        appendLine("")
        appendLine(
            "分类 ${apps.map { it.category}.distinct().size} 个，" +
            "作者 ${apps.map { it.author}.distinct().size} 位，" +
            "许可证 ${apps.map { it.license}.distinct().size} 种",
        )
        appendLine(
            "人工精选 ${apps.count { it.origin == "curated"}} 个，" +
            "自动发现 ${apps.count { it.origin == "auto"}} 个，" +
            "官方外链 ${apps.count { it.isExternal}} 个",
        )
        for (slice in countBy(apps) { it.category}) {
            appendLine("· ${slice.label}：${slice.count} 个")
        }
        appendLine()
        appendLine("")
        for ((label, count, _) in coverageChecks(apps)) {
            val pct = if (apps.isEmpty()) {
                0
            } else {
                count * 100 / apps.size
            }
            appendLine("· $label：$count / ${apps.size}（$pct%）")
        }
        appendLine()
        appendLine("")
        for (slice in countBy(apps) { it.sourceLabel}) {
            appendLine("· ${slice.label}：${slice.count} 个")
        }
        appendLine()
        appendLine(
            "说明：数字按本机当前目录实时计算；" +
            "「没记录」不等于 App 本身没有，" +
            "比如权限清单没采集到时显示为未覆盖。",
        )
    }
}

@Composable
fun CatalogCoverageScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var gapLabel by remember { mutableStateOf<String?>(null)}
    var showAllGaps by remember { mutableStateOf(false)}
    var feedback by remember { mutableStateOf<String?>(null)}
    val apps = state.apps
    val cs = state.catalogState
    val checks = remember(apps) { coverageChecks(apps)}
    Column(modifier = Modifier.fillMaxSize()) {
        SubTopBar("目录覆盖报告", onBack)
        if (apps.isEmpty()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                horizontal = 16.dp, vertical = 12.dp,
            ),
            ) {
                item(key = "coverage-empty") {
                    EmptyState(
                        icon = Icons.Filled.CloudOff,
                        title = "目录还没加载出来",
                        subtitle = "现在算不出覆盖报告。" +
                        "刷新一下目录，或者检查是不是离线模式开着。",
                        actionLabel = if (state.refreshing) {
                            "刷新中…"
                        } else {
                            "刷新目录"
                        },
                        onAction = { state.refresh()},
                    )
                }
            }
        } else {
            val total = apps.size
            val categories = remember(apps) { countBy(apps) { it.category}}
            val sources = remember(apps) { countBy(apps) { it.sourceLabel}}
            val licenses = remember(apps) { countBy(apps) { it.license}}
            val authors = remember(apps) {
                apps.map { it.author}.distinct().size
            }
            val curated = apps.count { it.origin == "curated"}
            val auto = apps.count { it.origin == "auto"}
            val external = apps.count { it.isExternal}
            val featured = apps.count { it.isFeatured}
            val stale = apps.count { it.isStale}
            val sizedApps = apps.filter { it.apkSize > 0}
            val totalBytes = sizedApps.sumOf { it.apkSize}
            val sortedSizes = sizedApps.map { it.apkSize}.sorted()
            val medianBytes = if (sortedSizes.isEmpty()) {
                0L
            } else {
                sortedSizes[sortedSizes.size / 2]
            }
            val qualityScored = apps.filter { it.quality >= 0}
            val healthScored = apps.filter { it.healthScore >= 0}
            val fresh30 = apps.count {
                (publishedAgeDays(it)?: Long.MAX_VALUE) <= 30L
            }
            val fresh90 = apps.count {
                val days = publishedAgeDays(it)
                days!= null && days in 31L..90L
            }
            val fresh365 = apps.count {
                val days = publishedAgeDays(it)
                days!= null && days in 91L..365L
            }
            val older = apps.count {
                (publishedAgeDays(it)?: 0L) > 365L
            }
            val unknownDate = apps.count { publishedAgeDays(it) == null}
            val avgCoverage = if (checks.isEmpty() || total == 0) {
                0
            } else {
                checks.sumOf { it.second} * 100 / (checks.size * total)
            }
            val gapCheck = checks.firstOrNull { it.first == gapLabel}
            val gapApps = if (gapCheck == null) {
                emptyList()
            } else {
                apps.filter {!gapCheck.third(it)}
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                horizontal = 16.dp, vertical = 12.dp,
            ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "coverage-hero") {
                    V20Hero(
                        icon = Icons.Filled.Dataset,
                        title = "目录里共 $total 个 App",
                        body = "资料平均覆盖约 $avgCoverage%（按 " +
                        "${checks.size} 项资料完整度算）。" +
                        "数字全部按本机当前目录实时计算，" +
                        "刷新目录后这里会跟着变。",
                    )
                }
                item(key = "coverage-meta") {
                    GroupCard {
                        Column(modifier = Modifier.padding(18.dp)) {
                            V20FactRow(
                                "目录生成时间",
                                if (cs == null) {
                                    "未知"
                                } else {
                                    formatDate(cs.catalog.generatedAt)
                                },
                            )
                            V20FactRow(
                                "目录来源",
                                cs?.sourceLabel?: "未知",
                            )
                            V20FactRow(
                                "本机拉取时间",
                                if (cs == null) {
                                    "未知"
                                } else {
                                    formatDateTime(cs.fetchedAtMillis)
                                },
                            )
                            if (cs?.sourceFellBack == true) {
                                V20FactRow(
                                    "镜像回退",
                                    "你选的镜像拉取失败，" +
                                    "这份目录来自官方源",
                                )
                            }
                            val refreshError = cs?.refreshError
                            if (!refreshError.isNullOrBlank()) {
                                V20FactRow("最近刷新", refreshError)
                            }
                            V20FactRow(
                                "商店版本",
                                "v${BuildConfig.VERSION_NAME}",
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                horizontalArrangement =
                                Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { state.refresh()},
                                    enabled =!state.refreshing,
                                    shapes = ButtonDefaults.shapes(),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    if (state.refreshing) {
                                        LoadingIndicator(
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("刷新中…")
                                    } else {
                                        Icon(
                                            Icons.Filled.Refresh,
                                            contentDescription = null,
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("刷新目录")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        sharePlainText(
                                        context, "分享目录覆盖报告",
                                        coverageReportText(state),
                                    )
                                    },
                                    shapes = ButtonDefaults.shapes(),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        Icons.Filled.Share,
                                        contentDescription = null,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("分享报告")
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            TextButton(
                                onClick = {
                                    clipboard.setText(
                                    AnnotatedString(
                                    coverageReportText(state),
                                ),
                                )
                                    feedback = "报告文本已复制，" +
                                    "粘贴到别处就能保存或发送。"
                                    Haptics.tick()
                                },
                            ) {
                                Icon(
                                    Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("复制报告文本")
                            }
                            val fb = feedback
                            if (!fb.isNullOrBlank()) {
                                Text(
                                    fb,
                                    style = MaterialTheme.typography
                                    .bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
                item(key = "coverage-scale-title") {
                    SectionTitle("规模")
                }
                item(key = "coverage-scale") {
                    GroupCard {
                        Column(modifier = Modifier.padding(18.dp)) {
                            V20FactRow("App 总数", "$total 个")
                            V20FactRow(
                                "分类",
                                "${categories.size} 个",
                            )
                            V20FactRow("作者", "$authors 位")
                            V20FactRow(
                                "许可证种类",
                                "${licenses.size} 种",
                            )
                            V20FactRow(
                                "人工精选 / 自动发现",
                                "$curated 个 / $auto 个",
                            )
                            V20FactRow(
                                "店内直下 / 官方外链",
                                "${total - external} 个 / $external 个",
                            )
                            V20FactRow("精选推荐", "$featured 个")
                            V20FactRow(
                                "标注久未更新",
                                "$stale 个",
                            )
                            V20FactRow(
                                "安装包总体积",
                                if (sizedApps.isEmpty()) {
                                    "目录里没有体积数据"
                                } else {
                                    formatSize(totalBytes) +
                                    "（${sizedApps.size} 个有体积数据）"
                                },
                            )
                            V20FactRow(
                                "单个包中位体积",
                                if (medianBytes <= 0L) {
                                    "未知"
                                } else {
                                    formatSize(medianBytes)
                                },
                            )
                            V20FactRow(
                                "平均质量分",
                                if (qualityScored.isEmpty()) {
                                    "还没打分"
                                } else {
                                    "${qualityScored.sumOf { it.quality} / qualityScored.size}" +
                                    " 分（${qualityScored.size} 个已打分）"
                                },
                            )
                            V20FactRow(
                                "平均健康分",
                                if (healthScored.isEmpty()) {
                                    "还没打分"
                                } else {
                                    "${healthScored.sumOf { it.healthScore} / healthScored.size}" +
                                    " 分（${healthScored.size} 个已打分）"
                                },
                            )
                        }
                    }
                }
                item(key = "coverage-fields-title") {
                    SectionTitle("资料覆盖")
                }
                item(key = "coverage-fields") {
                    GroupCard {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                "每一项都按当前目录逐个 App 数。" +
                                "「没覆盖」只说明目录里没记录到，" +
                                "不等于 App 本身没有——比如权限清单" +
                                "还没采集到时，就会算未覆盖。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                            )
                            Spacer(Modifier.height(8.dp))
                            for ((label, count, _) in checks) {
                                V20Bar(label, count, total)
                            }
                        }
                    }
                }
                item(key = "coverage-category-title") {
                    SectionTitle("分类构成")
                }
                item(key = "coverage-category") {
                    GroupCard {
                        Column(modifier = Modifier.padding(18.dp)) {
                            for (slice in categories) {
                                V20Bar(slice.label, slice.count, total)
                            }
                        }
                    }
                }
                item(key = "coverage-source-title") {
                    SectionTitle("来源与许可证")
                }
                item(key = "coverage-source") {
                    GroupCard {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                "来源",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            for (slice in sources) {
                                V20Bar(slice.label, slice.count, total)
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "许可证（前 8 种）",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            for (slice in licenses.take(8)) {
                                V20Bar(
                                    slice.label.ifBlank { "未标注"},
                                    slice.count, total,
                                )
                            }
                            if (licenses.size > 8) {
                                Text(
                                    "其余 ${licenses.size - 8} 种许可证" +
                                    "每个 App 的详情页里都能看到全名。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                item(key = "coverage-fresh-title") {
                    SectionTitle("更新新鲜度")
                }
                item(key = "coverage-fresh") {
                    GroupCard {
                        Column(modifier = Modifier.padding(18.dp)) {
                            V20Bar("近 30 天有新版", fresh30, total)
                            V20Bar("31–90 天前更新", fresh90, total)
                            V20Bar("91–365 天前更新", fresh365, total)
                            V20Bar(
                                "超过一年没更新", older, total,
                                "不代表不能用，只是作者最近没发新版；" +
                                "详情页会标注久未更新。",
                            )
                            V20Bar("发布时间未知", unknownDate, total)
                        }
                    }
                }
                item(key = "coverage-gap-title") {
                    SectionTitle("缺口清单")
                }
                item(key = "coverage-gap-picker") {
                    Column {
                        Text(
                            "选一项资料，下面列出目录里还没记录到" +
                            "这一项的 App，点任意一行进详情核对。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        V20ChipRow(
                            labels = checks.map { it.first},
                            selected = gapLabel,
                        ) { picked ->
                            gapLabel = picked
                            showAllGaps = false
                        }
                    }
                }
                val currentGap = gapLabel
                if (currentGap == null) {
                    item(key = "coverage-gap-none") {
                        EmptyState(
                            icon = Icons.Filled.Insights,
                            title = "还没选要看的缺口",
                            subtitle = "点上面任意一项，比如「有截图」，" +
                            "这里就会列出还没截图的 App。",
                        )
                    }
                } else if (gapApps.isEmpty()) {
                    item(key = "coverage-gap-full") {
                        EmptyState(
                            icon = Icons.Filled.CheckCircle,
                            title = "这一项全覆盖了",
                            subtitle = "目录里 $total 个 App 都有" +
                            "「${currentGap.removePrefix("有")}」记录，" +
                            "没有缺口。",
                        )
                    }
                } else {
                    item(key = "coverage-gap-count") {
                        Text(
                            "「$currentGap」还缺 ${gapApps.size} 个" +
                            "（共 $total 个）：",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    val visibleGaps = if (showAllGaps) {
                        gapApps
                    } else {
                        gapApps.take(20)
                    }
                    items(
                        visibleGaps,
                        key = { "gap-" + (gapLabel?: "") + "-" + it.id},
                    ) { app ->
                        Card(
                            onClick = { onApp(app)},
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme
                            .surfaceContainerLow,
                        ),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AppIcon(app, size = 44)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        app.name,
                                        style = MaterialTheme.typography
                                        .titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        app.category + " · " + app.author +
                                        " · " + app.sourceLabel,
                                        style = MaterialTheme.typography
                                        .bodyMedium,
                                        color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                    )
                                }
                                Icon(
                                    Icons.AutoMirrored.Filled
                                    .KeyboardArrowRight,
                                    contentDescription = "查看详情",
                                    tint = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                                )
                            }
                        }
                    }
                    if (!showAllGaps && gapApps.size > 20) {
                        item(key = "coverage-gap-more") {
                            OutlinedButton(
                                onClick = {
                                    showAllGaps = true
                                    Haptics.tick()
                                },
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    "显示全部 ${gapApps.size} 个缺口 App",
                                )
                            }
                        }
                    }
                }
                item(key = "coverage-footer") {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "这份报告只描述目录资料本身，不评价 App 好坏。" +
                        "想看单个 App 的资料齐不齐，去它的详情页；" +
                        "想看图标、截图、权限的缺口汇总，" +
                        "「我的」里还有目录健康度页。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

// ------------------------------------------------------------------
// Full feature checklist (v2.0.0 milestone audit)
// ------------------------------------------------------------------

private data class FeatureItem(
    val group: String,
    val icon: ImageVector,
    val title: String,
    val description: String,
    val entry: String,
    val action: V20Action? = null,
)

private val FEATURES: List<FeatureItem> = listOf(
    // 逛商店
    FeatureItem(
    "逛商店", Icons.Filled.Home, "首页精选与分组",
    "精选推荐、图寻出品、按分类分组的列表，目录新鲜度如实标注",
    "底部「首页」", V20Action.TAB_HOME,
),
    FeatureItem(
    "逛商店", Icons.Filled.Category, "分类浏览",
    "工具系统、浏览器隐私、影音阅读、生活安全、游戏、" +
    "自动发现、官方外链等分类筛选",
    "底部「分类」", V20Action.TAB_CATEGORY,
),
    FeatureItem(
    "逛商店", Icons.Filled.Insights, "分类深度",
    "每个分类的趋势、活跃榜、质量榜",
    "我的 → 分类深度", V20Action.CATEGORY_DEPTH,
),
    FeatureItem(
    "逛商店", Icons.Filled.Search, "搜索",
    "按名称、作者、包名搜，支持拼音首字母和模糊纠错，" +
    "可组合来源、许可证、大小、收藏等筛选",
    "首页顶部搜索",
),
    FeatureItem(
    "逛商店", Icons.Filled.History, "搜索历史与保存搜索",
    "历史可单删、清空；常用筛选条件可保存并置顶",
    "搜索页内",
),
    FeatureItem(
    "逛商店", Icons.Filled.AutoAwesome, "为你推荐",
    "按收藏、评分、已装分类在本机算推荐并说明理由，不联网",
    "我的 → 为你推荐", V20Action.RECOMMEND,
),
    FeatureItem(
    "逛商店", Icons.Filled.NewReleases, "新收录日志",
    "目录新增 App 时记在这里，最近新收录了什么一目了然",
    "我的 → 新收录日志", V20Action.NEWLY,
),
    FeatureItem(
    "逛商店", Icons.Filled.Tune, "首页区块自定义",
    "首页显示哪些区块、按什么顺序，自己排",
    "我的 → 首页区块", V20Action.HOME_LAYOUT,
),
    FeatureItem(
    "逛商店", Icons.Filled.Apps, "App 详情",
    "大图标、介绍、截图画廊、版本大小、更新说明、" +
    "许可证大白话、权限分组解读、版本历史、" +
    "同作者与同类推荐、完整度提示",
    "点任意 App 卡片",
),
    FeatureItem(
    "逛商店", Icons.AutoMirrored.Filled.CompareArrows, "应用对比",
    "选两个 App 并排比体积、星标、权限、许可证等，" +
    "结果可导出文本、Markdown、JSON",
    "我的 → 应用对比", V20Action.COMPARE,
),
    FeatureItem(
    "逛商店", Icons.Filled.Share, "详情分享",
    "把 App 介绍生成分享文本或分享卡图片，发给朋友",
    "详情页内分享按钮",
),
    // 下载与安装
    FeatureItem(
    "下载与安装", Icons.Filled.Download, "店内直连下载",
    "安装包直连作者官方渠道，装前核对包名与校验值，" +
    "系统安装器最后由你确认",
    "详情页安装按钮",
),
    FeatureItem(
    "下载与安装", Icons.Filled.Queue, "下载队列",
    "排队、下载、校验、待安装统一管理，可暂停、继续、" +
    "取消、暂停全部",
    "我的 → 下载队列", V20Action.QUEUE,
),
    FeatureItem(
    "下载与安装", Icons.Filled.Refresh, "断点续传与自动重试",
    "下载断了保留已下部分续传，网络失败自动退避重试",
    "下载时自动生效",
),
    FeatureItem(
    "下载与安装", Icons.Filled.Speed, "下载限速与并发",
    "可设下载速度上限和同时下载个数，改完对正在下的也生效",
    "设置内", V20Action.SETTINGS,
),
    FeatureItem(
    "下载与安装", Icons.Filled.History, "下载记录",
    "下过哪些 App、成没成、失败原因，可单删和汇总导出",
    "我的 → 下载记录", V20Action.RECORDS,
),
    FeatureItem(
    "下载与安装", Icons.Filled.Inventory2, "离线安装包",
    "缓存里下好的安装包列表、大小，没网也能装，可清理",
    "我的 → 离线安装包", V20Action.OFFLINE,
),
    FeatureItem(
    "下载与安装", Icons.Filled.CheckCircle, "下载完成自动安装",
    "可选开关：校验通过后自动调起系统安装器（仍需你确认）",
    "设置内", V20Action.SETTINGS,
),
    FeatureItem(
    "下载与安装", Icons.Filled.CloudOff, "离线模式",
    "开着时目录不刷新、新下载被拦下并明说原因，" +
    "正在下的不掐断",
    "设置内", V20Action.SETTINGS,
),
    // 更新
    FeatureItem(
    "更新", Icons.Filled.SystemUpdate, "更新检测",
    "已装版本与目录版本逐个对比，有新版列出，" +
    "可逐个或全部更新，批量进度有总览",
    "底部「更新」", V20Action.TAB_UPDATES,
),
    FeatureItem(
    "更新", Icons.AutoMirrored.Filled.MenuBook, "更新日志聚合",
    "所有可更新 App 的更新说明一页看完，可展开",
    "我的 → 更新日志聚合", V20Action.CHANGELOG,
),
    FeatureItem(
    "更新", Icons.Filled.Tune, "更新策略",
    "自动更新时段、仅充电、仅 Wi-Fi 等条件组合",
    "我的 → 更新策略", V20Action.UPDATE_POLICY,
),
    FeatureItem(
    "更新", Icons.Filled.VerifiedUser, "签名不一致标注",
    "已装版本与目录包签名不同时单独标注，不强行覆盖",
    "更新页内",
),
    FeatureItem(
    "更新", Icons.Filled.Apps, "已装清单与批量管理",
    "目录里你装了哪些、占用排行，批量更新、卸载、导出清单",
    "我的 → 批量管理", V20Action.BATCH,
),
    FeatureItem(
    "更新", Icons.Filled.HealthAndSafety, "应用健康体检",
    "已装 App 过期、停更、权限风险、体积异常一页报告",
    "我的 → 应用健康体检", V20Action.APP_HEALTH,
),
    // 收藏与清单
    FeatureItem(
    "收藏与清单", Icons.Filled.Favorite, "我的收藏",
    "收藏、分组、标签、排序、按组批量下载，数据只存本机",
    "我的 → 我的收藏", V20Action.FAVORITES,
),
    FeatureItem(
    "收藏与清单", Icons.Filled.Share, "收藏夹分享与导入",
    "导出文本或短码分享，导入前预览勾选，不闷头覆盖",
    "我的 → 收藏夹分享", V20Action.FAV_SHARE,
),
    FeatureItem(
    "收藏与清单", Icons.Filled.Star, "我的评分与笔记",
    "给 App 打星、写笔记，只存在这台手机上，可按评分排序",
    "我的 → 我的评分", V20Action.RATINGS,
),
    FeatureItem(
    "收藏与清单", Icons.Filled.History, "最近看过",
    "看过的 App 在首页留痕，可清空",
    "首页内",
),
    FeatureItem(
    "收藏与清单", Icons.Filled.Person, "分享我的清单",
    "收藏和已装的 App 一键生成文本分享",
    "我的页内",
),
    // 目录与数据
    FeatureItem(
    "目录与数据", Icons.Filled.Dataset, "目录覆盖报告",
    "收录规模、资料覆盖率、分类与来源构成、缺口清单，" +
    "可分享和复制报告",
    "我的 → 目录覆盖报告", V20Action.COVERAGE,
),
    FeatureItem(
    "目录与数据", Icons.Filled.BarChart, "商店统计",
    "收录了多少、都从哪来、质量与大小分布、收录趋势",
    "我的 → 商店统计", V20Action.STATS,
),
    FeatureItem(
    "目录与数据", Icons.Filled.VerifiedUser, "目录健康度",
    "图标、截图、权限齐不齐，缺口清单逐个可点进详情",
    "我的 → 目录健康度", V20Action.HEALTH,
),
    FeatureItem(
    "目录与数据", Icons.Filled.PieChart, "目录分布",
    "许可证、来源、分类、体积、质量、活跃度分布图",
    "我的 → 目录分布", V20Action.CATALOG_VIZ,
),
    FeatureItem(
    "目录与数据", Icons.Filled.History, "目录变更中心",
    "目录新增、更新、下架了什么，一页看清并留历史",
    "我的 → 目录变更中心", V20Action.CHANGES,
),
    FeatureItem(
    "目录与数据", Icons.Filled.Gavel, "许可证说明",
    "GPL、Apache、MIT 等开源许可证用大白话讲清",
    "我的 → 许可证说明", V20Action.LICENSES,
),
    FeatureItem(
    "目录与数据", Icons.Filled.Refresh, "目录镜像源",
    "官方源与公共镜像可选，失败自动回退并明说当前源",
    "设置内", V20Action.SETTINGS,
),
    // 提醒与订阅
    FeatureItem(
    "提醒与订阅", Icons.Filled.Notifications, "通知中心",
    "更新、下载完成、目录变更统一收件箱，未读有角标",
    "我的 → 通知中心", V20Action.INBOX,
),
    FeatureItem(
    "提醒与订阅", Icons.Filled.NotificationsActive, "订阅管理",
    "订阅分类、作者或单个 App，有新收录或新版就提醒",
    "我的 → 订阅管理", V20Action.SUBSCRIPTIONS,
),
    FeatureItem(
    "提醒与订阅", Icons.Filled.SystemUpdate, "更新提醒通知",
    "目录刷新发现已装 App 有新版时发系统通知，可开关",
    "设置内", V20Action.SETTINGS,
),
    // 存储与流量
    FeatureItem(
    "存储与流量", Icons.Filled.Storage, "存储占用管理",
    "缓存、离线包、记录分项占用，一键清理与保留策略",
    "我的 → 存储占用管理", V20Action.STORAGE,
),
    FeatureItem(
    "存储与流量", Icons.Filled.BarChart, "流量统计",
    "下载用了多少流量、历史可导出（按网络类型为估算）",
    "我的 → 流量统计", V20Action.TRAFFIC,
),
    FeatureItem(
    "存储与流量", Icons.Filled.Assessment, "存储与流量月报",
    "按月看下载流量和商店占用，可导出文本或 JSON",
    "我的 → 存储与流量月报", V20Action.MONTHLY,
),
    FeatureItem(
    "存储与流量", Icons.Filled.Speed, "性能与内存",
    "启动和目录耗时、内存缓存、图片预加载档位",
    "我的 → 性能与内存", V20Action.PERFORMANCE,
),
    // 个性化与无障碍
    FeatureItem(
    "个性化与无障碍", Icons.Filled.Settings, "设置",
    "目录自动刷新、仅 Wi-Fi 下载、提醒、并发、限速等，" +
    "每项只写功能是干啥的",
    "我的 → 设置", V20Action.SETTINGS,
),
    FeatureItem(
    "个性化与无障碍", Icons.Filled.Tune, "主题与深色",
    "动态颜色、浅色/深色/跟随系统、AMOLED 纯黑档",
    "设置内", V20Action.SETTINGS,
),
    FeatureItem(
    "个性化与无障碍", Icons.AutoMirrored.Filled.MenuBook, "五档字号",
    "标准到巨无霸五档字号，改完立刻全店生效",
    "设置内", V20Action.SETTINGS,
),
    FeatureItem(
    "个性化与无障碍", Icons.Filled.TipsAndUpdates, "震动反馈",
    "点按、切换、成功、失败有不同震动，可总开关关闭",
    "设置内", V20Action.SETTINGS,
),
    FeatureItem(
    "个性化与无障碍", Icons.Filled.Share, "备份导出与导入",
    "设置、收藏、订阅等整份备份，换机导入前先预览",
    "设置内", V20Action.SETTINGS,
),
    // 系统集成
    FeatureItem(
    "系统集成", Icons.Filled.Widgets, "桌面小部件",
    "更新数和推荐放桌面，页内预览、刷新、添加",
    "我的 → 桌面小部件", V20Action.WIDGET,
),
    FeatureItem(
    "系统集成", Icons.Filled.RocketLaunch, "长按快捷方式",
    "长按商店图标直达查看更新、我的收藏、为你推荐、收藏夹分享",
    "桌面长按图标",
),
    FeatureItem(
    "系统集成", Icons.Filled.Explore, "横屏与大屏适配",
    "详情页横屏双栏，列表和长文字在各种屏幕上都能滚到底",
    "旋转屏幕自动生效",
),
    // 帮助与关于
    FeatureItem(
    "帮助与关于", Icons.Filled.SupportAgent, "帮助中心",
    "常见问题分组搜索，答案下直达对应页面",
    "我的 → 帮助中心", V20Action.HELP,
),
    FeatureItem(
    "帮助与关于", Icons.Filled.Checklist, "全功能清单",
    "就是这一页：所有功能分组列清，点条目直达",
    "我的 → 全功能清单", V20Action.FEATURES,
),
    FeatureItem(
    "帮助与关于", Icons.AutoMirrored.Filled.MenuBook, "新手引导",
    "四页介绍商店怎么用，随时可跳过、可重看",
    "帮助中心 / 关于页", V20Action.REOPEN_ONBOARDING,
),
    FeatureItem(
    "帮助与关于", Icons.Filled.Info, "关于",
    "版本历程、查看原始码、开源许可证、取得更新、" +
    "保存与导出日志",
    "我的 → 关于", V20Action.ABOUT,
),
)

private fun featureListText(): String = buildString {
    appendLine("TuxunOpen 全功能清单（v${BuildConfig.VERSION_NAME}）")
    appendLine("共 ${FEATURES.size} 项功能：")
    for (group in FEATURES.map { it.group}.distinct()) {
        appendLine()
        appendLine("")
        for (item in FEATURES.filter { it.group == group}) {
            appendLine("· ${item.title}：${item.description}")
            appendLine(" 入口：${item.entry}")
        }
    }
}

@Composable
fun FeatureListScreen(
    state: StoreState,
    onPage: (MyPage) -> Unit,
    onOpenTab: (String) -> Unit,
    onCompare: () -> Unit,
    onCategoryDepth: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var query by remember { mutableStateOf("")}
    var group by remember { mutableStateOf<String?>(null)}
    var feedback by remember { mutableStateOf<String?>(null)}
    val groups = remember { FEATURES.map { it.group}.distinct()}
    val shown = FEATURES.filter { item ->
        (group == null || item.group == group) &&
        (query.isBlank() ||
            item.title.contains(query.trim(), ignoreCase = true) ||
            item.description.contains(
            query.trim(), ignoreCase = true,
        ) ||
            item.entry.contains(query.trim(), ignoreCase = true) ||
            item.group.contains(query.trim(), ignoreCase = true))
    }
    Column(modifier = Modifier.fillMaxSize()) {
        SubTopBar("全功能清单", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
            horizontal = 16.dp, vertical = 12.dp,
        ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "features-hero") {
                V20Hero(
                    icon = Icons.Filled.Checklist,
                    title = "共 ${FEATURES.size} 项功能",
                    body = "v${BuildConfig.VERSION_NAME} 里程碑总审计：" +
                    "商店所有功能按 ${groups.size} 组列清，" +
                    "带箭头的条目点进去就是那个页面；" +
                    "没箭头的写明了入口位置。",
                )
            }
            item(key = "features-actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            sharePlainText(
                            context, "分享全功能清单",
                            featureListText(),
                        )
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            Icons.Filled.Share,
                            contentDescription = null,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("分享清单")
                    }
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(
                            AnnotatedString(featureListText()),
                        )
                            feedback = "清单文本已复制，" +
                            "粘贴到别处就能保存或发送。"
                            Haptics.tick()
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            Icons.Filled.ContentCopy,
                            contentDescription = null,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("复制清单")
                    }
                }
                val fb = feedback
                if (!fb.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        fb,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            item(key = "features-search") {
                V20SearchField(
                    value = query,
                    onValueChange = { query = it},
                    label = "搜功能",
                    placeholder = "比如：收藏、限速、小部件、备份",
                )
            }
            item(key = "features-groups") {
                V20ChipRow(groups, group) { group = it}
            }
            if (shown.isEmpty()) {
                item(key = "features-empty") {
                    EmptyState(
                        icon = Icons.Filled.SearchOff,
                        title = "没找到这个功能",
                        subtitle = "换个说法搜搜看，或者去帮助中心" +
                        "按问题找答案。",
                        actionLabel = "去帮助中心",
                        onAction = {
                            runV20Action(
                            V20Action.HELP, state, onPage,
                            onOpenTab, onCompare, onCategoryDepth,
                        )
                        },
                    )
                }
            }
            for (groupName in groups) {
                val inGroup = shown.filter { it.group == groupName}
                if (inGroup.isEmpty()) continue
                item(key = "features-group-$groupName") {
                    SectionTitle("$groupName（${inGroup.size}）")
                }
                items(
                    inGroup,
                    key = { "feature-" + it.group + "-" + it.title},
                ) { item ->
                    val action = item.action
                    Card(
                        onClick = {
                            if (action!= null) {
                                runV20Action(
                                action, state, onPage, onOpenTab,
                                onCompare, onCategoryDepth,
                            )
                            }
                        },
                        enabled = action!= null,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme
                        .surfaceContainerLow,
                        disabledContainerColor = MaterialTheme
                        .colorScheme.surfaceContainerLow,
                        disabledContentColor = MaterialTheme
                        .colorScheme.onSurface,
                    ),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth()
                            .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.size(44.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    item.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme
                                    .primary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.title,
                                    style = MaterialTheme.typography
                                    .titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    item.description,
                                    style = MaterialTheme.typography
                                    .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "入口：" + item.entry,
                                    style = MaterialTheme.typography
                                    .bodySmall,
                                    color = MaterialTheme.colorScheme
                                    .primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            if (action!= null) {
                                Icon(
                                    Icons.AutoMirrored.Filled
                                    .KeyboardArrowRight,
                                    contentDescription = "打开" + item.title,
                                    tint = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            item(key = "features-footer") {
                Spacer(Modifier.height(6.dp))
                Text(
                    "清单按当前版本实际功能核对：写了的都能用，" +
                    "没写的就是还没做。目录里现在共 " +
                    "${state.apps.size} 个 App，" +
                    "规模与资料齐不齐看目录覆盖报告。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        runV20Action(
                        V20Action.COVERAGE, state, onPage,
                        onOpenTab, onCompare, onCategoryDepth,
                    )
                    },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        Icons.Filled.Dataset,
                        contentDescription = null,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("看目录覆盖报告")
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
