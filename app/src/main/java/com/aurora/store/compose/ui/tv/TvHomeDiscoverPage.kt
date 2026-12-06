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
 * Play Store TV Apps / Home stream composed of horizontal 16:9 banner carousels
 * combining Play Store clusters, curated GitHub TV releases, F-Droid TV apps, and top TV games.
 */
@Composable
fun TvHomeDiscoverPage(
    header: @Composable () -> Unit = {},
    onNavigateTo: (Destination) -> Unit = {},
    onOpenAppsTab: () -> Unit = {},
    onOpenGamesTab: () -> Unit = {},
    streamViewModel: StreamViewModel = hiltViewModel(key = "tv_home_stream"),
    fdroidViewModel: FDroidBrowseViewModel = hiltViewModel(key = "tv_home_fdroid"),
    githubViewModel: GitHubBrowseViewModel = hiltViewModel(key = "tv_home_github")
) {
    LaunchedEffect(Unit) {
        streamViewModel.getStreamBundle(ContentType.APPLICATION)
        streamViewModel.getStreamBundle(ContentType.GAME)
    }

    val state by streamViewModel.liveData.observeAsState()
    val fdroidRawApps by fdroidViewModel.apps.collectAsStateWithLifecycle()
    val githubRawApps by githubViewModel.apps.collectAsStateWithLifecycle()

    @Suppress("UNCHECKED_CAST")
    val homeStash = (state as? ViewState.Success<*>)?.data as? HomeStash
    val appBundle = homeStash?.get(ContentType.APPLICATION)
    val gameBundle = homeStash?.get(ContentType.GAME)

    val playClusters = remember(appBundle) {
        appBundle?.clusters
            .orEmpty()
            .filter { it.title.isNotBlank() && it.apps.isNotEmpty() }
            .distinctBy { it.id }
    }
    val playTvGames = remember(gameBundle) {
        gameBundle?.clusters
            .orEmpty()
            .flatMap { it.apps }
            .distinctBy { it.packageName }
            .take(12)
    }
    val githubTvApps = remember(githubRawApps) {
        githubRawApps
            .filter { !it.isGame }
            .map(GitHubAppMapper::toApp)
    }
    val fdroidTvApps = remember(fdroidRawApps) {
        fdroidRawApps
            .filter { !it.isGame }
            .map(FDroidAppMapper::toApp)
    }

    val openApp: (App) -> Unit = { app ->
        onNavigateTo(Destination.AppDetails(app.packageName, app.appSource()))
    }

    val hasAnyContent = playClusters.isNotEmpty() ||
        githubTvApps.isNotEmpty() ||
        fdroidTvApps.isNotEmpty() ||
        playTvGames.isNotEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = CorusSpace.PageMargin),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "main_top_bar") {
            header()
        }

        if (!hasAnyContent) {
            if (state !is ViewState.Success<*> && state !is ViewState.Error) {
                items(3) { ShimmerCarouselSection() }
            } else {
                item(key = "home_empty") {
                    Placeholder(
                        modifier = Modifier.padding(horizontal = CorusSpace.PageMargin),
                        painter = painterResource(R.drawable.ic_apps),
                        message = stringResource(R.string.no_apps_available),
                        actionLabel = stringResource(R.string.action_retry),
                        onAction = {
                            streamViewModel.getStreamBundle(ContentType.APPLICATION)
                            streamViewModel.getStreamBundle(ContentType.GAME)
                        }
                    )
                }
            }
            return@LazyColumn
        }

        playClusters.firstOrNull()?.let { firstCluster ->
            item(key = "home_play_primary_${firstCluster.id}") {
                PlayStoreRailSection(
                    title = firstCluster.title,
                    apps = firstCluster.apps,
                    onAppClick = openApp
                )
            }
        }

        if (githubTvApps.isNotEmpty()) {
            item(key = "home_github_tv") {
                PlayStoreRailSection(
                    title = stringResource(R.string.corus_github_apps),
                    apps = githubTvApps,
                    onAppClick = openApp
                )
            }
        }

        if (fdroidTvApps.isNotEmpty()) {
            item(key = "home_fdroid_tv") {
                PlayStoreRailSection(
                    title = stringResource(R.string.corus_fdroid_apps),
                    apps = fdroidTvApps,
                    onAppClick = openApp
                )
            }
        }

        playClusters.drop(1).take(4).forEach { cluster ->
            item(key = "home_play_${cluster.id}") {
                PlayStoreRailSection(
                    title = cluster.title,
                    apps = cluster.apps,
                    onAppClick = openApp
                )
            }
        }

        if (playTvGames.isNotEmpty()) {
            item(key = "home_top_games") {
                PlayStoreRailSection(
                    title = stringResource(R.string.home_top_controller_games),
                    apps = playTvGames,
                    onAppClick = openApp
                )
            }
        }
    }
}
