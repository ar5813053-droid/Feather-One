package com.feathertech.featherone.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

data class FeatherColors(
    val bg: Color,
    val lcd: Color,
    val text: Color,
    val text2: Color,
    val surface: Color,
    val border: Color,
    val primary: Color,
    val warn: Color,
    val err: Color,
    val ok: Color,
    val termBg: Color,
    val termText: Color,
    val grid: Color,
    val isDark: Boolean
)

val LocalFeatherColors = staticCompositionLocalOf {
    FeatherColors(
        bg = FcBgLight,
        lcd = FcLcdLight,
        text = FcTextLight,
        text2 = FcText2Light,
        surface = FcSurfaceLight,
        border = FcBorderLight,
        primary = FcPrimary,
        warn = FcWarn,
        err = FcErr,
        ok = FcOk,
        termBg = FcTermBg,
        termText = FcTermText,
        grid = FcGrid,
        isDark = false
    )
}

private val LightColors = FeatherColors(
    bg = FcBgLight,
    lcd = FcLcdLight,
    text = FcTextLight,
    text2 = FcText2Light,
    surface = FcSurfaceLight,
    border = FcBorderLight,
    primary = FcPrimary,
    warn = FcWarn,
    err = FcErr,
    ok = FcOk,
    termBg = FcTermBg,
    termText = FcTermText,
    grid = FcGrid,
    isDark = false
)

private val DarkColors = FeatherColors(
    bg = FcBgDark,
    lcd = FcLcdDark,
    text = FcTextDark,
    text2 = FcText2Dark,
    surface = FcSurfaceDark,
    border = FcBorderDark,
    primary = FcPrimary,
    warn = FcWarn,
    err = FcErr,
    ok = FcOkDark,
    termBg = FcTermBg,
    termText = FcTermText,
    grid = FcText2Dark,
    isDark = true
)

@Composable
fun FeatherOneTheme(
    darkTheme: Boolean? = null,
    content: @Composable () -> Unit
) {
    val useDark = darkTheme ?: isSystemInDarkTheme()
    val colors = if (useDark) DarkColors else LightColors

    val materialScheme = if (useDark) {
        darkColorScheme(
            primary = FcPrimary,
            onPrimary = FcTextLight,
            background = FcBgDark,
            onBackground = FcTextDark,
            surface = FcSurfaceDark,
            onSurface = FcTextDark
        )
    } else {
        lightColorScheme(
            primary = FcPrimary,
            onPrimary = FcTextLight,
            background = FcBgLight,
            onBackground = FcTextLight,
            surface = FcSurfaceLight,
            onSurface = FcTextLight
        )
    }

    CompositionLocalProvider(LocalFeatherColors provides colors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = FeatherTypography,
            content = content
        )
    }
}

val FeatherTypography = androidx.compose.material3.Typography(
    bodyLarge = androidx.compose.ui.text.TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
    ),
    bodyMedium = androidx.compose.ui.text.TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
    ),
    bodySmall = androidx.compose.ui.text.TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
    ),
    titleLarge = androidx.compose.ui.text.TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
    ),
    titleMedium = androidx.compose.ui.text.TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
    ),
    labelLarge = androidx.compose.ui.text.TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
    )
)
