package io.github.abhijithreji.playr.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.abhijithreji.playr.PlayrApplication
import io.github.abhijithreji.playr.data.LibraryTitle
import io.github.abhijithreji.playr.data.PlaybackMethod
import io.github.abhijithreji.playr.data.VideoItem
import io.github.abhijithreji.playr.data.WatchProgress
import io.github.abhijithreji.playr.playback.ExternalPlayerSupport
import io.github.abhijithreji.playr.ui.viewmodel.LibraryUiState
import io.github.abhijithreji.playr.ui.viewmodel.LibraryViewModel

@Composable
fun PlayrApp() {
    val context = LocalContext.current
    val app = context.applicationContext as PlayrApplication
    val libraryViewModel: LibraryViewModel = viewModel(factory = app.container.libraryViewModelFactory)
    val uiState by libraryViewModel.uiState.collectAsStateWithLifecycle()

    val backStack = remember { mutableStateListOf<AppScreen>(AppScreen.Library) }
    val screen = backStack.lastOrNull() ?: AppScreen.Library
    val libraryGridState = rememberLazyGridState()
    var isPush by remember { mutableStateOf(true) }
    var miniPlayer by remember { mutableStateOf<NowPlaying?>(null) }

    fun navigateTo(newScreen: AppScreen) {
        if (backStack.lastOrNull() != newScreen) {
            isPush = true
            if (newScreen is AppScreen.Player && backStack.lastOrNull() is AppScreen.Player) {
                backStack[backStack.lastIndex] = newScreen
            } else {
                backStack.add(newScreen)
            }
        }
    }

    fun navigateToRootTab(tabScreen: AppScreen) {
        if (backStack.lastOrNull() == tabScreen) return
        val currentIdx = rootTabIndex(backStack.lastOrNull())
        val targetIdx = rootTabIndex(tabScreen)
        isPush = targetIdx >= currentIdx
        backStack.clear()
        backStack.add(AppScreen.Library)
        if (tabScreen != AppScreen.Library) {
            backStack.add(tabScreen)
        }
    }

    fun navigateBack() {
        if (backStack.size > 1) {
            isPush = false
            backStack.removeAt(backStack.lastIndex)
        }
    }

    fun navigateToRoot() {
        isPush = false
        backStack.clear()
        backStack.add(AppScreen.Library)
    }

    fun playVideo(
        title: LibraryTitle,
        video: VideoItem,
        autoPlay: Boolean = uiState.autoPlayOnOpen,
        showDetails: Boolean = false
    ) {
        miniPlayer = NowPlaying(title.id, video.id)
        when (uiState.playbackMethod) {
            PlaybackMethod.BUILT_IN -> navigateTo(
                AppScreen.Player(
                    titleId = title.id,
                    videoId = video.id,
                    autoPlay = autoPlay,
                    showDetails = showDetails
                )
            )
            PlaybackMethod.ALWAYS_ASK -> {
                if (!ExternalPlayerSupport.launchChooser(context, video.uri)) {
                    libraryViewModel.setScanError("No compatible external player found")
                    navigateTo(AppScreen.Player(title.id, video.id, autoPlay, showDetails))
                }
            }
            PlaybackMethod.SPECIFIC_APP -> {
                val pkg = uiState.selectedExternalPackage
                val launched = pkg != null && ExternalPlayerSupport.launchSpecific(context, video.uri, pkg)
                if (!launched) {
                    libraryViewModel.setScanError("Selected external player is not available")
                    navigateTo(AppScreen.Player(title.id, video.id, autoPlay, showDetails))
                }
            }
        }
    }

    fun openTitle(title: LibraryTitle) {
        if (uiState.playbackMethod == PlaybackMethod.BUILT_IN) {
            playVideo(
                title = title,
                video = title.resumeVideo(uiState),
                autoPlay = uiState.autoPlayOnOpen,
                showDetails = false
            )
        } else {
            navigateTo(AppScreen.Detail(title.id))
        }
    }

    fun openTitleDetails(title: LibraryTitle, video: VideoItem = title.resumeVideo(uiState)) {
        if (uiState.playbackMethod == PlaybackMethod.BUILT_IN) {
            navigateTo(AppScreen.Player(title.id, video.id, autoPlay = false, showDetails = true))
        } else {
            navigateTo(AppScreen.Detail(title.id))
        }
    }

    fun shareVideo(video: VideoItem) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "video/*"
            putExtra(Intent.EXTRA_STREAM, video.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share video"))
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching { context.applicationContext.contentResolver.takePersistableUriPermission(uri, flags) }
            navigateToRoot()
            libraryViewModel.setRootFolderAndScan(uri)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) libraryViewModel.exportBackup(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) libraryViewModel.importBackup(uri)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = PlayrBg,
        contentColor = PlayrText
    ) {
        val visibleTitles = uiState.visibleTitles()
        val libraryTitles = uiState.filteredAndSortedLibraryTitles()
        val latestAddedAt = visibleTitles.mapNotNull { it.addedAtMs }.maxOrNull()
        val activeRootTab = when (screen) {
            AppScreen.Library -> BottomTab.LIBRARY
            AppScreen.Search -> BottomTab.SEARCH
            AppScreen.Settings -> BottomTab.SETTINGS
            else -> null
        }
        var lastRootTab by remember { mutableStateOf(BottomTab.LIBRARY) }
        if (activeRootTab != null) {
            lastRootTab = activeRootTab
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PlayrBg)
        ) {
            AnimatedContent(
                targetState = screen,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(PlayrBg),
                transitionSpec = {
                    val fromTab = rootTabIndex(initialState)
                    val toTab = rootTabIndex(targetState)
                    val isRootTransition = fromTab >= 0 && toTab >= 0
                    if (isRootTransition) {
                        val forward = toTab > fromTab
                        val slideOffset: (Int) -> Int = { if (forward) it / 6 else -it / 6 }
                        val exitOffset: (Int) -> Int = { if (forward) -it / 6 else it / 6 }
                        (slideInHorizontally(tween(220, easing = FastOutSlowInEasing), slideOffset) + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(tween(220, easing = FastOutSlowInEasing), exitOffset) + fadeOut(tween(160)))
                    } else if (isPush) {
                        (slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(180))) togetherWith
                            slideOutHorizontally(tween(280, easing = FastOutSlowInEasing)) { -it / 4 }
                    } else {
                        slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { -it / 4 } togetherWith
                            (slideOutHorizontally(tween(280, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(180)))
                    }
                },
                label = "ScreenTransition"
            ) { activeScreen ->
                when (activeScreen) {
                    AppScreen.Library -> LibraryScreen(
                        gridState = libraryGridState,
                        rootUri = uiState.rootUri,
                        titles = libraryTitles,
                        allTitles = visibleTitles,
                        latestAddedAt = latestAddedAt,
                        selectedFilter = uiState.selectedFilter,
                        selectedSort = uiState.selectedSort,
                        uiState = uiState,
                        isScanning = uiState.isScanning,
                        scanMessage = uiState.scanMessage,
                        scanError = uiState.scanError,
                        miniPlayer = miniPlayer?.resolve(uiState.titles),
                        onFilterChange = libraryViewModel::setFilter,
                        onSortChange = libraryViewModel::setSort,
                        onChooseFolder = { folderPicker.launch(uiState.rootUri) },
                        onOpenSearch = { navigateToRootTab(AppScreen.Search) },
                        onOpenSettings = { navigateToRootTab(AppScreen.Settings) },
                        onOpenTitle = ::openTitle,
                        onPlayVideo = { t, v -> playVideo(t, v) },
                        onTitleAction = { title, action ->
                            when (action) {
                                TitleQuickAction.MARK_WATCHED -> libraryViewModel.markVideosWatched(title.videos)
                                TitleQuickAction.MARK_UNWATCHED -> libraryViewModel.clearTitleProgress(title)
                                TitleQuickAction.REMOVE_CONTINUE -> libraryViewModel.clearTitleProgress(title)
                                TitleQuickAction.TOGGLE_FAVORITE -> libraryViewModel.toggleFavorite(title.id)
                            }
                        },
                        onCategoryChange = libraryViewModel::setTitleCategory,
                        onResetCategory = libraryViewModel::resetTitleCategory,
                        onCloseMiniPlayer = { miniPlayer = null }
                    )

                    AppScreen.Search -> {
                        BackHandler { navigateBack() }
                        SearchScreen(
                            query = uiState.searchQuery,
                            titles = uiState.searchResults(),
                            uiState = uiState,
                            onQueryChange = libraryViewModel::setSearchQuery,
                            onBack = ::navigateBack,
                            onOpenTitle = ::openTitle,
                            onOpenLibrary = { navigateToRootTab(AppScreen.Library) },
                            onOpenSettings = { navigateToRootTab(AppScreen.Settings) }
                        )
                    }

                    is AppScreen.Detail -> {
                        BackHandler { navigateBack() }
                        val title = uiState.titles.firstOrNull { it.id == activeScreen.titleId && !uiState.isHidden(it.id) }
                        if (title == null) {
                            LaunchedEffect(activeScreen.titleId) { navigateBack() }
                        } else {
                            DetailScreen(
                                title = title,
                                uiState = uiState,
                                onBack = ::navigateBack,
                                onRenameTitle = { libraryViewModel.renameTitle(title.id, it) },
                                onCategoryChange = { libraryViewModel.setTitleCategory(title.id, it) },
                                onResetCategory = { libraryViewModel.resetTitleCategory(title.id) },
                                onRenameCategory = { libraryViewModel.setCategoryLabel(title.id, it) },
                                onRemoveFromLibrary = {
                                    libraryViewModel.hideTitle(title) {
                                        if (miniPlayer?.titleId == title.id) miniPlayer = null
                                        navigateBack()
                                    }
                                },
                                onDeleteFiles = {
                                    libraryViewModel.deleteTitleFiles(title) {
                                        if (miniPlayer?.titleId == title.id) miniPlayer = null
                                        navigateBack()
                                    }
                                },
                                onRefetchMetadata = { libraryViewModel.fetchMetadataFor(listOf(title), force = true) },
                                onSearchMetadata = libraryViewModel::searchTmdb,
                                onApplyMetadata = { libraryViewModel.applyMetadata(title.id, it) },
                                onShare = { shareVideo(title.resumeVideo(uiState)) },
                                onMarkSeasonWatched = { season ->
                                    libraryViewModel.markVideosWatched(title.videos.filter { (it.parsed.season ?: 0) == season })
                                },
                                onPlayVideo = { playVideo(title, it) }
                            )
                        }
                    }

                    is AppScreen.Player -> {
                        val title = uiState.titles.firstOrNull { it.id == activeScreen.titleId }
                        val video = title?.videos?.firstOrNull { it.id == activeScreen.videoId }
                        if (title == null || video == null) {
                            LaunchedEffect(activeScreen.titleId, activeScreen.videoId) { navigateBack() }
                        } else {
                            BackHandler {
                                miniPlayer = NowPlaying(title.id, video.id)
                                navigateBack()
                            }
                            val launchProgress = remember(video.id) { uiState.getProgress(video.id) }
                            PlayerScreen(
                                title = title,
                                video = video,
                                allLibraryTitles = visibleTitles,
                                uiState = uiState,
                                initialProgress = launchProgress,
                                seekIncrementMs = uiState.seekIncrementMs,
                                autoPlayNext = uiState.autoPlayNext,
                                keepScreenAwake = uiState.keepScreenAwake,
                                pictureInPictureEnabled = uiState.pictureInPictureEnabled,
                                sleepTimerMinutes = uiState.sleepTimerMinutes,
                                initialAutoPlay = activeScreen.autoPlay,
                                initialShowDetails = activeScreen.showDetails,
                                onBack = {
                                    miniPlayer = NowPlaying(title.id, video.id)
                                    navigateBack()
                                },
                                onProgress = { positionMs, durationMs ->
                                    libraryViewModel.saveProgress(video.id, positionMs, durationMs)
                                },
                                onSelectVideo = { playVideo(title, it, autoPlay = true, showDetails = false) },
                                onSelectRelatedTitle = { related ->
                                    playVideo(
                                        title = related,
                                        video = related.resumeVideo(uiState),
                                        autoPlay = uiState.autoPlayOnOpen,
                                        showDetails = false
                                    )
                                },
                                onPlayNext = title.nextEpisodeAfter(video)?.let { next ->
                                    { playVideo(title, next, autoPlay = true, showDetails = false) }
                                },
                                onPlayPrevious = title.previousEpisodeBefore(video)?.let { previous ->
                                    { playVideo(title, previous, autoPlay = true, showDetails = false) }
                                },
                                onToggleFavorite = { libraryViewModel.toggleFavorite(title.id) },
                                onShare = { shareVideo(video) },
                                onOpenExternal = {
                                    if (!ExternalPlayerSupport.launchChooser(context, video.uri)) {
                                        libraryViewModel.setScanError("No compatible external player found")
                                    }
                                },
                                onRenameTitle = { libraryViewModel.renameTitle(title.id, it) },
                                onRenameCategoryLabel = { libraryViewModel.setCategoryLabel(title.id, it) },
                                onCategoryChange = { libraryViewModel.setTitleCategory(title.id, it) },
                                onResetCategory = { libraryViewModel.resetTitleCategory(title.id) },
                                onRefetchMetadata = { libraryViewModel.fetchMetadataFor(listOf(title), force = true) },
                                onSearchMetadata = libraryViewModel::searchTmdb,
                                onApplyMetadata = { libraryViewModel.applyMetadata(title.id, it) },
                                onMarkSeasonWatched = { season ->
                                    libraryViewModel.markVideosWatched(title.videos.filter { (it.parsed.season ?: 0) == season })
                                },
                                onRemoveFromLibrary = {
                                    libraryViewModel.hideTitle(title) {
                                        if (miniPlayer?.titleId == title.id) miniPlayer = null
                                        navigateBack()
                                    }
                                },
                                onDeleteFiles = {
                                    libraryViewModel.deleteTitleFiles(title) {
                                        if (miniPlayer?.titleId == title.id) miniPlayer = null
                                        navigateBack()
                                    }
                                },
                                onAutoPlayNextChange = libraryViewModel::setAutoPlayNext,
                                onKeepScreenAwakeChange = libraryViewModel::setKeepScreenAwake,
                                onSleepTimerChange = libraryViewModel::setSleepTimerMinutes
                            )
                        }
                    }

                    AppScreen.Settings -> {
                        BackHandler { navigateBack() }
                        SettingsScreen(
                            rootUri = uiState.rootUri,
                            titles = visibleTitles,
                            uiState = uiState,
                            seekIncrementMs = uiState.seekIncrementMs,
                            autoPlayOnOpen = uiState.autoPlayOnOpen,
                            autoPlayNext = uiState.autoPlayNext,
                            keepScreenAwake = uiState.keepScreenAwake,
                            pictureInPictureEnabled = uiState.pictureInPictureEnabled,
                            sleepTimerMinutes = uiState.sleepTimerMinutes,
                            playbackMethod = uiState.playbackMethod,
                            externalApps = uiState.externalApps,
                            selectedExternalPackage = uiState.selectedExternalPackage,
                            onBack = ::navigateBack,
                            onOpenLibrary = { navigateToRootTab(AppScreen.Library) },
                            onOpenSearch = { navigateToRootTab(AppScreen.Search) },
                            onChooseFolder = { folderPicker.launch(uiState.rootUri) },
                            onRescan = libraryViewModel::rescan,
                            onRestoreRemoved = libraryViewModel::restoreRemovedTitles,
                            onClearFolder = {
                                libraryViewModel.clearRootFolder()
                                navigateToRoot()
                            },
                            onSeekIncrementChange = libraryViewModel::setSeekIncrementMs,
                            onAutoPlayOnOpenChange = libraryViewModel::setAutoPlayOnOpen,
                            onAutoPlayNextChange = libraryViewModel::setAutoPlayNext,
                            onKeepScreenAwakeChange = libraryViewModel::setKeepScreenAwake,
                            onPictureInPictureChange = libraryViewModel::setPictureInPictureEnabled,
                            onSleepTimerChange = libraryViewModel::setSleepTimerMinutes,
                            onPlaybackMethodChange = libraryViewModel::setPlaybackMethod,
                            onExternalAppSelected = libraryViewModel::selectExternalApp,
                            onExportBackup = { exportLauncher.launch("playr-backup.json") },
                            onImportBackup = { importLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
                            onOpenHistory = { navigateTo(AppScreen.History) },
                            onOpenStorage = {
                                libraryViewModel.clearScanError()
                                navigateTo(AppScreen.Storage)
                            },
                            onOpenLicenses = { navigateTo(AppScreen.Licenses) },
                            onPlayVideo = { t, v -> playVideo(t, v) }
                        )
                    }

                    AppScreen.Storage -> {
                        BackHandler { navigateBack() }
                        StorageOverviewScreen(
                            titles = visibleTitles,
                            errorMessage = uiState.scanError,
                            onBack = {
                                libraryViewModel.clearScanError()
                                navigateBack()
                            },
                            onDeleteVideo = { video ->
                                libraryViewModel.deleteSingleVideo(video) {
                                    if (miniPlayer?.videoId == video.id) miniPlayer = null
                                }
                            }
                        )
                    }

                    AppScreen.History -> {
                        BackHandler { navigateBack() }
                        HistoryScreen(
                            titles = visibleTitles,
                            uiState = uiState,
                            onBack = ::navigateBack,
                            onPlayVideo = { t, v -> playVideo(t, v) },
                            onOpenDetail = { t, v -> openTitleDetails(t, v) },
                            onClearAllHistory = libraryViewModel::clearAllHistory,
                            onRemoveFromHistory = { video -> libraryViewModel.clearVideoProgress(video.id) }
                        )
                    }

                    AppScreen.Licenses -> {
                        BackHandler { navigateBack() }
                        LicensesScreen(onBack = ::navigateBack)
                    }
                }
            }

            AnimatedVisibility(
                visible = activeRootTab != null,
                enter = slideInVertically(tween(220)) { it } + fadeIn(tween(180)),
                exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(140))
            ) {
                BottomNavigationBar(
                    active = lastRootTab,
                    onLibrary = { navigateToRootTab(AppScreen.Library) },
                    onSearch = { navigateToRootTab(AppScreen.Search) },
                    onSettings = { navigateToRootTab(AppScreen.Settings) }
                )
            }
        }
    }
}

