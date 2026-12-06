/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.helper

import android.Manifest
import android.content.Context
import android.os.Process
import android.util.Log
import androidx.core.content.edit
import com.aurora.extensions.TAG
import com.aurora.extensions.isOAndAbove
import com.aurora.extensions.isRAndAbove
import com.aurora.extensions.isSAndAbove
import com.aurora.extensions.isTAndAbove
import com.aurora.store.ComposeActivity
import com.aurora.store.data.installer.AppInstaller
import com.aurora.store.data.installer.ShizukuInstaller
import com.aurora.store.data.model.Installer
import com.aurora.store.util.Preferences
import com.aurora.store.util.Preferences.PREFERENCE_INSTALLER_ID
import com.aurora.store.util.Preferences.PREFERENCE_SHIZUKU_FIRST_RUN_HANDLED

/**
 * First-launch helper that detects Shizuku, configures the Shizuku installer, and grants
 * installer, storage, notification, battery-whitelist, and app-link permissions via Shizuku.
 */
object ShizukuSetupHelper {

    fun needsFirstLaunchSetup(context: Context): Boolean =
        isOAndAbove &&
            !Preferences.getBoolean(context, PREFERENCE_SHIZUKU_FIRST_RUN_HANDLED, false)

    fun markHandled(context: Context) {
        Preferences.putBooleanNow(context, PREFERENCE_SHIZUKU_FIRST_RUN_HANDLED, true)
    }

    /**
     * Persists [Installer.SHIZUKU] synchronously, then runs all permission grants inside a
     * single Shizuku shell script. Changing `REQUEST_INSTALL_PACKAGES` / `MANAGE_EXTERNAL_STORAGE`
     * via `appops` causes Android to terminate the client process, so running everything in one
     * `sh -c` process with `PIPE` ignored ensures all grants complete and Aurora TV relaunches
     * if killed mid-script.
     */
    fun applyShizukuSetup(context: Context): Boolean {
        if (!isOAndAbove || !AppInstaller.hasShizukuPerm(context)) return false

        // Persist installer and handled state synchronously before appops can kill this process.
        Preferences.getPrefs(context).edit(commit = true) {
            putInt(PREFERENCE_INSTALLER_ID, Installer.SHIZUKU.ordinal)
            putBoolean(PREFERENCE_SHIZUKU_FIRST_RUN_HANDLED, true)
        }

        val pkg = context.packageName
        val userId = (Process.myUid() / 100_000).toString()
        val activityComponent = "$pkg/${ComposeActivity::class.java.name}"

        val script = buildList {
            // Keep running inside shizuku_server if Android terminates the Aurora client process.
            add("trap '' PIPE")
            add("exec >/dev/null 2>&1")
            add("pm grant --user $userId $pkg ${Manifest.permission.READ_EXTERNAL_STORAGE}")
            add("pm grant --user $userId $pkg ${Manifest.permission.WRITE_EXTERNAL_STORAGE}")
            if (isTAndAbove) {
                add("pm grant --user $userId $pkg ${Manifest.permission.POST_NOTIFICATIONS}")
            }
            add("dumpsys deviceidle whitelist +$pkg")
            if (isSAndAbove) {
                add(
                    "pm set-app-links-user-selection --user $userId --package $pkg true " +
                        "play.google.com market.android.com"
                )
            }
            if (isRAndAbove) {
                add("appops set --user $userId $pkg MANAGE_EXTERNAL_STORAGE allow")
            }
            add(
                "setsid sh -c \"sleep 1; pidof $pkg >/dev/null 2>&1 || " +
                    "am start --user $userId -n $activityComponent\" </dev/null >/dev/null 2>&1 &"
            )
            add("appops set --user $userId $pkg REQUEST_INSTALL_PACKAGES allow")
        }.joinToString("\n")

        ShizukuInstaller.exec(context, listOf("sh", "-c", script)).onFailure { error ->
            Log.w(TAG, "Shizuku setup script failed for $pkg", error)
        }

        Log.i(TAG, "Shizuku setup completed for $pkg")
        return true
    }
}
