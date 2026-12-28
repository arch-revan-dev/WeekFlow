package com.weekflow.app.core.designsystem

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.weekflow.app.domain.model.AppSurfaceStyle
import com.weekflow.app.domain.model.AppThemeMode

@Immutable
data class IosColors(
    val background: Color,
    val card: Color,
    val cardSecondary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val separator: Color,
    val accent: Color,
    val isDark: Boolean = false,
    val textMuted: Color = textSecondary
)

val LocalIosColors = staticCompositionLocalOf {
    IosColors(
        background = IosLightBackground,
        card = IosLightCard,
        cardSecondary = IosLightCardSecondary,
        textPrimary = IosLightTextPrimary,
        textSecondary = IosLightTextSecondary,
        separator = IosLightSeparator,
        accent = IosBlue,
        isDark = false,
        textMuted = IosLightTextMuted
    )
}

private val LightIosColors = IosColors(
    background = IosLightBackground,
    card = IosLightCard,
    cardSecondary = IosLightCardSecondary,
    textPrimary = IosLightTextPrimary,
    textSecondary = IosLightTextSecondary,
    separator = IosLightSeparator,
    accent = IosBlue,
    isDark = false,
    textMuted = IosLightTextMuted
)

private val DarkIosColors = IosColors(
    background = IosDarkBackground,
    card = IosDarkCard,
    cardSecondary = IosDarkCardSecondary,
    textPrimary = IosDarkTextPrimary,
    textSecondary = IosDarkTextSecondary,
    separator = IosDarkSeparator,
    accent = IosBlueDark,
    isDark = true,
    textMuted = IosDarkTextMuted
)

private val LightMaterialColorScheme = lightColorScheme(
    primary = IosBlue,
    onPrimary = Color.White,
    background = IosLightBackground,
    onBackground = IosLightTextPrimary,
    surface = IosLightCard,
    onSurface = IosLightTextPrimary,
    surfaceVariant = IosLightCardSecondary,
    onSurfaceVariant = IosLightTextSecondary,
    outline = Color(0xFFD1D1D6),
    outlineVariant = IosLightSeparator
)

private val DarkMaterialColorScheme = darkColorScheme(
    primary = IosBlueDark,
    onPrimary = Color.White,
    background = IosDarkBackground,
    onBackground = IosDarkTextPrimary,
    surface = IosDarkCard,
    onSurface = IosDarkTextPrimary,
    surfaceVariant = IosDarkCardSecondary,
    onSurfaceVariant = IosDarkTextSecondary,
    outline = Color(0xFF545458),
    outlineVariant = IosDarkSeparator
)

@Composable
fun iosSwitchColors(): SwitchColors {
    val isDark = LocalIosColors.current.isDark
    return SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = IosGreen,
        checkedBorderColor = Color.Transparent,
        uncheckedThumbColor = Color.White,
        uncheckedTrackColor = if (isDark) Color(0xFF48484C) else Color(0xFFE5E5EA),
        uncheckedBorderColor = Color.Transparent,
        disabledCheckedThumbColor = Color.White.copy(alpha = 0.6f),
        disabledCheckedTrackColor = IosGreen.copy(alpha = 0.4f),
        disabledUncheckedThumbColor = Color.White.copy(alpha = 0.5f),
        disabledUncheckedTrackColor = if (isDark) Color(0xFF3A3A3C) else Color(0xFFE5E5EA).copy(alpha = 0.6f)
    )
}

@Composable
fun iosPrimaryButtonColors(containerColor: Color = LocalIosColors.current.accent): ButtonColors {
    val isDark = LocalIosColors.current.isDark
    return ButtonDefaults.buttonColors(
        containerColor = containerColor,
        contentColor = Color.White,
        disabledContainerColor = if (isDark) containerColor.copy(alpha = 0.32f) else containerColor.copy(alpha = 0.38f),
        disabledContentColor = Color.White.copy(alpha = 0.55f)
    )
}

val LocalAppSurfaceStyle = staticCompositionLocalOf { AppSurfaceStyle.SOLID }
val LocalBottomBarOverlayPadding = staticCompositionLocalOf { 0.dp }

private val GlassLightIosColors = IosColors(
    background = Color(0xFFEFF1F6),
    card = Color(0xEBFFFFFF),
    cardSecondary = Color(0xBFE6EAF2),
    textPrimary = IosLightTextPrimary,
    textSecondary = IosLightTextSecondary,
    separator = Color(0xFFD5DAE4),
    accent = IosBlue,
    isDark = false,
    textMuted = IosLightTextMuted
)

private val GlassDarkIosColors = IosColors(
    background = Color(0xFF07080B),
    card = Color(0xCC16181E),
    cardSecondary = Color(0xB821242D),
    textPrimary = IosDarkTextPrimary,
    textSecondary = IosDarkTextSecondary,
    separator = Color(0xFF2B2E38),
    accent = IosBlueDark,
    isDark = true,
    textMuted = IosDarkTextMuted
)

/**
 * Applies a calm, unified translucent optical surface with a subtle top-lit sheen and hairline rim
 * when [surfaceStyle] is [AppSurfaceStyle.GLASS]; falls back to the standard solid card otherwise.
 */
fun Modifier.weekFlowCardSurface(
    shape: Shape,
    solidBackground: Color,
    solidBorderColor: Color? = null,
    isDark: Boolean,
    surfaceStyle: AppSurfaceStyle
): Modifier {
    if (surfaceStyle != AppSurfaceStyle.GLASS) {
        return this
            .clip(shape)
            .background(solidBackground)
            .then(
                if (solidBorderColor != null) Modifier.border(0.8.dp, solidBorderColor, shape)
                else Modifier
            )
    }

    val glassFill = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xD920232C),
                Color(0xC714161C)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xF5FFFFFF),
                Color(0xDDF4F6FB)
            )
        )
    }

    val hairlineRim = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.12f),
                Color.White.copy(alpha = 0.04f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.68f),
                Color.Black.copy(alpha = 0.06f)
            )
        )
    }

    return this
        .clip(shape)
        .background(glassFill)
        .border(width = 0.75.dp, brush = hairlineRim, shape = shape)
}

@Composable
fun WeekFlowTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    surfaceStyle: AppSurfaceStyle = AppSurfaceStyle.SOLID,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val iosColors = when {
        surfaceStyle == AppSurfaceStyle.GLASS && isDark -> GlassDarkIosColors
        surfaceStyle == AppSurfaceStyle.GLASS && !isDark -> GlassLightIosColors
        isDark -> DarkIosColors
        else -> LightIosColors
    }
    val materialColors = if (isDark) DarkMaterialColorScheme else LightMaterialColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !isDark
                insetsController.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalIosColors provides iosColors,
        LocalAppSurfaceStyle provides surfaceStyle
    ) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = WeekFlowTypography,
            content = content
        )
    }
}
