package io.github.abhijithreji.playr.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TitleOverrideDao {
    @Query("SELECT * FROM title_overrides")
    fun observeAll(): Flow<List<TitleOverrideEntity>>

    @Query("SELECT * FROM title_overrides")
    suspend fun getAll(): List<TitleOverrideEntity>

    @Query("SELECT * FROM title_overrides WHERE titleId = :titleId LIMIT 1")
    suspend fun getById(titleId: String): TitleOverrideEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TitleOverrideEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<TitleOverrideEntity>)

    @Query("UPDATE title_overrides SET isHidden = 0 WHERE isHidden = 1")
    suspend fun clearAllHidden()

    @Query("DELETE FROM title_overrides")
    suspend fun clearAll()
}

@Dao
interface WatchProgressDao {
    @Query("SELECT * FROM watch_progress")
    fun observeAll(): Flow<List<WatchProgressEntity>>

    @Query("SELECT * FROM watch_progress")
    suspend fun getAll(): List<WatchProgressEntity>

    @Query("SELECT * FROM watch_progress WHERE videoId = :videoId LIMIT 1")
    suspend fun getById(videoId: String): WatchProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WatchProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<WatchProgressEntity>)

    @Query("DELETE FROM watch_progress WHERE videoId = :videoId")
    suspend fun deleteById(videoId: String)

    @Query("DELETE FROM watch_progress")
    suspend fun clearAll()
}

@Dao
interface TitleMetadataDao {
    @Query("SELECT * FROM title_metadata")
    fun observeAll(): Flow<List<TitleMetadataEntity>>

    @Query("SELECT * FROM title_metadata")
    suspend fun getAll(): List<TitleMetadataEntity>

    @Query("SELECT * FROM title_metadata WHERE titleId = :titleId LIMIT 1")
    suspend fun getById(titleId: String): TitleMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TitleMetadataEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<TitleMetadataEntity>)

    @Query("DELETE FROM title_metadata")
    suspend fun clearAll()
}
