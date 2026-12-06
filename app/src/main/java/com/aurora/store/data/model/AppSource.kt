/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.model

import com.aurora.gplayapi.model.App

enum class AppSource {
    PLAY,
    FDROID,
    GITHUB
}

fun App.appSource(): AppSource = when {
    categoryName.startsWith(FDroidDefaults.SOURCE_LABEL, ignoreCase = true) -> AppSource.FDROID
    categoryName.startsWith(GitHubDefaults.SOURCE_LABEL, ignoreCase = true) -> AppSource.GITHUB
    else -> AppSource.PLAY
}
