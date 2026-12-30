package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AspectRatioOption
import com.example.data.model.CaptionStyle
import com.example.data.model.ExportQuality
import com.example.data.prefs.StudioSettings
import com.example.engine.VideoMediaEngine
import com.example.ui.components.BounceGradientButton
import com.example.ui.components.BounceSurface
import com.example.ui.components.PulseDot
import com.example.ui.components.StaggeredFadeSlide
import com.example.ui.motion.ExpandableMotionCard
import com.example.ui.motion.MotionSwitch
import com.example.ui.motion.SoundSlider
import com.example.ui.motion.UiSoundType
import com.example.ui.motion.subtleTilt3D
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

@Composable
fun SettingsScreen(
    settings: StudioSettings,
    storageBytes: Long,
    userDisplayName: String,
    userEmail: String,
    cloudSyncActive: Boolean,
    cloudSyncError: String?,
    onSignOut: () -> Unit,
    onAspectRatioChange: (AspectRatioOption) -> Unit,
    onExportQualityChange: (ExportQuality) -> Unit,
    onCaptionStyleChange: (CaptionStyle) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onUiSoundsChange: (Boolean) -> Unit,
    onAnimationsChange: (Boolean) -> Unit,
    onAutoAiScanChange: (Boolean) -> Unit,
    onUltraAnimChange: (Boolean) -> Unit,
    onWatermarkChange: (String) -> Unit,
    onTestToast: (String) -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 112.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StaggeredFadeSlide(index = 0) {
                Column {
                    Text("Setelan Studio", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("Personalisasi efek, kualitas ekspor & mesin AI", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        // Google Account & Cloud Sync Card
        item {
            StaggeredFadeSlide(index = 1) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(38.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(userDisplayName.ifBlank { "Kreator KlipAI" }, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                if (userEmail.isNotBlank()) {
                                    Text(userEmail, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                Text(
                                    text = cloudSyncError ?: if (cloudSyncActive) "Cloud Firestore tersinkron aktif" else "Cloud Firestore siap",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (cloudSyncError != null) NeonCoral else ElectricCyan
                                )
                            }
                            PulseDot(color = if (cloudSyncError != null) NeonCoral else ElectricCyan, size = 8.dp)
                        }
                        BounceSurface(
                            onClick = onSignOut,
                            hapticsEnabled = settings.hapticsEnabled,
                            shape = RoundedCornerShape(14.dp),
                            color = StudioSurfaceElevated,
                            border = BorderStroke(1.dp, StudioOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_sign_out_button")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = NeonCoral, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Keluar Akun Google", style = MaterialTheme.typography.labelLarge, color = NeonCoral)
                            }
                        }
                    }
                }
            }
        }

        // Default Aspect Ratio
        item {
            StaggeredFadeSlide(index = 2) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, StudioOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Rasio Klip Default", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AspectRatioOption.entries.forEach { opt ->
                                val sel = opt == settings.defaultAspectRatio
                                BounceSurface(
                                    onClick = { onAspectRatioChange(opt) },
                                    hapticsEnabled = settings.hapticsEnabled,
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (sel) ElectricCyan else StudioSurfaceElevated,
                                    border = BorderStroke(1.dp, if (sel) ElectricCyan else StudioOutline),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(
                                        opt.label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (sel) TextOnAccent else TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Default Export Quality
        item {
            StaggeredFadeSlide(index = 3) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, StudioOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Kualitas Export Default", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExportQuality.entries.forEach { q ->
                                val sel = q == settings.defaultExportQuality
                                BounceSurface(
                                    onClick = { onExportQualityChange(q) },
                                    hapticsEnabled = settings.hapticsEnabled,
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (sel) NeonCoral else StudioSurfaceElevated,
                                    border = BorderStroke(1.dp, if (sel) NeonCoral else StudioOutline),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(
                                        q.badge,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Default Caption Style
        item {
            StaggeredFadeSlide(index = 4) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, StudioOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Gaya Caption Default", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CaptionStyle.entries.forEach { style ->
                                val sel = style == settings.defaultCaptionStyle
                                BounceSurface(
                                    onClick = { onCaptionStyleChange(style) },
                                    hapticsEnabled = settings.hapticsEnabled,
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (sel) SolarAmber else StudioSurfaceElevated,
                                    border = BorderStroke(1.dp, if (sel) SolarAmber else StudioOutline),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(
                                        style.displayName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (sel) ObsidianBase else TextPrimary
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = settings.defaultWatermark,
                            onValueChange = onWatermarkChange,
                            label = { Text("Handle Watermark Default (@akun)", color = TextSecondary) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricCyan,
                                unfocusedBorderColor = StudioOutline,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Motion, Sound & Haptics Settings (Expandable Dropdown)
        item {
            StaggeredFadeSlide(index = 5) {
                ExpandableMotionCard(
                    title = "Motion, Suara & Haptik UI",
                    subtitle = if (settings.animationsEnabled) "Animasi aktif • Suara ${if (settings.uiSoundsEnabled) "aktif" else "nonaktif"}" else "Mode statis hemat daya",
                    leadingIcon = Icons.Rounded.Animation,
                    initiallyExpanded = true,
                    accentColor = ElectricCyan
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        SettingToggleRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "Auto-Scan AI Saat Download",
                            subtitle = "Cari hook viral otomatis setelah video selesai diunduh",
                            checked = settings.autoAiScanAfterDownload,
                            onCheckedChange = onAutoAiScanChange
                        )
                        SettingToggleRow(
                            icon = Icons.Rounded.Animation,
                            title = "Aktifkan Animasi UI",
                            subtitle = "Pegas, transisi fade, tab geser, shimmer & modal pop-up",
                            checked = settings.animationsEnabled,
                            onCheckedChange = onAnimationsChange
                        )
                        SettingToggleRow(
                            icon = Icons.Rounded.Speed,
                            title = "Efek Ultra Halus (3D & Glow)",
                            subtitle = "Matikan untuk perangkat Android/PC berspesifikasi rendah",
                            checked = settings.ultraSmoothAnimations,
                            onCheckedChange = onUltraAnimChange
                        )
                        SettingToggleRow(
                            icon = Icons.Rounded.VolumeUp,
                            title = "Suara Efek Antarmuka",
                            subtitle = "Klik, toggle, slider tick, dropdown & notifikasi lembut",
                            checked = settings.uiSoundsEnabled,
                            onCheckedChange = onUiSoundsChange
                        )
                        SettingToggleRow(
                            icon = Icons.Rounded.TouchApp,
                            title = "Getaran Haptik Tombol",
                            subtitle = "Umpan balik sentuhan saat mengetuk kontrol",
                            checked = settings.hapticsEnabled,
                            onCheckedChange = onHapticsChange
                        )
                    }
                }
            }
        }

        // Interactive Motion & Sound Preview Lab (Expandable Dropdown + 3D Tilt Card)
        item {
            StaggeredFadeSlide(index = 6) {
                var testSlider by remember { mutableFloatStateOf(0.55f) }
                ExpandableMotionCard(
                    title = "Uji Coba Motion & Suara",
                    subtitle = "Coba tilt 3D, slider tick, tombol & toast",
                    leadingIcon = Icons.Rounded.Tune,
                    initiallyExpanded = false,
                    accentColor = SolarAmber
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = StudioSurfaceElevated,
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .subtleTilt3D(maxTiltDeg = 5f)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Kartu Tilt 3D Interaktif", style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                                Text(
                                    "Geser atau arahkan kursor di atas kartu ini untuk melihat efek perspektif 3D halus.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Uji Slider Tick", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                Text("${(testSlider * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                            }
                            SoundSlider(
                                value = testSlider,
                                onValueChange = { testSlider = it },
                                valueRange = 0f..1f
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BounceGradientButton(
                                onClick = { onTestToast("Notifikasi & suara berhasil!") },
                                hapticsEnabled = settings.hapticsEnabled,
                                soundType = UiSoundType.CLICK,
                                height = 48.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Uji Toast", style = MaterialTheme.typography.labelLarge, color = TextOnAccent)
                            }
                            BounceSurface(
                                onClick = { onTestToast("Klik lembut diuji!") },
                                hapticsEnabled = settings.hapticsEnabled,
                                soundType = UiSoundType.SOFT_TAP,
                                shape = RoundedCornerShape(14.dp),
                                color = StudioSurfaceElevated,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("Uji Klik", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Storage & Cache
        item {
            StaggeredFadeSlide(index = 7) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, StudioOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Storage, contentDescription = null, tint = ElectricCyan)
                            Column {
                                Text("Penyimpanan Proyek Lokal", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(
                                    "Total terpakai: ${VideoMediaEngine.formatBytes(storageBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        BounceSurface(
                            onClick = onClearCache,
                            hapticsEnabled = settings.hapticsEnabled,
                            shape = RoundedCornerShape(14.dp),
                            color = NeonCoral.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, NeonCoral.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("clear_cache_button")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = NeonCoral, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Bersihkan Cache Sementara", style = MaterialTheme.typography.labelLarge, color = NeonCoral)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        MotionSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
