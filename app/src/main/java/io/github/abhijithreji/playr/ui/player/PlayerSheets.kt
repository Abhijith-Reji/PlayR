package io.github.abhijithreji.playr.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalMovies
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.abhijithreji.playr.data.CastMember
import io.github.abhijithreji.playr.data.LibraryTitle
import io.github.abhijithreji.playr.data.MediaType
import io.github.abhijithreji.playr.data.PreferenceStore
import io.github.abhijithreji.playr.data.TitleMetadata
import io.github.abhijithreji.playr.data.VideoItem
import io.github.abhijithreji.playr.data.WatchProgress
import io.github.abhijithreji.playr.ui.AsyncCachedImage
import io.github.abhijithreji.playr.ui.AsyncVideoThumbnail
import io.github.abhijithreji.playr.ui.FileInfoTags
import io.github.abhijithreji.playr.ui.PlayrAccent
import io.github.abhijithreji.playr.ui.PlayrLine
import io.github.abhijithreji.playr.ui.PlayrMuted
import io.github.abhijithreji.playr.ui.PlayrPanel
import io.github.abhijithreji.playr.ui.PlayrPanelAlt
import io.github.abhijithreji.playr.ui.PlayrText
import io.github.abhijithreji.playr.ui.PosterArt
import io.github.abhijithreji.playr.ui.yearGuess
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun EpisodesGridSheet(
    seasons: List<Int>,
    selectedSeason: Int,
    videos: List<VideoItem>,
    currentVideoId: String,
    viewMode: EpisodeViewMode,
    preferenceStore: PreferenceStore,
    progressVersion: Int,
    onToggleViewMode: () -> Unit,
    onOpenSeasons: () -> Unit,
    onSelectVideo: (VideoItem) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PlayrPanel)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(PlayrPanelAlt)
                        .border(1.dp, PlayrLine, RoundedCornerShape(8.dp))
                        .clickable(enabled = seasons.size > 1, onClick = onOpenSeasons)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (selectedSeason == 0) "Videos" else "Season %02d".format(selectedSeason),
                            color = PlayrText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium
                        )
                        if (seasons.size > 1) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Select season",
                                tint = PlayrText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(PlayrPanelAlt)
                        .border(1.dp, PlayrLine, RoundedCornerShape(8.dp))
                        .clickable(onClick = onToggleViewMode),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (viewMode == EpisodeViewMode.GRID) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                        contentDescription = if (viewMode == EpisodeViewMode.GRID) "List view" else "Grid view",
                        tint = PlayrText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = PlayrMuted, modifier = Modifier.size(20.dp))
            }
        }

        if (viewMode == EpisodeViewMode.GRID) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(6),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(videos, key = { _, it -> it.id }) { idx, video ->
                    val epNum = video.parsed.episode ?: (idx + 1)
                    val isCurrent = video.id == currentVideoId
                    val isFinished = androidx.compose.runtime.remember(video.id, progressVersion) {
                        preferenceStore.getProgress(video.id).isFinished
                    }
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                when {
                                    isCurrent -> PlayrAccent.copy(alpha = 0.22f)
                                    else -> PlayrPanelAlt
                                }
                            )
                            .clickable {
                                onSelectVideo(video)
                                onClose()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "%02d".format(epNum),
                            color = when {
                                isCurrent -> PlayrAccent
                                isFinished -> PlayrText.copy(alpha = 0.55f)
                                else -> PlayrText
                            },
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.sp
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
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(videos, key = { it.id }) { video ->
                    val isCurrent = video.id == currentVideoId
                    val progress = androidx.compose.runtime.remember(video.id, progressVersion) {
                        preferenceStore.getProgress(video.id)
                    }
                    CompactEpisodeListRow(
                        video = video,
                        progress = progress,
                        isCurrent = isCurrent,
                        onClick = {
                            onSelectVideo(video)
                            onClose()
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun CompactEpisodeListRow(
    video: VideoItem,
    progress: WatchProgress,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isCurrent) PlayrAccent.copy(alpha = 0.14f) else PlayrPanelAlt.copy(alpha = 0.65f))
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 104.dp, height = 58.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(PlayrPanel),
            contentAlignment = Alignment.Center
        ) {
            AsyncVideoThumbnail(video = video, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
            )
            Text(
                text = video.parsed.episode?.let { "E%02d".format(it) } ?: "VID",
                color = if (isCurrent) PlayrAccent else Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge
            )
            if (progress.isFinished) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Watched",
                    tint = PlayrAccent,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(15.dp)
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = video.displayEpisodeTitle,
                color = if (isCurrent) PlayrAccent else PlayrText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val status = when {
                isCurrent -> "Playing"
                progress.isFinished -> "Finished"
                progress.isInProgress -> "${(progress.fraction * 100f).roundToInt()}% watched"
                else -> video.episodeLabel
            }
            Text(
                text = status,
                color = PlayrMuted,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
            )
            FileInfoTags(video = video, progress = progress)
            if (progress.isInProgress) {
                LinearProgressIndicator(
                    progress = { progress.fraction },
                    color = PlayrAccent,
                    trackColor = PlayrLine,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                )
            }
        }
        Icon(
            imageVector = Icons.Default.PlayArrow,
            contentDescription = "Play",
            tint = if (isCurrent) PlayrAccent else PlayrMuted,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
internal fun SeasonsPickerSheet(
    seasons: List<Int>,
    selectedSeason: Int,
    onSelectSeason: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PlayrPanel)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (seasons.size == 1) "1 season" else "${seasons.size} seasons",
                color = PlayrText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = PlayrMuted)
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(seasons) { season ->
                val isSelected = season == selectedSeason
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) PlayrAccent.copy(alpha = 0.2f) else PlayrPanelAlt)
                        .clickable { onSelectSeason(season) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (season == 0) "Videos" else "Season %02d".format(season),
                        color = if (isSelected) PlayrAccent else PlayrText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
internal fun MoreDetailsSheet(
    title: LibraryTitle,
    metadata: TitleMetadata?,
    onZoomPoster: (String?) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PlayrPanel)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "More details",
                color = PlayrText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = PlayrMuted)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .width(78.dp)
                    .aspectRatio(0.68f)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onZoomPoster(metadata?.posterUrl ?: metadata?.backdropUrl) }
            ) {
                PosterArt(
                    title = title,
                    metadata = metadata,
                    showTitle = false,
                    showMeta = false,
                    showProgress = false,
                    showProgressBar = false,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ZoomIn,
                        contentDescription = "View poster",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = metadata?.title ?: title.displayTitle,
                    color = PlayrText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                MetadataInlineRow(title = title, metadata = metadata)
                val extraFacts = buildList {
                    metadata?.runtimeMinutes?.let {
                        val h = it / 60
                        val m = it % 60
                        add(if (h > 0) "${h}h ${m}m" else "${m}m")
                    }
                    metadata?.status?.let { add(it) }
                    metadata?.originalLanguage?.let { code ->
                        val langName = Locale.forLanguageTag(code).displayLanguage.takeIf { it.isNotBlank() } ?: code.uppercase()
                        add(langName)
                    }
                }
                if (extraFacts.isNotEmpty()) {
                    Text(
                        text = extraFacts.joinToString("  |  "),
                        color = PlayrMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Info",
                color = PlayrText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            metadata?.tagline?.takeIf { it.isNotBlank() }?.let { tagline ->
                Text(
                    text = "\"$tagline\"",
                    color = PlayrAccent.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic
                )
            }
            Text(
                text = metadata?.overview?.takeIf { it.isNotBlank() }
                    ?: "Local offline title stored in ${title.folderPathLabel}. Add TMDB credentials in local.properties or use manual TMDB search to fetch synopsis, ratings, country, and cast.",
                color = PlayrText.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = 20.sp
            )
        }

        val cast = metadata?.cast.orEmpty()
        if (cast.isNotEmpty()) {
            Spacer(Modifier.height(22.dp))
            Text(
                text = "Starring (${cast.size})",
                color = PlayrText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(cast) { member ->
                    CastMemberCard(member = member)
                }
            }
        }

        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun CastMemberCard(member: CastMember) {
    Column(
        modifier = Modifier.width(86.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .width(86.dp)
                .height(110.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(PlayrPanelAlt),
            contentAlignment = Alignment.Center
        ) {
            if (!member.profileUrl.isNullOrBlank()) {
                AsyncCachedImage(
                    imageUrl = member.profileUrl,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = PlayrMuted.copy(alpha = 0.55f),
                    modifier = Modifier.size(44.dp)
                )
            }
        }
        Text(
            text = member.name,
            color = PlayrText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = member.role,
            color = PlayrMuted,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
internal fun MetadataInlineRow(
    title: LibraryTitle,
    metadata: TitleMetadata?,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (title.mediaType == MediaType.SERIES) Icons.Default.Tv else Icons.Default.LocalMovies,
            contentDescription = null,
            tint = PlayrMuted,
            modifier = Modifier.size(14.dp)
        )
        metadata?.rating?.let { rating ->
            Text("|", color = PlayrLine, fontSize = 11.sp)
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = PlayrAccent,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "%.1f".format(rating),
                color = PlayrAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        val items = buildList {
            add(metadata?.year ?: title.yearGuess())
            metadata?.originCountry?.let { add(it) }
            metadata?.genres?.firstOrNull()?.let { add(it) } ?: add(title.category.label)
            if (title.mediaType == MediaType.SERIES) {
                val seasonCount = metadata?.seasonCount
                    ?: title.videos.mapNotNull { it.parsed.season }.distinct().size.takeIf { it > 0 }
                    ?: 1
                add(if (seasonCount == 1) "1 season" else "$seasonCount seasons")
            }
        }
        items.forEach { text ->
            Text("|", color = PlayrLine, fontSize = 11.sp)
            Text(
                text = text,
                color = PlayrMuted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
