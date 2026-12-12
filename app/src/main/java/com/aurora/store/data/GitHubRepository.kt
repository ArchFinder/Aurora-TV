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
import com.aurora.store.util.Preferences.PREFERENCE_GITHUB_AUTH_TOKEN
import com.aurora.store.util.Preferences.PREFERENCE_GITHUB_CATALOG_UPDATED_AT
import com.aurora.store.util.Preferences.PREFERENCE_GITHUB_CATALOG_URL
import com.aurora.store.util.Preferences.PREFERENCE_GITHUB_ENABLED
import com.aurora.store.util.Preferences.PREFERENCE_GITHUB_REFRESH_COOLDOWN_UNTIL
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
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
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParserException

data class GitHubTokenVerificationResult(
    val valid: Boolean,
    val username: String = "",
    val rateLimitRemaining: Int = -1,
    val rateLimitTotal: Int = -1,
    val errorMessage: String = ""
)

@Singleton
class GitHubRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val json: Json
) {

    companion object {
        const val DEFAULT_CATALOG_URL = GitHubDefaults.DEFAULT_CATALOG_URL
        private const val MAX_CATALOG_AGE_MS = 6L * 60L * 60L * 1000L
        private const val MAX_RELEASE_AGE_MS = 180L * 24L * 60L * 60L * 1000L
        private const val REFRESH_COOLDOWN_MS = 30L * 60L * 1000L
        private const val MAX_CATALOG_CHARS = 2 * 1024 * 1024
        private const val MAX_FEED_CHARS = 512 * 1024
        private const val MAX_CATALOG_APPS = 250
        private const val MAX_APK_SIZE = 512L * 1024L * 1024L
        private const val MAX_FEED_ENTRIES = 5
        private const val MAX_CHANGELOG_CHARS = 3000
        private const val USER_AGENT = "OneStoreTV/4.8"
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

    private val _hasAuthToken = MutableStateFlow(getAuthToken().isNotBlank())
    val hasAuthToken = _hasAuthToken.asStateFlow()

    fun getAuthToken(): String =
        Preferences.getString(context, PREFERENCE_GITHUB_AUTH_TOKEN).trim()

    fun getMaskedAuthToken(): String {
        val token = getAuthToken()
        return when {
            token.isBlank() -> ""
            token.length <= 10 -> "••••••••"
            else -> "${token.take(4)}••••••••${token.takeLast(4)}"
        }
    }

    fun clearAuthToken() {
        Preferences.putString(context, PREFERENCE_GITHUB_AUTH_TOKEN, "")
        _hasAuthToken.value = false
        clearCooldown()
    }

    suspend fun verifyAndSaveAuthToken(rawToken: String): GitHubTokenVerificationResult =
        withContext(Dispatchers.IO) {
            val token = rawToken.trim()
            if (token.isBlank()) {
                return@withContext GitHubTokenVerificationResult(
                    valid = false,
                    errorMessage = "Token cannot be empty"
                )
            }

            val rateLimitRequest = Request.Builder()
                .url("https://api.github.com/rate_limit")
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", USER_AGENT)
                .build()

            var rateRemaining = -1
            var rateTotal = -1
            try {
                okHttpClient.newCall(rateLimitRequest).execute().use { response ->
                    if (response.code == 401 || response.code == 403) {
                        return@withContext GitHubTokenVerificationResult(
                            valid = false,
                            errorMessage = "HTTP ${response.code}"
                        )
                    }
                    if (!response.isSuccessful) {
                        return@withContext GitHubTokenVerificationResult(
                            valid = false,
                            errorMessage = "HTTP ${response.code}"
                        )
                    }
                    rateRemaining = response.header("X-RateLimit-Remaining")?.toIntOrNull() ?: -1
                    rateTotal = response.header("X-RateLimit-Limit")?.toIntOrNull() ?: -1
                    val bodyText = readLimited(response.body, 64 * 1024)
                    val rateObj = runCatching {
                        JSONObject(bodyText).optJSONObject("rate")
                    }.getOrNull()
                    if (rateObj != null) {
                        if (rateRemaining < 0) rateRemaining = rateObj.optInt("remaining", -1)
                        if (rateTotal < 0) rateTotal = rateObj.optInt("limit", -1)
                    }
                }
            } catch (e: Exception) {
                return@withContext GitHubTokenVerificationResult(
                    valid = false,
                    errorMessage = e.message ?: "Network error"
                )
            }

            // Optional lookup of GitHub handle (fine-grained PATs may omit user scope)
            var username = ""
            runCatching {
                val userReq = Request.Builder()
                    .url("https://api.github.com/user")
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/vnd.github+json")
                    .header("X-GitHub-Api-Version", "2022-11-28")
                    .header("User-Agent", USER_AGENT)
                    .build()
                okHttpClient.newCall(userReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val jsonObj = JSONObject(readLimited(resp.body, 64 * 1024))
                        username = jsonObj.optString("login", "").trim()
                    }
                }
            }

            Preferences.putString(context, PREFERENCE_GITHUB_AUTH_TOKEN, token)
            _hasAuthToken.value = true
            clearCooldown()

            GitHubTokenVerificationResult(
                valid = true,
                username = username,
                rateLimitRemaining = rateRemaining,
                rateLimitTotal = rateTotal
            )
        }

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
            val seedByPkg = seed.apps.associateBy { it.packageName }
            val needsSeedSync = cached.apps.size != seed.apps.size ||
                cached.apps.any { app ->
                    val seedApp = seedByPkg[app.packageName]
                    seedApp == null ||
                        seedApp.heroUrl != app.heroUrl ||
                        seedApp.repository != app.repository ||
                        seedApp.displayName != app.displayName
                }
            if (needsSeedSync) {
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
        val authenticated = getAuthToken().isNotBlank()
        // Unauthenticated requests share a strict 60/hr IP limit; authenticated tokens allow 5,000/hr
        val targetCount = if (authenticated) base.apps.size else 15
        val refreshTargets = base.apps.take(targetCount).mapTo(hashSetOf()) { it.packageName }
        val apps = base.apps.mapNotNull { app ->
            if (app.packageName !in refreshTargets) return@mapNotNull app
            val seedApp = seedByPackage[app.packageName] ?: return@mapNotNull app
            val tag = app.releaseTag.ifBlank { seedApp.releaseTag }
            if (tag.isBlank() || seedApp.repository.isBlank()) return@mapNotNull app

            if (authenticated) {
                val apiRelease = runCatching { fetchLatestApiRelease(seedApp.repository) }.getOrNull()
                if (apiRelease != null) {
                    if (apiRelease.publishedAtMs > 0L && !isRecentRelease(apiRelease.publishedAtMs)) {
                        return@mapNotNull null
                    }
                    return@mapNotNull app.copy(
                        changelog = GitHubTvCatalogPolicy.changelog(
                            apiRelease.changelog.ifBlank { app.changelog }
                        ),
                        releaseDate = apiRelease.publishedDate.ifBlank { app.releaseDate },
                        releaseTimestamp = apiRelease.publishedAtMs.takeIf { it > 0L }
                            ?: app.releaseTimestamp,
                        releaseUrl = apiRelease.releaseUrl.ifBlank { app.releaseUrl },
                        releaseTag = apiRelease.tag.ifBlank { app.releaseTag }
                    )
                }
            }

            val release = runCatching { fetchReleaseNotes(seedApp.repository, tag) }.getOrNull()
                ?: return@mapNotNull app
            app.copy(
                changelog = GitHubTvCatalogPolicy.changelog(release.changelog),
                releaseDate = release.published.ifBlank { app.releaseDate },
                releaseUrl = release.releaseUrl.ifBlank { app.releaseUrl }
            )
        }
        return base.copy(apps = apps, updatedAt = System.currentTimeMillis())
    }

    private data class ApiReleaseSnapshot(
        val tag: String,
        val releaseUrl: String,
        val changelog: String,
        val publishedDate: String,
        val publishedAtMs: Long
    )

    @WorkerThread
    private fun fetchLatestApiRelease(repository: String): ApiReleaseSnapshot? {
        val ownerRepo = repository.trim().trim('/')
        if (!REPOSITORY.matches(ownerRepo)) throw IOException("Invalid GitHub repository")
        val url = "https://api.github.com/repos/$ownerRepo/releases/latest"

        val request = Request.Builder()
            .url(url)
            .withOptionalGitHubAuth("api.github.com")
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", USER_AGENT)
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            if (response.code == 403 || response.code == 429) {
                throw IOException("GitHub API rate limited")
            }
            if (response.code == 404) return null
            if (!response.isSuccessful) return null
            val obj = JSONObject(readLimited(response.body, MAX_FEED_CHARS))
            if (obj.optBoolean("draft", false)) return null
            val publishedAt = obj.optString("published_at", "")
            val publishedMs = parseIsoTimestampMs(publishedAt)
            return ApiReleaseSnapshot(
                tag = obj.optString("tag_name", "").take(64),
                releaseUrl = obj.optString("html_url", ""),
                changelog = GitHubReleaseFeedParser.sanitizeChangelog(
                    obj.optString("body", "")
                ).take(MAX_CHANGELOG_CHARS),
                publishedDate = publishedAt.take(10),
                publishedAtMs = publishedMs
            )
        }
    }

    private fun parseIsoTimestampMs(iso: String): Long {
        if (iso.isBlank()) return 0L
        return runCatching {
            val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            formatter.parse(iso.trim())?.time ?: 0L
        }.getOrDefault(0L)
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
            .withOptionalGitHubAuth("github.com")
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
            .withOptionalGitHubAuth(host)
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

        val now = System.currentTimeMillis()
        val apps = catalog.apps
            .mapNotNull { app ->
                val seed = seedByPackage[app.packageName] ?: return@mapNotNull null
                if (!GitHubTvCatalogPolicy.isCurated(seed.packageName)) return@mapNotNull null
                val effectiveReleaseTimestamp = if (allowRefreshedNotes && app.releaseTimestamp > 0L) {
                    app.releaseTimestamp
                } else {
                    seed.releaseTimestamp
                }
                if (!isRecentRelease(effectiveReleaseTimestamp, now)) return@mapNotNull null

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
                    releaseTimestamp = effectiveReleaseTimestamp,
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

    private fun isRecentRelease(timestamp: Long, now: Long = System.currentTimeMillis()): Boolean =
        timestamp <= 0L || (now - timestamp) <= MAX_RELEASE_AGE_MS

    private fun Request.Builder.withOptionalGitHubAuth(host: String): Request.Builder {
        val token = getAuthToken()
        if (token.isNotBlank() && (host == "api.github.com" || host == "github.com")) {
            header("Authorization", "Bearer $token")
        }
        return this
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
