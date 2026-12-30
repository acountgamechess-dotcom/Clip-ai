package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.KlipAiService
import com.example.data.local.CaptionSerializer
import com.example.data.local.ClipDatabase
import com.example.data.local.ClipRepository
import com.example.data.remote.FirestoreClipRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import com.example.data.model.AiChatMessage
import com.example.data.model.AiClipSuggestion
import com.example.data.model.AiEditRecommendation
import com.example.data.model.AiSocialPack
import com.example.data.model.AppTab
import com.example.data.model.AspectRatioOption
import com.example.data.model.CaptionStyle
import com.example.data.model.ClipProject
import com.example.data.model.ClipStatus
import com.example.data.model.DownloadState
import com.example.data.model.ExportQuality
import com.example.data.model.ExportState
import com.example.data.model.FilterPreset
import com.example.data.model.LinkInspection
import com.example.data.model.TimedCaption
import com.example.data.prefs.StudioPreferences
import com.example.data.prefs.StudioSettings
import com.example.engine.VideoDownloader
import com.example.engine.VideoMediaEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "KlipViewModel"

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Streaming(val partialText: String) : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

data class ToastEvent(val id: Long = System.currentTimeMillis(), val message: String, val isError: Boolean = false)

class KlipViewModel(
    application: Application,
    private val currentUserId: String
) : AndroidViewModel(application) {

    private val ctx = application.applicationContext
    private val repository = ClipRepository(ClipDatabase.getInstance(ctx).clipProjectDao())
    private val firestoreRepository = FirestoreClipRepository(ctx)
    private val preferences = StudioPreferences(ctx)
    private val downloader = VideoDownloader(ctx)
    private val aiService = KlipAiService()

    companion object {
        fun factory(application: Application, userId: String): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return KlipViewModel(application, userId) as T
                }
            }
        }
    }

    val projects: StateFlow<List<ClipProject>> = repository.projects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings: StateFlow<StudioSettings> = preferences.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StudioSettings())

    private val _currentTab = MutableStateFlow(AppTab.STUDIO)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _showImportSheet = MutableStateFlow(false)
    val showImportSheet: StateFlow<Boolean> = _showImportSheet.asStateFlow()

    private val _pendingImportUrl = MutableStateFlow("")
    val pendingImportUrl: StateFlow<String> = _pendingImportUrl.asStateFlow()

    private val _downloadState = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val downloadState: StateFlow<DownloadState> = _downloadState.asStateFlow()

    private val _activeProjectId = MutableStateFlow<String?>(null)
    val activeProjectId: StateFlow<String?> = _activeProjectId.asStateFlow()

    private val _activeProject = MutableStateFlow<ClipProject?>(null)
    val activeProject: StateFlow<ClipProject?> = _activeProject.asStateFlow()

    private val _activeCaptions = MutableStateFlow<List<TimedCaption>>(emptyList())
    val activeCaptions: StateFlow<List<TimedCaption>> = _activeCaptions.asStateFlow()

    private val _filmstripFrames = MutableStateFlow<List<Bitmap>>(emptyList())
    val filmstripFrames: StateFlow<List<Bitmap>> = _filmstripFrames.asStateFlow()

    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    private val _toast = MutableStateFlow<ToastEvent?>(null)
    val toast: StateFlow<ToastEvent?> = _toast.asStateFlow()

    private val _isImportingLocal = MutableStateFlow(false)
    val isImportingLocal: StateFlow<Boolean> = _isImportingLocal.asStateFlow()

    private val _storageBytes = MutableStateFlow(0L)
    val storageBytes: StateFlow<Long> = _storageBytes.asStateFlow()

    // AI Studio States
    private val _clipSuggestionsState = MutableStateFlow<AiTaskState<List<AiClipSuggestion>>>(AiTaskState.Idle)
    val clipSuggestionsState: StateFlow<AiTaskState<List<AiClipSuggestion>>> = _clipSuggestionsState.asStateFlow()

    private val _captionsAiState = MutableStateFlow<AiTaskState<List<TimedCaption>>>(AiTaskState.Idle)
    val captionsAiState: StateFlow<AiTaskState<List<TimedCaption>>> = _captionsAiState.asStateFlow()

    private val _editPlanState = MutableStateFlow<AiTaskState<AiEditRecommendation>>(AiTaskState.Idle)
    val editPlanState: StateFlow<AiTaskState<AiEditRecommendation>> = _editPlanState.asStateFlow()

    private val _socialPackState = MutableStateFlow<AiTaskState<AiSocialPack>>(AiTaskState.Idle)
    val socialPackState: StateFlow<AiTaskState<AiSocialPack>> = _socialPackState.asStateFlow()

    private val _scriptState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val scriptState: StateFlow<AiTaskState<String>> = _scriptState.asStateFlow()

    private val _frameAnalysisState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val frameAnalysisState: StateFlow<AiTaskState<String>> = _frameAnalysisState.asStateFlow()

    private val _chatMessages = MutableStateFlow(
        listOf(
            AiChatMessage(
                isUser = false,
                text = "Halo kreator! Saya **KlipAI Director**. Tanya saya soal hook viral, ide potong klip, ritme musik, transisi, atau gaya subtitle terbaik untuk videomu!"
            )
        )
    )
    val chatMessages: StateFlow<List<AiChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatStreaming = MutableStateFlow(false)
    val isChatStreaming: StateFlow<Boolean> = _isChatStreaming.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _cloudSyncError = MutableStateFlow<String?>(null)
    val cloudSyncError: StateFlow<String?> = _cloudSyncError.asStateFlow()

    private val _cloudSyncActive = MutableStateFlow(false)
    val cloudSyncActive: StateFlow<Boolean> = _cloudSyncActive.asStateFlow()

    private var downloadJob: Job? = null
    private var filmstripJob: Job? = null
    private var toastJob: Job? = null

    init {
        refreshStorageStats()
        if (currentUserId.isNotBlank()) {
            startCloudSync()
        }
    }

    private fun startCloudSync() {
        val user = Firebase.auth.currentUser
        if (user == null || user.uid != currentUserId) return
        _cloudSyncActive.value = true

        viewModelScope.launch {
            val prefs = settings.value
            firestoreRepository.ensureUserProfile(
                displayName = user.displayName ?: "Kreator KlipAI",
                photoUrl = user.photoUrl?.toString(),
                defaultAspectRatio = prefs.defaultAspectRatio,
                defaultCaptionStyle = prefs.defaultCaptionStyle
            )
        }

        viewModelScope.launch {
            try {
                firestoreRepository.observeCloudProjects().collect { cloudItems ->
                    _cloudSyncError.value = null
                    cloudItems.forEach { cloud ->
                        val localExisting = repository.getById(cloud.id)
                        val merged = ClipProject(
                            id = cloud.id,
                            title = cloud.title,
                            sourceUrl = cloud.sourceUrl,
                            localVideoPath = localExisting?.localVideoPath.orEmpty(),
                            thumbnailPath = localExisting?.thumbnailPath.orEmpty(),
                            durationMs = cloud.durationMs,
                            width = cloud.width.toInt(),
                            height = cloud.height.toInt(),
                            trimStartMs = cloud.trimStartMs,
                            trimEndMs = cloud.trimEndMs,
                            speed = cloud.speed.toFloat(),
                            volume = cloud.volume.toFloat(),
                            isMuted = cloud.muted,
                            fadeIn = cloud.fadeIn,
                            fadeOut = cloud.fadeOut,
                            aspectRatio = cloud.aspectRatio,
                            filterPreset = cloud.filterPreset,
                            filterIntensity = cloud.filterIntensity.toFloat(),
                            captionStyle = cloud.captionStyle,
                            captionsJson = cloud.captionsJson,
                            watermarkText = cloud.watermarkText,
                            showSafeZone = cloud.showSafeZone,
                            viralScore = cloud.viralScore.toInt(),
                            aiNotes = cloud.aiNotes,
                            exportedPath = localExisting?.exportedPath.orEmpty(),
                            exportedSizeBytes = localExisting?.exportedSizeBytes ?: 0L,
                            status = cloud.status,
                            createdAtMs = cloud.createdAt?.toDate()?.time ?: localExisting?.createdAtMs ?: System.currentTimeMillis(),
                            updatedAtMs = cloud.updatedAt?.toDate()?.time ?: localExisting?.updatedAtMs ?: System.currentTimeMillis()
                        )
                        if (localExisting == null || merged.updatedAtMs >= localExisting.updatedAtMs) {
                            repository.save(merged)
                        }
                    }
                }
            } catch (error: Throwable) {
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (Firebase.auth.currentUser?.uid == currentUserId) {
                    val root = firestoreError ?: error
                    _cloudSyncError.value = root.localizedMessage ?: "Sinkronisasi cloud gagal."
                }
            } finally {
                _cloudSyncActive.value = false
            }
        }
    }

    private fun syncProjectToCloud(project: ClipProject) {
        if (Firebase.auth.currentUser?.uid != currentUserId) return
        viewModelScope.launch {
            firestoreRepository.upsertClipProject(project).onFailure { err ->
                _cloudSyncError.value = err.localizedMessage ?: "Gagal menyimpan ke cloud."
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun openImportSheet(prefillUrl: String = "") {
        if (prefillUrl.isNotBlank()) _pendingImportUrl.value = prefillUrl
        _downloadState.value = DownloadState.Idle
        _showImportSheet.value = true
    }

    fun closeImportSheet() {
        _showImportSheet.value = false
    }

    fun updatePendingUrl(url: String) {
        _pendingImportUrl.value = url
    }

    fun showToast(message: String, isError: Boolean = false) {
        toastJob?.cancel()
        _toast.value = ToastEvent(message = message, isError = isError)
        toastJob = viewModelScope.launch {
            delay(2800L)
            _toast.value = null
        }
    }

    fun dismissToast() {
        _toast.value = null
    }

    fun openProject(project: ClipProject) {
        _activeProjectId.value = project.id
        _activeProject.value = project
        _activeCaptions.value = CaptionSerializer.decode(project.captionsJson)
        _exportState.value = ExportState.Idle
        _editPlanState.value = AiTaskState.Idle
        _captionsAiState.value = AiTaskState.Idle
        _frameAnalysisState.value = AiTaskState.Idle
        loadFilmstrip(project.localVideoPath)
    }

    fun closeEditor() {
        persistActiveProject()
        _activeProjectId.value = null
        _activeProject.value = null
        _filmstripFrames.value = emptyList()
        _exportState.value = ExportState.Idle
    }

    private fun loadFilmstrip(videoPath: String) {
        filmstripJob?.cancel()
        if (videoPath.isBlank() || !File(videoPath).exists()) {
            _filmstripFrames.value = emptyList()
            return
        }
        filmstripJob = viewModelScope.launch {
            val frames = VideoMediaEngine.extractFilmstripFrames(videoPath, count = 8)
            _filmstripFrames.value = frames
        }
    }

    fun inspectAndDownloadLink(rawUrl: String) {
        val clean = rawUrl.trim()
        if (clean.isBlank()) {
            _downloadState.value = DownloadState.Error("Tempelkan tautan video terlebih dahulu.")
            return
        }
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            _downloadState.value = DownloadState.Inspecting(clean)
            val inspectionResult = downloader.inspectLink(clean)
            inspectionResult.onFailure { err ->
                _downloadState.value = DownloadState.Error(err.localizedMessage ?: "Tautan tidak valid.")
                return@launch
            }
            val inspection = inspectionResult.getOrThrow()
            if (!inspection.isDirectVideo) {
                _downloadState.value = DownloadState.PlatformLinkNotice(inspection)
                return@launch
            }

            // Direct video URL (including Google Drive / Dropbox / embedded HTML5 video) -> auto-download right away!
            val targetDownloadUrl = inspection.resolvedDownloadUrl.ifBlank { inspection.rawUrl }
            val dlResult = downloader.downloadDirectVideo(targetDownloadUrl) { update ->
                _downloadState.value = DownloadState.Downloading(
                    url = targetDownloadUrl,
                    fileName = update.fileName,
                    progress = update.progress,
                    downloadedBytes = update.downloadedBytes,
                    totalBytes = update.totalBytes,
                    speedBytesPerSec = update.speedBytesPerSec
                )
            }
            dlResult.onSuccess { file ->
                val meta = VideoMediaEngine.inspectVideo(ctx, file.absolutePath, inspection.suggestedTitle)
                val prefs = settings.value
                val defaultEnd = minOf(meta.durationMs.takeIf { it > 0 } ?: 30_000L, 60_000L)
                val newProject = ClipProject(
                    title = inspection.suggestedTitle.ifBlank { meta.displayName },
                    sourceUrl = inspection.rawUrl,
                    localVideoPath = file.absolutePath,
                    thumbnailPath = meta.thumbnailPath,
                    durationMs = meta.durationMs,
                    width = meta.width,
                    height = meta.height,
                    trimStartMs = 0L,
                    trimEndMs = defaultEnd,
                    aspectRatio = prefs.defaultAspectRatio.name,
                    captionStyle = prefs.defaultCaptionStyle.name,
                    watermarkText = prefs.defaultWatermark,
                    status = ClipStatus.DRAFT.name
                )
                repository.save(newProject)
                syncProjectToCloud(newProject)
                refreshStorageStats()
                _downloadState.value = DownloadState.Success(newProject)
                showToast("Video berhasil diunduh & siap diklip!")
                delay(450L)
                _showImportSheet.value = false
                openProject(newProject)
                if (prefs.autoAiScanAfterDownload) {
                    suggestViralClipsForProject(newProject)
                }
            }.onFailure { err ->
                if (err is CancellationException) {
                    _downloadState.value = DownloadState.Idle
                    showToast("Unduhan dibatalkan.")
                } else {
                    _downloadState.value = DownloadState.Error(
                        err.localizedMessage ?: "Gagal mengunduh video dari tautan."
                    )
                }
            }
        }
    }

    fun cancelDownload() {
        downloader.cancelActiveDownload()
        downloadJob?.cancel()
        _downloadState.value = DownloadState.Idle
    }

    fun createProjectFromPlatformLink(inspection: LinkInspection) {
        viewModelScope.launch {
            val prefs = settings.value
            val project = ClipProject(
                title = inspection.suggestedTitle,
                sourceUrl = inspection.rawUrl,
                localVideoPath = "",
                durationMs = 60_000L,
                trimStartMs = 0L,
                trimEndMs = 30_000L,
                aspectRatio = prefs.defaultAspectRatio.name,
                captionStyle = prefs.defaultCaptionStyle.name,
                watermarkText = prefs.defaultWatermark,
                aiNotes = inspection.metaDescription,
                status = ClipStatus.DRAFT.name
            )
            repository.save(project)
            syncProjectToCloud(project)
            _showImportSheet.value = false
            _downloadState.value = DownloadState.Idle
            openProject(project)
            showToast("Blueprint dibuat! Sedang analisa AI...")
            suggestViralClipsForProject(project)
        }
    }

    fun importPickedVideo(uri: Uri) {
        viewModelScope.launch {
            _isImportingLocal.value = true
            val copied = VideoMediaEngine.copyPickedUriToLocal(ctx, uri)
            copied.onSuccess { (file, title) ->
                val meta = VideoMediaEngine.inspectVideo(ctx, file.absolutePath, title)
                val prefs = settings.value
                val defaultEnd = minOf(meta.durationMs.takeIf { it > 0 } ?: 30_000L, 60_000L)
                val project = ClipProject(
                    title = title,
                    localVideoPath = file.absolutePath,
                    thumbnailPath = meta.thumbnailPath,
                    durationMs = meta.durationMs,
                    width = meta.width,
                    height = meta.height,
                    trimStartMs = 0L,
                    trimEndMs = defaultEnd,
                    aspectRatio = prefs.defaultAspectRatio.name,
                    captionStyle = prefs.defaultCaptionStyle.name,
                    watermarkText = prefs.defaultWatermark,
                    status = ClipStatus.DRAFT.name
                )
                repository.save(project)
                syncProjectToCloud(project)
                refreshStorageStats()
                _showImportSheet.value = false
                openProject(project)
                showToast("Video berhasil dimuat ke Studio!")
            }.onFailure { err ->
                showToast(err.localizedMessage ?: "Gagal membuka video.", isError = true)
            }
            _isImportingLocal.value = false
        }
    }

    fun updateActiveProject(transform: (ClipProject) -> ClipProject) {
        val current = _activeProject.value ?: return
        val updated = transform(current).copy(updatedAtMs = System.currentTimeMillis())
        _activeProject.value = updated
        viewModelScope.launch { repository.save(updated) }
        syncProjectToCloud(updated)
    }

    fun persistActiveProject() {
        val current = _activeProject.value ?: return
        val withCaptions = current.copy(
            captionsJson = CaptionSerializer.encode(_activeCaptions.value),
            updatedAtMs = System.currentTimeMillis()
        )
        _activeProject.value = withCaptions
        viewModelScope.launch { repository.save(withCaptions) }
        syncProjectToCloud(withCaptions)
    }

    fun addCaption(text: String, startMs: Long, endMs: Long) {
        if (text.isBlank()) return
        val next = (_activeCaptions.value + TimedCaption(startMs = startMs, endMs = endMs, text = text.trim()))
            .sortedBy { it.startMs }
        _activeCaptions.value = next
        updateActiveProject { it.copy(captionsJson = CaptionSerializer.encode(next)) }
        showToast("Caption ditambahkan!")
    }

    fun deleteCaption(id: String) {
        val next = _activeCaptions.value.filterNot { it.id == id }
        _activeCaptions.value = next
        updateActiveProject { it.copy(captionsJson = CaptionSerializer.encode(next)) }
    }

    fun reorderCaptions(fromIndex: Int, toIndex: Int) {
        val current = _activeCaptions.value.toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return
        val moved = current.removeAt(fromIndex)
        current.add(toIndex, moved)
        _activeCaptions.value = current
        updateActiveProject { it.copy(captionsJson = CaptionSerializer.encode(current)) }
    }

    fun reorderCaptions(fromIndex: Int, toIndex: Int) {
        val current = _activeCaptions.value.toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return
        val moved = current.removeAt(fromIndex)
        current.add(toIndex, moved)
        _activeCaptions.value = current
        updateActiveProject { it.copy(captionsJson = CaptionSerializer.encode(current)) }
    }

    fun duplicateProject(project: ClipProject) {
        viewModelScope.launch {
            val copy = project.copy(
                id = java.util.UUID.randomUUID().toString(),
                title = "${project.title} (Salinan)",
                status = ClipStatus.DRAFT.name,
                exportedPath = "",
                createdAtMs = System.currentTimeMillis(),
                updatedAtMs = System.currentTimeMillis()
            )
            repository.save(copy)
            syncProjectToCloud(copy)
            showToast("Proyek diduplikasi!")
        }
    }

    fun deleteProject(project: ClipProject) {
        viewModelScope.launch {
            repository.delete(project.id)
            if (Firebase.auth.currentUser?.uid == currentUserId) {
                firestoreRepository.deleteClipProject(project.id)
            }
            if (_activeProjectId.value == project.id) {
                closeEditor()
            }
            showToast("Proyek dihapus.")
            refreshStorageStats()
        }
    }

    fun exportActiveProject(quality: ExportQuality) {
        val project = _activeProject.value ?: return
        if (project.localVideoPath.isBlank() || !File(project.localVideoPath).exists()) {
            _exportState.value = ExportState.Error(
                "Belum ada file video lokal pada proyek ini. Pilih video dari galeri atau unduh tautan MP4 langsung."
            )
            return
        }
        viewModelScope.launch {
            _exportState.value = ExportState.Exporting(0.05f, "Memulai engine ekspor...")
            val result = VideoMediaEngine.trimAndExportClip(
                context = ctx,
                sourcePath = project.localVideoPath,
                outputBaseName = project.title,
                startMs = project.trimStartMs,
                endMs = project.trimEndMs.coerceAtLeast(project.trimStartMs + 1000L),
                includeAudio = !project.isMuted,
                onProgress = { p, stage ->
                    _exportState.value = ExportState.Exporting(p, stage)
                }
            )
            result.onSuccess { file ->
                val clipDur = (project.trimEndMs - project.trimStartMs).coerceAtLeast(0L)
                updateActiveProject {
                    it.copy(
                        exportedPath = file.absolutePath,
                        exportedSizeBytes = file.length(),
                        status = ClipStatus.EXPORTED.name
                    )
                }
                _exportState.value = ExportState.Completed(
                    outputPath = file.absolutePath,
                    fileName = file.name,
                    sizeBytes = file.length(),
                    durationMs = clipDur
                )
                refreshStorageStats()
                showToast("Klip MP4 berhasil diekspor!")
            }.onFailure { err ->
                _exportState.value = ExportState.Error(err.localizedMessage ?: "Gagal mengekspor klip.")
            }
        }
    }

    fun saveLastExportToGallery() {
        val state = _exportState.value as? ExportState.Completed ?: return
        val project = _activeProject.value
        viewModelScope.launch {
            val uri = VideoMediaEngine.saveVideoToGallery(ctx, File(state.outputPath), project?.title ?: "KlipAI")
            if (uri != null) {
                _exportState.value = state.copy(savedToGalleryUri = uri)
                showToast("Tersimpan ke Galeri Movies/KlipAI!")
            } else {
                showToast("Gagal menyimpan ke Galeri.", isError = true)
            }
        }
    }

    fun resetExportState() {
        _exportState.value = ExportState.Idle
    }

    // ---------- AI ACTIONS (Real Firebase AI Logic) ----------

    fun suggestViralClipsForProject(project: ClipProject? = _activeProject.value) {
        val target = project ?: return
        viewModelScope.launch {
            _clipSuggestionsState.value = AiTaskState.Loading
            try {
                val durSec = (target.durationMs / 1000L).toInt().coerceAtLeast(30)
                val clips = aiService.suggestViralClips(
                    title = target.title,
                    sourceUrl = target.sourceUrl,
                    durationSec = durSec,
                    notes = target.aiNotes
                )
                _clipSuggestionsState.value = AiTaskState.Success(clips)
                val bestScore = clips.maxOfOrNull { it.viralScore } ?: 0
                if (bestScore > 0 && _activeProject.value?.id == target.id) {
                    updateActiveProject { it.copy(viralScore = bestScore) }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Viral clip suggestion timed out", e)
                _clipSuggestionsState.value = AiTaskState.Error("Permintaan AI timeout. Silakan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Viral clip suggestion failed", e)
                _clipSuggestionsState.value = AiTaskState.Error(e.localizedMessage ?: "Gagal memanggil Gemini AI.")
            }
        }
    }

    fun suggestViralClipsForTopic(topic: String, durationSec: Int) {
        if (topic.isBlank()) return
        viewModelScope.launch {
            _clipSuggestionsState.value = AiTaskState.Loading
            try {
                val clips = aiService.suggestViralClips(
                    title = topic.trim(),
                    sourceUrl = "",
                    durationSec = durationSec.coerceIn(15, 600),
                    notes = "Hasilkan ide potongan klip paling kuat untuk kreator Indonesia."
                )
                _clipSuggestionsState.value = AiTaskState.Success(clips)
            } catch (e: TimeoutCancellationException) {
                _clipSuggestionsState.value = AiTaskState.Error("Permintaan AI timeout. Coba lagi sebentar.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Topic clip suggestion failed", e)
                _clipSuggestionsState.value = AiTaskState.Error(e.localizedMessage ?: "Gagal menghasilkan rekomendasi AI.")
            }
        }
    }

    fun applyClipSuggestion(suggestion: AiClipSuggestion) {
        val current = _activeProject.value ?: return
        val maxDur = current.durationMs.takeIf { it > 0 } ?: 60_000L
        val start = (suggestion.startSec * 1000L).coerceIn(0L, (maxDur - 1000L).coerceAtLeast(0L))
        val end = (suggestion.endSec * 1000L).coerceIn(start + 1000L, maxDur)
        val style = when (suggestion.suggestedStyle.lowercase()) {
            "karaoke" -> CaptionStyle.KARAOKE
            "neon" -> CaptionStyle.NEON_GLOW
            "minimal" -> CaptionStyle.MINIMAL
            "pop" -> CaptionStyle.PUNCH_POP
            else -> CaptionStyle.HORMOZI
        }
        updateActiveProject {
            it.copy(
                trimStartMs = start,
                trimEndMs = end,
                viralScore = suggestion.viralScore,
                captionStyle = style.name,
                aiNotes = suggestion.hookLine,
                status = ClipStatus.READY.name
            )
        }
        showToast("Hook '${suggestion.title}' diterapkan!")
    }

    fun generateCaptionsForActiveProject(customContext: String = "") {
        val project = _activeProject.value ?: return
        viewModelScope.launch {
            _captionsAiState.value = AiTaskState.Loading
            try {
                val generated = aiService.generateTimedCaptions(
                    title = project.title,
                    topicOrNotes = customContext.ifBlank { project.aiNotes },
                    trimStartMs = project.trimStartMs,
                    trimEndMs = project.trimEndMs.coerceAtLeast(project.trimStartMs + 5_000L)
                )
                _activeCaptions.value = generated
                updateActiveProject { it.copy(captionsJson = CaptionSerializer.encode(generated)) }
                _captionsAiState.value = AiTaskState.Success(generated)
                showToast("${generated.size} caption animasi dibuat!")
            } catch (e: TimeoutCancellationException) {
                _captionsAiState.value = AiTaskState.Error("Pembuatan caption timeout. Coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Caption generation failed", e)
                _captionsAiState.value = AiTaskState.Error(e.localizedMessage ?: "Gagal membuat caption AI.")
            }
        }
    }

    fun generateEditPlanForActiveProject() {
        val project = _activeProject.value ?: return
        viewModelScope.launch {
            _editPlanState.value = AiTaskState.Loading
            try {
                val plan = aiService.recommendEditPlan(
                    title = project.title,
                    durationMs = (project.trimEndMs - project.trimStartMs).coerceAtLeast(15_000L),
                    width = project.width,
                    height = project.height
                )
                _editPlanState.value = AiTaskState.Success(plan)
            } catch (e: TimeoutCancellationException) {
                _editPlanState.value = AiTaskState.Error("Analisa edit AI timeout. Coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Edit plan failed", e)
                _editPlanState.value = AiTaskState.Error(e.localizedMessage ?: "Gagal menganalisa gaya edit.")
            }
        }
    }

    fun applyEditPlan(plan: AiEditRecommendation) {
        val filter = runCatching { FilterPreset.valueOf(plan.recommendedFilter) }.getOrDefault(FilterPreset.CYBER_NEON)
        val ratio = runCatching { AspectRatioOption.valueOf(plan.recommendedAspectRatio) }.getOrDefault(AspectRatioOption.PORTRAIT_9_16)
        val capStyle = runCatching { CaptionStyle.valueOf(plan.recommendedCaptionStyle) }.getOrDefault(CaptionStyle.HORMOZI)
        updateActiveProject {
            it.copy(
                filterPreset = filter.name,
                speed = plan.recommendedSpeed,
                aspectRatio = ratio.name,
                captionStyle = capStyle.name,
                viralScore = plan.viralScore,
                aiNotes = plan.pacingAdvice,
                status = ClipStatus.READY.name
            )
        }
        showToast("Semua rekomendasi AI diterapkan!")
    }

    fun generateSocialPack(topic: String, platform: String) {
        if (topic.isBlank()) return
        viewModelScope.launch {
            _socialPackState.value = AiTaskState.Loading
            try {
                val pack = aiService.generateSocialPack(topic.trim(), platform)
                _socialPackState.value = AiTaskState.Success(pack)
            } catch (e: TimeoutCancellationException) {
                _socialPackState.value = AiTaskState.Error("Permintaan AI timeout. Silakan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Social pack failed", e)
                _socialPackState.value = AiTaskState.Error(e.localizedMessage ?: "Gagal membuat paket caption & hashtag.")
            }
        }
    }

    fun generateScript(topic: String, durationSec: Int, tone: String) {
        if (topic.isBlank()) return
        viewModelScope.launch {
            _scriptState.value = AiTaskState.Loading
            try {
                val full = aiService.generateScriptStream(
                    topic = topic.trim(),
                    durationSec = durationSec,
                    tone = tone,
                    onDelta = { partial ->
                        _scriptState.value = AiTaskState.Streaming(partial)
                    }
                )
                if (full.isNotBlank()) {
                    _scriptState.value = AiTaskState.Success(full)
                } else {
                    _scriptState.value = AiTaskState.Error("Respons AI kosong.")
                }
            } catch (e: TimeoutCancellationException) {
                _scriptState.value = AiTaskState.Error("Pembuatan naskah timeout. Coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Script stream failed", e)
                _scriptState.value = AiTaskState.Error(e.localizedMessage ?: "Gagal membuat naskah.")
            }
        }
    }

    fun analyzeActiveVideoFrame(timeMs: Long) {
        val project = _activeProject.value ?: return
        if (project.localVideoPath.isBlank()) {
            _frameAnalysisState.value = AiTaskState.Error("Pilih video lokal terlebih dahulu agar AI bisa menganalisa frame asli.")
            return
        }
        viewModelScope.launch {
            _frameAnalysisState.value = AiTaskState.Loading
            try {
                val bitmap = VideoMediaEngine.extractAnalysisFrame(project.localVideoPath, timeMs)
                if (bitmap == null) {
                    _frameAnalysisState.value = AiTaskState.Error("Tidak bisa mengekstrak frame dari video.")
                    return@launch
                }
                val result = aiService.analyzeVideoFrame(bitmap, project.title) { partial ->
                    _frameAnalysisState.value = AiTaskState.Streaming(partial)
                }
                bitmap.recycle()
                if (result.isNotBlank()) {
                    _frameAnalysisState.value = AiTaskState.Success(result)
                } else {
                    _frameAnalysisState.value = AiTaskState.Error("Analisa frame kosong.")
                }
            } catch (e: TimeoutCancellationException) {
                _frameAnalysisState.value = AiTaskState.Error("Analisa visual timeout. Coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Frame analysis failed", e)
                _frameAnalysisState.value = AiTaskState.Error(e.localizedMessage ?: "Gagal menganalisa frame.")
            }
        }
    }

    fun sendChatMessage(message: String) {
        val clean = message.trim()
        if (clean.isBlank() || _isChatStreaming.value) return
        val historySnapshot = _chatMessages.value
        val userMsg = AiChatMessage(isUser = true, text = clean)
        val placeholderAiId = java.util.UUID.randomUUID().toString()
        _chatMessages.value = historySnapshot + userMsg
        _isChatStreaming.value = true
        _chatError.value = null

        val contextStr = _activeProject.value?.let {
            "Judul: ${it.title}, Durasi: ${it.durationMs / 1000}d, Rasio: ${it.aspectRatio}, Filter: ${it.filterPreset}"
        }.orEmpty()

        viewModelScope.launch {
            try {
                var addedPlaceholder = false
                val full = aiService.chatStream(
                    history = historySnapshot,
                    userMessage = clean,
                    activeProjectContext = contextStr,
                    onDelta = { partial ->
                        if (!addedPlaceholder) {
                            addedPlaceholder = true
                            _chatMessages.value = _chatMessages.value + AiChatMessage(
                                id = placeholderAiId,
                                isUser = false,
                                text = partial
                            )
                        } else {
                            _chatMessages.value = _chatMessages.value.map {
                                if (it.id == placeholderAiId) it.copy(text = partial) else it
                            }
                        }
                    }
                )
                if (!addedPlaceholder && full.isNotBlank()) {
                    _chatMessages.value = _chatMessages.value + AiChatMessage(
                        id = placeholderAiId,
                        isUser = false,
                        text = full
                    )
                }
            } catch (e: TimeoutCancellationException) {
                _chatError.value = "Koneksi AI timeout. Coba kirim ulang."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat stream failed", e)
                _chatError.value = e.localizedMessage ?: "Gagal mengirim pesan ke AI."
            } finally {
                _isChatStreaming.value = false
            }
        }
    }

    // ---------- Settings ----------

    fun setDefaultAspectRatio(value: AspectRatioOption) {
        viewModelScope.launch { preferences.setAspectRatio(value) }
    }

    fun setDefaultExportQuality(value: ExportQuality) {
        viewModelScope.launch { preferences.setExportQuality(value) }
    }

    fun setDefaultCaptionStyle(value: CaptionStyle) {
        viewModelScope.launch { preferences.setCaptionStyle(value) }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch { preferences.setHaptics(enabled) }
    }

    fun setUiSounds(enabled: Boolean) {
        viewModelScope.launch { preferences.setUiSounds(enabled) }
    }

    fun setAnimations(enabled: Boolean) {
        viewModelScope.launch { preferences.setAnimations(enabled) }
    }

    fun setAutoAiScan(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoAiScan(enabled) }
    }

    fun setUltraSmoothAnimations(enabled: Boolean) {
        viewModelScope.launch { preferences.setUltraSmoothAnimations(enabled) }
    }

    fun setDefaultWatermark(text: String) {
        viewModelScope.launch { preferences.setDefaultWatermark(text) }
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            _storageBytes.value = VideoMediaEngine.computeStorageBytes(ctx)
        }
    }

    fun clearTempCache() {
        viewModelScope.launch {
            VideoMediaEngine.clearTempCache(ctx)
            refreshStorageStats()
            showToast("Cache sementara berhasil dibersihkan!")
        }
    }
}
