package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AiChatMessage
import com.example.data.model.AiClipSuggestion
import com.example.data.model.AiEditRecommendation
import com.example.data.model.AiSocialPack
import com.example.data.model.TimedCaption
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "KlipAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

private val STUDIO_SYSTEM_INSTRUCTION = content {
    text(
        "Kamu adalah KlipAI Director, editor video pendek & strategi konten viral kelas dunia berbahasa Indonesia. " +
            "Gaya jawabanmu tajam, kreatif, modern, langsung bisa dieksekusi untuk TikTok, Instagram Reels, dan YouTube Shorts."
    )
}

class KlipAiService {

    // Text / Streaming models
    private fun textModel(name: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = name,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = STUDIO_SYSTEM_INSTRUCTION
        )

    private val primaryTextModel by lazy { textModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackTextModel by lazy { textModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    // Structured JSON schemas
    private val clipSuggestionsSchema = Schema.obj(
        properties = mapOf(
            "clips" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Judul pendek menarik untuk klip"),
                        "hookLine" to Schema.string(description = "Kalimat hook pembuka 3 detik pertama"),
                        "startSec" to Schema.integer(description = "Detik mulai klip"),
                        "endSec" to Schema.integer(description = "Detik akhir klip"),
                        "viralScore" to Schema.integer(description = "Skor potensi viral 50-99"),
                        "reason" to Schema.string(description = "Alasan singkat kenapa segmen ini menarik"),
                        "suggestedStyle" to Schema.enumeration(
                            values = listOf("Hormozi", "Karaoke", "Neon", "Minimal", "Pop"),
                            description = "Gaya caption terbaik"
                        )
                    )
                ),
                description = "Daftar 4 rekomendasi klip viral"
            )
        )
    )

    private val captionsSchema = Schema.obj(
        properties = mapOf(
            "captions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "startMs" to Schema.integer(description = "Waktu mulai dalam milidetik"),
                        "endMs" to Schema.integer(description = "Waktu akhir dalam milidetik"),
                        "text" to Schema.string(description = "Teks subtitle pendek 3-7 kata yang punchy")
                    )
                ),
                description = "Daftar segmen subtitle berurutan"
            )
        )
    )

    private val socialPackSchema = Schema.obj(
        properties = mapOf(
            "titles" to Schema.array(items = Schema.string(), description = "4 judul click-worthy"),
            "caption" to Schema.string(description = "Caption menarik + CTA komentar"),
            "hashtags" to Schema.array(items = Schema.string(), description = "8 hashtag relevan tanpa spasi"),
            "bestTimeToPost" to Schema.string(description = "Jam posting ideal WIB"),
            "hookScore" to Schema.integer(description = "Skor kekuatan hook 50-99")
        )
    )

    private val editPlanSchema = Schema.obj(
        properties = mapOf(
            "recommendedFilter" to Schema.enumeration(
                values = listOf("ORIGINAL", "CYBER_NEON", "CINEMA_TEAL", "WARM_GOLD", "NEON_CORAL", "NOIR_BW", "RETRO_FADE")
            ),
            "recommendedSpeed" to Schema.double(description = "Kecepatan ideal antara 0.75 sampai 1.5"),
            "recommendedAspectRatio" to Schema.enumeration(
                values = listOf("PORTRAIT_9_16", "PORTRAIT_4_5", "SQUARE_1_1", "LANDSCAPE_16_9")
            ),
            "recommendedCaptionStyle" to Schema.enumeration(
                values = listOf("HORMOZI", "KARAOKE", "NEON_GLOW", "MINIMAL", "PUNCH_POP")
            ),
            "pacingAdvice" to Schema.string(description = "Saran singkat editing & ritme 2 kalimat"),
            "viralScore" to Schema.integer(description = "Estimasi skor viral 50-99")
        )
    )

    private fun jsonModel(name: String, level: ThinkingLevel, schema: Schema): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = name,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = STUDIO_SYSTEM_INSTRUCTION
        )

    private val primaryClipModel by lazy { jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, clipSuggestionsSchema) }
    private val fallbackClipModel by lazy { jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, clipSuggestionsSchema) }

    private val primaryCaptionModel by lazy { jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, captionsSchema) }
    private val fallbackCaptionModel by lazy { jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, captionsSchema) }

    private val primarySocialModel by lazy { jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, socialPackSchema) }
    private val fallbackSocialModel by lazy { jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, socialPackSchema) }

    private val primaryEditPlanModel by lazy { jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, editPlanSchema) }
    private val fallbackEditPlanModel by lazy { jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, editPlanSchema) }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamText(model: GenerativeModel, prompt: String, onDelta: (String) -> Unit): String {
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                sb.append(delta)
                onDelta(sb.toString())
            }
        }
        return sb.toString()
    }

    private suspend fun streamJson(model: GenerativeModel, prompt: String): String {
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            sb.append(chunk.text.orEmpty())
        }
        return sb.toString()
    }

    suspend fun suggestViralClips(
        title: String,
        sourceUrl: String,
        durationSec: Int,
        notes: String = ""
    ): List<AiClipSuggestion> {
        val safeDur = durationSec.coerceAtLeast(15)
        val prompt = """
            Analisa konsep video berikut dan rekomendasikan tepat 4 segmen klip pendek paling potensial viral:
            - Judul: $title
            - Tautan sumber: ${sourceUrl.ifBlank { "Video lokal galeri" }}
            - Durasi total: $safeDur detik
            - Catatan konteks: ${notes.ifBlank { "Buat variasi hook edukasi, emosi, dan punchline." }}
            Pastikan startSec dan endSec berada di rentang 0 sampai $safeDur, dan durasi tiap klip antara 5 sampai ${minOf(60, safeDur)} detik.
            Gunakan Bahasa Indonesia yang energik dan modern.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryClipModel, fallbackClipModel) { model ->
            streamJson(model, prompt)
        }
        val root = JSONObject(jsonStr)
        val arr = root.getJSONArray("clips")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val s = o.optInt("startSec", 0).coerceIn(0, (safeDur - 3).coerceAtLeast(0))
            val e = o.optInt("endSec", minOf(s + 15, safeDur)).coerceIn(s + 3, safeDur)
            AiClipSuggestion(
                title = o.getString("title"),
                hookLine = o.getString("hookLine"),
                startSec = s,
                endSec = e,
                viralScore = o.optInt("viralScore", 82).coerceIn(50, 99),
                reason = o.optString("reason", ""),
                suggestedStyle = o.optString("suggestedStyle", "Hormozi")
            )
        }
    }

    suspend fun generateTimedCaptions(
        title: String,
        topicOrNotes: String,
        trimStartMs: Long,
        trimEndMs: Long
    ): List<TimedCaption> {
        val clipDuration = (trimEndMs - trimStartMs).coerceAtLeast(4_000L)
        val segments = (clipDuration / 3500L).toInt().coerceIn(3, 8)
        val prompt = """
            Buat $segments baris subtitle pendek berdurasi sinkron untuk klip video berikut:
            - Judul: $title
            - Konteks/Ide: ${topicOrNotes.ifBlank { "Hook pembuka viral, poin utama singkat, dan ajakan komentar." }}
            - Rentang waktu absolut: $trimStartMs ms sampai $trimEndMs ms (durasi total $clipDuration ms).
            Tiap baris 3-7 kata saja agar enak dibaca di layar vertikal Reels/TikTok.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryCaptionModel, fallbackCaptionModel) { model ->
            streamJson(model, prompt)
        }
        val root = JSONObject(jsonStr)
        val arr = root.getJSONArray("captions")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val s = o.optLong("startMs", trimStartMs + i * (clipDuration / segments))
            val e = o.optLong("endMs", (s + (clipDuration / segments)).coerceAtMost(trimEndMs))
            TimedCaption(
                startMs = s.coerceIn(trimStartMs, trimEndMs - 500L),
                endMs = e.coerceIn(s + 500L, trimEndMs),
                text = o.getString("text")
            )
        }
    }

    suspend fun generateSocialPack(topic: String, platform: String): AiSocialPack {
        val prompt = """
            Buatkan paket siap upload untuk platform $platform berdasarkan ide/tautan video ini:
            "$topic"
            Sertakan 4 judul click-worthy, 1 caption menarik dengan CTA, 8 hashtag Indonesia yang relevan (awalan #), jam posting ideal WIB, dan hookScore.
        """.trimIndent()

        val jsonStr = runWithFallback(primarySocialModel, fallbackSocialModel) { model ->
            streamJson(model, prompt)
        }
        val root = JSONObject(jsonStr)
        val titlesArr = root.getJSONArray("titles")
        val tagsArr = root.getJSONArray("hashtags")
        return AiSocialPack(
            titles = (0 until titlesArr.length()).map { titlesArr.getString(it) },
            caption = root.getString("caption"),
            hashtags = (0 until tagsArr.length()).map { tagsArr.getString(it) },
            bestTimeToPost = root.optString("bestTimeToPost", "19:30 WIB"),
            hookScore = root.optInt("hookScore", 86).coerceIn(50, 99)
        )
    }

    suspend fun recommendEditPlan(
        title: String,
        durationMs: Long,
        width: Int,
        height: Int
    ): AiEditRecommendation {
        val prompt = """
            Berikan rekomendasi edit otomatis untuk klip video:
            - Judul: $title
            - Durasi: ${durationMs / 1000} detik
            - Resolusi: ${width}x${height}
            Pilih filter warna, kecepatan playback (0.75-1.5), rasio aspek, gaya caption, dan saran pacing singkat 2 kalimat.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryEditPlanModel, fallbackEditPlanModel) { model ->
            streamJson(model, prompt)
        }
        val o = JSONObject(jsonStr)
        return AiEditRecommendation(
            recommendedFilter = o.optString("recommendedFilter", "CYBER_NEON"),
            recommendedSpeed = o.optDouble("recommendedSpeed", 1.1).toFloat().coerceIn(0.75f, 1.5f),
            recommendedAspectRatio = o.optString("recommendedAspectRatio", "PORTRAIT_9_16"),
            recommendedCaptionStyle = o.optString("recommendedCaptionStyle", "HORMOZI"),
            pacingAdvice = o.optString("pacingAdvice", "Gunakan cut cepat di 3 detik pertama untuk menaikkan retensi."),
            viralScore = o.optInt("viralScore", 88).coerceIn(50, 99)
        )
    }

    suspend fun generateScriptStream(
        topic: String,
        durationSec: Int,
        tone: String,
        onDelta: (String) -> Unit
    ): String {
        val prompt = """
            Buat naskah & storyboard video pendek berdurasi $durationSec detik.
            Topik: $topic
            Gaya bahasa: $tone
            Format dengan rapi:
            1. [0-3d] HOOK VISUAL & UCAPAN
            2. [Isi] POIN UTAMA + Arahan B-roll/Transisi
            3. [Ending] CTA kuat
            4. Tips musik & efek suara
        """.trimIndent()
        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            streamText(model, prompt, onDelta)
        }
    }

    suspend fun analyzeVideoFrame(bitmap: Bitmap, title: String, onDelta: (String) -> Unit): String {
        val multimodalPrompt = content {
            image(bitmap)
            text(
                "Ini adalah frame asli dari video '$title'. Sebagai editor profesional, analisa dalam Bahasa Indonesia:\n" +
                    "1. Komposisi & framing (cocokkah untuk 9:16 Reels/TikTok?)\n" +
                    "2. Pencahayaan & rekomendasi color grading/filter\n" +
                    "3. Posisi caption terbaik agar tidak menutupi objek utama\n" +
                    "4. Skor estetika visual (0-100) dan 1 saran peningkatan cepat."
            )
        }
        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(multimodalPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    onDelta(sb.toString())
                }
            }
            sb.toString()
        }
    }

    suspend fun chatStream(
        history: List<AiChatMessage>,
        userMessage: String,
        activeProjectContext: String,
        onDelta: (String) -> Unit
    ): String {
        val sdkHistory = history.takeLast(8).map { msg ->
            content(if (msg.isUser) "user" else "model") { text(msg.text) }
        }
        val contextualPrompt = if (activeProjectContext.isNotBlank()) {
            "[Konteks proyek aktif: $activeProjectContext]\n\n$userMessage"
        } else {
            userMessage
        }
        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val chat = model.startChat(history = sdkHistory)
            val sb = StringBuilder()
            chat.sendMessageStream(contextualPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    onDelta(sb.toString())
                }
            }
            sb.toString()
        }
    }
}
