/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS (TV adaptation)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.details

import android.text.format.Formatter
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.aurora.extensions.requiresGMS
import com.aurora.gplayapi.model.App
import com.aurora.gplayapi.model.DataSafetyReport
import com.aurora.gplayapi.model.Review
import com.aurora.gplayapi.model.StreamBundle
import com.aurora.store.R
import com.aurora.store.compose.composable.SectionHeader
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.theme.CorusRadius
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.compose.ui.details.composable.Changelog
import com.aurora.store.compose.ui.details.composable.Compatibility
import com.aurora.store.compose.ui.details.composable.DataSafety
import com.aurora.store.compose.ui.details.composable.DeveloperDetails
import com.aurora.store.compose.ui.details.composable.Privacy
import com.aurora.store.compose.ui.details.composable.RatingAndReviews
import com.aurora.store.compose.ui.details.composable.Testing
import com.aurora.store.compose.ui.details.composable.UserReview
import com.aurora.store.compose.ui.tv.PlayStoreActionPill
import com.aurora.store.compose.ui.tv.PlayStoreCircleIconButton
import com.aurora.store.compose.ui.tv.PlayStoreRailSection
import com.aurora.store.compose.ui.tv.corusTvClickable
import com.aurora.store.data.model.AppSource
import com.aurora.store.data.model.AppState
import com.aurora.store.data.model.Report
import com.aurora.store.data.model.Scores
import com.aurora.store.data.model.appSource
import com.aurora.store.data.tv.CorusTvCatalogPolicy
import com.aurora.store.util.CommonUtil
import com.aurora.store.util.PackageUtil

/**
 * Play Store TV-styled App Details layout:
 * - Charcoal hero with 40sp title, metadata row, rating, expandable description, primary/secondary
 *   action pills, and 16:9 top-right banner artwork
 * - Horizontal 16:9 screenshots rail
 * - Ratings & reviews histogram + review cards
 * - Compatibility, permissions, data safety, Exodus privacy, developer contact
 * - Similar apps horizontal banner carousels
 */
