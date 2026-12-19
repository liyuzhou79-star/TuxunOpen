package com.tuxunopen.android.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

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
object GitHubAuth {
    // Public OAuth App client id (device flow enabled). This is
    // not a secret: it only names the app on GitHub's page.
    const val CLIENT_ID = "Ov23lio7J5LIT41I2tDx"

    // read:user for the account name/avatar, public_repo so
    // starring public repositories works. Nothing else.
    private const val SCOPES = "read:user public_repo"

    private const val PREFS = "tuxunopen-github"
    private const val KEY_TOKEN = "tokenEnc"
    private const val KEY_LOGIN = "login"
    private const val KEY_AVATAR = "avatarUrl"
    private const val KEY_ALIAS = "tuxunopen-github-token"

    data class DeviceCode(
        val userCode: String,
        val deviceCode: String,
        val verificationUri: String,
        val expiresInSeconds: Int,
        val intervalSeconds: Int,
    )

    sealed interface PollResult {
        data class Granted(val token: String) : PollResult
        data object Pending : PollResult
        data object SlowDown : PollResult
        data object Expired : PollResult
        data object Denied : PollResult
        data class Failed(val message: String) : PollResult
    }

    data class User(val login: String, val avatarUrl: String?)

    /** HTTP status carried out so the UI can tell 401 apart. */
    class HttpError(val code: Int) : Exception("HTTP $code")

    // ---- token storage (Keystore AES-GCM) ----

