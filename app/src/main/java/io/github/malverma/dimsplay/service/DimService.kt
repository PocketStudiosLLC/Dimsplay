package io.github.malverma.dimsplay.service

import android.app.AppOpsManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import androidx.core.content.ContextCompat
import io.github.malverma.dimsplay.data.DimPrefs
import io.github.malverma.dimsplay.data.DimState
import io.github.malverma.dimsplay.data.OverlayLook
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** Foreground service that owns the dim and color filter overlay. */
class DimService : Service() {
    private val scope = MainScope()
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var prefs: DimPrefs
    private lateinit var overlay: OverlayController
    private lateinit var notifications: NotificationHelper
    private var collector: Job? = null
    private var dimming = false

    // The system drops notification updates posted faster than a few per second, so slider
    // drags only refresh the notification once the value settles.
    private val refreshNotification = Runnable { notifications.update(DimState.level.value, DimState.filter.value, DimState.filterStrength.value) }

    // Notices the user revoking a permission in system settings while dimming runs in the background.
    private val permissionListener = AppOpsManager.OnOpChangedListener { _, _ ->
        handler.post(::checkPermissions)
    }

    // Safety net: dimming never survives a power-off, so the phone always boots at normal brightness.
    private val shutdownReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SHUTDOWN) stop()
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = DimPrefs(this)
        overlay = OverlayController(this)
        notifications = NotificationHelper(this).apply { createChannel() }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> start()
            ACTION_STOP -> stop()
            ACTION_SET_LEVEL -> set(intent.getIntExtra(EXTRA_VALUE, 0)) {
                DimState.setLevel(it)
                prefs.level = it
            }
            ACTION_SET_FILTER_STRENGTH -> set(intent.getIntExtra(EXTRA_VALUE, 0)) {
                DimState.setFilterStrength(it)
                prefs.filterStrength = it
            }
            else -> if (!dimming) stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        teardown()
        scope.cancel()
        super.onDestroy()
    }

    private fun start() {
        // startForeground must be called after every startForegroundService, even if we bail out.
        val notification = notifications.build(DimState.level.value, DimState.filter.value, DimState.filterStrength.value)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NotificationHelper.NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NotificationHelper.NOTIFICATION_ID, notification)
        }
        if (dimming) return
        if (!overlay.show(DimState.look)) {
            stop()
            return
        }
        dimming = true
        DimState.setRunning(true)
        // Not exported: only the system sends ACTION_SHUTDOWN.
        ContextCompat.registerReceiver(this, shutdownReceiver, IntentFilter(Intent.ACTION_SHUTDOWN), ContextCompat.RECEIVER_NOT_EXPORTED)
        getSystemService(AppOpsManager::class.java)
            .startWatchingMode(AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW, packageName, permissionListener)
        collector = scope.launch {
            combine(DimState.level, DimState.filter, DimState.filterStrength) { _, _, _ -> DimState.look }
                .distinctUntilChanged()
                .collect(::onLook)
        }
    }

    /** Applies a value tapped in the notification. */
    private inline fun set(value: Int, apply: (Int) -> Unit) {
        if (!dimming) {
            stopSelf()
            return
        }
        apply(value)
    }

    private fun onLook(look: OverlayLook) {
        if (!overlay.update(look)) {
            // The overlay window is gone, most likely because the permission was revoked.
            stop()
            return
        }
        handler.removeCallbacks(refreshNotification)
        handler.postDelayed(refreshNotification, NOTIFICATION_REFRESH_DELAY_MS)
    }

    private fun checkPermissions() {
        if (!dimming) return
        if (!Settings.canDrawOverlays(this)) stop()
    }

    private fun stop() {
        teardown()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun teardown() {
        handler.removeCallbacks(refreshNotification)
        collector?.cancel()
        collector = null
        if (dimming) {
            getSystemService(AppOpsManager::class.java).stopWatchingMode(permissionListener)
            unregisterReceiver(shutdownReceiver)
            overlay.hide()
            dimming = false
        }
        DimState.setRunning(false)
    }

    companion object {
        const val ACTION_START = "io.github.malverma.dimsplay.action.START"
        const val ACTION_STOP = "io.github.malverma.dimsplay.action.STOP"
        const val ACTION_SET_LEVEL = "io.github.malverma.dimsplay.action.SET_LEVEL"
        const val ACTION_SET_FILTER_STRENGTH = "io.github.malverma.dimsplay.action.SET_FILTER_STRENGTH"
        private const val EXTRA_VALUE = "value"
        private const val NOTIFICATION_REFRESH_DELAY_MS = 300L

        fun intent(context: Context, action: String, value: Int = 0): Intent =
            Intent(context, DimService::class.java)
                .setAction(action)
                .putExtra(EXTRA_VALUE, value)
    }
}
