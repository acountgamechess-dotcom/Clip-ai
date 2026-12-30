package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppTab
import com.example.ui.motion.LocalMotionConfig
import com.example.ui.motion.LocalUiSound
import com.example.ui.motion.MotionTokens
import com.example.ui.motion.UiSoundType
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextOnAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.ToastEvent
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * Animated ambient studio background with slowly drifting radial neon orbs.
 * Automatically switches to zero-cost static gradients in eco / reduced-motion mode.
 */
@Composable
fun AmbientStudioBackdrop(
    ultraSmooth: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val config = LocalMotionConfig.current
    val runDrift = config.animationsEnabled && ultraSmooth

    val drift = if (runDrift) {
        val infinite = rememberInfiniteTransition(label = "ambient_backdrop")
        val value by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orb_drift"
        )
        value
    } else 0.7f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBase)
            .drawBehind {
                val w = size.width
                val h = size.height
                val ox1 = w * (0.18f + 0.08f * sin(drift))
                val oy1 = h * (0.14f + 0.05f * sin(drift * 0.7f))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ElectricCyan.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(ox1, oy1),
                        radius = w * 0.72f
                    ),
                    radius = w * 0.72f,
                    center = Offset(ox1, oy1)
                )

                val ox2 = w * (0.86f + 0.07f * sin(drift + 2.1f))
                val oy2 = h * (0.38f + 0.06f * sin(drift * 0.9f + 1.3f))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NeonCoral.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(ox2, oy2),
                        radius = w * 0.65f
                    ),
                    radius = w * 0.65f,
                    center = Offset(ox2, oy2)
                )

                val ox3 = w * (0.45f + 0.10f * sin(drift + 4.2f))
                val oy3 = h * (0.88f + 0.04f * sin(drift * 0.6f))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SolarAmber.copy(alpha = 0.06f), Color.Transparent),
                        center = Offset(ox3, oy3),
                        radius = w * 0.60f
                    ),
                    radius = w * 0.60f,
                    center = Offset(ox3, oy3)
                )
            },
        content = content
    )
}

/**
 * Tactile spring-animated clickable surface with press, release, hover glow,
 * ripple effect, sound effect, and optional haptic feedback.
 */
@Composable
fun BounceSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    hapticsEnabled: Boolean = true,
    soundType: UiSoundType = UiSoundType.SOFT_TAP,
    shape: Shape = RoundedCornerShape(18.dp),
    color: Color = StudioSurfaceElevated,
    border: BorderStroke? = BorderStroke(1.dp, StudioOutline.copy(alpha = 0.7f)),
    tonalElevation: Dp = 0.dp,
    pressedScale: Float = 0.94f,
    content: @Composable BoxScope.() -> Unit
) {
    val config = LocalMotionConfig.current
    val sound = LocalUiSound.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val scale by animateFloatAsState(
        targetValue = when {
            !enabled -> 1f
            isPressed -> pressedScale
            isHovered -> 1.015f
            else -> 1f
        },
        animationSpec = MotionTokens.springBouncy(config.animationsEnabled, config.ultraSmooth),
        label = "bounce_scale"
    )
    val effectiveBorder = if (isHovered && enabled && border != null) {
        BorderStroke(border.width, ElectricCyan.copy(alpha = 0.55f))
    } else border

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = ElectricCyan.copy(alpha = 0.32f)),
                enabled = enabled,
                onClick = {
                    sound?.play(soundType)
                    if (hapticsEnabled && config.hapticsEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onClick()
                }
            ),
        shape = shape,
        color = if (enabled) color else color.copy(alpha = 0.45f),
        border = effectiveBorder,
        tonalElevation = tonalElevation
    ) {
        Box(contentAlignment = Alignment.Center, content = content)
    }
}

/**
 * Signature animated gradient CTA button with subtle shimmer sweep, hover lift,
 * spring bounce press/release, sound click, ripple, and haptic feedback.
 */
