@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.playr.com.ui

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.os.Build
import android.view.WindowManager
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import com.playr.com.playback.VideoThumbnailRetriever
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.ContentDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.mediacodec.MediaCodecUtil
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.audio.AudioRendererEventListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.video.VideoRendererEventListener
import android.os.Handler
import java.util.ArrayList
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.TextButton
import com.playr.com.data.LibraryTitle
import com.playr.com.data.VideoItem
import com.playr.com.data.WatchProgress
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException

enum class VideoResizeMode(val label: String, val exoMode: Int) {
    FIT("Fit to screen", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    CROP("Crop to fill", AspectRatioFrameLayout.RESIZE_MODE_ZOOM),
    STRETCH("Stretch", AspectRatioFrameLayout.RESIZE_MODE_FILL);

    fun next(): VideoResizeMode {
        val vals = entries
        return vals[(ordinal + 1) % vals.size]
    }
}

data class SkipFeedback(val x: Float, val y: Float, val label: String, val timestamp: Long = System.currentTimeMillis())

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    title: LibraryTitle,
    video: VideoItem,
    initialProgress: WatchProgress,
    seekIncrementMs: Long,
    autoPlayNext: Boolean,
    keepScreenAwake: Boolean,
    pictureInPictureEnabled: Boolean = true,
    sleepTimerMinutes: Int,
    onBack: () -> Unit,
    onProgress: (positionMs: Long, durationMs: Long) -> Unit,
    onPlayNext: (() -> Unit)?,
    onPlayPrevious: (() -> Unit)?
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val scope = rememberCoroutineScope()
    var brightnessJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var volumeJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val speeds = listOf(0.5f, 1f, 1.5f, 2f)

    val startPositionMs = remember(video.id, initialProgress.positionMs, initialProgress.durationMs) {
        if (initialProgress.isFinished) 0L else initialProgress.positionMs.coerceAtLeast(0L)
    }
    var isPlaying by remember(video.id) { mutableStateOf(false) }
    var isEnded by remember(video.id) { mutableStateOf(false) }
    var hasSavedEndedProgress by remember(video.id) { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var errorMessage by remember(video.id) { mutableStateOf<String?>(null) }
    var positionMs by remember(video.id) { mutableLongStateOf(startPositionMs) }
    var durationMs by remember(video.id) { mutableLongStateOf(initialProgress.durationMs) }
    var speedIndex by remember(video.id) { mutableIntStateOf(1) }
    var volumeFraction by remember { mutableFloatStateOf(currentVolumeFraction(audioManager)) }
    var brightnessFraction by remember { mutableFloatStateOf(activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.65f) }
    var upNextCountdown by remember(video.id) { mutableIntStateOf(8) }

    var showBrightnessOverlay by remember { mutableStateOf(false) }
    var showVolumeOverlay by remember { mutableStateOf(false) }
    var showRemainingTime by remember { mutableStateOf(false) }
    var centerFlashPlayPause by remember { mutableStateOf(false) }
    var centerFlashIsPlay by remember { mutableStateOf(false) }
    var skipFeedback by remember { mutableStateOf<SkipFeedback?>(null) }

    var forceSoftwareDecoder by remember(video.id) { mutableStateOf(false) }
    var externalSubtitleUris by remember(video.id) { mutableStateOf<List<android.net.Uri>>(emptyList()) }
    var currentResizeMode by remember { mutableStateOf(VideoResizeMode.FIT) }
    var showResizeFeedback by remember { mutableStateOf<String?>(null) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubDeltaMs by remember { mutableLongStateOf(0L) }
    var isFastForwarding by remember { mutableStateOf(false) }
    var showAudioSelector by remember { mutableStateOf(false) }
    var showSubtitleSelector by remember { mutableStateOf(false) }
    var showSpeedSelector by remember { mutableStateOf(false) }
    var currentTracks by remember { mutableStateOf<Tracks?>(null) }

    var isInPipMode by remember { mutableStateOf(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) activity?.isInPictureInPictureMode == true else false) }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        DisposableEffect(activity) {
            val componentActivity = activity as? androidx.activity.ComponentActivity
            val listener = androidx.core.util.Consumer<androidx.core.app.PictureInPictureModeChangedInfo> { info ->
                isInPipMode = info.isInPictureInPictureMode
            }
            componentActivity?.addOnPictureInPictureModeChangedListener(listener)
            onDispose {
                componentActivity?.removeOnPictureInPictureModeChangedListener(listener)
            }
        }
    }

