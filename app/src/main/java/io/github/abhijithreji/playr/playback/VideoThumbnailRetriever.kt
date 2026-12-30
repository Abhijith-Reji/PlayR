package io.github.abhijithreji.playr.playback

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class VideoThumbnailRetriever(
    private val context: Context,
    private val uri: Uri
) {
    private val retrieverLock = Any()
    private var retriever: MediaMetadataRetriever? = null
    @Volatile
    private var isFormatUnsupported = false
    @Volatile
    private var isReleased = false
    private val cache = ConcurrentHashMap<Int, Bitmap>()
    @Volatile
    private var intervalMs: Long = 10_000L
    @Volatile
    private var durationMs: Long = 0L
    private var extractJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    fun initialize(duration: Long) {
        if (duration <= 0L || durationMs == duration || isFormatUnsupported || isReleased) return
        durationMs = duration
        intervalMs = if (duration < 120_000L) {
            (duration / 40L).coerceIn(500L, 5_000L)
        } else {
            (duration / 80L).coerceIn(5_000L, 30_000L)
        }

        extractJob?.cancel()
        extractJob = scope.launch {
            try {
                val created = synchronized(retrieverLock) {
                    if (isReleased || isFormatUnsupported) {
                        null
                    } else {
                        releaseRetrieverLocked()
                        MediaMetadataRetriever().also {
                            it.setDataSource(context, uri)
                            retriever = it
                        }
                    }
                } ?: return@launch

                val numBuckets = (duration / intervalMs).toInt() + 1
                var consecutiveFailures = 0
                for (bucket in 0 until numBuckets) {
                    if (!isActive || isReleased || isFormatUnsupported) break
                    if (!cache.containsKey(bucket)) {
                        val timeMs = (bucket * intervalMs).coerceAtMost(duration)
                        val bmp = synchronized(retrieverLock) {
                            val activeRetriever = retriever
                            if (isReleased || isFormatUnsupported || activeRetriever !== created) {
                                null
                            } else {
                                extractFrame(activeRetriever, timeMs)
                            }
                        }
                        if (bmp != null) {
                            cache[bucket] = bmp
                            consecutiveFailures = 0
                        } else if (!isReleased) {
                            consecutiveFailures++
                            if (consecutiveFailures >= 2) {
                                Log.w("VideoThumbnailRetriever", "Stopping thumbnail extraction due to unsupported format or consecutive failures")
                                synchronized(retrieverLock) {
                                    isFormatUnsupported = true
                                    releaseRetrieverLocked()
                                }
                                break
                            }
                        }
                    }
                    delay(25)
                }
            } catch (e: Exception) {
                if (!isReleased) {
                    Log.w("VideoThumbnailRetriever", "Failed to extract thumbnails for $uri", e)
                    synchronized(retrieverLock) {
                        isFormatUnsupported = true
                        releaseRetrieverLocked()
                    }
                }
            }
        }
    }

    suspend fun getThumbnail(positionMs: Long): Bitmap? {
        if (durationMs <= 0L || isFormatUnsupported || isReleased) return null
        val bucket = (positionMs / intervalMs).toInt()
        cache[bucket]?.let { return it }

        cache[bucket - 1]?.let { return it }
        cache[bucket + 1]?.let { return it }

        return withContext(Dispatchers.IO) {
            synchronized(retrieverLock) {
                if (isReleased || isFormatUnsupported) return@withContext null
                val activeRetriever = retriever ?: return@withContext null
                try {
                    val bmp = extractFrame(activeRetriever, positionMs)
                    if (bmp != null) {
                        cache[bucket] = bmp
                        bmp
                    } else {
                        null
                    }
                } catch (_: Exception) {
                    if (!isReleased) {
                        isFormatUnsupported = true
                        releaseRetrieverLocked()
                    }
                    null
                }
            }
        }
    }

    private fun extractFrame(retriever: MediaMetadataRetriever, timeMs: Long): Bitmap? {
        val timeUs = timeMs * 1000L
        return try {
            val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                retriever.getScaledFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 320, 320)
                    ?: retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } else {
                retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }
            raw?.let(::scaleBitmap)
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleBitmap(bitmap: Bitmap): Bitmap {
        val maxSide = 320
        if (bitmap.width <= maxSide && bitmap.height <= maxSide) return bitmap
        if (bitmap.width <= 0 || bitmap.height <= 0) return bitmap
        val ratio = minOf(maxSide.toFloat() / bitmap.width, maxSide.toFloat() / bitmap.height)
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        if (scaled != bitmap) {
            bitmap.recycle()
        }
        return scaled
    }

    private fun releaseRetrieverLocked() {
        try {
            retriever?.release()
        } catch (_: Exception) {
        }
        retriever = null
    }

    fun release() {
        if (isReleased) return
        isReleased = true
        extractJob?.cancel()
        scope.cancel()
        // Clear references without recycling bitmaps that Compose may still be drawing.
        cache.clear()
        CoroutineScope(Dispatchers.IO).launch {
            synchronized(retrieverLock) {
                releaseRetrieverLocked()
            }
        }
    }
}
