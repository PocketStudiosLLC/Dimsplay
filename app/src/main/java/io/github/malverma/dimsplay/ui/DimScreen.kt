package io.github.malverma.dimsplay.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import io.github.malverma.dimsplay.R
import io.github.malverma.dimsplay.data.MAX_LEVEL
import io.github.malverma.dimsplay.data.MIN_LEVEL
import io.github.malverma.dimsplay.data.ScreenFilter
import kotlin.math.roundToInt
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import kotlin.math.absoluteValue
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private val RingDiameter = 220.dp
private val RingStroke = 12.dp
private val ThumbSize = 28.dp

/** The ring plus room for the thumb, which overhangs the stroke. */
private val RingBox = RingDiameter + ThumbSize

/** How far from the ring's stroke a touch still grabs it. */
private val RingGrab = 32.dp

private val MinRingGap = 16.dp
private const val MinRingScale = 0.5f
private const val MaxRingScale = 1.25f

/** Compose angles run clockwise from 3 o'clock, so 90° is the bottom middle. */
private const val StartAngle = 90f

@Composable
fun DimScreen(
    level: Int,
    dimming: Boolean,
    extraDark: Boolean,
    extraDarkAvailable: Boolean,
    filter: ScreenFilter,
    filterStrength: Int,
    showPermissionBanner: Boolean,
    onLevelChange: (Int) -> Unit,
    onLevelChangeFinished: () -> Unit,
    onExtraDarkChange: (Boolean) -> Unit,
    onFilterChange: (ScreenFilter) -> Unit,
    onFilterStrengthChange: (Int) -> Unit,
    onFilterStrengthChangeFinished: () -> Unit,
    onGrantPermission: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSettings: () -> Unit = {},
) {
    val controls = @Composable {
        ToggleCard(
            title = stringResource(R.string.extra_dark),
            caption = stringResource(if (extraDarkAvailable) R.string.extra_dark_caption else R.string.extra_dark_setup),
            checked = extraDark && extraDarkAvailable,
            onCheckedChange = onExtraDarkChange,
            modifier = Modifier.testTag(TAG_EXTRA_DARK),
        )
        Spacer(Modifier.height(16.dp))
        FilterCard(filter, filterStrength, onFilterChange, onFilterStrengthChange, onFilterStrengthChangeFinished)
    }
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(DimColors.Bg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        if (maxWidth > maxHeight) {
            // Landscape: ring and controls side by side so the controls stay in view.
            Row(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 24.dp),
                ) {
                    Header(onOpenSettings)
                    Spacer(Modifier.height(24.dp))
                    DimRing(level, dimming, onLevelChange, onLevelChangeFinished, Modifier.align(Alignment.CenterHorizontally))
                }
                Spacer(Modifier.width(24.dp))
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 24.dp),
                ) {
                    if (showPermissionBanner) {
                        PermissionBanner(onGrantPermission)
                        Spacer(Modifier.height(16.dp))
                    }
                    controls()
                }
            }
        } else {
            // Portrait never scrolls: the ring takes the height the rest leaves and shrinks to fit.
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 24.dp),
            ) {
                Header(onOpenSettings)
                if (showPermissionBanner) {
                    Spacer(Modifier.height(23.dp))
                    PermissionBanner(onGrantPermission)
                }
                FittedRing(level, dimming, onLevelChange, onLevelChangeFinished, Modifier.weight(1f).fillMaxWidth())
                controls()
            }
        }
    }
}

@Composable
private fun Header(onOpenSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.app_name), style = DimType.Title, modifier = Modifier.weight(1f))
        // The 48dp target overhangs the 24dp margin so the gear lines up with the cards' edge.
        IconButton(
            R.drawable.ic_settings,
            stringResource(R.string.settings),
            onOpenSettings,
            Modifier.offset(x = 12.dp).testTag(TAG_SETTINGS),
        )
    }
}

