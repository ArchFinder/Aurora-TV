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
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.gplayapi.model.App
import com.aurora.store.R
import com.aurora.store.compose.composable.Placeholder
import com.aurora.store.compose.composable.ShimmerCarouselSection
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.data.model.appSource
import com.aurora.store.data.tv.AwesomeFossOrder
import com.aurora.store.viewmodel.apps.FDroidBrowseViewModel
import com.aurora.store.viewmodel.apps.GitHubBrowseViewModel

/**
 * FOSS TV tab displaying curated GitHub & F-Droid FOSS apps in horizontal rows
 * grouped and ordered according to Awesome-Android-TV-FOSS-Apps.
 */
@Composable
fun TvFossScreen(
    header: @Composable () -> Unit = {},
    onNavigateTo: (Destination) -> Unit = {},
    githubViewModel: GitHubBrowseViewModel = hiltViewModel(key = "tv_foss_github"),
    fdroidViewModel: FDroidBrowseViewModel = hiltViewModel(key = "tv_foss_fdroid")
) {
    val githubRawApps by githubViewModel.apps.collectAsStateWithLifecycle()
    val fdroidRawApps by fdroidViewModel.apps.collectAsStateWithLifecycle()

    val rows = remember(githubRawApps, fdroidRawApps) {
        AwesomeFossOrder.buildSortedFossRows(githubRawApps, fdroidRawApps)
    }

    val openApp: (App) -> Unit = { app ->
        onNavigateTo(Destination.AppDetails(app.packageName, app.appSource()))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = CorusSpace.PageMargin),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "foss_top_bar") {
            header()
        }

        if (rows.isEmpty()) {
            if (githubRawApps.isEmpty() && fdroidRawApps.isEmpty()) {
                items(3) { ShimmerCarouselSection() }
            } else {
                item(key = "foss_empty") {
                    Placeholder(
                        modifier = Modifier.padding(horizontal = CorusSpace.PageMargin),
                        painter = painterResource(R.drawable.ic_foss),
                        message = stringResource(R.string.corus_foss_empty)
                    )
                }
            }
        } else {
            items(
                items = rows,
                key = { "foss_row_${it.title}" }
            ) { row ->
                PlayStoreRailSection(
                    title = row.title,
                    apps = row.apps,
                    onAppClick = openApp
                )
            }
        }
    }
}
