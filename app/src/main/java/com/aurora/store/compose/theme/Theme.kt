/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2024-2025 The Calyx Institute
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.theme

import android.content.SharedPreferences
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.aurora.store.R
import com.aurora.store.util.AppStyle
import com.aurora.store.util.AppStyleManager
import com.aurora.store.util.LocalAppStyle
import com.aurora.store.util.PackageUtil
import com.aurora.store.util.Preferences

private val LeagueSpartan = FontFamily(
    Font(R.font.league_spartan_regular, FontWeight.W400),
    Font(R.font.league_spartan_medium, FontWeight.W500),
    Font(R.font.league_spartan_semibold, FontWeight.W600),
    Font(R.font.league_spartan_bold, FontWeight.W700)
)

private fun corusStyle(
    fontFamily: FontFamily,
    size: TextUnit,
    lineHeight: TextUnit,
    weight: FontWeight,
    letterSpacing: TextUnit = 0.sp
) = TextStyle(
    fontFamily = fontFamily,
    fontSize = size,
    lineHeight = lineHeight,
    fontWeight = weight,
    letterSpacing = letterSpacing
)

object CorusType {
    val DisplayLg = corusStyle(
        fontFamily = LeagueSpartan,
        size = 38.sp,
        lineHeight = 44.sp,
        weight = FontWeight.W700,
        letterSpacing = (-0.5).sp
    )
    val DisplayLgMobile = corusStyle(
        fontFamily = LeagueSpartan,
        size = 28.sp,
        lineHeight = 34.sp,
        weight = FontWeight.W700,
        letterSpacing = (-0.25).sp
    )
    val HeadlineLg = corusStyle(
        fontFamily = LeagueSpartan,
        size = 26.sp,
        lineHeight = 32.sp,
        weight = FontWeight.W600,
        letterSpacing = (-0.25).sp
    )
    val HeadlineMd = corusStyle(
        fontFamily = LeagueSpartan,
        size = 19.sp,
        lineHeight = 24.sp,
        weight = FontWeight.W600
    )
    val TitleLg = corusStyle(
        fontFamily = LeagueSpartan,
        size = 16.sp,
        lineHeight = 22.sp,
        weight = FontWeight.W600
    )
    val TitleMd = corusStyle(
        fontFamily = LeagueSpartan,
        size = 15.sp,
        lineHeight = 20.sp,
        weight = FontWeight.W500
    )
    val BodyLg = corusStyle(
        fontFamily = LeagueSpartan,
        size = 15.sp,
        lineHeight = 22.sp,
        weight = FontWeight.W400
    )
    val BodyMd = corusStyle(
        fontFamily = LeagueSpartan,
        size = 13.sp,
        lineHeight = 18.sp,
        weight = FontWeight.W400,
        letterSpacing = 0.1.sp
    )
    val LabelLg = corusStyle(
        fontFamily = LeagueSpartan,
        size = 13.sp,
        lineHeight = 18.sp,
        weight = FontWeight.W500,
        letterSpacing = 0.1.sp
    )
    val LabelSm = corusStyle(
        fontFamily = LeagueSpartan,
        size = 11.sp,
        lineHeight = 14.sp,
        weight = FontWeight.W500,
        letterSpacing = 0.2.sp
    )
}

object CorusSpace {
    val GutterXS = 4.dp
    val GutterSM = 8.dp
    val GutterMD = 16.dp
    val GutterLG = 22.dp
    val GutterXL = 28.dp
    val Section = 32.dp
    val PageMargin = 54.dp
}

object CorusRadius {
    val SM = 8.dp
    val MD = 10.dp
    val LG = 14.dp
    val XL = 24.dp
    val Full = 9999.dp
}

object CorusSize {
    val Brand = 36.dp
    val IconButton = 40.dp
    val Avatar = 32.dp
    val NavPillHeight = 32.dp
    val ChipHeight = 32.dp
    val ButtonHeight = 40.dp
    val SearchHeight = 44.dp
    val ContentMaxWidth = 1600.dp
}

