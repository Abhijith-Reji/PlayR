package com.playr.com.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FilenameParserTest {
    @Test
    fun parsesSceneStyleEpisodeWithSpaces() {
        val parsed = FilenameParser.parse(
            folderName = "Breaking Bad",
            fileName = "Breaking Bad S05E01 Live Free or Die (1080p x265 10bit Joy).mkv"
        )

        assertEquals("Breaking Bad", parsed.title)
        assertEquals(5, parsed.season)
        assertEquals(1, parsed.episode)
        assertEquals("Live Free or Die", parsed.episodeTitle)
    }

    @Test
    fun parsesSceneStyleEpisodeWithDots() {
        val parsed = FilenameParser.parse(
            folderName = "Muthassi",
            fileName = "Muthassi.S01E06.A.Mothers.Choice.2160p.ZEE5.WEB-DL.DDP5.1.H..mkv"
        )

        assertEquals("Muthassi", parsed.title)
        assertEquals(1, parsed.season)
        assertEquals(6, parsed.episode)
        assertEquals("A Mothers Choice", parsed.episodeTitle)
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
