package com.tuxunopen.android.data


import androidx.compose.runtime.Immutable
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.net.URL
import java.net.URLEncoder
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.net.ssl.SSLException

/**
 * GitHub sign-in (v6.85.0) through the OAuth device flow: the app
 * shows a short code, the user types it on github.com/login/device
 * in their own browser, and GitHub hands back an access token.
 * No password ever touches the store, and the device flow needs
 * no client secret, so none is embedded. The token is stored
 * AES-GCM encrypted under an Android Keystore key (never plain
 * text on disk), is only ever sent to api.github.com, and is
 * deleted on sign-out. All functions here block; call on IO.
 */
internal object GitHubAuth {
    // Public OAuth App client id (device flow enabled). This is
    // not a secret: it only names the app on GitHub's page.
    private const val CLIENT_ID = "Ov23lio7J5LIT41I2tDx"

    // read:user for the account name/avatar, public_repo so
    // starring public repositories works. Nothing else.
    private const val SCOPES = "read:user public_repo"

    private const val PREFS = "tuxunopen-github"
    private const val KEY_TOKEN = "tokenEnc"
    private const val KEY_LOGIN = "login"
    private const val KEY_AVATAR = "avatarUrl"
    private const val KEY_ALIAS = "tuxunopen-github-token"

    @Immutable
    data class DeviceCode(
        val userCode: String,
        val deviceCode: String,
        val verificationUri: String,
        val expiresInSeconds: Int,
        val intervalSeconds: Int,
    )

    sealed interface PollResult {
        @Immutable
        data class Granted(val token: String) : PollResult
        data object Pending : PollResult
        data object SlowDown : PollResult
        data object Expired : PollResult
        data object Denied : PollResult
        @Immutable
        data class Failed(val message: String) : PollResult

        // v10.90.0: a single transient network
        // failure (timeout, DNS, reset) while the
        // user is authorizing in the browser used
        // to end the whole sign-in and throw the
        // still-valid code away. Transient means
        // keep polling until the code expires.
        @Immutable
        data class Transient(val message: String) : PollResult
    }

    /** Plain words for why a request never landed. */
    private fun plainNetworkMessage(e: Exception): String =
        when (e) {
            is SocketTimeoutException -> "连接超时"
            is UnknownHostException -> "域名解析不到"
            is SSLException -> "安全连接失败"
            is ConnectException -> "连接被拒绝"
            is IOException -> "连接被中断"
            else -> "网络出错"
        }

    /** One plain sentence for a failed GitHub call. */
    internal fun plainFailure(prefix: String, e: Exception): String =
        if (e is HttpError) {
            "$prefix（GitHub 回了 ${e.code}），再试一次"
        } else {
            "$prefix（${plainNetworkMessage(e)}），" +
                "检查一下网络再试"
        }

    @Immutable
    data class User(val login: String, val avatarUrl: String?)

    /** HTTP status carried out so the UI can tell 401 apart. */
    class HttpError(val code: Int) : Exception("HTTP $code")

    // ---- token storage (Keystore AES-GCM) ----

