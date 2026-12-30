package com.example.ui.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Global motion & feedback configuration controlled from Settings.
 * Automatically degrades gracefully for low-end / eco devices.
 */
@Immutable
data class MotionConfig(
    val animationsEnabled: Boolean = true,
    val ultraSmooth: Boolean = true,
    val soundsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true
) {
    /** Whether continuous ambient/decorative infinite animations should run. */
    val runAmbientLoops: Boolean get() = animationsEnabled && ultraSmooth

    /** Whether subtle 3D perspective tilt should react to hover/drag. */
    val allow3dTilt: Boolean get() = animationsEnabled && ultraSmooth
}

val LocalMotionConfig = staticCompositionLocalOf { MotionConfig() }
val LocalUiSound = staticCompositionLocalOf<UiSoundEngine?> { null }

/**
 * Consistent timing, easing curves, and spring physics tokens across KlipAI.
 */
object MotionTokens {
    const val DURATION_FAST = 150
    const val DURATION_MEDIUM = 240
    const val DURATION_SLOW = 360

    val EaseStandard = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EaseDecelerate = FastOutSlowInEasing

    fun <T> springSnappy(enabled: Boolean = true): FiniteAnimationSpec<T> =
        if (!enabled) snap()
        else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)

    fun <T> springBouncy(enabled: Boolean = true, ultraSmooth: Boolean = true): FiniteAnimationSpec<T> =
        if (!enabled) snap()
        else spring(
            dampingRatio = if (ultraSmooth) Spring.DampingRatioMediumBouncy else Spring.DampingRatioLowBouncy,
            stiffness = if (ultraSmooth) Spring.StiffnessMedium else Spring.StiffnessHigh
        )

    fun <T> springGentle(enabled: Boolean = true): FiniteAnimationSpec<T> =
        if (!enabled) snap()
        else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)

    fun floatTween(durationMs: Int = DURATION_MEDIUM, enabled: Boolean = true): FiniteAnimationSpec<Float> =
        if (!enabled) snap() else tween(durationMillis = durationMs, easing = EaseStandard)

    fun dpTween(durationMs: Int = DURATION_MEDIUM, enabled: Boolean = true): FiniteAnimationSpec<Dp> =
        if (!enabled) snap() else tween(durationMillis = durationMs, easing = EaseStandard)
}

/**
 * Subtle hardware-accelerated 3D perspective tilt reacting to mouse hover (PC/tablet)
 * or touch position (phone). Never intercepts clicks or scrolls.
 */
fun Modifier.subtleTilt3D(
    maxTiltDeg: Float = 4.2f,
    cameraDistDp: Dp = 14.dp
): Modifier = composed {
    val config = LocalMotionConfig.current
    if (!config.allow3dTilt) return@composed this

    var targetRotX by remember { mutableFloatStateOf(0f) }
    var targetRotY by remember { mutableFloatStateOf(0f) }

    val rotX by animateFloatAsState(
        targetValue = targetRotX,
        animationSpec = MotionTokens.springGentle(config.animationsEnabled),
        label = "tilt3d_x"
    )
    val rotY by animateFloatAsState(
        targetValue = targetRotY,
        animationSpec = MotionTokens.springGentle(config.animationsEnabled),
        label = "tilt3d_y"
    )

    this
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull()
                    if (change == null) {
                        targetRotX = 0f
                        targetRotY = 0f
                        continue
                    }
                    when (event.type) {
                        PointerEventType.Move, PointerEventType.Press -> {
                            val w = size.width.coerceAtLeast(1).toFloat()
                            val h = size.height.coerceAtLeast(1).toFloat()
                            val nx = ((change.position.x / w) - 0.5f).coerceIn(-0.5f, 0.5f) * 2f
                            val ny = ((change.position.y / h) - 0.5f).coerceIn(-0.5f, 0.5f) * 2f
                            targetRotY = nx * maxTiltDeg
                            targetRotX = -ny * maxTiltDeg
                        }
                        PointerEventType.Release, PointerEventType.Exit -> {
                            targetRotX = 0f
                            targetRotY = 0f
                        }
                        else -> Unit
                    }
                }
            }
        }
        .graphicsLayer {
            rotationX = rotX
            rotationY = rotY
            cameraDistance = cameraDistDp.toPx()
        }
}
