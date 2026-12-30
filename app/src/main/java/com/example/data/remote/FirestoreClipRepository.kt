package com.example.data.remote

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.model.AspectRatioOption
import com.example.data.model.CaptionStyle
import com.example.data.model.ClipProject
import com.example.data.model.ClipStatus
import com.example.data.model.FilterPreset
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class CloudClipProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val sourceUrl: String = "",
    val durationMs: Long = 0L,
    val width: Long = 1080L,
    val height: Long = 1920L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val speed: Double = 1.0,
    val volume: Double = 1.0,
    val muted: Boolean = false,
    val fadeIn: Boolean = false,
    val fadeOut: Boolean = true,
    val aspectRatio: String = AspectRatioOption.PORTRAIT_9_16.name,
    val filterPreset: String = FilterPreset.ORIGINAL.name,
    val filterIntensity: Double = 0.85,
    val captionStyle: String = CaptionStyle.HORMOZI.name,
    val captionsJson: String = "[]",
    val watermarkText: String = "",
    val showSafeZone: Boolean = false,
    val viralScore: Long = 0L,
    val aiNotes: String = "",
    val status: String = ClipStatus.DRAFT.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class FirestoreClipRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google sebelum mengakses Firestore.")
    }

    private fun sanitizeEnumName(raw: String, allowed: Set<String>, fallback: String): String {
        return if (raw in allowed) raw else fallback
    }

    private fun sanitizeDocId(rawId: String): String {
        return rawId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "clip_default" }
    }

    fun observeCloudProjects(): Flow<List<CloudClipProject>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/projects"
        emitAll(
            db.collection("users").document(uid).collection("projects")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudClipProject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        photoUrl: String?,
        defaultAspectRatio: AspectRatioOption,
        defaultCaptionStyle: CaptionStyle
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val snap = ref.get().await()
            val safeName = displayName.trim().take(80).ifBlank { "Kreator KlipAI" }
            val safePhoto = photoUrl?.trim()?.take(500)?.takeIf { it.isNotBlank() }

            if (!snap.exists()) {
                val createMap = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeName)
                    if (safePhoto != null) put("photoUrl", safePhoto)
                    put("defaultAspectRatio", defaultAspectRatio.name)
                    put("defaultCaptionStyle", defaultCaptionStyle.name)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(createMap).await()
            } else {
                val updateMap = buildMap<String, Any> {
                    put("displayName", safeName)
                    if (safePhoto != null) put("photoUrl", safePhoto)
                    put("defaultAspectRatio", defaultAspectRatio.name)
                    put("defaultCaptionStyle", defaultCaptionStyle.name)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertClipProject(project: ClipProject): Result<Unit> {
        val docId = sanitizeDocId(project.id)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("projects").document(docId)
            docPath = ref.path

            val safeTitle = project.title.trim().take(140).ifBlank { "Klip Tanpa Judul" }
            val safeSource = project.sourceUrl.take(1000)
            val safeAspect = sanitizeEnumName(
                project.aspectRatio,
                AspectRatioOption.entries.map { it.name }.toSet(),
                AspectRatioOption.PORTRAIT_9_16.name
            )
            val safeFilter = sanitizeEnumName(
                project.filterPreset,
                FilterPreset.entries.map { it.name }.toSet(),
                FilterPreset.ORIGINAL.name
            )
            val safeCaption = sanitizeEnumName(
                project.captionStyle,
                CaptionStyle.entries.map { it.name }.toSet(),
                CaptionStyle.HORMOZI.name
            )
            val safeStatus = sanitizeEnumName(
                project.status,
                ClipStatus.entries.map { it.name }.toSet(),
                ClipStatus.DRAFT.name
            )

            val mutableFields = mapOf<String, Any>(
                "title" to safeTitle,
                "sourceUrl" to safeSource,
                "durationMs" to project.durationMs.coerceIn(0L, 86_400_000L),
                "width" to project.width.toLong().coerceIn(0L, 16_384L),
                "height" to project.height.toLong().coerceIn(0L, 16_384L),
                "trimStartMs" to project.trimStartMs.coerceIn(0L, 86_400_000L),
                "trimEndMs" to project.trimEndMs.coerceIn(0L, 86_400_000L),
                "speed" to project.speed.toDouble().coerceIn(0.25, 4.0),
                "volume" to project.volume.toDouble().coerceIn(0.0, 1.0),
                "muted" to project.isMuted,
                "fadeIn" to project.fadeIn,
                "fadeOut" to project.fadeOut,
                "aspectRatio" to safeAspect,
                "filterPreset" to safeFilter,
                "filterIntensity" to project.filterIntensity.toDouble().coerceIn(0.0, 1.0),
                "captionStyle" to safeCaption,
                "captionsJson" to project.captionsJson.take(20_000),
                "watermarkText" to project.watermarkText.take(80),
                "showSafeZone" to project.showSafeZone,
                "viralScore" to project.viralScore.toLong().coerceIn(0L, 100L),
                "aiNotes" to project.aiNotes.take(2_000),
                "status" to safeStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val existing = ref.get().await()
            if (!existing.exists()) {
                val createPayload = mutableFields.toMutableMap().apply {
                    put("userId", uid)
                    put("createdAt", FieldValue.serverTimestamp())
                }
                ref.set(createPayload).await()
            } else {
                // Partial update preserves immutable userId & createdAt
                ref.update(mutableFields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteClipProject(projectId: String): Result<Unit> {
        val docId = sanitizeDocId(projectId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("projects").document(docId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
