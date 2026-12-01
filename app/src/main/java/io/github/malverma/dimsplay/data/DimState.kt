package io.github.malverma.dimsplay.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-process state shared by the UI and [io.github.malverma.dimsplay.service.DimService], so the
 * slider follows level changes made from the notification and the overlay follows the controls.
 */
object DimState {
    private val _level = MutableStateFlow(DEFAULT_LEVEL)
    val level: StateFlow<Int> = _level.asStateFlow()

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    private val _filter = MutableStateFlow(ScreenFilter.OFF)
    val filter: StateFlow<ScreenFilter> = _filter.asStateFlow()

    private val _filterStrength = MutableStateFlow(DEFAULT_FILTER_STRENGTH)
    val filterStrength: StateFlow<Int> = _filterStrength.asStateFlow()

    private val _extraDark = MutableStateFlow(false)

    /** The user's Extra dark setting; it only draws while [extraDarkAvailable] is true. */
    val extraDark: StateFlow<Boolean> = _extraDark.asStateFlow()

    private val _extraDarkAvailable = MutableStateFlow(false)

    /** True while Dimsplay's accessibility service is connected and can draw the Extra dark layer. */
    val extraDarkAvailable: StateFlow<Boolean> = _extraDarkAvailable.asStateFlow()

    fun setLevel(level: Int) {
        _level.value = level.coerceIn(MIN_LEVEL, MAX_LEVEL)
    }

    fun setRunning(running: Boolean) {
        _running.value = running
    }

    fun setFilter(filter: ScreenFilter) {
        _filter.value = filter
    }

    fun setFilterStrength(strength: Int) {
        _filterStrength.value = strength.coerceIn(MIN_LEVEL, MAX_LEVEL)
    }

    fun setExtraDark(enabled: Boolean) {
        _extraDark.value = enabled
    }

    fun setExtraDarkAvailable(available: Boolean) {
        _extraDarkAvailable.value = available
    }

    /** Whether the current settings draw anything; the overlay runs only while they do. */
    val hasEffect: Boolean
        get() = look.alpha > 0f || (extraDark.value && extraDarkAvailable.value)

    val look: OverlayLook
        get() = overlayLook(level.value, filter.value, filterStrength.value)
}
