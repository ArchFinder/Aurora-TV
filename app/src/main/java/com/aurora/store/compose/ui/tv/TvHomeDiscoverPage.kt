/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.data.mapper.FDroidAppMapper
import com.aurora.store.data.mapper.GitHubAppMapper
import com.aurora.store.data.model.ViewState
import com.aurora.store.data.model.appSource
import com.aurora.store.viewmodel.apps.FDroidBrowseViewModel
import com.aurora.store.viewmodel.apps.GitHubBrowseViewModel
import com.aurora.store.viewmodel.homestream.StreamViewModel

private data class HomeQuickCategory(
    val key: String,
    val label: String,
    val targetTab: Int? = null
)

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

    val playOttApps = remember(appBundle) {
        appBundle?.clusters
            .orEmpty()
            .flatMap { it.apps }
            .distinctBy { it.packageName }
            .take(8)
    }
    val playTvGames = remember(gameBundle) {
        gameBundle?.clusters
            .orEmpty()
            .flatMap { it.apps }
            .distinctBy { it.packageName }
            .take(8)
    }
    val githubTvApps = remember(githubRawApps) {
        githubRawApps
            .filter { !it.isGame }
            .take(8)
            .map(GitHubAppMapper::toApp)
    }
    val fdroidTvApps = remember(fdroidRawApps) {
        fdroidRawApps
            .filter { !it.isGame }
            .take(8)
            .map(FDroidAppMapper::toApp)
    }

    val openApp: (App) -> Unit = { app ->
        onNavigateTo(Destination.AppDetails(app.packageName, app.appSource()))
    }

    val quickCategories = remember {
        listOf(
            HomeQuickCategory("ott", "OTT & Streaming", targetTab = 1),
            HomeQuickCategory("github", "Open-Source GitHub", targetTab = 1),
            HomeQuickCategory("fdroid", "F-Droid TV", targetTab = 1),
            HomeQuickCategory("games", "TV & Controller Games", targetTab = 2),
            HomeQuickCategory("search", "Search Catalog", targetTab = null)
        )
    }

    val hasAnyContent = playOttApps.isNotEmpty() ||
        githubTvApps.isNotEmpty() ||
        fdroidTvApps.isNotEmpty() ||
        playTvGames.isNotEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = CorusSpace.PageMargin),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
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

        if (playOttApps.isNotEmpty()) {
            item(key = "home_essential_ott") {
                CorusSectionWithAction(
                    title = stringResource(R.string.home_essential_apps),
                    actionLabel = stringResource(R.string.view_all),
                    onAction = onOpenAppsTab
                ) {
                    CorusTvAppGrid(
                        apps = playOttApps,
                        onAppClick = openApp
                    )
                }
            }
        }

        if (githubTvApps.isNotEmpty()) {
            item(key = "home_github_tv") {
                CorusSectionWithAction(
                    title = stringResource(R.string.corus_github_apps),
                    actionLabel = stringResource(R.string.view_all),
                    onAction = onOpenAppsTab
                ) {
                    CorusTvAppGrid(
                        apps = githubTvApps,
                        onAppClick = openApp
                    )
                }
            }
        }

        if (fdroidTvApps.isNotEmpty()) {
            item(key = "home_fdroid_tv") {
                CorusSectionWithAction(
                    title = stringResource(R.string.corus_fdroid_apps),
                    actionLabel = stringResource(R.string.view_all),
                    onAction = onOpenAppsTab
                ) {
                    CorusTvAppGrid(
                        apps = fdroidTvApps,
                        onAppClick = openApp
                    )
                }
            }
        }

        if (playTvGames.isNotEmpty()) {
            item(key = "home_top_games") {
                CorusSectionWithAction(
                    title = stringResource(R.string.home_top_controller_games),
                    actionLabel = stringResource(R.string.view_all),
                    onAction = onOpenGamesTab
                ) {
                    CorusTvAppGrid(
                        apps = playTvGames,
                        onAppClick = openApp
                    )
                }
            }
        }

        item(key = "home_categories") {
            Column(
                modifier = Modifier.padding(horizontal = CorusSpace.PageMargin),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
            ) {
                Text(
                    text = stringResource(R.string.corus_browse_categories),
                    style = CorusType.HeadlineMd,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)) {
                    items(items = quickCategories, key = { it.key }) { cat ->
                        CorusCategoryChip(
                            label = cat.label,
                            selected = false,
                            onClick = {
                                when (cat.targetTab) {
                                    1 -> onOpenAppsTab()
                                    2 -> onOpenGamesTab()
                                    else -> onNavigateTo(Destination.Search)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
