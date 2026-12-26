package com.abdulrahmandawood.quran.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.abdulrahmandawood.quran.domain.model.QuranTheme

data class QuranColorPalette(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentDeep: Color,
    val gold: Color,
    val goldSoft: Color,
    val divider: Color,
    val highlightAyah: Color
)

val LocalQuranPalette = staticCompositionLocalOf {
    SepiaPalette
}

private val LightPalette = QuranColorPalette(
    background = Color(0xFFF6F4EE),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEEEAE0),
    textPrimary = Color(0xFF171C18),
    textMuted = Color(0xFF5A625B),
    accent = Color(0xFF0D4A2E),
    accentDeep = Color(0xFF07321E),
    gold = Color(0xFFB08420),
    goldSoft = Color(0x1EB08420),
    divider = Color(0x1A171C18),
    highlightAyah = Color(0x280D4A2E)
)

private val SepiaPalette = QuranColorPalette(
    background = Color(0xFFF2E7CF),
    surface = Color(0xFFFAF3E3),
    surfaceVariant = Color(0xFFE9DAC0),
    textPrimary = Color(0xFF282012),
    textMuted = Color(0xFF6B5B41),
    accent = Color(0xFF0D4A2E),
    accentDeep = Color(0xFF083420),
    gold = Color(0xFFA47616),
    goldSoft = Color(0x22A47616),
    divider = Color(0x26282012),
    highlightAyah = Color(0x36B08420)
)

private val AmoledPalette = QuranColorPalette(
    background = Color(0xFF050706),
    surface = Color(0xFF0E1310),
    surfaceVariant = Color(0xFF171F1A),
    textPrimary = Color(0xFFEDF1EE),
    textMuted = Color(0xFF9AA59D),
    accent = Color(0xFF34AC71),
    accentDeep = Color(0xFF13482E),
    gold = Color(0xFFD6A94A),
    goldSoft = Color(0x24D6A94A),
    divider = Color(0x24EDF1EE),
    highlightAyah = Color(0x3834AC71)
)

private val AppTypography = Typography(
    headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 32.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 25.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 22.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
)

@Composable
fun AlQuranTheme(
    theme: QuranTheme,
    content: @Composable () -> Unit
) {
    val palette = when (theme) {
        QuranTheme.LIGHT -> LightPalette
        QuranTheme.SEPIA -> SepiaPalette
        QuranTheme.AMOLED -> AmoledPalette
    }

    val colorScheme = if (theme == QuranTheme.AMOLED) {
        darkColorScheme(
            primary = palette.accent,
            secondary = palette.gold,
            background = palette.background,
            surface = palette.surface,
            surfaceVariant = palette.surfaceVariant,
            onPrimary = Color.Black,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textMuted
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            secondary = palette.gold,
            background = palette.background,
            surface = palette.surface,
            surfaceVariant = palette.surfaceVariant,
            onPrimary = Color.White,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary,
            onSurfaceVariant = palette.textMuted
        )
    }

    CompositionLocalProvider(
        LocalQuranPalette provides palette,
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}
