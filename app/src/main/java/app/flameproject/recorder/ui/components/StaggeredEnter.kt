package app.flameproject.recorder.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import app.flameproject.recorder.ui.motion.AppMotion
import app.flameproject.recorder.ui.motion.reducedMotionEnabled
import kotlinx.coroutines.delay

/**
 * Delays content entry by index and animates alpha and vertical offset.
 */
@Composable
fun StaggeredEnter(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(index * 60L)
        entered = true
    }
    val reducedMotion = reducedMotionEnabled()
    val progress by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (reducedMotion) snap() else AppMotion.spatialSpec(),
        label = "Stagger"
    )
    androidx.compose.foundation.layout.Box(
        modifier = modifier.graphicsLayer {
            alpha = progress
            translationY = (1f - progress) * 48f
        }
    ) {
        content()
    }
}
