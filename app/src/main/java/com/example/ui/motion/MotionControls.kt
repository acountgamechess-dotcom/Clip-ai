package com.example.ui.motion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextOnAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs

/**
 * Sliding segmented tab bar with a smooth spring-animated active pill indicator,
 * hover glow, ripple effect, sound feedback, and optional haptics.
 */
@Composable
fun <T> SlidingSegmentedTabs(
    items: List<T>,
    selectedItem: T,
    onSelect: (T) -> Unit,
    labelProvider: (T) -> String,
    modifier: Modifier = Modifier,
    iconProvider: ((T) -> ImageVector)? = null,
    containerColor: Color = StudioSurface,
    indicatorColor: Color = ElectricCyan,
    selectedTextColor: Color = TextOnAccent,
    unselectedTextColor: Color = TextSecondary
) {
    val config = LocalMotionConfig.current
    val sound = LocalUiSound.current
    val haptic = LocalHapticFeedback.current
    val selectedIndex = items.indexOf(selectedItem).coerceAtLeast(0)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .border(1.dp, StudioOutline.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .padding(4.dp)
    ) {
        val count = items.size.coerceAtLeast(1)
        val tabWidth = maxWidth / count
        val indicatorOffset by animateDpAsState(
            targetValue = tabWidth * selectedIndex,
            animationSpec = MotionTokens.springBouncy(config.animationsEnabled, config.ultraSmooth),
            label = "sliding_tab_offset"
        )

        // Sliding pill indicator behind labels
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(tabWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(indicatorColor, indicatorColor.copy(alpha = 0.86f))
                    )
                )
        )

        Row(modifier = Modifier.fillMaxSize()) {
            items.forEach { item ->
                val selected = item == selectedItem
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val hovered by interaction.collectIsHoveredAsState()
                val scale by animateFloatAsState(
                    targetValue = when {
                        pressed -> 0.94f
                        hovered -> 1.02f
                        else -> 1f
                    },
                    animationSpec = MotionTokens.springSnappy(config.animationsEnabled),
                    label = "tab_item_scale"
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) selectedTextColor else unselectedTextColor,
                    animationSpec = if (config.animationsEnabled) tween(MotionTokens.DURATION_FAST) else snap(),
                    label = "tab_item_fg"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .scale(scale)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(
                            interactionSource = interaction,
                            indication = ripple(color = if (selected) Color.White.copy(alpha = 0.25f) else ElectricCyan.copy(alpha = 0.2f)),
                            onClick = {
                                if (!selected) {
                                    sound?.play(UiSoundType.TAB_SWITCH)
                                    if (config.hapticsEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSelect(item)
                                }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        val icon = iconProvider?.invoke(item)
                        if (icon != null) {
                            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
                        }
                        Text(
                            text = labelProvider(item),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Smooth dropdown expand & collapse card with rotating chevron, spring size animation,
 * fade content transition, haptic tick, and open/close acoustic cues.
 */
@Composable
fun ExpandableMotionCard(
    title: String,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    initiallyExpanded: Boolean = false,
    accentColor: Color = ElectricCyan,
    containerColor: Color = StudioSurface,
    shape: Shape = RoundedCornerShape(20.dp),
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val config = LocalMotionConfig.current
    val sound = LocalUiSound.current
    val haptic = LocalHapticFeedback.current
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()

    val chevronAngle by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = MotionTokens.springBouncy(config.animationsEnabled, config.ultraSmooth),
        label = "dropdown_chevron"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            expanded -> accentColor.copy(alpha = 0.55f)
            hovered -> accentColor.copy(alpha = 0.35f)
            else -> StudioOutline
        },
        animationSpec = if (config.animationsEnabled) tween(MotionTokens.DURATION_FAST) else snap(),
        label = "dropdown_border"
    )
    val headerScale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = MotionTokens.springSnappy(config.animationsEnabled),
        label = "dropdown_press"
    )

    Surface(
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (config.animationsEnabled) {
                    Modifier.animateContentSize(
                        animationSpec = MotionTokens.springGentle(true)
                    )
                } else Modifier
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(headerScale)
                    .clickable(
                        interactionSource = interaction,
                        indication = ripple(color = accentColor.copy(alpha = 0.22f)),
                        onClick = {
                            val next = !expanded
                            expanded = next
                            sound?.play(if (next) UiSoundType.DROPDOWN_OPEN else UiSoundType.DROPDOWN_CLOSE)
                            if (config.hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (leadingIcon != null) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accentColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(leadingIcon, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    if (!subtitle.isNullOrBlank()) {
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "Ciutkan" else "Perluas",
                    tint = if (expanded) accentColor else TextSecondary,
                    modifier = Modifier.rotate(chevronAngle)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = if (config.animationsEnabled) {
                    fadeIn(tween(MotionTokens.DURATION_MEDIUM)) + expandVertically(MotionTokens.springGentle(true))
                } else fadeIn(snap()),
                exit = if (config.animationsEnabled) {
                    fadeOut(tween(MotionTokens.DURATION_FAST)) + shrinkVertically(MotionTokens.springSnappy(true))
                } else fadeOut(snap())
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    content = content
                )
            }
        }
    }
}

/**
 * Modal pop-up dialog with smooth spring scale + fade entrance/exit transition.
 */
@Composable
fun MotionScaleDialog(
    onDismissRequest: () -> Unit,
    containerColor: Color = StudioSurfaceElevated,
    shape: Shape = RoundedCornerShape(24.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val config = LocalMotionConfig.current
    var visible by remember { mutableStateOf(!config.animationsEnabled) }
    LaunchedEffect(Unit) { visible = true }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = if (config.animationsEnabled) {
                scaleIn(
                    initialScale = 0.86f,
                    animationSpec = MotionTokens.springBouncy(true, config.ultraSmooth)
                ) + fadeIn(tween(MotionTokens.DURATION_FAST))
            } else fadeIn(snap()),
            exit = if (config.animationsEnabled) {
                scaleOut(targetScale = 0.90f, animationSpec = tween(120)) + fadeOut(tween(120))
            } else fadeOut(snap())
        ) {
            Surface(
                shape = shape,
                color = containerColor,
                border = BorderStroke(1.dp, StudioOutline.copy(alpha = 0.9f)),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )
            }
        }
    }
}

/**
 * Smooth shimmer loading skeleton card optimized to stop redrawing when animations are off.
 */
@Composable
fun ShimmerSkeletonCard(
    label: String,
    lines: Int = 3,
    modifier: Modifier = Modifier
) {
    val config = LocalMotionConfig.current
    val shift = if (config.animationsEnabled) {
        val infinite = rememberInfiniteTransition(label = "skeleton_shimmer")
        val anim by infinite.animateFloat(
            initialValue = -0.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (config.ultraSmooth) 1350 else 1900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer_x"
        )
        anim
    } else 0.5f

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
            repeat(lines) { idx ->
                val widthFrac = when (idx % 3) {
                    0 -> 0.92f
                    1 -> 0.72f
                    else -> 0.54f
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(widthFrac)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(StudioSurfaceElevated)
                        .then(
                            if (config.animationsEnabled) {
                                Modifier.drawBehind {
                                    val x = size.width * shift
                                    drawRect(
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.White.copy(alpha = 0.14f),
                                                Color.Transparent
                                            ),
                                            start = Offset(x - size.width * 0.35f, 0f),
                                            end = Offset(x + size.width * 0.35f, size.height)
                                        )
                                    )
                                }
                            } else Modifier
                        )
                )
            }
        }
    }
}

