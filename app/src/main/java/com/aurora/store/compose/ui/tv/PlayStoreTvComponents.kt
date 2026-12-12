/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS (TV adaptation)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.tv

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.aurora.gplayapi.model.App
import com.aurora.store.R
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.data.model.AppSource
import com.aurora.store.data.model.appSource
import com.aurora.store.data.tv.CorusTvCatalogPolicy
import com.aurora.store.util.AppStyle
import com.aurora.store.util.LocalAppStyle
import com.aurora.store.util.PackageUtil

enum class PlayStoreTvTab {
    SEARCH,
    APPS,
    GAMES,
    FOSS,
    ACCOUNT
}

private val BannerShape = RoundedCornerShape(CorusRadius.SM)
private val CardGlowFallback = Color(0xFF4285F4)

/**
 * Top bar matching the official Google Play Store TV header:
 * Brand lockup on the left, circular Search / Apps / Games / Profile actions on the right.
 */
@Composable
fun PlayStoreTopBar(
    activeTab: PlayStoreTvTab,
    accountLabel: String,
    accountAvatarUrl: String?,
    accountIsAnonymous: Boolean,
    modifier: Modifier = Modifier,
    onSearchClick: () -> Unit = {},
    onAppsClick: () -> Unit = {},
    onGamesClick: () -> Unit = {},
    onFossClick: () -> Unit = {},
    onAccountClick: () -> Unit = {}
) {
    val appStyle = LocalAppStyle.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(84.dp)
            .padding(horizontal = CorusSpace.PageMargin),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (appStyle == AppStyle.JIO) {
                Image(
                    painter = painterResource(appStyle.logoRes),
                    contentDescription = stringResource(appStyle.appNameRes),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .requiredSize(32.dp)
                        .clip(RoundedCornerShape(CorusRadius.SM))
                )
            } else {
                Icon(
                    painter = painterResource(
                        if (appStyle == AppStyle.PLAY_STORE) {
                            R.drawable.ic_logo_playstore_splash
                        } else {
                            appStyle.logoRes
                        }
                    ),
                    contentDescription = stringResource(appStyle.appNameRes),
                    tint = Color.Unspecified,
                    modifier = Modifier.requiredSize(
                        if (appStyle == AppStyle.PLAY_STORE) 34.dp else 32.dp
                    )
                )
            }
            Text(
                text = stringResource(appStyle.appNameRes),
                style = CorusType.HeadlineMd.copy(
                    fontSize = if (appStyle == AppStyle.PLAY_STORE) 25.sp else 22.sp,
                    fontWeight = FontWeight.W500
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        var navBarHasFocus by remember { mutableStateOf(false) }
        Row(
            modifier = Modifier
                .onFocusEvent { navBarHasFocus = it.hasFocus }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (navBarHasFocus) 12.dp else 8.dp)
        ) {
            PlayStoreTopIconButton(
                iconRes = R.drawable.ic_round_search,
                labelRes = R.string.action_search,
                selected = activeTab == PlayStoreTvTab.SEARCH,
                expanded = navBarHasFocus,
                onClick = onSearchClick
            )
            PlayStoreTopIconButton(
                iconRes = R.drawable.ic_apps,
                labelRes = R.string.title_apps,
                selected = activeTab == PlayStoreTvTab.APPS,
                expanded = navBarHasFocus,
                onClick = onAppsClick
            )
            PlayStoreTopIconButton(
                iconRes = R.drawable.ic_games,
                labelRes = R.string.title_games,
                selected = activeTab == PlayStoreTvTab.GAMES,
                expanded = navBarHasFocus,
                onClick = onGamesClick
            )
            PlayStoreTopIconButton(
                iconRes = R.drawable.ic_foss,
                labelRes = R.string.title_foss,
                selected = activeTab == PlayStoreTvTab.FOSS,
                expanded = navBarHasFocus,
                onClick = onFossClick
            )
            PlayStoreTopAvatarButton(
                label = accountLabel,
                avatarUrl = accountAvatarUrl,
                isAnonymous = accountIsAnonymous,
                selected = activeTab == PlayStoreTvTab.ACCOUNT,
                onClick = onAccountClick
            )
        }
    }
}

