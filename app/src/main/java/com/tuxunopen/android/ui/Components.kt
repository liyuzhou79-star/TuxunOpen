@file:OptIn(
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Surface
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.InstalledInfo
import com.tuxunopen.android.data.formatAge
import com.tuxunopen.android.data.formatSize
import com.tuxunopen.android.data.formatStars
import com.tuxunopen.android.data.hasUpdate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * In-memory image cache (v2.1.0 performance pass). Before this,
 * every list item scrolling back into view re-decoded its icon
 * from disk on IO, screenshots decoded at full resolution, and
 * the home icon preload raced the cards for the same URLs.
 * Keyed by URL + decode size; capped by decoded bytes so a
 * screenshot-heavy session cannot grow without bound.
 */
private val imageMemoryCache =
    object : android.util.LruCache<String, ImageBitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            (value.width.toLong() * value.height.toLong() * 4L)
                .coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
    }

/** One in-flight load per cache key; concurrent callers queue. */
private val imageLoadMutexes =
    java.util.concurrent.ConcurrentHashMap<String, Mutex>()

private fun decodeSampled(
    bytes: ByteArray?,
    file: java.io.File?,
    maxDimensionPx: Int,
): ImageBitmap? {
    // v2.8.1: a zero/negative cap from any future caller must
    // not spin the sampling loop or overflow sample.
    val capPx = maxDimensionPx.coerceIn(64, 4096)
    if (bytes == null && file == null) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    if (bytes != null) {
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    } else if (file != null) {
        BitmapFactory.decodeFile(file.absolutePath, bounds)
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    // Crash fix (v2.7.0): sample by LONG edge. The old AND
    // condition never sampled phone screenshots (1080x2400,
    // max=1024: width/2 < max immediately), so detail pages
    // decoded up to 6 full-resolution bitmaps at once and
    // died with OutOfMemoryError (an Error, uncatchable by
    // catch(Exception)) when a card was tapped.
    var sample = 1
    val longEdge = maxOf(bounds.outWidth, bounds.outHeight)
    while (sample <= 32768 && longEdge / (sample * 2) >= capPx) {
        sample *= 2
    }
    // Total-pixel cap as a second belt: ~1MP per image.
    while (sample <= 32768 &&
        (bounds.outWidth / sample).toLong() *
        (bounds.outHeight / sample).toLong() > 1_048_576L
    ) {
        sample *= 2
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return try {
        val bitmap = if (bytes != null) {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        } else {
            file?.let {
                BitmapFactory.decodeFile(it.absolutePath, options)
            }
        }
        bitmap?.asImageBitmap()
    } catch (_: OutOfMemoryError) {
        imageMemoryCache.evictAll()
        null
    } catch (_: Exception) {
        // Corrupt/hostile image bytes: placeholder, never crash.
        null
    }
}

/**
 * Load an image with memory + disk cache, decoded down to about
 * [maxDimensionPx] on the long side (icons never need the
 * original 1024px, screenshots never need 4K in a card).
 */
suspend fun loadImageCached(
    context: android.content.Context,
    url: String,
    maxDimensionPx: Int = 1024,
): ImageBitmap? {
    val cacheKey = url + "@" + maxDimensionPx
    imageMemoryCache.get(cacheKey)?.let { return it }
    val mutex = imageLoadMutexes.getOrPut(cacheKey) {
        Mutex()
    }
    try {
        return mutex.withLock {
            // Whoever held the lock before us may have filled it.
            imageMemoryCache.get(cacheKey)?.let { return@withLock it }
            val loaded = loadImageFromDiskOrNetwork(
                context, url, maxDimensionPx,
            )
            if (loaded != null) imageMemoryCache.put(cacheKey, loaded)
            loaded
        }
    } finally {
        imageLoadMutexes.remove(cacheKey, mutex)
    }
}

private suspend fun loadImageFromDiskOrNetwork(
    context: android.content.Context,
    url: String,
    maxDimensionPx: Int,
): ImageBitmap? = withContext(Dispatchers.IO) {
    val dir = java.io.File(context.cacheDir, "icons").apply { mkdirs() }
    val key = java.security.MessageDigest.getInstance("SHA-256")
        .digest(url.toByteArray()).joinToString("") { "%02x".format(it) }
    val file = java.io.File(dir, key)
    if (file.exists() && file.length() > 0) {
        decodeSampled(null, file, maxDimensionPx)
            ?.let { return@withContext it }
    }
    // Offline mode (v1.2.0): cache hits above still show, but
    // nothing new is fetched over the network.
    if (com.tuxunopen.android.data.SettingsStore.offlineModeEnabled(context)) return@withContext null
    // Catalog image URLs are remote data: http/https only, so a
    // file:/ftp: URL can never make the store read local files.
    if (!url.startsWith("https://", true) &&
        !url.startsWith("http://", true)
    ) {
        return@withContext null
    }
    try {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 20_000
            setRequestProperty("User-Agent", "TuxunOpen/0.5.0 (Android)")
        }
        try {
            if (conn.responseCode in 200..299) {
                // Bounded read: a huge/hostile image response
                // must not OOM the store (v2.7.0 crash fix).
                val bytes = conn.inputStream.use { input ->
                    val out = java.io.ByteArrayOutputStream()
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        if (out.size() > 16 * 1024 * 1024) {
                            return@use null
                        }
                    }
                    out.toByteArray()
                } ?: return@withContext null
                file.writeBytes(bytes)
                decodeSampled(bytes, null, maxDimensionPx)
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    } catch (_: Exception) {
        null
    }
}

/** App icon: real icon from the catalog when present, letter tile otherwise. */
@Composable
fun AppIcon(app: CatalogApp, size: Int = 52) {
    var bitmap by remember(app.id, app.iconUrl) { mutableStateOf<ImageBitmap?>(null) }
    val iconContext = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(app.iconUrl) {
        val url = app.iconUrl ?: return@LaunchedEffect
        bitmap = loadImageCached(iconContext, url, maxDimensionPx = (size * 4).coerceIn(96, 512))
    }
    val shape = MaterialTheme.shapes.large
    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = null,
            modifier = Modifier.size(size.dp).clip(shape),
            contentScale = ContentScale.Crop,
        )
    } else {
        val containers = listOf(
            MaterialTheme.colorScheme.primaryContainer to
                MaterialTheme.colorScheme.onPrimaryContainer,
            MaterialTheme.colorScheme.secondaryContainer to
                MaterialTheme.colorScheme.onSecondaryContainer,
            MaterialTheme.colorScheme.tertiaryContainer to
                MaterialTheme.colorScheme.onTertiaryContainer,
        )
        val (bg, fg) = containers[(app.id.hashCode() and Int.MAX_VALUE) % containers.size]
        // No official icon source for this app: honest generic placeholder,
        // never a redrawn fake brand mark.
        Box(
            modifier = Modifier.size(size.dp).clip(shape).background(bg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.Apps,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size((size * 0.52f).dp),
            )
        }
    }
}

