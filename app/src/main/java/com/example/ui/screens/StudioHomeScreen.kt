package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AspectRatioOption
import com.example.data.model.ClipProject
import com.example.data.model.ClipStatus
import com.example.engine.VideoMediaEngine
import com.example.ui.components.AiGlowBorderCard
import com.example.ui.components.AnimatedWaveformBars
import com.example.ui.components.BounceGradientButton
import com.example.ui.components.BounceSurface
import com.example.ui.components.PulseDot
import com.example.ui.components.StaggeredFadeSlide
import com.example.ui.components.ViralScoreRing
import com.example.ui.motion.subtleTilt3D
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanDim
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCoralDim
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarAmberDim
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextOnAccent
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.io.File

@Composable
fun StudioHomeScreen(
    projects: List<ClipProject>,
    hapticsEnabled: Boolean,
    onOpenImportLink: () -> Unit,
    onPickLocalVideo: () -> Unit,
    onOpenAiStudio: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenProject: (ClipProject) -> Unit,
    modifier: Modifier = Modifier
) {
    val exportedCount = projects.count { it.status == ClipStatus.EXPORTED.name }
    val scoredProjects = projects.filter { it.viralScore > 0 }
    val avgViralScore = if (scoredProjects.isNotEmpty()) scoredProjects.map { it.viralScore }.average().toInt() else 0
    val totalClipMs = projects.sumOf { (it.trimEndMs - it.trimStartMs).coerceAtLeast(0L) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 112.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Top Brand Bar
        item {
            StaggeredFadeSlide(index = 0) {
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
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(listOf(ElectricCyan, NeonCoral))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCut,
                                contentDescription = "Logo KlipAI",
                                tint = ObsidianBase,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "KlipAI",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Studio Klip Video & AI",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = StudioSurfaceElevated,
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PulseDot(color = ElectricCyan, size = 7.dp)
                            Text(
                                text = "Gemini AI",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = ElectricCyan
                            )
                        }
                    }
                }
            }
        }

        // Hero Studio Banner
        item {
            StaggeredFadeSlide(index = 1) {
                AiGlowBorderCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .subtleTilt3D(maxTiltDeg = 3.8f),
                    shape = RoundedCornerShape(24.dp),
                    borderWidth = 1.5.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(216.dp)
                    ) {
                        val previewPainter = if (LocalInspectionMode.current) {
                            painterResource(R.drawable.img_hero_studio_1798625421060)
                        } else null

                        AsyncImage(
                            model = R.drawable.img_hero_studio_1798625421060,
                            contentDescription = "Banner Studio KlipAI",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            ObsidianBase.copy(alpha = 0.94f),
                                            ObsidianBase.copy(alpha = 0.78f),
                                            ObsidianBase.copy(alpha = 0.25f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ElectricCyan.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "AUTO-DOWNLOAD + AI EDIT",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = ElectricCyan,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Ubah Video Panjang\nJadi Klip Viral",
                                    style = MaterialTheme.typography.headlineLarge.copy(lineHeight = 30.sp),
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Tempel tautan atau pilih video, AI langsung cari momen hook terbaik & caption animasi.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth(0.78f)
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BounceGradientButton(
                                    onClick = onOpenImportLink,
                                    hapticsEnabled = hapticsEnabled,
                                    height = 48.dp,
                                    modifier = Modifier.testTag("hero_import_link_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = TextOnAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Import Link",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextOnAccent
                                    )
                                }
                                BounceSurface(
                                    onClick = onPickLocalVideo,
                                    hapticsEnabled = hapticsEnabled,
                                    shape = RoundedCornerShape(16.dp),
                                    color = StudioSurfaceElevated.copy(alpha = 0.90f),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("hero_pick_video_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.VideoFile,
                                            contentDescription = null,
                                            tint = TextPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Galeri",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Action Grid (2x2)
        item {
            StaggeredFadeSlide(index = 2) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Mulai Cepat",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudioActionTile(
                            title = "Auto-Download",
                            subtitle = "Paste tautan MP4/Web",
                            icon = Icons.Rounded.AddLink,
                            accent = ElectricCyan,
                            accentBg = ElectricCyanDim,
                            hapticsEnabled = hapticsEnabled,
                            onClick = onOpenImportLink,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tile_auto_download")
                        )
                        StudioActionTile(
                            title = "Pilih Video",
                            subtitle = "Tanpa izin penyimpanan",
                            icon = Icons.Rounded.MovieCreation,
                            accent = NeonCoral,
                            accentBg = NeonCoralDim,
                            hapticsEnabled = hapticsEnabled,
                            onClick = onPickLocalVideo,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tile_pick_video")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudioActionTile(
                            title = "AI Viral Studio",
                            subtitle = "Hook, naskah & tagar",
                            icon = Icons.Rounded.AutoAwesome,
                            accent = SolarAmber,
                            accentBg = SolarAmberDim,
                            hapticsEnabled = hapticsEnabled,
                            onClick = onOpenAiStudio,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tile_ai_studio")
                        )
                        StudioActionTile(
                            title = "Pustaka Klip",
                            subtitle = "${projects.size} proyek tersimpan",
                            icon = Icons.Rounded.RocketLaunch,
                            accent = ElectricCyan,
                            accentBg = ElectricCyanDim,
                            hapticsEnabled = hapticsEnabled,
                            onClick = onOpenLibrary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tile_library")
                        )
                    }
                }
            }
        }

        // Studio Stats Strip with Live Waveform
        item {
            StaggeredFadeSlide(index = 3) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, StudioOutline.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Performa Studio",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            AnimatedWaveformBars(
                                active = true,
                                barCount = 14,
                                modifier = Modifier
                                    .width(74.dp)
                                    .height(20.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StatPill("Proyek", "${projects.size}", ElectricCyan)
                            StatPill("Diekspor", "$exportedCount", NeonCoral)
                            StatPill("Skor AI", if (avgViralScore > 0) "$avgViralScore%" else "--", SolarAmber)
                            StatPill("Durasi", VideoMediaEngine.formatShortDuration(totalClipMs), TextPrimary)
                        }
                    }
                }
            }
        }

        // Recent Projects Carousel
        item {
            StaggeredFadeSlide(index = 4) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Proyek Terbaru",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    BounceSurface(
                        onClick = onOpenLibrary,
                        hapticsEnabled = hapticsEnabled,
                        color = Color.Transparent,
                        border = null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Semua",
                                style = MaterialTheme.typography.labelLarge,
                                color = ElectricCyan
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        if (projects.isEmpty()) {
            item {
                StaggeredFadeSlide(index = 5) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = StudioSurface,
                        border = BorderStroke(1.dp, StudioOutline.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val emptyPainter = if (LocalInspectionMode.current) {
                                painterResource(R.drawable.img_empty_clips_1798625420240)
                            } else null
                            AsyncImage(
                                model = R.drawable.img_empty_clips_1798625420240,
                                contentDescription = "Belum ada klip",
                                placeholder = emptyPainter,
                                error = emptyPainter,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth(0.65f)
                                    .aspectRatio(4f / 3f)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Text(
                                text = "Belum Ada Proyek Klip",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Tempel tautan video atau pilih dari galeri untuk mulai mengklip dengan bantuan Gemini AI.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        } else {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(projects.take(6), key = { _, p -> p.id }) { idx, project ->
                        StaggeredFadeSlide(index = idx) {
                            RecentProjectCard(
                                project = project,
                                hapticsEnabled = hapticsEnabled,
                                onClick = { onOpenProject(project) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    accentBg: Color,
    hapticsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BounceSurface(
        onClick = onClick,
        hapticsEnabled = hapticsEnabled,
        shape = RoundedCornerShape(20.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioOutline.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accentBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextTertiary
        )
    }
}

@Composable
private fun RecentProjectCard(
    project: ClipProject,
    hapticsEnabled: Boolean,
    onClick: () -> Unit
) {
    val ratioLabel = runCatching { AspectRatioOption.valueOf(project.aspectRatio).label }.getOrDefault("9:16")
    val clipDurMs = (project.trimEndMs - project.trimStartMs).takeIf { it > 0 } ?: project.durationMs

    BounceSurface(
        onClick = onClick,
        hapticsEnabled = hapticsEnabled,
        shape = RoundedCornerShape(20.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioOutline.copy(alpha = 0.7f)),
        modifier = Modifier.width(172.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .background(
                        Brush.linearGradient(listOf(StudioSurfaceElevated, ObsidianBase))
                    )
            ) {
                if (project.thumbnailPath.isNotBlank() && File(project.thumbnailPath).exists()) {
                    AsyncImage(
                        model = File(project.thumbnailPath),
                        contentDescription = project.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = ElectricCyan.copy(alpha = 0.6f),
                        modifier = Modifier
                            .size(42.dp)
                            .align(Alignment.Center)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, ObsidianBase.copy(alpha = 0.8f))
                            )
                        )
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ObsidianBase.copy(alpha = 0.78f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = ratioLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                if (project.viralScore > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(CircleShape)
                            .background(ObsidianBase.copy(alpha = 0.75f))
                    ) {
                        ViralScoreRing(score = project.viralScore, size = 36.dp, strokeWidth = 3.5.dp)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ObsidianBase.copy(alpha = 0.82f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = VideoMediaEngine.formatShortDuration(clipDurMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = runCatching { ClipStatus.valueOf(project.status).label }.getOrDefault("Draft"),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (project.status == ClipStatus.EXPORTED.name) ElectricCyan else TextSecondary
                )
            }
        }
    }
}
