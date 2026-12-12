/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-FileCopyrightText: 2026 Aurora OSS (TV adaptation)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.tv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurora.extensions.requiresObbDir
import com.aurora.extensions.toast
import com.aurora.store.MainViewModel
import com.aurora.store.R
import com.aurora.store.compose.composable.InsufficientStorageDialog
import com.aurora.store.compose.composable.PermissionUpdateWarningDialog
import com.aurora.store.compose.composable.TrackerUpdateWarningDialog
import com.aurora.store.compose.composition.LocalNetworkStatus
import com.aurora.store.compose.navigation.Destination
import com.aurora.store.compose.ui.commons.NetworkScreen
import com.aurora.store.compose.ui.sheets.AppUpdateSheet
import com.aurora.store.compose.ui.updates.UpdatesScreen
import com.aurora.store.data.model.ExodusTracker
import com.aurora.store.data.model.NetworkStatus
import com.aurora.store.data.model.PermissionType
import com.aurora.store.data.model.StorageRequirement
import com.aurora.store.data.providers.PermissionProvider.Companion.isGranted
import com.aurora.store.data.room.update.Update
import com.aurora.store.util.AppStyle
import com.aurora.store.util.LocalAppStyle
import com.aurora.store.util.PackageUtil
import com.aurora.store.util.Preferences
import com.aurora.store.util.Preferences.PREFERENCE_UPDATES_WARN_PERMISSIONS
import com.aurora.store.util.Preferences.PREFERENCE_UPDATES_WARN_TRACKERS
import com.aurora.store.util.StorageUtil
import com.aurora.store.viewmodel.all.UpdatesViewModel
import com.aurora.store.viewmodel.commons.MoreViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Google Play TV-inspired main shell with top icon navigation (Search, Apps, Games, Account).
 */
