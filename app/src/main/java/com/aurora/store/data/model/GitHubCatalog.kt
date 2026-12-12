/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.model

import kotlinx.serialization.Serializable

object GitHubDefaults {
    const val SOURCE_LABEL = "GitHub"
    const val SEED_CATALOG_FILE = "github_catalog.json"
    const val DEFAULT_CATALOG_URL = ""
}

@Serializable
data class GitHubCatalog(
    val updatedAt: Long = 0L,
    val apps: List<GitHubApp> = emptyList()
)

@Serializable
data class GitHubApp(
    val packageName: String,
    val displayName: String,
    val summary: String,
    val description: String,
    val developerName: String,
    val versionCode: Long,
    val versionName: String,
    val size: Long,
    val iconUrl: String = "",
    val logoUrl: String = "",
    val heroUrl: String = "",
    val screenshots: List<String> = emptyList(),
    val readmeHighlights: List<String> = emptyList(),
    val changelog: String = "",
    val apkUrl: String,
    val sha256: String,
    val signerSha256: String = "",
    val releaseDate: String = "",
    val categories: List<String> = emptyList(),
    val license: String = "",
    val sourceUrl: String = "",
    val changelogUrl: String = "",
    val websiteUrl: String = "",
    val releaseTag: String = "",
    val releaseUrl: String = "",
    val repository: String = "",
    val assetName: String = "",
    val minSdk: Int = 21,
    val targetSdk: Int = 0,
    val isGame: Boolean = false,
    val fossCategory: String = "",
    val fossOrder: Int = Int.MAX_VALUE,
    val releaseTimestamp: Long = 0L
)
