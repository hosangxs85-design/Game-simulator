package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "file_entries")
data class FileEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val parentPath: String,
    val name: String,
    val isFolder: Boolean,
    val content: String = "",
    val mimeType: String = "text/plain",
    val sizeBytes: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isTrashed: Boolean = false,
    val originalParentPath: String = "",
)

@Entity(tableName = "installed_apps")
data class InstalledAppEntity(
    @PrimaryKey val appId: String,
    val installedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "os_settings")
data class OsSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val wallpaperId: String = "winmac",
    val isDarkTheme: Boolean = true,
    val accentId: String = "sky",
    val wifiEnabled: Boolean = true,
    val lampOn: Boolean = true,
    val volume: Int = 72,
    val brightness: Int = 88,
    val isNightLight: Boolean = false,
    val bluetoothEnabled: Boolean = true,
    val controlMode: String = "touch", // "touch" or "keyboard"
    val username: String = "Dev User",
    val snakeHighScore: Int = 0,
)

@Entity(tableName = "browser_history")
data class BrowserHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val title: String,
    val visitedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "browser_bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val title: String,
)