@Composable
fun BounceGradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    hapticsEnabled: Boolean = true,
    soundType: UiSoundType = UiSoundType.CLICK,
    colors: List<Color> = listOf(ElectricCyan, Color(0xFF14C8E8)),
    contentColor: Color = TextOnAccent,
    shape: Shape = RoundedCornerShape(16.dp),
    height: Dp = 52.dp,
    shimmer: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val config = LocalMotionConfig.current
    val sound = LocalUiSound.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val scale by animateFloatAsState(
        targetValue = when {
            !enabled -> 1f
            isPressed -> 0.93f
            isHovered -> 1.02f
            else -> 1f
        },
        animationSpec = MotionTokens.springBouncy(config.animationsEnabled, config.ultraSmooth),
        label = "gradient_btn_scale"
    )

    val runShimmer = shimmer && enabled && config.runAmbientLoops
    val shimmerShift = if (runShimmer) {
        val infinite = rememberInfiniteTransition(label = "btn_shimmer")
        val anim by infinite.animateFloat(
            initialValue = -1f,
            targetValue = 2f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = MotionTokens.EaseDecelerate),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer_shift"
        )
        anim
    } else -2f

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(height)
            .clip(shape)
            .background(
                brush = Brush.horizontalGradient(
                    colors = if (enabled) colors else colors.map { it.copy(alpha = 0.35f) }
                )
            )
            .then(
                if (runShimmer) {
                    Modifier.drawBehind {
                        val xStart = size.width * shimmerShift
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.24f),
                                    Color.Transparent
                                ),
                                start = Offset(xStart - size.width * 0.25f, 0f),
                                end = Offset(xStart + size.width * 0.25f, size.height)
                            )
                        )
                    }
                } else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White.copy(alpha = 0.35f)),
                enabled = enabled,
                onClick = {
                    sound?.play(soundType)
                    if (hapticsEnabled && config.hapticsEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onClick()
                }
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content
        )
    }
}

/**
 * Card with animated sweeping neon gradient border for featured AI tools.
 */
@Composable
fun AiGlowBorderCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    borderWidth: Dp = 1.5.dp,
    containerColor: Color = StudioSurface.copy(alpha = 0.94f),
    content: @Composable BoxScope.() -> Unit
) {
    val config = LocalMotionConfig.current
    val phase = if (config.runAmbientLoops) {
        val infinite = rememberInfiniteTransition(label = "ai_glow")
        val anim by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "glow_phase"
        )
        anim
    } else 0.3f

    val sweepBrush = Brush.linearGradient(
        colors = listOf(ElectricCyan, NeonCoral, SolarAmber, ElectricCyan),
        start = Offset(phase * 900f - 300f, 0f),
        end = Offset(phase * 900f + 400f, 450f)
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(sweepBrush)
            .padding(borderWidth)
            .clip(shape)
            .background(containerColor),
        content = content
    )
}

/**
 * Pulsing status dot indicating active AI / live recording / ready state.
 */
@Composable
fun PulseDot(
    color: Color = ElectricCyan,
    size: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val config = LocalMotionConfig.current
    val pulse = if (config.runAmbientLoops) {
        val infinite = rememberInfiniteTransition(label = "pulse_dot")
        val anim by infinite.animateFloat(
            initialValue = 0.65f,
            targetValue = 1.55f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = MotionTokens.EaseDecelerate),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dot_scale"
        )
        anim
    } else 1.0f

    Box(modifier = modifier.size(size * 2), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                }
                .clip(CircleShape)
                .background(color.copy(alpha = 0.28f))
        )
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(color)
        )
    }
}

/**
 * Animated audio/AI waveform visualizer bars (freezes gracefully when animations are disabled).
 */
