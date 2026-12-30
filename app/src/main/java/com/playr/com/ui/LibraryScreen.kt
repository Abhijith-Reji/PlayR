package com.playr.com.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.playr.com.data.LibraryCategory
import com.playr.com.data.LibraryFilter
import com.playr.com.data.LibrarySort
import com.playr.com.data.LibraryTitle
import com.playr.com.data.MediaType
import com.playr.com.data.PreferenceStore
import com.playr.com.data.VideoItem

internal enum class TitleQuickAction {
    MARK_WATCHED,
    MARK_UNWATCHED,
    REMOVE_CONTINUE,
    TOGGLE_FAVORITE
}

@Composable
internal fun LibraryScreen(
    gridState: LazyGridState,
    rootUri: android.net.Uri?,
    titles: List<LibraryTitle>,
    allTitles: List<LibraryTitle>,
    latestAddedAt: Long?,
    selectedFilter: LibraryFilter,
    selectedSort: LibrarySort,
    preferenceStore: PreferenceStore,
    progressVersion: Int,
    metadataVersion: Int,
    isScanning: Boolean,
    scanMessage: String?,
    scanError: String?,
    miniPlayer: ResolvedNowPlaying?,
    onFilterChange: (LibraryFilter) -> Unit,
    onSortChange: (LibrarySort) -> Unit,
    onChooseFolder: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTitle: (LibraryTitle) -> Unit,
    onPlayVideo: (LibraryTitle, VideoItem) -> Unit,
    onTitleAction: (LibraryTitle, TitleQuickAction) -> Unit,
    onCategoryChange: (String, LibraryCategory) -> Unit,
    onResetCategory: (String) -> Unit,
    onCloseMiniPlayer: () -> Unit
) {
    val attentionTitles = remember(allTitles) {
        allTitles.filter { it.needsAttention() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayrBg)
            .swipeTabNavigation(
                active = BottomTab.LIBRARY,
                onLibrary = {},
                onSearch = onOpenSearch,
                onSettings = onOpenSettings
            )
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = gridState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 34.dp, bottom = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                LibraryHeader(
                    selectedFilter = selectedFilter,
                    selectedSort = selectedSort,
                    onFilterChange = onFilterChange,
                    onSortChange = onSortChange,
                    onOpenSearch = onOpenSearch,
                    onOpenSettings = onOpenSettings
                )
            }

            if (rootUri == null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    OnboardingCard(onChooseFolder)
                }
            } else {
                if (isScanning || scanMessage != null || scanError != null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        ScanBanner(isScanning = isScanning, scanMessage = scanMessage, scanError = scanError)
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    ContinueWatchingStrip(
                        titles = allTitles,
                        preferenceStore = preferenceStore,
                        progressVersion = progressVersion,
                        metadataVersion = metadataVersion,
                        onPlayVideo = onPlayVideo
                    )
                }

                if (attentionTitles.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        NeedsAttentionSection(attentionTitles, onOpenTitle)
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    SectionHeader(
                        title = when (selectedFilter) {
                            LibraryFilter.ALL -> "Your library"
                            else -> selectedFilter.label
                        }
                    )
                }

                items(titles, key = { it.id }) { title ->
                    LibraryTitleCard(
                        title = title,
                        progress = title.bestProgress(preferenceStore),
                        metadata = preferenceStore.getMetadata(title.id),
                        isFavorite = preferenceStore.isFavorite(title.id),
                        recentlyAdded = latestAddedAt != null && title.addedAtMs == latestAddedAt,
                        onClick = { onOpenTitle(title) },
                        onPlay = { onPlayVideo(title, title.resumeVideo(preferenceStore)) },
                        onAction = { onTitleAction(title, it) },
                        onCategoryChange = { onCategoryChange(title.id, it) },
                        onResetCategory = { onResetCategory(title.id) }
                    )
                }
            }
        }



        BottomNavigationBar(
            active = BottomTab.LIBRARY,
            onLibrary = {},
            onSearch = onOpenSearch,
            onSettings = onOpenSettings
        )
    }
}

