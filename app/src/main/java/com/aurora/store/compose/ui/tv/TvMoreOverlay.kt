/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.tv

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.store.R
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.theme.CorusPalette
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSize
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.util.AppStyle
import com.aurora.store.util.LocalAppStyle
import com.aurora.store.viewmodel.commons.MoreViewModel

private data class TvMoreAction(
    @StringRes val titleRes: Int,
    @DrawableRes val iconRes: Int,
    val destination: Destination
)

/** Corus-style centered TV overlay panel for Account & Aurora Store utilities. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TvMoreOverlay(
    onDismiss: () -> Unit,
    onNavigateTo: (Destination) -> Unit,
    viewModel: MoreViewModel = hiltViewModel()
) {
    val account by viewModel.accountPresentation.collectAsStateWithLifecycle()
    val appStyle = LocalAppStyle.current
    val name = if (account.isAnonymous) {
        stringResource(
            if (appStyle == AppStyle.JIO) {
                R.string.style_jio_anonymous_label
            } else {
                R.string.account_anonymous
            }
        )
    } else {
        account.displayName?.takeIf { it.isNotBlank() }
            ?: account.email.ifBlank { stringResource(R.string.account_google) }
    }
    val subtitle = if (account.isAnonymous) {
        stringResource(R.string.manage_account)
    } else {
        account.email.ifBlank { stringResource(R.string.status_unavailable) }
    }

    val actions = remember {
        listOf(
            TvMoreAction(R.string.title_installed, R.drawable.ic_apps, Destination.Installed),
            TvMoreAction(
                R.string.title_download_manager,
                R.drawable.ic_download_manager,
                Destination.Downloads
            ),
            TvMoreAction(R.string.title_blacklist_manager, R.drawable.ic_blacklist, Destination.Blacklist),
            TvMoreAction(R.string.title_favourites_manager, R.drawable.ic_favorite_checked, Destination.Favourite),
            TvMoreAction(R.string.title_spoof_manager, R.drawable.ic_spoof, Destination.Spoof),
            TvMoreAction(R.string.title_settings, R.drawable.ic_menu_settings, Destination.Settings)
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CorusPalette.SurfaceDim),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = CorusSize.ContentMaxWidth)
                    .heightIn(max = 520.dp)
                    .padding(horizontal = CorusSpace.PageMargin)
                    .background(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(CorusRadius.LG)
                    )
                    .padding(CorusSpace.GutterXL)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_more_vert),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.requiredSize(24.dp)
                    )
                    Text(
                        text = stringResource(R.string.title_more),
                        style = CorusType.LabelLg,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                TvAccountIdentityRow(
                    label = name,
                    subtitle = subtitle,
                    avatarUrl = account.avatarUrl,
                    isAnonymous = account.isAnonymous,
                    onClick = {
                        onNavigateTo(Destination.Accounts)
                        onDismiss()
                    }
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                )

                Text(
                    text = stringResource(R.string.corus_nav_library_group),
                    style = CorusType.TitleMd,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    maxItemsInEachRow = 3,
                    horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD),
                    verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
                ) {
                    actions.forEach { item ->
                        TvOverlayActionButton(
                            label = stringResource(item.titleRes),
                            iconRes = item.iconRes,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = CorusSize.SearchHeight),
                            onClick = {
                                onNavigateTo(item.destination)
                                onDismiss()
                            }
                        )
                    }
                }

                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    CorusPillButton(
                        text = stringResource(R.string.action_close),
                        primary = false,
                        onClick = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
private fun TvAccountIdentityRow(
    label: String,
    subtitle: String,
    avatarUrl: String?,
    isAnonymous: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .corusFocusSurface(
                focused = focused,
                shape = RoundedCornerShape(CorusRadius.MD),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(horizontal = CorusSpace.GutterMD, vertical = CorusSpace.GutterSM),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        CorusAccountAvatar(
            label = label,
            avatarUrl = avatarUrl,
            isAnonymous = isAnonymous,
            size = 40.dp
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = CorusType.LabelLg,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = CorusType.BodyMd,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TvOverlayActionButton(
    label: String,
    @DrawableRes iconRes: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .corusFocusSurface(
                focused = focused,
                shape = RoundedCornerShape(CorusRadius.MD),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(horizontal = CorusSpace.GutterMD, vertical = CorusSpace.GutterSM),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.requiredSize(24.dp)
        )
        Text(
            text = label,
            style = CorusType.LabelLg,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
