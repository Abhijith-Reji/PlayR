package com.playr.com

import androidx.media3.common.MimeTypes
import com.playr.com.data.TmdbClient
import com.playr.com.ui.player.resolveSubtitleMimeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase2FixesTest {
    @Test
    fun resolvesVttAndSrtAndAssSubtitleMimeTypes() {
        assertEquals(MimeTypes.TEXT_VTT, resolveSubtitleMimeType(null, "captions.vtt"))
        assertEquals(MimeTypes.TEXT_VTT, resolveSubtitleMimeType("text/vtt", "captions"))
        assertEquals(MimeTypes.APPLICATION_SUBRIP, resolveSubtitleMimeType(null, "movie.srt"))
        assertEquals(MimeTypes.APPLICATION_SUBRIP, resolveSubtitleMimeType("application/x-subrip", "subs"))
        assertEquals(MimeTypes.TEXT_SSA, resolveSubtitleMimeType(null, "anime.ass"))
        assertEquals(MimeTypes.TEXT_SSA, resolveSubtitleMimeType(null, "anime.ssa"))
        assertEquals(MimeTypes.APPLICATION_SUBRIP, resolveSubtitleMimeType(null, "unknown.txt"))
    }

    @Test
    fun tmdbAuthAllowsEitherApiKeyOrReadAccessToken() {
        assertFalse(TmdbClient.hasTmdbAuth("", ""))
        assertFalse(TmdbClient.hasTmdbAuth("   ", "   "))
        assertTrue(TmdbClient.hasTmdbAuth("key-only", ""))
        assertTrue(TmdbClient.hasTmdbAuth("", "bearer-token"))
        assertTrue(TmdbClient.hasTmdbAuth("key", "bearer-token"))
    }

    @Test
    fun buildSearchUrlOmitsApiKeyForBearerOnlyAndEncodesQuery() {
        val bearerOnly = TmdbClient.buildSearchUrl(
            endpoint = "search/multi",
            queryText = "The Matrix & Friends",
            page = 2,
            apiKey = ""
        )
        assertNull(bearerOnly.queryParameter("api_key"))
        assertEquals("The Matrix & Friends", bearerOnly.queryParameter("query"))
        assertEquals("2", bearerOnly.queryParameter("page"))
        assertEquals("false", bearerOnly.queryParameter("include_adult"))

        val withKey = TmdbClient.buildSearchUrl(
            endpoint = "search/movie",
            queryText = "Sample",
            apiKey = "test-key"
        )
        assertEquals("test-key", withKey.queryParameter("api_key"))
        assertNull(withKey.queryParameter("page"))
    }
}
