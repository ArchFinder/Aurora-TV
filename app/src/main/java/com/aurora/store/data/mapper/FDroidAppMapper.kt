/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.mapper

import com.aurora.gplayapi.model.App
import com.aurora.gplayapi.model.AppFile
import com.aurora.gplayapi.model.AppInfo
import com.aurora.gplayapi.model.Artwork
import com.aurora.gplayapi.model.ContentRating
import com.aurora.store.data.model.FDroidApp
import com.aurora.store.data.model.FDroidDefaults

object FDroidAppMapper {

    fun toApp(entry: FDroidApp): App = App(
        packageName = entry.packageName,
        displayName = entry.displayName,
        shortDescription = entry.summary,
        description = entry.description,
        developerName = entry.developerName,
        developerWebsite = entry.sourceUrl.ifBlank { entry.websiteUrl },
        versionCode = entry.versionCode,
        versionName = entry.versionName,
        size = entry.size,
        iconArtwork = Artwork(url = entry.iconUrl),
        coverArtwork = Artwork(url = entry.heroUrl),
        fileList = listOf(
            AppFile(
                name = entry.apkUrl.substringAfterLast('/'),
                url = entry.apkUrl,
                size = entry.size,
                type = AppFile.Type.BASE,
                sha256 = entry.sha256
            )
        ),
        categoryName = listOfNotNull(
            FDroidDefaults.SOURCE_LABEL,
            entry.categories.firstOrNull()
        ).joinToString("  •  "),
        appInfo = AppInfo(
            linkedMapOf<String, String>().apply {
                put("Source", FDroidDefaults.SOURCE_LABEL)
                if (entry.license.isNotBlank()) put("License", entry.license)
                if (entry.sha256.isNotBlank()) put("APK SHA-256", entry.sha256)
                if (entry.sourceUrl.isNotBlank()) put("Source code", entry.sourceUrl)
            }
        ),
        contentRating = ContentRating(title = "Not rated"),
        isFree = true,
        containsAds = false,
        offerType = 0,
        targetSdk = entry.targetSdk,
        updatedOn = "",
        inPlayStore = false,
        isInstalled = false
    )
}
