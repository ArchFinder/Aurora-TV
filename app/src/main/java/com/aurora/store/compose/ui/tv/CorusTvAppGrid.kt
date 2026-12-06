/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.aurora.gplayapi.model.App
import com.aurora.store.compose.composable.app.AppListItem
import com.aurora.store.compose.theme.CorusSpace

@Composable
fun CorusTvAppGrid(
    apps: List<App>,
    modifier: Modifier = Modifier,
    columns: Int = CorusTv.GridColumns,
    onAppClick: (App) -> Unit = {}
) {
    val distinctApps = remember(apps) { apps.distinctBy { it.packageName } }
    val gap = CorusSpace.GutterMD

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = CorusSpace.PageMargin)
    ) {
        val fittingColumns = ((maxWidth + gap) / (CorusTv.GridCardMinWidth + gap))
            .toInt()
            .coerceIn(1, columns)
        val cardWidth = (maxWidth - gap * (fittingColumns - 1)) / fittingColumns

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            maxItemsInEachRow = fittingColumns,
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalArrangement = Arrangement.spacedBy(gap)
        ) {
            distinctApps.forEach { app ->
                AppListItem(
                    modifier = Modifier.width(cardWidth),
                    app = app,
                    onClick = { onAppClick(app) }
                )
            }
        }
    }
}
