/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS (TV adaptation)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.tv

import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.aurora.extensions.emptyPagingItems
import com.aurora.gplayapi.api.SearchSuggestion
import com.aurora.gplayapi.model.App
import com.aurora.gplayapi.model.ContentType
import com.aurora.store.HomeStash
import com.aurora.store.R
import com.aurora.store.compose.composable.ContainedLoadingIndicator
import com.aurora.store.compose.composable.Placeholder
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.theme.CorusSpace
import com.aurora.store.compose.theme.CorusType
import com.aurora.store.compose.ui.search.FilterHeader
import com.aurora.store.data.mapper.GitHubAppMapper
import com.aurora.store.data.model.SearchFilter
import com.aurora.store.data.model.ViewState
import com.aurora.store.data.model.appSource
import com.aurora.store.viewmodel.apps.GitHubBrowseViewModel
import com.aurora.store.viewmodel.homestream.StreamViewModel
import kotlin.uuid.Uuid

/**
 * Play Store TV-styled Search screen:
 * Circular back button + full-pill search bar + Popular apps carousel at rest,
 * transitioning cleanly into filter chips and a 16:9 PlayStoreBannerCard results grid.
 */
@Composable
fun TvSearchScreen(
    suggestions: List<SearchSuggestion> = emptyList(),
    results: LazyPagingItems<App> = emptyPagingItems(),
    onFetchSuggestions: (String) -> Unit = {},
    onSearch: (String) -> Unit = {},
    onFilter: (filter: SearchFilter) -> Unit = {},
    isAnonymous: Boolean = true,
    onNavigateTo: (Destination) -> Unit = {}
) {
    val activity = LocalActivity.current as? ComponentActivity
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var query by rememberSaveable { mutableStateOf("") }
    var isSearching by rememberSaveable { mutableStateOf(false) }
    var showSuggestions by rememberSaveable { mutableStateOf(false) }
    var isEditing by remember { mutableStateOf(false) }

    val searchFieldFocusRequester = remember { FocusRequester() }
    val interactionSource = remember { MutableInteractionSource() }

    LaunchedEffect(Unit) {
        if (!isSearching && query.isEmpty()) {
            searchFieldFocusRequester.requestFocus()
        }
    }

    LaunchedEffect(query) {
        onFetchSuggestions(query)
    }

    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Release) {
                isEditing = true
                keyboardController?.show()
            }
        }
    }

    fun submitSearch(rawQuery: String) {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return
        query = trimmed
        onSearch(trimmed)
        isSearching = true
        showSuggestions = false
        isEditing = false
        keyboardController?.hide()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
        TvSearchBar(
            modifier = Modifier.padding(horizontal = CorusSpace.PageMargin),
            query = query,
            isEditing = isEditing,
            searchFieldFocusRequester = searchFieldFocusRequester,
            interactionSource = interactionSource,
            onQueryChange = { newValue ->
                query = newValue
                showSuggestions = true
            },
            onBackClick = {
                keyboardController?.hide()
                activity?.onBackPressedDispatcher?.onBackPressed()
            },
            onClearClick = {
                query = ""
                isSearching = false
                showSuggestions = true
                isEditing = true
                searchFieldFocusRequester.requestFocus()
                keyboardController?.show()
            },
            onSearchClick = { submitSearch(query) },
            onStartEditing = {
                isEditing = true
                keyboardController?.show()
            },
            onStopEditing = {
                isEditing = false
                keyboardController?.hide()
            },
            onMoveFocusDown = {
                isEditing = false
                keyboardController?.hide()
                focusManager.moveFocus(FocusDirection.Down)
            }
        )

        if (suggestions.isNotEmpty() && (!isSearching || showSuggestions)) {
            TvSuggestionsRow(
                suggestions = suggestions,
                onSuggestionClick = ::submitSearch
            )
        }

        if (isSearching) {
            Box(modifier = Modifier.padding(horizontal = CorusSpace.PageMargin - 12.dp)) {
                FilterHeader(
                    isAnonymous = isAnonymous,
                    isEnabled = results.loadState.refresh is LoadState.NotLoading,
                    onFilter = onFilter
                )
            }

            TvSearchResultsArea(
                results = results,
                onAppClick = { app ->
                    onNavigateTo(Destination.AppDetails(app.packageName, app.appSource()))
                }
            )
        } else if (!LocalInspectionMode.current) {
            TvPopularAppsRail(
                onAppClick = { app ->
                    onNavigateTo(Destination.AppDetails(app.packageName, app.appSource()))
                }
            )
        }
        }
    }
}

