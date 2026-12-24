@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.tuxunopen.android

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.tuxunopen.android.data.widgetModeDescText
import com.tuxunopen.android.data.widgetModeTitleText
import com.tuxunopen.android.ui.TuxunOpenTheme

/**
 * Widget configure page (v10.536.0): the system opens
 * this when a home-screen widget is placed, and on
 * Android 12+ launchers that support reconfigurable
 * widgets, when the placed widget is long-pressed.
 *
 * The pick (updates first / updates only /
 * recommendations only) is stored per widget id on
 * this phone only; nothing is saved until the user
 * taps confirm, so cancelling a reconfigure keeps
 * the old mode and cancelling a fresh placement
 * simply does not place the widget (the result
 * starts as canceled, as the widget contract asks).
 */
class WidgetConfigureActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        val widgetId = try {
            intent?.extras?.getInt(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID,
            ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        } catch (_: Exception) {
            AppWidgetManager.INVALID_APPWIDGET_ID
        }
        enableEdgeToEdge()
        setContent {
            TuxunOpenTheme {
                Scaffold { padding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .verticalScroll(
                                rememberScrollState()
                            )
                            .padding(
                                start = 20.dp,
                                top = 20.dp,
                                end = 20.dp,
                                bottom = 20.dp,
                            ),
                    ) {
                        Text(
                            "这个小部件显示什么",
                            style = MaterialTheme
                                .typography.headlineSmall,
                        )
                        Spacer(Modifier.height(8.dp))
                        if (widgetId ==
                            AppWidgetManager
                                .INVALID_APPWIDGET_ID
                        ) {
                            Text(
                                "没认出是哪个小部件，" +
                                    "这一页选不了。" +
                                    "回桌面重新放一个试试。",
                                style = MaterialTheme
                                    .typography.bodyMedium,
                                color = MaterialTheme
                                    .colorScheme
                                    .onSurfaceVariant,
                            )
                            Spacer(Modifier.height(16.dp))
                            TextButton(
                                onClick = { finish() },
                            ) {
                                Text("关闭")
                            }
                        } else {
                            var mode by rememberSaveable {
                                mutableStateOf(
                                    StoreWidgetProvider
                                        .loadMode(
                                            this@WidgetConfigureActivity,
                                            widgetId,
                                        )
                                )
                            }
                            Text(
                                "每个小部件单独选，放两个" +
                                    "可以一个看更新、一个" +
                                    "看推荐。选好点「就这样" +
                                    "放」；之后在支持的桌面" +
                                    "上长按小部件还能改。" +
                                    "点取消：新加的就不放" +
                                    "了，已经在桌面的保持" +
                                    "原样。",
                                style = MaterialTheme
                                    .typography.bodyMedium,
                                color = MaterialTheme
                                    .colorScheme
                                    .onSurfaceVariant,
                            )
                            Spacer(Modifier.height(12.dp))
                            ModeRow(
                                StoreWidgetProvider
                                    .MODE_UPDATES_FIRST,
                                mode,
                            ) { mode = it }
                            ModeRow(
                                StoreWidgetProvider
                                    .MODE_UPDATES_ONLY,
                                mode,
                            ) { mode = it }
                            ModeRow(
                                StoreWidgetProvider
                                    .MODE_RECOMMEND_ONLY,
                                mode,
                            ) { mode = it }
                            Spacer(Modifier.height(20.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth(),
                                verticalAlignment =
                                    Alignment.CenterVertically,
                            ) {
                                Button(
                                    onClick = {
                                        StoreWidgetProvider
                                            .saveMode(
                                                this@WidgetConfigureActivity,
                                                widgetId,
                                                mode,
                                            )
                                        StoreWidgetProvider
                                            .renderOne(
                                                this@WidgetConfigureActivity,
                                                widgetId,
                                            )
                                        val result = Intent()
                                        result.putExtra(
                                            AppWidgetManager
                                                .EXTRA_APPWIDGET_ID,
                                            widgetId,
                                        )
                                        setResult(
                                            RESULT_OK, result,
                                        )
                                        finish()
                                    },
                                    shapes = ButtonDefaults
                                        .shapes(),
                                ) {
                                    Text("就这样放")
                                }
                                Spacer(Modifier.width(12.dp))
                                TextButton(
                                    onClick = { finish() },
                                ) {
                                    Text("取消")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun ModeRow(
    value: String,
    selected: String,
    onPick: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = value == selected,
                role = Role.RadioButton,
            ) { onPick(value) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = value == selected,
            onClick = { onPick(value) },
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                widgetModeTitleText(value),
                style = MaterialTheme
                    .typography.titleMedium,
            )
            Text(
                widgetModeDescText(value),
                style = MaterialTheme
                    .typography.bodyMedium,
                color = MaterialTheme.colorScheme
                    .onSurfaceVariant,
            )
        }
    }
}
