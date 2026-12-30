@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package io.github.abhijithreji.playr.ui.player

import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.util.UnstableApi
import io.github.abhijithreji.playr.data.LibraryTitle
import io.github.abhijithreji.playr.data.MediaType
import io.github.abhijithreji.playr.ui.viewmodel.LibraryUiState
import io.github.abhijithreji.playr.data.TitleMetadata
import io.github.abhijithreji.playr.data.VideoItem
import io.github.abhijithreji.playr.playback.VideoThumbnailRetriever
import io.github.abhijithreji.playr.ui.PlayrAccent
import io.github.abhijithreji.playr.ui.PlayrAccentSoft
import io.github.abhijithreji.playr.ui.PlayrLine
import io.github.abhijithreji.playr.ui.PlayrMuted
import io.github.abhijithreji.playr.ui.PlayrPanel
import io.github.abhijithreji.playr.ui.PlayrPanelAlt
import io.github.abhijithreji.playr.ui.PlayrText
import io.github.abhijithreji.playr.ui.PosterArt
import io.github.abhijithreji.playr.ui.formatDuration

internal data class ScrubPreviewState(
    val fraction: Float,
    val positionMs: Long,
    val bitmap: android.graphics.Bitmap?
)

@Composable
internal fun PortraitPlayerOverlay(
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    showRemainingTime: Boolean,
    pictureInPictureEnabled: Boolean,
    thumbnailRetriever: VideoThumbnailRetriever,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onScrubStateChange: (Boolean) -> Unit,
    onToggleTimeDisplay: () -> Unit,
    onEnterPip: () -> Unit,
    onEnterFullscreen: () -> Unit
) {
    var scrubPreview by remember { mutableStateOf<ScrubPreviewState?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent))
                )
        )
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 8.dp, top = 6.dp)
                .size(40.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color.White
            )
        }

        scrubPreview?.let { preview ->
            SeekPreviewCard(
                preview = preview,
                cardWidth = 128.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 52.dp)
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)))
                )
                .padding(start = 6.dp, end = 6.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            InteractiveSeekBar(
                positionMs = positionMs,
                durationMs = durationMs,
                thumbnailRetriever = thumbnailRetriever,
                onSeek = onSeek,
                onScrubStateChange = onScrubStateChange,
                onPreviewChange = { scrubPreview = it },
                compact = true,
                modifier = Modifier.weight(1f)
            )

            Text(
                text = if (showRemainingTime) {
                    "${formatCompactDuration(positionMs)}/-${formatCompactDuration((durationMs - positionMs).coerceAtLeast(0L))}"
                } else {
                    "${formatCompactDuration(positionMs)}/${formatCompactDuration(durationMs)}"
                },
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clickable(onClick = onToggleTimeDisplay)
                    .padding(horizontal = 4.dp)
            )

            if (pictureInPictureEnabled) {
                IconButton(
                    onClick = onEnterPip,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PictureInPictureAlt,
                        contentDescription = "PiP",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            IconButton(
                onClick = onEnterFullscreen,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Fullscreen,
                    contentDescription = "Fullscreen",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
internal fun LandscapePlayerOverlay(
    headerTitle: String,
    isPlaying: Boolean,
    isLocked: Boolean,
    positionMs: Long,
    durationMs: Long,
    showRemainingTime: Boolean,
    seekIncrementSec: Long,
    speedLabel: String,
    resizeShortLabel: String,
    resolutionBadge: String?,
    hasNextEpisode: Boolean,
    pictureInPictureEnabled: Boolean,
    thumbnailRetriever: VideoThumbnailRetriever,
    onExitFullscreen: () -> Unit,
    onToggleLock: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekBackward: () -> Unit,
    onSeekForward: () -> Unit,
    onPlayNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onScrubStateChange: (Boolean) -> Unit,
    onToggleTimeDisplay: () -> Unit,
    onCycleResizeMode: () -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenSettings: () -> Unit,
    onEnterPip: () -> Unit
) {
    var scrubPreview by remember { mutableStateOf<ScrubPreviewState?>(null) }

    if (isLocked) {
        Box(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 24.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.Black.copy(alpha = 0.62f))
                    .clickable(onClick = onToggleLock)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = "Unlock", tint = PlayrAccent, modifier = Modifier.size(18.dp))
                Text("Tap to Unlock", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Top Bar
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent))
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = onExitFullscreen, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Exit fullscreen",
                        tint = Color.White
                    )
                }
                Text(
                    text = headerTitle,
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (pictureInPictureEnabled) {
                    LandscapeTopAction(
                        icon = Icons.Default.PictureInPictureAlt,
                        label = "PiP",
                        onClick = onEnterPip
                    )
                }
                LandscapeTopAction(
                    icon = Icons.Default.Settings,
                    label = "Setting",
                    onClick = onOpenSettings
                )
            }
        }

        // Left-center lock button
        Row(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 24.dp)
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onToggleLock)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.LockOpen,
                contentDescription = "Lock controls",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Tap to Lock",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        // Center 3-button transport row (hidden while scrubbing to avoid overlapping preview card)
        if (scrubPreview == null) {
            Row(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(42.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onSeekBackward,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Replay10,
                        contentDescription = "Rewind ${seekIncrementSec}s",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.size(68.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(52.dp)
                    )
                }
                IconButton(
                    onClick = onSeekForward,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Forward10,
                        contentDescription = "Forward ${seekIncrementSec}s",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }
        }

        scrubPreview?.let { preview ->
            SeekPreviewCard(
                preview = preview,
                cardWidth = 148.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 92.dp)
            )
        }

        // Bottom Bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f)))
                )
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleTimeDisplay),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatCompactDuration(positionMs),
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (showRemainingTime) {
                        "-${formatCompactDuration((durationMs - positionMs).coerceAtLeast(0L))}"
                    } else {
                        formatCompactDuration(durationMs)
                    },
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            InteractiveSeekBar(
                positionMs = positionMs,
                durationMs = durationMs,
                thumbnailRetriever = thumbnailRetriever,
                onSeek = onSeek,
                onScrubStateChange = onScrubStateChange,
                onPreviewChange = { scrubPreview = it },
                compact = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(38.dp)) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    if (hasNextEpisode) {
                        IconButton(onClick = onPlayNext, modifier = Modifier.size(38.dp)) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "Next Episode",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LandscapeBottomAction(
                        icon = Icons.Default.AspectRatio,
                        label = resizeShortLabel,
                        onClick = onCycleResizeMode
                    )
                    LandscapeBottomAction(
                        icon = Icons.Default.Subtitles,
                        label = "Tracks",
                        onClick = onOpenLanguage
                    )
                    LandscapeBottomAction(
                        icon = Icons.Default.Speed,
                        label = speedLabel,
                        onClick = onOpenSpeed
                    )
                    resolutionBadge?.let { badge ->
                        Text(
                            text = badge,
                            color = PlayrText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onExitFullscreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FullscreenExit,
                            contentDescription = "Exit fullscreen",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LandscapeTopAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(20.dp))
        Text(label, color = Color.White.copy(alpha = 0.9f), fontSize = 10.sp)
    }
}