@Composable
private fun PermissionBanner(onGrantPermission: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(DimColors.Surface, CardShape)
            .padding(20.dp),
    ) {
        Text(stringResource(R.string.permission_title), style = DimType.CardLabel)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.permission_body), style = DimType.CardCaption)
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(DimColors.Accent)
                .clickable(role = Role.Button, onClick = onGrantPermission),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(R.string.permission_button), style = DimType.Button)
        }
    }
}

/** The ring centered in the space it is given, scaled to fit between [MinRingScale] and [MaxRingScale]. */
@Composable
private fun FittedRing(
    level: Int,
    running: Boolean,
    onLevelChange: (Int) -> Unit,
    onLevelChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val full = RingBox
        val available = min(maxWidth, maxHeight - MinRingGap * 2)
        val scale = (available / full).coerceIn(MinRingScale, MaxRingScale)
        // Laid out at full size and drawn scaled, so the ring's text shrinks with it. Pointer
        // input goes through the same transform, so dragging still lines up with the thumb.
        Box(Modifier.size(full * scale), contentAlignment = Alignment.Center) {
            DimRing(
                level,
                running,
                onLevelChange,
                onLevelChangeFinished,
                Modifier
                    .requiredSize(full)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    },
            )
        }
    }
}

/**
 * The dim level as a circular slider. 0% sits at the bottom middle; dragging the thumb clockwise
 * all the way round reaches 100%, the darkest the overlay can go.
 */
@Composable
private fun DimRing(
    level: Int,
    running: Boolean,
    onLevelChange: (Int) -> Unit,
    onLevelChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // While the overlay is off the arc fades, so the ring shows the overlay state.
    val arcColor by animateColorAsState(if (running) DimColors.Accent else DimColors.Faint, label = "arcColor")
    val currentLevel by rememberUpdatedState(level)
    val description = stringResource(R.string.dim_level)
    Box(
        modifier
            .size(RingBox)
            .semantics {
                contentDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo(level.toFloat(), MIN_LEVEL.toFloat()..MAX_LEVEL.toFloat(), MAX_LEVEL - MIN_LEVEL - 1)
                setProgress { value ->
                    onLevelChange(value.roundToInt().coerceIn(MIN_LEVEL, MAX_LEVEL))
                    onLevelChangeFinished()
                    true
                }
            }
            .pointerInput(Unit) {
                val radius = RingDiameter.toPx() / 2
                val grab = RingGrab.toPx()
                fun center() = Offset(size.width / 2f, size.height / 2f)
                fun onRing(position: Offset) = ((position - center()).getDistance() - radius).absoluteValue <= grab
                awaitEachGesture {
                    val down = awaitFirstDown()
                    if (!onRing(down.position)) return@awaitEachGesture
                    down.consume()
                    val tapped = ringLevel(down.position - center(), null)
                    // The bottom point is both 0% and 100%, so a tap right on it toggles between the
                    // two ends (from a middle level it goes to the nearer end). Taps beside it set
                    // 1-5% or 95-99% like anywhere else. A drag that starts on the bottom point moves
                    // from the thumb's current end instead of jumping.
                    val atBottom = tapped == MIN_LEVEL || tapped == MAX_LEVEL
                    var last: Int? = if (atBottom) currentLevel else null
                    fun moveTo(position: Offset) {
                        val level = ringLevel(position - center(), last)
                        last = level
                        if (level != currentLevel) onLevelChange(level)
                    }
                    if (!atBottom) moveTo(down.position)
                    var dragged = false
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                        if (!dragged && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) dragged = true
                        if (dragged || !atBottom) moveTo(change.position)
                    }
                    if (atBottom && !dragged) {
                        val level = when (currentLevel) {
                            MIN_LEVEL -> MAX_LEVEL
                            MAX_LEVEL -> MIN_LEVEL
                            else -> if (currentLevel < MAX_LEVEL / 2) MIN_LEVEL else MAX_LEVEL
                        }
                        onLevelChange(level)
                    }
                    onLevelChangeFinished()
                }
            }
            .testTag(TAG_SLIDER),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(RingBox)) {
            val stroke = RingStroke.toPx()
            val diameter = RingDiameter.toPx()
            val radius = diameter / 2
            val topLeft = Offset(center.x - radius, center.y - radius)
            val sweep = 360f * level / MAX_LEVEL
            drawCircle(DimColors.Track, radius = radius, style = Stroke(stroke))
            if (level > 0) {
                drawArc(
                    color = arcColor,
                    startAngle = StartAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = Size(diameter, diameter),
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
            val angle = Math.toRadians((StartAngle + sweep).toDouble())
            val thumb = center + Offset((radius * cos(angle)).toFloat(), (radius * sin(angle)).toFloat())
            val thumbRadius = ThumbSize.toPx() / 2
            drawCircle(Color.Black.copy(alpha = 0.35f), radius = thumbRadius, center = thumb + Offset(0f, 2.dp.toPx()))
            drawCircle(DimColors.White, radius = thumbRadius, center = thumb)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.percent, level), style = DimType.RingValue, modifier = Modifier.testTag(TAG_LEVEL_VALUE))
            Text(
                stringResource(if (running) R.string.dim_level else R.string.overlay_off).uppercase(),
                style = DimType.RingCaption,
                modifier = Modifier.testTag(TAG_RING_CAPTION),
            )
        }
    }
}

