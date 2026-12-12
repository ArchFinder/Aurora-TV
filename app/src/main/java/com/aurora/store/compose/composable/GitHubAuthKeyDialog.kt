/*
 * SPDX-FileCopyrightText: 2026 Aurora TV Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.composable

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.aurora.store.R
import com.aurora.store.data.GitHubTokenVerificationResult
import kotlinx.coroutines.launch

/**
 * Shared dialog to verify, save, or remove a GitHub Personal Access Token
 * used to bypass unauthenticated GitHub API rate limits (60 -> 5,000 req/hr).
 */
@Composable
fun GitHubAuthKeyDialog(
    hasExistingToken: Boolean,
    maskedToken: String,
    onDismiss: () -> Unit,
    onVerifyAndSave: suspend (String) -> GitHubTokenVerificationResult,
    onClear: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tokenInput by remember { mutableStateOf("") }
    var isVerifying by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isVerifying) onDismiss() },
        title = { Text(text = stringResource(R.string.title_github_auth_key)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.github_auth_key_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (hasExistingToken && maskedToken.isNotBlank()) {
                    Text(
                        text = stringResource(R.string.github_auth_key_configured, maskedToken),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = {
                        tokenInput = it
                        errorText = null
                    },
                    enabled = !isVerifying,
                    singleLine = true,
                    placeholder = { Text(text = stringResource(R.string.github_auth_key_hint)) },
                    visualTransformation = PasswordVisualTransformation(),
                    isError = errorText != null,
                    modifier = Modifier.fillMaxWidth()
                )

                errorText?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hasExistingToken) {
                    TextButton(
                        enabled = !isVerifying,
                        onClick = {
                            onClear()
                            Toast.makeText(
                                context,
                                context.getString(R.string.github_auth_key_cleared),
                                Toast.LENGTH_SHORT
                            ).show()
                            onDismiss()
                        }
                    ) {
                        Text(text = stringResource(R.string.github_auth_key_clear))
                    }
                }
                TextButton(
                    enabled = !isVerifying && tokenInput.isNotBlank(),
                    onClick = {
                        isVerifying = true
                        errorText = null
                        scope.launch {
                            val result = onVerifyAndSave(tokenInput)
                            isVerifying = false
                            if (result.valid) {
                                val summary = buildString {
                                    if (result.username.isNotBlank()) {
                                        append("@")
                                        append(result.username)
                                    }
                                    if (result.rateLimitRemaining >= 0 && result.rateLimitTotal > 0) {
                                        if (isNotEmpty()) append(" • ")
                                        append("${result.rateLimitRemaining}/${result.rateLimitTotal}")
                                    }
                                    if (isEmpty()) append("OK")
                                }
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.github_auth_key_verified, summary),
                                    Toast.LENGTH_LONG
                                ).show()
                                onDismiss()
                            } else {
                                errorText = result.errorMessage.ifBlank {
                                    context.getString(R.string.github_auth_key_invalid)
                                }
                            }
                        }
                    }
                ) {
                    Text(text = stringResource(R.string.github_auth_key_verify_save))
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !isVerifying, onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel))
            }
        }
    )
}
