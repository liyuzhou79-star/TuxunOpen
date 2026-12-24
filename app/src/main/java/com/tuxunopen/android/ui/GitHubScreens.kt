@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.tuxunopen.android.ui

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.ui.graphics.ImageBitmap

import com.tuxunopen.android.data.cachedUserGitHubAuthEntry
import com.tuxunopen.android.data.clearGitHubAuthEntry
import com.tuxunopen.android.data.fetchUserGitHubAuthEntry
import com.tuxunopen.android.data.isStarredGitHubAuthEntry
import com.tuxunopen.android.data.plainFailureGitHubAuthEntry
import com.tuxunopen.android.data.pollTokenGitHubAuthEntry
import com.tuxunopen.android.data.repoOfGitHubAuthEntry
import com.tuxunopen.android.data.requestDeviceCodeGitHubAuthEntry
import com.tuxunopen.android.data.saveTokenGitHubAuthEntry
import com.tuxunopen.android.data.saveUserGitHubAuthEntry
import com.tuxunopen.android.data.setStarredGitHubAuthEntry
import com.tuxunopen.android.data.starredReposGitHubAuthEntry
import com.tuxunopen.android.data.tokenGitHubAuthEntry
import com.tuxunopen.android.data.starredSummaryText
import com.tuxunopen.android.data.starredRowStatusText
import com.tuxunopen.android.data.starredUnmatchedHeadText
import com.tuxunopen.android.data.starredSearchFoundText
import com.tuxunopen.android.data.starredSearchEmptyText
import com.tuxunopen.android.data.containsEntry
import com.tuxunopen.android.data.trimEntry
import com.tuxunopen.android.data.takeEntry
import com.tuxunopen.android.data.starredUnmatchedNoteText
import com.tuxunopen.android.data.starredUnmatchedMoreButtonText
import com.tuxunopen.android.data.starredUnmatchedCollapseButtonText
import com.tuxunopen.android.data.starredFavoriteButtonText
import com.tuxunopen.android.data.starredFavoriteConfirmTitleText
import com.tuxunopen.android.data.starredFavoriteConfirmText
import com.tuxunopen.android.data.starredFavoriteConfirmButtonText
import com.tuxunopen.android.data.starredFavoriteFeedbackText
import com.tuxunopen.android.data.starredDownloadConfirmText
import com.tuxunopen.android.data.starredDownloadConfirmButtonText
import com.tuxunopen.android.data.starredUnstarButtonText
import com.tuxunopen.android.data.starredUnstarConfirmTitleText
import com.tuxunopen.android.data.starredUnstarConfirmText
import com.tuxunopen.android.data.starredUnstarConfirmButtonText
import com.tuxunopen.android.data.starredUnstarFeedbackText
import com.tuxunopen.android.data.starredUnstarOfflineText
import com.tuxunopen.android.data.detailStarOfflineButtonText
import com.tuxunopen.android.data.detailStarOfflineNoteText
import com.tuxunopen.android.data.githubOfflinePageText
import com.tuxunopen.android.data.githubOfflineRefreshButtonText
import com.tuxunopen.android.data.githubOfflineLoginButtonText
import com.tuxunopen.android.data.formatSizeEntry
import com.tuxunopen.android.data.linkedHashSetEntry
import com.tuxunopen.android.data.emptyListEntry

import com.tuxunopen.android.data.delayEntry

import com.tuxunopen.android.data.hashMapEntry

import com.tuxunopen.android.data.arrayListEntry
import com.tuxunopen.android.data.tripleEntry

import com.tuxunopen.android.data.spEntry
import com.tuxunopen.android.data.firstEntry
import com.tuxunopen.android.data.secondEntry
import com.tuxunopen.android.data.sizeEntry

import com.tuxunopen.android.data.elapsedRealtimeEntry
import com.tuxunopen.android.data.cancelEntry
import com.tuxunopen.android.data.addEntry

import com.tuxunopen.android.data.mutableStateEntry
import com.tuxunopen.android.data.launchEntry
import com.tuxunopen.android.data.withIoEntry

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.letEntry
import com.tuxunopen.android.data.GitHubAuth
import com.tuxunopen.android.data.lowercaseEntry
import com.tuxunopen.android.data.substringEntry
import com.tuxunopen.android.data.indexOfEntry
import com.tuxunopen.android.data.isEmptyEntry
import com.tuxunopen.android.data.isNotEmptyEntry
import com.tuxunopen.android.data.isNotBlankEntry
import kotlinx.coroutines.Job

// Perf (v10.18.0): every starred-shelf load
// re-parsed every catalog entry's repo name to
// rebuild the repo -> app table on IO. One cache
// keyed by the catalog list's identity serves
// repeats; a refresh swaps the list and it
// rebuilds once. First app per repo wins, same
// shelf, same unmatched count. The holder swaps
// as a single volatile reference, so concurrent
// loads never see a mismatched pair.
private class RepoIndexCache(
    val apps: List<CatalogApp>,
    val byRepo: Map<String, CatalogApp>
)

@Volatile
private var repoIndexCache: RepoIndexCache? = null

private fun repoIndexFor(
    apps: List<CatalogApp>,
): Map<String, CatalogApp> {
    val cached = repoIndexCache
    if (cached != null && cached.apps === apps) {
        return cached.byRepo
    }
    // Perf (v8.6.0): one entry per GitHub-sourced
    // app; presized instead of rehash-growing.
    val byRepo = hashMapEntry<String, CatalogApp>(apps.sizeEntry())
    for (app in apps) {
        val repo = GitHubAuth.repoOfGitHubAuthEntry(app)
            ?.lowercaseEntry()
        if (repo != null && repo !in byRepo) {
            byRepo[repo] = app
        }
    }
    repoIndexCache = RepoIndexCache(apps, byRepo)
    return byRepo
}

/**
 * GitHub account page (v6.85.0): device-code sign-in, the
 * signed-in account, and the "我星标的" shelf matched against
 * the catalog. One scroll column, plain words, every failure
 * said out loud with a way to retry.
 */
