/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data

import android.content.Context
import android.os.Build
import androidx.annotation.WorkerThread
import com.aurora.Constants
import com.aurora.store.data.model.FDroidApp
import com.aurora.store.data.model.FDroidCatalog
import com.aurora.store.data.model.FDroidDefaults
import com.aurora.store.data.model.FDroidIndex
import com.aurora.store.data.model.FDroidVersion
import com.aurora.store.data.tv.FDroidTvCatalogPolicy
import com.aurora.store.util.Preferences
import com.aurora.store.util.Preferences.PREFERENCE_FDROID_ENABLED
import com.aurora.store.util.Preferences.PREFERENCE_FDROID_ETAG
import com.aurora.store.util.Preferences.PREFERENCE_FDROID_INDEX_UPDATED_AT
import com.aurora.store.util.Preferences.PREFERENCE_FDROID_REPO_URL
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import okhttp3.OkHttpClient
import okhttp3.Request

@OptIn(ExperimentalSerializationApi::class)
@Singleton
class FDroidRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val json: Json
) {

    companion object {
        const val DEFAULT_REPO_URL = FDroidDefaults.REPO_URL
        private const val MAX_CATALOG_AGE_MS = 3L * 24L * 60L * 60L * 1000L
        private const val MAX_RELEASE_AGE_MS = 180L * 24L * 60L * 60L * 1000L
        private const val BUNDLED_BANNER_DIR = "tv_banners"
        private const val CATALOG_FILE = "fdroid_catalog.json"
        private const val CATALOG_TMP_FILE = "fdroid_catalog.json.tmp"
        private const val LEGACY_SEARCH_CATALOG_FILE = "fdroid_search_catalog.json"
        private const val INDEX_TMP_FILE = "fdroid_index.json.tmp"
    }

    private val catalogFile = File(context.filesDir, CATALOG_FILE)
    private val catalogTmpFile = File(context.filesDir, CATALOG_TMP_FILE)
    private val indexTmpFile = File(context.filesDir, INDEX_TMP_FILE)
    private val refreshMutex = Mutex()
    private val bundledBanners: Set<String> by lazy {
        runCatching { context.assets.list(BUNDLED_BANNER_DIR)?.toHashSet().orEmpty() }
            .getOrDefault(emptySet())
    }

    private val cacheJson = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
        prettyPrint = false
    }

    private val supportedAbis: Set<String> by lazy { Build.SUPPORTED_ABIS.toSet() }

    private val _enabled = MutableStateFlow(
        Preferences.getBoolean(context, PREFERENCE_FDROID_ENABLED, true)
    )
    val enabled = _enabled.asStateFlow()

    private val _catalog = MutableStateFlow(FDroidCatalog())
    val catalog = _catalog.asStateFlow()

    private val _updatedAt = MutableStateFlow(
        Preferences.getLong(context, PREFERENCE_FDROID_INDEX_UPDATED_AT)
    )
    val updatedAt = _updatedAt.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing = _isRefreshing.asStateFlow()

    val repoUrl: String
        get() = Preferences.getString(context, PREFERENCE_FDROID_REPO_URL, DEFAULT_REPO_URL)
            .ifBlank { DEFAULT_REPO_URL }

    val isEnabled: Boolean
        get() = _enabled.value

    val isStale: Boolean
        get() = System.currentTimeMillis() - _updatedAt.value > MAX_CATALOG_AGE_MS

    fun setEnabled(enabled: Boolean) {
        Preferences.putBoolean(context, PREFERENCE_FDROID_ENABLED, enabled)
        _enabled.value = enabled
    }

    fun setRepoUrl(url: String) {
        val normalized = url.trim().ifBlank { DEFAULT_REPO_URL }.trimEnd('/') + "/"
        Preferences.putString(context, PREFERENCE_FDROID_REPO_URL, normalized)
    }

    suspend fun loadCached() = withContext(Dispatchers.IO) {
        File(context.filesDir, LEGACY_SEARCH_CATALOG_FILE).takeIf { it.exists() }?.delete()
        if (!catalogFile.exists()) return@withContext
        runCatching {
            cacheJson.decodeFromString<FDroidCatalog>(catalogFile.readText())
        }.onSuccess { cached ->
            val now = System.currentTimeMillis()
            val activeApps = cached.apps
                .filter { app ->
                    FDroidTvCatalogPolicy.isAllowed(app.packageName, app.antiFeatures.toSet()) &&
                        isRecentRelease(app.added, now)
                }
                .map { app ->
                    app.copy(heroUrl = bundledBannerUrl(app.packageName).ifBlank { app.heroUrl })
                }
            _catalog.value = cached.copy(repoUrl = repoUrl, apps = activeApps)
        }.onFailure {
            catalogFile.delete()
        }
    }

    suspend fun ensureLoaded() {
        if (_catalog.value.apps.isEmpty()) loadCached()
    }

    suspend fun refresh(force: Boolean = false) = withContext(Dispatchers.IO) {
        if (!isEnabled) return@withContext
        refreshMutex.withLock {
            _isRefreshing.value = true
            try {
                val baseUrl = repoUrl.trimEnd('/')
                val indexUrl = "$baseUrl/${FDroidDefaults.INDEX_FILE_NAME}"
                val requestBuilder = Request.Builder()
                    .url(indexUrl)
                    .header("Accept", Constants.JSON_MIME_TYPE)

                val etag = Preferences.getString(context, PREFERENCE_FDROID_ETAG)
                if (!force && etag.isNotBlank()) {
                    requestBuilder.header("If-None-Match", etag)
                }

                val notModified = okHttpClient.newCall(requestBuilder.build()).execute().use { response ->
                    if (response.code == 304) {
                        true
                    } else {
                        if (!response.isSuccessful) {
                            throw IOException("F-Droid index failed with HTTP ${response.code}")
                        }
                        response.header("ETag")?.let {
                            Preferences.putString(context, PREFERENCE_FDROID_ETAG, it)
                        }
                        response.body.byteStream().use { input ->
                            indexTmpFile.outputStream().use { output -> input.copyTo(output) }
                        }
                        false
                    }
                }

                if (notModified) {
                    if (catalogFile.exists()) loadCached()
                    updateTimestamp()
                    return@withLock
                }

                val index = try {
                    indexTmpFile.inputStream().use { input ->
                        json.decodeFromStream<FDroidIndex>(input)
                    }
                } finally {
                    indexTmpFile.delete()
                }

                val nextCatalog = normalize(index, baseUrl)
                val encoded = cacheJson.encodeToString(FDroidCatalog.serializer(), nextCatalog)
                catalogTmpFile.writeText(encoded)
                if (!catalogTmpFile.renameTo(catalogFile)) {
                    catalogTmpFile.delete()
                    throw IOException("Could not persist F-Droid catalog")
                }

                _catalog.value = nextCatalog
                updateTimestamp()
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    suspend fun refreshIfStale() {
        if (!isEnabled || (!isStale && _catalog.value.apps.isNotEmpty())) return
        refresh()
    }

    @WorkerThread
    private fun normalize(index: FDroidIndex, baseUrl: String): FDroidCatalog {
        val now = System.currentTimeMillis()
        val apps = index.packages.mapNotNull { (packageName, fdroidPackage) ->
            val metadata = fdroidPackage.metadata
            val candidates = fdroidPackage.versions.values.mapNotNull { version ->
                if (!isRecentRelease(version.added, now)) return@mapNotNull null
                version.toCompatibleApp(packageName)?.let { it to version }
            }

            val (candidate, version) = candidates
                .sortedByDescending { (app, _) -> app.versionCode }
                .firstOrNull { (_, version) ->
                    FDroidTvCatalogPolicy.isAllowed(
                        packageName,
                        version.antiFeatures.keys
                    )
                } ?: return@mapNotNull null

            val iconPath = metadata.icon["en-US"]
                ?: metadata.icon["en-GB"]
                ?: metadata.icon.values.firstOrNull()
                ?: return@mapNotNull null

            candidate.copy(
                displayName = FDroidTvCatalogPolicy.displayName(
                    packageName,
                    FDroidDefaults.localized(metadata.name)
                ),
                summary = FDroidTvCatalogPolicy.summary(
                    FDroidDefaults.localized(metadata.summary)
                ),
                description = FDroidTvCatalogPolicy.description(
                    FDroidDefaults.localized(metadata.description)
                ),
                developerName = FDroidTvCatalogPolicy.developerName(metadata.authorName),
                iconUrl = assetUrl(baseUrl, iconPath.name),
                apkUrl = assetUrl(baseUrl, candidate.apkUrl),
                categories = metadata.categories,
                license = metadata.license,
                sourceUrl = metadata.sourceCode,
                changelogUrl = metadata.changelog,
                websiteUrl = metadata.website,
                signerSha256 = version.manifest.signer?.sha256?.firstOrNull().orEmpty(),
                antiFeatures = version.antiFeatures.keys.toList(),
                minSdk = version.manifest.usesSdk.minSdkVersion,
                targetSdk = version.manifest.usesSdk.targetSdkVersion,
                nativeCode = version.manifest.nativecode,
                isGame = FDroidTvCatalogPolicy.isGame(metadata.categories),
                added = version.added,
                heroUrl = bundledBannerUrl(packageName)
            )
        }.sortedBy { it.displayName }

        return FDroidCatalog(
            repoUrl = baseUrl,
            updatedAt = System.currentTimeMillis(),
            apps = apps
        )
    }

    private fun FDroidVersion.toCompatibleApp(packageName: String): FDroidApp? {
        val file = this.file
        val manifest = this.manifest
        if (file.name.isBlank() || file.sha256.isBlank() || file.size <= 0L) return null
        if (manifest.versionCode <= 0L) return null
        if (manifest.usesSdk.minSdkVersion > Build.VERSION.SDK_INT) return null
        if (manifest.nativecode.isNotEmpty() &&
            manifest.nativecode.none { it in supportedAbis }
        ) {
            return null
        }

        return FDroidApp(
            packageName = packageName,
            displayName = packageName,
            summary = "",
            description = "",
            developerName = "",
            versionCode = manifest.versionCode,
            versionName = manifest.versionName.ifBlank { manifest.versionCode.toString() },
            size = file.size,
            iconUrl = "",
            apkUrl = file.name,
            sha256 = file.sha256
        )
    }

    private fun isRecentRelease(added: Long, now: Long = System.currentTimeMillis()): Boolean =
        added <= 0L || (now - added) <= MAX_RELEASE_AGE_MS

    private fun bundledBannerUrl(packageName: String): String {
        val fileName = "$packageName.png"
        return if (fileName in bundledBanners) {
            "file:///android_asset/$BUNDLED_BANNER_DIR/$fileName"
        } else {
            ""
        }
    }

    private fun assetUrl(baseUrl: String, path: String): String =
        baseUrl.trimEnd('/') + if (path.startsWith("/")) path else "/$path"

    private fun updateTimestamp() {
        val now = System.currentTimeMillis()
        Preferences.putLong(context, PREFERENCE_FDROID_INDEX_UPDATED_AT, now)
        _updatedAt.value = now
    }

    fun apps(query: String? = null, gamesOnly: Boolean? = null): List<FDroidApp> {
        if (!isEnabled) return emptyList()
        val needle = query?.trim().orEmpty()
        return _catalog.value.apps.filter { app ->
            (gamesOnly == null || app.isGame == gamesOnly) &&
                (
                    needle.isEmpty() ||
                        app.displayName.contains(needle, true) ||
                        app.summary.contains(needle, true) ||
                        app.packageName.contains(needle, true)
                    )
        }
    }

    fun findInCatalog(packageName: String): FDroidApp? =
        _catalog.value.apps.firstOrNull { it.packageName == packageName }

    fun get(packageName: String): FDroidApp? = if (isEnabled) findInCatalog(packageName) else null
}
