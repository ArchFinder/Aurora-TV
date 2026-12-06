/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.composable.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewWrapper
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.aurora.gplayapi.model.App
import com.aurora.store.R
import com.aurora.store.compose.composition.LocalUI
import com.aurora.store.compose.composition.UI
import com.aurora.store.compose.preview.AppPreviewProvider
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.ui.tv.CorusAppCard
import com.aurora.store.compose.ui.tv.tvFocusable
import com.aurora.store.data.tv.CorusTvCatalogPolicy

/**
 * Composable for displaying minimal app details in a horizontal-scrollable list
 * @param modifier The modifier to be applied to the composable
 * @param app [App] to display
 * @param onClick Callback when the composable is clicked
 * @see LargeAppListItem
 */
@Composable
fun AppListItem(modifier: Modifier = Modifier, app: App, onClick: () -> Unit = {}) {
    val isTv = LocalUI.current == UI.TV
    if (isTv) {
        val meta = buildList {
            if (app.categoryName.isNotBlank()) add(app.categoryName)
            if (app.labeledRating.isNotBlank() && app.labeledRating != "0.0") {
                add("★ ${app.labeledRating}")
            }
            add(stringResource(if (app.isFree) R.string.details_free else R.string.details_paid))
        }.joinToString("  •  ")

        CorusAppCard(
            title = app.displayName,
            subtitle = meta,
            bannerUrl = CorusTvCatalogPolicy.primaryArtwork(app)?.url,
            iconUrl = app.iconArtwork.url,
            modifier = modifier,
            onClick = onClick
        )
        return
    }

    val tvFocusMod = Modifier

    Column(
        modifier = modifier
            .width(dimensionResource(R.dimen.icon_size_cluster))
            .then(tvFocusMod)
            .clickable(onClick = onClick)
            .padding(all = dimensionResource(R.dimen.spacing_xsmall)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(
            dimensionResource(R.dimen.spacing_xsmall),
            Alignment.CenterVertically
        )
    ) {
        AsyncImage(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(dimensionResource(R.dimen.radius_medium))),
            model = ImageRequest.Builder(LocalContext.current)
                .data(app.iconArtwork.url)
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop

        )
        Text(
            modifier = Modifier
                .fillMaxWidth(),
            text = app.displayName,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start
        )
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview(showBackground = true)
@Composable
private fun AppListItemPreview(@PreviewParameter(AppPreviewProvider::class) app: App) {
    AppListItem(app = app)
}
