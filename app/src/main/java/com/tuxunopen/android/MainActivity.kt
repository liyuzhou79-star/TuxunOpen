@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class
)

package com.tuxunopen.android

import android.app.ActivityManager
import android.content.Intent
import android.content.res.Configuration
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import com.tuxunopen.android.data.DownloadState
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tuxunopen.android.data.AppLog
import com.tuxunopen.android.data.StartupGuard
import com.tuxunopen.android.data.PerfStartupTracker
import com.tuxunopen.android.data.WidgetDataProvider

import com.tuxunopen.android.ui.factorFontScaleStoreEntry
import com.tuxunopen.android.ui.finishOnboardingEntry
import com.tuxunopen.android.ui.initHapticsEntry
import com.tuxunopen.android.ui.markViewedEntry
import com.tuxunopen.android.ui.refreshIfStaleEntry
import com.tuxunopen.android.ui.refreshInstalledEntry
import com.tuxunopen.android.ui.startEntry
import com.tuxunopen.android.ui.updateCountEntry
import com.tuxunopen.android.ui.appsByIdEntry

import com.tuxunopen.android.ui.AppAlertDialogEntry
import com.tuxunopen.android.ui.AppNavigationBarItemEntry
import com.tuxunopen.android.ui.AppTextButtonEntry
import com.tuxunopen.android.ui.latestAboutHistoryText
import com.tuxunopen.android.ui.verticalScrollWithScrollbarEntry
import com.tuxunopen.android.data.SharedAppVersionName
import com.tuxunopen.android.ui.appCoroutineScopeEntry

import com.tuxunopen.android.ui.appContextEntry
import com.tuxunopen.android.ui.rememberFalseStateEntry
import com.tuxunopen.android.ui.appTextButtonColorsEntry
import com.tuxunopen.android.ui.appButtonShapesEntry
import com.tuxunopen.android.ui.AppBoxEntry
import com.tuxunopen.android.ui.AppRowEntry
import com.tuxunopen.android.ui.AppDescribedIconEntry
import com.tuxunopen.android.ui.AppColumnEntry
import com.tuxunopen.android.ui.AppPlainTextEntry
import com.tuxunopen.android.data.messageEntry

import com.tuxunopen.android.ui.AnimatedContentEntry
import com.tuxunopen.android.ui.BadgeEntry
import com.tuxunopen.android.ui.fillMaxSizeEntry

import com.tuxunopen.android.data.intentEntry

import com.tuxunopen.android.ui.paddingEntry
import com.tuxunopen.android.data.sizeEntry
import com.tuxunopen.android.data.dpEntry

import com.tuxunopen.android.data.SharedSdkInt
import com.tuxunopen.android.data.SharedVersionCodeTiramisu
import com.tuxunopen.android.ui.SharedMyPageAbout
import com.tuxunopen.android.ui.SharedMyPageChangelog
import com.tuxunopen.android.ui.SharedMyPageFavShare
import com.tuxunopen.android.ui.SharedMyPageFavorites
import com.tuxunopen.android.ui.SharedMyPageHelp
import com.tuxunopen.android.ui.SharedMyPageHomeLayout
import com.tuxunopen.android.ui.SharedMyPageInbox
import com.tuxunopen.android.ui.SharedMyPageLicenses
import com.tuxunopen.android.ui.SharedMyPageOffline
import com.tuxunopen.android.ui.SharedMyPageQueue
import com.tuxunopen.android.ui.SharedMyPageRoot
import com.tuxunopen.android.ui.SharedMyPageSettings
import com.tuxunopen.android.ui.hapticsTickEntry
import com.tuxunopen.android.data.SharedIntentActionView
import com.tuxunopen.android.data.getStringExtraEntry
import com.tuxunopen.android.data.toStringEntry
import com.tuxunopen.android.data.mutableStateEntry
import com.tuxunopen.android.data.withIoEntry

import com.tuxunopen.android.ui.rememberEntry
import com.tuxunopen.android.ui.launchedEffectEntry

import androidx.compose.runtime.Immutable
import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.mimeTypes
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.shape.RoundedCornerShape
import com.tuxunopen.android.ui.animateFloatEntry
import com.tuxunopen.android.ui.SharedFloatSpring
import androidx.core.content.ContextCompat
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.CatalogOrigin
import com.tuxunopen.android.ui.CategoryDepthScreen
import com.tuxunopen.android.ui.CategoryScreen
import com.tuxunopen.android.ui.CompareScreen
import com.tuxunopen.android.ui.CompareTray
import com.tuxunopen.android.ui.ApkOpenScreen
import com.tuxunopen.android.ui.DetailScreen
import com.tuxunopen.android.ui.FontScaleStore
import com.tuxunopen.android.ui.Haptics
import com.tuxunopen.android.ui.HomeScreen
import com.tuxunopen.android.ui.MyScreen
import com.tuxunopen.android.ui.OnboardingScreen
import com.tuxunopen.android.ui.QuickEntry
import com.tuxunopen.android.ui.SearchScreen
import com.tuxunopen.android.ui.SharedFillMaxWidth
import com.tuxunopen.android.ui.SmartRecommendScreen
import com.tuxunopen.android.ui.StoreState
import com.tuxunopen.android.ui.TuxunOpenTheme
import com.tuxunopen.android.ui.UpdatesScreen
import com.tuxunopen.android.ui.appNavigationBarContainerColor
import com.tuxunopen.android.ui.appPrimaryColorEntry
import com.tuxunopen.android.ui.appNavigationBarContentColor
import com.tuxunopen.android.ui.appNavigationBarWindowInsets
import com.tuxunopen.android.ui.appScaffoldContainerColor
import com.tuxunopen.android.ui.appScaffoldContentColor
import com.tuxunopen.android.ui.appScaffoldContentWindowInsets
import com.tuxunopen.android.data.sharedTextMatch
import com.tuxunopen.android.data.sharedTextQuery
import com.tuxunopen.android.data.takeEntry
import com.tuxunopen.android.data.isEmptyEntry
import com.tuxunopen.android.data.takeIfEntry
import com.tuxunopen.android.data.applyEntry
import com.tuxunopen.android.data.listOfEntry
import com.tuxunopen.android.data.arrayOfDirect

// detail-pin-shortcut (v10.444.0):
// MainActivity is exported, so a pinned
// target is only trusted in the exact
// app:<id> shape with a plain catalog-id
// charset and a bounded length; anything
// else stays out of StoreRoot exactly
// like an unknown shortcut word.
internal fun pinnedAppIdOrNull(
    target: String?,
): String? {
    if (target == null) return null
    if (!target.startsWith("app:")) return null
    val id = target.substring(4)
    if (id.isEmpty() || id.length > 160) return null
    for (ch in id) {
        val ok = ch in 'a'..'z' || ch in 'A'..'Z' ||
            ch in '0'..'9' || ch == '-' ||
            ch == '_' || ch == '.'
        if (!ok) return null
    }
    return id
}

