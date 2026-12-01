package io.github.malverma.dimsplay.data

const val MIN_LEVEL = 0
const val MAX_LEVEL = 100
const val DEFAULT_LEVEL = 40
const val DEFAULT_FILTER_STRENGTH = 60

/** The default accent, purple, as ARGB. Settings lets people pick any other color. */
const val DEFAULT_ACCENT = 0xFFA78BFA.toInt()
const val ACCENT_RED = 0xFFF87171.toInt()
const val ACCENT_GREEN = 0xFF4ADE80.toInt()
const val ACCENT_BLUE = 0xFF60A5FA.toInt()

/** Accents anyone can pick; any other color needs the supporter unlock. */
val FREE_ACCENTS = listOf(DEFAULT_ACCENT, ACCENT_RED, ACCENT_GREEN, ACCENT_BLUE)

/**
 * Highest overlay window alpha. Android 12+ stops touches from reaching the apps under an
 * untrusted overlay whose alpha is above 0.8 (InputManager#getMaximumObscuringOpacityForTouch),
 * so a 100% dim level maps to exactly this value and never higher.
 */
const val MAX_OVERLAY_ALPHA = 0.8f

fun overlayAlpha(level: Int): Float =
    level.coerceIn(MIN_LEVEL, MAX_LEVEL) / MAX_LEVEL.toFloat() * MAX_OVERLAY_ALPHA

/**
 * Window alpha of the Extra dark layer. It is drawn by the accessibility service, whose overlays
 * Android trusts, so it is not part of the 0.8 limit and stacks on top of the dim overlay:
 * at 100% dim the screen keeps 0.2 × 0.4 = 8% of its brightness instead of 20%.
 */
const val EXTRA_DARK_ALPHA = 0.6f

/** Color filters drawn by the overlay. [tint] is an opaque RGB color the screen is blended toward. */
enum class ScreenFilter(val tint: Int) {
    OFF(0xFF000000.toInt()),

    /** Warm amber (about 1900 K) that cuts blue light. */
    BLUE_LIGHT(0xFFFF9329.toInt()),

    /** Pure red, which keeps night vision and removes most green and blue. */
    RED_LIGHT(0xFFFF0000.toInt()),
}

/** What the overlay window draws: an opaque [color] shown at window [alpha]. */
data class OverlayLook(val color: Int, val alpha: Float)

/**
 * Combines the dim level and the color filter into one overlay. It behaves like a tint layer at
 * the filter strength with a black dim layer on top, folded into a single color and alpha. The
 * alpha never goes above [MAX_OVERLAY_ALPHA], so touches keep reaching the apps underneath.
 */
fun overlayLook(level: Int, filter: ScreenFilter, strength: Int): OverlayLook {
    val dim = overlayAlpha(level)
    val tint = if (filter == ScreenFilter.OFF) 0f else overlayAlpha(strength)
    val combined = 1f - (1f - dim) * (1f - tint)
    if (combined <= 0f) return OverlayLook(ScreenFilter.OFF.tint, 0f)
    // Share of the tint color in the blended layer; the rest is black.
    val share = (1f - dim) * tint / combined
    fun channel(shift: Int) = Math.round(((filter.tint shr shift) and 0xFF) * share)
    val color = (0xFF shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
    return OverlayLook(color, combined.coerceAtMost(MAX_OVERLAY_ALPHA))
}
