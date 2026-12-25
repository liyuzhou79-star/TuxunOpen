@file:OptIn(
    ExperimentalLayoutApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.tuxunopen.android.ui

import android.app.Activity
import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.media.ExifInterface
import android.net.Uri
import android.provider.MediaStore
import android.util.LruCache
import android.widget.Toast
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.State
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.NestedScrollDispatcher
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import com.tuxunopen.android.data.SettingsStore
import com.tuxunopen.android.data.launchEntry
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope

import com.tuxunopen.android.data.hexStringEntry

import com.tuxunopen.android.data.externalOpenButtonText
import com.tuxunopen.android.data.hasUpdateEntry
import com.tuxunopen.android.data.formatAgeEntry
import com.tuxunopen.android.data.isSafeHttpsAuthorityEntry
import com.tuxunopen.android.data.screenshotSaveFileName
import com.tuxunopen.android.data.publishedAgeDaysEntry

import com.tuxunopen.android.data.formatStarsEntry
import com.tuxunopen.android.data.formatSizeEntry
import com.tuxunopen.android.data.writeEntry
import com.tuxunopen.android.data.threadLocalEntry
import com.tuxunopen.android.data.delayEntry
import com.tuxunopen.android.data.mutexEntry

import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.ui.platform.LocalDensity

import androidx.compose.ui.platform.LocalClipboardManager

import androidx.compose.ui.graphics.toArgb

import androidx.compose.ui.input.nestedscroll.nestedScroll

import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.selection.SelectionContainer

import androidx.compose.foundation.layout.aspectRatio

import androidx.compose.foundation.lazy.itemsIndexed

import androidx.compose.foundation.lazy.items

import androidx.compose.foundation.lazy.LazyItemScope

import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.saveable.autoSaver
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.MutableState
import androidx.compose.material3.BadgeDefaults
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentScope
import com.tuxunopen.android.data.hashMapEntry

import androidx.compose.ui.semantics.SemanticsPropertyReceiver

import androidx.compose.ui.unit.DpSize

import androidx.compose.ui.unit.Dp

import com.tuxunopen.android.data.fileEntry
import com.tuxunopen.android.data.intentEntry
import com.tuxunopen.android.data.urlEntry

import com.tuxunopen.android.data.dpEntry
import com.tuxunopen.android.data.firstEntry
import com.tuxunopen.android.data.secondEntry
import com.tuxunopen.android.data.synchronizedEntry
import com.tuxunopen.android.data.indicesEntry

import com.tuxunopen.android.data.elapsedRealtimeEntry
import com.tuxunopen.android.data.messageDigestEntry
import com.tuxunopen.android.data.nanoTimeEntry
import com.tuxunopen.android.data.SharedIntMaxValue
import com.tuxunopen.android.data.SharedUtf8
import com.tuxunopen.android.data.SharedIntentExtraText
import com.tuxunopen.android.data.SharedIntentExtraSubject
import com.tuxunopen.android.data.SharedIntentActionView
import com.tuxunopen.android.data.SharedIntentActionSend
import com.tuxunopen.android.data.SharedIntentFlagNewTask
import com.tuxunopen.android.data.compareToEntry
import com.tuxunopen.android.data.isWhitespaceEntry
import com.tuxunopen.android.data.isISOControlEntry
import com.tuxunopen.android.data.toByteArrayEntry
import com.tuxunopen.android.data.renameToEntry
import com.tuxunopen.android.data.existsEntry
import com.tuxunopen.android.data.mkdirsEntry
import com.tuxunopen.android.data.copyToEntry
import com.tuxunopen.android.data.digestEntry
import com.tuxunopen.android.data.addFlagsEntry
import com.tuxunopen.android.data.getStringExtraEntry
import com.tuxunopen.android.data.getHeaderFieldEntry
import com.tuxunopen.android.data.openConnectionEntry
import com.tuxunopen.android.data.disconnectEntry
import com.tuxunopen.android.data.showEntry
import com.tuxunopen.android.data.absolutePathEntry
import com.tuxunopen.android.data.responseCodeEntry
import com.tuxunopen.android.data.inputStreamEntry
import com.tuxunopen.android.data.clearEntry
import com.tuxunopen.android.data.removeEntry
import com.tuxunopen.android.data.deleteEntry
import com.tuxunopen.android.data.listFilesEntry
import com.tuxunopen.android.data.sizeEntry
import com.tuxunopen.android.data.toIntEntry
import com.tuxunopen.android.data.toLongEntry
import com.tuxunopen.android.data.toFloatEntry

import com.tuxunopen.android.data.lengthEntry
import com.tuxunopen.android.data.toStringEntry
import com.tuxunopen.android.data.mutableStateEntry
import com.tuxunopen.android.data.withIoEntry

import com.tuxunopen.android.data.nowMillisEntry

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.Dataset
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardDoubleArrowDown
import androidx.compose.material.icons.filled.KeyboardDoubleArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Recommend
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.CardColors
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ChipColors
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.CheckboxColors
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.RadioButtonColors
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.CardElevation
import androidx.compose.material3.ChipElevation
import androidx.compose.material3.SelectableChipElevation
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemColors
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.ChipShapes
import androidx.compose.material3.IconButtonShapes
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.USER_AGENT
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.InstalledInfo
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.sync.withLock
import java.util.IdentityHashMap
import java.net.HttpURLConnection
import java.net.URL
import com.tuxunopen.android.data.hasSchemePrefixEntry
import com.tuxunopen.android.data.trimEntry
import com.tuxunopen.android.data.lowercaseEntry
import com.tuxunopen.android.data.isNotBlankEntry
import com.tuxunopen.android.data.isEmptyEntry
import com.tuxunopen.android.data.startsWithEntry
import com.tuxunopen.android.data.containsEntry
import com.tuxunopen.android.data.coerceInEntry
import com.tuxunopen.android.data.coerceAtLeastEntry
import com.tuxunopen.android.data.minEntry
import com.tuxunopen.android.data.maxEntry
import com.tuxunopen.android.data.orEmptyEntry
import com.tuxunopen.android.data.letEntry
import com.tuxunopen.android.data.applyEntry
import com.tuxunopen.android.data.endsWithEntry
import com.tuxunopen.android.data.alsoEntry
import com.tuxunopen.android.data.emptySetEntry
import com.tuxunopen.android.data.runEntry
import com.tuxunopen.android.data.withEntry
import com.tuxunopen.android.data.substringEntry

/**
 * In-memory image cache (v2.1.0 performance pass). Before this,
 * every list item scrolling back into view re-decoded its icon
 * from disk on IO, screenshots decoded at full resolution, and
 * the home icon preload raced the cards for the same URLs.
 * Keyed by URL + decode size; capped by decoded bytes so a
 * screenshot-heavy session cannot grow without bound.
 */
private val imageMemoryCache =
    object : LruCache<String, ImageBitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            (value.width.toLongEntry() * value.height.toLongEntry() * 4L)
                .coerceInEntry(1L, SharedIntMaxValue.toLongEntry()).toIntEntry()
    }

/** One in-flight load per cache key; concurrent callers queue. */
// Race fix (v10.27.0): the first caller removed
// the mutex when it finished even while later
// callers were still queued on it, so a third
// caller created a fresh mutex and fetched the
// same image in parallel. Gates are refcounted
// under the map lock and removed only when the
// last waiter leaves; loads still merge per key.
private class ImageLoadGate {
    val mutex = mutexEntry()
    var refs = 0
}

private val imageLoadMutexes =
    ConcurrentHashMap<String, ImageLoadGate>(256)

// Perf (v10.7.0): failed image URLs are remembered
// for 3 minutes. Before this a dead icon/screenshot
// was re-fetched (and re-timed-out) every time its
// row scrolled back or its detail page reopened.
// Offline mode never marks a failure, a disk hit is
// still read first, and the entry expires on its
// own so a transient network fault self-heals.
private val imageFailureUntil =
    ConcurrentHashMap<String, Long>(256)

private inline fun markImageFailed(url: String) {
    if (imageFailureUntil.sizeEntry() > 1024) {
        imageFailureUntil.clearEntry()
    }
    // Monotonic (v10.31.0): the 3-minute
    // failure window used the wall clock, so
    // moving the system time could revive a
    // dead image at once or park it for
    // hours. elapsedRealtime only moves
    // forward; same 3 minutes.
    imageFailureUntil[url] =
        elapsedRealtimeEntry() +
            180_000L
}

private inline fun imageRecentlyFailed(url: String): Boolean {
    val until = imageFailureUntil[url] ?: return false
    if (elapsedRealtimeEntry() <
        until
    ) return true
    imageFailureUntil.removeEntry(url, until)
    return false
}

/** Memory-cache peek for first-frame display (v10.7.0). */
private fun peekImageCache(
    url: String,
    maxDimensionPx: Int,
): ImageBitmap? =
    imageMemoryCache.get(url + "@$maxDimensionPx")

/**
 * URL -> on-disk cache file name (SHA-256 hex).
 * Perf (v6.46.0): every memory-cache miss used to build a
 * MessageDigest, hash the whole URL and hex-encode it,
 * even for icons loaded a hundred times this session.
 * Bounded like the other caches (clear past 1024; a
 * racing clear only costs a re-hash). Key values are
 * identical, so existing disk entries still hit.
 */
private val imageDiskKeyCache =
    ConcurrentHashMap<String, String>(8192)

private val SHA256 = threadLocalEntry {
    messageDigestEntry("SHA-256")
}

private inline fun imageDiskKey(url: String): String {
    imageDiskKeyCache[url]?.letEntry { return it }
    // Perf (v6.78.0): per-thread digest reuse; explicit
    // UTF-8 (Android's default) keeps cache keys identical.
    val key = SHA256.get()
        .digestEntry(url.toByteArrayEntry(SharedUtf8)).hexStringEntry()
    if (imageDiskKeyCache.sizeEntry() > 8192) {
        imageDiskKeyCache.clearEntry()
    }
    imageDiskKeyCache[url] = key
    return key
}

private fun decodeSampled(
    bytes: ByteArray?,
    file: File?,
    maxDimensionPx: Int,
): ImageBitmap? {
    // v2.8.1: a zero/negative cap from any future caller must
    // not spin the sampling loop or overflow sample.
    val capPx = maxDimensionPx.coerceInEntry(64, 4096)
    if (bytes == null && file == null) return null
    // Perf (v10.48.0): the file path was
    // resolved twice (probe + decode) and
    // each stage built its own Options.
    val path = file?.absolutePathEntry()
    val bounds = BitmapFactory.Options().applyEntry { inJustDecodeBounds = true }
    // Guard (v10.38.0): the bounds probe sat
    // outside the decode guard below, so a
    // hostile image throwing (or OOMing) in the
    // probe escaped loadImageCached entirely.
    // Same verdict as a failed decode: null,
    // and OOM still evicts the memory cache.
    try {
        if (bytes != null) {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.sizeEntry(), bounds)
        } else if (path != null) {
            BitmapFactory.decodeFile(path, bounds)
        }
    } catch (_: OutOfMemoryError) {
        imageMemoryCache.evictAll()
        return null
    } catch (_: Exception) {
        return null
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    // Crash fix (v2.7.0): sample by LONG edge. The old AND
    // condition never sampled phone screenshots (1080x2400,
    // max=1024: width/2 < max immediately), so detail pages
    // decoded up to 6 full-resolution bitmaps at once and
    // died with OutOfMemoryError (an Error, uncatchable by
    // catch(Exception)) when a card was tapped.
    var sample = 1
    val longEdge = maxEntry(bounds.outWidth, bounds.outHeight)
    while (sample <= 32768 && longEdge / (sample * 2) >= capPx) {
        sample *= 2
    }
    // Total-pixel cap as a second belt: ~1MP per image.
    while (sample <= 32768 &&
        (bounds.outWidth / sample).toLongEntry() *
        (bounds.outHeight / sample).toLongEntry() > 1_048_576L
    ) {
        sample *= 2
    }
    // Same Options object, flipped from
    // probe to real decode; sampling and
    // pixel caps above are unchanged.
    bounds.inJustDecodeBounds = false
    bounds.inSampleSize = sample
    return try {
        val bitmap = if (bytes != null) {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.sizeEntry(), bounds)
        } else {
            path?.letEntry {
                BitmapFactory.decodeFile(it, bounds)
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
internal suspend fun loadImageCached(
    context: Context,
    url: String,
    maxDimensionPx: Int = 1024,
): ImageBitmap? {
    val cacheKey = url + "@$maxDimensionPx"
    imageMemoryCache.get(cacheKey)?.letEntry { return it }
    // v10.27.0: refcounted gate (see above);
    // acquiring and releasing both happen under
    // the map lock so the count can never race
    // the removal.
    val gate = synchronizedEntry(imageLoadMutexes) {
        val existing = imageLoadMutexes[cacheKey]
        if (existing != null) {
            existing.refs++
            existing
        } else {
            ImageLoadGate().alsoEntry {
                it.refs = 1
                imageLoadMutexes[cacheKey] = it
            }
        }
    }
    try {
        return gate.mutex.withLock {
            // Whoever held the lock before us may have filled it.
            imageMemoryCache.get(cacheKey)?.letEntry { return@withLock it }
            val loaded = loadImageFromDiskOrNetwork(
                context, url, maxDimensionPx
            )
            if (loaded != null) imageMemoryCache.put(cacheKey, loaded)
            loaded
        }
    } finally {
        synchronizedEntry(imageLoadMutexes) {
            gate.refs--
            if (gate.refs <= 0) {
                imageLoadMutexes.removeEntry(cacheKey, gate)
            }
        }
    }
}

/**
 * screenshot-original (v10.534.0): the
 * guarded original-file fetch behind
 * save-to-gallery (v10.356.0) and the
 * new set-as-wallpaper, shared so both
 * keep the exact same guards: https
 * only, safe authority, at most 3
 * hand-followed redirects each through
 * the same guard, offline mode blocks
 * the fetch, gallery/wallpaper image
 * types only, 20MB cap. errorKind 0 =
 * fetched; the caller words the failure
 * for its own action.
 */
internal class ScreenshotOriginal(
    val bytes: ByteArray?,
    val ext: String,
    val mime: String,
    val errorKind: Int,
    val errorCode: Int,
)

private fun screenshotFetchErrorText(
    kind: Int,
    code: Int,
    forWallpaper: Boolean,
): String {
    val fail = if (forWallpaper) "没设上" else "没存上"
    return when (kind) {
        1 -> if (forWallpaper) {
            "离线模式开着，这张截图没设上。" +
                "关掉离线模式再试，或先保存到相册。"
        } else {
            "离线模式开着，这张截图没存上。" +
                "关掉离线模式再试，或先复制链接。"
        }
        2 -> "这张截图的链接不安全，" + fail +
            if (forWallpaper) {
                "。可以先保存到相册再设。"
            } else {
                "。可以复制链接自己打开看看。"
            }
        3 -> "这张截图的链接跳转太多次，" + fail +
            "。可以复制链接自己打开看看。"
        9 -> "这张截图的链接跳到了不安全的地方，" +
            fail + "。可以复制链接自己打开看看。"
        4 -> "这张截图没拉下来（服务器回了 " +
            code + "），" + fail +
            "。过会儿再试，或先复制链接。"
        5 -> if (forWallpaper) {
            "这张截图的格式认不出来，没设上。" +
                "可以复制链接自己打开看看。"
        } else {
            "这张截图的格式相册不认，没存上。" +
                "可以复制链接自己打开看看。"
        }
        6 -> "这张截图太大了（超过 20MB），" + fail +
            "。可以复制链接自己打开看看。"
        7 -> "这张截图拉下来是空的，" + fail +
            "。过会儿再试，或先复制链接。"
        else -> if (forWallpaper) {
            "这张截图没设上，可能是网络不通。" +
                "过会儿再试，或先保存到相册。"
        } else {
            "这张截图没存上，可能是网络不通。" +
                "过会儿再试，或先复制链接。"
        }
    }
}

private suspend fun fetchScreenshotOriginal(
    context: Context,
    url: String,
): ScreenshotOriginal = withIoEntry {
    if (SettingsStore.offlineModeEnabled(context)) {
        return@withIoEntry ScreenshotOriginal(
            null, "", "", 1, 0
        )
    }
    if (!url.startsWithEntry("https://", true) ||
        !isSafeHttpsAuthorityEntry(url)
    ) {
        return@withIoEntry ScreenshotOriginal(
            null, "", "", 2, 0
        )
    }
    try {
        var parsed = urlEntry(url)
        var hops = 0
        var code = -1
        var conn: HttpURLConnection
        while (true) {
            conn = (parsed.openConnectionEntry()
                as HttpURLConnection).applyEntry {
                connectTimeout = 10_000
                readTimeout = 20_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", USER_AGENT)
            }
            code = conn.responseCodeEntry()
            if (code !in 300..399) break
            val location = conn
                .getHeaderFieldEntry("Location")
                ?.trimEntry()
            conn.disconnectEntry()
            if (location.isNullOrEmpty() || ++hops > 3) {
                return@withIoEntry ScreenshotOriginal(
                    null, "", "", 3, 0
                )
            }
            parsed = urlEntry(parsed, location)
            if (!isSafeHttpsAuthorityEntry(
                    parsed.toStringEntry()
                )
            ) {
                return@withIoEntry ScreenshotOriginal(
                    null, "", "", 9, 0
                )
            }
        }
        try {
            if (code !in 200..299) {
                return@withIoEntry ScreenshotOriginal(
                    null, "", "", 4, code
                )
            }
            val rawType = conn.contentType ?: ""
            var ext = ""
            var saveMime = ""
            when {
                rawType.startsWithEntry("image/png", true) -> {
                    ext = "png"; saveMime = "image/png"
                }
                rawType.startsWithEntry("image/jpeg", true) -> {
                    ext = "jpg"; saveMime = "image/jpeg"
                }
                rawType.startsWithEntry("image/webp", true) -> {
                    ext = "webp"; saveMime = "image/webp"
                }
                rawType.startsWithEntry("image/gif", true) -> {
                    ext = "gif"; saveMime = "image/gif"
                }
                else -> return@withIoEntry ScreenshotOriginal(
                    null, "", "", 5, 0
                )
            }
            val bytes = conn.inputStreamEntry().use { input ->
                val out = ByteArrayOutputStream()
                val buf = com.tuxunopen.android.data
                    .ioBuffer()
                var total = 0
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > 20 * 1024 * 1024) {
                        return@withIoEntry ScreenshotOriginal(
                            null, "", "", 6, 0
                        )
                    }
                    out.write(buf, 0, n)
                }
                out.toByteArray()
            }
            if (bytes.isEmpty()) {
                return@withIoEntry ScreenshotOriginal(
                    null, "", "", 7, 0
                )
            }
            ScreenshotOriginal(bytes, ext, saveMime, 0, 0)
        } finally {
            conn.disconnectEntry()
        }
    } catch (_: Exception) {
        ScreenshotOriginal(null, "", "", 8, 0)
    }
}

/**
 * screenshot-save-gallery (v10.356.0):
 * save one catalog screenshot to the
 * system gallery as the original file,
 * not the 512px display bitmap. Fetch
 * guards live in fetchScreenshotOriginal
 * (v10.534.0, wording unchanged); the
 * row is written IS_PENDING then
 * published, any failure deletes the
 * half row. Returns the user message.
 */
internal suspend fun saveScreenshotToGallery(
    context: Context,
    url: String,
    appName: String,
    index: Int,
): String {
    val fetched = fetchScreenshotOriginal(context, url)
    val bytes = fetched.bytes
    if (bytes == null) {
        return screenshotFetchErrorText(
            fetched.errorKind, fetched.errorCode, false
        )
    }
    val ext = fetched.ext
    val saveMime = fetched.mime
    return withIoEntry {
        try {
            val resolver = context.contentResolver
            val collection = MediaStore.Images.Media
                .getContentUri(
                    MediaStore.VOLUME_EXTERNAL_PRIMARY
                )
            val values = ContentValues().applyEntry {
                put(
                    MediaStore.Images.Media.DISPLAY_NAME,
                    screenshotSaveFileName(appName, index, ext)
                )
                put(MediaStore.Images.Media.MIME_TYPE, saveMime)
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "Pictures/TuxunOpen"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(collection, values)
                ?: return@withIoEntry "相册没收下这张截图，没存上。过会儿再试。"
            var written = false
            try {
                val stream = resolver.openOutputStream(uri)
                if (stream != null) {
                    stream.use { out -> out.write(bytes) }
                    written = true
                }
            } catch (_: Exception) {
                written = false
            }
            if (!written) {
                try {
                    resolver.delete(uri, null, null)
                } catch (_: Exception) {
                }
                return@withIoEntry "写进相册时出了问题，没存上。过会儿再试。"
            }
            val done = ContentValues().applyEntry {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(uri, done, null, null)
            "已存到相册 Pictures/TuxunOpen，去相册看。"
        } catch (_: Exception) {
            "这张截图没存上，可能是网络不通。" +
                "过会儿再试，或先复制链接。"
        }
    }
}

// screenshot-wallpaper (v10.534.0):
// decode the fetched original for the
// wallpaper: long edge capped at
// 4096px and ~16MP by sampling (the
// system crops to the screen anyway),
// EXIF orientation turned upright.
// GIF decodes as its first frame.
// Null when the bytes do not decode.
private fun decodeWallpaperBitmap(
    bytes: ByteArray,
): Bitmap? {
    val bounds = BitmapFactory.Options()
        .applyEntry { inJustDecodeBounds = true }
    try {
        BitmapFactory.decodeByteArray(
            bytes, 0, bytes.sizeEntry(), bounds
        )
    } catch (_: OutOfMemoryError) {
        return null
    } catch (_: Exception) {
        return null
    }
    if (bounds.outWidth <= 0 ||
        bounds.outHeight <= 0
    ) {
        return null
    }
    var sample = 1
    val longEdge = maxEntry(
        bounds.outWidth, bounds.outHeight
    )
    while (sample <= 32768 &&
        longEdge / (sample * 2) >= 4096
    ) {
        sample *= 2
    }
    while (sample <= 32768 &&
        (bounds.outWidth / sample).toLongEntry() *
        (bounds.outHeight / sample).toLongEntry() >
        16_777_216L
    ) {
        sample *= 2
    }
    bounds.inJustDecodeBounds = false
    bounds.inSampleSize = sample
    val bitmap = try {
        BitmapFactory.decodeByteArray(
            bytes, 0, bytes.sizeEntry(), bounds
        )
    } catch (_: OutOfMemoryError) {
        null
    } catch (_: Exception) {
        null
    } ?: return null
    val degrees = try {
        val exif = ExifInterface(
            ByteArrayInputStream(bytes)
        )
        when (exif.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
        )) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    } catch (_: Exception) {
        0f
    }
    if (degrees == 0f) return bitmap
    val matrix = Matrix()
    matrix.postRotate(degrees)
    val rotated = try {
        Bitmap.createBitmap(
            bitmap, 0, 0,
            bitmap.width, bitmap.height,
            matrix, true,
        )
    } catch (_: OutOfMemoryError) {
        null
    } catch (_: Exception) {
        null
    }
    if (rotated == null) return bitmap
    if (rotated !== bitmap) bitmap.recycle()
    return rotated
}

private fun wallpaperDoneText(which: Int): String {
    return when (which) {
        WallpaperManager.FLAG_LOCK ->
            "已设为锁屏壁纸，锁屏看看。"
        WallpaperManager.FLAG_SYSTEM or
            WallpaperManager.FLAG_LOCK ->
            "已设为主屏幕和锁屏壁纸，回到桌面看看。"
        else -> "已设为主屏幕壁纸，回到桌面看看。"
    }
}

/**
 * screenshot-wallpaper (v10.534.0): set
 * one catalog screenshot as the system
 * wallpaper (home, lock, or both).
 * Same guarded original fetch as
 * save-to-gallery; the image is never
 * written to the gallery. Devices that
 * refuse app-set wallpapers say so
 * before any network request. Returns
 * the user message.
 */
internal suspend fun setScreenshotWallpaper(
    context: Context,
    url: String,
    which: Int,
): String {
    val manager = try {
        WallpaperManager.getInstance(context)
    } catch (_: Exception) {
        null
    }
    if (manager == null ||
        !manager.isWallpaperSupported ||
        !manager.isSetWallpaperAllowed
    ) {
        return "这台手机不让应用设壁纸，这张没设上。" +
            "可以先保存到相册，再去系统壁纸设置里设。"
    }
    val fetched = fetchScreenshotOriginal(context, url)
    val bytes = fetched.bytes
    if (bytes == null) {
        return screenshotFetchErrorText(
            fetched.errorKind, fetched.errorCode, true
        )
    }
    return withIoEntry {
        val bitmap = decodeWallpaperBitmap(bytes)
            ?: return@withIoEntry "这张截图解不开，" +
                "没设上。可以先保存到相册看看。"
        try {
            manager.setBitmap(bitmap, null, true, which)
            wallpaperDoneText(which)
        } catch (_: Exception) {
            "系统没把这张设上，可能是图片太大了。" +
                "先保存到相册，再去系统壁纸设置里设。"
        } finally {
            bitmap.recycle()
        }
    }
}

// installed-apk-share (v10.523.0): how many split
// APKs sit next to the installed base package;
// -1 when the package cannot be read at all, so the
// confirm dialog never invents a split count.
internal fun installedApkSplitCount(
    context: Context,
    packageName: String,
): Int {
    return try {
        if (!com.tuxunopen.android.data
                .isValidPackageName(packageName)
        ) {
            -1
        } else {
            context.packageManager
                .getApplicationInfo(packageName, 0)
                .splitSourceDirs?.size ?: 0
        }
    } catch (_: Exception) {
        -1
    }
}

// installed-apk-share (v10.523.0): copy the
// installed base APK into the download cache's
// installed-share sub-directory so FileProvider can
// hand it to the system share sheet, the same road
// offline packages already take. The sub-directory
// is not scanned as offline packages (that list
// only takes direct children of downloads/), and
// storage usage counts the copy as other cache.
// Only the newest share copy is kept. Returns the
// copied file, or null plus a plain reason.
internal suspend fun copyInstalledApkForShare(
    context: Context,
    packageName: String,
    versionName: String?,
): Pair<File?, String> = withIoEntry {
    try {
        if (!com.tuxunopen.android.data
                .isValidPackageName(packageName)
        ) {
            return@withIoEntry null to
                "这个 App 的包名记录不对，" +
                "找不到它装好的安装包。"
        }
        val sourceDir = context.packageManager
            .getApplicationInfo(packageName, 0)
            .sourceDir
        if (sourceDir.isNullOrBlank()) {
            return@withIoEntry null to
                "没找到这个 App 装好的安装包，" +
                "它可能刚被卸载。"
        }
        val source = fileEntry(sourceDir)
        val sourceBytes = source.lengthEntry()
        if (sourceBytes <= 0) {
            return@withIoEntry null to
                "这个 App 的安装包读不出来，" +
                "它可能刚被卸载。"
        }
        var cleanVersion = ""
        for (ch in (versionName ?: "")) {
            cleanVersion += if (
                ch.isLetterOrDigit() || ch == '.' ||
                ch == '-' || ch == '_'
            ) {
                ch
            } else {
                '_'
            }
            if (cleanVersion.lengthEntry() >= 40) break
        }
        if (cleanVersion.isBlank()) {
            cleanVersion = "installed"
        }
        val dir = fileEntry(
            fileEntry(context.cacheDir, "downloads"),
            "installed-share",
        )
        dir.mkdirsEntry()
        val dest = fileEntry(
            dir,
            packageName + "-" + cleanVersion + ".apk",
        )
        val oldCopies = dir.listFilesEntry()
        if (oldCopies != null) {
            for (old in oldCopies) {
                if (old.path != dest.path) {
                    old.deleteEntry()
                }
            }
        }
        source.copyToEntry(dest, overwrite = true)
        if (dest.lengthEntry() != sourceBytes) {
            dest.deleteEntry()
            return@withIoEntry null to
                "复制出来的安装包不完整，" +
                "可能是存储空间不够，清点空间再试。"
        }
        dest to ""
    } catch (_: Exception) {
        null to "复制安装包时出了问题，" +
            "可能是存储空间不够，或这个 App " +
            "刚被卸载。清点空间再试。"
    }
}

// Perf (v10.29.0): the icons directory path
// never moves within a process; it was rebuilt
// (cacheDir lookup + path join) on every image
// load. Remember the File itself; existence is
// still checked where it was checked before,
// so a cleaned-away directory is recreated
// exactly as before.
@Volatile
private var cachedIconsDir: File? = null

private fun iconsDir(
    context: Context,
): File {
    cachedIconsDir?.letEntry { return it }
    val dir = fileEntry(context.cacheDir, "icons")
    cachedIconsDir = dir
    return dir
}

private suspend fun loadImageFromDiskOrNetwork(
    context: Context,
    url: String,
    maxDimensionPx: Int,
): ImageBitmap? = withIoEntry {
    // Perf (v6.46.0): no mkdirs syscall and no SHA-256
    // re-hash per load; the directory is created only
    // when bytes are actually written below, and the
    // disk key comes from the bounded cache above.
    val dir = iconsDirEntry(context)
    val file = fileEntry(dir, imageDiskKey(url))
    if (file.lengthEntry() > 0) {
        decodeSampled(null, file, maxDimensionPx)
            ?.letEntry { return@withIoEntry it }
    }
    // Offline mode (v1.2.0): cache hits above still show, but
    // nothing new is fetched over the network.
    if (SettingsStore.offlineModeEnabled(context)) return@withIoEntry null
    if (imageRecentlyFailed(url)) return@withIoEntry null
    // Catalog image URLs are remote data: https only
    // (v9.3.0; every real icon/shot is https), so a
    // file:/ftp:/plain-http URL can never make the
    // store read local files or fetch cleartext.
    if (!url.startsWithEntry("https://", true)) {
        markImageFailedEntry(url)
        return@withIoEntry null
    }
    // Guard (v9.6.0, host rules v9.8.0): absurd
    // lengths, a userinfo @ disguising the real
    // image host, and private/reserved hosts
    // never reach the loader; catalog icon/shot
    // URLs are <= 2048 and plain public domains.
    if (!isSafeHttpsAuthorityEntry(url)) {
        markImageFailedEntry(url)
        return@withIoEntry null
    }
    try {
        // Redirect guard (v10.4.0): follow by hand,
        // at most 3 hops, every hop through the same
        // https host guard as the first URL. Automatic
        // following let a catalog icon 302 the store
        // onto a LAN host or down to plain http.
        var current = url
        // Perf (v10.41.0): parsed URL carried
        // across hops; status code kept for the
        // read below instead of asked twice.
        var parsed = urlEntry(current)
        var hops = 0
        var code = -1
        var conn: HttpURLConnection
        while (true) {
            conn = (parsed.openConnectionEntry()
                as HttpURLConnection).applyEntry {
                connectTimeout = 10_000
                readTimeout = 20_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", USER_AGENT)
            }
            code = conn.responseCodeEntry()
            if (code !in 300..399) break
            val location = conn
                .getHeaderFieldEntry("Location")
                ?.trimEntry()
            conn.disconnectEntry()
            if (location.isNullOrEmpty() || ++hops > 3) {
                markImageFailedEntry(url)
                return@withIoEntry null
            }
            parsed = urlEntry(parsed, location)
            current = parsed.toStringEntry()
            if (!isSafeHttpsAuthorityEntry(current)) {
                markImageFailedEntry(url)
                return@withIoEntry null
            }
        }
        try {
            if (code in 200..299) {
                // Bounded read: a huge/hostile image response
                // must not OOM the store (v2.7.0 crash fix).
                val bytes = conn.inputStreamEntry().use { input ->
                    // Perf (v6.77.0): presize from the
                    // reported length, clamped to the same
                    // 16MB cap enforced while reading.
                    val hint = conn.contentLengthLong
                        .coerceInEntry(64L * 1024, 16L * 1024 * 1024)
                        .toIntEntry()
                    val out = ByteArrayOutputStream(hint)
                    val buf = com.tuxunopen.android.data
                        .ioBuffer()
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        // Early stop (v10.38.0): same
                        // cap, judged before the write.
                        if (out.sizeEntry() + n >
                            16 * 1024 * 1024
                        ) {
                            return@use null
                        }
                        out.writeEntry(buf, 0, n)
                    }
                    out.toByteArrayEntry()
                } ?: runEntry {
                    markImageFailedEntry(url)
                    return@withIoEntry null
                }
                // Decode first (v10.31.0): the
                // bytes used to land in the disk
                // cache before decoding, so an
                // undecodable image poisoned the
                // cache and every later open paid
                // a doomed decode before refetch.
                // Only a bitmap that decoded is
                // cached; a bad image is just a
                // remembered failure, as before.
                val decoded = decodeSampled(
                    bytes, null, maxDimensionPx
                )
                if (decoded == null) {
                    markImageFailedEntry(url)
                    return@withIoEntry null
                }
                if (!dir.existsEntry()) dir.mkdirsEntry()
                // Atomic-ish write (v9.8.0): beside
                // then rename, so a killed load never
                // leaves a truncated image in cache.
                // Race fix (v10.24.0): the tmp name
                // was shared, so two size tiers of
                // one URL (or the icon preload)
                // writing at once stomped each
                // other's tmp and could rename a
                // torn file into the cache. Unique
                // tmp per write, same target file.
                val tmpFile = fileEntry(
                    dir,
                    file.name + "." +
                        nanoTimeEntry() + ".tmp"
                )
                // Cleanup (v10.38.0): a failed write
                // or copy used to strand the unique
                // tmp in the icon cache forever.
                try {
                    tmpFile.writeBytes(bytes)
                    if (!tmpFile.renameToEntry(file)) {
                        tmpFile.copyToEntry(file, overwrite = true)
                    }
                } finally {
                    tmpFile.deleteEntry()
                }
                decoded
            } else {
                markImageFailedEntry(url)
                null
            }
        } finally {
            conn.disconnectEntry()
        }
    } catch (_: Exception) {
        markImageFailedEntry(url)
        null
    }
}

/** App icon: real icon from the catalog when present, letter tile otherwise. */
@Composable
private fun AppIcon(app: CatalogApp, size: Int = 52) {
    // Perf (v6.30.0): start from the memory cache so a row
    // scrolling back into view shows its icon immediately
    // instead of flashing the placeholder while an async
    // load re-checks the same cache. Cache key/size tier
    // are exactly loadImageCached's.
    val maxDimensionPx = (size * 4).coerceInEntry(96, 512)
    // Perf (v10.7.0): the decode tier is part of
    // the identity; without it in the keys the same
    // app shown at a different size kept the old
    // tier's bitmap and never reloaded.
    var bitmap by rememberEntry(
        app.id, app.iconUrl, maxDimensionPx,
    ) {
        mutableStateEntry(
            app.iconUrl?.letEntry {
                peekImageCacheEntry(it, maxDimensionPx)
            }
        )
    }
    val iconContext = appContextEntry()
    launchedEffectEntry(app.iconUrl, maxDimensionPx) {
        if (bitmap != null) return@launchedEffectEntry
        val url = app.iconUrl ?: return@launchedEffectEntry
        bitmap = loadImageCachedEntry(iconContext, url, maxDimensionPx)
    }
    val shape = appLargeShapeEntry()
    val bmp = bitmap
    if (bmp != null) {
        // No squeeze/stretch (v7.9.0): Crop cut the
        // edges off non-square icons; Fit shows the
        // whole real icon on a tonal tile instead.
        // Perf (v10.48.0): the modifier chain
        // was rebuilt on every recomposition
        // of every row; remember it by the
        // inputs it is built from.
        val tileColor = appSurfaceContainerHighColorEntry()
        val iconModifier = rememberEntry(size, shape, tileColor) {
            Modifier.sizeEntry(size.dpEntry()).clipEntry(shape)
                .backgroundEntry(tileColor)
        }
        Image(
            bitmap = bmp,
            contentDescription = null,
            modifier = iconModifier,
            contentScale = SharedContentScaleFit
        )
    } else {
        // Perf (v6.37.0): pick the placeholder colors
        // directly instead of building a list of pairs
        // on every recomposition. Same three pairs.
        // Perf (v10.68.0): same three pairs via
        // the shared token helpers instead of
        // reading the whole scheme per row.
        val (bg, fg) = when (
            (app.id.hashCode() and SharedIntMaxValue) % 3
        ) {
            0 -> appPrimaryContainerColorEntry() to
                appOnPrimaryContainerColorEntry()
            1 -> appSecondaryContainerColorEntry() to
                appOnSecondaryContainerColorEntry()
            else -> appTertiaryContainerColor() to
                appOnTertiaryContainerColor()
        }
        // No official icon source for this app: honest generic placeholder,
        // never a redrawn fake brand mark.
        val tileModifier = rememberEntry(size, shape, bg) {
            Modifier.sizeEntry(size.dpEntry()).clipEntry(shape).backgroundEntry(bg)
        }
        val glyphModifier = rememberEntry(size) {
            Modifier.sizeEntry((size * 0.52f).dpEntry())
        }
        AppBoxAllEntry(
            modifier = tileModifier,
            contentAlignment = SharedAlignmentCenter,
        ) {
            AppIconEntry(
                IconApps,
                tint = fg,
                modifier = glyphModifier
            )
        }
    }
}

/** Days since the catalog release date; null when unknown.
 *  No stale field in the catalog yet, so this is computed
 *  UI-side from publishedAt, through the one shared parser
 *  (CatalogDate.kt) so the badge agrees with every other
 *  freshness surface on what a valid date is. */
internal inline fun staleDays(
    app: CatalogApp,
    nowMillis: Long = nowMillisEntry(),
): Long? = publishedAgeDaysEntry(app.publishedAt, nowMillis)

/** Over a year without a release: possibly unmaintained. */
internal fun isStale(
    app: CatalogApp,
    nowMillis: Long = nowMillisEntry(),
): Boolean = (staleDays(app, nowMillis) ?: 0L) > 365L

// ---------------------------------------------------------------------
// Visible scrollbar indicators (v3.5.0)
// ---------------------------------------------------------------------

/**
 * Scrollbar thumb for every main scroll surface.
 *
 * User feedback: some pages looked like they could not
 * scroll at all, because Compose lists/columns show no
 * scrollbar by default. So every page now carries a thin
 * rounded thumb on its right edge (bottom edge for
 * horizontal rows): faint at rest so the page reads as
 * scrollable, stronger while scrolling, fading back about
 * a second after the gesture ends. It is a draw-only
 * overlay — it takes no layout space, has no touch target,
 * and disappears entirely when the content fits — so
 * applying it cannot shift or block existing content.
 *
 * Main surfaces must go through [ScrollbarLazyColumn],
 * [ScrollbarLazyRow], [verticalScrollWithScrollbar] or
 * [horizontalScrollWithScrollbar] instead of the raw
 * LazyColumn/LazyRow/verticalScroll/horizontalScroll, so
 * no page is left without an indicator. The explicit-state
 * [verticalScrollbar]/[horizontalScrollbar] modifiers are
 * for callers that already hoist a ScrollState.
 */
private const val SCROLLBAR_IDLE_ALPHA = 0.22f
private const val SCROLLBAR_ACTIVE_ALPHA = 0.55f

// Perf (v10.49.0): page-list content padding and
// the 10dp vertical arrangement were rebuilt on
// every recomposition at 85 call sites, though
// every value is a fixed constant. One shared
// instance each; same dp values everywhere.
internal val PageContentPadding = paddingValuesEntry(
    horizontal = 16.dpEntry(), vertical = 12.dpEntry()
)
private val PageContentPadding16 = paddingValuesEntry(16.dpEntry())
internal val PageContentPaddingTop16 = paddingValuesEntry(
    start = 16.dpEntry(), end = 16.dpEntry(), top = 16.dpEntry(), bottom = 12.dpEntry()
)
internal val RowContentPadding2 = paddingValuesEntry(
    horizontal = 2.dpEntry()
)
private val ZeroContentPadding = paddingValuesEntry(0.dpEntry())
internal val PageSpacedBy10 = spacedByEntry(10.dpEntry())

// Perf (v10.63.0): theme token reads
// (colorScheme / typography / shapes) ran inline
// at ~600 sites on every recomposition. Each
// accessor below returns the exact same object
// MaterialTheme would return, cached once per
// scheme / typography / shape-table identity;
// a theme change rebuilds the cached value.
// Composition runs on the main thread, so no
// locking is needed.
private var cachedTokenScheme: ColorScheme? = null
private val cachedTokenColors = hashMapEntry<String, Color>()
private var cachedTokenTypography:
    Typography? = null
private val cachedTokenStyles =
    hashMapEntry<String, TextStyle>()
private var cachedTokenShapes:
    Shapes? = null
private val cachedTokenShapesByName =
    hashMapEntry<String, Shape>()

@Composable
private fun cachedThemeColor(
    key: String,
    build: @Composable () -> Color,
): Color {
    val scheme = appColorSchemeEntry()
    if (cachedTokenScheme !== scheme) {
        cachedTokenScheme = scheme
        cachedTokenColors.clearEntry()
    }
    val cached = cachedTokenColors[key]
    if (cached != null) return cached
    val fresh = build()
    cachedTokenColors[key] = fresh
    return fresh
}

@Composable
private fun cachedThemeStyle(
    key: String,
    build: @Composable () ->
        TextStyle,
): TextStyle {
    val typography = appTypographyEntry()
    if (cachedTokenTypography !== typography) {
        cachedTokenTypography = typography
        cachedTokenStyles.clearEntry()
    }
    val cached = cachedTokenStyles[key]
    if (cached != null) return cached
    val fresh = build()
    cachedTokenStyles[key] = fresh
    return fresh
}

@Composable
private fun cachedThemeShape(
    key: String,
    build: @Composable () -> Shape,
): Shape {
    val shapes = appShapesEntry()
    if (cachedTokenShapes !== shapes) {
        cachedTokenShapes = shapes
        cachedTokenShapesByName.clearEntry()
    }
    val cached = cachedTokenShapesByName[key]
    if (cached != null) return cached
    val fresh = build()
    cachedTokenShapesByName[key] = fresh
    return fresh
}

@Composable
private fun appBackgroundColor(): Color =
    cachedThemeColorEntry("background") {
        appColorSchemeEntry().background
    }

@Composable
private fun appErrorColor(): Color =
    cachedThemeColorEntry("error") {
        appColorSchemeEntry().error
    }

@Composable
private fun appErrorContainerColor(): Color =
    cachedThemeColorEntry("errorContainer") {
        appColorSchemeEntry().errorContainer
    }

@Composable
internal fun appInverseOnSurfaceColor(): Color =
    cachedThemeColorEntry("inverseOnSurface") {
        appColorSchemeEntry().inverseOnSurface
    }

@Composable
internal fun appInverseSurfaceColor(): Color =
    cachedThemeColorEntry("inverseSurface") {
        appColorSchemeEntry().inverseSurface
    }

@Composable
private fun appOnErrorContainerColor(): Color =
    cachedThemeColorEntry("onErrorContainer") {
        appColorSchemeEntry().onErrorContainer
    }

// Perf (v10.68.0): onError / tertiary pair /
// labelSmall were the only tokens without a
// shared helper; same cached-token pattern.
@Composable
internal fun appOnErrorColor(): Color =
    cachedThemeColorEntry("onError") {
        appColorSchemeEntry().onError
    }

@Composable
private fun appTertiaryContainerColor(): Color =
    cachedThemeColorEntry("tertiaryContainer") {
        appColorSchemeEntry().tertiaryContainer
    }

@Composable
private fun appOnTertiaryContainerColor(): Color =
    cachedThemeColorEntry("onTertiaryContainer") {
        appColorSchemeEntry().onTertiaryContainer
    }

@Composable
private fun appOnPrimaryContainerColor(): Color =
    cachedThemeColorEntry("onPrimaryContainer") {
        appColorSchemeEntry().onPrimaryContainer
    }

@Composable
private fun appOnSecondaryContainerColor(): Color =
    cachedThemeColorEntry("onSecondaryContainer") {
        appColorSchemeEntry().onSecondaryContainer
    }

@Composable
private fun appOnSurfaceColor(): Color =
    cachedThemeColorEntry("onSurface") {
        appColorSchemeEntry().onSurface
    }

@Composable
private fun appOnSurfaceVariantColor(): Color =
    cachedThemeColorEntry("onSurfaceVariant") {
        appColorSchemeEntry().onSurfaceVariant
    }

@Composable
private fun appOutlineVariantColor(): Color =
    cachedThemeColorEntry("outlineVariant") {
        appColorSchemeEntry().outlineVariant
    }

@Composable
private fun appPrimaryColor(): Color =
    cachedThemeColorEntry("primary") {
        appColorSchemeEntry().primary
    }

@Composable
private fun appPrimaryContainerColor(): Color =
    cachedThemeColorEntry("primaryContainer") {
        appColorSchemeEntry().primaryContainer
    }

@Composable
private fun appSecondaryContainerColor(): Color =
    cachedThemeColorEntry("secondaryContainer") {
        appColorSchemeEntry().secondaryContainer
    }

@Composable
internal fun appSurfaceColor(): Color =
    cachedThemeColorEntry("surface") {
        appColorSchemeEntry().surface
    }

@Composable
private fun appSurfaceContainerColor(): Color =
    cachedThemeColorEntry("surfaceContainer") {
        appColorSchemeEntry().surfaceContainer
    }

@Composable
private fun appSurfaceContainerHighColor(): Color =
    cachedThemeColorEntry("surfaceContainerHigh") {
        appColorSchemeEntry().surfaceContainerHigh
    }

@Composable
private fun appSurfaceContainerLowColor(): Color =
    cachedThemeColorEntry("surfaceContainerLow") {
        appColorSchemeEntry().surfaceContainerLow
    }

@Composable
internal fun appSurfaceContainerLowestColor(): Color =
    cachedThemeColorEntry("surfaceContainerLowest") {
        appColorSchemeEntry().surfaceContainerLowest
    }

@Composable
private fun appBodyLargeStyle():
    TextStyle =
    cachedThemeStyleEntry("bodyLarge") {
        appTypographyEntry().bodyLarge
    }

@Composable
private fun appBodyMediumStyle():
    TextStyle =
    cachedThemeStyleEntry("bodyMedium") {
        appTypographyEntry().bodyMedium
    }

@Composable
private fun appBodySmallStyle():
    TextStyle =
    cachedThemeStyleEntry("bodySmall") {
        appTypographyEntry().bodySmall
    }

@Composable
private fun appLabelLargeStyle():
    TextStyle =
    cachedThemeStyleEntry("labelLarge") {
        appTypographyEntry().labelLarge
    }

@Composable
private fun appLabelMediumStyle():
    TextStyle =
    cachedThemeStyleEntry("labelMedium") {
        appTypographyEntry().labelMedium
    }

@Composable
internal fun appLabelSmallStyle():
    TextStyle =
    cachedThemeStyleEntry("labelSmall") {
        appTypographyEntry().labelSmall
    }

@Composable
private fun appTitleMediumStyle():
    TextStyle =
    cachedThemeStyleEntry("titleMedium") {
        appTypographyEntry().titleMedium
    }

@Composable
private fun appTitleSmallStyle():
    TextStyle =
    cachedThemeStyleEntry("titleSmall") {
        appTypographyEntry().titleSmall
    }

@Composable
private fun appExtraLargeShape(): Shape =
    cachedThemeShapeEntry("extraLarge") {
        appShapesEntry().extraLarge
    }

@Composable
private fun appExtraSmallShape(): Shape =
    cachedThemeShapeEntry("extraSmall") {
        appShapesEntry().extraSmall
    }

@Composable
private fun appLargeShape(): Shape =
    cachedThemeShapeEntry("large") {
        appShapesEntry().large
    }

@Composable
private fun appMediumShape(): Shape =
    cachedThemeShapeEntry("medium") {
        appShapesEntry().medium
    }

@Composable
private fun appSmallShape(): Shape =
    cachedThemeShapeEntry("small") {
        appShapesEntry().small
    }

// Perf (v10.63.0): the Scaffold passed no
// contentWindowInsets, so ScaffoldDefaults
// built its insets wrapper on every
// recomposition. Cache one wrapper; it reads
// live insets values, so padding is unchanged.
private var cachedScaffoldInsets:
    WindowInsets? = null

@Composable
internal fun appScaffoldContentWindowInsets():
    WindowInsets {
    val cached = cachedScaffoldInsets
    if (cached != null) return cached
    val fresh = ScaffoldDefaults.contentWindowInsets
    cachedScaffoldInsets = fresh
    return fresh
}

// Perf (v10.61.0): dialog / progress / top-bar /
// bottom-bar / scaffold / divider sites passed no
// shape, colors or window insets, so the Material3
// Defaults getters ran at every site on every
// recomposition and each AlertDialog built a fresh
// DialogProperties. Pass the exact same Defaults
// output cached once per color-scheme identity
// (dialog shape per shape-table identity, insets
// wrappers read live insets values) and one shared
// DialogProperties; every value is identical, only
// object identity is stable. A scheme or shape
// change rebuilds the cached value.
internal val SharedDialogProperties =
    DialogProperties()

private var cachedAlertDialogShapeFor:
    Shapes? = null
private var cachedAlertDialogShape: Shape? = null

@Composable
private fun appAlertDialogShape(): Shape {
    val shapes = appShapesEntry()
    val cached = cachedAlertDialogShape
    if (cached != null && cachedAlertDialogShapeFor === shapes) {
        return cached
    }
    val fresh = AlertDialogDefaults.shape
    cachedAlertDialogShapeFor = shapes
    cachedAlertDialogShape = fresh
    return fresh
}

@Composable
private fun appAlertDialogContainerColor(): Color =
    sharedDefaultEntry("alertDialogContainerColor") {
        AlertDialogDefaults.containerColor
    }

@Composable
private fun appAlertDialogIconColor(): Color =
    sharedDefaultEntry("alertDialogIconColor") {
        AlertDialogDefaults.iconContentColor
    }

@Composable
private fun appAlertDialogTitleColor(): Color =
    sharedDefaultEntry("alertDialogTitleColor") {
        AlertDialogDefaults.titleContentColor
    }

@Composable
private fun appAlertDialogTextColor(): Color =
    sharedDefaultEntry("alertDialogTextColor") {
        AlertDialogDefaults.textContentColor
    }

@Composable
private fun appLinearProgressColor(): Color =
    sharedDefaultEntry("linearProgressColor") {
        ProgressIndicatorDefaults.linearColor
    }

@Composable
private fun appLinearProgressTrackColor(): Color =
    sharedDefaultEntry("linearProgressTrackColor") {
        ProgressIndicatorDefaults.linearTrackColor
    }

@Composable
private fun appTopAppBarWindowInsets(): WindowInsets =
    sharedDefaultEntry("topAppBarWindowInsets") {
        TopAppBarDefaults.windowInsets
    }

@Composable
internal fun appNavigationBarContainerColor(): Color =
    sharedDefaultEntry("navigationBarContainerColor") {
        NavigationBarDefaults.containerColor
    }

@Composable
internal fun appNavigationBarContentColor(): Color =
    sharedDefaultEntry("navigationBarContentColor") {
        contentColorFor(
            NavigationBarDefaults.containerColor)
    }

@Composable
internal fun appNavigationBarWindowInsets(): WindowInsets =
    sharedDefaultEntry("navigationBarWindowInsets") {
        NavigationBarDefaults.windowInsets
    }

@Composable
internal fun appScaffoldContainerColor(): Color =
    sharedDefaultEntry("scaffoldContainerColor") {
        appBackgroundColorEntry()
    }

@Composable
internal fun appScaffoldContentColor(): Color =
    sharedDefaultEntry("scaffoldContentColor") {
        contentColorFor(
            appBackgroundColorEntry())
    }

@Composable
internal fun appDividerColor(): Color =
    sharedDefaultEntry("dividerColor") {
        DividerDefaults.color
    }

// Perf (v10.59.0): expressive button sites that pass
// shapes but no contentPadding evaluated
// ButtonDefaults.contentPaddingFor(MinHeight) on
// every recomposition, building a fresh PaddingValues
// each time. One shared instance built by that exact
// default expression; padding values are identical.
internal val SharedButtonContentPadding: PaddingValues =
    ButtonDefaults.contentPaddingFor(ButtonDefaults.MinHeight)

// Perf (v10.80.0): the shared-spec argument sets
// below used to be spelled out at every call site
// (button colors/shapes/elevation/padding, chip
// colors/shapes/elevation, card elevation, dialog
// shape/colors/elevation/properties, progress
// track/cap/gap). Each wrapper supplies the exact
// same shared values once; call sites keep only
// what actually differs. Same components, same
// values, same look and behaviour everywhere.
@Composable
private fun AppButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    AppButtonAllEntry(
        colors = appButtonColors(),
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shapes = appButtonShapesEntry(),
        elevation = appButtonElevation(),
        contentPadding = SharedButtonContentPadding,
        content = content
    )
}