/**
 * Slider with subtle throttled acoustic ticks and haptic feedback on meaningful steps.
 */
@Composable
fun SoundSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    tickStepFraction: Float = 0.08f,
    colors: SliderColors = SliderDefaults.colors(
        thumbColor = ElectricCyan,
        activeTrackColor = ElectricCyan,
        inactiveTrackColor = StudioOutline
    )
) {
    val config = LocalMotionConfig.current
    val sound = LocalUiSound.current
    val haptic = LocalHapticFeedback.current
    var lastTickNorm by remember { mutableFloatStateOf(-1f) }
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)

    Slider(
        value = value,
        onValueChange = { next ->
            val norm = ((next - valueRange.start) / span).coerceIn(0f, 1f)
            if (lastTickNorm < 0f || abs(norm - lastTickNorm) >= tickStepFraction) {
                lastTickNorm = norm
                sound?.play(UiSoundType.SLIDER_TICK)
                if (config.hapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }
            onValueChange(next)
        },
        onValueChangeFinished = { lastTickNorm = -1f },
        valueRange = valueRange,
        colors = colors,
        modifier = modifier
    )
}

/**
 * Toggle switch with realistic on/off click sound and subtle haptic feedback.
 */
@Composable
fun MotionSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    colors: SwitchColors = SwitchDefaults.colors(
        checkedThumbColor = TextOnAccent,
        checkedTrackColor = ElectricCyan,
        uncheckedTrackColor = StudioSurfaceElevated
    )
) {
    val config = LocalMotionConfig.current
    val sound = LocalUiSound.current
    val haptic = LocalHapticFeedback.current
    Switch(
        checked = checked,
        onCheckedChange = { next ->
            sound?.play(if (next) UiSoundType.TOGGLE_ON else UiSoundType.TOGGLE_OFF)
            if (config.hapticsEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onCheckedChange(next)
        },
        colors = colors,
        modifier = modifier
    )
}