@Composable
fun AnimatedWaveformBars(
    active: Boolean,
    barCount: Int = 22,
    modifier: Modifier = Modifier,
    colorStart: Color = ElectricCyan,
    colorEnd: Color = NeonCoral
) {
    val config = LocalMotionConfig.current
    val animate = active && config.animationsEnabled
    val phase = if (animate) {
        val infinite = rememberInfiniteTransition(label = "waveform")
        val anim by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(1600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
        anim
    } else 0.9f

    Canvas(modifier = modifier) {
        val barWidth = (size.width / (barCount * 1.75f)).coerceAtLeast(3f)
        val gap = (size.width - barWidth * barCount) / (barCount - 1).coerceAtLeast(1)
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val t = i.toFloat() / (barCount - 1).coerceAtLeast(1)
            val wave = if (active) {
                (0.28f + 0.68f * ((sin(phase + i * 0.55f) + 1f) / 2f) * (0.6f + 0.4f * sin(t * PI).toFloat()))
            } else {
                0.20f + 0.25f * sin(t * PI).toFloat()
            }
            val barH = (size.height * wave).coerceAtLeast(6f)
            val x = i * (barWidth + gap)
            val color = Color(
                red = colorStart.red + (colorEnd.red - colorStart.red) * t,
                green = colorStart.green + (colorEnd.green - colorStart.green) * t,
                blue = colorStart.blue + (colorEnd.blue - colorStart.blue) * t,
                alpha = if (active) 0.92f else 0.45f
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(x, centerY - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

/**
 * Animated circular viral hook score gauge.
 */
@Composable
fun ViralScoreRing(
    score: Int,
    size: Dp = 54.dp,
    strokeWidth: Dp = 5.dp,
    modifier: Modifier = Modifier
) {
    val config = LocalMotionConfig.current
    val safeScore = score.coerceIn(0, 100)
    var started by remember { mutableStateOf(!config.animationsEnabled) }
    LaunchedEffect(safeScore) { started = true }

    val animatedProgress by animateFloatAsState(
        targetValue = if (started) safeScore / 100f else 0f,
        animationSpec = MotionTokens.floatTween(750, config.animationsEnabled),
        label = "score_sweep"
    )
    val ringColor by animateColorAsState(
        targetValue = when {
            safeScore >= 85 -> ElectricCyan
            safeScore >= 70 -> SolarAmber
            safeScore > 0 -> NeonCoral
            else -> StudioOutline
        },
        animationSpec = if (config.animationsEnabled) tween(MotionTokens.DURATION_MEDIUM) else snap(),
        label = "ring_color"
    )

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            drawArc(
                color = StudioOutline.copy(alpha = 0.5f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Text(
            text = if (safeScore > 0) "$safeScore" else "--",
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = JetBrainsMonoFamily,
                fontSize = (size.value * 0.27f).sp,
                fontWeight = FontWeight.Bold
            ),
            color = TextPrimary
        )
    }
}

/**
 * Staggered entrance animation wrapper respecting low-end / animations toggle.
 */
@Composable
fun StaggeredFadeSlide(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val config = LocalMotionConfig.current
    var visible by remember { mutableStateOf(!config.animationsEnabled) }
    LaunchedEffect(config.animationsEnabled) {
        if (!config.animationsEnabled) {
            visible = true
        } else {
            delay((index * 45L).coerceAtMost(280L))
            visible = true
        }
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (config.animationsEnabled) {
            fadeIn(tween(MotionTokens.DURATION_MEDIUM, easing = MotionTokens.EaseStandard)) + slideInVertically(
                initialOffsetY = { it / 6 },
                animationSpec = MotionTokens.springGentle(true)
            )
        } else fadeIn(snap())
    ) {
        content()
    }
}

/**
 * Floating top animated toast banner with spring entrance, scale transition,
 * and automatic notification chime/error cue (deduplicated per toast id).
 */
@Composable
fun AnimatedToastBanner(
    event: ToastEvent?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = LocalMotionConfig.current
    val sound = LocalUiSound.current
    var lastSoundToastId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(event?.id) {
        if (event != null && event.id != lastSoundToastId) {
            lastSoundToastId = event.id
            sound?.play(if (event.isError) UiSoundType.ERROR else UiSoundType.SUCCESS)
        }
    }

    AnimatedVisibility(
        visible = event != null,
        modifier = modifier,
        enter = if (config.animationsEnabled) {
            slideInVertically(
                initialOffsetY = { -it * 2 },
                animationSpec = MotionTokens.springBouncy(true, config.ultraSmooth)
            ) + scaleIn(initialScale = 0.92f) + fadeIn(tween(180))
        } else fadeIn(snap()),
        exit = if (config.animationsEnabled) {
            slideOutVertically(targetOffsetY = { -it * 2 }) + scaleOut(targetScale = 0.92f) + fadeOut(tween(160))
        } else fadeOut(snap())
    ) {
        event?.let { toast ->
            val accent = if (toast.isError) CrimsonError else MintSuccess
            Surface(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = accent.copy(alpha = 0.25f)),
                        onClick = onDismiss
                    ),
                shape = RoundedCornerShape(16.dp),
                color = StudioSurfaceElevated.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                shadowElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (toast.isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = toast.message,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Custom animated floating studio bottom navigation bar with a REAL sliding
 * neon pill indicator, hover response, ripple, acoustic click, and safe navigation insets.
 */
@Composable
fun StudioBottomBar(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val config = LocalMotionConfig.current
    val sound = LocalUiSound.current
    val haptic = LocalHapticFeedback.current
    val tabs = AppTab.entries
    val selectedIndex = tabs.indexOf(currentTab).coerceAtLeast(0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, StudioOutline.copy(alpha = 0.85f), RoundedCornerShape(26.dp)),
            shape = RoundedCornerShape(26.dp),
            color = StudioSurface.copy(alpha = 0.95f),
            shadowElevation = 14.dp
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                val tabWidth = maxWidth / tabs.size
                val pillWidth = 56.dp
                val pillOffset by animateDpAsState(
                    targetValue = tabWidth * selectedIndex + (tabWidth - pillWidth) / 2f,
                    animationSpec = MotionTokens.springBouncy(config.animationsEnabled, config.ultraSmooth),
                    label = "nav_sliding_pill"
                )

                // Sliding active neon pill behind the selected tab icon
                Box(
                    modifier = Modifier
                        .offset(x = pillOffset, y = 6.dp)
                        .width(pillWidth)
                        .height(32.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.horizontalGradient(listOf(ElectricCyan, Color(0xFF19C6E6)))
                        )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val selected = tab == currentTab
                        val icon = when (tab) {
                            AppTab.STUDIO -> if (selected) Icons.Rounded.MovieCreation else Icons.Outlined.MovieCreation
                            AppTab.AI_EDIT -> if (selected) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome
                            AppTab.LIBRARY -> if (selected) Icons.Rounded.VideoLibrary else Icons.Outlined.VideoLibrary
                            AppTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
                        }
                        val iconTint by animateColorAsState(
                            targetValue = if (selected) TextOnAccent else TextSecondary,
                            animationSpec = if (config.animationsEnabled) tween(MotionTokens.DURATION_FAST) else snap(),
                            label = "nav_icon_tint"
                        )
                        val labelColor by animateColorAsState(
                            targetValue = if (selected) ElectricCyan else TextSecondary,
                            animationSpec = if (config.animationsEnabled) tween(MotionTokens.DURATION_FAST) else snap(),
                            label = "nav_label_color"
                        )
                        val interaction = remember { MutableInteractionSource() }
                        val pressed by interaction.collectIsPressedAsState()
                        val hovered by interaction.collectIsHoveredAsState()
                        val scale by animateFloatAsState(
                            targetValue = when {
                                pressed -> 0.90f
                                hovered -> 1.04f
                                else -> 1f
                            },
                            animationSpec = MotionTokens.springSnappy(config.animationsEnabled),
                            label = "nav_scale"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                }
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(
                                    interactionSource = interaction,
                                    indication = ripple(color = ElectricCyan.copy(alpha = 0.2f)),
                                    onClick = {
                                        if (!selected) {
                                            sound?.play(UiSoundType.TAB_SWITCH)
                                            if (hapticsEnabled && config.hapticsEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            onSelectTab(tab)
                                        } else {
                                            sound?.play(UiSoundType.SOFT_TAP)
                                        }
                                    }
                                )
                                .testTag("nav_tab_${tab.route}")
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier.height(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = tab.label,
                                    tint = iconTint,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    fontSize = 11.sp
                                ),
                                color = labelColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
