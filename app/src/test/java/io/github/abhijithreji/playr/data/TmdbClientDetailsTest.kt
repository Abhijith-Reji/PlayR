package io.github.abhijithreji.playr.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TmdbClientDetailsTest {
    private val client = TmdbClient()

    @Test
    fun buildDetailsUrlAppendsCreditsAndOptionalApiKey() {
        val bearerOnly = TmdbClient.buildDetailsUrl(mediaType = "tv", tmdbId = 42, apiKey = "")
        assertEquals("credits", bearerOnly.queryParameter("append_to_response"))
        assertNull(bearerOnly.queryParameter("api_key"))
        assertTrue(bearerOnly.encodedPath.endsWith("/tv/42"))

        val withKey = TmdbClient.buildDetailsUrl(mediaType = "movie", tmdbId = 99, apiKey = "k123")
        assertEquals("k123", withKey.queryParameter("api_key"))
        assertTrue(withKey.encodedPath.endsWith("/movie/99"))
    }

    @Test
    fun parseDetailsJsonPopulatesCountryRuntimeTaglineAndCredits() {
        val base = TitleMetadata(
            title = "Harbor Lights",
            overview = "Short overview",
            year = "2024",
            rating = 8.1,
            genres = listOf("Drama"),
            posterUrl = "https://image.tmdb.org/t/p/w500/p.jpg",
            tmdbId = 101,
            mediaType = "movie"
        )
        val detailsJson = JSONObject(
            """
            {
              "overview": "Expanded overview text.",
              "tagline": "Follow the beacon.",
              "status": "Released",
              "runtime": 124,
              "original_language": "en",
              "production_countries": [{"name": "Japan"}],
              "genres": [{"name": "Drama"}, {"name": "Mystery"}],
              "credits": {
                "cast": [
                  {"name": "Aoi Sato", "character": "Elena", "profile_path": "/aoi.jpg"},
                  {"name": "Aoi Sato", "character": "Elena", "profile_path": "/aoi.jpg"}
                ],
                "crew": [
                  {"name": "Kenji Mori", "job": "Director", "profile_path": "/dir.jpg"},
                  {"name": "Mina Park", "job": "Writer", "profile_path": null}
                ]
              }
            }
            """.trimIndent()
        )

        val enriched = client.parseDetailsJson(detailsJson, base)

        assertEquals("Expanded overview text.", enriched.overview)
        assertEquals("Follow the beacon.", enriched.tagline)
        assertEquals("Released", enriched.status)
        assertEquals(124, enriched.runtimeMinutes)
        assertEquals("Japan", enriched.originCountry)
        assertEquals(listOf("Drama", "Mystery"), enriched.genres)
        // Director + 1 deduped cast + Writer = 3
        assertEquals(3, enriched.cast.size)
        assertEquals("Director", enriched.cast[0].role)
        assertEquals("Elena", enriched.cast[1].role)
        assertEquals("https://image.tmdb.org/t/p/w185/aoi.jpg", enriched.cast[1].profileUrl)
        assertEquals("Writer", enriched.cast[2].role)
        assertNull(enriched.cast[2].profileUrl)
    }

    @Test
    fun parseDetailsJsonHandlesTvSeasonsAndOriginCountryCode() {
        val base = TitleMetadata(
            title = "Cedar Valley",
            overview = "",
            year = "2023",
            rating = 7.9,
            genres = emptyList(),
            posterUrl = null,
            tmdbId = 202,
            mediaType = "tv"
        )
        val tvJson = JSONObject(
            """
            {
              "origin_country": ["IN"],
              "number_of_seasons": 3,
              "number_of_episodes": 24,
              "episode_run_time": [42]
            }
            """.trimIndent()
        )

        val enriched = client.parseDetailsJson(tvJson, base)
        assertEquals("India", enriched.originCountry)
        assertEquals(3, enriched.seasonCount)
        assertEquals(24, enriched.episodeCount)
        assertEquals(42, enriched.runtimeMinutes)
    }
}