@Composable
private fun LandscapeBottomAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp))
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
internal fun PlayerHeroContent(
    title: LibraryTitle,
    currentVideo: VideoItem,
    metadata: TitleMetadata?,
    allLibraryTitles: List<LibraryTitle>,
    uiState: LibraryUiState,
    seasons: List<Int>,
    selectedSeason: Int,
    currentSeasonVideos: List<VideoItem>,
    episodeViewMode: EpisodeViewMode,
    isFavorite: Boolean,
    audioSummaryLabel: String,
    onOpenMoreDetails: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onOpenExternal: () -> Unit,
    onOpenMoreActions: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenSeasons: () -> Unit,
    onOpenAllEpisodes: () -> Unit,
    onToggleEpisodeViewMode: () -> Unit,
    onSelectVideo: (VideoItem) -> Unit,
    onSelectRelatedTitle: (LibraryTitle) -> Unit,
    modifier: Modifier = Modifier
) {
    val relatedTitles = remember(title.id, title.category, allLibraryTitles) {
        allLibraryTitles
            .filter { it.id != title.id }
            .sortedByDescending { if (it.category == title.category) 1 else 0 }
    }
    val relatedRows = remember(relatedTitles) { relatedTitles.chunked(3) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(io.github.abhijithreji.playr.ui.PlayrBg),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Title & Metadata block
        item(key = "hero_meta") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenMoreDetails),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = metadata?.title ?: title.displayTitle,
                        color = PlayrText,
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "More details",
                        tint = PlayrText,
                        modifier = Modifier.size(22.dp)
                    )
                }

                MetadataInlineRow(title = title, metadata = metadata)

                // Horizontal pill action row (without redundant tag button)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroActionPill(
                        icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        label = if (isFavorite) "Saved" else "Favorite",
                        tint = if (isFavorite) PlayrAccent else PlayrText,
                        onClick = onToggleFavorite
                    )
                    HeroActionPill(
                        icon = Icons.Default.Share,
                        label = "Share",
                        onClick = onShare
                    )
                    HeroActionPill(
                        icon = Icons.AutoMirrored.Filled.OpenInNew,
                        label = "External",
                        onClick = onOpenExternal
                    )
                    HeroActionPill(
                        icon = Icons.Default.MoreHoriz,
                        label = "More",
                        onClick = onOpenMoreActions
                    )
                }
            }
        }

        // Track/Language + Season dropdown + Episode strip / list toggle
        if (title.mediaType == MediaType.SERIES || currentSeasonVideos.size > 1) {
            item(key = "hero_episodes_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onOpenAudio),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Track: $audioSummaryLabel",
                                    color = PlayrText,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Choose audio or subtitle",
                                    tint = PlayrText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = currentVideo.displayEpisodeTitle,
                                color = PlayrMuted,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PlayrPanelAlt)
                                    .border(1.dp, PlayrLine, RoundedCornerShape(8.dp))
                                    .clickable(enabled = seasons.size > 1, onClick = onOpenSeasons)
                                    .padding(horizontal = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (selectedSeason == 0) "Videos" else "Season %02d".format(selectedSeason),
                                        color = PlayrText,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    if (seasons.size > 1) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = "Select season",
                                            tint = PlayrText,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PlayrPanelAlt)
                                    .border(1.dp, PlayrLine, RoundedCornerShape(8.dp))
                                    .clickable(onClick = onToggleEpisodeViewMode),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (episodeViewMode == EpisodeViewMode.GRID) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                                    contentDescription = if (episodeViewMode == EpisodeViewMode.GRID) "Show list" else "Show compact strip",
                                    tint = PlayrText,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    if (episodeViewMode == EpisodeViewMode.GRID) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(currentSeasonVideos, key = { _, v -> v.id }) { idx, ep ->
                                val epNum = ep.parsed.episode ?: (idx + 1)
                                val isCurrent = ep.id == currentVideo.id
                                val isFinished = remember(ep.id, uiState.progressMap) {
                                    uiState.getProgress(ep.id).isFinished
                                }
                                Box(
                                    modifier = Modifier
                                        .width(50.dp)
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isCurrent) PlayrAccent.copy(alpha = 0.22f) else PlayrPanelAlt)
                                        .clickable { onSelectVideo(ep) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "%02d".format(epNum),
                                        color = when {
                                            isCurrent -> PlayrAccent
                                            isFinished -> PlayrText.copy(alpha = 0.55f)
                                            else -> PlayrText
                                        },
                                        fontSize = 13.sp,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                    )
                                    if (isFinished && !isCurrent) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(PlayrAccent.copy(alpha = 0.7f))
                                        )
                                    }
                                }
                            }
                            item(key = "all_episodes_btn") {
                                Box(
                                    modifier = Modifier
                                        .width(50.dp)
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(PlayrPanelAlt)
                                        .clickable(onClick = onOpenAllEpisodes),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "All",
                                        color = PlayrText,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (episodeViewMode == EpisodeViewMode.LIST) {
                items(currentSeasonVideos, key = { "ep_list_${it.id}" }) { ep ->
                    val progress = remember(ep.id, uiState.progressMap) { uiState.getProgress(ep.id) }
                    CompactEpisodeListRow(
                        video = ep,
                        progress = progress,
                        isCurrent = ep.id == currentVideo.id,
                        onClick = { onSelectVideo(ep) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
            }
        } else {
            // Single movie track shortcut
            item(key = "movie_track") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAudio)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Track: $audioSummaryLabel",
                        color = PlayrText,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Choose audio or subtitle",
                        tint = PlayrText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // More from your library (3-column poster grid)
        if (relatedRows.isNotEmpty()) {
            item(key = "related_header") {
                Column(modifier = Modifier.padding(top = 18.dp, bottom = 10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(
                                text = "More from library",
                                color = PlayrText,
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(PlayrAccent)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(PlayrLine.copy(alpha = 0.6f))
                    )
                }
            }

            items(relatedRows, key = { row -> row.joinToString("_") { it.id } }) { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        val itemMeta = remember(item.id, uiState.metadataMap) { uiState.getMetadata(item.id) }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectRelatedTitle(item) },
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.68f)
                                    .clip(RoundedCornerShape(8.dp))
                            ) {
                                PosterArt(
                                    title = item,
                                    metadata = itemMeta,
                                    showTitle = false,
                                    showMeta = false,
                                    showProgress = false,
                                    showProgressBar = false,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color.Black.copy(alpha = 0.65f))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = item.category.label,
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                itemMeta?.rating?.let { rating ->
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color.Black.copy(alpha = 0.65f))
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "%.1f".format(rating),
                                            color = PlayrAccent,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Text(
                                text = itemMeta?.title ?: item.displayTitle,
                                color = PlayrText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroActionPill(
    icon: ImageVector,
    label: String,
    tint: Color = PlayrText,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(PlayrPanelAlt)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
        Text(
            text = label,
            color = tint,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
internal fun EdgeLevelControl(
    icon: @Composable () -> Unit,
    fraction: Float,
    onDragStep: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(34.dp)
            .height(126.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.Black.copy(alpha = 0.44f))
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    onDragStep(dragAmount)
                }
            }
            .clickable { onDragStep(-36f) }
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        icon()
        Box(
            modifier = Modifier
                .width(5.dp)
                .weight(1f)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(fraction.coerceIn(0f, 1f))
                    .background(PlayrAccent)
            )
        }
    }
}

@Composable
private fun SeekPreviewCard(
    preview: ScrubPreviewState,
    cardWidth: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
    ) {
        val density = LocalDensity.current
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val cardWidthPx = with(density) { cardWidth.toPx() }
        val targetCenterPx = preview.fraction.coerceIn(0f, 1f) * maxWidthPx
        val clampedStartPx = (targetCenterPx - cardWidthPx / 2f)
            .coerceIn(0f, (maxWidthPx - cardWidthPx).coerceAtLeast(0f))
        val clampedStartDp = with(density) { clampedStartPx.toDp() }

        Column(
            modifier = Modifier
                .offset(x = clampedStartDp)
                .width(cardWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (preview.bitmap != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black)
                        .border(1.5.dp, PlayrAccent.copy(alpha = 0.85f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = preview.bitmap.asImageBitmap(),
                        contentDescription = "Preview thumbnail",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.82f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = formatCompactDuration(preview.positionMs),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
internal fun InteractiveSeekBar(
    positionMs: Long,
    durationMs: Long,
    thumbnailRetriever: VideoThumbnailRetriever,
    onSeek: (Long) -> Unit,
    onScrubStateChange: (Boolean) -> Unit,
    onPreviewChange: (ScrubPreviewState?) -> Unit = {},
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var previewBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    val latestDurationMs by rememberUpdatedState(durationMs)
    val latestOnSeek by rememberUpdatedState(onSeek)
    val latestOnScrubStateChange by rememberUpdatedState(onScrubStateChange)

    val currentFraction = if (isDragging) {
        dragFraction
    } else {
        if (durationMs <= 0L) 0f else (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }

    val previewPositionMs = (currentFraction * durationMs).toLong().coerceIn(0L, durationMs)
    val previewBucket = (previewPositionMs / 500L)

    LaunchedEffect(isDragging, durationMs, currentFraction, previewPositionMs, previewBitmap) {
        if (isDragging && durationMs > 0L) {
            onPreviewChange(ScrubPreviewState(currentFraction, previewPositionMs, previewBitmap))
        } else {
            onPreviewChange(null)
        }
    }

    LaunchedEffect(isDragging, previewBucket, thumbnailRetriever) {
        if (isDragging && durationMs > 0L) {
            val bmp = thumbnailRetriever.getThumbnail(previewPositionMs)
            if (bmp != null) {
                previewBitmap = bmp
            }
        } else {
            previewBitmap = null
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(if (compact) 26.dp else 44.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val totalWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val touchXPx = currentFraction * totalWidthPx
        val knobSize = if (isDragging) 14.dp else if (compact) 11.dp else 13.dp
        val knobOffsetDp = with(LocalDensity.current) {
            (touchXPx - knobSize.toPx() / 2f).coerceIn(0f, (totalWidthPx - knobSize.toPx()).coerceAtLeast(0f)).toDp()
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 26.dp else 32.dp)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        var frac = (down.position.x / width).coerceIn(0f, 1f)
                        isDragging = true
                        dragFraction = frac
                        latestOnScrubStateChange(true)
                        val pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) break
                            frac = (change.position.x / width).coerceIn(0f, 1f)
                            dragFraction = frac
                            change.consume()
                        }
                        val dur = latestDurationMs
                        if (dur > 0L) {
                            latestOnSeek((frac * dur).toLong().coerceIn(0L, dur))
                        }
                        isDragging = false
                        latestOnScrubStateChange(false)
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isDragging) 4.5.dp else 3.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.28f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(currentFraction.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                listOf(PlayrAccentSoft, PlayrAccent)
                            )
                        )
                )
            }
            Box(
                modifier = Modifier
                    .offset(x = knobOffsetDp)
                    .size(knobSize)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}
