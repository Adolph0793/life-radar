package com.example.ui.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Immutable
data class LifeRadarExtendedColors(
    val overdue: Color,
    val dueToday: Color,
    val upcoming: Color,
    val calmSuccess: Color,
    val aiAccent: Color,
    val aiAccentContainer: Color,
    val elevatedSurface: Color,
    val neutral: Color,
    val radarCanvasBg: Color,
    val radarCanvasDeep: Color
)

val LocalLifeRadarColors = staticCompositionLocalOf {
    LifeRadarExtendedColors(
        overdue = BrandDanger,
        dueToday = BrandWarning,
        upcoming = BrandSecondary,
        calmSuccess = BrandSuccess,
        aiAccent = BrandAiAccent,
        aiAccentContainer = DarkTertiaryContainer,
        elevatedSurface = DarkElevatedSurface,
        neutral = BrandNeutral,
        radarCanvasBg = RadarCanvasBg,
        radarCanvasDeep = RadarCanvasDeep
    )
}

val LocalReducedMotion = staticCompositionLocalOf { false }

private val DarkColorScheme = darkColorScheme(
    primary = BrandPrimary,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = BrandSecondary,
    onSecondary = Color(0xFF041C26),
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = BrandAiAccent,
    onTertiary = Color(0xFF1A0D3D),
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    error = BrandDanger,
    onError = Color(0xFFFFFFFF),
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLow = DarkSurface,
    surfaceContainerHigh = DarkElevatedSurface,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightAiAccent,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    error = BrandDanger,
    onError = Color(0xFFFFFFFF),
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLow = LightElevatedSurface,
    surfaceContainerHigh = LightSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant
)

val LifeRadarShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LifeRadarTheme(
    themeMode: String = "dark",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }

    val context = LocalContext.current
    val reducedMotion = remember(context) {
        try {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        } catch (_: Exception) {
            false
        }
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) {
        LifeRadarExtendedColors(
            overdue = BrandDanger,
            dueToday = BrandWarning,
            upcoming = BrandSecondary,
            calmSuccess = BrandSuccess,
            aiAccent = BrandAiAccent,
            aiAccentContainer = DarkTertiaryContainer,
            elevatedSurface = DarkElevatedSurface,
            neutral = BrandNeutral,
            radarCanvasBg = RadarCanvasBg,
            radarCanvasDeep = RadarCanvasDeep
        )
    } else {
        LifeRadarExtendedColors(
            overdue = BrandDanger,
            dueToday = Color(0xFFD99516),
            upcoming = LightSecondary,
            calmSuccess = Color(0xFF16A34A),
            aiAccent = LightAiAccent,
            aiAccentContainer = LightTertiaryContainer,
            elevatedSurface = LightElevatedSurface,
            neutral = BrandNeutral,
            radarCanvasBg = RadarCanvasBg,
            radarCanvasDeep = RadarCanvasDeep
        )
    }

    CompositionLocalProvider(
        LocalLifeRadarColors provides extendedColors,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LifeRadarTypography,
            shapes = LifeRadarShapes,
            content = content
        )
    }
}
