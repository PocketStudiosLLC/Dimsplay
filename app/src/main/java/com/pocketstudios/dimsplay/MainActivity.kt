package com.pocketstudios.dimsplay

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.core.net.toUri
import com.pocketstudios.dimsplay.ads.Ads
import com.pocketstudios.dimsplay.data.DimPrefs
import com.pocketstudios.dimsplay.data.DimState
import com.pocketstudios.dimsplay.service.DimController
import com.pocketstudios.dimsplay.service.NotificationHelper
import com.pocketstudios.dimsplay.ui.AdBanner
import com.pocketstudios.dimsplay.ui.DimColors
import com.pocketstudios.dimsplay.ui.DimScreen
import com.pocketstudios.dimsplay.ui.DimsplayTheme
import com.pocketstudios.dimsplay.ui.AboutActions
import com.pocketstudios.dimsplay.ui.Disclosure
import com.pocketstudios.dimsplay.ui.DisclosureDialog
import com.pocketstudios.dimsplay.ui.SettingsScreen
import androidx.compose.ui.graphics.Color

class MainActivity : ComponentActivity() {
    private var canDrawOverlays by mutableStateOf(false)
    private var startWhenPermitted = false
    private var askedForNotifications = false
    private var enableExtraDarkWhenAvailable = false
    private var showSettings by mutableStateOf(false)
    private var disclosure by mutableStateOf<Disclosure?>(null)
    private var accent by mutableStateOf(Color.Unspecified)

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            // The foreground notification posted before the grant was hidden; post it again.
            if (granted && DimState.running.value) NotificationHelper(this).update(DimState.level.value, DimState.filter.value, DimState.filterStrength.value)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        val bars = SystemBarStyle.dark(DimColors.Bg.toArgb())
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        super.onCreate(savedInstanceState)
        canDrawOverlays = Settings.canDrawOverlays(this)
        showSettings = savedInstanceState?.getBoolean(STATE_SETTINGS) ?: false
        applyAccent(DimPrefs(this).accent)
        // GDPR / U.S. state consent first; the ads SDK and banner start only once it allows ads.
        if (savedInstanceState == null) Ads.gatherConsent(this)
        setContent {
            val level by DimState.level.collectAsState()
            val running by DimState.running.collectAsState()
            val filter by DimState.filter.collectAsState()
            val filterStrength by DimState.filterStrength.collectAsState()
            val extraDark by DimState.extraDark.collectAsState()
            val extraDarkAvailable by DimState.extraDarkAvailable.collectAsState()
            val adsReady by Ads.ready.collectAsState()
            val privacyOptionsRequired by Ads.privacyOptionsRequired.collectAsState()
            DimsplayTheme {
                // The banner sits below the screen, so it takes the bottom inset instead of DimScreen.
                Column(Modifier.fillMaxSize().background(DimColors.Bg)) {
                    BackHandler(enabled = showSettings) { showSettings = false }
                    if (showSettings) {
                        SettingsScreen(
                            accent = accent,
                            onAccentChange = { value ->
                                DimPrefs(this@MainActivity).accent = value.toArgb()
                                applyAccent(value.toArgb())
                            },
                            about = AboutActions(
                                version = versionName(),
                                showPrivacyOptions = privacyOptionsRequired,
                                onPrivacyPolicy = { open(Intent(Intent.ACTION_VIEW, getString(R.string.privacy_policy_url).toUri())) },
                                onPrivacyOptions = { Ads.showPrivacyOptions(this@MainActivity) },
                                onContact = ::contactSupport,
                            ),
                            onBack = { showSettings = false },
                            modifier = Modifier
                                .weight(1f)
                                .consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
                        )
                    } else DimScreen(
                        level = level,
                        dimming = running,
                        extraDark = extraDark,
                        extraDarkAvailable = extraDarkAvailable,
                        filter = filter,
                        filterStrength = filterStrength,
                        showPermissionBanner = !canDrawOverlays,
                        onLevelChange = { value ->
                            DimController.setLevel(value)
                            syncOverlay()
                        },
                        onLevelChangeFinished = { DimController.saveLevel(this@MainActivity) },
                        onExtraDarkChange = ::setExtraDark,
                        onFilterChange = { value ->
                            DimController.setFilter(this@MainActivity, value)
                            syncOverlay()
                        },
                        onFilterStrengthChange = { value ->
                            DimController.setFilterStrength(value)
                            syncOverlay()
                        },
                        onFilterStrengthChangeFinished = { DimController.saveFilterStrength(this@MainActivity) },
                        onGrantPermission = ::requestOverlayPermission,
                        onOpenSettings = { showSettings = true },
                        modifier = Modifier
                            .weight(1f)
                            .consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
                    )
                    disclosure?.let { shown ->
                        DisclosureDialog(
                            shown,
                            onConfirm = {
                                disclosure = null
                                onDisclosureAccepted(shown)
                            },
                            onDismiss = { disclosure = null },
                        )
                    }
                    // The screens above leave the bottom inset to the banner.
                    AdBanner(
                        ready = adsReady,
                        modifier = Modifier.windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                        ),
                    )
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_SETTINGS, showSettings)
    }