/**
 * Level for a touch at [offset] from the ring's center, measured clockwise from the bottom. With
 * no [last] level (the first touch) it is wherever the finger lands. During a drag it never jumps
 * across the bottom: dragging past 100% holds at 100%, and back past 0% holds at 0%.
 */
private fun ringLevel(offset: Offset, last: Int?): Int {
    val degrees = Math.toDegrees(atan2(offset.y, offset.x).toDouble())
    val fraction = ((degrees - StartAngle) % 360 + 360) % 360 / 360
    val level = (fraction * MAX_LEVEL).roundToInt()
    if (last == null) return level
    val half = MAX_LEVEL / 2
    return when {
        last > half && level < half && last - level > half -> MAX_LEVEL
        last < half && level > half && level - last > half -> MIN_LEVEL
        else -> level
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DimSlider(
    level: Int,
    description: String,
    onLevelChange: (Int) -> Unit,
    onLevelChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val range = MIN_LEVEL.toFloat()..MAX_LEVEL.toFloat()
    Slider(
        value = level.toFloat(),
        onValueChange = { onLevelChange(it.roundToInt()) },
        onValueChangeFinished = onLevelChangeFinished,
        valueRange = range,
        steps = MAX_LEVEL - MIN_LEVEL - 1,
        // Material insets the track by half the thumb, which keeps both ends clear of the card edge.
        modifier = modifier.semantics { contentDescription = description },
        thumb = {
            Box(
                Modifier
                    .size(ThumbSize)
                    .shadow(4.dp, CircleShape)
                    .background(DimColors.White, CircleShape),
            )
        },
        track = { state ->
            val fraction = (state.value - range.start) / (range.endInclusive - range.start)
            Canvas(Modifier.fillMaxWidth().height(8.dp)) {
                val radius = CornerRadius(size.height / 2)
                drawRoundRect(DimColors.Track, cornerRadius = radius)
                if (fraction > 0f) {
                    drawRoundRect(DimColors.Accent, size = Size(size.width * fraction, size.height), cornerRadius = radius)
                }
            }
        },
    )
}

@Composable
private fun FilterCard(
    filter: ScreenFilter,
    strength: Int,
    onFilterChange: (ScreenFilter) -> Unit,
    onStrengthChange: (Int) -> Unit,
    onStrengthChangeFinished: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(DimColors.Surface, CardShape)
            .padding(20.dp),
    ) {
        Text(stringResource(R.string.color_filter), style = DimType.CardLabel)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(filter.caption), style = DimType.CardCaption)
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .background(DimColors.Track, PillShape)
                .padding(3.dp)
                .selectableGroup(),
        ) {
            ScreenFilter.entries.forEach { option ->
                val selected = option == filter
                val background by animateColorAsState(if (selected) DimColors.Accent else DimColors.Track, label = "filterBg")
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(PillShape)
                        .background(background)
                        .selectable(selected = selected, role = Role.RadioButton, onClick = { onFilterChange(option) })
                        .testTag(filterTag(option)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(option.label),
                        style = if (selected) DimType.SegmentSelected else DimType.Segment,
                    )
                }
            }
        }
        if (filter != ScreenFilter.OFF) {
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.filter_strength), style = DimType.CardCaption, modifier = Modifier.weight(1f))
                Text(
                    stringResource(R.string.percent, strength),
                    style = DimType.CardValue,
                    modifier = Modifier.testTag(TAG_FILTER_STRENGTH_VALUE),
                )
            }
            DimSlider(
                strength,
                stringResource(R.string.filter_strength),
                onStrengthChange,
                onStrengthChangeFinished,
                Modifier.testTag(TAG_FILTER_STRENGTH),
            )
        }
    }
}

