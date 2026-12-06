/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.viewmodel.apps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.store.data.FDroidRepository
import com.aurora.store.data.model.FDroidApp
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class FDroidBrowseViewModel @Inject constructor(
    private val repository: FDroidRepository
) : ViewModel() {

    val apps: StateFlow<List<FDroidApp>> = combine(
        repository.enabled,
        repository.catalog
    ) { enabled, catalog ->
        if (enabled) catalog.apps else emptyList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.ensureLoaded()
                repository.refreshIfStale()
            }
        }
    }
}