@Composable
internal fun GitHubScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val context = appContextEntry()
    val clipboard = appClipboardManagerEntry()
    val scope = appCoroutineScopeEntry()
    var user by rememberEntry { mutableStateEntry(GitHubAuth.cachedUserGitHubAuthEntry(context)) }
    var signedIn by rememberEntry {
        mutableStateEntry(GitHubAuth.tokenGitHubAuthEntry(context) != null)
    }
    var device by rememberNullState<GitHubAuth.DeviceCode>()
    var busy by rememberFalseStateEntry()
    var message by rememberNullState<String>()
    var starredApps by rememberEntry { mutableStateEntry<List<CatalogApp>?>(null) }
    // starred-unmatched-list (v10.352.0):
    // starred repos with no catalog entry,
    // in starred order; the count shown
    // anywhere is this list's size.
    var unmatchedRepos by rememberEntry {
        mutableStateEntry<List<String>>(emptyListEntry())
    }
    var pollJob by rememberNullState<Job>()
    // starred-favorite-all (v10.371.0)
    var confirmStarredFavorite by
        rememberFalseStateEntry()
    // starred-download-confirm (v10.418.0)
    var confirmStarredDownload by
        rememberFalseStateEntry()
    // starred-unstar-row (v10.457.0):
    // confirm target (repo, shown
    // name, in-catalog or not) and
    // the repo whose unstar request
    // is in flight, lowercased.
    var unstarRepo by rememberNullState<String>()
    var unstarName by rememberNullState<String>()
    var unstarInCatalog by
        rememberFalseStateEntry()
    var unstarBusyRepo by
        rememberNullState<String>()
    // starred-unmatched-more
    // (v10.493.0): how many extra
    // forty-row steps of the
    // unmatched list are shown;
    // saveable so a detail
    // round-trip keeps the place.
    var unmatchedMoreSteps by
        rememberSaveableZeroIntState()
    // starred-search (v10.516.0):
    // filters the already-fetched
    // shelf in place; saveable so a
    // detail round-trip keeps it.
    var starredQuery by
        rememberSaveableEmptyStringStateEntry()

    fun stopPolling() {
        pollJob?.cancelEntry()
        pollJob = null
        device = null
        busy = false
    }

    fun loadStarred() {
        // github-offline-guard
        // (v10.478.0): never send
        // the shelf request while
        // offline mode is on.
        if (state.offlineMode) {
            message = githubOfflinePageText(true)
            return
        }
        val token = GitHubAuth.tokenGitHubAuthEntry(context) ?: return
        busy = true
        scope.launchEntry {
            try {
                // Perf (v10.11.0): matching used to
                // run back on the main thread after
                // the fetch, parsing every catalog
                // entry's repo name to build the
                // table. Snapshot the catalog here
                // and match on IO with the fetch;
                // same shelf, same unmatched count.
                val appsSnapshot = state.apps
                val matchPair = withIoEntry {
                    val repos = GitHubAuth.starredReposGitHubAuthEntry(token)
                    // Perf (v10.18.0): cached repo
                    // table, see repoIndexFor; same
                    // matching.
                    val byRepo = repoIndexFor(appsSnapshot)
                    val matched = arrayListEntry<CatalogApp>(repos.sizeEntry())
                    val unmatched = arrayListEntry<String>()
                    for (repo in repos) {
                        val app = byRepo[repo]
                        if (app != null) {
                            matched.addEntry(app)
                        } else {
                            unmatched.addEntry(repo)
                        }
                    }
                    matched to unmatched
                }
                starredApps = matchPair.firstEntry()
                unmatchedRepos = matchPair.secondEntry()
                message = null
            } catch (e: GitHubAuth.HttpError) {
                if (e.code == 401) {
                    GitHubAuth.clearGitHubAuthEntry(context)
                    signedIn = false
                    user = null
                    starredApps = null
                    unmatchedRepos = emptyListEntry()
                    message = "登录过期了，请重新登录"
                } else {
                    message = "星标名单没拉下来（${e.code}），点重试"
                }
            } catch (e: Exception) {
                message = GitHubAuth.plainFailureGitHubAuthEntry(
                    "星标名单没拉下来", e,
                ) + "，点重试"
            } finally {
                busy = false
            }
        }
    }

    // starred-unstar-row (v10.457.0):
    // unstar straight from the shelf
    // through the same setStarred the
    // detail page uses. Only a GitHub
    // success removes the row; failure
    // keeps it and says why, an
    // expired sign-in clears the token
    // like the shelf load does.
    fun unstarFromShelf(
        repo: String,
        name: String,
    ) {
        if (unstarBusyRepo != null) return
        val token =
            GitHubAuth.tokenGitHubAuthEntry(context)
        if (token == null) {
            GitHubAuth.clearGitHubAuthEntry(context)
            signedIn = false
            user = null
            starredApps = null
            unmatchedRepos = emptyListEntry()
            message = "登录过期了，请重新登录"
            return
        }
        val slash = repo.indexOfEntry('/')
        if (slash <= 0) {
            message = "没成功，这个仓库名读不懂，" +
                "刷新星标名单再试。"
            return
        }
        val owner = repo.substringEntry(0, slash)
        val repoName = repo.substringEntry(slash + 1)
        unstarBusyRepo = repo.lowercaseEntry()
        scope.launchEntry {
            try {
                withIoEntry {
                    GitHubAuth.setStarredGitHubAuthEntry(
                        token, owner, repoName, false
                    )
                }
                val shelfNow = starredApps
                val keptShelf =
                    if (shelfNow == null) {
                        null
                    } else {
                        val out =
                            arrayListEntry<CatalogApp>(
                                shelfNow.sizeEntry()
                            )
                        for (app in shelfNow) {
                            val appRepo = GitHubAuth
                                .repoOfGitHubAuthEntry(app)
                                ?.lowercaseEntry()
                            if (appRepo !=
                                repo.lowercaseEntry()
                            ) {
                                out.addEntry(app)
                            }
                        }
                        out
                    }
                val keptUnmatched =
                    arrayListEntry<String>(
                        unmatchedRepos.sizeEntry()
                    )
                for (entry in unmatchedRepos) {
                    if (entry !=
                        repo.lowercaseEntry()
                    ) {
                        keptUnmatched.addEntry(entry)
                    }
                }
                starredApps = keptShelf
                unmatchedRepos = keptUnmatched
                message = starredUnstarFeedbackText(
                    name,
                    (keptShelf?.sizeEntry() ?: 0) +
                        keptUnmatched.sizeEntry(),
                )
            } catch (e: GitHubAuth.HttpError) {
                if (e.code == 401) {
                    GitHubAuth
                        .clearGitHubAuthEntry(context)
                    signedIn = false
                    user = null
                    starredApps = null
                    unmatchedRepos = emptyListEntry()
                    message = "登录过期了，请重新登录"
                } else {
                    message = "没成功（${e.code}），" +
                        "星标还在，再点一次试试。"
                }
            } catch (e: Exception) {
                message =
                    GitHubAuth.plainFailureGitHubAuthEntry(
                        "没成功，星标还在", e,
                    ) + "，再点一次试试。"
            } finally {
                unstarBusyRepo = null
            }
        }
    }

    fun refreshUser() {
        if (state.offlineMode) return
        val token = GitHubAuth.tokenGitHubAuthEntry(context) ?: return
        scope.launchEntry {
            try {
                val fresh = withIoEntry {
                    GitHubAuth.fetchUserGitHubAuthEntry(token)
                }
                if (fresh.login.isNotBlankEntry()) {
                    user = fresh
                    GitHubAuth.saveUserGitHubAuthEntry(context, fresh)
                }
            } catch (e: GitHubAuth.HttpError) {
                if (e.code == 401) {
                    GitHubAuth.clearGitHubAuthEntry(context)
                    signedIn = false
                    user = null
                    starredApps = null
                    unmatchedRepos = emptyListEntry()
                    message = "登录过期了，请重新登录"
                }
            } catch (_: Exception) {
                // Cached name stays; the shelf load reports
                // network trouble plainly on its own.
            }
        }
    }

    fun startLogin() {
        if (state.offlineMode) {
            message = githubOfflinePageText(false)
            return
        }
        message = null
        busy = true
        pollJob = scope.launchEntry {
            val code = try {
                withIoEntry {
                    GitHubAuth.requestDeviceCodeGitHubAuthEntry()
                }
            } catch (e: Exception) {
                busy = false
                message = GitHubAuth.plainFailureGitHubAuthEntry(
                    "没拿到验证码", e
                )
                return@launchEntry
            }
            device = code
            var interval = code.intervalSeconds
            // Hardening (v10.27.0): the poll
            // deadline ran on the wall clock, so
            // a clock change (or NTP jump) mid-
            // login could expire the code early
            // or stretch polling past its life.
            // Monotonic elapsed time instead;
            // the code lifetime is unchanged.
            val deadline =
                elapsedRealtimeEntry() +
                    code.expiresInSeconds * 1000L
            while (
                elapsedRealtimeEntry() <
                deadline
            ) {
                delayEntry(interval * 1000L)
                when (val result = withIoEntry {
                    GitHubAuth.pollTokenGitHubAuthEntry(code.deviceCode)
                }) {
                    is GitHubAuth.PollResult.Granted -> {
                        // v10.90.0: a token that cannot
                        // be sealed/stored is not a
                        // sign-in; say so plainly.
                        val stored = try {
                            GitHubAuth.saveTokenGitHubAuthEntry(
                                context, result.token
                            )
                            GitHubAuth.tokenGitHubAuthEntry(context) != null
                        } catch (_: Exception) {
                            false
                        }
                        stopPolling()
                        if (!stored) {
                            message = "GitHub 已授权，但登录" +
                                "令牌没存下，重新登录一次"
                            return@launchEntry
                        }
                        signedIn = true
                        message = "登录成功"
                        refreshUser()
                        loadStarred()
                        return@launchEntry
                    }
                    GitHubAuth.PollResult.Pending ->
                        message = null
                    // v10.90.0: keep the code card up
                    // and keep polling through network
                    // hiccups until the code expires.
                    is GitHubAuth.PollResult.Transient ->
                        message = result.message
                    // Cap (v10.4.0): repeated slow-down
                    // answers must not push the poll
                    // sleep past the code's own life.
                    GitHubAuth.PollResult.SlowDown ->
                        interval = minOf(interval + 5, 120)
                    GitHubAuth.PollResult.Expired -> {
                        stopPolling()
                        message = "验证码过期了，重新获取一个"
                        return@launchEntry
                    }
                    GitHubAuth.PollResult.Denied -> {
                        stopPolling()
                        message = "你在 GitHub 上拒绝了登录"
                        return@launchEntry
                    }
                    is GitHubAuth.PollResult.Failed -> {
                        stopPolling()
                        message = result.message
                        return@launchEntry
                    }
                }
            }
            stopPolling()
            message = "验证码过期了，重新获取一个"
        }
    }

    // github-offline-guard
    // (v10.478.0): keyed by the
    // offline switch, so entry
    // while offline sends
    // nothing and coming back
    // with offline off loads
    // the shelf on its own.
    launchedEffectEntry(state.offlineMode) {
        if (state.offlineMode) {
            message =
                githubOfflinePageText(signedIn)
        } else {
            if (message ==
                githubOfflinePageText(true) ||
                message ==
                githubOfflinePageText(false)
            ) {
                message = null
            }
            if (signedIn) {
                refreshUser()
                loadStarred()
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose { pollJob?.cancelEntry() }
    }

    AppColumnFillMaxSize {
        SubTopBarEntry("GitHub 账号", onBack)
        AppColumnSpaced12Entry(modifier = SharedFillMaxSize
                .verticalScrollWithScrollbarEntry()
                .thenEntry(SharedPaddingH16V12)) {
            val currentDevice = device
            when {
                currentDevice != null -> {
                    AppCardEntry(
                        modifier = SharedFillMaxWidth,
                        shape = appExtraLargeShapeEntry(),
                        containerColor = appSurfaceContainerLowColorEntry(),
                    ) {
                        AppColumnCenteredEntry(modifier = SharedPadding22) {
                            AppTitleSemiBoldTextEntry(
                                "在 GitHub 页面输入这个验证码"
                            )
                            SpacerH16Entry()
                            AppTextEntry(
                                currentDevice.userCode,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 40.spEntry(),
                                fontWeight = SharedFontWeightBold,
                                letterSpacing = 4.spEntry(),
                                color = appOnSurfaceColorEntry()
                            )
                            SpacerH16Entry()
                            AppButtonEntry(
                                onClick = {
                                    hapticsTickEntry()
                                    context.safeOpenUrlEntry(
                                        currentDevice.verificationUri
                                    )
                                },
                                modifier = SharedFillMaxWidth,
                            ) {
                                AppPlainTextEntry("打开 GitHub 输入页")
                            }
                            SpacerH8Entry()
                            AppOutlinedButtonEntry(
                                onClick = {
                                    context.safeCopyText(
                                        clipboard,
                                        currentDevice.userCode,
                                        "验证码已复制"
                                    )
                                },
                                modifier = SharedFillMaxWidth,
                            ) {
                                AppPlainTextEntry("复制验证码")
                            }
                            SpacerH16Entry()
                            AppCenterRowEntry(
                            ) {
                                AppLoading20Entry()
                                SpacerW10Entry()
                                AppBodyTextEntry(
                                    "等你在 GitHub 上确认…",
                                    color = appOnSurfaceVariantColorEntry()
                                )
                            }
                            SpacerH8Entry()
                            TextButtonEntry(colors = appTextButtonColorsEntry(), onClick = {
                                stopPolling()
                                message = "已取消登录"
                            }, shapes = appButtonShapesEntry()) {
                                AppPlainTextEntry("取消")
                            }
                        }
                    }
                }
                signedIn -> {
                    AppCardEntry(
                        modifier = SharedFillMaxWidth,
                        shape = appExtraLargeShapeEntry(),
                        containerColor = appSurfaceContainerLowColorEntry(),
                    ) {
                        AppCenterRowEntry(
                            modifier = SharedPadding18,
                        ) {
                            GitHubAvatar(user?.avatarUrl)
                            SpacerW14Entry()
                            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                AppHeadlineBoldTextEntry(
                                    user?.login?.letEntry { "@$it" }
                                        ?: "已登录 GitHub"
                                )
                                AppBodyTextEntry(
                                    "能给店里的 App 点星标了",
                                    color = appOnSurfaceVariantColorEntry()
                                )
                            }
                        }
                    }
                    SectionTitleEntry("我星标的")
                    val shelf = starredApps
                    when {
                        shelf == null && busy -> AppCenterRowEntry(
                        ) {
                            AppLoading20Entry()
                            SpacerW10Entry()
                            AppPlainTextEntry("正在拉你的星标名单…")
                        }
                        shelf == null -> AppOutlinedButtonEntry(
                            onClick = { loadStarred() },
                            enabled =
                                !state.offlineMode,
                            borderEnabled =
                                !state.offlineMode,
                        ) {
                            AppPlainTextEntry(
                                if (state.offlineMode) {
                                    githubOfflineRefreshButtonText()
                                } else {
                                    "重试拉星标名单"
                                }
                            )
                        }
                        shelf.isEmptyEntry() && unmatchedRepos.isEmptyEntry() -> AppLargeTextEntry(
                            "还没星标过店里的 App。去任意 App 的" +
                                "详情页点「给它点星标」。",
                            color = appOnSurfaceVariantColorEntry()
                        )
                        else -> {
                            // starred-download-missing
                            // (v10.282.0): starred but not
                            // installed yet can queue in one
                            // tap; the same list feeds the
                            // count and the download loop.
                            // External entries and anything
                            // already downloading, queued,
                            // verifying or ready to install
                            // never count and never re-queue.
                            val starredNotInstalled =
                                arrayListEntry<CatalogApp>(
                                    shelf.sizeEntry()
                                )
                            // starred-installed-status
                            // (v10.316.0): mutually
                            // exclusive buckets summing
                            // to the shelf total.
                            var starredInstalledCount = 0
                            var starredMissingCount = 0
                            var starredExternalCount = 0
                            // starred-favorite-all
                            // (v10.371.0): the same
                            // pass splits the shelf
                            // into not-yet-favorited
                            // ids and the already-
                            // favorited count; the
                            // two sum to the shelf
                            // total and feed the
                            // button, the confirm
                            // and the import alike.
                            val starredFavMissingIds =
                                linkedHashSetEntry<String>(
                                    shelf.sizeEntry() * 2 + 2
                                )
                            var starredFavAlready = 0
                            // starred-download-confirm
                            // (v10.418.0): size total
                            // over the same target
                            // list; no catalog size
                            // counted separately.
                            var starredMissingBytes = 0L
                            var starredUnknownSize = 0
                            for (app in shelf) {
                                if (app.id in
                                    state.favorites
                                ) {
                                    starredFavAlready++
                                } else {
                                    starredFavMissingIds
                                        .addEntry(app.id)
                                }
                                val dl = state.downloads[app.id]
                                val starredInfo =
                                    state.installedEntry(app)
                                when {
                                    starredInfo != null ->
                                        starredInstalledCount++
                                    app.isExternal ->
                                        starredExternalCount++
                                    else ->
                                        starredMissingCount++
                                }
                                if (!app.isExternal &&
                                    starredInfo == null &&
                                    dl !is DownloadState.Queued &&
                                    dl !is DownloadState.Downloading &&
                                    dl !is DownloadState.Verifying &&
                                    dl !is DownloadState.ReadyToInstall
                                ) {
                                    starredNotInstalled.addEntry(app)
                                    if (app.apkSize > 0) {
                                        starredMissingBytes +=
                                            app.apkSize
                                    } else {
                                        starredUnknownSize++
                                    }
                                }
                            }
                            AppCenterRowEntry {
                                AppBodyTextEntry(
                                    starredSummaryText(
                                        shelf.sizeEntry(),
                                        starredInstalledCount,
                                        starredMissingCount,
                                        starredExternalCount,
                                    ),
                                    modifier =
                                        sharedWeightEntry(1f)
                                )
                                if (starredNotInstalled
                                        .sizeEntry() > 0
                                ) {
                                    SpacerW12Entry()
                                    AppButtonEntry(
                                        onClick = {
                                            if (state.offlineMode) {
                                                message =
                                                    "离线模式开着，" +
                                                        "没有开始下载。" +
                                                        "去「我的 → 设置」" +
                                                        "关掉离线模式再下。"
                                            } else {
                                                // starred-download-confirm
                                                // (v10.418.0):
                                                // count and size
                                                // first, queue
                                                // only on confirm.
                                                confirmStarredDownload =
                                                    true
                                            }
                                            hapticsTickEntry()
                                        },
                                    ) {
                                        AppIconEntry(
                                            IconDownload,
                                            modifier = SharedSize18
                                        )
                                        SpacerW6Entry()
                                        AppPlainTextEntry(
                                            "下载这 " +
                                                starredNotInstalled
                                                    .sizeEntry() +
                                                " 个"
                                        )
                                    }
                                }
                            }
                            if (starredFavMissingIds
                                    .isNotEmptyEntry()
                            ) {
                                AppOutlinedButtonEntry(
                                    modifier =
                                        SharedFillMaxWidth,
                                    onClick = {
                                        confirmStarredFavorite =
                                            true
                                        hapticsTickEntry()
                                    },
                                ) {
                                    AppIconEntry(
                                        IconFavorite,
                                        modifier =
                                            SharedSize18
                                    )
                                    SpacerW6Entry()
                                    AppPlainTextEntry(
                                        starredFavoriteButtonText(
                                            starredFavMissingIds
                                                .sizeEntry()
                                        )
                                    )
                                }
                            }
                            if (confirmStarredFavorite) {
                                AppAlertDialogEntry(
                                    onDismissRequest = {
                                        confirmStarredFavorite =
                                            false
                                    },
                                    title = {
                                        AppPlainTextEntry(
                                            starredFavoriteConfirmTitleText()
                                        )
                                    },
                                    text = {
                                        AppPlainTextEntry(
                                            starredFavoriteConfirmText(
                                                starredFavMissingIds
                                                    .sizeEntry(),
                                                starredFavAlready,
                                            )
                                        )
                                    },
                                    confirmButton = {
                                        AppButtonEntry(
                                            onClick = {
                                                confirmStarredFavorite =
                                                    false
                                                val added =
                                                    state.importFavoritesEntry(
                                                        starredFavMissingIds
                                                    )
                                                message =
                                                    starredFavoriteFeedbackText(
                                                        added,
                                                        starredFavAlready,
                                                    )
                                                hapticsTickEntry()
                                            },
                                        ) {
                                            AppPlainTextEntry(
                                                starredFavoriteConfirmButtonText(
                                                    starredFavMissingIds
                                                        .sizeEntry()
                                                )
                                            )
                                        }
                                    },
                                    dismissButton = {
                                        AppTextButtonEntry(
                                            onClick = {
                                                confirmStarredFavorite =
                                                    false
                                            },
                                        ) {
                                            AppPlainTextEntry(
                                                "先不"
                                            )
                                        }
                                    }
                                )
                            }
                            // starred-download-confirm
                            // (v10.418.0): same target
                            // list as the button count
                            // and the queue loop;
                            // active is the missing
                            // remainder already on
                            // its way.
                            if (confirmStarredDownload) {
                                AppAlertDialogEntry(
                                    onDismissRequest = {
                                        confirmStarredDownload =
                                            false
                                    },
                                    title = {
                                        AppPlainTextEntry(
                                            "下载星标里还没装的？"
                                        )
                                    },
                                    text = {
                                        AppPlainTextEntry(
                                            starredDownloadConfirmText(
                                                starredNotInstalled
                                                    .sizeEntry(),
                                                formatSizeEntry(
                                                    starredMissingBytes
                                                ),
                                                starredUnknownSize,
                                                starredMissingCount -
                                                    starredNotInstalled
                                                        .sizeEntry(),
                                                starredInstalledCount,
                                                starredExternalCount,
                                            )
                                        )
                                    },
                                    confirmButton = {
                                        AppButtonEntry(
                                            onClick = {
                                                confirmStarredDownload =
                                                    false
                                                for (app in
                                                    starredNotInstalled
                                                ) {
                                                    state
                                                        .downloadEntry(app)
                                                }
                                                message =
                                                    "已排队下载 " +
                                                        starredNotInstalled
                                                            .sizeEntry() +
                                                        " 个星标的 App，" +
                                                        "去下载队列看进度。"
                                                hapticsTickEntry()
                                            },
                                        ) {
                                            AppPlainTextEntry(
                                                starredDownloadConfirmButtonText(
                                                    starredNotInstalled
                                                        .sizeEntry()
                                                )
                                            )
                                        }
                                    },
                                    dismissButton = {
                                        AppTextButtonEntry(
                                            onClick = {
                                                confirmStarredDownload =
                                                    false
                                            },
                                        ) {
                                            AppPlainTextEntry(
                                                "先不"
                                            )
                                        }
                                    }
                                )
                            }
                            // starred-search
                            // (v10.516.0): one
                            // box filters both
                            // lists below by
                            // name, author,
                            // package or repo;
                            // summary and batch
                            // buttons above
                            // still cover the
                            // whole shelf.
                            val starredQ =
                                starredQuery.trimEntry()
                            val filteredShelf =
                                arrayListEntry<CatalogApp>(
                                    shelf.sizeEntry()
                                )
                            for (app in shelf) {
                                if (starredQ.isEmptyEntry() ||
                                    app.name.containsEntry(
                                        starredQ,
                                        ignoreCase = true,
                                    ) ||
                                    app.author.containsEntry(
                                        starredQ,
                                        ignoreCase = true,
                                    ) ||
                                    app.packageName
                                        .containsEntry(
                                            starredQ,
                                            ignoreCase = true,
                                        ) ||
                                    (GitHubAuth
                                        .repoOfGitHubAuthEntry(
                                            app
                                        )?.containsEntry(
                                            starredQ,
                                            ignoreCase = true,
                                        ) == true)
                                ) {
                                    filteredShelf
                                        .addEntry(app)
                                }
                            }
                            val filteredUnmatchedRepos =
                                arrayListEntry<String>(
                                    unmatchedRepos
                                        .sizeEntry()
                                )
                            for (repoName in
                                unmatchedRepos) {
                                if (starredQ.isEmptyEntry() ||
                                    repoName.containsEntry(
                                        starredQ,
                                        ignoreCase = true,
                                    )
                                ) {
                                    filteredUnmatchedRepos
                                        .addEntry(repoName)
                                }
                            }
                            AppOutlinedTextFieldEntry(
                                value = starredQuery,
                                onValueChange = {
                                    starredQuery =
                                        it.takeEntry(100)
                                },
                                modifier =
                                    SharedFillMaxWidth,
                                placeholder = {
                                    AppPlainTextEntry(
                                        "在星标里搜名称、作者、包名或仓库"
                                    )
                                },
                                leadingIcon = {
                                    AppIconEntry(IconSearch)
                                },
                                trailingIcon = if (
                                    starredQuery
                                        .isNotEmptyEntry()
                                ) {
                                    {
                                        AppIconButtonEntry(
                                            onClick = {
                                                starredQuery =
                                                    ""
                                                hapticsTickEntry()
                                            }
                                        ) {
                                            AppDescribedIconEntry(
                                                IconClose,
                                                contentDescription =
                                                    "清空搜索"
                                            )
                                        }
                                    }
                                } else {
                                    null
                                },
                                singleLine = true,
                                shape =
                                    appExtraLargeShapeEntry()
                            )
                            if (starredQ.isNotEmptyEntry()) {
                                AppBodyTextEntry(
                                    starredSearchFoundText(
                                        filteredShelf
                                            .sizeEntry(),
                                        filteredUnmatchedRepos
                                            .sizeEntry(),
                                    ),
                                    color =
                                        appOnSurfaceVariantColorEntry()
                                )
                            }
                            if (starredQ.isNotEmptyEntry() &&
                                filteredShelf
                                    .isEmptyEntry() &&
                                filteredUnmatchedRepos
                                    .isEmptyEntry()
                            ) {
                                EmptyStateEntry(
                                    icon = IconSearchOff,
                                    title = "没搜到星标",
                                    subtitle =
                                        starredSearchEmptyText(),
                                    actionLabel = "清空搜索",
                                    onAction = {
                                        starredQuery = ""
                                    }
                                )
                            }
                            if (filteredShelf
                                    .isNotEmptyEntry()) {
                            GroupCard {
                                for (app in filteredShelf) {
                                    AppCenterRowEntry(
                                        modifier = SharedFillMaxWidth
                                            .clickableEntry(
                                                role = SharedRoleButton,
                                            ) { onApp(app) }
                                            .thenEntry(SharedPaddingH16V10),
                                    ) {
                                        AppIconEntry(app, size = 44)
                                        SpacerW12Entry()
                                        AppColumnEntry(
                                            modifier =
                                                sharedWeightEntry(1f),
                                        ) {
                                            AppTitleSemiBoldTextEntry(
                                                app.name
                                            )
                                            AppBodyTextEntry(
                                                app.intro.ifBlank {
                                                    app.description
                                                },
                                                color = appOnSurfaceVariantColorEntry(),
                                                maxLines = 2
                                            )
                                            // starred-installed-status
                                            // (v10.316.0)
                                            val starredRowInfo =
                                                state.installedEntry(app)
                                            val starredRowDl =
                                                state.downloads[app.id]
                                            AppBodyTextEntry(
                                                starredRowStatusText(
                                                    starredRowInfo
                                                        ?.versionName,
                                                    starredRowInfo != null,
                                                    app.isExternal,
                                                    when (starredRowDl) {
                                                        is DownloadState
                                                            .Downloading -> 1
                                                        DownloadState
                                                            .Queued -> 2
                                                        DownloadState
                                                            .Verifying -> 3
                                                        is DownloadState
                                                            .ReadyToInstall -> 4
                                                        else -> 0
                                                    },
                                                    app.versionName,
                                                ),
                                                color = if (
                                                    starredRowInfo != null
                                                ) {
                                                    appPrimaryColorEntry()
                                                } else {
                                                    appOnSurfaceVariantColorEntry()
                                                }
                                            )
                                            // starred-unstar-row
                                            // (v10.457.0):
                                            // unstar here
                                            // instead of
                                            // opening the
                                            // detail page.
                                            val shelfRepo =
                                                GitHubAuth
                                                    .repoOfGitHubAuthEntry(
                                                        app
                                                    )
                                            if (shelfRepo != null) {
                                                AppTextButtonEntry(
                                                    onClick = {
                                                        if (state.offlineMode) {
                                                            message =
                                                                starredUnstarOfflineText()
                                                        } else {
                                                            unstarRepo =
                                                                shelfRepo
                                                            unstarName =
                                                                app.name
                                                            unstarInCatalog =
                                                                true
                                                        }
                                                        hapticsTickEntry()
                                                    },
                                                    enabled =
                                                        unstarBusyRepo ==
                                                            null,
                                                ) {
                                                    AppPlainTextEntry(
                                                        starredUnstarButtonText(
                                                            unstarBusyRepo ==
                                                                shelfRepo
                                                                    .lowercaseEntry()
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                        AppDescribedIconEntry(
                                            IconStar,
                                            contentDescription = "已星标",
                                            tint = appPrimaryColorEntry()
                                        )
                                    }
                                }
                            }
                            }
                            // starred-unmatched-list
                            // (v10.352.0): starred but
                            // not collected here; rows
                            // only open the GitHub repo
                            // page, never an in-store
                            // download. Header total
                            // from the same list.
                            // starred-unmatched-more
                            // (v10.493.0): first twenty,
                            // then forty at a time, so
                            // every row can be opened
                            // and unstarred here; the
                            // shown count is clamped
                            // to the current list, so
                            // unstarring or refreshing
                            // never goes out of range
                            // or jumps back.
                            if (filteredUnmatchedRepos.isNotEmptyEntry()) {
                                var unmatchedShown =
                                    20 + unmatchedMoreSteps * 40
                                if (unmatchedShown >
                                    filteredUnmatchedRepos.sizeEntry()
                                ) {
                                    unmatchedShown =
                                        filteredUnmatchedRepos.sizeEntry()
                                }
                                var unmatchedNext =
                                    unmatchedShown + 40
                                if (unmatchedNext >
                                    filteredUnmatchedRepos.sizeEntry()
                                ) {
                                    unmatchedNext =
                                        filteredUnmatchedRepos.sizeEntry()
                                }
                                SectionTitleEntry(
                                    starredUnmatchedHeadText(
                                        filteredUnmatchedRepos.sizeEntry(),
                                        unmatchedShown,
                                    )
                                )
                                AppBodyTextEntry(
                                    starredUnmatchedNoteText(),
                                    color = appOnSurfaceVariantColorEntry()
                                )
                                GroupCard {
                                    var unmatchedIndex = 0
                                    while (unmatchedIndex < unmatchedShown) {
                                        val repoName =
                                            filteredUnmatchedRepos[unmatchedIndex]
                                        AppCenterRowEntry(
                                            modifier = SharedFillMaxWidth
                                                .clickableEntry(
                                                    role = SharedRoleButton,
                                                ) {
                                                    context.safeOpenUrlEntry(
                                                        "https://github.com/" +
                                                            repoName
                                                    )
                                                }
                                                .thenEntry(SharedPaddingH16V10),
                                        ) {
                                            AppDescribedIconEntry(
                                                IconStar,
                                                contentDescription = "已星标",
                                                tint = appPrimaryColorEntry()
                                            )
                                            SpacerW12Entry()
                                            AppColumnEntry(
                                                modifier =
                                                    sharedWeightEntry(1f)
                                            ) {
                                                AppTitleSemiBoldTextEntry(
                                                    repoName
                                                )
                                                // starred-unstar-row
                                                // (v10.457.0):
                                                // no detail
                                                // page exists
                                                // for these;
                                                // unstar here
                                                // instead of
                                                // the website.
                                                AppTextButtonEntry(
                                                    onClick = {
                                                        if (state.offlineMode) {
                                                            message =
                                                                starredUnstarOfflineText()
                                                        } else {
                                                            unstarRepo =
                                                                repoName
                                                            unstarName =
                                                                repoName
                                                            unstarInCatalog =
                                                                false
                                                        }
                                                        hapticsTickEntry()
                                                    },
                                                    enabled =
                                                        unstarBusyRepo ==
                                                            null,
                                                ) {
                                                    AppPlainTextEntry(
                                                        starredUnstarButtonText(
                                                            unstarBusyRepo ==
                                                                repoName
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                        unmatchedIndex++
                                    }
                                }
                                if (unmatchedShown <
                                    filteredUnmatchedRepos.sizeEntry()
                                ) {
                                    AppTextButtonEntry(
                                        onClick = {
                                            unmatchedMoreSteps++
                                            hapticsTickEntry()
                                        },
                                    ) {
                                        AppIconEntry(
                                            IconExpandMore,
                                            modifier = SharedSize18
                                        )
                                        SpacerW6Entry()
                                        AppPlainTextEntry(
                                            starredUnmatchedMoreButtonText(
                                                unmatchedNext -
                                                    unmatchedShown,
                                                unmatchedShown,
                                                filteredUnmatchedRepos
                                                    .sizeEntry(),
                                            )
                                        )
                                    }
                                }
                                if (unmatchedMoreSteps > 0 &&
                                    filteredUnmatchedRepos.sizeEntry() > 20
                                ) {
                                    AppTextButtonEntry(
                                        onClick = {
                                            unmatchedMoreSteps = 0
                                            hapticsTickEntry()
                                        },
                                    ) {
                                        AppIconEntry(
                                            IconExpandLess,
                                            modifier = SharedSize18
                                        )
                                        SpacerW6Entry()
                                        AppPlainTextEntry(
                                            starredUnmatchedCollapseButtonText()
                                        )
                                    }
                                }
                            }
                        }
                    }
                    AppOutlinedButtonEntry(
                        onClick = { loadStarred() },
                        enabled = !busy &&
                            unstarBusyRepo == null &&
                            !state.offlineMode,
                        modifier = SharedFillMaxWidth,
                        borderEnabled = !busy &&
                            unstarBusyRepo == null &&
                            !state.offlineMode,
                    ) {
                        AppPlainTextEntry(
                            if (state.offlineMode) {
                                githubOfflineRefreshButtonText()
                            } else {
                                "刷新星标名单"
                            }
                        )
                    }
                    AppOutlinedButtonEntry(
                        onClick = {
                            GitHubAuth.clearGitHubAuthEntry(context)
                            signedIn = false
                            user = null
                            starredApps = null
                            unmatchedRepos = emptyListEntry()
                            starredQuery = ""
                            message = "已退出登录，本机令牌已删除"
                        },
                        enabled = unstarBusyRepo == null,
                        modifier = SharedFillMaxWidth,
                        borderEnabled =
                            unstarBusyRepo == null,
                    ) {
                        AppPlainTextEntry("退出登录")
                    }
                    // starred-unstar-row
                    // (v10.457.0): confirm
                    // before the request;
                    // dismissing sends
                    // nothing and the row
                    // stays.
                    val unstarTargetRepo = unstarRepo
                    val unstarTargetName = unstarName
                    if (unstarTargetRepo != null &&
                        unstarTargetName != null
                    ) {
                        AppAlertDialogEntry(
                            onDismissRequest = {
                                unstarRepo = null
                                unstarName = null
                            },
                            title = {
                                AppPlainTextEntry(
                                    starredUnstarConfirmTitleText(
                                        unstarTargetName
                                    )
                                )
                            },
                            text = {
                                AppPlainTextEntry(
                                    starredUnstarConfirmText(
                                        unstarTargetRepo,
                                        unstarInCatalog,
                                    )
                                )
                            },
                            confirmButton = {
                                AppButtonEntry(
                                    onClick = {
                                        unstarRepo = null
                                        unstarName = null
                                        unstarFromShelf(
                                            unstarTargetRepo,
                                            unstarTargetName,
                                        )
                                        hapticsTickEntry()
                                    },
                                ) {
                                    AppPlainTextEntry(
                                        starredUnstarConfirmButtonText()
                                    )
                                }
                            },
                            dismissButton = {
                                AppTextButtonEntry(
                                    onClick = {
                                        unstarRepo = null
                                        unstarName = null
                                    },
                                ) {
                                    AppPlainTextEntry("先不")
                                }
                            }
                        )
                    }
                }
                else -> {
                    AppCardEntry(
                        modifier = SharedFillMaxWidth,
                        shape = appExtraLargeShapeEntry(),
                        containerColor = appSurfaceContainerLowColorEntry(),
                    ) {
                        AppColumnPadding22 {
                            AppLargeTextEntry(
                                "登录 GitHub 后，能直接在店里给" +
                                    "喜欢的 App 点星标，还能看到" +
                                    "自己星标过的 App。"
                            )
                            SpacerH10Entry()
                            AppBodyTextEntry(
                                "登录在 GitHub 自己的页面完成，" +
                                    "密码不经过本店。只申请两个" +
                                    "权限：看你的账号名和头像、" +
                                    "给公开项目点星标。登录令牌" +
                                    "加密存在这台手机上，退出" +
                                    "登录就删掉。",
                                color = appOnSurfaceVariantColorEntry()
                            )
                            SpacerH18Entry()
                            AppButtonEntry(
                                onClick = {
                                    hapticsTickEntry()
                                    startLogin()
                                },
                                enabled = !busy &&
                                    !state.offlineMode,
                                modifier = SharedFillMaxWidth,
                            ) {
                                AppPlainTextEntry(
                                    if (state.offlineMode) {
                                        githubOfflineLoginButtonText()
                                    } else {
                                        "用 GitHub 登录"
                                    }
                                )
                            }
                        }
                    }
                }
            }
            val shownMessage = message
            if (shownMessage != null) {
                AppBodyTextEntry(
                    shownMessage,
                    color = appOnSurfaceVariantColorEntry()
                )
            }
        }
    }
}

@Composable
private fun GitHubAvatar(url: String?) {
    val context = appContextEntry()
    // Perf (v10.7.0): memory-cache hit shows at
    // once instead of flashing the placeholder
    // while the effect re-checks the same cache.
    var bitmap by rememberEntry(url) {
        mutableStateEntry<ImageBitmap?>(
            if (url == null) null else peekImageCacheEntry(url, 256)
        )
    }
    launchedEffectEntry(url) {
        if (url != null) {
            bitmap = loadImageCachedEntry(context, url, maxDimensionPx = 256)
        }
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = "GitHub 头像",
            modifier = SharedSize56CircleClip,
            contentScale = ContentScale.Crop
        )
    } else {
        AppCenterBoxEntry(
            modifier = SharedSize56CircleClip
                .thenEntry(sharedBackgroundModifierEntry(appPrimaryContainerColorEntry())),        ) {
            AppIconEntry(
                IconStar,
                tint = appOnPrimaryContainerColorEntry(),
                modifier = SharedSize28
            )
        }
    }
}

/**
 * Star / unstar button for the detail page. Only GitHub-sourced
 * apps get one; signed-out taps say where to sign in instead of
 * pretending. State is checked against GitHub on entry.
 */
@Composable
internal fun GitHubStarButton(
    app: CatalogApp,
    offlineMode: Boolean,
) {
    // Perf (v10.32.0): repo validation + owner/name
    // split cached by app identity instead of
    // re-trimming/re-validating on every
    // recomposition of the detail page. Same repo.
    val repoParts = rememberEntry(app) {
        starRepoPartsCached(app)
    }
    val repo = repoParts?.firstEntry() ?: return
    val context = appContextEntry()
    val scope = appCoroutineScopeEntry()
    var starred by rememberNullState<Boolean>(app.id)
    var busy by rememberFalseStateEntry(app.id)
    var note by rememberNullState<String>(app.id)
    var showLoginPrompt by rememberFalseStateEntry(app.id)

    // detail-star-offline
    // (v10.475.0): offline mode
    // sends no request, not even
    // the star-state check;
    // turning it off re-runs
    // this effect and the check
    // happens then.
    launchedEffectEntry(app.id, offlineMode) {
        if (offlineMode) return@launchedEffectEntry
        val token = GitHubAuth.tokenGitHubAuthEntry(context) ?: return@launchedEffectEntry
        val owner = repoParts.secondEntry()
        val name = repoParts.third
        try {
            starred = withIoEntry {
                GitHubAuth.isStarredGitHubAuthEntry(token, owner, name)
            }
        } catch (_: Exception) {
            note = "星标状态没查到，点按钮再试"
        }
    }

    Column {
        AppOutlinedButtonEntry(
            onClick = {
                hapticsTickEntry()
                if (offlineMode) {
                    return@AppOutlinedButtonEntry
                }
                val token = GitHubAuth.tokenGitHubAuthEntry(context)
                if (token == null) {
                    showLoginPrompt = true
                    return@AppOutlinedButtonEntry
                }
                if (busy) return@AppOutlinedButtonEntry
                val target = starred != true
                val owner = repoParts.secondEntry()
                val name = repoParts.third
                busy = true
                note = null
                scope.launchEntry {
                    try {
                        withIoEntry {
                            GitHubAuth.setStarredGitHubAuthEntry(
                                token, owner, name, target
                            )
                        }
                        starred = target
                        note = if (target) {
                            "已给 $repo 点上星标"
                        } else {
                            "已取消 $repo 的星标"
                        }
                    } catch (e: GitHubAuth.HttpError) {
                        note = if (e.code == 401) {
                            GitHubAuth.clearGitHubAuthEntry(context)
                            "登录过期了，去「我的 → GitHub 账号」" +
                                "重新登录"
                        } else {
                            "没成功（${e.code}），再试一次"
                        }
                    } catch (e: Exception) {
                        note = GitHubAuth.plainFailureGitHubAuthEntry(
                            "没成功", e
                        )
                    } finally {
                        busy = false
                    }
                }
            },
            enabled = !busy && !offlineMode,
            modifier = SharedFillMaxWidthHeightInMin52,
            borderEnabled = !busy && !offlineMode,
        ) {
            AppIconEntry(
                if (starred == true) {
                    IconStar
                } else {
                    IconStarBorder
                },
                tint = appPrimaryColorEntry()
            )
            SpacerW8Entry()
            AppPlainTextEntry(
                when {
                    busy -> "正在处理…"
                    offlineMode ->
                        detailStarOfflineButtonText()
                    starred == true -> "已星标，点按取消"
                    else -> "给它点星标（GitHub）"
                }
            )
        }
        // detail-star-offline
        // (v10.475.0): a result
        // note from a request
        // already sent still
        // shows; otherwise the
        // offline note explains
        // the disabled button.
        val shownNote = note ?: if (offlineMode) {
            detailStarOfflineNoteText()
        } else {
            null
        }
        if (shownNote != null) {
            SpacerH6Entry()
            AppBodyTextEntry(
                shownNote,
                color = appOnSurfaceVariantColorEntry()
            )
        }
    }

    if (showLoginPrompt) {
        AppAlertDialogEntry(
            onDismissRequest = { showLoginPrompt = false },
            title = { AppPlainTextEntry("先登录 GitHub") },
            text = {
                AppPlainTextEntry(
                    "点星标要用你的 GitHub 账号。去「我的 → " +
                        "GitHub 账号」登录，回来就能点了。"
                )
            },
            confirmButton = {
                TextButtonEntry(
                    colors = appTextButtonColorsEntry(),
                    onClick = { showLoginPrompt = false },
                    shapes = appButtonShapesEntry(),
                ) {
                    AppPlainTextEntry("知道了")
                }
            }
        )
    }
}

// Perf (v10.32.0): re-entry cache for the star
// button's repo + owner/name split, keyed by
// app identity. Same repo, same split (null =
// no button, as before). UI-thread only.
private var starApp: CatalogApp? = null
private var starPartsCache:
    Triple<String, String, String>? = null
private var starPartsKnown = false

private inline fun starRepoPartsCached(
    app: CatalogApp,
): Triple<String, String, String>? {
    if (starPartsKnown && starApp === app) {
        return starPartsCache
    }
    val repo = GitHubAuth.repoOfGitHubAuthEntry(app)
    val built = repo?.letEntry { fullName ->
        val slash = fullName.indexOfEntry('/')
        tripleEntry(
            fullName,
            if (slash < 0) {
                fullName
            } else {
                fullName.substringEntry(0, slash)
            },
            if (slash < 0) {
                fullName
            } else {
                fullName.substringEntry(slash + 1)
            }
        )
    }
    starApp = app
    starPartsCache = built
    starPartsKnown = true
    return built
}
