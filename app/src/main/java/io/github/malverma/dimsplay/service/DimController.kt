package io.github.malverma.dimsplay.service

import android.content.Context
import androidx.core.content.ContextCompat
import io.github.malverma.dimsplay.data.DimPrefs
import io.github.malverma.dimsplay.data.DimState
import io.github.malverma.dimsplay.data.ScreenFilter

/** Entry points the UI uses to drive dimming. */
object DimController {
    fun start(context: Context) {
        // Flip the state right away so the switch responds instantly and repeated slider events
        // don't send repeated starts. The service resets it if the overlay can't be shown.
        DimState.setRunning(true)
        ContextCompat.startForegroundService(context, DimService.intent(context, DimService.ACTION_START))
    }

    fun stop(context: Context) {
        if (DimState.running.value) context.startService(DimService.intent(context, DimService.ACTION_STOP))
    }

    /** Applies live; the running service follows [DimState.level]. Call [saveLevel] when settled. */
    fun setLevel(level: Int) = DimState.setLevel(level)

    fun saveLevel(context: Context) {
        DimPrefs(context).level = DimState.level.value
    }

    fun setFilter(context: Context, filter: ScreenFilter) {
        DimPrefs(context).filter = filter
        DimState.setFilter(filter)
    }

    /** Applies live, like [setLevel]. Call [saveFilterStrength] when settled. */
    fun setFilterStrength(strength: Int) = DimState.setFilterStrength(strength)

    fun saveFilterStrength(context: Context) {
        DimPrefs(context).filterStrength = DimState.filterStrength.value
    }

    fun setExtraDark(context: Context, enabled: Boolean) {
        DimPrefs(context).extraDark = enabled
        DimState.setExtraDark(enabled)
    }
}
