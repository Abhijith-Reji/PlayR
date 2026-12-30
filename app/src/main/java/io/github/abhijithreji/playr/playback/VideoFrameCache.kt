package io.github.abhijithreji.playr.playback

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

data class VideoTechnicalInfo(
    val width: Int? = null,
    val height: Int? = null,
    val durationMs: Long? = null,
    val resolutionBadge: String? = null,
    val codecBadge: String? = null
)

object VideoFrameCache {
    private val memoryCache = object : LruCache<String, Bitmap>(48) {}
    private val infoCache = ConcurrentHashMap<String, VideoTechnicalInfo>()
    private val retrieverSemaphore = Semaphore(2)

    fun peekBitmap(videoId: String): Bitmap? = memoryCache.get(videoId)

    fun peekInfo(uriString: String): VideoTechnicalInfo? = infoCache[uriString]

    suspend fun loadThumbnail(context: Context, videoId: String, uri: Uri): Bitmap? {
        memoryCache.get(videoId)?.let { return it }

        return withContext(Dispatchers.IO) {
            val thumbDir = File(context.cacheDir, "episode_thumbs").apply { mkdirs() }
            val thumbFile = File(thumbDir, "${videoId.sha256()}.jpg")

            if (thumbFile.exists()) {
                val decoded = runCatching { BitmapFactory.decodeFile(thumbFile.absolutePath) }.getOrNull()
                if (decoded != null) {
                    memoryCache.put(videoId, decoded)
                    return@withContext decoded
                }
            }

            retrieverSemaphore.withPermit {
                memoryCache.get(videoId)?.let { return@withPermit it }
                if (thumbFile.exists()) {
                    val decoded = runCatching { BitmapFactory.decodeFile(thumbFile.absolutePath) }.getOrNull()
                    if (decoded != null) {
                        memoryCache.put(videoId, decoded)
                        return@withPermit decoded
                    }
                }

                runCatching {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(context, uri)
                        val frame = retriever.getFrameAtTime(10_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        if (frame != null) {
                            val scaled = scaleDown(frame, maxWidth = 480)
                            val tempFile = File(thumbDir, "${thumbFile.name}.tmp")
                            runCatching {
                                tempFile.outputStream().use { out ->
                                    scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
                                }
                                if (!tempFile.renameTo(thumbFile)) {
                                    tempFile.copyTo(thumbFile, overwrite = true)
                                    tempFile.delete()
                                }
                            }.onFailure { tempFile.delete() }
                            memoryCache.put(videoId, scaled)
                            scaled
                        } else {
                            null
                        }
                    } finally {
                        runCatching { retriever.release() }
                    }
                }.getOrNull()
            }
        }
    }

    suspend fun loadTechnicalInfo(context: Context, uri: Uri): VideoTechnicalInfo? {
        val key = uri.toString()
        infoCache[key]?.let { return it }

        return withContext(Dispatchers.IO) {
            retrieverSemaphore.withPermit {
                infoCache[key]?.let { return@withPermit it }
                val info = runCatching {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(context, uri)
                        val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()
                        val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()
                        val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.takeIf { it > 0L }
                        val mimeType = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)

                        val resBadge = if (width != null && height != null) {
                            val minDim = minOf(width, height)
                            when {
                                minDim >= 2160 || width >= 3840 -> "4K"
                                minDim >= 1080 -> "1080P"
                                minDim >= 720 -> "720P"
                                minDim >= 480 -> "480P"
                                else -> "${minDim}P"
                            }
                        } else {
                            null
                        }

                        val codecBadge = mimeType?.let {
                            when {
                                it.contains("hevc", ignoreCase = true) || it.contains("h265", ignoreCase = true) -> "HEVC"
                                it.contains("avc", ignoreCase = true) || it.contains("h264", ignoreCase = true) -> "x264"
                                it.contains("av01", ignoreCase = true) || it.contains("av1", ignoreCase = true) -> "AV1"
                                it.contains("vp9", ignoreCase = true) -> "VP9"
                                else -> null
                            }
                        }

                        VideoTechnicalInfo(
                            width = width,
                            height = height,
                            durationMs = duration,
                            resolutionBadge = resBadge,
                            codecBadge = codecBadge
                        )
                    } finally {
                        runCatching { retriever.release() }
                    }
                }.getOrNull()
                infoCache[key] = info ?: VideoTechnicalInfo()
                info
            }
        }
    }

    private fun scaleDown(source: Bitmap, maxWidth: Int): Bitmap {
        if (source.width <= maxWidth || source.width <= 0 || source.height <= 0) return source
        val ratio = maxWidth.toFloat() / source.width.toFloat()
        val targetHeight = (source.height * ratio).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(source, maxWidth, targetHeight, true)
        if (scaled != source) {
            source.recycle()
        }
        return scaled
    }

    private fun String.sha256(): String =
        MessageDigest.getInstance("SHA-256")
            .digest(toByteArray())
            .joinToString("") { "%02x".format(it) }
}
