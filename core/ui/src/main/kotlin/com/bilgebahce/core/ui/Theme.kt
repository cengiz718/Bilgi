package com.bilgebahce.core.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.bilgebahce.core.model.DeviceFormFactor

// Colorblind-friendly (Okabe-Ito inspired) calm, joyful palette
object BilgeColors {
    val SkyBlue = Color(0xFF0072B2)
    val WarmAmber = Color(0xFFE69F00)
    val MintGreen = Color(0xFF009E73)
    val SoftCoral = Color(0xFFD55E00)
    val CreamBg = Color(0xFFFFFBF2)
    val CardWhite = Color(0xFFFFFFFF)
    val InkDark = Color(0xFF1A2233)
    val FocusGold = Color(0xFFFFC107)
    val HighContrastBg = Color(0xFF0B0E14)
    val HighContrastCard = Color(0xFF1C2331)
    val HighContrastText = Color(0xFFFFFFFF)
}

val LocalFormFactor = staticCompositionLocalOf { DeviceFormFactor.PHONE }

private val StandardColorScheme = lightColorScheme(
    primary = BilgeColors.SkyBlue,
    onPrimary = Color.White,
    secondary = BilgeColors.WarmAmber,
    onSecondary = BilgeColors.InkDark,
    tertiary = BilgeColors.MintGreen,
    background = BilgeColors.CreamBg,
    onBackground = BilgeColors.InkDark,
    surface = BilgeColors.CardWhite,
    onSurface = BilgeColors.InkDark,
    error = BilgeColors.SoftCoral
)

private val HighContrastColorScheme = lightColorScheme(
    primary = Color(0xFF4FC3F7),
    onPrimary = Color.Black,
    secondary = Color(0xFFFFD54F),
    onSecondary = Color.Black,
    tertiary = Color(0xFF81C784),
    background = BilgeColors.HighContrastBg,
    onBackground = BilgeColors.HighContrastText,
    surface = BilgeColors.HighContrastCard,
    onSurface = BilgeColors.HighContrastText,
    error = Color(0xFFFF8A65)
)

@Composable
fun BilgeBahceTheme(
    formFactor: DeviceFormFactor = DeviceFormFactor.PHONE,
    highContrast: Boolean = false,
    dyslexiaMode: Boolean = false,
    fontScaleMultiplier: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val isTv = formFactor == DeviceFormFactor.TV
    val baseBodySp = if (isTv) 24f else 18f
    val baseTitleSp = if (isTv) 32f else 24f
    val scale = fontScaleMultiplier.coerceIn(0.9f, 1.35f)
    val letterSpacing = if (dyslexiaMode) 0.8.sp else 0.2.sp
    val fontFamily = if (dyslexiaMode) FontFamily.SansSerif else FontFamily.Default

    val typography = Typography(
        headlineMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (baseTitleSp * scale).sp,
            lineHeight = (baseTitleSp * scale * 1.25f).sp,
            letterSpacing = letterSpacing
        ),
        titleLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = ((baseTitleSp - 2f) * scale).sp,
            letterSpacing = letterSpacing
        ),
        bodyLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (baseBodySp * scale).sp,
            lineHeight = (baseBodySp * scale * 1.4f).sp,
            letterSpacing = letterSpacing
        ),
        labelLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (baseBodySp * scale).sp,
            letterSpacing = letterSpacing
        )
    )

    CompositionLocalProvider(LocalFormFactor provides formFactor) {
        MaterialTheme(
            colorScheme = if (highContrast) HighContrastColorScheme else StandardColorScheme,
            typography = typography,
            content = content
        )
    }
}
