/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS (TV adaptation)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.gplayapi.model.App
import com.aurora.gplayapi.model.ContentType
import com.aurora.store.HomeStash
import com.aurora.store.R
import com.aurora.store.compose.composable.Placeholder
import com.aurora.store.compose.composable.ShimmerCarouselSection
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.data.mapper.FDroidAppMapper
import com.aurora.store.data.mapper.GitHubAppMapper
import com.aurora.store.data.model.ViewState
import com.aurora.store.data.model.appSource
import com.aurora.store.viewmodel.apps.FDroidBrowseViewModel
import com.aurora.store.viewmodel.apps.GitHubBrowseViewModel
import com.aurora.store.viewmodel.homestream.StreamViewModel

/**
 * Play Store TV Apps or Games browse page built from horizontal 16:9 banner rails.
 */
@Composable
fun TvAppsGamesScreen(
    pageType: Int,
    header: @Composable () -> Unit = {},
    onNavigateTo: (Destination) -> Unit = {},
    streamViewModel: StreamViewModel = hiltViewModel(key = "tv_catalog_stream_$pageType"),
    fdroidViewModel: FDroidBrowseViewModel = hiltViewModel(key = "tv_catalog_fdroid_$pageType"),
    githubViewModel: GitHubBrowseViewModel = hiltViewModel(key = "tv_catalog_github_$pageType")
) {
    val isGamesPage = pageType == 1
    val contentType = if (isGamesPage) ContentType.GAME else ContentType.APPLICATION

    LaunchedEffect(contentType) {
        streamViewModel.getStreamBundle(contentType)
    }

    val state by streamViewModel.liveData.observeAsState()
    val fdroidRawApps by fdroidViewModel.apps.collectAsStateWithLifecycle()
    val githubRawApps by githubViewModel.apps.collectAsStateWithLifecycle()

    @Suppress("UNCHECKED_CAST")
    val stash = (state as? ViewState.Success<*>)?.data as? HomeStash
    val bundle = stash?.get(contentType)
    val clusters = remember(bundle) {
        bundle?.clusters
            .orEmpty()
            .filter { it.title.isNotBlank() && it.apps.isNotEmpty() }
            .distinctBy { it.id }
    }

    val fdroidApps = remember(fdroidRawApps, isGamesPage) {
        fdroidRawApps
            .filter { it.isGame == isGamesPage }
            .map(FDroidAppMapper::toApp)
    }
    val githubApps = remember(githubRawApps, isGamesPage) {
        githubRawApps
            .filter { it.isGame == isGamesPage }
            .map(GitHubAppMapper::toApp)
    }

    val openApp: (App) -> Unit = { app ->
        onNavigateTo(Destination.AppDetails(app.packageName, app.appSource()))
    }

    val showEmpty = clusters.isEmpty() && fdroidApps.isEmpty() && githubApps.isEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = CorusSpace.PageMargin),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "main_top_bar") {
            header()
        }

        if (showEmpty) {
            if (state !is ViewState.Success<*> && state !is ViewState.Error) {
                items(3) { ShimmerCarouselSection() }
            } else {
                item(key = "catalog_empty") {
                    Placeholder(
                        modifier = Modifier.padding(horizontal = CorusSpace.PageMargin),
                        painter = painterResource(R.drawable.ic_refresh),
                        message = stringResource(R.string.no_apps_available),
                        actionLabel = stringResource(R.string.action_retry),
                        onAction = { streamViewModel.getStreamBundle(contentType) }
                    )
                }
            }
            return@LazyColumn
        }

        clusters.forEach { cluster ->
            item(key = "catalog_cluster_${cluster.id}") {
                PlayStoreRailSection(
                    title = cluster.title,
                    apps = cluster.apps,
                    onAppClick = openApp
                )
            }
        }

        if (githubApps.isNotEmpty()) {
            item(key = "catalog_github") {
                PlayStoreRailSection(
                    title = stringResource(R.string.corus_github_apps),
                    apps = githubApps,
                    onAppClick = openApp
                )
            }
        }

        if (fdroidApps.isNotEmpty()) {
            item(key = "catalog_fdroid") {
                PlayStoreRailSection(
                    title = stringResource(R.string.corus_fdroid_apps),
                    apps = fdroidApps,
                    onAppClick = openApp
                )
            }
        }
    }
}