@Composable
fun TvMainScreen(
    initialTab: Int = 0,
    mainViewModel: MainViewModel = hiltViewModel(),
    updatesViewModel: UpdatesViewModel = hiltViewModel(),
    moreViewModel: MoreViewModel = hiltViewModel(),
    onNavigateTo: (Destination) -> Unit = {}
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val networkStatus = LocalNetworkStatus.current
    val updates by mainViewModel.updateHelper.updates.collectAsStateWithLifecycle(
        initialValue = null
    )
    val updateCount = updates?.size ?: 0
    val downloads by updatesViewModel.downloadsList.collectAsStateWithLifecycle()
    val account by moreViewModel.accountPresentation.collectAsStateWithLifecycle()
    val gitHubAuthConfigured by moreViewModel.gitHubAuthConfigured.collectAsStateWithLifecycle()
    val appStyle = LocalAppStyle.current

    val accountLabel = if (account.isAnonymous) {
        stringResource(
            if (appStyle == AppStyle.JIO) {
                R.string.style_jio_anonymous_label
            } else {
                R.string.account_anonymous
            }
        )
    } else {
        account.displayName?.takeIf { it.isNotBlank() }
            ?: account.email.ifBlank { stringResource(R.string.account_google) }
    }
    val accountSubtitle = if (account.isAnonymous) {
        stringResource(R.string.manage_account)
    } else {
        account.email.ifBlank { stringResource(R.string.status_unavailable) }
    }

    val coroutineScope = rememberCoroutineScope()
    var selectedTab by rememberSaveable {
        mutableIntStateOf(initialTab.coerceIn(0, 4))
    }

    BackHandler(enabled = selectedTab > 0) {
        selectedTab = 0
    }

    var appUpdateTarget by remember { mutableStateOf<Update?>(null) }
    val warnPermissions = remember {
        Preferences.getBoolean(context, PREFERENCE_UPDATES_WARN_PERMISSIONS, false)
    }
    var trackerWarning by remember {
        mutableStateOf<Pair<Update, List<ExodusTracker>>?>(null)
    }
    var permissionWarning by remember { mutableStateOf<Update?>(null) }
    var storageWarning by remember { mutableStateOf<StorageRequirement?>(null) }
    val checkingJobs = remember { mutableStateMapOf<String, Job>() }

    LaunchedEffect(Unit) {
        updatesViewModel.storageWarning.collect {
            storageWarning = it
            checkingJobs.clear()
        }
    }

    LaunchedEffect(downloads) {
        checkingJobs.keys.toList().forEach { pkg ->
            if (downloads.any { it.packageName == pkg && !it.isFinished }) {
                checkingJobs.remove(pkg)
            }
        }
    }

    fun handleNavigation(destination: Destination) {
        when (destination) {
            is Destination.AppUpdate -> appUpdateTarget = destination.update
            else -> onNavigateTo(destination)
        }
    }

    fun performUpdate(update: Update) {
        if (update.fileList.requiresObbDir() &&
            !isGranted(context, PermissionType.STORAGE_MANAGER)
        ) {
            checkingJobs.remove(update.packageName)
            onNavigateTo(
                Destination.PermissionRationale(setOf(PermissionType.STORAGE_MANAGER))
            )
        } else {
            updatesViewModel.download(update)
        }
    }

    fun checkTrackersThenUpdate(update: Update) {
        if (!Preferences.getBoolean(context, PREFERENCE_UPDATES_WARN_TRACKERS, false)) {
            performUpdate(update)
            return
        }
        checkingJobs[update.packageName] = coroutineScope.launch {
            val installedVc = PackageUtil.getInstalledVersionCode(context, update.packageName)
            val trackers = updatesViewModel.getNewTrackers(update.packageName, installedVc)
            if (trackers.isEmpty()) {
                performUpdate(update)
            } else {
                trackerWarning = update to trackers
            }
        }
    }

    if (networkStatus == NetworkStatus.UNAVAILABLE) {
        NetworkScreen()
        return
    }

    val activePlayStoreTab = when (selectedTab) {
        1 -> PlayStoreTvTab.GAMES
        3 -> PlayStoreTvTab.ACCOUNT
        4 -> PlayStoreTvTab.FOSS
        else -> PlayStoreTvTab.APPS
    }

    val topBar: @Composable () -> Unit = {
        PlayStoreTopBar(
            activeTab = activePlayStoreTab,
            accountLabel = accountLabel,
            accountAvatarUrl = account.avatarUrl,
            accountIsAnonymous = account.isAnonymous,
            onSearchClick = { onNavigateTo(Destination.Search) },
            onAppsClick = { selectedTab = 0 },
            onGamesClick = { selectedTab = 1 },
            onFossClick = { selectedTab = 4 },
            onAccountClick = { selectedTab = 3 }
        )
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        when (selectedTab) {
            0 -> TvHomeDiscoverPage(
                header = topBar,
                onNavigateTo = ::handleNavigation,
                onOpenAppsTab = { selectedTab = 0 },
                onOpenGamesTab = { selectedTab = 1 }
            )

            1 -> TvAppsGamesScreen(
                pageType = 1,
                header = topBar,
                onNavigateTo = ::handleNavigation
            )

            2 -> UpdatesScreen(
                viewModel = updatesViewModel,
                header = topBar,
                onNavigateTo = ::handleNavigation,
                onRequestUpdate = { update ->
                    if (warnPermissions && update.newPermissions.isNotEmpty()) {
                        permissionWarning = update
                    } else {
                        checkTrackersThenUpdate(update)
                    }
                },
                onRequestUpdateAll = { selectedUpdates ->
                    val needsObb = selectedUpdates.any {
                        it.fileList.requiresObbDir()
                    }
                    if (needsObb &&
                        !isGranted(context, PermissionType.STORAGE_MANAGER)
                    ) {
                        onNavigateTo(
                            Destination.PermissionRationale(
                                setOf(PermissionType.STORAGE_MANAGER)
                            )
                        )
                    } else {
                        val (heldBack, toUpdate) = selectedUpdates.partition {
                            warnPermissions && it.newPermissions.isNotEmpty()
                        }
                        if (heldBack.isNotEmpty()) {
                            context.toast(
                                resources.getQuantityString(
                                    R.plurals.updates_skipped_new_permissions,
                                    heldBack.size,
                                    heldBack.size
                                )
                            )
                        }
                        updatesViewModel.downloadAll(toUpdate)
                    }
                },
                onCancelUpdate = { packageName ->
                    if (downloads.any {
                            it.packageName == packageName && !it.isFinished
                        }
                    ) {
                        checkingJobs.remove(packageName)
                        updatesViewModel.cancelDownload(packageName)
                    } else {
                        checkingJobs.remove(packageName)?.cancel()
                    }
                },
                onCancelAll = { updatesViewModel.cancelAll() },
                checkingPackages = checkingJobs.keys
            )

            3 -> TvAccountHubScreen(
                accountLabel = accountLabel,
                accountSubtitle = accountSubtitle,
                accountAvatarUrl = account.avatarUrl,
                accountIsAnonymous = account.isAnonymous,
                updateCount = updateCount,
                activeDownloadCount = downloads.count { !it.isFinished },
                gitHubAuthConfigured = gitHubAuthConfigured,
                gitHubMaskedToken = if (gitHubAuthConfigured) moreViewModel.gitHubMaskedToken() else "",
                header = topBar,
                onOpenUpdates = { selectedTab = 2 },
                onVerifyAndSaveGitHubKey = moreViewModel::verifyAndSaveGitHubKey,
                onClearGitHubKey = moreViewModel::clearGitHubKey,
                onNavigateTo = ::handleNavigation
            )

            4 -> TvFossScreen(
                header = topBar,
                onNavigateTo = ::handleNavigation
            )
        }
    }

    appUpdateTarget?.let { app ->
        AppUpdateSheet(
            update = app,
            onDismiss = { appUpdateTarget = null },
            onNavigateTo = { destination ->
                appUpdateTarget = null
                onNavigateTo(destination)
            }
        )
    }

    permissionWarning?.let { update ->
        PermissionUpdateWarningDialog(
            permissions = update.newPermissions,
            onConfirm = {
                permissionWarning = null
                checkTrackersThenUpdate(update)
            },
            onDismiss = { permissionWarning = null }
        )
    }

    trackerWarning?.let { (update, trackers) ->
        TrackerUpdateWarningDialog(
            trackers = trackers,
            onConfirm = {
                val pending = update
                trackerWarning = null
                performUpdate(pending)
            },
            onDismiss = {
                trackerWarning = null
                checkingJobs.remove(update.packageName)
            }
        )
    }

    storageWarning?.let { requirement ->
        InsufficientStorageDialog(
            requirement = requirement,
            onFreeUpSpace = {
                storageWarning = null
                StorageUtil.openFreeUpSpace(context)
            },
            onDismiss = { storageWarning = null }
        )
    }
}
