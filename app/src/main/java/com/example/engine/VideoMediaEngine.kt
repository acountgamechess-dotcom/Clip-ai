package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.Locale

private const val TAG = "VideoMediaEngine"

data class VideoMetadata(
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val thumbnailPath: String,
    val displayName: String
)

object VideoMediaEngine {

    suspend fun copyPickedUriToLocal(context: Context, uri: Uri): Result<Pair<File, String>> =
        withContext(Dispatchers.IO) {
            try {
                var displayName = "Klip_${System.currentTimeMillis() % 10000}.mp4"
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (idx >= 0) {
                                val name = cursor.getString(idx)
                                if (!name.isNullOrBlank()) displayName = name
                            }
                        }
                    }

                val clipsDir = File(context.filesDir, "clips").apply { mkdirs() }
                val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                val destFile = File(clipsDir, "${System.currentTimeMillis()}_$safeName")

                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output, bufferSize = 32 * 1024)
                        output.flush()
                    }
                } ?: return@withContext Result.failure(IllegalStateException("Tidak dapat membuka file video terpilih."))

                val title = displayName.substringBeforeLast(".")
                    .replace(Regex("[_-]+"), " ")
                    .trim()
                    .ifBlank { "Klip Video Baru" }

                Result.success(destFile to title)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to copy picked video", e)
                Result.failure(e)
            }
        }

    suspend fun inspectVideo(context: Context, filePath: String, fallbackTitle: String = "Klip Video"): VideoMetadata =
        withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            var durationMs = 0L
            var width = 1080
            var height = 1920
            var thumbPath = ""

            try {
                retriever.setDataSource(filePath)
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
                val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    ?.toIntOrNull() ?: 1080
                val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    ?.toIntOrNull() ?: 1920
                val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                    ?.toIntOrNull() ?: 0

                if (rot == 90 || rot == 270) {
                    width = rawH
                    height = rawW
                } else {
                    width = rawW
                    height = rawH
                }

                val frameTimeUs = if (durationMs > 2000L) 1_000_000L else (durationMs * 500L)
                val bitmap = retriever.getFrameAtTime(frameTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (bitmap != null) {
                    val thumbsDir = File(context.filesDir, "thumbs").apply { mkdirs() }
                    val thumbFile = File(thumbsDir, "thumb_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(thumbFile).use { out ->
                        val scaled = scaleBitmapMax(bitmap, 640)
                        scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
                        if (scaled !== bitmap) scaled.recycle()
                    }
                    bitmap.recycle()
                    thumbPath = thumbFile.absolutePath
                }
            } catch (e: Exception) {
                Log.w(TAG, "Metadata inspection warning: ${e.message}")
            } finally {
                runCatching { retriever.release() }
            }

            VideoMetadata(
                durationMs = durationMs,
                width = width,
                height = height,
                thumbnailPath = thumbPath,
                displayName = fallbackTitle
            )
        }

    suspend fun extractFilmstripFrames(filePath: String, count: Int = 8): List<Bitmap> =
        withContext(Dispatchers.IO) {
            if (filePath.isBlank() || !File(filePath).exists()) return@withContext emptyList()
            val retriever = MediaMetadataRetriever()
            val frames = mutableListOf<Bitmap>()
            try {
                retriever.setDataSource(filePath)
                val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: return@withContext emptyList()
                if (durationMs <= 0L) return@withContext emptyList()

                val safeCount = count.coerceIn(3, 12)
                for (i in 0 until safeCount) {
                    currentCoroutineContext().ensureActive()
                    val tUs = ((durationMs.toDouble() * i) / safeCount.coerceAtLeast(1) * 1000.0).toLong()
                    val raw = retriever.getFrameAtTime(tUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    if (raw != null) {
                        val thumb = scaleBitmapMax(raw, 180)
                        if (thumb !== raw) raw.recycle()
                        frames.add(thumb)
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Filmstrip extraction failed: ${e.message}")
            } finally {
                runCatching { retriever.release() }
            }
            frames
        }

    suspend fun extractAnalysisFrame(filePath: String, timeMs: Long): Bitmap? =
        withContext(Dispatchers.IO) {
            if (filePath.isBlank() || !File(filePath).exists()) return@withContext null
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(filePath)
                val raw = retriever.getFrameAtTime(timeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: return@withContext null
                val scaled = scaleBitmapMax(raw, 768)
                if (scaled !== raw) raw.recycle()
                scaled
            } catch (e: Exception) {
                Log.w(TAG, "Analysis frame failed: ${e.message}")
                null
            } finally {
                runCatching { retriever.release() }
            }
        }

    /**
     * Lossless on-device MP4 trim using MediaExtractor + MediaMuxer.
     */
    suspend fun trimAndExportClip(
        context: Context,
        sourcePath: String,
        outputBaseName: String,
        startMs: Long,
        endMs: Long,
        includeAudio: Boolean,
        onProgress: (Float, String) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val srcFile = File(sourcePath)
        if (!srcFile.exists()) {
            return@withContext Result.failure(IllegalArgumentException("File video sumber tidak ditemukan."))
        }

        val exportDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir, "KlipAI")
            .apply { mkdirs() }
        val cleanName = outputBaseName
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .take(32)
            .ifBlank { "KlipAI" }
        val outputFile = File(exportDir, "${cleanName}_${System.currentTimeMillis()}.mp4")

        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null

        try {
            onProgress(0.08f, "Membaca trek video & audio...")
            extractor.setDataSource(sourcePath)

            val trackIndexMap = mutableMapOf<Int, Int>()
            var bufferSize = 256 * 1024
            var orientationHint = 0

            val retriever = MediaMetadataRetriever()
            runCatching {
                retriever.setDataSource(sourcePath)
                orientationHint = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                    ?.toIntOrNull() ?: 0
            }
            runCatching { retriever.release() }

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            if (orientationHint != 0) {
                runCatching { muxer.setOrientationHint(orientationHint) }
            }

            var hasVideo = false
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                val shouldSelect = when {
                    mime.startsWith("video/") -> {
                        hasVideo = true
                        true
                    }
                    mime.startsWith("audio/") && includeAudio -> true
                    else -> false
                }
                if (shouldSelect) {
                    extractor.selectTrack(i)
                    val dstTrack = muxer.addTrack(format)
                    trackIndexMap[i] = dstTrack
                    if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        val maxSz = format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
                        if (maxSz > bufferSize) bufferSize = maxSz
                    }
                }
            }

            if (!hasVideo || trackIndexMap.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("Trek video tidak didukung untuk pemotongan MP4."))
            }

            onProgress(0.20f, "Menyiapkan pemotongan presisi...")
            val startUs = (startMs * 1000L).coerceAtLeast(0L)
            val endUs = (endMs * 1000L).coerceAtLeast(startUs + 500_000L)
            val spanUs = (endUs - startUs).coerceAtLeast(1L)

            if (startUs > 0L) {
                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            }

            val buffer = ByteBuffer.allocate(bufferSize)
            val bufferInfo = MediaCodec.BufferInfo()
            var baseTimeUs = -1L
            var samplesWritten = 0

            muxer.start()
            onProgress(0.32f, "Merender klip MP4...")

            while (true) {
                currentCoroutineContext().ensureActive()
                bufferInfo.offset = 0
                bufferInfo.size = extractor.readSampleData(buffer, 0)
                if (bufferInfo.size < 0) {
                    bufferInfo.size = 0
                    break
                }

                val sampleTimeUs = extractor.sampleTime
                if (sampleTimeUs > endUs && samplesWritten > 0) {
                    break
                }

                if (sampleTimeUs >= startUs || (samplesWritten == 0 && sampleTimeUs >= 0L)) {
                    if (baseTimeUs < 0L) baseTimeUs = sampleTimeUs
                    val trackIdx = extractor.sampleTrackIndex
                    val dstIdx = trackIndexMap[trackIdx]
                    if (dstIdx != null) {
                        bufferInfo.presentationTimeUs = (sampleTimeUs - baseTimeUs).coerceAtLeast(0L)
                        bufferInfo.flags = extractor.sampleFlags
                        muxer.writeSampleData(dstIdx, buffer, bufferInfo)
                        samplesWritten++
                    }

                    val ratio = ((sampleTimeUs - startUs).toFloat() / spanUs.toFloat()).coerceIn(0f, 1f)
                    onProgress(0.32f + ratio * 0.62f, "Merender klip MP4 (${(ratio * 100).toInt()}%)...")
                }

                extractor.advance()
            }

            if (samplesWritten == 0) {
                runCatching { muxer.release() }
                muxer = null
                runCatching { outputFile.delete() }
                return@withContext Result.failure(
                    IllegalStateException("Rentang potong tidak memiliki frame video. Geser batas awal/akhir lalu coba lagi.")
                )
            }

            onProgress(0.97f, "Menyelesaikan file MP4...")
            muxer.stop()
            muxer.release()
            muxer = null

            onProgress(1f, "Selesai!")
            Result.success(outputFile)
        } catch (e: Exception) {
            Log.e(TAG, "MP4 export failed", e)
            runCatching { outputFile.delete() }
            Result.failure(e)
        } finally {
            runCatching { extractor.release() }
            runCatching { muxer?.release() }
        }
    }

    suspend fun saveVideoToGallery(context: Context, videoFile: File, title: String): String? =
        withContext(Dispatchers.IO) {
            if (!videoFile.exists()) return@withContext null
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Video.Media.DISPLAY_NAME, videoFile.name)
                        put(MediaStore.Video.Media.TITLE, title)
                        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                        put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/KlipAI")
                        put(MediaStore.Video.Media.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                        ?: return@withContext null
                    try {
                        val outStream = resolver.openOutputStream(uri)
                            ?: throw IllegalStateException("Tidak dapat membuka tujuan galeri.")
                        outStream.use { out ->
                            FileInputStream(videoFile).use { input ->
                                input.copyTo(out, bufferSize = 32 * 1024)
                            }
                        }
                        values.clear()
                        values.put(MediaStore.Video.Media.IS_PENDING, 0)
                        resolver.update(uri, values, null, null)
                        uri.toString()
                    } catch (copyErr: Exception) {
                        runCatching { resolver.delete(uri, null, null) }
                        throw copyErr
                    }
                } else {
                    videoFile.absolutePath
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving to gallery", e)
                null
            }
        }

    fun shareVideo(context: Context, filePath: String, title: String) {
        val file = File(filePath)
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Bagikan Klip Video"))
    }

    fun computeStorageBytes(context: Context): Long {
        val dirs = listOf(
            File(context.filesDir, "clips"),
            File(context.filesDir, "thumbs"),
            context.cacheDir
        )
        return dirs.sumOf { folderSize(it) }
    }

    fun clearTempCache(context: Context) {
        runCatching { context.cacheDir.listFiles()?.forEach { it.deleteRecursively() } }
    }

    private fun folderSize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { folderSize(it) } ?: 0L
    }

    private fun scaleBitmapMax(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        val maxSide = maxOf(w, h)
        if (maxSide <= maxDim || maxSide <= 0) return src
        val scale = maxDim.toFloat() / maxSide.toFloat()
        return Bitmap.createScaledBitmap(
            src,
            (w * scale).toInt().coerceAtLeast(1),
            (h * scale).toInt().coerceAtLeast(1),
            true
        )
    }

    fun formatTimecode(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val totalSeconds = safe / 1000L
        val mins = totalSeconds / 60L
        val secs = totalSeconds % 60L
        val tenths = (safe % 1000L) / 100L
        return String.format(Locale.US, "%02d:%02d.%d", mins, secs, tenths)
    }

    fun formatShortDuration(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val totalSeconds = safe / 1000L
        val mins = totalSeconds / 60L
        val secs = totalSeconds % 60L
        return if (mins > 0) String.format(Locale.US, "%d:%02d", mins, secs) else "${secs}d"
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return if (mb >= 1.0) String.format(Locale.US, "%.1f MB", mb) else String.format(Locale.US, "%.0f KB", kb)
    }
}
