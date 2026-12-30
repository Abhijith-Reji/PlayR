@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package io.github.abhijithreji.playr.ui.player

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.annotation.OptIn
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import java.util.Locale

enum class VideoResizeMode(val label: String, val shortLabel: String, val exoMode: Int) {
    FIT("Fit to screen", "Fit", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    CROP("Crop to fill", "Crop", AspectRatioFrameLayout.RESIZE_MODE_ZOOM),
    STRETCH("Stretch", "Stretch", AspectRatioFrameLayout.RESIZE_MODE_FILL);

    fun next(): VideoResizeMode {
        val vals = entries
        return vals[(ordinal + 1) % vals.size]
    }
}

enum class DragDirection {
    HORIZONTAL,
    VERTICAL_BRIGHTNESS,
    VERTICAL_VOLUME
}

enum class PlayerSheetType {
    NONE,
    EPISODES,
    SEASONS,
    DETAILS
}

enum class EpisodeViewMode {
    GRID,
    LIST
}

data class SkipFeedback(
    val x: Float,
    val y: Float,
    val label: String,
    val timestamp: Long = System.currentTimeMillis()
)

internal fun formatSpeedLabel(speed: Float): String =
    if (speed % 1f == 0f) "${speed.toInt()}x" else "${speed}x"

internal fun formatCompactDuration(valueMs: Long): String {
    val totalSeconds = (valueMs / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

internal fun detectSubtitleMimeType(context: Context, uri: Uri): String {
    val resolverMime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
    val displayName = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else {
                null
            }
        }
    }.getOrNull() ?: uri.lastPathSegment
    return resolveSubtitleMimeType(resolverMime, displayName)
}

internal fun resolveSubtitleMimeType(mimeType: String?, fileName: String?): String {
    val normalizedMime = mimeType?.lowercase().orEmpty()
    val normalizedName = fileName?.lowercase().orEmpty()
    return when {
        normalizedMime.contains("vtt") || normalizedName.endsWith(".vtt") -> MimeTypes.TEXT_VTT
        normalizedMime.contains("ssa") || normalizedMime.contains("ass") ||
            normalizedName.endsWith(".ass") || normalizedName.endsWith(".ssa") -> MimeTypes.TEXT_SSA
        normalizedMime.contains("subrip") || normalizedMime.contains("srt") ||
            normalizedName.endsWith(".srt") -> MimeTypes.APPLICATION_SUBRIP
        else -> MimeTypes.APPLICATION_SUBRIP
    }
}
