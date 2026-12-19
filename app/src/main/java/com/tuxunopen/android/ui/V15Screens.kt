@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tuxunopen.android.data.BatchItemStatus
import com.tuxunopen.android.data.BatchOperation
import com.tuxunopen.android.data.BatchSelectionStore
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.IconPreloader
import com.tuxunopen.android.data.ImagePreloadPolicy
import com.tuxunopen.android.data.InboxKind
import com.tuxunopen.android.data.InstalledInfo
import com.tuxunopen.android.data.InstalledListExport
import com.tuxunopen.android.data.StorageManager
import com.tuxunopen.android.data.compareVersions
import com.tuxunopen.android.data.formatAge
import com.tuxunopen.android.data.formatDate
import com.tuxunopen.android.data.formatDateTime
import com.tuxunopen.android.data.formatSize
import com.tuxunopen.android.data.hasUpdate
import com.tuxunopen.android.data.imagePreloadCountPresets

/**
 * v1.5.0 screens and cards: batch management for installed
 * apps, the unified notification inbox, detail-page permission
 * risk reading / version comparison / size composition, and
 * the image-preload performance settings. Batch selection and
 * operation state, the inbox, the installed-list export and
 * the preload policy all live in the data layer
 * (BatchSelectionStore / BatchOperationStore /
 * NotificationInboxStore / InstalledListExport /
 * IconPreloader); this file only renders and wires them.
 * Every page scrolls to the bottom, long text wraps, and
 * every control acts on real state.
 */

// ---------------------------------------------------------------------
// Permission risk reading (detail page)
// ---------------------------------------------------------------------

enum class PermissionRisk(val label: String) {
    HIGH("高风险"),
    MEDIUM("中风险"),
    LOW("低风险"),
}

data class PermissionRiskItem(
    val permission: String,
    val plainName: String,
    val risk: PermissionRisk,
    val why: String,
)

data class PermissionRiskReport(
    val items: List<PermissionRiskItem>,
    val verdict: String,
    val combos: List<String>,
) {
    // Slim (v6.9.0): each count getter rescanned the items;
    // one lazy pass now serves all three, numbers unchanged.
    private val counts: IntArray by lazy {
        val out = IntArray(3)
        for (item in items) out[item.risk.ordinal]++
        out
    }
    val highCount: Int get() = counts[PermissionRisk.HIGH.ordinal]
    val mediumCount: Int get() = counts[PermissionRisk.MEDIUM.ordinal]
    val lowCount: Int get() = counts[PermissionRisk.LOW.ordinal]
}

/**
 * Plain-language risk reading over raw permission names
 * (already stripped of the "android.permission." prefix).
 * Unknown permissions are listed as medium with their raw
 * name: unknown is never dressed up as safe.
 */
