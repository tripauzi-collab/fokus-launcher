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
import com.fokus.launcher.data.FontPreset
import com.fokus.launcher.data.ThemeMode

val JakartaFontFamily = FontFamily(
    Font(R.font.jakarta_regular, FontWeight.Normal),
    Font(R.font.jakarta_medium, FontWeight.Medium),
    Font(R.font.jakarta_semibold, FontWeight.SemiBold),
    Font(R.font.jakarta_bold, FontWeight.Bold)
)

val SoraFontFamily = FontFamily(
    Font(R.font.sora_semibold, FontWeight.Normal),
    Font(R.font.sora_semibold, FontWeight.Medium),
    Font(R.font.sora_semibold, FontWeight.SemiBold),
    Font(R.font.sora_extrabold, FontWeight.Bold)
)

val SpaceGroteskFontFamily = FontFamily(
    Font(R.font.space_grotesk_medium, FontWeight.Normal),
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_bold, FontWeight.SemiBold),
    Font(R.font.space_grotesk_bold, FontWeight.Bold)
)

val DisplayBoldFontFamily = FontFamily(
    Font(R.font.montserrat_bold, FontWeight.Normal),
    Font(R.font.montserrat_bold, FontWeight.Medium),
    Font(R.font.montserrat_bold, FontWeight.SemiBold),
    Font(R.font.montserrat_bold, FontWeight.Bold)
)

val OswaldFontFamily = FontFamily(
    Font(R.font.oswald_light, FontWeight.Light),
    Font(R.font.oswald_light, FontWeight.Normal),
    Font(R.font.oswald_bold, FontWeight.Medium),
    Font(R.font.oswald_bold, FontWeight.SemiBold),
    Font(R.font.oswald_bold, FontWeight.Bold)
)

val BarlowCondensedFontFamily = FontFamily(
    Font(R.font.barlow_condensed_medium, FontWeight.Normal),
    Font(R.font.barlow_condensed_medium, FontWeight.Medium),
    Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_condensed_semibold, FontWeight.Bold)
)

fun resolveFontFamily(preset: FontPreset): FontFamily = when (preset) {
    FontPreset.JAKARTA -> JakartaFontFamily
    FontPreset.SORA -> SoraFontFamily
    FontPreset.SPACE_GROTESK -> SpaceGroteskFontFamily
    FontPreset.MONTSERRAT -> DisplayBoldFontFamily
    FontPreset.OSWALD -> OswaldFontFamily
    FontPreset.MONOSPACE -> FontFamily.Monospace
}

private val FokusTypography = Typography(
    displayLarge = TextStyle(fontFamily = JakartaFontFamily, fontWeight = FontWeight.Bold),
    displayMedium = TextStyle(fontFamily = JakartaFontFamily, fontWeight = FontWeight.Bold),
    headlineLarge = TextStyle(fontFamily = JakartaFontFamily, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontFamily = JakartaFontFamily, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontFamily = JakartaFontFamily, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontFamily = JakartaFontFamily, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontFamily = JakartaFontFamily, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontFamily = JakartaFontFamily, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontFamily = JakartaFontFamily, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontFamily = JakartaFontFamily, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontFamily = JakartaFontFamily, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontFamily = JakartaFontFamily, fontWeight = FontWeight.Normal)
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
            onBackground = Color(0xFFF6F4F0),
            surface = Color(0xFF101012),
            onSurface = Color(0xFFF6F4F0),
            surfaceVariant = Color(0xFF1A1A1E),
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
