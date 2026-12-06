/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.apps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aurora.gplayapi.model.App
import com.aurora.gplayapi.model.StreamBundle
import com.aurora.gplayapi.model.StreamCluster
import com.aurora.store.HomeStash
import com.aurora.store.R
import com.aurora.store.compose.composable.Placeholder
import com.aurora.store.compose.composable.SectionHeader
import com.aurora.store.compose.composable.ShimmerAppListItem
import com.aurora.store.compose.composable.StreamCarousel
import com.aurora.store.compose.composable.app.AppListItem
import com.aurora.store.compose.composition.LocalUI
import com.aurora.store.compose.composition.UI
import com.aurora.store.data.model.ViewState
import com.aurora.store.viewmodel.homestream.StreamViewModel

@Composable
internal fun ForYouContent(
    pageType: Int,
    viewModel: StreamViewModel,
    onAppClick: (App) -> Unit,
    onHeaderClick: (StreamCluster) -> Unit,
    onClusterScrolled: (StreamCluster) -> Unit,
    onScrolledToEnd: () -> Unit
) {
    val isTv = LocalUI.current == UI.TV
    val category = category(pageType)
    val state by viewModel.liveData.observeAsState()

    LaunchedEffect(category) {
        viewModel.getStreamBundle(category)
    }

    @Suppress("UNCHECKED_CAST")
    val streamStash = (state as? ViewState.Success<*>)?.data as? HomeStash
    val streamBundle = streamStash?.get(category)

    if (isTv && pageType == 0) {
        TvOttForYouGrid(
            isError = state is ViewState.Error && streamBundle == null,
            streamBundle = streamBundle,
            onAppClick = onAppClick,
            onRetry = { viewModel.getStreamBundle(category) }
        )
        return
    }

    StreamCarousel(
        modifier = Modifier.fillMaxSize(),
        streamBundle = streamBundle,
        onHeaderClick = onHeaderClick,
        onAppClick = onAppClick,
        onClusterScrolled = onClusterScrolled,
        onScrolledToEnd = onScrolledToEnd
    )
}

@Composable
private fun TvOttForYouGrid(
    isError: Boolean,
    streamBundle: StreamBundle?,
    onAppClick: (App) -> Unit,
    onRetry: () -> Unit
) {
    if (isError) {
        Placeholder(
            modifier = Modifier.fillMaxSize(),
            painter = painterResource(R.drawable.ic_refresh),
            message = stringResource(R.string.error),
            actionLabel = stringResource(R.string.action_retry),
            onAction = onRetry
        )
        return
    }

    if (streamBundle == null) {
        TvOttGridLayout(title = stringResource(R.string.title_ott_tv_apps)) {
            items(18) {
                Box(contentAlignment = Alignment.TopCenter) {
                    ShimmerAppListItem()
                }
            }
        }
        return
    }

    val cluster = streamBundle.clusters.firstOrNull()
    val apps = cluster?.apps.orEmpty()

    if (apps.isEmpty()) {
        Placeholder(
            modifier = Modifier.fillMaxSize(),
            painter = painterResource(R.drawable.ic_apps),
            message = stringResource(R.string.no_apps_available)
        )
        return
    }

    val gridState = rememberLazyGridState()
    TvOttGridLayout(
        title = cluster?.title?.ifBlank { stringResource(R.string.title_ott_tv_apps) }
            ?: stringResource(R.string.title_ott_tv_apps),
        gridState = gridState
    ) {
        items(
            items = apps,
            key = { it.packageName }
        ) { app ->
            Box(contentAlignment = Alignment.TopCenter) {
                AppListItem(
                    app = app,
                    onClick = { onAppClick(app) }
                )
            }
        }
    }
}

@Composable
private fun TvOttGridLayout(
    title: String,
    gridState: LazyGridState = rememberLazyGridState(),
    content: LazyGridScope.() -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        SectionHeader(title = title)
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 144.dp),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                horizontal = dimensionResource(R.dimen.spacing_medium),
                vertical = dimensionResource(R.dimen.spacing_small)
            ),
            horizontalArrangement = Arrangement.spacedBy(
                dimensionResource(R.dimen.spacing_small)
            ),
            verticalArrangement = Arrangement.spacedBy(
                dimensionResource(R.dimen.spacing_medium)
            ),
            content = content
        )
    }
}
