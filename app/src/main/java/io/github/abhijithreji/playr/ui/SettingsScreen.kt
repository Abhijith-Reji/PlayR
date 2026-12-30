package io.github.abhijithreji.playr.ui

import android.net.Uri
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderDelete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VideoSettings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.abhijithreji.playr.data.ExternalVideoApp
import io.github.abhijithreji.playr.data.LibraryTitle
import io.github.abhijithreji.playr.data.MediaType
import io.github.abhijithreji.playr.data.PlaybackMethod
import io.github.abhijithreji.playr.ui.viewmodel.LibraryUiState
import io.github.abhijithreji.playr.data.VideoItem

@Composable
internal fun SettingsScreen(
    rootUri: Uri?,
    titles: List<LibraryTitle>,
    uiState: LibraryUiState,
    seekIncrementMs: Long,
    autoPlayOnOpen: Boolean,
    autoPlayNext: Boolean,
    keepScreenAwake: Boolean,
    pictureInPictureEnabled: Boolean,
    sleepTimerMinutes: Int,
    playbackMethod: PlaybackMethod,
    externalApps: List<ExternalVideoApp>,
    selectedExternalPackage: String?,
    onBack: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSearch: () -> Unit,
    onChooseFolder: () -> Unit,
    onRescan: () -> Unit,
    onRestoreRemoved: () -> Unit,
    onClearFolder: () -> Unit,
    onSeekIncrementChange: (Long) -> Unit,
    onAutoPlayOnOpenChange: (Boolean) -> Unit,
    onAutoPlayNextChange: (Boolean) -> Unit,
    onKeepScreenAwakeChange: (Boolean) -> Unit,
    onPictureInPictureChange: (Boolean) -> Unit,
    onSleepTimerChange: (Int) -> Unit,
    onPlaybackMethodChange: (PlaybackMethod) -> Unit,
    onExternalAppSelected: (ExternalVideoApp) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenLicenses: () -> Unit,
    onPlayVideo: (LibraryTitle, VideoItem) -> Unit
) {
    var showSeekDialog by remember { mutableStateOf(false) }
    var showPlaybackDialog by remember { mutableStateOf(false) }
    var showAppPicker by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var seekIncrement by remember(seekIncrementMs) { mutableLongStateOf(seekIncrementMs) }
    var autoPlayOpen by remember(autoPlayOnOpen) { mutableStateOf(autoPlayOnOpen) }
    var autoPlay by remember(autoPlayNext) { mutableStateOf(autoPlayNext) }
    var keepAwake by remember(keepScreenAwake) { mutableStateOf(keepScreenAwake) }
    var pip by remember(pictureInPictureEnabled) { mutableStateOf(pictureInPictureEnabled) }
    var sleepTimer by remember(sleepTimerMinutes) { mutableIntStateOf(sleepTimerMinutes) }


    val selectedAppName = externalApps.firstOrNull { it.packageName == selectedExternalPackage }?.label
    val totalBytes = remember(titles) { titles.sumOf { title -> title.videos.sumOf { it.sizeBytes ?: 0L } } }
    val largestFiles = remember(titles) {
        titles.flatMap { title -> title.videos.map { title.displayTitle to it } }
            .sortedByDescending { it.second.sizeBytes ?: 0L }
            .take(3)
    }

    val historyPreviewItems = remember(titles, uiState.progressMap) {
        val progressMap = uiState.progressMap
        val list = mutableListOf<ResolvedHistoryItem>()
        for (title in titles) {
            for (video in title.videos) {
                val prog = progressMap[video.id]
                if (prog != null && prog.updatedAtMs > 0 && prog.positionMs > 0) {
                    list.add(ResolvedHistoryItem(title, video, prog))
                }
            }
        }
        list.sortedByDescending { it.progress.updatedAtMs }.take(4)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayrBg)
            .imePadding()
            .swipeTabNavigation(
                active = BottomTab.SETTINGS,
                onLibrary = onOpenLibrary,
                onSearch = onOpenSearch,
                onSettings = {}
            )
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(22.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 26.dp, vertical = 30.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.statusBarsPadding(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(21.dp))
                            .background(PlayrPanelAlt)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PlayrText)
                    }
                    Text("Settings", color = PlayrText, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                }
            }

            item {
                SettingsSection("WATCH HISTORY") {
                    SettingsRow(
                        icon = Icons.Default.History,
                        title = "View watch history",
                        subtitle = if (historyPreviewItems.isEmpty()) "No watch history recorded yet" else "${historyPreviewItems.size} recently watched shown below",
                        onClick = onOpenHistory
                    )
                    if (historyPreviewItems.isNotEmpty()) {
                        SettingsDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            historyPreviewItems.forEach { item ->
                                SettingsHistoryPreviewCard(
                                    item = item,
                                    uiState = uiState,
                                    onClick = { onPlayVideo(item.title, item.video) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                SettingsSection("LIBRARY") {
                    SettingsRow(Icons.Default.Folder, "Main directory", rootUri?.lastPathSegment ?: "Not selected", onChooseFolder)
                    SettingsDivider()
                    SettingsRow(Icons.Default.Refresh, "Rescan library", "Scan for new and removed files", onRescan, enabled = rootUri != null)
                    SettingsDivider()
                    SettingsRow(Icons.Default.Restore, "Restore removed titles", "Unhide titles previously removed from library", onRestoreRemoved, enabled = rootUri != null)
                    SettingsDivider()
                    SettingsRow(Icons.Default.FolderDelete, "Clear selected folder", "Keeps app data but forgets the root folder", onClearFolder, enabled = rootUri != null)
                }
            }

            item {
                SettingsSection("PLAYBACK") {
                    SettingsRow(Icons.Default.Timer, "Seek increment", "${seekIncrement / 1000} seconds", { showSeekDialog = true })
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Default.Movie,
                        title = "Playback method",
                        subtitle = when (playbackMethod) {
                            PlaybackMethod.BUILT_IN -> "Built-in player"
                            PlaybackMethod.ALWAYS_ASK -> "Always ask"
                            PlaybackMethod.SPECIFIC_APP -> selectedAppName ?: "Specific app not selected"
                        },
                        onClick = { showPlaybackDialog = true }
                    )
                    Text(
                        "External players do not report watch progress to PlayR, and subtitles may not carry over.",
                        color = PlayrMuted,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                    SettingsDivider()
                    ToggleRow("Auto-play when opening title", autoPlayOpen) {
                        autoPlayOpen = it
                        onAutoPlayOnOpenChange(it)
                    }
                    SettingsDivider()
                    ToggleRow("Auto-play next episode", autoPlay) {
                        autoPlay = it
                        onAutoPlayNextChange(it)
                    }
                    SettingsDivider()
                    ToggleRow("Keep screen awake", keepAwake) {
                        keepAwake = it
                        onKeepScreenAwakeChange(it)
                    }
                    SettingsDivider()
                    ToggleRow("Picture-in-picture", pip) {
                        pip = it
                        onPictureInPictureChange(it)
                    }
                    SettingsDivider()
                    SettingsRow(Icons.Default.Bedtime, "Sleep timer", if (sleepTimer == 0) "Off" else "$sleepTimer minutes", { showSleepDialog = true })
                }
            }

            item {
                SettingsSection("BACKUP") {
                    SettingsRow(Icons.Default.Backup, "Export local backup", "Watch progress and category tags", onExportBackup)
                    SettingsDivider()
                    SettingsRow(Icons.Default.ImportExport, "Import local backup", "Restore a PlayR JSON backup", onImportBackup)
                }
            }

            item {
                SettingsSection("STORAGE & ABOUT") {
                    SettingsRow(Icons.Default.Storage, "Storage overview", formatBytes(totalBytes), onOpenStorage)
                    SettingsDivider()
                    SettingsRow(Icons.Default.Info, "Open source licenses", "GPL-3.0, Media3, FFmpeg, OkHttp, TMDB", onOpenLicenses)
                }
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(PlayrPanel)
                        .padding(22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("PlayR - v1.0.0 - Offline-first", color = PlayrMuted, style = MaterialTheme.typography.bodySmall)
                        Text("No accounts. No streaming. Just your files.", color = PlayrMuted, style = MaterialTheme.typography.bodySmall)
                        Text(
                            "This application uses TMDB and the TMDB APIs but is not endorsed, certified, or otherwise approved by TMDB.",
                            color = PlayrMuted,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

    }

    if (showSeekDialog) {
        ChoiceDialog(
            title = "Seek increment",
            options = listOf(5_000L, 10_000L, 15_000L, 30_000L, 60_000L),
            label = { "${it / 1000} seconds" },
            selected = seekIncrement,
            onSelect = {
                seekIncrement = it
                onSeekIncrementChange(it)
                showSeekDialog = false
            },
            onDismiss = { showSeekDialog = false }
        )
    }

    if (showSleepDialog) {
        ChoiceDialog(
            title = "Sleep timer",
            options = listOf(0, 15, 30, 45, 60, 90),
            label = { if (it == 0) "Off" else "$it minutes" },
            selected = sleepTimer,
            onSelect = {
                sleepTimer = it
                onSleepTimerChange(it)
                showSleepDialog = false
            },
            onDismiss = { showSleepDialog = false }
        )
    }

    if (showPlaybackDialog) {
        AlertDialog(
            onDismissRequest = { showPlaybackDialog = false },
            title = { Text("Playback method") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PlaybackMethodOption("Built-in player", playbackMethod == PlaybackMethod.BUILT_IN) {
                        onPlaybackMethodChange(PlaybackMethod.BUILT_IN)
                        showPlaybackDialog = false
                    }
                    PlaybackMethodOption("Always ask", playbackMethod == PlaybackMethod.ALWAYS_ASK) {
                        onPlaybackMethodChange(PlaybackMethod.ALWAYS_ASK)
                        showPlaybackDialog = false
                    }
                    if (externalApps.isEmpty()) {
                        Text("No compatible player apps found", color = PlayrMuted)
                    } else {
                        PlaybackMethodOption(
                            "A specific installed app${selectedAppName?.let { ": $it" } ?: ""}",
                            playbackMethod == PlaybackMethod.SPECIFIC_APP
                        ) {
                            showPlaybackDialog = false
                            showAppPicker = true
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPlaybackDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showAppPicker) {
        AlertDialog(
            onDismissRequest = { showAppPicker = false },
            title = { Text("Choose player app") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    externalApps.forEach { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onExternalAppSelected(app)
                                    showAppPicker = false
                                }
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AndroidView(
                                factory = { context ->
                                    ImageView(context).apply {
                                        setImageDrawable(app.icon)
                                    }
                                },
                                modifier = Modifier.size(36.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, fontWeight = FontWeight.Bold)
                                Text(app.packageName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showAppPicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }


}

@Composable
private fun SettingsSection(
    label: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, color = PlayrMuted, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(PlayrPanel)
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(17.dp))
                .background(Color(0xFF3B260D)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = PlayrAccent, modifier = Modifier.size(19.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = if (enabled) PlayrText else PlayrMuted, fontWeight = FontWeight.Black)
            Text(subtitle, color = PlayrMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(">", color = PlayrMuted)
    }
}

@Composable
private fun SettingsTextRow(title: String, subtitle: String) {
    Column(
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(title, color = PlayrText, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, color = PlayrMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = PlayrText, fontWeight = FontWeight.Black)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = PlayrAccent,
                uncheckedThumbColor = PlayrMuted,
                uncheckedTrackColor = PlayrPanelAlt,
                uncheckedBorderColor = PlayrLine
            )
        )
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(color = PlayrLine, thickness = 1.dp)
}

@Composable
private fun PlaybackMethodOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(label)
    }
}

@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<T>,
    label: (T) -> String,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(option) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected == option, onClick = { onSelect(option) })
                        Spacer(Modifier.width(8.dp))
                        Text(label(option))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun SettingsHistoryPreviewCard(
    item: ResolvedHistoryItem,
    uiState: LibraryUiState,
    onClick: () -> Unit
) {
    val (title, video, progress) = item
    val metadata = remember(title.id, uiState.metadataMap) { uiState.getMetadata(title.id) }
    val imageUrl = metadata?.backdropUrl ?: metadata?.posterUrl
    val watchedPercent = if (progress.durationMs > 0) {
        (progress.positionMs.toFloat() / progress.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 80.dp, height = 45.dp)
                .clip(RoundedCornerShape(6.dp))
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
                    Icons.Default.Movie,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(2.dp)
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
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title.displayTitle,
                color = PlayrText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subText = if (title.mediaType == MediaType.SERIES) {
                "S%02d E%02d · %s".format(video.parsed.season ?: 1, video.parsed.episode ?: 1, video.displayEpisodeTitle)
            } else {
                "${(watchedPercent * 100).toInt()}% watched"
            }
            Text(
                text = subText,
                color = PlayrMuted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StorageOverviewScreen(
    titles: List<LibraryTitle>,
    errorMessage: String? = null,
    onBack: () -> Unit,
    onDeleteVideo: (VideoItem) -> Unit
) {
    val videos = remember(titles) {
        titles.flatMap { t -> t.videos.map { t to it } }
            .sortedByDescending { it.second.sizeBytes ?: 0L }
    }
    val totalBytes = videos.sumOf { it.second.sizeBytes ?: 0L }
    var videoToDelete by remember { mutableStateOf<Pair<LibraryTitle, VideoItem>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayrBg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 26.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(21.dp))
                    .background(PlayrPanelAlt)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PlayrText)
            }
            Text("Storage Overview", color = PlayrText, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 26.dp, vertical = 4.dp)
            )
        }

        if (videos.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No files found", color = PlayrMuted)
            }
        } else {
            LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 26.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    val seriesBytes = videos.filter { it.first.mediaType == MediaType.SERIES }.sumOf { it.second.sizeBytes ?: 0L }
                    val movieBytes = videos.filter { it.first.mediaType == MediaType.MOVIE }.sumOf { it.second.sizeBytes ?: 0L }
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(PlayrPanel)
                            .padding(24.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.foundation.Canvas(modifier = Modifier.size(100.dp)) {
                            val total = maxOf(totalBytes, 1L).toFloat()
                            var startAngle = -90f
                            
                            val movieAngle = (movieBytes.toFloat() / total) * 360f
                            drawArc(Color(0xFF389B73), startAngle, movieAngle, useCenter = true)
                            startAngle += movieAngle
                            
                            val seriesAngle = (seriesBytes.toFloat() / total) * 360f
                            drawArc(Color(0xFFFFB13B), startAngle, seriesAngle, useCenter = true)
                        }
                        
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Total: ${formatBytes(totalBytes)}", color = PlayrText, fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF389B73)))
                                Text("Movies: ${formatBytes(movieBytes)}", color = PlayrMuted, style = MaterialTheme.typography.bodyMedium)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFFFFB13B)))
                                Text("Series: ${formatBytes(seriesBytes)}", color = PlayrMuted, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                item {
                    Text("All files", color = PlayrMuted, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 10.dp))
                }

                items(videos) { (title, video) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(PlayrPanel)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(video.displayName, color = PlayrText, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${title.displayTitle} • ${formatBytes(video.sizeBytes ?: 0L)}", color = PlayrMuted, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(
                            onClick = { videoToDelete = title to video },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(PlayrPanelAlt)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = PlayrMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    videoToDelete?.let { (title, video) ->
        AlertDialog(
            onDismissRequest = { videoToDelete = null },
            title = { Text("Delete file?") },
            text = { Text("Are you sure you want to delete ${video.displayName} from your device? This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteVideo(video)
                        videoToDelete = null
                    }
                ) { Text("Delete", color = PlayrAccent) }
            },
            dismissButton = {
                TextButton(onClick = { videoToDelete = null }) { Text("Cancel", color = PlayrMuted) }
            },
            containerColor = PlayrPanel,
            titleContentColor = PlayrText,
            textContentColor = PlayrMuted
        )
    }
}
