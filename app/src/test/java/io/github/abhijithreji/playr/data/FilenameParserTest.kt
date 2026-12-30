package io.github.abhijithreji.playr.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FilenameParserTest {
    @Test
    fun parsesSceneStyleEpisodeWithSpaces() {
        val parsed = FilenameParser.parse(
            folderName = "Harbor Lights",
            fileName = "Harbor Lights S05E01 Signal at Dawn (1080p x265 10bit Sample).mkv"
        )

        assertEquals("Harbor Lights", parsed.title)
        assertEquals(5, parsed.season)
        assertEquals(1, parsed.episode)
        assertEquals("Signal at Dawn", parsed.episodeTitle)
    }

    @Test
    fun parsesSceneStyleEpisodeWithDots() {
        val parsed = FilenameParser.parse(
            folderName = "Cedar Valley",
            fileName = "Cedar.Valley.S01E06.A.Quiet.Choice.2160p.STREAM.WEB-DL.DDP5.1.H..mkv"
        )

        assertEquals("Cedar Valley", parsed.title)
        assertEquals(1, parsed.season)
        assertEquals(6, parsed.episode)
        assertEquals("A Quiet Choice", parsed.episodeTitle)
    }

    @Test
    fun fallsBackToFolderNameForMovie() {
        val parsed = FilenameParser.parse(
            folderName = "The Example Movie",
            fileName = "The.Example.Movie.2024.1080p.WEB-DL.x265.mkv"
        )

        assertEquals("The Example Movie", parsed.title)
        assertNull(parsed.season)
        assertNull(parsed.episode)
        assertNull(parsed.episodeTitle)
    }
}
