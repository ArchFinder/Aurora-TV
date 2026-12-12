/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS (TV adaptation)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.tv

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aurora.store.R
import com.aurora.store.compose.composable.GitHubAuthKeyDialog
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.data.GitHubTokenVerificationResult

private val MenuItemShape = RoundedCornerShape(CorusRadius.SM)
private val RightCardShape = RoundedCornerShape(CorusRadius.MD)

/**
 * Two-column Play Store TV Account & Manage Apps/Games hub:
 * Left navigation column ("Manage apps and games", "Settings") and right action card list.
 */
@Composable
fun TvAccountHubScreen(
    accountLabel: String,
    accountSubtitle: String,
    accountAvatarUrl: String?,
    accountIsAnonymous: Boolean,
    updateCount: Int,
    activeDownloadCount: Int,
    gitHubAuthConfigured: Boolean = false,
    gitHubMaskedToken: String = "",
    header: @Composable () -> Unit = {},
    onOpenUpdates: () -> Unit = {},
    onVerifyAndSaveGitHubKey: suspend (String) -> GitHubTokenVerificationResult = {
        GitHubTokenVerificationResult(valid = false)
    },
    onClearGitHubKey: () -> Unit = {},
    onNavigateTo: (Destination) -> Unit = {}
) {
    var selectedSection by remember { mutableIntStateOf(0) }
    var showGitHubKeyDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        header()

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = CorusSpace.PageMargin, vertical = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(84.dp)
        ) {
            Column(
                modifier = Modifier.width(272.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CorusAccountAvatar(
                        label = accountLabel,
                        avatarUrl = accountAvatarUrl,
                        isAnonymous = accountIsAnonymous,
                        size = 36.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = accountLabel,
                            style = CorusType.TitleMd,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = accountSubtitle,
                            style = CorusType.BodyMd,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                AccountMenuPill(
                    title = stringResource(R.string.title_apps_games),
                    iconRes = R.drawable.ic_apps,
                    selected = selectedSection == 0,
                    onFocused = { selectedSection = 0 },
                    onClick = { selectedSection = 0 }
                )

                AccountMenuPill(
                    title = stringResource(R.string.title_settings),
                    iconRes = R.drawable.ic_menu_settings,
                    selected = selectedSection == 1,
                    onFocused = { selectedSection = 1 },
                    onClick = { onNavigateTo(Destination.Settings) }
                )
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedSection == 0) {
                    val updatesSummary = if (updateCount > 0) {
                        "$updateCount available"
                    } else {
                        stringResource(R.string.details_no_updates)
                    }
                    AccountDetailCard(
                        title = stringResource(R.string.title_updates),
                        subtitle = updatesSummary,
                        onClick = onOpenUpdates
                    )
                    AccountDetailCard(
                        title = stringResource(R.string.title_download_manager),
                        subtitle = if (activeDownloadCount > 0) {
                            "$activeDownloadCount active"
                        } else {
                            null
                        },
                        onClick = { onNavigateTo(Destination.Downloads) }
                    )
                    AccountDetailCard(
                        title = "On this device",
                        subtitle = stringResource(R.string.title_installed),
                        onClick = { onNavigateTo(Destination.Installed) }
                    )
                } else {
                    AccountDetailCard(
                        title = stringResource(R.string.title_settings),
                        onClick = { onNavigateTo(Destination.Settings) }
                    )
                    AccountDetailCard(
                        title = stringResource(R.string.title_account_manager),
                        subtitle = accountSubtitle,
                        onClick = { onNavigateTo(Destination.Accounts) }
                    )
                    AccountDetailCard(
                        title = stringResource(R.string.title_spoof_manager),
                        onClick = { onNavigateTo(Destination.Spoof) }
                    )
                    AccountDetailCard(
                        title = stringResource(R.string.title_favourites_manager),
                        onClick = { onNavigateTo(Destination.Favourite) }
                    )
                    AccountDetailCard(
                        title = stringResource(R.string.title_blacklist_manager),
                        onClick = { onNavigateTo(Destination.Blacklist) }
                    )
                    AccountDetailCard(
                        title = stringResource(R.string.title_github_auth_key),
                        subtitle = if (gitHubAuthConfigured && gitHubMaskedToken.isNotBlank()) {
                            stringResource(R.string.github_auth_key_configured, gitHubMaskedToken)
                        } else {
                            stringResource(R.string.github_auth_key_not_set)
                        },
                        onClick = { showGitHubKeyDialog = true }
                    )
                }
            }
        }
    }

    if (showGitHubKeyDialog) {
        GitHubAuthKeyDialog(
            hasExistingToken = gitHubAuthConfigured,
            maskedToken = gitHubMaskedToken,
            onDismiss = { showGitHubKeyDialog = false },
            onVerifyAndSave = onVerifyAndSaveGitHubKey,
            onClear = onClearGitHubKey
        )
    }
}

@Composable
private fun AccountMenuPill(
    title: String,
    @DrawableRes iconRes: Int,
    selected: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val active = focused || selected
    val scale by animateFloatAsState(if (focused) 1.03f else 1f, label = "psAccMenuScale")
    val container = when {
        focused -> MaterialTheme.colorScheme.onSurface
        selected -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> Color.Transparent
    }
    val content = when {
        focused -> MaterialTheme.colorScheme.surface
        selected -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(MenuItemShape)
            .background(container)
            .onFocusChanged {
                focused = it.isFocused || it.hasFocus
                if (focused) onFocused()
            }
            .corusTvClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = content,
            modifier = Modifier.requiredSize(20.dp)
        )
        Text(
            text = title,
            style = CorusType.TitleMd.copy(
                fontSize = 16.sp,
                fontWeight = if (active) FontWeight.W600 else FontWeight.W500
            ),
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AccountDetailCard(
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.02f else 1f, label = "psAccCardScale")
    val container = if (focused) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val primaryText = if (focused) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val secondaryText = if (focused) {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RightCardShape)
            .background(container)
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .corusTvClickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = CorusType.TitleMd.copy(fontSize = 16.sp, fontWeight = FontWeight.W500),
                color = primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = CorusType.BodyMd,
                    color = secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            painter = painterResource(R.drawable.ic_arrow_right),
            contentDescription = null,
            tint = secondaryText,
            modifier = Modifier.requiredSize(20.dp)
        )
    }
}