@Composable
private fun AppTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    TextButtonEntry(
        colors = appTextButtonColorsEntry(),
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shapes = appButtonShapesEntry(),
        contentPadding = SharedButtonContentPadding,
        content = content
    )
}

@Composable
private fun AppOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    borderEnabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    AppOutlinedButtonAllEntry(
        colors = appOutlinedButtonColorsEntry(),
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shapes = appButtonShapesEntry(),
        border = appOutlinedButtonBorderEntry(borderEnabled),
        contentPadding = SharedButtonContentPadding,
        content = content
    )
}

@Composable
private fun AppFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    border: BorderStroke? = null,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        colors = appFilterChipColors(),
        shapes = appFilterChipShapes(),
        border = border,
        elevation = appFilterChipElevation()
    )
}

@Composable
private fun AppCard(
    modifier: Modifier = Modifier,
    shape: Shape,
    containerColor: Color,
    content: @Composable ColumnScope.() -> Unit,
) {
    CardEntry(
        modifier = modifier,
        shape = shape,
        colors = appCardColorsEntry(containerColor),
        elevation = appCardElevationEntry(),
        content = content
    )
}

@Composable
private fun AppCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape,
    containerColor: Color,
    content: @Composable ColumnScope.() -> Unit,
) {
    CardEntry(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        colors = appCardColorsEntry(containerColor),
        elevation = appCardElevationEntry(),
        content = content
    )
}

@Composable
private fun AppIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    IconButton(
        colors = appIconButtonColors(),
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shapes = appIconButtonShapes(),
        content = content
    )
}

@Composable
private fun AppAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier,
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        shape = appAlertDialogShape(),
        containerColor = appAlertDialogContainerColor(),
        iconContentColor = appAlertDialogIconColor(),
        titleContentColor = appAlertDialogTitleColor(),
        textContentColor = appAlertDialogTextColor(),
        tonalElevation = AlertDialogDefaults.TonalElevation,
        properties = SharedDialogProperties
    )
}

@Composable
private fun AppLinearProgress(
    progress: (() -> Float)? = null,
    modifier: Modifier = Modifier,
    color: Color? = null,
) {
    if (progress != null) {
        LinearProgressIndicator(
            progress = progress,
            modifier = modifier,
            color = color ?: appLinearProgressColor(),
            trackColor = appLinearProgressTrackColor(),
            strokeCap = ProgressIndicatorDefaults
                .LinearStrokeCap,
            gapSize = ProgressIndicatorDefaults
                .LinearIndicatorTrackGapSize
        )
    } else {
        LinearProgressIndicator(
            modifier = modifier,
            color = color ?: appLinearProgressColor(),
            trackColor = appLinearProgressTrackColor(),
            strokeCap = ProgressIndicatorDefaults
                .LinearStrokeCap,
            gapSize = ProgressIndicatorDefaults
                .LinearIndicatorTrackGapSize
        )
    }
}

// Perf (v10.83.0): the remaining shared-spec call
// sites spelled the same argument out everywhere --
// one of eight shared text styles on ~500 Text calls,
// contentDescription = null on decorative icons,
// Alignment.CenterVertically on centered rows, and
// the shared colors/shape/elevation/border on
// switches, checkboxes, radio buttons, top bars and
// assist chips. Each wrapper below supplies the exact
// same shared value once; call sites keep only what
// actually differs (text, color, modifier, checked,
// click handlers). Defaults mirror the material
// defaults exactly (color Unspecified, maxLines
// unbounded, overflow Clip, tint LocalContentColor),
// so look and behaviour are unchanged everywhere.
@Composable
private fun AppBodyText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = appBodyMediumStyle()
    )
}

@Composable
private fun AppBodyText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = appBodyMediumStyle()
    )
}

@Composable
private fun AppSmallText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = appBodySmallStyle()
    )
}

@Composable
private fun AppSmallText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = appBodySmallStyle()
    )
}

@Composable
private fun AppLargeText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = appBodyLargeStyle()
    )
}

@Composable
private fun AppLargeText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = appBodyLargeStyle()
    )
}

@Composable
private fun AppTitleText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = appTitleMediumStyle()
    )
}

@Composable
private fun AppTitleText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = appTitleMediumStyle()
    )
}

@Composable
private fun AppTitleBoldText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = sharedTextStyleEntry(0, SharedFontWeightBold)
    )
}

@Composable
private fun AppTitleBoldText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = sharedTextStyleEntry(0, SharedFontWeightBold)
    )
}

@Composable
private fun AppTitleSemiBoldText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = sharedTextStyleEntry(0, SharedFontWeightSemiBold)
    )
}

@Composable
private fun AppTitleSemiBoldText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = sharedTextStyleEntry(0, SharedFontWeightSemiBold)
    )
}

@Composable
private fun AppBodySemiBoldText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = sharedTextStyleEntry(1, SharedFontWeightSemiBold)
    )
}

@Composable
private fun AppBodySemiBoldText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = sharedTextStyleEntry(1, SharedFontWeightSemiBold)
    )
}

@Composable
private fun AppHeadlineBoldText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = sharedTextStyleEntry(2, SharedFontWeightBold)
    )
}

@Composable
private fun AppHeadlineBoldText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = sharedTextStyleEntry(2, SharedFontWeightBold)
    )
}

@Composable
private fun AppIcon(
    imageVector: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = SharedColorUnspecified,
) {
    IconEntry(
        imageVector,
        contentDescription = null,
        modifier = modifier,
        tint = if (tint == SharedColorUnspecified) {
            LocalContentColor.current
        } else {
            tint
        }
    )
}

@Composable
private fun AppCenterRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal =
        Arrangement.Start,
    content: @Composable RowScope.() -> Unit,
) {
    AppRowEntry(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
private fun AppSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    thumbContent: (@Composable () -> Unit)? = null,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        thumbContent = thumbContent,
        colors = appSwitchColors()
    )
}

@Composable
private fun AppCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Checkbox(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        colors = appCheckboxColors()
    )
}

@Composable
internal fun AppRadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    RadioButton(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = appRadioButtonColors()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    windowInsets: WindowInsets =
        TopAppBarDefaults.windowInsets,
    scrollBehavior:
        TopAppBarScrollBehavior? = null,
) {
    TopAppBar(
        title = title,
        modifier = modifier,
        navigationIcon = navigationIcon,
        actions = actions,
        windowInsets = windowInsets,
        colors = appTopAppBarColors(),
        scrollBehavior = scrollBehavior
    )
}

@Composable
private fun AppAssistChip(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    AssistChip(
        onClick = onClick,
        label = label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = appAssistChipShape(),
        colors = appAssistChipColors(),
        elevation = appAssistChipElevation(),
        border = appAssistChipBorder(true)
    )
}

// Perf (v10.59.0): bottom-bar items that pass no
// colors evaluated the Material3 Defaults factory at
// every site on every recomposition. Return the
// exact same Defaults output cached once per
// color-scheme identity; every color is identical,
// only the object identity becomes stable for
// skipping. A scheme change rebuilds the table.
private var cachedSharedDefaultsScheme: ColorScheme? = null
private val cachedSharedDefaults = hashMapEntry<String, Any>()

@Composable
private fun <T : Any> sharedDefault(
    key: String,
    build: @Composable () -> T,
): T {
    val scheme = appColorSchemeEntry()
    if (cachedSharedDefaultsScheme !== scheme) {
        cachedSharedDefaultsScheme = scheme
        cachedSharedDefaults.clearEntry()
    }
    val cached = cachedSharedDefaults[key]
    if (cached != null) {
        @Suppress("UNCHECKED_CAST")
        return cached as T
    }
    val fresh = build()
    cachedSharedDefaults[key] = fresh
    return fresh
}

@Composable
private fun appNavigationBarItemColors():
    NavigationBarItemColors =
    sharedDefaultEntry("navigationBarItemColors") {
        NavigationBarItemDefaults.colors()
    }

// Perf (v10.57.0): button/chip/switch/checkbox/
// radio/text-field/top-bar sites passed no colors,
// so each rebuilt its default colors object from
// the current scheme on every recomposition. One
// cached instance per kind per color-scheme
// identity, built by the exact Defaults call the
// component default used; every container/content/
// disabled/selected color is identical, and a
// scheme change rebuilds. Main thread only.
private var cachedButtonColorsFor: ColorScheme? = null
private var cachedButtonColors: ButtonColors? = null

@Composable
private fun appButtonColors(): ButtonColors {
    val scheme = appColorSchemeEntry()
    val cached = cachedButtonColors
    if (cached != null && cachedButtonColorsFor === scheme) {
        return cached
    }
    val fresh = ButtonDefaults.buttonColors()
    cachedButtonColorsFor = scheme
    cachedButtonColors = fresh
    return fresh
}

private var cachedOutlinedButtonColorsFor: ColorScheme? = null
private var cachedOutlinedButtonColors: ButtonColors? = null

@Composable
private fun appOutlinedButtonColors(): ButtonColors {
    val scheme = appColorSchemeEntry()
    val cached = cachedOutlinedButtonColors
    if (cached != null && cachedOutlinedButtonColorsFor === scheme) {
        return cached
    }
    val fresh = ButtonDefaults.outlinedButtonColors()
    cachedOutlinedButtonColorsFor = scheme
    cachedOutlinedButtonColors = fresh
    return fresh
}

private var cachedTextButtonColorsFor: ColorScheme? = null
private var cachedTextButtonColors: ButtonColors? = null

@Composable
private fun appTextButtonColors(): ButtonColors {
    val scheme = appColorSchemeEntry()
    val cached = cachedTextButtonColors
    if (cached != null && cachedTextButtonColorsFor === scheme) {
        return cached
    }
    val fresh = ButtonDefaults.textButtonColors()
    cachedTextButtonColorsFor = scheme
    cachedTextButtonColors = fresh
    return fresh
}

private var cachedIconButtonColorsFor: ColorScheme? = null
private var cachedIconButtonColors: IconButtonColors? = null

@Composable
private fun appIconButtonColors(): IconButtonColors {
    val scheme = appColorSchemeEntry()
    val cached = cachedIconButtonColors
    if (cached != null && cachedIconButtonColorsFor === scheme) {
        return cached
    }
    val fresh = IconButtonDefaults.iconButtonColors()
    cachedIconButtonColorsFor = scheme
    cachedIconButtonColors = fresh
    return fresh
}

private var cachedFilterChipColorsFor: ColorScheme? = null
private var cachedFilterChipColors: SelectableChipColors? = null

@Composable
private fun appFilterChipColors(): SelectableChipColors {
    val scheme = appColorSchemeEntry()
    val cached = cachedFilterChipColors
    if (cached != null && cachedFilterChipColorsFor === scheme) {
        return cached
    }
    val fresh = FilterChipDefaults.filterChipColors()
    cachedFilterChipColorsFor = scheme
    cachedFilterChipColors = fresh
    return fresh
}

private var cachedAssistChipColorsFor: ColorScheme? = null
private var cachedAssistChipColors: ChipColors? = null

@Composable
private fun appAssistChipColors(): ChipColors {
    val scheme = appColorSchemeEntry()
    val cached = cachedAssistChipColors
    if (cached != null && cachedAssistChipColorsFor === scheme) {
        return cached
    }
    val fresh = AssistChipDefaults.assistChipColors()
    cachedAssistChipColorsFor = scheme
    cachedAssistChipColors = fresh
    return fresh
}

private var cachedInputChipColorsFor: ColorScheme? = null
private var cachedInputChipColors: SelectableChipColors? = null

@Composable
internal fun appInputChipColors(): SelectableChipColors {
    val scheme = appColorSchemeEntry()
    val cached = cachedInputChipColors
    if (cached != null && cachedInputChipColorsFor === scheme) {
        return cached
    }
    val fresh = InputChipDefaults.inputChipColors()
    cachedInputChipColorsFor = scheme
    cachedInputChipColors = fresh
    return fresh
}

private var cachedSwitchColorsFor: ColorScheme? = null
private var cachedSwitchColors: SwitchColors? = null

@Composable
private fun appSwitchColors(): SwitchColors {
    val scheme = appColorSchemeEntry()
    val cached = cachedSwitchColors
    if (cached != null && cachedSwitchColorsFor === scheme) {
        return cached
    }
    val fresh = SwitchDefaults.colors()
    cachedSwitchColorsFor = scheme
    cachedSwitchColors = fresh
    return fresh
}

private var cachedCheckboxColorsFor: ColorScheme? = null
private var cachedCheckboxColors: CheckboxColors? = null

@Composable
private fun appCheckboxColors(): CheckboxColors {
    val scheme = appColorSchemeEntry()
    val cached = cachedCheckboxColors
    if (cached != null && cachedCheckboxColorsFor === scheme) {
        return cached
    }
    val fresh = CheckboxDefaults.colors()
    cachedCheckboxColorsFor = scheme
    cachedCheckboxColors = fresh
    return fresh
}