    val externalSubLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: android.net.Uri? ->
        if (uri != null) {
            val takeFlags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            runCatching { context.contentResolver.takePersistableUriPermission(uri, takeFlags) }
            if (!externalSubtitleUris.contains(uri)) {
                externalSubtitleUris = externalSubtitleUris + uri
            }
        }
    }

    val player = remember(video.id, forceSoftwareDecoder, externalSubtitleUris) {
        val contentDataSourceFactory = DataSource.Factory {
            ContentDataSource(context)
        }
        val mediaSourceFactory = DefaultMediaSourceFactory(contentDataSourceFactory)

        val extensionMode = if (forceSoftwareDecoder) {
            DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
        } else {
            DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
        }
        val renderersFactory = io.github.anilbeesetti.nextlib.media3ext.ffdecoder.NextRenderersFactory(context)
            .setEnableDecoderFallback(true)
            .setExtensionRendererMode(extensionMode)

        val trackSelector = DefaultTrackSelector(context).apply {
            parameters = buildUponParameters()
                .build()
        }

        ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setTrackSelector(trackSelector)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        android.util.Log.e("PlayR_ERROR", "onPlayerError: code=${error.errorCodeName}, msg=${error.message}, forceSw=$forceSoftwareDecoder", error)
                        val isCapabilityError = error.errorCode in listOf(
                            PlaybackException.ERROR_CODE_DECODING_FAILED,
                            PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                            PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
                            PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED
                        ) || (error.message?.contains("EXCEEDS_CAPABILITIES", ignoreCase = true) == true)

                        if (!forceSoftwareDecoder && isCapabilityError) {
                            positionMs = currentPosition.coerceAtLeast(positionMs)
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
                        if (!ended) {
                            hasSavedEndedProgress = false
                        }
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
                playWhenReady = true
                volume = 1f
            }
    }

    fun seekBy(deltaMs: Long) {
        val maxDuration = player.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
        player.seekTo((player.currentPosition + deltaMs).coerceIn(0L, maxDuration))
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
        activity?.window?.let { window ->
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            if (isFullscreen) {
                insetsController.hide(WindowInsetsCompat.Type.systemBars())
                insetsController.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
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

    DisposableEffect(activity, keepScreenAwake) {
        if (keepScreenAwake) activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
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
                    .putString(MediaMetadata.METADATA_KEY_TITLE, title.displayTitle)
                    .putString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE, video.displayEpisodeTitle)
                    .build()
            )
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    player.play()
                }

                override fun onPause() {
                    player.pause()
                }

                override fun onSeekTo(pos: Long) {
                    player.seekTo(pos.coerceAtLeast(0L))
                }

                override fun onSkipToNext() {
                    onPlayNext?.invoke()
                }

                override fun onSkipToPrevious() {
                    onPlayPrevious?.invoke()
                }
            })
            isActive = true
        }
        onDispose {
            session.isActive = false
            session.release()
            val finalDuration = player.duration.takeIf { it > 0L } ?: durationMs
            onProgress(player.currentPosition, finalDuration)
            runCatching {
                player.playWhenReady = false
                player.stop()
                player.release()
            }
        }
    }

    var isSeekBarScrubbing by remember { mutableStateOf(false) }
    val thumbnailRetriever = remember(context, video.uri) {
        VideoThumbnailRetriever(context, video.uri)
    }
    DisposableEffect(thumbnailRetriever) {
        onDispose {
            thumbnailRetriever.release()
        }
    }
    LaunchedEffect(durationMs, thumbnailRetriever) {
        if (durationMs > 0L) {
            thumbnailRetriever.initialize(durationMs)
        }
    }

    LaunchedEffect(video.id, player) {
        while (true) {
            delay(500L)
            positionMs = player.currentPosition.coerceAtLeast(0L)
            durationMs = player.duration.takeIf { it > 0L } ?: durationMs
            isPlaying = player.isPlaying
            val ended = player.playbackState == Player.STATE_ENDED
            isEnded = ended
            if (ended) {
                if (durationMs > 0L && !hasSavedEndedProgress) {
                    onProgress(durationMs, durationMs)
                    hasSavedEndedProgress = true
                }
            } else {
                hasSavedEndedProgress = false
                if (durationMs > 0L) onProgress(positionMs, durationMs)
            }
        }
    }

    LaunchedEffect(speedIndex, player) {
        player.setPlaybackSpeed(speeds[speedIndex])
    }

    LaunchedEffect(video.id, sleepTimerMinutes, player) {
        if (sleepTimerMinutes > 0) {
            delay(sleepTimerMinutes * 60_000L)
            player.pause()
        }
    }

    LaunchedEffect(video.id, isEnded, autoPlayNext, onPlayNext) {
        if (isEnded && autoPlayNext && onPlayNext != null) {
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

    BackHandler(enabled = isFullscreen) {
        toggleFullscreen()
    }

    LaunchedEffect(showControls, isPlaying, isScrubbing, isSeekBarScrubbing) {
        if (showControls && !isScrubbing && !isSeekBarScrubbing) {
            delay(3_500L)
            if (isPlaying) {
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (!isFullscreen && !isInPipMode) Modifier.verticalScroll(scrollState) else Modifier)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isFullscreen || isInPipMode) Modifier.weight(1f) else Modifier.height(336.dp))
                    .then(
                        if (isFullscreen || isInPipMode) Modifier.background(Color.Black) else Modifier.background(
                            Brush.verticalGradient(
                                listOf(Color.Black, Color(0xFF063416), Color(0xFF041008))
                            )
                        )
                    )
                    .then(if (!isFullscreen && !isInPipMode) Modifier.statusBarsPadding() else Modifier)
                    .pointerInput(video.id, seekIncrementMs) {
                        detectTapGestures(
                            onTap = {
                                if (!isScrubbing && !showBrightnessOverlay && !showVolumeOverlay) {
                                    showControls = !showControls
                                }
                            },
                            onDoubleTap = { offset ->
                                if (isScrubbing || showBrightnessOverlay || showVolumeOverlay) return@detectTapGestures
                                val w = size.width.toFloat()
                                val h = size.height.toFloat()
                                if (offset.x < w * 0.35f) {
                                    seekBy(-seekIncrementMs)
                                    skipFeedback = SkipFeedback(w * 0.25f, h / 2f, "-${seekIncrementMs / 1000}s")
                                } else if (offset.x > w * 0.65f) {
                                    seekBy(seekIncrementMs)
                                    skipFeedback = SkipFeedback(w * 0.75f, h / 2f, "+${seekIncrementMs / 1000}s")
                                } else {
                                    if (player.isPlaying) {
                                        player.pause()
                                    } else {
                                        if (player.playbackState == Player.STATE_ENDED) {
                                            player.seekTo(0)
                                        } else if (player.playbackState == Player.STATE_IDLE) {
                                            player.prepare()
                                        }
                                        player.play()
                                    }
                                    centerFlashIsPlay = isPlaying
                                    centerFlashPlayPause = true
                                }
                            },
                            onPress = {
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
                    .pointerInput(video.id, player) {
                        var dragDirection: DragDirection? = null
                        detectDragGestures(
                            onDragStart = { offset ->
                                dragDirection = null
                                isScrubbing = false
                                scrubDeltaMs = 0L
                            },
                            onDragEnd = {
                                when (dragDirection) {
                                    DragDirection.HORIZONTAL -> {
                                        val pDur = player.duration
                                        val target = (player.currentPosition + scrubDeltaMs).coerceIn(0L, if (pDur > 0L) pDur else Long.MAX_VALUE)
                                        player.seekTo(target)
                                        isScrubbing = false
                                    }
                                    DragDirection.VERTICAL_BRIGHTNESS -> {
                                        brightnessJob?.cancel()
                                        brightnessJob = scope.launch {
                                            delay(2000L)
                                            showBrightnessOverlay = false
                                        }
                                    }
                                    DragDirection.VERTICAL_VOLUME -> {
                                        volumeJob?.cancel()
                                        volumeJob = scope.launch {
                                            delay(2000L)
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
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                if (dragDirection == null) {
                                    val dx = kotlin.math.abs(dragAmount.x)
                                    val dy = kotlin.math.abs(dragAmount.y)
                                    if (dx > dy && dx > 2f) {
                                        dragDirection = DragDirection.HORIZONTAL
                                        isScrubbing = true
                                        scrubDeltaMs = 0L
                                    } else if (dy > dx && dy > 2f) {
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
                                        DragDirection.HORIZONTAL -> {
                                            scrubDeltaMs += (dragAmount.x * 150f).toLong()
                                        }
                                        DragDirection.VERTICAL_BRIGHTNESS -> {
                                            val delta = -dragAmount.y / h
                                            setBrightnessFraction(brightnessFraction + delta * 2.5f)
                                        }
                                        DragDirection.VERTICAL_VOLUME -> {
                                            val delta = -dragAmount.y / h
                                            setVolumeFraction(volumeFraction + delta * 2.5f)
                                        }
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
                        val playerView = android.view.LayoutInflater.from(viewContext)
                            .inflate(com.playr.com.R.layout.custom_texture_player_view, null) as PlayerView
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

                showResizeFeedback?.let { label ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.Black.copy(alpha = 0.85f))
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AspectRatio, contentDescription = null, tint = PlayrAccent)
                            Text(label, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (isScrubbing) {
                    val pDur = player.duration
                    val curDur = durationMs
                    val maxDur = if (pDur > 0L) pDur else if (curDur > 0L) curDur else Long.MAX_VALUE
                    val targetSeekMs = (positionMs + scrubDeltaMs).coerceIn(0L, maxDur)
                    val deltaSec = scrubDeltaMs / 1000L
                    val sign = if (deltaSec >= 0) "+" else "-"
                    val absSec = kotlin.math.abs(deltaSec)
                    val deltaStr = "%s%02d:%02d".format(sign, absSec / 60, absSec % 60)
                    val displayMaxDur = if (maxDur != Long.MAX_VALUE) maxDur else 0L
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black.copy(alpha = 0.8f))
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(deltaStr, color = Color(0xFFFFB13B), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("${formatDuration(targetSeekMs)} / ${formatDuration(displayMaxDur)}", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                if (isFastForwarding) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 24.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFFFFB13B).copy(alpha = 0.9f))
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text("▶▶ 2x Speed", color = Color.Black, fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelLarge)
                    }
                }

                if (errorMessage != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF17100D))
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = Color(0xFFFFB13B))
                            Text(errorMessage ?: "", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                if (centerFlashPlayPause) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.52f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (centerFlashIsPlay) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                skipFeedback?.let { feedback ->
                    Box(modifier = Modifier.fillMaxSize()) {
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
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = feedback.label,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = showBrightnessOverlay && !isInPipMode,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 48.dp)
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
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 48.dp)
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
                    Box(modifier = Modifier.fillMaxSize()) {
                        IconButton(
                            onClick = { if (isFullscreen) toggleFullscreen() else onBack() },
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 22.dp, top = 16.dp)
                                .size(46.dp)
                                .clip(RoundedCornerShape(23.dp))
                                .background(Color.Black.copy(alpha = 0.36f))
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }

                        Text(
                            "NOW PLAYING\n${title.displayTitle}",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 18.dp)
                        )

                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onPlayPrevious != null) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    PlayerCircleButton(Icons.Default.SkipPrevious, "Previous Episode") {
                                        showControls = true
                                        onPlayPrevious()
                                    }
                                    Text("Prev Ep", color = Color.White, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            PlayerCircleButton(Icons.Default.Replay10, "Rewind") { seekBy(-seekIncrementMs) }
                            PlayerCircleButton(
                                icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                large = true
                            ) {
                                showControls = true
                                if (player.isPlaying) {
                                    player.pause()
                                } else {
                                    if (player.playbackState == Player.STATE_ENDED) {
                                        player.seekTo(0)
                                    } else if (player.playbackState == Player.STATE_IDLE) {
                                        player.prepare()
                                    }
                                    player.play()
                                }
                            }
                            PlayerCircleButton(Icons.Default.Forward10, "Forward") { seekBy(seekIncrementMs) }
                            if (onPlayNext != null) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    PlayerCircleButton(Icons.Default.SkipNext, "Next Episode") {
                                        showControls = true
                                        onPlayNext()
                                    }
                                    Text("Next Ep", color = Color.White, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        if (isFullscreen) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))))
                                    .padding(horizontal = 24.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                InteractiveSeekBar(
                                    positionMs = positionMs,
                                    durationMs = durationMs,
                                    thumbnailRetriever = thumbnailRetriever,
                                    onSeek = { player.seekTo(it) },
                                    onScrubStateChange = {
                                        isSeekBarScrubbing = it
                                        if (it) showControls = true
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.clickable { showRemainingTime = !showRemainingTime },
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(formatDuration(positionMs), color = Color.White, style = MaterialTheme.typography.bodySmall)
                                        Text("/", color = PlayrMuted, style = MaterialTheme.typography.bodySmall)
                                        if (showRemainingTime) {
                                            Text("-${formatDuration((durationMs - positionMs).coerceAtLeast(0L))}", color = PlayrMuted, style = MaterialTheme.typography.bodySmall)
                                        } else {
                                            Text(formatDuration(durationMs), color = PlayrMuted, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        TextButton(onClick = { showSpeedSelector = true }) {
                                            Icon(Icons.Default.Speed, contentDescription = "Playback speed", tint = Color.White, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(formatSpeedLabel(speeds[speedIndex]), color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        }
                                        IconButton(onClick = { showSubtitleSelector = true }) {
                                            Icon(Icons.Default.Subtitles, contentDescription = "Subs", tint = Color.White)
                                        }
                                        IconButton(onClick = { showAudioSelector = true }) {
                                            Icon(Icons.Default.Audiotrack, contentDescription = "Audio", tint = Color.White)
                                        }
                                        IconButton(onClick = {
                                            currentResizeMode = currentResizeMode.next()
                                            showResizeFeedback = currentResizeMode.label
                                        }) {
                                            Icon(Icons.Default.AspectRatio, contentDescription = currentResizeMode.label, tint = Color.White)
                                        }
                                        if (pictureInPictureEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                            IconButton(onClick = {
                                                showControls = false
                                                activity?.enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(android.util.Rational(16, 9)).build())
                                            }) {
                                                Icon(Icons.Default.PictureInPictureAlt, contentDescription = "PiP", tint = Color.White)
                                            }
                                        }
                                        IconButton(
                                            onClick = ::toggleFullscreen,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(19.dp))
                                                .background(Color.Black.copy(alpha = 0.48f))
                                        ) {
                                            Icon(Icons.Default.FullscreenExit, contentDescription = "Exit fullscreen", tint = Color.White)
                                        }
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 12.dp, bottom = 8.dp)
                                    .clip(RoundedCornerShape(21.dp))
                                    .background(Color.Black.copy(alpha = 0.48f))
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { showSpeedSelector = true }) {
                                    Text(formatSpeedLabel(speeds[speedIndex]), color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                                IconButton(onClick = { showSubtitleSelector = true }, modifier = Modifier.size(40.dp)) {
                                    Icon(Icons.Default.Subtitles, contentDescription = "Subs", tint = Color.White)
                                }
                                IconButton(onClick = { showAudioSelector = true }, modifier = Modifier.size(40.dp)) {
                                    Icon(Icons.Default.Audiotrack, contentDescription = "Audio", tint = Color.White)
                                }
                                IconButton(
                                    onClick = {
                                        currentResizeMode = currentResizeMode.next()
                                        showResizeFeedback = currentResizeMode.label
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Default.AspectRatio, contentDescription = currentResizeMode.label, tint = Color.White)
                                }
                                if (pictureInPictureEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    IconButton(
                                        onClick = {
                                            showControls = false
                                            activity?.enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(android.util.Rational(16, 9)).build())
                                        },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(Icons.Default.PictureInPictureAlt, contentDescription = "PiP", tint = Color.White)
                                    }
                                }
                                IconButton(onClick = ::toggleFullscreen, modifier = Modifier.size(40.dp)) {
                                    Icon(Icons.Default.Fullscreen, contentDescription = "Enter fullscreen", tint = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            if (!isFullscreen && !isInPipMode) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 34.dp, vertical = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(title.mediaType.label.uppercase(), color = PlayrAccent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black)
                        Text(title.displayTitle, color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                        Text(video.displayEpisodeTitle, color = PlayrMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    InteractiveSeekBar(
                        positionMs = positionMs,
                        durationMs = durationMs,
                        thumbnailRetriever = thumbnailRetriever,
                        onSeek = { player.seekTo(it) },
                        onScrubStateChange = {
                            isSeekBarScrubbing = it
                            if (it) showControls = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showRemainingTime = !showRemainingTime },
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(formatDuration(positionMs), color = Color.White, style = MaterialTheme.typography.bodySmall)
                        if (showRemainingTime) {
                            Text("-${formatDuration((durationMs - positionMs).coerceAtLeast(0L))}", color = Color.White, style = MaterialTheme.typography.bodySmall)
                        } else {
                            Text(formatDuration(durationMs), color = Color.White, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    onPlayNext?.let {
                        UpNextCard(
                            title = title,
                            next = title.nextEpisodeAfter(video),
                            countdown = if (autoPlayNext) upNextCountdown else null,
                            isEnded = isEnded,
                            onPlay = it
                        )
                    }
                }
            }

            if (showAudioSelector) {
                AudioTrackSelectorDialog(
                    player = player,
                    tracks = currentTracks,
                    onDismiss = { showAudioSelector = false }
                )
            }
            if (showSpeedSelector) {
                PlaybackSpeedSelectorDialog(
                    speeds = speeds,
                    selectedIndex = speedIndex,
                    onSelect = { index ->
                        speedIndex = index
                        showSpeedSelector = false
                    },
                    onDismiss = { showSpeedSelector = false }
                )
            }
            if (showSubtitleSelector) {
                SubtitleTrackSelectorDialog(
                    player = player,
                    tracks = currentTracks,
                    onLoadExternal = { externalSubLauncher.launch(arrayOf("*/*", "application/x-subrip", "text/*")) },
                    onDismiss = { showSubtitleSelector = false }
                )
            }
        }
    }
}

@Composable
private fun EdgeLevelControl(
    icon: @Composable () -> Unit,
    fraction: Float,
    onDragStep: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(34.dp)
            .height(126.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.Black.copy(alpha = 0.38f))
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    onDragStep(dragAmount)
                }
            }
            .clickable { onDragStep(-36f) }
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        icon()
        Box(
            modifier = Modifier
                .width(5.dp)
                .weight(1f)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(fraction.coerceIn(0f, 1f))
                    .background(Color.White)
            )
        }
    }
}

@Composable
private fun PlayerCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    large: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(if (large) 76.dp else 56.dp)
            .clip(RoundedCornerShape(if (large) 38.dp else 28.dp))
            .background(if (large) PlayrAccent else Color.White.copy(alpha = if (enabled) 0.12f else 0.05f))
    ) {
        Icon(icon, contentDescription = contentDescription, tint = if (large) Color.Black else Color.White)
    }
}

@Composable
private fun QuickAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .height(72.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(PlayrPanel)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = PlayrAccent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(5.dp))
        Text(label, color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun UpNextCard(
    title: LibraryTitle,
    next: VideoItem?,
    countdown: Int?,
    isEnded: Boolean,
    onPlay: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(PlayrPanel)
            .clickable(onClick = onPlay)
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("UP NEXT", color = PlayrMuted, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF14512D)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        next?.parsed?.episode?.let { "E%02d".format(it) } ?: "NEXT",
                        color = PlayrAccentSoft,
                        fontWeight = FontWeight.Black
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(next?.displayEpisodeTitle ?: title.displayTitle, color = Color.White, fontWeight = FontWeight.Black, maxLines = 1)
                    Text(
                        countdown?.let {
                            if (isEnded) "Auto-play in ${it.coerceAtLeast(0)}s" else "Auto-play on finish"
                        } ?: "Auto-play is off",
                        color = PlayrMuted
                    )
                }
                PlayerCircleButton(Icons.Default.PlayArrow, "Play next") {
                    onPlay()
                }
            }
        }
    }
}

private fun detectSubtitleMimeType(context: Context, uri: android.net.Uri): String {
    val resolverMime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
    val displayName = runCatching {
        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else {
                null
            }
        }
    }.getOrNull() ?: uri.lastPathSegment
    return resolveSubtitleMimeType(resolverMime, displayName)
}

internal fun resolveSubtitleMimeType(mimeType: String?, fileName: String?): String {
    val normalizedMime = mimeType?.lowercase().orEmpty()
    val normalizedName = fileName?.lowercase().orEmpty()
    return when {
        normalizedMime.contains("vtt") || normalizedName.endsWith(".vtt") -> MimeTypes.TEXT_VTT
        normalizedMime.contains("ssa") || normalizedMime.contains("ass") ||
            normalizedName.endsWith(".ass") || normalizedName.endsWith(".ssa") -> MimeTypes.TEXT_SSA
        normalizedMime.contains("subrip") || normalizedMime.contains("srt") ||
            normalizedName.endsWith(".srt") -> MimeTypes.APPLICATION_SUBRIP
        else -> MimeTypes.APPLICATION_SUBRIP
    }
}

private fun formatSpeedLabel(speed: Float): String =
    if (speed % 1f == 0f) "${speed.toInt()}x" else "${speed}x"

@Composable
private fun PlaybackSpeedSelectorDialog(
    speeds: List<Float>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Playback Speed", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                speeds.forEachIndexed { index, speed ->
                    val isSelected = index == selectedIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(index) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(selectedColor = PlayrAccent)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(formatSpeedLabel(speed), color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = PlayrAccent)
            }
        },
        containerColor = PlayrPanel
    )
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

