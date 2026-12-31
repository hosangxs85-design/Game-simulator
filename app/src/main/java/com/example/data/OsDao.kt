package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface OsDao {
    @Query("SELECT * FROM file_entries ORDER BY isFolder DESC, name ASC")
    fun observeAllFiles(): Flow<List<FileEntryEntity>>

    @Query("SELECT COUNT(*) FROM file_entries")
    suspend fun countFiles(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFile(entry: FileEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFiles(entries: List<FileEntryEntity>)

    @Update
    suspend fun updateFile(entry: FileEntryEntity)

    @Query("DELETE FROM file_entries WHERE id = :id")
    suspend fun deleteFileById(id: Long)

    @Query("DELETE FROM file_entries WHERE isTrashed = 1")
    suspend fun emptyRecycleBin()

    @Query("DELETE FROM file_entries")
    suspend fun clearAllFiles()

    @Query("SELECT * FROM installed_apps ORDER BY installedAt ASC")
    fun observeInstalledApps(): Flow<List<InstalledAppEntity>>

    @Query("SELECT COUNT(*) FROM installed_apps")
    suspend fun countInstalledApps(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun installApp(app: InstalledAppEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun installApps(apps: List<InstalledAppEntity>)

    @Query("DELETE FROM installed_apps WHERE appId = :appId")
    suspend fun uninstallApp(appId: String)

    @Query("DELETE FROM installed_apps")
    suspend fun clearInstalledApps()

    @Query("SELECT * FROM os_settings WHERE id = 1")
    fun observeSettings(): Flow<OsSettingsEntity?>

    @Query("SELECT * FROM os_settings WHERE id = 1")
    suspend fun getSettings(): OsSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSettings(settings: OsSettingsEntity)

    @Query("SELECT * FROM browser_history ORDER BY visitedAt DESC LIMIT 40")
    fun observeHistory(): Flow<List<BrowserHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(item: BrowserHistoryEntity)

    @Query("DELETE FROM browser_history")
    suspend fun clearHistory()

    @Query("SELECT * FROM browser_bookmarks ORDER BY id ASC")
    fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(item: BookmarkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmarks(items: List<BookmarkEntity>)

    @Query("DELETE FROM browser_bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)

    @Query("DELETE FROM browser_bookmarks")
    suspend fun clearBookmarks()
}