@Composable
private fun PlayStoreTopIconButton(
    @DrawableRes iconRes: Int,
    @StringRes labelRes: Int,
    selected: Boolean,
    expanded: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val label = stringResource(labelRes)
    val horizontalPad by animateDpAsState(
        targetValue = if (expanded) 18.dp else 10.dp,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "psTopIconPad"
    )
    val containerColor by animateColorAsState(
        targetValue = when {
            focused -> MaterialTheme.colorScheme.onSurface
            !expanded && selected -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 150),
        label = "psTopIconBg"
    )
    val contentTint by animateColorAsState(
        targetValue = when {
            focused -> MaterialTheme.colorScheme.surface
            expanded || selected -> MaterialTheme.colorScheme.onSurface
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 150),
        label = "psTopIconTint"
    )

    Row(
        modifier = Modifier
            .height(40.dp)
            .widthIn(min = 40.dp)
            .clip(CircleShape)
            .background(containerColor)
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .corusTvClickable(onClick = onClick)
            .padding(horizontal = horizontalPad),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = label,
            tint = contentTint,
            modifier = Modifier.requiredSize(20.dp)
        )
        AnimatedVisibility(
            visible = expanded,
            enter = expandHorizontally(tween(180, easing = FastOutSlowInEasing)) + fadeIn(tween(160)),
            exit = shrinkHorizontally(tween(160, easing = FastOutSlowInEasing)) + fadeOut(tween(120))
        ) {
            Row {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    style = CorusType.LabelLg.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.W500
                    ),
                    color = contentTint,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun PlayStoreTopAvatarButton(
    label: String,
    avatarUrl: String?,
    isAnonymous: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val ringColor = when {
        focused -> MaterialTheme.colorScheme.onSurface
        selected -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> Color.Transparent
    }

    Box(
        modifier = Modifier
            .requiredSize(40.dp)
            .border(
                width = if (focused || selected) 2.dp else 0.dp,
                color = ringColor,
                shape = CircleShape
            )
            .padding(4.dp)
            .clip(CircleShape)
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .corusTvClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        CorusAccountAvatar(
            label = label,
            avatarUrl = avatarUrl,
            isAnonymous = isAnonymous,
            size = 32.dp
        )
    }
}

/**
 * Play Store TV horizontal rail section: large bright white heading when a card inside the row is
 * focused, compact muted gray when unfocused, and crisp 16:9 banner spacing.
 */
@Composable
fun PlayStoreRailSection(
    title: String,
    apps: List<App>,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 154.dp,
    onAppClick: (App) -> Unit = {}
) {
    if (apps.isEmpty()) return
    val distinctApps = remember(apps) { apps.distinctBy { it.packageName } }
    var rowHasFocus by remember { mutableStateOf(false) }
    val headingSize by animateFloatAsState(
        targetValue = if (rowHasFocus) 28f else 17f,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "psRowHeadingSize"
    )
    val headingColor by animateColorAsState(
        targetValue = if (rowHasFocus) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 160),
        label = "psRowHeadingColor"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .onFocusEvent { rowHasFocus = it.hasFocus },
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title,
            style = CorusType.HeadlineLg.copy(
                fontSize = headingSize.sp,
                lineHeight = (headingSize + 6f).sp,
                fontWeight = FontWeight.W500
            ),
            color = headingColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = CorusSpace.PageMargin)
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = CorusSpace.PageMargin, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            items(
                items = distinctApps,
                key = { it.packageName }
            ) { app ->
                PlayStoreBannerCard(
                    app = app,
                    modifier = Modifier.width(cardWidth),
                    onClick = { onAppClick(app) }
                )
            }
        }
    }
}

/**
 * Official Google Play Store TV landscape banner card:
 * 16:9 banner art only at rest; scales cleanly on D-pad focus with a crisp white outline,
 * ambient radial glow, and app title + rating/installed indicator underneath.
 */
