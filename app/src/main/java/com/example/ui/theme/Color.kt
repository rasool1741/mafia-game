package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.material3.MaterialTheme

// =========================================================
// Light Palette ("Sleek Interface" light background style)
// =========================================================
val LightDarkBg = Color(0xFFF8FBF0)
val LightDarkSurface = Color(0xFFFFFFFF)
val LightDarkSurfaceLevel2 = Color(0xFFEFF5DF)
val LightDarkSurfaceLevel3 = Color(0xFFE0EABF)
val LightCrimsonRed = Color(0xFFF53099)
val LightCrimsonRedDim = Color(0xFFFFDAD9)
val LightBronzeGold = Color(0xFFBAB203)
val LightBronzeGoldBright = Color(0xFF200840)
val LightEmeraldGreen = Color(0xFF7A88B2)
val LightAccentBlue = Color(0xFFDFF6BD)
val LightOffWhiteText = Color(0xFF200840)
val LightDimMutedText = Color(0xFF5E657A)
val LightDarkGreyBorder = Color(0xFF7A88B2)
val LightCharcoalGray = Color(0xFF200840)

// =========================================================
// Dark Palette ("Sleek Interface" elegant dark mode style)
// =========================================================
val DarkDarkBg = Color(0xFF200840)
val DarkDarkSurface = Color(0xFF2D1453)
val DarkDarkSurfaceLevel2 = Color(0xFF3B1E66)
val DarkDarkSurfaceLevel3 = Color(0xFF4A2C7A)
val DarkCrimsonRed = Color(0xFFF53099)
val DarkCrimsonRedDim = Color(0xFF5A0033)
val DarkBronzeGold = Color(0xFFBAB203)
val DarkBronzeGoldBright = Color(0xFFE2E2E9)
val DarkEmeraldGreen = Color(0xFFDFF6BD)
val DarkAccentBlue = Color(0xFF7A88B2)
val DarkOffWhiteText = Color(0xFFF8FBF0)
val DarkDimMutedText = Color(0xFFB5BFDB)
val DarkDarkGreyBorder = Color(0xFF7A88B2)
val DarkCharcoalGray = Color(0xFF130429)

// =========================================================
// Dynamic, Composable-Aware Semantic References
// =========================================================
val DarkBg: Color @Composable get() = MaterialTheme.colorScheme.background
val DarkSurface: Color @Composable get() = MaterialTheme.colorScheme.surface
val DarkSurfaceLevel2: Color @Composable get() = MaterialTheme.colorScheme.surfaceVariant
val DarkSurfaceLevel3: Color @Composable get() = MaterialTheme.colorScheme.secondaryContainer
val CrimsonRed: Color @Composable get() = MaterialTheme.colorScheme.error
val CrimsonRedDim: Color @Composable get() = MaterialTheme.colorScheme.errorContainer
val BronzeGold: Color @Composable get() = MaterialTheme.colorScheme.primary
val BronzeGoldBright: Color @Composable get() = MaterialTheme.colorScheme.onPrimaryContainer
val EmeraldGreen: Color @Composable get() = MaterialTheme.colorScheme.tertiary
val AccentBlue: Color @Composable get() = MaterialTheme.colorScheme.secondary
val OffWhiteText: Color @Composable get() = MaterialTheme.colorScheme.onBackground
val DimMutedText: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
val DarkGreyBorder: Color @Composable get() = MaterialTheme.colorScheme.outline
val CharcoalGray: Color @Composable get() = MaterialTheme.colorScheme.onSecondary