    fun token(context: Context): String? {
        val stored = context.cachedPrefsEntry(PREFS)
            .getStringEntry(KEY_TOKEN, null) ?: return null
        // Fail-safe (v9.4.0): a real sealed token
        // is a few hundred chars; an oversized
        // stored value is damage, not a token.
        if (stored.lengthEntry() > 8192) {
            clear(context)
            return null
        }
        return try {
            val raw = Base64.decode(stored, Base64.NO_WRAP)
            if (raw.sizeEntry() <= 12) return null
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE, secretKey(),
                GCMParameterSpec(128, raw.copyOfRange(0, 12)),
            )
            val plain = String(
                cipher.doFinal(raw.copyOfRange(12, raw.sizeEntry())),
                SharedUtf8,
            )
            // Fail-safe (v10.1.0): match the save-side
            // cap; a blank/oversized decrypted value
            // is damage, clear it as signed out.
            if (plain.isBlankEntry() ||
                plain.lengthEntry() > 512
            ) {
                clear(context)
                null
            } else {
                plain
            }
        } catch (_: Exception) {
            // Key gone or data damaged: treat as signed out
            // rather than crashing or looping on bad data.
            clear(context)
            null
        }
    }

    internal fun saveToken(context: Context, token: String) {
        // Fail-safe (v9.4.0): never seal a blank
        // or absurd token over a good one.
        val clean = token.trimEntry()
        if (clean.isBlankEntry() || clean.lengthEntry() > 512) {
            return
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val sealed = cipher.iv + cipher.doFinal(
            clean.toByteArrayEntry(SharedUtf8),
        )
        context.cachedPrefsEntry(PREFS).editEntry()
            .putStringEntry(
                KEY_TOKEN,
                Base64.encodeToString(sealed, Base64.NO_WRAP),
            )
            .applyEntry()
    }

    fun clear(context: Context) {
        // v10.22.0: sign-out (and the damage paths
        // that call clear) also drops the cached
        // key object; the next sign-in re-fetches.
        cachedSecretKey = null
        cachedUserCache = null
        context.cachedPrefsEntry(PREFS).editEntry()
            .removeEntry(KEY_TOKEN)
            .removeEntry(KEY_LOGIN)
            .removeEntry(KEY_AVATAR)
            .applyEntry()
    }

    // Fail-safe (v9.1.0): only https avatar URLs are
    // kept; a plain-http or javascript: value from a
    // broken response/cache never reaches the image
    // loader. Real GitHub avatars are https.
    private inline fun httpsOrNull(url: String?): String? =
        url?.trimEntry()?.takeIfEntry {
            // Fail-safe (v10.1.0): same https host
            // guard as downloads/images; a private-
            // host or oversized avatar never reaches
            // the image loader. Real GitHub avatars
            // (avatars.githubusercontent.com) pass.
            it.lengthEntry() <= 2048 &&
                isSafeHttpsAuthorityEntry(it)
        }

    // Perf (v10.22.0): the account row and the
    // GitHub page re-read and re-validated the
    // stored login/avatar on every entry. One
    // cache keyed by the stored raw pair serves
    // repeats; sign-in/out changes the raw and
    // it re-reads. Same user, same avatar rule.
    private class CachedUserCache(
        val loginRaw: String?,
        val avatarRaw: String?,
        val user: User?,
    )

    @Volatile
    private var cachedUserCache: CachedUserCache? = null

    internal fun cachedUser(context: Context): User? {
        val prefs = context.cachedPrefsEntry(PREFS)
        val loginRaw = prefs.getStringEntry(KEY_LOGIN, null)
        val avatarRaw = prefs.getStringEntry(KEY_AVATAR, null)
        val cached = cachedUserCache
        if (cached != null &&
            cached.loginRaw == loginRaw &&
            cached.avatarRaw == avatarRaw
        ) {
            return cached.user
        }
        val login = loginRaw
            ?.trimEntry()?.ifBlank { null }
        val user = if (login == null) {
            null
        } else {
            User(
                login.takeEntry(100),
                httpsOrNull(avatarRaw),
            )
        }
        cachedUserCache =
            CachedUserCache(loginRaw, avatarRaw, user)
        return user
    }

    internal fun saveUser(context: Context, user: User) {
        val login = user.login.trimEntry()
        if (login.isBlankEntry()) return
        context.cachedPrefsEntry(PREFS).editEntry()
            .putStringEntry(KEY_LOGIN, login.takeEntry(100))
            .putStringEntry(KEY_AVATAR, httpsOrNullGitHubAuthEntry(user.avatarUrl))
            .applyEntry()
    }

    // Perf (v10.22.0): every token read/write
    // re-opened the AndroidKeyStore and fetched
    // the entry again (applyAuthHeader runs per
    // api.github.com request). The key object is
    // cached once; the token itself is never
    // cached. A decrypt failure or sign-out
    // drops the cache, so a gone/invalidated key
    // is re-fetched (or re-created) exactly as
    // before.
    @Volatile
    private var cachedSecretKey: SecretKey? = null

    private fun secretKey(): SecretKey {
        cachedSecretKey?.letEntry { return it }
        val keyStore = KeyStore.getInstance("AndroidKeyStore")
        keyStore.load(null)
        (keyStore.getEntry(KEY_ALIAS, null)
            as? KeyStore.SecretKeyEntry)?.letEntry {
            cachedSecretKey = it.secretKey
            return it.secretKey
        }
        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore",
        )
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or
                    KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(
                    KeyProperties.ENCRYPTION_PADDING_NONE,
                )
                .build(),
        )
        val generated = generator.generateKey()
        cachedSecretKey = generated
        return generated
    }

    // ---- device flow ----

    internal fun requestDeviceCode(): DeviceCode {
        val (code, body) = request(
            "POST", "https://github.com/login/device/code",
            form = mapOf(
                "client_id" to CLIENT_ID,
                "scope" to SCOPES,
            ),
            token = null,
        )
        val json = jsonObjectEntry(body)
        if (code != 200 || json.hasEntry("error")) {
            throw HttpError(code)
        }
        // Fail-safe (v9.1.0): blank codes used to show
        // an empty code card and poll with an empty
        // device code; a non-GitHub verification URI
        // would send the user (and the code) to a
        // stranger page; expires_in <= 0 made the
        // poll loop expire instantly and a huge
        // interval slept past the deadline. Real
        // GitHub values (900s / 5s / github.com URI)
        // pass through unchanged.
        val userCode = json.optStringEntry("user_code")
            .trimEntry()
        val deviceCode = json.optStringEntry("device_code")
            .trimEntry()
        if (userCode.isBlankEntry() ||
            deviceCode.isBlankEntry() ||
            userCode.lengthEntry() > 64 ||
            deviceCode.lengthEntry() > 512
        ) {
            throw HttpError(code)
        }
        val uri = json.optStringEntry("verification_uri")
            .trimEntry()
        return DeviceCode(
            userCode = userCode,
            deviceCode = deviceCode,
            verificationUri = if (
                uri.lengthEntry() <= 512 &&
                uri.startsWithEntry(
                    "https://github.com/",
                )
            ) {
                uri
            } else {
                "https://github.com/login/device"
            },
            expiresInSeconds = json.optIntEntry("expires_in", 900)
                .coerceInEntry(60, 3600),
            intervalSeconds = json.optIntEntry("interval", 5)
                .coerceInEntry(1, 60),
        )
    }

    internal fun pollToken(deviceCode: String): PollResult {
        if (deviceCode.isBlankEntry()) {
            return PollResult.Failed("登录没成功，再试一次")
        }
        val (code, body) = try {
            request(
                "POST", "https://github.com/login/oauth/access_token",
                form = mapOf(
                    "client_id" to CLIENT_ID,
                    "device_code" to deviceCode,
                    "grant_type" to
                        "urn:ietf:params:oauth:grant-type:device_code",
                ),
                token = null,
            )
        } catch (e: Exception) {
            // v10.90.0: one hiccup is not a failed
            // sign-in; the code stays valid, so the
            // caller keeps polling and says so.
            return PollResult.Transient(
                "网络抖了一下（${plainNetworkMessage(e)}），" +
                    "正在重试，验证码还有效",
            )
        }
        if (code == 429 || code >= 500) {
            return PollResult.Transient(
                "GitHub 暂时忙（$code），正在重试，" +
                    "验证码还有效",
            )
        }
        val json = try {
            jsonObjectEntry(body)
        } catch (_: Exception) {
            return PollResult.Transient(
                "GitHub 回了看不懂的东西（$code），" +
                    "正在重试，验证码还有效",
            )
        }
        val token = json.optStringEntry("access_token")
            .trimEntry()
        if (token.isNotBlankEntry()) {
            // Oversized token (v9.4.0) is a broken
            // response; fail plainly instead of
            // storing/using a truncated credential.
            return if (token.lengthEntry() > 512) {
                PollResult.Failed("登录没成功，再试一次")
            } else {
                PollResult.Granted(token)
            }
        }
        return when (val error =
            json.optStringEntry("error")) {
            "authorization_pending" -> PollResult.Pending
            "slow_down" -> PollResult.SlowDown
            "expired_token" -> PollResult.Expired
            "access_denied" -> PollResult.Denied
            // v10.90.0: name the real GitHub error
            // instead of a blanket network guess.
            else -> PollResult.Failed(
                if (error.isBlankEntry()) {
                    "登录没成功（GitHub 回了 $code），" +
                        "重新获取验证码"
                } else {
                    "登录没成功（$error），重新获取验证码"
                },
            )
        }
    }

    // ---- api.github.com ----

    internal fun fetchUser(token: String): User {
        val (code, body) = request(
            "GET", "https://api.github.com/user", null, token,
        )
        if (code != 200) throw HttpError(code)
        val json = jsonObjectEntry(body)
        val login = json.optStringEntry("login").trimEntry()
        // Fail-safe (v9.4.0): a 200 with no login
        // is not a signed-in user; cap the name
        // (GitHub logins are at most 39 chars).
        if (login.isBlankEntry()) throw HttpError(code)
        return User(
            login = login.takeEntry(100),
            avatarUrl = httpsOrNullGitHubAuthEntry(
                json.optStringEntry("avatar_url"),
            ),
        )
    }

    // Fail-safe (v9.1.0): owner/repo come from the
    // catalog (mirror-supplied) and are spliced into
    // an authenticated api.github.com path. Only the
    // characters GitHub itself allows may pass, so
    // "../user", "a/b?x", spaces or %-escapes can
    // never turn a star/unstar into a call to some
    // other endpoint. All 396 GitHub repos in the
    // current catalog pass unchanged.
    private inline fun isValidOwner(owner: String): Boolean {
        if (owner.isEmptyEntry() || owner.lengthEntry() > 39) {
            return false
        }
        if (owner[0] == '-' ||
            owner[owner.lengthEntry() - 1] == '-'
        ) {
            return false
        }
        for (ch in owner) {
            val ok = ch in 'a'..'z' || ch in 'A'..'Z' ||
                ch in '0'..'9' || ch == '-'
            if (!ok) return false
        }
        return true
    }

    private inline fun isValidRepoName(repo: String): Boolean {
        if (repo.isEmptyEntry() || repo.lengthEntry() > 100 ||
            repo == "." || repo == ".."
        ) {
            return false
        }
        for (ch in repo) {
            val ok = ch in 'a'..'z' || ch in 'A'..'Z' ||
                ch in '0'..'9' || ch == '.' ||
                ch == '_' || ch == '-'
            if (!ok) return false
        }
        return true
    }

    private inline fun isValidFullName(name: String): Boolean {
        val slash = name.indexOfEntry('/')
        if (slash <= 0 || slash >= name.lengthEntry() - 1) {
            return false
        }
        if (name.indexOfEntry('/', slash + 1) >= 0) return false
        return isValidOwnerGitHubAuthEntry(
            name.substringEntry(0, slash),
        ) && isValidRepoNameGitHubAuthEntry(
            name.substringEntry(slash + 1),
        )
    }

    /** True starred, false not, throws HttpError otherwise. */
    internal fun isStarred(token: String, owner: String, repo: String): Boolean {
        if (!isValidOwnerGitHubAuthEntry(owner) ||
            !isValidRepoNameGitHubAuthEntry(repo)
        ) {
            throw HttpError(422)
        }
        val (code, _) = request(
            "GET",
            "https://api.github.com/user/starred/$owner/$repo",
            null, token,
        )
        return when (code) {
            204 -> true
            404 -> false
            else -> throw HttpError(code)
        }
    }

    internal fun setStarred(
        token: String, owner: String, repo: String, starred: Boolean,
    ) {
        if (!isValidOwnerGitHubAuthEntry(owner) ||
            !isValidRepoNameGitHubAuthEntry(repo)
        ) {
            throw HttpError(422)
        }
        val (code, _) = request(
            if (starred) "PUT" else "DELETE",
            "https://api.github.com/user/starred/$owner/$repo",
            null, token,
        )
        if (code != 204) throw HttpError(code)
    }

    /**
     * Full names ("owner/repo", lowercased) of everything the
     * user starred, newest first as GitHub returns them.
     * Capped at 1000 so a huge star list cannot hang the page.
     */
    internal fun starredRepos(token: String): List<String> {
        val out = arrayListEntry<String>()
        val seen = hashSetEntry<String>()
        var page = 1
        while (page <= 10) {
            val (code, body) = request(
                "GET",
                "https://api.github.com/user/starred" +
                    "?per_page=100&page=$page",
                null, token,
            )
            if (code != 200) throw HttpError(code)
            val array = jsonArrayEntry(body)
            // Page cap (v10.30.0): per_page=100
            // was requested; scan at most that
            // many entries so a malformed huge
            // page cannot make the shelf scan
            // unbounded rows. Real pages are
            // at most 100, list identical.
            val pageCount =
                if (array.lengthEntry() > 100) {
                    100
                } else {
                    array.lengthEntry()
                }
            for (i in 0 until pageCount) {
                val name = array.optJSONObjectEntry(i)
                    ?.optStringEntry("full_name")?.trimEntry()
                    ?.lowercaseEntry()
                // Dedupe + total cap (v9.4.0): a
                // shifting page boundary can repeat
                // a repo; duplicates would double-
                // count the starred shelf.
                if (name != null &&
                    isValidFullNameGitHubAuthEntry(name) &&
                    seen.addEntry(name)
                ) {
                    out.addEntry(name)
                    if (out.sizeEntry() >= 1000) return out
                }
            }
            if (array.lengthEntry() < 100) break
            page++
        }
        return out
    }

    /**
     * Add the sign-in header to a request the app was already
     * making, but only ever for api.github.com. Signed-out or
     * any other host: the connection is left exactly as it was.
     */
    internal fun applyAuthHeader(context: Context, conn: HttpURLConnection) {
        // Fail-safe (v9.1.0): host alone is not enough;
        // an http://api.github.com URL would carry
        // the token in clear text. https only.
        if (conn.url.protocol != "https" ||
            conn.url.host != "api.github.com"
        ) {
            return
        }
        val token = token(context) ?: return
        conn.setRequestPropertyEntry("Authorization", "Bearer $token")
    }

    /** "owner/repo" for GitHub-sourced apps, else null. */
    internal fun repoOf(app: CatalogApp): String? {
        if (app.sourceType != "github") return null
        val repo =
            app.sourceRepo?.trimEntry().orEmptyEntry()
        // v9.1.0: strict owner/repo shape (see
        // isValidOwner); anything else gets no star
        // button instead of a spliced API path.
        return if (isValidFullNameGitHubAuthEntry(repo)) repo else null
    }

    // ---- plumbing ----

    private inline fun request(
        method: String,
        url: String,
        form: Map<String, String>?,
        token: String?,
    ): Pair<Int, String> {
        val conn = urlEntry(url).openConnectionEntry() as HttpURLConnection
        try {
            conn.requestMethod = method
            // Fail-safe (v9.4.0): never let a 302
            // carry the Authorization header to
            // another host; GitHub auth endpoints
            // answer directly.
            conn.instanceFollowRedirects = false
            conn.connectTimeout = 10_000
            conn.readTimeout = 20_000
            conn.setRequestPropertyEntry("User-Agent", USER_AGENT)
            conn.setRequestPropertyEntry("Accept", "application/json")
            conn.setRequestPropertyEntry(
                "X-GitHub-Api-Version", "2022-11-28",
            )
            if (token != null &&
                conn.url.protocol == "https" &&
                conn.url.host == "api.github.com"
            ) {
                conn.setRequestPropertyEntry(
                    "Authorization", "Bearer $token",
                )
            }
            if (form != null) {
                // Perf (v10.41.0): direct join, same
                // encoded body.
                val encoded = form.entriesEntry().joinEntry("&") {
                    URLEncoder.encode(it.key, "UTF-8") + "=" +
                        URLEncoder.encode(it.value, "UTF-8")
                }
                conn.doOutput = true
                conn.setRequestPropertyEntry(
                    "Content-Type",
                    "application/x-www-form-urlencoded",
                )
                conn.outputStreamEntry().use {
                    it.writeEntry(encoded.toByteArrayEntry(SharedUtf8))
                }
            }
            val code = conn.responseCodeEntry()
            val stream = if (code in 200..299) {
                conn.inputStreamEntry()
            } else {
                conn.errorStream
            }
            val body = stream?.use { input ->
                val out = ByteArrayOutputStream(32 * 1024)
                val buf = ioBufferEntry()
                while (true) {
                    val n = input.read(buf, 0, 16 * 1024)
                    if (n < 0) break
                    // Early stop (v10.38.0): same
                    // cap, judged before the write.
                    if (out.sizeEntry() + n > 2 * 1024 * 1024) {
                        throw java.io.IOException("response too large")
                    }
                    out.writeEntry(buf, 0, n)
                }
                out.toString(SharedUtf8.name())
            } ?: ""
            return code to body
        } finally {
            conn.disconnectEntry()
        }
    }

