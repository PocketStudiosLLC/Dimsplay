package io.github.malverma.dimsplay.ui

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.malverma.dimsplay.R
import io.github.malverma.dimsplay.data.ACCENT_BLUE
import io.github.malverma.dimsplay.data.ACCENT_GREEN
import io.github.malverma.dimsplay.data.ACCENT_RED
import io.github.malverma.dimsplay.data.DEFAULT_ACCENT
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import kotlin.math.sqrt
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private enum class SettingsTab(@StringRes val label: Int) {
    COLORS(R.string.tab_colors),
    PREMIUM(R.string.tab_premium),
}

/**
 * Settings, opened from the gear on the main screen. Supporting the project (a $0.99 purchase,
 * not wired up yet) removes the ad banner and unlocks custom accent colors; the preset colors
 * are free.
 */
@Composable
fun SettingsScreen(
    accent: Color,
    supporter: Boolean,
    onAccentChange: (Color) -> Unit,
    onSupport: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var tab by rememberSaveable { mutableIntStateOf(SettingsTab.COLORS.ordinal) }
    Column(
        modifier
            .fillMaxSize()
            .background(DimColors.Bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(start = 12.dp, end = 24.dp, top = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(R.drawable.ic_back, stringResource(R.string.back), onBack, Modifier.testTag(TAG_SETTINGS_BACK))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.settings), style = DimType.Title)
        }
        Column(Modifier.padding(start = 12.dp).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(16.dp))
            Tabs(SettingsTab.entries[tab]) { tab = it.ordinal }
            Spacer(Modifier.height(16.dp))
            when (SettingsTab.entries[tab]) {
                SettingsTab.PREMIUM -> SupportCard(supporter, onSupport)
                SettingsTab.COLORS -> ColorsTab(accent, supporter, onAccentChange, onLocked = { tab = SettingsTab.PREMIUM.ordinal })
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** A 48dp round touch target holding a 24dp icon. */
@Composable
fun IconButton(icon: Int, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = DimColors.Text)
    }
}

@Composable
private fun Tabs(selected: SettingsTab, onSelect: (SettingsTab) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(DimColors.Track, TabShape)
            .padding(3.dp)
            .selectableGroup(),
    ) {
        SettingsTab.entries.forEach { option ->
            val isSelected = option == selected
            val background by animateColorAsState(if (isSelected) DimColors.Accent else DimColors.Track, label = "tabBg")
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(TabShape)
                    .background(background)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(option) })
                    .testTag("tab_${option.name}"),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(option.label), style = if (isSelected) DimType.SegmentSelected else DimType.Segment)
            }
        }
    }
}

@Composable
private fun ColorsTab(accent: Color, supporter: Boolean, onAccentChange: (Color) -> Unit, onLocked: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(DimColors.Surface, CardShape)
            .padding(20.dp),
    ) {
        Text(stringResource(R.string.accent_color), style = DimType.CardLabel)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.accent_color_caption), style = DimType.CardCaption)
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.SpaceBetween) {
            FreeAccent.entries.forEach { option ->
                Swatch(option, Color(option.argb) == accent) { onAccentChange(Color(option.argb)) }
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.custom_color), style = DimType.CardLabel)
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(if (supporter) R.string.custom_color_caption else R.string.custom_color_locked),
            style = DimType.CardCaption,
        )
        Spacer(Modifier.height(20.dp))
        // Locked, the wheel shows in full color but without its selection marker, and the hex field
        // is grayed out; a tap anywhere on them goes to the Premium tab, where supporting
        // unlocks them.
        Box {
            Column {
                ColorWheel(accent, enabled = supporter, onAccentChange, Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(20.dp))
                Box(if (supporter) Modifier else Modifier.grayedOut()) {
                    HexInput(accent, enabled = supporter, onAccentChange)
                }
            }
            if (!supporter) {
                Box(
                    Modifier
                        .matchParentSize()
                        .clickable(role = Role.Button, onClickLabel = stringResource(R.string.support_project), onClick = onLocked)
                        .testTag(TAG_CUSTOM_LOCKED),
                )
            }
        }
    }
}