@Composable
private fun AudioTrackSelectorDialog(
    player: ExoPlayer,
    tracks: Tracks?,
    onDismiss: () -> Unit
) {
    val audioGroups = remember(tracks) {
        tracks?.groups?.filter { it.type == C.TRACK_TYPE_AUDIO } ?: emptyList()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Audio Track", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (audioGroups.isEmpty()) {
                    Text("No audio tracks available", color = Color.Gray)
                } else {
                    audioGroups.forEachIndexed { groupIndex, group ->
                        for (trackIndex in 0 until group.length) {
                            val format = group.getTrackFormat(trackIndex)
                            val isSelected = group.isTrackSelected(trackIndex)
                            val lang = format.language?.let { java.util.Locale.forLanguageTag(it).displayLanguage }
                            val label = format.label?.takeIf { it.isNotBlank() }
                                ?: lang
                                ?: "Audio Track ${groupIndex + 1}.${trackIndex + 1}"
                            val codecInfo = listOfNotNull(format.sampleMimeType?.substringAfterLast('/'), "${format.channelCount}ch").joinToString(", ")
                            val display = if (codecInfo.isNotEmpty()) "$label ($codecInfo)" else label

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        val builder = player.trackSelectionParameters.buildUpon()
                                        builder.setOverrideForType(
                                            TrackSelectionOverride(group.mediaTrackGroup, listOf(trackIndex))
                                        )
                                        player.trackSelectionParameters = builder.build()
                                        onDismiss()
                                    }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = null,
                                    colors = RadioButtonDefaults.colors(selectedColor = PlayrAccent)
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(display, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = PlayrAccent)
            }
        },
        containerColor = PlayrPanel
    )
}

