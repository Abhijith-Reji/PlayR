package com.playr.com.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.playr.com.data.LibraryCategory
import com.playr.com.data.LibraryTitle
import com.playr.com.data.MediaType
import com.playr.com.data.PreferenceStore
import com.playr.com.data.TitleMetadata
import com.playr.com.data.VideoItem
import kotlin.math.roundToInt

@Composable
internal fun DetailScreen(
    title: LibraryTitle,
    preferenceStore: PreferenceStore,
    progressVersion: Int,
    metadataVersion: Int,
    onBack: () -> Unit,
    onRenameTitle: (String) -> Unit,
    onCategoryChange: (LibraryCategory) -> Unit,
    onResetCategory: () -> Unit,
    onRenameCategory: (String) -> Unit,
    onRemoveFromLibrary: () -> Unit,
    onDeleteFiles: () -> Unit,
    onRefetchMetadata: () -> Unit,
    onSearchMetadata: (String, Int, (Result<List<TitleMetadata>>) -> Unit) -> Unit,
    onApplyMetadata: (TitleMetadata) -> Unit,
    onShare: () -> Unit,
    onMarkSeasonWatched: (Int) -> Unit,
    onPlayVideo: (VideoItem) -> Unit
) {
    val videosBySeason = remember(title, progressVersion) {
        title.videos.groupBy { it.parsed.season ?: 0 }.toSortedMap()
    }
    val seasons = remember(videosBySeason) { videosBySeason.keys.toList() }
    var selectedSeason by remember(title.id) { mutableIntStateOf(seasons.firstOrNull() ?: 0) }
    var menuOpen by remember { mutableStateOf(false) }
    var seasonMenuOpen by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showRenameTitleDialog by remember { mutableStateOf(false) }
    var showMetadataDialog by remember { mutableStateOf(false) }
    var showImageViewer by remember { mutableStateOf(false) }
    var clickedImageUrl by remember { mutableStateOf<String?>(null) }
    var showRemoveConfirm by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var customTitle by remember(title.id) { mutableStateOf(title.displayTitle) }
    var metadataQuery by remember(title.id) { mutableStateOf(title.displayTitle) }
    var metadataResults by remember(title.id) { mutableStateOf<List<TitleMetadata>>(emptyList()) }
    var isSearchingMetadata by remember(title.id) { mutableStateOf(false) }
    var searchError by remember(title.id) { mutableStateOf<String?>(null) }
    var hasSearched by remember(title.id) { mutableStateOf(false) }
    var currentPage by remember(title.id) { mutableIntStateOf(1) }
    var canLoadMore by remember(title.id) { mutableStateOf(false) }
    var categoryLabel by remember(title.id, progressVersion) {
        mutableStateOf(preferenceStore.getCategoryLabel(title.id, title.category.label))
    }

    val resumeVideo = title.resumeVideo(preferenceStore)
    val resumeProgress = preferenceStore.getProgress(resumeVideo.id)
    val metadata = remember(title.id, metadataVersion) { preferenceStore.getMetadata(title.id) }
    val watchedPercent = (resumeProgress.fraction * 100f).roundToInt().coerceIn(0, 100)
    val currentSeasonVideos = videosBySeason[selectedSeason].orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayrBg),
        contentPadding = PaddingValues(bottom = 18.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(472.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1E1F22), Color(0xFF111214), PlayrBg)
                        )
                    )
                    .clickable { 
                        clickedImageUrl = metadata?.backdropUrl ?: metadata?.posterUrl
                        showImageViewer = true 
                    }
            ) {
                if (metadata?.backdropUrl != null) {
                    AsyncCachedImage(
                        imageUrl = metadata.backdropUrl,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(472.dp)
                    )
                } else {
                    AsyncVideoThumbnail(
                        video = title.videos.lastOrNull() ?: resumeVideo,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(472.dp),
                        contentScale = ContentScale.Crop
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(472.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Black.copy(alpha = 0.55f),
                                    PlayrBg
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(horizontal = 26.dp, vertical = 24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(21.dp))
                                .background(Color.Black.copy(alpha = 0.32f))
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PlayrText)
                        }
                        Box {
                            IconButton(
                                onClick = { menuOpen = true },
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(21.dp))
                                    .background(Color.Black.copy(alpha = 0.32f))
                            ) {
                                Icon(Icons.Default.MoreHoriz, contentDescription = "More actions", tint = PlayrText)
                            }
                            if (menuOpen) {
                                androidx.compose.ui.window.Dialog(onDismissRequest = { menuOpen = false; showCategoryMenu = false }) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(24.dp))
                                            .background(PlayrPanel)
                                            .padding(vertical = 12.dp)
                                    ) {
                                        if (!showCategoryMenu) {
                                            MenuRow(Icons.Default.DriveFileRenameOutline, "Rename title") { showRenameTitleDialog = true; menuOpen = false }
                                            MenuRow(Icons.Default.DriveFileRenameOutline, "Rename category tag") { showRenameDialog = true; menuOpen = false }
                                            MenuRow(Icons.Default.LocalOffer, "Change category") { showCategoryMenu = true }
                                            MenuRow(Icons.Default.VisibilityOff, "Remove from library") { showRemoveConfirm = true; menuOpen = false }
                                            MenuRow(Icons.Default.Delete, "Delete file from device") { showDeleteConfirm = true; menuOpen = false }
                                            MenuRow(Icons.Default.Refresh, "Re-fetch metadata") { onRefetchMetadata(); menuOpen = false }
                                            MenuRow(Icons.Default.Search, "Search TMDB manually") { showMetadataDialog = true; menuOpen = false }
                                        } else {
                                            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(onClick = { showCategoryMenu = false }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = PlayrText) }
                                                Text("Select Category", color = PlayrText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                                            }
                                            LibraryCategory.entries.forEach { category ->
                                                MenuRow(Icons.Default.LocalOffer, "Set ${category.label}") { 
                                                    onCategoryChange(category)
                                                    categoryLabel = category.label
                                                    showCategoryMenu = false
                                                    menuOpen = false 
                                                }
                                            }
                                            MenuRow(Icons.Default.Refresh, "Reset to auto-detected") { 
                                                onResetCategory()
                                                showCategoryMenu = false
                                                menuOpen = false 
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        PosterArt(
                            title = title,
                            metadata = metadata,
                            showTitle = false,
                            modifier = Modifier
                                .width(116.dp)
                                .aspectRatio(0.68f)
                                .clickable {
                                    val imageUrl = metadata?.posterUrl ?: metadata?.backdropUrl
                                    if (imageUrl != null) {
                                        clickedImageUrl = imageUrl
                                        showImageViewer = true
                                    }
                                }
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(title.mediaType.label.uppercase(), color = PlayrAccent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black)
                            Text(metadata?.title ?: title.displayTitle, color = PlayrText, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                            Text(
                                "${metadata?.year ?: title.yearGuess()}  -  ${metadata?.rating?.let { "%.1f".format(it) } ?: "Local"}  -  ${title.subline}",
                                color = PlayrMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 26.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { onPlayVideo(resumeVideo) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PlayrAccent,
                            contentColor = Color(0xFF1A1105)
                        )
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (watchedPercent > 0) "Resume - $watchedPercent%" else "Play",
                            fontWeight = FontWeight.Black
                        )
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(PlayrPanelAlt)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share", tint = PlayrText)
                    }
                    Box {
                        IconButton(
                            onClick = { menuOpen = true },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(PlayrPanelAlt)
                        ) {
                            Icon(Icons.Default.LocalOffer, contentDescription = "Category", tint = PlayrText)
                        }
                    }
                }

                Text(
                    metadata?.overview?.takeIf { it.isNotBlank() }
                        ?: "A local offline title from your selected library folder. Metadata and poster art will appear here after TMDB finds a match.",
                    color = PlayrText,
                    style = MaterialTheme.typography.bodyLarge
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    title.genreTags(metadata).forEach { tag ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(PlayrPanelAlt)
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(tag, color = PlayrMuted, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black)
                        }
                    }
                }

                InfoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Folder", color = PlayrText, fontWeight = FontWeight.Black, modifier = Modifier.width(74.dp))
                            Text(title.folderPathLabel, color = PlayrMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Category", color = PlayrText, fontWeight = FontWeight.Black, modifier = Modifier.width(74.dp))
                            val isOverridden = preferenceStore.getCategory(title.id) != null || preferenceStore.getCategoryLabel(title.id, "") != ""
                            Text(if (isOverridden) categoryLabel else "$categoryLabel - auto-detected", color = PlayrMuted)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (selectedSeason == 0) "Videos" else "Season $selectedSeason",
                        color = PlayrText,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onMarkSeasonWatched(selectedSeason) }) {
                            Text("Mark watched", color = PlayrAccent, fontWeight = FontWeight.Black)
                        }
                        if (title.mediaType == MediaType.SERIES && seasons.size > 1) {
                            Box {
                                TextButton(
                                    onClick = { seasonMenuOpen = true },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(PlayrPanelAlt)
                                ) {
                                    Text(
                                        if (selectedSeason == 0) "Videos" else "Season $selectedSeason",
                                        color = PlayrText,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                                DropdownMenu(expanded = seasonMenuOpen, onDismissRequest = { seasonMenuOpen = false }) {
                                    seasons.forEach { season ->
                                        DropdownMenuItem(
                                            text = { Text(if (season == 0) "Videos" else "Season $season") },
                                            onClick = {
                                                selectedSeason = season
                                                seasonMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        items(currentSeasonVideos, key = { it.id }) { video ->
            EpisodeDetailRow(
                title = title,
                video = video,
                progress = preferenceStore.getProgress(video.id),
                onPlay = { onPlayVideo(video) },
                modifier = Modifier.padding(horizontal = 26.dp, vertical = 6.dp)
            )
        }
    }

    if (showRemoveConfirm) {
        AlertDialog(
            onDismissRequest = { showRemoveConfirm = false },
            title = { Text("Remove from library?") },
            text = { Text("This will hide the title from your library, but keep the file on your device. You can restore it from Settings.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRemoveConfirm = false
                        onRemoveFromLibrary()
                    }
                ) { Text("Remove", color = PlayrAccent) }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveConfirm = false }) { Text("Cancel", color = PlayrMuted) }
            },
            containerColor = PlayrPanel,
            titleContentColor = PlayrText,
            textContentColor = PlayrMuted
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete from device?") },
            text = { Text("This removes the local video file from storage. It cannot be undone from PlayR.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteFiles()
                    }
                ) {
                    Text("Delete", color = PlayrAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = PlayrMuted)
                }
            },
            containerColor = PlayrPanel,
            titleContentColor = PlayrText,
            textContentColor = PlayrMuted
        )
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename category tag") },
            text = {
                OutlinedTextField(
                    value = categoryLabel,
                    onValueChange = { categoryLabel = it },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameCategory(categoryLabel)
                        showRenameDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel", color = PlayrMuted)
                }
            },
            containerColor = PlayrPanel,
            titleContentColor = PlayrText,
            textContentColor = PlayrMuted
        )
    }

    if (showRenameTitleDialog) {
        AlertDialog(
            onDismissRequest = { showRenameTitleDialog = false },
            title = { Text("Rename title") },
            text = {
                OutlinedTextField(
                    value = customTitle,
                    onValueChange = { customTitle = it },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameTitle(customTitle)
                        showRenameTitleDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameTitleDialog = false }) {
                    Text("Cancel", color = PlayrMuted)
                }
            },
            containerColor = PlayrPanel,
            titleContentColor = PlayrText,
            textContentColor = PlayrMuted
        )
    }

    if (showMetadataDialog) {
        AlertDialog(
            onDismissRequest = { showMetadataDialog = false },
            title = { Text("Search TMDB") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = metadataQuery,
                        onValueChange = { metadataQuery = it },
                        label = { Text("Keyword") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            isSearchingMetadata = true
                            searchError = null
                            hasSearched = false
                            currentPage = 1
                            onSearchMetadata(metadataQuery, 1) { result ->
                                result.onSuccess { items ->
                                    metadataResults = items
                                    canLoadMore = items.size >= 20
                                    searchError = null
                                }.onFailure { err ->
                                    searchError = err.localizedMessage ?: "Failed to fetch results from TMDB"
                                    metadataResults = emptyList()
                                }
                                hasSearched = true
                                isSearchingMetadata = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isSearchingMetadata
                    ) {
                        Text(if (isSearchingMetadata && currentPage == 1) "Searching..." else "Search")
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (searchError != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(PlayrPanelAlt)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = "Error: $searchError",
                                    color = PlayrAccent,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else if (!isSearchingMetadata && hasSearched && metadataResults.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No titles found on TMDB matching \"$metadataQuery\".",
                                    color = PlayrMuted,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            metadataResults.forEach { result ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onApplyMetadata(result)
                                            showMetadataDialog = false
                                        }
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PosterArt(
                                        title = title,
                                        metadata = result,
                                        showTitle = false,
                                        showMeta = false,
                                        showProgress = false,
                                        showProgressBar = false,
                                        modifier = Modifier
                                            .width(54.dp)
                                            .aspectRatio(0.68f)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(result.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            listOfNotNull(result.year, result.rating?.let { "%.1f".format(it) }).joinToString(" - "),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(result.overview, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }

                            if (canLoadMore && metadataResults.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        isSearchingMetadata = true
                                        val nextPage = currentPage + 1
                                        onSearchMetadata(metadataQuery, nextPage) { result ->
                                            result.onSuccess { newItems ->
                                                currentPage = nextPage
                                                metadataResults = metadataResults + newItems
                                                canLoadMore = newItems.size >= 20
                                                searchError = null
                                            }.onFailure { err ->
                                                searchError = err.localizedMessage ?: "Failed to load more results"
                                            }
                                            isSearchingMetadata = false
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !isSearchingMetadata
                                ) {
                                    Text(if (isSearchingMetadata && currentPage > 1) "Loading page ${currentPage + 1}..." else "Load More Results")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showMetadataDialog = false }) {
                    Text("Close", color = PlayrMuted)
                }
            },
            containerColor = PlayrPanel,
            titleContentColor = PlayrText,
            textContentColor = PlayrText
        )
    }

    if (showImageViewer) {
        FullScreenImageViewer(
            imageUrl = clickedImageUrl,
            video = if (clickedImageUrl == null) title.videos.lastOrNull() ?: resumeVideo else null,
            onDismiss = { showImageViewer = false }
        )
    }
}

@Composable
private fun EpisodeDetailRow(
    title: LibraryTitle,
    video: VideoItem,
    progress: com.playr.com.data.WatchProgress,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onPlay)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 104.dp, height = 58.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (title.mediaType == MediaType.SERIES) Color(0xFF14512D) else PlayrPanelAlt),
            contentAlignment = Alignment.Center
        ) {
            AsyncVideoThumbnail(
                video = video,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
            )
            Text(
                text = video.parsed.episode?.let { "E%02d".format(it) } ?: "VID",
                color = PlayrAccentSoft,
                fontWeight = FontWeight.Black,
                style = MaterialTheme.typography.titleMedium
            )
            if (progress.isFinished) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Watched",
                    tint = Color(0xFF4AE387),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(16.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = video.displayEpisodeTitle,
                color = if (progress.isFinished) PlayrText.copy(alpha = 0.7f) else PlayrText,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${video.episodeLabel} - ${progress.statusText()}",
                color = PlayrMuted,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            FileInfoTags(video = video, progress = progress)
            if (progress.isInProgress) {
                LinearProgressIndicator(
                    progress = { progress.fraction },
                    color = PlayrAccent,
                    trackColor = PlayrLine,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        IconButton(
            onClick = onPlay,
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(21.dp))
                .background(PlayrPanelAlt)
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = PlayrAccent)
        }
    }
}

private fun com.playr.com.data.WatchProgress.statusText(): String =
    when {
        isFinished -> "watched"
        isInProgress -> "${(fraction * 100f).roundToInt()}% watched"
        else -> "unwatched"
    }

@Composable
private fun MenuRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, tint: Color = PlayrText, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint)
        Text(text, color = tint, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
    }
}
