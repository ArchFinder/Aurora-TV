/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.tv

import android.view.KeyEvent as AndroidKeyEvent
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.aurora.store.R
import com.aurora.store.compose.theme.CorusPalette
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSize
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.util.AppStyle
import com.aurora.store.util.LocalAppStyle

object CorusTv {
    val TopBarHeight = 76.dp
    val FocusBorderWidth = 2.dp
    val FocusScale = 1.05f
    val GridCardMinWidth = 176.dp
    val GridColumns = 4
}

private val FullShape = RoundedCornerShape(CorusRadius.Full)
private val CardShape = RoundedCornerShape(CorusRadius.LG)
private val ImageShape = RoundedCornerShape(CorusRadius.MD)

@Composable
fun Modifier.corusFocusSurface(
    focused: Boolean,
    shape: Shape,
    containerColor: Color,
    focusColor: Color = MaterialTheme.colorScheme.tertiary
): Modifier {
    var surfaceFocused by remember { mutableStateOf(false) }
    val showFocus = focused || surfaceFocused

    return this
        .onFocusChanged { surfaceFocused = it.isFocused }
        .graphicsLayer {
            val scale = if (showFocus) CorusTv.FocusScale else 1f
            scaleX = scale
            scaleY = scale
        }
        .drawWithContent {
            drawContent()
            if (showFocus) {
                drawOutline(
                    outline = shape.createOutline(size, layoutDirection, this),
                    color = focusColor,
                    style = Stroke(width = CorusTv.FocusBorderWidth.toPx())
                )
            }
        }
        .clip(shape)
        .background(
            if (showFocus && containerColor == Color.Transparent) {
                focusColor.copy(alpha = 0.16f)
            } else {
                containerColor
            }
        )
}

fun Modifier.corusTvClickable(enabled: Boolean = true, onClick: () -> Unit): Modifier = this
    .onKeyEvent { event ->
        val native = event.nativeKeyEvent
        val isDpadSelect = event.key == Key.DirectionCenter ||
            native.keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER ||
            native.keyCode == AndroidKeyEvent.KEYCODE_ENTER ||
            native.keyCode == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER
        if (enabled && event.type == KeyEventType.KeyDown && isDpadSelect) {
            onClick()
            true
        } else {
            false
        }
    }
    .clickable(enabled = enabled, onClick = onClick)

