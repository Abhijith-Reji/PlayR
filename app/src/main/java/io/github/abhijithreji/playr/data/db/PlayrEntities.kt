package io.github.abhijithreji.playr.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import io.github.abhijithreji.playr.data.CastMember
import io.github.abhijithreji.playr.data.LibraryCategory
import io.github.abhijithreji.playr.data.TitleMetadata
import io.github.abhijithreji.playr.data.WatchProgress
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "title_overrides")
data class TitleOverrideEntity(
    @PrimaryKey val titleId: String,
    val customTitle: String? = null,
    val categoryName: String? = null,
    val categoryLabel: String? = null,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false
) {
    val category: LibraryCategory?
        get() = LibraryCategory.fromStored(categoryName)
}

@Entity(tableName = "watch_progress")
data class WatchProgressEntity(
    @PrimaryKey val videoId: String,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

@Entity(tableName = "title_metadata")
data class TitleMetadataEntity(
    @PrimaryKey val titleId: String,
    val title: String,
    val overview: String,
    val year: String? = null,
    val rating: Double? = null,
    val genresJson: String = "[]",
    val posterUrl: String? = null,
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
    val castJson: String = "[]"
)

fun WatchProgressEntity.toDomain(): WatchProgress =
    WatchProgress(
        positionMs = positionMs,
        durationMs = durationMs,
        updatedAtMs = updatedAtMs
    )

fun WatchProgress.toEntity(videoId: String): WatchProgressEntity =
    WatchProgressEntity(
        videoId = videoId,
        positionMs = positionMs.coerceAtLeast(0L),
        durationMs = durationMs.coerceAtLeast(0L),
        updatedAtMs = updatedAtMs
    )

fun TitleMetadataEntity.toDomain(): TitleMetadata {
    val genres = runCatching {
        val arr = JSONArray(genresJson)
        (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
    }.getOrDefault(emptyList())

    val cast = runCatching {
        val arr = JSONArray(castJson)
        (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val name = obj.optString("name").takeIf(String::isNotBlank) ?: return@mapNotNull null
            CastMember(
                name = name,
                role = obj.optString("role").ifBlank { "Cast" },
                profileUrl = obj.optString("profileUrl").takeIf(String::isNotBlank)
            )
        }
    }.getOrDefault(emptyList())

    return TitleMetadata(
        title = title,
        overview = overview,
        year = year,
        rating = rating?.takeIf { it > 0.0 },
        genres = genres,
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        fetchedAtMs = fetchedAtMs,
        tmdbId = tmdbId?.takeIf { it > 0 },
        mediaType = mediaType,
        originCountry = originCountry,
        runtimeMinutes = runtimeMinutes?.takeIf { it > 0 },
        seasonCount = seasonCount?.takeIf { it > 0 },
        episodeCount = episodeCount?.takeIf { it > 0 },
        tagline = tagline,
        status = status,
        originalLanguage = originalLanguage,
        cast = cast
    )
}

fun TitleMetadata.toEntity(titleId: String): TitleMetadataEntity {
    val castArr = JSONArray().apply {
        cast.forEach { member ->
            put(
                JSONObject()
                    .put("name", member.name)
                    .put("role", member.role)
                    .put("profileUrl", member.profileUrl.orEmpty())
            )
        }
    }
    return TitleMetadataEntity(
        titleId = titleId,
        title = title,
        overview = overview,
        year = year,
        rating = rating,
        genresJson = JSONArray(genres).toString(),
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        fetchedAtMs = fetchedAtMs,
        tmdbId = tmdbId,
        mediaType = mediaType,
        originCountry = originCountry,
        runtimeMinutes = runtimeMinutes,
        seasonCount = seasonCount,
        episodeCount = episodeCount,
        tagline = tagline,
        status = status,
        originalLanguage = originalLanguage,
        castJson = castArr.toString()
    )
}