/** Accent colors anyone can pick. The rest of the spectrum comes with supporting the project. */
private enum class FreeAccent(val argb: Int, @StringRes val label: Int) {
    DEFAULT(DEFAULT_ACCENT, R.string.accent_default),
    RED(ACCENT_RED, R.string.accent_red),
    GREEN(ACCENT_GREEN, R.string.accent_green),
    BLUE(ACCENT_BLUE, R.string.accent_blue),
}

@Composable
private fun Swatch(option: FreeAccent, selected: Boolean, onClick: () -> Unit) {
    val color = Color(option.argb)
    Column(
        Modifier
            .width(64.dp)
            .clip(RoundedCornerShape(12.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag("accent_${option.name}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // The selected swatch gets a ring in its own color, set off from the dot by a gap.
        Box(
            Modifier
                .size(48.dp)
                .border(2.dp, if (selected) color else DimColors.Surface, CircleShape)
                .padding(5.dp)
                .background(color, CircleShape),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(option.label),
            style = if (selected) DimType.CardCaption.copy(color = DimColors.Text) else DimType.CardCaption,
        )
    }
}

/** Draws the content in grayscale at reduced opacity, for controls that are visible but locked. */
private fun Modifier.grayedOut() = graphicsLayer { alpha = 0.45f }.drawWithContent {
    val paint = Paint().apply { colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }
    drawIntoCanvas { canvas ->
        canvas.saveLayer(Rect(Offset.Zero, size), paint)
        drawContent()
        canvas.restore()
    }
}

/**
 * A hue and saturation wheel: hue runs clockwise from 3 o'clock (red), saturation grows from the
 * white center to the rim. Colors picked here are at full brightness; darker ones come from hex.
 */
@Composable
private fun ColorWheel(color: Color, enabled: Boolean, onColorChange: (Color) -> Unit, modifier: Modifier = Modifier) {
    val hsv = remember(color) { FloatArray(3).also { android.graphics.Color.colorToHSV(color.toArgb(), it) } }
    val description = stringResource(R.string.color_wheel)
    val wheelPx = with(LocalDensity.current) { WheelSize.roundToPx() }
    val wheel = remember(wheelPx) { wheelBitmap(wheelPx) }
    Canvas(
        modifier
            .size(WheelSize)
            .semantics { contentDescription = description }
            .testTag(TAG_COLOR_WHEEL)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                fun pick(position: Offset) {
                    val offset = position - Offset(size.width / 2f, size.height / 2f)
                    val hue = ((Math.toDegrees(atan2(offset.y, offset.x).toDouble()) + 360) % 360).toFloat()
                    val saturation = (offset.getDistance() / (size.width / 2f)).coerceIn(0f, 1f)
                    onColorChange(Color.hsv(hue, saturation, 1f))
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    // Only touches inside the disc pick; the corners of the square do nothing.
                    if ((down.position - Offset(size.width / 2f, size.height / 2f)).getDistance() > size.width / 2f) return@awaitEachGesture
                    down.consume()
                    pick(down.position)
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                        pick(change.position)
                    }
                }
            },
    ) {
        val radius = size.minDimension / 2
        drawImage(wheel, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()))
        if (!enabled) return@Canvas
        val angle = Math.toRadians(hsv[0].toDouble())
        val marker = center + Offset((cos(angle) * hsv[1] * radius).toFloat(), (sin(angle) * hsv[1] * radius).toFloat())
        val markerRadius = 12.dp.toPx()
        drawCircle(Color.Black.copy(alpha = 0.35f), markerRadius + 1.dp.toPx(), marker + Offset(0f, 1.dp.toPx()))
        drawCircle(Color.White, markerRadius, marker)
        drawCircle(color, markerRadius - 3.dp.toPx(), marker)
    }
}

/**
 * The wheel drawn pixel by pixel, so it has no seam where hue wraps from 360° back to 0° (a sweep
 * gradient leaves a hairline there). The rim is anti-aliased over one pixel.
 */