@Composable
fun CorusBrandLockup(modifier: Modifier = Modifier) {
    val appStyle = LocalAppStyle.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (appStyle == AppStyle.JIO) {
            Image(
                painter = painterResource(appStyle.logoRes),
                contentDescription = stringResource(appStyle.appNameRes),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .requiredSize(CorusSize.Brand)
                    .clip(RoundedCornerShape(CorusRadius.MD))
            )
        } else {
            Box(
                modifier = Modifier
                    .requiredSize(CorusSize.Brand)
                    .clip(RoundedCornerShape(CorusRadius.MD))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(appStyle.logoRes),
                    contentDescription = stringResource(appStyle.appNameRes),
                    tint = if (appStyle == AppStyle.PLAY_STORE) {
                        Color.Unspecified
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    modifier = Modifier.requiredSize(22.dp)
                )
            }
        }
        Text(
            text = stringResource(appStyle.appNameRes),
            style = CorusType.HeadlineMd,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun CorusTopTab(
    label: String,
    selected: Boolean,
    badgeCount: Int = 0,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val isJioStyle = LocalAppStyle.current == AppStyle.JIO
    var focused by remember { mutableStateOf(false) }
    val containerColor = when {
        selected && isJioStyle -> MaterialTheme.colorScheme.primary
        selected -> MaterialTheme.colorScheme.surfaceContainerHighest
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = when {
        selected && isJioStyle -> MaterialTheme.colorScheme.onPrimary
        selected -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .height(CorusSize.NavPillHeight)
            .corusFocusSurface(
                focused = focused,
                shape = FullShape,
                containerColor = containerColor
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = CorusType.LabelLg,
                color = if (focused && !selected) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    contentColor
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (badgeCount > 0) {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Text(if (badgeCount > 99) "99+" else badgeCount.toString())
                }
            }
        }
    }
}

@Composable
fun CorusAccountAvatar(
    label: String,
    avatarUrl: String?,
    isAnonymous: Boolean = false,
    size: Dp = CorusSize.Avatar,
    modifier: Modifier = Modifier
) {
    val isJioStyle = LocalAppStyle.current == AppStyle.JIO
    val showRemoteAvatar = !(isJioStyle && isAnonymous) && !avatarUrl.isNullOrBlank()
    var avatarFailed by remember(avatarUrl, showRemoteAvatar) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .requiredSize(size)
            .clip(FullShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        when {
            showRemoteAvatar && !avatarFailed -> {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(avatarUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    onError = { avatarFailed = true }
                )
            }

            isJioStyle -> {
                Image(
                    painter = painterResource(AppStyle.JIO.logoRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            else -> {
                Text(
                    text = label.firstOrNull()?.uppercase() ?: "?",
                    style = CorusType.LabelSm,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
fun CorusAccountPill(
    label: String,
    modifier: Modifier = Modifier,
    avatarUrl: String? = null,
    isAnonymous: Boolean = false,
    onClick: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .corusFocusSurface(
                focused = focused,
                shape = FullShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CorusAccountAvatar(
            label = label,
            avatarUrl = avatarUrl,
            isAnonymous = isAnonymous
        )
        Text(
            text = label,
            style = CorusType.LabelLg,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CorusMainTopBar(
    labels: List<String>,
    selectedTabIndex: Int,
    updateCount: Int = 0,
    accountLabel: String = stringResource(R.string.account_anonymous),
    accountAvatarUrl: String? = null,
    accountIsAnonymous: Boolean = false,
    modifier: Modifier = Modifier,
    onSearch: () -> Unit = {},
    onMore: () -> Unit = {},
    onTabClick: (Int) -> Unit = {}
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(CorusTv.TopBarHeight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = CorusSpace.PageMargin,
                    end = CorusSpace.PageMargin,
                    top = CorusSpace.GutterMD,
                    bottom = CorusSpace.GutterMD
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CorusBrandLockup()

            Spacer(modifier = Modifier.width(CorusSpace.GutterLG))

            Row(
                modifier = Modifier
                    .clip(FullShape)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
            ) {
                CorusTopTab(
                    label = stringResource(R.string.action_search),
                    selected = false,
                    onClick = onSearch
                )
                labels.forEachIndexed { index, label ->
                    CorusTopTab(
                        label = label,
                        selected = index == selectedTabIndex,
                        badgeCount = if (index == labels.lastIndex) updateCount else 0,
                        onClick = { onTabClick(index) }
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            CorusAccountPill(
                label = accountLabel,
                avatarUrl = accountAvatarUrl,
                isAnonymous = accountIsAnonymous,
                onClick = onMore
            )
        }
    }
}

@Composable
fun CorusFilterChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    val container = when {
        !enabled -> MaterialTheme.colorScheme.surfaceContainer
        selected -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val content = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
        selected -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = modifier
            .height(CorusSize.ChipHeight)
            .corusFocusSurface(
                focused = focused,
                shape = FullShape,
                containerColor = container
            )
            .corusTvClickable(enabled = enabled, onClick = onClick)
            .focusable(enabled = enabled)
            .onFocusChanged { focused = it.isFocused }
            .padding(horizontal = CorusSpace.GutterMD),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (selected) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = content,
                modifier = Modifier.requiredSize(16.dp)
            )
        }
        Text(
            text = label,
            style = CorusType.LabelLg,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CorusFilterRow(
    labels: List<String>,
    selectedIndex: Int,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = CorusSpace.PageMargin),
    onFilterSelected: (Int) -> Unit = {}
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
    ) {
        itemsIndexed(items = labels) { index, label ->
            CorusFilterChip(
                label = label,
                selected = index == selectedIndex,
                onClick = { onFilterSelected(index) }
            )
        }
    }
}

@Composable
fun CorusCategoryChip(
    label: String,
    selected: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    val container = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val content = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .corusFocusSurface(
                focused = focused,
                shape = FullShape,
                containerColor = container
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = CorusType.LabelLg,
            color = if (focused && !selected) MaterialTheme.colorScheme.onSurface else content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CorusPillButton(
    text: String,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    val container = when {
        !enabled -> MaterialTheme.colorScheme.surfaceContainer
        primary -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val content = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
        primary -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .height(CorusSize.ButtonHeight)
            .corusFocusSurface(
                focused = focused,
                shape = FullShape,
                containerColor = container
            )
            .corusTvClickable(enabled = enabled, onClick = onClick)
            .focusable(enabled = enabled)
            .onFocusChanged { focused = it.isFocused }
            .padding(horizontal = CorusSpace.GutterLG),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = CorusType.LabelLg,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CorusCatalogHeader(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = CorusSpace.PageMargin),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterSM)
    ) {
        Text(
            text = title,
            style = CorusType.HeadlineLg,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = subtitle,
            style = CorusType.LabelLg,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun CorusTextAction(text: String, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    var focused by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .corusFocusSurface(
                focused = focused,
                shape = RoundedCornerShape(CorusRadius.SM),
                containerColor = Color.Transparent
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = CorusType.LabelLg,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CorusSectionWithAction(
    title: String,
    actionLabel: String? = null,
    modifier: Modifier = Modifier,
    onAction: () -> Unit = {},
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterMD)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CorusSpace.PageMargin),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = CorusType.HeadlineMd,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!actionLabel.isNullOrBlank()) {
                CorusTextAction(text = actionLabel, onClick = onAction)
            }
        }
        content()
    }
}

@Composable
fun CorusAppCard(
    title: String,
    subtitle: String,
    bannerUrl: String?,
    iconUrl: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    var bannerFailed by remember(bannerUrl) { mutableStateOf(false) }
    val context = LocalContext.current
    val showBanner = !bannerUrl.isNullOrBlank() && !bannerFailed

    Column(
        modifier = modifier
            .corusFocusSurface(
                focused = focused,
                shape = CardShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            )
            .corusTvClickable(onClick = onClick)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .padding(CorusSpace.GutterXS),
        verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(ImageShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            if (showBanner) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(bannerUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    onError = { bannerFailed = true }
                )
            } else if (!iconUrl.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(iconUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(CorusSpace.GutterMD)
                )
            }
        }
        Column(
            modifier = Modifier.padding(
                start = CorusSpace.GutterXS,
                end = CorusSpace.GutterXS,
                bottom = CorusSpace.GutterXS
            ),
            verticalArrangement = Arrangement.spacedBy(CorusSpace.GutterXS)
        ) {
            Text(
                text = title,
                style = CorusType.TitleMd,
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
