package io.github.abhijithreji.playr.data.repository

import android.net.Uri
import io.github.abhijithreji.playr.data.LibraryCategory
import io.github.abhijithreji.playr.data.LibraryTitle
import io.github.abhijithreji.playr.data.PreferenceStore
import io.github.abhijithreji.playr.data.SafMediaScanner
import io.github.abhijithreji.playr.data.TitleMetadata
import io.github.abhijithreji.playr.data.TmdbClient
import io.github.abhijithreji.playr.data.WatchProgress
import io.github.abhijithreji.playr.data.db.TitleMetadataDao
import io.github.abhijithreji.playr.data.db.TitleOverrideDao
import io.github.abhijithreji.playr.data.db.TitleOverrideEntity
import io.github.abhijithreji.playr.data.db.WatchProgressDao
import io.github.abhijithreji.playr.data.db.toDomain
import io.github.abhijithreji.playr.data.db.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LibraryRepository(
    private val scanner: SafMediaScanner,
    private val tmdbClient: TmdbClient,
    private val overrideDao: TitleOverrideDao,
    private val metadataDao: TitleMetadataDao,
    private val preferenceStore: PreferenceStore
) {
    fun observeOverrides(): Flow<Map<String, TitleOverrideEntity>> =
        overrideDao.observeAll().map { list -> list.associateBy { it.titleId } }

    fun observeMetadata(): Flow<Map<String, TitleMetadata>> =
        metadataDao.observeAll().map { list -> list.associate { it.titleId to it.toDomain() } }

    suspend fun getOverridesMap(): Map<String, TitleOverrideEntity> =
        overrideDao.getAll().associateBy { it.titleId }

    suspend fun getMetadataMap(): Map<String, TitleMetadata> =
        metadataDao.getAll().associate { it.titleId to it.toDomain() }

    suspend fun scanFolder(rootUri: Uri): List<LibraryTitle> =
        scanner.scan(rootTreeUri = rootUri)

    suspend fun fetchMetadata(title: LibraryTitle): TitleMetadata? =
        tmdbClient.fetchMetadata(title)

    suspend fun searchTmdb(query: String, page: Int = 1): List<TitleMetadata> =
        tmdbClient.searchMulti(query, page)

    suspend fun enrichMetadata(metadata: TitleMetadata): TitleMetadata =
        tmdbClient.enrichWithDetails(metadata)

    suspend fun saveMetadata(titleId: String, metadata: TitleMetadata) {
        metadataDao.upsert(metadata.toEntity(titleId))
    }

    suspend fun hasMetadata(titleId: String): Boolean =
        metadataDao.getById(titleId) != null

    suspend fun setCategory(titleId: String, category: LibraryCategory) {
        val current = overrideDao.getById(titleId) ?: TitleOverrideEntity(titleId = titleId)
        overrideDao.upsert(current.copy(categoryName = category.name))
    }

    suspend fun resetCategory(titleId: String) {
        val current = overrideDao.getById(titleId) ?: return
        overrideDao.upsert(current.copy(categoryName = null, categoryLabel = null))
    }

    suspend fun setCategoryLabel(titleId: String, label: String) {
        val current = overrideDao.getById(titleId) ?: TitleOverrideEntity(titleId = titleId)
        overrideDao.upsert(current.copy(categoryLabel = label.trim().ifBlank { null }))
    }

    suspend fun setCustomTitle(titleId: String, customTitle: String) {
        val current = overrideDao.getById(titleId) ?: TitleOverrideEntity(titleId = titleId)
        overrideDao.upsert(current.copy(customTitle = customTitle.trim().ifBlank { null }))
    }

    suspend fun toggleFavorite(titleId: String): Boolean {
        val current = overrideDao.getById(titleId) ?: TitleOverrideEntity(titleId = titleId)
        val next = !current.isFavorite
        overrideDao.upsert(current.copy(isFavorite = next))
        return next
    }

    suspend fun setHidden(titleId: String, hidden: Boolean) {
        val current = overrideDao.getById(titleId) ?: TitleOverrideEntity(titleId = titleId)
        overrideDao.upsert(current.copy(isHidden = hidden))
    }

    suspend fun clearAllHidden() {
        overrideDao.clearAllHidden()
    }

    suspend fun exportBackupJson(progressSnapshot: Map<String, WatchProgress>): String =
        preferenceStore.exportBackupJson(
            PreferenceStore.BackupSnapshot(
                progress = progressSnapshot,
                metadata = getMetadataMap(),
                overrides = getOverridesMap()
            )
        )

    suspend fun importBackupOverridesAndMetadata(snapshot: PreferenceStore.BackupSnapshot) {
        if (snapshot.metadata.isNotEmpty()) {
            metadataDao.upsertAll(snapshot.metadata.map { (id, meta) -> meta.toEntity(id) })
        }
        if (snapshot.overrides.isNotEmpty()) {
            overrideDao.upsertAll(snapshot.overrides.values.toList())
        }
    }
}

class PlaybackRepository(
    private val progressDao: WatchProgressDao
) {
    fun observeProgress(): Flow<Map<String, WatchProgress>> =
        progressDao.observeAll().map { list -> list.associate { it.videoId to it.toDomain() } }

    suspend fun getProgressMap(): Map<String, WatchProgress> =
        progressDao.getAll().associate { it.videoId to it.toDomain() }

    suspend fun saveProgress(videoId: String, positionMs: Long, durationMs: Long, updatedAtMs: Long = System.currentTimeMillis()) {
        val safePos = positionMs.coerceAtLeast(0L)
        val safeDur = durationMs.coerceAtLeast(0L)
        progressDao.upsert(
            WatchProgress(
                positionMs = safePos,
                durationMs = safeDur,
                updatedAtMs = updatedAtMs
            ).toEntity(videoId)
        )
    }

    suspend fun saveProgressBatch(entries: List<Pair<String, WatchProgress>>) {
        if (entries.isNotEmpty()) {
            progressDao.upsertAll(entries.map { (id, prog) -> prog.toEntity(id) })
        }
    }

    suspend fun clearProgress(videoId: String) {
        progressDao.deleteById(videoId)
    }

    suspend fun clearAllProgress() {
        progressDao.clearAll()
    }

    suspend fun importBackupProgress(progress: Map<String, WatchProgress>) {
        if (progress.isNotEmpty()) {
            progressDao.upsertAll(progress.map { (id, prog) -> prog.toEntity(id) })
        }
    }
}
