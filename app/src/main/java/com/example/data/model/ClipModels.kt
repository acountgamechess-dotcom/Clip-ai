package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class AspectRatioOption(val label: String, val ratio: Float, val tag: String) {
    PORTRAIT_9_16("9:16", 9f / 16f, "Reels / TikTok"),
    PORTRAIT_4_5("4:5", 4f / 5f, "IG Feed"),
    SQUARE_1_1("1:1", 1f, "Kotak"),
    LANDSCAPE_16_9("16:9", 16f / 9f, "YouTube")
}

enum class FilterPreset(
    val displayName: String,
    val tintHex: Long,
    val tintAlpha: Float,
    val contrastBoost: Float,
    val saturationBoost: Float,
    val vignetteAlpha: Float
) {
    ORIGINAL("Asli", 0x00000000, 0f, 1.0f, 1.0f, 0f),
    CYBER_NEON("Cyber", 0xFF22E6C3, 0.14f, 1.15f, 1.3f, 0.35f),
    CINEMA_TEAL("Cinema", 0xFF0E7490, 0.18f, 1.18f, 0.92f, 0.42f),
    WARM_GOLD("Emas", 0xFFFFB020, 0.14f, 1.08f, 1.18f, 0.25f),
    NEON_CORAL("Rose", 0xFFFF4D8D, 0.13f, 1.10f, 1.25f, 0.3f),
    NOIR_BW("Noir", 0xFF111827, 0.25f, 1.3f, 0.0f, 0.5f),
    RETRO_FADE("Retro", 0xFFE5C185, 0.16f, 0.92f, 0.78f, 0.32f)
}

enum class CaptionStyle(val displayName: String, val subtitle: String) {
    HORMOZI("Hormozi", "Tebal & highlight kata"),
    KARAOKE("Karaoke", "Kilau sapuan aktif"),
    NEON_GLOW("Neon", "Cahaya cyan futuristik"),
    MINIMAL("Minimal", "Pill kaca bersih"),
    PUNCH_POP("Pop", "Skala membal energik")
}

enum class ExportQuality(val displayName: String, val badge: String, val note: String) {
    FAST_720P("720p Cepat", "HD", "Ringan & cepat diunggah"),
    SHARP_1080P("1080p Tajam", "FHD", "Optimal TikTok & Reels"),
    LOSSLESS("Asli Lossless", "RAW", "Potong instan tanpa re-encode")
}

enum class ClipStatus(val label: String) {
    DRAFT("Draft"),
    READY("Siap Export"),
    EXPORTED("Selesai")
}

data class TimedCaption(
    val id: String = UUID.randomUUID().toString(),
    val startMs: Long,
    val endMs: Long,
    val text: String
)

data class AiClipSuggestion(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val hookLine: String,
    val startSec: Int,
    val endSec: Int,
    val viralScore: Int,
    val reason: String,
    val suggestedStyle: String = "Hormozi"
)

data class AiSocialPack(
    val titles: List<String>,
    val caption: String,
    val hashtags: List<String>,
    val bestTimeToPost: String,
    val hookScore: Int
)

data class AiEditRecommendation(
    val recommendedFilter: String,
    val recommendedSpeed: Float,
    val recommendedAspectRatio: String,
    val recommendedCaptionStyle: String,
    val pacingAdvice: String,
    val viralScore: Int
)

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "clip_projects")
data class ClipProject(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val sourceUrl: String = "",
    val localVideoPath: String = "",
    val thumbnailPath: String = "",
    val durationMs: Long = 0L,
    val width: Int = 1080,
    val height: Int = 1920,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val speed: Float = 1.0f,
    val volume: Float = 1.0f,
    val isMuted: Boolean = false,
    val fadeIn: Boolean = false,
    val fadeOut: Boolean = true,
    val aspectRatio: String = AspectRatioOption.PORTRAIT_9_16.name,
    val filterPreset: String = FilterPreset.ORIGINAL.name,
    val filterIntensity: Float = 0.85f,
    val captionStyle: String = CaptionStyle.HORMOZI.name,
    val captionsJson: String = "[]",
    val watermarkText: String = "",
    val showSafeZone: Boolean = false,
    val viralScore: Int = 0,
    val aiNotes: String = "",
    val exportedPath: String = "",
    val exportedSizeBytes: Long = 0L,
    val status: String = ClipStatus.DRAFT.name,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

enum class AppTab(val route: String, val label: String) {
    STUDIO("studio", "Studio"),
    AI_EDIT("ai_edit", "AI Edit"),
    LIBRARY("library", "Pustaka"),
    SETTINGS("settings", "Setelan")
}

data class LinkInspection(
    val rawUrl: String,
    val platform: String,
    val isDirectVideo: Boolean,
    val suggestedTitle: String,
    val metaDescription: String = "",
    val resolvedDownloadUrl: String = rawUrl,
    val fileSizeHintBytes: Long = -1L,
    val noticeReason: String = ""
)

sealed interface DownloadState {
    data object Idle : DownloadState
    data class Inspecting(val url: String) : DownloadState
    data class Downloading(
        val url: String,
        val fileName: String,
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val speedBytesPerSec: Long
    ) : DownloadState
    data class PlatformLinkNotice(
        val inspection: LinkInspection
    ) : DownloadState
    data class Success(val project: ClipProject) : DownloadState
    data class Error(val message: String) : DownloadState
}

sealed interface ExportState {
    data object Idle : ExportState
    data class Exporting(val progress: Float, val stage: String) : ExportState
    data class Completed(
        val outputPath: String,
        val fileName: String,
        val sizeBytes: Long,
        val durationMs: Long,
        val savedToGalleryUri: String? = null
    ) : ExportState
    data class Error(val message: String) : ExportState
}