@Composable
private fun SubtitleTrackSelectorDialog(
    player: ExoPlayer,
    tracks: Tracks?,
    onLoadExternal: () -> Unit,
    onDismiss: () -> Unit
) {
    val subGroups = remember(tracks) {
        tracks?.groups?.filter { it.type == C.TRACK_TYPE_TEXT } ?: emptyList()
    }
    val isDisabled = remember(player.trackSelectionParameters) {
        player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
    }
    val anySelected = remember(subGroups) {
        subGroups.any { g -> (0 until g.length).any { g.isTrackSelected(it) } }
    }
    val offSelected = isDisabled || !anySelected

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Subtitle Track", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            val builder = player.trackSelectionParameters.buildUpon()
                            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                            player.trackSelectionParameters = builder.build()
                            onDismiss()
                        }
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = offSelected,
                        onClick = null,
                        colors = RadioButtonDefaults.colors(selectedColor = PlayrAccent)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text("Turn Off Subtitles", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                }

                subGroups.forEachIndexed { groupIndex, group ->
                    for (trackIndex in 0 until group.length) {
                        val format = group.getTrackFormat(trackIndex)
                        val isSelected = !isDisabled && group.isTrackSelected(trackIndex)
                        val lang = format.language?.let { java.util.Locale.forLanguageTag(it).displayLanguage }
                        val label = format.label?.takeIf { it.isNotBlank() }
                            ?: lang
                            ?: "Subtitle ${groupIndex + 1}.${trackIndex + 1}"

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val builder = player.trackSelectionParameters.buildUpon()
                                    builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                    builder.setOverrideForType(
                                        TrackSelectionOverride(group.mediaTrackGroup, listOf(trackIndex))
                                    )
                                    player.trackSelectionParameters = builder.build()
                                    onDismiss()
                                }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(selectedColor = PlayrAccent)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(label, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.Button(
                    onClick = {
                        onDismiss()
                        onLoadExternal()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = PlayrPanelAlt)
                ) {
                    Text("+ Add external subtitle file (.srt/.vtt)", color = PlayrAccent)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = PlayrAccent)
            }
        },
        containerColor = PlayrPanel
    )
}