private var cachedRadioButtonColorsFor: ColorScheme? = null
private var cachedRadioButtonColors: RadioButtonColors? = null

@Composable
private fun appRadioButtonColors(): RadioButtonColors {
    val scheme = appColorSchemeEntry()
    val cached = cachedRadioButtonColors
    if (cached != null && cachedRadioButtonColorsFor === scheme) {
        return cached
    }
    val fresh = RadioButtonDefaults.colors()
    cachedRadioButtonColorsFor = scheme
    cachedRadioButtonColors = fresh
    return fresh
}

private var cachedOutlinedTextFieldColorsFor: ColorScheme? = null
private var cachedOutlinedTextFieldColors: TextFieldColors? = null

@Composable
private fun appOutlinedTextFieldColors(): TextFieldColors {
    val scheme = appColorSchemeEntry()
    val cached = cachedOutlinedTextFieldColors
    if (cached != null && cachedOutlinedTextFieldColorsFor === scheme) {
        return cached
    }
    val fresh = OutlinedTextFieldDefaults.colors()
    cachedOutlinedTextFieldColorsFor = scheme
    cachedOutlinedTextFieldColors = fresh
    return fresh
}

private var cachedTopAppBarColorsFor: ColorScheme? = null
private var cachedTopAppBarColors: TopAppBarColors? = null

@Composable
private fun appTopAppBarColors(): TopAppBarColors {
    val scheme = appColorSchemeEntry()
    val cached = cachedTopAppBarColors
    if (cached != null && cachedTopAppBarColorsFor === scheme) {
        return cached
    }
    val fresh = TopAppBarDefaults.topAppBarColors()
    cachedTopAppBarColorsFor = scheme
    cachedTopAppBarColors = fresh
    return fresh
}

// Perf (v10.56.0): chained repeated constant
// padding/height/size/range modifiers were
// rebuilt on every recomposition. Modifier
// chains are immutable and stateless, so one
// shared instance per constant serves every
// site via then(); sizes and chain order are
// unchanged.
internal val SharedHeight96 = Modifier.heightEntry(96.dpEntry())
internal val SharedPadding14 = Modifier.paddingEntry(14.dpEntry())
private val SharedPaddingH14V10 = Modifier.paddingEntry(horizontal = 14.dpEntry(), vertical = 10.dpEntry())
internal val SharedPaddingH14V12 = Modifier.paddingEntry(horizontal = 14.dpEntry(), vertical = 12.dpEntry())
internal val SharedPaddingH16V10 = Modifier.paddingEntry(horizontal = 16.dpEntry(), vertical = 10.dpEntry())
internal val SharedPaddingH16V12 = Modifier.paddingEntry(horizontal = 16.dpEntry(), vertical = 12.dpEntry())
internal val SharedPaddingH16V14 = Modifier.paddingEntry(horizontal = 16.dpEntry(), vertical = 14.dpEntry())
private val SharedPaddingH16V4 = Modifier.paddingEntry(horizontal = 16.dpEntry(), vertical = 4.dpEntry())
private val SharedPaddingH16V8 = Modifier.paddingEntry(horizontal = 16.dpEntry(), vertical = 8.dpEntry())
internal val SharedPaddingTop10 = Modifier.paddingEntry(top = 10.dpEntry())
internal val SharedPaddingTop4 = Modifier.paddingEntry(top = 4.dpEntry())
internal val SharedPaddingV4 = Modifier.paddingEntry(vertical = 4.dpEntry())
internal val SharedPaddingV8 = Modifier.paddingEntry(vertical = 8.dpEntry())

// Perf (v10.56.0): remaining card-color sites
// (container+content, container+disabled pair)
// built a fresh CardColors per recomposition.
// Cache by color-scheme identity plus the exact
// colors passed; unspecified colors keep the
// CardDefaults defaults because these overloads
// call CardDefaults.cardColors with only the
// same arguments. Tables clear on scheme change
// and are capped. Main thread only.
private var cachedCardColors2For: ColorScheme? = null
private val cachedCardColors2 =
    hashMapEntry<Long, HashMap<Long, CardColors>>()

@Composable
private fun appCardColors(
    containerColor: Color,
    contentColor: Color,
): CardColors {
    val scheme = appColorSchemeEntry()
    if (cachedCardColors2For !== scheme) {
        cachedCardColors2For = scheme
        cachedCardColors2.clearEntry()
    }
    val inner = cachedCardColors2[
        containerColor.value.toLongEntry()
    ] ?: hashMapEntry<Long, CardColors>().alsoEntry {
        cachedCardColors2[
            containerColor.value.toLongEntry()
        ] = it
    }
    val key = contentColor.value.toLongEntry()
    val cached = inner[key]
    if (cached != null) return cached
    val fresh = CardDefaults.cardColors(
        containerColor = containerColor,
        contentColor = contentColor
    )
    if (cachedCardColors2.sizeEntry() >= 32) {
        cachedCardColors2.clearEntry()
        cachedCardColors2[
            containerColor.value.toLongEntry()
        ] = hashMapEntry<Long, CardColors>().alsoEntry {
            it[key] = fresh
        }
        return fresh
    }
    inner[key] = fresh
    return fresh
}

private var cachedCardColors3For: ColorScheme? = null
private val cachedCardColors3 = HashMap<
    Long, HashMap<Long, HashMap<Long, CardColors>>,
    >()

@Composable
private fun appCardColors(
    containerColor: Color,
    disabledContainerColor: Color,
    disabledContentColor: Color,
): CardColors {
    val scheme = appColorSchemeEntry()
    if (cachedCardColors3For !== scheme) {
        cachedCardColors3For = scheme
        cachedCardColors3.clearEntry()
    }
    val mid = cachedCardColors3[
        containerColor.value.toLongEntry()
    ] ?: HashMap<
        Long, HashMap<Long, CardColors>,
        >().alsoEntry {
        cachedCardColors3[
            containerColor.value.toLongEntry()
        ] = it
    }
    val inner = mid[
        disabledContainerColor.value.toLongEntry()
    ] ?: hashMapEntry<Long, CardColors>().alsoEntry {
        mid[disabledContainerColor.value.toLongEntry()] = it
    }
    val key = disabledContentColor.value.toLongEntry()
    val cached = inner[key]
    if (cached != null) return cached
    val fresh = CardDefaults.cardColors(
        containerColor = containerColor,
        disabledContainerColor =
            disabledContainerColor,
        disabledContentColor = disabledContentColor
    )
    if (cachedCardColors3.sizeEntry() >= 32) {
        cachedCardColors3.clearEntry()
    }
    val midAfter = cachedCardColors3[
        containerColor.value.toLongEntry()
    ] ?: HashMap<
        Long, HashMap<Long, CardColors>,
        >().alsoEntry {
        cachedCardColors3[
            containerColor.value.toLongEntry()
        ] = it
    }
    val innerAfter = midAfter[
        disabledContainerColor.value.toLongEntry()
    ] ?: hashMapEntry<Long, CardColors>().alsoEntry {
        midAfter[
            disabledContainerColor.value.toLongEntry()
        ] = it
    }
    innerAfter[key] = fresh
    return fresh
}

// Perf (v10.55.0): text sites passing both a theme
// typography slot and a font weight made Text() merge
// the weight into a fresh TextStyle copy on every
// recomposition (117 sites, twelve combinations).
// Pre-merge once per typography identity + slot +
// weight; the result is base.copy(fontWeight = w),
// exactly what the merge produced. A theme typography
// change clears the table. Main thread only.
private var cachedTextStylesFor: Typography? = null
private val cachedTextStyles = hashMapEntry<Int, TextStyle>()

@Composable
private fun sharedTextStyle(
    slot: Int,
    weight: FontWeight,
): TextStyle {
    val typography = appTypographyEntry()
    if (cachedTextStylesFor !== typography) {
        cachedTextStylesFor = typography
        cachedTextStyles.clearEntry()
    }
    val key = slot * 1000 + weight.weight
    val cached = cachedTextStyles[key]
    if (cached != null) return cached
    val base = when (slot) {
        0 -> typography.titleMedium
        1 -> typography.bodyMedium
        2 -> typography.titleLarge
        3 -> typography.headlineSmall
        4 -> typography.titleSmall
        5 -> typography.headlineMedium
        6 -> typography.labelMedium
        7 -> typography.labelLarge
        8 -> typography.bodySmall
        9 -> typography.bodyLarge
        10 -> typography.labelSmall
        11 -> typography.headlineLarge
        12 -> typography.displaySmall
        13 -> typography.displayMedium
        14 -> typography.displayLarge
        else -> typography.labelLarge
    }
    val fresh = base.copy(fontWeight = weight)
    if (cachedTextStyles.sizeEntry() >= 32) {
        cachedTextStyles.clearEntry()
    }
    cachedTextStyles[key] = fresh
    return fresh
}

// Perf (v10.65.0): Modifier.weight(...) at 119
// sites rebuilt a LayoutWeightElement on every
// recomposition. The element is stateless
// (weight + fill), so capture the real Modifier
// once per weight value -- the first call runs
// inside a Row/Column and builds it through the
// scope -- and share that instance everywhere.
// Shares are identical; composition is
// main-thread only and the table is capped.
private val cachedWeightModifiers = hashMapEntry<Int, Modifier>()

private inline fun RowScope.sharedWeight(weight: Float): Modifier {
    val key = weight.toRawBits()
    val cached = cachedWeightModifiers[key]
    if (cached != null) return cached
    val fresh = Modifier.weight(weight)
    if (cachedWeightModifiers.sizeEntry() >= 8) {
        cachedWeightModifiers.clearEntry()
    }
    cachedWeightModifiers[key] = fresh
    return fresh
}

private inline fun ColumnScope.sharedWeight(weight: Float): Modifier {
    val key = weight.toRawBits()
    val cached = cachedWeightModifiers[key]
    if (cached != null) return cached
    val fresh = Modifier.weight(weight)
    if (cachedWeightModifiers.sizeEntry() >= 8) {
        cachedWeightModifiers.clearEntry()
    }
    cachedWeightModifiers[key] = fresh
    return fresh
}

// Perf (v10.55.0): chained clip/background sites
// rebuilt a modifier element on every recomposition.
// Modifier elements are immutable and stateless, so
// cache one Modifier per shape identity / color
// value and then() it; corner radius, clip bounds
// and background color are identical. Tables are
// capped; composition is main-thread only.
private val cachedClipModifiers =
    IdentityHashMap<Shape, Modifier>()

private inline fun sharedClipModifier(shape: Shape): Modifier {
    val cached = cachedClipModifiers[shape]
    if (cached != null) return cached
    val fresh = Modifier.clipEntry(shape)
    if (cachedClipModifiers.sizeEntry() >= 16) {
        cachedClipModifiers.clearEntry()
    }
    cachedClipModifiers[shape] = fresh
    return fresh
}

// Perf (v10.69.0): a shared base chained with a
// theme-shape clip built a fresh combined
// modifier per recomposition; cache the combined
// value per (base, shape). Theme change yields a
// new shape object, so the pair rebuilds then.
// Order and values identical to the old chain.
private val cachedThenClipModifiers =
    hashMapEntry<Pair<Modifier, Shape>, Modifier>()

private inline fun sharedThenClip(
    base: Modifier,
    shape: Shape,
): Modifier {
    val key = base to shape
    val cached = cachedThenClipModifiers[key]
    if (cached != null) return cached
    val fresh = base.thenEntry(sharedClipModifierEntry(shape))
    if (cachedThenClipModifiers.sizeEntry() >= 32) {
        cachedThenClipModifiers.clearEntry()
    }
    cachedThenClipModifiers[key] = fresh
    return fresh
}

private val cachedBackgroundModifiers =
    hashMapEntry<Long, Modifier>()

private inline fun sharedBackgroundModifier(
    color: Color,
): Modifier {
    val key = color.value.toLongEntry()
    val cached = cachedBackgroundModifiers[key]
    if (cached != null) return cached
    val fresh = Modifier.backgroundEntry(color)
    if (cachedBackgroundModifiers.sizeEntry() >= 64) {
        cachedBackgroundModifiers.clearEntry()
    }
    cachedBackgroundModifiers[key] = fresh
    return fresh
}

// Perf (v10.71.0): the last inline compareBy /
// Comparator sort sites captured a catalog-index
// map, a counts map or the ignored set and built
// a fresh comparator chain plus selector lambdas
// on every sort. One cached comparator per
// captured identity serves every site; a new
// catalog / counts / ignored identity rebuilds.
// Ordering keys and tie-breaks are exactly the
// old selectors, and the stable sort is the
// same, so every list order is unchanged.
// Synchronized: the updates sort can run off the
// main thread, and a racing identity swap must
// never hand out another set's comparator.
private val comparatorCacheLock = Any()
private var cachedIndexFor: Map<String, Int>? = null
private var cachedIndexComparator:
    Comparator<CatalogApp>? = null
private var cachedQueueFor: Map<String, Int>? = null
private var cachedQueueComparator:
    Comparator<Pair<CatalogApp, DownloadState>>? = null
private var cachedInstalledSizeFor:
    Map<String, Int>? = null
private var cachedInstalledSizeComparator:
    Comparator<Pair<CatalogApp, InstalledInfo>>? = null
private var cachedLicenseCountFor:
    Map<String, Int>? = null
private var cachedLicenseCountComparator:
    Comparator<String>? = null
private var cachedUpdatesFor: Set<String>? = null
private var cachedUpdatesComparator:
    Comparator<CatalogApp>? = null

internal fun catalogIndexComparator(
    index: Map<String, Int>,
): Comparator<CatalogApp> =
    synchronizedEntry(comparatorCacheLock) {
        val cached = cachedIndexComparator
        if (cached != null && cachedIndexFor === index) {
            cached
        } else {
            val fresh = Comparator<CatalogApp> { a, b ->
                (index[a.id] ?: SharedIntMaxValue)
                    .compareToEntry(
                        index[b.id] ?: SharedIntMaxValue
                    )
            }
            cachedIndexFor = index
            cachedIndexComparator = fresh
            fresh
        }
    }

internal fun queueEntryComparator(
    index: Map<String, Int>,
): Comparator<Pair<CatalogApp, DownloadState>> =
    synchronizedEntry(comparatorCacheLock) {
        val cached = cachedQueueComparator
        if (cached != null && cachedQueueFor === index) {
            cached
        } else {
            val fresh =
                Comparator<Pair<CatalogApp, DownloadState>> {
                    a, b ->
                    val rankA = queueRankEntry(a.secondEntry())
                    val rankB = queueRankEntry(b.secondEntry())
                    if (rankA != rankB) {
                        rankA.compareToEntry(rankB)
                    } else {
                        (index[a.firstEntry().id]
                            ?: SharedIntMaxValue)
                            .compareToEntry(
                                index[b.firstEntry().id]
                                    ?: SharedIntMaxValue
                            )
                    }
                }
            cachedQueueFor = index
            cachedQueueComparator = fresh
            fresh
        }
    }

internal fun installedSizeComparator(
    index: Map<String, Int>,
): Comparator<Pair<CatalogApp, InstalledInfo>> =
    synchronizedEntry(comparatorCacheLock) {
        val cached = cachedInstalledSizeComparator
        if (cached != null &&
            cachedInstalledSizeFor === index
        ) {
            cached
        } else {
            val fresh =
                Comparator<Pair<CatalogApp, InstalledInfo>> {
                    a, b ->
                    if (a.secondEntry().apkBytes !=
                        b.secondEntry().apkBytes
                    ) {
                        if (a.secondEntry().apkBytes >
                            b.secondEntry().apkBytes
                        ) {
                            -1
                        } else {
                            1
                        }
                    } else {
                        (index[a.firstEntry().id]
                            ?: SharedIntMaxValue)
                            .compareToEntry(
                                index[b.firstEntry().id]
                                    ?: SharedIntMaxValue
                            )
                    }
                }
            cachedInstalledSizeFor = index
            cachedInstalledSizeComparator = fresh
            fresh
        }
    }

internal fun licenseCountComparator(
    counts: Map<String, Int>,
): Comparator<String> =
    synchronizedEntry(comparatorCacheLock) {
        val cached = cachedLicenseCountComparator
        if (cached != null &&
            cachedLicenseCountFor === counts
        ) {
            cached
        } else {
            val fresh = Comparator<String> { a, b ->
                val countA = counts[a] ?: 0
                val countB = counts[b] ?: 0
                if (countA != countB) {
                    countB.compareToEntry(countA)
                } else {
                    a.compareToEntry(b)
                }
            }
            cachedLicenseCountFor = counts
            cachedLicenseCountComparator = fresh
            fresh
        }
    }

internal fun updatesComparator(
    ignored: Set<String>,
): Comparator<CatalogApp> =
    synchronizedEntry(comparatorCacheLock) {
        val cached = cachedUpdatesComparator
        if (cached != null &&
            cachedUpdatesFor === ignored
        ) {
            cached
        } else {
            val fresh = Comparator<CatalogApp> { a, b ->
                val ignoredA = a.id in ignored
                val ignoredB = b.id in ignored
                if (ignoredA != ignoredB) {
                    if (ignoredA) 1 else -1
                } else {
                    (b.publishedAt ?: "")
                        .compareToEntry(a.publishedAt ?: "")
                }
            }
            cachedUpdatesFor = ignored
            cachedUpdatesComparator = fresh
            fresh
        }
    }

// Perf (v10.54.0): bare lazy-item animation
// evaluated three default spring specs on every
// recomposition of every item. Shared specs with
// the exact default parameters (fade stiffness
// MediumLow; placement same stiffness plus the
// IntOffset visibility threshold); fade-in and
// fade-out defaults are identical, so one Float
// spec serves both. Curves unchanged.
private val SharedItemFadeSpec:
    FiniteAnimationSpec<Float> =
    spring(stiffness = Spring.StiffnessMediumLow)
private val SharedItemPlacementSpec:
    FiniteAnimationSpec<IntOffset> = spring(
        stiffness = Spring.StiffnessMediumLow,
        visibilityThreshold =
            IntOffset.VisibilityThreshold
    )

// Perf (v10.54.0): shared remember-state factory
// for the empty string-set form. It remembers in
// the caller's own slot exactly like the inline
// form, so every site keeps its own independent
// state with the same initial value.
@Composable
private fun rememberEmptyStringSetState() =
    rememberEntry {
        mutableStateEntry<Set<String>>(emptySetEntry())
    }

// Perf (v10.54.0): shared factories for the saveable
// lazy-list/scroll states and the scrollbar alpha. Each
// remembers in the caller's own slot with the same key
// and saver as the inline form, so every site keeps its
// own independent state and restore behaviour.
@Composable
private fun rememberSaveableLazyListState(key: String) =
    rememberSaveableEntry(
        key = key,
        saver = LazyListState.Saver,
    ) { LazyListState() }

@Composable
private fun rememberSaveableScrollState() =
    rememberSaveableEntry(
        saver = ScrollState.Saver,
    ) { ScrollState(0) }

@Composable
private fun rememberScrollbarAlpha() =
    rememberEntry { Animatable(SCROLLBAR_IDLE_ALPHA) }

// Perf (v10.72.0): every material icon access
// went through the material-icons extension-
// property getter on every recomposition
// (450+ sites). Each icon is read once into a
// shared val; call sites read the field. Same
// ImageVector instance and glyph everywhere.
internal val IconApps = Icons.Filled.Apps
internal val IconAssessment = Icons.Filled.Assessment
internal val IconAutoAwesome = Icons.Filled.AutoAwesome
internal val IconBackup = Icons.Filled.Backup
internal val IconBarChart = Icons.Filled.BarChart
internal val IconBatteryChargingFull = Icons.Filled.BatteryChargingFull
internal val IconBookmark = Icons.Filled.Bookmark
internal val IconBugReport = Icons.Filled.BugReport
internal val IconCalendarMonth = Icons.Filled.CalendarMonth
internal val IconCategory = Icons.Filled.Category
internal val IconCheckCircle = Icons.Filled.CheckCircle
internal val IconChecklist = Icons.Filled.Checklist
internal val IconCleaningServices = Icons.Filled.CleaningServices
internal val IconClose = Icons.Filled.Close
internal val IconCloud = Icons.Filled.Cloud
internal val IconCloudOff = Icons.Filled.CloudOff
internal val IconCloudSync = Icons.Filled.CloudSync
internal val IconCode = Icons.Filled.Code
internal val IconCompareArrows = Icons.Filled.CompareArrows
internal val IconContentCopy = Icons.Filled.ContentCopy
internal val IconContentPaste = Icons.Filled.ContentPaste
internal val IconCreateNewFolder = Icons.Filled.CreateNewFolder
internal val IconDarkMode = Icons.Filled.DarkMode
internal val IconDataUsage = Icons.Filled.DataUsage
internal val IconDataset = Icons.Filled.Dataset
internal val IconDelete = Icons.Filled.Delete
internal val IconDeleteSweep = Icons.Filled.DeleteSweep
internal val IconDescription = Icons.Filled.Description
internal val IconDownload = Icons.Filled.Download
internal val IconEditNote = Icons.Filled.EditNote
internal val IconErrorOutline = Icons.Filled.ErrorOutline
internal val IconExpandLess = Icons.Filled.ExpandLess
internal val IconExpandMore = Icons.Filled.ExpandMore
internal val IconExplore = Icons.Filled.Explore
internal val IconFavorite = Icons.Filled.Favorite
internal val IconFavoriteBorder = Icons.Filled.FavoriteBorder
internal val IconFolder = Icons.Filled.Folder
internal val IconFormatSize = Icons.Filled.FormatSize
internal val IconGavel = Icons.Filled.Gavel
internal val IconHealthAndSafety = Icons.Filled.HealthAndSafety
internal val IconHelpOutline = Icons.Filled.HelpOutline
internal val IconHistory = Icons.Filled.History
internal val IconHome = Icons.Filled.Home
internal val IconInbox = Icons.Filled.Inbox
internal val IconInfo = Icons.Filled.Info
internal val IconInsights = Icons.Filled.Insights
internal val IconInventory2 = Icons.Filled.Inventory2
internal val IconKeyboardArrowDown = Icons.Filled.KeyboardArrowDown
internal val IconKeyboardArrowUp = Icons.Filled.KeyboardArrowUp
// home-section-edge (v10.385.0)
internal val IconKeyboardDoubleArrowDown =
    Icons.Filled.KeyboardDoubleArrowDown
internal val IconKeyboardDoubleArrowUp =
    Icons.Filled.KeyboardDoubleArrowUp
internal val IconNewReleases = Icons.Filled.NewReleases
internal val IconNewspaper = Icons.Filled.Newspaper
internal val IconNotifications = Icons.Filled.Notifications
internal val IconNotificationsActive = Icons.Filled.NotificationsActive
internal val IconNotificationsOff = Icons.Filled.NotificationsOff
internal val IconOpenInNew = Icons.Filled.OpenInNew
internal val IconPalette = Icons.Filled.Palette
internal val IconPause = Icons.Filled.Pause
internal val IconPerson = Icons.Filled.Person
internal val IconPhotoLibrary = Icons.Filled.PhotoLibrary
internal val IconPieChart = Icons.Filled.PieChart
internal val IconPlayArrow = Icons.Filled.PlayArrow
internal val IconPushPin = Icons.Filled.PushPin
internal val IconQrCode = Icons.Filled.QrCode
internal val IconQueue = Icons.Filled.Queue
internal val IconRecommend = Icons.Filled.Recommend
internal val IconRefresh = Icons.Filled.Refresh
internal val IconRocketLaunch = Icons.Filled.RocketLaunch
internal val IconSave = Icons.Filled.Save
internal val IconScale = Icons.Filled.Scale
internal val IconSchedule = Icons.Filled.Schedule
internal val IconScreenRotation = Icons.Filled.ScreenRotation
internal val IconSearch = Icons.Filled.Search
internal val IconSearchOff = Icons.Filled.SearchOff
internal val IconSettings = Icons.Filled.Settings
internal val IconShare = Icons.Filled.Share
internal val IconShield = Icons.Filled.Shield
internal val IconShuffle = Icons.Filled.Shuffle
internal val IconSignalCellularAlt = Icons.Filled.SignalCellularAlt
internal val IconSpeed = Icons.Filled.Speed
internal val IconStar = Icons.Filled.Star
internal val IconStarBorder = Icons.Filled.StarBorder
internal val IconStorage = Icons.Filled.Storage
internal val IconStorefront = Icons.Filled.Storefront
internal val IconSupportAgent = Icons.Filled.SupportAgent
internal val IconSystemUpdate = Icons.Filled.SystemUpdate
internal val IconTipsAndUpdates = Icons.Filled.TipsAndUpdates
internal val IconTune = Icons.Filled.Tune
internal val IconVerified = Icons.Filled.Verified
internal val IconVerifiedUser = Icons.Filled.VerifiedUser
internal val IconVibration = Icons.Filled.Vibration
internal val IconWidgets = Icons.Filled.Widgets
internal val IconWifi = Icons.Filled.Wifi
internal val IconMic = Icons.Filled.Mic
internal val IconMirroredArrowBack = Icons.AutoMirrored.Filled.ArrowBack
internal val IconMirroredCompareArrows = Icons.AutoMirrored.Filled.CompareArrows
internal val IconMirroredHelpOutline = Icons.AutoMirrored.Filled.HelpOutline
internal val IconMirroredKeyboardArrowLeft = Icons.AutoMirrored.Filled.KeyboardArrowLeft
internal val IconMirroredKeyboardArrowRight = Icons.AutoMirrored.Filled.KeyboardArrowRight
internal val IconMirroredMenuBook = Icons.AutoMirrored.Filled.MenuBook

// Perf (v10.85.0): ~500 spacer sites and ~120
// exact-shared-modifier column sites spelled the
// shared Modifier out at every call. Each entry
// below supplies the exact same shared Modifier
// once; column content keeps its ColumnScope
// receiver, so weight/align in children resolve
// as before. Sizes, padding and look unchanged.
@Composable
private fun SpacerH2() { AppSpacerEntry(SharedHeight2) }
@Composable
private fun SpacerH3() { AppSpacerEntry(SharedHeight3) }
@Composable
private fun SpacerH4() { AppSpacerEntry(SharedHeight4) }
@Composable
private fun SpacerH5() { AppSpacerEntry(SharedHeight5) }
@Composable
private fun SpacerH6() { AppSpacerEntry(SharedHeight6) }
@Composable
private fun SpacerH8() { AppSpacerEntry(SharedHeight8) }
@Composable
private fun SpacerH10() { AppSpacerEntry(SharedHeight10) }
@Composable
private fun SpacerH12() { AppSpacerEntry(SharedHeight12) }
@Composable
private fun SpacerH14() { AppSpacerEntry(SharedHeight14) }
@Composable
private fun SpacerH16() { AppSpacerEntry(SharedHeight16) }
@Composable
private fun SpacerH18() { AppSpacerEntry(SharedHeight18) }
@Composable
private fun SpacerH24() { AppSpacerEntry(SharedHeight24) }
@Composable
private fun SpacerH28() { AppSpacerEntry(SharedHeight28) }
@Composable
private fun SpacerW4() { AppSpacerEntry(SharedWidth4) }
@Composable
private fun SpacerW6() { AppSpacerEntry(SharedWidth6) }
@Composable
private fun SpacerW8() { AppSpacerEntry(SharedWidth8) }
@Composable
private fun SpacerW10() { AppSpacerEntry(SharedWidth10) }
@Composable
private fun SpacerW12() { AppSpacerEntry(SharedWidth12) }
@Composable
private fun SpacerW14() { AppSpacerEntry(SharedWidth14) }
@Composable
private fun SpacerW16() { AppSpacerEntry(SharedWidth16) }
@Composable
private fun SpacerW18() { AppSpacerEntry(SharedWidth18) }
@Composable
internal fun AppColumnFillMaxSize(
    content: @Composable ColumnScope.() -> Unit,
) {
    AppColumnEntry(modifier = SharedFillMaxSize, content = content)
}
@Composable
internal fun AppColumnFillMaxWidth(
    content: @Composable ColumnScope.() -> Unit,
) {
    AppColumnEntry(modifier = SharedFillMaxWidth, content = content)
}
@Composable
private fun AppColumnFillMaxWidthPadding16(
    content: @Composable ColumnScope.() -> Unit,
) {
    AppColumnEntry(modifier = SharedFillMaxWidthPadding16, content = content)
}
@Composable
internal fun AppColumnFillMaxWidthPaddingV4(
    content: @Composable ColumnScope.() -> Unit,
) {
    AppColumnEntry(modifier = SharedFillMaxWidthPaddingV4, content = content)
}
@Composable
internal fun AppColumnFillMaxWidthPaddingV5(
    content: @Composable ColumnScope.() -> Unit,
) {
    AppColumnEntry(modifier = SharedFillMaxWidthPaddingV5, content = content)
}
@Composable
internal fun AppColumnPadding14(
    content: @Composable ColumnScope.() -> Unit,
) {
    AppColumnEntry(modifier = SharedPadding14, content = content)
}
@Composable
internal fun AppColumnPadding16(
    content: @Composable ColumnScope.() -> Unit,
) {
    AppColumnEntry(modifier = SharedPadding16, content = content)
}
@Composable
internal fun AppColumnPadding18(
    content: @Composable ColumnScope.() -> Unit,
) {
    AppColumnEntry(modifier = SharedPadding18, content = content)
}
@Composable
internal fun AppColumnPadding20(
    content: @Composable ColumnScope.() -> Unit,
) {
    AppColumnEntry(modifier = SharedPadding20, content = content)
}
@Composable
internal fun AppColumnPadding22(
    content: @Composable ColumnScope.() -> Unit,
) {
    AppColumnEntry(modifier = SharedPadding22, content = content)
}
@Composable
internal fun AppColumnPaddingH18(
    content: @Composable ColumnScope.() -> Unit,
) {
    AppColumnEntry(modifier = SharedPaddingH18, content = content)
}
@Composable
internal fun AppColumnPaddingH18V10(
    content: @Composable ColumnScope.() -> Unit,
) {
    AppColumnEntry(modifier = SharedPaddingH18V10, content = content)
}
@Composable
internal fun AppColumnPaddingH18V12(
    content: @Composable ColumnScope.() -> Unit,
) {
    AppColumnEntry(modifier = SharedPaddingH18V12, content = content)
}
@Composable
internal fun AppColumnPaddingH18V14(
    content: @Composable ColumnScope.() -> Unit,
) {
    AppColumnEntry(modifier = SharedPaddingH18V14, content = content)
}
@Composable
internal fun AppColumnPaddingVertical6(
    content: @Composable ColumnScope.() -> Unit,
) {
    AppColumnEntry(modifier = SharedPaddingVertical6, content = content)
}
@Composable
internal fun AppRowSpaced10(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    AppRowEntry(modifier = modifier,
        horizontalArrangement = PageSpacedBy10,
        content = content)
}
@Composable
internal fun AppRowSpaced8(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    AppRowEntry(modifier = modifier,
        horizontalArrangement = SpacedBy8,
        content = content)
}
@Composable
internal fun AppColumnSpaced10(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    AppColumnAllEntry(modifier,
        verticalArrangement = PageSpacedBy10,
        content = content)
}

