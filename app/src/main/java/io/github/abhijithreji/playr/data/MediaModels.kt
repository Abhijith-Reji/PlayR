package io.github.abhijithreji.playr.data

import android.net.Uri
import android.graphics.drawable.Drawable

enum class MediaType(val label: String) {
    MOVIE("Movie"),
    SERIES("Series")
}

enum class LibraryCategory(val label: String) {
    MOVIE("Movie"),
    SERIES("Series"),
    KDRAMA("Kdrama"),
    ANIME("Anime"),
    OTHER("Other");

    companion object {
        fun fromStored(value: String?): LibraryCategory? =
            entries.firstOrNull { it.name == value }
    }
}

enum class LibraryFilter(val label: String) {
    ALL("All"),
    MOVIES("Movies"),
    SERIES("Series"),
    KDRAMA("Kdrama"),
    ANIME("Anime"),
    OTHER("Other")
}

enum class LibrarySort(val label: String) {
    NAME("Name"),
    RECENTLY_ADDED("Recently added"),
    RECENTLY_WATCHED("Recently watched")
}

enum class PlaybackMethod(val label: String) {
    BUILT_IN("Built-in player"),
    ALWAYS_ASK("Always ask"),
    SPECIFIC_APP("A specific installed app");

    companion object {
        fun fromStored(value: String?): PlaybackMethod =
            entries.firstOrNull { it.name == value } ?: BUILT_IN
    }
}

data class ExternalVideoApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: Drawable?
)

data class CastMember(
    val name: String,
    val role: String,
    val profileUrl: String? = null
)

data class TitleMetadata(
    val title: String,
    val overview: String,
    val year: String?,
    val rating: Double?,
    val genres: List<String>,
    val posterUrl: String?,
    val backdropUrl: String? = null,
    val fetchedAtMs: Long = System.currentTimeMillis(),
    val tmdbId: Int? = null,
    val mediaType: String? = null,
    val originCountry: String? = null,
    val runtimeMinutes: Int? = null,
    val seasonCount: Int? = null,
    val episodeCount: Int? = null,
    val tagline: String? = null,
    val status: String? = null,
    val originalLanguage: String? = null,
    val cast: List<CastMember> = emptyList()
)

data class ParsedFilename(
    val title: String,
    val year: Int? = null,
    val season: Int? = null,
    val episode: Int? = null,
    val episodeTitle: String? = null
)

data class VideoItem(
    val id: String,
    val uri: Uri,
    val displayName: String,
    val parsed: ParsedFilename,
    val sizeBytes: Long? = null,
    val lastModifiedMs: Long? = null
) {
    val episodeLabel: String
        get() = when {
            parsed.season != null && parsed.episode != null -> {
                "S%02dE%02d".format(parsed.season, parsed.episode)
            }
            else -> "Video"
        }

    val displayEpisodeTitle: String
        get() = parsed.episodeTitle?.takeIf { it.isNotBlank() } ?: displayName.substringBeforeLast('.')
}

data class LibraryTitle(
    val id: String,
    val displayTitle: String,
    val mediaType: MediaType,
    val category: LibraryCategory,
    val videos: List<VideoItem>,
    val addedAtMs: Long? = null,
    val sourceUri: Uri
) {
    val subline: String
        get() = when (mediaType) {
            MediaType.MOVIE -> "Movie"
            MediaType.SERIES -> {
                val seasons = videos.mapNotNull { it.parsed.season }.distinct().size
                val episodeText = if (videos.size == 1) "1 episode" else "${videos.size} episodes"
                if (seasons > 1) "$seasons seasons - $episodeText" else "Season ${videos.firstOrNull()?.parsed?.season ?: 1} - $episodeText"
            }
        }

    val folderPathLabel: String
        get() = sourceUri.lastPathSegment?.substringAfter(':')?.let { "/$it/" } ?: sourceUri.toString()

    val autoCategoryLabel: String
        get() = "${category.label} - auto-detected"
}

data class WatchProgress(
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val updatedAtMs: Long = 0L
) {
    val isStarted: Boolean
        get() = positionMs > 15_000L

    val isFinished: Boolean
        get() = durationMs > 0L && positionMs >= durationMs - 30_000L

    val isInProgress: Boolean
        get() = isStarted && !isFinished

    val fraction: Float
        get() = if (durationMs <= 0L) 0f else (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
}
