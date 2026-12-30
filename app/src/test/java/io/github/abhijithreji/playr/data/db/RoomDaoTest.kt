package io.github.abhijithreji.playr.data.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.abhijithreji.playr.data.CastMember
import io.github.abhijithreji.playr.data.LibraryCategory
import io.github.abhijithreji.playr.data.PreferenceStore
import io.github.abhijithreji.playr.data.TitleMetadata
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomDaoTest {
    private lateinit var context: Context
    private lateinit var db: PlayrDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, PlayrDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun watchProgressDaoSupportsBatchUpsertDeleteAndClear() = runTest {
        val dao = db.watchProgressDao()
        dao.upsertAll(
            listOf(
                WatchProgressEntity("v1", 10_000L, 60_000L, 1L),
                WatchProgressEntity("v2", 60_000L, 60_000L, 2L)
            )
        )

        assertEquals(2, dao.observeAll().first().size)
        assertEquals(10_000L, dao.getById("v1")?.positionMs)

        dao.deleteById("v1")
        assertNull(dao.getById("v1"))
        assertEquals(1, dao.getAll().size)

        dao.clearAll()
        assertTrue(dao.getAll().isEmpty())
    }

    @Test
    fun titleOverrideDaoPersistsAndClearsHiddenFlags() = runTest {
        val dao = db.titleOverrideDao()
        dao.upsert(
            TitleOverrideEntity(
                titleId = "t1",
                customTitle = "Custom Name",
                categoryName = LibraryCategory.ANIME.name,
                categoryLabel = "Shonen",
                isFavorite = true,
                isHidden = true
            )
        )

        val stored = dao.getById("t1")
        assertEquals("Custom Name", stored?.customTitle)
        assertEquals(LibraryCategory.ANIME, stored?.category)
        assertTrue(stored?.isFavorite == true)
        assertTrue(stored?.isHidden == true)

        dao.clearAllHidden()
        assertFalse(dao.getById("t1")?.isHidden == true)
        assertTrue(dao.getById("t1")?.isFavorite == true)
    }

    @Test
    fun legacyPreferencesMigratorRunsOnceAndPreservesData() = runTest {
        val store = PreferenceStore(context)
        store.setRoomMigrated(false)
        store.setProgress("ep1", 30_000L, 120_000L)
        store.setFavorite("show1", true)
        store.setMetadata(
            "show1",
            TitleMetadata(
                title = "Show One",
                overview = "Test overview",
                year = "2024",
                rating = 8.0,
                genres = listOf("Drama"),
                posterUrl = null,
                originCountry = "Japan",
                cast = listOf(CastMember("Jane Doe", "Lead", null))
            )
        )

        LegacyPreferencesMigrator.migrateIfNeeded(store, db)

        assertTrue(store.isRoomMigrated())
        assertEquals(30_000L, db.watchProgressDao().getById("ep1")?.positionMs)
        assertTrue(db.titleOverrideDao().getById("show1")?.isFavorite == true)
        val migratedMeta = db.titleMetadataDao().getById("show1")?.toDomain()
        assertEquals("Japan", migratedMeta?.originCountry)
        assertEquals(1, migratedMeta?.cast?.size)

        // Running again must be a no-op
        db.watchProgressDao().deleteById("ep1")
        LegacyPreferencesMigrator.migrateIfNeeded(store, db)
        assertNull(db.watchProgressDao().getById("ep1"))
    }
}
