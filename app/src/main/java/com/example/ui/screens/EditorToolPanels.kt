package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AiClipSuggestion
import com.example.data.model.AiEditRecommendation
import com.example.data.model.AspectRatioOption
import com.example.data.model.CaptionStyle
import com.example.data.model.ExportQuality
import com.example.data.model.ExportState
import com.example.data.model.FilterPreset
import com.example.data.model.TimedCaption
import com.example.engine.VideoMediaEngine
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import com.example.ui.components.BounceGradientButton
import com.example.ui.components.BounceSurface
import com.example.ui.components.ViralScoreRing
import com.example.ui.motion.LocalMotionConfig
import com.example.ui.motion.LocalUiSound
import com.example.ui.motion.MotionSwitch
import com.example.ui.motion.MotionTokens
import com.example.ui.motion.ShimmerSkeletonCard
import com.example.ui.motion.SoundSlider
import com.example.ui.motion.UiSoundType
import com.example.ui.motion.LocalMotionConfig
import com.example.ui.motion.LocalUiSound
import com.example.ui.motion.MotionSwitch
import com.example.ui.motion.MotionTokens
import com.example.ui.motion.ShimmerSkeletonCard
import com.example.ui.motion.SoundSlider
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
import com.example.ui.viewmodel.AiTaskState