// Perf (v10.86.0): the remaining exact shared-spec
// layout combos (flow rows, page lists, fade/expand
// visibility, loading sizes, fill-width spaced row)
// spelled the shared args out at every call. Each
// entry below supplies the exact same shared values
// once; content lambdas keep their scope receiver,
// so weight/align/item calls inside resolve as
// before. Spacing, padding, motion and look same.
@Composable
internal fun AppFlowRowSpaced8(
    modifier: Modifier = Modifier,
    content: @Composable FlowRowScope.() -> Unit,
) {
    AppFlowRowEntry(
        modifier,
        horizontalArrangement = SpacedBy8,
        verticalArrangement = SpacedBy8,
        content = content
    )
}
@Composable
internal fun AppFlowRowFillSpaced8(
    content: @Composable FlowRowScope.() -> Unit,
) {
    AppFlowRowEntry(
        modifier = SharedFillMaxWidth,
        horizontalArrangement = SpacedBy8,
        verticalArrangement = SpacedBy8,
        content = content
    )
}
@Composable
internal fun AppFlowRowFillH16V4Spaced8(
    content: @Composable FlowRowScope.() -> Unit,
) {
    AppFlowRowEntry(
        modifier = SharedFillMaxWidthPaddingH16V4,
        horizontalArrangement = SpacedBy8,
        verticalArrangement = SpacedBy8,
        content = content
    )
}
@Composable
internal fun AppFlowRowFillH16V2Spaced8(
    content: @Composable FlowRowScope.() -> Unit,
) {
    AppFlowRowEntry(
        modifier = SharedFillMaxWidthPaddingH16V2,
        horizontalArrangement = SpacedBy8,
        verticalArrangement = SpacedBy8,
        content = content
    )
}
@Composable
internal fun AppPageList(
    state: LazyListState = rememberLazyListStateEntry(),
    content: LazyListScope.() -> Unit,
) {
    ScrollbarLazyColumnEntry(
        modifier = SharedFillMaxSize,
        state = state,
        contentPadding = PageContentPadding,
        verticalArrangement = PageSpacedBy10,
        content = content
    )
}
@Composable
internal fun AppPageList16(
    state: LazyListState = rememberLazyListStateEntry(),
    content: LazyListScope.() -> Unit,
) {
    ScrollbarLazyColumnEntry(
        modifier = SharedFillMaxSize,
        state = state,
        contentPadding = PageContentPadding16,
        verticalArrangement = PageSpacedBy10,
        content = content
    )
}
@Composable
internal fun AppFillRowSpaced10(
    content: @Composable RowScope.() -> Unit,
) {
    AppRowEntry(
        modifier = SharedFillMaxWidth,
        horizontalArrangement = PageSpacedBy10,
        content = content
    )
}
@Composable
private fun AppFadeVisibility(
    visible: Boolean,
    content: @Composable AnimatedVisibilityScope.() -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = SharedFadeEnter,
        exit = SharedFadeExit,
        content = content
    )
}
@Composable
private fun AppExpandVisibility(
    visible: Boolean,
    content: @Composable AnimatedVisibilityScope.() -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = SharedExpandFadeEnter,
        exit = SharedShrinkFadeExit,
        content = content
    )
}
@Composable
private fun AppLoading18() {
    LoadingIndicator(modifier = SharedSize18)
}
@Composable
private fun AppLoading20() {
    LoadingIndicator(modifier = SharedSize20)
}
@Composable
internal fun AppLoading24() {
    LoadingIndicator(modifier = SharedSize24)
}

// Perf (v10.89.0): layout combos carrying a caller
// modifier, page lists carrying a caller list state,
// described icons and the remaining text styles
// spelled the shared spec out at every call. Each
// entry below supplies the exact same shared values
// once and forwards modifier/state/text/description
// untouched; content lambdas keep their scope
// receiver. Spacing, alignment, style and look same.
@Composable
internal fun AppColumnSpaced8(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    AppColumnAllEntry(
        modifier,
        verticalArrangement = SpacedBy8,
        content = content
    )
}
@Composable
private fun AppColumnSpaced12(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    AppColumnAllEntry(
        modifier,
        verticalArrangement = SpacedBy12,
        content = content
    )
}
@Composable
internal fun AppColumnSpaced6(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    AppColumnAllEntry(
        modifier,
        verticalArrangement = SpacedBy6,
        content = content
    )
}
@Composable
internal fun AppColumnSpaced14(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    AppColumnAllEntry(
        modifier,
        verticalArrangement = SpacedBy14,
        content = content
    )
}
@Composable
internal fun AppColumnCentered(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    AppColumnAllEntry(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content
    )
}
@Composable
internal fun AppColumnCenterBoth(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    AppColumnAllEntry(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        content = content
    )
}
@Composable
internal fun AppRowTop(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    AppRowEntry(
        modifier = modifier,
        verticalAlignment = Alignment.Top,
        content = content
    )
}
@Composable
internal fun AppRowEnd(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    AppRowEntry(
        modifier = modifier,
        horizontalArrangement = Arrangement.End,
        content = content
    )
}
@Composable
internal fun AppRowSpaceBetween(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    AppRowEntry(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        content = content
    )
}
@Composable
internal fun AppRowSpaced10Bottom(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    AppRowEntry(
        modifier = modifier,
        horizontalArrangement = PageSpacedBy10,
        verticalAlignment = Alignment.Bottom,
        content = content
    )
}
@Composable
internal fun AppRowSpaced8Bottom(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    AppRowEntry(
        modifier = modifier,
        horizontalArrangement = SpacedBy8,
        verticalAlignment = Alignment.Bottom,
        content = content
    )
}
@Composable
internal fun AppFlowRowSpaced8V4(
    modifier: Modifier = Modifier,
    content: @Composable FlowRowScope.() -> Unit,
) {
    AppFlowRowEntry(
        modifier,
        horizontalArrangement = SpacedBy8,
        verticalArrangement = SpacedBy4,
        content = content
    )
}
@Composable
internal fun AppFlowRowSpaced10V8(
    modifier: Modifier = Modifier,
    content: @Composable FlowRowScope.() -> Unit,
) {
    AppFlowRowEntry(
        modifier,
        horizontalArrangement = PageSpacedBy10,
        verticalArrangement = SpacedBy8,
        content = content
    )
}
@Composable
private fun AppFlowRowSpaced6(
    modifier: Modifier = Modifier,
    content: @Composable FlowRowScope.() -> Unit,
) {
    AppFlowRowEntry(
        modifier,
        horizontalArrangement = SpacedBy6,
        verticalArrangement = SpacedBy6,
        content = content
    )
}
@Composable
private fun AppFlowRowSpaced6V4(
    modifier: Modifier = Modifier,
    content: @Composable FlowRowScope.() -> Unit,
) {
    AppFlowRowEntry(
        modifier,
        horizontalArrangement = SpacedBy6,
        verticalArrangement = SpacedBy4,
        content = content
    )
}
@Composable
private fun AppDescribedIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = SharedColorUnspecified,
) {
    IconEntry(
        imageVector,
        contentDescription,
        modifier,
        tint = if (tint == SharedColorUnspecified) {
            LocalContentColor.current
        } else {
            tint
        }
    )
}
@Composable
private fun AppTitleSmallSemiBoldText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = sharedTextStyleEntry(4, SharedFontWeightSemiBold)
    )
}
@Composable
private fun AppTitleSmallSemiBoldText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = sharedTextStyleEntry(4, SharedFontWeightSemiBold)
    )
}
@Composable
private fun AppTitleSmallBoldText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = sharedTextStyleEntry(4, SharedFontWeightBold)
    )
}
@Composable
private fun AppTitleSmallBoldText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = sharedTextStyleEntry(4, SharedFontWeightBold)
    )
}
@Composable
private fun AppHeadlineSmallBoldText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = sharedTextStyleEntry(3, SharedFontWeightBold)
    )
}
@Composable
private fun AppHeadlineSmallBoldText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = sharedTextStyleEntry(3, SharedFontWeightBold)
    )
}
@Composable
private fun AppHeadlineMediumBoldText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = sharedTextStyleEntry(5, SharedFontWeightBold)
    )
}
@Composable
private fun AppHeadlineMediumBoldText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = sharedTextStyleEntry(5, SharedFontWeightBold)
    )
}
@Composable
private fun AppTitleSmallText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = appTitleSmallStyleEntry()
    )
}
@Composable
private fun AppTitleSmallText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        style = appTitleSmallStyleEntry()
    )
}
@Composable
private fun AppBoldText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        fontWeight = SharedFontWeightBold
    )
}
@Composable
private fun AppBoldText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTextEntry(
        text,
        modifier,
        color,
        textAlign = textAlign,
        overflow = overflow,
        maxLines = maxLines,
        fontWeight = SharedFontWeightBold
    )
}

// Perf (v10.52.0): constant Modifier chains
// (fill/height/width/size/padding) were rebuilt
// on every recomposition at 900+ call sites.
// Modifier chains are immutable and stateless,
// so one shared instance per constant serves
// every site; chained modifiers still stack on
// top and every size value is unchanged.
internal val SharedPaddingH18V10 = Modifier.paddingEntry(horizontal = 18.dpEntry(), vertical = 10.dpEntry())
internal val SharedFillMaxWidth = Modifier.fillMaxWidthEntry()
internal val SharedFillMaxSize = Modifier.fillMaxSizeEntry()
internal val SharedPadding18 = Modifier.paddingEntry(18.dpEntry())
internal val SharedPadding16 = Modifier.paddingEntry(16.dpEntry())
internal val SharedPadding20 = Modifier.paddingEntry(20.dpEntry())
private val SharedHeight2 = Modifier.heightEntry(2.dpEntry())
private val SharedHeight4 = Modifier.heightEntry(4.dpEntry())
private val SharedHeight6 = Modifier.heightEntry(6.dpEntry())
internal val SharedHeight8 = Modifier.heightEntry(8.dpEntry())
private val SharedHeight10 = Modifier.heightEntry(10.dpEntry())
internal val SharedHeight12 = Modifier.heightEntry(12.dpEntry())
private val SharedHeight24 = Modifier.heightEntry(24.dpEntry())
private val SharedWidth4 = Modifier.widthEntry(4.dpEntry())
private val SharedWidth6 = Modifier.widthEntry(6.dpEntry())
private val SharedWidth8 = Modifier.widthEntry(8.dpEntry())
private val SharedWidth10 = Modifier.widthEntry(10.dpEntry())
private val SharedWidth12 = Modifier.widthEntry(12.dpEntry())
private val SharedWidth14 = Modifier.widthEntry(14.dpEntry())
private val SharedWidth16 = Modifier.widthEntry(16.dpEntry())
internal val SharedSize16 = Modifier.sizeEntry(16.dpEntry())
internal val SharedSize18 = Modifier.sizeEntry(18.dpEntry())
internal val SharedSize20 = Modifier.sizeEntry(20.dpEntry())
internal val SharedSize24 = Modifier.sizeEntry(24.dpEntry())
internal val SharedSize28 = Modifier.sizeEntry(28.dpEntry())
internal val SharedSize44 = Modifier.sizeEntry(44.dpEntry())
internal val SharedSize48 = Modifier.sizeEntry(48.dpEntry())

// Perf (v10.53.0): remaining repeated standalone
// Modifier constants (height/width/size/padding)
// were rebuilt on every recomposition. Modifier
// chains are immutable and stateless, so one
// shared instance per constant serves every
// site; chained modifiers still stack on top
// and every size value is unchanged.
private val SharedHeight14 = Modifier.heightEntry(14.dpEntry())
private val SharedHeight16 = Modifier.heightEntry(16.dpEntry())
private val SharedHeight18 = Modifier.heightEntry(18.dpEntry())
internal val SharedWidth28 = Modifier.widthEntry(28.dpEntry())
internal val SharedSize40 = Modifier.sizeEntry(40.dpEntry())
internal val SharedSize56 = Modifier.sizeEntry(56.dpEntry())
internal val SharedPadding22 = Modifier.paddingEntry(22.dpEntry())
internal val SharedPaddingVertical6 = Modifier.paddingEntry(vertical = 6.dpEntry())
internal val SharedPaddingTop8 = Modifier.paddingEntry(top = 8.dpEntry())
internal val SharedPaddingBottom6 = Modifier.paddingEntry(bottom = 6.dpEntry())
internal val SharedPaddingHorizontal4 = Modifier.paddingEntry(horizontal = 4.dpEntry())
internal val SharedPaddingH16V2 = Modifier.paddingEntry(horizontal = 16.dpEntry(), vertical = 2.dpEntry())
internal val SharedPaddingStart4Top8 = Modifier.paddingEntry(start = 4.dpEntry(), top = 8.dpEntry())
internal val SharedPaddingStart8Top4 = Modifier.paddingEntry(start = 8.dpEntry(), top = 4.dpEntry())
internal val SharedPaddingH18V12 = Modifier.paddingEntry(horizontal = 18.dpEntry(), vertical = 12.dpEntry())
internal val SharedPaddingH18V14 = Modifier.paddingEntry(horizontal = 18.dpEntry(), vertical = 14.dpEntry())
internal val SharedPaddingH4V6 = Modifier.paddingEntry(horizontal = 4.dpEntry(), vertical = 6.dpEntry())

// Perf (v10.54.0): remaining constant Modifier
// chains (widthIn ranges and frequent two-step
// chains on already-shared bases) were rebuilt on
// every recomposition. One shared instance per
// constant; every size value is unchanged.
private val SharedWidthIn64To96 = Modifier.widthInEntry(min = 64.dpEntry(), max = 96.dpEntry())
internal val SharedWidthIn220To280 = Modifier.widthInEntry(min = 220.dpEntry(), max = 280.dpEntry())
internal val SharedWidthIn104To160 = Modifier.widthInEntry(min = 104.dpEntry(), max = 160.dpEntry())
internal val SharedFillMaxWidthHeight8 = SharedFillMaxWidth.heightEntry(8.dpEntry())
internal val SharedFillMaxWidthPaddingV5 = SharedFillMaxWidth.paddingEntry(vertical = 5.dpEntry())
internal val SharedFillMaxWidthPadding14 = SharedFillMaxWidth.paddingEntry(14.dpEntry())
internal val SharedSize56CircleClip = SharedSize56.thenEntry(sharedClipModifierEntry(CircleShape))
internal val SharedFillMaxWidthHeightInMin52 =
    SharedFillMaxWidth.heightInEntry(min = 52.dpEntry())
internal val SharedFillMaxWidthHeightInMin56 =
    SharedFillMaxWidth.heightInEntry(min = 56.dpEntry())
internal val SharedFillMaxWidthHeightIn110To220 =
    SharedFillMaxWidth.heightInEntry(min = 110.dpEntry(), max = 220.dpEntry())
internal val SharedFillMaxWidthHeightInMax760 =
    SharedFillMaxWidth.heightInEntry(max = 760.dpEntry())

// Perf (v10.62.0): last literal Modifier constants
// (padding/size/width/height/fillMax leftovers)
// were rebuilt on every recomposition. One shared
// instance per constant; every dp value unchanged.
private val SharedPaddingH14V9: Modifier =
    Modifier.paddingEntry(horizontal = 14.dpEntry(), vertical = 9.dpEntry())
private val SharedPaddingTop8Bottom6: Modifier =
    Modifier.paddingEntry(top = 8.dpEntry(), bottom = 6.dpEntry())
private val SharedSize22 = Modifier.sizeEntry(22.dpEntry())
private val SharedPadding2 = Modifier.paddingEntry(2.dpEntry())
private val SharedPaddingH32V48: Modifier =
    Modifier.paddingEntry(horizontal = 32.dpEntry(), vertical = 48.dpEntry())
private val SharedSize84 = Modifier.sizeEntry(84.dpEntry())
private val SharedPaddingStart4Top24Bottom12: Modifier =
    Modifier.paddingEntry(start = 4.dpEntry(), top = 24.dpEntry(), bottom = 12.dpEntry())
internal val SharedFillMaxHeight = Modifier.fillMaxHeightEntry()
internal val SharedPaddingStart16End4Top12Bottom12 =
    Modifier.paddingEntry(
        start = 16.dpEntry(), end = 4.dpEntry(), top = 12.dpEntry(), bottom = 12.dpEntry()
    )
private val SharedWidth18 = Modifier.widthEntry(18.dpEntry())
private val SharedPaddingH8V64: Modifier =
    Modifier.paddingEntry(horizontal = 8.dpEntry(), vertical = 64.dpEntry())
internal val SharedPaddingH12V10: Modifier =
    Modifier.paddingEntry(horizontal = 12.dpEntry(), vertical = 10.dpEntry())
internal val SharedPaddingBottom22: Modifier =
    Modifier.paddingEntry(bottom = 22.dpEntry())
internal val SharedPaddingH2V8: Modifier =
    Modifier.paddingEntry(horizontal = 2.dpEntry(), vertical = 8.dpEntry())
internal val SharedSize32 = Modifier.sizeEntry(32.dpEntry())
internal val SharedWidth22 = Modifier.widthEntry(22.dpEntry())
internal val SharedSize30 = Modifier.sizeEntry(30.dpEntry())
internal val SharedSize26 = Modifier.sizeEntry(26.dpEntry())
internal val SharedPaddingStart4Top14: Modifier =
    Modifier.paddingEntry(start = 4.dpEntry(), top = 14.dpEntry())
private val SharedPaddingH18: Modifier =
    Modifier.paddingEntry(horizontal = 18.dpEntry())
internal val SharedPaddingV12: Modifier =
    Modifier.paddingEntry(vertical = 12.dpEntry())
private val SharedPaddingV10: Modifier =
    Modifier.paddingEntry(vertical = 10.dpEntry())
internal val SharedPaddingV3: Modifier =
    Modifier.paddingEntry(vertical = 3.dpEntry())
private val SharedHeight5 = Modifier.heightEntry(5.dpEntry())
private val SharedHeight3 = Modifier.heightEntry(3.dpEntry())
internal val SharedPaddingStart4: Modifier =
    Modifier.paddingEntry(start = 4.dpEntry())
internal val SharedPaddingStart4Top4: Modifier =
    Modifier.paddingEntry(start = 4.dpEntry(), top = 4.dpEntry())
internal val SharedSize80 = Modifier.sizeEntry(80.dpEntry())
internal val SharedWidth24 = Modifier.widthEntry(24.dpEntry())
internal val SharedWidth30 = Modifier.widthEntry(30.dpEntry())
private val SharedPaddingStart16End4Bottom8: Modifier =
    Modifier.paddingEntry(start = 16.dpEntry(), end = 4.dpEntry(), bottom = 8.dpEntry())
private val SharedPaddingH16V6: Modifier =
    Modifier.paddingEntry(horizontal = 16.dpEntry(), vertical = 6.dpEntry())
internal val SharedPaddingTop6: Modifier =
    Modifier.paddingEntry(top = 6.dpEntry())
internal val SharedPaddingH4V8: Modifier =
    Modifier.paddingEntry(horizontal = 4.dpEntry(), vertical = 8.dpEntry())
internal val SharedSize52 = Modifier.sizeEntry(52.dpEntry())
internal val SharedFillMaxWidth55Height18 =
    Modifier.fillMaxWidthEntry(0.55f).heightEntry(18.dpEntry())
internal val SharedFillMaxWidth85Height14 =
    Modifier.fillMaxWidthEntry(0.85f).heightEntry(14.dpEntry())
internal val SharedFillMaxWidth40Height12 =
    Modifier.fillMaxWidthEntry(0.4f).heightEntry(12.dpEntry())
private val SharedHeight40 = Modifier.heightEntry(40.dpEntry())
internal val SharedPaddingH24V16: Modifier =
    Modifier.paddingEntry(horizontal = 24.dpEntry(), vertical = 16.dpEntry())
internal val SharedPaddingH8V12: Modifier =
    Modifier.paddingEntry(horizontal = 8.dpEntry(), vertical = 12.dpEntry())
internal val SharedSize120 = Modifier.sizeEntry(120.dpEntry())
internal val SharedSize60 = Modifier.sizeEntry(60.dpEntry())
private val SharedHeight28 = Modifier.heightEntry(28.dpEntry())
private val SharedPaddingV16: Modifier =
    Modifier.paddingEntry(vertical = 16.dpEntry())
internal val SharedSize10 = Modifier.sizeEntry(10.dpEntry())
internal val SharedSize8 = Modifier.sizeEntry(8.dpEntry())

// Perf (v10.53.0): shared remember-state factories.
// Each factory remembers in the caller's own slot
// with the same keys and saveable behaviour as
// the inline form it replaces, so every call
// site keeps its own independent state with the
// same initial value.
// Perf (v10.77.0): keyed/saveable/true twins of
// the factories above, so the last inline
// remember-state sites share one entry each;
// keys, initial values and saveable behaviour
// are unchanged at every call site.
@Composable
private fun rememberFalseState(vararg keys: Any?) =
    rememberEntry(*keys) { mutableStateEntry(false) }

@Composable
private fun rememberSaveableFalseState(
    vararg keys: Any?,
) = rememberSaveableEntry(*keys) { mutableStateEntry(false) }

@Composable
internal fun rememberTrueState(vararg keys: Any?) =
    rememberEntry(*keys) { mutableStateEntry(true) }

@Composable
internal fun rememberSaveableTrueState(
    vararg keys: Any?,
) = rememberSaveableEntry(*keys) { mutableStateEntry(true) }

// Perf (v10.74.0): int state without boxing;
// every call site delegates with `by`, initial
// value and saveable behaviour are unchanged.
@Composable
private fun rememberZeroIntState() =
    rememberEntry { mutableIntStateOf(0) }

@Composable
internal fun rememberSaveableZeroIntState() =
    rememberSaveableEntry { mutableIntStateOf(0) }

@Composable
private fun rememberEmptyStringState() =
    rememberEntry { mutableStateEntry("") }

@Composable
private fun rememberSaveableEmptyStringState() =
    rememberSaveableEntry { mutableStateEntry("") }

@Composable
internal fun <T> rememberNullState() =
    rememberEntry { mutableStateEntry<T?>(null) }

@Composable
internal fun <T> rememberNullState(key: Any?) =
    rememberEntry(key) { mutableStateEntry<T?>(null) }

@Composable
internal fun <T> rememberSaveableNullState() =
    rememberSaveableEntry { mutableStateEntry<T?>(null) }

// Perf (v10.51.0): the remaining spacedBy
// arrangements (168 call sites, fixed dp
// values) were rebuilt on every recomposition.
// One shared instance per spacing; the same
// HorizontalOrVertical value serves rows and
// columns, and every gap is unchanged.
internal val SpacedBy4 = spacedByEntry(4.dpEntry())
internal val SpacedBy6 = spacedByEntry(6.dpEntry())
internal val SpacedBy8 = spacedByEntry(8.dpEntry())
internal val SpacedBy12 = spacedByEntry(12.dpEntry())
private val SpacedBy14 = spacedByEntry(14.dpEntry())
internal val SpacedBy16 = spacedByEntry(16.dpEntry())

// Perf (v10.51.0): all 235 button sites passed
// no arguments to ButtonDefaults.shapes(), so
// the result depends only on the theme shape
// table, yet a fresh ButtonShapes was built on
// every recomposition. Cache one per shape
// table identity; a theme shape change rebuilds
// it, and the pressed morph shapes are the
// same values as before. Composition runs on
// the main thread, so no locking is needed.
private var cachedButtonShapesFor: Shapes? = null
private var cachedButtonShapes: ButtonShapes? = null

@Composable
private fun appButtonShapes(): ButtonShapes {
    val shapes = appShapesEntry()
    val cached = cachedButtonShapes
    if (cached != null && cachedButtonShapesFor === shapes) {
        return cached
    }
    val fresh = ButtonDefaults.shapes()
    cachedButtonShapesFor = shapes
    cachedButtonShapes = fresh
    return fresh
}

// M3E + perf (v10.60.0): buttons already morph via
// cached ButtonDefaults.shapes(); chips and icon
// buttons still used the static-shape overload.
// These return the exact Defaults.shapes() output
// for each component, cached once per theme shape
// table identity, so pressed/selected morphing is
// the official one and no fresh shapes object is
// built per recomposition. Resting shapes, colors,
// elevation and borders are unchanged. The outlined
// text field default shape is cached the same way.
private var cachedChipShapesFor: Shapes? = null
private val cachedChipShapes = hashMapEntry<String, ChipShapes>()

@Composable
private fun cachedChipShapes(
    key: String,
    build: @Composable () -> ChipShapes,
): ChipShapes {
    val shapes = appShapesEntry()
    if (cachedChipShapesFor !== shapes) {
        cachedChipShapesFor = shapes
        cachedChipShapes.clearEntry()
    }
    val hit = cachedChipShapes[key]
    if (hit != null) return hit
    val fresh = build()
    cachedChipShapes[key] = fresh
    return fresh
}

@Composable
private fun appFilterChipShapes(): ChipShapes =
    cachedChipShapes("filter") { FilterChipDefaults.shapes() }

// AssistChip has no shapes overload in this
// Material3 version (CI 50606937924); cache its
// default shape per theme shape table instead.
private var cachedAssistChipShapeFor: Shapes? = null
private var cachedAssistChipShape: Shape? = null

@Composable
private fun appAssistChipShape(): Shape {
    val shapes = appShapesEntry()
    val cached = cachedAssistChipShape
    if (cached != null && cachedAssistChipShapeFor === shapes) {
        return cached
    }
    val fresh = AssistChipDefaults.shape
    cachedAssistChipShapeFor = shapes
    cachedAssistChipShape = fresh
    return fresh
}

@Composable
internal fun appInputChipShapes(): ChipShapes =
    cachedChipShapes("input") { InputChipDefaults.shapes() }

private var cachedIconButtonShapesFor: Shapes? = null
private var cachedIconButtonShapes: IconButtonShapes? = null

@Composable
private fun appIconButtonShapes(): IconButtonShapes {
    val shapes = appShapesEntry()
    val cached = cachedIconButtonShapes
    if (cached != null && cachedIconButtonShapesFor === shapes) {
        return cached
    }
    val fresh = IconButtonDefaults.shapes()
    cachedIconButtonShapesFor = shapes
    cachedIconButtonShapes = fresh
    return fresh
}

private var cachedTextFieldShapeFor: Shapes? = null
private var cachedTextFieldShape: Shape? = null

@Composable
private fun appOutlinedTextFieldShape(): Shape {
    val shapes = appShapesEntry()
    val cached = cachedTextFieldShape
    if (cached != null && cachedTextFieldShapeFor === shapes) {
        return cached
    }
    val fresh = OutlinedTextFieldDefaults.shape
    cachedTextFieldShapeFor = shapes
    cachedTextFieldShape = fresh
    return fresh
}

// Shared entry (v10.87.0): every input field passed the same
// shared colors (and shape, where written); write them once
// here. appOutlinedTextFieldShape() is exactly the official
// default shape, so fields that omitted shape are unchanged.
// Defaults mirror the official component exactly.
@Composable
private fun AppOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else SharedIntMaxValue,
    minLines: Int = 1,
    shape: Shape = appOutlinedTextFieldShape(),
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        supportingText = supportingText,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        colors = appOutlinedTextFieldColors(),
        shape = shape
    )
}

// Perf (v10.51.0): 53 card sites passed only a
// container color to CardDefaults.cardColors();
// content and disabled colors derive from the
// current color scheme, yet a fresh CardColors
// was built on every recomposition. Cache by
// scheme identity plus container color, clear
// the whole table when the scheme changes, and
// cap it at 32 entries. Colors are unchanged.
// Perf (v10.58.0): the other half of the component
// defaults. Cards, filled buttons and chips rebuilt
// their elevation object, and chips and outlined
// buttons rebuilt their border object, on every
// recomposition. Both are cached per color-scheme
// identity (borders also keyed by the enabled/
// selected values the call site already computes).
// Every border width/color and elevation dp is the
// Defaults factory's own output, identical to
// before; only object identity becomes stable.
private var cachedBorderScheme: ColorScheme? = null
private val cachedBorders = hashMapEntry<String, Any>()

@Composable
private fun <T : Any> cachedBorder(
    key: String,
    build: @Composable () -> T,
): T {
    val scheme = appColorSchemeEntry()
    if (cachedBorderScheme !== scheme) {
        cachedBorderScheme = scheme
        cachedBorders.clearEntry()
    }
    @Suppress("UNCHECKED_CAST")
    val hit = cachedBorders[key] as T?
    if (hit != null) return hit
    val fresh = build()
    if (cachedBorders.sizeEntry() >= 32) cachedBorders.clearEntry()
    cachedBorders[key] = fresh
    return fresh
}

@Composable
private fun appCardElevation(): CardElevation =
    cachedBorderEntry("cardElevation") {
        CardDefaults.cardElevation()
    }

@Composable
private fun appButtonElevation(): ButtonElevation =
    cachedBorderEntry("buttonElevation") {
        ButtonDefaults.buttonElevation()
    }

@Composable
private fun appFilterChipElevation():
    SelectableChipElevation =
    cachedBorderEntry("filterElevation") {
        FilterChipDefaults.filterChipElevation()
    }

@Composable
private fun appAssistChipElevation(): ChipElevation =
    cachedBorderEntry("assistElevation") {
        AssistChipDefaults.assistChipElevation()
    }

@Composable
internal fun appInputChipElevation():
    SelectableChipElevation =
    cachedBorderEntry("inputElevation") {
        InputChipDefaults.inputChipElevation()
    }

@Composable
private fun appOutlinedButtonBorder(
    enabled: Boolean,
): BorderStroke = cachedBorderEntry("outlined:$enabled") {
    ButtonDefaults.outlinedButtonBorder(enabled)
}

@Composable
private fun appFilterChipBorder(
    enabled: Boolean,
    selected: Boolean,
): BorderStroke =
    cachedBorderEntry("filter:$enabled:$selected") {
        FilterChipDefaults.filterChipBorder(enabled, selected)
    }

@Composable
private fun appAssistChipBorder(
    enabled: Boolean,
): BorderStroke = cachedBorderEntry("assist:$enabled") {
    AssistChipDefaults.assistChipBorder(enabled)
}

@Composable
internal fun appInputChipBorder(
    enabled: Boolean,
    selected: Boolean,
): BorderStroke =
    cachedBorderEntry("input:$enabled:$selected") {
        InputChipDefaults.inputChipBorder(enabled, selected)
    }

// Perf (v10.68.0): InfoChip built a fresh
// BorderStroke on every recomposition; cached
// per color-scheme identity like the chip and
// button borders above. Same 1.dp outline.
@Composable
private fun appInfoChipBorder(): BorderStroke =
    cachedBorderEntry("infoChip") {
        BorderStroke(1.dpEntry(), appOutlineVariantColor())
    }

private var cachedCardColorsFor: ColorScheme? = null
private val cachedCardColors = hashMapEntry<Long, CardColors>()

@Composable
private fun appCardColors(containerColor: Color): CardColors {
    val scheme = appColorSchemeEntry()
    if (cachedCardColorsFor !== scheme) {
        cachedCardColorsFor = scheme
        cachedCardColors.clearEntry()
    }
    val key = containerColor.value.toLongEntry()
    val cached = cachedCardColors[key]
    if (cached != null) return cached
    val fresh = CardDefaults.cardColors(
        containerColor = containerColor
    )
    if (cachedCardColors.sizeEntry() >= 32) cachedCardColors.clearEntry()
    cachedCardColors[key] = fresh
    return fresh
}

// Perf (v10.49.0): scrollbar fade specs were
// rebuilt on every scroll-state change.
private val ScrollbarActiveTween = tween<Float>(120)
private val ScrollbarIdleTween = tween<Float>(500)

// Perf (v10.50.0): every fade/expand/shrink
// transition in the app was rebuilt on each
// recomposition (72 call sites, all default
// parameters). Transitions are read-only spec
// data, so one shared instance each serves
// every site; default durations and curves
// are unchanged.
internal val SharedFadeEnter: EnterTransition = fadeIn()
internal val SharedFadeExit: ExitTransition = fadeOut()
private val SharedExpandFadeEnter: EnterTransition =
    expandVertically() + fadeIn()
private val SharedShrinkFadeExit: ExitTransition =
    shrinkVertically() + fadeOut()

// Perf (v10.50.0): the six progress/share
// animateFloatAsState sites passed no spec,
// so the default spring (no bounce, medium
// stiffness) was rebuilt per recomposition.
// One shared spec with the same parameters.
internal val SharedFloatSpring: AnimationSpec<Float> =
    spring()

// Perf (v10.50.0): home skeleton pulse spec,
// built once instead of per recomposition.
internal val SharedSkeletonPulse:
    InfiniteRepeatableSpec<Float> = infiniteRepeatable(
        animation = tween(900),
        repeatMode = RepeatMode.Reverse
    )

@Composable
private fun ScrollbarAlphaEffect(
    alpha: Animatable<Float, AnimationVector1D>,
    isScrolling: () -> Boolean,
) {
    launchedEffectEntry(alpha) {
        snapshotFlow(isScrolling).collectLatest { scrolling ->
            if (scrolling) {
                alpha.animateTo(
                    SCROLLBAR_ACTIVE_ALPHA, ScrollbarActiveTween
                )
            } else {
                delayEntry(700)
                alpha.animateTo(
                    SCROLLBAR_IDLE_ALPHA, ScrollbarIdleTween
                )
            }
        }
    }
}