@Composable
private fun LibraryHeader(
    selectedFilter: LibraryFilter,
    selectedSort: LibrarySort,
    onFilterChange: (LibraryFilter) -> Unit,
    onSortChange: (LibrarySort) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier.statusBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "LOCAL LIBRARY",
                    color = PlayrAccent,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Black
                )
                Text(
                    "PlayR",
                    color = PlayrText,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Black
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(PlayrPanelAlt)
                ) {
                    Icon(Icons.Default.Search, contentDescription = "Search", tint = PlayrText)
                }
                SortButton(selectedSort = selectedSort, onSortChange = onSortChange)
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(PlayrPanelAlt)
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = PlayrText)
                }
            }
        }

        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LibraryFilter.entries.forEach { filter ->
                FilterPill(
                    label = filter.label,
                    selected = selectedFilter == filter,
                    onClick = { onFilterChange(filter) }
                )
            }
        }
    }
}

@Composable
private fun SortButton(
    selectedSort: LibrarySort,
    onSortChange: (LibrarySort) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(PlayrPanelAlt)
        ) {
            Icon(Icons.Default.Tune, contentDescription = "Sort", tint = PlayrText)
        }
        if (expanded) {
            androidx.compose.ui.window.Dialog(onDismissRequest = { expanded = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(PlayrPanel)
                        .padding(vertical = 12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { expanded = false }) { Icon(Icons.Default.Close, contentDescription = null, tint = PlayrText) }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sort by", color = PlayrText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    }
                    LibrarySort.entries.forEach { sort ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSortChange(sort)
                                    expanded = false
                                }
                                .padding(horizontal = 24.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(sort.label, color = PlayrText, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                            if (sort == selectedSort) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PlayrAccent)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinueWatchingStrip(
    titles: List<LibraryTitle>,
    preferenceStore: PreferenceStore,
    progressVersion: Int,
    metadataVersion: Int,
    onPlayVideo: (LibraryTitle, VideoItem) -> Unit
) {
    val items = remember(titles, progressVersion, metadataVersion) {
        titles.flatMap { title ->
            title.videos.mapNotNull { video ->
                val progress = preferenceStore.getProgress(video.id)
                if (progress.isInProgress) ContinueWatchingItem(title, video, progress) else null
            }
        }.sortedByDescending { it.progress.updatedAtMs }.take(8)
    }

    if (items.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(title = "Continue watching", meta = items.size.toString())
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            lazyItems(items, key = { it.video.id }) { item ->
                Card(
                    modifier = Modifier
                        .width(226.dp)
                        .height(126.dp)
                        .clickable { onPlayVideo(item.title, item.video) },
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = PlayrPanel)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(PlayrPanel)
                    ) {
                        PosterArt(
                            title = item.title,
                            progress = item.progress,
                            metadata = preferenceStore.getMetadata(item.title.id),
                            modifier = Modifier.fillMaxSize(),
                            showMeta = false,
                            showProgressBar = false
                        )
                        IconButton(
                            onClick = { onPlayVideo(item.title, item.video) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(38.dp)
                                .clip(RoundedCornerShape(19.dp))
                                .background(Color.Black.copy(alpha = 0.42f))
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Resume", tint = PlayrAccent)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryTitleCard(
    title: LibraryTitle,
    progress: com.playr.com.data.WatchProgress,
    metadata: com.playr.com.data.TitleMetadata?,
    isFavorite: Boolean,
    recentlyAdded: Boolean,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    onAction: (TitleQuickAction) -> Unit,
    onCategoryChange: (LibraryCategory) -> Unit,
    onResetCategory: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = { menuOpen = true }),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box {
            PosterArt(
                title = title,
                progress = progress,
                metadata = metadata,
                showProgressBar = false,
                recentlyAdded = recentlyAdded,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.68f)
            )
            IconButton(
                onClick = onPlay,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(38.dp)
                    .clip(RoundedCornerShape(19.dp))
                    .background(Color.Black.copy(alpha = 0.42f))
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = PlayrAccent)
            }
            if (isFavorite) {
                Icon(
                    Icons.Default.Favorite,
                    contentDescription = "Favorite",
                    tint = PlayrAccent,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(if (isFavorite) "Unpin favorite" else "Pin favorite") },
                    onClick = {
                        onAction(TitleQuickAction.TOGGLE_FAVORITE)
                        menuOpen = false
                    },
                    leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null) }
                )
                DropdownMenuItem(
                    text = { Text("Mark watched") },
                    onClick = {
                        onAction(TitleQuickAction.MARK_WATCHED)
                        menuOpen = false
                    },
                    leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null) }
                )
                DropdownMenuItem(
                    text = { Text("Mark unwatched") },
                    onClick = {
                        onAction(TitleQuickAction.MARK_UNWATCHED)
                        menuOpen = false
                    },
                    leadingIcon = { Icon(Icons.Default.Clear, contentDescription = null) }
                )
                DropdownMenuItem(
                    text = { Text("Remove from Continue Watching") },
                    onClick = {
                        onAction(TitleQuickAction.REMOVE_CONTINUE)
                        menuOpen = false
                    },
                    leadingIcon = { Icon(Icons.Default.VisibilityOff, contentDescription = null) }
                )
                LibraryCategory.entries.forEach { category ->
                    DropdownMenuItem(
                        text = { Text("Set ${category.label}") },
                        onClick = {
                            onCategoryChange(category)
                            menuOpen = false
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Reset category to auto-detected") },
                    onClick = {
                        onResetCategory()
                        menuOpen = false
                    }
                )
            }
        }
        Text(
            title.displayTitle,
            color = PlayrText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            title.subline,
            color = PlayrMuted,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NeedsAttentionSection(
    titles: List<LibraryTitle>,
    onOpenTitle: (LibraryTitle) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = "Needs attention", meta = "${titles.size} parser checks")
        titles.take(3).forEach { title ->
            InfoCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenTitle(title) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title.displayTitle, color = PlayrText, fontWeight = FontWeight.Bold)
                        Text(
                            "Multiple files without season/episode pattern",
                            color = PlayrMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Icon(Icons.Default.MoreVert, contentDescription = null, tint = PlayrMuted)
                }
            }
        }
    }
}

