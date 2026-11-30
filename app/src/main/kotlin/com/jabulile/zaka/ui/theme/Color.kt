package com.jabulile.zaka.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * Zaka's palette. Since dynamic colour was switched off by default, this is
 * what every device shows, not a fallback for the ones too old to theme.
 *
 * The app's mark is a rand coin, so primary is its brass, with a warm sand
 * for secondary and the green that reads as money here for tertiary. The
 * surfaces are warm rather than neutral grey, which keeps a screen full of
 * numbers from looking like a spreadsheet, and every accent sits on the same
 * side of the colour wheel as the icon.
 */

private val Brass40 = Color(0xFF7A5A12)
private val Brass30 = Color(0xFF5C4300)
private val Brass80 = Color(0xFFF0C04E)
private val Brass90 = Color(0xFFFFDF9C)
private val Brass20 = Color(0xFF3F2E00)

/*
 * Secondary was the coin's nickel, which was true to the mark and wrong on
 * screen. Material fills a selected chip and the navigation bar's indicator
 * from secondaryContainer, so the two most visible pieces of state in the app
 * came out cool grey-blue while everything around them was brass — exactly
 * the mismatch that turning dynamic colour off was meant to end. It is a warm
 * sand now: still a step away from primary, so selection reads as selection,
 * but on the same side of the colour wheel as the coin.
 */
private val Sand40 = Color(0xFF7A6136)
private val Sand30 = Color(0xFF5D4824)
private val Sand80 = Color(0xFFE8C98E)
private val Sand90 = Color(0xFFF5E2BC)
private val Sand20 = Color(0xFF42310F)

private val Green40 = Color(0xFF10684F)
private val Green30 = Color(0xFF00513B)
private val Green80 = Color(0xFF88D6B8)
private val Green90 = Color(0xFFA4F2D3)
private val Green20 = Color(0xFF003828)

internal val ZakaLightColors = lightColorScheme(
    primary = Brass40,
    onPrimary = Color.White,
    primaryContainer = Brass90,
    onPrimaryContainer = Brass30,
    inversePrimary = Brass80,
    secondary = Sand40,
    onSecondary = Color.White,
    secondaryContainer = Sand90,
    onSecondaryContainer = Sand30,
    tertiary = Green40,
    onTertiary = Color.White,
    tertiaryContainer = Green90,
    onTertiaryContainer = Green30,
    background = Color(0xFFFBF8F3),
    onBackground = Color(0xFF1D1B16),
    surface = Color(0xFFFBF8F3),
    onSurface = Color(0xFF1D1B16),
    surfaceVariant = Color(0xFFEBE2CF),
    onSurfaceVariant = Color(0xFF4C4639),
    surfaceDim = Color(0xFFDDD8CE),
    surfaceBright = Color(0xFFFBF8F3),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F1E8),
    surfaceContainer = Color(0xFFF0EBE1),
    surfaceContainerHigh = Color(0xFFEAE5DB),
    surfaceContainerHighest = Color(0xFFE4DFD5),
    inverseSurface = Color(0xFF32302A),
    inverseOnSurface = Color(0xFFF5F0E6),
    outline = Color(0xFF7E7667),
    outlineVariant = Color(0xFFCFC6B4),
    scrim = Color.Black,
)

internal val ZakaDarkColors = darkColorScheme(
    primary = Brass80,
    onPrimary = Brass20,
    primaryContainer = Brass30,
    onPrimaryContainer = Brass90,
    inversePrimary = Brass40,
    secondary = Sand80,
    onSecondary = Sand20,
    secondaryContainer = Sand30,
    onSecondaryContainer = Sand90,
    tertiary = Green80,
    onTertiary = Green20,
    tertiaryContainer = Green30,
    onTertiaryContainer = Green90,
    background = Color(0xFF14110D),
    onBackground = Color(0xFFE8E2D9),
    surface = Color(0xFF14110D),
    onSurface = Color(0xFFE8E2D9),
    surfaceVariant = Color(0xFF4C4639),
    onSurfaceVariant = Color(0xFFCFC6B4),
    surfaceDim = Color(0xFF14110D),
    surfaceBright = Color(0xFF3B362E),
    surfaceContainerLowest = Color(0xFF0E0C09),
    surfaceContainerLow = Color(0xFF1C1915),
    surfaceContainer = Color(0xFF201D18),
    surfaceContainerHigh = Color(0xFF2B2722),
    surfaceContainerHighest = Color(0xFF363129),
    inverseSurface = Color(0xFFE8E2D9),
    inverseOnSurface = Color(0xFF32302A),
    outline = Color(0xFF988F7E),
    outlineVariant = Color(0xFF4C4639),
    scrim = Color.Black,
)

/**
 * Amber, for a budget that is nearly gone.
 *
 * Material's colour scheme has no warning role, and the obvious stand-in —
 * tertiary — is the green that reads as money in this app. A bar that turned
 * green at the moment the budget ran out was saying "fine" at the one point
 * where it should be saying "careful".
 */
internal val ZakaWarningLight = Color(0xFFB06A1E)
internal val ZakaWarningDark = Color(0xFFE8A54A)
