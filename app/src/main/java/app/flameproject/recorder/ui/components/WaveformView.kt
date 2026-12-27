package app.flameproject.recorder.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

/**
 * Draws a centered bar waveform from normalized amplitude peaks.
 * Bars above the emphasis threshold use the secondary color when provided.
 */
@Composable
fun WaveformView(
    peaks: List<Float>,
    modifier: Modifier = Modifier,
    color: Color,
    barWidthDp: Float = 3f,
    secondaryColor: Color? = null
) {
    Canvas(modifier = modifier) {
        val centerY = size.height / 2f
        if (peaks.isEmpty()) {
            drawLine(
                color = color.copy(alpha = 0.35f),
                start = Offset(0f, centerY),
                end = Offset(size.width, centerY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            return@Canvas
        }
        val count = peaks.size
        val slotWidth = size.width / count.coerceAtLeast(1)
        val strokeWidth = minOf(barWidthDp.dp.toPx(), slotWidth * 0.62f).coerceAtLeast(1.5f)
        peaks.forEachIndexed { index, peak ->
            val amplitude = peak.coerceIn(0f, 1f)
            val halfHeight = (size.height * 0.46f * (0.08f + amplitude * 0.92f)).coerceAtLeast(2.dp.toPx())
            val x = slotWidth * index + slotWidth / 2f
            drawLine(
                color = if (secondaryColor != null && amplitude > 0.65f) secondaryColor else color,
                start = Offset(x, centerY - halfHeight),
                end = Offset(x, centerY + halfHeight),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }
    }
}