private fun rootTabIndex(screen: AppScreen?): Int = when (screen) {
    AppScreen.Library -> 0
    AppScreen.Search -> 1
    AppScreen.Settings -> 2
    else -> -1
}

internal fun LibraryTitle.bestProgress(uiState: LibraryUiState): WatchProgress =
    videos
        .map { uiState.getProgress(it.id) }
        .filter { it.updatedAtMs > 0L }
        .maxByOrNull { it.updatedAtMs }
        ?: WatchProgress()

internal fun LibraryTitle.resumeVideo(uiState: LibraryUiState): VideoItem =
    videos.maxByOrNull { uiState.getProgress(it.id).updatedAtMs } ?: videos.first()

internal fun LibraryTitle.nextEpisodeAfter(video: VideoItem): VideoItem? {
    val index = videos.indexOfFirst { it.id == video.id }
    return videos.getOrNull(index + 1)
}

internal fun LibraryTitle.previousEpisodeBefore(video: VideoItem): VideoItem? {
    val index = videos.indexOfFirst { it.id == video.id }
    return if (index > 0) videos[index - 1] else null
}

private fun NowPlaying.resolve(titles: List<LibraryTitle>): ResolvedNowPlaying? {
    val title = titles.firstOrNull { it.id == titleId } ?: return null
    val video = title.videos.firstOrNull { it.id == videoId } ?: return null
    return ResolvedNowPlaying(title, video)
}

internal data class ResolvedNowPlaying(
    val title: LibraryTitle,
    val video: VideoItem
)

private data class NowPlaying(
    val titleId: String,
    val videoId: String
)

private sealed interface AppScreen {
    data object Library : AppScreen
    data object Search : AppScreen
    data class Detail(val titleId: String) : AppScreen
    data class Player(
        val titleId: String,
        val videoId: String,
        val autoPlay: Boolean = true,
        val showDetails: Boolean = false
    ) : AppScreen
    data object Settings : AppScreen
    data object History : AppScreen
    data object Storage : AppScreen
    data object Licenses : AppScreen
}