/** Plain tier for a 0-100 quality score; null when unscored (-1). */
fun qualityTier(quality: Int): String? = when {
    quality < 0 -> null
    quality >= 80 -> "优秀"
    quality >= 60 -> "良好"
    quality >= 40 -> "一般"
    else -> "待提升"
}

/** Days since the catalog release date; null when unknown.
 *  No stale field in the catalog yet, so this is computed
 *  UI-side from publishedAt. */
private val publishedDateCache =
    java.util.concurrent.ConcurrentHashMap<String, Long>()

fun staleDays(app: CatalogApp): Long? {
    // Cards call this on every recomposition; parsing the same
    // date string with a fresh SimpleDateFormat each time was
    // pure waste. Cache the parsed epoch (Long.MIN_VALUE = the
    // string does not parse), compute the age fresh.
    val raw = (app.publishedAt ?: "").substringBefore('T')
    if (raw.isEmpty()) return null
    if (publishedDateCache.size > 512) publishedDateCache.clear()
    val epoch = publishedDateCache.getOrPut(raw) {
        try {
            java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                .parse(raw)?.time ?: Long.MIN_VALUE
        } catch (_: Exception) {
            Long.MIN_VALUE
        }
    }
    if (epoch == Long.MIN_VALUE) return null
    return ((System.currentTimeMillis() - epoch) / 86_400_000L)
        .coerceAtLeast(0L)
}

