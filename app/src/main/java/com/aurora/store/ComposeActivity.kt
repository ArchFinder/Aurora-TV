/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store

import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.IntentCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.aurora.Constants
import com.aurora.extensions.getPackageName
import com.aurora.extensions.toast
import com.aurora.store.R
import com.aurora.store.compose.composition.LocalNetworkStatus
import com.aurora.store.compose.composition.LocalUI
import com.aurora.store.compose.composition.UI
import com.aurora.store.compose.navigation.NavDisplay
import com.aurora.store.compose.navigation.Screen
import com.aurora.store.compose.theme.AuroraTheme
import com.aurora.store.compose.ui.lock.AppLockScreen
import com.aurora.store.data.AppLockManager
import com.aurora.store.data.helper.ShizukuSetupHelper
import com.aurora.store.data.installer.AppInstaller
import com.aurora.store.data.model.NetworkStatus
import com.aurora.store.data.providers.NetworkProvider
import com.aurora.store.data.receiver.MigrationReceiver
import com.aurora.store.util.AppLockAuthenticator
import com.aurora.store.util.AppStyleManager
import com.aurora.store.util.FlavouredUtil
import com.aurora.store.util.PackageUtil
import com.aurora.store.util.Preferences
import com.aurora.store.util.save
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

@AndroidEntryPoint
class ComposeActivity : FragmentActivity() {

    @Inject lateinit var networkProvider: NetworkProvider

    @Inject lateinit var appLockManager: AppLockManager

    private var awaitingShizukuSetupGrant = false
    private var shizukuListenersRegistered = false

    private val shizukuBinderListener = Shizuku.OnBinderReceivedListener {
        handleFirstLaunchShizukuBinder()
    }

