package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DownloadState
import com.example.data.model.LinkInspection
import com.example.engine.VideoMediaEngine
import com.example.ui.components.AnimatedWaveformBars
import com.example.ui.components.BounceGradientButton
import com.example.ui.components.BounceSurface
import com.example.ui.motion.ExpandableMotionCard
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportLinkSheet(
    urlText: String,
    downloadState: DownloadState,
    hapticsEnabled: Boolean,
    onUrlChange: (String) -> Unit,
    onStartDownload: (String) -> Unit,
    onCancelDownload: () -> Unit,
    onCreateBlueprint: (LinkInspection) -> Unit,
    onPickLocalVideo: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val config = LocalMotionConfig.current
    val sound = LocalUiSound.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current

    fun openExternalUrl(raw: String) {
        val candidate = raw.trim().let {
            if (it.startsWith("http://", true) || it.startsWith("https://", true)) it else "https://$it"
        }
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(candidate)))
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (downloadState !is DownloadState.Downloading) onDismiss()
        },
        sheetState = sheetState,
        containerColor = StudioSurface,
        contentColor = TextPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ElectricCyan.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Auto-Download Tautan",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "MP4, Google Drive, Dropbox & Video Web",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                IconButton(
                    onClick = {
                        sound?.play(UiSoundType.SOFT_TAP)
                        if (downloadState is DownloadState.Downloading) onCancelDownload()
                        onDismiss()
                    }
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = TextSecondary)
                }
            }

            // Supported source badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("MP4 / MOV", "GDrive", "Dropbox", "Web Video", "Galeri").forEach { badge ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = StudioSurfaceElevated,
                        border = BorderStroke(1.dp, StudioOutline.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // URL Input + Clear + Paste Button
            OutlinedTextField(
                value = urlText,
                onValueChange = onUrlChange,
                placeholder = {
                    Text(
                        "https://...video.mp4, Google Drive, atau Dropbox",
                        color = TextSecondary.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = true,
                enabled = downloadState !is DownloadState.Downloading && downloadState !is DownloadState.Inspecting,
                leadingIcon = {
                    Icon(Icons.Rounded.Link, contentDescription = null, tint = ElectricCyan)
                },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (urlText.isNotBlank() && downloadState !is DownloadState.Downloading) {
                            IconButton(
                                onClick = {
                                    sound?.play(UiSoundType.SOFT_TAP)
                                    onUrlChange("")
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = "Hapus tautan",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                sound?.play(UiSoundType.CLICK)
                                val pasted = clipboard.getText()?.text.orEmpty()
                                if (pasted.isNotBlank()) onUrlChange(pasted.trim())
                            },
                            modifier = Modifier.testTag("paste_clipboard_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = "Tempel dari clipboard",
                                tint = ElectricCyan
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = StudioOutline,
                    focusedContainerColor = ObsidianBase.copy(alpha = 0.6f),
                    unfocusedContainerColor = ObsidianBase.copy(alpha = 0.6f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = ElectricCyan
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("import_url_input")
            )

            // Dynamic animated download state panel
            AnimatedContent(
                targetState = downloadState,
                transitionSpec = {
                    if (config.animationsEnabled) {
                        fadeIn(tween(MotionTokens.DURATION_MEDIUM)) togetherWith fadeOut(tween(MotionTokens.DURATION_FAST))
                    } else fadeIn(snap()) togetherWith fadeOut(snap())
                },
                label = "download_state_anim"
            ) { state ->
                when (state) {
                    DownloadState.Idle -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            BounceGradientButton(
                                onClick = { onStartDownload(urlText) },
                                enabled = urlText.isNotBlank(),
                                hapticsEnabled = hapticsEnabled,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("start_auto_download_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, tint = TextOnAccent, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Deteksi & Auto-Download",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextOnAccent
                                )
                            }
                            BounceSurface(
                                onClick = onPickLocalVideo,
                                hapticsEnabled = hapticsEnabled,
                                shape = RoundedCornerShape(16.dp),
                                color = StudioSurfaceElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.VideoFile, contentDescription = null, tint = NeonCoral, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Atau Pilih Video dari Galeri",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }

                    is DownloadState.Inspecting -> {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = StudioSurfaceElevated,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = ElectricCyan,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(28.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Memeriksa tautan...", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(
                                        "Mendeteksi stream MP4, Google Drive, Dropbox, atau video HTML5",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    is DownloadState.Downloading -> {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = StudioSurfaceElevated,
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(86.dp)) {
                                    if (state.progress >= 0f) {
                                        CircularProgressIndicator(
                                            progress = { state.progress },
                                            color = ElectricCyan,
                                            trackColor = StudioOutline,
                                            strokeWidth = 7.dp,
                                            modifier = Modifier.size(86.dp)
                                        )
                                        Text(
                                            text = "${(state.progress * 100).toInt()}%",
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                            color = ElectricCyan
                                        )
                                    } else {
                                        CircularProgressIndicator(
                                            color = ElectricCyan,
                                            strokeWidth = 7.dp,
                                            modifier = Modifier.size(86.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = state.fileName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(VideoMediaEngine.formatBytes(state.downloadedBytes))
                                        if (state.totalBytes > 0) {
                                            append(" / ")
                                            append(VideoMediaEngine.formatBytes(state.totalBytes))
                                        }
                                        if (state.speedBytesPerSec > 0) {
                                            append("  •  ")
                                            append(VideoMediaEngine.formatBytes(state.speedBytesPerSec))
                                            append("/dtk")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                AnimatedWaveformBars(
                                    active = true,
                                    barCount = 24,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(24.dp)
                                )
                                BounceSurface(
                                    onClick = onCancelDownload,
                                    hapticsEnabled = hapticsEnabled,
                                    color = CrimsonError.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Text(
                                        text = "Batalkan Unduhan",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CrimsonError
                                    )
                                }
                            }
                        }
                    }

                    is DownloadState.PlatformLinkNotice -> {
                        val info = state.inspection
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = StudioSurfaceElevated,
                            border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Info, contentDescription = null, tint = SolarAmber)
                                    Column {
                                        Text(
                                            text = "Tautan ${info.platform} Terdeteksi",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = SolarAmber
                                        )
                                        Text(
                                            text = info.suggestedTitle,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = TextPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Text(
                                    text = info.noticeReason.ifBlank {
                                        "Tautan ini tidak menyediakan file MP4 langsung di perangkat. Kamu bisa membuat Blueprint AI, membuka di browser, atau memilih file video dari Galeri."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                BounceGradientButton(
                                    onClick = { onCreateBlueprint(info) },
                                    hapticsEnabled = hapticsEnabled,
                                    colors = listOf(SolarAmber, NeonCoral),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("create_ai_blueprint_button")
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ObsidianBase, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Buat Blueprint & Analisa AI",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ObsidianBase
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    BounceSurface(
                                        onClick = { openExternalUrl(info.rawUrl) },
                                        hapticsEnabled = hapticsEnabled,
                                        color = StudioSurface,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Browser", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                        }
                                    }
                                    BounceSurface(
                                        onClick = onPickLocalVideo,
                                        hapticsEnabled = hapticsEnabled,
                                        color = StudioSurface,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.VideoFile, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Galeri", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    is DownloadState.Success -> {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MintSuccess.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MintSuccess.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MintSuccess, modifier = Modifier.size(28.dp))
                                Column {
                                    Text("Video Berhasil Diunduh!", style = MaterialTheme.typography.titleSmall, color = MintSuccess)
                                    Text("Membuka studio editor...", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }
                    }

                    is DownloadState.Error -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            BounceGradientButton(
                                onClick = { onStartDownload(urlText) },
                                hapticsEnabled = hapticsEnabled,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Coba Lagi", style = MaterialTheme.typography.labelLarge, color = TextOnAccent)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (urlText.isNotBlank()) {
                                    BounceSurface(
                                        onClick = { openExternalUrl(urlText) },
                                        hapticsEnabled = hapticsEnabled,
                                        color = StudioSurfaceElevated,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Buka Link", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                        }
                                    }
                                }
                                BounceSurface(
                                    onClick = onPickLocalVideo,
                                    hapticsEnabled = hapticsEnabled,
                                    color = StudioSurfaceElevated,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.VideoFile, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Galeri", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Smooth Expand/Collapse Dropdown Guide
            ExpandableMotionCard(
                title = "Panduan Tautan yang Bisa Diunduh",
                subtitle = "Lihat format yang mendukung auto-download",
                leadingIcon = Icons.Rounded.HelpOutline,
                containerColor = ObsidianBase.copy(alpha = 0.45f)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("• File langsung: tautan berakhiran .mp4, .mov, .webm, .mkv", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text("• Google Drive & Dropbox: pastikan akses diset 'Siapa saja dengan link'", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text("• Halaman Web: tautan yang menyertakan tag video HTML5/OpenGraph", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text("• YouTube/TikTok/IG: dibatasi platform, gunakan fitur 'Browser' → 'Galeri' atau Blueprint AI", style = MaterialTheme.typography.bodySmall, color = SolarAmber)
                }
            }
        }
    }
}
