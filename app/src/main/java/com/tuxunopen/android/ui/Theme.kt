@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui

import com.tuxunopen.android.data.dpDirect
import com.tuxunopen.android.data.SharedSdkInt
import com.tuxunopen.android.data.SharedVersionCodeS
import androidx.compose.runtime.Immutable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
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
    primary = colorDirect(0xFF1B5E20),
    primaryContainer = colorDirect(0xFFC8E6C9),
    onPrimaryContainer = colorDirect(0xFF002200),
    secondary = colorDirect(0xFF455A4E),
    tertiary = colorDirect(0xFF5D4037),
    darkPrimary = colorDirect(0xFFA5D6A7),
    darkPrimaryContainer = colorDirect(0xFF1B5E20),
    darkOnPrimaryContainer = colorDirect(0xFFC8E6C9),
)

private fun lightScheme(p: Palette): ColorScheme = lightColorScheme(
    primary = p.primary,
    onPrimary = colorDirect(0xFFFFFFFF),
    primaryContainer = p.primaryContainer,
    onPrimaryContainer = p.onPrimaryContainer,
    secondary = p.secondary,
    secondaryContainer = colorDirect(0xFFD7E8DB),
    onSecondaryContainer = colorDirect(0xFF0E1F14),
    tertiary = p.tertiary,
    error = colorDirect(0xFFBA1A1A),
    onError = colorDirect(0xFFFFFFFF),
    errorContainer = colorDirect(0xFFFFDAD6),
    onErrorContainer = colorDirect(0xFF410002),
    background = colorDirect(0xFFF4F7F4),
    surface = colorDirect(0xFFF4F7F4),
    surfaceContainerLow = colorDirect(0xFFEFF4EF),
    surfaceContainer = colorDirect(0xFFE8EEE8),
    surfaceContainerHigh = colorDirect(0xFFE2E9E2),
    onSurface = colorDirect(0xFF191C19),
    onSurfaceVariant = colorDirect(0xFF424940),
    outline = colorDirect(0xFF72796F),
)

private fun darkScheme(p: Palette): ColorScheme = darkColorScheme(
    primary = p.darkPrimary,
    onPrimary = colorDirect(0xFF003300),
    primaryContainer = p.darkPrimaryContainer,
    onPrimaryContainer = p.darkOnPrimaryContainer,
    secondary = colorDirect(0xFFBCCBBB),
    secondaryContainer = colorDirect(0xFF33473A),
    onSecondaryContainer = colorDirect(0xFFD7E8DB),
    tertiary = colorDirect(0xFFD7C2B8),
    error = colorDirect(0xFFFFB4AB),
    onError = colorDirect(0xFF690005),
    errorContainer = colorDirect(0xFF93000A),
    onErrorContainer = colorDirect(0xFFFFDAD6),
    background = colorDirect(0xFF101410),
    surface = colorDirect(0xFF101410),
    surfaceContainerLow = colorDirect(0xFF171C17),
    surfaceContainer = colorDirect(0xFF1B211B),
    surfaceContainerHigh = colorDirect(0xFF252B25),
    onSurface = colorDirect(0xFFE1E4DE),
    onSurfaceVariant = colorDirect(0xFFC2C8BF),
    outline = colorDirect(0xFF8C938A),
)

/** Expressive 形状档：只用 shapes token，UI 代码里不手写圆角（Beta 样板）。 */
val AppShapes = Shapes(
    extraSmall = roundedCornerShapeDirect(4.dpDirect()),
    small = roundedCornerShapeDirect(8.dpDirect()),
    medium = roundedCornerShapeDirect(12.dpDirect()),
    large = roundedCornerShapeDirect(20.dpDirect()),
    largeIncreased = roundedCornerShapeDirect(24.dpDirect()),
    extraLarge = roundedCornerShapeDirect(28.dpDirect()),
    extraLargeIncreased = roundedCornerShapeDirect(36.dpDirect()),
    extraExtraLarge = roundedCornerShapeDirect(44.dpDirect()),
)

@Composable
fun TuxunOpenTheme(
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
    val colorScheme: ColorScheme = rememberDirect(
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
                background = colorDirect(0xFF000000),
                surface = colorDirect(0xFF000000),
                surfaceDim = colorDirect(0xFF000000),
                surfaceContainerLowest =
                    colorDirect(0xFF000000),
                surfaceContainerLow =
                    colorDirect(0xFF0A0A0A),
                surfaceContainer = colorDirect(0xFF111111),
                surfaceContainerHigh =
                    colorDirect(0xFF1A1A1A),
                surfaceContainerHighest =
                    colorDirect(0xFF222222),
            )
        } else {
            baseScheme
        }
    }
    val motionScheme = rememberDirect {
        MotionScheme.expressive()
    }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val factor = when {
        fontScale != 1f -> fontScale
        largeFont -> 1.18f
        else -> 1f
    }
    val scaled = rememberDirect(density, factor) {
        androidx.compose.ui.unit.Density(
            density = density.density,
            fontScale = density.fontScale * factor,
        )
    }
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides scaled,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = motionScheme,
            shapes = AppShapes,
            content = content,
        )
    }
}
