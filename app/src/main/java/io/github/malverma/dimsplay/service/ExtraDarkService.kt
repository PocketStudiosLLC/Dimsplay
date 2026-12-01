package io.github.malverma.dimsplay.service

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import android.view.accessibility.AccessibilityEvent
import io.github.malverma.dimsplay.data.DimState
import io.github.malverma.dimsplay.data.EXTRA_DARK_ALPHA
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Draws the Extra dark layer. Accessibility overlays are trusted, so unlike the dim overlay this
 * one may go past the 0.8 opacity limit without blocking touches. It reads nothing on screen and
 * handles no events; it only draws a black layer while dimming runs with Extra dark on.
 */
class ExtraDarkService : AccessibilityService() {
    private val scope = MainScope()
    private var view: View? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        DimState.setExtraDarkAvailable(true)
        scope.launch {
            combine(DimState.running, DimState.extraDark) { running, extraDark -> running && extraDark }
                .distinctUntilChanged()
                .collect { if (it) show() else hide() }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        hide()
        scope.cancel()
        DimState.setExtraDarkAvailable(false)
        super.onDestroy()
    }

    private fun show() {
        if (view != null) return
        val params = LayoutParams(
            LayoutParams.MATCH_PARENT,
            LayoutParams.MATCH_PARENT,
            LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            LayoutParams.FLAG_NOT_TOUCHABLE or
                LayoutParams.FLAG_NOT_FOCUSABLE or
                LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            title = "Dimsplay extra dark"
            alpha = EXTRA_DARK_ALPHA
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                fitInsetsTypes = 0
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        val overlay = View(this).apply { setBackgroundColor(Color.BLACK) }
        try {
            getSystemService(WindowManager::class.java).addView(overlay, params)
            view = overlay
        } catch (e: RuntimeException) {
            // Nothing to clean up; the dim overlay keeps working without the extra layer.
        }
    }

    private fun hide() {
        val overlay = view ?: return
        view = null
        try {
            getSystemService(WindowManager::class.java).removeView(overlay)
        } catch (e: RuntimeException) {
            // Already gone.
        }
    }
}
