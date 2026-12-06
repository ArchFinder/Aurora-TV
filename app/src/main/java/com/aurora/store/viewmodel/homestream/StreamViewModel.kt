/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-FileCopyrightText: 2021 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.viewmodel.homestream

import android.content.Context
import android.util.Log
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.extensions.TAG
import com.aurora.gplayapi.model.App
import com.aurora.gplayapi.model.ContentType
import com.aurora.gplayapi.model.StreamBundle
import com.aurora.gplayapi.model.StreamCluster
import com.aurora.gplayapi.web.WebPlayClient
import com.aurora.store.HomeStash
import com.aurora.store.R
import com.aurora.store.data.model.ViewState
import com.aurora.store.util.PackageUtil
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * `WebStreamApi.categoryStream` is named for what the RPC does rather than for a
 * `StreamType` (spec/task-7 finding: v3's own `WebStreamHelper.fetch(type, category)`
 * ignored `type` entirely and always answered the same home-stream content), so unlike
 * v3's `fetch(type, category)` this only ever takes [ContentType].
 */
@HiltViewModel
class StreamViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val webPlayClient: WebPlayClient
) : ViewModel() {

    val liveData: MutableLiveData<ViewState> = MutableLiveData()

    private val stash: HomeStash = mutableMapOf()

    // Mutex to protect stash access for thread safety
    private val stashMutex = Mutex()

    fun getStreamBundle(category: ContentType) {
        if (stash[category]?.hasClusters() != true) {
            liveData.postValue(ViewState.Loading)
        }
        observe(category)
    }

    fun observe(category: ContentType) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                stashMutex.withLock {
                    val bundle = targetBundle(category)

                    // Post existing data if any clusters exist
                    if (bundle.hasClusters()) {
                        liveData.postValue(ViewState.Success(stash.toMap()))
                    }

                    if (PackageUtil.isTv(context) && category == ContentType.APPLICATION) {
                        if (!bundle.hasClusters()) {
                            stash[category] = fetchTvOttStreamBundle()
                            liveData.postValue(ViewState.Success(stash.toMap()))
                        }
                        return@withLock
                    }

                    if (!bundle.hasClusters() || bundle.hasNext()) {
                        // Fetch new stream bundle
                        val newBundle = if (bundle.hasClusters()) {
                            webPlayClient.streams.next(bundle.next!!)
                        } else {
                            webPlayClient.streams.categoryStream(category)
                        }

                        val mergedBundle = bundle.copy(
                            clusters = bundle.clusters + newBundle.clusters,
                            next = newBundle.next
                        )
                        stash[category] = mergedBundle

                        // Post updated to UI
                        liveData.postValue(ViewState.Success(stash.toMap()))
                    } else {
                        Log.i(TAG, "End of Bundle")
                    }
                }
            } catch (e: Exception) {
                liveData.postValue(ViewState.Error(e.message))
            }
        }
    }

    fun observeCluster(category: ContentType, streamCluster: StreamCluster) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (streamCluster.hasNext()) {
                    val newCluster = webPlayClient.streams.next(streamCluster.next!!)

                    stashMutex.withLock {
                        updateCluster(category, streamCluster.id, newCluster)
                    }

                    liveData.postValue(ViewState.Success(stash.toMap()))
                } else {
                    stashMutex.withLock {
                        postClusterEnd(category, streamCluster.id)
                    }

                    liveData.postValue(ViewState.Success(stash.toMap()))
                }
            } catch (e: Exception) {
                liveData.postValue(ViewState.Error(e.message))
            }
        }
    }

    private suspend fun fetchTvOttStreamBundle(): StreamBundle = coroutineScope {
        val curatedDeferred = TV_OTT_PACKAGES.chunked(BATCH_SIZE).map { batch ->
            async { fetchAppsSafely(batch) }
        }
        val playTvMoviesDeferred = async { fetchPlayTvVideoApps() }

        val curatedApps = curatedDeferred.awaitAll().flatten()
        val playVideoApps = playTvMoviesDeferred.await()

        val mergedApps = deduplicateTvApps(curatedApps + playVideoApps)
            .filterNot { isExcludedGameOrMusic(it) }

        val singleCluster = StreamCluster(
            id = TV_OTT_CLUSTER_ID,
            title = context.getString(R.string.title_ott_tv_apps),
            apps = mergedApps
        )

        StreamBundle(
            id = ContentType.APPLICATION.value,
            clusters = if (mergedApps.isNotEmpty()) listOf(singleCluster) else emptyList(),
            next = null
        )
    }

    private suspend fun fetchAppsSafely(packages: List<String>): List<App> =
        try {
            webPlayClient.apps.details(packages)
        } catch (e: Exception) {
            Log.w(TAG, "Batch details fetch failed, falling back per-package", e)
            packages.mapNotNull { pkg ->
                runCatching { webPlayClient.apps.details(pkg) }.getOrNull()
            }
        }

    private suspend fun fetchPlayTvVideoApps(): List<App> = try {
        val stream = webPlayClient.streams.categoryStream(ContentType.APPLICATION)
        val videoClusters = stream.clusters.filter { isOttOrTvCluster(it.title) }
        val extraApps = videoClusters.flatMap { cluster ->
            val apps = cluster.apps.toMutableList()
            var cursor = cluster.next
            var pages = 0
            while (cursor != null && pages < MAX_CLUSTER_EXTRA_PAGES) {
                val activeCursor = cursor
                val nextCluster = runCatching { webPlayClient.streams.next(activeCursor) }
                    .getOrNull() ?: break
                apps.addAll(nextCluster.apps)
                cursor = nextCluster.next
                pages++
            }
            apps
        }
        extraApps
    } catch (e: Exception) {
        Log.w(TAG, "Failed fetching Play TV video clusters", e)
        emptyList()
    }

    private fun isOttOrTvCluster(title: String): Boolean {
        val lower = title.lowercase()
        val isExcluded = EXCLUDED_CLUSTER_KEYWORDS.any { lower.contains(it) }
        val isVideo = VIDEO_CLUSTER_KEYWORDS.any { lower.contains(it) }
        return !isExcluded && isVideo
    }

    private fun isExcludedGameOrMusic(app: App): Boolean {
        val category = app.categoryName.lowercase()
        return category.contains("game") ||
            category.contains("music") ||
            category.contains("audio")
    }

    private fun deduplicateTvApps(apps: List<App>): List<App> {
        val byPackage = apps.distinctBy { it.packageName }
        val presentPackages = byPackage.mapTo(mutableSetOf()) { it.packageName }
        return byPackage.filterNot { app ->
            val preferredTvPackage = MOBILE_TO_TV_PACKAGE[app.packageName]
            preferredTvPackage != null && preferredTvPackage in presentPackages
        }
    }

    private fun updateCluster(category: ContentType, clusterId: String, newCluster: StreamCluster) {
        val bundle = stash[category] ?: return
        val oldCluster = bundle.clusters.firstOrNull { it.id == clusterId } ?: return

        val mergedCluster = oldCluster.copy(
            apps = (oldCluster.apps + newCluster.apps).distinctBy { it.packageName },
            next = newCluster.next
        )

        stash[category] = bundle.copy(
            clusters = bundle.clusters.map { if (it.id == clusterId) mergedCluster else it }
        )
    }

    private fun postClusterEnd(category: ContentType, clusterId: String) {
        val bundle = stash[category] ?: return
        val oldCluster = bundle.clusters.firstOrNull { it.id == clusterId } ?: return

        val updatedCluster = oldCluster.copy(next = null)
        stash[category] = bundle.copy(
            clusters = bundle.clusters.map { if (it.id == clusterId) updatedCluster else it }
        )
    }

    private fun targetBundle(category: ContentType): StreamBundle =
        stash.getOrPut(category) { StreamBundle(id = category.value) }

    companion object {
        private const val TV_OTT_CLUSTER_ID = "tv_ott_apps"
        private const val BATCH_SIZE = 15
        private const val MAX_CLUSTER_EXTRA_PAGES = 2

        private val EXCLUDED_CLUSTER_KEYWORDS = listOf(
            "game",
            "music",
            "radio",
            "podcast",
            "audio"
        )

        private val VIDEO_CLUSTER_KEYWORDS = listOf(
            "movie",
            "tv",
            "video",
            "watch",
            "cinema",
            "show",
            "ott",
            "stream"
        )

        private val MOBILE_TO_TV_PACKAGE = mapOf(
            "com.netflix.mediaclient" to "com.netflix.ninja",
            "com.amazon.avod.thirdpartyclient" to "com.amazon.amazonvideo.livingroom",
            "com.hulu.plus" to "com.hulu.livingroomplus",
            "com.mxtech.videoplayer.ad" to "com.mxtech.videoplayer.tv"
        )

        private val TV_OTT_PACKAGES = listOf(
            // Global OTT & TV streaming
            "com.netflix.ninja",
            "com.netflix.mediaclient",
            "com.amazon.amazonvideo.livingroom",
            "com.amazon.avod.thirdpartyclient",
            "com.google.android.youtube.tv",
            "com.apple.atve.androidtv.appletv",
            "com.disney.disneyplus",
            "com.wbd.stream",
            "com.hulu.livingroomplus",
            "com.hulu.plus",
            "com.peacocktv.peacockandroid",
            "com.cbs.ott",
            "com.crunchyroll.crunchyroid",
            "com.tubitv",
            "tv.pluto.android",
            "tv.twitch.android.app",
            "com.google.android.videos",
            "com.mubi",
            "com.plexapp.android",
            "com.rakuten.tv",
            "com.nousguide.android.rbtv",
            "com.ted.android.tv",
            "com.vimeo.android.videoapp",
            // Indian OTT & Live TV streaming
            "in.startv.hotstar",
            "com.jio.media.ondemand",
            "com.jio.jioplay.tv",
            "com.jio.media.stb.ondemand",
            "com.sonyliv",
            "com.graymatrix.did",
            "tv.accedo.airtel.wynk",
            "com.suntv.sunnxt",
            "com.mxtech.videoplayer.tv",
            "com.mxtech.videoplayer.ad",
            "com.viewlift.hoichoi",
            "ahaflix.tv",
            "com.discovery.discoveryplus.mobile",
            "com.lionsgateplay.videoapp",
            "com.fancode.app",
            "com.ryzmedia.tatasky",
            "com.erosnow",
            "com.balaji.alt",
            "com.shemaroo.shemaroome",
            "in.stage",
            "com.chaupal.tv",
            "com.chaupal",
            "com.hungama.movies",
            "com.etvwin.android",
            "com.manorama.max",
            // TV media centers & players
            "org.xbmc.kodi",
            "org.videolan.vlc",
            "com.stremio.one",
            "org.jellyfin.androidtv",
            "tv.emby.embyatv",
            "org.courville.nova"
        )
    }
}
