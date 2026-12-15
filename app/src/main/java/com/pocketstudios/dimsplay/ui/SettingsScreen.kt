package com.pocketstudios.dimsplay.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import com.pocketstudios.dimsplay.R
import com.pocketstudios.dimsplay.data.ACCENT_BLUE
import com.pocketstudios.dimsplay.data.ACCENT_GREEN
import com.pocketstudios.dimsplay.data.ACCENT_RED
import com.pocketstudios.dimsplay.data.DEFAULT_ACCENT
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

/**
 * Settings, opened from the gear on the main screen: the accent color, and an About card with the
 * privacy policy, ad privacy options (where the user's region requires them) and support contact.
 */
@Composable
fun SettingsScreen(
    accent: Color,
    onAccentChange: (Color) -> Unit,
    about: AboutActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
            ColorsCard(accent, onAccentChange)
            Spacer(Modifier.height(16.dp))
            AboutCard(about)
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
private fun ColorsCard(accent: Color, onAccentChange: (Color) -> Unit) {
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
            PresetAccent.entries.forEach { option ->
                Swatch(option, Color(option.argb) == accent) { onAccentChange(Color(option.argb)) }
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.custom_color), style = DimType.CardLabel)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.custom_color_caption), style = DimType.CardCaption)
        Spacer(Modifier.height(20.dp))
        ColorWheel(accent, onAccentChange, Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(20.dp))
        HexInput(accent, onAccentChange)
    }
}

/** One-tap accent presets; the wheel and hex field cover every other color. */
private enum class PresetAccent(val argb: Int, @StringRes val label: Int) {
    DEFAULT(DEFAULT_ACCENT, R.string.accent_default),
    RED(ACCENT_RED, R.string.accent_red),
    GREEN(ACCENT_GREEN, R.string.accent_green),
    BLUE(ACCENT_BLUE, R.string.accent_blue),
}

@Composable
private fun Swatch(option: PresetAccent, selected: Boolean, onClick: () -> Unit) {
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

/**
 * A hue and saturation wheel: hue runs clockwise from 3 o'clock (red), saturation grows from the
 * white center to the rim. Colors picked here are at full brightness; darker ones come from hex.
 */
@Composable
private fun ColorWheel(color: Color, onColorChange: (Color) -> Unit, modifier: Modifier = Modifier) {
    val hsv = remember(color) { FloatArray(3).also { android.graphics.Color.colorToHSV(color.toArgb(), it) } }
    val description = stringResource(R.string.color_wheel)
    val wheelPx = with(LocalDensity.current) { WheelSize.roundToPx() }
    val wheel = remember(wheelPx) { wheelBitmap(wheelPx) }
    Canvas(
        modifier
            .size(WheelSize)
            .semantics { contentDescription = description }
            .testTag(TAG_COLOR_WHEEL)
            .pointerInput(Unit) {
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
private fun HexInput(color: Color, onColorChange: (Color) -> Unit) {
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

/** What the About card shows and does; the activity supplies the links and the consent form. */
class AboutActions(
    val version: String,
    val showPrivacyOptions: Boolean,
    val onPrivacyPolicy: () -> Unit,
    val onPrivacyOptions: () -> Unit,
    val onContact: () -> Unit,
)

/** Privacy policy, ad privacy options, developer and support contact, as Pocket Studios apps require. */
@Composable
private fun AboutCard(about: AboutActions) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(DimColors.Surface, CardShape)
            .padding(vertical = 12.dp),
    ) {
        Text(stringResource(R.string.about), style = DimType.CardLabel, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        AboutRow(R.string.privacy_policy, R.string.privacy_policy_caption, about.onPrivacyPolicy, TAG_PRIVACY_POLICY)
        if (about.showPrivacyOptions) {
            AboutRow(R.string.privacy_options, R.string.privacy_options_caption, about.onPrivacyOptions, TAG_PRIVACY_OPTIONS)
        }
        AboutRow(R.string.contact_support, R.string.support_email, about.onContact, TAG_CONTACT)
        Text(
            stringResource(R.string.about_footer, about.version),
            style = DimType.CardCaption,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp),
        )
    }
}

@Composable
private fun AboutRow(@StringRes label: Int, @StringRes caption: Int, onClick: () -> Unit, tag: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .testTag(tag),
    ) {
        Text(stringResource(label), style = DimType.CardLabel.copy(fontSize = 15.sp))
        Spacer(Modifier.height(2.dp))
        Text(stringResource(caption), style = DimType.CardCaption)
    }
}

const val TAG_SETTINGS = "settings"
const val TAG_SETTINGS_BACK = "settingsBack"
const val TAG_COLOR_WHEEL = "colorWheel"
const val TAG_HEX_INPUT = "hexInput"
const val TAG_PRIVACY_POLICY = "privacyPolicy"
const val TAG_PRIVACY_OPTIONS = "privacyOptions"
const val TAG_CONTACT = "contact"

@Preview(widthDp = 360, heightDp = 760)
@Composable
private fun SettingsScreenPreview() {
    DimsplayTheme {
        SettingsScreen(
            accent = Color(DEFAULT_ACCENT),
            onAccentChange = {},
            about = AboutActions(version = "0.2.1", showPrivacyOptions = true, onPrivacyPolicy = {}, onPrivacyOptions = {}, onContact = {}),
            onBack = {},
        )
    }
}
