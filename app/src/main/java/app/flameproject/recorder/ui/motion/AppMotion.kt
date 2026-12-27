package app.flameproject.recorder.ui.motion

import android.provider.Settings
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext

/**
 * Reports whether system animator duration scaling is disabled.
 */
@Composable
fun reducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * Spring specifications shared by spatial and fast transitions.
 */
object AppMotion {

    fun <T> spatialSpec(): SpringSpec<T> = spring(
        dampingRatio = 0.75f,
        stiffness = 380f
    )

    fun <T> fastSpec(): SpringSpec<T> = spring(
        dampingRatio = 0.85f,
        stiffness = 650f
    )
}

/**
 * Applies a subtle press squash while preserving the active ripple indication.
 */
fun Modifier.bounceClickable(
    minScale: Float = 0.95f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val indication = LocalIndication.current
    val scaleX by animateFloatAsState(
        targetValue = if (isPressed) minScale + 0.015f else 1f,
        animationSpec = AppMotion.fastSpec(),
        label = "PressScaleX"
    )
    val scaleY by animateFloatAsState(
        targetValue = if (isPressed) minScale - 0.010f else 1f,
        animationSpec = AppMotion.fastSpec(),
        label = "PressScaleY"
    )

    this
        .scale(scaleX, scaleY)
        .clickable(
            interactionSource = interactionSource,
            indication = indication,
            onClick = onClick
        )
}
