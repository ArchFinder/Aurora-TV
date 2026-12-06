/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

object CorusPalette {
    val Blue = Color(0xFF1A73E8)
    val DeepBlue = Color(0xFF0B57D0)
    val PaleBlue = Color(0xFFD7E7FF)
    val Yellow = Color(0xFFF3B20C)
    val DeepYellow = Color(0xFFC98F00)
    val PaleYellow = Color(0xFFFFE57F)
    val TextYellow = Color(0xFFFFE066)
    val MutedYellow = Color(0xFFD4A72C)
    val YellowSurfaceDim = Color(0xFF060502)
    val YellowSurface = Color(0xFF0A0904)
    val YellowContainerLow = Color(0xFF151208)
    val YellowContainer = Color(0xFF1B170A)
    val YellowContainerHigh = Color(0xFF26200C)
    val YellowContainerHighest = Color(0xFF332B10)
    val YellowOutline = Color(0xFF9E8129)
    val YellowOutlineVariant = Color(0xFF423612)
    val OnYellowDark = Color(0xFF1A1400)
    val White = Color(0xFFFFFFFF)
    val Black = Color(0xFF0E0E10)
    val DeepBlack = Color(0xFF0E0E10)

    val SurfaceDim = Color(0xFF09090B)
    val Surface = Color(0xFF0E0E10)
    val SurfaceBright = Color(0xFF28292D)
    val SurfaceContainerLowest = Color(0xFF09090B)
    val SurfaceContainerLow = Color(0xFF16171A)
    val SurfaceContainer = Color(0xFF1E1F23)
    val SurfaceContainerHigh = Color(0xFF26272B)
    val SurfaceContainerHighest = Color(0xFF33353A)

    val Secondary = Color(0xFF9AA0A6)
    val Tertiary = Color(0xFFF1F3F4)
    val Outline = Color(0xFF5F6368)
    val OutlineVariant = Color(0xFF2C2E33)

    val Grey100 = Color(0xFFF1F3F4)
    val Grey500 = Outline
}

val CorusDarkColorScheme = darkColorScheme(
    primary = CorusPalette.Grey100,
    onPrimary = Color(0xFF111113),
    primaryContainer = CorusPalette.SurfaceContainerHigh,
    onPrimaryContainer = CorusPalette.Grey100,
    secondary = CorusPalette.Secondary,
    onSecondary = Color(0xFF111113),
    secondaryContainer = CorusPalette.SurfaceContainerHigh,
    onSecondaryContainer = CorusPalette.Grey100,
    tertiary = CorusPalette.White,
    onTertiary = Color(0xFF111113),
    tertiaryContainer = CorusPalette.SurfaceContainer,
    onTertiaryContainer = CorusPalette.Grey100,
    error = CorusPalette.Blue,
    onError = CorusPalette.White,
    errorContainer = CorusPalette.SurfaceContainer,
    onErrorContainer = CorusPalette.PaleBlue,
    background = CorusPalette.DeepBlack,
    onBackground = CorusPalette.Grey100,
    surface = CorusPalette.DeepBlack,
    onSurface = CorusPalette.Grey100,
    surfaceDim = CorusPalette.SurfaceDim,
    surfaceBright = CorusPalette.SurfaceBright,
    surfaceContainerLowest = CorusPalette.SurfaceContainerLowest,
    surfaceContainerLow = CorusPalette.SurfaceContainerLow,
    surfaceContainer = CorusPalette.SurfaceContainer,
    surfaceContainerHigh = CorusPalette.SurfaceContainerHigh,
    surfaceContainerHighest = CorusPalette.SurfaceContainerHighest,
    surfaceVariant = CorusPalette.SurfaceContainerHighest,
    onSurfaceVariant = CorusPalette.Secondary,
    outline = CorusPalette.Outline,
    outlineVariant = CorusPalette.OutlineVariant,
    inverseSurface = CorusPalette.White,
    inverseOnSurface = Color(0xFF111113),
    inversePrimary = CorusPalette.DeepBlue,
    scrim = Color(0xFF000000)
)

val CorusJioDarkColorScheme = darkColorScheme(
    primary = CorusPalette.Yellow,
    onPrimary = CorusPalette.OnYellowDark,
    primaryContainer = CorusPalette.Yellow,
    onPrimaryContainer = CorusPalette.OnYellowDark,
    secondary = CorusPalette.TextYellow,
    onSecondary = CorusPalette.OnYellowDark,
    secondaryContainer = CorusPalette.Yellow,
    onSecondaryContainer = CorusPalette.OnYellowDark,
    tertiary = CorusPalette.PaleYellow,
    onTertiary = CorusPalette.OnYellowDark,
    tertiaryContainer = CorusPalette.YellowContainerHighest,
    onTertiaryContainer = CorusPalette.PaleYellow,
    error = CorusPalette.Yellow,
    onError = CorusPalette.OnYellowDark,
    errorContainer = CorusPalette.YellowContainer,
    onErrorContainer = CorusPalette.PaleYellow,
    background = CorusPalette.YellowSurface,
    onBackground = CorusPalette.TextYellow,
    surface = CorusPalette.YellowSurface,
    onSurface = CorusPalette.TextYellow,
    surfaceDim = CorusPalette.YellowSurfaceDim,
    surfaceBright = CorusPalette.YellowContainerHigh,
    surfaceContainerLowest = CorusPalette.YellowSurfaceDim,
    surfaceContainerLow = CorusPalette.YellowContainerLow,
    surfaceContainer = CorusPalette.YellowContainer,
    surfaceContainerHigh = CorusPalette.YellowContainerHigh,
    surfaceContainerHighest = CorusPalette.YellowContainerHighest,
    surfaceVariant = CorusPalette.YellowContainerHighest,
    onSurfaceVariant = CorusPalette.MutedYellow,
    outline = CorusPalette.YellowOutline,
    outlineVariant = CorusPalette.YellowOutlineVariant,
    inverseSurface = CorusPalette.TextYellow,
    inverseOnSurface = CorusPalette.YellowContainerLow,
    inversePrimary = CorusPalette.DeepYellow,
    scrim = CorusPalette.Black
)