@Composable
private fun TvPopularAppsRail(onAppClick: (App) -> Unit) {
    val streamViewModel: StreamViewModel = hiltViewModel(key = "tv_search_popular_stream")
    val githubViewModel: GitHubBrowseViewModel = hiltViewModel(key = "tv_search_popular_github")

    LaunchedEffect(Unit) {
        streamViewModel.getStreamBundle(ContentType.APPLICATION)
    }

    val state by streamViewModel.liveData.observeAsState()
    val githubRawApps by githubViewModel.apps.collectAsStateWithLifecycle()

    @Suppress("UNCHECKED_CAST")
    val homeStash = (state as? ViewState.Success<*>)?.data as? HomeStash
    val playPopular = remember(homeStash) {
        homeStash?.get(ContentType.APPLICATION)
            ?.clusters
            .orEmpty()
            .flatMap { it.apps }
            .distinctBy { it.packageName }
            .take(14)
    }
    val popularApps = remember(playPopular, githubRawApps) {
        val githubApps = githubRawApps.filter { !it.isGame }.map(GitHubAppMapper::toApp)
        (playPopular + githubApps).distinctBy { it.packageName }.take(18)
    }

    if (popularApps.isNotEmpty()) {
        PlayStoreRailSection(
            title = "Popular apps",
            apps = popularApps,
            onAppClick = onAppClick
        )
    } else if (state !is ViewState.Loading) {
        Box(modifier = Modifier.fillMaxSize()) {
            Placeholder(
                painter = painterResource(R.drawable.ic_round_search),
                message = stringResource(R.string.search_hint)
            )
        }
    }
}

@Composable
private fun TvSearchBar(
    modifier: Modifier = Modifier,
    query: String,
    isEditing: Boolean,
    searchFieldFocusRequester: FocusRequester,
    interactionSource: MutableInteractionSource,
    onQueryChange: (String) -> Unit,
    onBackClick: () -> Unit,
    onClearClick: () -> Unit,
    onSearchClick: () -> Unit,
    onStartEditing: () -> Unit,
    onStopEditing: () -> Unit,
    onMoveFocusDown: () -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        PlayStoreCircleIconButton(
            iconRes = R.drawable.ic_arrow_back,
            contentDescription = stringResource(R.string.action_back),
            size = 44.dp,
            iconSize = 20.dp,
            onClick = onBackClick
        )

        OutlinedTextField(
            modifier = Modifier
                .weight(1f)
                .focusRequester(searchFieldFocusRequester)
                .onFocusChanged { focusState ->
                    if (!focusState.hasFocus && isEditing) {
                        onStopEditing()
                    }
                }
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        AndroidKeyEvent.KEYCODE_DPAD_CENTER -> {
                            onStartEditing()
                            true
                        }

                        AndroidKeyEvent.KEYCODE_ENTER,
                        AndroidKeyEvent.KEYCODE_NUMPAD_ENTER,
                        AndroidKeyEvent.KEYCODE_SEARCH -> {
                            when {
                                !isEditing && query.isBlank() -> {
                                    onStartEditing()
                                    true
                                }

                                query.isNotBlank() -> {
                                    onSearchClick()
                                    true
                                }

                                else -> false
                            }
                        }

                        AndroidKeyEvent.KEYCODE_DPAD_DOWN -> {
                            onMoveFocusDown()
                            true
                        }

                        else -> false
                    }
                },
            value = query,
            onValueChange = onQueryChange,
            readOnly = !isEditing,
            singleLine = true,
            shape = CircleShape,
            interactionSource = interactionSource,
            placeholder = {
                Text(
                    text = stringResource(R.string.search_hint),
                    style = CorusType.BodyLg.copy(fontSize = 15.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_round_search),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = onClearClick) {
                        Icon(
                            painter = painterResource(R.drawable.ic_cancel),
                            contentDescription = stringResource(R.string.action_clear),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearchClick() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                focusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                unfocusedBorderColor = Color.Transparent,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
            )
        )

        if (query.isNotBlank()) {
            PlayStoreActionPill(
                text = stringResource(R.string.action_search),
                primary = true,
                onClick = onSearchClick
            )
        }
    }
}

@Composable
private fun TvSuggestionsRow(
    suggestions: List<SearchSuggestion>,
    onSuggestionClick: (String) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = CorusSpace.PageMargin, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(items = suggestions, key = { it.title }) { suggestion ->
            var focused by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(CircleShape)
                    .background(
                        if (focused) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    )
                    .onFocusChanged { focused = it.isFocused || it.hasFocus }
                    .corusTvClickable { onSuggestionClick(suggestion.title) }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_search_suggestion),
                        contentDescription = null,
                        tint = if (focused) {
                            MaterialTheme.colorScheme.surface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = suggestion.title,
                        style = CorusType.LabelLg.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.W500
                        ),
                        color = if (focused) {
                            MaterialTheme.colorScheme.surface
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun TvSearchResultsArea(results: LazyPagingItems<App>, onAppClick: (App) -> Unit) {
    when (results.loadState.refresh) {
        is LoadState.Loading -> ContainedLoadingIndicator()

        is LoadState.Error -> {
            Placeholder(
                painter = painterResource(R.drawable.ic_refresh),
                message = stringResource(R.string.error),
                actionLabel = stringResource(R.string.action_retry),
                onAction = { results.retry() }
            )
        }

        else -> {
            if (results.itemCount == 0) {
                Placeholder(
                    painter = painterResource(R.drawable.ic_disclaimer),
                    message = stringResource(R.string.no_apps_available)
                )
            } else {
                val gridState = rememberLazyGridState()
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = CorusSpace.PageMargin,
                        end = CorusSpace.PageMargin,
                        top = 8.dp,
                        bottom = 36.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    items(
                        count = results.itemCount,
                        key = { Uuid.random().toString() }
                    ) { index ->
                        results[index]?.let { app ->
                            PlayStoreBannerCard(
                                app = app,
                                onClick = { onAppClick(app) }
                            )
                        }
                    }
                }
            }
        }
    }
}
