package io.github.malverma.dimsplay.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.luminance
import io.github.malverma.dimsplay.data.DEFAULT_ACCENT

/** Color tokens from docs/design/DESIGN_SPEC.md. The app is dark only. */
object DimColors {
    val Bg = Color(0xFF0E0F13)
    val Surface = Color(0xFF16181D)
    val Track = Color(0xFF262931)
    val Text = Color(0xFFF2F3F5)
    val Muted = Color(0xFF8A8F98)
    val Faint = Color(0xFF5E636D)

    /** The accent picked in Settings. It is Compose state, so changing it recolors the open screen. */
    var Accent by mutableStateOf(Color(DEFAULT_ACCENT))

    /** Text and icons drawn on the accent: dark on light accents, white on dark ones. */
    val OnAccent get() = if (Accent.luminance() > 0.3f) Bg else White
    val White = Color(0xFFFFFFFF)
}

object DimType {
    val Title = TextStyle(fontSize = 24.sp, lineHeight = 29.sp, fontWeight = FontWeight.SemiBold, color = DimColors.Text)
    val RingValue = TextStyle(fontSize = 64.sp, lineHeight = 77.sp, fontWeight = FontWeight.Bold, color = DimColors.Text)
    val RingCaption = TextStyle(
        fontSize = 12.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 2.sp,
        color = DimColors.Muted,
    )
    val CardLabel = TextStyle(fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = DimColors.Text)
    val CardValue get() = TextStyle(fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = DimColors.Accent)
    val CardCaption = TextStyle(fontSize = 13.sp, lineHeight = 16.sp, color = DimColors.Muted)
    val Segment = TextStyle(fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, color = DimColors.Muted)
    val SegmentSelected get() = Segment.copy(fontWeight = FontWeight.SemiBold, color = DimColors.OnAccent)
    val Button get() = TextStyle(fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = DimColors.OnAccent)
}

val CardShape = RoundedCornerShape(20.dp)

@Composable
fun DimsplayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = DimColors.Accent,
            onPrimary = DimColors.OnAccent,
            background = DimColors.Bg,
            onBackground = DimColors.Text,
            surface = DimColors.Surface,
            onSurface = DimColors.Text,
            onSurfaceVariant = DimColors.Muted,
        ),
        content = content,
    )
}
