package com.playr.com.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.pointer.pointerInput
import com.playr.com.data.LibraryCategory
import com.playr.com.data.LibraryTitle
import com.playr.com.data.MediaType
import com.playr.com.data.TitleMetadata
import com.playr.com.data.TmdbClient
import com.playr.com.data.VideoItem
import com.playr.com.data.WatchProgress
import com.playr.com.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.security.MessageDigest

internal val PlayrBg = Color(0xFF0E0A07)
internal val PlayrPanel = Color(0xFF17100D)
internal val PlayrPanelAlt = Color(0xFF241D18)
internal val PlayrLine = Color(0xFF3A2D26)
internal val PlayrAccent = Color(0xFFFFB13B)
internal val PlayrAccentSoft = Color(0xFFFFD36E)
internal val PlayrMuted = Color(0xFFB8AEA7)
internal val PlayrText = Color(0xFFF8F1E9)

internal enum class BottomTab {
    LIBRARY,
    SEARCH,
    SETTINGS
}

internal fun Modifier.swipeTabNavigation(
    active: BottomTab,
    onLibrary: () -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit
): Modifier = pointerInput(active) {
    var dragAmount = 0f
    detectHorizontalDragGestures(
        onDragStart = { dragAmount = 0f },
        onHorizontalDrag = { _, delta -> dragAmount += delta },
        onDragEnd = {
            when {
                dragAmount < -120f && active == BottomTab.LIBRARY -> onSearch()
                dragAmount < -120f && active == BottomTab.SEARCH -> onSettings()
                dragAmount > 120f && active == BottomTab.SEARCH -> onLibrary()
                dragAmount > 120f && active == BottomTab.SETTINGS -> onSearch()
            }
        }
    )
}

@Composable
internal fun BottomNavigationBar(
    active: BottomTab,
    onLibrary: () -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(PlayrPanel)
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BottomNavItem("Library", active == BottomTab.LIBRARY, onLibrary) {
            Icon(Icons.Default.VideoLibrary, contentDescription = "Library", tint = it, modifier = Modifier.size(25.dp))
        }
        BottomNavItem("Search", active == BottomTab.SEARCH, onSearch) {
            Icon(painterResource(R.drawable.ic_search_unicons), contentDescription = "Search", tint = it, modifier = Modifier.size(25.dp))
        }
        BottomNavItem("Settings", active == BottomTab.SETTINGS, onSettings) {
            Icon(Icons.Default.Settings, contentDescription = "Settings", tint = it, modifier = Modifier.size(25.dp))
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        icon(if (selected) PlayrAccent else PlayrMuted)
        Text(
            text = label,
            color = if (selected) PlayrAccent else PlayrMuted,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
internal fun CircleButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(if (enabled) PlayrPanelAlt else PlayrPanel)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (enabled) PlayrText else PlayrMuted,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
internal fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(if (selected) PlayrAccent else PlayrPanelAlt)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            color = if (selected) Color.Black else PlayrMuted,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
internal fun PosterArt(
    title: LibraryTitle,
    modifier: Modifier = Modifier,
    progress: WatchProgress = WatchProgress(),
    metadata: TitleMetadata? = null,
    showTitle: Boolean = true,
    showMeta: Boolean = true,
    showProgress: Boolean = true,
    showProgressBar: Boolean = true,
    recentlyAdded: Boolean = false
) {
    val colors = title.posterColors()
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(colors)),
        contentAlignment = Alignment.BottomStart
    ) {
        metadata?.posterUrl?.let { posterUrl ->
            AsyncCachedImage(
                imageUrl = posterUrl,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                        )
                    )
            )
        }
        if (showTitle || showMeta || (showProgress && (progress.isInProgress || progress.isFinished))) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showTitle) {
                    Text(
                        text = metadata?.title?.takeIf { it.isNotBlank() } ?: title.displayTitle,
                        color = PlayrAccentSoft,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        maxLines = 2,
                        overflow = TextOverflow.Clip
                    )
                }
                if (showMeta) {
                    Text(
                        text = title.posterMeta(metadata),
                        color = PlayrAccentSoft.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black
                    )
                }
                if (showProgress) {
                    if (progress.isInProgress) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFFFB13B))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("IN PROGRESS", color = Color.Black, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
                            }
                            if (showProgressBar) {
                                MiniProgress(progress = progress, modifier = Modifier.weight(1f))
                            }
                        }
                    } else if (progress.isFinished) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF14512D))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("✓ WATCHED", color = Color(0xFF4AE387), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
        if (recentlyAdded) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PlayrAccent)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("NEW", color = Color.Black, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
internal fun MiniProgress(
    progress: WatchProgress,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color.White.copy(alpha = 0.22f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.fraction.coerceIn(0.02f, 1f))
                .height(4.dp)
                .background(PlayrAccent)
        )
    }
}

