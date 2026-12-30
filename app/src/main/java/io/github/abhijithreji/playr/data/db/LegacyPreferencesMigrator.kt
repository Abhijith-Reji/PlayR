package io.github.abhijithreji.playr.data.db

import io.github.abhijithreji.playr.data.PreferenceStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * One-time migration from legacy SharedPreferences storage into Room.
 * Runs idempotently and never overwrites newer Room rows.
 */
object LegacyPreferencesMigrator {
    suspend fun migrateIfNeeded(
        preferenceStore: PreferenceStore,
        database: PlayrDatabase
    ) = withContext(Dispatchers.IO) {
        if (preferenceStore.isRoomMigrated()) return@withContext

        val snapshot = preferenceStore.readLegacySnapshot()

        val progressDao = database.watchProgressDao()
        val metadataDao = database.titleMetadataDao()
        val overrideDao = database.titleOverrideDao()

        if (snapshot.progress.isNotEmpty() && progressDao.getAll().isEmpty()) {
            progressDao.upsertAll(snapshot.progress.map { (id, prog) -> prog.toEntity(id) })
        }
        if (snapshot.metadata.isNotEmpty() && metadataDao.getAll().isEmpty()) {
            metadataDao.upsertAll(snapshot.metadata.map { (id, meta) -> meta.toEntity(id) })
        }
        if (snapshot.overrides.isNotEmpty() && overrideDao.getAll().isEmpty()) {
            overrideDao.upsertAll(snapshot.overrides.values.toList())
        }

        preferenceStore.setRoomMigrated(true)
    }
}
