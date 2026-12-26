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
    val gold: Color,
    val divider: Color,
    val highlightAyah: Color
)

val LocalQuranPalette = staticCompositionLocalOf {
    QuranColorPalette(
        background = Color(0xFFF4EBD8),
        surface = Color(0xFFFBF5E6),
        surfaceVariant = Color(0xFFEFE3CB),
        textPrimary = Color(0xFF2C2416),
        textMuted = Color(0xFF6E5F46),
        accent = Color(0xFF0F5132),
        gold = Color(0xFF946811),
        divider = Color(0x242C2416),
        highlightAyah = Color(0x33D4A644)
    )
}

private val LightPalette = QuranColorPalette(
    background = Color(0xFFF8F7F3),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF1EFE9),
    textPrimary = Color(0xFF1A1D1A),
    textMuted = Color(0xFF5A605A),
    accent = Color(0xFF0F5132),
    gold = Color(0xFF9A7014),
    divider = Color(0x1A1A1D1A),
    highlightAyah = Color(0x2B0F5132)
)

private val SepiaPalette = QuranColorPalette(
    background = Color(0xFFF4EBD8),
    surface = Color(0xFFFBF5E6),
    surfaceVariant = Color(0xFFEFE3CB),
    textPrimary = Color(0xFF2C2416),
    textMuted = Color(0xFF6E5F46),
    accent = Color(0xFF0F5132),
    gold = Color(0xFF946811),
    divider = Color(0x242C2416),
    highlightAyah = Color(0x33B8860B)
)

private val AmoledPalette = QuranColorPalette(
    background = Color(0xFF000000),
    surface = Color(0xFF0D100E),
    surfaceVariant = Color(0xFF171C18),
    textPrimary = Color(0xFFEEF0ED),
    textMuted = Color(0xFF9AA39C),
    accent = Color(0xFF2F9E66),
    gold = Color(0xFFD4A644),
    divider = Color(0x22EEF0ED),
    highlightAyah = Color(0x382F9E66)
)

private val AppTypography = Typography(
    headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 32.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 25.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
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