private val ScreenFilter.label: Int
    get() = when (this) {
        ScreenFilter.OFF -> R.string.filter_off
        ScreenFilter.BLUE_LIGHT -> R.string.filter_blue
        ScreenFilter.RED_LIGHT -> R.string.filter_red
    }

private val ScreenFilter.caption: Int
    get() = when (this) {
        ScreenFilter.OFF -> R.string.filter_off_caption
        ScreenFilter.BLUE_LIGHT -> R.string.filter_blue_caption
        ScreenFilter.RED_LIGHT -> R.string.filter_red_caption
    }

private val PillShape = RoundedCornerShape(20.dp)

fun filterTag(filter: ScreenFilter) = "filter_${filter.name}"

@Composable
private fun ToggleCard(
    title: String,
    caption: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(DimColors.Surface)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = DimType.CardLabel)
            Spacer(Modifier.height(4.dp))
            Text(caption, style = DimType.CardCaption)
        }
        Spacer(Modifier.width(16.dp))
        DimSwitch(checked)
    }
}

@Composable
private fun DimSwitch(checked: Boolean) {
    val knobOffset by animateDpAsState(if (checked) 25.dp else 3.dp, label = "knobOffset")
    val trackColor by animateColorAsState(if (checked) DimColors.Accent else DimColors.Track, label = "trackColor")
    val knobColor by animateColorAsState(if (checked) DimColors.OnAccent else DimColors.Muted, label = "knobColor")
    Box(Modifier.size(52.dp, 30.dp).background(trackColor, RoundedCornerShape(15.dp))) {
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset(x = knobOffset)
                .size(24.dp)
                .background(knobColor, CircleShape),
        )
    }
}

const val TAG_SLIDER = "slider"
const val TAG_LEVEL_VALUE = "levelValue"
const val TAG_EXTRA_DARK = "extraDark"
const val TAG_RING_CAPTION = "ringCaption"
const val TAG_FILTER_STRENGTH = "filterStrength"
const val TAG_FILTER_STRENGTH_VALUE = "filterStrengthValue"

@Preview(widthDp = 360, heightDp = 840)
@Composable
private fun DimScreenPreview() {
    DimsplayTheme {
        DimScreen(
            level = 40,
            dimming = true,
            extraDark = false,
            extraDarkAvailable = true,
            filter = ScreenFilter.BLUE_LIGHT,
            filterStrength = 60,
            showPermissionBanner = false,
            onLevelChange = {},
            onLevelChangeFinished = {},
            onExtraDarkChange = {},
            onFilterChange = {},
            onFilterStrengthChange = {},
            onFilterStrengthChangeFinished = {},
            onGrantPermission = {},
        )
    }
}

@Preview(widthDp = 360, heightDp = 1016)
@Composable
private fun DimScreenPermissionPreview() {
    DimsplayTheme {
        DimScreen(
            level = 40,
            dimming = false,
            extraDark = false,
            extraDarkAvailable = false,
            filter = ScreenFilter.OFF,
            filterStrength = 60,
            showPermissionBanner = true,
            onLevelChange = {},
            onLevelChangeFinished = {},
            onExtraDarkChange = {},
            onFilterChange = {},
            onFilterStrengthChange = {},
            onFilterStrengthChangeFinished = {},
            onGrantPermission = {},
        )
    }
}