fun permissionRiskReport(raw: List<String>): PermissionRiskReport {
    val table = mapOf(
        "ACCESS_BACKGROUND_LOCATION" to Triple(
            "后台位置", PermissionRisk.HIGH,
            "关掉 App 也能一直定位你，这是最值得警惕的一项。" +
                "除非它就是导航/找手机类功能，否则建议拒绝。",
        ),
        "ACCESS_FINE_LOCATION" to Triple(
            "精确位置", PermissionRisk.HIGH,
            "能定位到街道门牌。地图、天气、外卖需要；" +
                "和位置无关的小工具要这个就不对劲。",
        ),
        "RECORD_AUDIO" to Triple(
            "麦克风录音", PermissionRisk.HIGH,
            "能打开麦克风听声音。语音、通话、录音功能需要；" +
                "系统会在真正用时再问你一次。",
        ),
        "CAMERA" to Triple(
            "相机", PermissionRisk.HIGH,
            "能打开相机拍照录像。扫码、拍照类功能需要；" +
                "系统会在真正用时再问你一次。",
        ),
        "READ_SMS" to Triple(
            "读短信", PermissionRisk.HIGH,
            "能读你的短信，包括验证码。除了短信类 App，" +
                "几乎没有正当理由要这个。",
        ),
        "SEND_SMS" to Triple(
            "发短信", PermissionRisk.HIGH,
            "能替你发短信，可能产生费用。除了短信类 App，" +
                "几乎没有正当理由要这个。",
        ),
        "READ_CONTACTS" to Triple(
            "读通讯录", PermissionRisk.HIGH,
            "能读你全部联系人的姓名和号码。聊天、拨号类" +
                "功能可能需要，其他 App 要这个要想清楚。",
        ),
        "WRITE_CONTACTS" to Triple(
            "改通讯录", PermissionRisk.HIGH,
            "能修改甚至删除你的联系人。能不用就别给。",
        ),
        "MANAGE_EXTERNAL_STORAGE" to Triple(
            "管理全部文件", PermissionRisk.HIGH,
            "能读删手机里几乎所有文件。文件管理器需要；" +
                "普通 App 要这个权限过大。",
        ),
        "REQUEST_INSTALL_PACKAGES" to Triple(
            "安装应用", PermissionRisk.HIGH,
            "能往手机里装别的 App。应用商店、文件管理器" +
                "需要；来源不明时最危险。",
        ),
        "SYSTEM_ALERT_WINDOW" to Triple(
            "悬浮窗", PermissionRisk.HIGH,
            "能在别的 App 上面盖一层窗口，可能遮挡或冒充" +
                "界面骗你点。翻译、录屏类功能才常见。",
        ),
        "QUERY_ALL_PACKAGES" to Triple(
            "查看已装应用", PermissionRisk.MEDIUM,
            "能看到你装了哪些 App，可能被用来画像。" +
                "商店、启动器类功能需要。",
        ),
        "ACCESS_COARSE_LOCATION" to Triple(
            "大概位置", PermissionRisk.MEDIUM,
            "只能知道城市范围，比精确位置温和。" +
                "天气、本地资讯类功能常见。",
        ),
        "READ_EXTERNAL_STORAGE" to Triple(
            "读文件", PermissionRisk.MEDIUM,
            "能读手机里的文件。看图、听歌、读文档类" +
                "功能需要。",
        ),
        "WRITE_EXTERNAL_STORAGE" to Triple(
            "写文件", PermissionRisk.MEDIUM,
            "能往手机里写文件。下载、导出类功能需要。",
        ),
        "READ_MEDIA_IMAGES" to Triple(
            "读相册图片", PermissionRisk.MEDIUM,
            "能读相册里的全部图片。选图、修图类功能需要。",
        ),
        "READ_MEDIA_VIDEO" to Triple(
            "读相册视频", PermissionRisk.MEDIUM,
            "能读相册里的全部视频。播放、剪辑类功能需要。",
        ),
        "READ_MEDIA_AUDIO" to Triple(
            "读音乐文件", PermissionRisk.MEDIUM,
            "能读手机里的音乐文件。播放器类功能需要。",
        ),
        "READ_PHONE_STATE" to Triple(
            "看电话状态", PermissionRisk.MEDIUM,
            "能知道来电状态和部分设备信息。通话相关" +
                "功能可能需要。",
        ),
        "CALL_PHONE" to Triple(
            "打电话", PermissionRisk.MEDIUM,
            "能直接拨出电话，可能产生费用。拨号类功能需要。",
        ),
        "BODY_SENSORS" to Triple(
            "身体传感器", PermissionRisk.MEDIUM,
            "能读心率等身体数据。运动健康类功能需要。",
        ),
        "RECEIVE_BOOT_COMPLETED" to Triple(
            "开机自启", PermissionRisk.MEDIUM,
            "开机后自己启动。提醒、同步类功能需要；" +
                "太多 App 自启会拖慢开机。",
        ),
        "SCHEDULE_EXACT_ALARM" to Triple(
            "精确闹钟", PermissionRisk.LOW,
            "能在准确时间提醒你。闹钟、日程类功能需要。",
        ),
        "USE_EXACT_ALARM" to Triple(
            "精确闹钟", PermissionRisk.LOW,
            "能在准确时间提醒你。闹钟、日程类功能需要。",
        ),
        "POST_NOTIFICATIONS" to Triple(
            "发通知", PermissionRisk.LOW,
            "能给你发通知。关掉它不影响 App 本身使用。",
        ),
        "INTERNET" to Triple(
            "上网", PermissionRisk.LOW,
            "能上网。绝大多数 App 都需要；完全离线的" +
                "小工具没有它反而更让人放心。",
        ),
        "ACCESS_NETWORK_STATE" to Triple(
            "看网络状态", PermissionRisk.LOW,
            "能看当前连的是 Wi-Fi 还是流量，很常见。",
        ),
        "ACCESS_WIFI_STATE" to Triple(
            "看 Wi-Fi 状态", PermissionRisk.LOW,
            "能看 Wi-Fi 连接状态，很常见。",
        ),
        "VIBRATE" to Triple(
            "震动", PermissionRisk.LOW,
            "能让手机震一下，几乎无害。",
        ),
        "WAKE_LOCK" to Triple(
            "保持唤醒", PermissionRisk.LOW,
            "能让手机暂时不休眠。下载、播放类功能需要；" +
                "滥用会费电。",
        ),
        "FOREGROUND_SERVICE" to Triple(
            "前台服务", PermissionRisk.LOW,
            "能在后台持续干活并显示一条通知。" +
                "播放、下载类功能需要。",
        ),
        "FLASHLIGHT" to Triple(
            "手电筒", PermissionRisk.LOW,
            "能开关闪光灯当手电筒，几乎无害。",
        ),
        "USE_BIOMETRIC" to Triple(
            "指纹/人脸解锁", PermissionRisk.LOW,
            "能调用系统指纹/人脸验证。你的生物信息" +
                "只在系统里比对，App 拿不到。",
        ),
        "USE_FINGERPRINT" to Triple(
            "指纹解锁", PermissionRisk.LOW,
            "能调用系统指纹验证。指纹只在系统里比对，" +
                "App 拿不到。",
        ),
        "NFC" to Triple(
            "NFC 近场通信", PermissionRisk.LOW,
            "能读写 NFC 标签。刷卡、门禁类功能需要。",
        ),
        "BLUETOOTH" to Triple(
            "蓝牙", PermissionRisk.LOW,
            "能使用蓝牙。连接耳机、手环类功能需要。",
        ),
        "BLUETOOTH_CONNECT" to Triple(
            "连接蓝牙设备", PermissionRisk.LOW,
            "能连接已配对的蓝牙设备，很常见。",
        ),
        "BLUETOOTH_SCAN" to Triple(
            "扫描蓝牙设备", PermissionRisk.MEDIUM,
            "能扫描周围的蓝牙设备，扫描结果可能被用来" +
                "推断位置。找设备类功能需要。",
        ),
        "READ_CALENDAR" to Triple(
            "读日历", PermissionRisk.MEDIUM,
            "能读你的全部日程。日历、提醒类功能需要。",
        ),
        "WRITE_CALENDAR" to Triple(
            "改日历", PermissionRisk.MEDIUM,
            "能新增或修改日程。日历类功能需要。",
        ),
        "ACTIVITY_RECOGNITION" to Triple(
            "识别运动状态", PermissionRisk.MEDIUM,
            "能判断你在走路、跑步还是坐车。运动健康类" +
                "功能需要。",
        ),
    )
    val names = raw.distinct().sorted()
    val items = names.map { name ->
        val hit = table[name]
        if (hit != null) {
            PermissionRiskItem(name, hit.first, hit.second, hit.third)
        } else {
            PermissionRiskItem(
                name, name, PermissionRisk.MEDIUM,
                "目录里没有这项权限的大白话说明，先按中风险看。" +
                    "名字里带 LOCATION、SMS、CONTACTS、CAMERA、" +
                    "AUDIO 这类词的，尤其要留意。",
            )
        }
    }.sortedWith(
        compareBy<PermissionRiskItem> { it.risk.ordinal }
            .thenBy { it.plainName },
    )
    val nameSet = names.toSet()
    val combos = mutableListOf<String>()
    if ("ACCESS_BACKGROUND_LOCATION" in nameSet &&
        "INTERNET" in nameSet
    ) {
        combos += "后台位置 + 上网：关掉 App 也能把你的位置" +
            "传出去。除非它就是找手机/轨迹记录类功能，" +
            "否则强烈建议拒绝后台位置。"
    }
    if ("READ_CONTACTS" in nameSet && "READ_SMS" in nameSet) {
        combos += "通讯录 + 短信：能同时拿到联系人和短信内容，" +
            "这是最敏感的组合之一。不是通讯类 App 就别装。"
    }
    if ("CAMERA" in nameSet && "RECORD_AUDIO" in nameSet &&
        "ACCESS_FINE_LOCATION" in nameSet
    ) {
        combos += "相机 + 麦克风 + 精确位置：能拍、能听、" +
            "还知道你在哪。视频通话类功能说得通，" +
            "其他功能要这个组合不对劲。"
    }
    if ("REQUEST_INSTALL_PACKAGES" in nameSet &&
        "SYSTEM_ALERT_WINDOW" in nameSet
    ) {
        combos += "安装应用 + 悬浮窗：既能装别的 App，" +
            "又能在界面上盖窗口。不是商店/工具类 App " +
            "就非常可疑。"
    }
    if ("MANAGE_EXTERNAL_STORAGE" in nameSet &&
        "INTERNET" in nameSet
    ) {
        combos += "全部文件 + 上网：能读手机里几乎所有文件" +
            "并传出去。文件管理器说得通，其他 App 要想清楚。"
    }
    val verdict = when {
        items.isEmpty() ->
            "没有声明任何权限，权限这块很干净。"
        items.any { it.risk == PermissionRisk.HIGH } ->
            "有高风险权限。先想想这个 App 的功能到底需不" +
                "需要它：需要就装，敏感权限系统会再问你一次；" +
                "对不上就别装，或者装了在系统设置里关掉。"
        items.any { it.risk == PermissionRisk.MEDIUM } ->
            "没有高风险权限，有几项中风险的。" +
                "和功能对得上就可以放心装。"
        else ->
            "权限都很温和，没有敏感项，可以放心装。"
    }
    return PermissionRiskReport(items, verdict, combos)
}

