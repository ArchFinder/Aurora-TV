/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.tv

object GitHubTvCatalogPolicy {

    private val CURATED_PACKAGES = setOf(
        "io.gh.reisxd.tizentube.cobalt",
        "com.music.bitchord.tv",
        "app.couchtv.launcher",
        "com.github.damontecres.wholphin",
        "com.flex.elefin",
        "com.raulshma.jellyplay.tv",
        "org.jellyfin.androidtv.debug",
        "dev.plume",
        "tv.lounge.launcher"
    )

    private val HTML_TAG = Regex("<[^>]+>")

    fun isCurated(packageName: String): Boolean = packageName in CURATED_PACKAGES

    fun displayName(packageName: String, rawName: String): String =
        rawName.trim().ifBlank { packageName }

    fun summary(rawSummary: String): String = stripHtml(rawSummary).trim()

    fun description(rawDescription: String): String = rawDescription.trim()

    fun developerName(rawDeveloper: String): String =
        rawDeveloper.trim().ifBlank { "GitHub community" }

    fun imageUrl(rawUrl: String): String =
        rawUrl.trim().takeIf { it.startsWith("https://") }.orEmpty()

    fun highlights(rawHighlights: List<String>): List<String> = rawHighlights
        .map { stripHtml(it).trim() }
        .filter { it.isNotBlank() }

    fun changelog(rawChangelog: String): String = rawChangelog.trim()

    private fun stripHtml(text: String): String = HTML_TAG.replace(text, " ")
}