/** Right-edge thumb for a vertical [ScrollState] surface. */
@Composable
private fun Modifier.verticalScrollbar(
    state: ScrollState,
    reverseScrolling: Boolean = false,
): Modifier {
    val color = appOnSurfaceVariantColorEntry()
    val alpha = rememberScrollbarAlphaEntry()
    // Perf (v10.50.0): thumb dp sizes were
    // converted to px on every draw frame;
    // convert once per density instead.
    val density =
        LocalDensity.current
    val thumbMetrics = rememberEntry(density) {
        floatArrayOf(
            withEntry(density) { 28.dpEntry().toPx() },
            withEntry(density) { 4.dpEntry().toPx() },
            withEntry(density) { 3.dpEntry().toPx() },
            withEntry(density) { 1.5.dpEntry().toPx() }
        )
    }
    ScrollbarAlphaEffect(alpha) { state.isScrollInProgress }
    return drawWithContent {
        drawContent()
        val max = state.maxValue
        // maxValue is Int.MAX_VALUE before first layout and
        // 0 when everything fits: no thumb in either case.
        if (max <= 0 || max == SharedIntMaxValue) {
            return@drawWithContent
        }
        val viewport = size.height
        if (viewport <= 0f) return@drawWithContent
        // Perf (v10.2.0): convert each dp size once
        // per draw instead of per use; same thumb.
        val minThumb = thumbMetrics[0]
        val inset = thumbMetrics[1]
        val thickness = thumbMetrics[2]
        val corner = thumbMetrics[3]
        val thumbHeight = (viewport * viewport / (viewport + max))
            .coerceInEntry(minEntry(minThumb, viewport), viewport)
        var fraction = state.value.toFloatEntry() / max.toFloatEntry()
        if (reverseScrolling) fraction = 1f - fraction
        val thumbY = (viewport - thumbHeight) *
            fraction.coerceInEntry(0f, 1f)
        drawRoundRect(
            color = color.copy(alpha = alpha.value),
            topLeft = offsetEntry(size.width - inset, thumbY),
            size = Size(thickness, thumbHeight),
            cornerRadius = CornerRadius(corner)
        )
    }
}

/** Bottom-edge thumb for a horizontal [ScrollState] surface. */
@Composable
private fun Modifier.horizontalScrollbar(
    state: ScrollState,
    reverseScrolling: Boolean = false,
): Modifier {
    val color = appOnSurfaceVariantColorEntry()
    val alpha = rememberScrollbarAlphaEntry()
    // Perf (v10.50.0): thumb dp sizes were
    // converted to px on every draw frame;
    // convert once per density instead.
    val density =
        LocalDensity.current
    val thumbMetrics = rememberEntry(density) {
        floatArrayOf(
            withEntry(density) { 28.dpEntry().toPx() },
            withEntry(density) { 4.dpEntry().toPx() },
            withEntry(density) { 3.dpEntry().toPx() },
            withEntry(density) { 1.5.dpEntry().toPx() }
        )
    }
    ScrollbarAlphaEffect(alpha) { state.isScrollInProgress }
    return drawWithContent {
        drawContent()
        val max = state.maxValue
        if (max <= 0 || max == SharedIntMaxValue) {
            return@drawWithContent
        }
        val viewport = size.width
        if (viewport <= 0f) return@drawWithContent
        // Perf (v10.2.0): same once-per-draw dp
        // conversion as the vertical thumb.
        val minThumb = thumbMetrics[0]
        val inset = thumbMetrics[1]
        val thickness = thumbMetrics[2]
        val corner = thumbMetrics[3]
        val thumbWidth = (viewport * viewport / (viewport + max))
            .coerceInEntry(minEntry(minThumb, viewport), viewport)
        var fraction = state.value.toFloatEntry() / max.toFloatEntry()
        if (reverseScrolling) fraction = 1f - fraction
        val thumbX = (viewport - thumbWidth) *
            fraction.coerceInEntry(0f, 1f)
        drawRoundRect(
            color = color.copy(alpha = alpha.value),
            topLeft = offsetEntry(thumbX, size.height - inset),
            size = Size(thumbWidth, thickness),
            cornerRadius = CornerRadius(corner)
        )
    }
}

/**
 * Thumb for a lazy list. Item heights vary (headers, cards,
 * rows), so length/position are estimated from the average
 * visible item size: approximate in the middle, correct at
 * both ends, and absent when everything fits.
 */
@Composable
private fun Modifier.lazyScrollbar(
    state: LazyListState,
    vertical: Boolean,
): Modifier {
    val color = appOnSurfaceVariantColorEntry()
    val alpha = rememberScrollbarAlphaEntry()
    // Perf (v10.50.0): thumb dp sizes were
    // converted to px on every draw frame;
    // convert once per density instead.
    val density =
        LocalDensity.current
    val thumbMetrics = rememberEntry(density) {
        floatArrayOf(
            withEntry(density) { 28.dpEntry().toPx() },
            withEntry(density) { 4.dpEntry().toPx() },
            withEntry(density) { 3.dpEntry().toPx() },
            withEntry(density) { 1.5.dpEntry().toPx() }
        )
    }
    ScrollbarAlphaEffect(alpha) { state.isScrollInProgress }
    return drawWithContent {
        drawContent()
        val info = state.layoutInfo
        val total = info.totalItemsCount
        val visible = info.visibleItemsInfo
        if (total <= 0 || visible.isEmptyEntry()) {
            return@drawWithContent
        }
        val track = if (vertical) size.height else size.width
        if (track <= 0f) return@drawWithContent
        // Perf (v6.66.0): sumOf lambda pass on
        // every scroll draw; add directly.
        var visibleBytes = 0
        for (item in visible) visibleBytes += item.size
        val avgItem = visibleBytes.toFloatEntry() / visible.sizeEntry()
        if (avgItem <= 0f) return@drawWithContent
        val estimatedContent = avgItem * total
        if (estimatedContent <= track) return@drawWithContent
        // Perf (v10.2.0): same once-per-draw dp
        // conversion as the scroll-state thumbs.
        val minThumb = thumbMetrics[0]
        val inset = thumbMetrics[1]
        val thickness = thumbMetrics[2]
        val corner = thumbMetrics[3]
        val thumbLength = (track * track / estimatedContent)
            .coerceInEntry(minEntry(minThumb, track), track)
        val maxFirstIndex = (total - track / avgItem)
            .coerceAtLeastEntry(1f)
        val scrolledItems = state.firstVisibleItemIndex +
            state.firstVisibleItemScrollOffset / avgItem
        val fraction = (scrolledItems / maxFirstIndex)
            .coerceInEntry(0f, 1f)
        val thumbOffset = (track - thumbLength) * fraction
        if (vertical) {
            drawRoundRect(
                color = color.copy(alpha = alpha.value),
                topLeft = offsetEntry(
                    size.width - inset, thumbOffset,
                ),
                size = Size(thickness, thumbLength),
                cornerRadius = CornerRadius(corner)
            )
        } else {
            drawRoundRect(
                color = color.copy(alpha = alpha.value),
                topLeft = offsetEntry(
                    thumbOffset, size.height - inset,
                ),
                size = Size(thumbLength, thickness),
                cornerRadius = CornerRadius(corner)
            )
        }
    }
}

/** [LazyColumn] with the visible scrollbar thumb. */
@Composable
private fun ScrollbarLazyColumn(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListStateEntry(),
    contentPadding: PaddingValues = ZeroContentPadding,
    reverseLayout: Boolean = false,
    verticalArrangement: Arrangement.Vertical =
        if (!reverseLayout) Arrangement.Top
        else Arrangement.Bottom,
    horizontalAlignment: Alignment.Horizontal =
        Alignment.Start,
    flingBehavior: FlingBehavior =
        ScrollableDefaults.flingBehavior(),
    userScrollEnabled: Boolean = true,
    content: LazyListScope.() -> Unit,
) {
    Box(modifier = modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize()
                .lazyScrollbar(state, vertical = true),
            state = state,
            contentPadding = contentPadding,
            reverseLayout = reverseLayout,
            verticalArrangement = verticalArrangement,
            horizontalAlignment = horizontalAlignment,
            flingBehavior = flingBehavior,
            userScrollEnabled = userScrollEnabled,
            content = content
        )
        val showBackToTop by remember(state) {
            derivedStateOf {
                state.firstVisibleItemIndex >= 10
            }
        }
        val backToTopScope = appCoroutineScopeEntry()
        AnimatedVisibility(
            visible = showBackToTop,
            enter = SharedFadeEnter,
            exit = SharedFadeExit,
            modifier = Modifier.align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            SmallFloatingActionButton(
                onClick = {
                    hapticsTickEntry()
                    backToTopScope.launchEntry {
                        state.animateScrollToItem(0)
                    }
                },
            ) {
                AppDescribedIconEntry(
                    IconKeyboardArrowUp,
                    contentDescription = "回到顶部"
                )
            }
        }
    }
}

/** [LazyRow] with the visible scrollbar thumb. */
@Composable
private fun ScrollbarLazyRow(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListStateEntry(),
    contentPadding: PaddingValues = ZeroContentPadding,
    reverseLayout: Boolean = false,
    horizontalArrangement: Arrangement.Horizontal =
        if (!reverseLayout) Arrangement.Start
        else Arrangement.End,
    verticalAlignment: Alignment.Vertical = Alignment.Top,
    flingBehavior: FlingBehavior =
        ScrollableDefaults.flingBehavior(),
    userScrollEnabled: Boolean = true,
    content: LazyListScope.() -> Unit,
) {
    LazyRow(
        modifier = modifier.lazyScrollbar(state, vertical = false),
        state = state,
        contentPadding = contentPadding,
        reverseLayout = reverseLayout,
        horizontalArrangement = horizontalArrangement,
        verticalAlignment = verticalAlignment,
        flingBehavior = flingBehavior,
        userScrollEnabled = userScrollEnabled,
        content = content
    )
}

/**
 * verticalScroll with the visible scrollbar thumb, owning
 * its ScrollState. The thumb modifier must sit outside
 * (before) verticalScroll in the chain, or it would scroll
 * away with the content.
 */
@Composable
private fun Modifier.verticalScrollWithScrollbar(
    enabled: Boolean = true,
    reverseScrolling: Boolean = false,
    flingBehavior: FlingBehavior? = null,
): Modifier {
    // Scroll restore (v7.2.0): saveable, so My root /
    // settings / about / detail columns keep their
    // place on back, tab switch and process restore
    // (lazy lists already did since v6.94.0).
    val state = rememberSaveableScrollState()
    return this
        .verticalScrollbar(state, reverseScrolling)
        .verticalScrollEntry(
            state = state,
            enabled = enabled,
            reverseScrolling = reverseScrolling,
            flingBehavior = flingBehavior
        )
}

/** horizontalScroll with the visible scrollbar thumb. */
@Composable
internal fun Modifier.horizontalScrollWithScrollbar(
    enabled: Boolean = true,
    reverseScrolling: Boolean = false,
    flingBehavior: FlingBehavior? = null,
): Modifier {
    // Scroll restore (v7.2.0): same saveable state
    // as the vertical variant.
    val state = rememberSaveableScrollState()
    return this
        .horizontalScrollbar(state, reverseScrolling)
        .horizontalScrollEntry(
            state = state,
            enabled = enabled,
            reverseScrolling = reverseScrolling,
            flingBehavior = flingBehavior
        )
}

/**
 * Non-clickable info chip (v1.8.0 audit): source/quality/fact
 * labels used to be AssistChips with an empty onClick, so they
 * rippled like buttons but did nothing. A plain Surface says
 * "this is a label" honestly; real actions keep real chips.
 */
@Composable
private fun InfoChip(label: String, icon: ImageVector? = null) {
    // 大换新 (v6.98.0, Play data strip chips).
    Surface(
        shape = appMediumShape(),
        color = appSurfaceContainerColorEntry(),
        contentColor = appOnSurfaceVariantColorEntry(),
        border = appInfoChipBorder(),
    ) {
        AppCenterRowEntry(
            modifier = SharedPaddingH14V9,
            horizontalArrangement = SpacedBy6,
        ) {
            if (icon != null) {
                AppIconEntry(
                    icon,
                    modifier = SharedSize18,
                    tint = appPrimaryColorEntry()
                )
            }
            AppTextEntry(
                label,
                style = appLabelLargeStyleEntry(),
                softWrap = true
            )
        }
    }
}

@Composable
internal fun SourceBadge(app: CatalogApp) {
    // Slim (v4.2.0): no source-name chip (the info card has an
    // official-source row), no external chip (the hero button
    // and license note already say it), no quality-score chip
    // (score narration, same as the v3.9.0 row cleanup).
    // Nothing left = no row and no gap at all.
    // Perf (v10.2.0): same badges in the same order,
    // drawn directly instead of building a list on
    // every recomposition of the detail header.
    val originLabel = when (app.origin) {
        "curated" -> "精选"
        "auto" -> "自动发现"
        else -> null
    }
    // Perf (v10.5.0): pure function of the entry;
    // remember it instead of re-judging on every
    // recomposition of the detail header.
    val stale = rememberEntry(app) { isStaleEntry(app) }
    if (originLabel == null && !stale) return
    // FlowRow, not a horizontal scroll: long labels wrap to the
    // next line instead of hiding off the right edge (v1.8.0).
    AppFlowRowSpaced6(modifier = SharedPaddingTop8Bottom6) {
        if (originLabel != null) InfoChipEntry(originLabel)
        if (stale) InfoChipEntry("久未更新")
    }
}

/**
 * Open a web link without ever crashing the store (device report
 * 2026-12-19: tapping official-site links exited the app).
 * Missing scheme gets https://; anything unopenable is swallowed
 * with a plain toast instead of an ActivityNotFound crash.
 */

private fun Context.safeOpenUrl(rawUrl: String?) {
    val url = rawUrl?.trimEntry().orEmptyEntry()
    if (url.isEmptyEntry()) {
        // External-jump audit (v3.3.0): an empty link used to
        // fail silently; say so plainly instead.
        try {
            toastMakeTextEntry(
                this, "这个链接是空的，已拦下",
                SharedToastLengthShort,
            ).showEntry()
        } catch (_: Exception) {
        }
        return
    }
    // Only http/https ever leaves the store (v2.7.0 audit):
    // intent:/file:/javascript: style links from catalog data
    // must not reach startActivity.
    val lower = url.lowercaseEntry()
    // v2.8.0 audit: also block scheme-without-slashes links
    // (intent:..., file:..., javascript:...), whitespace or
    // control characters inside, and absurdly long URLs —
    // catalog data must never reach startActivity raw.
    val schemeLike = hasSchemePrefixEntry(lower)
    // Perf (v6.66.0): any{} lambda pass; scan
    // directly to the hit. Same verdict.
    var dirty = url.lengthEntry() > 8192
    if (!dirty) {
        for (ch in url) {
            if (ch.isWhitespaceEntry() || ch.isISOControlEntry() ||
                ch == '\\'
            ) {
                dirty = true
                break
            }
        }
    }
    // Hardening (v7.9.0): protocol-relative //host
    // and userinfo (https://github.com@evil.example)
    // disguise the real destination; catalog links
    // never need either, so both are blocked.
    if (!dirty) {
        val afterScheme = when {
            lower.startsWithEntry("https://") ->
                url.substringEntry(8)
            lower.startsWithEntry("http://") ->
                url.substringEntry(7)
            else -> url
        }
        if (afterScheme.startsWithEntry("//")) {
            dirty = true
        } else {
            var authorityEnd = afterScheme.lengthEntry()
            for (i in afterScheme.indicesEntry()) {
                val ch = afterScheme[i]
                if (ch == '/' || ch == '?' || ch == '#') {
                    authorityEnd = i
                    break
                }
            }
            for (i in 0 until authorityEnd) {
                if (afterScheme[i] == '@') {
                    dirty = true
                    break
                }
            }
            // Hardening (v8.4.0): an empty authority
            // (https:///path, https://?x) or one
            // starting with '.'/'-' or containing
            // '..' is not a real host; catalog links
            // never need it, block before ACTION_VIEW.
            if (!dirty && (authorityEnd == 0 ||
                    afterScheme[0] == '.' ||
                    afterScheme[0] == '-' ||
                    afterScheme.containsEntry(".."))
            ) {
                dirty = true
            }
            // Hardening (v8.7.0): the authority must
            // be a plain DNS host plus an optional
            // numeric port. %-encoded hosts,
            // underscores, bracket tricks and junk
            // ports disguise the real destination;
            // catalog links never need them.
            if (!dirty) {
                var seenColon = false
                var portDigits = 0
                var hostEnd = authorityEnd
                for (i in 0 until authorityEnd) {
                    val ch = afterScheme[i]
                    if (ch == ':') {
                        if (seenColon) {
                            dirty = true
                            break
                        }
                        seenColon = true
                        hostEnd = i
                    } else if (seenColon) {
                        if (ch !in '0'..'9') {
                            dirty = true
                            break
                        }
                        portDigits++
                    } else if (ch !in 'a'..'z' &&
                        ch !in 'A'..'Z' &&
                        ch !in '0'..'9' &&
                        ch != '.' && ch != '-'
                    ) {
                        dirty = true
                        break
                    }
                }
                if (!dirty && seenColon &&
                    portDigits == 0
                ) {
                    dirty = true
                }
                if (!dirty && hostEnd > 0 &&
                    (afterScheme[hostEnd - 1] == '.' ||
                        afterScheme[hostEnd - 1] == '-')
                ) {
                    dirty = true
                }
                // Hardening (v9.0.0): port must fit
                // 65535, every label 1..63 chars and
                // not hyphen-edged, host at most 253,
                // and an all-numeric host must be a
                // real dotted quad (4 labels, each
                // <= 255) instead of an IP lookalike
                // browsers reinterpret.
                if (!dirty && seenColon) {
                    var port = 0
                    for (i in hostEnd + 1 until authorityEnd) {
                        port = port * 10 +
                            (afterScheme[i] - '0')
                        if (port > 65535) {
                            dirty = true
                            break
                        }
                    }
                    // Port 0 is never a real web link
                    // (v9.3.0).
                    if (!dirty && port == 0) {
                        dirty = true
                    }
                }
                if (!dirty) {
                    if (hostEnd > 253) dirty = true
                    var labelStart = 0
                    var labels = 0
                    var allNumeric = true
                    var octetOver = false
                    var octet1 = -1
                    var octet2 = -1
                    var lastNumeric = false
                    var i = 0
                    while (!dirty && i <= hostEnd) {
                        if (i == hostEnd ||
                            afterScheme[i] == '.'
                        ) {
                            val len = i - labelStart
                            if (len == 0 || len > 63 ||
                                afterScheme[labelStart] ==
                                '-' ||
                                afterScheme[i - 1] == '-'
                            ) {
                                dirty = true
                            } else {
                                var value = 0
                                var numeric = true
                                for (j in labelStart until i) {
                                    val ch = afterScheme[j]
                                    if (ch in '0'..'9') {
                                        if (value < 10000) {
                                            value = value * 10 +
                                                (ch - '0')
                                        }
                                    } else {
                                        numeric = false
                                    }
                                }
                                lastNumeric = numeric
                                if (numeric && labels == 0) {
                                    octet1 = value
                                } else if (numeric &&
                                    labels == 1
                                ) {
                                    octet2 = value
                                }
                                // Fix (v10.27.0): labels
                                // was incremented before
                                // the octet capture below,
                                // so octet1 never recorded
                                // and the private/reserved
                                // check never fired for
                                // external links. Count
                                // after capturing, exactly
                                // like the download/image
                                // guard in Downloader.kt.
                                labels++
                                if (!numeric) {
                                    allNumeric = false
                                } else if (value > 255 ||
                                    // Leading-zero octet
                                    // (010...) is re-read
                                    // as octal by some
                                    // resolvers (v9.3.0).
                                    (len > 1 &&
                                        afterScheme[labelStart]
                                        == '0')
                                ) {
                                    octetOver = true
                                }
                            }
                            labelStart = i + 1
                        }
                        i++
                    }
                    if (!dirty && allNumeric &&
                        (labels != 4 || octetOver)
                    ) {
                        dirty = true
                    }
                    // Hardening (v9.3.0): a single-label
                    // host (localhost-style intranet
                    // name) is never an official link;
                    // catalog links are real domains.
                    if (!dirty && labels < 2) {
                        dirty = true
                    }
                    // Hardening (v9.6.0): a private or
                    // reserved IPv4 (LAN / loopback /
                    // link-local / CGNAT / multicast)
                    // and a numeric top-level label
                    // (example.123 lookalike) are never
                    // official links either.
                    if (!dirty && allNumeric &&
                        labels == 4 &&
                        (octet1 == 0 || octet1 == 10 ||
                            octet1 == 127 ||
                            (octet1 == 172 &&
                                octet2 in 16..31) ||
                            (octet1 == 192 &&
                                octet2 == 168) ||
                            (octet1 == 192 &&
                                octet2 == 0) ||
                            (octet1 == 169 &&
                                octet2 == 254) ||
                            (octet1 == 100 &&
                                octet2 in 64..127) ||
                            (octet1 == 198 &&
                                octet2 in 18..19) ||
                            octet1 >= 224)
                    ) {
                        dirty = true
                    }
                    // Hardening (v10.27.0): intranet
                    // suffixes are never official
                    // links either; same list the
                    // download/image guard applies.
                    if (!dirty && hostEnd > 0) {
                        val hostLower = afterScheme
                            .substringEntry(0, hostEnd)
                            .lowercaseEntry()
                        if (hostLower.endsWithEntry(
                                ".local",
                            ) ||
                            hostLower.endsWithEntry(
                                ".internal",
                            ) ||
                            hostLower.endsWithEntry(
                                ".home.arpa"
                            )
                        ) {
                            dirty = true
                        }
                    }
                    if (!dirty && !allNumeric &&
                        lastNumeric
                    ) {
                        dirty = true
                    }
                }
            }
        }
    }
    if (dirty || (schemeLike &&
        !lower.startsWithEntry("https://") &&
        !lower.startsWithEntry("http://"))
    ) {
        try {
            toastMakeTextEntry(
                this, "这个链接不是普通网页链接，已拦下",
                SharedToastLengthShort,
            ).showEntry()
        } catch (_: Exception) {
        }
        return
    }
    val normalized = when {
        lower.startsWithEntry("https://") ||
            lower.startsWithEntry("http://") -> url
        else -> "https://$url"
    }
    try {
        // custom-tabs (v10.547.0): the same
        // validated link now asks the browser
        // for an in-store tab (close button,
        // page title, share item, url bar
        // hides while reading, toolbar in the
        // store's black/white by night mode)
        // instead of jumping out to a full
        // browser page. Browsers without
        // Custom Tabs ignore the extras and
        // open the link exactly as before.
        val viewIntent = intentEntry(
            SharedIntentActionView,
            uriParseEntry(normalized),
        )
        val sessionBundle = android.os.Bundle()
        sessionBundle.putBinder(
            "android.support.customtabs.extra.SESSION",
            null,
        )
        viewIntent.putExtras(sessionBundle)
        viewIntent.putExtra(
            "android.support.customtabs.extra" +
                ".TITLE_VISIBILITY",
            1,
        )
        viewIntent.putExtra(
            "androidx.browser.customtabs.extra" +
                ".SHARE_STATE",
            1,
        )
        viewIntent.putExtra(
            "android.support.customtabs.extra" +
                ".ENABLE_URLBAR_HIDING",
            true,
        )
        viewIntent.putExtra(
            "androidx.browser.customtabs.extra" +
                ".COLOR_SCHEME",
            0,
        )
        val nightMode =
            resources.configuration.uiMode and
                android.content.res.Configuration
                    .UI_MODE_NIGHT_MASK ==
                android.content.res.Configuration
                    .UI_MODE_NIGHT_YES
        viewIntent.putExtra(
            "android.support.customtabs.extra" +
                ".TOOLBAR_COLOR",
            if (nightMode) {
                android.graphics.Color.BLACK
            } else {
                android.graphics.Color.WHITE
            },
        )
        // Pin the package only when the user's
        // own default browser offers a Custom
        // Tabs service: never override the
        // default browser choice, never fail
        // the open over this check.
        try {
            val defaultPackage = packageManager
                .resolveActivity(
                    viewIntent,
                    android.content.pm.PackageManager
                        .MATCH_DEFAULT_ONLY,
                )?.activityInfo?.packageName
            if (defaultPackage != null) {
                val services = packageManager
                    .queryIntentServices(
                        intentEntry(
                            "android.support.customtabs" +
                                ".action.CustomTabsService",
                        ),
                        0,
                    )
                for (service in services) {
                    if (service.serviceInfo
                            ?.packageName ==
                        defaultPackage
                    ) {
                        viewIntent.setPackage(
                            defaultPackage
                        )
                        break
                    }
                }
            }
        } catch (_: Exception) {
        }
        if (this !is Activity) {
            viewIntent.addFlags(
                SharedIntentFlagNewTask
            )
        }
        startActivity(viewIntent)
    } catch (_: Exception) {
        try {
            toastMakeTextEntry(
                this, "打不开这个链接，可能没有浏览器可用",
                SharedToastLengthShort,
            ).showEntry()
        } catch (_: Exception) {
        }
    }
}

/**
 * Guarded startActivity (v2.3.0 family audit): every share /
 * export / chooser jump goes through here so a missing handler
 * app shows a plain toast instead of exiting the store.
 */
