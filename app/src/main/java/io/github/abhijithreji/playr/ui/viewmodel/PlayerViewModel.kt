package io.github.abhijithreji.playr.ui.viewmodel

import androidx.lifecycle.ViewModel
import io.github.abhijithreji.playr.data.WatchProgress

/**
 * Pure, unit-testable playback decision helpers for PlayerScreen.
 */
object PlayerPlaybackRules {
    fun initialStartPositionMs(initialProgress: WatchProgress): Long =
        if (initialProgress.isFinished) 0L else initialProgress.positionMs.coerceAtLeast(0L)

    fun shouldSaveProgressOnExit(
        isSwitchingDecoder: Boolean,
        hasError: Boolean,
        finalDurationMs: Long,
        hasPlaybackProgressed: Boolean,
        initialProgressWasFinished: Boolean,
        currentPositionMs: Long
    ): Boolean = !isSwitchingDecoder &&
        !hasError &&
        finalDurationMs > 0L &&
        hasPlaybackProgressed &&
        !(initialProgressWasFinished && currentPositionMs == 0L)

    fun formatLandscapeHeaderTitle(
        baseTitle: String,
        season: Int?,
        episode: Int?,
        episodeTitle: String?
    ): String {
        val se = if (season != null && episode != null) {
            "S%02d E%02d".format(season, episode)
        } else null
        val epName = episodeTitle?.takeIf { it.isNotBlank() }
        return listOfNotNull(
            listOfNotNull(baseTitle, se).joinToString(" "),
            epName
        ).joinToString(" · ")
    }
}

class PlayerViewModel : ViewModel() {
    fun computeStartPosition(initialProgress: WatchProgress): Long =
        PlayerPlaybackRules.initialStartPositionMs(initialProgress)

    fun shouldSaveOnExit(
        isSwitchingDecoder: Boolean,
        hasError: Boolean,
        finalDurationMs: Long,
        hasPlaybackProgressed: Boolean,
        initialProgressWasFinished: Boolean,
        currentPositionMs: Long
    ): Boolean = PlayerPlaybackRules.shouldSaveProgressOnExit(
        isSwitchingDecoder = isSwitchingDecoder,
        hasError = hasError,
        finalDurationMs = finalDurationMs,
        hasPlaybackProgressed = hasPlaybackProgressed,
        initialProgressWasFinished = initialProgressWasFinished,
        currentPositionMs = currentPositionMs
    )
}
