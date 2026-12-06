/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.extensions

import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import androidx.core.content.pm.PackageInfoCompat
import com.aurora.gplayapi.model.App
import com.aurora.gplayapi.model.Artwork
import java.io.File

fun PackageInfo.isValidApp(packageManager: PackageManager): Boolean {
    if (this.applicationInfo == null || this.packageName.isEmpty()) return false

    // Filter out core AOSP system apps
    if (this.applicationInfo!!.flags and ApplicationInfo.FLAG_SYSTEM != 0) {
        if (this.packageName.endsWith(".resources")) return false
        if (this.applicationInfo!!.loadLabel(packageManager).startsWith(this.packageName)) {
            return false
        }
        if (this.versionName?.endsWith("system image") == true) return false
        if (this.versionName?.endsWith("-initial") == true) return false
        if (this.versionName == Build.VERSION.RELEASE &&
            PackageInfoCompat.getLongVersionCode(this) == Build.VERSION.SDK_INT.toLong()
        ) {
            return false
        }
    }

    return when {
        isQAndAbove -> {
            Process.isApplicationUid(this.applicationInfo!!.uid) &&
                !this.applicationInfo!!.isResourceOverlay &&
                !this.isApex
        }

        isNAndAbove -> Process.isApplicationUid(this.applicationInfo!!.uid)

        else -> this.versionName != null
    }
}

fun PackageInfo.localIconUrl(): String {
    val iconRes = applicationInfo?.icon ?: 0
    return if (iconRes != 0) "android.resource://$packageName/$iconRes" else ""
}

/**
 * Builds a minimal local [App] entry for installed packages that are not listed on Google Play
 * (e.g., GitHub, F-Droid, or sideloaded APKs).
 */
fun PackageInfo.toInstalledApp(
    packageManager: PackageManager,
    label: String? = null,
    sizeBytes: Long = 0L
): App {
    val appInfo = applicationInfo
    val resolvedLabel = label
        ?.takeIf { it.isNotBlank() }
        ?: appInfo?.loadLabel(packageManager)?.toString()
        ?: packageName
    val resolvedSize = when {
        sizeBytes > 0L -> sizeBytes
        appInfo?.sourceDir != null -> runCatching { File(appInfo.sourceDir).length() }.getOrDefault(0L)
        else -> 0L
    }
    return App(
        packageName = packageName,
        displayName = resolvedLabel,
        versionName = versionName.orEmpty(),
        versionCode = PackageInfoCompat.getLongVersionCode(this),
        size = resolvedSize,
        iconArtwork = Artwork(url = localIconUrl()),
        targetSdk = appInfo?.targetSdkVersion ?: 0,
        isFree = true,
        inPlayStore = false,
        isInstalled = true
    )
}
