package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.motion.LocalUiSound
import com.example.ui.motion.UiSoundType
import com.example.ui.motion.LocalUiSound
import com.example.ui.motion.UiSoundType
import com.example.data.model.AiClipSuggestion
import com.example.data.model.AiEditRecommendation
import com.example.data.model.AspectRatioOption
import com.example.data.model.CaptionStyle
import com.example.data.model.ClipProject
import com.example.data.model.ExportQuality
import com.example.data.model.ExportState
import com.example.data.model.FilterPreset
import com.example.data.model.TimedCaption
import com.example.engine.VideoMediaEngine
import com.example.ui.components.AnimatedWaveformBars
import com.example.ui.components.BounceGradientButton
import com.example.ui.components.BounceSurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextOnAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AiTaskState
import kotlinx.coroutines.delay
import java.io.File

enum class EditorTool(val label: String, val icon: ImageVector) {
    TRIM("Potong", Icons.Rounded.ContentCut),
    AI("AI Edit", Icons.Rounded.AutoAwesome),
    TEXT("Caption", Icons.Rounded.Subtitles),
    FILTER("Filter", Icons.Rounded.Tune),
    AUDIO("Audio", Icons.Rounded.Speed),
    RATIO("Rasio", Icons.Rounded.AspectRatio)
}