// share-in (v10.521.0): plain text
// shared into the store. Body first,
// subject as fallback, bounded and
// trimmed; anything else (other
// actions, other types, blank text)
// stays out exactly like an unknown
// shortcut word. The text is only
// parsed locally in StoreRoot.
internal fun sharedTextOrNull(
    intent: Intent?,
): String? {
    if (intent == null) return null
    if (intent.action != Intent.ACTION_SEND) {
        return null
    }
    val type = intent.type
    if (type != null &&
        !type.startsWith("text/plain")
    ) {
        return null
    }
    val raw = intent.getStringExtraEntry(
        Intent.EXTRA_TEXT
    ) ?: intent.getStringExtraEntry(
        Intent.EXTRA_SUBJECT
    ) ?: return null
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    return trimmed.takeEntry(4000)
}

// process-text (v10.538.0): text
// selected in another app, handed
// over from the selection toolbar.
// Same guard shape as share-in:
// action, type, bounded trimmed
// text; anything else stays out
// exactly like an unknown shortcut
// word. Parsed locally only.
internal fun selectedTextOrNull(
    intent: Intent?,
): String? {
    if (intent == null) return null
    if (intent.action !=
        Intent.ACTION_PROCESS_TEXT
    ) {
        return null
    }
    val type = intent.type
    if (type != null &&
        !type.startsWith("text/plain")
    ) {
        return null
    }
    val raw = intent.getCharSequenceExtra(
        Intent.EXTRA_PROCESS_TEXT
    ) ?: return null
    val trimmed = raw.toString().trim()
    if (trimmed.isEmpty()) return null
    return trimmed.takeEntry(4000)
}

// market-link (v10.539.0): the
// standard store link another app
// fired (market://details?id=pkg
// or market://search?q=words).
// Only that exact shape is
// trusted; the id/q parameter is
// bounded and trimmed, anything
// else stays out exactly like an
// unknown shortcut word. Parsed
// locally only, never opened as
// a web page.
internal fun marketLinkTextOrNull(
    intent: Intent?,
): String? {
    if (intent == null) return null
    if (intent.action != Intent.ACTION_VIEW) {
        return null
    }
    val data = intent.data ?: return null
    if (data.scheme != "market") {
        return null
    }
    val raw = when (data.host) {
        "details" -> data.getQueryParameter("id")
        "search" -> data.getQueryParameter("q")
        else -> null
    } ?: return null
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    return trimmed.takeEntry(4000)
}

// apk-open (v10.530.0): an APK handed
// to the store by a file manager or a
// chat download. Only a VIEW intent
// carrying a content/file package
// archive is trusted; anything else
// stays out exactly like an unknown
// shortcut word. The file itself is
// copied and parsed locally in
// ApkOpenScreen, never uploaded.
internal fun apkUriOrNull(
    intent: Intent?,
): String? {
    if (intent == null) return null
    if (intent.action != Intent.ACTION_VIEW) {
        return null
    }
    val type = intent.type
    if (type != null &&
        type !=
        "application/vnd.android.package-archive"
    ) {
        return null
    }
    val data = intent.data ?: return null
    val scheme = data.scheme
    if (scheme != "content" &&
        scheme != "file"
    ) {
        return null
    }
    return data.toString()
}

internal fun isKnownShortcutTarget(
    target: String?,
): Boolean {
    if (target == "updates" ||
        target == "favorites" ||
        target == "recommend" ||
        target == "fav-share" ||
        target == "notifications" ||
        target == "queue"
    ) {
        return true
    }
    return pinnedAppIdOrNull(target) != null
}

class TuxunOpenApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Performance audit (v1.9.0): earliest mark we can take;
        // the first-frame sample is recorded in StoreRoot.
        StartupGuard.evaluate(this)
        PerfStartupTracker
            .markProcessStart()
        // Record uncaught crashes to the in-app log so a
        // flash-exit leaves a stack trace (v2.7.0).
        AppLog.installCrashCapture(this)
        Haptics.initHapticsEntry(this)
    }
}

class MainActivity : ComponentActivity() {

    // keyboard-shortcuts (v10.543.0):
    // StoreRoot registers the one
    // handler that knows the nav
    // state; the activity only
    // forwards Ctrl combos and Esc.
    // Every other key (typing,
    // Ctrl+A/C/V/X/Z editing) goes
    // to the focused field exactly
    // as before.
    internal var keyboardShortcutHandler:
        ((Int, Boolean) -> Boolean)? = null

