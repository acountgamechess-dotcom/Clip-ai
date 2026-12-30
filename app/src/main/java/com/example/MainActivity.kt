package com.example

import android.app.Application
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppTab
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutUser
import com.example.ui.components.AmbientStudioBackdrop
import com.example.ui.components.AnimatedToastBanner
import com.example.ui.components.StudioBottomBar
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ClipEditorScreen
import com.example.ui.screens.ImportLinkSheet
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioHomeScreen
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.motion.LocalMotionConfig
import com.example.ui.motion.LocalUiSound
import com.example.ui.motion.MotionConfig
import com.example.ui.motion.MotionTokens
import com.example.ui.motion.UiSoundEngine
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.motion.LocalMotionConfig
import com.example.ui.motion.LocalUiSound
import com.example.ui.motion.MotionConfig
import com.example.ui.motion.MotionTokens
import com.example.ui.motion.UiSoundEngine
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.KlipAITheme
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.viewmodel.KlipViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {

    private var pendingSharedUrlState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        // Handle shared links sent from other apps (YouTube, TikTok, Browser)
        handleIncomingSharedIntent(intent)

        enableEdgeToEdge()

        val app = application
        setContent {
            KlipAITheme {
                val pendingSharedUrl by pendingSharedUrlState
                AppAuthGate(
                    application = app,
                    pendingSharedUrl = pendingSharedUrl,
                    onConsumeSharedUrl = { pendingSharedUrlState.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
        handleIncomingSharedIntent(intent)
    }

    private fun handleIncomingSharedIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            val urlRegex = Regex("""https?://[^\s<>"]+""")
            val extractedUrl = urlRegex.find(sharedText)?.value
            if (!extractedUrl.isNullOrBlank()) {
                pendingSharedUrlState.value = extractedUrl
            }
        }
    }
}

@Composable
private fun AppAuthGate(
    application: Application,
    pendingSharedUrl: String?,
    onConsumeSharedUrl: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    if (currentUser == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = currentUser!!.uid
        val displayName = currentUser?.displayName.orEmpty()
        val email = currentUser?.email.orEmpty()
        key(uid) {
            val vm: KlipViewModel = viewModel(
                key = uid,
                factory = KlipViewModel.factory(application, uid)
            )
            LaunchedEffect(pendingSharedUrl) {
                if (!pendingSharedUrl.isNullOrBlank()) {
                    vm.openImportSheet(pendingSharedUrl)
                    onConsumeSharedUrl()
                }
            }
            KlipAiAppRoot(
                viewModel = vm,
                userDisplayName = displayName,
                userEmail = email
            )
        }
    }
}

@Composable
private fun KlipAiAppRoot(
    viewModel: KlipViewModel,
    userDisplayName: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val showImportSheet by viewModel.showImportSheet.collectAsStateWithLifecycle()
    val pendingUrl by viewModel.pendingImportUrl.collectAsStateWithLifecycle()
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val activeCaptions by viewModel.activeCaptions.collectAsStateWithLifecycle()
    val filmstripFrames by viewModel.filmstripFrames.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val toast by viewModel.toast.collectAsStateWithLifecycle()
    val isImportingLocal by viewModel.isImportingLocal.collectAsStateWithLifecycle()
    val storageBytes by viewModel.storageBytes.collectAsStateWithLifecycle()
    val cloudSyncActive by viewModel.cloudSyncActive.collectAsStateWithLifecycle()
    val cloudSyncError by viewModel.cloudSyncError.collectAsStateWithLifecycle()

    val clipSuggestionsState by viewModel.clipSuggestionsState.collectAsStateWithLifecycle()
    val captionsAiState by viewModel.captionsAiState.collectAsStateWithLifecycle()
    val editPlanState by viewModel.editPlanState.collectAsStateWithLifecycle()
    val socialPackState by viewModel.socialPackState.collectAsStateWithLifecycle()
    val scriptState by viewModel.scriptState.collectAsStateWithLifecycle()
    val frameAnalysisState by viewModel.frameAnalysisState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatStreaming by viewModel.isChatStreaming.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()

    // Zero-permission Android Photo Picker for selecting videos
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importPickedVideo(uri)
        }
    }

    fun launchVideoPicker() {
        videoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }

    val uiSoundEngine = remember { UiSoundEngine() }
    LaunchedEffect(settings.uiSoundsEnabled) {
        uiSoundEngine.setEnabled(settings.uiSoundsEnabled)
    }
    DisposableEffect(uiSoundEngine) {
        onDispose { uiSoundEngine.release() }
    }

    val motionConfig = remember(settings.animationsEnabled, settings.ultraSmoothAnimations, settings.uiSoundsEnabled, settings.hapticsEnabled) {
        MotionConfig(
            animationsEnabled = settings.animationsEnabled,
            ultraSmooth = settings.ultraSmoothAnimations,
            soundsEnabled = settings.uiSoundsEnabled,
            hapticsEnabled = settings.hapticsEnabled
        )
    }

    CompositionLocalProvider(
        LocalMotionConfig provides motionConfig,
        LocalUiSound provides uiSoundEngine
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Main Tab Shell
        AmbientStudioBackdrop(ultraSmooth = settings.ultraSmoothAnimations) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        if (settings.animationsEnabled) {
                            fadeIn(tween(MotionTokens.DURATION_MEDIUM)) + slideInVertically(
                                initialOffsetY = { it / 28 },
                                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy)
                            ) togetherWith fadeOut(tween(170))
                        } else {
                            fadeIn(androidx.compose.animation.core.snap()) togetherWith fadeOut(androidx.compose.animation.core.snap())
                        }
                    },
                    label = "main_tab_transition"
                ) { tab ->
                    when (tab) {
                        AppTab.STUDIO -> StudioHomeScreen(
                            projects = projects,
                            hapticsEnabled = settings.hapticsEnabled,
                            onOpenImportLink = { viewModel.openImportSheet() },
                            onPickLocalVideo = { launchVideoPicker() },
                            onOpenAiStudio = { viewModel.selectTab(AppTab.AI_EDIT) },
                            onOpenLibrary = { viewModel.selectTab(AppTab.LIBRARY) },
                            onOpenProject = { viewModel.openProject(it) }
                        )

                        AppTab.AI_EDIT -> AiStudioScreen(
                            hapticsEnabled = settings.hapticsEnabled,
                            clipSuggestionsState = clipSuggestionsState,
                            scriptState = scriptState,
                            socialPackState = socialPackState,
                            chatMessages = chatMessages,
                            isChatStreaming = isChatStreaming,
                            chatError = chatError,
                            onGenerateHooks = { topic, dur -> viewModel.suggestViralClipsForTopic(topic, dur) },
                            onGenerateScript = { topic, dur, tone -> viewModel.generateScript(topic, dur, tone) },
                            onGenerateSocialPack = { topic, platform -> viewModel.generateSocialPack(topic, platform) },
                            onSendChat = { msg -> viewModel.sendChatMessage(msg) },
                            onCopiedToast = { msg -> viewModel.showToast(msg) }
                        )

                        AppTab.LIBRARY -> LibraryScreen(
                            projects = projects,
                            hapticsEnabled = settings.hapticsEnabled,
                            onOpenImport = { viewModel.openImportSheet() },
                            onPickVideo = { launchVideoPicker() },
                            onOpenProject = { viewModel.openProject(it) },
                            onDuplicateProject = { viewModel.duplicateProject(it) },
                            onDeleteProject = { viewModel.deleteProject(it) }
                        )

                        AppTab.SETTINGS -> SettingsScreen(
                            settings = settings,
                            storageBytes = storageBytes,
                            userDisplayName = userDisplayName,
                            userEmail = userEmail,
                            cloudSyncActive = cloudSyncActive,
                            cloudSyncError = cloudSyncError,
                            onSignOut = {
                                signOutUser(
                                    credentialManager = credentialManager,
                                    scope = scope
                                )
                            },
                            onAspectRatioChange = viewModel::setDefaultAspectRatio,
                            onExportQualityChange = viewModel::setDefaultExportQuality,
                            onCaptionStyleChange = viewModel::setDefaultCaptionStyle,
                            onHapticsChange = viewModel::setHaptics,
                            onUiSoundsChange = viewModel::setUiSounds,
                            onAnimationsChange = viewModel::setAnimations,
                            onAutoAiScanChange = viewModel::setAutoAiScan,
                            onUltraAnimChange = viewModel::setUltraSmoothAnimations,
                            onWatermarkChange = viewModel::setDefaultWatermark,
                            onTestToast = { msg -> viewModel.showToast(msg) },
                            onClearCache = viewModel::clearTempCache
                        )
                    }
                }
            }

            // Floating Animated Bottom Nav Bar
            StudioBottomBar(
                currentTab = currentTab,
                onSelectTab = viewModel::selectTab,
                hapticsEnabled = settings.hapticsEnabled,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // Full-Screen Animated Clip Editor Overlay
        AnimatedVisibility(
            visible = activeProject != null,
            enter = slideInVertically(
                initialOffsetY = { it / 6 },
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
            ) + fadeIn(tween(220)),
            exit = slideOutVertically(targetOffsetY = { it / 6 }) + fadeOut(tween(180))
        ) {
            activeProject?.let { project ->
                ClipEditorScreen(
                    project = project,
                    captions = activeCaptions,
                    filmstripFrames = filmstripFrames,
                    exportState = exportState,
                    defaultExportQuality = settings.defaultExportQuality,
                    hapticsEnabled = settings.hapticsEnabled,
                    clipSuggestionsState = clipSuggestionsState,
                    captionsAiState = captionsAiState,
                    editPlanState = editPlanState,
                    frameAnalysisState = frameAnalysisState,
                    onBack = viewModel::closeEditor,
                    onPickVideo = { launchVideoPicker() },
                    onUpdateProject = viewModel::updateActiveProject,
                    onAddCaption = viewModel::addCaption,
                    onDeleteCaption = viewModel::deleteCaption,
                    onReorderCaption = viewModel::reorderCaptions,
                    onRunViralScan = { viewModel.suggestViralClipsForProject(project) },
                    onApplyClipSuggestion = viewModel::applyClipSuggestion,
                    onGenerateCaptions = viewModel::generateCaptionsForActiveProject,
                    onGenerateEditPlan = viewModel::generateEditPlanForActiveProject,
                    onApplyEditPlan = viewModel::applyEditPlan,
                    onAnalyzeFrame = viewModel::analyzeActiveVideoFrame,
                    onExport = viewModel::exportActiveProject,
                    onSaveToGallery = viewModel::saveLastExportToGallery,
                    onResetExport = viewModel::resetExportState
                )
            }
        }

        // Import Link Modal Sheet
        if (showImportSheet) {
            ImportLinkSheet(
                urlText = pendingUrl,
                downloadState = downloadState,
                hapticsEnabled = settings.hapticsEnabled,
                onUrlChange = viewModel::updatePendingUrl,
                onStartDownload = viewModel::inspectAndDownloadLink,
                onCancelDownload = viewModel::cancelDownload,
                onCreateBlueprint = viewModel::createProjectFromPlatformLink,
                onPickLocalVideo = {
                    viewModel.closeImportSheet()
                    launchVideoPicker()
                },
                onDismiss = viewModel::closeImportSheet
            )
        }

        // Local video copying overlay
        if (isImportingLocal) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBase.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = StudioSurfaceElevated,
                    shadowElevation = 12.dp
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = ElectricCyan, modifier = Modifier.size(38.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("Memuat video ke studio...", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    }
                }
            }
        }

        // Floating Top Animated Toast Banner
        AnimatedToastBanner(
            event = toast,
            onDismiss = viewModel::dismissToast,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 12.dp)
        )
    }
    }
}