@Composable
private fun InteractiveSeekBar(
    positionMs: Long,
    durationMs: Long,
    thumbnailRetriever: VideoThumbnailRetriever,
    onSeek: (Long) -> Unit,
    onScrubStateChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableStateOf(0f) }
    var previewBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    val currentFraction = if (isDragging) {
        dragFraction
    } else {
        if (durationMs <= 0L) 0f else (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }

    val previewPositionMs = (currentFraction * durationMs).toLong().coerceIn(0L, durationMs)

    LaunchedEffect(isDragging, previewPositionMs, thumbnailRetriever) {
        if (isDragging) {
            val bmp = thumbnailRetriever.getThumbnail(previewPositionMs)
            if (bmp != null) {
                previewBitmap = bmp
            }
        } else {
            previewBitmap = null
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val totalWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val thumbWidthDp = 150.dp
        val thumbWidthPx = with(LocalDensity.current) { thumbWidthDp.toPx() }
        val touchXPx = currentFraction * totalWidthPx
        val clampedXPx = (touchXPx - thumbWidthPx / 2f).coerceIn(0f, (totalWidthPx - thumbWidthPx).coerceAtLeast(0f))
        val clampedXDp = with(LocalDensity.current) { clampedXPx.toDp() }

        if (isDragging) {
            Column(
                modifier = Modifier
                    .offset(x = clampedXDp, y = (-86).dp)
                    .width(thumbWidthDp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1E1E24))
                    .border(1.dp, PlayrLine, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    previewBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Preview thumbnail",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } ?: Text(
                        "Loading...",
                        color = PlayrMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Text(
                    text = formatDuration(previewPositionMs),
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .pointerInput(durationMs, onSeek) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        var frac = (down.position.x / width).coerceIn(0f, 1f)
                        isDragging = true
                        dragFraction = frac
                        onScrubStateChange(true)

                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            if (change.pressed) {
                                frac = (change.position.x / width).coerceIn(0f, 1f)
                                dragFraction = frac
                                change.consume()
                            }
                        } while (event.changes.any { it.pressed })

                        isDragging = false
                        onScrubStateChange(false)
                        val seekToMs = (frac * durationMs).toLong().coerceIn(0L, durationMs)
                        onSeek(seekToMs)
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isDragging) 6.dp else 4.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.25f))
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth(currentFraction)
                    .height(if (isDragging) 6.dp else 4.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(PlayrAccent)
            )

            val dotSize = if (isDragging) 16.dp else 12.dp
            Box(
                modifier = Modifier
                    .offset(x = with(LocalDensity.current) { (currentFraction * totalWidthPx).toDp() } - (dotSize / 2))
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(PlayrAccent)
            )
        }
    }
}

private enum class DragDirection {
    HORIZONTAL,
    VERTICAL_BRIGHTNESS,
    VERTICAL_VOLUME
}