val CorusTvTypography = Typography(
    displayLarge = CorusType.DisplayLg,
    displayMedium = CorusType.DisplayLgMobile,
    displaySmall = CorusType.HeadlineLg,
    headlineLarge = CorusType.HeadlineLg,
    headlineMedium = CorusType.HeadlineMd,
    headlineSmall = CorusType.HeadlineMd,
    titleLarge = CorusType.TitleLg,
    titleMedium = CorusType.TitleMd,
    titleSmall = CorusType.TitleMd,
    bodyLarge = CorusType.BodyLg,
    bodyMedium = CorusType.BodyMd,
    bodySmall = CorusType.BodyMd,
    labelLarge = CorusType.LabelLg,
    labelMedium = CorusType.LabelSm,
    labelSmall = CorusType.LabelSm
)

val CorusTvShapes = Shapes(
    extraSmall = RoundedCornerShape(CorusRadius.SM),
    small = RoundedCornerShape(CorusRadius.MD),
    medium = RoundedCornerShape(CorusRadius.MD),
    large = RoundedCornerShape(CorusRadius.LG),
    extraLarge = RoundedCornerShape(CorusRadius.XL)
)

@Composable
fun AuroraTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val isTv = PackageUtil.isTv(context)

    var themeStyle by remember {
        mutableIntStateOf(Preferences.getInteger(context, Preferences.PREFERENCE_THEME_STYLE))
    }
    var appStyle by remember {
        mutableStateOf(AppStyleManager.currentStyle(context))
    }
    var dynamicColor by remember {
        mutableStateOf(
            Preferences.getBoolean(
                context,
                Preferences.PREFERENCE_DYNAMIC_COLORS,
                Preferences.dynamicColorsDefault
            )
        )
    }
    DisposableEffect(Unit) {
        val prefs = Preferences.getPrefs(context)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                Preferences.PREFERENCE_THEME_STYLE ->
                    themeStyle = Preferences.getInteger(context, key)

                Preferences.PREFERENCE_APP_STYLE,
                Preferences.PREFERENCE_APP_STYLE_USER_SET ->
                    appStyle = AppStyleManager.currentStyle(context)

                Preferences.PREFERENCE_DYNAMIC_COLORS ->
                    dynamicColor =
                        Preferences.getBoolean(context, key, Preferences.dynamicColorsDefault)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val useDynamicColor = !isTv &&
        appStyle == AppStyle.AURORA_TV &&
        dynamicColor &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val lightScheme = when {
        appStyle == AppStyle.JIO -> JioBrandLightColorScheme
        appStyle == AppStyle.PLAY_STORE -> PlayStoreBrandLightColorScheme
        useDynamicColor -> dynamicLightColorScheme(context)
        else -> BrandLightColorScheme
    }

    val darkScheme = when {
        appStyle == AppStyle.JIO -> JioBrandDarkColorScheme
        appStyle == AppStyle.PLAY_STORE -> PlayStoreBrandDarkColorScheme
        useDynamicColor -> dynamicDarkColorScheme(context)
        else -> BrandDarkColorScheme
    }

    val colorScheme = when {
        isTv -> if (appStyle == AppStyle.JIO) CorusJioDarkColorScheme else CorusDarkColorScheme
        themeStyle == 1 -> lightScheme
        themeStyle == 2 -> darkScheme
        else -> if (isSystemInDarkTheme()) darkScheme else lightScheme
    }

    val darkTheme = when {
        isTv -> true
        themeStyle == 1 -> false
        themeStyle == 2 -> true
        else -> isSystemInDarkTheme()
    }

    val view = LocalView.current
    val activity = LocalActivity.current
    if (!view.isInEditMode) {
        SideEffect {
            val currentActivity = activity ?: return@SideEffect
            WindowCompat
                .getInsetsController(currentActivity.window, view)
                .apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
        }
    }

    CompositionLocalProvider(LocalAppStyle provides appStyle) {
        if (isTv) {
            MaterialExpressiveTheme(
                colorScheme = colorScheme,
                typography = CorusTvTypography,
                shapes = CorusTvShapes,
                content = content
            )
        } else {
            MaterialExpressiveTheme(colorScheme = colorScheme, content = content)
        }
    }
}
