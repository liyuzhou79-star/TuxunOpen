package com.tuxunopen.android

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File

/**
 * Standalone crash report page (v10.184.0).
 *
 * Plain platform Activity and Views only: no Compose,
 * no StoreState, no catalog. The old crash notice was
 * a dialog inside the store UI, so when the store died
 * ~5s after entry the buttons died with it and the
 * user could never copy the stack. This page is shown
 * before the store starts at all.
 */
class CrashReportActivity : Activity() {

    private var reportText: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            reportText = try {
                val f = File(filesDir, "last-crash.txt")
                if (f.exists()) {
                    f.readText().take(65_536)
                } else {
                    "（没有找到崩溃记录文件）"
                }
            } catch (_: Throwable) {
                "（崩溃记录读取失败）"
            }
            val pad = (16 * resources.displayMetrics.density).toInt()
            val root = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(pad, pad, pad, pad)
            }
            root.addView(TextView(this).apply {
                text = "商店上次崩溃了"
                textSize = 22f
            })
            root.addView(TextView(this).apply {
                text = "崩溃记录已自动保存到「下载/TuxunOpen」文件夹，" +
                    "也已复制到剪贴板。点下面「复制全部」，" +
                    "再粘贴发出来，就能定位是哪一步崩的。" +
                    "点「继续打开商店」会用安全模式进店" +
                    "（只显示本地目录，不自动刷新）。"
                textSize = 15f
                setPadding(0, pad / 2, 0, pad / 2)
            })
            root.addView(Button(this).apply {
                text = "复制全部"
                setOnClickListener { copyAll() }
            })
            root.addView(Button(this).apply {
                text = "分享"
                setOnClickListener { shareAll() }
            })
            root.addView(Button(this).apply {
                text = "继续打开商店（安全模式）"
                setOnClickListener { continueToStore() }
            })
            root.addView(Button(this).apply {
                text = "清除记录并打开商店"
                setOnClickListener {
                    try {
                        File(filesDir, "last-crash.txt").delete()
                    } catch (_: Throwable) {
                    }
                    continueToStore()
                }
            })
            val stack = TextView(this).apply {
                text = reportText
                textSize = 12f
                typeface = Typeface.MONOSPACE
                setTextIsSelectable(true)
                setPadding(0, pad, 0, pad)
            }
            root.addView(
                ScrollView(this).apply { addView(stack) },
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
                )
            )
            setContentView(root)
            // Clipboard may have been refused while the
            // crashing process was in the background;
            // this page is foreground, so copy again.
            copyAll(showToast = false)
        } catch (_: Throwable) {
            try {
                setContentView(TextView(this).apply {
                    text = "商店上次崩溃了。记录在「下载/TuxunOpen」" +
                        "文件夹里，把那个文件发出来即可。"
                    textSize = 16f
                })
            } catch (_: Throwable) {
            }
        }
    }

    private fun copyAll(showToast: Boolean = true) {
        try {
            val clipboard = getSystemService(
                Context.CLIPBOARD_SERVICE
            ) as ClipboardManager
            clipboard.setPrimaryClip(
                ClipData.newPlainText("TuxunOpen crash", reportText)
            )
            if (showToast) {
                Toast.makeText(
                    this, "已复制，粘贴发出来即可", Toast.LENGTH_SHORT
                ).show()
            }
        } catch (_: Throwable) {
            if (showToast) {
                Toast.makeText(
                    this, "复制失败，请发下载文件夹里的文件",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun shareAll() {
        try {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "TuxunOpen 崩溃记录")
                putExtra(Intent.EXTRA_TEXT, reportText)
            }
            startActivity(Intent.createChooser(send, "分享崩溃记录"))
        } catch (_: Throwable) {
            copyAll()
        }
    }

    private fun continueToStore() {
        try {
            File(filesDir, "crash-pending").delete()
        } catch (_: Throwable) {
        }
        try {
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    putExtra(EXTRA_FROM_CRASH_PAGE, true)
                }
            )
        } catch (_: Throwable) {
        }
        finish()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        continueToStore()
    }

    companion object {
        const val EXTRA_FROM_CRASH_PAGE = "tuxunopen.fromCrashPage"
    }
}