private fun isValidRepoNameGitHubAuthEntry(repo: String): Boolean =
isValidRepoName(repo = repo)

private fun isValidOwnerGitHubAuthEntry(owner: String): Boolean =
isValidOwner(owner = owner)

private fun isValidFullNameGitHubAuthEntry(name: String): Boolean =
isValidFullName(name = name)

private fun httpsOrNullGitHubAuthEntry(url: String?): String? =
httpsOrNull(url = url)
}

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

internal inline fun GitHubAuth.plainFailureGitHubAuthEntry(prefix: String, e: Exception): String =
    plainFailure(prefix = prefix, e = e)

internal inline fun GitHubAuth.tokenGitHubAuthEntry(context: Context): String? =
    token(context = context)

internal inline fun GitHubAuth.saveTokenGitHubAuthEntry(context: Context, token: String) =
    saveToken(context = context, token = token)

internal inline fun GitHubAuth.clearGitHubAuthEntry(context: Context) =
    clear(context = context)

internal inline fun GitHubAuth.cachedUserGitHubAuthEntry(context: Context): GitHubAuth.User? =
    cachedUser(context = context)

internal inline fun GitHubAuth.saveUserGitHubAuthEntry(context: Context, user: GitHubAuth.User) =
    saveUser(context = context, user = user)

