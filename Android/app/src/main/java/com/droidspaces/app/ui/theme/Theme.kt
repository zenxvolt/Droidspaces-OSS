package com.droidspaces.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * The palette, or the wallpaper, only colours what is active or asks to be tapped: every surface and
 * every text on one is a neutral grey, the same in all themes.
 */
private fun ColorScheme.neutral(dark: Boolean): ColorScheme = if (dark) copy(
    background = Color(0xFF141517), onBackground = Color(0xFFEDEDED),
    surface = Color(0xFF141517), onSurface = Color(0xFFEDEDED),
    surfaceVariant = Color(0xFF2C2F33), onSurfaceVariant = Color(0xFFA6A7AA),
    secondaryContainer = Color(0xFF393D43), onSecondaryContainer = Color(0xFFEDEDED),
    inverseSurface = Color(0xFFEDEDED), inverseOnSurface = Color(0xFF1F2124),
    outline = Color(0xFF7D8085), outlineVariant = Color(0xFF2E3135),
    surfaceBright = Color(0xFF34373B), surfaceDim = Color(0xFF141517),
    surfaceContainerLowest = Color(0xFF0E0F10), surfaceContainerLow = Color(0xFF1A1B1E),
    surfaceContainer = Color(0xFF1F2124), surfaceContainerHigh = Color(0xFF25272B),
    surfaceContainerHighest = Color(0xFF2F3236),
) else copy(
    background = Color(0xFFF7F7F7), onBackground = Color(0xFF1A1A1A),
    surface = Color(0xFFF7F7F7), onSurface = Color(0xFF1A1A1A),
    surfaceVariant = Color(0xFFEBEBEB), onSurfaceVariant = Color(0xFF66676A),
    secondaryContainer = Color(0xFFE4E5E7), onSecondaryContainer = Color(0xFF1A1A1A),
    inverseSurface = Color(0xFF2C2D2F), inverseOnSurface = Color(0xFFF4F4F4),
    outline = Color(0xFF85868A), outlineVariant = Color(0xFFEBEBEB),
    surfaceBright = Color(0xFFFFFFFF), surfaceDim = Color(0xFFDEDEDE),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainer = Color(0xFFF7F7F7), surfaceContainerHigh = Color(0xFFF2F2F2),
    surfaceContainerHighest = Color(0xFFEEEEEF),
)

/** Light: white rows on a tinted screen, as in Android's Settings. Material has it the other way round. */
private fun ColorScheme.withLightRows(): ColorScheme = copy(
    background = surfaceContainer,
    surface = surfaceContainer,
    surfaceContainer = surfaceContainerLowest,
)

/**
 * AMOLED: a black screen with rows one step darker. Dialogs, sheets and menus keep the dark theme's
 * colours: nothing has an outline, so one step darker too, they would hide the rows on them.
 */
private fun ColorScheme.amoled(): ColorScheme = copy(
    background = AMOLED_BLACK,
    surface = AMOLED_BLACK,
    surfaceContainerLowest = AMOLED_BLACK,
    surfaceContainerLow = surfaceContainerLowest,
    surfaceContainer = surfaceContainerLow,
)

/**
 * How many dark themes are on screen: the app's own, and the one a page brings along, like the black
 * terminal's in a light app. The window has one set of system bars, so only its activity sets them,
 * by this. A count, because a page that slides away is still there when the next one is.
 */
val LocalDarkThemes = staticCompositionLocalOf { mutableIntStateOf(0) }

@Composable
fun DroidspacesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    amoledMode: Boolean = false,
    themePalette: ThemePalette = ThemePalette.OCEAN,
    systemFont: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current

    val colorScheme = remember(darkTheme, dynamicColor, amoledMode, themePalette, context) {
        val dynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        if (darkTheme) {
            val dark = (if (dynamic) dynamicDarkColorScheme(context) else themePalette.fixedDark).neutral(dark = true)
            if (amoledMode) dark.amoled() else dark
        } else {
            (if (dynamic) dynamicLightColorScheme(context) else themePalette.fixedLight).neutral(dark = false).withLightRows()
        }
    }

    if (darkTheme) {
        val darkThemes = LocalDarkThemes.current
        DisposableEffect(darkThemes) {
            darkThemes.intValue++
            onDispose { darkThemes.intValue-- }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        // Its springs do not visibly overshoot: nothing in this app bounces
        motionScheme = MotionScheme.standard(),
        typography = if (systemFont) SystemTypography else Typography,
        content = content
    )
}