@Composable
private fun AddFolderCard(onChooseFolder: () -> Unit) {
    InfoCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onChooseFolder)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF3B260D)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = PlayrAccent)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Add another folder", color = PlayrText, fontWeight = FontWeight.Black)
                Text(
                    "Scan a new directory on internal storage or SD card.",
                    color = PlayrMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(">", color = PlayrMuted, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun OnboardingCard(onChooseFolder: () -> Unit) {
    InfoCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Build your local library", color = PlayrText, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
            Text(
                "Pick the main PlayR folder. Each folder inside it becomes a movie or series, and playback stays fully local.",
                color = PlayrMuted
            )
            TextButton(onClick = onChooseFolder) {
                Icon(Icons.Default.Add, contentDescription = null, tint = PlayrAccent)
                Spacer(Modifier.width(8.dp))
                Text("Choose main directory", color = PlayrAccent, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun ScanBanner(
    isScanning: Boolean,
    scanMessage: String?,
    scanError: String?
) {
    InfoCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(scanError ?: scanMessage ?: "Ready", color = if (scanError == null) PlayrText else MaterialTheme.colorScheme.error)
            if (isScanning) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = PlayrAccent,
                    trackColor = PlayrLine
                )
            }
        }
    }
}

@Composable
private fun MiniPlayerBar(
    item: ResolvedNowPlaying,
    onPlay: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(PlayrPanelAlt)
            .clickable(onClick = onPlay)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF11451F)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = PlayrAccent)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text("Now playing", color = PlayrMuted, style = MaterialTheme.typography.labelSmall)
            Text(item.title.displayTitle, color = PlayrText, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
        }
        Icon(Icons.Default.PlayArrow, contentDescription = "Open player", tint = PlayrAccent)
        IconButton(
            onClick = onClose,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(Icons.Default.Close, contentDescription = "Close player", tint = PlayrMuted)
        }
    }
}

private fun LibraryTitle.needsAttention(): Boolean =
    videos.size > 1 && mediaType == MediaType.MOVIE

private data class ContinueWatchingItem(
    val title: LibraryTitle,
    val video: VideoItem,
    val progress: com.playr.com.data.WatchProgress
)
