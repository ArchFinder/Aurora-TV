/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

object FDroidDefaults {
    const val REPO_URL = "https://f-droid.org/repo/"
    const val INDEX_FILE_NAME = "index-v2.json"
    const val SOURCE_LABEL = "F-Droid"

    fun localized(values: Map<String, String>): String = values["en-US"]
        ?: values["en-GB"]
        ?: values.values.firstOrNull()
        ?: ""
}

@Serializable
data class FDroidCatalog(
    val repoUrl: String = FDroidDefaults.REPO_URL,
    val updatedAt: Long = 0L,
    val apps: List<FDroidApp> = emptyList()
)

@Serializable
data class FDroidApp(
    val packageName: String,
    val displayName: String,
    val summary: String,
    val description: String,
    val developerName: String,
    val versionCode: Long,
    val versionName: String,
    val size: Long,
    val iconUrl: String,
    val apkUrl: String,
    val sha256: String,
    val categories: List<String> = emptyList(),
    val license: String = "",
    val sourceUrl: String = "",
    val changelogUrl: String = "",
    val websiteUrl: String = "",
    val signerSha256: String = "",
    val antiFeatures: List<String> = emptyList(),
    val minSdk: Int = 1,
    val targetSdk: Int = 0,
    val nativeCode: List<String> = emptyList(),
    val isGame: Boolean = false,
    val added: Long = 0L,
    val heroUrl: String = ""
)

@Serializable
data class FDroidIndex(
    val repo: FDroidRepo = FDroidRepo(),
    val packages: Map<String, FDroidPackage> = emptyMap()
)

@Serializable
data class FDroidRepo(
    val address: String = "",
    val name: Map<String, String> = emptyMap()
)

@Serializable
data class FDroidPackage(
    val metadata: FDroidMetadata = FDroidMetadata(),
    val versions: Map<String, FDroidVersion> = emptyMap()
)

@Serializable
data class FDroidMetadata(
    val name: Map<String, String> = emptyMap(),
    val summary: Map<String, String> = emptyMap(),
    val description: Map<String, String> = emptyMap(),
    val icon: Map<String, FDroidFile> = emptyMap(),
    val categories: List<String> = emptyList(),
    val authorName: String = "",
    val license: String = "",
    val sourceCode: String = "",
    val changelog: String = "",
    @SerialName("webSite") val website: String = ""
)

@Serializable
data class FDroidVersion(
    val file: FDroidFile,
    val manifest: FDroidManifest = FDroidManifest(),
    val antiFeatures: Map<String, JsonElement> = emptyMap(),
    val added: Long = 0L
)

@Serializable
data class FDroidFile(
    val name: String,
    val sha256: String = "",
    val size: Long = 0L
)

@Serializable
data class FDroidManifest(
    val versionCode: Long = 0L,
    val versionName: String = "",
    val usesSdk: FDroidUsesSdk = FDroidUsesSdk(),
    val nativecode: List<String> = emptyList(),
    val signer: FDroidSigner? = null
)

@Serializable
data class FDroidUsesSdk(
    val minSdkVersion: Int = 1,
    val targetSdkVersion: Int = 0
)

@Serializable
data class FDroidSigner(
    val sha256: List<String> = emptyList()
)
