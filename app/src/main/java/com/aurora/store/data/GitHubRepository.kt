/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data

import android.content.Context
import androidx.annotation.WorkerThread
import com.aurora.Constants
import com.aurora.store.data.model.GitHubApp
import com.aurora.store.data.model.GitHubCatalog
import com.aurora.store.data.model.GitHubDefaults
import com.aurora.store.data.parser.GitHubReleaseFeedParser
import com.aurora.store.data.tv.GitHubTvCatalogPolicy
import com.aurora.store.util.Preferences
import com.aurora.store.util.Preferences.PREFERENCE_GITHUB_CATALOG_UPDATED_AT
import com.aurora.store.util.Preferences.PREFERENCE_GITHUB_CATALOG_URL
import com.aurora.store.util.Preferences.PREFERENCE_GITHUB_ENABLED
import com.aurora.store.util.Preferences.PREFERENCE_GITHUB_REFRESH_COOLDOWN_UNTIL
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.ResponseBody
import org.xmlpull.v1.XmlPullParserException

@Singleton
class GitHubRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val json: Json
) {

    companion object {
        const val DEFAULT_CATALOG_URL = GitHubDefaults.DEFAULT_CATALOG_URL
        private const val MAX_CATALOG_AGE_MS = 6L * 60L * 60L * 1000L
        private const val REFRESH_COOLDOWN_MS = 30L * 60L * 1000L
        private const val MAX_CATALOG_CHARS = 2 * 1024 * 1024
        private const val MAX_FEED_CHARS = 512 * 1024
        private const val MAX_CATALOG_APPS = 250
        private const val MAX_APK_SIZE = 512L * 1024L * 1024L
        private const val MAX_FEED_ENTRIES = 5
        private const val MAX_CHANGELOG_CHARS = 3000
        private const val USER_AGENT = "AuroraStoreTV/4.8"
        private const val CATALOG_FILE = "github_catalog.json"
        private const val CATALOG_TMP_FILE = "github_catalog.json.tmp"

        private val SHA256 = Regex("^[0-9a-fA-F]{64}$")
        private val REPOSITORY = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
        private val CATALOG_HOSTS = setOf(
            "github.com",
            "raw.githubusercontent.com",
            "api.github.com",
            "gist.githubusercontent.com",
            "objects.githubusercontent.com"
        )
        private val APK_HOSTS = CATALOG_HOSTS + "githubusercontent.com" + "release-assets.githubusercontent.com"
    }

    private val catalogFile = File(context.filesDir, CATALOG_FILE)
    private val catalogTmpFile = File(context.filesDir, CATALOG_TMP_FILE)
    private val refreshMutex = Mutex()

    private val cacheJson = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
        prettyPrint = false
    }

    private val _enabled = MutableStateFlow(
        Preferences.getBoolean(context, PREFERENCE_GITHUB_ENABLED, true)
    )
    val enabled = _enabled.asStateFlow()

    private val _catalog = MutableStateFlow(GitHubCatalog())
    val catalog = _catalog.asStateFlow()

    private val _updatedAt = MutableStateFlow(
        Preferences.getLong(context, PREFERENCE_GITHUB_CATALOG_UPDATED_AT)
    )
    val updatedAt = _updatedAt.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing = _isRefreshing.asStateFlow()

    val catalogUrl: String
        get() = Preferences.getString(context, PREFERENCE_GITHUB_CATALOG_URL, DEFAULT_CATALOG_URL)
            .trim()

    val cooldownUntil: Long
        get() = Preferences.getLong(context, PREFERENCE_GITHUB_REFRESH_COOLDOWN_UNTIL)

    val isCoolingDown: Boolean
        get() = cooldownUntil > System.currentTimeMillis()

    val isEnabled: Boolean
        get() = _enabled.value

    val isStale: Boolean
        get() = System.currentTimeMillis() - _updatedAt.value > MAX_CATALOG_AGE_MS

    fun setEnabled(enabled: Boolean) {
        Preferences.putBoolean(context, PREFERENCE_GITHUB_ENABLED, enabled)
        _enabled.value = enabled
    }

    fun setCatalogUrl(url: String) {
        Preferences.putString(
            context,
            PREFERENCE_GITHUB_CATALOG_URL,
            url.trim().ifBlank { DEFAULT_CATALOG_URL }
        )
        clearCooldown()
    }

    suspend fun loadCached() = withContext(Dispatchers.IO) {
        if (!catalogFile.exists()) {
            loadSeed()
            return@withContext
        }
        runCatching {
            val cached = cacheJson.decodeFromString<GitHubCatalog>(catalogFile.readText())
            val seed = rawSeedCatalog()
            if (cached.apps.size < seed.apps.size) {
                val cachedByPkg = cached.apps.associateBy { it.packageName }
                val merged = seed.apps.map { seedApp -> cachedByPkg[seedApp.packageName] ?: seedApp }
                sanitized(cached.copy(apps = merged), allowRefreshedNotes = true)
            } else {
                sanitized(cached, allowRefreshedNotes = true)
            }
        }.onSuccess { cached ->
            _catalog.value = cached
        }.onFailure {
            catalogFile.delete()
            loadSeed()
        }
    }

    suspend fun ensureLoaded() {
        if (_catalog.value.apps.isEmpty()) loadCached()
    }

    suspend fun refresh(force: Boolean = false) = withContext(Dispatchers.IO) {
        if (!isEnabled) return@withContext
        if (!force && isCoolingDown) return@withContext
        if (!force && !isStale && _catalog.value.apps.isNotEmpty()) return@withContext

        refreshMutex.withLock {
            if (!force && isCoolingDown) return@withContext
            _isRefreshing.value = true
            try {
                val seed = runCatching(::rawSeedCatalog).getOrNull()
                    ?: throw IOException("GitHub seed catalog is unavailable")
                val base = if (catalogUrl.isBlank()) seedCatalog(seed) else fetchRemoteCatalog()
                val next = refreshReleaseNotes(base, seed)
                persist(next)
                _catalog.value = next
                updateTimestamp()
                clearCooldown()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: IOException) {
                startCooldown()
                throw e
            } catch (e: Exception) {
                startCooldown()
                throw IOException("GitHub refresh failed", e)
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    suspend fun refreshIfStale() {
        if (!isEnabled || (!isStale && _catalog.value.apps.isNotEmpty())) return
        refresh()
    }

    private fun loadSeed() {
        runCatching(::rawSeedCatalog)
            .onSuccess { seed -> _catalog.value = seedCatalog(seed) }
            .onFailure { error ->
                android.util.Log.e("GitHubRepository", "Failed to load seed catalog", error)
                _catalog.value = GitHubCatalog()
            }
    }

    private fun rawSeedCatalog(): GitHubCatalog =
        context.assets.open(GitHubDefaults.SEED_CATALOG_FILE).bufferedReader().use { reader ->
            cacheJson.decodeFromString<GitHubCatalog>(reader.readText().trimStart('\uFEFF'))
        }

    private fun seedCatalog(seed: GitHubCatalog = rawSeedCatalog()): GitHubCatalog = sanitized(seed)

    @WorkerThread
    private fun refreshReleaseNotes(base: GitHubCatalog, seed: GitHubCatalog): GitHubCatalog {
        val seedByPackage = seed.apps.associateBy { it.packageName }
        // Avoid firing 150+ unauthenticated Atom requests on startup; refresh top entries only
        val refreshTargets = base.apps.take(15).mapTo(hashSetOf()) { it.packageName }
        val apps = base.apps.map { app ->
            if (app.packageName !in refreshTargets) return@map app
            val seedApp = seedByPackage[app.packageName] ?: return@map app
            val tag = app.releaseTag.ifBlank { seedApp.releaseTag }
            if (tag.isBlank() || seedApp.repository.isBlank()) return@map app

            val release = runCatching { fetchReleaseNotes(seedApp.repository, tag) }.getOrNull()
                ?: return@map app
            app.copy(
                changelog = GitHubTvCatalogPolicy.changelog(release.changelog),
                releaseDate = release.published.ifBlank { app.releaseDate },
                releaseUrl = release.releaseUrl.ifBlank { app.releaseUrl }
            )
        }
        return base.copy(apps = apps, updatedAt = System.currentTimeMillis())
    }

    @WorkerThread
    private fun fetchReleaseNotes(
        repository: String,
        tag: String
    ): GitHubReleaseFeedParser.ReleaseEntry? {
        val ownerRepo = repository.trim().trim('/')
        if (!REPOSITORY.matches(ownerRepo)) throw IOException("Invalid GitHub repository")
        val url = "https://github.com/$ownerRepo/releases.atom"

        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/atom+xml")
            .header("User-Agent", USER_AGENT)
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            if (response.code == 403 || response.code == 429) {
                throw IOException("GitHub rate limited while refreshing release notes")
            }
            if (response.code == 404) return null
            if (!response.isSuccessful) {
                throw IOException("GitHub release feed failed with HTTP ${response.code}")
            }

            val xml = readLimited(response.body, MAX_FEED_CHARS)
            val entries = try {
                GitHubReleaseFeedParser.parse(xml, MAX_FEED_ENTRIES, MAX_CHANGELOG_CHARS)
            } catch (e: XmlPullParserException) {
                throw IOException("Invalid GitHub release feed", e)
            }
            return entries.firstOrNull { entry -> entry.tag.equals(tag, ignoreCase = true) }
        }
    }

    @WorkerThread
    private fun fetchRemoteCatalog(): GitHubCatalog {
        val httpUrl = catalogUrl.toHttpUrlOrNull()
            ?: throw IOException("Unsupported GitHub catalog URL")
        val host = httpUrl.host.lowercase()
        if (!httpUrl.scheme.equals("https", ignoreCase = true) ||
            host !in CATALOG_HOSTS ||
            httpUrl.username.isNotEmpty() ||
            httpUrl.password.isNotEmpty() ||
            (httpUrl.port != -1 && httpUrl.port != 443)
        ) {
            throw IOException("Unsupported GitHub catalog URL")
        }

        val request = Request.Builder()
            .url(httpUrl)
            .header("Accept", Constants.JSON_MIME_TYPE)
            .header("User-Agent", USER_AGENT)
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            if (response.code == 403 || response.code == 429) {
                throw IOException("GitHub rate limited while refreshing the catalog")
            }
            if (!response.isSuccessful) {
                throw IOException("GitHub catalog failed with HTTP ${response.code}")
            }

            val remote = try {
                json.decodeFromString<GitHubCatalog>(
                    readLimited(response.body, MAX_CATALOG_CHARS)
                )
            } catch (e: Exception) {
                throw IOException("Invalid GitHub catalog", e)
            }
            return sanitized(remote)
        }
    }

    private fun sanitized(
        catalog: GitHubCatalog,
        allowRefreshedNotes: Boolean = false
    ): GitHubCatalog {
        if (catalog.apps.size > MAX_CATALOG_APPS) throw IOException("GitHub catalog too large")
        val seedByPackage = runCatching(::rawSeedCatalog)
            .getOrNull()
            ?.apps
            ?.associateBy { it.packageName }
            .orEmpty()

        val apps = catalog.apps
            .mapNotNull { app ->
                val seed = seedByPackage[app.packageName] ?: return@mapNotNull null
                if (!GitHubTvCatalogPolicy.isCurated(seed.packageName)) return@mapNotNull null

                val technical = if (isTrustedTechnicalUpdate(app)) app else seed
                app.copy(
                    displayName = GitHubTvCatalogPolicy.displayName(
                        app.packageName,
                        seed.displayName
                    ),
                    summary = GitHubTvCatalogPolicy.summary(seed.summary),
                    description = GitHubTvCatalogPolicy.description(seed.description),
                    developerName = GitHubTvCatalogPolicy.developerName(seed.developerName),
                    iconUrl = GitHubTvCatalogPolicy.imageUrl(seed.iconUrl),
                    logoUrl = GitHubTvCatalogPolicy.imageUrl(seed.logoUrl),
                    heroUrl = GitHubTvCatalogPolicy.imageUrl(seed.heroUrl),
                    screenshots = seed.screenshots.map(GitHubTvCatalogPolicy::imageUrl)
                        .filter { it.isNotBlank() },
                    readmeHighlights = GitHubTvCatalogPolicy.highlights(seed.readmeHighlights),
                    changelog = if (allowRefreshedNotes && app.changelog.isNotBlank()) {
                        GitHubTvCatalogPolicy.changelog(
                            GitHubReleaseFeedParser.sanitizeChangelog(app.changelog)
                        )
                    } else {
                        GitHubTvCatalogPolicy.changelog(seed.changelog)
                    },
                    versionCode = technical.versionCode,
                    versionName = technical.versionName.take(64),
                    size = technical.size,
                    apkUrl = GitHubTvCatalogPolicy.imageUrl(technical.apkUrl)
                        .ifBlank { seed.apkUrl },
                    sha256 = technical.sha256.ifBlank { seed.sha256 },
                    signerSha256 = seed.signerSha256,
                    releaseDate = if (allowRefreshedNotes && app.releaseDate.isNotBlank()) {
                        app.releaseDate.take(32)
                    } else {
                        seed.releaseDate
                    },
                    categories = seed.categories,
                    license = seed.license,
                    sourceUrl = seed.sourceUrl,
                    changelogUrl = seed.changelogUrl,
                    websiteUrl = seed.websiteUrl,
                    releaseTag = technical.releaseTag.ifBlank { seed.releaseTag }.take(64),
                    releaseUrl = if (allowRefreshedNotes &&
                        isAllowedHttps(app.releaseUrl, CATALOG_HOSTS)
                    ) {
                        app.releaseUrl
                    } else {
                        GitHubTvCatalogPolicy.imageUrl(technical.releaseUrl)
                            .ifBlank { seed.releaseUrl }
                    },
                    repository = seed.repository,
                    assetName = technical.assetName.ifBlank { seed.assetName }.take(120),
                    minSdk = seed.minSdk,
                    targetSdk = seed.targetSdk,
                    isGame = seed.isGame,
                    fossCategory = seed.fossCategory,
                    fossOrder = seed.fossOrder
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.displayName }

        if (apps.size > MAX_CATALOG_APPS) throw IOException("GitHub catalog too large")
        return catalog.copy(updatedAt = catalog.updatedAt, apps = apps)
    }

    private fun isTrustedTechnicalUpdate(app: GitHubApp): Boolean = app.versionCode > 0L &&
        app.size in 1L..MAX_APK_SIZE &&
        SHA256.matches(app.sha256) &&
        isAllowedHttps(app.apkUrl, APK_HOSTS) &&
        (app.releaseUrl.isBlank() || isAllowedHttps(app.releaseUrl, CATALOG_HOSTS))

    private fun isAllowedHttps(rawUrl: String, hosts: Set<String>): Boolean {
        val url = rawUrl.toHttpUrlOrNull() ?: return false
        return url.scheme.equals("https", ignoreCase = true) &&
            url.host.lowercase() in hosts &&
            (url.port == -1 || url.port == 443)
    }

    @WorkerThread
    private fun readLimited(body: ResponseBody, maxChars: Int): String =
        body.charStream().buffered().use { reader ->
            val buffer = CharArray(8192)
            val text = StringBuilder(maxChars.coerceAtMost(8192))
            var total = 0
            while (total < maxChars) {
                val read = reader.read(buffer, 0, minOf(buffer.size, maxChars - total))
                if (read < 0) break
                text.append(buffer, 0, read)
                total += read
            }
            if (reader.read() != -1) throw IOException("GitHub response too large")
            text.toString()
        }

    private fun persist(catalog: GitHubCatalog) {
        val encoded = cacheJson.encodeToString(GitHubCatalog.serializer(), catalog)
        catalogTmpFile.writeText(encoded)
        if (!catalogTmpFile.renameTo(catalogFile)) {
            catalogTmpFile.delete()
            throw IOException("Could not persist GitHub catalog")
        }
    }

    private fun updateTimestamp() {
        val now = System.currentTimeMillis()
        Preferences.putLong(context, PREFERENCE_GITHUB_CATALOG_UPDATED_AT, now)
        _updatedAt.value = now
    }

    private fun startCooldown() {
        Preferences.putLong(
            context,
            PREFERENCE_GITHUB_REFRESH_COOLDOWN_UNTIL,
            System.currentTimeMillis() + REFRESH_COOLDOWN_MS
        )
    }

    private fun clearCooldown() {
        Preferences.putLong(context, PREFERENCE_GITHUB_REFRESH_COOLDOWN_UNTIL, 0L)
    }

    fun apps(query: String? = null, gamesOnly: Boolean? = null): List<GitHubApp> {
        if (!isEnabled) return emptyList()
        val needle = query?.trim().orEmpty()
        return _catalog.value.apps.filter { app ->
            val matchesGame = gamesOnly == null || app.isGame == gamesOnly
            val matchesQuery = needle.isEmpty() ||
                app.displayName.contains(needle, true) ||
                app.summary.contains(needle, true) ||
                app.packageName.contains(needle, true) ||
                app.repository.contains(needle, true)
            matchesGame && matchesQuery
        }
    }

    fun findInCatalog(packageName: String): GitHubApp? =
        _catalog.value.apps.firstOrNull { it.packageName == packageName }

    fun get(packageName: String): GitHubApp? = if (isEnabled) findInCatalog(packageName) else null
}