@Composable
internal fun SectionHeader(
    title: String,
    meta: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = title,
            color = PlayrText,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black
        )
        if (meta != null) {
            Text(
                text = meta.uppercase(),
                color = PlayrMuted,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
internal fun InfoCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = PlayrPanel),
        border = BorderStroke(1.dp, PlayrLine)
    ) {
        Box(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
internal fun AsyncCachedImage(
    imageUrl: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    var bitmap by remember(imageUrl) { mutableStateOf<android.graphics.Bitmap?>(null) }

    LaunchedEffect(imageUrl) {
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val posterDir = File(context.cacheDir, "posters").apply { mkdirs() }
                val posterFile = File(posterDir, "${imageUrl.sha256()}.jpg")
                if (!posterFile.exists()) {
                    val request = Request.Builder().url(imageUrl).get().build()
                    TmdbClient.sharedHttpClient.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) return@runCatching null
                        val body = response.body ?: return@runCatching null
                        val tempFile = File(posterDir, "${posterFile.name}.tmp")
                        try {
                            body.byteStream().use { input ->
                                tempFile.outputStream().use { output -> input.copyTo(output) }
                            }
                            if (!tempFile.renameTo(posterFile)) {
                                tempFile.copyTo(posterFile, overwrite = true)
                                tempFile.delete()
                            }
                        } catch (e: Exception) {
                            tempFile.delete()
                            throw e
                        }
                    }
                }
                android.graphics.BitmapFactory.decodeFile(posterFile.absolutePath)
            }.getOrNull()
        }
    }

    bitmap?.let {
        Image(
            bitmap = it.asImageBitmap(),
            contentDescription = null,
            modifier = modifier,
            contentScale = contentScale
        )
    }
}

@Composable
internal fun FullScreenImageViewer(
    imageUrl: String? = null,
    video: VideoItem? = null,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.92f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        if (imageUrl != null) {
            AsyncCachedImage(
                imageUrl = imageUrl,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Fit
            )
        } else if (video != null) {
            AsyncVideoThumbnail(
                video = video,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Fit
            )
        }
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(16.dp)
                .size(44.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White.copy(alpha = 0.18f))
        ) {
            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
        }
    }
}

private fun String.sha256(): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(toByteArray())
    return bytes.joinToString("") { "%02x".format(it) }
}

internal fun LibraryTitle.posterMeta(metadata: TitleMetadata? = null): String =
    when (mediaType) {
        MediaType.MOVIE -> listOfNotNull("MOVIE", metadata?.year).joinToString(" - ")
        MediaType.SERIES -> "SERIES - ${metadata?.year ?: yearGuess()}"
    }

internal fun LibraryTitle.yearGuess(): String =
    Regex("""\b(19|20)\d{2}\b""").find(displayTitle)?.value
        ?: addedAtMs?.let { "Local" }
        ?: "Local"

internal fun LibraryTitle.genreTags(metadata: TitleMetadata? = null): List<String> =
    metadata?.genres?.takeIf { it.isNotEmpty() } ?: when (category) {
        LibraryCategory.ANIME -> listOf("ANIME", "ACTION", "DRAMA")
        LibraryCategory.KDRAMA -> listOf("KDRAMA", "ROMANCE", "DRAMA")
        LibraryCategory.SERIES -> listOf("CRIME", "DRAMA", "THRILLER")
        LibraryCategory.MOVIE -> listOf("MOVIE", "LOCAL", "OFFLINE")
        LibraryCategory.OTHER -> listOf("OTHER", "LOCAL")
    }

internal fun formatDuration(valueMs: Long): String {
    val totalSeconds = valueMs / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

internal fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = listOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var index = 0
    while (value >= 1024.0 && index < units.lastIndex) {
        value /= 1024.0
        index += 1
    }
    return if (index == 0) "${value.toLong()} ${units[index]}" else "%.1f %s".format(value, units[index])
}

internal fun LibraryTitle.posterColors(): List<Color> {
    val palette = listOf(
        listOf(Color(0xFF0B3E23), Color(0xFF1D5A34), Color(0xFF061F15)),
        listOf(Color(0xFF321148), Color(0xFF8A1954), Color(0xFF1C0C19)),
        listOf(Color(0xFF5E2D09), Color(0xFFC65D10), Color(0xFF1E1007)),
        listOf(Color(0xFF123B4E), Color(0xFF2B155B), Color(0xFF0A1018))
    )
    val index = kotlin.math.abs(displayTitle.hashCode()) % palette.size
    return palette[index]
}