private fun Context.safeStartActivity(
    intent: Intent,
    failMessage: String = "打不开这个操作，可能没有可用的应用",
) {
    // Fail-safe (v10.9.0): a share text past the
    // system's cross-process ceiling used to fail
    // the whole startActivity and report only the
    // generic cannot-open copy. Unwrap the chooser
    // and say the real reason instead; the text is
    // never silently truncated. Normal shares are
    // far below this and pass through untouched.
    try {
        @Suppress("DEPRECATION")
        val target = intent.getParcelableExtra(
            Intent.EXTRA_INTENT,
        ) as? Intent ?: intent
        val shareText = target.getStringExtraEntry(
            SharedIntentExtraText
        )
        // Subject cap (v10.30.0): the subject
        // rides the same cross-process channel
        // as the text; an oversized subject
        // failed the whole share with only the
        // generic copy. Same ceiling, same
        // plain words, never truncated.
        val shareSubject = target.getStringExtraEntry(
            SharedIntentExtraSubject
        )
        if ((shareText != null &&
                shareText.lengthEntry() > 400_000) ||
            (shareSubject != null &&
                shareSubject.lengthEntry() > 400_000)
        ) {
            toastMakeTextEntry(
                this,
                "内容太长，分享发不出去，改用复制或导出文件",
                Toast.LENGTH_LONG,
            ).showEntry()
            return
        }
    } catch (_: Exception) {
        // A malformed extra must not block the action;
        // the guarded start below still runs.
    }
    try {
        if (this !is Activity) {
            intent.addFlagsEntry(
                SharedIntentFlagNewTask
            )
        }
        startActivity(intent)
    } catch (_: Exception) {
        try {
            toastMakeTextEntry(
                this, failMessage,
                SharedToastLengthShort,
            ).showEntry()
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
private inline fun uninstallIntentOrNull(
    packageName: String,
): Intent? =
    if (com.tuxunopen.android.data.isValidPackageName(packageName)) {
        intentEntry(
            Intent.ACTION_DELETE,
            uriParseEntry("package:$packageName")
        )
    } else {
        null
    }

/**
 * System app-info page for an installed app
 * (detail-app-settings, v10.309.0): same validated
 * package name and guarded start as uninstall, so
 * catalog data never reaches Uri.parse raw and a
 * missing settings page says so plainly instead of
 * exiting the store. Plain leaf function, no cycle.
 */
internal fun openAppSettings(
    context: Context,
    packageName: String,
) {
    if (!com.tuxunopen.android.data
            .isValidPackageName(packageName)
    ) {
        toastMakeTextEntry(
            context,
            "这个 App 记录的包名不对，" +
                "调不起应用设置，可以去系统" +
                "设置里手动找。",
            SharedToastLengthShort,
        ).showEntry()
        return
    }
    context.safeStartActivityEntry(
        intentEntry(
            "android.settings." +
                "APPLICATION_DETAILS_SETTINGS",
            uriParseEntry("package:$packageName")
        ),
        "调不起系统应用设置，" +
            "可以去系统设置里手动找。"
    )
}

/**
 * Guarded clipboard copy (v3.4.0 external audit): copying
 * used to assume success silently; now it says 已复制, or
 * plainly that the copy failed, and never crashes.
 */
internal inline fun Context.safeCopyText(
    clipboard: ClipboardManager,
    text: String,
    doneMessage: String = "已复制",
) {
    // Fail-safe (v10.24.0): same ceiling and
    // wording as the share guard; a huge export
    // used to hit the clipboard binder limit and
    // report only a vague copy failure. The text
    // is never silently truncated.
    if (text.lengthEntry() > 400_000) {
        try {
            toastMakeTextEntry(
                this,
                "内容太长，复制发不出去，改用导出文件",
                Toast.LENGTH_LONG,
            ).showEntry()
        } catch (_: Exception) {
        }
        return
    }
    try {
        clipboard.setText(
            AnnotatedString(text)
        )
        toastMakeTextEntry(
            this, doneMessage,
            SharedToastLengthShort,
        ).showEntry()
    } catch (_: Exception) {
        try {
            toastMakeTextEntry(
                this, "复制失败，请长按手动复制",
                SharedToastLengthShort,
            ).showEntry()
        } catch (_: Exception) {
        }
    }
}

/**
 * Guarded copy without a toast (v10.6.0): export
 * buttons already show their own note line, so
 * they need the success/failure answer instead.
 * A huge export can hit the clipboard binder
 * limit; that used to crash the button handler
 * outright after already claiming success.
 */
private inline fun tryCopyText(
    clipboard: ClipboardManager,
    text: String,
): Boolean {
    // v10.24.0: same clipboard ceiling as
    // safeCopyText; answer false up front
    // instead of throwing at the binder limit.
    if (text.lengthEntry() > 400_000) return false
    return try {
        clipboard.setText(
            AnnotatedString(text)
        )
        true
    } catch (_: Exception) {
        false
    }
}

/**
 * The one real action button used in lists and detail.
 * States: 安装 / 更新 / 打开 / 下载中% / 校验中 / 待安装 / 重试.
 */
@Composable
private fun InstallButton(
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
        val context = appContextEntry()
        // external-open-installed
        // (v10.470.0): already
        // installed external apps
        // get an open button next
        // to the official jump,
        // same row shape as the
        // in-store update row.
        // Opening is local, so it
        // stays live in offline
        // mode; the jump does not.
        val externalUpdate =
            installed != null &&
                hasUpdateEntry(app, installed)
        if (installed == null) {
            if (SettingsStore.offlineModeEnabled(context)) {
                // Offline mode (v1.2.0): do not jump out to the
                // browser either; say why the button is inert.
                AppOutlinedButtonEntry(
                    onClick = {},
                    enabled = false,
                    modifier = modifier, borderEnabled = false,
                ) {
                    AppIconEntry(IconOpenInNew)
                    SpacerW8Entry()
                    AppTextEntry("离线模式开着")
                }
                return
            }
            AppOutlinedButtonEntry(
                onClick = {
                    context.safeOpenUrlEntry(
                        app.sourceUrl
                            ?: app.sourceRepo?.letEntry { "https://github.com/$it" }
                    )
                },
                modifier = modifier,
            ) {
                AppIconEntry(IconOpenInNew)
                SpacerW8Entry()
                AppTextEntry("前往官方 GitHub")
            }
            return
        }
        AppRowSpaced8(
            modifier = modifier,
        ) {
            if (SettingsStore.offlineModeEnabled(context)) {
                AppOutlinedButtonEntry(
                    onClick = {},
                    enabled = false,
                    modifier = sharedWeightEntry(1f),
                    borderEnabled = false,
                ) {
                    AppIconEntry(IconOpenInNew)
                    SpacerW8Entry()
                    AppTextEntry("离线模式开着")
                }
            } else {
                AppOutlinedButtonEntry(
                    onClick = {
                        context.safeOpenUrlEntry(
                            app.sourceUrl
                                ?: app.sourceRepo?.letEntry { "https://github.com/$it" }
                        )
                    },
                    modifier = sharedWeightEntry(1f),
                ) {
                    AppIconEntry(IconOpenInNew)
                    SpacerW8Entry()
                    AppTextEntry("前往官方 GitHub")
                }
            }
            AppOutlinedButtonEntry(
                onClick = onOpen,
                modifier = sharedWeightEntry(1f),
            ) {
                AppIconEntry(IconOpenInNew)
                SpacerW8Entry()
                AppTextEntry(
                    externalOpenButtonText(
                        externalUpdate,
                    )
                )
            }
        }
        return
    }
    val update = installed != null && hasUpdateEntry(app, installed)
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
    AnimatedContentEntry(targetState = kind, label = "install-button", transitionSpec = { SharedFadeEnter togetherWith SharedFadeExit using null }) {
        when (val state = download) {
            is DownloadState.Downloading -> {
                AppColumnEntry(modifier) {
                    AppButtonEntry(
                        onClick = onCancel,
                    ) {
                        AppLoading18()
                        SpacerW8Entry()
                        AppTextEntry(
                            "下载中 ${state.percent}% · 点按取消" +
                                if (state.bytesPerSecond > 0) {
                                    " · ${formatSizeEntry(state.bytesPerSecond)}" + "/s"
                                } else {
                                    ""
                                }
                        )
                    }
                    SpacerH6Entry()
                    AppLinearProgressEntry(
                        progress = { state.percent / 100f },
                        modifier = sharedThenClipEntry(SharedFillMaxWidthHeight6, appExtraSmallShapeEntry())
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
                        SpacerH4Entry()
                        AppTextEntry(
                            text = retryNote,
                            style = sharedTextStyleEntry(8, SharedFontWeightSemiBold),
                            color = appPrimaryColorEntry()
                        )
                    }
                }
            }
            DownloadState.Queued -> {
                AppButtonEntry(
                    onClick = onCancel,
                    modifier = modifier,
                ) {
                    AppLoading18()
                    SpacerW8Entry()
                    AppTextEntry("排队中 · 点按取消")
                }
            }
            DownloadState.Verifying -> {
                AppButtonEntry(
                    onClick = {},
                    enabled = false,
                    modifier = modifier,
                ) {
                    AppLoading18()
                    SpacerW8Entry()
                    AppTextEntry("校验中")
                }
            }
            is DownloadState.ReadyToInstall -> {
                AppButtonEntry(
                    onClick = onInstall,
                    modifier = modifier,
                ) {
                    AppIconEntry(IconCheckCircle)
                    SpacerW8Entry()
                    AppTextEntry("待安装，点这里装")
                }
            }
            is DownloadState.Failed -> {
                AppOutlinedButtonEntry(
                    onClick = onDownload,
                    modifier = modifier,
                ) {
                    AppIconEntry(IconRefresh)
                    SpacerW8Entry()
                    AppTextEntry("重试")
                }
            }
            DownloadState.Idle -> {
                when {
                    installed == null -> AppButtonEntry(
                        onClick = onDownload,
                        modifier = modifier,
                    ) {
                        AppIconEntry(IconDownload)
                        SpacerW8Entry()
                        AppTextEntry("安装")
                    }
                    update -> AppRowSpaced8(
                        modifier = modifier,
                    ) {
                        // update-open-installed
                        // (v10.304.0)
                        AppButtonEntry(
                            onClick = onDownload,
                            modifier = sharedWeightEntry(1f),
                        ) {
                            AppIconEntry(IconSystemUpdate)
                            SpacerW8Entry()
                            AppTextEntry("更新")
                        }
                        AppOutlinedButtonEntry(
                            onClick = onOpen,
                            modifier = sharedWeightEntry(1f),
                        ) {
                            AppIconEntry(IconOpenInNew)
                            SpacerW8Entry()
                            AppTextEntry("打开已装的")
                        }
                    }
                    else -> AppOutlinedButtonEntry(
                        onClick = onOpen,
                        modifier = modifier,
                    ) {
                        AppIconEntry(IconOpenInNew)
                        SpacerW8Entry()
                        AppTextEntry("打开")
                    }
                }
            }
        }
    }
}

// release-notes-styled (v10.553.0): render
// an app's release notes the way the author
// wrote them instead of washing the markdown
// flat. The plain text produced is the same
// text cleanReleaseNotes has always shown
// (same 60-line cap, blank lines skipped,
// bullets as a middle dot, link text kept);
// headings and **bold** come out bold, `code`
// monospace, and [text](url) becomes a real
// link only for plain http/https addresses,
// opened through the same validated
// safeOpenUrl road as every other link in
// the store. Anything else (mailto, relative
// paths, anchors) stays plain text, exactly
// as before. Read-aloud keeps speaking the
// plain cleaned text, never the symbols.
private fun styledReleaseNotes(
    raw: String,
    linkColor: Color,
    onLink: (String) -> Unit,
): AnnotatedString {
    val builder = AnnotatedString.Builder()
    var kept = 0
    for (rawLine in raw.lines()) {
        if (kept >= 60) break
        var line = rawLine.trim()
        val heading = line.startsWith('#')
        if (heading) {
            line = line.removePrefix("##")
                .removePrefix('#').trim()
        }
        if (line.isEmpty()) continue
        val lineBuilder = AnnotatedString.Builder()
        var rest = line
        if (rest.length >= 2 &&
            (rest[0] == '-' || rest[0] == '*') &&
            (rest[1] == ' ' || rest[1] == '\t')
        ) {
            lineBuilder.append("· ")
            rest = rest.substring(1).trimStart()
        } else if (rest.length >= 4 &&
            rest.startsWith("**") &&
            (rest[2] == '-' || rest[2] == '*') &&
            (rest[3] == ' ' || rest[3] == '\t')
        ) {
            // "**- Title:** ..." washed flat
            // to a bullet line before, so it
            // stays one, with the bold kept.
            lineBuilder.append("· ")
            rest = "**" + rest.substring(3).trimStart()
        }
        appendStyledNotesInline(
            lineBuilder, rest, linkColor, onLink,
        )
        val builtLine = lineBuilder.toAnnotatedString()
        if (builtLine.text.isBlank()) continue
        if (kept > 0) builder.append('\n')
        val lineStart = builder.length
        builder.append(builtLine)
        if (heading) {
            builder.addStyle(
                SpanStyle(fontWeight = FontWeight.Bold),
                lineStart,
                builder.length,
            )
        }
        kept++
    }
    return builder.toAnnotatedString()
}

private fun appendStyledNotesInline(
    builder: AnnotatedString.Builder,
    line: String,
    linkColor: Color,
    onLink: (String) -> Unit,
) {
    var index = 0
    var bold = false
    var code = false
    while (index < line.length) {
        when {
            line.startsWith("**", index) -> {
                bold = !bold
                index += 2
            }
            line[index] == '`' -> {
                code = !code
                index++
            }
            line[index] == '[' -> {
                val mid = line.indexOf("](", index + 1)
                val close = if (mid < 0) {
                    -1
                } else {
                    line.indexOf(')', mid + 2)
                }
                if (mid < 0 || close < 0) {
                    appendStyledNotesChar(
                        builder, line[index], bold, code,
                    )
                    index++
                } else {
                    val label = line
                        .substring(index + 1, mid)
                        .replace("**", "")
                        .replace("`", "")
                    val url = line
                        .substring(mid + 2, close)
                        .trim()
                    val shown = if (label.isEmpty()) {
                        url
                    } else {
                        label
                    }
                    val lower = url.lowercase()
                    if ((lower.startsWith("https://") ||
                            lower.startsWith("http://")) &&
                        !url.contains(' ')
                    ) {
                        builder.pushLink(
                            LinkAnnotation.Clickable(
                                tag = url,
                                styles = TextLinkStyles(
                                    style = SpanStyle(
                                        color = linkColor,
                                        textDecoration =
                                            TextDecoration
                                                .Underline,
                                    ),
                                ),
                                linkInteractionListener = {
                                    onLink(url)
                                },
                            )
                        )
                        builder.append(shown)
                        builder.pop()
                    } else {
                        builder.append(shown)
                    }
                    index = close + 1
                }
            }
            else -> {
                appendStyledNotesChar(
                    builder, line[index], bold, code,
                )
                index++
            }
        }
    }
}

private fun appendStyledNotesChar(
    builder: AnnotatedString.Builder,
    char: Char,
    bold: Boolean,
    code: Boolean,
) {
    val start = builder.length
    builder.append(char)
    if (bold || code) {
        builder.addStyle(
            SpanStyle(
                fontWeight = if (bold) {
                    FontWeight.Bold
                } else {
                    null
                },
                fontFamily = if (code) {
                    FontFamily.Monospace
                } else {
                    null
                },
            ),
            start,
            builder.length,
        )
    }
}

@Composable
internal fun rememberStyledReleaseNotesEntry(
    raw: String,
): AnnotatedString {
    val context = appContextEntry()
    val linkColor = appPrimaryColorEntry()
    return rememberEntry(raw, linkColor) {
        styledReleaseNotes(raw, linkColor) { url ->
            context.safeOpenUrlEntry(url)
        }
    }
}

internal fun styledNotesCutEntry(
    styled: AnnotatedString,
    maxChars: Int,
): AnnotatedString =
    styled.subSequence(0, maxChars) +
        AnnotatedString("…")

// search-highlight (v10.548.0): mark every
// literal occurrence of each query word in
// [text]. An empty query returns the plain
// text with no spans, so non-search rows
// render exactly as before.
private fun highlightedSearchText(
    text: String,
    query: String,
    foreground: Color,
    background: Color,
): AnnotatedString {
    val trimmed = query.trim()
    if (trimmed.isEmpty() || text.isEmpty()) {
        return AnnotatedString(text)
    }
    val builder = AnnotatedString.Builder(text)
    val style = SpanStyle(
        color = foreground,
        background = background,
        fontWeight = FontWeight.Bold,
    )
    for (word in trimmed.split(Regex("\\s+"))) {
        if (word.isEmpty()) continue
        var from = 0
        var marked = 0
        while (marked < 20) {
            val at = text.indexOf(word, from, ignoreCase = true)
            if (at < 0) break
            builder.addStyle(style, at, at + word.length)
            from = at + word.length
            marked++
        }
    }
    return builder.toAnnotatedString()
}

/** One catalog row: icon, name, one-line intro, version + size, action. */
@Composable
internal fun AppRow(
    app: CatalogApp,
    installed: InstalledInfo?,
    download: DownloadState,
    favorite: Boolean = false,
    pinned: Boolean = false,
    compareSelected: Boolean = false,
    onToggleCompare: (() -> Unit)? = null,
    // recent-remove-one (v10.274.0): only the home
    // recently-viewed rows pass this; null elsewhere.
    onRemove: (() -> Unit)? = null,
    // row-favorite-toggle (v10.441.0):
    // null keeps the row as before.
    onToggleFavorite: (() -> Unit)? = null,
    // search-highlight (v10.548.0): only
    // the search results pass the current
    // query; empty keeps the row as before.
    highlightQuery: String = "",
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpen: () -> Unit,
    onCancel: () -> Unit = {},
) {
    // Perf (v6.30.0): stale was judged twice per row and
    // the meta line re-formatted on every recomposition
    // (download progress recomposes rows often). Both are
    // pure functions of the catalog entry; compute once.
    val stale = rememberEntry(app) { isStaleEntry(app) }
    // row-stars (v10.473.0): the
    // settings switch hides only
    // this row's star tail; the
    // same local pref the
    // settings page writes.
    val rowContext = appContextEntry()
    val showRowStars =
        V12Prefs.showRowStars(rowContext)
    // mouse-context-menu (v10.544.0):
    // a mouse right-click on the row
    // opens the same actions the row
    // tail buttons carry, plus copy
    // name/package. Keyed by app id
    // so a recycled row never shows
    // another app's menu.
    var contextMenuOpen by rememberEntry(app.id) {
        mutableStateEntry(false)
    }
    val rowClipboard = appClipboardManagerEntry()
    // search-highlight (v10.548.0): the
    // matched words in the name and intro
    // carry a primary-container background
    // so it is obvious why this row is in
    // the results. Fuzzy hits (pinyin
    // initials, typos) have no literal text
    // to mark and stay unmarked, never
    // faked. Text itself is unchanged.
    val highlightBackground =
        appPrimaryContainerColorEntry()
    val highlightForeground =
        appOnPrimaryContainerColorEntry()
    val highlightedName =
        rememberEntry(
            app,
            highlightQuery,
            highlightBackground,
            highlightForeground,
        ) {
            highlightedSearchText(
                app.name,
                highlightQuery,
                highlightForeground,
                highlightBackground,
            )
        }
    val highlightedIntro =
        rememberEntry(
            app,
            highlightQuery,
            highlightBackground,
            highlightForeground,
        ) {
            highlightedSearchText(
                app.intro,
                highlightQuery,
                highlightForeground,
                highlightBackground,
            )
        }
    val metaLine = rememberEntry(app, showRowStars) {
        if (app.isExternal) {
            // External-only: no in-store package, so no
            // size to show (was a meaningless 0 B). Say
            // where the download lives.
            "${app.versionName} · " +
                formatAgeEntry(app.publishedAt) +
                (if (showRowStars) {
                    app.stars?.letEntry {
                        " · ★ ${formatStarsEntry(it)}"
                    } ?: ""
                } else {
                    ""
                })
        } else {
            "${app.versionName} · " +
                "${formatSizeEntry(app.apkSize)} · " +
                formatAgeEntry(app.publishedAt) +
                (if (showRowStars) {
                    app.stars?.letEntry {
                        " · ★ ${formatStarsEntry(it)}"
                    } ?: ""
                } else {
                    ""
                })
        }
    }
    // swipe-row-actions (v10.546.0):
    // right-swipe favorites, left-swipe
    // compares, through the same callbacks
    // as the row tail buttons. Rows with
    // neither callback skip the swipe layer
    // entirely and look exactly as before;
    // the caller's modifier (animateItem
    // and friends) stays on the outermost
    // element either way.
    val rowSwipeEnabled =
        onToggleFavorite != null ||
            onToggleCompare != null
    val rowOuterModifier =
        if (modifier === Modifier) {
            SharedFillMaxWidth
        } else {
            modifier.thenEntry(SharedFillMaxWidth)
        }
    // talkback-row-actions (v10.550.0):
    // screen-reader custom actions on
    // the row itself, the same set and
    // the same callbacks as the mouse
    // right-click menu below, so a
    // TalkBack user focusing one row
    // can favorite, compare, remove
    // from recently-viewed, or copy the
    // name/package from the actions
    // menu instead of hunting the row
    // tail buttons one focus stop at a
    // time. Labels follow the current
    // state exactly like the menu and
    // the tail buttons. No download
    // action: external rows stay
    // external here too. Rows without
    // a callback never claim its
    // action, and a blank package name
    // claims no copy action.
    val rowActions =
        ArrayList<CustomAccessibilityAction>()
    if (onToggleFavorite != null) {
        rowActions.add(
            CustomAccessibilityAction(
                if (favorite) {
                    "取消收藏"
                } else {
                    "收藏"
                }
            ) {
                onToggleFavorite()
                true
            }
        )
    }
    if (onToggleCompare != null) {
        rowActions.add(
            CustomAccessibilityAction(
                if (compareSelected) {
                    "移出对比"
                } else {
                    "加入对比"
                }
            ) {
                onToggleCompare()
                true
            }
        )
    }
    if (onRemove != null) {
        rowActions.add(
            CustomAccessibilityAction(
                "移出最近看过"
            ) {
                onRemove()
                true
            }
        )
    }
    rowActions.add(
        CustomAccessibilityAction("复制应用名") {
            rowContext.safeCopyText(
                rowClipboard,
                app.name,
                "已复制应用名",
            )
            true
        }
    )
    if (app.packageName.isNotBlankEntry()) {
        rowActions.add(
            CustomAccessibilityAction("复制包名") {
                rowContext.safeCopyText(
                    rowClipboard,
                    app.packageName,
                    "已复制包名",
                )
                true
            }
        )
    }
    AppRowSwipeBox(
        favorite = favorite,
        compareSelected = compareSelected,
        onToggleFavorite = onToggleFavorite,
        onToggleCompare = onToggleCompare,
        modifier = rowOuterModifier,
    ) {
    // 大换新第二波 (v6.90.0): extraLarge shape and a
    // step-up container for every catalog list.
    AppCardEntry(
        onClick = onClick,
        modifier = (if (rowSwipeEnabled) {
            SharedFillMaxWidth
        } else {
            rowOuterModifier
        }).thenEntry(
            Modifier.pointerInput(app.id) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type ==
                            PointerEventType.Press &&
                            event.buttons
                                .isSecondaryPressed
                        ) {
                            for (change in
                                event.changes) {
                                change.consume()
                            }
                            contextMenuOpen = true
                        }
                    }
                }
            }
        ).thenEntry(
            Modifier.semanticsEntry {
                customActions = rowActions
            }
        ),
        shape = appExtraLargeShapeEntry(),
        containerColor = appSurfaceContainerColorEntry(),
    ) {
        // Button sits BELOW the text (device screenshot
        // 2026-12-19): a wide "前往官方 GitHub" button in the
        // same Row squeezed the text column into a narrow
        // vertical strip, one character per line.
        AppColumnFillMaxWidthPadding16 {
        AppCenterRowEntry(
            modifier = SharedFillMaxWidth,
        ) {
            AppIconEntry(app, size = 56)
            SpacerW16Entry()
            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                // Name owns its line; badges wrap below in a
                // FlowRow (v2.3.0 family audit). Badges sharing
                // the name Row squeezed long names and clipped
                // the quality badge on device.
                AppTitleBoldTextEntry(
                    text = highlightedName,
                    maxLines = 2,
                    overflow = SharedOverflowEllipsis
                )
                if (pinned || stale || favorite) {
                    SpacerH4Entry()
                    AppFlowRowSpaced6V4 {
                        if (pinned) {
                            BadgeEntry(
                                containerColor = appPrimaryContainerColorEntry(),
                                contentColor = appOnPrimaryContainerColorEntry(),
                            ) { AppTextEntry("精选") }
                        }
                        if (stale) {
                            // Perf (v10.5.0): the row
                            // already remembered this
                            // verdict; the old badge
                            // re-judged it (time-zone
                            // read included) on every
                            // recomposition. Same badge.
                            BadgeEntry(
                                containerColor = appErrorContainerColorEntry(),
                                contentColor = appOnErrorContainerColorEntry(),
                            ) { AppTextEntry("久未更新") }
                        }
                        if (favorite) {
                            AppDescribedIconEntry(
                                IconFavorite,
                                contentDescription = "已收藏",
                                tint = appErrorColorEntry(),
                                modifier = SharedSize16
                            )
                        }
                    }
                }
                if (app.intro.isNotBlankEntry()) {
                    AppBodyTextEntry(
                        text = highlightedIntro,
                        color = appOnSurfaceVariantColorEntry(),
                        maxLines = 2,
                        overflow = SharedOverflowEllipsis
                    )
                    SpacerH4Entry()
                }
                AppTextEntry(
                    text = metaLine,
                    style = appLabelMediumStyleEntry(),
                    color = appOnSurfaceVariantColorEntry(),
                    maxLines = 1,
                    overflow = SharedOverflowEllipsis
                )
                if (download is DownloadState.Failed) {
                    SpacerH4Entry()
                    AppCenterRowEntry() {
                        AppIconEntry(
                            IconErrorOutline,
                            tint = appErrorColorEntry(),
                            modifier = SharedSize16
                        )
                        SpacerW4Entry()
                        AppSmallTextEntry(
                            text = download.reason,
                            color = appErrorColorEntry(),
                            modifier = sharedWeightEntry(1f)
                        )
                    }
                }
            }
            if (onToggleFavorite != null ||
                onToggleCompare != null || onRemove != null) {
              AppColumnEntry(modifier = Modifier) {
              if (onToggleFavorite != null) {
                // row-favorite-toggle
                // (v10.441.0): same switch
                // as detail; filled red
                // when favorited, outline
                // when not. The button
                // eats its own tap, the
                // row still opens detail.
                AppIconButtonEntry( onClick = onToggleFavorite) {
                    AppDescribedIconEntry(
                        if (favorite) {
                            IconFavorite
                        } else {
                            IconFavoriteBorder
                        },
                        contentDescription = if (favorite) {
                            "取消收藏 ${app.name}"
                        } else {
                            "收藏 ${app.name}"
                        },
                        tint = if (favorite) {
                            appErrorColorEntry()
                        } else {
                            appOnSurfaceVariantColorEntry()
                        },
                        modifier = SharedSize22
                    )
                }
              }
              if (onToggleCompare != null) {
                AppIconButtonEntry( onClick = onToggleCompare) {
                    AppDescribedIconEntry(
                        IconCompareArrows,
                        contentDescription = if (compareSelected) {
                            "把 ${app.name} 移出对比"
                        } else {
                            "把 ${app.name} 加入对比"
                        },
                        tint = if (compareSelected) {
                            appPrimaryColorEntry()
                        } else {
                            appOnSurfaceVariantColorEntry()
                        },
                        modifier = SharedSize22
                            .backgroundEntry(
                                if (compareSelected) {
                                    appPrimaryContainerColorEntry()
                                } else {
                                    appSurfaceContainerHighColorEntry()
                                },
                                appSmallShapeEntry()
                            )
                            .thenEntry(SharedPadding2)
                    )
                }
              }
              if (onRemove != null) {
                AppIconButtonEntry( onClick = onRemove) {
                    AppDescribedIconEntry(
                        IconClose,
                        contentDescription = "把 ${app.name} 移出最近看过",
                        tint = appOnSurfaceVariantColorEntry(),
                        modifier = SharedSize22
                    )
                }
              }
              }
            }
        }
            SpacerH12Entry()
            InstallButtonEntry(
                app,
                installed,
                download,
                onDownload,
                onInstall = onInstall,
                onOpen = onOpen,
                onCancel = onCancel,
                modifier = SharedFillMaxWidth
            )
            // mouse-context-menu
            // (v10.544.0): official
            // Material 3 menu, same
            // callbacks as the row tail
            // buttons; no download item,
            // so external rows stay
            // external here too.
            DropdownMenu(
                expanded = contextMenuOpen,
                onDismissRequest = {
                    contextMenuOpen = false
                },
            ) {
                DropdownMenuItem(
                    text = {
                        AppPlainTextEntry("打开详情")
                    },
                    onClick = {
                        contextMenuOpen = false
                        onClick()
                    },
                )
                if (onToggleFavorite != null) {
                    DropdownMenuItem(
                        text = {
                            AppPlainTextEntry(
                                if (favorite) {
                                    "取消收藏"
                                } else {
                                    "收藏"
                                }
                            )
                        },
                        onClick = {
                            contextMenuOpen = false
                            onToggleFavorite()
                        },
                    )
                }
                if (onToggleCompare != null) {
                    DropdownMenuItem(
                        text = {
                            AppPlainTextEntry(
                                if (compareSelected) {
                                    "移出对比"
                                } else {
                                    "加入对比"
                                }
                            )
                        },
                        onClick = {
                            contextMenuOpen = false
                            onToggleCompare()
                        },
                    )
                }
                if (onRemove != null) {
                    DropdownMenuItem(
                        text = {
                            AppPlainTextEntry(
                                "移出最近看过"
                            )
                        },
                        onClick = {
                            contextMenuOpen = false
                            onRemove()
                        },
                    )
                }
                DropdownMenuItem(
                    text = {
                        AppPlainTextEntry("复制应用名")
                    },
                    onClick = {
                        contextMenuOpen = false
                        rowContext.safeCopyText(
                            rowClipboard,
                            app.name,
                            "已复制应用名",
                        )
                    },
                )
                if (app.packageName.isNotBlankEntry()) {
                    DropdownMenuItem(
                        text = {
                            AppPlainTextEntry("复制包名")
                        },
                        onClick = {
                            contextMenuOpen = false
                            rowContext.safeCopyText(
                                rowClipboard,
                                app.packageName,
                                "已复制包名",
                            )
                        },
                    )
                }
            }
        }
    }
    }
}

// swipe-row-actions (v10.546.0): official
// Material 3 SwipeToDismissBox around one
// catalog row. Passing the threshold and
// letting go runs the same toggle the row
// tail button runs, then the row settles
// back (confirmValueChange returns false:
// nothing is dismissed or deleted). A
// direction whose callback is null is not
// enabled, and with neither callback the
// content renders bare, no swipe layer.
@Composable
private fun AppRowSwipeBox(
    favorite: Boolean,
    compareSelected: Boolean,
    onToggleFavorite: (() -> Unit)?,
    onToggleCompare: (() -> Unit)?,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    if (onToggleFavorite == null &&
        onToggleCompare == null
    ) {
        content()
        return
    }
    val swipeState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd ->
                    onToggleFavorite?.invoke()
                SwipeToDismissBoxValue.EndToStart ->
                    onToggleCompare?.invoke()
                SwipeToDismissBoxValue.Settled -> Unit
            }
            false
        },
    )
    SwipeToDismissBox(
        state = swipeState,
        modifier = modifier,
        enableDismissFromStartToEnd =
            onToggleFavorite != null,
        enableDismissFromEndToStart =
            onToggleCompare != null,
        backgroundContent = {
            when (swipeState.dismissDirection) {
                SwipeToDismissBoxValue.StartToEnd ->
                    AppBoxAllEntry(
                        modifier = SharedFillMaxSize
                            .clipEntry(
                                appExtraLargeShapeEntry()
                            )
                            .backgroundEntry(
                                appErrorContainerColorEntry()
                            ),
                        contentAlignment =
                            Alignment.CenterStart,
                    ) {
                        AppCenterRowEntry(
                            modifier = SharedPadding20,
                        ) {
                            AppDescribedIconEntry(
                                if (favorite) {
                                    IconFavorite
                                } else {
                                    IconFavoriteBorder
                                },
                                contentDescription = null,
                                tint =
                                    appOnErrorContainerColorEntry(),
                                modifier = SharedSize22,
                            )
                            SpacerW8Entry()
                            AppBodyTextEntry(
                                text = if (favorite) {
                                    "取消收藏"
                                } else {
                                    "收藏"
                                },
                                color =
                                    appOnErrorContainerColorEntry(),
                            )
                        }
                    }
                SwipeToDismissBoxValue.EndToStart ->
                    AppBoxAllEntry(
                        modifier = SharedFillMaxSize
                            .clipEntry(
                                appExtraLargeShapeEntry()
                            )
                            .backgroundEntry(
                                appPrimaryContainerColorEntry()
                            ),
                        contentAlignment =
                            Alignment.CenterEnd,
                    ) {
                        AppCenterRowEntry(
                            modifier = SharedPadding20,
                        ) {
                            AppBodyTextEntry(
                                text = if (compareSelected) {
                                    "移出对比"
                                } else {
                                    "加入对比"
                                },
                                color =
                                    appOnPrimaryContainerColorEntry(),
                            )
                            SpacerW8Entry()
                            AppDescribedIconEntry(
                                IconCompareArrows,
                                contentDescription = null,
                                tint =
                                    appOnPrimaryContainerColorEntry(),
                                modifier = SharedSize22,
                            )
                        }
                    }
                SwipeToDismissBoxValue.Settled ->
                    AppBoxAllEntry(
                        modifier = SharedFillMaxSize,
                    ) {}
            }
        },
        // material3 1.5: the box content
        // lambda carries a RowScope receiver;
        // the row itself does not need it.
        content = { content() },
    )
}

/** Proper empty state: icon + one line + optional action. Never a blank board. */
@Composable
private fun EmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    AppColumnCenterBoth(modifier = SharedFillMaxWidthPaddingH32V48) {
        AppBoxAllEntry(
            modifier = sharedThenClipEntry(SharedSize84, appExtraLargeShapeEntry())
                .thenEntry(sharedBackgroundModifierEntry(appSurfaceContainerHighColorEntry())),
            contentAlignment = SharedAlignmentCenter,
        ) {
            AppIconEntry(
                icon,
                modifier = SharedSize40,
                tint = appOnSurfaceVariantColorEntry()
            )
        }
        SpacerH16Entry()
        AppTextEntry(
            text = title,
            style = sharedTextStyleEntry(2, SharedFontWeightSemiBold)
        )
        SpacerH6Entry()
        AppBodyTextEntry(
            text = subtitle,
            color = appOnSurfaceVariantColorEntry()
        )
        if (actionLabel != null && onAction != null) {
            SpacerH18Entry()
            AppButtonEntry( onClick = onAction) {
                AppTextEntry(actionLabel)
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    AppTextEntry(
        text,
        // 大换新 (v6.97.0, Play section headers):
        style = sharedTextStyleEntry(3, SharedFontWeightBold),
        modifier = SharedPaddingStart4Top24Bottom12
            .semanticsEntry { heading() }
    )
}

/** Remote image with disk-free simple loading; null while loading/failed. */
@Composable
internal fun RemoteImage(
    url: String,
    modifier: Modifier = Modifier,
    // Fit by default (v8.4.0): Crop silently cut
    // non-square images; callers that truly want
    // a filled frame pass Crop explicitly.
    contentScale: ContentScale = SharedContentScaleFit,
    contentDescription: String? = null,
) {
    // Perf (v6.30.0): memory-cache hit shows at once, no
    // placeholder flash when scrolling back (see AppIcon).
    var bitmap by rememberEntry(url) {
        mutableStateEntry(peekImageCacheEntry(url, 512))
    }
    val imgContext = appContextEntry()
    launchedEffectEntry(url) {
        if (bitmap != null) return@launchedEffectEntry
        // Thumbnails never need 1024px; 512 halves peak
        // bitmap memory on screenshot-heavy detail pages.
        bitmap = loadImageCachedEntry(imgContext, url, maxDimensionPx = 512)
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    } else {
        AppBoxEntry(modifier = modifier.thenEntry(sharedBackgroundModifierEntry(appSurfaceContainerHighColorEntry())))
    }
}

// Perf (v10.69.0): shared-constant pairs that
// call sites chained with .then(...) on every
// recomposition, prebuilt once. Order/values
// identical to the old chains.
internal val SharedFillMaxSizePaddingH8V64 =
    SharedFillMaxSize.thenEntry(SharedPaddingH8V64)
internal val SharedFillMaxWidthHeight6 =
    SharedFillMaxWidth.thenEntry(SharedHeight6)
internal val SharedFillMaxWidthPadding16 =
    SharedFillMaxWidth.thenEntry(SharedPadding16)
internal val SharedFillMaxWidthPaddingH14V10 =
    SharedFillMaxWidth.thenEntry(SharedPaddingH14V10)
internal val SharedFillMaxWidthPaddingH14V12 =
    SharedFillMaxWidth.thenEntry(SharedPaddingH14V12)
internal val SharedFillMaxWidthPaddingH16V10 =
    SharedFillMaxWidth.thenEntry(SharedPaddingH16V10)
internal val SharedFillMaxWidthPaddingH16V14 =
    SharedFillMaxWidth.thenEntry(SharedPaddingH16V14)
internal val SharedFillMaxWidthPaddingH16V2 =
    SharedFillMaxWidth.thenEntry(SharedPaddingH16V2)
internal val SharedFillMaxWidthPaddingH16V4 =
    SharedFillMaxWidth.thenEntry(SharedPaddingH16V4)
internal val SharedFillMaxWidthPaddingH16V6 =
    SharedFillMaxWidth.thenEntry(SharedPaddingH16V6)
internal val SharedFillMaxWidthPaddingH16V8 =
    SharedFillMaxWidth.thenEntry(SharedPaddingH16V8)
internal val SharedFillMaxWidthPaddingH18V12 =
    SharedFillMaxWidth.thenEntry(SharedPaddingH18V12)
internal val SharedFillMaxWidthPaddingH18V14 =
    SharedFillMaxWidth.thenEntry(SharedPaddingH18V14)
private val SharedFillMaxWidthPaddingH32V48 =
    SharedFillMaxWidth.thenEntry(SharedPaddingH32V48)
internal val SharedFillMaxWidthPaddingHorizontal4 =
    SharedFillMaxWidth.thenEntry(SharedPaddingHorizontal4)
internal val SharedFillMaxWidthPaddingStart16End4Bottom8 =
    SharedFillMaxWidth.thenEntry(SharedPaddingStart16End4Bottom8)
internal val SharedFillMaxWidthPaddingStart8Top4 =
    SharedFillMaxWidth.thenEntry(SharedPaddingStart8Top4)
internal val SharedFillMaxWidthPaddingTop4 =
    SharedFillMaxWidth.thenEntry(SharedPaddingTop4)
internal val SharedFillMaxWidthPaddingV10 =
    SharedFillMaxWidth.thenEntry(SharedPaddingV10)
internal val SharedFillMaxWidthPaddingV16 =
    SharedFillMaxWidth.thenEntry(SharedPaddingV16)
internal val SharedFillMaxWidthPaddingV4 =
    SharedFillMaxWidth.thenEntry(SharedPaddingV4)
internal val SharedFillMaxWidthPaddingVertical6 =
    SharedFillMaxWidth.thenEntry(SharedPaddingVertical6)
internal val SharedWidthIn64To96Height40 =
    SharedWidthIn64To96.thenEntry(SharedHeight40)
internal val SharedWidthIn64To96PaddingHorizontal4 =
    SharedWidthIn64To96.thenEntry(SharedPaddingHorizontal4)

// Perf (v10.88.0): shared entries for the remaining
// repeated spellings. Each remembers / launches /
// reads in the caller's own slot exactly like the
// inline form, so state, effect keys, animation
// curves and values are unchanged at every site.
@Composable
internal fun <T> rememberDirect(
    vararg keys: Any?,
    calculation: () -> T,
): T = remember(*keys, calculation = calculation)

@Composable
private fun launchedEffectDirect(
    vararg keys: Any?,
    block: suspend CoroutineScope.() -> Unit,
) {
    LaunchedEffect(*keys, block = block)
}

@Composable
private fun appCoroutineScope():
    CoroutineScope =
    androidx.compose.runtime.rememberCoroutineScope()

@Composable
internal fun appContext(): Context =
    LocalContext.current

internal fun LazyItemScope
    .sharedAnimateItem(): Modifier =
    Modifier.animateItem(
        SharedItemFadeSpec,
        SharedItemPlacementSpec,
        SharedItemFadeSpec
    )

internal fun LazyItemScope
    .sharedFillAnimateItem(): Modifier =
    SharedFillMaxWidth.animateItem(
        SharedItemFadeSpec,
        SharedItemPlacementSpec,
        SharedItemFadeSpec
    )

// v10.92.0 shared entries: theme accessors, exact
// spec values and constructors used across screens.
// Values are the official ones, unchanged.
@Composable
private fun appColorScheme():
    ColorScheme =
    MaterialTheme.colorScheme

@Composable
private fun appShapes(): Shapes =
    MaterialTheme.shapes

@Composable
private fun appTypography():
    Typography =
    MaterialTheme.typography

internal val SharedOverflowEllipsis =
    TextOverflow.Ellipsis

private val SharedOverflowClip =
    TextOverflow.Clip

internal val SharedFontWeightBold =
    FontWeight.Bold

internal val SharedFontWeightSemiBold =
    FontWeight.SemiBold

internal val SharedFontWeightMedium =
    FontWeight.Medium

internal val SharedFontWeightNormal =
    FontWeight.Normal

internal val SharedRoleButton =
    Role.Button

internal val SharedRoleSwitch =
    Role.Switch

internal val SharedRoleRadioButton =
    Role.RadioButton

private val SharedAlignmentCenter =
    Alignment.Center

internal val SharedTextAlignCenter =
    TextAlign.Center

internal val SharedContentScaleFit =
    ContentScale.Fit

internal val SharedToastLengthShort =
    Toast.LENGTH_SHORT

internal inline fun toastMakeTextDirect(
    context: Context,
    text: CharSequence,
    duration: Int,
): Toast =
    Toast.makeText(context, text, duration)

internal inline fun sendIntentDirect(): Intent =
    intentEntry(SharedIntentActionSend)

internal inline fun uriParseDirect(uriString: String): Uri =
    Uri.parse(uriString)

@Composable
private fun animateFloatDirect(
    targetValue: Float,
    animationSpec:
        AnimationSpec<Float>,
    label: String,
): State<Float> =
    androidx.compose.animation.core.animateFloatAsState(
        targetValue = targetValue,
        animationSpec = animationSpec,
        label = label
    )

@Composable
private fun rememberLazyListStateDirect():
    LazyListState =
    androidx.compose.foundation.lazy.rememberLazyListState()

// Perf (v10.93.0): remaining plain Text, modifier-only
// Column/Box, centered Box, full-spec Button and
// OutlinedButton (ButtonDefaults.shapes() sites),
// NavigationBarItem colors, described Icon, Badge
// colors and Spacer share one entry each. Caller
// arguments are forwarded verbatim; same components,
// same values, same look and behaviour everywhere.
@Composable
private fun AppPlainText(text: String) {
    AppTextEntry(text)
}

@Composable
private fun AppColumn(
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    AppColumnAllEntry(modifier, content = content)
}

@Composable
private fun AppBox(
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit = {},
) {
    AppBoxAllEntry(modifier, content = content)
}

@Composable
private fun AppCenterBox(
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit = {},
) {
    AppBoxAllEntry(
        modifier,
        contentAlignment = SharedAlignmentCenter,
        content = content
    )
}

@Composable
private fun AppButtonFull(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    AppButtonAllEntry(
        colors = appButtonColors(),
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shapes = ButtonDefaults.shapes(),
        elevation = appButtonElevation(),
        contentPadding = SharedButtonContentPadding,
        content = content
    )
}

@Composable
private fun AppOutlinedButtonFull(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    AppOutlinedButtonAllEntry(
        colors = appOutlinedButtonColorsEntry(),
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shapes = ButtonDefaults.shapes(),
        border = appOutlinedButtonBorderEntry(true),
        contentPadding = SharedButtonContentPadding,
        content = content
    )
}

@Composable
private fun RowScope.AppNavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    label: @Composable () -> Unit,
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = icon,
        label = label,
        colors = appNavigationBarItemColors()
    )
}

