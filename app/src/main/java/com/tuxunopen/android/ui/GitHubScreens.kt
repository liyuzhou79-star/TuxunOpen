@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.letDirect
import com.tuxunopen.android.data.GitHubAuth
import com.tuxunopen.android.data.lowercaseDirect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    val byRepo: Map<String, CatalogApp>,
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
    val byRepo = HashMap<String, CatalogApp>(apps.size)
    for (app in apps) {
        val repo = GitHubAuth.repoOf(app)
            ?.lowercaseDirect()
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
fun GitHubScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var user by remember { mutableStateOf(GitHubAuth.cachedUser(context)) }
    var signedIn by remember {
        mutableStateOf(GitHubAuth.token(context) != null)
    }
    var device by rememberNullState<GitHubAuth.DeviceCode>()
    var busy by rememberFalseState()
    var message by rememberNullState<String>()
    var starredApps by remember { mutableStateOf<List<CatalogApp>?>(null) }
    var unmatchedCount by rememberZeroIntState()
    var pollJob by rememberNullState<Job>()

    fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
        device = null
        busy = false
    }

    fun loadStarred() {
        val token = GitHubAuth.token(context) ?: return
        busy = true
        scope.launch {
            try {
                // Perf (v10.11.0): matching used to
                // run back on the main thread after
                // the fetch, parsing every catalog
                // entry's repo name to build the
                // table. Snapshot the catalog here
                // and match on IO with the fetch;
                // same shelf, same unmatched count.
                val appsSnapshot = state.apps
                val matchPair = withContext(Dispatchers.IO) {
                    val repos = GitHubAuth.starredRepos(token)
                    // Perf (v10.18.0): cached repo
                    // table, see repoIndexFor; same
                    // matching.
                    val byRepo = repoIndexFor(appsSnapshot)
                    val matched = ArrayList<CatalogApp>()
                    var unmatched = 0
                    for (repo in repos) {
                        val app = byRepo[repo]
                        if (app != null) {
                            matched.add(app)
                        } else {
                            unmatched++
                        }
                    }
                    matched to unmatched
                }
                starredApps = matchPair.first
                unmatchedCount = matchPair.second
                message = null
            } catch (e: GitHubAuth.HttpError) {
                if (e.code == 401) {
                    GitHubAuth.clear(context)
                    signedIn = false
                    user = null
                    starredApps = null
                    message = "登录过期了，请重新登录"
                } else {
                    message = "星标名单没拉下来（${e.code}），点重试"
                }
            } catch (_: Exception) {
                message = "连不上 GitHub，检查一下网络，再点重试"
            } finally {
                busy = false
            }
        }
    }

    fun refreshUser() {
        val token = GitHubAuth.token(context) ?: return
        scope.launch {
            try {
                val fresh = withContext(Dispatchers.IO) {
                    GitHubAuth.fetchUser(token)
                }
                if (fresh.login.isNotBlank()) {
                    user = fresh
                    GitHubAuth.saveUser(context, fresh)
                }
            } catch (e: GitHubAuth.HttpError) {
                if (e.code == 401) {
                    GitHubAuth.clear(context)
                    signedIn = false
                    user = null
                    starredApps = null
                    message = "登录过期了，请重新登录"
                }
            } catch (_: Exception) {
                // Cached name stays; the shelf load reports
                // network trouble plainly on its own.
            }
        }
    }

    fun startLogin() {
        message = null
        busy = true
        pollJob = scope.launch {
            val code = try {
                withContext(Dispatchers.IO) {
                    GitHubAuth.requestDeviceCode()
                }
            } catch (_: Exception) {
                busy = false
                message = "没拿到验证码，连不上 GitHub，检查网络再试"
                return@launch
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
                android.os.SystemClock.elapsedRealtime() +
                    code.expiresInSeconds * 1000L
            while (
                android.os.SystemClock.elapsedRealtime() <
                deadline
            ) {
                delay(interval * 1000L)
                when (val result = withContext(Dispatchers.IO) {
                    GitHubAuth.pollToken(code.deviceCode)
                }) {
                    is GitHubAuth.PollResult.Granted -> {
                        GitHubAuth.saveToken(context, result.token)
                        signedIn = true
                        stopPolling()
                        message = "登录成功"
                        refreshUser()
                        loadStarred()
                        return@launch
                    }
                    GitHubAuth.PollResult.Pending -> Unit
                    // Cap (v10.4.0): repeated slow-down
                    // answers must not push the poll
                    // sleep past the code's own life.
                    GitHubAuth.PollResult.SlowDown ->
                        interval = minOf(interval + 5, 120)
                    GitHubAuth.PollResult.Expired -> {
                        stopPolling()
                        message = "验证码过期了，重新获取一个"
                        return@launch
                    }
                    GitHubAuth.PollResult.Denied -> {
                        stopPolling()
                        message = "你在 GitHub 上拒绝了登录"
                        return@launch
                    }
                    is GitHubAuth.PollResult.Failed -> {
                        stopPolling()
                        message = result.message
                        return@launch
                    }
                }
            }
            stopPolling()
            message = "验证码过期了，重新获取一个"
        }
    }

    LaunchedEffect(Unit) {
        if (signedIn) {
            refreshUser()
            loadStarred()
        }
    }
    DisposableEffect(Unit) {
        onDispose { pollJob?.cancel() }
    }

    Column(modifier = SharedFillMaxSize) {
        SubTopBar("GitHub 账号", onBack)
        Column(
            modifier = SharedFillMaxSize
                .verticalScrollWithScrollbar()
                .then(SharedPaddingH16V12),
            verticalArrangement = SpacedBy12,
        ) {
            val currentDevice = device
            when {
                currentDevice != null -> {
                    Card(
                        modifier = SharedFillMaxWidth,
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow), elevation = appCardElevation(),
                    ) {
                        Column(
                            modifier = SharedPadding22,
                            horizontalAlignment =
                                Alignment.CenterHorizontally,
                        ) {
                            Text(
                                "在 GitHub 页面输入这个验证码",
                                style = MaterialTheme.typography
                                    .titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(SharedHeight16)
                            Text(
                                currentDevice.userCode,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 40.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 4.sp,
                                color = MaterialTheme.colorScheme
                                    .onSurface,
                            )
                            Spacer(SharedHeight16)
                            Button(
                                colors = appButtonColors(),
                                onClick = {
                                    Haptics.tick()
                                    context.safeOpenUrl(
                                        currentDevice.verificationUri,
                                    )
                                },
                                shapes = appButtonShapes(),
                                modifier = SharedFillMaxWidth, elevation = appButtonElevation(),
                                contentPadding = SharedButtonContentPadding,
                            ) {
                                Text("打开 GitHub 输入页")
                            }
                            Spacer(SharedHeight8)
                            OutlinedButton(
                                colors = appOutlinedButtonColors(),
                                onClick = {
                                    context.safeCopyText(
                                        clipboard,
                                        currentDevice.userCode,
                                        "验证码已复制",
                                    )
                                },
                                shapes = appButtonShapes(),
                                modifier = SharedFillMaxWidth, border = appOutlinedButtonBorder(true),
                                contentPadding = SharedButtonContentPadding,
                            ) {
                                Text("复制验证码")
                            }
                            Spacer(SharedHeight16)
                            Row(
                                verticalAlignment =
                                    Alignment.CenterVertically,
                            ) {
                                LoadingIndicator(
                                    modifier = SharedSize20,
                                )
                                Spacer(SharedWidth10)
                                Text(
                                    "等你在 GitHub 上确认…",
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                )
                            }
                            Spacer(SharedHeight8)
                            TextButton(colors = appTextButtonColors(), onClick = {
                                stopPolling()
                                message = "已取消登录"
                            }, shapes = appButtonShapes()) {
                                Text("取消")
                            }
                        }
                    }
                }
                signedIn -> {
                    Card(
                        modifier = SharedFillMaxWidth,
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow), elevation = appCardElevation(),
                    ) {
                        Row(
                            modifier = SharedPadding18,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GitHubAvatar(user?.avatarUrl)
                            Spacer(SharedWidth14)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    user?.login?.let { "@$it" }
                                        ?: "已登录 GitHub",
                                    style = MaterialTheme.typography
                                        .titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    "能给店里的 App 点星标了",
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                )
                            }
                        }
                    }
                    SectionTitle("我星标的")
                    val shelf = starredApps
                    when {
                        shelf == null && busy -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LoadingIndicator(
                                modifier = SharedSize20,
                            )
                            Spacer(SharedWidth10)
                            Text("正在拉你的星标名单…")
                        }
                        shelf == null -> OutlinedButton(
                            colors = appOutlinedButtonColors(),
                            onClick = { loadStarred() },
                            shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            Text("重试拉星标名单")
                        }
                        shelf.isEmpty() && unmatchedCount == 0 -> Text(
                            "还没星标过店里的 App。去任意 App 的" +
                                "详情页点「给它点星标」。",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                        else -> {
                            GroupCard {
                                for (app in shelf) {
                                    Row(
                                        modifier = SharedFillMaxWidth
                                            .clickable(
                                                role = Role.Button,
                                            ) { onApp(app) }
                                            .then(SharedPaddingH16V10),
                                        verticalAlignment =
                                            Alignment.CenterVertically,
                                    ) {
                                        AppIcon(app, size = 44)
                                        Spacer(SharedWidth12)
                                        Column(
                                            modifier =
                                                Modifier.weight(1f),
                                        ) {
                                            Text(
                                                app.name,
                                                style = MaterialTheme
                                                    .typography.titleMedium,
                                                fontWeight =
                                                    FontWeight.SemiBold,
                                            )
                                            Text(
                                                app.intro.ifBlank {
                                                    app.description
                                                },
                                                style = MaterialTheme
                                                    .typography.bodyMedium,
                                                color = MaterialTheme
                                                    .colorScheme
                                                    .onSurfaceVariant,
                                                maxLines = 2,
                                            )
                                        }
                                        Icon(
                                            Icons.Filled.Star,
                                            contentDescription = "已星标",
                                            tint = MaterialTheme
                                                .colorScheme.primary,
                                        )
                                    }
                                }
                            }
                            if (unmatchedCount > 0) {
                                Text(
                                    "还有 $unmatchedCount 个星标的" +
                                        "项目不在本店目录里，这里" +
                                        "就不列了。",
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        colors = appOutlinedButtonColors(),
                        onClick = { loadStarred() },
                        enabled = !busy,
                        shapes = appButtonShapes(),
                        modifier = SharedFillMaxWidth, border = appOutlinedButtonBorder(!busy),
                        contentPadding = SharedButtonContentPadding,
                    ) {
                        Text("刷新星标名单")
                    }
                    OutlinedButton(
                        colors = appOutlinedButtonColors(),
                        onClick = {
                            GitHubAuth.clear(context)
                            signedIn = false
                            user = null
                            starredApps = null
                            unmatchedCount = 0
                            message = "已退出登录，本机令牌已删除"
                        },
                        shapes = appButtonShapes(),
                        modifier = SharedFillMaxWidth, border = appOutlinedButtonBorder(true),
                        contentPadding = SharedButtonContentPadding,
                    ) {
                        Text("退出登录")
                    }
                }
                else -> {
                    Card(
                        modifier = SharedFillMaxWidth,
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow), elevation = appCardElevation(),
                    ) {
                        Column(modifier = SharedPadding22) {
                            Text(
                                "登录 GitHub 后，能直接在店里给" +
                                    "喜欢的 App 点星标，还能看到" +
                                    "自己星标过的 App。",
                                style = MaterialTheme.typography
                                    .bodyLarge,
                            )
                            Spacer(SharedHeight10)
                            Text(
                                "登录在 GitHub 自己的页面完成，" +
                                    "密码不经过本店。只申请两个" +
                                    "权限：看你的账号名和头像、" +
                                    "给公开项目点星标。登录令牌" +
                                    "加密存在这台手机上，退出" +
                                    "登录就删掉。",
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                            Spacer(SharedHeight18)
                            Button(
                                colors = appButtonColors(),
                                onClick = {
                                    Haptics.tick()
                                    startLogin()
                                },
                                enabled = !busy,
                                shapes = appButtonShapes(),
                                modifier = SharedFillMaxWidth, elevation = appButtonElevation(),
                                contentPadding = SharedButtonContentPadding,
                            ) {
                                Text("用 GitHub 登录")
                            }
                        }
                    }
                }
            }
            val shownMessage = message
            if (shownMessage != null) {
                Text(
                    shownMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun GitHubAvatar(url: String?) {
    val context = LocalContext.current
    // Perf (v10.7.0): memory-cache hit shows at
    // once instead of flashing the placeholder
    // while the effect re-checks the same cache.
    var bitmap by remember(url) {
        mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(
            if (url == null) null else peekImageCache(url, 256),
        )
    }
    LaunchedEffect(url) {
        if (url != null) {
            bitmap = loadImageCached(context, url, maxDimensionPx = 256)
        }
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = "GitHub 头像",
            modifier = SharedSize56CircleClip,
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(
            modifier = SharedSize56CircleClip
                .then(sharedBackgroundModifier(MaterialTheme.colorScheme.primaryContainer)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.Star,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = SharedSize28,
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
fun GitHubStarButton(app: CatalogApp) {
    // Perf (v10.32.0): repo validation + owner/name
    // split cached by app identity instead of
    // re-trimming/re-validating on every
    // recomposition of the detail page. Same repo.
    val repoParts = remember(app) {
        starRepoPartsCached(app)
    }
    val repo = repoParts?.first ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var starred by rememberNullState<Boolean>(app.id)
    var busy by rememberFalseState(app.id)
    var note by rememberNullState<String>(app.id)
    var showLoginPrompt by rememberFalseState(app.id)

    LaunchedEffect(app.id) {
        val token = GitHubAuth.token(context) ?: return@LaunchedEffect
        val owner = repoParts.second
        val name = repoParts.third
        try {
            starred = withContext(Dispatchers.IO) {
                GitHubAuth.isStarred(token, owner, name)
            }
        } catch (_: Exception) {
            note = "星标状态没查到，点按钮再试"
        }
    }

    Column {
        OutlinedButton(
            colors = appOutlinedButtonColors(),
            onClick = {
                Haptics.tick()
                val token = GitHubAuth.token(context)
                if (token == null) {
                    showLoginPrompt = true
                    return@OutlinedButton
                }
                if (busy) return@OutlinedButton
                val target = starred != true
                val owner = repoParts.second
                val name = repoParts.third
                busy = true
                note = null
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            GitHubAuth.setStarred(
                                token, owner, name, target,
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
                            GitHubAuth.clear(context)
                            "登录过期了，去「我的 → GitHub 账号」" +
                                "重新登录"
                        } else {
                            "没成功（${e.code}），再试一次"
                        }
                    } catch (_: Exception) {
                        note = "连不上 GitHub，检查一下网络再试"
                    } finally {
                        busy = false
                    }
                }
            },
            enabled = !busy,
            shapes = appButtonShapes(),
            modifier = SharedFillMaxWidthHeightInMin52, border = appOutlinedButtonBorder(!busy),
            contentPadding = SharedButtonContentPadding,
        ) {
            Icon(
                if (starred == true) {
                    Icons.Filled.Star
                } else {
                    Icons.Filled.StarBorder
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(SharedWidth8)
            Text(
                when {
                    busy -> "正在处理…"
                    starred == true -> "已星标，点按取消"
                    else -> "给它点星标（GitHub）"
                },
            )
        }
        val shownNote = note
        if (shownNote != null) {
            Spacer(SharedHeight6)
            Text(
                shownNote,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (showLoginPrompt) {
        AlertDialog(
            onDismissRequest = { showLoginPrompt = false },
            title = { Text("先登录 GitHub") },
            text = {
                Text(
                    "点星标要用你的 GitHub 账号。去「我的 → " +
                        "GitHub 账号」登录，回来就能点了。",
                )
            },
            confirmButton = {
                TextButton(
                    colors = appTextButtonColors(),
                    onClick = { showLoginPrompt = false },
                    shapes = appButtonShapes(),
                ) {
                    Text("知道了")
                }
            },
            shape = appAlertDialogShape(),
            containerColor = appAlertDialogContainerColor(),
            iconContentColor = appAlertDialogIconColor(),
            titleContentColor = appAlertDialogTitleColor(),
            textContentColor = appAlertDialogTextColor(),
            tonalElevation = AlertDialogDefaults.TonalElevation,
            properties = SharedDialogProperties,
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

private fun starRepoPartsCached(
    app: CatalogApp,
): Triple<String, String, String>? {
    if (starPartsKnown && starApp === app) {
        return starPartsCache
    }
    val repo = GitHubAuth.repoOf(app)
    val built = repo?.letDirect {
        Triple(
            it,
            it.substringBefore('/'),
            it.substringAfter('/'),
        )
    }
    starApp = app
    starPartsCache = built
    starPartsKnown = true
    return built
}