    private fun applyAccent(argb: Int) {
        accent = Color(argb)
        DimColors.Accent = accent
    }

    override fun onResume() {
        super.onResume()
        canDrawOverlays = Settings.canDrawOverlays(this)
        if (!canDrawOverlays) {
            // Covers the permission being revoked while dimming was on.
            DimController.stop(this)
        } else if (startWhenPermitted) {
            startDimming()
        }
        startWhenPermitted = false

        if (enableExtraDarkWhenAvailable && DimState.extraDarkAvailable.value) setExtraDark(true)
        enableExtraDarkWhenAvailable = false
    }

    private fun startDimming() {
        if (!Settings.canDrawOverlays(this)) {
            startWhenPermitted = true
            requestOverlayPermission()
            return
        }
        DimController.start(this)
        // Dimming works without notifications, so this is asked once and never blocks it.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !askedForNotifications &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askedForNotifications = true
            disclosure = Disclosure.NOTIFICATIONS
        }
    }

    /**
     * There is no on/off switch: any control change starts the overlay, and it stops once the
     * settings draw nothing (dim 0%, no filter, no Extra dark).
     */
    private fun syncOverlay() {
        val running = DimState.running.value
        if (DimState.hasEffect && !running) {
            startDimming()
        } else if (!DimState.hasEffect && running) {
            DimController.stop(this)
        }
    }

    private fun setExtraDark(enabled: Boolean) {
        if (enabled && !DimState.extraDarkAvailable.value) {
            // Play requires this disclosure, and the user's agreement, before the service is enabled.
            disclosure = Disclosure.EXTRA_DARK
            return
        }
        DimController.setExtraDark(this, enabled)
        syncOverlay()
    }

    /** The user agreed to [shown]; continue to the system prompt or settings page it explained. */
    private fun onDisclosureAccepted(shown: Disclosure) {
        when (shown) {
            Disclosure.EXTRA_DARK -> {
                // The switch turns on once the accessibility service connects (checked in onResume).
                enableExtraDarkWhenAvailable = true
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
            Disclosure.NOTIFICATIONS -> notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun contactSupport() {
        val email = getString(R.string.support_email)
        open(
            Intent(Intent.ACTION_SENDTO, "mailto:".toUri())
                .putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
                .putExtra(Intent.EXTRA_SUBJECT, "Dimsplay ${versionName()}"),
        )
    }

    private fun open(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_app_to_open, Toast.LENGTH_SHORT).show()
        }
    }

    private fun versionName(): String = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()

    private fun requestOverlayPermission() {
        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:$packageName".toUri()))
    }

    private companion object {
        const val STATE_SETTINGS = "settings"
    }
}
