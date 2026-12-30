package com.playr.com.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.playr.com.data.LibraryTitle
import com.playr.com.data.MediaType
import com.playr.com.data.PreferenceStore
import com.playr.com.data.VideoItem
import com.playr.com.data.WatchProgress
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal data class ResolvedHistoryItem(
    val title: LibraryTitle,
    val video: VideoItem,
    val progress: WatchProgress
)

@Composable
internal fun HistoryScreen(
    titles: List<LibraryTitle>,
    preferenceStore: PreferenceStore,
    progressVersion: Int,
    onBack: () -> Unit,
    onPlayVideo: (LibraryTitle, VideoItem) -> Unit,
    onOpenDetail: (LibraryTitle) -> Unit,
    onClearAllHistory: () -> Unit,
    onRemoveFromHistory: (VideoItem) -> Unit
) {
    var showClearDialog by remember { mutableStateOf(false) }

    val historyItems = remember(titles, progressVersion) {
        val progressMap = preferenceStore.getAllProgress()
        val list = mutableListOf<ResolvedHistoryItem>()
        for (title in titles) {
            for (video in title.videos) {
                val prog = progressMap[video.id]
                if (prog != null && prog.updatedAtMs > 0 && prog.positionMs > 0) {
                    list.add(ResolvedHistoryItem(title, video, prog))
                }
            }
        }
        list.sortedByDescending { it.progress.updatedAtMs }
    }

    val groupedHistory = remember(historyItems) {
        historyItems.groupBy { formatHistoryGroupDate(it.progress.updatedAtMs) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayrBg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = PlayrText)
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Watch History",
                    color = PlayrText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            if (historyItems.isNotEmpty()) {
                IconButton(onClick = { showClearDialog = true }) {
                    Icon(Icons.Default.Delete, contentDescription = "Clear History", tint = PlayrMuted)
                }
            }
        }

        if (historyItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = PlayrMuted,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = "No watch history yet",
                        color = PlayrText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Videos you watch will appear here",
                        color = PlayrMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                groupedHistory.forEach { (dateHeader, items) ->
                    item(key = "header_$dateHeader") {
                        Text(
                            text = dateHeader,
                            color = PlayrText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                        )
                    }

                    items(
                        items = items,
                        key = { "${it.video.id}_${it.progress.updatedAtMs}" }
                    ) { item ->
                        HistoryItemRow(
                            item = item,
                            preferenceStore = preferenceStore,
                            onPlay = { onPlayVideo(item.title, item.video) },
                            onOpenDetail = { onOpenDetail(item.title) },
                            onRemove = { onRemoveFromHistory(item.video) }
                        )
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Watch History?", color = PlayrText) },
            text = { Text("This will remove all watch progress and history from this device.", color = PlayrMuted) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearAllHistory()
                    }
                ) {
                    Text("Clear", color = PlayrAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = PlayrMuted)
                }
            },
            containerColor = PlayrPanelAlt
        )
    }
}

@Composable
private fun HistoryItemRow(
    item: ResolvedHistoryItem,
    preferenceStore: PreferenceStore,
    onPlay: () -> Unit,
    onOpenDetail: () -> Unit,
    onRemove: () -> Unit
) {
    val (title, video, progress) = item
    val metadata = remember(title.id) { preferenceStore.getMetadata(title.id) }
    val imageUrl = metadata?.backdropUrl ?: metadata?.posterUrl

    val positionSeconds = progress.positionMs / 1000
    val durationSeconds = progress.durationMs / 1000
    val remainingSeconds = (durationSeconds - positionSeconds).coerceAtLeast(0)
    val durationText = if (remainingSeconds > 0) {
        val mins = remainingSeconds / 60
        val secs = remainingSeconds % 60
        String.format(Locale.US, "%d:%02d left", mins, secs)
    } else {
        "Watched"
    }

    val watchedPercent = if (progress.durationMs > 0) {
        (progress.positionMs.toFloat() / progress.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    var showMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(PlayrPanelAlt)
            .clickable(onClick = onPlay)
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 130.dp, height = 73.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Brush.linearGradient(title.posterColors())),
            contentAlignment = Alignment.Center
        ) {
            if (imageUrl != null) {
                AsyncCachedImage(
                    imageUrl = imageUrl,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(32.dp)
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.75f))
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (title.mediaType == MediaType.SERIES) "TV" else "MOVIE",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 6.dp, end = 4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.85f))
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Text(
                    text = durationText,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color.Black.copy(alpha = 0.5f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(watchedPercent)
                        .fillMaxHeight()
                        .background(PlayrAccent)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title.displayTitle,
                color = PlayrText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (title.mediaType == MediaType.SERIES) {
                val epText = "S%02d E%02d · %s".format(
                    video.parsed.season ?: 1,
                    video.parsed.episode ?: 1,
                    video.displayEpisodeTitle
                )
                Text(
                    text = epText,
                    color = PlayrMuted,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = video.displayName,
                    color = PlayrMuted,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val statusText = if (watchedPercent >= 0.95f) "Finished" else "${(watchedPercent * 100).toInt()}% watched"
            Text(
                text = statusText,
                color = PlayrAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Box {
            IconButton(
                onClick = { showMenu = true },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(Icons.Default.MoreVert, contentDescription = "Options", tint = PlayrMuted)
            }
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                modifier = Modifier.background(PlayrPanelAlt)
            ) {
                DropdownMenuItem(
                    text = { Text("Remove from watch history", color = PlayrText) },
                    onClick = {
                        showMenu = false
                        onRemove()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Go to title details", color = PlayrText) },
                    onClick = {
                        showMenu = false
                        onOpenDetail()
                    }
                )
            }
        }
    }
}

private fun formatHistoryGroupDate(timestampMs: Long): String {
    val now = Calendar.getInstance()
    val itemCal = Calendar.getInstance().apply { timeInMillis = timestampMs }

    if (now.get(Calendar.YEAR) == itemCal.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == itemCal.get(Calendar.DAY_OF_YEAR)
    ) {
        return "Today"
    }

    now.add(Calendar.DAY_OF_YEAR, -1)
    if (now.get(Calendar.YEAR) == itemCal.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == itemCal.get(Calendar.DAY_OF_YEAR)
    ) {
        return "Yesterday"
    }

    val pattern = if (Calendar.getInstance().get(Calendar.YEAR) == itemCal.get(Calendar.YEAR)) {
        "MMM dd"
    } else {
        "MMM dd, yyyy"
    }
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(timestampMs))
}
