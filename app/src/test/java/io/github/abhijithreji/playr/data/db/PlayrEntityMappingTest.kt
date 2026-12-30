package io.github.abhijithreji.playr.data.db

import io.github.abhijithreji.playr.data.CastMember
import io.github.abhijithreji.playr.data.TitleMetadata
import io.github.abhijithreji.playr.data.WatchProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PlayrEntityMappingTest {
    @Test
    fun metadataEntityRoundTripsAllExpandedFields() {
        val original = TitleMetadata(
            title = "Sample Title",
            overview = "Overview text",
            year = "2025",
            rating = 8.4,
            genres = listOf("Sci-Fi", "Drama"),
            posterUrl = "https://example.com/poster.jpg",
            backdropUrl = "https://example.com/backdrop.jpg",
            fetchedAtMs = 123_456L,
            tmdbId = 777,
            mediaType = "tv",
            originCountry = "Japan",
            runtimeMinutes = 24,
            seasonCount = 2,
            episodeCount = 24,
            tagline = "Beyond the horizon.",
            status = "Returning Series",
            originalLanguage = "ja",
            cast = listOf(
                CastMember("Director One", "Director", "https://example.com/d.jpg"),
                CastMember("Actor Two", "Lead", null)
            )
        )

        val restored = original.toEntity("title-1").toDomain()
        assertEquals(original, restored)
    }

    @Test
    fun malformedJsonInMetadataEntityFallsBackSafely() {
        val broken = TitleMetadataEntity(
            titleId = "broken",
            title = "Broken Meta",
            overview = "OK",
            genresJson = "{not-valid-json",
            castJson = "corrupt"
        )

        val domain = broken.toDomain()
        assertEquals("Broken Meta", domain.title)
        assertTrue(domain.genres.isEmpty())
        assertTrue(domain.cast.isEmpty())
    }

    @Test
    fun watchProgressEntityClampsNegativeValues() {
        val entity = WatchProgress(positionMs = -10L, durationMs = -20L, updatedAtMs = 500L).toEntity("vid-1")
        assertEquals(0L, entity.positionMs)
        assertEquals(0L, entity.durationMs)
        assertEquals(500L, entity.updatedAtMs)
    }
}