@Composable
@ReadOnlyComposable
private fun isAppInDarkTheme(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f

val warningColor: Color
    @Composable @ReadOnlyComposable
    get() = if (isAppInDarkTheme()) Color(0xFFFFB74D) else Color(0xFFFF7600)

val successColor: Color
    @Composable @ReadOnlyComposable
    get() = if (isAppInDarkTheme()) Color(0xFF5BD27A) else Color(0xFF1B8738)

val colorGreen: Color
    @Composable @ReadOnlyComposable
    get() = if (isAppInDarkTheme()) Color(0xFF81C784) else Color(0xFF388E3C)

val colorRed: Color
    @Composable @ReadOnlyComposable
    get() = if (isAppInDarkTheme()) Color(0xFFE57373) else Color(0xFFD32F2F)

val BrandLightColorScheme = lightColorScheme(
    primary = Color(0xFF6C63FF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE4DFFF),
    onPrimaryContainer = Color(0xFF1A0066),
    secondary = Color(0xFF5C5D72),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE1E0F9),
    onSecondaryContainer = Color(0xFF191A2C),
    tertiary = Color(0xFF78536B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD8EE),
    onTertiaryContainer = Color(0xFF2E1126),
    background = Color(0xFFFCF8FF),
    onBackground = Color(0xFF1B1B21),
    surface = Color(0xFFFCF8FF),
    onSurface = Color(0xFF1B1B21),
    surfaceVariant = Color(0xFFE4E1EC),
    onSurfaceVariant = Color(0xFF47464F),
    outline = Color(0xFF777680),
    outlineVariant = Color(0xFFC8C5D0),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

val BrandDarkColorScheme = darkColorScheme(
    primary = Color(0xFFC8BFFF),
    onPrimary = Color(0xFF31149C),
    primaryContainer = Color(0xFF534BD6),
    onPrimaryContainer = Color(0xFFE4DFFF),
    secondary = Color(0xFFC5C4DD),
    onSecondary = Color(0xFF2E2F42),
    secondaryContainer = Color(0xFF444559),
    onSecondaryContainer = Color(0xFFE1E0F9),
    tertiary = Color(0xFFE8B9D5),
    onTertiary = Color(0xFF46263B),
    tertiaryContainer = Color(0xFF5E3C52),
    onTertiaryContainer = Color(0xFFFFD8EE),
    background = Color(0xFF131318),
    onBackground = Color(0xFFE4E1E9),
    surface = Color(0xFF131318),
    onSurface = Color(0xFFE4E1E9),
    surfaceVariant = Color(0xFF47464F),
    onSurfaceVariant = Color(0xFFC8C5D0),
    outline = Color(0xFF918F9A),
    outlineVariant = Color(0xFF47464F),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

val JioBrandLightColorScheme = BrandLightColorScheme.copy(
    primary = Color(0xFFD99B00),
    onPrimary = Color(0xFF1A1400),
    primaryContainer = Color(0xFFFFE599),
    onPrimaryContainer = Color(0xFF2B2000)
)

val JioBrandDarkColorScheme = BrandDarkColorScheme.copy(
    primary = CorusPalette.Yellow,
    onPrimary = CorusPalette.OnYellowDark,
    primaryContainer = CorusPalette.Yellow,
    onPrimaryContainer = CorusPalette.OnYellowDark,
    secondary = CorusPalette.TextYellow,
    secondaryContainer = CorusPalette.Yellow,
    onSecondaryContainer = CorusPalette.OnYellowDark,
    background = CorusPalette.YellowSurface,
    onBackground = CorusPalette.TextYellow,
    surface = CorusPalette.YellowSurface,
    onSurface = CorusPalette.TextYellow,
    onSurfaceVariant = CorusPalette.MutedYellow
)

val PlayStoreBrandLightColorScheme = BrandLightColorScheme.copy(
    primary = Color(0xFF01875F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD3F4E5),
    onPrimaryContainer = Color(0xFF002116),
    secondary = Color(0xFF1A73E8),
    onSecondary = Color(0xFFFFFFFF)
)

val PlayStoreBrandDarkColorScheme = BrandDarkColorScheme.copy(
    primary = Color(0xFFA8C7FA),
    onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF0842A0),
    onPrimaryContainer = Color(0xFFD3E3FD),
    secondary = Color(0xFF6DD58C),
    onSecondary = Color(0xFF00391B),
    background = Color(0xFF0E0E10),
    onBackground = Color(0xFFF1F3F4),
    surface = Color(0xFF0E0E10),
    onSurface = Color(0xFFF1F3F4),
    onSurfaceVariant = Color(0xFF9AA0A6)
)
