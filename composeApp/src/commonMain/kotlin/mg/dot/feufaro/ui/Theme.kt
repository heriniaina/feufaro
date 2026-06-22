package mg.dot.feufaro.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object ThemeDefaults {
    val PrimaryBlue = Color(0xFF5061FF)
    val AccentYellow = Color(0xFFFFFA54)
    val AccentGreen = Color(0xFF3EFF96)
    val AccentPink = Color(0xFFFF4FA8)

    val LightBackground = Color(0xFFF9F9FB)
    val DarkBackground = Color(0xFF121214)


    fun getSelectedThemeColors(themeModeStr: String): Pair<ColorScheme, ColorScheme> {
        return when (themeModeStr.uppercase()) {
            "SYSTEM", "DARK", "LIGHT" -> Pair(
            lightColorScheme(
                primary = PrimaryBlue.copy(alpha = 0.85f),
                onPrimary = LightBackground,

                secondary = AccentGreen.copy(alpha = 0.85f),
                onSecondary = DarkBackground,
                secondaryContainer = AccentGreen.copy(alpha = 0.85f),
                onSecondaryContainer = DarkBackground,

                tertiary = AccentYellow.copy(alpha = 0.85f),
                onTertiary = DarkBackground,

                error = AccentPink.copy(alpha = 0.85f),
                onError = LightBackground,

                background = LightBackground,
                surface = LightBackground
            ),
            darkColorScheme(
                primary = PrimaryBlue,
                onPrimary = LightBackground,

                secondary = AccentGreen,
                onSecondary = LightBackground,
                secondaryContainer = AccentGreen,
                onSecondaryContainer = DarkBackground,

                tertiary = AccentYellow,
                onTertiary = DarkBackground,

                error = AccentPink,
                onError = LightBackground,

                background = DarkBackground,
                surface = Color(0xFF1E1E24),
                onBackground = LightBackground,
                onSurface = LightBackground
            )
            )
            else -> Pair(
                lightColorScheme(primary = PrimaryBlue, background = LightBackground),
                darkColorScheme(primary = PrimaryBlue, background = DarkBackground)
            )
        }
    }
}

@Composable
fun FeufaroTheme(
    themeModeSelected: String,
    userFontSize: Float,
    content: @Composable () -> Unit
) {
    val (lightScheme, darkScheme) = ThemeDefaults.getSelectedThemeColors(themeModeSelected)
    val useDarkTheme = when (themeModeSelected.uppercase()) {
        "DARK" -> true
        "LIGHT" -> false
        else -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDarkTheme) darkScheme else lightScheme

    val baseSize = userFontSize

    val customTypography = Typography(
        displayLarge = TextStyle(
            fontSize = (baseSize * 2.4f).sp,
            letterSpacing = (-1).sp
        ),
        displayMedium = TextStyle(
            fontSize = (baseSize * 2.0f).sp,
            letterSpacing = (-0.5).sp
        ),
        displaySmall = TextStyle(
            fontSize = (baseSize * 1.7f).sp
        ),

        headlineLarge = TextStyle(
            fontSize = (baseSize * 1.5f).sp,
            letterSpacing = 0.sp
        ),
        headlineMedium = TextStyle(
            fontSize = (baseSize * 1.35f).sp
        ),
        headlineSmall = TextStyle(
            fontSize = (baseSize * 1.2f).sp
        ),

        titleLarge = TextStyle(
            fontSize = (baseSize + 4f).sp,
            letterSpacing = 0.15.sp
        ),
        titleMedium = TextStyle(
            fontSize = (baseSize + 2f).sp,
            letterSpacing = 0.1.sp
        ),
        titleSmall = TextStyle(
            fontSize = baseSize.sp,
            letterSpacing = 0.1.sp
        ),

        bodyLarge = TextStyle(
            fontSize = baseSize.sp,
            letterSpacing = 0.25.sp
        ),
        bodyMedium = TextStyle(
            fontSize = (baseSize - 1.5f).sp,
            letterSpacing = 0.25.sp
        ),
        bodySmall = TextStyle(
            fontSize = (baseSize - 3f).sp,
            letterSpacing = 0.4.sp
        ),

        labelLarge = TextStyle(
            fontSize = (baseSize - 0.5f).sp,
            letterSpacing = 0.1.sp
        ),
        labelMedium = TextStyle(
            fontSize = (baseSize - 2.5f).sp,
            letterSpacing = 0.5.sp
        ),
        labelSmall = TextStyle(
            fontSize = (baseSize - 4f).sp,
            letterSpacing = 0.5.sp
        )
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = customTypography,
        content = content
    )
}