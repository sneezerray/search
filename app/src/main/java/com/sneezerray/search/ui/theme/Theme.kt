package com.sneezerray.search.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.sneezerray.search.data.model.ThemeMode

object SearchBrandColors {
    val GoogleBlue = Color(0xFF4C8DC4)
    val GoogleRed = Color(0xFFD4788F)
    val GoogleYellow = Color(0xFFC98F52)
    val GoogleGreen = Color(0xFF3E9E86)
    val DeepBlue = Color(0xFF356F9F)
    val ExtensionPurple = Color(0xFF8A7CC8)
    val NeutralIcon = Color(0xFF6E7C92)

    // Aurora palette sampled from the developer-provided UI reference images.
    val AuroraPurple = Color(0xFFB7ABE8)
    val AuroraIndigo = Color(0xFFA9C8EC)
    val AuroraCyan = Color(0xFFA9DECB)

    val SignatureBrush = Brush.linearGradient(
        colors = listOf(Color(0xFF4FA08F), Color(0xFF4C8DC4), Color(0xFF8A7CC8))
    )
    val AuroraBrush = Brush.linearGradient(
        colors = listOf(AuroraPurple, AuroraIndigo, AuroraCyan)
    )
    val PrivateBrush = Brush.linearGradient(
        colors = listOf(Color(0xFF55607C), Color(0xFF6F719A), Color(0xFF8A83AE))
    )
    val GroupPalette = listOf(GoogleBlue, GoogleRed, GoogleYellow, GoogleGreen, ExtensionPurple)
    val CoolBrush = Brush.linearGradient(
        colors = listOf(GoogleBlue, Color(0xFF2B9AE8), GoogleGreen)
    )
    val WarmBrush = Brush.linearGradient(
        colors = listOf(GoogleRed, GoogleYellow, GoogleGreen)
    )
    val SoftSignatureBrush = Brush.linearGradient(
        colors = listOf(
            GoogleBlue.copy(alpha = 0.14f),
            GoogleRed.copy(alpha = 0.12f),
            GoogleGreen.copy(alpha = 0.14f)
        )
    )
    val SoftCoolBrush = Brush.linearGradient(
        colors = listOf(GoogleBlue.copy(alpha = 0.16f), GoogleGreen.copy(alpha = 0.14f))
    )

    @Deprecated("Use SignatureBrush", ReplaceWith("SignatureBrush"))
    val FourColorBrush = SignatureBrush

    @Deprecated("Use CoolBrush", ReplaceWith("CoolBrush"))
    val SubtleBlueGreenBrush = CoolBrush
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF0062CC),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6E9F8),
    onPrimaryContainer = Color(0xFF0F3350),
    secondary = Color(0xFF2F7F6B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD4F0E6),
    onSecondaryContainer = Color(0xFF0E3B30),
    tertiary = Color(0xFF75619F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFEAE4F8),
    onTertiaryContainer = Color(0xFF2D2150),
    background = Color(0xFFF2F2F7),
    onBackground = Color(0xFF1C1C1E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C1C1E),
    surfaceVariant = Color(0xFFE6EDF5),
    onSurfaceVariant = Color(0xFF55555C),
    surfaceTint = Color(0xFFFBFDFF),
    inverseSurface = Color(0xFF2B3447),
    inverseOnSurface = Color(0xFFF1F5FA),
    inversePrimary = Color(0xFFA9D2F0),
    outline = Color(0xFFC3CFDF),
    outlineVariant = Color(0xFFDEE6F0),
    error = Color(0xFFB3405A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFBE0E6),
    onErrorContainer = Color(0xFF4A1020),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFDCE3EC),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F2F7),
    surfaceContainer = Color(0xFFF1F6FB),
    surfaceContainerHigh = Color(0xFFF8FAFE),
    surfaceContainerHighest = Color(0xFFE6EDF5)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7CB8FF),
    onPrimary = Color(0xFF04234A),
    primaryContainer = Color(0xFF2A3F6B),
    onPrimaryContainer = Color(0xFFDCEEFB),
    secondary = Color(0xFF5EDB93),
    onSecondary = Color(0xFF0D3A2E),
    secondaryContainer = Color(0xFF2A4F47),
    onSecondaryContainer = Color(0xFFD6F3EA),
    tertiary = Color(0xFFFF8FA3),
    onTertiary = Color(0xFF2E2352),
    tertiaryContainer = Color(0xFF463D6B),
    onTertiaryContainer = Color(0xFFEAE4FA),
    background = Color(0xFF0F1124),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF1E2036),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF34364F),
    onSurfaceVariant = Color(0xFFC5C6D8),
    surfaceTint = Color(0xFF222A3D),
    inverseSurface = Color(0xFFE9EEF8),
    inverseOnSurface = Color(0xFF2B3447),
    inversePrimary = Color(0xFF2F6F9F),
    outline = Color(0xFF55586F),
    outlineVariant = Color(0xFF383A54),
    error = Color(0xFFF3AFBD),
    onError = Color(0xFF551725),
    errorContainer = Color(0xFF6B2A3A),
    onErrorContainer = Color(0xFFFFD9DF),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF3A445E),
    surfaceDim = Color(0xFF171D2C),
    surfaceContainerLowest = Color(0xFF262842),
    surfaceContainerLow = Color(0xFF181A30),
    surfaceContainer = Color(0xFF222440),
    surfaceContainerHigh = Color(0xFF2A2C48),
    surfaceContainerHighest = Color(0xFF343652)
)

