package com.sneezerray.search.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.sneezerray.search.data.model.ThemeMode

object SearchBrandColors {
    val GoogleBlue = Color(0xFF4285F4)
    val GoogleRed = Color(0xFFEA4335)
    val GoogleYellow = Color(0xFFFBBC05)
    val GoogleGreen = Color(0xFF34A853)
    val DeepBlue = Color(0xFF1967D2)
    val ExtensionPurple = Color(0xFF9334E6)
    val NeutralIcon = Color(0xFF5F6368)

    // Aurora palette sampled from the developer-provided UI reference images.
    val AuroraPurple = Color(0xFF7C3F90)
    val AuroraIndigo = Color(0xFF27386F)
    val AuroraCyan = Color(0xFF247384)

    val SignatureBrush = Brush.linearGradient(
        colors = listOf(GoogleBlue, GoogleRed, GoogleYellow, GoogleGreen)
    )
    val AuroraBrush = Brush.linearGradient(
        colors = listOf(AuroraPurple, AuroraIndigo, AuroraCyan)
    )
    val PrivateBrush = Brush.linearGradient(
        colors = listOf(Color(0xFF3C445C), Color(0xFF5F6B8A), Color(0xFF8A94A8))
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
    primary = Color(0xFF1A73E8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3E3FD),
    onPrimaryContainer = Color(0xFF041E49),
    secondary = Color(0xFF188038),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDFF3E4),
    onSecondaryContainer = Color(0xFF0A361B),
    tertiary = Color(0xFFC5221F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFCE8E6),
    onTertiaryContainer = Color(0xFF410E0B),
    background = Color(0xFFFBFCFE),
    onBackground = Color(0xFF1B1C1E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1B1C1E),
    surfaceVariant = Color(0xFFEFF2F8),
    onSurfaceVariant = Color(0xFF444746),
    surfaceTint = Color(0xFF1A73E8),
    inverseSurface = Color(0xFF2E3034),
    inverseOnSurface = Color(0xFFF2F4F8),
    outline = Color(0xFFD5D9E0),
    outlineVariant = Color(0xFFE7EAF0),
    error = Color(0xFFD93025),
    onError = Color.White,
    errorContainer = Color(0xFFFCE8E6),
    onErrorContainer = Color(0xFF410E0B),
    scrim = Color(0xFF000000)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF0B478F),
    onPrimaryContainer = Color(0xFFD9E8FF),
    secondary = Color(0xFF81C995),
    onSecondary = Color(0xFF0B3218),
    secondaryContainer = Color(0xFF1B4D2B),
    onSecondaryContainer = Color(0xFFD5F2DC),
    tertiary = Color(0xFFF28B82),
    onTertiary = Color(0xFF601410),
    tertiaryContainer = Color(0xFF5F1F1A),
    onTertiaryContainer = Color(0xFFFFDAD6),
    background = Color(0xFF070E1E),
    onBackground = Color(0xFFE6E8F2),
    surface = Color(0xFF161D2E),
    onSurface = Color(0xFFE6E8F2),
    surfaceVariant = Color(0xFF28303D),
    onSurfaceVariant = Color(0xFFC2C7D6),
    surfaceTint = Color(0xFF8AB4F8),
    inverseSurface = Color(0xFFE6E8EC),
    inverseOnSurface = Color(0xFF2E3034),
    outline = Color(0xFF3E4859),
    outlineVariant = Color(0xFF2B3340),
    error = Color(0xFFF28B82),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF5F1F1A),
    onErrorContainer = Color(0xFFFFDAD6),
    scrim = Color(0xFF000000)
)

private val IncognitoColors = darkColorScheme(
    primary = Color(0xFFA8C7FA),
    onPrimary = Color(0xFF0B2545),
    primaryContainer = Color(0xFF31394E),
    onPrimaryContainer = Color(0xFFE3EAF8),
    secondary = Color(0xFFB0C8F8),
    onSecondary = Color(0xFF101A2C),
    secondaryContainer = Color(0xFF29334A),
    onSecondaryContainer = Color(0xFFDDE7FA),
    tertiary = Color(0xFFF6AAA4),
    onTertiary = Color(0xFF3A1412),
    tertiaryContainer = Color(0xFF4A2724),
    onTertiaryContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0C0E1B),
    onBackground = Color(0xFFE8EAF0),
    surface = Color(0xFF1C1E30),
    onSurface = Color(0xFFE8EAF0),
    surfaceVariant = Color(0xFF2D3044),
    onSurfaceVariant = Color(0xFFC3C9D6),
    surfaceTint = Color(0xFFA8C7FA),
    inverseSurface = Color(0xFFE8EAF0),
    inverseOnSurface = Color(0xFF171B25),
    outline = Color(0xFF444B5C),
    outlineVariant = Color(0xFF303646),
    error = Color(0xFFF6AAA4),
    onError = Color(0xFF3A1412),
    errorContainer = Color(0xFF4A2724),
    onErrorContainer = Color(0xFFFFDAD6),
    scrim = Color(0xFF000000)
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
        content = content
    )
}
