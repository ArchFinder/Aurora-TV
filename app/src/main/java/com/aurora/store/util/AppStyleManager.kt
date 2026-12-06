/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.compositionLocalOf
import androidx.core.content.edit
import com.aurora.store.R

enum class AppStyle(
    val id: Int,
    val aliasClassName: String,
    @StringRes val labelRes: Int,
    @StringRes val appNameRes: Int,
    @DrawableRes val logoRes: Int
) {
    AURORA_TV(
        id = 0,
        aliasClassName = "com.aurora.store.LauncherAuroraTv",
        labelRes = R.string.pref_ui_style_aurora_tv,
        appNameRes = R.string.style_aurora_tv_app_name,
        logoRes = R.drawable.ic_logo
    ),
    JIO(
        id = 1,
        aliasClassName = "com.aurora.store.LauncherJio",
        labelRes = R.string.pref_ui_style_jio,
        appNameRes = R.string.style_jio_app_name,
        logoRes = R.drawable.ic_logo_jio
    ),
    PLAY_STORE(
        id = 2,
        aliasClassName = "com.aurora.store.LauncherPlayStore",
        labelRes = R.string.pref_ui_style_play_store,
        appNameRes = R.string.style_play_store_app_name,
        logoRes = R.drawable.ic_logo_playstore
    );

    companion object {
        fun fromId(id: Int): AppStyle = entries.firstOrNull { it.id == id } ?: AURORA_TV
    }
}

val LocalAppStyle = compositionLocalOf { AppStyle.AURORA_TV }

object AppStyleManager {

    fun isJioDevice(): Boolean =
        Build.MANUFACTURER.contains("jio", ignoreCase = true) ||
            Build.BRAND.contains("jio", ignoreCase = true)

    fun defaultStyle(): AppStyle =
        if (isJioDevice()) AppStyle.JIO else AppStyle.AURORA_TV

    fun currentStyle(context: Context): AppStyle {
        val defaultStyle = defaultStyle()
        val userSet = Preferences.getBoolean(
            context,
            Preferences.PREFERENCE_APP_STYLE_USER_SET,
            false
        )
        val savedId = Preferences.getInteger(
            context,
            Preferences.PREFERENCE_APP_STYLE,
            defaultStyle.id
        )
        return when {
            userSet -> AppStyle.fromId(savedId)
            savedId != AppStyle.AURORA_TV.id -> AppStyle.fromId(savedId)
            else -> defaultStyle
        }
    }

    fun applyStyle(context: Context, style: AppStyle) {
        Preferences.getPrefs(context).edit(commit = true) {
            putInt(Preferences.PREFERENCE_APP_STYLE, style.id)
            putBoolean(Preferences.PREFERENCE_APP_STYLE_USER_SET, true)
        }
        syncLauncherAlias(context, style)
    }

    fun syncLauncherAlias(context: Context, activeStyle: AppStyle = currentStyle(context)) {
        val pm = context.packageManager
        // Enable the target alias first so there is never a moment with zero launcher icons.
        setAliasState(pm, context, activeStyle.aliasClassName, enabled = true)
        AppStyle.entries
            .filter { it != activeStyle }
            .forEach { other ->
                setAliasState(pm, context, other.aliasClassName, enabled = false)
            }
    }

    private fun setAliasState(
        pm: PackageManager,
        context: Context,
        className: String,
        enabled: Boolean
    ) {
        val component = ComponentName(context.packageName, className)
        val desiredState = if (enabled) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        runCatching {
            if (pm.getComponentEnabledSetting(component) != desiredState) {
                pm.setComponentEnabledSetting(
                    component,
                    desiredState,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }
}
