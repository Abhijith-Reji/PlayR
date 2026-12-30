package io.github.abhijithreji.playr.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TitleOverrideEntity::class,
        WatchProgressEntity::class,
        TitleMetadataEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PlayrDatabase : RoomDatabase() {
    abstract fun titleOverrideDao(): TitleOverrideDao
    abstract fun watchProgressDao(): WatchProgressDao
    abstract fun titleMetadataDao(): TitleMetadataDao

    companion object {
        private const val DB_NAME = "playr_database"

        @Volatile
        private var instance: PlayrDatabase? = null

        fun getInstance(context: Context): PlayrDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PlayrDatabase::class.java,
                    DB_NAME
                ).build().also { instance = it }
            }
    }
}
