package com.jcorp.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object JCorpColors {
    val BackgroundBlack = Color(0xFF000000)
    val BarDark = Color(0xD9161616)
    val BarBorder = Color(0xB3D0D0D0)
    val ButtonGrey = Color(0xFF6E6E6E)
    val ButtonGreyHover = Color(0xFF858585)
    val StartMenuBg = Color(0xEB0A0A0A)
    val TaskbarBg = Color(0xFF000000)
    val StartButtonRing = Color(0xFF2E2E2E)
    val StartButtonBg = Color(0xFF111111)
    val DividerLine = Color(0xFF6A6A6A)
    val WindowTitleBar = Color(0xFF050505)
    val WindowContentTop = Color(0xFF3C3C3C)
    val WindowContentMid = Color(0xFF6E6E6E)
    val WindowContentBottom = Color(0xFF080808)

    // Traffic light window controls (matching Desktop mockup)
    val DotGreenActive = Color(0xFF00E640)
    val DotYellowActive = Color(0xFFFFC400)
    val DotRedActive = Color(0xFFFF1A1A)

    val DotGreenInactive = Color(0xFF0D4E20)
    val DotYellowInactive = Color(0xFF4F4008)
    val DotRedInactive = Color(0xFF4F1010)
}

private val JCorpDarkColorScheme = darkColorScheme(
    primary = Color(0xFF001BE0),
    onPrimary = Color.White,
    secondary = Color(0xFF00C853),
    onSecondary = Color.Black,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color(0xFF111111),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF1E1E1E),
    onSurfaceVariant = Color(0xFFD0D0D0),
    outline = Color(0xFF666666)
)

private val JCorpTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 26.sp,
        color = Color.White
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 20.sp,
        color = Color.White
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        color = Color.White
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        color = Color.White
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        color = Color(0xFFE0E0E0)
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        color = Color.White
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        color = Color.White
    )
)

@Composable
fun JCorpLauncherTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = JCorpDarkColorScheme,
        typography = JCorpTypography,
        content = content
    )
}
