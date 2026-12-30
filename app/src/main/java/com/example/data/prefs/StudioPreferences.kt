package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AspectRatioOption
import com.example.data.model.CaptionStyle
import com.example.data.model.ExportQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "klipai_prefs")

data class StudioSettings(
    val defaultAspectRatio: AspectRatioOption = AspectRatioOption.PORTRAIT_9_16,
    val defaultExportQuality: ExportQuality = ExportQuality.SHARP_1080P,
    val defaultCaptionStyle: CaptionStyle = CaptionStyle.HORMOZI,
    val hapticsEnabled: Boolean = true,
    val uiSoundsEnabled: Boolean = true,
    val animationsEnabled: Boolean = true,
    val autoAiScanAfterDownload: Boolean = true,
    val ultraSmoothAnimations: Boolean = true,
    val defaultWatermark: String = ""
)

class StudioPreferences(private val context: Context) {
    private object Keys {
        val ASPECT_RATIO = stringPreferencesKey("default_aspect_ratio")
        val EXPORT_QUALITY = stringPreferencesKey("default_export_quality")
        val CAPTION_STYLE = stringPreferencesKey("default_caption_style")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val UI_SOUNDS = booleanPreferencesKey("ui_sounds_enabled")
        val ANIMATIONS = booleanPreferencesKey("animations_enabled")
        val AUTO_AI_SCAN = booleanPreferencesKey("auto_ai_scan")
        val ULTRA_ANIM = booleanPreferencesKey("ultra_smooth_animations")
        val WATERMARK = stringPreferencesKey("default_watermark")
    }

    val settings: Flow<StudioSettings> = context.studioDataStore.data.map { prefs ->
        StudioSettings(
            defaultAspectRatio = prefs[Keys.ASPECT_RATIO]
                ?.let { runCatching { AspectRatioOption.valueOf(it) }.getOrNull() }
                ?: AspectRatioOption.PORTRAIT_9_16,
            defaultExportQuality = prefs[Keys.EXPORT_QUALITY]
                ?.let { runCatching { ExportQuality.valueOf(it) }.getOrNull() }
                ?: ExportQuality.SHARP_1080P,
            defaultCaptionStyle = prefs[Keys.CAPTION_STYLE]
                ?.let { runCatching { CaptionStyle.valueOf(it) }.getOrNull() }
                ?: CaptionStyle.HORMOZI,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            uiSoundsEnabled = prefs[Keys.UI_SOUNDS] ?: true,
            animationsEnabled = prefs[Keys.ANIMATIONS] ?: true,
            autoAiScanAfterDownload = prefs[Keys.AUTO_AI_SCAN] ?: true,
            ultraSmoothAnimations = prefs[Keys.ULTRA_ANIM] ?: true,
            defaultWatermark = prefs[Keys.WATERMARK] ?: ""
        )
    }

    suspend fun setAspectRatio(value: AspectRatioOption) {
        context.studioDataStore.edit { it[Keys.ASPECT_RATIO] = value.name }
    }

    suspend fun setExportQuality(value: ExportQuality) {
        context.studioDataStore.edit { it[Keys.EXPORT_QUALITY] = value.name }
    }

    suspend fun setCaptionStyle(value: CaptionStyle) {
        context.studioDataStore.edit { it[Keys.CAPTION_STYLE] = value.name }
    }

    suspend fun setHaptics(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setUiSounds(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.UI_SOUNDS] = enabled }
    }

    suspend fun setAnimations(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.ANIMATIONS] = enabled }
    }

    suspend fun setAutoAiScan(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.AUTO_AI_SCAN] = enabled }
    }

    suspend fun setUltraSmoothAnimations(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.ULTRA_ANIM] = enabled }
    }

    suspend fun setDefaultWatermark(value: String) {
        context.studioDataStore.edit { it[Keys.WATERMARK] = value }
    }
}
