package com.fokus.launcher.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.fokus.launcher.R
import com.fokus.launcher.data.AccentPreset
import com.fokus.launcher.data.ThemeMode

val MontserratFontFamily = FontFamily(
    Font(R.font.montserrat_light, FontWeight.Light),
    Font(R.font.montserrat_regular, FontWeight.Normal),
    Font(R.font.montserrat_medium, FontWeight.Medium),
    Font(R.font.montserrat_bold, FontWeight.Bold)
)

val OswaldFontFamily = FontFamily(
    Font(R.font.oswald_light, FontWeight.Light),
    Font(R.font.oswald_bold, FontWeight.Bold)
)

private val FokusTypography = Typography(
    displayLarge = TextStyle(fontFamily = MontserratFontFamily, fontWeight = FontWeight.Bold),
    displayMedium = TextStyle(fontFamily = MontserratFontFamily, fontWeight = FontWeight.Bold),
    headlineLarge = TextStyle(fontFamily = MontserratFontFamily, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontFamily = MontserratFontFamily, fontWeight = FontWeight.Medium),
    titleLarge = TextStyle(fontFamily = MontserratFontFamily, fontWeight = FontWeight.Medium),
    titleMedium = TextStyle(fontFamily = MontserratFontFamily, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontFamily = MontserratFontFamily, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontFamily = MontserratFontFamily, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontFamily = MontserratFontFamily, fontWeight = FontWeight.Light),
    labelLarge = TextStyle(fontFamily = MontserratFontFamily, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontFamily = MontserratFontFamily, fontWeight = FontWeight.Normal),
    labelSmall = TextStyle(fontFamily = MontserratFontFamily, fontWeight = FontWeight.Light)
)

@Composable
fun FokusLauncherTheme(
    themeMode: ThemeMode,
    accentPreset: AccentPreset,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK, ThemeMode.AMOLED -> true
        ThemeMode.LIGHT -> false
    }

    val accent = Color(accentPreset.hex)

    val colorScheme = when {
        themeMode == ThemeMode.AMOLED -> darkColorScheme(
            primary = accent,
            onPrimary = Color(0xFF0A0A0A),
            background = Color(0xFF060606),
            onBackground = Color(0xFFF5F3EF),
            surface = Color(0xFF101010),
            onSurface = Color(0xFFF5F3EF),
            surfaceVariant = Color(0xFF1C1C1C),
            onSurfaceVariant = Color(0xFFA1A1AA)
        )
        useDark -> darkColorScheme(
            primary = accent,
            onPrimary = Color(0xFF0B1120),
            background = Color(0xFF0F172A),
            onBackground = Color(0xFFF8FAFC),
            surface = Color(0xFF1E293B),
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = Color(0xFF334155),
            onSurfaceVariant = Color(0xFFCBD5E1)
        )
        else -> lightColorScheme(
            primary = if (accentPreset == AccentPreset.MONO) Color(0xFF111827) else accent,
            onPrimary = Color.White,
            background = Color(0xFFF8FAFC),
            onBackground = Color(0xFF0F172A),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFE2E8F0),
            onSurfaceVariant = Color(0xFF475569)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FokusTypography,
        content = content
    )
}