@Composable
fun TrimToolPanel(
    durationMs: Long,
    startMs: Long,
    endMs: Long,
    hapticsEnabled: Boolean,
    onRangeChange: (Long, Long) -> Unit,
    onJumpToPlayhead: () -> Unit
) {
    val safeDur = durationMs.coerceAtLeast(1000L).toFloat()
    val sF = startMs.toFloat().coerceIn(0f, safeDur)
    val eF = endMs.toFloat().coerceIn(sF, safeDur)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Rentang Potong Klip", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(
                    "Durasi: ${VideoMediaEngine.formatTimecode(endMs - startMs)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = ElectricCyan
                )
            }
        }
        item {
            RangeSlider(
                value = sF..eF,
                onValueChange = { range ->
                    val newS = range.start.toLong()
                    val newE = range.endInclusive.toLong().coerceAtLeast(newS + 1000L)
                    onRangeChange(newS, newE.coerceAtMost(durationMs))
                },
                valueRange = 0f..safeDur,
                colors = SliderDefaults.colors(
                    thumbColor = ElectricCyan,
                    activeTrackColor = ElectricCyan,
                    inactiveTrackColor = StudioOutline
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Mulai ${VideoMediaEngine.formatTimecode(startMs)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text("Akhir ${VideoMediaEngine.formatTimecode(endMs)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }
        item {
            Text("Preset Durasi Cepat", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("15d" to 15_000L, "30d" to 30_000L, "60d" to 60_000L, "Full" to durationMs).forEach { (lbl, len) ->
                    BounceSurface(
                        onClick = {
                            val newE = (startMs + len).coerceAtMost(durationMs)
                            val newS = if (len == durationMs) 0L else startMs
                            onRangeChange(newS, newE.coerceAtLeast(newS + 1000L))
                        },
                        hapticsEnabled = hapticsEnabled,
                        shape = RoundedCornerShape(12.dp),
                        color = StudioSurfaceElevated,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(lbl, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                BounceSurface(
                    onClick = { onRangeChange((startMs - 500L).coerceAtLeast(0L), endMs) },
                    hapticsEnabled = hapticsEnabled,
                    shape = RoundedCornerShape(12.dp),
                    color = StudioSurfaceElevated,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Mulai -0.5d", style = MaterialTheme.typography.labelSmall, color = ElectricCyan) }
                BounceSurface(
                    onClick = onJumpToPlayhead,
                    hapticsEnabled = hapticsEnabled,
                    shape = RoundedCornerShape(12.dp),
                    color = ElectricCyan.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Set Awal Disini", style = MaterialTheme.typography.labelSmall, color = ElectricCyan) }
                BounceSurface(
                    onClick = { onRangeChange(startMs, (endMs + 500L).coerceAtMost(durationMs)) },
                    hapticsEnabled = hapticsEnabled,
                    shape = RoundedCornerShape(12.dp),
                    color = StudioSurfaceElevated,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Akhir +0.5d", style = MaterialTheme.typography.labelSmall, color = NeonCoral) }
            }
        }
    }
}

@Composable
fun AiEditToolPanel(
    hasLocalVideo: Boolean,
    hapticsEnabled: Boolean,
    clipSuggestionsState: AiTaskState<List<AiClipSuggestion>>,
    editPlanState: AiTaskState<AiEditRecommendation>,
    frameAnalysisState: AiTaskState<String>,
    onRunViralScan: () -> Unit,
    onApplySuggestion: (AiClipSuggestion) -> Unit,
    onGenerateEditPlan: () -> Unit,
    onApplyEditPlan: (AiEditRecommendation) -> Unit,
    onAnalyzeFrame: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BounceGradientButton(
                    onClick = onRunViralScan,
                    hapticsEnabled = hapticsEnabled,
                    height = 48.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_ai_viral_scan_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = TextOnAccent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cari Hook", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = TextOnAccent)
                }
                BounceSurface(
                    onClick = onGenerateEditPlan,
                    hapticsEnabled = hapticsEnabled,
                    shape = RoundedCornerShape(14.dp),
                    color = NeonCoral.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, NeonCoral.copy(alpha = 0.55f)),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Auto Gaya Edit", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = NeonCoral)
                }
            }
        }

        if (hasLocalVideo) {
            item {
                BounceSurface(
                    onClick = onAnalyzeFrame,
                    hapticsEnabled = hapticsEnabled,
                    shape = RoundedCornerShape(14.dp),
                    color = SolarAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ImageSearch, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Analisa Visual Frame Asli (Multimodal AI)", style = MaterialTheme.typography.labelMedium, color = SolarAmber)
                    }
                }
            }
        }

        // Edit Plan result
        when (editPlanState) {
            AiTaskState.Loading -> item { AiInlineLoading("Menyusun gaya edit terbaik...") }
            is AiTaskState.Error -> item { AiInlineError(editPlanState.message) }
            is AiTaskState.Success -> item {
                val plan = editPlanState.data
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = StudioSurfaceElevated,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Rekomendasi AI Director", style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                            ViralScoreRing(score = plan.viralScore, size = 36.dp, strokeWidth = 3.dp)
                        }
                        Text(plan.pacingAdvice, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text(
                            "Filter: ${plan.recommendedFilter} • ${plan.recommendedSpeed}x • ${plan.recommendedCaptionStyle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                        BounceGradientButton(
                            onClick = { onApplyEditPlan(plan) },
                            hapticsEnabled = hapticsEnabled,
                            height = 48.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Terapkan Semua Pengaturan", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = TextOnAccent)
                        }
                    }
                }
            }
            else -> Unit
        }

        // Multimodal Frame analysis
        when (frameAnalysisState) {
            AiTaskState.Loading -> item { AiInlineLoading("Menganalisa komposisi frame asli...") }
            is AiTaskState.Streaming -> item {
                Surface(shape = RoundedCornerShape(14.dp), color = StudioSurfaceElevated, modifier = Modifier.fillMaxWidth()) {
                    Text(frameAnalysisState.partialText, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.padding(12.dp))
                }
            }
            is AiTaskState.Success -> item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StudioSurfaceElevated,
                    border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(frameAnalysisState.data, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.padding(12.dp))
                }
            }
            is AiTaskState.Error -> item { AiInlineError(frameAnalysisState.message) }
            else -> Unit
        }

        // Viral Hook Clip Suggestions
        when (clipSuggestionsState) {
            AiTaskState.Loading -> item { AiInlineLoading("Gemini sedang mencari momen hook viral...") }
            is AiTaskState.Error -> item { AiInlineError(clipSuggestionsState.message) }
            is AiTaskState.Success -> items(clipSuggestionsState.data, key = { it.id }) { sug ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = StudioSurfaceElevated,
                    border = BorderStroke(1.dp, StudioOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sug.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${sug.startSec}d - ${sug.endSec}d • Gaya ${sug.suggestedStyle}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan
                                )
                            }
                            ViralScoreRing(score = sug.viralScore, size = 38.dp, strokeWidth = 3.5.dp)
                        }
                        Text("\"${sug.hookLine}\"", style = MaterialTheme.typography.bodySmall, color = SolarAmber)
                        BounceSurface(
                            onClick = { onApplySuggestion(sug) },
                            hapticsEnabled = hapticsEnabled,
                            shape = RoundedCornerShape(12.dp),
                            color = ElectricCyan.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Terapkan Potongan Ini", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = ElectricCyan)
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}

@Composable
fun CaptionToolPanel(
    selectedStyle: CaptionStyle,
    watermark: String,
    captions: List<TimedCaption>,
    captionsAiState: AiTaskState<List<TimedCaption>>,
    defaultStartMs: Long,
    maxEndMs: Long,
    hapticsEnabled: Boolean,
    onSelectStyle: (CaptionStyle) -> Unit,
    onWatermarkChange: (String) -> Unit,
    onAddCaption: (String, Long, Long) -> Unit,
    onDeleteCaption: (String) -> Unit,
    onReorderCaption: (Int, Int) -> Unit,
    onGenerateAiCaptions: (String) -> Unit
) {
    var draftText by remember { mutableStateOf("") }
    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val rowHeightPx = with(LocalDensity.current) { 64.dp.toPx() }
    val haptic = LocalHapticFeedback.current
    val sound = LocalUiSound.current
    val config = LocalMotionConfig.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CaptionStyle.entries) { style ->
                    val sel = style == selectedStyle
                    BounceSurface(
                        onClick = { onSelectStyle(style) },
                        hapticsEnabled = hapticsEnabled,
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) ElectricCyan else StudioSurfaceElevated,
                        border = BorderStroke(1.dp, if (sel) ElectricCyan else StudioOutline),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(
                            style.displayName,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (sel) TextOnAccent else TextPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }
        }
        item {
            BounceGradientButton(
                onClick = { onGenerateAiCaptions(draftText) },
                hapticsEnabled = hapticsEnabled,
                height = 48.dp,
                colors = listOf(ElectricCyan, NeonCoral),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ObsidianBase, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Generate Subtitle Otomatis (AI)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = ObsidianBase)
            }
            if (captionsAiState is AiTaskState.Loading) {
                Spacer(Modifier.height(6.dp))
                AiInlineLoading("Menyusun subtitle sinkron...")
            } else if (captionsAiState is AiTaskState.Error) {
                Spacer(Modifier.height(6.dp))
                AiInlineError(captionsAiState.message)
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    placeholder = { Text("Tulis baris caption baru...", color = TextSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = StudioOutline,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.weight(1f)
                )
                BounceSurface(
                    onClick = {
                        if (draftText.isNotBlank()) {
                            onAddCaption(draftText, defaultStartMs, (defaultStartMs + 3000L).coerceAtMost(maxEndMs))
                            draftText = ""
                        }
                    },
                    hapticsEnabled = hapticsEnabled,
                    shape = RoundedCornerShape(12.dp),
                    color = ElectricCyan,
                    border = null,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Tambah caption", tint = TextOnAccent)
                }
            }
        }
        item {
            OutlinedTextField(
                value = watermark,
                onValueChange = onWatermarkChange,
                label = { Text("Watermark / Handle (@kamu)", color = TextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = StudioOutline,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (captions.size > 1) {
            item {
                Text(
                    "Tekan lama & seret caption untuk mengubah urutan",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
        itemsIndexed(captions, key = { _, it -> it.id }) { idx, cap ->
            val isDragging = idx == draggingIndex
            val liftScale by animateFloatAsState(
                targetValue = if (isDragging) 1.035f else 1f,
                animationSpec = MotionTokens.springBouncy(config.animationsEnabled, config.ultraSmooth),
                label = "caption_drag_scale"
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isDragging) StudioSurface else StudioSurfaceElevated,
                border = if (isDragging) BorderStroke(1.5.dp, ElectricCyan) else BorderStroke(1.dp, StudioOutline.copy(alpha = 0.5f)),
                shadowElevation = if (isDragging) 12.dp else 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(if (isDragging) 10f else 0f)
                    .graphicsLayer {
                        scaleX = liftScale
                        scaleY = liftScale
                        translationY = if (isDragging) dragOffsetY else 0f
                    }
                    .pointerInput(captions.size, idx) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                draggingIndex = idx
                                dragOffsetY = 0f
                                sound?.play(UiSoundType.DRAG_PICK)
                                if (config.hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            },
                            onDragEnd = {
                                draggingIndex = -1
                                dragOffsetY = 0f
                                sound?.play(UiSoundType.DRAG_DROP)
                            },
                            onDragCancel = {
                                draggingIndex = -1
                                dragOffsetY = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragOffsetY += dragAmount.y
                                val cur = draggingIndex
                                if (cur >= 0) {
                                    if (dragOffsetY > rowHeightPx * 0.7f && cur < captions.lastIndex) {
                                        onReorderCaption(cur, cur + 1)
                                        draggingIndex = cur + 1
                                        dragOffsetY -= rowHeightPx
                                        sound?.play(UiSoundType.SLIDER_TICK)
                                    } else if (dragOffsetY < -rowHeightPx * 0.7f && cur > 0) {
                                        onReorderCaption(cur, cur - 1)
                                        draggingIndex = cur - 1
                                        dragOffsetY += rowHeightPx
                                        sound?.play(UiSoundType.SLIDER_TICK)
                                    }
                                }
                            }
                        )
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragHandle,
                        contentDescription = "Seret untuk urutkan",
                        tint = if (isDragging) ElectricCyan else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${VideoMediaEngine.formatTimecode(cap.startMs)} - ${VideoMediaEngine.formatTimecode(cap.endMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                        Text(cap.text, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                    IconButton(onClick = { onDeleteCaption(cap.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus caption", tint = NeonCoral, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun FilterToolPanel(
    selected: FilterPreset,
    intensity: Float,
    hapticsEnabled: Boolean,
    onSelectFilter: (FilterPreset) -> Unit,
    onIntensityChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Color Grading & Filter", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(FilterPreset.entries) { preset ->
                val sel = preset == selected
                BounceSurface(
                    onClick = { onSelectFilter(preset) },
                    hapticsEnabled = hapticsEnabled,
                    shape = RoundedCornerShape(14.dp),
                    color = if (sel) StudioSurfaceElevated else ObsidianBase,
                    border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) ElectricCyan else StudioOutline),
                    modifier = Modifier.size(width = 74.dp, height = 82.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (preset == FilterPreset.ORIGINAL) StudioOutline
                                    else Color(preset.tintHex)
                                )
                        )
                        Text(
                            preset.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sel) ElectricCyan else TextSecondary
                        )
                    }
                }
            }
        }
        Column {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Intensitas Efek", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Text("${(intensity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
            }
            SoundSlider(
                value = intensity,
                onValueChange = onIntensityChange,
                valueRange = 0f..1f
            )
        }
    }
}

@Composable
fun AudioSpeedToolPanel(
    speed: Float,
    volume: Float,
    isMuted: Boolean,
    fadeIn: Boolean,
    fadeOut: Boolean,
    hapticsEnabled: Boolean,
    onSpeedChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onMuteToggle: (Boolean) -> Unit,
    onFadeInToggle: (Boolean) -> Unit,
    onFadeOutToggle: (Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Kecepatan Playback", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { sp ->
                    val sel = speed == sp
                    BounceSurface(
                        onClick = { onSpeedChange(sp) },
                        hapticsEnabled = hapticsEnabled,
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) ElectricCyan else StudioSurfaceElevated,
                        border = BorderStroke(1.dp, if (sel) ElectricCyan else StudioOutline),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(
                            "${sp}x",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (sel) TextOnAccent else TextPrimary
                        )
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = if (isMuted) NeonCoral else ElectricCyan
                    )
                    Text("Volume ${(volume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                }
                MotionSwitch(
                    checked = !isMuted,
                    onCheckedChange = { onMuteToggle(!it) }
                )
            }
            SoundSlider(
                value = if (isMuted) 0f else volume,
                onValueChange = { onVolumeChange(it); if (isMuted && it > 0f) onMuteToggle(false) },
                valueRange = 0f..1f
            )
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StudioSurfaceElevated,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Fade In", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        MotionSwitch(checked = fadeIn, onCheckedChange = onFadeInToggle)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StudioSurfaceElevated,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Fade Out", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        MotionSwitch(checked = fadeOut, onCheckedChange = onFadeOutToggle)
                    }
                }
            }
        }
    }
}

@Composable
fun RatioToolPanel(
    selected: AspectRatioOption,
    showSafeZone: Boolean,
    hapticsEnabled: Boolean,
    onSelect: (AspectRatioOption) -> Unit,
    onToggleSafeZone: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Format & Rasio Layar", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AspectRatioOption.entries.forEach { opt ->
                val sel = opt == selected
                BounceSurface(
                    onClick = { onSelect(opt) },
                    hapticsEnabled = hapticsEnabled,
                    shape = RoundedCornerShape(16.dp),
                    color = if (sel) ElectricCyan.copy(alpha = 0.16f) else StudioSurfaceElevated,
                    border = BorderStroke(if (sel) 1.5.dp else 1.dp, if (sel) ElectricCyan else StudioOutline),
                    modifier = Modifier
                        .weight(1f)
                        .height(82.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(opt.label, style = MaterialTheme.typography.titleSmall, color = if (sel) ElectricCyan else TextPrimary)
                        Text(opt.tag, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        Surface(shape = RoundedCornerShape(14.dp), color = StudioSurfaceElevated, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Garis Bantu Safe Zone", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text("Bantu atur posisi wajah & teks Reels/TikTok", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                MotionSwitch(checked = showSafeZone, onCheckedChange = onToggleSafeZone)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportBottomSheet(
    projectTitle: String,
    clipDurationMs: Long,
    defaultQuality: ExportQuality,
    exportState: ExportState,
    hapticsEnabled: Boolean,
    onStartExport: (ExportQuality) -> Unit,
    onSaveToGallery: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var quality by remember { mutableStateOf(defaultQuality) }

    ModalBottomSheet(
        onDismissRequest = { if (exportState !is ExportState.Exporting) onDismiss() },
        sheetState = sheetState,
        containerColor = StudioSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Export Klip MP4", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(
                        "$projectTitle • ${VideoMediaEngine.formatTimecode(clipDurationMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = TextSecondary)
                }
            }

            AnimatedContent(
                targetState = exportState,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                label = "export_state"
            ) { state ->
                when (state) {
                    ExportState.Idle -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ExportQuality.entries.forEach { q ->
                                val sel = q == quality
                                BounceSurface(
                                    onClick = { quality = q },
                                    hapticsEnabled = hapticsEnabled,
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (sel) ElectricCyan.copy(alpha = 0.14f) else StudioSurfaceElevated,
                                    border = BorderStroke(if (sel) 1.5.dp else 1.dp, if (sel) ElectricCyan else StudioOutline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(q.displayName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                            Text(q.note, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (sel) ElectricCyan else ObsidianBase
                                        ) {
                                            Text(
                                                q.badge,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (sel) TextOnAccent else TextSecondary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            BounceGradientButton(
                                onClick = { onStartExport(quality) },
                                hapticsEnabled = hapticsEnabled,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("confirm_export_mp4_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, tint = TextOnAccent)
                                Spacer(Modifier.width(8.dp))
                                Text("Mulai Export MP4", style = MaterialTheme.typography.labelLarge, color = TextOnAccent)
                            }
                        }
                    }

                    is ExportState.Exporting -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                progress = { state.progress },
                                color = ElectricCyan,
                                trackColor = StudioOutline,
                                strokeWidth = 6.dp,
                                modifier = Modifier.size(64.dp)
                            )
                            Text(state.stage, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            LinearProgressIndicator(
                                progress = { state.progress },
                                color = ElectricCyan,
                                trackColor = StudioOutline,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }

                    is ExportState.Completed -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MintSuccess.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, MintSuccess.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MintSuccess, modifier = Modifier.size(28.dp))
                                    Column {
                                        Text("Export Berhasil!", style = MaterialTheme.typography.titleSmall, color = MintSuccess)
                                        Text(
                                            "${state.fileName} • ${VideoMediaEngine.formatBytes(state.sizeBytes)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                BounceGradientButton(
                                    onClick = { VideoMediaEngine.shareVideo(context, state.outputPath, projectTitle) },
                                    hapticsEnabled = hapticsEnabled,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, tint = TextOnAccent, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Bagikan", style = MaterialTheme.typography.labelLarge, color = TextOnAccent)
                                }
                                BounceSurface(
                                    onClick = onSaveToGallery,
                                    enabled = state.savedToGalleryUri == null,
                                    hapticsEnabled = hapticsEnabled,
                                    shape = RoundedCornerShape(16.dp),
                                    color = StudioSurfaceElevated,
                                    modifier = Modifier.weight(1f).height(52.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.SaveAlt, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            if (state.savedToGalleryUri != null) "Tersimpan" else "Ke Galeri",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    is ExportState.Error -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = CrimsonError.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CrimsonError)
                                    Text(state.message, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                            }
                            BounceSurface(
                                onClick = onDismiss,
                                hapticsEnabled = hapticsEnabled,
                                shape = RoundedCornerShape(14.dp),
                                color = StudioSurfaceElevated,
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Tutup", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiInlineLoading(text: String) {
    ShimmerSkeletonCard(label = text, lines = 2)
}

@Composable
private fun AiInlineError(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CrimsonError.copy(alpha = 0.14f))
            .border(1.dp, CrimsonError.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(18.dp))
        Text(message, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
    }
}
