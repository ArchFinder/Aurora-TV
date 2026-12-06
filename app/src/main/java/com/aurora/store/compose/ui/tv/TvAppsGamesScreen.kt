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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.aurora.store.util.AppStyle
import com.aurora.store.util.LocalAppStyle
import com.aurora.store.viewmodel.apps.FDroidBrowseViewModel
import com.aurora.store.viewmodel.apps.GitHubBrowseViewModel
import com.aurora.store.viewmodel.homestream.StreamViewModel

private fun matchesCatalogFilter(app: App, filterIndex: Int, isGamesPage: Boolean): Boolean {
    if (filterIndex == 0) return true
    val text = buildString {
        append(app.displayName).append(' ')
        append(app.categoryName).append(' ')
        append(app.shortDescription).append(' ')
        append(app.packageName)
    }.lowercase()

    if (isGamesPage) {
        return when (filterIndex) {
            1 -> text.contains("rac") || text.contains("drift") || text.contains("kart")
            2 -> text.contains("arcade") || text.contains("retro") || text.contains("pixel")
            3 -> text.contains("action") || text.contains("combat") || text.contains("shooter")
            4 -> app.isFree
            else -> true
        }
    }

    return when (filterIndex) {
        1 -> text.contains("stream") ||
            text.contains("ott") ||
            text.contains("video") ||
            text.contains("tv") ||
            text.contains("cinema") ||
            text.contains("youtube") ||
            text.contains("jellyfin") ||
            text.contains("plex") ||
            text.contains("kodi")
        2 -> text.contains("util") ||
            text.contains("tool") ||
            text.contains("file") ||
            text.contains("cast") ||
            text.contains("browser") ||
            text.contains("launcher") ||
            text.contains("remote")
        3, 4 -> true
        else -> true
    }
}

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

    val filterLabels = if (isGamesPage) {
        listOf(
            stringResource(R.string.filter_all_games),
            stringResource(R.string.filter_racing),
            stringResource(R.string.filter_arcade),
            stringResource(R.string.filter_action),
            stringResource(R.string.filter_free_to_play)
        )
    } else {
        listOf(
            stringResource(R.string.filter_all_apps),
            stringResource(R.string.filter_ott_streaming),
            stringResource(R.string.filter_utilities),
            stringResource(R.string.filter_fdroid),
            stringResource(R.string.filter_github)
        )
    }

    var selectedFilter by rememberSaveable(pageType) { mutableIntStateOf(0) }
    val state by streamViewModel.liveData.observeAsState()
    val fdroidRawApps by fdroidViewModel.apps.collectAsStateWithLifecycle()
    val githubRawApps by githubViewModel.apps.collectAsStateWithLifecycle()

    @Suppress("UNCHECKED_CAST")
    val stash = (state as? ViewState.Success<*>)?.data as? HomeStash
    val bundle = stash?.get(contentType)
    val clusters = remember(bundle) { bundle?.clusters.orEmpty() }
    val primaryCluster = clusters.firstOrNull()

    val allPlayApps = remember(clusters) {
        clusters.flatMap { it.apps }.distinctBy { it.packageName }
    }
    val playApps = remember(allPlayApps, selectedFilter, isGamesPage) {
        if (!isGamesPage && (selectedFilter == 3 || selectedFilter == 4)) {
            emptyList()
        } else {
            allPlayApps.filter { matchesCatalogFilter(it, selectedFilter, isGamesPage) }
        }
    }

    val fdroidApps = remember(fdroidRawApps, allPlayApps, selectedFilter, isGamesPage) {
        if (!isGamesPage && selectedFilter == 4) {
            emptyList()
        } else {
            val playPackages = allPlayApps.map { it.packageName }.toSet()
            fdroidRawApps
                .filter { it.isGame == isGamesPage }
                .filterNot { it.packageName in playPackages }
                .map(FDroidAppMapper::toApp)
                .filter { matchesCatalogFilter(it, selectedFilter, isGamesPage) }
        }
    }

    val githubApps = remember(githubRawApps, allPlayApps, fdroidApps, selectedFilter, isGamesPage) {
        if (!isGamesPage && selectedFilter == 3) {
            emptyList()
        } else {
            val knownPackages = buildSet {
                addAll(allPlayApps.map { it.packageName })
                addAll(fdroidApps.map { it.packageName })
            }
            githubRawApps
                .filter { it.isGame == isGamesPage }
                .filterNot { it.packageName in knownPackages }
                .map(GitHubAppMapper::toApp)
                .filter { matchesCatalogFilter(it, selectedFilter, isGamesPage) }
        }
    }

    val openApp: (App) -> Unit = { app ->
        onNavigateTo(Destination.AppDetails(app.packageName, app.appSource()))
    }

    val showNoResults = playApps.isEmpty() && fdroidApps.isEmpty() && githubApps.isEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = CorusSpace.PageMargin),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterLG)
    ) {
        item(key = "main_top_bar") {
            header()
        }

        item(key = "catalog_header") {
            val isJio = LocalAppStyle.current == AppStyle.JIO
            CorusCatalogHeader(
                title = stringResource(
                    when {
                        isGamesPage && isJio -> R.string.games_for_jio_title
                        isGamesPage -> R.string.games_for_tv_title
                        isJio -> R.string.apps_for_jio_title
                        else -> R.string.apps_for_tv_title
                    }
                ),
                subtitle = stringResource(
                    if (isGamesPage) R.string.games_for_tv_subtitle else R.string.apps_for_tv_subtitle
                )
            )
        }

        item(key = "catalog_filters") {
            CorusFilterRow(
                labels = filterLabels,
                selectedIndex = selectedFilter,
                onFilterSelected = { selectedFilter = it }
            )
        }

        if (showNoResults) {
            if (state !is ViewState.Success<*> && state !is ViewState.Error) {
                items(3) { ShimmerCarouselSection() }
            } else {
                item(key = "catalog_empty") {
                    Placeholder(
                        modifier = Modifier.padding(horizontal = CorusSpace.PageMargin),
                        painter = painterResource(R.drawable.ic_refresh),
                        message = stringResource(R.string.no_apps_available),
                        actionLabel = stringResource(R.string.action_retry),
                        onAction = {
                            selectedFilter = 0
                            streamViewModel.getStreamBundle(contentType)
                        }
                    )
                }
            }
            return@LazyColumn
        }

        if (playApps.isNotEmpty()) {
            item(key = "catalog_play_apps") {
                CorusSectionWithAction(
                    title = stringResource(
                        if (isGamesPage) R.string.top_rated_on_tv else R.string.popular_tv_apps
                    ),
                    actionLabel = if (primaryCluster != null && playApps.size > 12) {
                        stringResource(R.string.view_all)
                    } else {
                        null
                    },
                    onAction = {
                        primaryCluster?.let { onNavigateTo(Destination.StreamBrowse(it)) }
                    }
                ) {
                    CorusTvAppGrid(
                        apps = if (selectedFilter == 0 && playApps.size > 16) {
                            playApps.take(16)
                        } else {
                            playApps
                        },
                        onAppClick = openApp
                    )
                }
            }
        }

        if (githubApps.isNotEmpty()) {
            item(key = "catalog_github") {
                Column(verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)) {
                    Text(
                        text = stringResource(R.string.corus_github_apps),
                        style = CorusType.HeadlineMd,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = CorusSpace.PageMargin)
                    )
                    CorusTvAppGrid(
                        apps = githubApps,
                        onAppClick = openApp
                    )
                }
            }
        }

        if (fdroidApps.isNotEmpty()) {
            item(key = "catalog_fdroid") {
                Column(verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)) {
                    Text(
                        text = stringResource(R.string.corus_fdroid_apps),
                        style = CorusType.HeadlineMd,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = CorusSpace.PageMargin)
                    )
                    CorusTvAppGrid(
                        apps = fdroidApps,
                        onAppClick = openApp
                    )
                }
            }
        }
    }
}
