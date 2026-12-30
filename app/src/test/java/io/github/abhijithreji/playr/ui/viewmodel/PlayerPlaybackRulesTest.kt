package io.github.abhijithreji.playr.ui.viewmodel

import io.github.abhijithreji.playr.data.WatchProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerPlaybackRulesTest {
    @Test
    fun initialStartPositionRestartsFinishedVideosAtZero() {
        val finished = WatchProgress(positionMs = 590_000L, durationMs = 600_000L, updatedAtMs = 1_000L)
        val inProgress = WatchProgress(positionMs = 120_000L, durationMs = 600_000L, updatedAtMs = 1_000L)
        val negative = WatchProgress(positionMs = -500L, durationMs = 600_000L, updatedAtMs = 1_000L)

        assertEquals(0L, PlayerPlaybackRules.initialStartPositionMs(finished))
        assertEquals(120_000L, PlayerPlaybackRules.initialStartPositionMs(inProgress))
        assertEquals(0L, PlayerPlaybackRules.initialStartPositionMs(negative))
    }

    @Test
    fun shouldSaveProgressOnExitGuardsAllUnsafeCases() {
        // Normal playback progressed -> save
        assertTrue(
            PlayerPlaybackRules.shouldSaveProgressOnExit(
                isSwitchingDecoder = false,
                hasError = false,
                finalDurationMs = 600_000L,
                hasPlaybackProgressed = true,
                initialProgressWasFinished = false,
                currentPositionMs = 45_000L
            )
        )

        // Switching decoder / adding subtitle -> skip
        assertFalse(
            PlayerPlaybackRules.shouldSaveProgressOnExit(
                isSwitchingDecoder = true,
                hasError = false,
                finalDurationMs = 600_000L,
                hasPlaybackProgressed = true,
                initialProgressWasFinished = false,
                currentPositionMs = 0L
            )
        )

        // Error state -> skip
        assertFalse(
            PlayerPlaybackRules.shouldSaveProgressOnExit(
                isSwitchingDecoder = false,
                hasError = true,
                finalDurationMs = 600_000L,
                hasPlaybackProgressed = true,
                initialProgressWasFinished = false,
                currentPositionMs = 15_000L
            )
        )

        // Opened paused without playing/seeking -> skip
        assertFalse(
            PlayerPlaybackRules.shouldSaveProgressOnExit(
                isSwitchingDecoder = false,
                hasError = false,
                finalDurationMs = 600_000L,
                hasPlaybackProgressed = false,
                initialProgressWasFinished = true,
                currentPositionMs = 0L
            )
        )

        // Previously finished video still at 0L -> never wipe Finished status
        assertFalse(
            PlayerPlaybackRules.shouldSaveProgressOnExit(
                isSwitchingDecoder = false,
                hasError = false,
                finalDurationMs = 600_000L,
                hasPlaybackProgressed = true,
                initialProgressWasFinished = true,
                currentPositionMs = 0L
            )
        )
    }

    @Test
    fun formatLandscapeHeaderTitleHandlesMoviesAndEpisodes() {
        assertEquals(
            "Cedar Valley S02 E05 · Quiet Harbor",
            PlayerPlaybackRules.formatLandscapeHeaderTitle("Cedar Valley", 2, 5, "Quiet Harbor")
        )
        assertEquals(
            "Cedar Valley S02 E05",
            PlayerPlaybackRules.formatLandscapeHeaderTitle("Cedar Valley", 2, 5, null)
        )
        assertEquals(
            "The Example Movie",
            PlayerPlaybackRules.formatLandscapeHeaderTitle("The Example Movie", null, null, null)
        )
    }
}