@Composable
private fun AppBadge(
    containerColor: Color,
    contentColor: Color,
    content: @Composable RowScope.() -> Unit,
) {
    BadgeEntry(
        containerColor = containerColor,
        contentColor = contentColor,
        content = content
    )
}

@Composable
internal fun AppSpacer(modifier: Modifier) {
    AppSpacerEntry(modifier)
}

// v10.96.0 shared entries: navigation enum constants
// and haptic ticks written once; exact same values
// and calls as the sites they replaced.
internal inline fun hapticsTickDirect() {
    Haptics.tickHapticsEntry()
}

internal inline fun hapticsDoubleClickDirect() {
    Haptics.doubleClickHapticsEntry()
}

internal val SharedMyPageAbout = MyPage.ABOUT

internal val SharedMyPageAppHealth = MyPage.APP_HEALTH

internal val SharedMyPageBatch = MyPage.BATCH

internal val SharedMyPageCatalogViz = MyPage.CATALOG_VIZ

internal val SharedMyPageChangelog = MyPage.CHANGELOG

internal val SharedMyPageChanges = MyPage.CHANGES

internal val SharedMyPageCoverage = MyPage.COVERAGE

internal val SharedMyPageFavShare = MyPage.FAV_SHARE

internal val SharedMyPageFavorites = MyPage.FAVORITES

internal val SharedMyPageFeatures = MyPage.FEATURES

internal val SharedMyPageGithub = MyPage.GITHUB

internal val SharedMyPageHealth = MyPage.HEALTH

internal val SharedMyPageHelp = MyPage.HELP

internal val SharedMyPageHomeLayout = MyPage.HOME_LAYOUT

internal val SharedMyPageInbox = MyPage.INBOX

internal val SharedMyPageInstalled = MyPage.INSTALLED

internal val SharedMyPageLicenses = MyPage.LICENSES

internal val SharedMyPageMonthly = MyPage.MONTHLY

internal val SharedMyPageNewly = MyPage.NEWLY

internal val SharedMyPageOffline = MyPage.OFFLINE

internal val SharedMyPagePerformance = MyPage.PERFORMANCE

internal val SharedMyPageQueue = MyPage.QUEUE

internal val SharedMyPageRatings = MyPage.RATINGS

internal val SharedMyPageRecommend = MyPage.RECOMMEND

internal val SharedMyPageRecords = MyPage.RECORDS

internal val SharedMyPageRoot = MyPage.ROOT

internal val SharedMyPageSettings = MyPage.SETTINGS

internal val SharedMyPageStats = MyPage.STATS

internal val SharedMyPageStorage = MyPage.STORAGE

internal val SharedMyPageSubscriptions = MyPage.SUBSCRIPTIONS

internal val SharedMyPageTraffic = MyPage.TRAFFIC

internal val SharedMyPageUpdatePolicy = MyPage.UPDATE_POLICY

internal val SharedMyPageWidget = MyPage.WIDGET

internal val SharedQuickEntryCompare = QuickEntry.COMPARE

internal val SharedQuickEntryFavorites = QuickEntry.FAVORITES

internal val SharedQuickEntryOfflinePackages = QuickEntry.OFFLINE_PACKAGES

internal val SharedQuickEntryQueue = QuickEntry.QUEUE

internal val SharedQuickEntrySettings = QuickEntry.SETTINGS

internal val SharedQuickEntryUpdates = QuickEntry.UPDATES

internal val SharedV20ActionAbout = V20Action.ABOUT

internal val SharedV20ActionAppHealth = V20Action.APP_HEALTH

internal val SharedV20ActionBatch = V20Action.BATCH

internal val SharedV20ActionCatalogViz = V20Action.CATALOG_VIZ

internal val SharedV20ActionCategoryDepth = V20Action.CATEGORY_DEPTH

internal val SharedV20ActionChangelog = V20Action.CHANGELOG

internal val SharedV20ActionChanges = V20Action.CHANGES

internal val SharedV20ActionCompare = V20Action.COMPARE

internal val SharedV20ActionCoverage = V20Action.COVERAGE

internal val SharedV20ActionFavShare = V20Action.FAV_SHARE

internal val SharedV20ActionFavorites = V20Action.FAVORITES

internal val SharedV20ActionFeatures = V20Action.FEATURES

internal val SharedV20ActionHealth = V20Action.HEALTH

internal val SharedV20ActionHelp = V20Action.HELP

internal val SharedV20ActionHomeLayout = V20Action.HOME_LAYOUT

internal val SharedV20ActionInbox = V20Action.INBOX

internal val SharedV20ActionInstalled = V20Action.INSTALLED

internal val SharedV20ActionLicenses = V20Action.LICENSES

internal val SharedV20ActionMonthly = V20Action.MONTHLY

internal val SharedV20ActionNewly = V20Action.NEWLY

internal val SharedV20ActionOffline = V20Action.OFFLINE

internal val SharedV20ActionPerformance = V20Action.PERFORMANCE

internal val SharedV20ActionQueue = V20Action.QUEUE

internal val SharedV20ActionRatings = V20Action.RATINGS

internal val SharedV20ActionRecommend = V20Action.RECOMMEND

internal val SharedV20ActionRecords = V20Action.RECORDS

internal val SharedV20ActionRefreshCatalog = V20Action.REFRESH_CATALOG

internal val SharedV20ActionReopenOnboarding = V20Action.REOPEN_ONBOARDING

internal val SharedV20ActionSettings = V20Action.SETTINGS

internal val SharedV20ActionStats = V20Action.STATS

internal val SharedV20ActionStorage = V20Action.STORAGE

internal val SharedV20ActionSubscriptions = V20Action.SUBSCRIPTIONS

internal val SharedV20ActionTabCategory = V20Action.TAB_CATEGORY

internal val SharedV20ActionTabHome = V20Action.TAB_HOME

internal val SharedV20ActionTabMy = V20Action.TAB_MY

internal val SharedV20ActionTabUpdates = V20Action.TAB_UPDATES

internal val SharedV20ActionTraffic = V20Action.TRAFFIC

internal val SharedV20ActionUpdatePolicy = V20Action.UPDATE_POLICY

internal val SharedV20ActionWidget = V20Action.WIDGET

// v10.98.0 shared entries: Modifier then/padding/
// height/width/clickable spellings written once.
// Each forwards to the exact call it replaced with
// the same parameter names and defaults; sizes,
// roles, order and text unchanged.
internal inline fun Modifier.thenDirect(
    other: Modifier,
): Modifier = then(other)

internal inline fun Modifier.paddingDirect(
    all: Dp,
): Modifier = padding(all)

internal inline fun Modifier.paddingDirect(
    horizontal: Dp = 0.dp,
    vertical: Dp = 0.dp,
): Modifier = padding(horizontal, vertical)

internal inline fun Modifier.paddingDirect(
    start: Dp = 0.dp,
    top: Dp = 0.dp,
    end: Dp = 0.dp,
    bottom: Dp = 0.dp,
): Modifier = padding(start, top, end, bottom)

internal inline fun Modifier.paddingDirect(
    paddingValues: PaddingValues,
): Modifier = padding(paddingValues)

internal inline fun Modifier.heightDirect(
    height: Dp,
): Modifier = height(height)

private inline fun Modifier.widthDirect(
    width: Dp,
): Modifier = width(width)

private fun Modifier.clickableDirect(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier = clickable(
    enabled = enabled,
    onClickLabel = onClickLabel,
    role = role,
    onClick = onClick
)

// v10.100.0 shared entries: Modifier.size/semantics/
// widthIn/fillMax*, Spacer/Column/Row/Box and color
// spellings written once. Values and layout are
// exactly what each replaced spelling produced.
internal inline fun Modifier.sizeDirect(size: Dp): Modifier = size(size)

internal inline fun Modifier.sizeDirect(
    width: Dp,
    height: Dp,
): Modifier = size(width, height)

internal inline fun Modifier.sizeDirect(size: DpSize): Modifier = size(size)

@Composable
private fun AppSpacerDirect(modifier: Modifier = Modifier) {
    Spacer(modifier)
}

internal inline fun colorDirect(value: Long): Color = Color(value)

private val SharedColorUnspecified = Color.Unspecified

@Composable
private fun AppColumnDirect(
    modifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Column(modifier, verticalArrangement, horizontalAlignment, content)
}

@Composable
private fun AppRowDirect(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalAlignment: Alignment.Vertical = Alignment.Top,
    content: @Composable RowScope.() -> Unit = {},
) {
    Row(modifier, horizontalArrangement, verticalAlignment, content)
}

@Composable
private fun AppBoxDirect(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    propagateMinConstraints: Boolean = false,
    content: @Composable BoxScope.() -> Unit = {},
) {
    Box(modifier, contentAlignment, propagateMinConstraints, content)
}

private fun Modifier.semanticsDirect(
    mergeDescendants: Boolean = false,
    properties: SemanticsPropertyReceiver.() -> Unit,
): Modifier = semantics(mergeDescendants, properties)

internal inline fun Modifier.widthInDirect(
    min: Dp = Dp.Unspecified,
    max: Dp = Dp.Unspecified,
): Modifier = widthIn(min, max)

private inline fun Modifier.fillMaxWidthDirect(
    fraction: Float = 1f,
): Modifier = fillMaxWidth(fraction)

internal inline fun Modifier.fillMaxSizeDirect(
    fraction: Float = 1f,
): Modifier = fillMaxSize(fraction)

private inline fun Modifier.fillMaxHeightDirect(
    fraction: Float = 1f,
): Modifier = fillMaxHeight(fraction)

// v10.101.0 shared entries: own section/menu/empty/
// top-bar/app/switch rows, AnimatedContent,
// rememberSaveable and Card/Badge/TextButton/Icon
// spellings written once. Each forwards to the exact
// call it replaced with the same parameter names and
// defaults; order, sizes and text unchanged.
@Composable
private fun SectionTitleDirect(text: String) {
    SectionTitle(text)
}

@Composable
private fun MenuRowDirect(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    MenuRow(icon, title, subtitle, onClick)
}

@Composable
private fun EmptyStateDirect(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    EmptyState(icon, title, subtitle, actionLabel, onAction)
}

@Composable
private fun SubTopBarDirect(
    title: String,
    onBack: () -> Unit,
) {
    SubTopBar(title, onBack)
}

@Composable
private fun SwitchRowDirect(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    SwitchRow(icon, title, subtitle, checked, onCheckedChange)
}

@Composable
private fun AppRowDirect(
    app: CatalogApp,
    installed: InstalledInfo?,
    download: DownloadState,
    favorite: Boolean = false,
    pinned: Boolean = false,
    compareSelected: Boolean = false,
    onToggleCompare: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    // row-favorite-toggle (v10.441.0):
    // null keeps the row as before.
    onToggleFavorite: (() -> Unit)? = null,
    highlightQuery: String = "",
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpen: () -> Unit,
    onCancel: () -> Unit = {},
) {
    AppRow(
        app,
        installed,
        download,
        favorite,
        pinned,
        compareSelected,
        onToggleCompare,
        onRemove,
        onToggleFavorite,
        highlightQuery = highlightQuery,
        modifier = modifier,
        onClick = onClick,
        onDownload = onDownload,
        onInstall = onInstall,
        onOpen = onOpen,
        onCancel = onCancel
    )
}

@Composable
private fun <S> AnimatedContentDirect(
    targetState: S,
    modifier: Modifier = Modifier,
    transitionSpec: AnimatedContentTransitionScope<S>.() -> ContentTransform = {
        fadeIn() togetherWith fadeOut()
    },
    contentAlignment: Alignment = Alignment.TopStart,
    contentKey: (targetState: S) -> Any? = { it },
    label: String = "AnimatedContent",
    content: @Composable AnimatedContentScope.(targetState: S) -> Unit,
) {
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        transitionSpec = transitionSpec,
        contentAlignment = contentAlignment,
        contentKey = contentKey,
        label = label,
        content = content
    )
}

@Composable
private fun <T : Any> rememberSaveableDirect(
    vararg inputs: Any?,
    saver: Saver<T, out Any> = autoSaver(),
    key: String? = null,
    init: () -> T,
): T = rememberSaveable(
    *inputs,
    saver = saver,
    key = key,
    init = init
)

@Composable
private fun <T> rememberSaveableDirect(
    vararg inputs: Any?,
    stateSaver: Saver<T, out Any>,
    key: String? = null,
    init: () -> MutableState<T>,
): MutableState<T> = rememberSaveable(
    *inputs,
    stateSaver = stateSaver,
    key = key,
    init = init
)

@Composable
private fun CardDirect(
    modifier: Modifier = Modifier,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.cardColors(),
    elevation: CardElevation = CardDefaults.cardElevation(),
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier,
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border,
        content = content
    )
}

