package com.pulsebrief.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class AppThemeMode { SYSTEM, LIGHT, DARK }
enum class AppAccentPalette(val displayName: String) {
    FOREST_SAGE("森屿青绿"),
    OCEAN_COBALT("深海钴蓝"),
    TERRACOTTA("暖陶琥珀"),
    ORCHID_IRIS("暮光鸢尾")
}

// Forest Sage (Default - inspired by One UI 9 soft sage surface + deep forest title)
private val ForestLightColorScheme = lightColorScheme(
    primary = Color(0xFF1F5D3A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC8F0D6),
    onPrimaryContainer = Color(0xFF0A2E1A),
    secondary = Color(0xFF476453),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD5EADF),
    onSecondaryContainer = Color(0xFF162C20),
    tertiary = Color(0xFF2F628C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCFE5FF),
    onTertiaryContainer = Color(0xFF001D33),
    background = Color(0xFFF3F6F2),
    onBackground = Color(0xFF161D18),
    surface = Color(0xFFF3F6F2),
    onSurface = Color(0xFF161D18),
    surfaceVariant = Color(0xFFE3EAE3),
    onSurfaceVariant = Color(0xFF4A564D),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F9F5),
    surfaceContainer = Color(0xFFEDF2EC),
    surfaceContainerHigh = Color(0xFFE4EBE4),
    surfaceContainerHighest = Color(0xFFDCE4DC),
    outline = Color(0xFF77847A),
    outlineVariant = Color(0xFFD4DDD5),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF)
)

private val ForestDarkColorScheme = darkColorScheme(
    primary = Color(0xFF8CD9A8),
    onPrimary = Color(0xFF00391D),
    primaryContainer = Color(0xFF0E512E),
    onPrimaryContainer = Color(0xFFC8F0D6),
    secondary = Color(0xFFB3CEBC),
    onSecondary = Color(0xFF1E3528),
    secondaryContainer = Color(0xFF344C3E),
    onSecondaryContainer = Color(0xFFD5EADF),
    tertiary = Color(0xFF9CCBFA),
    onTertiary = Color(0xFF003354),
    tertiaryContainer = Color(0xFF114A73),
    onTertiaryContainer = Color(0xFFCFE5FF),
    background = Color(0xFF0F1411),
    onBackground = Color(0xFFE2E8E2),
    surface = Color(0xFF0F1411),
    onSurface = Color(0xFFE2E8E2),
    surfaceVariant = Color(0xFF28312A),
    onSurfaceVariant = Color(0xFFB8C4BA),
    surfaceContainerLowest = Color(0xFF1A211C),
    surfaceContainerLow = Color(0xFF161D18),
    surfaceContainer = Color(0xFF1E2620),
    surfaceContainerHigh = Color(0xFF27302A),
    surfaceContainerHighest = Color(0xFF313B34),
    outline = Color(0xFF869388),
    outlineVariant = Color(0xFF364139)
)

private val OceanLightColorScheme = ForestLightColorScheme.copy(
    primary = Color(0xFF1A5699),
    primaryContainer = Color(0xFFD4E4FF),
    onPrimaryContainer = Color(0xFF001C3A),
    secondary = Color(0xFF4D6078),
    secondaryContainer = Color(0xFFD8E4F3),
    background = Color(0xFFF3F6FA),
    surface = Color(0xFFF3F6FA),
    surfaceContainer = Color(0xFFECF1F7),
    surfaceContainerHigh = Color(0xFFE2EAF3)
)

private val OceanDarkColorScheme = ForestDarkColorScheme.copy(
    primary = Color(0xFFA5C8FF),
    onPrimary = Color(0xFF003063),
    primaryContainer = Color(0xFF0A4585),
    background = Color(0xFF0E1319),
    surface = Color(0xFF0E1319),
    surfaceContainerLowest = Color(0xFF182029),
    surfaceContainer = Color(0xFF1C242F)
)

private val TerracottaLightColorScheme = ForestLightColorScheme.copy(
    primary = Color(0xFF9A4522),
    primaryContainer = Color(0xFFFFDBCD),
    onPrimaryContainer = Color(0xFF381000),
    secondary = Color(0xFF75574B),
    secondaryContainer = Color(0xFFFCE0D5),
    background = Color(0xFFFAF5F2),
    surface = Color(0xFFFAF5F2),
    surfaceContainer = Color(0xFFF4ECE7),
    surfaceContainerHigh = Color(0xFFECE1DA)
)

private val TerracottaDarkColorScheme = ForestDarkColorScheme.copy(
    primary = Color(0xFFFFB598),
    onPrimary = Color(0xFF5A1D03),
    primaryContainer = Color(0xFF7B3010),
    background = Color(0xFF18120F),
    surface = Color(0xFF18120F),
    surfaceContainerLowest = Color(0xFF241B17),
    surfaceContainer = Color(0xFF29201C)
)

private val OrchidLightColorScheme = ForestLightColorScheme.copy(
    primary = Color(0xFF66449A),
    primaryContainer = Color(0xFFE9DDFF),
    onPrimaryContainer = Color(0xFF22005D),
    secondary = Color(0xFF605672),
    secondaryContainer = Color(0xFFE7DFF8),
    background = Color(0xFFF7F4FA),
    surface = Color(0xFFF7F4FA),
    surfaceContainer = Color(0xFFEFEAF5),
    surfaceContainerHigh = Color(0xFFE6DFEE)
)

private val OrchidDarkColorScheme = ForestDarkColorScheme.copy(
    primary = Color(0xFFD2BCFF),
    onPrimary = Color(0xFF381669),
    primaryContainer = Color(0xFF4F2E81),
    background = Color(0xFF141118),
    surface = Color(0xFF141118),
    surfaceContainerLowest = Color(0xFF1F1A26),
    surfaceContainer = Color(0xFF241F2C)
)

val PulseBriefShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

val PulseBriefTypography = Typography(
    displayLarge = TextStyle(
        fontSize = 40.sp,
        lineHeight = 46.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.8).sp
    ),
    displayMedium = TextStyle(
        fontSize = 34.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontSize = 23.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 25.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun PulseBriefTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    useDynamicColor: Boolean = true,
    accentPalette: AppAccentPalette = AppAccentPalette.FOREST_SAGE,
    expressiveMotion: Boolean = true,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val colorScheme: ColorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> when (accentPalette) {
            AppAccentPalette.FOREST_SAGE -> ForestDarkColorScheme
            AppAccentPalette.OCEAN_COBALT -> OceanDarkColorScheme
            AppAccentPalette.TERRACOTTA -> TerracottaDarkColorScheme
            AppAccentPalette.ORCHID_IRIS -> OrchidDarkColorScheme
        }
        else -> when (accentPalette) {
            AppAccentPalette.FOREST_SAGE -> ForestLightColorScheme
            AppAccentPalette.OCEAN_COBALT -> OceanLightColorScheme
            AppAccentPalette.TERRACOTTA -> TerracottaLightColorScheme
            AppAccentPalette.ORCHID_IRIS -> OrchidLightColorScheme
        }
    }

    val motionScheme = if (expressiveMotion) MotionScheme.expressive() else MotionScheme.standard()

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = motionScheme,
        shapes = PulseBriefShapes,
        typography = PulseBriefTypography,
        content = content
    )
}
