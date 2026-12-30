@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package io.github.abhijithreji.playr.ui

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.os.Build
import android.util.Rational
import android.view.LayoutInflater
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.ContentDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.PlayerView
import io.github.abhijithreji.playr.R
import io.github.abhijithreji.playr.data.LibraryCategory
import io.github.abhijithreji.playr.data.LibraryTitle
import io.github.abhijithreji.playr.ui.viewmodel.LibraryUiState
import io.github.abhijithreji.playr.ui.viewmodel.PlayerPlaybackRules
import io.github.abhijithreji.playr.data.TitleMetadata
import io.github.abhijithreji.playr.data.VideoItem
import io.github.abhijithreji.playr.data.WatchProgress
import io.github.abhijithreji.playr.playback.VideoFrameCache
import io.github.abhijithreji.playr.playback.VideoThumbnailRetriever
import io.github.abhijithreji.playr.ui.player.AudioAndSubtitleDialog
import io.github.abhijithreji.playr.ui.player.DragDirection
import io.github.abhijithreji.playr.ui.player.EdgeLevelControl
import io.github.abhijithreji.playr.ui.player.EpisodeViewMode
import io.github.abhijithreji.playr.ui.player.EpisodesGridSheet
import io.github.abhijithreji.playr.ui.player.LandscapePlayerOverlay
import io.github.abhijithreji.playr.ui.player.MoreDetailsSheet
import io.github.abhijithreji.playr.ui.player.PlaybackSpeedSelectorDialog
import io.github.abhijithreji.playr.ui.player.PlayerHeroContent
import io.github.abhijithreji.playr.ui.player.PlayerMoreActionsDialog
import io.github.abhijithreji.playr.ui.player.PlayerQuickSettingsDialog
import io.github.abhijithreji.playr.ui.player.PlayerSheetType
import io.github.abhijithreji.playr.ui.player.PortraitPlayerOverlay
import io.github.abhijithreji.playr.ui.player.SeasonsPickerSheet
import io.github.abhijithreji.playr.ui.player.SkipFeedback
import io.github.abhijithreji.playr.ui.player.VideoResizeMode
import io.github.abhijithreji.playr.ui.player.detectSubtitleMimeType
import io.github.abhijithreji.playr.ui.player.formatSpeedLabel
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.NextRenderersFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.Locale

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    title: LibraryTitle,
    video: VideoItem,
    allLibraryTitles: List<LibraryTitle>,
    uiState: LibraryUiState,
    initialProgress: WatchProgress,
    seekIncrementMs: Long,
    autoPlayNext: Boolean,
    keepScreenAwake: Boolean,
    pictureInPictureEnabled: Boolean = true,
    sleepTimerMinutes: Int,
    initialAutoPlay: Boolean = true,
    initialShowDetails: Boolean = false,
    onBack: () -> Unit,
    onProgress: (positionMs: Long, durationMs: Long) -> Unit,
    onSelectVideo: (VideoItem) -> Unit,
    onSelectRelatedTitle: (LibraryTitle) -> Unit,
    onPlayNext: (() -> Unit)?,
    onPlayPrevious: (() -> Unit)?,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onOpenExternal: () -> Unit,
    onRenameTitle: (String) -> Unit,
    onRenameCategoryLabel: (String) -> Unit,
    onCategoryChange: (LibraryCategory) -> Unit,
    onResetCategory: () -> Unit,
    onRefetchMetadata: () -> Unit,
    onSearchMetadata: (String, Int, (Result<List<TitleMetadata>>) -> Unit) -> Unit,
    onApplyMetadata: (TitleMetadata) -> Unit,
    onMarkSeasonWatched: (Int) -> Unit,
    onRemoveFromLibrary: () -> Unit,
    onDeleteFiles: () -> Unit,
    onAutoPlayNextChange: (Boolean) -> Unit,
    onKeepScreenAwakeChange: (Boolean) -> Unit,
    onSleepTimerChange: (Int) -> Unit
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val scope = rememberCoroutineScope()
    var brightnessJob by remember { mutableStateOf<Job?>(null) }
    var volumeJob by remember { mutableStateOf<Job?>(null) }
    val speeds = listOf(0.5f, 1f, 1.5f, 2f)

    val startPositionMs = remember(video.id) {
        PlayerPlaybackRules.initialStartPositionMs(initialProgress)
    }

    var isPlaying by remember(video.id) { mutableStateOf(initialAutoPlay) }
    var isEnded by remember(video.id) { mutableStateOf(false) }
    var hasSavedEndedProgress by remember(video.id) { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    var isLocked by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var errorMessage by remember(video.id) { mutableStateOf<String?>(null) }
    var positionMs by remember(video.id) { mutableLongStateOf(startPositionMs) }
    var pendingSeekTargetMs by remember(video.id) { mutableStateOf<Long?>(null) }
    var pendingSeekSetAtMs by remember(video.id) { mutableLongStateOf(0L) }
    var durationMs by remember(video.id) { mutableLongStateOf(initialProgress.durationMs) }
    var lastSavedPositionMs by remember(video.id) { mutableLongStateOf(startPositionMs) }
    var hasPlaybackProgressed by remember(video.id) { mutableStateOf(initialAutoPlay) }
    var isSwitchingDecoder by remember(video.id) { mutableStateOf(false) }
    var speedIndex by remember(video.id) { mutableIntStateOf(1) }
    var volumeFraction by remember { mutableFloatStateOf(currentVolumeFraction(audioManager)) }
    var brightnessFraction by remember {
        mutableFloatStateOf(activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.65f)
    }
    var upNextCountdown by remember(video.id) { mutableIntStateOf(8) }
    var currentAutoPlayNext by remember(autoPlayNext) { mutableStateOf(autoPlayNext) }
    var currentKeepAwake by remember(keepScreenAwake) { mutableStateOf(keepScreenAwake) }
    var currentSleepTimer by remember(sleepTimerMinutes) { mutableIntStateOf(sleepTimerMinutes) }

    var showBrightnessOverlay by remember { mutableStateOf(false) }
    var showVolumeOverlay by remember { mutableStateOf(false) }
    var showRemainingTime by remember { mutableStateOf(false) }
    var centerFlashPlayPause by remember { mutableStateOf(false) }
    var centerFlashIsPlay by remember { mutableStateOf(false) }
    var skipFeedback by remember { mutableStateOf<SkipFeedback?>(null) }

    var forceSoftwareDecoder by remember(video.id) { mutableStateOf(false) }
    var pendingPlayWhenReady by remember(video.id) { mutableStateOf(initialAutoPlay) }
    var externalSubtitleUris by remember(video.id) { mutableStateOf<List<android.net.Uri>>(emptyList()) }
    var currentResizeMode by remember { mutableStateOf(VideoResizeMode.FIT) }
    var showResizeFeedback by remember { mutableStateOf<String?>(null) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubDeltaMs by remember { mutableLongStateOf(0L) }
    var isFastForwarding by remember { mutableStateOf(false) }
    var isSeekBarScrubbing by remember { mutableStateOf(false) }

    var showSpeedSelector by remember { mutableStateOf(false) }
    var showTrackDialog by remember { mutableStateOf(false) }
    var trackDialogInitialTab by remember { mutableIntStateOf(0) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showMoreActionsDialog by remember { mutableStateOf(false) }
    var activeSheet by remember(title.id, initialShowDetails) {
        mutableStateOf(if (initialShowDetails) PlayerSheetType.DETAILS else PlayerSheetType.NONE)
    }
    var episodeViewMode by remember { mutableStateOf(EpisodeViewMode.GRID) }

    var showRenameTitleDialog by remember { mutableStateOf(false) }
    var showRenameCategoryDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showRemoveConfirm by remember { mutableStateOf(false) }
    var showMetadataDialog by remember { mutableStateOf(false) }
    var showImageViewer by remember { mutableStateOf(false) }
    var clickedImageUrl by remember { mutableStateOf<String?>(null) }

    var currentTracks by remember(video.id, forceSoftwareDecoder, externalSubtitleUris) { mutableStateOf<Tracks?>(null) }
    var resolutionBadge by remember(video.uri) {
        mutableStateOf(VideoFrameCache.peekInfo(video.uri.toString())?.resolutionBadge)
    }
    LaunchedEffect(video.uri) {
        val info = VideoFrameCache.loadTechnicalInfo(context, video.uri)
        if (info?.resolutionBadge != null) {
            resolutionBadge = info.resolutionBadge
        }
        if (durationMs <= 0L && info?.durationMs != null) {
            durationMs = info.durationMs
        }
    }

    val metadata = remember(title.id, uiState.metadataMap) { uiState.getMetadata(title.id) }
    val isFavorite = remember(title.id, uiState.overridesMap) { uiState.isFavorite(title.id) }
    val videosBySeason = remember(title) {
        title.videos.groupBy { it.parsed.season ?: 0 }.toSortedMap()
    }
    val seasons = remember(videosBySeason) { videosBySeason.keys.toList() }
    var selectedSeason by remember(title.id, video.id) {
        mutableIntStateOf(video.parsed.season ?: seasons.firstOrNull() ?: 0)
    }
    val currentSeasonVideos = videosBySeason[selectedSeason].orEmpty()

    val audioSummaryLabel = remember(currentTracks) {
        val audioGroups = currentTracks?.groups?.filter { it.type == C.TRACK_TYPE_AUDIO }.orEmpty()
        for (group in audioGroups) {
            for (i in 0 until group.length) {
                if (group.isTrackSelected(i)) {
                    val fmt = group.getTrackFormat(i)
                    val label = fmt.label?.takeIf { it.isNotBlank() }
                        ?: fmt.language?.let { Locale.forLanguageTag(it).displayLanguage }?.takeIf { it.isNotBlank() }
                    if (!label.isNullOrBlank()) return@remember label
                }
            }
        }
        "Default"
    }

    val landscapeHeaderTitle = remember(title.displayTitle, metadata?.title, video) {
        PlayerPlaybackRules.formatLandscapeHeaderTitle(
            baseTitle = metadata?.title ?: title.displayTitle,
            season = video.parsed.season,
            episode = video.parsed.episode,
            episodeTitle = video.parsed.episodeTitle
        )
    }

    var isInPipMode by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) activity?.isInPictureInPictureMode == true else false
        )
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        DisposableEffect(activity) {
            val componentActivity = activity as? ComponentActivity
            val listener = Consumer<PictureInPictureModeChangedInfo> { info ->
                isInPipMode = info.isInPictureInPictureMode
            }
            componentActivity?.addOnPictureInPictureModeChangedListener(listener)
            onDispose { componentActivity?.removeOnPictureInPictureModeChangedListener(listener) }
        }
    }

    var activePlayerRef by remember { mutableStateOf<ExoPlayer?>(null) }
    val externalSubLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: android.net.Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            if (!externalSubtitleUris.contains(uri)) {
                activePlayerRef?.let { current ->
                    positionMs = current.currentPosition.coerceAtLeast(0L)
                    pendingPlayWhenReady = current.playWhenReady
                }
                isSwitchingDecoder = true
                externalSubtitleUris = externalSubtitleUris + uri
            }
        }
    }

    val player = remember(video.id, forceSoftwareDecoder, externalSubtitleUris) {
        val contentDataSourceFactory = DataSource.Factory { ContentDataSource(context) }
        val mediaSourceFactory = DefaultMediaSourceFactory(contentDataSourceFactory)
        val extensionMode = if (forceSoftwareDecoder) {
            DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
        } else {
            DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
        }
        val renderersFactory = NextRenderersFactory(context)
            .setEnableDecoderFallback(true)
            .setExtensionRendererMode(extensionMode)
        val trackSelector = DefaultTrackSelector(context).apply {
            parameters = buildUponParameters().build()
        }

        ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setTrackSelector(trackSelector)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        val isCapabilityError = error.errorCode in listOf(
                            PlaybackException.ERROR_CODE_DECODING_FAILED,
                            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                            PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
                            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED
                        ) || (error.message?.contains("EXCEEDS_CAPABILITIES", ignoreCase = true) == true)

                        if (!forceSoftwareDecoder && isCapabilityError) {
                            positionMs = currentPosition.coerceAtLeast(positionMs)
                            pendingPlayWhenReady = playWhenReady
                            isSwitchingDecoder = true
                            forceSoftwareDecoder = true
                        } else if (forceSoftwareDecoder && isCapabilityError) {
                            errorMessage = "Can't play video: format not supported on this device. (${error.errorCodeName})"
                        } else {
                            errorMessage = "Can't play video: ${error.errorCodeName} (${error.message ?: "Decoder error"})"
                        }
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY) {
                            errorMessage = null
                        }
                        val ended = playbackState == Player.STATE_ENDED
                        isEnded = ended
                        if (!ended) hasSavedEndedProgress = false
                    }

                    override fun onTracksChanged(tracks: Tracks) {
                        currentTracks = tracks
                    }
                })

                val subConfigs = externalSubtitleUris.map { uri ->
                    MediaItem.SubtitleConfiguration.Builder(uri)
                        .setMimeType(detectSubtitleMimeType(context, uri))
                        .setLanguage("External")
                        .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                        .build()
                }
                val mediaItem = MediaItem.Builder()
                    .setUri(video.uri)
                    .setSubtitleConfigurations(subConfigs)
                    .build()

                setMediaItem(mediaItem)
                prepare()
                val targetPos = if (positionMs > 0L) positionMs else startPositionMs
                seekTo(targetPos)
                playWhenReady = pendingPlayWhenReady
                volume = 1f
            }
    }

    LaunchedEffect(player) {
        activePlayerRef = player
        isSwitchingDecoder = false
    }

    fun seekToPosition(targetMs: Long) {
        val maxDuration = player.duration.takeIf { it > 0L } ?: durationMs.takeIf { it > 0L } ?: Long.MAX_VALUE
        val clamped = targetMs.coerceIn(0L, maxDuration)
        hasPlaybackProgressed = true
        positionMs = clamped
        pendingSeekTargetMs = clamped
        pendingSeekSetAtMs = android.os.SystemClock.elapsedRealtime()
        player.seekTo(clamped)
    }

    fun seekBy(deltaMs: Long) {
        val basePos = pendingSeekTargetMs ?: player.currentPosition.coerceAtLeast(0L)
        seekToPosition(basePos + deltaMs)
    }

    fun togglePlayPause() {
        showControls = true
        if (player.isPlaying) {
            player.pause()
        } else {
            hasPlaybackProgressed = true
            if (player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0)
            } else if (player.playbackState == Player.STATE_IDLE) {
                player.prepare()
            }
            player.play()
        }
    }

    fun setVolumeFraction(value: Float) {
        volumeFraction = value.coerceIn(0f, 1f)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (volumeFraction * max).toInt(), 0)
    }

    fun setBrightnessFraction(value: Float) {
        brightnessFraction = value.coerceIn(0.05f, 1f)
        activity?.window?.attributes = activity?.window?.attributes?.apply {
            screenBrightness = brightnessFraction
        }
    }

    fun toggleFullscreen() {
        isFullscreen = !isFullscreen
        if (!isFullscreen) isLocked = false
        activity?.window?.let { window ->
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            if (isFullscreen) {
                insetsController.hide(WindowInsetsCompat.Type.systemBars())
                insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        activity?.requestedOrientation = if (isFullscreen) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    fun enterPip() {
        if (pictureInPictureEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            showControls = false
            activity?.enterPictureInPictureMode(
                PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build()
            )
        }
    }

    DisposableEffect(activity, currentKeepAwake) {
        if (currentKeepAwake) activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.window?.let { window ->
                WindowCompat.getInsetsController(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                window.attributes = window.attributes.apply {
                    screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    DisposableEffect(video.id, player) {
        val session = MediaSession(context, "PlayR").apply {
            setMetadata(
                MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, metadata?.title ?: title.displayTitle)
                    .putString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE, video.displayEpisodeTitle)
                    .build()
            )
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() { player.play() }
                override fun onPause() { player.pause() }
                override fun onSeekTo(pos: Long) { player.seekTo(pos.coerceAtLeast(0L)) }
                override fun onSkipToNext() { onPlayNext?.invoke() }
                override fun onSkipToPrevious() { onPlayPrevious?.invoke() }
            })
            isActive = true
        }
        onDispose {
            if (activePlayerRef === player) {
                activePlayerRef = null
            }
            session.isActive = false
            session.release()
            val finalDuration = player.duration.takeIf { it > 0L } ?: durationMs
            val currentPos = player.currentPosition.coerceAtLeast(0L)
            val shouldSave = PlayerPlaybackRules.shouldSaveProgressOnExit(
                isSwitchingDecoder = isSwitchingDecoder,
                hasError = errorMessage != null,
                finalDurationMs = finalDuration,
                hasPlaybackProgressed = hasPlaybackProgressed,
                initialProgressWasFinished = initialProgress.isFinished,
                currentPositionMs = currentPos
            )
            if (shouldSave) {
                onProgress(currentPos, finalDuration)
            }
            runCatching {
                player.playWhenReady = false
                player.stop()
                player.release()
            }
        }
    }

    val thumbnailRetriever = remember(context, video.uri) { VideoThumbnailRetriever(context, video.uri) }
    DisposableEffect(thumbnailRetriever) {
        onDispose { thumbnailRetriever.release() }
    }
    LaunchedEffect(durationMs, thumbnailRetriever) {
        if (durationMs > 0L) thumbnailRetriever.initialize(durationMs)
    }

    LaunchedEffect(video.id, player) {
        while (true) {
            delay(500L)
            val polledPos = player.currentPosition.coerceAtLeast(0L)
            val pendingTarget = pendingSeekTargetMs
            if (pendingTarget != null) {
                val elapsed = android.os.SystemClock.elapsedRealtime() - pendingSeekSetAtMs
                val settled = player.playbackState != Player.STATE_BUFFERING &&
                    kotlin.math.abs(polledPos - pendingTarget) <= 1_500L
                if (settled || elapsed >= 1_500L) {
                    pendingSeekTargetMs = null
                    positionMs = polledPos
                } else {
                    positionMs = pendingTarget
                }
            } else {
                positionMs = polledPos
            }
            durationMs = player.duration.takeIf { it > 0L } ?: durationMs
            isPlaying = player.isPlaying
            val ended = player.playbackState == Player.STATE_ENDED
            isEnded = ended
            if (ended) {
                if (durationMs > 0L && !hasSavedEndedProgress) {
                    onProgress(durationMs, durationMs)
                    lastSavedPositionMs = durationMs
                    hasSavedEndedProgress = true
                }
            } else {
                hasSavedEndedProgress = false
                if (isPlaying) {
                    hasPlaybackProgressed = true
                }
                val posChanged = kotlin.math.abs(positionMs - lastSavedPositionMs) >= 500L
                val avoidResettingFinished = initialProgress.isFinished && positionMs == 0L
                if (durationMs > 0L && hasPlaybackProgressed && !avoidResettingFinished && (isPlaying || posChanged)) {
                    onProgress(positionMs, durationMs)
                    lastSavedPositionMs = positionMs
                }
            }
        }
    }

    LaunchedEffect(speedIndex, player) { player.setPlaybackSpeed(speeds[speedIndex]) }

    LaunchedEffect(video.id, currentSleepTimer, player) {
        if (currentSleepTimer > 0) {
            delay(currentSleepTimer * 60_000L)
            player.pause()
        }
    }

    LaunchedEffect(video.id, isEnded, currentAutoPlayNext, onPlayNext) {
        if (isEnded && currentAutoPlayNext && onPlayNext != null) {
            upNextCountdown = 8
            while (upNextCountdown > 0) {
                delay(1_000L)
                upNextCountdown -= 1
            }
            onPlayNext()
        } else {
            upNextCountdown = 8
        }
    }

    BackHandler(enabled = isFullscreen || activeSheet != PlayerSheetType.NONE) {
        when {
            isFullscreen && isLocked -> showControls = true
            isFullscreen -> toggleFullscreen()
            activeSheet != PlayerSheetType.NONE -> activeSheet = PlayerSheetType.NONE
        }
    }

    LaunchedEffect(showControls, isPlaying, isScrubbing, isSeekBarScrubbing, isLocked) {
        if (showControls && !isScrubbing && !isSeekBarScrubbing) {
            delay(if (isLocked) 2_500L else 3_500L)
            if (isPlaying || isLocked) {
                showControls = false
            }
        }
    }

    LaunchedEffect(centerFlashPlayPause) {
        if (centerFlashPlayPause) {
            delay(500L)
            centerFlashPlayPause = false
        }
    }
    LaunchedEffect(skipFeedback) {
        if (skipFeedback != null) {
            delay(800L)
            skipFeedback = null
        }
    }
    LaunchedEffect(showResizeFeedback) {
        if (showResizeFeedback != null) {
            delay(1_500L)
            showResizeFeedback = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isFullscreen || isInPipMode) Color.Black else PlayrBg)
    ) {
        // Video Player Surface Box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isFullscreen || isInPipMode) {
                        Modifier.weight(1f)
                    } else {
                        Modifier
                            .statusBarsPadding()
                            .aspectRatio(16f / 9f)
                    }
                )
                .background(Color.Black)
                .pointerInput(video.id, seekIncrementMs, isLocked) {
                    detectTapGestures(
                        onTap = {
                            if (!isScrubbing && !showBrightnessOverlay && !showVolumeOverlay) {
                                showControls = !showControls
                            }
                        },
                        onDoubleTap = { offset ->
                            if (isLocked || isScrubbing || showBrightnessOverlay || showVolumeOverlay) return@detectTapGestures
                            val w = size.width.toFloat()
                            val h = size.height.toFloat()
                            when {
                                offset.x < w * 0.35f -> {
                                    seekBy(-seekIncrementMs)
                                    skipFeedback = SkipFeedback(w * 0.25f, h / 2f, "-${seekIncrementMs / 1000}s")
                                }
                                offset.x > w * 0.65f -> {
                                    seekBy(seekIncrementMs)
                                    skipFeedback = SkipFeedback(w * 0.75f, h / 2f, "+${seekIncrementMs / 1000}s")
                                }
                                else -> {
                                    val wasPlaying = player.isPlaying
                                    togglePlayPause()
                                    centerFlashIsPlay = wasPlaying
                                    centerFlashPlayPause = true
                                }
                            }
                        },
                        onPress = {
                            if (isLocked) return@detectTapGestures
                            val released = try {
                                withTimeout(400L) {
                                    tryAwaitRelease()
                                    true
                                }
                            } catch (e: TimeoutCancellationException) {
                                false
                            }
                            if (!released && !isScrubbing && !showBrightnessOverlay && !showVolumeOverlay) {
                                isFastForwarding = true
                                player.setPlaybackSpeed(2.0f)
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    isFastForwarding = false
                                    player.setPlaybackSpeed(speeds[speedIndex])
                                }
                            }
                        }
                    )
                }
                .pointerInput(video.id, player, isLocked) {
                    var dragDirection: DragDirection? = null
                    detectDragGestures(
                        onDragStart = {
                            dragDirection = null
                            isScrubbing = false
                            scrubDeltaMs = 0L
                        },
                        onDragEnd = {
                            when (dragDirection) {
                                DragDirection.HORIZONTAL -> {
                                    if (!isLocked) {
                                        val basePos = pendingSeekTargetMs ?: player.currentPosition.coerceAtLeast(0L)
                                        seekToPosition(basePos + scrubDeltaMs)
                                    }
                                    isScrubbing = false
                                }
                                DragDirection.VERTICAL_BRIGHTNESS -> {
                                    brightnessJob?.cancel()
                                    brightnessJob = scope.launch {
                                        delay(1_800L)
                                        showBrightnessOverlay = false
                                    }
                                }
                                DragDirection.VERTICAL_VOLUME -> {
                                    volumeJob?.cancel()
                                    volumeJob = scope.launch {
                                        delay(1_800L)
                                        showVolumeOverlay = false
                                    }
                                }
                                null -> {}
                            }
                            dragDirection = null
                        },
                        onDragCancel = {
                            isScrubbing = false
                            showBrightnessOverlay = false
                            showVolumeOverlay = false
                            dragDirection = null
                        },
                        onDrag = { change, dragAmount ->
                            if (isLocked) return@detectDragGestures
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            if (dragDirection == null) {
                                val dx = kotlin.math.abs(dragAmount.x)
                                val dy = kotlin.math.abs(dragAmount.y)
                                if (dx > dy && dx > 3f) {
                                    dragDirection = DragDirection.HORIZONTAL
                                    isScrubbing = true
                                    scrubDeltaMs = 0L
                                } else if (dy > dx && dy > 3f) {
                                    val startX = change.position.x - dragAmount.x
                                    if (startX < w / 2f) {
                                        dragDirection = DragDirection.VERTICAL_BRIGHTNESS
                                        showBrightnessOverlay = true
                                    } else {
                                        dragDirection = DragDirection.VERTICAL_VOLUME
                                        showVolumeOverlay = true
                                    }
                                }
                            } else {
                                when (dragDirection) {
                                    DragDirection.HORIZONTAL -> scrubDeltaMs += (dragAmount.x * 150f).toLong()
                                    DragDirection.VERTICAL_BRIGHTNESS -> setBrightnessFraction(brightnessFraction + (-dragAmount.y / h) * 2.5f)
                                    DragDirection.VERTICAL_VOLUME -> setVolumeFraction(volumeFraction + (-dragAmount.y / h) * 2.5f)
                                    else -> {}
                                }
                            }
                        }
                    )
                }
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { viewContext ->
                    val playerView = LayoutInflater.from(viewContext)
                        .inflate(R.layout.custom_texture_player_view, null) as PlayerView
                    playerView.apply {
                        useController = false
                        this.player = player
                        this.resizeMode = currentResizeMode.exoMode
                    }
                },
                update = {
                    it.player = player
                    if (it.resizeMode != currentResizeMode.exoMode) {
                        it.resizeMode = currentResizeMode.exoMode
                        it.requestLayout()
                    }
                }
            )

            // Up Next countdown banner when playback finishes
            if (isEnded && currentAutoPlayNext && onPlayNext != null && !isInPipMode) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.8f))
                        .clickable { onPlayNext() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = PlayrAccent, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Next episode in ${upNextCountdown.coerceAtLeast(0)}s",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            showResizeFeedback?.let { label ->
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black.copy(alpha = 0.82f))
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AspectRatio, contentDescription = null, tint = PlayrAccent)
                        Text(label, color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (isScrubbing) {
                val pDur = player.duration
                val maxDur = if (pDur > 0L) pDur else if (durationMs > 0L) durationMs else Long.MAX_VALUE
                val targetSeekMs = (positionMs + scrubDeltaMs).coerceIn(0L, maxDur)
                val deltaSec = scrubDeltaMs / 1000L
                val sign = if (deltaSec >= 0) "+" else "-"
                val absSec = kotlin.math.abs(deltaSec)
                val deltaStr = "%s%02d:%02d".format(sign, absSec / 60, absSec % 60)
                val displayMaxDur = if (maxDur != Long.MAX_VALUE) maxDur else 0L
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.8f))
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(deltaStr, color = PlayrAccent, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${formatDuration(targetSeekMs)} / ${formatDuration(displayMaxDur)}", color = Color.White, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (isFastForwarding) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 18.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(PlayrAccent.copy(alpha = 0.92f))
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text("▶▶ 2x Speed", color = Color.Black, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelMedium)
                }
            }

            errorMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(18.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(PlayrPanel)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = PlayrAccent)
                        Text(msg, color = Color.White, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (centerFlashPlayPause) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.52f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (centerFlashIsPlay) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            skipFeedback?.let { feedback ->
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.5f)
                        .align(if (feedback.label.startsWith("-")) Alignment.CenterStart else Alignment.CenterEnd),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.7f))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(feedback.label, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = showBrightnessOverlay && !isInPipMode,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 36.dp)
            ) {
                EdgeLevelControl(
                    icon = { Icon(Icons.Default.WbSunny, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp)) },
                    fraction = brightnessFraction,
                    onDragStep = { setBrightnessFraction(brightnessFraction - it / 320f) }
                )
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = showVolumeOverlay && !isInPipMode,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 36.dp)
            ) {
                EdgeLevelControl(
                    icon = { Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp)) },
                    fraction = volumeFraction,
                    onDragStep = { setVolumeFraction(volumeFraction - it / 320f) }
                )
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = showControls && !isInPipMode,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                if (isFullscreen) {
                    LandscapePlayerOverlay(
                        headerTitle = landscapeHeaderTitle,
                        isPlaying = isPlaying,
                        isLocked = isLocked,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        showRemainingTime = showRemainingTime,
                        seekIncrementSec = seekIncrementMs / 1000L,
                        speedLabel = formatSpeedLabel(speeds[speedIndex]),
                        resizeShortLabel = currentResizeMode.shortLabel,
                        resolutionBadge = resolutionBadge,
                        hasNextEpisode = onPlayNext != null,
                        pictureInPictureEnabled = pictureInPictureEnabled,
                        thumbnailRetriever = thumbnailRetriever,
                        onExitFullscreen = ::toggleFullscreen,
                        onToggleLock = {
                            isLocked = !isLocked
                            showControls = true
                        },
                        onTogglePlayPause = ::togglePlayPause,
                        onSeekBackward = {
                            showControls = true
                            seekBy(-seekIncrementMs)
                        },
                        onSeekForward = {
                            showControls = true
                            seekBy(seekIncrementMs)
                        },
                        onPlayNext = { onPlayNext?.invoke() },
                        onSeek = ::seekToPosition,
                        onScrubStateChange = {
                            isSeekBarScrubbing = it
                            if (it) showControls = true
                        },
                        onToggleTimeDisplay = { showRemainingTime = !showRemainingTime },
                        onCycleResizeMode = {
                            currentResizeMode = currentResizeMode.next()
                            showResizeFeedback = currentResizeMode.label
                        },
                        onOpenLanguage = {
                            trackDialogInitialTab = 1
                            showTrackDialog = true
                        },
                        onOpenSpeed = { showSpeedSelector = true },
                        onOpenSettings = { showSettingsDialog = true },
                        onEnterPip = ::enterPip
                    )
                } else {
                    PortraitPlayerOverlay(
                        isPlaying = isPlaying,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        showRemainingTime = showRemainingTime,
                        pictureInPictureEnabled = pictureInPictureEnabled,
                        thumbnailRetriever = thumbnailRetriever,
                        onBack = onBack,
                        onTogglePlayPause = ::togglePlayPause,
                        onSeek = ::seekToPosition,
                        onScrubStateChange = {
                            isSeekBarScrubbing = it
                            if (it) showControls = true
                        },
                        onToggleTimeDisplay = { showRemainingTime = !showRemainingTime },
                        onEnterPip = ::enterPip,
                        onEnterFullscreen = ::toggleFullscreen
                    )
                }
            }
        }

        // Below-player area in Portrait mode: either an active sheet (01, 02, 07) or the Content Hero (03)
        if (!isFullscreen && !isInPipMode) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (activeSheet) {
                    PlayerSheetType.EPISODES -> EpisodesGridSheet(
                        seasons = seasons,
                        selectedSeason = selectedSeason,
                        videos = currentSeasonVideos,
                        currentVideoId = video.id,
                        viewMode = episodeViewMode,
                        uiState = uiState,
                        onToggleViewMode = {
                            episodeViewMode = if (episodeViewMode == EpisodeViewMode.GRID) EpisodeViewMode.LIST else EpisodeViewMode.GRID
                        },
                        onOpenSeasons = { activeSheet = PlayerSheetType.SEASONS },
                        onSelectVideo = onSelectVideo,
                        onClose = { activeSheet = PlayerSheetType.NONE }
                    )

                    PlayerSheetType.SEASONS -> SeasonsPickerSheet(
                        seasons = seasons,
                        selectedSeason = selectedSeason,
                        onSelectSeason = { season ->
                            selectedSeason = season
                            activeSheet = PlayerSheetType.EPISODES
                        },
                        onClose = { activeSheet = PlayerSheetType.NONE }
                    )

                    PlayerSheetType.DETAILS -> MoreDetailsSheet(
                        title = title,
                        metadata = metadata,
                        onZoomPoster = { url ->
                            clickedImageUrl = url
                            showImageViewer = true
                        },
                        onClose = { activeSheet = PlayerSheetType.NONE }
                    )

                    else -> PlayerHeroContent(
                        title = title,
                        currentVideo = video,
                        metadata = metadata,
                        allLibraryTitles = allLibraryTitles,
                        uiState = uiState,
                        seasons = seasons,
                        selectedSeason = selectedSeason,
                        currentSeasonVideos = currentSeasonVideos,
                        episodeViewMode = episodeViewMode,
                        isFavorite = isFavorite,
                        audioSummaryLabel = audioSummaryLabel,
                        onOpenMoreDetails = { activeSheet = PlayerSheetType.DETAILS },
                        onToggleFavorite = onToggleFavorite,
                        onShare = onShare,
                        onOpenExternal = onOpenExternal,
                        onOpenMoreActions = { showMoreActionsDialog = true },
                        onOpenAudio = {
                            trackDialogInitialTab = 0
                            showTrackDialog = true
                        },
                        onOpenSeasons = { activeSheet = PlayerSheetType.SEASONS },
                        onOpenAllEpisodes = { activeSheet = PlayerSheetType.EPISODES },
                        onToggleEpisodeViewMode = {
                            episodeViewMode = if (episodeViewMode == EpisodeViewMode.GRID) EpisodeViewMode.LIST else EpisodeViewMode.GRID
                        },
                        onSelectVideo = onSelectVideo,
                        onSelectRelatedTitle = onSelectRelatedTitle
                    )
                }
            }
        }
    }

    // Dialogs
    if (showSpeedSelector) {
        PlaybackSpeedSelectorDialog(
            speeds = speeds,
            selectedIndex = speedIndex,
            onSelect = { idx ->
                speedIndex = idx
                showSpeedSelector = false
            },
            onDismiss = { showSpeedSelector = false }
        )
    }

    if (showTrackDialog) {
        AudioAndSubtitleDialog(
            player = player,
            tracks = currentTracks,
            initialTab = trackDialogInitialTab,
            onLoadExternalSubtitle = { externalSubLauncher.launch(arrayOf("*/*", "application/x-subrip", "text/*")) },
            onDismiss = { showTrackDialog = false }
        )
    }

    if (showSettingsDialog) {
        PlayerQuickSettingsDialog(
            speedLabel = formatSpeedLabel(speeds[speedIndex]),
            resizeModeLabel = currentResizeMode.label,
            sleepTimerMinutes = currentSleepTimer,
            autoPlayNext = currentAutoPlayNext,
            keepScreenAwake = currentKeepAwake,
            forceSoftwareDecoder = forceSoftwareDecoder,
            onOpenSpeed = { showSpeedSelector = true },
            onOpenAudio = {
                trackDialogInitialTab = 0
                showTrackDialog = true
            },
            onOpenSubtitles = {
                trackDialogInitialTab = 1
                showTrackDialog = true
            },
            onCycleResizeMode = {
                currentResizeMode = currentResizeMode.next()
                showResizeFeedback = currentResizeMode.label
            },
            onSleepTimerChange = { mins ->
                currentSleepTimer = mins
                onSleepTimerChange(mins)
            },
            onAutoPlayNextChange = { enabled ->
                currentAutoPlayNext = enabled
                onAutoPlayNextChange(enabled)
            },
            onKeepScreenAwakeChange = { enabled ->
                currentKeepAwake = enabled
                onKeepScreenAwakeChange(enabled)
            },
            onToggleSoftwareDecoder = {
                positionMs = player.currentPosition.coerceAtLeast(0L)
                pendingPlayWhenReady = player.playWhenReady
                isSwitchingDecoder = true
                forceSoftwareDecoder = !forceSoftwareDecoder
            },
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showMoreActionsDialog) {
        PlayerMoreActionsDialog(
            onRenameTitle = { showRenameTitleDialog = true },
            onRenameCategoryLabel = { showRenameCategoryDialog = true },
            onCategoryChange = onCategoryChange,
            onResetCategory = onResetCategory,
            onRefetchMetadata = onRefetchMetadata,
            onSearchMetadata = { showMetadataDialog = true },
            onMarkSeasonWatched = { onMarkSeasonWatched(selectedSeason) },
            onOpenExternal = onOpenExternal,
            onRemoveFromLibrary = { showRemoveConfirm = true },
            onDeleteFiles = { showDeleteConfirm = true },
            onDismiss = { showMoreActionsDialog = false }
        )
    }

    if (showRenameTitleDialog) {
        var customTitle by remember(title.id) { mutableStateOf(title.displayTitle) }
        AlertDialog(
            onDismissRequest = { showRenameTitleDialog = false },
            title = { Text("Rename title") },
            text = { OutlinedTextField(value = customTitle, onValueChange = { customTitle = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = { onRenameTitle(customTitle); showRenameTitleDialog = false }) { Text("Save", color = PlayrAccent) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameTitleDialog = false }) { Text("Cancel", color = PlayrMuted) }
            },
            containerColor = PlayrPanel,
            titleContentColor = PlayrText,
            textContentColor = PlayrMuted
        )
    }

    if (showRenameCategoryDialog) {
        var label by remember(title.id, uiState.overridesMap) {
            mutableStateOf(uiState.getCategoryLabel(title.id, title.category.label))
        }
        AlertDialog(
            onDismissRequest = { showRenameCategoryDialog = false },
            title = { Text("Rename category tag") },
            text = { OutlinedTextField(value = label, onValueChange = { label = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = { onRenameCategoryLabel(label); showRenameCategoryDialog = false }) { Text("Save", color = PlayrAccent) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameCategoryDialog = false }) { Text("Cancel", color = PlayrMuted) }
            },
            containerColor = PlayrPanel,
            titleContentColor = PlayrText,
            textContentColor = PlayrMuted
        )
    }

    if (showRemoveConfirm) {
        AlertDialog(
            onDismissRequest = { showRemoveConfirm = false },
            title = { Text("Remove from library?") },
            text = { Text("This hides the title from your library while keeping files on your device. You can restore it from Settings.") },
            confirmButton = {
                TextButton(onClick = { showRemoveConfirm = false; onRemoveFromLibrary() }) { Text("Remove", color = PlayrAccent) }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveConfirm = false }) { Text("Cancel", color = PlayrMuted) }
            },
            containerColor = PlayrPanel,
            titleContentColor = PlayrText,
            textContentColor = PlayrMuted
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete from device?") },
            text = { Text("This permanently deletes the local video files from storage.") },
            confirmButton = {
                TextButton(onClick = { showDeleteConfirm = false; onDeleteFiles() }) { Text("Delete", color = PlayrAccent) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel", color = PlayrMuted) }
            },
            containerColor = PlayrPanel,
            titleContentColor = PlayrText,
            textContentColor = PlayrMuted
        )
    }

    if (showMetadataDialog) {
        var metadataQuery by remember(title.id) { mutableStateOf(title.displayTitle) }
        var metadataResults by remember(title.id) { mutableStateOf<List<TitleMetadata>>(emptyList()) }
        var isSearching by remember(title.id) { mutableStateOf(false) }
        var searchError by remember(title.id) { mutableStateOf<String?>(null) }
        var hasSearched by remember(title.id) { mutableStateOf(false) }
        var currentPage by remember(title.id) { mutableIntStateOf(1) }
        var canLoadMore by remember(title.id) { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showMetadataDialog = false },
            title = { Text("Search TMDB") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = metadataQuery,
                        onValueChange = { metadataQuery = it },
                        label = { Text("Keyword") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            isSearching = true
                            searchError = null
                            hasSearched = false
                            currentPage = 1
                            onSearchMetadata(metadataQuery, 1) { res ->
                                res.onSuccess {
                                    metadataResults = it
                                    canLoadMore = it.size >= 20
                                }.onFailure {
                                    searchError = it.localizedMessage ?: "Search failed"
                                    metadataResults = emptyList()
                                }
                                hasSearched = true
                                isSearching = false
                            }
                        },
                        enabled = !isSearching,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isSearching && currentPage == 1) "Searching..." else "Search")
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (searchError != null) {
                            Text("Error: $searchError", color = PlayrAccent, style = MaterialTheme.typography.bodySmall)
                        } else if (!isSearching && hasSearched && metadataResults.isEmpty()) {
                            Text("No results found.", color = PlayrMuted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        } else {
                            metadataResults.forEach { result ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            onApplyMetadata(result)
                                            showMetadataDialog = false
                                        }
                                        .padding(6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PosterArt(
                                        title = title,
                                        metadata = result,
                                        showTitle = false,
                                        showMeta = false,
                                        showProgress = false,
                                        showProgressBar = false,
                                        modifier = Modifier.width(48.dp).aspectRatio(0.68f)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(result.title, color = PlayrText, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(listOfNotNull(result.year, result.rating?.let { "%.1f".format(it) }).joinToString(" · "), color = PlayrMuted, style = MaterialTheme.typography.bodySmall)
                                        Text(result.overview, color = PlayrMuted, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                            if (canLoadMore && metadataResults.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        isSearching = true
                                        val nextPage = currentPage + 1
                                        onSearchMetadata(metadataQuery, nextPage) { res ->
                                            res.onSuccess {
                                                currentPage = nextPage
                                                metadataResults = metadataResults + it
                                                canLoadMore = it.size >= 20
                                            }.onFailure {
                                                searchError = it.localizedMessage ?: "Failed to load more"
                                            }
                                            isSearching = false
                                        }
                                    },
                                    enabled = !isSearching,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Load More", color = PlayrAccent)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showMetadataDialog = false }) { Text("Close", color = PlayrMuted) }
            },
            containerColor = PlayrPanel,
            titleContentColor = PlayrText,
            textContentColor = PlayrText
        )
    }

    if (showImageViewer) {
        FullScreenImageViewer(
            imageUrl = clickedImageUrl,
            video = if (clickedImageUrl == null) title.videos.lastOrNull() ?: video else null,
            onDismiss = { showImageViewer = false }
        )
    }
}

private fun currentVolumeFraction(audioManager: AudioManager): Float {
    val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    return audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max.toFloat()
}

private fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