/** Over a year without a release: possibly unmaintained. */
fun isStale(app: CatalogApp): Boolean = (staleDays(app) ?: 0L) > 365L

@Composable
fun QualityBadge(app: CatalogApp) {
    if (app.quality < 0) return
    Badge(
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) { Text("质量 ${app.quality}") }
}

@Composable
fun StaleBadge(app: CatalogApp) {
    if (!isStale(app)) return
    Badge(
        containerColor = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) { Text("久未更新") }
}

/**
 * Non-clickable info chip (v1.8.0 audit): source/quality/fact
 * labels used to be AssistChips with an empty onClick, so they
 * rippled like buttons but did nothing. A plain Surface says
 * "this is a label" honestly; real actions keep real chips.
 */
@Composable
fun InfoChip(label: String, icon: ImageVector? = null) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = 12.dp,
                vertical = 7.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                softWrap = true,
            )
        }
    }
}

@Composable
fun SourceBadge(app: CatalogApp) {
    // FlowRow, not a horizontal scroll: long labels wrap to the
    // next line instead of hiding off the right edge (v1.8.0).
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        InfoChip(app.sourceLabel)
        if (app.origin == "curated") {
            InfoChip("精选")
        }
        if (app.origin == "auto") {
            InfoChip("自动发现")
        }
        if (app.isExternal) {
            InfoChip("官方外链")
        }
        if (app.quality >= 0) {
            InfoChip(
                "质量分 ${app.quality}" +
                    (qualityTier(app.quality)
                        ?.let { " · $it" } ?: ""),
            )
        }
        if (isStale(app)) {
            InfoChip("久未更新")
        }
    }
}


/**
 * Open a web link without ever crashing the store (device report
 * 2026-12-19: tapping official-site links exited the app).
 * Missing scheme gets https://; anything unopenable is swallowed
 * with a plain toast instead of an ActivityNotFound crash.
 */