    override fun dispatchKeyEvent(
        event: KeyEvent,
    ): Boolean {
        if (event.action ==
            KeyEvent.ACTION_DOWN &&
            event.repeatCount == 0
        ) {
            val ctrl = event.isCtrlPressed
            if (ctrl ||
                event.keyCode ==
                KeyEvent.KEYCODE_ESCAPE
            ) {
                val handler =
                    keyboardShortcutHandler
                if (handler != null &&
                    handler(event.keyCode, ctrl)
                ) {
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    companion object {
        /** Dynamic-shortcut target extra (v1.7.0). Values:
         *  updates / favorites / recommend / fav-share.
         *  notification-landing (v10.522.0) adds
         *  notifications for the subscription
         *  reminder, landing on the inbox.
         *  detail-pin-shortcut (v10.444.0) adds
         *  app:<catalog id> for a pinned home-screen
         *  icon that lands on one app's detail page. */
        const val EXTRA_SHORTCUT = "tuxunopen.shortcut"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Diagnostic (v10.184.0): a pending crash record
        // routes to the standalone crash page BEFORE
        // the store (and its startup work) starts, so
        // its buttons cannot die with the store.
        val fromCrashPage = try {
            intent?.getBooleanExtra(
                CrashReportActivity.EXTRA_FROM_CRASH_PAGE, false
            ) == true
        } catch (_: Throwable) {
            false
        }
        if (!fromCrashPage) {
            val pending = try {
                java.io.File(filesDir, "crash-pending").exists()
            } catch (_: Throwable) {
                false
            }
            if (pending) {
                try {
                    startActivity(
                        Intent(this, CrashReportActivity::class.java)
                    )
                    finish()
                    return
                } catch (_: Throwable) {
                }
            }
        }
        enableEdgeToEdge()
        // splash-screen (v10.555.0): the recents
        // card gets the store name, the cat icon
        // and a header colour matching the
        // current light/dark setting, instead of
        // whatever the system guesses. Failure
        // on an odd system build never blocks
        // startup.
        try {
            val night = (resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
            @Suppress("DEPRECATION")
            setTaskDescription(
                ActivityManager.TaskDescription(
                    "TuxunOpen",
                    R.mipmap.ic_launcher,
                    if (night) 0xFF101410.toInt()
                    else 0xFFF4F7F4.toInt(),
                )
            )
        } catch (_: Throwable) {
        }
        // Guard (v10.3.0): MainActivity is exported;
        // cold start applies the same shortcut
        // whitelist onNewIntent already had, so an
        // arbitrary extra never reaches StoreRoot.
        val shortcut = try {
            intent?.getStringExtraEntry(EXTRA_SHORTCUT)
        } catch (_: Exception) {
            null
        }
        val sharedText = try {
            sharedTextOrNull(intent)
        } catch (_: Exception) {
            null
        }
        // process-text (v10.538.0):
        // selected text lands through
        // the same match-or-search
        // pipeline as share-in, with
        // its origin kept for the note.
        val selectedText = try {
            selectedTextOrNull(intent)
        } catch (_: Exception) {
            null
        }
        val apkUri = try {
            apkUriOrNull(intent)
        } catch (_: Exception) {
            null
        }
        // market-link (v10.539.0): a
        // store link lands through the
        // same match-or-search pipeline
        // as share-in, origin kept.
        val marketText = try {
            marketLinkTextOrNull(intent)
        } catch (_: Exception) {
            null
        }
        setContent {
            StoreRoot(
                shortcut?.takeIfEntry {
                    isKnownShortcutTarget(it)
                },
                sharedText ?: selectedText
                    ?: marketText,
                apkUri,
                sharedText == null &&
                    selectedText != null,
                sharedText == null &&
                    selectedText == null &&
                    marketText != null,
            )
        }
        // Slim (v6.22.0): shortcut install (IPC) and the
        // notification permission ask used to run before
        // the first frame; both now wait until after it.
        window.decorView.post {
            if (StartupGuard.safeMode) return@post
            installDynamicShortcuts()
            if (SharedSdkInt >=
                SharedVersionCodeTiramisu &&
                ContextCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(
                    arrayOfDirect(Manifest.permission.POST_NOTIFICATIONS),
                    1
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Guard (v9.8.0): MainActivity is exported, so
        // any app can send an explicit intent here.
        // Only a known shortcut target re-runs
        // StoreRoot; anything else must not recreate
        // the activity and throw away scroll/state.
        val apkUri = try {
            apkUriOrNull(intent)
        } catch (_: Exception) {
            null
        }
        if (apkUri != null) {
            setIntent(intent)
            recreate()
            return
        }
        val sharedText = try {
            sharedTextOrNull(intent)
        } catch (_: Exception) {
            null
        }
        if (sharedText != null) {
            setIntent(intent)
            recreate()
            return
        }
        val selectedText = try {
            selectedTextOrNull(intent)
        } catch (_: Exception) {
            null
        }
        if (selectedText != null) {
            setIntent(intent)
            recreate()
            return
        }
        val marketText = try {
            marketLinkTextOrNull(intent)
        } catch (_: Exception) {
            null
        }
        if (marketText != null) {
            setIntent(intent)
            recreate()
            return
        }
        val target = try {
            intent.getStringExtraEntry(EXTRA_SHORTCUT)
        } catch (_: Exception) {
            null
        }
        if (!isKnownShortcutTarget(target)) {
            return
        }
        setIntent(intent)
        recreate()
    }

    /**
     * Long-press launcher shortcuts (v1.7.0), dynamic so no
     * manifest/res change is needed: 查看更新 / 我的收藏 /
     * 为你推荐 / 收藏夹分享. Each opens the real page via
     * [EXTRA_SHORTCUT]. A desktop widget would need a
     * manifest receiver + res layout, so it is not faked.
     */
    private fun installDynamicShortcuts() {
        try {
            val manager = getSystemService(
                ShortcutManager::class.java,
            ) ?: return
            // Perf (v10.24.0): every cold start
            // re-installed the same four dynamic
            // shortcuts over IPC (icon objects and
            // all). When the installed ids and
            // labels already match exactly, skip;
            // a missing/renamed entry (or a fresh
            // install) still installs as before.
            // Same four entries, same targets.
            val wanted = listOfEntry(
                "updates" to "查看更新",
                "favorites" to "我的收藏",
                "recommend" to "为你推荐",
                "fav-share" to "收藏夹分享",
            ).takeEntry(
                manager.maxShortcutCountPerActivity
            )
            val installed = manager.dynamicShortcuts
            var alreadyRight =
                installed.sizeEntry() == wanted.sizeEntry()
            if (alreadyRight) {
                for (info in installed) {
                    var matched = false
                    for ((id, label) in wanted) {
                        if (info.id == id &&
                            info.shortLabel?.toStringEntry() ==
                            label
                        ) {
                            matched = true
                            break
                        }
                    }
                    if (!matched) {
                        alreadyRight = false
                        break
                    }
                }
            }
            if (alreadyRight) return
            fun shortcut(
                id: String,
                label: String,
                iconRes: Int,
            ): ShortcutInfo {
                val target = intentEntry(
                    this, MainActivity::class.java,
                ).applyEntry {
                    action = SharedIntentActionView
                    putExtra(EXTRA_SHORTCUT, id)
                }
                return ShortcutInfo.Builder(this, id)
                    .setShortLabel(label)
                    .setLongLabel(label)
                    .setIcon(
                        Icon
                            .createWithResource(this, iconRes)
                    )
                    .setIntent(target)
                    .build()
            }
            manager.dynamicShortcuts = listOfEntry(
                shortcut(
                    "updates", "查看更新",
                    android.R.drawable.stat_notify_sync,
                ),
                shortcut(
                    "favorites", "我的收藏",
                    android.R.drawable.btn_star_big_on,
                ),
                shortcut(
                    "recommend", "为你推荐",
                    android.R.drawable.ic_menu_compass,
                ),
                shortcut(
                    "fav-share", "收藏夹分享",
                    android.R.drawable.ic_menu_share,
                ),
            ).takeEntry(manager.maxShortcutCountPerActivity)
        } catch (e: Exception) {
            AppLog.log(
                this, "快捷方式设置失败：${e.messageEntry()}"
            )
        }
    }
}

private enum class Tab { HOME, CATEGORY, UPDATES, MY }

// Perf (v10.27.0): the AnimatedContent target
// was a fresh list (plus backing array) on every
// root recomposition, and its equality walked the
// list. One small holder carries the same seven
// nav states with the same equality verdict, so
// transitions and pages are unchanged.
@Immutable
private data class NavTarget(
    val tab: Tab,
    val detailApp: CatalogApp?,
    val searching: Boolean,
    val comparing: Boolean,
    val depthOpen: Boolean,
    val recommendOpen: Boolean,
    val depthInitial: String?,
    // detail-return-origin (v10.374.0):
    // compare opened from a detail page
    // sits over it; without this the
    // AnimatedContent target would not
    // change when detail-over-compare
    // flips to compare-over-detail.
    val compareOverDetail: Boolean
)

@Composable
private fun StoreRoot(
    shortcut: String? = null,
    sharedText: String? = null,
    apkUri: String? = null,
    fromSelection: Boolean = false,
    fromMarketLink: Boolean = false,
) {
    val context = appContextEntry()
    val scope = appCoroutineScopeEntry()
    val state = rememberEntry { StoreState(context.applicationContext, scope) }
    // keep-awake-while-downloading
    // (v10.469.0): while the switch
    // is on and a download is really
    // moving, this window keeps the
    // screen on; the moment that
    // stops, or this root leaves,
    // the flag is cleared and the
    // screen follows the system
    // timeout again. Window-level
    // only: no wake-lock permission,
    // other apps and the power
    // button are untouched, and
    // downloads never depended on
    // the screen being on.
    val keepAwakeView =
        androidx.compose.ui.platform.LocalView.current
    val keepAwakeNow = state.keepScreenAwakeNow()
    DisposableEffect(keepAwakeView, keepAwakeNow) {
        keepAwakeView.keepScreenOn = keepAwakeNow
        onDispose {
            keepAwakeView.keepScreenOn = false
        }
    }
    // v1.7.0 dynamic-shortcut landing: open the real page the
    // long-press entry named, everything else starts at home.
    var tab by rememberEntry {
        mutableStateEntry(
            // start-tab (v10.468.0): a
            // plain launch lands on the
            // page picked in settings; a
            // named shortcut still goes
            // where it names.
            if (shortcut == null) {
                when (state.startTab) {
                    "category" -> Tab.CATEGORY
                    "updates" -> Tab.UPDATES
                    "my" -> Tab.MY
                    else -> Tab.HOME
                }
            } else {
                when (shortcut) {
                    "updates" -> Tab.UPDATES
                    "favorites", "fav-share",
                    "notifications", "queue" -> Tab.MY
                    else -> Tab.HOME
                }
            }
        )
    }
    var detailApp by rememberEntry { mutableStateEntry<CatalogApp?>(null) }
    var searching by rememberFalseStateEntry()
    var myPage by rememberEntry {
        mutableStateEntry(
            when (shortcut) {
                "favorites" -> SharedMyPageFavorites
                "fav-share" -> SharedMyPageFavShare
                "notifications" -> SharedMyPageInbox
                // download-progress-notification
                // (v10.531.0): tapping the
                // progress/failure notification
                // lands on the download queue.
                "queue" -> SharedMyPageQueue
                else -> SharedMyPageRoot
            }
        )
    }
    var comparing by rememberFalseStateEntry()
    // detail-return-origin (v10.374.0)
    var compareOverDetail by rememberFalseStateEntry()
    var categoryJump by rememberEntry { mutableStateEntry<String?>(null) }
    // detail-license-chip (v10.518.0):
    // license the detail chip jumped
    // with; cleared when leaving the
    // licenses page so a later manual
    // entry keeps the plain order.
    var licenseJump by rememberEntry { mutableStateEntry<String?>(null) }
    // v1.6.0 overlays: category depth + smart recommendations.
    var depthOpen by rememberFalseStateEntry()
    var depthInitial by rememberEntry { mutableStateEntry<String?>(null) }
    // detail-return-origin (v10.374.0):
    // last chip pick inside depth, kept
    // out of NavTarget so a chip tap does
    // not replay the page transition; it
    // is folded into depthInitial when a
    // detail page opens over depth.
    var depthLastCategory by rememberEntry {
        mutableStateEntry<String?>(null)
    }
    var recommendOpen by rememberEntry {
        mutableStateEntry(shortcut == "recommend")
    }
    // detail-pin-shortcut (v10.444.0): a
    // pinned home-screen icon names one
    // catalog id; open its detail as soon
    // as a loaded catalog contains it. If
    // the bundled/cache catalog lacks it,
    // wait for the online catalog (or its
    // failure) before giving up on home,
    // so a just-added app still lands and
    // a removed app never jumps late.
    var pinnedAppHandled by rememberFalseStateEntry()
    // share-in (v10.521.0): shared text
    // lands once the catalog is in. A
    // unique exact repo/package match
    // opens its detail page; no match
    // waits for the online catalog (or
    // its failure) before falling back
    // to search prefilled, same waiting
    // rule as the pinned icon above, so
    // a just-added app is not missed.
    // apk-open (v10.530.0): the package
    // handed in from outside, shown
    // over everything until closed or
    // its catalog detail opens.
    var apkOpenUri by rememberEntry {
        mutableStateEntry(apkUri)
    }
    // predictive-back (v10.542.0):
    // how far the edge-swipe back
    // gesture has travelled (0 at
    // rest) and which edge it came
    // from; the page being left is
    // shifted and shrunk by this in
    // the draw layer only.
    var backProgress by rememberEntry {
        mutableStateEntry(0f)
    }
    var backFromRight by rememberFalseStateEntry()
    var sharedHandled by rememberFalseStateEntry()
    var sharedQuery by rememberEntry {
        mutableStateEntry<String?>(null)
    }
    // drag-drop (v10.545.0): split
    // screen / small window / desktop
    // mode can drag plain text or an
    // APK file straight into the
    // store. Text lands through the
    // same match-or-search pipeline
    // as share-in, origin kept; an
    // APK goes to the same local
    // ApkOpenScreen as apk-open.
    // Anything else never lights the
    // border and is never accepted.
    var droppedText by rememberEntry {
        mutableStateEntry<String?>(null)
    }
    var droppedHandled by rememberFalseStateEntry()
    var dragHover by rememberFalseStateEntry()
    var dropPermission by rememberEntry {
        mutableStateEntry<android.view.DragAndDropPermissions?>(
            null
        )
    }
    val dropTarget = rememberEntry {
        object : DragAndDropTarget {
            override fun onEntered(
                event: DragAndDropEvent,
            ) {
                dragHover = true
            }

            override fun onExited(
                event: DragAndDropEvent,
            ) {
                dragHover = false
            }

            override fun onEnded(
                event: DragAndDropEvent,
            ) {
                dragHover = false
            }

            override fun onDrop(
                event: DragAndDropEvent,
            ): Boolean {
                dragHover = false
                if (!state.onboardingDone) {
                    return false
                }
                val androidEvent =
                    event.toAndroidDragEvent()
                val clip = androidEvent.clipData
                    ?: return false
                if (clip.itemCount == 0) {
                    return false
                }
                val item = clip.getItemAt(0)
                val uri = item.uri
                if (uri != null) {
                    val scheme = uri.scheme
                    if (scheme != "content" &&
                        scheme != "file"
                    ) {
                        return false
                    }
                    val activity =
                        context as? MainActivity
                            ?: return false
                    try {
                        dropPermission?.release()
                    } catch (_: Throwable) {
                    }
                    // Hold the drag read
                    // permission until the
                    // next drop replaces it;
                    // releasing early could
                    // cut the local copy in
                    // ApkOpenScreen short.
                    dropPermission = try {
                        activity
                            .requestDragAndDropPermissions(
                                androidEvent
                            )
                    } catch (_: Throwable) {
                        null
                    }
                    apkOpenUri = uri.toString()
                    return true
                }
                if (apkOpenUri != null) {
                    return false
                }
                val text = item.text
                    ?.toString()?.trim()
                    ?: return false
                if (text.isEmpty()) {
                    return false
                }
                droppedHandled = false
                droppedText = text.takeEntry(4000)
                return true
            }
        }
    }
    // keyboard-shortcuts (v10.543.0):
    // a hardware keyboard gets the
    // usual store keys: Ctrl+K or
    // Ctrl+F search, Ctrl+1..4 the
    // four main entries, Ctrl+,
    // settings, Ctrl+/ help, Esc
    // steps back one layer by the
    // same rule as the back key.
    // Jumps close the overlays they
    // pass over; onboarding and the
    // opened-APK page never jump.
    val shortcutActivity = context as? MainActivity
    DisposableEffect(shortcutActivity) {
        val activity = shortcutActivity
        if (activity == null) {
            return@DisposableEffect onDispose { }
        }
        val handler: (Int, Boolean) -> Boolean =
            { keyCode, ctrl ->
                if (!ctrl) {
                    // Esc: one layer back,
                    // same order as
                    // PredictiveBackHandler.
                    when {
                        apkOpenUri != null -> {
                            apkOpenUri = null
                            true
                        }
                        !state.onboardingDone ->
                            false
                        comparing &&
                            compareOverDetail -> {
                            comparing = false
                            compareOverDetail =
                                false
                            true
                        }
                        detailApp != null -> {
                            detailApp = null
                            true
                        }
                        comparing -> {
                            comparing = false
                            true
                        }
                        depthOpen -> {
                            depthOpen = false
                            true
                        }
                        recommendOpen -> {
                            recommendOpen = false
                            true
                        }
                        searching -> {
                            searching = false
                            sharedQuery = null
                            true
                        }
                        myPage !=
                            SharedMyPageRoot -> {
                            myPage =
                                SharedMyPageRoot
                            true
                        }
                        else -> false
                    }
                } else if (!state.onboardingDone ||
                    apkOpenUri != null
                ) {
                    false
                } else {
                    when (keyCode) {
                        KeyEvent.KEYCODE_K,
                        KeyEvent.KEYCODE_F -> {
                            if (!searching) {
                                sharedQuery = null
                            }
                            detailApp = null
                            comparing = false
                            compareOverDetail =
                                false
                            depthOpen = false
                            recommendOpen = false
                            searching = true
                            hapticsTickEntry()
                            true
                        }
                        KeyEvent.KEYCODE_1,
                        KeyEvent.KEYCODE_NUMPAD_1,
                        KeyEvent.KEYCODE_2,
                        KeyEvent.KEYCODE_NUMPAD_2,
                        KeyEvent.KEYCODE_3,
                        KeyEvent.KEYCODE_NUMPAD_3,
                        KeyEvent.KEYCODE_4,
                        KeyEvent.KEYCODE_NUMPAD_4 -> {
                            detailApp = null
                            comparing = false
                            compareOverDetail =
                                false
                            depthOpen = false
                            recommendOpen = false
                            searching = false
                            sharedQuery = null
                            licenseJump = null
                            tab = when (keyCode) {
                                KeyEvent.KEYCODE_2,
                                KeyEvent
                                    .KEYCODE_NUMPAD_2 ->
                                    Tab.CATEGORY
                                KeyEvent.KEYCODE_3,
                                KeyEvent
                                    .KEYCODE_NUMPAD_3 ->
                                    Tab.UPDATES
                                KeyEvent.KEYCODE_4,
                                KeyEvent
                                    .KEYCODE_NUMPAD_4 ->
                                    Tab.MY
                                else -> Tab.HOME
                            }
                            if (tab == Tab.MY) {
                                myPage =
                                    SharedMyPageRoot
                            }
                            hapticsTickEntry()
                            true
                        }
                        KeyEvent.KEYCODE_COMMA,
                        KeyEvent.KEYCODE_SLASH -> {
                            detailApp = null
                            comparing = false
                            compareOverDetail =
                                false
                            depthOpen = false
                            recommendOpen = false
                            searching = false
                            sharedQuery = null
                            licenseJump = null
                            myPage =
                                if (keyCode ==
                                    KeyEvent
                                        .KEYCODE_COMMA
                                ) {
                                    SharedMyPageSettings
                                } else {
                                    SharedMyPageHelp
                                }
                            tab = Tab.MY
                            hapticsTickEntry()
                            true
                        }
                        else -> false
                    }
                }
            }
        activity.keyboardShortcutHandler = handler
        onDispose {
            if (activity.keyboardShortcutHandler ===
                handler
            ) {
                activity.keyboardShortcutHandler =
                    null
            }
        }
    }
    launchedEffectEntry(
        state.catalogState,
        sharedHandled,
        droppedText,
        droppedHandled,
    ) {
        // drag-drop (v10.545.0): dropped
        // text takes the same road as
        // shared text, with its own
        // handled flag so a second drop
        // lands again even after a
        // share already landed once.
        val incomingText = droppedText ?: sharedText
        if (incomingText == null) {
            return@launchedEffectEntry
        }
        if (droppedText == null && sharedHandled) {
            return@launchedEffectEntry
        }
        if (droppedText != null && droppedHandled) {
            return@launchedEffectEntry
        }
        val catalogState = state.catalogState
            ?: return@launchedEffectEntry
        if (state.apps.isEmptyEntry()) {
            return@launchedEffectEntry
        }
        val found = sharedTextMatch(
            state.apps, incomingText
        )
        if (found != null) {
            if (droppedText != null) {
                droppedHandled = true
            } else {
                sharedHandled = true
            }
            detailApp = found
        } else if (catalogState.origin ==
            CatalogOrigin.NETWORK ||
            catalogState.refreshError != null
        ) {
            if (droppedText != null) {
                droppedHandled = true
            } else {
                sharedHandled = true
            }
            sharedQuery = sharedTextQuery(
                incomingText
            )
            searching = true
        }
    }
    launchedEffectEntry(
        state.catalogState,
        pinnedAppHandled,
    ) {
        val pinnedId = pinnedAppIdOrNull(shortcut)
        if (pinnedId == null || pinnedAppHandled) {
            return@launchedEffectEntry
        }
        val catalogState = state.catalogState
            ?: return@launchedEffectEntry
        if (state.apps.isEmptyEntry()) {
            return@launchedEffectEntry
        }
        val found = state.appsByIdEntry()[pinnedId]
        if (found != null) {
            pinnedAppHandled = true
            detailApp = found
        } else if (catalogState.origin ==
            CatalogOrigin.NETWORK ||
            catalogState.refreshError != null
        ) {
            pinnedAppHandled = true
        }
    }

    launchedEffectEntry(Unit) {
        Haptics.enabled = state.settings.haptics
        state.startEntry()
        // First frame on screen: record the startup sample once
        // per process (the tracker itself guards repeats).
        androidx.compose.runtime.withFrameNanos { }
        PerfStartupTracker
            .recordFirstFrame(
                context.applicationContext,
                appCount = state.apps.sizeEntry()
                    .takeIfEntry { it > 0 } ?: -1
            )
        // Surviving 20 seconds counts as a stable
        // launch; the next start leaves safe mode.
        kotlinx.coroutines.delay(20_000)
        StartupGuard.markStable(context.applicationContext)
    }
    // v1.8.0 widget data: keep the stored snapshot (update
    // count + recommendations) fresh whenever the catalog,
    // installed set or favorites change, so the home-screen
    // widget provider only ever reads a ready snapshot.
    // Local catalog only, no network, off the main thread.
    launchedEffectEntry(
        state.catalogState?.fetchedAtMillis,
        state.installedTick,
        state.favorites,
    ) {
        if (state.safeMode) return@launchedEffectEntry
        if (state.apps.isEmptyEntry()) return@launchedEffectEntry
        try {
            withIoEntry {
                WidgetDataProvider
                    .refreshAndStore(context.applicationContext)
            }
        } catch (e: Throwable) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            try {
                AppLog.log(
                    context,
                    "小部件数据刷新失败：${e.messageEntry()}"
                )
            } catch (_: Throwable) {
            }
        }
    }
    // Coming back from the system installer: re-read what's installed.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        var firstResume = true
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                // The observer is added while already
                // RESUMED, so the first ON_RESUME is a
                // replay, not a return from installer;
                // it used to clear the installed
                // snapshot and re-trigger widget work
                // during startup (v10.184.0).
                if (firstResume) {
                    firstResume = false
                } else if (!state.safeMode) {
                    state.refreshInstalledEntry()
                    state.refreshIfStaleEntry()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // predictive-back (v10.542.0):
    // the same one-layer-at-a-time
    // rule as the old BackHandler,
    // but the gesture reports its
    // progress first: the page
    // follows the finger, letting
    // go halfway cancels and stays,
    // only a completed swipe (or
    // the back key) steps back.
    PredictiveBackHandler(
        enabled = apkOpenUri != null || comparing ||
            detailApp != null || searching ||
            depthOpen || recommendOpen || myPage != SharedMyPageRoot,
    ) { progress ->
        try {
            progress.collect { event ->
                backFromRight =
                    event.swipeEdge ==
                        androidx.activity.BackEventCompat
                            .EDGE_RIGHT
                backProgress = event.progress
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            backProgress = 0f
            throw e
        }
        backProgress = 0f
        // detail-return-origin (v10.374.0):
        // back steps one layer only. Compare
        // over detail closes first, then
        // the detail page itself (depth /
        // recommend / compare / search
        // stay open underneath), then the
        // origin page.
        when {
            apkOpenUri != null -> apkOpenUri = null
            comparing && compareOverDetail -> {
                comparing = false
                compareOverDetail = false
            }
            detailApp != null -> detailApp = null
            comparing -> comparing = false
            depthOpen -> depthOpen = false
            recommendOpen -> recommendOpen = false
            searching -> {
                searching = false
                sharedQuery = null
            }
            else -> myPage = SharedMyPageRoot
        }
    }

    // Badge count only changes with the catalog, the installed
    // set or the ignore list; do not recount on every recompose
    // (download ticks, tab switches) of the root.
    val updateCount = rememberEntry(
        state.apps, state.installedTick, state.ignoredUpdates,
    ) {
        // Perf (v10.11.0): central cache shared with
        // the home quick entry; the catalog used to
        // be scanned once here and once there for
        // the same number. Same badge number.
        state.updateCountEntry()
    }

    TuxunOpenTheme(
        dynamicColor = state.settings.dynamicColor,
        // Font scale level supersedes the old large-font switch
        // (migrated in FontScaleStore); pass largeFont=false so the
        // factor is never applied twice.
        largeFont = false,
        fontScale = FontScaleStore.factorFontScaleStoreEntry(state.fontScaleLevel),
        darkTheme = when (state.settings.themeMode) {
            1 -> false
            2 -> true
            else -> androidx.compose.foundation.isSystemInDarkTheme()
        },
        amoled = state.amoledDark,
    ) {
        // predictive-back (v10.542.0):
        // smoothed gesture progress;
        // read inside the draw layer
        // below so a swipe never
        // recomposes the whole store.
        val animatedBack = animateFloatEntry(
            targetValue = backProgress,
            animationSpec = SharedFloatSpring,
            label = "predictive-back",
        )
        // drag-drop (v10.545.0): the
        // whole window is the drop
        // target; only plain text and
        // package archives light the
        // theme border, and only after
        // onboarding is done. Text is
        // not accepted while the
        // opened-APK page is up, so a
        // drop never lands hidden
        // underneath it.
        val dropBorderColor = appPrimaryColorEntry()
        AppBoxEntry(
            modifier = Modifier.fillMaxSizeEntry()
                .dragAndDropTarget(
                    shouldStartDragAndDrop = { event ->
                        val types = event.mimeTypes()
                        val isApk = types.contains(
                            "application/vnd.android.package-archive"
                        )
                        val isText = types.contains(
                            "text/plain"
                        )
                        state.onboardingDone &&
                            (isApk ||
                                (isText &&
                                    apkOpenUri == null))
                    },
                    target = dropTarget,
                )
                .then(
                    if (dragHover) {
                        Modifier.border(
                            3.dpEntry(),
                            dropBorderColor,
                        )
                    } else {
                        Modifier
                    }
                )
                .graphicsLayer {
                    val p = animatedBack.value
                        .coerceIn(0f, 1f)
                    if (p > 0f) {
                        val shift = size.width * 0.18f * p
                        translationX =
                            if (backFromRight) -shift else shift
                        scaleX = 1f - 0.08f * p
                        scaleY = 1f - 0.08f * p
                        transformOrigin =
                            TransformOrigin(0.5f, 0.5f)
                        shape = RoundedCornerShape(
                            (28f * p).dpEntry()
                        )
                        clip = true
                    }
                },
        ) {
        // Crash notice dialog removed (v10.184.0):
        // the standalone CrashReportActivity shows
        // the record before the store starts; a
        // dialog inside the store died with it.
        if (apkOpenUri != null) {
            ApkOpenScreen(
                state,
                apkOpenUri ?: "",
                onApp = {
                    detailApp = it
                    apkOpenUri = null
                },
            ) {
                apkOpenUri = null
            }
        } else if (!state.onboardingDone) {
            OnboardingScreen { state.finishOnboardingEntry() }
        } else {
        // navigation-rail (v10.541.0): wide
        // windows (landscape phones, tablets,
        // unfolded foldables) move the four
        // main entries from the bottom bar to
        // a left rail, so the short height is
        // spent on the list, not the bar.
        // Narrow windows keep the bottom bar
        // exactly as before; the show/hide
        // rule (detail/search/compare/depth/
        // recommend hide the nav) is shared.
        BoxWithConstraints(
            modifier = Modifier.fillMaxSizeEntry(),
        ) {
        val wideNav = maxWidth >= 600.dpEntry()
        val showNav = detailApp == null && !searching &&
            !comparing && !depthOpen && !recommendOpen
        Scaffold(
            containerColor = appScaffoldContainerColor(),
            contentColor = appScaffoldContentColor(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                // slim-556: persistent ready-to-install entry;
                // downloaded apps must never get lost while
                // browsing for more. One tap -> queue list
                // with per-app install buttons.
                val readyCount = state.downloads.values.count {
                    it is DownloadState.ReadyToInstall
                }
                AppColumnEntry(modifier = SharedFillMaxWidth) {
                if (readyCount > 0 && showNav) {
                    Button(
                        onClick = {
                            myPage = SharedMyPageQueue
                            tab = Tab.MY
                            hapticsTickEntry()
                        },
                        modifier = SharedFillMaxWidth,
                    ) {
                        Text("已下载 $readyCount 个待安装 · 点这里安装")
                    }
                }
                if (!wideNav && showNav) {
                    NavigationBar(
                        containerColor =
                            appNavigationBarContainerColor(),
                        contentColor =
                            appNavigationBarContentColor(),
                        tonalElevation =
                            NavigationBarDefaults.Elevation,
                        windowInsets =
                            appNavigationBarWindowInsets(),
                    ) {
                        AppNavigationBarItemEntry(
                            selected = tab == Tab.HOME,
                            onClick = {
                                tab = Tab.HOME
                                hapticsTickEntry()
                            },
                            icon = { AppDescribedIconEntry(Icons.Filled.Home, contentDescription = "首页") },
                            label = { AppPlainTextEntry("首页") }
                        )
                        AppNavigationBarItemEntry(
                            selected = tab == Tab.CATEGORY,
                            onClick = {
                                tab = Tab.CATEGORY
                                hapticsTickEntry()
                            },
                            icon = {
                                AppDescribedIconEntry(Icons.Filled.Category, contentDescription = "分类")
                            },
                            label = { AppPlainTextEntry("分类") }
                        )
                        AppNavigationBarItemEntry(
                            selected = tab == Tab.UPDATES,
                            onClick = {
                                tab = Tab.UPDATES
                                hapticsTickEntry()
                            },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        // update-badge
                                        // (v10.472.0):
                                        // the settings
                                        // switch hides
                                        // only this
                                        // badge; the
                                        // count and
                                        // other pages
                                        // are untouched.
                                        if (state.showUpdateBadge &&
                                            updateCount > 0
                                        ) {
                                            BadgeEntry { AppPlainTextEntry(updateCount.toStringEntry()) }
                                        }
                                    },
                                ) {
                                    AppDescribedIconEntry(
                                        Icons.Filled.SystemUpdate,
                                        contentDescription = "更新"
                                    )
                                }
                            },
                            label = { AppPlainTextEntry("更新") }
                        )
                        AppNavigationBarItemEntry(
                            selected = tab == Tab.MY,
                            onClick = {
                                tab = Tab.MY
                                hapticsTickEntry()
                            },
                            icon = {
                                // catalog-freshness-fix
                                // (v10.343.0): no badge on
                                // the my tab; the inbox
                                // unread count lives on
                                // the inbox entry inside.
                                AppDescribedIconEntry(
                                    Icons.Filled.Person,
                                    contentDescription = "我的"
                                )
                            },
                            label = { AppPlainTextEntry("我的") }
                        )
                    }
                }
                }
            },
        ) { padding ->
            AppBoxEntry(
                modifier = Modifier.fillMaxSizeEntry().paddingEntry(padding),
            ) {
            AppRowEntry(
                modifier = Modifier.fillMaxSizeEntry(),
            ) {
                if (wideNav && showNav) {
                    NavigationRail(
                        containerColor =
                            appNavigationBarContainerColor(),
                        contentColor =
                            appNavigationBarContentColor(),
                        windowInsets = WindowInsets(0, 0, 0, 0),
                    ) {
                        NavigationRailItem(
                            selected = tab == Tab.HOME,
                            onClick = {
                                tab = Tab.HOME
                                hapticsTickEntry()
                            },
                            icon = { AppDescribedIconEntry(Icons.Filled.Home, contentDescription = "首页") },
                            label = { AppPlainTextEntry("首页") }
                        )
                        NavigationRailItem(
                            selected = tab == Tab.CATEGORY,
                            onClick = {
                                tab = Tab.CATEGORY
                                hapticsTickEntry()
                            },
                            icon = {
                                AppDescribedIconEntry(Icons.Filled.Category, contentDescription = "分类")
                            },
                            label = { AppPlainTextEntry("分类") }
                        )
                        NavigationRailItem(
                            selected = tab == Tab.UPDATES,
                            onClick = {
                                tab = Tab.UPDATES
                                hapticsTickEntry()
                            },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (state.showUpdateBadge &&
                                            updateCount > 0
                                        ) {
                                            BadgeEntry { AppPlainTextEntry(updateCount.toStringEntry()) }
                                        }
                                    },
                                ) {
                                    AppDescribedIconEntry(
                                        Icons.Filled.SystemUpdate,
                                        contentDescription = "更新"
                                    )
                                }
                            },
                            label = { AppPlainTextEntry("更新") }
                        )
                        NavigationRailItem(
                            selected = tab == Tab.MY,
                            onClick = {
                                tab = Tab.MY
                                hapticsTickEntry()
                            },
                            icon = {
                                AppDescribedIconEntry(
                                    Icons.Filled.Person,
                                    contentDescription = "我的"
                                )
                            },
                            label = { AppPlainTextEntry("我的") }
                        )
                    }
                }
                AppBoxEntry(
                    modifier = Modifier.weight(1f)
                        .fillMaxHeight(),
                ) {
                AnimatedContentEntry(
                    // Target carries the WHOLE nav state
                    // (v2.8.1 crash audit): v2.7.0 keyed the
                    // transition by app id but the content
                    // lambda still read live detailApp /
                    // depthOpen / comparing, so during the
                    // fade the outgoing slot recomposed as
                    // the incoming detail page too — two
                    // detail pages, double screenshot decode,
                    // exactly on card tap. Captured values
                    // below make each slot compose only its
                    // own page.
                    targetState = NavTarget(
                        tab, detailApp, searching, comparing,
                        depthOpen, recommendOpen, depthInitial,
                        compareOverDetail,
                    ),
                    label = "store-nav",
                transitionSpec = { fadeIn() togetherWith fadeOut() using null },
                ) { nav ->
                    val currentTab = nav.tab
                    val app = nav.detailApp
                    val isSearching = nav.searching
                    val isComparing = nav.comparing
                    val isDepth = nav.depthOpen
                    val isRecommend = nav.recommendOpen
                    val capturedDepthInitial = nav.depthInitial
                    // detail-return-origin
                    // (v10.374.0): the origin
                    // page stays open under the
                    // detail page; only compare
                    // opened from detail sits
                    // over it.
                    when {
                        isComparing && nav.compareOverDetail ->
                            CompareScreen(
                                state,
                                onApp = {
                                    detailApp = it
                                    compareOverDetail = false
                                },
                            ) {
                                comparing = false
                                compareOverDetail = false
                            }
                        isDepth && app == null ->
                            CategoryDepthScreen(
                                state,
                                initialCategory =
                                    capturedDepthInitial,
                                onApp = {
                                    depthInitial =
                                        depthLastCategory
                                            ?: capturedDepthInitial
                                    detailApp = it
                                },
                                onCategorySelected = {
                                    depthLastCategory = it
                                },
                                onOpenCategory = { category ->
                                    // depth-open-category
                                    // (v10.447.0): same
                                    // categoryJump road
                                    // as the detail
                                    // category chip;
                                    // close the depth
                                    // overlay so the
                                    // landing is the
                                    // category page.
                                    categoryJump = category
                                    depthOpen = false
                                    tab = Tab.CATEGORY
                                },
                            ) { depthOpen = false }
                        isRecommend && app == null ->
                            SmartRecommendScreen(
                                state,
                                onApp = { detailApp = it },
                            ) { recommendOpen = false }
                        isComparing && app == null ->
                            CompareScreen(
                                state,
                                onApp = {
                                    detailApp = it
                                    compareOverDetail = false
                                },
                            ) {
                                comparing = false
                                compareOverDetail = false
                            }
                        app != null -> {
                            launchedEffectEntry(app.id) {
                                state.markViewedEntry(app)
                            }
                            DetailScreen(
                                state,
                                app,
                                { detailApp = it },
                                onCompare = {
                                    comparing = true
                                    compareOverDetail = true
                                },
                                onCategory = { category ->
                                    // detail-category-chip
                                    // (v10.382.0): jump to
                                    // the category tab with
                                    // this category picked;
                                    // close every overlay
                                    // the detail sat on so
                                    // the landing is the
                                    // category page itself.
                                    categoryJump = category
                                    detailApp = null
                                    searching = false
                                    comparing = false
                                    compareOverDetail = false
                                    depthOpen = false
                                    recommendOpen = false
                                    tab = Tab.CATEGORY
                                },
                                onLicense = { license ->
                                    // detail-license-chip
                                    // (v10.518.0): same
                                    // overlay-closing road
                                    // as the category
                                    // chip; land on the
                                    // licenses page with
                                    // this license first
                                    // and expanded.
                                    licenseJump = license
                                    detailApp = null
                                    searching = false
                                    comparing = false
                                    compareOverDetail = false
                                    depthOpen = false
                                    recommendOpen = false
                                    myPage =
                                        SharedMyPageLicenses
                                    tab = Tab.MY
                                },
                            ) {
                                detailApp = null
                            }
                        }
                        isSearching -> SearchScreen(
                            state,
                            sharedQuery ?: "",
                            fromSelection,
                            fromMarketLink,
                            droppedText != null,
                        ) { detailApp = it }
                        currentTab == Tab.HOME -> HomeScreen(
                            state,
                            onApp = { detailApp = it },
                            onCategory = { category ->
                                categoryJump = category
                                tab = Tab.CATEGORY
                            },
                            onQuick = { entry ->
                                when (entry) {
                                    QuickEntry.UPDATES ->
                                        tab = Tab.UPDATES
                                    QuickEntry.FAVORITES -> {
                                        myPage = SharedMyPageFavorites
                                        tab = Tab.MY
                                    }
                                    QuickEntry.QUEUE -> {
                                        myPage = SharedMyPageQueue
                                        tab = Tab.MY
                                    }
                                    QuickEntry.OFFLINE_PACKAGES -> {
                                        myPage = SharedMyPageOffline
                                        tab = Tab.MY
                                    }
                                    QuickEntry.COMPARE ->
                                        comparing = true
                                    QuickEntry.SETTINGS -> {
                                        myPage = SharedMyPageSettings
                                        tab = Tab.MY
                                    }
                                }
                            },
                            onCustomizeHome = {
                                myPage = SharedMyPageHomeLayout
                                tab = Tab.MY
                            },
                            onOpenRecommend = {
                                recommendOpen = true
                            },
                            onSearch = { searching = true }
                        )
                        currentTab == Tab.CATEGORY -> CategoryScreen(
                            state,
                            initialCategory = categoryJump,
                            onOpenDepth = { category ->
                                depthInitial = category
                                depthLastCategory = category
                                depthOpen = true
                            },
                        ) {
                            detailApp = it
                        }
                        currentTab == Tab.UPDATES -> UpdatesScreen(
                            state,
                            onApp = { detailApp = it },
                            onOpenChangelog = {
                                myPage = SharedMyPageChangelog
                                tab = Tab.MY
                            }
                        )
                        else -> MyScreen(
                            state,
                            page = myPage,
                            initialLicense = licenseJump,
                            onPage = {
                                myPage = it
                                if (it !=
                                    SharedMyPageLicenses
                                ) {
                                    licenseJump = null
                                }
                            },
                            onApp = { detailApp = it },
                            onCompare = { comparing = true },
                            onCategoryDepth = {
                                depthInitial = null
                                depthLastCategory = null
                                depthOpen = true
                            },
                            onOpenTab = { name ->
                                // "my" means the My root page: reset
                                // the sub-page too, otherwise a jump
                                // from a My sub-page (e.g. the feature
                                // checklist) would visibly do nothing.
                                if (name == "my") {
                                    myPage = SharedMyPageRoot
                                }
                                tab = when (name) {
                                    "category" -> Tab.CATEGORY
                                    "updates" -> Tab.UPDATES
                                    "my" -> Tab.MY
                                    else -> Tab.HOME
                                }
                            }
                        )
                    }
                }
                if (!comparing && !depthOpen && !recommendOpen) {
                    AppColumnEntry(
                        modifier = SharedFillMaxWidth
                            .align(Alignment.BottomCenter),
                    ) {
                        CompareTray(state) { comparing = true }
                    }
                }
                }
            }
            }
        }
        }
        }
        }
        // whats-new (v10.552.0): first open
        // after an upgrade says what this
        // version changed, in the About
        // history's own newest words. It
        // waits while an opened APK is being
        // checked and never covers the
        // intro; whichever page the launch
        // landed on stays underneath, so
        // closing it never reroutes anyone.
        if (state.onboardingDone &&
            state.showWhatsNew &&
            apkOpenUri == null
        ) {
            AppAlertDialogEntry(
                onDismissRequest = {
                    state.dismissWhatsNew()
                },
                title = {
                    AppPlainTextEntry(
                        "这一版改了什么 · v" +
                            SharedAppVersionName
                    )
                },
                text = {
                    AppColumnEntry(
                        modifier = Modifier
                            .verticalScrollWithScrollbarEntry(),
                    ) {
                        AppPlainTextEntry(
                            latestAboutHistoryText()
                        )
                    }
                },
                confirmButton = {
                    AppTextButtonEntry(
                        onClick = {
                            state.dismissWhatsNew()
                        },
                    ) { AppPlainTextEntry("知道了") }
                },
                dismissButton = {
                    AppTextButtonEntry(
                        onClick = {
                            state.dismissWhatsNew()
                            detailApp = null
                            searching = false
                            sharedQuery = null
                            comparing = false
                            compareOverDetail = false
                            depthOpen = false
                            recommendOpen = false
                            myPage = SharedMyPageAbout
                            tab = Tab.MY
                        },
                    ) {
                        AppPlainTextEntry("看版本历程")
                    }
                },
            )
        }
    }
}