private val IncognitoColors = darkColorScheme(
    primary = Color(0xFFCBBEF0),
    onPrimary = Color(0xFF2E2352),
    primaryContainer = Color(0xFF443B68),
    onPrimaryContainer = Color(0xFFEDE8FC),
    secondary = Color(0xFFB7C8EE),
    onSecondary = Color(0xFF1A2747),
    secondaryContainer = Color(0xFF323F61),
    onSecondaryContainer = Color(0xFFDFE7FA),
    tertiary = Color(0xFFF0B8C8),
    onTertiary = Color(0xFF4A1A2A),
    tertiaryContainer = Color(0xFF5A3042),
    onTertiaryContainer = Color(0xFFFFD9E2),
    background = Color(0xFF151627),
    onBackground = Color(0xFFECEBF7),
    surface = Color(0xFF212238),
    onSurface = Color(0xFFECEBF7),
    surfaceVariant = Color(0xFF2E3050),
    onSurfaceVariant = Color(0xFFC3C2DA),
    surfaceTint = Color(0xFF212238),
    inverseSurface = Color(0xFFECEBF7),
    inverseOnSurface = Color(0xFF2B2C45),
    inversePrimary = Color(0xFF75619F),
    outline = Color(0xFF55587A),
    outlineVariant = Color(0xFF383A5A),
    error = Color(0xFFF3AFBD),
    onError = Color(0xFF551725),
    errorContainer = Color(0xFF6B2A3A),
    onErrorContainer = Color(0xFFFFD9DF),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF393B5E),
    surfaceDim = Color(0xFF151627),
    surfaceContainerLowest = Color(0xFF111220),
    surfaceContainerLow = Color(0xFF1C1D31),
    surfaceContainer = Color(0xFF212238),
    surfaceContainerHigh = Color(0xFF292B45),
    surfaceContainerHighest = Color(0xFF323450)
)

private val SearchShapes = Shapes(
    extraSmall = RoundedCornerShape(14.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private val brandFont = FontFamily.SansSerif

private val SearchTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = brandFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = brandFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = brandFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 23.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.25).sp
    ),
    titleLarge = TextStyle(
        fontFamily = brandFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = brandFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = brandFont,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = brandFont,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = brandFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = brandFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = brandFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = brandFont,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = brandFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp
    )
)

/** Subtle seasonal accents applied to ambient homepage glows, following the device calendar. */
object SeasonalPalette {
    enum class Season { SPRING, SUMMER, AUTUMN, WINTER }

    fun current(month: Int = java.util.Calendar.getInstance().get(java.util.Calendar.MONTH) + 1): Season {
        return when (month) {
            3, 4, 5 -> Season.SPRING
            6, 7, 8 -> Season.SUMMER
            9, 10, 11 -> Season.AUTUMN
            else -> Season.WINTER
        }
    }

    fun ambientColors(season: Season, dark: Boolean): List<Color> {
        val alpha = if (dark) 0.18f else 0.14f
        return when (season) {
            Season.SPRING -> listOf(
                Color(0xFF34A853).copy(alpha = alpha),
                Color(0xFFFBBC05).copy(alpha = alpha)
            )
            Season.SUMMER -> listOf(
                Color(0xFF4285F4).copy(alpha = alpha),
                Color(0xFFFBBC05).copy(alpha = alpha)
            )
            Season.AUTUMN -> listOf(
                Color(0xFFEA4335).copy(alpha = alpha),
                Color(0xFFFF9800).copy(alpha = alpha)
            )
            Season.WINTER -> listOf(
                Color(0xFF4285F4).copy(alpha = alpha),
                Color(0xFF7C3F90).copy(alpha = alpha)
            )
        }
    }

    val Season.label: String
        get() = when (this) {
            Season.SPRING -> "Spring"
            Season.SUMMER -> "Summer"
            Season.AUTUMN -> "Autumn"
            Season.WINTER -> "Winter"
        }
}

fun isDarkTheme(
    themeMode: ThemeMode,
    isIncognito: Boolean,
    systemDark: Boolean
): Boolean = when {
    isIncognito -> true
    themeMode == ThemeMode.DARK -> true
    themeMode == ThemeMode.LIGHT -> false
    else -> systemDark
}

@Composable
fun SearchBrowserTheme(
    themeMode: ThemeMode,
    isIncognito: Boolean,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = isDarkTheme(themeMode, isIncognito, systemDark)

    val activity = LocalContext.current as? Activity
    DisposableEffect(useDark, activity) {
        val controller = activity?.let { WindowCompat.getInsetsController(it.window, it.window.decorView) }
        val previousStatus = controller?.isAppearanceLightStatusBars
        val previousNavigation = controller?.isAppearanceLightNavigationBars
        controller?.let { insetsController ->
            insetsController.isAppearanceLightStatusBars = !useDark
            insetsController.isAppearanceLightNavigationBars = !useDark
        }
        onDispose {
            controller?.let { insetsController ->
                if (previousStatus != null) {
                    insetsController.isAppearanceLightStatusBars = previousStatus
                }
                if (previousNavigation != null) {
                    insetsController.isAppearanceLightNavigationBars = previousNavigation
                }
            }
        }
    }

    val scheme = when {
        isIncognito -> IncognitoColors
        useDark -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = SearchTypography,
        shapes = SearchShapes,
        content = content
    )
}
