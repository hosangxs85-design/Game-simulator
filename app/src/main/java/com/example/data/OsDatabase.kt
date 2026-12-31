package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FileEntryEntity::class,
        InstalledAppEntity::class,
        OsSettingsEntity::class,
        BrowserHistoryEntity::class,
        BookmarkEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class OsDatabase : RoomDatabase() {
    abstract fun osDao(): OsDao

    companion object {
        @Volatile
        private var INSTANCE: OsDatabase? = null

        fun getInstance(context: Context): OsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    OsDatabase::class.java,
                    "devroom_os.db",
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
