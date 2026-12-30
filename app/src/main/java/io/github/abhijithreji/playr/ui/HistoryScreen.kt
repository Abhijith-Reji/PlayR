package io.github.abhijithreji.playr.ui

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.LocalMovies
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.abhijithreji.playr.data.LibraryTitle
import io.github.abhijithreji.playr.data.MediaType
import io.github.abhijithreji.playr.data.PreferenceStore
import io.github.abhijithreji.playr.data.VideoItem
import io.github.abhijithreji.playr.data.WatchProgress
import io.github.abhijithreji.playr.playback.VideoFrameCache
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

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
    onOpenDetail: (LibraryTitle, VideoItem) -> Unit,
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
                if (prog != null && prog.updatedAtMs > 0L && prog.positionMs > 0L) {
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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = PlayrText
                )
            }
            Text(
                text = "Watch History",
                color = PlayrText,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center)
            )
            if (historyItems.isNotEmpty()) {
                IconButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = "Clear Watch History",
                        tint = PlayrText
                    )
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
                        imageVector = Icons.Default.PlayArrow,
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                groupedHistory.forEach { (dateHeader, items) ->
                    item(key = "header_$dateHeader") {
                        Text(
                            text = dateHeader,
                            color = PlayrText,
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 6.dp, bottom = 0.dp)
                        )
                    }

                    items(
                        items = items,
                        key = { "${it.video.id}_${it.progress.updatedAtMs}" }
                    ) { item ->
                        HistoryItemRow(
                            item = item,
                            onPlay = { onPlayVideo(item.title, item.video) },
                            onOpenDetail = { onOpenDetail(item.title, item.video) },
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
    onPlay: () -> Unit,
    onOpenDetail: () -> Unit,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    val (title, video, progress) = item
    var durationMs by remember(video.id, progress.durationMs) {
        mutableLongStateOf(
            progress.durationMs.takeIf { it > 1_000L }
                ?: VideoFrameCache.peekInfo(video.uri.toString())?.durationMs?.takeIf { it > 0L }
                ?: 0L
        )
    }

    LaunchedEffect(video.uri, durationMs) {
        if (durationMs <= 0L) {
            VideoFrameCache.loadTechnicalInfo(context, video.uri)?.durationMs?.takeIf { it > 0L }?.let {
                durationMs = it
            }
        }
    }

    val watchedFraction = if (durationMs > 0L) {
        (progress.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        progress.fraction
    }
    val watchedPercent = (watchedFraction * 100f).roundToInt().coerceIn(0, 100)
    val isFinished = progress.isFinished || watchedPercent >= 98
    val statusText = if (isFinished) "Finished" else "$watchedPercent% watched"

    var showMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(width = 140.dp, height = 79.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(PlayrPanel)
        ) {
            AsyncVideoThumbnail(
                video = video,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (title.mediaType == MediaType.SERIES) Icons.Default.Tv else Icons.Default.LocalMovies,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }

            if (durationMs > 0L) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 6.dp, bottom = 7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = formatHistoryDuration(durationMs),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color.White.copy(alpha = 0.2f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (isFinished) 1f else watchedFraction.coerceAtLeast(0.02f))
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                listOf(PlayrAccentSoft, PlayrAccent)
                            )
                        )
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .height(79.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title.displayTitle,
                    color = PlayrText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )
                if (title.mediaType == MediaType.SERIES && video.parsed.season != null && video.parsed.episode != null) {
                    Text(
                        text = "S%02d E%02d".format(video.parsed.season, video.parsed.episode),
                        color = PlayrText.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
            Text(
                text = statusText,
                color = PlayrMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1
            )
        }

        Column(
            modifier = Modifier.height(79.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Options",
                        tint = PlayrMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    modifier = Modifier.background(PlayrPanelAlt)
                ) {
                    DropdownMenuItem(
                        text = { Text("Go to title details", color = PlayrText) },
                        onClick = {
                            showMenu = false
                            onOpenDetail()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Remove from watch history", color = PlayrText) },
                        onClick = {
                            showMenu = false
                            onRemove()
                        }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(PlayrText)
                    .clickable(onClick = onPlay),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Resume",
                    tint = PlayrBg,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun formatHistoryDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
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
        "MMM.dd"
    } else {
        "MMM.dd, yyyy"
    }
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(timestampMs))
}