@Composable
fun PermissionRiskCard(app: CatalogApp, installed: InstalledInfo?) {
    val fromInstalled = installed != null
    val raw = installed?.permissions ?: app.permissions
    SectionTitle("权限风险解读")
    GroupCard {
        Column(modifier = Modifier.padding(18.dp)) {
            if (raw.isEmpty()) {
                Text(
                    if (fromInstalled) {
                        "你手机里这个版本没有声明任何权限，" +
                            "权限这块很干净，不用担心。"
                    } else {
                        "还没装，目录里也没有这个 App 的权限" +
                            "清单，暂时没法解读。装好之后回到" +
                            "这一页，这里会按你手机里真实声明" +
                            "的权限逐项解读。安装时系统也会" +
                            "逐项让你确认，敏感权限可以拒绝。"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                return@Column
            }
            val report = remember(app.id, raw) {
                permissionRiskReport(raw)
            }
            Text(
                (if (fromInstalled) {
                    "按你手机里已装版本真实声明的权限解读："
                } else {
                    "按目录从官方来源拿到的权限清单解读，" +
                        "装好后会换成你手机里的真实清单："
                }) +
                    "共 ${report.items.size} 项，" +
                    "高风险 ${report.highCount} 项、" +
                    "中风险 ${report.mediumCount} 项、" +
                    "低风险 ${report.lowCount} 项。",
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (report.highCount > 0) {
                    Badge(
                        containerColor = MaterialTheme.colorScheme
                            .errorContainer,
                        contentColor = MaterialTheme.colorScheme
                            .onErrorContainer,
                    ) { Text("高风险 ${report.highCount}") }
                }
                if (report.mediumCount > 0) {
                    Badge(
                        containerColor = MaterialTheme.colorScheme
                            .tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme
                            .onTertiaryContainer,
                    ) { Text("中风险 ${report.mediumCount}") }
                }
                if (report.lowCount > 0) {
                    Badge(
                        containerColor = MaterialTheme.colorScheme
                            .secondaryContainer,
                        contentColor = MaterialTheme.colorScheme
                            .onSecondaryContainer,
                    ) { Text("低风险 ${report.lowCount}") }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                report.verdict,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            for (combo in report.combos) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        combo,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            var expanded by remember(app.id) {
                mutableStateOf(false)
            }
            // Slim (v6.16.0): filtered on every
            // recomposition; remember it.
            val shown = remember(report, expanded) {
                if (expanded) {
                    report.items
                } else {
                    report.items.filter {
                        it.risk != PermissionRisk.LOW
                    }.ifEmpty { report.items.take(3) }
                }
            }
            for (item in shown) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        when (item.risk) {
                            PermissionRisk.HIGH ->
                                Icons.Filled.ErrorOutline
                            PermissionRisk.MEDIUM -> Icons.Filled.Info
                            PermissionRisk.LOW ->
                                Icons.Filled.CheckCircle
                        },
                        contentDescription = null,
                        tint = when (item.risk) {
                            PermissionRisk.HIGH ->
                                MaterialTheme.colorScheme.error
                            PermissionRisk.MEDIUM ->
                                MaterialTheme.colorScheme.tertiary
                            PermissionRisk.LOW ->
                                MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        item.plainName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    Badge(
                        containerColor = when (item.risk) {
                            PermissionRisk.HIGH -> MaterialTheme
                                .colorScheme.errorContainer
                            PermissionRisk.MEDIUM -> MaterialTheme
                                .colorScheme.tertiaryContainer
                            PermissionRisk.LOW -> MaterialTheme
                                .colorScheme.secondaryContainer
                        },
                        contentColor = when (item.risk) {
                            PermissionRisk.HIGH -> MaterialTheme
                                .colorScheme.onErrorContainer
                            PermissionRisk.MEDIUM -> MaterialTheme
                                .colorScheme.onTertiaryContainer
                            PermissionRisk.LOW -> MaterialTheme
                                .colorScheme.onSecondaryContainer
                        },
                    ) { Text(item.risk.label) }
                }
                Text(
                    item.why,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme
                        .onSurfaceVariant,
                    modifier = Modifier.padding(start = 28.dp),
                )
            }
            if (report.items.size > shown.size || expanded) {
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = {
                        expanded = !expanded
                        Haptics.tick()
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(
                        if (expanded) {
                            "收起低风险权限"
                        } else {
                            "展开全部 ${report.items.size} 项权限"
                        },
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// Version comparison + size composition (detail page)
// ---------------------------------------------------------------------

private data class VersionChoice(
    val label: String,
    val version: String,
    val publishedAt: String?,
    val apkSize: Long,
    val notes: String,
)

@Composable
fun VersionCompareCard(app: CatalogApp, installed: InstalledInfo?) {
    val choices = remember(app.id, installed?.versionName) {
        val list = mutableListOf<VersionChoice>()
        list += VersionChoice(
            label = "目录最新版",
            version = app.versionName,
            publishedAt = app.publishedAt,
            apkSize = app.apkSize,
            notes = app.releaseNotes,
        )
        if (installed != null) {
            list += VersionChoice(
                label = "你手机里的",
                version = installed.versionName ?: "未知版本",
                publishedAt = null,
                apkSize = installed.apkBytes,
                notes = "",
            )
        }
        for (entry in app.history) {
            if (entry.version == app.versionName ||
                entry.version == app.version
            ) {
                continue
            }
            list += VersionChoice(
                label = "历史版",
                version = entry.version,
                publishedAt = entry.publishedAt,
                apkSize = entry.apkSize,
                notes = entry.notes,
            )
        }
        list.distinctBy { it.label + "@" + it.version }
    }
    SectionTitle("版本对比")
    GroupCard {
        Column(modifier = Modifier.padding(18.dp)) {
            if (choices.size < 2) {
                Text(
                    "目录里只有最新版 ${app.versionName} 的" +
                        "信息，还没有可对比的旧版本。" +
                        "等作者发新版、目录记下历史之后，" +
                        "这里就能把两个版本并排比大小和" +
                        "更新说明。",
                    style = MaterialTheme.typography.bodyMedium,
                )
                return@Column
            }
            var leftIndex by remember(app.id) {
                mutableStateOf(0)
            }
            var rightIndex by remember(app.id) {
                mutableStateOf(1)
            }
            val left = choices[leftIndex.coerceIn(choices.indices)]
            val right = choices[rightIndex.coerceIn(choices.indices)]
            Text(
                "挑两个版本并排比：左边和右边各选一个，" +
                    "下面会算出谁新、体积差多少。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "左边",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for ((index, choice) in choices.withIndex()) {
                    FilterChip(
                        selected = leftIndex == index,
                        onClick = {
                            leftIndex = index
                            Haptics.tick()
                        },
                        label = {
                            Text(
                                choice.label + " " + choice.version,
                            )
                        },
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "右边",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for ((index, choice) in choices.withIndex()) {
                    FilterChip(
                        selected = rightIndex == index,
                        onClick = {
                            rightIndex = index
                            Haptics.tick()
                        },
                        label = {
                            Text(
                                choice.label + " " + choice.version,
                            )
                        },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            AnimatedContent(
                targetState = left.label + left.version +
                    "|" + right.label + right.version,
                label = "version-compare",
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            ) {
                Column {
                    CompareRow(
                        "版本",
                        left.version,
                        right.version,
                    )
                    CompareRow(
                        "发布时间",
                        if (left.publishedAt != null) {
                            formatDate(left.publishedAt) +
                                " · " + formatAge(left.publishedAt)
                        } else {
                            "目录没记"
                        },
                        if (right.publishedAt != null) {
                            formatDate(right.publishedAt) +
                                " · " + formatAge(right.publishedAt)
                        } else {
                            "目录没记"
                        },
                    )
                    CompareRow(
                        "安装包大小",
                        formatSize(left.apkSize),
                        formatSize(right.apkSize),
                    )
                    val cmp = compareVersions(
                        left.version, right.version,
                    )
                    val sizeNote = if (
                        left.apkSize > 0 && right.apkSize > 0 &&
                        left.apkSize != right.apkSize
                    ) {
                        val diff = kotlin.math.abs(
                            left.apkSize - right.apkSize,
                        )
                        val bigger = if (left.apkSize > right.apkSize) {
                            "左边"
                        } else {
                            "右边"
                        }
                        bigger + "的安装包大 " + formatSize(diff) + "。"
                    } else if (left.apkSize > 0 &&
                        left.apkSize == right.apkSize
                    ) {
                        "两个版本安装包一样大。"
                    } else {
                        "有一边大小未知，算不出差多少。"
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        when {
                            cmp > 0 ->
                                "左边的 ${left.version} 更新。" +
                                    sizeNote
                            cmp < 0 ->
                                "右边的 ${right.version} 更新。" +
                                    sizeNote
                            else ->
                                "两个版本一样新。" + sizeNote
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    val leftNotes = cleanReleaseNotes(left.notes)
                        .take(400)
                    val rightNotes = cleanReleaseNotes(right.notes)
                        .take(400)
                    if (leftNotes.isNotBlank() ||
                        rightNotes.isNotBlank()
                    ) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "更新说明",
                            style = MaterialTheme.typography
                                .titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (leftNotes.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "左边 ${left.version}：$leftNotes",
                                style = MaterialTheme.typography
                                    .bodySmall,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                        if (rightNotes.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "右边 ${right.version}：$rightNotes",
                                style = MaterialTheme.typography
                                    .bodySmall,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareRow(label: String, left: String, right: String) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            // widthIn, not fixed 84dp (v3.0.0 squeeze audit):
            // long labels wrap instead of squeezing the values.
            modifier = Modifier.widthIn(min = 72.dp, max = 110.dp),
        )
        Text(
            left,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        Text(
            right,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun SizeCompositionCard(
    state: StoreState,
    app: CatalogApp,
    installed: InstalledInfo?,
) {
    val context = LocalContext.current
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    val cached = remember(app.id, state.downloads[app.id]) {
        OfflinePackages.list(context, listOf(app))
            .filter { it.app?.id == app.id }
    }
    // Slim (v6.16.0): remembered; number unchanged.
    val cachedBytes = remember(cached) {
        cached.sumOf { it.sizeBytes }
    }
    val iconBytes = remember(app.id, app.iconUrl) {
        val url = app.iconUrl
        if (url != null && IconPreloader.isCached(context, url)) {
            IconPreloader.cacheFile(context, url).length()
        } else {
            0L
        }
    }
    val rows = mutableListOf<Triple<String, Long, String>>()
    if (app.apkSize > 0) {
        rows += Triple(
            "目录里的安装包", app.apkSize,
            "从官方渠道下载时要下的大小",
        )
    }
    if (installed != null && installed.apkBytes > 0) {
        rows += Triple(
            "你手机里已装的安装包", installed.apkBytes,
            "只算安装包本身，不含这个 App 的数据和缓存",
        )
    }
    if (cachedBytes > 0) {
        rows += Triple(
            "商店缓存的安装包", cachedBytes,
            "下好留着的 ${cached.size} 个包，" +
                "在「我的 → 离线安装包」能删",
        )
    }
    if (iconBytes > 0) {
        rows += Triple(
            "图标缓存", iconBytes,
            "列表里显示的图标，删了会自动重新拉",
        )
    }
    SectionTitle("体积构成")
    GroupCard {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Scale,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "这个 App 占多少地方",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(8.dp))
            if (rows.isEmpty()) {
                Text(
                    "目录里没有这个 App 的大小信息，" +
                        "手机里也没装，暂时算不出体积构成。",
                    style = MaterialTheme.typography.bodyMedium,
                )
                return@Column
            }
            val maxBytes = rows.maxOf { it.second }
                .coerceAtLeast(1L)
            for ((label, bytes, note) in rows) {
                val share = bytes.toFloat() / maxBytes
                val animated by animateFloatAsState(
                    targetValue = share,
                    label = "size-" + app.id + label,
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        formatSize(bytes),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { animated },
                    modifier = Modifier.fillMaxWidth()
                        .height(8.dp)
                        .clip(MaterialTheme.shapes.extraSmall),
                )
                Text(
                    note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme
                        .onSurfaceVariant,
                )
            }
            if (installed != null && app.apkSize > 0 &&
                installed.apkBytes > 0 &&
                app.apkSize != installed.apkBytes
            ) {
                Spacer(Modifier.height(10.dp))
                Text(
                    if (app.apkSize > installed.apkBytes) {
                        "更新到目录最新版，安装包会大 " +
                            formatSize(
                                app.apkSize - installed.apkBytes,
                            ) + "。"
                    } else {
                        "更新到目录最新版，安装包反而小 " +
                            formatSize(
                                installed.apkBytes - app.apkSize,
                            ) + "。"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "这里只算商店能看见的安装包和缓存，" +
                    "App 自己存的数据（聊天记录、下载内容等）" +
                    "不在这里面，去系统设置的应用信息里能看全。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---------------------------------------------------------------------
// Batch management: update / uninstall / export installed apps
// ---------------------------------------------------------------------

@Composable
fun BatchManageScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    val context = LocalContext.current
    val clipboard = androidx.compose.ui.platform
        .LocalClipboardManager.current
    var filter by remember { mutableStateOf("全部") }
    var feedback by remember { mutableStateOf<String?>(null) }
    var showUpdateConfirm by remember { mutableStateOf(false) }
    var showUninstallConfirm by remember { mutableStateOf(false) }
    var showExport by remember { mutableStateOf(false) }
    // Slim (v6.14.0): operation progress rows scanned the
    // whole catalog per id on every progress tick.
    val appsById = remember(state.apps) {
        state.apps.associateBy { it.id }
    }

    // Slim (v5.5.0): filter+sort re-ran over the whole
    // catalog on every recomposition; cache it. The list
    // defaults to first 15; select-all still covers all.
    var showAllBatch by remember(filter) {
        mutableStateOf(false)
    }
    val installedApps = remember(
        state.apps, state.installedTick,
    ) {
        state.apps.filter {
            state.installed(it) != null
        // Slim (v6.12.0): lowercase precomputed once
        // instead of per comparison; order unchanged.
        }.map { it.name.lowercase() to it }
            .sortedBy { it.first }
            .map { it.second }
    }
    val installedById = remember(installedApps) {
        installedApps.associateWith {
            state.installed(it)!!
        }
    }
    // Slim (v6.6.0): updatable() used to look installed()
    // up again on every call, and the visible / selected /
    // selected-updatable filters plus the summary count
    // re-ran uncached on every recomposition. One
    // remembered updatable id set (from the already-cached
    // installed table) and one remembered partition pass
    // now serve all of them; order and wording unchanged.
    val updatableIds = remember(installedById) {
        val ids = HashSet<String>()
        for ((app, info) in installedById) {
            if (!app.isExternal && hasUpdate(app, info)) {
                ids.add(app.id)
            }
        }
        ids
    }
    fun updatable(app: CatalogApp): Boolean =
        app.id in updatableIds
    val batchLists = remember(
        installedApps, updatableIds, filter,
        state.batchSelection,
    ) {
        val visible = mutableListOf<CatalogApp>()
        val selected = mutableListOf<CatalogApp>()
        val selectedUpdatable = mutableListOf<CatalogApp>()
        for (app in installedApps) {
            val canUpdate = app.id in updatableIds
            val shown = when (filter) {
                "有更新" -> canUpdate
                "已最新" -> !canUpdate
                else -> true
            }
            if (shown) visible.add(app)
            if (app.id in state.batchSelection) {
                selected.add(app)
                if (canUpdate) selectedUpdatable.add(app)
            }
        }
        Triple(visible, selected, selectedUpdatable)
    }
    val visible = batchLists.first
    val selected = batchLists.second
    val selectedUpdatable = batchLists.third
    val operation = state.batchOperation

    // Drop stale picks (uninstalled / left the catalog) once,
    // so the persisted selection never points at ghosts.
    LaunchedEffect(installedApps.size) {
        val pruned = BatchSelectionStore.prune(
            context, installedApps.map { it.id }.toSet(),
        )
        if (pruned > 0) state.refreshBatch()
    }

    // Batch uninstall queue: Android confirms one app at a
    // time; each return records done/skipped from reality
    // (still installed = the user cancelled that one) and
    // launches the next.
    var uninstallQueue by remember {
        mutableStateOf<List<CatalogApp>>(emptyList())
    }
    var uninstallLauncher:
        androidx.activity.result.ActivityResultLauncher<Intent>? =
        null
    uninstallLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        val finished = uninstallQueue.firstOrNull()
        val rest = uninstallQueue.drop(1)
        uninstallQueue = rest
        state.refreshInstalled()
        if (finished != null) {
            val stillThere = state.installed(finished) != null
            state.markBatchStatus(
                finished.id,
                if (stillThere) {
                    BatchItemStatus.SKIPPED
                } else {
                    BatchItemStatus.DONE
                },
            )
        }
        val next = rest.firstOrNull()
        if (next != null) {
            state.markBatchStatus(
                next.id, BatchItemStatus.RUNNING,
            )
            try {
                val intent = uninstallIntentOrNull(next.packageName)
                    ?: throw IllegalStateException("bad package")
                uninstallLauncher?.launch(intent)
            } catch (_: Exception) {
                state.markBatchStatus(
                    next.id, BatchItemStatus.FAILED,
                )
                uninstallQueue = emptyList()
                feedback = "调不起系统卸载界面，批量卸载停下了。" +
                    "剩下的可以逐个在已装清单里卸。"
            }
        } else if (finished != null) {
            feedback = "批量卸载处理完了。结果记在上面的" +
                "操作记录里，跳过的就是你在系统界面取消的。"
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubTopBar("批量管理", onBack)
        if (installedApps.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.Apps,
                title = "还没装目录里的 App",
                subtitle = "装了之后能在这里批量更新、" +
                    "批量卸载，或者导出一份已装清单。",
            )
            return@Column
        }
        ScrollbarLazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "batch-summary") {
                GroupCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            "已装 ${installedApps.size} 个，" +
                                "其中 ${updatableIds.size} 个有新版。" +
                                "已勾选 ${selected.size} 个" +
                                if (selectedUpdatable.isNotEmpty()) {
                                    "，里面 ${selectedUpdatable.size} 个能更新。"
                                } else {
                                    "。"
                                },
                            style = MaterialTheme.typography
                                .titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "勾选会记住，离开这一页也不会丢。" +
                                "批量更新走商店下载队列逐个下、" +
                                "校验好等你点安装；批量卸载" +
                                "系统会逐个弹确认；导出清单" +
                                "可以分享或复制成文本/JSON。",
                            style = MaterialTheme.typography
                                .bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement =
                                Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            for (name in listOf(
                                "全部", "有更新", "已最新",
                            )) {
                                FilterChip(
                                    selected = filter == name,
                                    onClick = {
                                        filter = name
                                        Haptics.tick()
                                    },
                                    label = { Text(name) },
                                )
                            }
                            FilterChip(
                                selected = false,
                                onClick = {
                                    state.selectBatchAll(
                                        visible.map { it.id },
                                    )
                                    feedback = "已全选当前" +
                                        "列表的 ${visible.size} 个。"
                                },
                                label = { Text("全选当前列表") },
                            )
                            FilterChip(
                                selected = false,
                                onClick = {
                                    state.invertBatchSelection(
                                        visible.map { it.id },
                                    )
                                    feedback = "已反选当前列表。"
                                },
                                label = { Text("反选") },
                            )
                            if (selected.isNotEmpty()) {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        state.clearBatchSelection()
                                        feedback = "勾选已清空。"
                                    },
                                    label = { Text("清空勾选") },
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement =
                                Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    showUpdateConfirm = true
                                },
                                enabled =
                                    selectedUpdatable.isNotEmpty(),
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Icon(
                                    Icons.Filled.SystemUpdate,
                                    contentDescription = null,
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "批量更新（" +
                                        selectedUpdatable.size + "）",
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    showUninstallConfirm = true
                                },
                                enabled = selected.isNotEmpty(),
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = null,
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "批量卸载（" +
                                        selected.size + "）",
                                )
                            }
                            OutlinedButton(
                                onClick = { showExport = true },
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Icon(
                                    Icons.Filled.Share,
                                    contentDescription = null,
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("导出清单")
                            }
                        }
                        AnimatedVisibility(

                            visible = feedback != null,
enter = androidx.compose.animation.fadeIn(),
exit = androidx.compose.animation.fadeOut(),
) {
                            Text(
                                feedback ?: "",
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme
                                    .primary,
                                modifier = Modifier
                                    .padding(top = 10.dp),
                            )
                        }
                    }
                }
            }
            if (operation != null) {
                item(key = "batch-operation") {
                    GroupCard {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                verticalAlignment =
                                    Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Filled.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme
                                        .primary,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "最近一次批量操作",
                                    style = MaterialTheme.typography
                                        .titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    formatDateTime(
                                        operation.startedAtMillis,
                                    ),
                                    style = MaterialTheme.typography
                                        .bodySmall,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                operation.summaryText(),
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(Modifier.height(8.dp))
                            val progress by animateFloatAsState(
                                targetValue =
                                    operation.progressPercent /
                                        100f,
                                label = "batch-progress",
                            )
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth()
                                    .height(8.dp)
                                    .clip(
                                        MaterialTheme.shapes
                                            .extraSmall,
                                    ),
                            )
                            for (id in operation.appIds) {
                                val app = appsById[id]
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    verticalAlignment =
                                        Alignment.CenterVertically,
                                ) {
                                    Text(
                                        app?.name ?: id,
                                        style = MaterialTheme
                                            .typography.bodyMedium,
                                        modifier = Modifier
                                            .weight(1f),
                                    )
                                    Badge(
                                        containerColor = when (
                                            operation.statusOf(id)
                                        ) {
                                            BatchItemStatus.DONE ->
                                                MaterialTheme
                                                    .colorScheme
                                                    .secondaryContainer
                                            BatchItemStatus.FAILED ->
                                                MaterialTheme
                                                    .colorScheme
                                                    .errorContainer
                                            BatchItemStatus.RUNNING ->
                                                MaterialTheme
                                                    .colorScheme
                                                    .primaryContainer
                                            else -> MaterialTheme
                                                .colorScheme
                                                .surfaceContainerHigh
                                        },
                                        contentColor = when (
                                            operation.statusOf(id)
                                        ) {
                                            BatchItemStatus.DONE ->
                                                MaterialTheme
                                                    .colorScheme
                                                    .onSecondaryContainer
                                            BatchItemStatus.FAILED ->
                                                MaterialTheme
                                                    .colorScheme
                                                    .onErrorContainer
                                            BatchItemStatus.RUNNING ->
                                                MaterialTheme
                                                    .colorScheme
                                                    .onPrimaryContainer
                                            else -> MaterialTheme
                                                .colorScheme
                                                .onSurfaceVariant
                                        },
                                    ) {
                                        Text(
                                            operation.statusOf(id)
                                                .label,
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement =
                                    Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (!operation.isFinished &&
                                    operation.operation ==
                                    BatchOperation.UPDATE
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val remaining =
                                                operation
                                                    .remainingIds
                                                    .mapNotNull { id ->
                                                        // Slim
                                                        // (v6.16.0):
                                                        // remembered
                                                        // id index
                                                        // instead of
                                                        // a catalog
                                                        // scan per id.
                                                        appsById[id]
                                                    }
                                                    .filter {
                                                        updatable(it)
                                                    }
                                            state
                                                .retryBatchUnfinished()
                                            for (app in remaining) {
                                                state.download(app)
                                            }
                                            feedback = if (
                                                remaining.isEmpty()
                                            ) {
                                                "剩下的都已经是" +
                                                    "最新版了，" +
                                                    "不用再下。"
                                            } else {
                                                "已重新排队 " +
                                                    remaining.size +
                                                    " 个更新，" +
                                                    "去下载队列看进度。"
                                            }
                                        },
                                        shapes = ButtonDefaults
                                            .shapes(),
                                    ) {
                                        Icon(
                                            Icons.Filled.Refresh,
                                            contentDescription = null,
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("重试未完成的")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        state.clearBatchOperation()
                                        feedback =
                                            "操作记录已清除。"
                                    },
                                    shapes = ButtonDefaults.shapes(),
                                ) { Text("清除记录") }
                            }
                        }
                    }
                }
            }
            if (visible.isEmpty()) {
                item(key = "batch-empty") {
                    EmptyState(
                        icon = Icons.Filled.CheckCircle,
                        title = if (filter == "有更新") {
                            "没有可更新的已装 App"
                        } else {
                            "这个筛选下没有 App"
                        },
                        subtitle = "换个筛选看看，或者等目录" +
                            "刷新出新版再回来批量更新。",
                    )
                }
            }
            val shownBatch = if (showAllBatch) {
                visible
            } else {
                visible.take(15)
            }
            items(shownBatch, key = { it.id }, contentType = { "app" }) { app ->
                val info = installedById[app]
                val canUpdate = updatable(app)
                val checked = app.id in state.batchSelection
                Card(
                    onClick = { state.toggleBatchSelection(app) },
                    modifier = Modifier.animateItem().fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = if (checked) {
                            MaterialTheme.colorScheme
                                .secondaryContainer
                        } else {
                            MaterialTheme.colorScheme
                                .surfaceContainerLow
                        },
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = 14.dp, vertical = 12.dp,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                state.toggleBatchSelection(app)
                            },
                        )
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
                                "已装 " +
                                    (info?.versionName ?: "未知版本") +
                                    " · 目录 " + app.versionName +
                                    " · " +
                                    formatSize(info?.apkBytes ?: 0L) +
                                    if (app.id in
                                        state.ignoredUpdates &&
                                        canUpdate
                                    ) {
                                        " · 已忽略更新"
                                    } else {
                                        ""
                                    },
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                            val download =
                                state.downloads[app.id]
                            if (download != null &&
                                download !is DownloadState.Idle
                            ) {
                                Text(
                                    when (download) {
                                        DownloadState.Queued ->
                                            "排队等待下载…"
                                        is DownloadState
                                            .Downloading ->
                                            "下载中 " +
                                                download.percent + "%"
                                        DownloadState.Verifying ->
                                            "正在校验安装包…"
                                        is DownloadState
                                            .ReadyToInstall ->
                                            "已下好，点详情或" +
                                                "下载队列安装"
                                        is DownloadState.Failed ->
                                            "下载没成功：" +
                                                download.reason
                                        DownloadState.Idle -> ""
                                    },
                                    style = MaterialTheme.typography
                                        .bodySmall,
                                    color = MaterialTheme.colorScheme
                                        .primary,
                                )
                            }
                        }
                        if (canUpdate) {
                            Badge(
                                containerColor = MaterialTheme
                                    .colorScheme.primaryContainer,
                                contentColor = MaterialTheme
                                    .colorScheme.onPrimaryContainer,
                            ) { Text("有新版") }
                        }
                        IconButton(onClick = { onApp(app) }) {
                            Icon(
                                Icons.Filled.Info,
                                contentDescription =
                                    "查看 " + app.name + " 详情",
                            )
                        }
                    }
                }
            }
            if (visible.size > 15) {
                item(key = "batch-expand") {
                    TextButton(
                        onClick = {
                            showAllBatch = !showAllBatch
                            Haptics.tick()
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(
                            if (showAllBatch) {
                                "收起，只看前十五个"
                            } else {
                                "展开全部 " +
                                    visible.size + " 个"
                            },
                        )
                    }
                }
            }
            item(key = "batch-foot") {
                Text(
                    "批量更新只下安装包并校验，装不装还是你" +
                        "逐个点确认，系统也不会静默安装。" +
                        "官方外链的 App 不在店内下载，" +
                        "不会被批量更新带上。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme
                        .onSurfaceVariant,
                    modifier = Modifier.padding(
                        horizontal = 4.dp, vertical = 8.dp,
                    ),
                )
            }
        }
    }

    if (showUpdateConfirm) {
        // Slim (v6.11.0): two passes on every recomposition
        // of the dialog; one remembered pass now.
        val (totalBytes, ignoredCount) = remember(
            selectedUpdatable, state.ignoredUpdates,
        ) {
            var bytes = 0L
            var ignored = 0
            for (app in selectedUpdatable) {
                bytes += app.apkSize.coerceAtLeast(0L)
                if (app.id in state.ignoredUpdates) ignored++
            }
            bytes to ignored
        }
        AlertDialog(
            onDismissRequest = { showUpdateConfirm = false },
            title = {
                Text(
                    "批量更新 ${selectedUpdatable.size} 个？",
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScrollWithScrollbar(),
                ) {
                    Text(
                        selectedUpdatable.joinToString("、") {
                            it.name + " " + it.versionName
                        } +
                            "。\n安装包合计约 " +
                            formatSize(totalBytes) +
                            "，会进下载队列逐个下、校验好" +
                            "等你点安装，不会静默装。" +
                            if (ignoredCount > 0) {
                                "\n其中 $ignoredCount 个你之前" +
                                    "忽略了更新，这次勾选了" +
                                    "就照样更新。"
                            } else {
                                ""
                            },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUpdateConfirm = false
                        state.startBatch(
                            BatchOperation.UPDATE,
                            selectedUpdatable.map { it.id },
                        )
                        for (app in selectedUpdatable) {
                            state.download(app)
                        }
                        feedback = "已排队更新 " +
                            selectedUpdatable.size +
                            " 个，去「我的 → 下载队列」" +
                            "看进度，下好逐个点安装。"
                        Haptics.doubleClick()
                    },
                    shapes = ButtonDefaults.shapes(),
                ) { Text("开始更新") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showUpdateConfirm = false },
                    shapes = ButtonDefaults.shapes(),
                ) { Text("取消") }
            },
        )
    }

    if (showUninstallConfirm) {
        AlertDialog(
            onDismissRequest = { showUninstallConfirm = false },
            title = { Text("批量卸载 ${selected.size} 个？") },
            text = {
                Column(
                    modifier = Modifier.verticalScrollWithScrollbar(),
                ) {
                    Text(
                        selected.joinToString("、") { it.name } +
                            "。\n系统会逐个弹卸载确认，每个" +
                            "都要你点一次；中途取消某个，" +
                            "后面的还会继续问，取消的会记成" +
                            "「已跳过」。数据会一起删掉，" +
                            "想装回来随时能在商店里重新下载。",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUninstallConfirm = false
                        state.startBatch(
                            BatchOperation.UNINSTALL,
                            selected.map { it.id },
                        )
                        uninstallQueue = selected
                        val first = selected.firstOrNull()
                        if (first != null) {
                            state.markBatchStatus(
                                first.id,
                                BatchItemStatus.RUNNING,
                            )
                            try {
                                val intent = uninstallIntentOrNull(
                                    first.packageName,
                                ) ?: throw IllegalStateException(
                                    "bad package",
                                )
                                uninstallLauncher?.launch(intent)
                            } catch (_: Exception) {
                                state.markBatchStatus(
                                    first.id,
                                    BatchItemStatus.FAILED,
                                )
                                uninstallQueue = emptyList()
                                feedback =
                                    "调不起系统卸载界面，" +
                                        "批量卸载没开始。"
                            }
                        }
                    },
                    shapes = ButtonDefaults.shapes(),
                ) { Text("开始卸载") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showUninstallConfirm = false },
                    shapes = ButtonDefaults.shapes(),
                ) { Text("取消") }
            },
        )
    }

    if (showExport) {
        val exportApps = if (selected.isNotEmpty()) {
            selected
        } else {
            installedApps
        }
        val entries = InstalledListExport.build(
            exportApps,
            exportApps.mapNotNull { app ->
                state.installed(app)?.let { app.id to it }
            }.toMap(),
        )
        val summary = InstalledListExport.summarize(entries)
        AlertDialog(
            onDismissRequest = { showExport = false },
            title = { Text("导出已装清单") },
            text = {
                Column(
                    modifier = Modifier.verticalScrollWithScrollbar(),
                    verticalArrangement =
                        Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        (if (selected.isNotEmpty()) {
                            "导出勾选的 ${entries.size} 个。"
                        } else {
                            "没勾选，导出全部已装的 " +
                                "${entries.size} 个。"
                        }) + summary.summaryText() +
                            "。文本版适合发给人看，JSON 版" +
                            "适合存档或换手机对照。",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Button(
                        onClick = {
                            val text = InstalledListExport
                                .exportText(entries)
                            state.startBatch(
                                BatchOperation.EXPORT,
                                entries.map { it.appId },
                            )
                            for (entry in entries) {
                                state.markBatchStatus(
                                    entry.appId,
                                    BatchItemStatus.DONE,
                                )
                            }
                            try {
                                context.safeStartActivity(
                                    Intent.createChooser(
                                        Intent(
                                            Intent.ACTION_SEND,
                                        ).apply {
                                            type = "text/plain"
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                text,
                                            )
                                        },
                                        "分享已装清单",
                                    ),
                                )
                                feedback =
                                    "清单已打开分享，选个地方发出去。"
                            } catch (_: Exception) {
                                feedback =
                                    "没打开分享，可以改用复制。"
                            }
                            showExport = false
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("分享文本清单") }
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(
                                AnnotatedString(
                                    InstalledListExport
                                        .exportText(entries),
                                ),
                            )
                            feedback =
                                "文本清单已复制，粘贴到哪都行。"
                            showExport = false
                            Haptics.tick()
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("复制文本清单") }
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(
                                AnnotatedString(
                                    InstalledListExport
                                        .exportJson(entries),
                                ),
                            )
                            feedback =
                                "JSON 清单已复制，存成文件" +
                                    "以后能对照。"
                            showExport = false
                            Haptics.tick()
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("复制 JSON 清单") }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExport = false }, shapes = ButtonDefaults.shapes()) {
                    Text("关闭")
                }
            },
        )
    }
}

// ---------------------------------------------------------------------
// Notification center: updates + downloads + catalog changes
// ---------------------------------------------------------------------

@Composable
fun NotificationCenterScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    var filter by remember { mutableStateOf<InboxKind?>(null) }
    var unreadOnly by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { state.refreshInbox() }

    val all = state.inbox
    // Slim (v6.14.0): each inbox row scanned the whole
    // catalog by id; one remembered index serves them.
    val appsById = remember(state.apps) {
        state.apps.associateBy { it.id }
    }
    // Slim (v5.5.0): inbox keeps up to 100 entries and all
    // were listed; default to first 15, mark-all-read and
    // clear still cover everything.
    var showAllInbox by remember(filter, unreadOnly) {
        mutableStateOf(false)
    }
    val visible = remember(all, filter, unreadOnly) {
        all.filter { entry ->
            (filter == null || entry.kind == filter) &&
                (!unreadOnly || !entry.read)
        }
    }
    // Slim (v6.2.0): unread total plus per-kind total/unread
    // used to rescan the inbox seven times per recomposition;
    // one remembered pass computes them all.
    val (unread, kindCounts) = remember(all) {
        var unreadTotal = 0
        val totals = mutableMapOf<InboxKind, Int>()
        val unreads = mutableMapOf<InboxKind, Int>()
        for (entry in all) {
            totals[entry.kind] = (totals[entry.kind] ?: 0) + 1
            if (!entry.read) {
                unreadTotal++
                unreads[entry.kind] =
                    (unreads[entry.kind] ?: 0) + 1
            }
        }
        unreadTotal to InboxKind.entries.associateWith { kind ->
            (totals[kind] ?: 0) to (unreads[kind] ?: 0)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubTopBar("通知中心", onBack)
        ScrollbarLazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "inbox-summary") {
                GroupCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            if (all.isEmpty()) {
                                "暂时没有通知"
                            } else if (unread > 0) {
                                "有 $unread 条未读，共 ${all.size} 条"
                            } else {
                                "全部读完了，共 ${all.size} 条"
                            },
                            style = MaterialTheme.typography
                                .titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "应用更新、下载完成、目录变更都记" +
                                "在这里，不用翻三个地方。点一条" +
                                "能打开对应的 App；关掉设置里" +
                                "的提醒开关，对应通知就不再进来。",
                            style = MaterialTheme.typography
                                .bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement =
                                Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = filter == null,
                                onClick = {
                                    filter = null
                                    Haptics.tick()
                                },
                                label = {
                                    Text("全部 ${all.size}")
                                },
                            )
                            for (kind in InboxKind.entries) {
                                val (count, kindUnread) =
                                    kindCounts[kind] ?: (0 to 0)
                                FilterChip(
                                    selected = filter == kind,
                                    onClick = {
                                        filter = if (filter == kind) {
                                            null
                                        } else {
                                            kind
                                        }
                                        Haptics.tick()
                                    },
                                    label = {
                                        Text(
                                            kind.label + " " + count +
                                                if (kindUnread > 0) {
                                                    "（未读 " +
                                                        kindUnread +
                                                        "）"
                                                } else {
                                                    ""
                                                },
                                        )
                                    },
                                )
                            }
                            FilterChip(
                                selected = unreadOnly,
                                onClick = {
                                    unreadOnly = !unreadOnly
                                    Haptics.tick()
                                },
                                label = { Text("只看未读") },
                            )
                        }
                        if (all.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement =
                                    Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (unread > 0) {
                                    OutlinedButton(
                                        onClick = {
                                            val flipped = state
                                                .markAllInboxRead(
                                                    filter,
                                                )
                                            feedback =
                                                "已标已读 $flipped 条。"
                                        },
                                        shapes = ButtonDefaults
                                            .shapes(),
                                    ) {
                                        Icon(
                                            Icons.Filled
                                                .CheckCircle,
                                            contentDescription = null,
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            if (filter == null) {
                                                "全部标已读"
                                            } else {
                                                "这类标已读"
                                            },
                                        )
                                    }
                                }
                                if (all.any { it.read }) {
                                    OutlinedButton(
                                        onClick = {
                                            val removed = state
                                                .clearReadInbox()
                                            feedback =
                                                "已清掉 $removed 条" +
                                                    "已读通知。"
                                        },
                                        shapes = ButtonDefaults
                                            .shapes(),
                                    ) {
                                        Icon(
                                            Icons.Filled
                                                .DeleteSweep,
                                            contentDescription = null,
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("清掉已读")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        showClearConfirm = true
                                    },
                                    shapes = ButtonDefaults.shapes(),
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = null,
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("清空全部")
                                }
                            }
                        }
                        AnimatedVisibility(

                            visible = feedback != null,
enter = androidx.compose.animation.fadeIn(),
exit = androidx.compose.animation.fadeOut(),
) {
                            Text(
                                feedback ?: "",
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme
                                    .primary,
                                modifier = Modifier
                                    .padding(top = 10.dp),
                            )
                        }
                    }
                }
            }
            if (visible.isEmpty()) {
                item(key = "inbox-empty") {
                    EmptyState(
                        icon = Icons.Filled.Notifications,
                        title = when {
                            all.isEmpty() -> "还没有通知"
                            unreadOnly -> "没有未读通知"
                            else -> "这类通知还没有"
                        },
                        subtitle = "已装 App 出新版、下载完成、" +
                            "目录新增或下架时，会记到这里。",
                    )
                }
            }
            val shownInbox = if (showAllInbox) {
                visible
            } else {
                visible.take(15)
            }
            items(shownInbox, key = { it.id }, contentType = { "app" }) { entry ->
                val app = entry.appId?.let { id ->
                    appsById[id]
                }
                Card(
                    onClick = {
                        state.markInboxRead(entry)
                        if (app != null) {
                            onApp(app)
                        } else {
                            feedback = if (entry.appId != null) {
                                "这个 App 已经不在目录里了，" +
                                    "通知已标已读。"
                            } else {
                                "这条是目录整体变化，" +
                                    "去「我的 → 目录变更中心」" +
                                    "看细节。已标已读。"
                            }
                        }
                        Haptics.tick()
                    },
                    modifier = Modifier.animateItem().fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = if (entry.read) {
                            MaterialTheme.colorScheme
                                .surfaceContainerLow
                        } else {
                            MaterialTheme.colorScheme
                                .primaryContainer
                        },
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = 16.dp, vertical = 14.dp,
                        ),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            when (entry.kind) {
                                InboxKind.UPDATE ->
                                    Icons.Filled.SystemUpdate
                                InboxKind.DOWNLOAD_DONE ->
                                    Icons.Filled.Download
                                InboxKind.CATALOG_CHANGE ->
                                    Icons.Filled.NewReleases
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment =
                                    Alignment.CenterVertically,
                            ) {
                                Text(
                                    entry.title,
                                    style = MaterialTheme.typography
                                        .titleMedium,
                                    fontWeight = if (entry.read) {
                                        FontWeight.Medium
                                    } else {
                                        FontWeight.Bold
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                if (!entry.read) {
                                    Badge(
                                        containerColor =
                                            MaterialTheme.colorScheme
                                                .error,
                                        contentColor =
                                            MaterialTheme.colorScheme
                                                .onError,
                                    ) { Text("未读") }
                                }
                            }
                            if (entry.body.isNotBlank()) {
                                Text(
                                    entry.body,
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                )
                            }
                            Text(
                                entry.kind.label + " · " +
                                    formatDateTime(
                                        entry.timeMillis,
                                    ) +
                                    if (app != null) {
                                        " · 点开看 " + app.name
                                    } else {
                                        ""
                                    },
                                style = MaterialTheme.typography
                                    .bodySmall,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = {
                                state.deleteInbox(entry)
                                feedback = "已删掉这条通知。"
                            },
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription =
                                    "删掉通知：" + entry.title,
                            )
                        }
                    }
                }
            }
            if (visible.size > 15) {
                item(key = "inbox-expand") {
                    TextButton(
                        onClick = {
                            showAllInbox = !showAllInbox
                            Haptics.tick()
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(
                            if (showAllInbox) {
                                "收起，只看前十五个"
                            } else {
                                "展开全部 " +
                                    visible.size + " 个"
                            },
                        )
                    }
                }
            }
            item(key = "inbox-foot") {
                Text(
                    "通知只存在这台手机上，最多留 100 条，" +
                        "旧的会自动掉出去。系统通知栏的提醒" +
                        "和这里是同一件事的两个入口。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme
                        .onSurfaceVariant,
                    modifier = Modifier.padding(
                        horizontal = 4.dp, vertical = 8.dp,
                    ),
                )
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("清空全部通知？") },
            text = {
                Text(
                    "共 ${all.size} 条都会删掉，包括未读的。" +
                        "删了找不回来，但新的更新、下载和" +
                        "目录变化还会继续记进来。",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val removed = state.clearInbox()
                        feedback = "已清空 $removed 条通知。"
                        showClearConfirm = false
                    },
                    shapes = ButtonDefaults.shapes(),
                ) { Text("清空") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearConfirm = false },
                    shapes = ButtonDefaults.shapes(),
                ) { Text("取消") }
            },
        )
    }
}

// ---------------------------------------------------------------------
// Performance: image preload settings (settings page card)
// ---------------------------------------------------------------------

@Composable
fun PreloadSettingsCard(state: StoreState) {
    val context = LocalContext.current
    val settings = state.settings
    val policy = settings.imagePreloadPolicyOption
    var cacheTick by remember { mutableStateOf(0) }
    // Slim (v6.7.0): the cached count scanned the catalog
    // and the total count re-ran uncached on every
    // recomposition; one remembered pass counts both,
    // numbers unchanged.
    val iconCounts = remember(state.apps, cacheTick) {
        var cached = 0
        var total = 0
        for (app in state.apps) {
            val url = app.iconUrl ?: continue
            total++
            if (IconPreloader.isCached(context, url)) cached++
        }
        cached to total
    }
    val cachedIcons = iconCounts.first
    val totalIcons = iconCounts.second
    val iconCacheBytes = remember(cacheTick, state.apps) {
        StorageManager.usage(context).iconCacheBytes
    }
    Column(
        modifier = Modifier.padding(
            horizontal = 18.dp, vertical = 10.dp,
        ),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.Speed,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "图片预加载",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    IconPreloader.policySummary(context) +
                        "提前拉好图标，滑列表时不用等图片" +
                        "一张张出来；关掉最省流量。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme
                        .onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (option in ImagePreloadPolicy.entries) {
                FilterChip(
                    selected = policy == option,
                    onClick = {
                        state.updateImagePreloadPolicy(option)
                    },
                    label = { Text(option.label) },
                )
            }
        }
        Text(
            policy.description + "。离线模式开着时，" +
                "不管这里选什么都不预加载。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "每轮最多预加载几张",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (count in imagePreloadCountPresets) {
                FilterChip(
                    selected = settings.imagePreloadCount == count,
                    onClick = {
                        state.updateImagePreloadCount(count)
                    },
                    label = {
                        Text(
                            if (count == 0) {
                                "不拉"
                            } else {
                                "$count 张"
                            },
                        )
                    },
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
                .semantics(mergeDescendants = true) {
                    contentDescription =
                        "连截图一起预加载。" +
                            if (settings.preloadScreenshots) {
                                "已开启"
                            } else {
                                "已关闭"
                            }
                }
                .clickable(role = Role.Switch) {
                    state.updatePreloadScreenshots(
                        !settings.preloadScreenshots,
                    )
                }
                .padding(vertical = 6.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "连截图一起预加载",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    "详情页的截图也提前拉好。截图比图标大，" +
                        "流量贵时别开。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme
                        .onSurfaceVariant,
                )
            }
            androidx.compose.material3.Switch(
                checked = settings.preloadScreenshots,
                onCheckedChange = {
                    state.updatePreloadScreenshots(it)
                },
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "图标缓存：目录里 $totalIcons 个 App 有图标，" +
                "已缓存 $cachedIcons 个，缓存共占 " +
                formatSize(iconCacheBytes) +
                "。启动时先用上次缓存的目录立刻显示，" +
                "再在后台拉最新目录，所以打开商店不用干等。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (totalIcons > 0) {
            Spacer(Modifier.height(6.dp))
            val share by animateFloatAsState(
                targetValue = cachedIcons.toFloat() / totalIcons,
                label = "preload-cache-share",
            )
            LinearProgressIndicator(
                progress = { share },
                modifier = Modifier.fillMaxWidth()
                    .height(8.dp)
                    .clip(MaterialTheme.shapes.extraSmall),
            )
        }
        Spacer(Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = { state.runPreloadNow() },
                enabled = !state.preloadRunning,
                shapes = ButtonDefaults.shapes(),
            ) {
                if (state.preloadRunning) {
                    LoadingIndicator(
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Icon(
                        Icons.Filled.Wifi,
                        contentDescription = null,
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    if (state.preloadRunning) {
                        "预加载中…"
                    } else {
                        "立即预加载"
                    },
                )
            }
            OutlinedButton(
                onClick = {
                    val result =
                        StorageManager.cleanIcons(context)
                    cacheTick++
                    Haptics.tick()
                    state.updatePreloadNote(
                        "图标缓存已清掉，释放 " +
                            formatSize(result.freedBytes) +
                            "。之后滑到哪会重新拉到哪。",
                    )
                },
                shapes = ButtonDefaults.shapes(),
            ) {
                Icon(
                    Icons.Filled.DeleteSweep,
                    contentDescription = null,
                )
                Spacer(Modifier.width(6.dp))
                Text("清图标缓存")
            }
        }
        AnimatedVisibility(
visible = state.preloadNote != null,
enter = androidx.compose.animation.fadeIn(),
exit = androidx.compose.animation.fadeOut(),
) {
            Text(
                state.preloadNote ?: "",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}
