package com.oneironaut.spatial.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text

object CinemaInk {
    val frost = Color(0xD9F3F0E8)
    val frostDeep = Color(0xE6E7E2D8)
    val ink = Color(0xFF1E1C19)
    val inkSoft = Color(0xFF5C574F)
    val rim = Color(0x99FFFFFF)
    val rimDark = Color(0x33221E18)
    val recess = Color(0xFF161412)
    val brass = Color(0xFF8C7354)
    val progress = Color(0xFF6E7F6A)
    val dimWash = Color(0x66110F0D)
}

@Composable
fun FrostedPanel(
    modifier: Modifier = Modifier,
    radius: Dp = 22.dp,
    deep: Boolean = false,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    Box(
        modifier =
            modifier
                .shadow(18.dp, shape, ambientColor = Color(0x33000000), spotColor = Color(0x40000000))
                .clip(shape)
                .background(if (deep) CinemaInk.frostDeep else CinemaInk.frost)
                .border(1.dp, CinemaInk.rim, shape)
                .drawBehind {
                    drawLine(
                        color = Color.White.copy(alpha = 0.55f),
                        start = Offset(18.dp.toPx(), 1.5.dp.toPx()),
                        end = Offset(size.width - 18.dp.toPx(), 1.5.dp.toPx()),
                        strokeWidth = 1.6.dp.toPx(),
                    )
                    drawLine(
                        color = Color(0x33221E18),
                        start = Offset(16.dp.toPx(), size.height - 1.6.dp.toPx()),
                        end = Offset(size.width - 16.dp.toPx(), size.height - 1.6.dp.toPx()),
                        strokeWidth = 1.4.dp.toPx(),
                    )
                    drawRect(
                        brush =
                            Brush.verticalGradient(
                                0f to Color.White.copy(alpha = 0.16f),
                                0.18f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.05f),
                            ),
                    )
                }
                .padding(16.dp),
    ) {
        content()
    }
}

@Composable
fun CinemaBezel(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val outer = RoundedCornerShape(18.dp)
    val inner = RoundedCornerShape(10.dp)
    Box(
        modifier =
            modifier
                .shadow(22.dp, outer, ambientColor = Color(0x40000000), spotColor = Color(0x4D000000))
                .clip(outer)
                .background(Color(0xFF2A2723))
                .border(1.dp, Color(0x66E8E0D2), outer)
                .padding(8.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .clip(inner)
                    .background(CinemaInk.recess)
                    .border(1.dp, Color(0x33221E18), inner),
        ) {
            content()
        }
    }
}

@Composable
fun EditorialLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        color = CinemaInk.inkSoft,
        style = PicoTheme.typography.labelSmall,
    )
}

@Composable
fun SegmentedSwitch(
    left: String,
    right: String,
    rightSelected: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier =
            modifier
                .clip(shape)
                .background(Color(0x33221E18))
                .border(1.dp, CinemaInk.rimDark, shape)
                .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SegmentChip(left, selected = !rightSelected) { onChange(false) }
        SegmentChip(right, selected = rightSelected) { onChange(true) }
    }
}

@Composable
private fun RowScope.SegmentChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier =
            Modifier
                .clip(shape)
                .background(if (selected) CinemaInk.frost else Color.Transparent)
                .then(if (selected) Modifier.border(1.dp, CinemaInk.rim, shape) else Modifier)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = CinemaInk.ink, style = PicoTheme.typography.labelMedium)
    }
}

@Composable
fun TactilePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier =
            modifier
                .clip(shape)
                .background(if (selected) Color(0xFF2C2925) else Color(0x66F3F0E8))
                .border(1.dp, if (selected) Color(0x668C7354) else CinemaInk.rimDark, shape)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFFF3F0E8) else CinemaInk.ink,
            style = PicoTheme.typography.labelMedium,
        )
    }
}

@Composable
fun EmbeddedProgressBar(progress: Float, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color(0xFFE8E0D2), style = PicoTheme.typography.labelSmall)
            Text("${(progress * 100).toInt()}%", color = Color(0xFFD2CBBE), style = PicoTheme.typography.labelSmall)
        }
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color(0xFF2A2723))
                    .border(1.dp, Color(0x33221E18), RoundedCornerShape(99.dp)),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(progress.coerceIn(0.04f, 1f))
                        .height(6.dp)
                        .background(CinemaInk.progress),
            )
        }
    }
}

@Composable
fun AcousticLevelBars(level: Float, active: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.height(28.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        val heights = listOf(0.28f, 0.46f, 0.7f, 0.52f, 0.86f, 0.4f, 0.62f, 0.34f)
        heights.forEachIndexed { index, base ->
            val live = if (active) (base * (0.35f + level)).coerceIn(0.12f, 1f) else 0.16f
            Box(
                modifier =
                    Modifier
                        .width(4.dp)
                        .height((28 * live).dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (active) CinemaInk.brass else Color(0x668C7354)),
            )
        }
    }
}
