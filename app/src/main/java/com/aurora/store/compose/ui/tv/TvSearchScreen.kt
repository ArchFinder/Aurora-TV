/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS (TV adaptation)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.tv

import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.aurora.extensions.emptyPagingItems
import com.aurora.gplayapi.api.SearchSuggestion
import com.aurora.gplayapi.model.App
import com.aurora.store.R
import com.aurora.store.compose.composable.ContainedLoadingIndicator
import com.aurora.store.compose.composable.Placeholder
import com.aurora.store.compose.composable.app.AppListItem
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.ui.search.FilterHeader
import com.aurora.store.data.model.SearchFilter
import com.aurora.store.data.model.appSource
import kotlin.uuid.Uuid

/**
 * Full-width landscape Search screen tailored for Android TV and D-pad navigation.
 * Avoids phone-style split panes and docked search popups so the soft keyboard and
 * Back button work cleanly without trapping focus.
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
            isEditing = true
            searchFieldFocusRequester.requestFocus()
            keyboardController?.show()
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

    Scaffold { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(
                    horizontal = dimensionResource(R.dimen.spacing_xlarge),
                    vertical = dimensionResource(R.dimen.spacing_medium)
                ),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small))
        ) {
            TvSearchBar(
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
                FilterHeader(
                    isAnonymous = isAnonymous,
                    isEnabled = results.loadState.refresh is LoadState.NotLoading,
                    onFilter = onFilter
                )

                TvSearchResultsArea(
                    results = results,
                    onAppClick = { app ->
                        onNavigateTo(Destination.AppDetails(app.packageName, app.appSource()))
                    }
                )
            } else if (suggestions.isEmpty() && !isEditing) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Placeholder(
                        painter = painterResource(R.drawable.ic_round_search),
                        message = stringResource(R.string.search_hint)
                    )
                }
            }
        }
    }
}

@Composable
private fun TvSearchBar(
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
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IconButton(
            modifier = Modifier.tvFocusable(
                shape = CircleShape,
                focusedScale = 1.1f,
                isAlreadyFocusable = true
            ),
            onClick = onBackClick
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.action_back)
            )
        }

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
                            if (query.isNotBlank()) {
                                onSearchClick()
                                true
                            } else {
                                false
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
            shape = RoundedCornerShape(16.dp),
            interactionSource = interactionSource,
            placeholder = {
                Text(
                    text = stringResource(R.string.search_hint),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_round_search),
                    contentDescription = null
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(
                        modifier = Modifier.tvFocusable(
                            shape = CircleShape,
                            focusedScale = 1.08f,
                            isAlreadyFocusable = true
                        ),
                        onClick = onClearClick
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_cancel),
                            contentDescription = stringResource(R.string.action_clear)
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearchClick() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                focusedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
            )
        )

        FilledTonalButton(
            modifier = Modifier.tvFocusable(
                shape = RoundedCornerShape(12.dp),
                focusedScale = 1.06f,
                isAlreadyFocusable = true
            ),
            enabled = query.isNotBlank(),
            onClick = onSearchClick
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_round_search),
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.action_search))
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
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        items(items = suggestions, key = { it.title }) { suggestion ->
            SuggestionChip(
                modifier = Modifier.tvFocusable(
                    shape = RoundedCornerShape(12.dp),
                    focusedScale = 1.05f,
                    isAlreadyFocusable = true
                ),
                onClick = { onSuggestionClick(suggestion.title) },
                icon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_search_suggestion),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                label = {
                    Text(
                        text = suggestion.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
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
                    columns = GridCells.Fixed(CorusTv.GridColumns),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(
                        count = results.itemCount,
                        key = { Uuid.random().toString() }
                    ) { index ->
                        results[index]?.let { app ->
                            AppListItem(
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