private fun wheelBitmap(sizePx: Int): ImageBitmap {
    val radius = sizePx / 2f
    val hsv = FloatArray(3).also { it[2] = 1f }
    val pixels = IntArray(sizePx * sizePx)
    for (y in 0 until sizePx) {
        for (x in 0 until sizePx) {
            val dx = x + 0.5f - radius
            val dy = y + 0.5f - radius
            val distance = sqrt(dx * dx + dy * dy)
            val alpha = ((radius - distance + 0.5f).coerceIn(0f, 1f) * 255).roundToInt()
            if (alpha == 0) continue
            hsv[0] = ((Math.toDegrees(atan2(dy, dx).toDouble()) + 360) % 360).toFloat()
            hsv[1] = (distance / radius).coerceAtMost(1f)
            pixels[y * sizePx + x] = android.graphics.Color.HSVToColor(alpha, hsv)
        }
    }
    return Bitmap.createBitmap(pixels, sizePx, sizePx, Bitmap.Config.ARGB_8888).asImageBitmap()
}
private val WheelSize = 220.dp

/** A "#RRGGBB" field with a swatch of the current color. A full six-digit code applies at once. */
@Composable
private fun HexInput(color: Color, enabled: Boolean, onColorChange: (Color) -> Unit) {
    var text by remember { mutableStateOf(color.hex()) }
    // Follow the wheel and the reset button, but not while the typed text already means this color.
    LaunchedEffect(color) { if (text.toColorOrNull() != color) text = color.hex() }
    val description = stringResource(R.string.hex_code)
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(DimColors.Track, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(28.dp).background(color, CircleShape).border(1.dp, DimColors.Faint, CircleShape))
        Spacer(Modifier.width(12.dp))
        Text("#", style = HexStyle.copy(color = DimColors.Muted))
        BasicTextField(
            value = text,
            onValueChange = { value ->
                val cleaned = value.removePrefix("#").filter { it.isHexDigit() }.take(6).uppercase()
                text = cleaned
                cleaned.toColorOrNull()?.let(onColorChange)
            },
            enabled = enabled,
            singleLine = true,
            textStyle = HexStyle,
            cursorBrush = SolidColor(DimColors.Accent),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false, imeAction = ImeAction.Done),
            modifier = Modifier
                .weight(1f)
                .padding(start = 2.dp)
                .semantics { contentDescription = description }
                .testTag(TAG_HEX_INPUT),
        )
        Text(stringResource(R.string.hex_code), style = DimType.CardCaption)
    }
}

private val HexStyle = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Medium, fontFamily = FontFamily.Monospace, color = DimColors.Text)

private fun Char.isHexDigit() = this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'

private fun Color.hex() = "%06X".format(toArgb() and 0xFFFFFF)

private fun String.toColorOrNull(): Color? = if (length == 6) Color(0xFF000000.toInt() or toInt(16)) else null

/**
 * The one purchase: $0.99 to support the project, which removes the ad banner and unlocks custom
 * accent colors. Billing is not set up yet, so [onSupport] does not charge anything.
 */
@Composable
private fun SupportCard(supporter: Boolean, onSupport: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(DimColors.Surface, CardShape)
            .padding(20.dp),
    ) {
        Text(stringResource(R.string.support_project), style = DimType.CardLabel)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.support_project_body), style = DimType.CardCaption)
        Spacer(Modifier.height(12.dp))
        listOf(R.string.perk_no_ads, R.string.perk_colors).forEach { perk ->
            Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).background(DimColors.Accent, CircleShape))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(perk), style = DimType.CardCaption.copy(color = DimColors.Text))
            }
        }
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(DimColors.Accent)
                .clickable(role = Role.Button, onClick = onSupport)
                .testTag(TAG_SUPPORT),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(if (supporter) R.string.support_thanks else R.string.support_button),
                style = DimType.Button,
            )
        }
    }
}

private val TabShape = RoundedCornerShape(22.dp)

const val TAG_SETTINGS = "settings"
const val TAG_SETTINGS_BACK = "settingsBack"
const val TAG_COLOR_WHEEL = "colorWheel"
const val TAG_HEX_INPUT = "hexInput"
const val TAG_CUSTOM_LOCKED = "customLocked"
const val TAG_SUPPORT = "support"

@Preview(widthDp = 360, heightDp = 760)
@Composable
private fun SettingsScreenPreview() {
    DimsplayTheme {
        SettingsScreen(accent = Color(DEFAULT_ACCENT), supporter = false, onAccentChange = {}, onSupport = {}, onBack = {})
    }
}
