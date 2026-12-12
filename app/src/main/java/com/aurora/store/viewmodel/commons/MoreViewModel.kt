/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.viewmodel.commons

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurora.store.data.AccountRepository
import com.aurora.store.data.GitHubRepository
import com.aurora.store.data.GitHubTokenVerificationResult
import com.aurora.store.data.providers.AuthProvider
import com.aurora.store.data.room.account.Account
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class MoreViewModel @Inject constructor(
    val authProvider: AuthProvider,
    accountRepository: AccountRepository,
    private val gitHubRepository: GitHubRepository
) : ViewModel() {

    val gitHubAuthConfigured = gitHubRepository.hasAuthToken

    fun gitHubMaskedToken(): String = gitHubRepository.getMaskedAuthToken()

    suspend fun verifyAndSaveGitHubKey(token: String): GitHubTokenVerificationResult =
        gitHubRepository.verifyAndSaveAuthToken(token)

    fun clearGitHubKey() {
        gitHubRepository.clearAuthToken()
    }

    data class AccountPresentation(
        val isAnonymous: Boolean,
        val displayName: String?,
        val email: String,
        val avatarUrl: String?
    )

    val accountPresentation = accountRepository.defaultAccount
        .map { account -> account.toPresentation() }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            AccountPresentation(
                isAnonymous = authProvider.isAnonymous,
                displayName = null,
                email = authProvider.authData?.email.orEmpty(),
                avatarUrl = null
            )
        )

    private fun Account?.toPresentation(): AccountPresentation {
        if (this == null) {
            return AccountPresentation(
                isAnonymous = authProvider.isAnonymous,
                displayName = null,
                email = authProvider.authData?.email.orEmpty(),
                avatarUrl = null
            )
        }
        return AccountPresentation(
            isAnonymous = isAnonymous,
            displayName = displayName?.takeIf { it.isNotBlank() },
            email = email,
            avatarUrl = profilePicUrl?.takeIf { it.isNotBlank() }
        )
    }
}