@Composable
internal fun AsyncVideoThumbnail(
    video: VideoItem,
    modifier: Modifier = Modifier,
    contentScale: androidx.compose.ui.layout.ContentScale = androidx.compose.ui.layout.ContentScale.Crop
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var bitmap by remember(video.id) { mutableStateOf<android.graphics.Bitmap?>(null) }

    LaunchedEffect(video.id, video.uri) {
        bitmap = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val thumbDir = java.io.File(context.cacheDir, "episode_thumbs").apply { mkdirs() }
                val hash = java.security.MessageDigest.getInstance("SHA-256")
                    .digest(video.id.toByteArray())
                    .joinToString("") { "%02x".format(it) }
                val thumbFile = java.io.File(thumbDir, "$hash.jpg")
                if (!thumbFile.exists()) {
                    val retriever = android.media.MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(context, video.uri)
                        val frame = retriever.getFrameAtTime(10_000_000, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            ?: retriever.getFrameAtTime(0, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        frame?.let { b ->
                            thumbFile.outputStream().use { out ->
                                b.compress(android.graphics.Bitmap.CompressFormat.JPEG, 75, out)
                            }
                        }
                    } finally {
                        runCatching { retriever.release() }
                    }
                }
                if (thumbFile.exists()) {
                    android.graphics.BitmapFactory.decodeFile(thumbFile.absolutePath)
                } else null
            }.getOrNull()
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = null,
            modifier = modifier,
            contentScale = contentScale
        )
    } else {
        Box(
            modifier = modifier.background(
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Color(0xFF14512D), Color(0xFF092014))
                )
            )
        )
    }
}

@Composable
internal fun FileInfoTags(
    video: VideoItem,
    progress: WatchProgress,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var retrievedTags by remember(video.uri) { mutableStateOf<List<String>?>(null) }

    val fallbackTags = remember(video.displayName, progress.durationMs) {
        val list = mutableListOf<String>()
        val name = video.displayName.uppercase()

        when {
            name.contains("2160P") || name.contains("4K") || name.contains("UHD") -> list.add("4K")
            name.contains("1080P") -> list.add("1080p")
            name.contains("720P") -> list.add("720p")
            name.contains("480P") -> list.add("480p")
            else -> list.add("HD")
        }

        when {
            name.contains("HEVC") || name.contains("X265") || name.contains("H265") -> list.add("HEVC")
            name.contains("AVC") || name.contains("X264") || name.contains("H264") -> list.add("x264")
            name.contains("AV1") -> list.add("AV1")
        }

        when {
            name.contains("5.1") || name.contains("DDP5.1") -> list.add("5.1 Audio")
            name.contains("7.1") -> list.add("7.1 Audio")
            name.contains("ATMOS") -> list.add("Atmos")
            name.contains("AAC") -> list.add("AAC")
            name.contains("FLAC") -> list.add("FLAC")
        }

        if (name.contains("SUB") || name.contains("MULTI") || name.contains("DUAL")) {
            list.add("SUB")
        }

        if (progress.durationMs > 0L) {
            list.add(formatDuration(progress.durationMs))
        }

        list
    }

    LaunchedEffect(video.uri) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val list = mutableListOf<String>()
            val retriever = android.media.MediaMetadataRetriever()
            try {
                val uri = android.net.Uri.parse(video.uri.toString())
                retriever.setDataSource(context, uri)

                val width = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()
                val height = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()
                if (width != null && height != null) {
                    val minDim = minOf(width, height)
                    when {
                        minDim >= 2160 || (width >= 3840 && height >= 2160) -> list.add("4K")
                        minDim >= 1080 -> list.add("1080p")
                        minDim >= 720 -> list.add("720p")
                        minDim >= 480 -> list.add("480p")
                        else -> list.add("${minDim}p")
                    }
                }

                val duration = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                if (duration != null && duration > 0L) {
                    list.add(formatDuration(duration))
                }

                val mimeType = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                if (mimeType != null) {
                    when {
                        mimeType.contains("video/hevc") || mimeType.contains("hevc") || mimeType.contains("h265") -> list.add("HEVC")
                        mimeType.contains("video/avc") || mimeType.contains("h264") -> list.add("x264")
                        mimeType.contains("video/av01") || mimeType.contains("av1") -> list.add("AV1")
                        mimeType.contains("video/x-vnd.on2.vp9") || mimeType.contains("vp9") -> list.add("VP9")
                    }
                }

                val name = video.displayName.uppercase()
                if (name.contains("SUB") || name.contains("MULTI") || name.contains("DUAL")) {
                    list.add("SUB")
                }
            } catch (e: Exception) {
                // Ignore and fallback
            } finally {
                try {
                    retriever.release()
                } catch (e: Exception) {
                    // Ignore
                }
            }
            if (list.isNotEmpty()) {
                retrievedTags = list
            }
        }
    }

    val tags = retrievedTags ?: fallbackTags

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tags.forEach { tag ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF1E2822))
                    .border(androidx.compose.foundation.BorderStroke(0.5.dp, Color(0xFF354B3E)), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = tag,
                    color = Color(0xFFC5D9CE),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

