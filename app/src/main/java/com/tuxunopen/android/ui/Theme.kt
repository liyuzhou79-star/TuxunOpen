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
    primary = Color(0xFF1B5E20),
    primaryContainer = Color(0xFFC8E6C9),
    onPrimaryContainer = Color(0xFF002200),
    secondary = Color(0xFF455A4E),
    tertiary = Color(0xFF5D4037),
    darkPrimary = Color(0xFFA5D6A7),
    darkPrimaryContainer = Color(0xFF1B5E20),
    darkOnPrimaryContainer = Color(0xFFC8E6C9),
)

private fun lightScheme(p: Palette): ColorScheme = lightColorScheme(
    primary = p.primary,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = p.primaryContainer,
    onPrimaryContainer = p.onPrimaryContainer,
    secondary = p.secondary,
    secondaryContainer = Color(0xFFD7E8DB),
    onSecondaryContainer = Color(0xFF0E1F14),
    tertiary = p.tertiary,
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF4F7F4),
    surface = Color(0xFFF4F7F4),
    surfaceContainerLow = Color(0xFFEFF4EF),
    surfaceContainer = Color(0xFFE8EEE8),
    surfaceContainerHigh = Color(0xFFE2E9E2),
    onSurface = Color(0xFF191C19),
    onSurfaceVariant = Color(0xFF424940),
    outline = Color(0xFF72796F),
)

private fun darkScheme(p: Palette): ColorScheme = darkColorScheme(
    primary = p.darkPrimary,
    onPrimary = Color(0xFF003300),
    primaryContainer = p.darkPrimaryContainer,
    onPrimaryContainer = p.darkOnPrimaryContainer,
    secondary = Color(0xFFBCCBBB),
    secondaryContainer = Color(0xFF33473A),
    onSecondaryContainer = Color(0xFFD7E8DB),
    tertiary = Color(0xFFD7C2B8),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF101410),
    surface = Color(0xFF101410),
    surfaceContainerLow = Color(0xFF171C17),
    surfaceContainer = Color(0xFF1B211B),
    surfaceContainerHigh = Color(0xFF252B25),
    onSurface = Color(0xFFE1E4DE),
    onSurfaceVariant = Color(0xFFC2C8BF),
    outline = Color(0xFF8C938A),
)

/** Expressive 形状档：只用 shapes token，UI 代码里不手写圆角（Beta 样板）。 */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dpDirect()),
    small = RoundedCornerShape(8.dpDirect()),
    medium = RoundedCornerShape(12.dpDirect()),
    large = RoundedCornerShape(20.dpDirect()),
    largeIncreased = RoundedCornerShape(24.dpDirect()),
    extraLarge = RoundedCornerShape(28.dpDirect()),
    extraLargeIncreased = RoundedCornerShape(36.dpDirect()),
    extraExtraLarge = RoundedCornerShape(44.dpDirect()),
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
    val context = appContext()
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
                background = Color(0xFF000000),
                surface = Color(0xFF000000),
                surfaceDim = Color(0xFF000000),
                surfaceContainerLowest =
                    Color(0xFF000000),
                surfaceContainerLow =
                    Color(0xFF0A0A0A),
                surfaceContainer = Color(0xFF111111),
                surfaceContainerHigh =
                    Color(0xFF1A1A1A),
                surfaceContainerHighest =
                    Color(0xFF222222),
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