    private val shizukuPermissionListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode != SHIZUKU_FIRST_LAUNCH_REQUEST_CODE) return@OnRequestPermissionResultListener
            awaitingShizukuSetupGrant = false
            ShizukuSetupHelper.markHandled(this)
            if (grantResult == PackageManager.PERMISSION_GRANTED || AppInstaller.hasShizukuPerm(this)) {
                applyShizukuSetupAsync()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        MigrationReceiver.runMigrationsIfRequired(this)
        initDefaultPreferencesIfNeeded()
        AppStyleManager.syncLauncherAlias(this)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setupShizukuOnFirstLaunchIfNeeded()

        intent.setExtrasClassLoader(Screen::class.java.classLoader)

        val startDestination = resolveStartDestination()

        val localUI = when {
            PackageUtil.isTv(this) -> UI.TV
            else -> UI.DEFAULT
        }

        setContent {
            val networkStatus by networkProvider.status.collectAsStateWithLifecycle(
                initialValue = NetworkStatus.AVAILABLE
            )
            AuroraTheme {
                var lockState by remember {
                    mutableStateOf(
                        if (appLockManager.shouldLock(this@ComposeActivity)) {
                            LockState.AUTHENTICATING
                        } else {
                            LockState.UNLOCKED
                        }
                    )
                }

                // Keep FLAG_SECURE on until unlocked; auto-prompt while authenticating
                LaunchedEffect(lockState) {
                    when (lockState) {
                        LockState.AUTHENTICATING -> {
                            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                            promptUnlock(
                                onSuccess = { lockState = LockState.UNLOCKED },
                                onError = { lockState = LockState.LOCKED }
                            )
                        }

                        LockState.LOCKED -> window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        LockState.UNLOCKED ->
                            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }

                // Re-lock when returning from the background past the grace timeout
                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_STOP -> appLockManager.onBackgrounded()
                            Lifecycle.Event.ON_START ->
                                if (lockState == LockState.UNLOCKED &&
                                    appLockManager.shouldLock(this@ComposeActivity)
                                ) {
                                    lockState = LockState.AUTHENTICATING
                                }

                            else -> {}
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                when (lockState) {
                    LockState.UNLOCKED -> CompositionLocalProvider(
                        LocalUI provides localUI,
                        LocalNetworkStatus provides networkStatus
                    ) {
                        NavDisplay(startDestination = startDestination)
                    }

                    // Plain surface behind the prompt so dismissing it doesn't flash the lock card
                    LockState.AUTHENTICATING -> Surface(modifier = Modifier.fillMaxSize()) {}

                    LockState.LOCKED -> AppLockScreen(
                        onUnlock = { lockState = LockState.AUTHENTICATING }
                    )
                }
            }
        }
    }

    private fun promptUnlock(onSuccess: () -> Unit, onError: () -> Unit) {
        AppLockAuthenticator.authenticate(
            activity = this,
            title = getString(R.string.app_lock_prompt_title),
            subtitle = getString(R.string.app_lock_prompt_subtitle),
            onSuccess = {
                appLockManager.markUnlocked()
                onSuccess()
            },
            onError = { onError() }
        )
    }

    private fun initDefaultPreferencesIfNeeded() {
        val dispensers = Preferences.getStringSet(this, Preferences.PREFERENCE_DISPENSER_URLS)
        if (dispensers.isEmpty()) {
            save(Preferences.PREFERENCE_FILTER_AURORA_ONLY, false)
            save(Preferences.PREFERENCE_FILTER_FDROID, true)
            save(
                Preferences.PREFERENCE_DISPENSER_URLS,
                FlavouredUtil.defaultDispensers.ifEmpty { setOf(Constants.URL_DISPENSER) }
            )
            save(Preferences.PREFERENCE_VENDING_VERSION, 0)
            save(Preferences.PREFERENCE_THEME_STYLE, 0)
            save(Preferences.PREFERENCE_APP_STYLE, AppStyleManager.defaultStyle().id)
            save(Preferences.PREFERENCE_DEFAULT_SELECTED_TAB, 0)
            save(Preferences.PREFERENCE_FOR_YOU, true)
            save(Preferences.PREFERENCE_AUTO_DELETE, true)
            save(Preferences.PREFERENCE_INSTALLER_ID, 0)
            save(Preferences.PREFERENCE_UPDATES_EXTENDED, false)
        }
    }

    private fun resolveStartDestination(): Screen {
        // Parcel-based navigation (e.g. from NotificationUtil or DeepLinkConfirmActivity, which
        // owns the external ACTION_VIEW market:// and play.google.com deep links)
        IntentCompat.getParcelableExtra(intent, Screen.PARCEL_KEY, Screen::class.java)
            ?.let { return it }

        // SEND / SHOW_APP_INFO — getPackageName() handles both
        intent.getPackageName()?.let { return Screen.AppDetails(it) }

        return defaultStart()
    }

    private fun defaultStart(): Screen = when {
        PackageUtil.isTv(this) -> {
            save(Preferences.PREFERENCE_INTRO, true)
            Screen.Splash()
        }
        !Preferences.getBoolean(this, Preferences.PREFERENCE_INTRO) -> Screen.Onboarding
        else -> Screen.Splash()
    }

    override fun onResume() {
        super.onResume()
        if (awaitingShizukuSetupGrant && AppInstaller.hasShizukuPerm(this)) {
            awaitingShizukuSetupGrant = false
            ShizukuSetupHelper.markHandled(this)
            applyShizukuSetupAsync()
        }
    }

    override fun onDestroy() {
        if (shizukuListenersRegistered) {
            Shizuku.removeBinderReceivedListener(shizukuBinderListener)
            Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
            shizukuListenersRegistered = false
        }
        super.onDestroy()
    }

    private fun setupShizukuOnFirstLaunchIfNeeded() {
        if (!ShizukuSetupHelper.needsFirstLaunchSetup(this)) return
        if (!AppInstaller.hasShizukuOrSui(this)) {
            ShizukuSetupHelper.markHandled(this)
            return
        }
        if (!shizukuListenersRegistered) {
            Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
            Shizuku.addBinderReceivedListenerSticky(shizukuBinderListener)
            shizukuListenersRegistered = true
        }
    }

    private fun handleFirstLaunchShizukuBinder() {
        if (!ShizukuSetupHelper.needsFirstLaunchSetup(this)) return
        if (AppInstaller.hasShizukuPerm(this)) {
            applyShizukuSetupAsync()
        } else if (!awaitingShizukuSetupGrant && Shizuku.pingBinder()) {
            awaitingShizukuSetupGrant = true
            runCatching { Shizuku.requestPermission(SHIZUKU_FIRST_LAUNCH_REQUEST_CODE) }
                .onFailure { awaitingShizukuSetupGrant = false }
        }
    }

    private fun applyShizukuSetupAsync() {
        lifecycleScope.launch(Dispatchers.IO) {
            val applied = ShizukuSetupHelper.applyShizukuSetup(applicationContext)
            if (applied) {
                withContext(Dispatchers.Main) {
                    toast(R.string.shizuku_setup_complete)
                }
            }
        }
    }

    private enum class LockState { AUTHENTICATING, LOCKED, UNLOCKED }

    private companion object {
        const val SHIZUKU_FIRST_LAUNCH_REQUEST_CODE = 9001
    }
}
