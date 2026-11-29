package com.example.ui.theme

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val SleekLightColorScheme = lightColorScheme(
    primary = LightBronzeGold,
    secondary = LightAccentBlue,
    tertiary = LightEmeraldGreen,
    background = LightDarkBg,
    surface = LightDarkSurface,
    surfaceVariant = LightDarkSurfaceLevel2,
    secondaryContainer = LightDarkSurfaceLevel3,
    onPrimary = Color.White,
    onSecondary = LightCharcoalGray,
    onTertiary = Color.White,
    onBackground = LightOffWhiteText,
    onSurface = LightOffWhiteText,
    onSurfaceVariant = LightDimMutedText,
    outline = LightDarkGreyBorder,
    error = LightCrimsonRed,
    errorContainer = LightCrimsonRedDim,
    onPrimaryContainer = LightBronzeGoldBright
)

private val SleekDarkColorScheme = darkColorScheme(
    primary = DarkBronzeGold,
    secondary = DarkAccentBlue,
    tertiary = DarkEmeraldGreen,
    background = DarkDarkBg,
    surface = DarkDarkSurface,
    surfaceVariant = DarkDarkSurfaceLevel2,
    secondaryContainer = DarkDarkSurfaceLevel3,
    onPrimary = Color(0xFF003056),
    onSecondary = DarkCharcoalGray,
    onTertiary = Color.White,
    onBackground = DarkOffWhiteText,
    onSurface = DarkOffWhiteText,
    onSurfaceVariant = DarkDimMutedText,
    outline = DarkDarkGreyBorder,
    error = DarkCrimsonRed,
    errorContainer = DarkCrimsonRedDim,
    onPrimaryContainer = DarkBronzeGoldBright
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SleekDarkColorScheme else SleekLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography
    ) {
        CompositionLocalProvider(
            LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = BYekanFontFamily),
            content = content
        )
    }
}