    fun token(context: Context): String? {
        val stored = context.cachedPrefs(PREFS)
            .getString(KEY_TOKEN, null) ?: return null
        return try {
            val raw = Base64.decode(stored, Base64.NO_WRAP)
            if (raw.size <= 12) return null
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE, secretKey(),
                GCMParameterSpec(128, raw.copyOfRange(0, 12)),
            )
            String(
                cipher.doFinal(raw.copyOfRange(12, raw.size)),
                Charsets.UTF_8,
            ).ifBlank { null }
        } catch (_: Exception) {
            // Key gone or data damaged: treat as signed out
            // rather than crashing or looping on bad data.
            clear(context)
            null
        }
    }

    fun saveToken(context: Context, token: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val sealed = cipher.iv + cipher.doFinal(
            token.toByteArray(Charsets.UTF_8),
        )
        context.cachedPrefs(PREFS).edit()
            .putString(
                KEY_TOKEN,
                Base64.encodeToString(sealed, Base64.NO_WRAP),
            )
            .apply()
    }

    fun clear(context: Context) {
        context.cachedPrefs(PREFS).edit()
            .remove(KEY_TOKEN)
            .remove(KEY_LOGIN)
            .remove(KEY_AVATAR)
            .apply()
    }

    fun cachedUser(context: Context): User? {
        val prefs = context.cachedPrefs(PREFS)
        val login = prefs.getString(KEY_LOGIN, null)
            ?.ifBlank { null } ?: return null
        return User(login, prefs.getString(KEY_AVATAR, null))
    }

    fun saveUser(context: Context, user: User) {
        context.cachedPrefs(PREFS).edit()
            .putString(KEY_LOGIN, user.login)
            .putString(KEY_AVATAR, user.avatarUrl)
            .apply()
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore")
        keyStore.load(null)
        (keyStore.getEntry(KEY_ALIAS, null)
            as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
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
        return generator.generateKey()
    }

    // ---- device flow ----

    fun requestDeviceCode(): DeviceCode {
        val (code, body) = request(
            "POST", "https://github.com/login/device/code",
            form = mapOf(
                "client_id" to CLIENT_ID,
                "scope" to SCOPES,
            ),
            token = null,
        )
        val json = JSONObject(body)
        if (code != 200 || json.has("error")) {
            throw HttpError(code)
        }
        return DeviceCode(
            userCode = json.getString("user_code"),
            deviceCode = json.getString("device_code"),
            verificationUri = json.optString(
                "verification_uri", "https://github.com/login/device",
            ),
            expiresInSeconds = json.optInt("expires_in", 900),
            intervalSeconds = json.optInt("interval", 5)
                .coerceAtLeast(1),
        )
    }

    fun pollToken(deviceCode: String): PollResult {
        val (_, body) = try {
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
        } catch (_: Exception) {
            return PollResult.Failed("连不上 GitHub，检查一下网络")
        }
        val json = try {
            JSONObject(body)
        } catch (_: Exception) {
            return PollResult.Failed("GitHub 回了看不懂的东西，再试一次")
        }
        val token = json.optString("access_token")
        if (token.isNotBlank()) return PollResult.Granted(token)
        return when (json.optString("error")) {
            "authorization_pending" -> PollResult.Pending
            "slow_down" -> PollResult.SlowDown
            "expired_token" -> PollResult.Expired
            "access_denied" -> PollResult.Denied
            else -> PollResult.Failed("登录没成功，再试一次")
        }
    }

    // ---- api.github.com ----

    fun fetchUser(token: String): User {
        val (code, body) = request(
            "GET", "https://api.github.com/user", null, token,
        )
        if (code != 200) throw HttpError(code)
        val json = JSONObject(body)
        return User(
            login = json.optString("login"),
            avatarUrl = json.optString("avatar_url")
                .ifBlank { null },
        )
    }

    /** True starred, false not, throws HttpError otherwise. */
    fun isStarred(token: String, owner: String, repo: String): Boolean {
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

    fun setStarred(
        token: String, owner: String, repo: String, starred: Boolean,
    ) {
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
    fun starredRepos(token: String): List<String> {
        val out = ArrayList<String>()
        var page = 1
        while (page <= 10) {
            val (code, body) = request(
                "GET",
                "https://api.github.com/user/starred" +
                    "?per_page=100&page=$page",
                null, token,
            )
            if (code != 200) throw HttpError(code)
            val array = JSONArray(body)
            for (i in 0 until array.length()) {
                val name = array.optJSONObject(i)
                    ?.optString("full_name")?.lowercaseDirect()
                if (!name.isNullOrBlankDirect()) out.add(name)
            }
            if (array.length() < 100) break
            page++
        }
        return out
    }

    /**
     * Add the sign-in header to a request the app was already
     * making, but only ever for api.github.com. Signed-out or
     * any other host: the connection is left exactly as it was.
     */
    fun applyAuthHeader(context: Context, conn: HttpURLConnection) {
        if (conn.url.host != "api.github.com") return
        val token = token(context) ?: return
        conn.setRequestProperty("Authorization", "Bearer $token")
    }

    /** "owner/repo" for GitHub-sourced apps, else null. */
    fun repoOf(app: CatalogApp): String? {
        if (app.sourceType != "github") return null
        val repo =
            app.sourceRepo?.trimDirect().orEmptyDirect()
        val slash = repo.indexOf('/')
        if (slash <= 0 || slash >= repo.length - 1) return null
        if (repo.indexOf('/', slash + 1) >= 0) return null
        return repo
    }

    // ---- plumbing ----

    private fun request(
        method: String,
        url: String,
        form: Map<String, String>?,
        token: String?,
    ): Pair<Int, String> {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = 10_000
            conn.readTimeout = 20_000
            conn.setRequestProperty("User-Agent", USER_AGENT)
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty(
                "X-GitHub-Api-Version", "2022-11-28",
            )
            if (token != null && conn.url.host == "api.github.com") {
                conn.setRequestProperty(
                    "Authorization", "Bearer $token",
                )
            }
            if (form != null) {
                val encoded = form.entries.joinToString("&") {
                    URLEncoder.encode(it.key, "UTF-8") + "=" +
                        URLEncoder.encode(it.value, "UTF-8")
                }
                conn.doOutput = true
                conn.setRequestProperty(
                    "Content-Type",
                    "application/x-www-form-urlencoded",
                )
                conn.outputStream.use {
                    it.write(encoded.toByteArray(Charsets.UTF_8))
                }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) {
                conn.inputStream
            } else {
                conn.errorStream
            }
            val body = stream?.use { input ->
                val out = ByteArrayOutputStream(32 * 1024)
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    if (out.size() > 2 * 1024 * 1024) {
                        throw java.io.IOException("response too large")
                    }
                }
                out.toString(Charsets.UTF_8.name())
            } ?: ""
            return code to body
        } finally {
            conn.disconnect()
        }
    }
}
