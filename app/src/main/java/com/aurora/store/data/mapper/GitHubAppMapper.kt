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
import com.aurora.store.data.model.GitHubApp
import com.aurora.store.data.model.GitHubDefaults

object GitHubAppMapper {

    fun toApp(entry: GitHubApp): App = App(
        packageName = entry.packageName,
        displayName = entry.displayName,
        shortDescription = entry.summary,
        description = readmeDescription(entry),
        developerName = entry.developerName,
        developerWebsite = entry.sourceUrl.ifBlank { entry.websiteUrl },
        versionCode = entry.versionCode,
        versionName = entry.versionName,
        size = entry.size,
        iconArtwork = Artwork(url = entry.logoUrl.ifBlank { entry.iconUrl }),
        coverArtwork = Artwork(
            url = entry.heroUrl.ifBlank { entry.screenshots.firstOrNull().orEmpty() }
        ),
        screenshots = entry.screenshots.map { url -> Artwork(url = url) },
        changes = entry.changelog,
        fileList = listOf(
            AppFile(
                name = entry.assetName.ifBlank { entry.apkUrl.substringAfterLast('/') },
                url = entry.apkUrl,
                size = entry.size,
                type = AppFile.Type.BASE,
                sha256 = entry.sha256
            )
        ),
        categoryName = listOfNotNull(
            GitHubDefaults.SOURCE_LABEL,
            entry.categories.firstOrNull()
        ).joinToString("  •  "),
        appInfo = AppInfo(sourceInfo(entry)),
        contentRating = ContentRating(title = "Not rated"),
        isFree = true,
        containsAds = false,
        offerType = 0,
        targetSdk = entry.targetSdk,
        updatedOn = entry.releaseDate,
        inPlayStore = false,
        isInstalled = false
    )

    private fun sourceInfo(entry: GitHubApp): Map<String, String> = linkedMapOf<String, String>()
        .apply {
            put("Source", GitHubDefaults.SOURCE_LABEL)
            if (entry.repository.isNotBlank()) put("Repository", entry.repository)
            if (entry.releaseTag.isNotBlank()) put("Release tag", entry.releaseTag)
            if (entry.license.isNotBlank()) put("License", entry.license)
            if (entry.sha256.isNotBlank()) put("APK SHA-256", entry.sha256)
            if (entry.signerSha256.isNotBlank()) {
                put("Signer SHA-256", entry.signerSha256)
                put("Verification", "SHA-256 and developer signature pinned")
            } else {
                put("Verification", "SHA-256 pinned")
            }
        }

    private fun readmeDescription(entry: GitHubApp): String = buildString {
        append("<p>${escape(entry.description)}</p>")
        if (entry.readmeHighlights.isNotEmpty()) {
            append("<p><b>From the README</b></p>")
            entry.readmeHighlights.forEach { highlight ->
                append("• ${escape(highlight)}<br>")
            }
        }
        if (entry.sourceUrl.isNotBlank()) {
            append("<p>Source: ${escape(entry.sourceUrl)}</p>")
        }
        if (entry.releaseTag.isNotBlank()) {
            append("<p>Release: ${escape(entry.releaseTag)}</p>")
        }
        if (entry.license.isNotBlank()) {
            append("<p>License: ${escape(entry.license)}</p>")
        }
    }

    private fun escape(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
}
