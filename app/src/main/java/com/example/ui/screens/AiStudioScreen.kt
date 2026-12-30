package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AiChatMessage
import com.example.data.model.AiClipSuggestion
import com.example.data.model.AiSocialPack
import com.example.ui.components.AiGlowBorderCard
import com.example.ui.components.AnimatedWaveformBars
import com.example.ui.components.BounceGradientButton
import com.example.ui.components.BounceSurface
import com.example.ui.components.PulseDot
import com.example.ui.components.ViralScoreRing
import com.example.ui.motion.LocalMotionConfig
import com.example.ui.motion.MotionTokens
import com.example.ui.motion.ShimmerSkeletonCard
import com.example.ui.motion.SlidingSegmentedTabs
import com.example.ui.motion.SoundSlider
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricCyan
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

private enum class AiSubTab(val label: String, val icon: ImageVector) {
    HOOKS("Hook Klip", Icons.Rounded.LocalFireDepartment),
    SCRIPT("Naskah", Icons.Rounded.Description),
    SOCIAL("Caption & Tag", Icons.Rounded.Tag),
    CHAT("Director", Icons.Rounded.ChatBubbleOutline)
}

@Composable
fun AiStudioScreen(
    hapticsEnabled: Boolean,
    clipSuggestionsState: AiTaskState<List<AiClipSuggestion>>,
    scriptState: AiTaskState<String>,
    socialPackState: AiTaskState<AiSocialPack>,
    chatMessages: List<AiChatMessage>,
    isChatStreaming: Boolean,
    chatError: String?,
    onGenerateHooks: (String, Int) -> Unit,
    onGenerateScript: (String, Int, String) -> Unit,
    onGenerateSocialPack: (String, String) -> Unit,
    onSendChat: (String) -> Unit,
    onCopiedToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeSubTab by remember { mutableStateOf(AiSubTab.HOOKS) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 12.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("AI Viral Studio", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("Editan cerdas, hook, naskah & strategi konten", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            PulseDot(color = ElectricCyan, size = 8.dp)
        }

        val motionConfig = LocalMotionConfig.current

        // Sliding Segmented Sub Tab Bar
        SlidingSegmentedTabs(
            items = AiSubTab.entries,
            selectedItem = activeSubTab,
            onSelect = { activeSubTab = it },
            labelProvider = { it.label },
            iconProvider = { it.icon },
            modifier = Modifier.testTag("ai_subtab_bar")
        )

        AnimatedContent(
            targetState = activeSubTab,
            transitionSpec = {
                if (motionConfig.animationsEnabled) {
                    fadeIn(tween(MotionTokens.DURATION_MEDIUM)) togetherWith fadeOut(tween(MotionTokens.DURATION_FAST))
                } else fadeIn(androidx.compose.animation.core.snap()) togetherWith fadeOut(androidx.compose.animation.core.snap())
            },
            modifier = Modifier.weight(1f),
            label = "ai_studio_panel"
        ) { tab ->
            when (tab) {
                AiSubTab.HOOKS -> HooksGeneratorPanel(
                    state = clipSuggestionsState,
                    hapticsEnabled = hapticsEnabled,
                    onGenerate = onGenerateHooks,
                    onCopied = onCopiedToast
                )
                AiSubTab.SCRIPT -> ScriptGeneratorPanel(
                    state = scriptState,
                    hapticsEnabled = hapticsEnabled,
                    onGenerate = onGenerateScript,
                    onCopied = onCopiedToast
                )
                AiSubTab.SOCIAL -> SocialPackPanel(
                    state = socialPackState,
                    hapticsEnabled = hapticsEnabled,
                    onGenerate = onGenerateSocialPack,
                    onCopied = onCopiedToast
                )
                AiSubTab.CHAT -> DirectorChatPanel(
                    messages = chatMessages,
                    isStreaming = isChatStreaming,
                    error = chatError,
                    hapticsEnabled = hapticsEnabled,
                    onSend = onSendChat
                )
            }
        }
    }
}

@Composable
private fun HooksGeneratorPanel(
    state: AiTaskState<List<AiClipSuggestion>>,
    hapticsEnabled: Boolean,
    onGenerate: (String, Int) -> Unit,
    onCopied: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var topic by remember { mutableStateOf("") }
    var durationSec by remember { mutableIntStateOf(120) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AiGlowBorderCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Generator Ide Potong Klip Viral", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        placeholder = { Text("Contoh: Podcast bisnis modal kecil untuk pemula...", color = TextSecondary) },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_hooks_topic_input")
                    )
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Estimasi durasi video sumber", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            Text("${durationSec} detik", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        }
                        SoundSlider(
                            value = durationSec.toFloat(),
                            onValueChange = { durationSec = it.toInt() },
                            valueRange = 30f..600f,
                            colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan, inactiveTrackColor = StudioOutline)
                        )
                    }
                    BounceGradientButton(
                        onClick = { onGenerate(topic, durationSec) },
                        enabled = topic.isNotBlank() && state !is AiTaskState.Loading,
                        hapticsEnabled = hapticsEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_hooks_generate_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = TextOnAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Cari 4 Hook Viral", style = MaterialTheme.typography.labelLarge, color = TextOnAccent)
                    }
                }
            }
        }
        when (state) {
            AiTaskState.Loading -> item { AiBigLoadingCard("Gemini merancang momen klip paling viral...") }
            is AiTaskState.Error -> item { AiErrorBanner(state.message) }
            is AiTaskState.Success -> items(state.data, key = { it.id }) { sug ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, StudioOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sug.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("${sug.startSec}d – ${sug.endSec}d • Style: ${sug.suggestedStyle}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                            }
                            ViralScoreRing(score = sug.viralScore, size = 44.dp, strokeWidth = 4.dp)
                        }
                        Text("\"${sug.hookLine}\"", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = SolarAmber)
                        if (sug.reason.isNotBlank()) {
                            Text(sug.reason, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString("${sug.title}\nHook: ${sug.hookLine}\nRentang: ${sug.startSec}d-${sug.endSec}d"))
                                onCopied("Hook disalin!")
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin hook", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun ScriptGeneratorPanel(
    state: AiTaskState<String>,
    hapticsEnabled: Boolean,
    onGenerate: (String, Int, String) -> Unit,
    onCopied: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var topic by remember { mutableStateOf("") }
    var dur by remember { mutableIntStateOf(30) }
    var tone by remember { mutableStateOf("Santai Viral") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Naskah & Storyboard Klip", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        placeholder = { Text("Topik video pendekmu...", color = TextSecondary) },
                        minLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(15, 30, 60).forEach { s ->
                            val sel = dur == s
                            BounceSurface(
                                onClick = { dur = s },
                                hapticsEnabled = hapticsEnabled,
                                shape = RoundedCornerShape(12.dp),
                                color = if (sel) ElectricCyan else StudioSurfaceElevated,
                                border = BorderStroke(1.dp, if (sel) ElectricCyan else StudioOutline),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("${s} detik", style = MaterialTheme.typography.labelMedium, color = if (sel) TextOnAccent else TextPrimary)
                            }
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("Santai Viral", "Edukasi Tajam", "Storytelling", "Enerjik Hype")) { t ->
                            val sel = tone == t
                            BounceSurface(
                                onClick = { tone = t },
                                hapticsEnabled = hapticsEnabled,
                                shape = RoundedCornerShape(12.dp),
                                color = if (sel) NeonCoral else StudioSurfaceElevated,
                                border = BorderStroke(1.dp, if (sel) NeonCoral else StudioOutline),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(t, style = MaterialTheme.typography.labelSmall, color = TextPrimary, modifier = Modifier.padding(horizontal = 12.dp))
                            }
                        }
                    }
                    BounceGradientButton(
                        onClick = { onGenerate(topic, dur, tone) },
                        enabled = topic.isNotBlank() && state !is AiTaskState.Loading,
                        hapticsEnabled = hapticsEnabled,
                        colors = listOf(ElectricCyan, NeonCoral),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ObsidianBase, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Buat Naskah Streaming", style = MaterialTheme.typography.labelLarge, color = ObsidianBase)
                    }
                }
            }
        }
        when (state) {
            AiTaskState.Loading -> item { AiBigLoadingCard("Menulis naskah & storyboard...") }
            is AiTaskState.Streaming -> item {
                Surface(shape = RoundedCornerShape(18.dp), color = StudioSurface, border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)), modifier = Modifier.fillMaxWidth()) {
                    Text(state.partialText, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.padding(16.dp))
                }
            }
            is AiTaskState.Success -> item {
                Surface(shape = RoundedCornerShape(18.dp), color = StudioSurface, border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(state.data, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        BounceSurface(
                            onClick = {
                                clipboard.setText(AnnotatedString(state.data))
                                onCopied("Naskah disalin!")
                            },
                            hapticsEnabled = hapticsEnabled,
                            shape = RoundedCornerShape(12.dp),
                            color = ElectricCyan.copy(alpha = 0.16f),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Salin Naskah", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                            }
                        }
                    }
                }
            }
            is AiTaskState.Error -> item { AiErrorBanner(state.message) }
            else -> Unit
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SocialPackPanel(
    state: AiTaskState<AiSocialPack>,
    hapticsEnabled: Boolean,
    onGenerate: (String, String) -> Unit,
    onCopied: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var topic by remember { mutableStateOf("") }
    var platform by remember { mutableStateOf("TikTok") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Paket Judul, Caption & Hashtag", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        placeholder = { Text("Deskripsikan klip atau tempel link video...", color = TextSecondary) },
                        minLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("TikTok", "Reels", "Shorts").forEach { p ->
                            val sel = platform == p
                            BounceSurface(
                                onClick = { platform = p },
                                hapticsEnabled = hapticsEnabled,
                                shape = RoundedCornerShape(12.dp),
                                color = if (sel) SolarAmber else StudioSurfaceElevated,
                                border = BorderStroke(1.dp, if (sel) SolarAmber else StudioOutline),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(p, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = if (sel) ObsidianBase else TextPrimary)
                            }
                        }
                    }
                    BounceGradientButton(
                        onClick = { onGenerate(topic, platform) },
                        enabled = topic.isNotBlank() && state !is AiTaskState.Loading,
                        hapticsEnabled = hapticsEnabled,
                        colors = listOf(SolarAmber, NeonCoral),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Tag, contentDescription = null, tint = ObsidianBase, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Generate Paket Upload", style = MaterialTheme.typography.labelLarge, color = ObsidianBase)
                    }
                }
            }
        }
        when (state) {
            AiTaskState.Loading -> item { AiBigLoadingCard("Meracik judul viral & hashtag terbaik...") }
            is AiTaskState.Error -> item { AiErrorBanner(state.message) }
            is AiTaskState.Success -> item {
                val pack = state.data
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Siap Upload!", style = MaterialTheme.typography.titleMedium, color = SolarAmber)
                                Text("Jam posting ideal: ${pack.bestTimeToPost}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                            }
                            ViralScoreRing(score = pack.hookScore, size = 46.dp, strokeWidth = 4.dp)
                        }
                        Text("Opsi Judul:", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        pack.titles.forEach { t ->
                            Text("• $t", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Text("Caption:", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        Text(pack.caption, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            pack.hashtags.forEach { tag ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ElectricCyan.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
                                ) {
                                    Text(tag, style = MaterialTheme.typography.labelSmall, color = ElectricCyan, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                        }
                        BounceGradientButton(
                            onClick = {
                                val combined = "${pack.titles.firstOrNull().orEmpty()}\n\n${pack.caption}\n\n${pack.hashtags.joinToString(" ")}"
                                clipboard.setText(AnnotatedString(combined))
                                onCopied("Paket upload disalin!")
                            },
                            hapticsEnabled = hapticsEnabled,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = TextOnAccent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Salin Caption & Hashtag", style = MaterialTheme.typography.labelLarge, color = TextOnAccent)
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun DirectorChatPanel(
    messages: List<AiChatMessage>,
    isStreaming: Boolean,
    error: String?,
    hapticsEnabled: Boolean,
    onSend: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(
                listOf(
                    "Bikin 3 hook pembuka pedas",
                    "Tips pacing biar gak diskip",
                    "Rekomendasi transisi viral",
                    "Cara naikkan watch time"
                )
            ) { quick ->
                BounceSurface(
                    onClick = { onSend(quick) },
                    hapticsEnabled = hapticsEnabled,
                    shape = RoundedCornerShape(14.dp),
                    color = StudioSurfaceElevated,
                    border = BorderStroke(1.dp, StudioOutline),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(quick, style = MaterialTheme.typography.labelSmall, color = ElectricCyan, modifier = Modifier.padding(horizontal = 12.dp))
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.84f)
                            .clip(
                                RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = if (msg.isUser) 18.dp else 4.dp,
                                    bottomEnd = if (msg.isUser) 4.dp else 18.dp
                                )
                            )
                            .background(
                                if (msg.isUser) Brush.horizontalGradient(listOf(ElectricCyan, ElectricCyan.copy(alpha = 0.85f)))
                                else Brush.horizontalGradient(listOf(StudioSurfaceElevated, StudioSurface))
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (msg.isUser) TextOnAccent else TextPrimary
                        )
                    }
                }
            }
            if (isStreaming) {
                item {
                    AnimatedWaveformBars(
                        active = true,
                        barCount = 12,
                        modifier = Modifier
                            .width(80.dp)
                            .height(22.dp)
                            .padding(start = 6.dp)
                    )
                }
            }
            if (error != null) {
                item { AiErrorBanner(error) }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Tanya strategi klip ke AI Director...", color = TextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                colors = fieldColors(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_chat_input")
            )
            BounceSurface(
                onClick = {
                    if (input.isNotBlank() && !isStreaming) {
                        onSend(input)
                        input = ""
                    }
                },
                enabled = input.isNotBlank() && !isStreaming,
                hapticsEnabled = hapticsEnabled,
                shape = CircleShape,
                color = ElectricCyan,
                border = null,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("ai_chat_send_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Kirim pesan", tint = TextOnAccent)
            }
        }
    }
}

@Composable
private fun AiBigLoadingCard(text: String) {
    ShimmerSkeletonCard(label = text, lines = 4)
}

@Composable
private fun AiErrorBanner(message: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CrimsonError.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CrimsonError)
            Text(message, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ElectricCyan,
    unfocusedBorderColor = StudioOutline,
    focusedContainerColor = ObsidianBase.copy(alpha = 0.55f),
    unfocusedContainerColor = ObsidianBase.copy(alpha = 0.55f),
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = ElectricCyan
)