@Composable
fun PlayStoreBannerCard(
    app: App,
    modifier: Modifier = Modifier,
    bannerUrlOverride: String? = null,
    onClick: () -> Unit = {}
) {
    val bannerUrl = bannerUrlOverride ?: CorusTvCatalogPolicy.primaryArtwork(app)?.url
    val iconUrl = app.iconArtwork.url
    val isJioStyle = LocalAppStyle.current == AppStyle.JIO
    val accentGlow = if (isJioStyle) MaterialTheme.colorScheme.primary else CardGlowFallback

    val context = LocalContext.current
    val isInstalled = remember(app.packageName, app.isInstalled) {
        app.isInstalled || PackageUtil.isInstalled(context, app.packageName)
    }
    var focused by remember { mutableStateOf(false) }
    var bannerFailed by remember(bannerUrl) { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.18f else 1f, label = "psBannerScale")
    val showBanner = !bannerUrl.isNullOrBlank() && !bannerFailed

    Column(
        modifier = modifier
            .zIndex(if (focused) 2f else 0f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .drawBehind {
                if (focused) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentGlow.copy(alpha = 0.32f),
                                Color.Transparent
                            ),
                            radius = size.maxDimension * 0.95f
                        ),
                        radius = size.maxDimension * 0.95f
                    )
                }
            }
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .corusTvClickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(BannerShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .then(
                    if (focused) {
                        Modifier.border(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.onSurface,
                            shape = BannerShape
                        )
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (showBanner) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(bannerUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = app.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    onError = { bannerFailed = true }
                )
            } else if (iconUrl.isNotBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(iconUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = app.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = focused,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = app.displayName,
                    style = CorusType.BodyMd.copy(fontSize = 13.sp, fontWeight = FontWeight.W500),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                PlayStoreCardTrailingMeta(app = app, isInstalled = isInstalled)
            }
        }
    }
}

@Composable
private fun PlayStoreCardTrailingMeta(app: App, isInstalled: Boolean) {
    when {
        isInstalled -> {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = stringResource(R.string.corus_installed),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.requiredSize(13.dp)
            )
        }

        app.labeledRating.isNotBlank() && app.labeledRating != "0.0" -> {
            Text(
                text = "${app.labeledRating}★",
                style = CorusType.LabelSm,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        app.appSource() == AppSource.GITHUB -> {
            Text(
                text = "GitHub",
                style = CorusType.LabelSm,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        app.appSource() == AppSource.FDROID -> {
            Text(
                text = stringResource(R.string.about_fdroid),
                style = CorusType.LabelSm,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Play Store TV pill button: dark container at rest, crisp filled white pill when focused.
 */
@Composable
fun PlayStoreActionPill(
    text: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.04f else 1f, label = "psPillScale")
    val container = when {
        !enabled -> MaterialTheme.colorScheme.surfaceContainer
        focused -> MaterialTheme.colorScheme.onSurface
        primary -> MaterialTheme.colorScheme.surfaceContainerHighest
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val content = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
        focused -> MaterialTheme.colorScheme.surface
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .height(42.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(container)
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .corusTvClickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = CorusType.LabelLg.copy(fontSize = 14.sp, fontWeight = FontWeight.W600),
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Circular Play Store TV icon action button used on Search, Installed, and Details headers.
 */
@Composable
fun PlayStoreCircleIconButton(
    @DrawableRes iconRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    selected: Boolean = false,
    tintOverride: Color? = null,
    onClick: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.08f else 1f, label = "psCircleIconScale")
    val containerColor = when {
        focused -> MaterialTheme.colorScheme.onSurface
        selected -> MaterialTheme.colorScheme.surfaceContainerHighest
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val iconTint = when {
        focused -> MaterialTheme.colorScheme.surface
        tintOverride != null -> tintOverride
        selected -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .requiredSize(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(containerColor)
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .corusTvClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.requiredSize(iconSize)
        )
    }
}
