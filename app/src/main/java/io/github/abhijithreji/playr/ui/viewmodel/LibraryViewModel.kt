package io.github.abhijithreji.playr.ui.viewmodel

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.abhijithreji.playr.data.ExternalVideoApp
import io.github.abhijithreji.playr.data.LibraryCategory
import io.github.abhijithreji.playr.data.LibraryFilter
import io.github.abhijithreji.playr.data.LibrarySort
import io.github.abhijithreji.playr.data.LibraryTitle
import io.github.abhijithreji.playr.data.MediaType
import io.github.abhijithreji.playr.data.PlaybackMethod
import io.github.abhijithreji.playr.data.PreferenceStore
import io.github.abhijithreji.playr.data.TitleMetadata
import io.github.abhijithreji.playr.data.VideoItem
import io.github.abhijithreji.playr.data.WatchProgress
import io.github.abhijithreji.playr.data.db.LegacyPreferencesMigrator
import io.github.abhijithreji.playr.data.db.PlayrDatabase
import io.github.abhijithreji.playr.data.db.TitleOverrideEntity
import io.github.abhijithreji.playr.data.repository.LibraryRepository
import io.github.abhijithreji.playr.data.repository.PlaybackRepository
import io.github.abhijithreji.playr.playback.ExternalPlayerSupport
import io.github.abhijithreji.playr.playback.VideoFrameCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class LibraryUiState(
    val rootUri: Uri? = null,
    val titles: List<LibraryTitle> = emptyList(),
    val selectedFilter: LibraryFilter = LibraryFilter.ALL,
    val selectedSort: LibrarySort = LibrarySort.RECENTLY_ADDED,
    val searchQuery: String = "",
    val isScanning: Boolean = false,
    val scanMessage: String? = null,
    val scanError: String? = null,
    val progressMap: Map<String, WatchProgress> = emptyMap(),
    val metadataMap: Map<String, TitleMetadata> = emptyMap(),
    val overridesMap: Map<String, TitleOverrideEntity> = emptyMap(),
    val externalApps: List<ExternalVideoApp> = emptyList(),
    val seekIncrementMs: Long = 10_000L,
    val autoPlayOnOpen: Boolean = true,
    val autoPlayNext: Boolean = true,
    val keepScreenAwake: Boolean = true,
    val pictureInPictureEnabled: Boolean = true,
    val sleepTimerMinutes: Int = 0,
    val playbackMethod: PlaybackMethod = PlaybackMethod.BUILT_IN,
    val selectedExternalPackage: String? = null,
    val isInitialized: Boolean = false
) {
    fun getProgress(videoId: String): WatchProgress =
        progressMap[videoId] ?: WatchProgress()

    fun getMetadata(titleId: String): TitleMetadata? =
        metadataMap[titleId]

    fun getOverride(titleId: String): TitleOverrideEntity? =
        overridesMap[titleId]

    fun isFavorite(titleId: String): Boolean =
        overridesMap[titleId]?.isFavorite == true

    fun isHidden(titleId: String): Boolean =
        overridesMap[titleId]?.isHidden == true

    fun getCategory(titleId: String): LibraryCategory? =
        overridesMap[titleId]?.category

    fun getCategoryLabel(titleId: String, fallback: String): String =
        overridesMap[titleId]?.categoryLabel?.takeIf(String::isNotBlank) ?: fallback

    fun visibleTitles(): List<LibraryTitle> =
        titles.filterNot { isHidden(it.id) }

    fun filteredAndSortedLibraryTitles(): List<LibraryTitle> =
        sortTitles(visibleTitles().filter { it.matchesFilter(selectedFilter) })

    fun searchResults(): List<LibraryTitle> =
        sortTitles(visibleTitles().filter { it.displayTitle.contains(searchQuery, ignoreCase = true) })

    fun sortTitles(source: List<LibraryTitle>): List<LibraryTitle> {
        val sorted = when (selectedSort) {
            LibrarySort.NAME -> source.sortedBy { it.displayTitle.lowercase() }
            LibrarySort.RECENTLY_ADDED -> source.sortedByDescending { it.addedAtMs ?: 0L }
            LibrarySort.RECENTLY_WATCHED -> source.sortedByDescending { title ->
                title.videos.maxOfOrNull { getProgress(it.id).updatedAtMs } ?: 0L
            }
        }
        return sorted.sortedByDescending { isFavorite(it.id) }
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
}

class LibraryViewModel(
    private val appContext: Context,
    private val database: PlayrDatabase,
    private val preferenceStore: PreferenceStore,
    private val libraryRepository: LibraryRepository,
    private val playbackRepository: PlaybackRepository
) : ViewModel() {

    private var rawTitles: List<LibraryTitle> = emptyList()
    private var scanJob: Job? = null

    private fun applyOverrides(
        source: List<LibraryTitle>,
        overrides: Map<String, TitleOverrideEntity>
    ): List<LibraryTitle> = source.map { title ->
        val ov = overrides[title.id]
        title.copy(
            displayTitle = ov?.customTitle?.takeIf(String::isNotBlank) ?: title.displayTitle,
            category = ov?.category ?: title.category
        )
    }

    private val _uiState = MutableStateFlow(
        LibraryUiState(
            rootUri = preferenceStore.getRootUri(),
            seekIncrementMs = preferenceStore.getSeekIncrementMs(),
            autoPlayOnOpen = preferenceStore.getAutoPlayOnOpen(),
            autoPlayNext = preferenceStore.getAutoPlayNext(),
            keepScreenAwake = preferenceStore.getKeepScreenAwake(),
            pictureInPictureEnabled = preferenceStore.getPictureInPictureEnabled(),
            sleepTimerMinutes = preferenceStore.getSleepTimerMinutes(),
            playbackMethod = preferenceStore.getPlaybackMethod(),
            selectedExternalPackage = preferenceStore.getSpecificPlayerPackage()
        )
    )
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            LegacyPreferencesMigrator.migrateIfNeeded(preferenceStore, database)

            launch {
                playbackRepository.observeProgress().collect { map ->
                    _uiState.update { it.copy(progressMap = map) }
                }
            }
            launch {
                libraryRepository.observeMetadata().collect { map ->
                    _uiState.update { it.copy(metadataMap = map) }
                }
            }
            launch {
                libraryRepository.observeOverrides().collect { map ->
                    _uiState.update { state ->
                        state.copy(
                            overridesMap = map,
                            titles = applyOverrides(rawTitles, map)
                        )
                    }
                }
            }

            val apps = withContext(Dispatchers.IO) {
                ExternalPlayerSupport.findVideoApps(appContext)
            }
            _uiState.update { it.copy(externalApps = apps, isInitialized = true) }

            preferenceStore.getRootUri()?.let { scan(it) }
        }
    }

    fun setFilter(filter: LibraryFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun setSort(sort: LibrarySort) {
        _uiState.update { it.copy(selectedSort = sort) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun clearScanError() {
        _uiState.update { it.copy(scanError = null) }
    }

    fun setScanError(message: String?) {
        _uiState.update { it.copy(scanError = message) }
    }

    fun setRootFolderAndScan(uri: Uri) {
        viewModelScope.launch {
            preferenceStore.setRootUri(uri)
            libraryRepository.clearAllHidden()
            _uiState.update { it.copy(rootUri = uri) }
            scan(uri)
        }
    }

    fun clearRootFolder() {
        scanJob?.cancel()
        scanJob = null
        preferenceStore.setRootUri(null)
        rawTitles = emptyList()
        _uiState.update { it.copy(rootUri = null, titles = emptyList(), isScanning = false, scanMessage = null, scanError = null) }
    }

    fun restoreRemovedTitles() {
        viewModelScope.launch {
            libraryRepository.clearAllHidden()
            _uiState.value.rootUri?.let { scan(it) }
        }
    }

    fun rescan() {
        _uiState.value.rootUri?.let { scan(it) }
    }

    private fun scan(uri: Uri) {
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true, scanError = null, scanMessage = "Scanning library") }
            runCatching {
                val scannedRaw = libraryRepository.scanFolder(uri)
                val overrides = libraryRepository.getOverridesMap()
                scannedRaw to overrides
            }
                .onSuccess { (scannedRaw, overrides) ->
                    if (_uiState.value.rootUri != uri) return@onSuccess
                    rawTitles = scannedRaw
                    val resolved = applyOverrides(scannedRaw, overrides)
                    _uiState.update { it.copy(titles = resolved, scanMessage = null, isScanning = false) }
                    fetchMetadataFor(resolved.filterNot { t -> _uiState.value.isHidden(t.id) })
                }
                .onFailure { err ->
                    if (err is kotlinx.coroutines.CancellationException) throw err
                    if (_uiState.value.rootUri != uri) return@onFailure
                    _uiState.update {
                        it.copy(
                            scanError = err.message ?: "Could not scan this folder",
                            scanMessage = null,
                            isScanning = false
                        )
                    }
                }
        }
    }

    fun fetchMetadataFor(source: List<LibraryTitle>, force: Boolean = false) {
        if (force) {
            _uiState.update { it.copy(scanMessage = "Refreshing metadata") }
        }
        viewModelScope.launch {
            source.forEach { title ->
                if (!force && libraryRepository.hasMetadata(title.id)) return@forEach
                runCatching { libraryRepository.fetchMetadata(title) }
                    .getOrNull()
                    ?.let { libraryRepository.saveMetadata(title.id, it) }
            }
            if (force) {
                _uiState.update { it.copy(scanMessage = null) }
            }
        }
    }

    fun searchTmdb(query: String, page: Int, callback: (Result<List<TitleMetadata>>) -> Unit) {
        viewModelScope.launch {
            val result = runCatching { libraryRepository.searchTmdb(query, page) }
            callback(result)
        }
    }

    fun applyMetadata(titleId: String, selected: TitleMetadata) {
        viewModelScope.launch {
            val enriched = runCatching { libraryRepository.enrichMetadata(selected) }.getOrDefault(selected)
            libraryRepository.saveMetadata(titleId, enriched)
        }
    }

    fun toggleFavorite(titleId: String) {
        viewModelScope.launch {
            libraryRepository.toggleFavorite(titleId)
        }
    }

    fun setTitleCategory(titleId: String, category: LibraryCategory) {
        viewModelScope.launch {
            libraryRepository.setCategory(titleId, category)
            _uiState.update { state ->
                state.copy(titles = state.titles.map { if (it.id == titleId) it.copy(category = category) else it })
            }
        }
    }

    fun resetTitleCategory(titleId: String) {
        viewModelScope.launch {
            libraryRepository.resetCategory(titleId)
            _uiState.update { state ->
                state.copy(
                    titles = state.titles.map {
                        if (it.id == titleId) {
                            val autoCat = if (it.mediaType == MediaType.MOVIE) LibraryCategory.MOVIE else LibraryCategory.SERIES
                            it.copy(category = autoCat)
                        } else it
                    }
                )
            }
        }
    }

    fun setCategoryLabel(titleId: String, label: String) {
        viewModelScope.launch {
            libraryRepository.setCategoryLabel(titleId, label)
        }
    }

    fun renameTitle(titleId: String, newTitle: String) {
        val cleaned = newTitle.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            libraryRepository.setCustomTitle(titleId, cleaned)
            _uiState.update { state ->
                state.copy(titles = state.titles.map { if (it.id == titleId) it.copy(displayTitle = cleaned) else it })
            }
        }
    }

    fun hideTitle(title: LibraryTitle, onDone: () -> Unit) {
        viewModelScope.launch {
            libraryRepository.setHidden(title.id, true)
            _uiState.update { it.copy(scanMessage = "Removed ${title.displayTitle} from library") }
            onDone()
        }
    }

    fun saveProgress(videoId: String, positionMs: Long, durationMs: Long) {
        viewModelScope.launch {
            playbackRepository.saveProgress(videoId, positionMs, durationMs)
        }
    }

    fun markVideosWatched(videos: List<VideoItem>) {
        if (videos.isEmpty()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val entries = videos.map { video ->
                val cachedDur = VideoFrameCache.peekInfo(video.uri.toString())?.durationMs
                val duration = _uiState.value.getProgress(video.id).durationMs.takeIf { it > 1_000L }
                    ?: cachedDur?.takeIf { it > 0L }
                    ?: 1L
                video.id to WatchProgress(
                    positionMs = duration,
                    durationMs = duration,
                    updatedAtMs = now
                )
            }
            playbackRepository.saveProgressBatch(entries)
        }
    }

    fun clearTitleProgress(title: LibraryTitle) {
        viewModelScope.launch {
            title.videos.forEach { playbackRepository.clearProgress(it.id) }
        }
    }

    fun clearVideoProgress(videoId: String) {
        viewModelScope.launch {
            playbackRepository.clearProgress(videoId)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            playbackRepository.clearAllProgress()
        }
    }

    fun deleteTitleFiles(title: LibraryTitle, onDone: (deletedVideoIds: Set<String>) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true, scanError = null) }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val failed = title.videos.filterNot { deleteDocumentOrFile(appContext.contentResolver, it.uri) }
                    if (failed.isNotEmpty()) {
                        error("Could not delete ${failed.size} file(s)")
                    }
                }
            }
            result
                .onSuccess {
                    title.videos.forEach { playbackRepository.clearProgress(it.id) }
                    rawTitles = rawTitles.filterNot { it.id == title.id }
                    _uiState.update { state ->
                        state.copy(
                            titles = state.titles.filterNot { it.id == title.id },
                            scanMessage = "Deleted ${title.displayTitle}",
                            isScanning = false
                        )
                    }
                    onDone(title.videos.map { it.id }.toSet())
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            scanError = err.message ?: "Could not delete files",
                            isScanning = false
                        )
                    }
                }
        }
    }

    fun deleteSingleVideo(video: VideoItem, onDeleted: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true, scanError = null) }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val deleted = deleteDocumentOrFile(appContext.contentResolver, video.uri)
                    if (!deleted) error("Could not delete ${video.displayName}")
                }
            }
            result
                .onSuccess {
                    playbackRepository.clearProgress(video.id)
                    rawTitles = rawTitles.mapNotNull { title ->
                        if (title.videos.none { it.id == video.id }) {
                            title
                        } else {
                            val remaining = title.videos.filterNot { it.id == video.id }
                            if (remaining.isEmpty()) null else title.copy(videos = remaining)
                        }
                    }
                    _uiState.update { state ->
                        val updatedTitles = state.titles.mapNotNull { title ->
                            if (title.videos.none { it.id == video.id }) {
                                title
                            } else {
                                val remaining = title.videos.filterNot { it.id == video.id }
                                if (remaining.isEmpty()) null else title.copy(videos = remaining)
                            }
                        }
                        state.copy(
                            titles = updatedTitles,
                            scanMessage = "Deleted ${video.displayName}",
                            isScanning = false
                        )
                    }
                    onDeleted()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            scanError = err.message ?: "Could not delete ${video.displayName}",
                            isScanning = false
                        )
                    }
                }
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val json = libraryRepository.exportBackupJson(playbackRepository.getProgressMap())
                withContext(Dispatchers.IO) {
                    appContext.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
                        ?: error("Could not open backup output stream")
                }
            }.onSuccess {
                _uiState.update { it.copy(scanMessage = "Backup exported") }
            }.onFailure { err ->
                _uiState.update { it.copy(scanError = err.message ?: "Could not export backup") }
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val payload = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                }
                val snapshot = preferenceStore.parseBackupJson(payload)
                playbackRepository.importBackupProgress(snapshot.progress)
                libraryRepository.importBackupOverridesAndMetadata(snapshot)
            }.onSuccess {
                _uiState.value.rootUri?.let { scan(it) }
                _uiState.update { it.copy(scanMessage = "Backup restored") }
            }.onFailure { err ->
                _uiState.update { it.copy(scanError = err.message ?: "Could not restore backup") }
            }
        }
    }

    fun setSeekIncrementMs(value: Long) {
        preferenceStore.setSeekIncrementMs(value)
        _uiState.update { it.copy(seekIncrementMs = value.coerceIn(5_000L, 60_000L)) }
    }

    fun setAutoPlayOnOpen(enabled: Boolean) {
        preferenceStore.setAutoPlayOnOpen(enabled)
        _uiState.update { it.copy(autoPlayOnOpen = enabled) }
    }

    fun setAutoPlayNext(enabled: Boolean) {
        preferenceStore.setAutoPlayNext(enabled)
        _uiState.update { it.copy(autoPlayNext = enabled) }
    }

    fun setKeepScreenAwake(enabled: Boolean) {
        preferenceStore.setKeepScreenAwake(enabled)
        _uiState.update { it.copy(keepScreenAwake = enabled) }
    }

    fun setPictureInPictureEnabled(enabled: Boolean) {
        preferenceStore.setPictureInPictureEnabled(enabled)
        _uiState.update { it.copy(pictureInPictureEnabled = enabled) }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        preferenceStore.setSleepTimerMinutes(minutes)
        _uiState.update { it.copy(sleepTimerMinutes = minutes.coerceIn(0, 180)) }
    }

    fun setPlaybackMethod(method: PlaybackMethod) {
        preferenceStore.setPlaybackMethod(method)
        _uiState.update { it.copy(playbackMethod = method) }
    }

    fun selectExternalApp(app: ExternalVideoApp) {
        preferenceStore.setSpecificPlayerPackage(app.packageName)
        preferenceStore.setPlaybackMethod(PlaybackMethod.SPECIFIC_APP)
        _uiState.update {
            it.copy(
                selectedExternalPackage = app.packageName,
                playbackMethod = PlaybackMethod.SPECIFIC_APP
            )
        }
    }

    private fun deleteDocumentOrFile(contentResolver: ContentResolver, uri: Uri): Boolean =
        if (uri.scheme == "file") {
            val file = File(uri.path.orEmpty())
            file.exists() && file.delete()
        } else {
            DocumentsContract.deleteDocument(contentResolver, uri)
        }
}