fun android.content.Context.safeOpenUrl(rawUrl: String?) {
    val url = rawUrl?.trim().orEmpty()
    if (url.isEmpty()) {
        // External-jump audit (v3.3.0): an empty link used to
        // fail silently; say so plainly instead.
        try {
            android.widget.Toast.makeText(
                this, "这个链接是空的，已拦下",
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        } catch (_: Exception) {
        }
        return
    }
    // Only http/https ever leaves the store (v2.7.0 audit):
    // intent:/file:/javascript: style links from catalog data
    // must not reach startActivity.
    val lower = url.lowercase()
    // v2.8.0 audit: also block scheme-without-slashes links
    // (intent:..., file:..., javascript:...), whitespace or
    // control characters inside, and absurdly long URLs —
    // catalog data must never reach startActivity raw.
    val schemeLike = Regex("^[a-z][a-z0-9+.-]*:").containsMatchIn(lower)
    val dirty = url.length > 8192 || url.any {
        it.isWhitespace() || it.isISOControl()
    }
    if (dirty || (schemeLike &&
        !lower.startsWith("https://") &&
        !lower.startsWith("http://"))
    ) {
        try {
            android.widget.Toast.makeText(
                this, "这个链接不是普通网页链接，已拦下",
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        } catch (_: Exception) {
        }
        return
    }
    val normalized = when {
        lower.startsWith("https://") ||
            lower.startsWith("http://") -> url
        else -> "https://$url"
    }
    try {
        startActivity(
            android.content.Intent(
                android.content.Intent.ACTION_VIEW,
                android.net.Uri.parse(normalized),
            ).apply {
                if (this@safeOpenUrl !is android.app.Activity) {
                    addFlags(
                        android.content.Intent.FLAG_ACTIVITY_NEW_TASK,
                    )
                }
            },
        )
    } catch (_: Exception) {
        try {
            android.widget.Toast.makeText(
                this, "打不开这个链接，可能没有浏览器可用",
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        } catch (_: Exception) {
        }
    }
}

/**
 * Guarded startActivity (v2.3.0 family audit): every share /
 * export / chooser jump goes through here so a missing handler
 * app shows a plain toast instead of exiting the store.
 */
fun android.content.Context.safeStartActivity(
    intent: android.content.Intent,
    failMessage: String = "打不开这个操作，可能没有可用的应用",
) {
    try {
        if (this !is android.app.Activity) {
            intent.addFlags(
                android.content.Intent.FLAG_ACTIVITY_NEW_TASK,
            )
        }
        startActivity(intent)
    } catch (_: Exception) {
        try {
            android.widget.Toast.makeText(
                this, failMessage,
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        } catch (_: Exception) {
        }
    }
}

/**
 * Uninstall intent with a validated package name (v2.9.0
 * external-jump audit): catalog data must never reach
 * Uri.parse("package:" + ...) raw. Null means the recorded
 * package name is malformed; callers say so plainly instead
 * of silently doing nothing.
 */
fun uninstallIntentOrNull(
    packageName: String,
): android.content.Intent? =
    if (com.tuxunopen.android.data.isValidPackageName(packageName)) {
        android.content.Intent(
            android.content.Intent.ACTION_DELETE,
            android.net.Uri.parse("package:" + packageName),
        )
    } else {
        null
    }

/**
 * Guarded clipboard copy (v3.4.0 external audit): copying
 * used to assume success silently; now it says 已复制, or
 * plainly that the copy failed, and never crashes.
 */
fun android.content.Context.safeCopyText(
    clipboard: androidx.compose.ui.platform.ClipboardManager,
    text: String,
    doneMessage: String = "已复制",
) {
    try {
        clipboard.setText(
            androidx.compose.ui.text.AnnotatedString(text),
        )
        android.widget.Toast.makeText(
            this, doneMessage,
            android.widget.Toast.LENGTH_SHORT,
        ).show()
    } catch (_: Exception) {
        try {
            android.widget.Toast.makeText(
                this, "复制失败，请长按手动复制",
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        } catch (_: Exception) {
        }
    }
}

/** Guarded plain-text share chooser (v2.3.0). */
fun android.content.Context.safeShareText(
    title: String,
    text: String,
    subject: String? = null,
) {
    // Cap huge payloads (v2.8.0 audit): an oversized
    // EXTRA_TEXT can kill the chooser transaction and exit
    // the store instead of sharing.
    val safeText = if (text.length > 100_000) {
        text.take(100_000) + "\n（内容太长，后面省略了）"
    } else {
        text
    }
    safeStartActivity(
        android.content.Intent.createChooser(
            android.content.Intent(
                android.content.Intent.ACTION_SEND,
            ).apply {
                type = "text/plain"
                if (subject != null) {
                    putExtra(
                        android.content.Intent.EXTRA_SUBJECT,
                        subject,
                    )
                }
                putExtra(
                    android.content.Intent.EXTRA_TEXT, safeText,
                )
            },
            title,
        ),
        "没有可用的分享应用",
    )
}

/**
 * The one real action button used in lists and detail.
 * States: 安装 / 更新 / 打开 / 下载中% / 校验中 / 待安装 / 重试.
 */
@Composable
fun InstallButton(
    app: CatalogApp,
    installed: InstalledInfo?,
    download: DownloadState,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpen: () -> Unit,
    onCancel: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (app.isExternal) {
        // License does not allow in-store download: jump to official page.
        val context = androidx.compose.ui.platform.LocalContext.current
        if (com.tuxunopen.android.data.SettingsStore.offlineModeEnabled(context)) {
            // Offline mode (v1.2.0): do not jump out to the
            // browser either; say why the button is inert.
            OutlinedButton(
                onClick = {},
                enabled = false,
                shapes = ButtonDefaults.shapes(),
                modifier = modifier,
            ) {
                Icon(Icons.Filled.OpenInNew, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("离线模式开着")
            }
            return
        }
        OutlinedButton(
            onClick = {
                context.safeOpenUrl(
                    app.sourceUrl
                        ?: app.sourceRepo?.let { "https://github.com/$it" },
                )
            },
            shapes = ButtonDefaults.shapes(),
            modifier = modifier,
        ) {
            Icon(Icons.Filled.OpenInNew, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("前往官方 GitHub")
        }
        return
    }
    val update = installed != null && hasUpdate(app, installed)
    // Animate only on state KIND changes. Keying AnimatedContent on the
    // whole DownloadState restarted the size animation on every percent
    // tick and stretched the progress bar vertically (device report
    // 2026-12-19). Percent updates now recompose in place.
    val kind = when (download) {
        is DownloadState.Downloading -> "downloading"
        DownloadState.Queued -> "queued"
        DownloadState.Verifying -> "verifying"
        is DownloadState.ReadyToInstall -> "ready"
        is DownloadState.Failed -> "failed"
        DownloadState.Idle -> "idle"
    }
    AnimatedContent(targetState = kind, label = "install-button", transitionSpec = { fadeIn() togetherWith fadeOut() }) {
        when (val state = download) {
            is DownloadState.Downloading -> {
                Column(modifier = modifier) {
                    Button(
                        onClick = onCancel,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        LoadingIndicator(modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "下载中 ${state.percent}% · 点按取消" +
                                if (state.bytesPerSecond > 0) {
                                    " · " + formatSize(state.bytesPerSecond) + "/s"
                                } else {
                                    ""
                                },
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { state.percent / 100f },
                        modifier = Modifier.fillMaxWidth()
                            .height(6.dp)
                            .clip(MaterialTheme.shapes.extraSmall),
                    )
                    // Retry wiring: the downloader's plain-language
                    // note (or the attempt count) is shown, never
                    // swallowed, so a stall reads as a retry.
                    val retryNote = state.note ?: if (state.attempt > 1) {
                        "网络中断，正在重试（第 ${state.attempt} 次）…"
                    } else {
                        null
                    }
                    if (retryNote != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = retryNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            DownloadState.Queued -> {
                Button(
                    onClick = onCancel,
                    shapes = ButtonDefaults.shapes(),
                    modifier = modifier,
                ) {
                    LoadingIndicator(modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("排队中 · 点按取消")
                }
            }
            DownloadState.Verifying -> {
                Button(
                    onClick = {},
                    enabled = false,
                    shapes = ButtonDefaults.shapes(),
                    modifier = modifier,
                ) {
                    LoadingIndicator(modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("校验中")
                }
            }
            is DownloadState.ReadyToInstall -> {
                Button(
                    onClick = onInstall,
                    shapes = ButtonDefaults.shapes(),
                    modifier = modifier,
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("待安装，点这里装")
                }
            }
            is DownloadState.Failed -> {
                OutlinedButton(
                    onClick = onDownload,
                    shapes = ButtonDefaults.shapes(),
                    modifier = modifier,
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("重试")
                }
            }
            DownloadState.Idle -> {
                when {
                    installed == null -> Button(
                        onClick = onDownload,
                        shapes = ButtonDefaults.shapes(),
                        modifier = modifier,
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("安装")
                    }
                    update -> Button(
                        onClick = onDownload,
                        shapes = ButtonDefaults.shapes(),
                        modifier = modifier,
                    ) {
                        Icon(Icons.Filled.SystemUpdate, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("更新")
                    }
                    else -> OutlinedButton(
                        onClick = onOpen,
                        shapes = ButtonDefaults.shapes(),
                        modifier = modifier,
                    ) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("打开")
                    }
                }
            }
        }
    }
}

/** One catalog row: icon, name, one-line intro, version + size, action. */
@Composable
fun AppRow(
    app: CatalogApp,
    installed: InstalledInfo?,
    download: DownloadState,
    favorite: Boolean = false,
    pinned: Boolean = false,
    compareSelected: Boolean = false,
    onToggleCompare: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpen: () -> Unit,
    onCancel: () -> Unit = {},
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        // Button sits BELOW the text (device screenshot
        // 2026-12-19): a wide "前往官方 GitHub" button in the
        // same Row squeezed the text column into a narrow
        // vertical strip, one character per line.
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
        ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(app)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                // Name owns its line; badges wrap below in a
                // FlowRow (v2.3.0 family audit). Badges sharing
                // the name Row squeezed long names and clipped
                // the quality badge on device.
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (pinned || app.quality >= 0 || isStale(app) ||
                    favorite
                ) {
                    Spacer(Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement =
                            Arrangement.spacedBy(6.dp),
                        verticalArrangement =
                            Arrangement.spacedBy(4.dp),
                    ) {
                        if (pinned) {
                            Badge(
                                containerColor = MaterialTheme
                                    .colorScheme.primaryContainer,
                                contentColor = MaterialTheme
                                    .colorScheme.onPrimaryContainer,
                            ) { Text("精选") }
                        }
                        if (app.quality >= 0) {
                            QualityBadge(app)
                        }
                        if (isStale(app)) {
                            StaleBadge(app)
                        }
                        if (favorite) {
                            Icon(
                                Icons.Filled.Favorite,
                                contentDescription = "已收藏",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
                Text(
                    text = app.intro,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    // Intro wraps further at large font sizes
                    // instead of cutting off mid-sentence.
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (app.isExternal) {
                        // External-only: no in-store package, so
                        // no size to show (was a meaningless
                        // 0 B). Say where the download lives.
                        "${app.versionName} · 官方外链 · " +
                            "去作者页面下载 · " +
                            formatAge(app.publishedAt) +
                            (app.stars?.let {
                                " · ★ ${formatStars(it)}"
                            } ?: "")
                    } else {
                        "${app.versionName} · " +
                            "${formatSize(app.apkSize)} · " +
                            "${app.sourceLabel} · " +
                            formatAge(app.publishedAt) +
                            (app.stars?.let {
                                " · ★ ${formatStars(it)}"
                            } ?: "")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (download is DownloadState.Downloading &&
                    (download.note != null || download.attempt > 1)
                ) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = download.note
                            ?: "网络中断，正在重试（第 ${download.attempt} 次）…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (download is DownloadState.Failed) {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = download.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            if (onToggleCompare != null) {
                IconButton(onClick = onToggleCompare) {
                    Icon(
                        Icons.Filled.CompareArrows,
                        contentDescription = if (compareSelected) {
                            "把 ${app.name} 移出对比"
                        } else {
                            "把 ${app.name} 加入对比"
                        },
                        tint = if (compareSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme
                                .onSurfaceVariant
                        },
                        modifier = Modifier
                            .size(22.dp)
                            .background(
                                if (compareSelected) {
                                    MaterialTheme.colorScheme
                                        .primaryContainer
                                } else {
                                    MaterialTheme.colorScheme
                                        .surfaceContainerHigh
                                },
                                MaterialTheme.shapes.small,
                            )
                            .padding(2.dp),
                    )
                }
            }
        }
            Spacer(Modifier.height(12.dp))
            InstallButton(
                app = app,
                installed = installed,
                download = download,
                onDownload = onDownload,
                onInstall = onInstall,
                onOpen = onOpen,
                onCancel = onCancel,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Proper empty state: icon + one line + optional action. Never a blank board. */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(84.dp)
                .clip(MaterialTheme.shapes.extraLarge)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            Button(onClick = onAction, shapes = ButtonDefaults.shapes()) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 4.dp, top = 20.dp, bottom = 10.dp)
            .semantics { heading() },
    )
}

/** Remote image with disk-free simple loading; null while loading/failed. */
@Composable
fun RemoteImage(
    url: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    contentDescription: String? = null,
) {
    var bitmap by remember(url) { mutableStateOf<ImageBitmap?>(null) }
    val imgContext = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(url) {
        // Thumbnails never need 1024px; 512 halves peak
        // bitmap memory on screenshot-heavy detail pages.
        bitmap = loadImageCached(imgContext, url, maxDimensionPx = 512)
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
        )
    } else {
        Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh))
    }
}