@Composable
private fun CardDirect(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.cardColors(),
    elevation: CardElevation = CardDefaults.cardElevation(),
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
private fun BadgeDirect(
    modifier: Modifier = Modifier,
    containerColor: Color = BadgeDefaults.containerColor,
    contentColor: Color? = null,
    content: @Composable RowScope.() -> Unit = {},
) {
    if (contentColor == null) {
        Badge(
            modifier = modifier,
            containerColor = containerColor,
            content = content
        )
    } else {
        Badge(
            modifier = modifier,
            containerColor = containerColor,
            contentColor = contentColor,
            content = content
        )
    }
}

@Composable
private fun TextButtonDirect(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shapes: ButtonShapes,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    AppTextButtonAllEntry(
        onClick,
        modifier = modifier,
        enabled = enabled,
        shapes = shapes,
        colors = colors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
private fun IconDirect(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = appContentColor(),
) {
    Icon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint
    )
}

// v10.102.0 shared entries: lazy-list items,
// plain Text, locals, remaining Modifier and
// layout/button spellings written once. Values
// and layout are exactly what each replaced
// spelling produced.

private fun LazyListScope.itemDirect(
    key: Any? = null,
    contentType: Any? = null,
    content: @Composable LazyItemScope.() -> Unit,
) {
    item(key, contentType, content)
}

private fun <T> LazyListScope.itemsDirect(
    list: List<T>,
    key: ((item: T) -> Any)? = null,
    contentType: ((item: T) -> Any?)? = null,
    itemContent: @Composable LazyItemScope.(item: T) -> Unit,
) {
    items(list, key, contentType ?: { null }, itemContent)
}

private fun LazyListScope.itemsDirect(
    count: Int,
    key: ((index: Int) -> Any)? = null,
    contentType: ((index: Int) -> Any?)? = null,
    itemContent: @Composable LazyItemScope.(index: Int) -> Unit,
) {
    items(count, key, contentType ?: { null }, itemContent)
}

private fun <T> LazyListScope.itemsIndexedDirect(
    list: List<T>,
    key: ((index: Int, item: T) -> Any)? = null,
    contentType: ((index: Int, item: T) -> Any?)? = null,
    itemContent: @Composable LazyItemScope.(
        index: Int,
        item: T,
    ) -> Unit,
) {
    itemsIndexed(
        list, key, contentType ?: { _, _ -> null }, itemContent
    )
}

@Composable
private fun AppTextDirect(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit =
        TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit =
        TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit =
        TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (
        TextLayoutResult,
    ) -> Unit = {},
    style: TextStyle =
        LocalTextStyle.current,
) {
    Text(
        text = text, modifier = modifier, color = color,
        fontSize = fontSize, fontStyle = fontStyle,
        fontWeight = fontWeight, fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration, textAlign = textAlign,
        lineHeight = lineHeight, overflow = overflow,
        softWrap = softWrap, maxLines = maxLines,
        minLines = minLines, onTextLayout = onTextLayout,
        style = style
    )
}

@Composable
private fun AppTextDirect(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit =
        TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit =
        TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit =
        TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (
        TextLayoutResult,
    ) -> Unit = {},
    style: TextStyle =
        LocalTextStyle.current,
) {
    Text(
        text = text, modifier = modifier, color = color,
        fontSize = fontSize, fontStyle = fontStyle,
        fontWeight = fontWeight, fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration, textAlign = textAlign,
        lineHeight = lineHeight, overflow = overflow,
        softWrap = softWrap, maxLines = maxLines,
        minLines = minLines, onTextLayout = onTextLayout,
        style = style
    )
}

@Composable
private fun appClipboardManager(
): ClipboardManager =
    LocalClipboardManager.current

@Composable
internal fun appDensity(): Density =
    LocalDensity.current

@Composable
private fun appContentColor(): Color = LocalContentColor.current

internal inline fun Modifier.backgroundDirect(
    color: Color,
    shape: Shape =
        RectangleShape,
): Modifier = background(color, shape)

internal inline fun Modifier.backgroundDirect(
    brush: Brush,
    shape: Shape =
        RectangleShape,
    alpha: Float = 1f,
): Modifier = background(brush, shape, alpha)

internal inline fun Modifier.heightInDirect(
    min: Dp = Dp.Unspecified,
    max: Dp = Dp.Unspecified,
): Modifier = heightIn(min, max)

private inline fun Modifier.clipDirect(shape: Shape): Modifier = clip(shape)

internal inline fun Modifier.aspectRatioDirect(
    ratio: Float,
    matchHeightConstraintsFirst: Boolean = false,
): Modifier = aspectRatio(ratio, matchHeightConstraintsFirst)

private fun Modifier.toggleableDirect(
    value: Boolean,
    enabled: Boolean = true,
    role: Role? = null,
    onValueChange: (Boolean) -> Unit,
): Modifier = toggleable(
    value = value, enabled = enabled, role = role,
    onValueChange = onValueChange
)

private inline fun Modifier.verticalScrollDirect(
    state: ScrollState,
    enabled: Boolean = true,
    flingBehavior: FlingBehavior? = null,
    reverseScrolling: Boolean = false,
): Modifier = verticalScroll(
    state = state, enabled = enabled,
    flingBehavior = flingBehavior,
    reverseScrolling = reverseScrolling
)

private inline fun Modifier.horizontalScrollDirect(
    state: ScrollState,
    enabled: Boolean = true,
    flingBehavior: FlingBehavior? = null,
    reverseScrolling: Boolean = false,
): Modifier = horizontalScroll(
    state = state, enabled = enabled,
    flingBehavior = flingBehavior,
    reverseScrolling = reverseScrolling
)

internal inline fun Modifier.nestedScrollDirect(
    connection:
        NestedScrollConnection,
    dispatcher:
        NestedScrollDispatcher =
        androidx.compose.ui.input.nestedscroll
            .NestedScrollDispatcher(),
): Modifier = nestedScroll(connection, dispatcher)

@Composable
private fun AppFlowRowDirect(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    maxItemsInEachRow: Int = Int.MAX_VALUE,
    content: @Composable FlowRowScope.() -> Unit,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = verticalArrangement,
        maxItemsInEachRow = maxItemsInEachRow,
        content = content
    )
}

internal inline fun roundedCornerShapeDirect(
    size: Dp,
): RoundedCornerShape = RoundedCornerShape(size)

internal inline fun roundedCornerShapeDirect(
    percent: Int,
): RoundedCornerShape = RoundedCornerShape(percent)

internal inline fun roundedCornerShapeDirect(
    topStart: Dp,
    topEnd: Dp,
    bottomEnd: Dp,
    bottomStart: Dp,
): RoundedCornerShape = RoundedCornerShape(
    topStart, topEnd, bottomEnd, bottomStart
)

private inline fun paddingValuesDirect(all: Dp): PaddingValues =
    PaddingValues(all)

private inline fun paddingValuesDirect(
    horizontal: Dp = 0.dpEntry(),
    vertical: Dp = 0.dpEntry(),
): PaddingValues = PaddingValues(horizontal, vertical)

private inline fun paddingValuesDirect(
    start: Dp = 0.dpEntry(),
    top: Dp = 0.dpEntry(),
    end: Dp = 0.dpEntry(),
    bottom: Dp = 0.dpEntry(),
): PaddingValues = PaddingValues(start, top, end, bottom)

internal inline fun offsetDirect(x: Float, y: Float): Offset = Offset(x, y)

internal val SharedOffsetZero = Offset.Zero

private inline fun spacedByDirect(
    space: Dp,
): Arrangement.HorizontalOrVertical = Arrangement.spacedBy(space)

internal inline fun Color.toArgbDirect(): Int = toArgb()

internal inline fun paintDirect(flags: Int): Paint =
    Paint(flags)

internal inline fun paintDirect(): Paint =
    Paint()

internal inline fun rectFDirect(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
): RectF = RectF(
    left, top, right, bottom
)

internal inline fun rectFDirect(): RectF =
    RectF()

@Composable
private fun AppButtonDirect(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shapes: ButtonShapes? = null,
    colors: ButtonColors? = null,
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues? = null,
    interactionSource:
        androidx.compose.foundation.interaction
            .MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shapes = shapes ?: ButtonDefaults.shapes(),
        colors = colors ?: ButtonDefaults.buttonColors(),
        elevation = elevation ?: ButtonDefaults.buttonElevation(),
        border = border,
        contentPadding = contentPadding
            ?: ButtonDefaults.ContentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
private fun AppTextButtonDirect(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shapes: ButtonShapes? = null,
    colors: ButtonColors? = null,
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues? = null,
    interactionSource:
        androidx.compose.foundation.interaction
            .MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shapes = shapes ?: ButtonDefaults.shapes(),
        colors = colors ?: ButtonDefaults.textButtonColors(),
        elevation = elevation,
        border = border,
        contentPadding = contentPadding
            ?: ButtonDefaults.TextButtonContentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
private fun AppOutlinedButtonDirect(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shapes: ButtonShapes? = null,
    colors: ButtonColors? = null,
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues? = null,
    interactionSource:
        androidx.compose.foundation.interaction
            .MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shapes = shapes ?: ButtonDefaults.shapes(),
        colors = colors ?: ButtonDefaults.outlinedButtonColors(),
        elevation = elevation,
        border = border
            ?: ButtonDefaults.outlinedButtonBorder(enabled),
        contentPadding = contentPadding
            ?: ButtonDefaults.ContentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

// v10.103.0 shared entries: own App* text/icon/
// row/column/button/card/chip/dialog/field/
// progress/switch/box spellings and SpacerH/W
// sizes written once. Each forwards to the exact
// definition it replaced with the same parameter
// names and defaults; order, sizes and text
// unchanged.
@Composable
internal fun AppPlainTextEntry(text: String) {
    AppPlainText(text)
}

@Composable
internal fun AppBodyTextEntry(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppBodyText(text, modifier, color, fontWeight, textAlign, overflow, maxLines)
}

@Composable
internal fun AppBodyTextEntry(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppBodyText(text, modifier, color, fontWeight, textAlign, overflow, maxLines)
}

@Composable
internal fun AppSmallTextEntry(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppSmallText(text, modifier, color, fontWeight, textAlign, overflow, maxLines)
}

@Composable
internal fun AppSmallTextEntry(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppSmallText(text, modifier, color, fontWeight, textAlign, overflow, maxLines)
}

@Composable
internal fun AppTitleTextEntry(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTitleText(text, modifier, color, fontWeight, textAlign, overflow, maxLines)
}

@Composable
internal fun AppTitleTextEntry(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTitleText(text, modifier, color, fontWeight, textAlign, overflow, maxLines)
}

@Composable
internal fun AppTitleBoldTextEntry(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTitleBoldText(text, modifier, color, fontWeight, textAlign, overflow, maxLines)
}

@Composable
internal fun AppTitleBoldTextEntry(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTitleBoldText(text, modifier, color, fontWeight, textAlign, overflow, maxLines)
}

@Composable
internal fun AppTitleSemiBoldTextEntry(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTitleSemiBoldText(text, modifier, color, fontWeight, textAlign, overflow, maxLines)
}

@Composable
internal fun AppTitleSemiBoldTextEntry(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTitleSemiBoldText(text, modifier, color, fontWeight, textAlign, overflow, maxLines)
}

@Composable
internal fun AppTitleSmallSemiBoldTextEntry(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTitleSmallSemiBoldText(text, modifier, color, textAlign, overflow, maxLines)
}

@Composable
internal fun AppTitleSmallSemiBoldTextEntry(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppTitleSmallSemiBoldText(text, modifier, color, textAlign, overflow, maxLines)
}

@Composable
internal fun AppBodySemiBoldTextEntry(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppBodySemiBoldText(text, modifier, color, fontWeight, textAlign, overflow, maxLines)
}

@Composable
internal fun AppBodySemiBoldTextEntry(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppBodySemiBoldText(text, modifier, color, fontWeight, textAlign, overflow, maxLines)
}

@Composable
internal fun AppLargeTextEntry(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppLargeText(text, modifier, color, fontWeight, textAlign, overflow, maxLines)
}

@Composable
internal fun AppLargeTextEntry(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppLargeText(text, modifier, color, fontWeight, textAlign, overflow, maxLines)
}

@Composable
internal fun AppBoldTextEntry(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppBoldText(text, modifier, color, textAlign, overflow, maxLines)
}

@Composable
internal fun AppBoldTextEntry(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppBoldText(text, modifier, color, textAlign, overflow, maxLines)
}

@Composable
internal fun AppHeadlineBoldTextEntry(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppHeadlineBoldText(text, modifier, color, fontWeight, textAlign, overflow, maxLines)
}

@Composable
internal fun AppHeadlineBoldTextEntry(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppHeadlineBoldText(text, modifier, color, fontWeight, textAlign, overflow, maxLines)
}

@Composable
internal fun AppHeadlineSmallBoldTextEntry(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppHeadlineSmallBoldText(text, modifier, color, textAlign, overflow, maxLines)
}

@Composable
internal fun AppHeadlineSmallBoldTextEntry(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) {
    AppHeadlineSmallBoldText(text, modifier, color, textAlign, overflow, maxLines)
}

@Composable
internal fun AppIconEntry(app: CatalogApp, size: Int = 52) {
    AppIcon(app = app, size = size)
}

@Composable
internal fun AppIconEntry(
    imageVector: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = SharedColorUnspecified,
) {
    AppIcon(imageVector = imageVector, modifier = modifier, tint = tint)
}

@Composable
internal fun AppCenterRowEntry(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal =
        Arrangement.Start,
    content: @Composable RowScope.() -> Unit,
) {
    AppCenterRow(modifier, horizontalArrangement, content)
}

@Composable
internal fun AppTextButtonEntry(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    AppTextButton(onClick, modifier = modifier, enabled = enabled, content = content)
}

@Composable
internal fun AppColumnEntry(
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    AppColumn(modifier, content)
}

@Composable
internal fun AppOutlinedButtonEntry(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    borderEnabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    AppOutlinedButton(onClick, modifier = modifier, enabled = enabled, borderEnabled = borderEnabled, content = content)
}

@Composable
internal fun AppCardEntry(
    modifier: Modifier = Modifier,
    shape: Shape,
    containerColor: Color,
    content: @Composable ColumnScope.() -> Unit,
) {
    AppCard(modifier = modifier, shape = shape, containerColor = containerColor, content = content)
}

@Composable
internal fun AppCardEntry(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape,
    containerColor: Color,
    content: @Composable ColumnScope.() -> Unit,
) {
    AppCard(onClick = onClick, modifier = modifier, enabled = enabled, shape = shape, containerColor = containerColor, content = content)
}

@Composable
internal fun AppFilterChipEntry(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    border: BorderStroke? = null,
) {
    AppFilterChip(selected, onClick, label = label, modifier = modifier, enabled = enabled, leadingIcon = leadingIcon, border = border)
}

@Composable
internal fun AppButtonEntry(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    AppButton(onClick, modifier = modifier, enabled = enabled, content = content)
}

@Composable
internal fun AppDescribedIconEntry(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = SharedColorUnspecified,
) {
    AppDescribedIcon(imageVector, contentDescription, modifier, tint)
}

@Composable
internal fun AppIconButtonEntry(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    AppIconButton(onClick, modifier = modifier, enabled = enabled, content = content)
}

@Composable
internal fun AppAlertDialogEntry(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
) {
    AppAlertDialog(onDismissRequest, confirmButton = confirmButton, modifier = modifier, dismissButton = dismissButton, icon = icon, title = title, text = text)
}

@Composable
internal fun AppFadeVisibilityEntry(
    visible: Boolean,
    content: @Composable AnimatedVisibilityScope.() -> Unit,
) {
    AppFadeVisibility(visible, content)
}

@Composable
internal fun AppBoxEntry(
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit = {},
) {
    AppBox(modifier, content)
}

@Composable
internal fun AppCenterBoxEntry(
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit = {},
) {
    AppCenterBox(modifier, content)
}

@Composable
internal fun AppOutlinedTextFieldEntry(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else SharedIntMaxValue,
    minLines: Int = 1,
    shape: Shape = appOutlinedTextFieldShape(),
) {
    AppOutlinedTextField(value, onValueChange, modifier = modifier, label = label, placeholder = placeholder, leadingIcon = leadingIcon, trailingIcon = trailingIcon, supportingText = supportingText, singleLine = singleLine, maxLines = maxLines, minLines = minLines, shape = shape)
}

@Composable
internal fun AppLinearProgressEntry(
    progress: (() -> Float)? = null,
    modifier: Modifier = Modifier,
    color: Color? = null,
) {
    AppLinearProgress(progress, modifier = modifier, color = color)
}

@Composable
internal fun AppSwitchEntry(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    thumbContent: (@Composable () -> Unit)? = null,
) {
    AppSwitch(checked, onCheckedChange, modifier = modifier, enabled = enabled, thumbContent = thumbContent)
}

@Composable
internal fun AppColumnSpaced10Entry(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    AppColumnSpaced10(modifier, content)
}

@Composable
internal fun AppOutlinedButtonFullEntry(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    AppOutlinedButtonFull(onClick, modifier = modifier, enabled = enabled, content = content)
}

@Composable
internal fun SpacerH2Entry() {
    SpacerH2()
}

@Composable
internal fun SpacerH3Entry() {
    SpacerH3()
}

@Composable
internal fun SpacerH4Entry() {
    SpacerH4()
}

@Composable
internal fun SpacerH5Entry() {
    SpacerH5()
}

@Composable
internal fun SpacerH6Entry() {
    SpacerH6()
}

@Composable
internal fun SpacerH8Entry() {
    SpacerH8()
}

@Composable
internal fun SpacerH10Entry() {
    SpacerH10()
}

@Composable
internal fun SpacerH12Entry() {
    SpacerH12()
}

@Composable
internal fun SpacerH14Entry() {
    SpacerH14()
}

@Composable
internal fun SpacerH16Entry() {
    SpacerH16()
}

@Composable
internal fun SpacerH18Entry() {
    SpacerH18()
}

@Composable
internal fun SpacerH24Entry() {
    SpacerH24()
}

@Composable
internal fun SpacerH28Entry() {
    SpacerH28()
}

@Composable
internal fun SpacerW4Entry() {
    SpacerW4()
}

@Composable
internal fun SpacerW6Entry() {
    SpacerW6()
}

@Composable
internal fun SpacerW8Entry() {
    SpacerW8()
}

@Composable
internal fun SpacerW10Entry() {
    SpacerW10()
}

@Composable
internal fun SpacerW12Entry() {
    SpacerW12()
}

@Composable
internal fun SpacerW14Entry() {
    SpacerW14()
}

@Composable
internal fun SpacerW16Entry() {
    SpacerW16()
}

@Composable
internal fun SpacerW18Entry() {
    SpacerW18()
}

// v10.104.0 shared entries: own app* color/
// shape/border/scheme/context, shared* style/
// modifier, remember*State and tryCopyText
// spellings written once, forwarding to the exact
// definitions with the same parameters/defaults;
// order, sizes and text unchanged.
@Composable
internal fun appOnSurfaceVariantColorEntry() =
    appOnSurfaceVariantColor()

@Composable
internal fun appPrimaryColorEntry() =
    appPrimaryColor()

@Composable
internal fun appOnPrimaryContainerColorEntry() =
    appOnPrimaryContainerColor()

@Composable
internal fun appPrimaryContainerColorEntry() =
    appPrimaryContainerColor()

@Composable
internal fun appSurfaceContainerLowColorEntry() =
    appSurfaceContainerLowColor()

@Composable
internal fun appErrorColorEntry() =
    appErrorColor()

@Composable
internal fun appExtraLargeShapeEntry() =
    appExtraLargeShape()

@Composable
internal fun appLargeShapeEntry() =
    appLargeShape()

@Composable
internal fun appFilterChipBorderEntry(
    enabled: Boolean,
    selected: Boolean,
) =
    appFilterChipBorder(enabled, selected)

@Composable
internal fun appColorSchemeEntry() =
    appColorScheme()

@Composable
internal fun appButtonShapesEntry() =
    appButtonShapes()

@Composable
internal fun appTextButtonColorsEntry() =
    appTextButtonColors()

@Composable
internal fun sharedTextStyleEntry(
    slot: Int,
    weight: FontWeight,
) =
    sharedTextStyle(slot, weight)

internal inline fun sharedClipModifierEntry(shape: Shape) =
    sharedClipModifier(shape)

internal inline fun sharedThenClipEntry(
    base: Modifier,
    shape: Shape,
) =
    sharedThenClip(base, shape)

internal inline fun sharedBackgroundModifierEntry(
    color: Color,
) =
    sharedBackgroundModifier(color)

@Composable
internal fun rememberFalseStateEntry(vararg keys: Any?) =
    rememberFalseState(*keys)

@Composable
internal fun rememberSaveableFalseStateEntry(
    vararg keys: Any?,
) =
    rememberSaveableFalseState(*keys)

@Composable
internal fun appContextEntry() =
    appContext()

internal inline fun tryCopyTextEntry(
    clipboard: ClipboardManager,
    text: String,
) =
    tryCopyText(clipboard, text)

// v10.106.0 shared entries: own helper
// accessors written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact helper it replaced. Same values,
// same look and behaviour everywhere.

@Composable
internal fun rememberSaveableEmptyStringStateEntry() =
    rememberSaveableEmptyStringState()

@Composable
internal fun rememberSaveableLazyListStateEntry(key: String) =
    rememberSaveableLazyListState(key)

@Composable
internal fun appOnSecondaryContainerColorEntry(): Color =
    appOnSecondaryContainerColor()

@Composable
internal fun appSurfaceContainerHighColorEntry(): Color =
    appSurfaceContainerHighColor()

@Composable
internal fun rememberEmptyStringSetStateEntry() =
    rememberEmptyStringSetState()

@Composable
internal fun Modifier.verticalScrollWithScrollbarEntry(
    enabled: Boolean = true,
    reverseScrolling: Boolean = false,
    flingBehavior: FlingBehavior? = null,
): Modifier =
    verticalScrollWithScrollbar(enabled, reverseScrolling, flingBehavior)

@Composable
internal fun appSecondaryContainerColorEntry(): Color =
    appSecondaryContainerColor()

@Composable
internal fun AppHeadlineMediumBoldTextEntry(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) =
    AppHeadlineMediumBoldText(text, modifier, color, textAlign, overflow, maxLines)

@Composable
internal fun AppHeadlineMediumBoldTextEntry(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) =
    AppHeadlineMediumBoldText(text, modifier, color, textAlign, overflow, maxLines)

@Composable
internal fun appOnErrorContainerColorEntry(): Color =
    appOnErrorContainerColor()

@Composable
internal fun appSurfaceContainerColorEntry(): Color =
    appSurfaceContainerColor()

@Composable
internal fun appTopAppBarWindowInsetsEntry(): WindowInsets =
    appTopAppBarWindowInsets()

@Composable
internal fun rememberEmptyStringStateEntry() =
    rememberEmptyStringState()

@Composable
internal fun appOutlinedButtonBorderEntry(
    enabled: Boolean,
): BorderStroke =
    appOutlinedButtonBorder(enabled)

@Composable
internal fun appErrorContainerColorEntry(): Color =
    appErrorContainerColor()

@Composable
internal fun AppTitleSmallBoldTextEntry(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) =
    AppTitleSmallBoldText(text, modifier, color, textAlign, overflow, maxLines)

@Composable
internal fun AppTitleSmallBoldTextEntry(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) =
    AppTitleSmallBoldText(text, modifier, color, textAlign, overflow, maxLines)

internal inline fun uninstallIntentOrNullEntry(
    packageName: String,
): Intent? =
    uninstallIntentOrNull(packageName)

@Composable
internal fun rememberZeroIntStateEntry() =
    rememberZeroIntState()

@Composable
internal fun RowScope.AppNavigationBarItemEntry(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    label: @Composable () -> Unit,
) =
    AppNavigationBarItem(selected, onClick, icon = icon, label = label)

@Composable
internal fun appLabelMediumStyleEntry(): TextStyle =
    appLabelMediumStyle()

@Composable
internal fun AppExpandVisibilityEntry(
    visible: Boolean,
    content: @Composable AnimatedVisibilityScope.() -> Unit,
) =
    AppExpandVisibility(visible, content)

@Composable
internal fun ScrollbarLazyColumnEntry(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListStateEntry(),
    contentPadding: PaddingValues = ZeroContentPadding,
    reverseLayout: Boolean = false,
    verticalArrangement: Arrangement.Vertical =
        if (!reverseLayout) Arrangement.Top
        else Arrangement.Bottom,
    horizontalAlignment: Alignment.Horizontal =
        Alignment.Start,
    flingBehavior: FlingBehavior =
        ScrollableDefaults.flingBehavior(),
    userScrollEnabled: Boolean = true,
    content: LazyListScope.() -> Unit,
) =
    ScrollbarLazyColumn(modifier, state, contentPadding, reverseLayout, verticalArrangement, horizontalAlignment, flingBehavior, userScrollEnabled, content)

@Composable
internal fun appClipboardManagerEntry(
): ClipboardManager =
    appClipboardManager()

@Composable
internal fun appLabelLargeStyleEntry(): TextStyle =
    appLabelLargeStyle()

@Composable
internal fun appExtraSmallShapeEntry(): Shape =
    appExtraSmallShape()

@Composable
internal fun appOnSurfaceColorEntry(): Color =
    appOnSurfaceColor()

@Composable
internal fun AppColumnSpaced12Entry(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) =
    AppColumnSpaced12(modifier, content)

@Composable
internal fun AppColumnCenteredEntry(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) =
    AppColumnCentered(modifier, content)

@Composable
internal fun AppTitleSmallTextEntry(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) =
    AppTitleSmallText(text, modifier, color, textAlign, overflow, maxLines)

@Composable
internal fun AppTitleSmallTextEntry(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = SharedColorUnspecified,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = SharedOverflowClip,
    maxLines: Int = SharedIntMaxValue,
) =
    AppTitleSmallText(text, modifier, color, textAlign, overflow, maxLines)

internal inline fun Context.safeStartActivityEntry(
    intent: Intent,
    failMessage: String = "打不开这个操作，可能没有可用的应用",
) =
    safeStartActivity(intent, failMessage)

@Composable
internal fun appCoroutineScopeEntry(): CoroutineScope =
    appCoroutineScope()

@Composable
private fun cachedThemeColorEntry(
    key: String,
    build: @Composable () -> Color,
): Color =
    cachedThemeColor(key, build)

@Composable
private fun cachedThemeStyleEntry(
    key: String,
    build: @Composable () ->
        TextStyle,
): TextStyle =
    cachedThemeStyle(key, build)

@Composable
private fun cachedThemeShapeEntry(
    key: String,
    build: @Composable () -> Shape,
): Shape =
    cachedThemeShape(key, build)

@Composable
internal fun appCardElevationEntry(): CardElevation =
    appCardElevation()

@Composable
internal fun ScrollbarLazyRowEntry(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListStateEntry(),
    contentPadding: PaddingValues = ZeroContentPadding,
    reverseLayout: Boolean = false,
    horizontalArrangement: Arrangement.Horizontal =
        if (!reverseLayout) Arrangement.Start
        else Arrangement.End,
    verticalAlignment: Alignment.Vertical = Alignment.Top,
    flingBehavior: FlingBehavior =
        ScrollableDefaults.flingBehavior(),
    userScrollEnabled: Boolean = true,
    content: LazyListScope.() -> Unit,
) =
    ScrollbarLazyRow(modifier, state, contentPadding, reverseLayout, horizontalArrangement, verticalAlignment, flingBehavior, userScrollEnabled, content)

private inline fun markImageFailedEntry(url: String) =
    markImageFailed(url)

@Composable
internal fun appSmallShapeEntry(): Shape =
    appSmallShape()

@Composable
internal fun AppAssistChipEntry(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) =
    AppAssistChip(onClick, label = label, modifier = modifier, enabled = enabled, leadingIcon = leadingIcon, trailingIcon = trailingIcon)

@Composable
internal fun appCardColorsEntry(
    containerColor: Color,
    contentColor: Color,
): CardColors =
    appCardColors(containerColor, contentColor = contentColor)

@Composable
internal fun appCardColorsEntry(
    containerColor: Color,
    disabledContainerColor: Color,
    disabledContentColor: Color,
): CardColors =
    appCardColors(containerColor, disabledContainerColor = disabledContainerColor, disabledContentColor = disabledContentColor)

@Composable
internal fun appCardColorsEntry(containerColor: Color): CardColors =
    appCardColors(containerColor)

@Composable
internal fun InstallButtonEntry(
    app: CatalogApp,
    installed: InstalledInfo?,
    download: DownloadState,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpen: () -> Unit,
    onCancel: () -> Unit = {},
    modifier: Modifier = Modifier,
) =
    InstallButton(app, installed, download, onDownload, onInstall = onInstall, onOpen = onOpen, onCancel = onCancel, modifier = modifier)

@Composable
private fun appTypographyEntry(): Typography =
    appTypography()

@Composable
internal fun AppButtonFullEntry(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) =
    AppButtonFull(onClick, modifier = modifier, enabled = enabled, content = content)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppTopAppBarEntry(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    windowInsets: WindowInsets =
        TopAppBarDefaults.windowInsets,
    scrollBehavior:
        TopAppBarScrollBehavior? = null,
) =
    AppTopAppBar(title, modifier = modifier, navigationIcon = navigationIcon, actions = actions, windowInsets = windowInsets, scrollBehavior = scrollBehavior)

internal inline fun RowScope.sharedWeightEntry(weight: Float): Modifier =
    sharedWeight(weight)

internal inline fun ColumnScope.sharedWeightEntry(weight: Float): Modifier =
    sharedWeight(weight)

@Composable
internal fun AppLoading20Entry() =
    AppLoading20()

@Composable
internal fun AppCheckboxEntry(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) =
    AppCheckbox(checked, onCheckedChange, modifier = modifier, enabled = enabled)

internal inline fun Context.safeOpenUrlEntry(rawUrl: String?) =
    safeOpenUrl(rawUrl)

@Composable
private fun appShapesEntry(): Shapes =
    appShapes()

private inline fun iconsDirEntry(
    context: Context,
): File =
    iconsDir(context)

@Composable
internal fun InfoChipEntry(label: String, icon: ImageVector? = null) =
    InfoChip(label, icon)

@Composable
internal fun AppBadgeEntry(
    containerColor: Color,
    contentColor: Color,
    content: @Composable RowScope.() -> Unit,
) =
    AppBadge(containerColor, contentColor, content)

internal inline fun isStaleEntry(
    app: CatalogApp,
    nowMillis: Long = nowMillisEntry(),
): Boolean =
    isStale(app = app, nowMillis = nowMillis)

internal suspend fun loadImageCachedEntry(
    context: Context,
    url: String,
    maxDimensionPx: Int = 1024,
): ImageBitmap? =
loadImageCached(context, url, maxDimensionPx)

internal inline fun peekImageCacheEntry(
    url: String,
    maxDimensionPx: Int,
): ImageBitmap? =
peekImageCache(url, maxDimensionPx)

@Composable
private fun <T : Any> sharedDefaultEntry(
    key: String,
    build: @Composable () -> T,
): T =
sharedDefault(key, build)

@Composable
private fun <T : Any> cachedBorderEntry(
    key: String,
    build: @Composable () -> T,
): T =
cachedBorder(key, build)

@Composable
private fun rememberScrollbarAlphaEntry() =
rememberScrollbarAlpha()

@Composable
internal fun appTitleSmallStyleEntry(): TextStyle =
appTitleSmallStyle()

@Composable
internal fun appOutlinedButtonColorsEntry(): ButtonColors =
appOutlinedButtonColors()

@Composable
internal fun appBackgroundColorEntry(): Color =
appBackgroundColor()

// v10.109.0 shared entries: UI direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

@Composable
internal fun <S> AnimatedContentEntry(
    targetState: S,
    modifier: Modifier = Modifier,
    transitionSpec: AnimatedContentTransitionScope<S>.() -> ContentTransform = {
        fadeIn() togetherWith fadeOut()
    },
    contentAlignment: Alignment = Alignment.TopStart,
    contentKey: (targetState: S) -> Any? = { it },
    label: String = "AnimatedContent",
    content: @Composable AnimatedContentScope.(targetState: S) -> Unit,
) =
    AnimatedContentDirect(targetState, modifier, transitionSpec, contentAlignment = contentAlignment, contentKey = contentKey, label = label, content = content)

@Composable
internal fun AppFlowRowEntry(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    maxItemsInEachRow: Int = Int.MAX_VALUE,
    content: @Composable FlowRowScope.() -> Unit,
) =
    AppFlowRowDirect(modifier, horizontalArrangement, verticalArrangement, maxItemsInEachRow, content)

@Composable
internal fun AppRowEntry(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalAlignment: Alignment.Vertical = Alignment.Top,
    content: @Composable RowScope.() -> Unit = {},
) =
    AppRowDirect(modifier = modifier, horizontalArrangement = horizontalArrangement, verticalAlignment = verticalAlignment, content = content)

@Composable
internal fun AppRowEntry(
    app: CatalogApp,
    installed: InstalledInfo?,
    download: DownloadState,
    favorite: Boolean = false,
    pinned: Boolean = false,
    compareSelected: Boolean = false,
    onToggleCompare: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    // row-favorite-toggle (v10.441.0):
    // null keeps the row as before.
    onToggleFavorite: (() -> Unit)? = null,
    highlightQuery: String = "",
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpen: () -> Unit,
    onCancel: () -> Unit = {},
) =
    AppRowDirect(app = app, installed = installed, download = download, favorite = favorite, pinned = pinned, compareSelected = compareSelected, onToggleCompare = onToggleCompare, onRemove = onRemove, onToggleFavorite = onToggleFavorite, highlightQuery = highlightQuery, modifier = modifier, onClick = onClick, onDownload = onDownload, onInstall = onInstall, onOpen = onOpen, onCancel = onCancel)

@Composable
private fun AppSpacerEntry(modifier: Modifier = Modifier) =
    AppSpacerDirect(modifier)

@Composable
internal fun AppTextEntry(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit =
        TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit =
        TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit =
        TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (
        TextLayoutResult,
    ) -> Unit = {},
    style: TextStyle =
        LocalTextStyle.current,
) =
    AppTextDirect(text, modifier, color, fontSize, fontStyle, fontWeight, fontFamily, letterSpacing, textDecoration, textAlign, lineHeight, overflow, softWrap, maxLines, minLines, onTextLayout, style = style)

@Composable
internal fun AppTextEntry(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit =
        TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit =
        TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit =
        TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (
        TextLayoutResult,
    ) -> Unit = {},
    style: TextStyle =
        LocalTextStyle.current,
) =
    AppTextDirect(text, modifier, color, fontSize, fontStyle, fontWeight, fontFamily, letterSpacing, textDecoration, textAlign, lineHeight, overflow, softWrap, maxLines, minLines, onTextLayout, style = style)

@Composable
internal fun BadgeEntry(
    modifier: Modifier = Modifier,
    containerColor: Color = BadgeDefaults.containerColor,
    contentColor: Color? = null,
    content: @Composable RowScope.() -> Unit = {},
) =
    BadgeDirect(modifier, containerColor, contentColor, content)

@Composable
internal fun CardEntry(
    modifier: Modifier = Modifier,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.cardColors(),
    elevation: CardElevation = CardDefaults.cardElevation(),
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit,
) =
    CardDirect(modifier = modifier, shape = shape, colors = colors, elevation = elevation, border = border, content = content)

@Composable
internal fun CardEntry(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.cardColors(),
    elevation: CardElevation = CardDefaults.cardElevation(),
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ColumnScope.() -> Unit,
) =
    CardDirect(onClick = onClick, modifier = modifier, enabled = enabled, shape = shape, colors = colors, elevation = elevation, border = border, interactionSource = interactionSource, content = content)

@Composable
internal fun EmptyStateEntry(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) =
    EmptyStateDirect(icon, title, subtitle, actionLabel, onAction)

@Composable
private fun IconEntry(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = appContentColor(),
) =
    IconDirect(imageVector, contentDescription, modifier, tint)

@Composable
internal fun MenuRowEntry(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) =
    MenuRowDirect(icon, title, subtitle, onClick)

@Composable
internal fun SectionTitleEntry(text: String) =
    SectionTitleDirect(text)

@Composable
internal fun SubTopBarEntry(
    title: String,
    onBack: () -> Unit,
) =
    SubTopBarDirect(title, onBack)

@Composable
internal fun SwitchRowEntry(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) =
    SwitchRowDirect(icon, title, subtitle, checked, onCheckedChange)

@Composable
internal fun TextButtonEntry(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shapes: ButtonShapes,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) =
    TextButtonDirect(onClick, modifier = modifier, enabled = enabled, shapes = shapes, colors = colors, elevation = elevation, border = border, contentPadding = contentPadding, interactionSource = interactionSource, content = content)

@Composable
internal fun animateFloatEntry(
    targetValue: Float,
    animationSpec:
        AnimationSpec<Float>,
    label: String,
): State<Float> =
    animateFloatDirect(targetValue, animationSpec, label)

internal inline fun Modifier.backgroundEntry(
    color: Color,
    shape: Shape =
        RectangleShape,
): Modifier =
    backgroundDirect(color = color, shape = shape)

internal inline fun Modifier.backgroundEntry(
    brush: Brush,
    shape: Shape =
        RectangleShape,
    alpha: Float = 1f,
): Modifier =
    backgroundDirect(brush = brush, shape = shape, alpha = alpha)

internal fun Modifier.clickableEntry(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier =
    clickableDirect(enabled, onClickLabel, role, onClick)

private inline fun Modifier.clipEntry(shape: Shape): Modifier =
    clipDirect(shape)

internal inline fun colorEntry(value: Long): Color =
    colorDirect(value)

internal inline fun Modifier.fillMaxSizeEntry(
    fraction: Float = 1f,
): Modifier =
    fillMaxSizeDirect(fraction)

private inline fun Modifier.fillMaxWidthEntry(
    fraction: Float = 1f,
): Modifier =
    fillMaxWidthDirect(fraction)

internal inline fun hapticsDoubleClickEntry() =
    hapticsDoubleClickDirect()

internal inline fun hapticsTickEntry() =
    hapticsTickDirect()

internal inline fun Modifier.heightEntry(
    height: Dp,
): Modifier =
    heightDirect(height)

internal inline fun Modifier.heightInEntry(
    min: Dp = Dp.Unspecified,
    max: Dp = Dp.Unspecified,
): Modifier =
    heightInDirect(min, max)

internal fun LazyListScope.itemEntry(
    key: Any? = null,
    contentType: Any? = null,
    content: @Composable LazyItemScope.() -> Unit,
) =
    itemDirect(key, contentType, content)

internal fun <T> LazyListScope.itemsEntry(
    list: List<T>,
    key: ((item: T) -> Any)? = null,
    contentType: ((item: T) -> Any?)? = null,
    itemContent: @Composable LazyItemScope.(item: T) -> Unit,
) =
    itemsDirect(list = list, key = key, contentType = contentType, itemContent = itemContent)

internal fun LazyListScope.itemsEntry(
    count: Int,
    key: ((index: Int) -> Any)? = null,
    contentType: ((index: Int) -> Any?)? = null,
    itemContent: @Composable LazyItemScope.(index: Int) -> Unit,
) =
    itemsDirect(count = count, key = key, contentType = contentType, itemContent = itemContent)

internal fun <T> LazyListScope.itemsIndexedEntry(
    list: List<T>,
    key: ((index: Int, item: T) -> Any)? = null,
    contentType: ((index: Int, item: T) -> Any?)? = null,
    itemContent: @Composable LazyItemScope.(
        index: Int,
        item: T,
    ) -> Unit,
) =
    itemsIndexedDirect(list, key, contentType = contentType, itemContent = itemContent)

@Composable
internal fun launchedEffectEntry(
    vararg keys: Any?,
    block: suspend CoroutineScope.() -> Unit,
) =
    launchedEffectDirect(*keys, block = block)

internal inline fun offsetEntry(x: Float, y: Float): Offset =
    offsetDirect(x, y)

internal inline fun Modifier.paddingEntry(
    all: Dp,
): Modifier =
    paddingDirect(all = all)

internal inline fun Modifier.paddingEntry(
    horizontal: Dp = 0.dp,
    vertical: Dp = 0.dp,
): Modifier =
    paddingDirect(horizontal = horizontal, vertical = vertical)

internal inline fun Modifier.paddingEntry(
    start: Dp = 0.dp,
    top: Dp = 0.dp,
    end: Dp = 0.dp,
    bottom: Dp = 0.dp,
): Modifier =
    paddingDirect(start = start, top = top, end = end, bottom = bottom)

internal inline fun Modifier.paddingEntry(
    paddingValues: PaddingValues,
): Modifier =
    paddingDirect(paddingValues = paddingValues)

private inline fun paddingValuesEntry(all: Dp): PaddingValues =
    paddingValuesDirect(all = all)

private inline fun paddingValuesEntry(
    horizontal: Dp = 0.dpEntry(),
    vertical: Dp = 0.dpEntry(),
): PaddingValues =
    paddingValuesDirect(horizontal = horizontal, vertical = vertical)

private inline fun paddingValuesEntry(
    start: Dp = 0.dpEntry(),
    top: Dp = 0.dpEntry(),
    end: Dp = 0.dpEntry(),
    bottom: Dp = 0.dpEntry(),
): PaddingValues =
    paddingValuesDirect(start = start, top = top, end = end, bottom = bottom)

internal inline fun paintEntry(flags: Int): Paint =
    paintDirect(flags)

internal inline fun paintEntry(): Paint =
    paintDirect()

internal inline fun rectFEntry(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
): RectF =
    rectFDirect(left, top, right, bottom)

internal inline fun rectFEntry(): RectF =
    rectFDirect()

@Composable
internal fun <T> rememberEntry(
    vararg keys: Any?,
    calculation: () -> T,
): T =
    rememberDirect(*keys, calculation = calculation)

@Composable
internal fun rememberLazyListStateEntry(): LazyListState =
    rememberLazyListStateDirect()

@Composable
internal fun <T : Any> rememberSaveableEntry(
    vararg inputs: Any?,
    saver: Saver<T, out Any> = autoSaver(),
    key: String? = null,
    init: () -> T,
): T =
    rememberSaveableDirect(*inputs, saver = saver, key = key, init = init)

@Composable
internal fun <T> rememberSaveableEntry(
    vararg inputs: Any?,
    stateSaver: Saver<T, out Any>,
    key: String? = null,
    init: () -> MutableState<T>,
): MutableState<T> =
    rememberSaveableDirect(*inputs, stateSaver = stateSaver, key = key, init = init)

internal inline fun roundedCornerShapeEntry(
    size: Dp,
): RoundedCornerShape =
    roundedCornerShapeDirect(size = size)

internal inline fun roundedCornerShapeEntry(
    percent: Int,
): RoundedCornerShape =
    roundedCornerShapeDirect(percent = percent)

internal inline fun roundedCornerShapeEntry(
    topStart: Dp,
    topEnd: Dp,
    bottomEnd: Dp,
    bottomStart: Dp,
): RoundedCornerShape =
    roundedCornerShapeDirect(topStart = topStart, topEnd = topEnd, bottomEnd = bottomEnd, bottomStart = bottomStart)

internal fun Modifier.semanticsEntry(
    mergeDescendants: Boolean = false,
    properties: SemanticsPropertyReceiver.() -> Unit,
): Modifier =
    semanticsDirect(mergeDescendants, properties)

internal inline fun sendIntentEntry(): Intent =
    sendIntentDirect()

private inline fun spacedByEntry(
    space: Dp,
): Arrangement.HorizontalOrVertical =
    spacedByDirect(space)

internal inline fun Color.toArgbEntry(): Int =
    toArgbDirect()

internal inline fun toastMakeTextEntry(
    context: Context,
    text: CharSequence,
    duration: Int,
): Toast =
    toastMakeTextDirect(context, text, duration)

internal fun Modifier.toggleableEntry(
    value: Boolean,
    enabled: Boolean = true,
    role: Role? = null,
    onValueChange: (Boolean) -> Unit,
): Modifier =
    toggleableDirect(value, enabled, role, onValueChange)

internal inline fun uriParseEntry(uriString: String): Uri =
    uriParseDirect(uriString)

private inline fun Modifier.widthEntry(
    width: Dp,
): Modifier =
    widthDirect(width)

internal inline fun Modifier.widthInEntry(
    min: Dp = Dp.Unspecified,
    max: Dp = Dp.Unspecified,
): Modifier =
    widthInDirect(min, max)

// v10.111.0 shared entries: Modifier size/then
// spellings written once. Each forwards to the
// exact Direct spelling it replaced; sizes,
// order and layout unchanged.
internal inline fun Modifier.sizeEntry(size: Dp): Modifier =
    sizeDirect(size)

internal inline fun Modifier.sizeEntry(
    width: Dp,
    height: Dp,
): Modifier = sizeDirect(width, height)

internal inline fun Modifier.sizeEntry(size: DpSize): Modifier =
    sizeDirect(size)

internal inline fun Modifier.thenEntry(
    other: Modifier,
): Modifier = thenDirect(other)

// v10.113.0 shared entries: remaining
// direct spellings written once.
// written once. Signatures extracted
// verbatim from the originals (inline/
// suspend kept); each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

internal inline fun Modifier.aspectRatioEntry(
    ratio: Float,
    matchHeightConstraintsFirst: Boolean = false,
): Modifier =
    aspectRatioDirect(ratio, matchHeightConstraintsFirst)

private inline fun Modifier.fillMaxHeightEntry(
    fraction: Float = 1f,
): Modifier =
    fillMaxHeightDirect(fraction)

private inline fun Modifier.horizontalScrollEntry(
    state: ScrollState,
    enabled: Boolean = true,
    flingBehavior: FlingBehavior? = null,
    reverseScrolling: Boolean = false,
): Modifier =
    horizontalScrollDirect(state, enabled, flingBehavior, reverseScrolling)

internal inline fun Modifier.nestedScrollEntry(
    connection:
        NestedScrollConnection,
    dispatcher:
        NestedScrollDispatcher =
        androidx.compose.ui.input.nestedscroll
            .NestedScrollDispatcher(),
): Modifier =
    nestedScrollDirect(connection, dispatcher)

private inline fun Modifier.verticalScrollEntry(
    state: ScrollState,
    enabled: Boolean = true,
    flingBehavior: FlingBehavior? = null,
    reverseScrolling: Boolean = false,
): Modifier =
    verticalScrollDirect(state, enabled, flingBehavior, reverseScrolling)

// v10.114.0 shared entries: full-parameter
// AppColumn/AppBox/AppButton family spellings
// written once. Signatures copied verbatim
// from the Direct definitions (defaults and
// trailing content lambda kept); each forwards
// named arguments to the exact original. Same
// values, same look and behaviour.
@Composable
internal fun AppColumnAllEntry(
    modifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    AppColumnDirect(
        modifier,
        verticalArrangement,
        horizontalAlignment,
        content
    )
}

@Composable
private fun AppBoxAllEntry(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    propagateMinConstraints: Boolean = false,
    content: @Composable BoxScope.() -> Unit = {},
) {
    AppBoxDirect(
        modifier,
        contentAlignment,
        propagateMinConstraints,
        content
    )
}

@Composable
private fun AppButtonAllEntry(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shapes: ButtonShapes? = null,
    colors: ButtonColors? = null,
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues? = null,
    interactionSource:
        androidx.compose.foundation.interaction
            .MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    AppButtonDirect(
        onClick,
        modifier = modifier,
        enabled = enabled,
        shapes = shapes,
        colors = colors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
internal fun AppOutlinedButtonAllEntry(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shapes: ButtonShapes? = null,
    colors: ButtonColors? = null,
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues? = null,
    interactionSource:
        androidx.compose.foundation.interaction
            .MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    AppOutlinedButtonDirect(
        onClick,
        modifier = modifier,
        enabled = enabled,
        shapes = shapes,
        colors = colors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
private fun AppTextButtonAllEntry(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shapes: ButtonShapes? = null,
    colors: ButtonColors? = null,
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues? = null,
    interactionSource:
        androidx.compose.foundation.interaction
            .MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    AppTextButtonDirect(
        onClick,
        modifier = modifier,
        enabled = enabled,
        shapes = shapes,
        colors = colors,
        elevation = elevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

// v10.115.0 shared entries: bare Column { }
// Row { } spellings written once. The
// ColumnScope/RowScope content receiver is
// preserved exactly; same values, same look
// and behaviour.
@Composable
internal fun AppColumnBareEntry(
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(content = content)
}

// selectable-text (v10.526.0): long-form reading
// surfaces (detail intro and release notes,
// version-history notes, changelog notes, help
// answers, license explanations, about history)
// wrap their text in the official
// SelectionContainer so a long press selects and
// copies, the standard Android reading gesture.
// Short labels, list rows and button text stay
// unwrapped: a long press there must not fight
// the row tap, and lists carry no selection
// registrar overhead. Look, order and sizes are
// unchanged; selection eats only the long press.
@Composable
internal fun AppSelectableTextEntry(
    content: @Composable () -> Unit,
) {
    SelectionContainer(content = content)
}

