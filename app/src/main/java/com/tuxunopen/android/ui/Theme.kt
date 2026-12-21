@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

import com.tuxunopen.android.data.dpEntry
import com.tuxunopen.android.data.SharedSdkInt
import com.tuxunopen.android.data.SharedVersionCodeS
import androidx.compose.runtime.Immutable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * 全 App 唯一主题入口，照 Beta M2E 样板写法：
 * MaterialExpressiveTheme + MotionScheme.expressive()，
 * 颜色只用 lightColorScheme()/darkColorScheme() 拼，
 * 形状只用 shapes token；色值只许出现在这一个文件里。
 * 品牌色走黑猫图标的黑白 + 分支绿点缀。
 */
@Immutable
private data class Palette(
    val primary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val tertiary: Color,
    val darkPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkOnPrimaryContainer: Color,
)

private val CatPalette = Palette(
    primary = colorEntry(0xFF1B5E20),
    primaryContainer = colorEntry(0xFFC8E6C9),
    onPrimaryContainer = colorEntry(0xFF002200),
    secondary = colorEntry(0xFF455A4E),
    tertiary = colorEntry(0xFF5D4037),
    darkPrimary = colorEntry(0xFFA5D6A7),
    darkPrimaryContainer = colorEntry(0xFF1B5E20),
    darkOnPrimaryContainer = colorEntry(0xFFC8E6C9),
)

private inline fun lightScheme(p: Palette): ColorScheme = lightColorScheme(
    primary = p.primary,
    onPrimary = colorEntry(0xFFFFFFFF),
    primaryContainer = p.primaryContainer,
    onPrimaryContainer = p.onPrimaryContainer,
    secondary = p.secondary,
    secondaryContainer = colorEntry(0xFFD7E8DB),
    onSecondaryContainer = colorEntry(0xFF0E1F14),
    tertiary = p.tertiary,
    error = colorEntry(0xFFBA1A1A),
    onError = colorEntry(0xFFFFFFFF),
    errorContainer = colorEntry(0xFFFFDAD6),
    onErrorContainer = colorEntry(0xFF410002),
    background = colorEntry(0xFFF4F7F4),
    surface = colorEntry(0xFFF4F7F4),
    surfaceContainerLow = colorEntry(0xFFEFF4EF),
    surfaceContainer = colorEntry(0xFFE8EEE8),
    surfaceContainerHigh = colorEntry(0xFFE2E9E2),
    onSurface = colorEntry(0xFF191C19),
    onSurfaceVariant = colorEntry(0xFF424940),
    outline = colorEntry(0xFF72796F),
)

private inline fun darkScheme(p: Palette): ColorScheme = darkColorScheme(
    primary = p.darkPrimary,
    onPrimary = colorEntry(0xFF003300),
    primaryContainer = p.darkPrimaryContainer,
    onPrimaryContainer = p.darkOnPrimaryContainer,
    secondary = colorEntry(0xFFBCCBBB),
    secondaryContainer = colorEntry(0xFF33473A),
    onSecondaryContainer = colorEntry(0xFFD7E8DB),
    tertiary = colorEntry(0xFFD7C2B8),
    error = colorEntry(0xFFFFB4AB),
    onError = colorEntry(0xFF690005),
    errorContainer = colorEntry(0xFF93000A),
    onErrorContainer = colorEntry(0xFFFFDAD6),
    background = colorEntry(0xFF101410),
    surface = colorEntry(0xFF101410),
    surfaceContainerLow = colorEntry(0xFF171C17),
    surfaceContainer = colorEntry(0xFF1B211B),
    surfaceContainerHigh = colorEntry(0xFF252B25),
    onSurface = colorEntry(0xFFE1E4DE),
    onSurfaceVariant = colorEntry(0xFFC2C8BF),
    outline = colorEntry(0xFF8C938A),
)

/** Expressive 形状档：只用 shapes token，UI 代码里不手写圆角（Beta 样板）。 */
private val AppShapes = Shapes(
    extraSmall = roundedCornerShapeEntry(4.dpEntry()),
    small = roundedCornerShapeEntry(8.dpEntry()),
    medium = roundedCornerShapeEntry(12.dpEntry()),
    large = roundedCornerShapeEntry(20.dpEntry()),
    largeIncreased = roundedCornerShapeEntry(24.dpEntry()),
    extraLarge = roundedCornerShapeEntry(28.dpEntry()),
    extraLargeIncreased = roundedCornerShapeEntry(36.dpEntry()),
    extraExtraLarge = roundedCornerShapeEntry(44.dpEntry()),
)

@Composable
internal fun TuxunOpenTheme(
    dynamicColor: Boolean = true,
    largeFont: Boolean = false,
    // Three-step accessibility scale factor (1f / 1.18f / 1.35f).
    // Before the content lambda so trailing-lambda call sites keep
    // binding to content. When set, it wins over largeFont.
    fontScale: Float = 1f,
    darkTheme: Boolean = isSystemInDarkTheme(),
    // AMOLED pure-black dark (v0.8.0): only bites when darkTheme is
    // on; before content so trailing-lambda call sites keep binding.
    amoled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = appContextEntry()
    // Perf (v10.24.0): the root recomposes on
    // download ticks and tab switches, and every
    // pass rebuilt the whole color scheme
    // (dynamic schemes re-read system resources),
    // the motion scheme and the scaled density.
    // Remembered by the exact inputs; a settings
    // or dark-mode change rebuilds, and a fresh
    // activity (wallpaper/config change) starts
    // with an empty composition anyway. Same
    // colors, shapes, motion and font factor.
    val colorScheme: ColorScheme = rememberEntry(
        dynamicColor, darkTheme, amoled,
    ) {
        val baseScheme: ColorScheme = when {
            dynamicColor &&
                SharedSdkInt >=
                SharedVersionCodeS -> {
                if (darkTheme) {
                    dynamicDarkColorScheme(context)
                } else {
                    dynamicLightColorScheme(context)
                }
            }
            darkTheme -> darkScheme(CatPalette)
            else -> lightScheme(CatPalette)
        }
        // AMOLED: same roles, backgrounds/surfaces
        // dropped to pure black so OLED pixels can
        // actually turn off. Containers keep a hair
        // of lift so cards still read as cards.
        if (darkTheme && amoled) {
            baseScheme.copy(
                background = colorEntry(0xFF000000),
                surface = colorEntry(0xFF000000),
                surfaceDim = colorEntry(0xFF000000),
                surfaceContainerLowest =
                    colorEntry(0xFF000000),
                surfaceContainerLow =
                    colorEntry(0xFF0A0A0A),
                surfaceContainer = colorEntry(0xFF111111),
                surfaceContainerHigh =
                    colorEntry(0xFF1A1A1A),
                surfaceContainerHighest =
                    colorEntry(0xFF222222),
            )
        } else {
            baseScheme
        }
    }
    val motionScheme = rememberEntry {
        MotionScheme.expressive()
    }
    val density = LocalDensity.current
    val factor = when {
        fontScale != 1f -> fontScale
        largeFont -> 1.18f
        else -> 1f
    }
    val scaled = rememberEntry(density, factor) {
        Density(
            density = density.density,
            fontScale = density.fontScale * factor,
        )
    }
    CompositionLocalProvider(
        LocalDensity provides scaled,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = motionScheme,
            shapes = AppShapes,
            content = content,
        )
    }
}
