package com.lukman.katakati.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object TableColors {
    val FeltDark = Color(0xFF0A3B1F)
    val Felt = Color(0xFF0E5A2E)
    val FeltLight = Color(0xFF1A7A40)
    val Gold = Color(0xFFD4AF37)
    val GoldLight = Color(0xFFF3D77A)
    val GoldDark = Color(0xFF9C7A1C)
    val Wood = Color(0xFF6B4423)
    val WoodDark = Color(0xFF3E2610)
    val Cream = Color(0xFFFFF8E1)
    val CardWhite = Color(0xFFFDFBF5)
    val CardEdge = Color(0xFFCFC6B0)
    val CardRed = Color(0xFFC62828)
    val CardBlack = Color(0xFF1B1B1B)
    val BackRed = Color(0xFF8E1B1B)
    val BackRedLight = Color(0xFFB83A3A)
    val Panel = Color(0x99062614)
    val PanelBorder = Color(0x33FFFFFF)
    val Danger = Color(0xFFE57373)

    val Avatars = listOf(
        Color(0xFFE53935), Color(0xFF1E88E5), Color(0xFFFDD835), Color(0xFF8E24AA),
        Color(0xFFFB8C00), Color(0xFF00ACC1), Color(0xFF43A047), Color(0xFFD81B60),
    )
}

private val Colors = darkColorScheme(
    primary = TableColors.Gold,
    onPrimary = Color(0xFF2B1D00),
    primaryContainer = TableColors.GoldDark,
    onPrimaryContainer = TableColors.Cream,
    secondary = TableColors.FeltLight,
    onSecondary = Color.White,
    background = TableColors.FeltDark,
    onBackground = TableColors.Cream,
    surface = Color(0xFF113D25),
    onSurface = TableColors.Cream,
    surfaceVariant = Color(0xFF1C4A30),
    onSurfaceVariant = Color(0xFFD7E3D8),
    error = TableColors.Danger,
    outline = Color(0x66FFFFFF),
)

private val AppTypography = Typography(
    displaySmall = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.ExtraBold),
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    bodySmall = TextStyle(fontSize = 12.sp),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun KatakatiTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, typography = AppTypography, content = content)
}
