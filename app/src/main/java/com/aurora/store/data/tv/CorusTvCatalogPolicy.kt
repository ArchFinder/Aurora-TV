/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.tv

import com.aurora.gplayapi.model.App
import com.aurora.gplayapi.model.Artwork

/** Artwork & metadata helpers for TV landscape cards and Corus styling. */
object CorusTvCatalogPolicy {

    fun primaryArtwork(app: App): Artwork? = listOfNotNull(
        app.coverArtwork.takeIf { it.hasUrl() },
        app.videoArtwork.takeIf { it.hasUrl() },
        app.screenshots.firstOrNull { it.isLandscape() && it.hasUrl() },
        app.screenshots.firstOrNull { it.hasUrl() },
        app.categoryArtwork.takeIf { it.hasUrl() }
    ).firstOrNull()

    fun thumbnailUrl(app: App): String? = primaryArtwork(app)?.url
        ?.let { variantUrl(it, 960) }
        ?: app.iconArtwork.url.takeIf { it.isNotBlank() }

    fun heroUrl(app: App): String? = primaryArtwork(app)?.url
        ?.let { variantUrl(it, 1280) }
        ?: app.screenshots.firstOrNull()?.url?.let { variantUrl(it, 1280) }

    private fun Artwork.hasUrl(): Boolean = url.isNotBlank()

    private fun Artwork.isLandscape(): Boolean = when {
        width > 0 && height > 0 -> width >= height
        else -> true
    }

    private fun variantUrl(url: String, width: Int): String {
        if (!url.startsWith("http", ignoreCase = true) || url.contains("=")) return url
        return "$url=rw-w$width-v1-e15"
    }
}