@Composable
fun TvPlayAppDetails(
    app: App,
    state: AppState,
    featuredReviews: List<Review>,
    userReview: Review?,
    suggestionsBundle: StreamBundle?,
    isAnonymous: Boolean,
    canAcquire: Boolean,
    isChecking: Boolean,
    testingProgramUpdating: Boolean,
    testingProgramSubscribed: Boolean?,
    plexusScores: Scores?,
    dataSafetyReport: DataSafetyReport?,
    exodusReport: Report?,
    onInstall: () -> Unit,
    onUpdate: () -> Unit,
    onCancelCheck: () -> Unit,
    onCancelDownload: () -> Unit,
    onUninstall: () -> Unit,
    onOpen: () -> Unit,
    onManualDownload: () -> Unit,
    onOpenDevProfile: (String) -> Unit,
    onOpenMore: () -> Unit,
    onOpenScreenshot: (Int) -> Unit,
    onOpenReview: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenExodus: () -> Unit,
    onTestingSubscriptionChange: (Boolean) -> Unit,
    onSubmitReview: (Int, String, String) -> Unit,
    onDeleteReview: () -> Unit,
    onNavigateTo: (Destination) -> Unit,
    menuSlot: @Composable () -> Unit
) {
    val context = LocalContext.current
    val activity = LocalActivity.current as? ComponentActivity

    val heroArtworkUrl = remember(app.packageName) {
        CorusTvCatalogPolicy.primaryArtwork(app)?.url
            ?: app.coverArtwork.url.ifBlank { app.iconArtwork.url }
    }
    val versionName = if (state is AppState.Installed) state.versionName else app.versionName
    val versionCode = if (state is AppState.Installed) state.versionCode else app.versionCode

    val metadataParts = remember(app, versionName, versionCode) {
        buildList {
            if (app.developerName.isNotBlank()) add(app.developerName)
            if (app.categoryName.isNotBlank()) add(app.categoryName)
            if (app.size > 0L) add(Formatter.formatShortFileSize(context, app.size))
            if (versionName.isNotBlank()) add("v$versionName ($versionCode)")
            if (app.containsAds) add(context.getString(R.string.details_contains_ads))
        }
    }

    val distinctScreenshots = remember(app.screenshots) {
        app.screenshots.distinctBy { it.url }
    }

    val suggestionClusters = remember(suggestionsBundle) {
        suggestionsBundle?.clusters
            .orEmpty()
            .distinctBy { it.id }
            .filter { it.title.isNotBlank() && it.apps.isNotEmpty() }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF1A222E).copy(alpha = 0.7f),
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
            )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 52.dp),
            verticalArrangement = Arrangement.spacedBy(26.dp)
        ) {
            item(key = "tv_details_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = CorusSpace.PageMargin,
                            end = CorusSpace.PageMargin,
                            top = 24.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayStoreCircleIconButton(
                            iconRes = R.drawable.ic_arrow_back,
                            contentDescription = stringResource(R.string.action_back),
                            size = 40.dp,
                            iconSize = 18.dp,
                            onClick = { activity?.onBackPressedDispatcher?.onBackPressed() }
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            menuSlot()
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(32.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = app.displayName,
                                style = CorusType.DisplayLg.copy(
                                    fontSize = 38.sp,
                                    lineHeight = 44.sp,
                                    fontWeight = FontWeight.W500
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (app.labeledRating.isNotBlank() && app.labeledRating != "0.0") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = app.labeledRating,
                                            style = CorusType.LabelLg.copy(
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.W600
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Icon(
                                            painter = painterResource(R.drawable.ic_star),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.requiredSize(13.dp)
                                        )
                                    }
                                    Text(
                                        text = "•",
                                        style = CorusType.BodyMd.copy(fontSize = 12.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                val installs = CommonUtil.addDiPrefix(app.installs)
                                val metaText = buildList {
                                    addAll(metadataParts)
                                    if (!installs.isNullOrBlank()) add(installs)
                                }.joinToString("  •  ")

                                Text(
                                    text = metaText,
                                    style = CorusType.BodyMd.copy(fontSize = 13.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            val summary = app.shortDescription
                                .ifBlank { app.description }
                                .replace(Regex("<[^>]*>"), " ")
                                .replace(Regex("\\s+"), " ")
                                .trim()

                            if (summary.isNotBlank()) {
                                TvDescriptionBlurb(
                                    summary = summary,
                                    onClick = onOpenMore
                                )
                            }

                            if (state.inProgress()) {
                                TvProgressBanner(appState = state)
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            TvDetailsActionRow(
                                app = app,
                                state = state,
                                canAcquire = canAcquire,
                                isChecking = isChecking,
                                onInstall = onInstall,
                                onUpdate = onUpdate,
                                onCancelCheck = onCancelCheck,
                                onCancelDownload = onCancelDownload,
                                onUninstall = onUninstall,
                                onOpen = onOpen,
                                onManualDownload = onManualDownload,
                                onDevProfile = { onOpenDevProfile(app.developerName) }
                            )
                        }

                        TvDetailsHeroArtwork(
                            artworkUrl = heroArtworkUrl,
                            iconUrl = app.iconArtwork.url,
                            contentDescription = app.displayName
                        )
                    }
                }
            }

            if (distinctScreenshots.isNotEmpty()) {
                item(key = "tv_details_screenshots") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "App screenshots",
                            style = CorusType.TitleMd.copy(
                                fontSize = 17.sp,
                                fontWeight = FontWeight.W500
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = CorusSpace.PageMargin)
                        )

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = CorusSpace.PageMargin),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            itemsIndexed(
                                items = distinctScreenshots,
                                key = { _, art -> art.url }
                            ) { index, artwork ->
                                TvScreenshotCard(
                                    url = artwork.url,
                                    onClick = { onOpenScreenshot(index) }
                                )
                            }
                        }
                    }
                }
            }

            if (app.rating.average > 0f || featuredReviews.isNotEmpty()) {
                item(key = "tv_details_ratings") {
                    Column(
                        modifier = Modifier.padding(horizontal = CorusSpace.PageMargin - 16.dp)
                    ) {
                        RatingAndReviews(
                            rating = app.rating,
                            featuredReviews = featuredReviews,
                            onNavigateToDetailsReview = onOpenReview
                        )
                    }
                }
            }

            if (!isAnonymous && app.isInstalled) {
                item(key = "tv_details_user_review") {
                    Box(modifier = Modifier.padding(horizontal = CorusSpace.PageMargin - 16.dp)) {
                        UserReview(
                            review = userReview,
                            onSubmit = onSubmitReview,
                            onDelete = onDeleteReview
                        )
                    }
                }
            }

            if (!isAnonymous && app.testingProgram?.isAvailable == true) {
                item(key = "tv_details_testing") {
                    Box(modifier = Modifier.padding(horizontal = CorusSpace.PageMargin - 16.dp)) {
                        Testing(
                            isSubscribed = testingProgramSubscribed
                                ?: app.testingProgram!!.isSubscribed,
                            isUpdating = testingProgramUpdating,
                            onTestingSubscriptionChange = onTestingSubscriptionChange
                        )
                    }
                }
            }

            if (app.changes.isNotBlank()) {
                item(key = "tv_details_changelog") {
                    Box(modifier = Modifier.padding(horizontal = CorusSpace.PageMargin - 16.dp)) {
                        Changelog(changelog = app.changes)
                    }
                }
            }

            item(key = "tv_details_safety_compatibility") {
                Column(
                    modifier = Modifier.padding(horizontal = CorusSpace.PageMargin - 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Compatibility(needsGms = app.requiresGMS(), plexusScores = plexusScores)

                    SectionHeader(
                        title = stringResource(R.string.details_permission),
                        subtitle = if (app.permissions.isNotEmpty()) {
                            stringResource(R.string.permissions_requested, app.permissions.size)
                        } else {
                            stringResource(R.string.details_no_permission)
                        },
                        onClick = if (app.permissions.isNotEmpty()) onOpenPermissions else null
                    )

                    if (dataSafetyReport != null) {
                        DataSafety(
                            report = dataSafetyReport,
                            privacyPolicyUrl = app.privacyPolicyUrl
                        )
                    }

                    Privacy(
                        report = exodusReport,
                        onNavigateToDetailsExodus = if (exodusReport != null &&
                            exodusReport.id != -1
                        ) {
                            onOpenExodus
                        } else {
                            null
                        }
                    )

                    DeveloperDetails(
                        address = app.developerAddress,
                        website = app.developerWebsite,
                        email = app.developerEmail
                    )
                }
            }

            suggestionClusters.forEach { cluster ->
                item(key = "tv_details_cluster_${cluster.id}") {
                    PlayStoreRailSection(
                        title = cluster.title,
                        apps = cluster.apps,
                        onAppClick = { related ->
                            onNavigateTo(
                                Destination.AppDetails(
                                    packageName = related.packageName,
                                    source = related.appSource()
                                )
                            )
                        }
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun TvDescriptionBlurb(
    summary: String,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(CorusRadius.SM)
    Box(
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .clip(shape)
            .background(
                if (focused) {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                } else {
                    Color.Transparent
                }
            )
            .border(
                width = if (focused) 1.5.dp else 0.dp,
                color = if (focused) {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                } else {
                    Color.Transparent
                },
                shape = shape
            )
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .corusTvClickable(onClick = onClick)
            .padding(
                horizontal = if (focused) 10.dp else 0.dp,
                vertical = if (focused) 8.dp else 4.dp
            )
    ) {
        Text(
            text = summary,
            style = CorusType.BodyMd.copy(fontSize = 14.sp, lineHeight = 20.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TvProgressBanner(appState: AppState) {
    val context = LocalContext.current
    val label = when (appState) {
        is AppState.Downloading -> {
            val pct = (appState.progress() * 100f).toInt().coerceIn(0, 100)
            val speedText = Formatter.formatShortFileSize(context, appState.speed)
            val eta = CommonUtil.getETAString(context, appState.timeRemaining)
            "Downloading $pct%  •  $speedText/s, $eta"
        }

        is AppState.Queued -> stringResource(R.string.status_queued)
        is AppState.Purchasing -> stringResource(R.string.preparing_to_download)
        is AppState.Verifying -> stringResource(R.string.verifying_downloads)
        is AppState.Installing -> {
            val pct = (appState.progress() * 100f).toInt().coerceIn(0, 100)
            if (pct > 0) "Installing $pct%" else stringResource(R.string.action_installing)
        }

        else -> ""
    }

    Column(
        modifier = Modifier.fillMaxWidth(0.75f),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (label.isNotBlank()) {
            Text(
                text = label,
                style = CorusType.LabelSm.copy(fontSize = 12.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val progress = appState.progress()
        if (progress > 0f) {
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = MaterialTheme.colorScheme.onSurface,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        } else {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = MaterialTheme.colorScheme.onSurface,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        }
    }
}

@Composable
private fun TvDetailsActionRow(
    app: App,
    state: AppState,
    canAcquire: Boolean,
    isChecking: Boolean,
    onInstall: () -> Unit,
    onUpdate: () -> Unit,
    onCancelCheck: () -> Unit,
    onCancelDownload: () -> Unit,
    onUninstall: () -> Unit,
    onOpen: () -> Unit,
    onManualDownload: () -> Unit,
    onDevProfile: () -> Unit
) {
    val context = LocalContext.current
    val isThirdPartyRepo = remember(app.packageName) {
        val source = app.appSource()
        source == AppSource.GITHUB || source == AppSource.FDROID
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when {
            isChecking -> {
                PlayStoreActionPill(
                    text = stringResource(R.string.action_cancel),
                    primary = true,
                    onClick = onCancelCheck
                )
            }

            state is AppState.Queued ||
                state is AppState.Purchasing ||
                state is AppState.Downloading ||
                state is AppState.Verifying ||
                state is AppState.Installing -> {
                PlayStoreActionPill(
                    text = stringResource(R.string.action_cancel),
                    primary = true,
                    onClick = onCancelDownload
                )
            }

            state is AppState.Updatable -> {
                PlayStoreActionPill(
                    text = stringResource(R.string.action_update),
                    primary = true,
                    onClick = onUpdate
                )
                PlayStoreActionPill(
                    text = stringResource(R.string.action_uninstall),
                    primary = false,
                    onClick = onUninstall
                )
            }

            state is AppState.Installed -> {
                val canOpen = remember(app.packageName) {
                    PackageUtil.getLaunchIntent(context, app.packageName) != null
                }
                if (canOpen) {
                    PlayStoreActionPill(
                        text = stringResource(R.string.action_open),
                        primary = true,
                        onClick = onOpen
                    )
                }
                PlayStoreActionPill(
                    text = stringResource(R.string.action_uninstall),
                    primary = !canOpen,
                    onClick = onUninstall
                )
            }

            else -> {
                val installLabel = when {
                    state is AppState.Archived -> stringResource(R.string.action_unarchive)
                    app.isFree -> stringResource(R.string.action_install)
                    else -> app.price
                }
                PlayStoreActionPill(
                    text = installLabel,
                    primary = true,
                    enabled = canAcquire,
                    onClick = onInstall
                )
                if (!isThirdPartyRepo) {
                    PlayStoreActionPill(
                        text = stringResource(R.string.title_manual_download),
                        primary = false,
                        enabled = canAcquire,
                        onClick = onManualDownload
                    )
                }
            }
        }

        if (!isThirdPartyRepo && app.developerName.isNotBlank()) {
            PlayStoreActionPill(
                text = app.developerName,
                primary = false,
                onClick = onDevProfile
            )
        }
    }
}

@Composable
private fun TvDetailsHeroArtwork(
    artworkUrl: String?,
    iconUrl: String,
    contentDescription: String
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(CorusRadius.MD)

    Box(
        modifier = Modifier
            .width(240.dp)
            .aspectRatio(16f / 9f)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!artworkUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(artworkUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (iconUrl.isNotBlank() && iconUrl != artworkUrl) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(iconUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .requiredSize(42.dp)
                    .clip(RoundedCornerShape(CorusRadius.SM))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(CorusRadius.SM))
            )
        }
    }
}

@Composable
private fun TvScreenshotCard(
    url: String,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(CorusRadius.SM)

    Box(
        modifier = Modifier
            .height(148.dp)
            .aspectRatio(16f / 9f)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    Color.White.copy(alpha = 0.08f)
                },
                shape = shape
            )
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .corusTvClickable(onClick = onClick)
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(url)
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}
