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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AspectRatioOption
import com.example.data.model.ClipProject
import com.example.data.model.ClipStatus
import com.example.engine.VideoMediaEngine
import com.example.ui.components.BounceGradientButton
import com.example.ui.components.BounceSurface
import com.example.ui.components.StaggeredFadeSlide
import com.example.ui.components.ViralScoreRing
import com.example.ui.motion.MotionScaleDialog
import com.example.ui.motion.UiSoundType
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
import java.io.File

@Composable
fun LibraryScreen(
    projects: List<ClipProject>,
    hapticsEnabled: Boolean,
    onOpenImport: () -> Unit,
    onPickVideo: () -> Unit,
    onOpenProject: (ClipProject) -> Unit,
    onDuplicateProject: (ClipProject) -> Unit,
    onDeleteProject: (ClipProject) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") }
    var isGridView by remember { mutableStateOf(true) }
    var pendingDelete by remember { mutableStateOf<ClipProject?>(null) }

    val filtered = remember(projects, query, selectedFilter) {
        projects.filter { p ->
            val matchesFilter = selectedFilter == "ALL" || p.status == selectedFilter
            val matchesQuery = query.isBlank() || p.title.contains(query, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 12.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Pustaka Klip", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("${filtered.size} dari ${projects.size} proyek", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { isGridView = !isGridView }) {
                    Icon(
                        imageVector = if (isGridView) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                        contentDescription = "Ganti tampilan",
                        tint = ElectricCyan
                    )
                }
                BounceSurface(
                    onClick = onOpenImport,
                    hapticsEnabled = hapticsEnabled,
                    shape = CircleShape,
                    color = ElectricCyan,
                    border = null,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Buat klip baru", tint = TextOnAccent)
                }
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Cari proyek klip...", color = TextSecondary) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ElectricCyan,
                unfocusedBorderColor = StudioOutline,
                focusedContainerColor = StudioSurface,
                unfocusedContainerColor = StudioSurface,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("library_search_input")
        )

        val filters = listOf(
            "ALL" to "Semua",
            ClipStatus.DRAFT.name to "Draft",
            ClipStatus.READY.name to "Siap Export",
            ClipStatus.EXPORTED.name to "Selesai"
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filters) { (key, label) ->
                val selected = selectedFilter == key
                BounceSurface(
                    onClick = { selectedFilter = key },
                    hapticsEnabled = hapticsEnabled,
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected) ElectricCyan else StudioSurface,
                    border = BorderStroke(1.dp, if (selected) ElectricCyan else StudioOutline),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (selected) TextOnAccent else TextSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(bottom = 80.dp)
                ) {
                    val emptyPainter = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_empty_clips_1798625420240)
                    } else null
                    AsyncImage(
                        model = R.drawable.img_empty_clips_1798625420240,
                        contentDescription = "Pustaka kosong",
                        placeholder = emptyPainter,
                        error = emptyPainter,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth(0.62f)
                            .aspectRatio(4f / 3f)
                    )
                    Text("Tidak Ada Klip Ditemukan", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        "Import tautan video atau pilih dari galeri untuk membuat klip pertamamu.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BounceGradientButton(onClick = onOpenImport, hapticsEnabled = hapticsEnabled) {
                            Text("Import Link", style = MaterialTheme.typography.labelLarge, color = TextOnAccent)
                        }
                        BounceSurface(
                            onClick = onPickVideo,
                            hapticsEnabled = hapticsEnabled,
                            shape = RoundedCornerShape(16.dp),
                            color = StudioSurfaceElevated,
                            modifier = Modifier.height(52.dp)
                        ) {
                            Text(
                                "Pilih Video",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 18.dp)
                            )
                        }
                    }
                }
            }
        } else {
            AnimatedContent(
                targetState = isGridView,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                modifier = Modifier.weight(1f),
                label = "library_view_mode"
            ) { grid ->
                if (grid) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 112.dp)
                    ) {
                        itemsIndexed(filtered, key = { _, p -> p.id }) { idx, project ->
                            StaggeredFadeSlide(index = idx) {
                                LibraryGridCard(
                                    project = project,
                                    hapticsEnabled = hapticsEnabled,
                                    onOpen = { onOpenProject(project) },
                                    onDuplicate = { onDuplicateProject(project) },
                                    onShare = {
                                        val sharePath = project.exportedPath.ifBlank { project.localVideoPath }
                                        if (sharePath.isNotBlank()) {
                                            VideoMediaEngine.shareVideo(context, sharePath, project.title)
                                        }
                                    },
                                    onDelete = { pendingDelete = project }
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 112.dp)
                    ) {
                        itemsIndexed(filtered, key = { _, p -> p.id }) { idx, project ->
                            StaggeredFadeSlide(index = idx) {
                                LibraryListRow(
                                    project = project,
                                    hapticsEnabled = hapticsEnabled,
                                    onOpen = { onOpenProject(project) },
                                    onDuplicate = { onDuplicateProject(project) },
                                    onDelete = { pendingDelete = project }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        MotionScaleDialog(onDismissRequest = { pendingDelete = null }) {
            Text("Hapus Proyek?", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text(
                "Proyek '${target.title}' akan dihapus dari pustaka KlipAI.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BounceSurface(
                    onClick = { pendingDelete = null },
                    hapticsEnabled = hapticsEnabled,
                    shape = RoundedCornerShape(14.dp),
                    color = StudioSurface,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Batal", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                }
                BounceSurface(
                    onClick = {
                        onDeleteProject(target)
                        pendingDelete = null
                    },
                    hapticsEnabled = hapticsEnabled,
                    soundType = UiSoundType.CLICK,
                    shape = RoundedCornerShape(14.dp),
                    color = CrimsonError.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Hapus", style = MaterialTheme.typography.labelLarge, color = CrimsonError, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun LibraryGridCard(
    project: ClipProject,
    hapticsEnabled: Boolean,
    onOpen: () -> Unit,
    onDuplicate: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val ratio = runCatching { AspectRatioOption.valueOf(project.aspectRatio).label }.getOrDefault("9:16")
    val clipDur = (project.trimEndMs - project.trimStartMs).takeIf { it > 0 } ?: project.durationMs

    BounceSurface(
        onClick = onOpen,
        hapticsEnabled = hapticsEnabled,
        shape = RoundedCornerShape(18.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioOutline.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .background(Brush.linearGradient(listOf(StudioSurfaceElevated, ObsidianBase)))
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
                            .size(40.dp)
                            .align(Alignment.Center)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, ObsidianBase.copy(alpha = 0.85f))))
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ObsidianBase.copy(alpha = 0.78f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(ratio, style = MaterialTheme.typography.labelSmall, color = ElectricCyan, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                }
                if (project.viralScore > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(CircleShape)
                            .background(ObsidianBase.copy(alpha = 0.75f))
                    ) {
                        ViralScoreRing(score = project.viralScore, size = 34.dp, strokeWidth = 3.dp)
                    }
                }
                Text(
                    text = VideoMediaEngine.formatShortDuration(clipDur),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                )
            }
            Column(modifier = Modifier.padding(10.dp)) {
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
                    color = when (project.status) {
                        ClipStatus.EXPORTED.name -> ElectricCyan
                        ClipStatus.READY.name -> SolarAmber
                        else -> TextSecondary
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(onClick = onDuplicate) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplikat", tint = TextSecondary, modifier = Modifier.size(18.dp))
                    }
                    if (project.exportedPath.isNotBlank() || project.localVideoPath.isNotBlank()) {
                        IconButton(onClick = onShare) {
                            Icon(Icons.Rounded.Share, contentDescription = "Bagikan", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                        }
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus", tint = NeonCoral, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryListRow(
    project: ClipProject,
    hapticsEnabled: Boolean,
    onOpen: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val clipDur = (project.trimEndMs - project.trimStartMs).takeIf { it > 0 } ?: project.durationMs
    BounceSurface(
        onClick = onOpen,
        hapticsEnabled = hapticsEnabled,
        shape = RoundedCornerShape(18.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioOutline.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioSurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                if (project.thumbnailPath.isNotBlank() && File(project.thumbnailPath).exists()) {
                    AsyncImage(
                        model = File(project.thumbnailPath),
                        contentDescription = project.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = ElectricCyan)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(project.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${VideoMediaEngine.formatShortDuration(clipDur)} • ${runCatching { ClipStatus.valueOf(project.status).label }.getOrDefault("Draft")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            if (project.viralScore > 0) {
                ViralScoreRing(score = project.viralScore, size = 38.dp, strokeWidth = 3.5.dp)
            }
            IconButton(onClick = onDuplicate) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplikat", tint = TextSecondary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus", tint = NeonCoral, modifier = Modifier.size(18.dp))
            }
        }
    }
}
