package io.github.abhijithreji.playr.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = PlayrAccentColor,
    onPrimary = Color(0xFF1A1105),
    primaryContainer = PlayrPanelAltColor,
    onPrimaryContainer = PlayrAccentColor,
    secondary = PlayrAccentSoftColor,
    onSecondary = Color(0xFF1A1105),
    tertiary = GoldLight,
    background = PlayrBgColor,
    onBackground = PlayrTextColor,
    surface = PlayrBgColor,
    onSurface = PlayrTextColor,
    surfaceVariant = PlayrPanelAltColor,
    onSurfaceVariant = PlayrMutedColor,
    surfaceContainerLowest = PlayrBgColor,
    surfaceContainerLow = PlayrPanelColor,
    surfaceContainer = PlayrPanelColor,
    surfaceContainerHigh = PlayrPanelAltColor,
    surfaceContainerHighest = PlayrLineColor,
    outline = PlayrLineColor,
    outlineVariant = PlayrLineColor
)

private val LightColorScheme = lightColorScheme(
    primary = PlayrAccentColor,
    secondary = DeepGreen,
    tertiary = Gold,
    background = Paper,
    surface = Paper,
    surfaceContainer = LightSurface
)

@OptIn(ExperimentalMaterial3Api::class)
private val PlayrDarkRipple = RippleConfiguration(
    color = PlayrTextColor,
    rippleAlpha = RippleAlpha(
        draggedAlpha = 0.08f,
        focusedAlpha = 0.08f,
        hoveredAlpha = 0.06f,
        pressedAlpha = 0.10f
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayRTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography
    ) {
        if (darkTheme) {
            CompositionLocalProvider(
                LocalContentColor provides PlayrTextColor,
                LocalRippleConfiguration provides PlayrDarkRipple,
                content = content
            )
        } else {
            content()
        }
    }
}
