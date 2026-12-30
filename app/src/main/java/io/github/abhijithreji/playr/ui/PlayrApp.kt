package io.github.abhijithreji.playr.ui

import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import io.github.abhijithreji.playr.data.ExternalVideoApp
import io.github.abhijithreji.playr.data.LibraryCategory
import io.github.abhijithreji.playr.data.LibraryFilter
import io.github.abhijithreji.playr.data.LibrarySort
import io.github.abhijithreji.playr.data.LibraryTitle
import io.github.abhijithreji.playr.data.PlaybackMethod
import io.github.abhijithreji.playr.data.PreferenceStore
import io.github.abhijithreji.playr.data.SafMediaScanner
import io.github.abhijithreji.playr.data.TmdbClient
import io.github.abhijithreji.playr.data.VideoItem
import io.github.abhijithreji.playr.playback.ExternalPlayerSupport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PlayrApp() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val preferenceStore = remember { PreferenceStore(appContext) }
    val scanner = remember { SafMediaScanner(appContext.contentResolver, preferenceStore) }
    val tmdbClient = remember { TmdbClient() }

    var rootUri by remember { mutableStateOf(preferenceStore.getRootUri()) }
    var titles by remember { mutableStateOf<List<LibraryTitle>>(emptyList()) }
    var selectedFilter by remember { mutableStateOf(LibraryFilter.ALL) }
    var selectedSort by remember { mutableStateOf(LibrarySort.RECENTLY_ADDED) }
    var searchQuery by remember { mutableStateOf("") }
    var isScanning by remember { mutableStateOf(false) }
    var scanMessage by remember { mutableStateOf<String?>(null) }
    var scanError by remember { mutableStateOf<String?>(null) }
    val backStack = remember { mutableStateListOf<AppScreen>(AppScreen.Library) }
    val screen = backStack.lastOrNull() ?: AppScreen.Library
    val libraryGridState = rememberLazyGridState()
    var isPush by remember { mutableStateOf(true) }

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

    var progressVersion by remember { mutableIntStateOf(0) }
    var metadataVersion by remember { mutableIntStateOf(0) }
    var externalApps by remember { mutableStateOf<List<ExternalVideoApp>>(emptyList()) }
    var playbackMethod by remember { mutableStateOf(preferenceStore.getPlaybackMethod()) }
    var selectedExternalPackage by remember { mutableStateOf(preferenceStore.getSpecificPlayerPackage()) }
    var miniPlayer by remember { mutableStateOf<NowPlaying?>(null) }

    fun visibleTitles(source: List<LibraryTitle> = titles): List<LibraryTitle> =
        source.filterNot { preferenceStore.isHidden(it.id) }

    fun sortTitles(source: List<LibraryTitle>): List<LibraryTitle> {
        val sorted = when (selectedSort) {
            LibrarySort.NAME -> source.sortedBy { it.displayTitle.lowercase() }
            LibrarySort.RECENTLY_ADDED -> source.sortedByDescending { it.addedAtMs ?: 0L }
            LibrarySort.RECENTLY_WATCHED -> source.sortedByDescending { title ->
                title.videos.maxOfOrNull { preferenceStore.getProgress(it.id).updatedAtMs } ?: 0L
            }
        }
        return sorted.sortedByDescending { preferenceStore.isFavorite(it.id) }
    }

    fun fetchMetadataFor(source: List<LibraryTitle>, force: Boolean = false) {
        scope.launch {
            source.forEach { title ->
                if (!force && preferenceStore.getMetadata(title.id) != null) return@forEach
                runCatching { tmdbClient.fetchMetadata(title) }
                    .getOrNull()
                    ?.let {
                        preferenceStore.setMetadata(title.id, it)
                        metadataVersion += 1
                    }
            }
        }
    }

    fun scan(uri: Uri) {
        scope.launch {
            isScanning = true
            scanError = null
            scanMessage = "Scanning library"
            val result = runCatching { scanner.scan(uri) }
            result
                .onSuccess {
                    titles = it
                    scanMessage = null
                    fetchMetadataFor(visibleTitles(it))
                }
                .onFailure {
                    scanError = it.message ?: "Could not scan this folder"
                    scanMessage = null
                }
            isScanning = false
        }
    }

    fun playVideo(
        title: LibraryTitle,
        video: VideoItem,
        autoPlay: Boolean = preferenceStore.getAutoPlayOnOpen(),
        showDetails: Boolean = false
    ) {
        miniPlayer = NowPlaying(title.id, video.id)
        when (playbackMethod) {
            PlaybackMethod.BUILT_IN -> navigateTo(
                AppScreen.Player(
                    titleId = title.id,
                    videoId = video.id,
                    autoPlay = autoPlay,
                    showDetails = showDetails
                )
            )
            PlaybackMethod.ALWAYS_ASK -> {
                val launched = ExternalPlayerSupport.launchChooser(context, video.uri)
                if (!launched) {
                    scanError = "No compatible external player found"
                    navigateTo(
                        AppScreen.Player(
                            titleId = title.id,
                            videoId = video.id,
                            autoPlay = autoPlay,
                            showDetails = showDetails
                        )
                    )
                }
            }
            PlaybackMethod.SPECIFIC_APP -> {
                val packageName = selectedExternalPackage
                val launched = packageName != null && ExternalPlayerSupport.launchSpecific(context, video.uri, packageName)
                if (!launched) {
                    scanError = "Selected external player is not available"
                    navigateTo(
                        AppScreen.Player(
                            titleId = title.id,
                            videoId = video.id,
                            autoPlay = autoPlay,
                            showDetails = showDetails
                        )
                    )
                }
            }
        }
    }

    fun openTitle(title: LibraryTitle) {
        if (playbackMethod == PlaybackMethod.BUILT_IN) {
            playVideo(
                title = title,
                video = title.resumeVideo(preferenceStore),
                autoPlay = preferenceStore.getAutoPlayOnOpen(),
                showDetails = false
            )
        } else {
            navigateTo(AppScreen.Detail(title.id))
        }
    }

    fun openTitleDetails(title: LibraryTitle, video: VideoItem = title.resumeVideo(preferenceStore)) {
        if (playbackMethod == PlaybackMethod.BUILT_IN) {
            navigateTo(
                AppScreen.Player(
                    titleId = title.id,
                    videoId = video.id,
                    autoPlay = false,
                    showDetails = true
                )
            )
        } else {
            navigateTo(AppScreen.Detail(title.id))
        }
    }

    fun setTitleCategory(titleId: String, category: LibraryCategory) {
        preferenceStore.setCategory(titleId, category)
        titles = titles.map { if (it.id == titleId) it.copy(category = category) else it }
    }

    fun resetTitleCategory(titleId: String) {
        preferenceStore.removeCategory(titleId)
        titles = titles.map {
            if (it.id == titleId) {
                val autoCat = if (it.mediaType == io.github.abhijithreji.playr.data.MediaType.MOVIE) LibraryCategory.MOVIE else LibraryCategory.SERIES
                it.copy(category = autoCat)
            } else {
                it
            }
        }
    }

    fun renameTitle(titleId: String, newTitle: String) {
        val cleaned = newTitle.trim()
        if (cleaned.isBlank()) return
        preferenceStore.setTitleOverride(titleId, cleaned)
        titles = titles.map { if (it.id == titleId) it.copy(displayTitle = cleaned) else it }
        metadataVersion += 1
    }

    fun markVideosWatched(videos: List<VideoItem>) {
        videos.forEach { video ->
            val cachedDur = io.github.abhijithreji.playr.playback.VideoFrameCache.peekInfo(video.uri.toString())?.durationMs
            val duration = preferenceStore.getProgress(video.id).durationMs.takeIf { it > 1_000L }
                ?: cachedDur?.takeIf { it > 0L }
                ?: 1L
            preferenceStore.setProgress(video.id, duration, duration)
        }
        progressVersion += 1
    }

    fun markTitleWatched(title: LibraryTitle) {
        markVideosWatched(title.videos)
    }

    fun clearTitleProgress(title: LibraryTitle) {
        title.videos.forEach { preferenceStore.clearProgress(it.id) }
        progressVersion += 1
    }

    fun removeTitleFromLibrary(title: LibraryTitle) {
        preferenceStore.setHidden(title.id, true)
        titles = titles.filterNot { it.id == title.id }
        if (screen is AppScreen.Detail) navigateBack()
    }

    fun deleteTitleFiles(title: LibraryTitle) {
        scope.launch {
            isScanning = true
            scanError = null
            val outcome = withContext(Dispatchers.IO) {
                val deletedVideos = mutableListOf<VideoItem>()
                val failedNames = mutableListOf<String>()
                title.videos.forEach { video ->
                    val deleted = runCatching {
                        deleteDocumentOrFile(appContext.contentResolver, video.uri)
                    }.getOrDefault(false)
                    if (deleted) {
                        deletedVideos += video
                    } else {
                        failedNames += video.displayName
                    }
                }
                deletedVideos to failedNames
            }
            val (deletedVideos, failedNames) = outcome
            if (deletedVideos.isNotEmpty()) {
                deletedVideos.forEach { video ->
                    preferenceStore.clearProgress(video.id)
                    if (miniPlayer?.videoId == video.id) {
                        miniPlayer = null
                    }
                }
                progressVersion += 1
            }
            if (failedNames.isEmpty()) {
                scanMessage = "Deleted ${deletedVideos.size} file(s)"
                rootUri?.let { scan(it) }
                navigateToRoot()
            } else {
                scanMessage = if (deletedVideos.isNotEmpty()) "Deleted ${deletedVideos.size} file(s)" else null
                scanError = "Could not delete ${failedNames.size} file(s): ${failedNames.joinToString()}"
                if (deletedVideos.isNotEmpty()) {
                    rootUri?.let { scan(it) }
                }
            }
            isScanning = false
        }
    }

    fun deleteSingleVideo(video: VideoItem) {
        scope.launch {
            isScanning = true
            scanError = null
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val deleted = deleteDocumentOrFile(appContext.contentResolver, video.uri)
                    if (!deleted) {
                        error("Could not delete ${video.displayName}")
                    }
                }
            }
            result
                .onSuccess {
                    preferenceStore.clearProgress(video.id)
                    progressVersion += 1
                    if (miniPlayer?.videoId == video.id) {
                        miniPlayer = null
                    }
                    titles = titles.mapNotNull { title ->
                        if (title.videos.none { it.id == video.id }) {
                            title
                        } else {
                            val remainingVideos = title.videos.filterNot { it.id == video.id }
                            if (remainingVideos.isEmpty()) null else title.copy(videos = remainingVideos)
                        }
                    }
                    scanMessage = "Deleted ${video.displayName}"
                }
                .onFailure {
                    scanError = it.message ?: "Could not delete ${video.displayName}"
                }
            isScanning = false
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
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(uri, flags)
            }
            preferenceStore.setRootUri(uri)
            preferenceStore.clearAllHidden()
            rootUri = uri
            navigateToRoot()
            scan(uri)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                appContext.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                    it.write(preferenceStore.exportJson())
                }
            }.onSuccess {
                scanMessage = "Backup exported"
            }.onFailure {
                scanError = it.message ?: "Could not export backup"
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val payload = appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                preferenceStore.importJson(payload)
            }.onSuccess {
                progressVersion += 1
                rootUri?.let { scan(it) }
                scanMessage = "Backup restored"
            }.onFailure {
                scanError = it.message ?: "Could not restore backup"
            }
        }
    }

    LaunchedEffect(Unit) {
        externalApps = ExternalPlayerSupport.findVideoApps(context)
        rootUri?.let { scan(it) }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = PlayrBg
    ) {
        val libraryTitles = sortTitles(
            visibleTitles()
                .filter { it.matchesFilter(selectedFilter) }
        )
        val latestAddedAt = visibleTitles().mapNotNull { it.addedAtMs }.maxOrNull()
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

        androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = screen,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    val fromTab = rootTabIndex(initialState)
                    val toTab = rootTabIndex(targetState)
                    val isRootTransition = fromTab >= 0 && toTab >= 0
                    if (isRootTransition) {
                        val forward = toTab > fromTab
                        val slideOffset: (Int) -> Int = { fullWidth ->
                            if (forward) fullWidth / 6 else -fullWidth / 6
                        }
                        val exitOffset: (Int) -> Int = { fullWidth ->
                            if (forward) -fullWidth / 6 else fullWidth / 6
                        }
                        (androidx.compose.animation.slideInHorizontally(
                            animationSpec = androidx.compose.animation.core.tween(
                                durationMillis = 220,
                                easing = androidx.compose.animation.core.FastOutSlowInEasing
                            ),
                            initialOffsetX = slideOffset
                        ) + androidx.compose.animation.fadeIn(
                            animationSpec = androidx.compose.animation.core.tween(200)
                        )) togetherWith (androidx.compose.animation.slideOutHorizontally(
                            animationSpec = androidx.compose.animation.core.tween(
                                durationMillis = 220,
                                easing = androidx.compose.animation.core.FastOutSlowInEasing
                            ),
                            targetOffsetX = exitOffset
                        ) + androidx.compose.animation.fadeOut(
                            animationSpec = androidx.compose.animation.core.tween(160)
                        ))
                    } else if (isPush) {
                        (androidx.compose.animation.slideInHorizontally(
                            animationSpec = androidx.compose.animation.core.tween(280, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                        ) { it } + androidx.compose.animation.fadeIn(
                            animationSpec = androidx.compose.animation.core.tween(180)
                        )) togetherWith androidx.compose.animation.slideOutHorizontally(
                            animationSpec = androidx.compose.animation.core.tween(280, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                        ) { -it / 4 }
                    } else {
                        androidx.compose.animation.slideInHorizontally(
                            animationSpec = androidx.compose.animation.core.tween(280, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                        ) { -it / 4 } togetherWith (androidx.compose.animation.slideOutHorizontally(
                            animationSpec = androidx.compose.animation.core.tween(280, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                        ) { it } + androidx.compose.animation.fadeOut(
                            animationSpec = androidx.compose.animation.core.tween(180)
                        ))
                    }
                },
                label = "ScreenTransition"
            ) { activeScreen ->
            when (activeScreen) {
            AppScreen.Library -> LibraryScreen(
                gridState = libraryGridState,
                rootUri = rootUri,
                titles = libraryTitles,
                allTitles = visibleTitles(),
                latestAddedAt = latestAddedAt,
                selectedFilter = selectedFilter,
                selectedSort = selectedSort,
                preferenceStore = preferenceStore,
                progressVersion = progressVersion,
                metadataVersion = metadataVersion,
                isScanning = isScanning,
                scanMessage = scanMessage,
                scanError = scanError,
                miniPlayer = miniPlayer?.resolve(titles),
                onFilterChange = { selectedFilter = it },
                onSortChange = { selectedSort = it },
                onChooseFolder = { folderPicker.launch(rootUri) },
                onOpenSearch = { navigateToRootTab(AppScreen.Search) },
                onOpenSettings = { navigateToRootTab(AppScreen.Settings) },
                onOpenTitle = ::openTitle,
                onPlayVideo = { t, v -> playVideo(t, v) },
                onTitleAction = { title, action ->
                    when (action) {
                        TitleQuickAction.MARK_WATCHED -> markTitleWatched(title)
                        TitleQuickAction.MARK_UNWATCHED -> clearTitleProgress(title)
                        TitleQuickAction.REMOVE_CONTINUE -> clearTitleProgress(title)
                        TitleQuickAction.TOGGLE_FAVORITE -> {
                            preferenceStore.setFavorite(title.id, !preferenceStore.isFavorite(title.id))
                            progressVersion += 1
                        }
                    }
                },
                onCategoryChange = ::setTitleCategory,
                onResetCategory = ::resetTitleCategory,
                onCloseMiniPlayer = { miniPlayer = null }
            )

            AppScreen.Search -> {
                BackHandler { navigateBack() }
                SearchScreen(
                query = searchQuery,
                titles = sortTitles(
                    visibleTitles()
                        .filter { it.displayTitle.contains(searchQuery, ignoreCase = true) }
                ),
                preferenceStore = preferenceStore,
                progressVersion = progressVersion,
                metadataVersion = metadataVersion,
                onQueryChange = { searchQuery = it },
                onBack = { navigateBack() },
                onOpenTitle = ::openTitle,
                onOpenLibrary = { navigateToRootTab(AppScreen.Library) },
                onOpenSettings = { navigateToRootTab(AppScreen.Settings) }
            )
            }

            is AppScreen.Detail -> {
                BackHandler { navigateBack() }
                val title = titles.firstOrNull { it.id == activeScreen.titleId && !preferenceStore.isHidden(it.id) }
                if (title == null) {
                    LaunchedEffect(activeScreen.titleId) {
                        navigateBack()
                    }
                } else {
                    DetailScreen(
                        title = title,
                        preferenceStore = preferenceStore,
                        progressVersion = progressVersion,
                        metadataVersion = metadataVersion,
                        onBack = { navigateBack() },
                        onRenameTitle = { renameTitle(title.id, it) },
                        onCategoryChange = { setTitleCategory(title.id, it) },
                        onResetCategory = { resetTitleCategory(title.id) },
                        onRenameCategory = { label ->
                            preferenceStore.setCategoryLabel(title.id, label)
                            progressVersion += 1
                        },
                        onRemoveFromLibrary = { removeTitleFromLibrary(title) },
                        onDeleteFiles = { deleteTitleFiles(title) },
                        onRefetchMetadata = {
                            fetchMetadataFor(listOf(title), force = true)
                            scanMessage = "Refreshing metadata"
                        },
                        onSearchMetadata = { keyword, page, callback ->
                            scope.launch {
                                val result = runCatching { tmdbClient.searchMulti(keyword, page) }
                                callback(result)
                            }
                        },
                        onApplyMetadata = { selected ->
                            scope.launch {
                                val enriched = runCatching { tmdbClient.enrichWithDetails(selected) }.getOrDefault(selected)
                                preferenceStore.setMetadata(title.id, enriched)
                                metadataVersion += 1
                            }
                        },
                        onShare = { shareVideo(title.resumeVideo(preferenceStore)) },
                        onMarkSeasonWatched = { season ->
                            markVideosWatched(title.videos.filter { (it.parsed.season ?: 0) == season })
                        },
                        onPlayVideo = { playVideo(title, it) }
                    )
                }
            }

            is AppScreen.Player -> {
                val title = titles.firstOrNull { it.id == activeScreen.titleId }
                val video = title?.videos?.firstOrNull { it.id == activeScreen.videoId }
                if (title == null || video == null) {
                    LaunchedEffect(activeScreen.titleId, activeScreen.videoId) {
                        navigateBack()
                    }
                } else {
                    BackHandler {
                        miniPlayer = NowPlaying(title.id, video.id)
                        navigateBack()
                    }
                    PlayerScreen(
                        title = title,
                        video = video,
                        allLibraryTitles = visibleTitles(),
                        preferenceStore = preferenceStore,
                        progressVersion = progressVersion,
                        metadataVersion = metadataVersion,
                        initialProgress = preferenceStore.getProgress(video.id),
                        seekIncrementMs = preferenceStore.getSeekIncrementMs(),
                        autoPlayNext = preferenceStore.getAutoPlayNext(),
                        keepScreenAwake = preferenceStore.getKeepScreenAwake(),
                        pictureInPictureEnabled = preferenceStore.getPictureInPictureEnabled(),
                        sleepTimerMinutes = preferenceStore.getSleepTimerMinutes(),
                        initialAutoPlay = activeScreen.autoPlay,
                        initialShowDetails = activeScreen.showDetails,
                        onBack = {
                            miniPlayer = NowPlaying(title.id, video.id)
                            navigateBack()
                        },
                        onProgress = { positionMs, durationMs ->
                            preferenceStore.setProgress(video.id, positionMs, durationMs)
                            progressVersion += 1
                        },
                        onSelectVideo = { nextVideo ->
                            playVideo(title, nextVideo, autoPlay = true, showDetails = false)
                        },
                        onSelectRelatedTitle = { related ->
                            playVideo(
                                title = related,
                                video = related.resumeVideo(preferenceStore),
                                autoPlay = preferenceStore.getAutoPlayOnOpen(),
                                showDetails = false
                            )
                        },
                        onPlayNext = title.nextEpisodeAfter(video)?.let { next ->
                            { playVideo(title, next, autoPlay = true, showDetails = false) }
                        },
                        onPlayPrevious = title.previousEpisodeBefore(video)?.let { previous ->
                            { playVideo(title, previous, autoPlay = true, showDetails = false) }
                        },
                        onToggleFavorite = {
                            preferenceStore.setFavorite(title.id, !preferenceStore.isFavorite(title.id))
                            progressVersion += 1
                        },
                        onShare = { shareVideo(video) },
                        onOpenExternal = {
                            if (!ExternalPlayerSupport.launchChooser(context, video.uri)) {
                                scanError = "No compatible external player found"
                            }
                        },
                        onRenameTitle = { renameTitle(title.id, it) },
                        onRenameCategoryLabel = { label ->
                            preferenceStore.setCategoryLabel(title.id, label)
                            progressVersion += 1
                        },
                        onCategoryChange = { setTitleCategory(title.id, it) },
                        onResetCategory = { resetTitleCategory(title.id) },
                        onRefetchMetadata = {
                            fetchMetadataFor(listOf(title), force = true)
                            scanMessage = "Refreshing metadata"
                        },
                        onSearchMetadata = { keyword, page, callback ->
                            scope.launch {
                                val result = runCatching { tmdbClient.searchMulti(keyword, page) }
                                callback(result)
                            }
                        },
                        onApplyMetadata = { selected ->
                            scope.launch {
                                val enriched = runCatching { tmdbClient.enrichWithDetails(selected) }.getOrDefault(selected)
                                preferenceStore.setMetadata(title.id, enriched)
                                metadataVersion += 1
                            }
                        },
                        onMarkSeasonWatched = { season ->
                            markVideosWatched(title.videos.filter { (it.parsed.season ?: 0) == season })
                        },
                        onRemoveFromLibrary = { removeTitleFromLibrary(title) },
                        onDeleteFiles = { deleteTitleFiles(title) },
                        onAutoPlayNextChange = { preferenceStore.setAutoPlayNext(it) },
                        onKeepScreenAwakeChange = { preferenceStore.setKeepScreenAwake(it) },
                        onSleepTimerChange = { preferenceStore.setSleepTimerMinutes(it) }
                    )
                }
            }

            AppScreen.Settings -> {
                BackHandler { navigateBack() }
                SettingsScreen(
                rootUri = rootUri,
                titles = visibleTitles(),
                preferenceStore = preferenceStore,
                progressVersion = progressVersion,
                seekIncrementMs = preferenceStore.getSeekIncrementMs(),
                autoPlayOnOpen = preferenceStore.getAutoPlayOnOpen(),
                autoPlayNext = preferenceStore.getAutoPlayNext(),
                keepScreenAwake = preferenceStore.getKeepScreenAwake(),
                pictureInPictureEnabled = preferenceStore.getPictureInPictureEnabled(),
                sleepTimerMinutes = preferenceStore.getSleepTimerMinutes(),
                playbackMethod = playbackMethod,
                externalApps = externalApps,
                selectedExternalPackage = selectedExternalPackage,
                onBack = { navigateBack() },
                onOpenLibrary = { navigateToRootTab(AppScreen.Library) },
                onOpenSearch = { navigateToRootTab(AppScreen.Search) },
                onChooseFolder = { folderPicker.launch(rootUri) },
                onRescan = { rootUri?.let { scan(it) } },
                onRestoreRemoved = {
                    preferenceStore.clearAllHidden()
                    rootUri?.let { scan(it) }
                },
                onClearFolder = {
                    preferenceStore.setRootUri(null)
                    rootUri = null
                    titles = emptyList()
                    navigateToRoot()
                },
                onSeekIncrementChange = { preferenceStore.setSeekIncrementMs(it) },
                onAutoPlayOnOpenChange = { preferenceStore.setAutoPlayOnOpen(it) },
                onAutoPlayNextChange = { preferenceStore.setAutoPlayNext(it) },
                onKeepScreenAwakeChange = { preferenceStore.setKeepScreenAwake(it) },
                onPictureInPictureChange = { preferenceStore.setPictureInPictureEnabled(it) },
                onSleepTimerChange = { preferenceStore.setSleepTimerMinutes(it) },
                onPlaybackMethodChange = {
                    playbackMethod = it
                    preferenceStore.setPlaybackMethod(it)
                },
                onExternalAppSelected = {
                    selectedExternalPackage = it.packageName
                    preferenceStore.setSpecificPlayerPackage(it.packageName)
                    playbackMethod = PlaybackMethod.SPECIFIC_APP
                    preferenceStore.setPlaybackMethod(PlaybackMethod.SPECIFIC_APP)
                },
                onExportBackup = { exportLauncher.launch("playr-backup.json") },
                onImportBackup = { importLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
                onOpenHistory = { navigateTo(AppScreen.History) },
                onOpenStorage = {
                    scanError = null
                    navigateTo(AppScreen.Storage)
                },
                onPlayVideo = ::playVideo
            )
            }

            AppScreen.Storage -> {
                BackHandler { navigateBack() }
                StorageOverviewScreen(
                    titles = visibleTitles(),
                    errorMessage = scanError,
                    onBack = {
                        scanError = null
                        navigateBack()
                    },
                    onDeleteVideo = ::deleteSingleVideo
                )
            }

            AppScreen.History -> {
                BackHandler { navigateBack() }
                HistoryScreen(
                    titles = visibleTitles(),
                    preferenceStore = preferenceStore,
                    progressVersion = progressVersion,
                    onBack = { navigateBack() },
                    onPlayVideo = { t, v -> playVideo(t, v) },
                    onOpenDetail = { t, v -> openTitleDetails(t, v) },
                    onClearAllHistory = {
                        preferenceStore.clearAllProgress()
                        progressVersion += 1
                    },
                    onRemoveFromHistory = { video ->
                        preferenceStore.clearProgress(video.id)
                        progressVersion += 1
                    }
                )
            }
            }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = activeRootTab != null,
                enter = androidx.compose.animation.slideInVertically(
                    animationSpec = androidx.compose.animation.core.tween(220)
                ) { it } + androidx.compose.animation.fadeIn(
                    animationSpec = androidx.compose.animation.core.tween(180)
                ),
                exit = androidx.compose.animation.slideOutVertically(
                    animationSpec = androidx.compose.animation.core.tween(180)
                ) { it } + androidx.compose.animation.fadeOut(
                    animationSpec = androidx.compose.animation.core.tween(140)
                )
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

private fun deleteDocumentOrFile(contentResolver: android.content.ContentResolver, uri: Uri): Boolean =
    if (uri.scheme == "file") {
        val file = java.io.File(uri.path.orEmpty())
        file.exists() && file.delete()
    } else {
        DocumentsContract.deleteDocument(contentResolver, uri)
    }

private fun LibraryTitle.matchesFilter(filter: LibraryFilter): Boolean =
    when (filter) {
        LibraryFilter.ALL -> true
        LibraryFilter.MOVIES -> category == LibraryCategory.MOVIE
        LibraryFilter.SERIES -> category == LibraryCategory.SERIES
        LibraryFilter.KDRAMA -> category == LibraryCategory.KDRAMA
        LibraryFilter.ANIME -> category == LibraryCategory.ANIME
        LibraryFilter.OTHER -> category == LibraryCategory.OTHER
    }

internal fun LibraryTitle.bestProgress(preferenceStore: PreferenceStore) =
    videos
        .map { preferenceStore.getProgress(it.id) }
        .filter { it.updatedAtMs > 0L }
        .maxByOrNull { it.updatedAtMs }
        ?: io.github.abhijithreji.playr.data.WatchProgress()

internal fun LibraryTitle.resumeVideo(preferenceStore: PreferenceStore): VideoItem =
    videos.maxByOrNull { preferenceStore.getProgress(it.id).updatedAtMs } ?: videos.first()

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
}
