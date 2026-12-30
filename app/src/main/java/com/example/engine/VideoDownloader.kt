package com.example.engine

import android.content.Context
import android.util.Log
import com.example.data.model.LinkInspection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URI
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import javax.net.ssl.SSLException

private const val TAG = "VideoDownloader"
private const val BROWSER_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

data class DownloadProgressUpdate(
    val fileName: String,
    val progress: Float,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val speedBytesPerSec: Long
)

class VideoDownloader(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val activeCall = AtomicReference<Call?>(null)

    fun cancelActiveDownload() {
        activeCall.getAndSet(null)?.cancel()
    }

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        val urlRegex = Regex("""https?://[^\s<>"'`]+""")
        val extracted = urlRegex.find(trimmed)?.value ?: trimmed
        val cleaned = extracted.trimEnd('.', ',', ';', ')', ']', '}', '!', '?')
            .trimStart('(', '[', '{', '"', '\'')
        return when {
            cleaned.startsWith("http://", ignoreCase = true) ||
                cleaned.startsWith("https://", ignoreCase = true) -> cleaned
            cleaned.contains(".") && !cleaned.contains(" ") -> "https://$cleaned"
            else -> cleaned
        }
    }

    fun detectPlatform(url: String): String {
        val host = runCatching { URI(url).host.orEmpty().lowercase() }.getOrDefault("")
        return when {
            isDirectVideoExtension(url) -> "Direct Video"
            "drive.google.com" in host || "drive.usercontent.google.com" in host -> "Google Drive"
            "dropbox.com" in host || "dropboxusercontent.com" in host -> "Dropbox"
            "github.com" in host || "raw.githubusercontent.com" in host -> "GitHub"
            "youtube.com" in host || "youtu.be" in host -> "YouTube"
            "tiktok.com" in host -> "TikTok"
            "instagram.com" in host -> "Instagram"
            "x.com" in host || "twitter.com" in host -> "X / Twitter"
            "vimeo.com" in host -> "Vimeo"
            "facebook.com" in host || "fb.watch" in host -> "Facebook"
            else -> "Tautan Web"
        }
    }

    private fun isDirectVideoExtension(url: String): Boolean {
        val clean = url.substringBefore("?").substringBefore("#").lowercase()
        return clean.endsWith(".mp4") ||
            clean.endsWith(".mov") ||
            clean.endsWith(".m4v") ||
            clean.endsWith(".webm") ||
            clean.endsWith(".mkv") ||
            clean.endsWith(".3gp")
    }

    private fun extensionFromContentType(contentType: String): String {
        val lower = contentType.lowercase()
        return when {
            "webm" in lower -> ".webm"
            "quicktime" in lower || "mov" in lower -> ".mov"
            "matroska" in lower || "mkv" in lower -> ".mkv"
            "3gpp" in lower -> ".3gp"
            "m4v" in lower -> ".m4v"
            else -> ".mp4"
        }
    }

    private fun resolveKnownDirectUrl(url: String): Pair<String, String?> {
        val httpUrl = url.toHttpUrlOrNull() ?: return url to null
        val host = httpUrl.host.lowercase()

        // Google Drive public file links
        if ("drive.google.com" in host) {
            val fileId = Regex("""/file/d/([a-zA-Z0-9_-]+)""").find(url)?.groupValues?.getOrNull(1)
                ?: httpUrl.queryParameter("id")
            if (!fileId.isNullOrBlank()) {
                return "https://drive.usercontent.google.com/download?id=$fileId&export=download&confirm=t" to "Google Drive"
            }
        }

        // Dropbox public share links
        if ("dropbox.com" in host) {
            val direct = httpUrl.newBuilder()
                .removeAllQueryParameters("dl")
                .removeAllQueryParameters("raw")
                .addQueryParameter("dl", "1")
                .build()
                .toString()
            return direct to "Dropbox"
        }

        // GitHub blob links pointing to video files
        if (host == "github.com" && "/blob/" in httpUrl.encodedPath) {
            val rawUrl = url
                .replaceFirst("https://github.com/", "https://raw.githubusercontent.com/")
                .replaceFirst("http://github.com/", "https://raw.githubusercontent.com/")
                .replaceFirst("/blob/", "/")
            if (isDirectVideoExtension(rawUrl)) {
                return rawUrl to "GitHub"
            }
        }

        return url to null
    }

    private fun buildRequest(url: String, isHead: Boolean = false, referer: String? = null, rangeHeader: String? = null): Request {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", BROWSER_USER_AGENT)
            .header("Accept", if (isHead) "*/*" else "video/mp4,video/webm,video/*,*/*;q=0.8")
            .header("Accept-Language", "id-ID,id;q=0.9,en-US;q=0.8,en;q=0.7")
        if (!referer.isNullOrBlank()) {
            builder.header("Referer", referer)
        }
        if (!rangeHeader.isNullOrBlank()) {
            builder.header("Range", rangeHeader)
        }
        if (isHead) builder.head()
        return builder.build()
    }

    private fun originOf(url: String): String? {
        val parsed = url.toHttpUrlOrNull() ?: return null
        return "${parsed.scheme}://${parsed.host}/"
    }

    private fun isVideoHeader(contentType: String, contentDisposition: String): Boolean {
        val ct = contentType.lowercase()
        val cd = contentDisposition.lowercase()
        if (ct.startsWith("video/")) return true
        if (ct.contains("octet-stream") && (isDirectVideoExtension(cd) || "attachment" in cd || "video" in cd)) return true
        if (isDirectVideoExtension(extractFileNameFromDisposition(contentDisposition).orEmpty())) return true
        return false
    }

    private fun hasVideoMagicBytes(bytes: ByteArray): Boolean {
        if (bytes.size >= 12) {
            // MP4 / MOV / M4V / 3GP: bytes 4..7 == "ftyp"
            if (bytes[4] == 'f'.code.toByte() &&
                bytes[5] == 't'.code.toByte() &&
                bytes[6] == 'y'.code.toByte() &&
                bytes[7] == 'p'.code.toByte()
            ) return true
        }
        if (bytes.size >= 4) {
            // WebM / MKV (EBML header): 0x1A 0x45 0xDF 0xA3
            if (bytes[0] == 0x1A.toByte() &&
                bytes[1] == 0x45.toByte() &&
                bytes[2] == 0xDF.toByte() &&
                bytes[3] == 0xA3.toByte()
            ) return true
            // AVI / RIFF
            if (bytes[0] == 'R'.code.toByte() &&
                bytes[1] == 'I'.code.toByte() &&
                bytes[2] == 'F'.code.toByte() &&
                bytes[3] == 'F'.code.toByte()
            ) return true
        }
        return false
    }

    private fun extractFileNameFromDisposition(disposition: String?): String? {
        if (disposition.isNullOrBlank()) return null
        val utf8Match = Regex("""filename\*\s*=\s*UTF-8''([^;\r\n]+)""", RegexOption.IGNORE_CASE)
            .find(disposition)?.groupValues?.getOrNull(1)
        if (!utf8Match.isNullOrBlank()) {
            return runCatching { java.net.URLDecoder.decode(utf8Match, "UTF-8") }.getOrDefault(utf8Match)
        }
        return Regex("""filename\s*=\s*"?([^";\r\n]+)"?""", RegexOption.IGNORE_CASE)
            .find(disposition)?.groupValues?.getOrNull(1)?.trim()
    }

    private fun inferTitleFromUrl(url: String, fallback: String): String {
        val raw = url.substringBefore("?").substringBefore("#").substringAfterLast("/")
            .substringBeforeLast(".")
            .replace(Regex("[_-]+"), " ")
            .trim()
        return if (raw.length in 2..80 && !raw.equals("download", true) && !raw.equals("uc", true)) {
            raw.replaceFirstChar { it.uppercase() }
        } else {
            fallback
        }
    }

    private fun extractEmbeddedVideoUrl(html: String, baseUrl: String): String? {
        val baseHttpUrl = baseUrl.toHttpUrlOrNull()
        val patterns = listOf(
            Regex("""<meta[^>]+property=["']og:video:secure_url["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+content=["']([^"']+)["'][^>]+property=["']og:video:secure_url["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+property=["']og:video:url["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+property=["']og:video["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+name=["']twitter:player:stream["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""<source[^>]+src=["']([^"']+\.(?:mp4|webm|mov|m4v)(?:\?[^"']*)?)["']""", RegexOption.IGNORE_CASE),
            Regex("""<video[^>]+src=["']([^"']+\.(?:mp4|webm|mov|m4v)(?:\?[^"']*)?)["']""", RegexOption.IGNORE_CASE),
            Regex("""<source[^>]+type=["']video/[^"']+["'][^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""<source[^>]+src=["']([^"']+)["'][^>]+type=["']video/[^"']+["']""", RegexOption.IGNORE_CASE)
        )
        for (pattern in patterns) {
            val candidate = pattern.find(html)?.groupValues?.getOrNull(1)
                ?.replace("&amp;", "&")
                ?.trim()
                ?: continue
            val resolved = if (baseHttpUrl != null) baseHttpUrl.resolve(candidate)?.toString() else candidate
            if (!resolved.isNullOrBlank() &&
                (resolved.startsWith("http://") || resolved.startsWith("https://")) &&
                !resolved.contains(".m3u8", ignoreCase = true) &&
                !resolved.contains(".mpd", ignoreCase = true)
            ) {
                return resolved
            }
        }
        return null
    }

    private fun isKnownDrmPlatform(platform: String): Boolean {
        return platform in setOf("YouTube", "TikTok", "Instagram", "X / Twitter", "Facebook", "Vimeo")
    }

    private fun platformNoticeReason(platform: String): String {
        return when (platform) {
            "YouTube", "TikTok", "Instagram", "X / Twitter", "Facebook", "Vimeo" ->
                "$platform membatasi pengunduhan file MP4 langsung dari aplikasi pihak ketiga. Simpan video lewat fitur resmi platform atau browser, lalu pilih dari Galeri — atau langsung buat Blueprint AI dari tautan ini."
            else ->
                "Halaman web ini tidak menampilkan file video MP4 langsung yang dapat diunduh. Pastikan tautan mengarah ke file video publik (.mp4/.mov/.webm), Google Drive, atau Dropbox."
        }
    }

    suspend fun inspectLink(rawUrl: String): Result<LinkInspection> = withContext(Dispatchers.IO) {
        val normalized = normalizeUrl(rawUrl)
        val parsed = normalized.toHttpUrlOrNull()
        if (parsed == null || (parsed.scheme != "http" && parsed.scheme != "https")) {
            return@withContext Result.failure(
                IllegalArgumentException("Format tautan tidak valid. Pastikan tautan diawali https:// atau http://.")
            )
        }

        val platform = detectPlatform(normalized)
        val (resolvedUrl, resolvedSource) = resolveKnownDirectUrl(normalized)

        // Known direct video file extension (.mp4, .mov, .webm, etc.)
        if (isDirectVideoExtension(resolvedUrl)) {
            return@withContext Result.success(
                LinkInspection(
                    rawUrl = normalized,
                    resolvedDownloadUrl = resolvedUrl,
                    platform = resolvedSource ?: "Direct Video",
                    isDirectVideo = true,
                    suggestedTitle = inferTitleFromUrl(resolvedUrl, "Klip dari Tautan")
                )
            )
        }

        // Known cloud-drive direct download rewrite (Google Drive / Dropbox)
        if (resolvedSource == "Google Drive" || resolvedSource == "Dropbox") {
            return@withContext Result.success(
                LinkInspection(
                    rawUrl = normalized,
                    resolvedDownloadUrl = resolvedUrl,
                    platform = resolvedSource,
                    isDirectVideo = true,
                    suggestedTitle = inferTitleFromUrl(normalized, "Video $resolvedSource")
                )
            )
        }

        // Fast HEAD probe for extensionless CDN video links
        try {
            val headReq = buildRequest(resolvedUrl, isHead = true, referer = originOf(resolvedUrl))
            client.newCall(headReq).execute().use { resp ->
                val ct = resp.header("Content-Type").orEmpty()
                val cd = resp.header("Content-Disposition").orEmpty()
                val sizeHint = resp.header("Content-Length")?.toLongOrNull() ?: -1L
                if (resp.isSuccessful && isVideoHeader(ct, cd)) {
                    val fileName = extractFileNameFromDisposition(cd)
                    val title = fileName?.substringBeforeLast(".")
                        ?.replace(Regex("[_-]+"), " ")
                        ?.trim()
                        ?.ifBlank { null }
                        ?: inferTitleFromUrl(resolvedUrl, "Klip Unduhan")
                    return@withContext Result.success(
                        LinkInspection(
                            rawUrl = normalized,
                            resolvedDownloadUrl = resp.request.url.toString(),
                            platform = "Direct Video",
                            isDirectVideo = true,
                            suggestedTitle = title,
                            fileSizeHintBytes = sizeHint
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "HEAD probe skipped for $resolvedUrl: ${e.message}")
        }

        // GET probe: handles servers rejecting HEAD, mislabeled Content-Type (magic bytes), and HTML meta/embedded <video>
        var title = "Klip $platform"
        var description = ""
        try {
            val getReq = buildRequest(resolvedUrl, isHead = false, referer = originOf(resolvedUrl))
            client.newCall(getReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    if (!isKnownDrmPlatform(platform)) {
                        return@withContext Result.failure(IllegalStateException(humanizeHttpError(resp.code)))
                    }
                    return@withContext Result.success(
                        LinkInspection(
                            rawUrl = normalized,
                            resolvedDownloadUrl = resolvedUrl,
                            platform = platform,
                            isDirectVideo = false,
                            suggestedTitle = title,
                            noticeReason = platformNoticeReason(platform)
                        )
                    )
                }

                val ct = resp.header("Content-Type").orEmpty()
                val cd = resp.header("Content-Disposition").orEmpty()
                val finalUrl = resp.request.url.toString()
                val sizeHint = resp.body?.contentLength() ?: -1L

                if (isVideoHeader(ct, cd)) {
                    val fileName = extractFileNameFromDisposition(cd)
                    return@withContext Result.success(
                        LinkInspection(
                            rawUrl = normalized,
                            resolvedDownloadUrl = finalUrl,
                            platform = "Direct Video",
                            isDirectVideo = true,
                            suggestedTitle = fileName?.substringBeforeLast(".")?.ifBlank { null }
                                ?: inferTitleFromUrl(finalUrl, "Klip Unduhan"),
                            fileSizeHintBytes = sizeHint
                        )
                    )
                }

                val body = resp.body
                if (body != null) {
                    val source = body.source()
                    source.request(131_072L)
                    val peekBytes = source.buffer.snapshot().toByteArray()
                    if (hasVideoMagicBytes(peekBytes)) {
                        return@withContext Result.success(
                            LinkInspection(
                                rawUrl = normalized,
                                resolvedDownloadUrl = finalUrl,
                                platform = "Direct Video",
                                isDirectVideo = true,
                                suggestedTitle = inferTitleFromUrl(finalUrl, "Klip Unduhan"),
                                fileSizeHintBytes = sizeHint
                            )
                        )
                    }

                    val html = peekBytes.toString(Charsets.UTF_8)
                    val ogTitle = Regex(
                        """<meta[^>]+property=["']og:title["'][^>]+content=["']([^"']+)["']""",
                        RegexOption.IGNORE_CASE
                    ).find(html)?.groupValues?.getOrNull(1)
                    val htmlTitle = Regex(
                        """<title[^>]*>(.*?)</title>""",
                        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
                    ).find(html)?.groupValues?.getOrNull(1)
                    val ogDesc = Regex(
                        """<meta[^>]+property=["']og:description["'][^>]+content=["']([^"']+)["']""",
                        RegexOption.IGNORE_CASE
                    ).find(html)?.groupValues?.getOrNull(1)

                    val parsedTitle = (ogTitle ?: htmlTitle)
                        ?.replace(Regex("\\s+"), " ")
                        ?.replace("&amp;", "&")
                        ?.replace("&#39;", "'")
                        ?.replace("&quot;", "\"")
                        ?.trim()
                    if (!parsedTitle.isNullOrBlank()) {
                        title = parsedTitle.take(80)
                    }
                    if (!ogDesc.isNullOrBlank()) {
                        description = ogDesc.replace("&amp;", "&").trim().take(200)
                    }

                    // For non-DRM web pages, try finding an embedded direct MP4/WebM URL
                    if (!isKnownDrmPlatform(platform)) {
                        val embeddedUrl = extractEmbeddedVideoUrl(html, finalUrl)
                        if (!embeddedUrl.isNullOrBlank()) {
                            return@withContext Result.success(
                                LinkInspection(
                                    rawUrl = normalized,
                                    resolvedDownloadUrl = embeddedUrl,
                                    platform = "Web Video",
                                    isDirectVideo = true,
                                    suggestedTitle = title,
                                    metaDescription = description
                                )
                            )
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "GET inspect warning for $resolvedUrl: ${e.message}")
            if (!isKnownDrmPlatform(platform)) {
                return@withContext Result.failure(IllegalStateException(humanizeNetworkError(e)))
            }
        }

        Result.success(
            LinkInspection(
                rawUrl = normalized,
                resolvedDownloadUrl = resolvedUrl,
                platform = platform,
                isDirectVideo = false,
                suggestedTitle = title,
                metaDescription = description,
                noticeReason = platformNoticeReason(platform)
            )
        )
    }

    suspend fun downloadDirectVideo(
        url: String,
        onProgress: (DownloadProgressUpdate) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val normalized = normalizeUrl(url)
        val (resolvedUrl, _) = resolveKnownDirectUrl(normalized)
        if (resolvedUrl.toHttpUrlOrNull() == null) {
            return@withContext Result.failure(IllegalArgumentException("Format tautan unduhan tidak valid."))
        }

        var attemptUrl = resolvedUrl
        var targetFile: File? = null
        try {
            // Allow up to 2 attempts to handle Google Drive confirm form redirect cleanly
            repeat(2) { attempt ->
                val resultFile = executeDownloadAttempt(
                    url = attemptUrl,
                    referer = originOf(normalized),
                    onProgress = onProgress
                )
                when (resultFile) {
                    is AttemptOutcome.Success -> return@withContext Result.success(resultFile.file)
                    is AttemptOutcome.RetryWithUrl -> {
                        if (attempt == 0) {
                            attemptUrl = resultFile.nextUrl
                        } else {
                            return@withContext Result.failure(
                                IllegalStateException("Server terus mengarahkan ke halaman konfirmasi, bukan file video.")
                            )
                        }
                    }
                    is AttemptOutcome.Failure -> return@withContext Result.failure(resultFile.error)
                }
            }
            Result.failure(IllegalStateException("Gagal mengunduh video dari tautan."))
        } catch (e: Exception) {
            targetFile?.takeIf { it.exists() }?.delete()
            Log.e(TAG, "Download failed for $attemptUrl", e)
            Result.failure(IllegalStateException(humanizeNetworkError(e), e))
        } finally {
            activeCall.set(null)
        }
    }

    private sealed interface AttemptOutcome {
        data class Success(val file: File) : AttemptOutcome
        data class RetryWithUrl(val nextUrl: String) : AttemptOutcome
        data class Failure(val error: Exception) : AttemptOutcome
    }

    private suspend fun executeDownloadAttempt(
        url: String,
        referer: String?,
        onProgress: (DownloadProgressUpdate) -> Unit
    ): AttemptOutcome {
        val clipsDir = File(context.filesDir, "clips").apply { mkdirs() }
        val request = buildRequest(url = url, isHead = false, referer = referer)
        val call = client.newCall(request)
        activeCall.set(call)

        var targetFile: File? = null
        return try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    return AttemptOutcome.Failure(IllegalStateException(humanizeHttpError(response.code)))
                }

                val contentType = response.header("Content-Type").orEmpty().lowercase()
                val contentDisposition = response.header("Content-Disposition").orEmpty()
                val body = response.body
                    ?: return AttemptOutcome.Failure(IllegalStateException("Respons server kosong."))

                // If server sent an HTML page instead of video bytes, check for Google Drive confirm link
                if (contentType.startsWith("text/html") || contentType.startsWith("application/xhtml")) {
                    val html = body.source().let { src ->
                        src.request(65_536L)
                        src.buffer.snapshot().utf8()
                    }
                    val confirmUrl = extractGoogleDriveConfirmUrl(html)
                    if (!confirmUrl.isNullOrBlank()) {
                        return AttemptOutcome.RetryWithUrl(confirmUrl)
                    }
                    val embedded = extractEmbeddedVideoUrl(html, response.request.url.toString())
                    if (!embedded.isNullOrBlank()) {
                        return AttemptOutcome.RetryWithUrl(embedded)
                    }
                    return AttemptOutcome.Failure(
                        IllegalArgumentException(
                            "Tautan mengembalikan halaman web (bukan file video). Jika memakai Google Drive/Dropbox, pastikan akses tautan diatur ke 'Siapa saja yang memiliki link'."
                        )
                    )
                }

                val rawName = extractFileNameFromDisposition(contentDisposition)
                    ?: url.substringBefore("?").substringBefore("#").substringAfterLast("/")
                        .takeIf { it.contains(".") && it.length in 5..64 }
                    ?: "klip_${System.currentTimeMillis()}${extensionFromContentType(contentType)}"

                val hasExt = isDirectVideoExtension(rawName)
                val baseSafe = rawName.replace(Regex("[^A-Za-z0-9._-]"), "_").take(64)
                val safeName = if (hasExt) baseSafe else "$baseSafe${extensionFromContentType(contentType)}"
                val file = File(clipsDir, "${System.currentTimeMillis()}_$safeName")
                targetFile = file

                val totalBytes = body.contentLength()
                var downloaded = 0L
                val startTime = System.currentTimeMillis()
                var lastEmit = 0L
                val firstChunk = ByteArray(32)
                var firstChunkLen = 0

                body.byteStream().use { input ->
                    FileOutputStream(file).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            if (firstChunkLen < firstChunk.size) {
                                val toCopy = minOf(read, firstChunk.size - firstChunkLen)
                                System.arraycopy(buffer, 0, firstChunk, firstChunkLen, toCopy)
                                firstChunkLen += toCopy
                            }
                            output.write(buffer, 0, read)
                            downloaded += read

                            val now = System.currentTimeMillis()
                            if (now - lastEmit >= 100L) {
                                val elapsedSec = ((now - startTime).coerceAtLeast(100L)) / 1000.0
                                val speed = (downloaded / elapsedSec).toLong()
                                val progress = if (totalBytes > 0) {
                                    (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    -1f
                                }
                                onProgress(
                                    DownloadProgressUpdate(
                                        fileName = safeName,
                                        progress = progress,
                                        downloadedBytes = downloaded,
                                        totalBytes = totalBytes,
                                        speedBytesPerSec = speed
                                    )
                                )
                                lastEmit = now
                            }
                        }
                        output.flush()
                    }
                }

                if (downloaded <= 0L) {
                    file.delete()
                    return AttemptOutcome.Failure(IllegalStateException("File yang diunduh kosong (0 byte)."))
                }

                // Detect mislabeled HTML error payload masquerading as octet-stream
                if (firstChunkLen >= 5) {
                    val headText = String(firstChunk, 0, firstChunkLen, Charsets.UTF_8).trimStart().lowercase()
                    if (headText.startsWith("<!doctype") || headText.startsWith("<html")) {
                        file.delete()
                        return AttemptOutcome.Failure(
                            IllegalArgumentException("Server mengirim halaman web, bukan file video MP4.")
                        )
                    }
                }

                onProgress(
                    DownloadProgressUpdate(
                        fileName = safeName,
                        progress = 1f,
                        downloadedBytes = downloaded,
                        totalBytes = if (totalBytes > 0) totalBytes else downloaded,
                        speedBytesPerSec = 0L
                    )
                )
                AttemptOutcome.Success(file)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            targetFile?.takeIf { it.exists() }?.delete()
            throw e
        } catch (e: Exception) {
            targetFile?.takeIf { it.exists() }?.delete()
            Log.e(TAG, "Download attempt failed for $url", e)
            AttemptOutcome.Failure(IllegalStateException(humanizeNetworkError(e), e))
        }
    }

    private fun extractGoogleDriveConfirmUrl(html: String): String? {
        val action = Regex("""<form[^>]+id=["']download-form["'][^>]+action=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)
            ?.replace("&amp;", "&")
            ?: return null
        val builder = action.toHttpUrlOrNull()?.newBuilder() ?: return null
        val inputRegex = Regex("""<input[^>]+type=["']hidden["'][^>]*>""", RegexOption.IGNORE_CASE)
        val nameRegex = Regex("""name=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        val valueRegex = Regex("""value=["']([^"']*)["']""", RegexOption.IGNORE_CASE)
        inputRegex.findAll(html).forEach { match ->
            val tag = match.value
            val name = nameRegex.find(tag)?.groupValues?.getOrNull(1)
            val value = valueRegex.find(tag)?.groupValues?.getOrNull(1)
            if (!name.isNullOrBlank() && value != null) {
                builder.setQueryParameter(name, value)
            }
        }
        return builder.build().toString()
    }

    private fun humanizeHttpError(code: Int): String = when (code) {
        401, 403 -> "Akses ditolak (HTTP $code). Pastikan tautan bersifat publik dan tidak terkunci login."
        404 -> "File video tidak ditemukan (HTTP 404). Periksa kembali tautan yang ditempel."
        429 -> "Terlalu banyak permintaan ke server (HTTP 429). Tunggu sebentar lalu coba lagi."
        in 500..599 -> "Server video sedang bermasalah (HTTP $code). Coba lagi beberapa saat."
        else -> "Gagal mengunduh (HTTP $code). Pastikan tautan dapat diakses publik."
    }

    private fun humanizeNetworkError(e: Exception): String = when (e) {
        is UnknownHostException -> "Tidak ada koneksi internet atau alamat situs tidak ditemukan."
        is SocketTimeoutException -> "Koneksi timeout saat menghubungi server video. Coba lagi."
        is SSLException -> "Koneksi aman (HTTPS) ditolak oleh server video."
        is IOException -> e.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Gangguan jaringan saat mengunduh video."
        else -> e.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Gagal mengunduh video dari tautan."
    }
}
