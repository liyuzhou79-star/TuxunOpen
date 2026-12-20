@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android

import com.tuxunopen.android.ui.factorFontScaleStoreEntry
import com.tuxunopen.android.ui.finishOnboardingEntry
import com.tuxunopen.android.ui.initHapticsEntry
import com.tuxunopen.android.ui.markViewedEntry
import com.tuxunopen.android.ui.refreshIfStaleEntry
import com.tuxunopen.android.ui.refreshInstalledEntry
import com.tuxunopen.android.ui.startEntry
import com.tuxunopen.android.ui.updateCountEntry

import com.tuxunopen.android.ui.AppNavigationBarItemEntry
import com.tuxunopen.android.ui.appCoroutineScopeEntry

import com.tuxunopen.android.ui.appContextEntry
import com.tuxunopen.android.ui.rememberFalseStateEntry
import com.tuxunopen.android.ui.appTextButtonColorsEntry
import com.tuxunopen.android.ui.appButtonShapesEntry
import com.tuxunopen.android.ui.AppBoxEntry
import com.tuxunopen.android.ui.AppDescribedIconEntry
import com.tuxunopen.android.ui.AppColumnEntry
import com.tuxunopen.android.ui.AppPlainTextEntry
import com.tuxunopen.android.data.messageDirect

import com.tuxunopen.android.ui.AnimatedContentDirect
import com.tuxunopen.android.ui.BadgeDirect
import com.tuxunopen.android.ui.fillMaxSizeDirect

import com.tuxunopen.android.data.intentDirect

import com.tuxunopen.android.ui.paddingDirect
import com.tuxunopen.android.data.sizeDirect

import com.tuxunopen.android.data.SharedSdkInt
import com.tuxunopen.android.data.SharedVersionCodeTiramisu
import com.tuxunopen.android.ui.SharedMyPageChangelog
import com.tuxunopen.android.ui.SharedMyPageFavShare
import com.tuxunopen.android.ui.SharedMyPageFavorites
import com.tuxunopen.android.ui.SharedMyPageHomeLayout
import com.tuxunopen.android.ui.SharedMyPageOffline
import com.tuxunopen.android.ui.SharedMyPageQueue
import com.tuxunopen.android.ui.SharedMyPageRoot
import com.tuxunopen.android.ui.SharedMyPageSettings
import com.tuxunopen.android.ui.hapticsTickDirect
import com.tuxunopen.android.data.SharedIntentActionView
import com.tuxunopen.android.data.getStringExtraDirect
import com.tuxunopen.android.data.toStringDirect
import com.tuxunopen.android.data.mutableStateDirect
import com.tuxunopen.android.data.withIoDirect

import com.tuxunopen.android.ui.rememberDirect
import com.tuxunopen.android.ui.AppNavigationBarItem
import com.tuxunopen.android.ui.AppDescribedIcon
import com.tuxunopen.android.ui.AppBox
import com.tuxunopen.android.ui.AppColumn
import com.tuxunopen.android.ui.AppPlainText
import com.tuxunopen.android.ui.launchedEffectDirect
import com.tuxunopen.android.ui.appCoroutineScope
import com.tuxunopen.android.ui.appContext

import androidx.compose.runtime.Immutable
import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.ui.CategoryDepthScreen
import com.tuxunopen.android.ui.CategoryScreen
import com.tuxunopen.android.ui.CompareScreen
import com.tuxunopen.android.ui.CompareTray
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
import com.tuxunopen.android.ui.rememberFalseState
import com.tuxunopen.android.ui.appButtonShapes
import com.tuxunopen.android.ui.appTextButtonColors
import com.tuxunopen.android.ui.appNavigationBarContainerColor
import com.tuxunopen.android.ui.appNavigationBarContentColor
import com.tuxunopen.android.ui.appNavigationBarWindowInsets
import com.tuxunopen.android.ui.appScaffoldContainerColor
import com.tuxunopen.android.ui.appScaffoldContentColor
import com.tuxunopen.android.ui.appScaffoldContentWindowInsets
import com.tuxunopen.android.data.takeDirect
import com.tuxunopen.android.data.isEmptyDirect
import com.tuxunopen.android.data.takeIfDirect
import com.tuxunopen.android.data.applyDirect
import com.tuxunopen.android.data.listOfDirect
import com.tuxunopen.android.data.arrayOfDirect

class TuxunOpenApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Performance audit (v1.9.0): earliest mark we can take;
        // the first-frame sample is recorded in StoreRoot.
        com.tuxunopen.android.data.PerfStartupTracker
            .markProcessStart()
        // Record uncaught crashes to the in-app log so a
        // flash-exit leaves a stack trace (v2.7.0).
        com.tuxunopen.android.data.AppLog.installCrashCapture(this)
        Haptics.initHapticsEntry(this)
    }
}

class MainActivity : ComponentActivity() {

    companion object {
        /** Dynamic-shortcut target extra (v1.7.0). Values:
         *  updates / favorites / recommend / fav-share. */
        const val EXTRA_SHORTCUT = "tuxunopen.shortcut"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Guard (v10.3.0): MainActivity is exported;
        // cold start applies the same shortcut
        // whitelist onNewIntent already had, so an
        // arbitrary extra never reaches StoreRoot.
        val shortcut = try {
            intent?.getStringExtraDirect(EXTRA_SHORTCUT)
        } catch (_: Exception) {
            null
        }
        setContent {
            StoreRoot(
                shortcut?.takeIfDirect {
                    it == "updates" ||
                        it == "favorites" ||
                        it == "recommend" ||
                        it == "fav-share"
                },
            )
        }
        // Slim (v6.22.0): shortcut install (IPC) and the
        // notification permission ask used to run before
        // the first frame; both now wait until after it.
        window.decorView.post {
            installDynamicShortcuts()
            if (SharedSdkInt >=
                SharedVersionCodeTiramisu &&
                ContextCompat.checkSelfPermission(
                    this, Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(
                    arrayOfDirect(Manifest.permission.POST_NOTIFICATIONS),
                    1,
                )
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        // Guard (v9.8.0): MainActivity is exported, so
        // any app can send an explicit intent here.
        // Only a known shortcut target re-runs
        // StoreRoot; anything else must not recreate
        // the activity and throw away scroll/state.
        val target = try {
            intent.getStringExtraDirect(EXTRA_SHORTCUT)
        } catch (_: Exception) {
            null
        }
        if (target != "updates" && target != "favorites" &&
            target != "recommend" && target != "fav-share"
        ) {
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
                android.content.pm.ShortcutManager::class.java,
            ) ?: return
            // Perf (v10.24.0): every cold start
            // re-installed the same four dynamic
            // shortcuts over IPC (icon objects and
            // all). When the installed ids and
            // labels already match exactly, skip;
            // a missing/renamed entry (or a fresh
            // install) still installs as before.
            // Same four entries, same targets.
            val wanted = listOfDirect(
                "updates" to "查看更新",
                "favorites" to "我的收藏",
                "recommend" to "为你推荐",
                "fav-share" to "收藏夹分享",
            ).takeDirect(
                manager.maxShortcutCountPerActivity,
            )
            val installed = manager.dynamicShortcuts
            var alreadyRight =
                installed.sizeDirect() == wanted.sizeDirect()
            if (alreadyRight) {
                for (info in installed) {
                    var matched = false
                    for ((id, label) in wanted) {
                        if (info.id == id &&
                            info.shortLabel?.toStringDirect() ==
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
            ): android.content.pm.ShortcutInfo {
                val target = intentDirect(
                    this, MainActivity::class.java,
                ).applyDirect {
                    action = SharedIntentActionView
                    putExtra(EXTRA_SHORTCUT, id)
                }
                return android.content.pm.ShortcutInfo.Builder(this, id)
                    .setShortLabel(label)
                    .setLongLabel(label)
                    .setIcon(
                        android.graphics.drawable.Icon
                            .createWithResource(this, iconRes),
                    )
                    .setIntent(target)
                    .build()
            }
            manager.dynamicShortcuts = listOfDirect(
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
            ).takeDirect(manager.maxShortcutCountPerActivity)
        } catch (e: Exception) {
            com.tuxunopen.android.data.AppLog.log(
                this, "快捷方式设置失败：${e.messageDirect()}",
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
)

@Composable
private fun StoreRoot(shortcut: String? = null) {
    val context = appContextEntry()
    val scope = appCoroutineScopeEntry()
    val state = rememberDirect { StoreState(context.applicationContext, scope) }
    // v1.7.0 dynamic-shortcut landing: open the real page the
    // long-press entry named, everything else starts at home.
    var tab by rememberDirect {
        mutableStateDirect(
            when (shortcut) {
                "updates" -> Tab.UPDATES
                "favorites", "fav-share" -> Tab.MY
                else -> Tab.HOME
            },
        )
    }
    var detailApp by rememberDirect { mutableStateDirect<CatalogApp?>(null) }
    var searching by rememberFalseStateEntry()
    var myPage by rememberDirect {
        mutableStateDirect(
            when (shortcut) {
                "favorites" -> SharedMyPageFavorites
                "fav-share" -> SharedMyPageFavShare
                else -> SharedMyPageRoot
            },
        )
    }
    var comparing by rememberFalseStateEntry()
    var categoryJump by rememberDirect { mutableStateDirect<String?>(null) }
    // v1.6.0 overlays: category depth + smart recommendations.
    var depthOpen by rememberFalseStateEntry()
    var depthInitial by rememberDirect { mutableStateDirect<String?>(null) }
    var recommendOpen by rememberDirect {
        mutableStateDirect(shortcut == "recommend")
    }

    launchedEffectDirect(Unit) {
        Haptics.enabled = state.settings.haptics
        state.startEntry()
        // First frame on screen: record the startup sample once
        // per process (the tracker itself guards repeats).
        androidx.compose.runtime.withFrameNanos { }
        com.tuxunopen.android.data.PerfStartupTracker
            .recordFirstFrame(
                context.applicationContext,
                appCount = state.apps.sizeDirect()
                    .takeIfDirect { it > 0 } ?: -1,
            )
    }
    // v1.8.0 widget data: keep the stored snapshot (update
    // count + recommendations) fresh whenever the catalog,
    // installed set or favorites change, so the home-screen
    // widget provider only ever reads a ready snapshot.
    // Local catalog only, no network, off the main thread.
    launchedEffectDirect(
        state.catalogState?.fetchedAtMillis,
        state.installedTick,
        state.favorites,
    ) {
        if (state.apps.isEmptyDirect()) return@launchedEffectDirect
        try {
            withIoDirect {
                com.tuxunopen.android.data.WidgetDataProvider
                    .refreshAndStore(context.applicationContext)
            }
        } catch (e: Exception) {
            com.tuxunopen.android.data.AppLog.log(
                context,
                "小部件数据刷新失败：${e.messageDirect()}",
            )
        }
    }
    // Coming back from the system installer: re-read what's installed.
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                state.refreshInstalledEntry()
                state.refreshIfStaleEntry()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(
        enabled = comparing || detailApp != null || searching ||
            depthOpen || recommendOpen || myPage != SharedMyPageRoot,
    ) {
        when {
            depthOpen -> depthOpen = false
            recommendOpen -> recommendOpen = false
            comparing -> comparing = false
            detailApp != null -> detailApp = null
            searching -> searching = false
            else -> myPage = SharedMyPageRoot
        }
    }

    // Badge count only changes with the catalog, the installed
    // set or the ignore list; do not recount on every recompose
    // (download ticks, tab switches) of the root.
    val updateCount = rememberDirect(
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
        // Slim (v6.23.0): the crash record file (up to
        // 256KB) used to be read synchronously during the
        // first composition; read it on IO and let the
        // dialog appear a beat later, same content.
        var crashNotice by rememberDirect {
            mutableStateDirect<String?>(null)
        }
        launchedEffectDirect(Unit) {
            crashNotice = withIoDirect {
                com.tuxunopen.android.data.AppLog
                    .lastCrash(context)
            }
        }
        if (crashNotice != null) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = {
                    com.tuxunopen.android.data.AppLog
                        .clearLastCrash(context)
                    crashNotice = null
                },
                title = { AppPlainTextEntry("上次闪退已记录") },
                text = {
                    AppPlainTextEntry(
                        "商店上次异常退出了，原因已写进日志。" +
                            "到「我的 → 关于 → 导出日志」" +
                            "把日志发出来，就能定位是哪一步崩的。",
                    )
                },
                confirmButton = {
                    androidx.compose.material3.TextButton(
                        onClick = {
                            com.tuxunopen.android.data.AppLog
                                .clearLastCrash(context)
                            crashNotice = null
                        },
                        colors = appTextButtonColorsEntry(),
                        shapes = appButtonShapesEntry(),
                    ) { AppPlainTextEntry("知道了") }
                },
            )
        }
        if (!state.onboardingDone) {
            OnboardingScreen { state.finishOnboardingEntry() }
        } else {
        Scaffold(
            containerColor = appScaffoldContainerColor(),
            contentColor = appScaffoldContentColor(),
            contentWindowInsets =
                appScaffoldContentWindowInsets(),
            bottomBar = {
                if (detailApp == null && !searching && !comparing &&
                    !depthOpen && !recommendOpen
                ) {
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
                                hapticsTickDirect()
                            },
                            icon = { AppDescribedIconEntry(Icons.Filled.Home, contentDescription = "首页") },
                            label = { AppPlainTextEntry("首页") },
                        )
                        AppNavigationBarItemEntry(
                            selected = tab == Tab.CATEGORY,
                            onClick = {
                                tab = Tab.CATEGORY
                                hapticsTickDirect()
                            },
                            icon = {
                                AppDescribedIconEntry(Icons.Filled.Category, contentDescription = "分类")
                            },
                            label = { AppPlainTextEntry("分类") },
                        )
                        AppNavigationBarItemEntry(
                            selected = tab == Tab.UPDATES,
                            onClick = {
                                tab = Tab.UPDATES
                                hapticsTickDirect()
                            },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (updateCount > 0) {
                                            BadgeDirect { AppPlainTextEntry(updateCount.toStringDirect()) }
                                        }
                                    },
                                ) {
                                    AppDescribedIconEntry(
                                        Icons.Filled.SystemUpdate,
                                        contentDescription = "更新",
                                    )
                                }
                            },
                            label = { AppPlainTextEntry("更新") },
                        )
                        AppNavigationBarItemEntry(
                            selected = tab == Tab.MY,
                            onClick = {
                                tab = Tab.MY
                                hapticsTickDirect()
                            },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (state.inboxUnread > 0) {
                                            BadgeDirect {
                                                AppPlainTextEntry(
                                                    state.inboxUnread
                                                        .toStringDirect(),
                                                )
                                            }
                                        }
                                    },
                                ) {
                                    AppDescribedIconEntry(
                                        Icons.Filled.Person,
                                        contentDescription = "我的",
                                    )
                                }
                            },
                            label = { AppPlainTextEntry("我的") },
                        )
                    }
                }
            },
        ) { padding ->
            AppBoxEntry(
                modifier = Modifier.fillMaxSizeDirect().paddingDirect(padding),
            ) {
                AnimatedContentDirect(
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
                    when {
                        isDepth -> CategoryDepthScreen(
                            state,
                            initialCategory = capturedDepthInitial,
                            onApp = {
                                detailApp = it
                                depthOpen = false
                            },
                        ) { depthOpen = false }
                        isRecommend -> SmartRecommendScreen(
                            state,
                            onApp = {
                                detailApp = it
                                recommendOpen = false
                            },
                        ) { recommendOpen = false }
                        isComparing -> CompareScreen(
                            state,
                            onApp = {
                                detailApp = it
                                comparing = false
                            },
                        ) { comparing = false }
                        app != null -> {
                            launchedEffectDirect(app.id) {
                                state.markViewedEntry(app)
                            }
                            DetailScreen(
                                state,
                                app,
                                { detailApp = it },
                                onCompare = { comparing = true },
                            ) {
                                detailApp = null
                            }
                        }
                        isSearching -> SearchScreen(state) { detailApp = it }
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
                            onSearch = { searching = true },
                        )
                        currentTab == Tab.CATEGORY -> CategoryScreen(
                            state,
                            initialCategory = categoryJump,
                            onOpenDepth = { category ->
                                depthInitial = category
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
                            },
                        )
                        else -> MyScreen(
                            state = state,
                            page = myPage,
                            onPage = { myPage = it },
                            onApp = { detailApp = it },
                            onCompare = { comparing = true },
                            onCategoryDepth = {
                                depthInitial = null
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
                            },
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