internal inline fun GitHubAuth.requestDeviceCodeGitHubAuthEntry(): GitHubAuth.DeviceCode =
    requestDeviceCode()

internal inline fun GitHubAuth.pollTokenGitHubAuthEntry(deviceCode: String): GitHubAuth.PollResult =
    pollToken(deviceCode = deviceCode)

internal inline fun GitHubAuth.fetchUserGitHubAuthEntry(token: String): GitHubAuth.User =
    fetchUser(token = token)

internal inline fun GitHubAuth.isStarredGitHubAuthEntry(token: String, owner: String, repo: String): Boolean =
    isStarred(token = token, owner = owner, repo = repo)

internal inline fun GitHubAuth.setStarredGitHubAuthEntry(
        token: String, owner: String, repo: String, starred: Boolean,
    ) =
    setStarred(token = token, owner = owner, repo = repo, starred = starred)

internal inline fun GitHubAuth.starredReposGitHubAuthEntry(token: String): List<String> =
    starredRepos(token = token)

internal inline fun GitHubAuth.applyAuthHeaderGitHubAuthEntry(context: Context, conn: HttpURLConnection) =
    applyAuthHeader(context = context, conn = conn)

internal inline fun GitHubAuth.repoOfGitHubAuthEntry(app: CatalogApp): String? =
    repoOf(app = app)