@Composable
fun ClipEditorScreen(
    project: ClipProject,
    captions: List<TimedCaption>,
    filmstripFrames: List<Bitmap>,
    exportState: ExportState,
    defaultExportQuality: ExportQuality,
    hapticsEnabled: Boolean,
    clipSuggestionsState: AiTaskState<List<AiClipSuggestion>>,
    captionsAiState: AiTaskState<List<TimedCaption>>,
    editPlanState: AiTaskState<AiEditRecommendation>,
    frameAnalysisState: AiTaskState<String>,
    onBack: () -> Unit,
    onPickVideo: () -> Unit,
    onUpdateProject: ((ClipProject) -> ClipProject) -> Unit,
    onAddCaption: (String, Long, Long) -> Unit,
    onDeleteCaption: (String) -> Unit,
    onReorderCaption: (Int, Int) -> Unit,
    onRunViralScan: () -> Unit,
    onApplyClipSuggestion: (AiClipSuggestion) -> Unit,
    onGenerateCaptions: (String) -> Unit,
    onGenerateEditPlan: () -> Unit,
    onApplyEditPlan: (AiEditRecommendation) -> Unit,
    onAnalyzeFrame: (Long) -> Unit,
    onExport: (ExportQuality) -> Unit,
    onSaveToGallery: () -> Unit,
    onResetExport: () -> Unit
) {
    BackHandler { onBack() }

    var selectedTool by remember { mutableStateOf(EditorTool.TRIM) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentPositionMs by remember { mutableLongStateOf(project.trimStartMs) }
    var showExportSheet by remember { mutableStateOf(false) }

    val hasLocalVideo = remember(project.localVideoPath) {
        project.localVideoPath.isNotBlank() && File(project.localVideoPath).exists()
    }

    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    val safeDurationMs = project.durationMs.coerceAtLeast(15_000L)
    val safeStart = project.trimStartMs.coerceIn(0L, safeDurationMs)
    val safeEnd = project.trimEndMs.coerceIn((safeStart + 1000L).coerceAtMost(safeDurationMs), safeDurationMs)

    val aspectOption = runCatching { AspectRatioOption.valueOf(project.aspectRatio) }
        .getOrDefault(AspectRatioOption.PORTRAIT_9_16)
    val filterPreset = runCatching { FilterPreset.valueOf(project.filterPreset) }
        .getOrDefault(FilterPreset.ORIGINAL)
    val captionStyle = runCatching { CaptionStyle.valueOf(project.captionStyle) }
        .getOrDefault(CaptionStyle.HORMOZI)

    // Animated aspect ratio morph
    val animatedAspect by animateFloatAsState(
        targetValue = aspectOption.ratio.coerceIn(0.56f, 1.78f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "editor_aspect_ratio"
    )

    // Sync MediaPlayer playback params whenever speed/volume/mute changes
    LaunchedEffect(mediaPlayer, project.speed, project.volume, project.isMuted) {
        val mp = mediaPlayer ?: return@LaunchedEffect
        val vol = if (project.isMuted) 0f else project.volume.coerceIn(0f, 1f)
        runCatching { mp.setVolume(vol, vol) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                val params = PlaybackParams().apply {
                    speed = project.speed.coerceIn(0.5f, 2.0f)
                }
                if (mp.isPlaying) {
                    mp.playbackParams = params
                }
            }
        }
    }

    // Track live playhead & loop cleanly inside [trimStart, trimEnd]
    LaunchedEffect(isPlaying, safeStart, safeEnd, mediaPlayer) {
        while (isPlaying) {
            val mp = mediaPlayer
            if (mp != null) {
                runCatching {
                    val pos = mp.currentPosition.toLong()
                    currentPositionMs = pos
                    if (pos >= safeEnd) {
                        mp.seekTo(safeStart.toInt())
                        currentPositionMs = safeStart
                    }
                }
            } else {
                // Blueprint mode smooth simulated playhead for caption preview
                val next = currentPositionMs + (80 * project.speed).toLong()
                currentPositionMs = if (next >= safeEnd) safeStart else next
            }
            delay(65L)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                mediaPlayer?.stop()
                mediaPlayer?.release()
            }
            mediaPlayer = null
        }
    }

    val activeCaption = remember(captions, currentPositionMs) {
        captions.firstOrNull { currentPositionMs in it.startMs..it.endMs }
    }

    fun togglePlayback() {
        val mp = mediaPlayer
        if (mp != null) {
            if (isPlaying) {
                runCatching { mp.pause() }
                isPlaying = false
            } else {
                runCatching {
                    if (mp.currentPosition.toLong() !in safeStart until safeEnd) {
                        mp.seekTo(safeStart.toInt())
                    }
                    mp.start()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        mp.playbackParams = PlaybackParams().apply { speed = project.speed.coerceIn(0.5f, 2f) }
                    }
                }
                isPlaying = true
            }
        } else {
            isPlaying = !isPlaying
        }
    }

    fun seekTo(ms: Long) {
        val clamped = ms.coerceIn(0L, safeDurationMs)
        currentPositionMs = clamped
        runCatching { mediaPlayer?.seekTo(clamped.toInt()) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianDeep)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Top Editor Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("editor_back_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = TextPrimary)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${aspectOption.label} • ${project.speed}x • ${VideoMediaEngine.formatShortDuration(safeEnd - safeStart)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan
                )
            }
            BounceGradientButton(
                onClick = { showExportSheet = true },
                hapticsEnabled = hapticsEnabled,
                height = 48.dp,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("editor_export_button")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, tint = TextOnAccent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Export", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = TextOnAccent)
            }
        }

        // Video Preview Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.46f)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            val borderColor by animateColorAsState(
                targetValue = if (isPlaying) ElectricCyan.copy(alpha = 0.65f) else StudioOutline,
                animationSpec = tween(300),
                label = "preview_border"
            )

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(animatedAspect, matchHeightConstraintsFirst = true)
                    .clip(RoundedCornerShape(20.dp))
                    .background(ObsidianBase)
                    .border(1.5.dp, borderColor, RoundedCornerShape(20.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { togglePlayback() }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (hasLocalVideo) {
                    AndroidView(
                        factory = { viewCtx ->
                            TextureView(viewCtx).apply {
                                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                    override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                                        val surface = Surface(st)
                                        val mp = MediaPlayer().apply {
                                            setDataSource(project.localVideoPath)
                                            setSurface(surface)
                                            isLooping = true
                                            setOnPreparedListener { prepared ->
                                                prepared.seekTo(safeStart.toInt())
                                                val vol = if (project.isMuted) 0f else project.volume
                                                prepared.setVolume(vol, vol)
                                                mediaPlayer = prepared
                                            }
                                            prepareAsync()
                                        }
                                    }

                                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {}
                                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                                        runCatching {
                                            mediaPlayer?.stop()
                                            mediaPlayer?.release()
                                        }
                                        mediaPlayer = null
                                        return true
                                    }

                                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    // Blueprint / No Local Video state
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(listOf(StudioSurfaceElevated, ObsidianBase))
                            )
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        AnimatedWaveformBars(
                            active = isPlaying,
                            barCount = 16,
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(36.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Mode Blueprint AI",
                            style = MaterialTheme.typography.titleSmall,
                            color = SolarAmber,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Pilih video lokal agar preview & export MP4 aktif.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(10.dp))
                        BounceSurface(
                            onClick = onPickVideo,
                            hapticsEnabled = hapticsEnabled,
                            shape = RoundedCornerShape(12.dp),
                            color = ElectricCyan.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.VideoFile, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Muat Video", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                            }
                        }
                    }
                }

                // Live Filter Grading Overlay
                if (filterPreset != FilterPreset.ORIGINAL) {
                    val alpha = (filterPreset.tintAlpha * project.filterIntensity).coerceIn(0f, 0.55f)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(filterPreset.tintHex).copy(alpha = alpha))
                    )
                    if (filterPreset.vignetteAlpha > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.Black.copy(alpha = filterPreset.vignetteAlpha * project.filterIntensity)
                                        )
                                    )
                                )
                        )
                    }
                }

                // Safe Zone Overlay (Rule of Thirds + Reels/TikTok UI Guide)
                if (project.showSafeZone) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val guideColor = ElectricCyan.copy(alpha = 0.45f)
                        drawLine(guideColor, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), 1.5f)
                        drawLine(guideColor, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), 1.5f)
                        drawLine(guideColor, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), 1.5f)
                        drawLine(guideColor, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), 1.5f)
                        // Bottom TikTok safe zone
                        drawLine(NeonCoral.copy(alpha = 0.65f), Offset(0f, size.height * 0.80f), Offset(size.width, size.height * 0.80f), 2f)
                    }
                }

                // Optional Watermark Handle
                if (project.watermarkText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ObsidianBase.copy(alpha = 0.5f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = project.watermarkText,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary.copy(alpha = 0.88f),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Live Animated Caption Overlay
                AnimatedContent(
                    targetState = activeCaption?.text.orEmpty(),
                    transitionSpec = {
                        (scaleIn(initialScale = 0.85f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(tween(150)))
                            .togetherWith(scaleOut(targetScale = 0.92f) + fadeOut(tween(120)))
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp, vertical = 22.dp),
                    label = "live_caption_anim"
                ) { text ->
                    if (text.isNotBlank()) {
                        StyledCaptionOverlay(text = text, style = captionStyle)
                    }
                }

                // Play/Pause Morph Indicator on Pause
                AnimatedContent(
                    targetState = isPlaying,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(180)) },
                    label = "play_morph"
                ) { playing ->
                    if (!playing && hasLocalVideo) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(ObsidianBase.copy(alpha = 0.68f))
                                .border(1.5.dp, ElectricCyan.copy(alpha = 0.85f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Putar",
                                tint = ElectricCyan,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }
        }

        // Transport Controls + Filmstrip Timeline
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = VideoMediaEngine.formatTimecode(currentPositionMs),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = ElectricCyan
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BounceSurface(
                        onClick = { togglePlayback() },
                        hapticsEnabled = hapticsEnabled,
                        shape = CircleShape,
                        color = ElectricCyan,
                        border = null,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("editor_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Putar atau jeda",
                            tint = TextOnAccent,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Text(
                    text = VideoMediaEngine.formatTimecode(safeDurationMs),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = TextSecondary
                )
            }

            val sound = LocalUiSound.current
            // Filmstrip Timeline Bar with interactive tap & drag scrubbing
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioSurface)
                    .border(1.dp, StudioOutline, RoundedCornerShape(12.dp))
                    .pointerInput(safeDurationMs) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            seekTo((safeDurationMs * frac).toLong())
                            sound?.play(UiSoundType.SLIDER_TICK)
                        }
                    }
                    .pointerInput(safeDurationMs) {
                        detectHorizontalDragGestures(
                            onDragStart = { sound?.play(UiSoundType.DRAG_PICK) },
                            onDragEnd = { sound?.play(UiSoundType.DRAG_DROP) },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                seekTo((safeDurationMs * frac).toLong())
                                sound?.play(UiSoundType.SLIDER_TICK)
                            }
                        )
                    }
            ) {
                // Extracted video frames strip
                if (filmstripFrames.isNotEmpty()) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        filmstripFrames.forEach { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                } else {
                    AnimatedWaveformBars(
                        active = isPlaying,
                        barCount = 34,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }

                // Dimmed excluded regions + highlighted trim window + playhead
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val startFrac = (safeStart.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
                    val endFrac = (safeEnd.toFloat() / safeDurationMs.toFloat()).coerceIn(startFrac, 1f)
                    val playFrac = (currentPositionMs.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)

                    val sx = size.width * startFrac
                    val ex = size.width * endFrac
                    val px = size.width * playFrac

                    drawRect(Color.Black.copy(alpha = 0.62f), Offset.Zero, androidx.compose.ui.geometry.Size(sx, size.height))
                    drawRect(Color.Black.copy(alpha = 0.62f), Offset(ex, 0f), androidx.compose.ui.geometry.Size(size.width - ex, size.height))

                    // Selected trim borders
                    drawLine(ElectricCyan, Offset(sx, 0f), Offset(sx, size.height), strokeWidth = 6f)
                    drawLine(NeonCoral, Offset(ex, 0f), Offset(ex, size.height), strokeWidth = 6f)
                    drawLine(ElectricCyan, Offset(sx, 2f), Offset(ex, 2f), strokeWidth = 4f)
                    drawLine(ElectricCyan, Offset(sx, size.height - 2f), Offset(ex, size.height - 2f), strokeWidth = 4f)

                    // Playhead
                    drawLine(Color.White, Offset(px, 0f), Offset(px, size.height), strokeWidth = 4f)
                }
            }
        }

        // Tool Tab Dock
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(EditorTool.entries) { tool ->
                val selected = tool == selectedTool
                val bg by animateColorAsState(
                    targetValue = if (selected) ElectricCyan.copy(alpha = 0.18f) else StudioSurface,
                    label = "tool_bg"
                )
                val border by animateColorAsState(
                    targetValue = if (selected) ElectricCyan else StudioOutline.copy(alpha = 0.6f),
                    label = "tool_border"
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) ElectricCyan else TextSecondary,
                    label = "tool_fg"
                )
                BounceSurface(
                    onClick = { selectedTool = tool },
                    hapticsEnabled = hapticsEnabled,
                    shape = RoundedCornerShape(14.dp),
                    color = bg,
                    border = BorderStroke(1.dp, border),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("editor_tool_${tool.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(tool.icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                        Text(tool.label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = fg)
                    }
                }
            }
        }

        // Active Tool Panel
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.38f)
                .navigationBarsPadding(),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioOutline.copy(alpha = 0.7f))
        ) {
            AnimatedContent(
                targetState = selectedTool,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "editor_panel_switch"
            ) { tool ->
                when (tool) {
                    EditorTool.TRIM -> TrimToolPanel(
                        durationMs = safeDurationMs,
                        startMs = safeStart,
                        endMs = safeEnd,
                        hapticsEnabled = hapticsEnabled,
                        onRangeChange = { s, e ->
                            onUpdateProject { it.copy(trimStartMs = s, trimEndMs = e) }
                            seekTo(s)
                        },
                        onJumpToPlayhead = {
                            onUpdateProject { it.copy(trimStartMs = currentPositionMs.coerceAtMost(safeEnd - 1000L)) }
                        }
                    )

                    EditorTool.AI -> AiEditToolPanel(
                        hasLocalVideo = hasLocalVideo,
                        hapticsEnabled = hapticsEnabled,
                        clipSuggestionsState = clipSuggestionsState,
                        editPlanState = editPlanState,
                        frameAnalysisState = frameAnalysisState,
                        onRunViralScan = onRunViralScan,
                        onApplySuggestion = {
                            onApplyClipSuggestion(it)
                            seekTo(it.startSec * 1000L)
                        },
                        onGenerateEditPlan = onGenerateEditPlan,
                        onApplyEditPlan = onApplyEditPlan,
                        onAnalyzeFrame = { onAnalyzeFrame(currentPositionMs) }
                    )

                    EditorTool.TEXT -> CaptionToolPanel(
                        selectedStyle = captionStyle,
                        watermark = project.watermarkText,
                        captions = captions,
                        captionsAiState = captionsAiState,
                        defaultStartMs = currentPositionMs.coerceIn(safeStart, (safeEnd - 1500L).coerceAtLeast(safeStart)),
                        maxEndMs = safeEnd,
                        hapticsEnabled = hapticsEnabled,
                        onSelectStyle = { style -> onUpdateProject { it.copy(captionStyle = style.name) } },
                        onWatermarkChange = { wm -> onUpdateProject { it.copy(watermarkText = wm) } },
                        onAddCaption = onAddCaption,
                        onDeleteCaption = onDeleteCaption,
                        onReorderCaption = onReorderCaption,
                        onGenerateAiCaptions = onGenerateCaptions
                    )

                    EditorTool.FILTER -> FilterToolPanel(
                        selected = filterPreset,
                        intensity = project.filterIntensity,
                        hapticsEnabled = hapticsEnabled,
                        onSelectFilter = { f -> onUpdateProject { it.copy(filterPreset = f.name) } },
                        onIntensityChange = { v -> onUpdateProject { it.copy(filterIntensity = v) } }
                    )

                    EditorTool.AUDIO -> AudioSpeedToolPanel(
                        speed = project.speed,
                        volume = project.volume,
                        isMuted = project.isMuted,
                        fadeIn = project.fadeIn,
                        fadeOut = project.fadeOut,
                        hapticsEnabled = hapticsEnabled,
                        onSpeedChange = { s -> onUpdateProject { it.copy(speed = s) } },
                        onVolumeChange = { v -> onUpdateProject { it.copy(volume = v) } },
                        onMuteToggle = { m -> onUpdateProject { it.copy(isMuted = m) } },
                        onFadeInToggle = { fi -> onUpdateProject { it.copy(fadeIn = fi) } },
                        onFadeOutToggle = { fo -> onUpdateProject { it.copy(fadeOut = fo) } }
                    )

                    EditorTool.RATIO -> RatioToolPanel(
                        selected = aspectOption,
                        showSafeZone = project.showSafeZone,
                        hapticsEnabled = hapticsEnabled,
                        onSelect = { r -> onUpdateProject { it.copy(aspectRatio = r.name) } },
                        onToggleSafeZone = { sz -> onUpdateProject { it.copy(showSafeZone = sz) } }
                    )
                }
            }
        }
    }

    if (showExportSheet) {
        ExportBottomSheet(
            projectTitle = project.title,
            clipDurationMs = (safeEnd - safeStart).coerceAtLeast(0L),
            defaultQuality = defaultExportQuality,
            exportState = exportState,
            hapticsEnabled = hapticsEnabled,
            onStartExport = onExport,
            onSaveToGallery = onSaveToGallery,
            onDismiss = {
                showExportSheet = false
                if (exportState is ExportState.Completed || exportState is ExportState.Error) {
                    onResetExport()
                }
            }
        )
    }
}

@Composable
private fun StyledCaptionOverlay(text: String, style: CaptionStyle) {
    when (style) {
        CaptionStyle.HORMOZI -> {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianBase.copy(alpha = 0.72f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = text.uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    ),
                    color = SolarAmber,
                    textAlign = TextAlign.Center
                )
            }
        }

        CaptionStyle.KARAOKE -> {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.horizontalGradient(listOf(NeonCoral.copy(alpha = 0.9f), SolarAmber.copy(alpha = 0.9f))))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = ObsidianBase,
                    textAlign = TextAlign.Center
                )
            }
        }

        CaptionStyle.NEON_GLOW -> {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianBase.copy(alpha = 0.8f))
                    .border(1.5.dp, ElectricCyan, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = ElectricCyan,
                    textAlign = TextAlign.Center
                )
            }
        }

        CaptionStyle.MINIMAL -> {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.88f))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = ObsidianBase,
                    textAlign = TextAlign.Center
                )
            }
        }

        CaptionStyle.PUNCH_POP -> {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(NeonCoral)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = text.uppercase(),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
