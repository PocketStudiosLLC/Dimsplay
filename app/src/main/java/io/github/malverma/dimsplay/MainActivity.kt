package io.github.malverma.dimsplay

import android.Manifest
import android.content.Intent
import android.content.pm.ApplicationInfo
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.windowInsetsBottomHeight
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
import io.github.malverma.dimsplay.ads.Ads
import io.github.malverma.dimsplay.data.DEFAULT_ACCENT
import io.github.malverma.dimsplay.data.DimPrefs
import io.github.malverma.dimsplay.data.FREE_ACCENTS
import io.github.malverma.dimsplay.data.DimState
import io.github.malverma.dimsplay.service.DimController
import io.github.malverma.dimsplay.service.NotificationHelper
import io.github.malverma.dimsplay.ui.AdBanner
import io.github.malverma.dimsplay.ui.DimColors
import io.github.malverma.dimsplay.ui.DimScreen
import io.github.malverma.dimsplay.ui.DimsplayTheme
import io.github.malverma.dimsplay.ui.SettingsScreen
import androidx.compose.ui.graphics.Color

class MainActivity : ComponentActivity() {
    private var canDrawOverlays by mutableStateOf(false)
    private var startWhenPermitted = false
    private var askedForNotifications = false
    private var enableExtraDarkWhenAvailable = false
    private var showSettings by mutableStateOf(false)
    private var supporter by mutableStateOf(false)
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
        supporter = DimPrefs(this).supporter
        applyAccent(DimPrefs(this).accent)
        setContent {
            val level by DimState.level.collectAsState()
            val running by DimState.running.collectAsState()
            val filter by DimState.filter.collectAsState()
            val filterStrength by DimState.filterStrength.collectAsState()
            val extraDark by DimState.extraDark.collectAsState()
            val extraDarkAvailable by DimState.extraDarkAvailable.collectAsState()
            val adsReady by Ads.ready.collectAsState()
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
                            supporter = supporter,
                            onSupport = ::support,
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
                    // Supporters see no banner; the screens above leave the bottom inset to this slot.
                    if (supporter) {
                        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing))
                    } else {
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
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_SETTINGS, showSettings)
    }

    /**
     * The $0.99 "Support the project" purchase. Billing is not set up yet, so release builds only
     * say so. Debug builds toggle the supporter state instead, to try the unlocked app.
     */
    private fun support() {
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0) {
            Toast.makeText(this, R.string.support_unavailable, Toast.LENGTH_SHORT).show()
            return
        }
        supporter = !supporter
        DimPrefs(this).supporter = supporter
        applyAccent(DimPrefs(this).accent)
        Toast.makeText(this, if (supporter) R.string.support_debug_on else R.string.support_debug_off, Toast.LENGTH_SHORT).show()
    }

    /** Shows [argb], or the default accent when it is a custom color this install has not unlocked. */
    private fun applyAccent(argb: Int) {
        accent = Color(if (supporter || argb in FREE_ACCENTS) argb else DEFAULT_ACCENT)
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
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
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
            // The switch turns on once the accessibility service connects (checked in onResume).
            enableExtraDarkWhenAvailable = true
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            return
        }
        DimController.setExtraDark(this, enabled)
        syncOverlay()
    }

    private fun requestOverlayPermission() {
        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:$packageName".toUri()))
    }

    private companion object {
        const val STATE_SETTINGS = "settings"
    }
}
