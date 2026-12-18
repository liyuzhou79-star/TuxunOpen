@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.formatDate
import com.tuxunopen.android.data.formatSize

/**
 * Detail page, written for people who have never heard of GitHub:
 * big icon, plain words, one obvious install button, and the technical
 * source/license facts tucked into a friendly expandable card.
 * Whole page is one scrollable column.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(state: StoreState, app: CatalogApp, onBack: () -> Unit) {
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    val installed = state.installed(app)
    val download = state.downloads[app.id] ?: DownloadState.Idle
    var techExpanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        LargeTopAppBar(
            title = { Text(app.name, fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                }
            },
        )
        Column(
            modifier = Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Hero: who this app is, at a glance.
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                ),
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(app, size = 88)
                        Spacer(Modifier.width(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                app.name,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "作者：${app.author}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Spacer(Modifier.height(8.dp))
                            SourceBadge(app)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        app.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(18.dp))
                    InstallButton(
                        app = app,
                        installed = installed,
                        download = download,
                        onDownload = { state.download(app) },
                        onInstall = { state.install(app) },
                        onOpen = { state.open(app) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (download is DownloadState.Failed) {
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                download.reason,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        when {
                            installed != null ->
                                "你手机里已经装了 ${installed.versionName ?: "一个版本"}，" +
                                    "点上面就能更新或打开。"
                            else ->
                                "点安装后会在商店里直接下载，装之前会先核对，" +
                                    "不用去别的网站找安装包。"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            // Plain facts as chips: version / size / updated / category.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FactChip(Icons.Filled.NewReleases, "版本 ${app.versionName}")
                FactChip(Icons.Filled.Scale, formatSize(app.apkSize))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FactChip(Icons.Filled.CalendarMonth, "${formatDate(app.publishedAt)} 更新")
                FactChip(Icons.Filled.Folder, app.category)
            }

            if (app.releaseNotes.isNotBlank()) {
                SectionTitle("这次更新了什么")
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                ) {
                    Text(
                        text = app.releaseNotes.trim(),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }

            // Source & license in plain words; technical details expandable.
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "来源靠谱吗？",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "这个 App 是开源的，意思是它的源代码公开，谁都能看、能检查。" +
                            "安装包直接从作者的官方发布渠道（${app.sourceLabel}）下载，" +
                            "不是别人改过的版本。开源许可证是 ${app.license.ifBlank { "见官方页面" }}，" +
                            "简单说就是作者允许大家免费使用和分享。" +
                            if (app.origin == "auto") {
                                "它是由商店自动发现并通过检查后收录的。"
                            } else {
                                "它经过人工核对后收录进精选名单。"
                            },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = { techExpanded = !techExpanded }) {
                        Text(if (techExpanded) "收起技术细节" else "看技术细节")
                        Icon(
                            if (techExpanded) Icons.Filled.ExpandLess
                            else Icons.Filled.ExpandMore,
                            contentDescription = null,
                        )
                    }
                    AnimatedVisibility(visible = techExpanded) {
                        Column {
                            InfoRow("官方来源", app.sourceLabel)
                            if (app.sourceRepo != null) InfoRow("官方仓库", app.sourceRepo)
                            if (app.sourceUrl != null) InfoRow("发布页面", app.sourceUrl)
                            InfoRow("包名", app.packageName)
                            InfoRow("下载文件", app.apkName)
                            InfoRow(
                                "校验值",
                                app.digest ?: "官方没提供，安装前核对包名与签名",
                            )
                            if (installed?.certSha256 != null) {
                                InfoRow("已装版签名指纹", installed.certSha256)
                            }
                            Text(
                                "下载在商店内完成，安装前会核对包名" +
                                    (if (app.digest != null) "和校验值" else "") +
                                    "，对不上会拦下不装。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FactChip(icon: ImageVector, label: String) {
    AssistChip(
        onClick = {},
        leadingIcon = { Icon(icon, contentDescription = null) },
        label = { Text(label) },
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(110.dp),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
    }
}
