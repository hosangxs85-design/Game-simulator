package com.example.data

import com.example.model.AppId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class OsRepository(private val dao: OsDao) {
    val allFiles: Flow<List<FileEntryEntity>> = dao.observeAllFiles()
    val installedAppIds: Flow<Set<String>> = dao.observeInstalledApps().map { list ->
        list.map { it.appId }.toSet()
    }
    val settings: Flow<OsSettingsEntity> = dao.observeSettings().map { it ?: OsSettingsEntity() }
    val history: Flow<List<BrowserHistoryEntity>> = dao.observeHistory()
    val bookmarks: Flow<List<BookmarkEntity>> = dao.observeBookmarks()

    suspend fun ensureSeeded() {
        if (dao.countInstalledApps() == 0) {
            dao.installApps(
                OsSeedData.defaultInstalledAppIds.map { InstalledAppEntity(appId = it) }
            )
            dao.insertBookmarks(OsSeedData.initialBookmarks())
        } else {
            dao.installApp(InstalledAppEntity(appId = AppId.LINUX_VM.key))
        }
        if (dao.getSettings() == null) {
            dao.saveSettings(OsSettingsEntity())
        }
    }

    suspend fun resetDemoData() {
        dao.clearAllFiles()
        dao.clearInstalledApps()
        dao.clearHistory()
        dao.clearBookmarks()
        dao.installApps(OsSeedData.defaultInstalledAppIds.map { InstalledAppEntity(appId = it) })
        dao.insertBookmarks(OsSeedData.initialBookmarks())
        dao.saveSettings(OsSettingsEntity())
    }

    suspend fun createFileOrFolder(
        parentPath: String,
        name: String,
        isFolder: Boolean,
        content: String = "",
    ): Long {
        val now = System.currentTimeMillis()
        val entry = FileEntryEntity(
            parentPath = parentPath,
            name = name.trim(),
            isFolder = isFolder,
            content = content,
            mimeType = if (isFolder) "folder" else OsSeedData.mimeTypeFor(name),
            sizeBytes = if (isFolder) 0 else content.toByteArray().size.toLong(),
            createdAt = now,
            updatedAt = now,
        )
        return dao.insertFile(entry)
    }

    suspend fun updateFileContent(entry: FileEntryEntity, newContent: String) {
        dao.updateFile(
            entry.copy(
                content = newContent,
                sizeBytes = newContent.toByteArray().size.toLong(),
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun renameEntry(entry: FileEntryEntity, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        dao.updateFile(
            entry.copy(
                name = clean,
                mimeType = if (entry.isFolder) "folder" else OsSeedData.mimeTypeFor(clean),
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun moveEntryToFolder(entry: FileEntryEntity, targetParentPath: String) {
        dao.updateFile(
            entry.copy(
                parentPath = targetParentPath,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun moveToTrash(entry: FileEntryEntity) {
        dao.updateFile(
            entry.copy(
                isTrashed = true,
                originalParentPath = entry.parentPath,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun restoreFromTrash(entry: FileEntryEntity) {
        val targetParent = entry.originalParentPath.ifBlank { OsSeedData.DOCUMENTS_PATH }
        dao.updateFile(
            entry.copy(
                isTrashed = false,
                parentPath = targetParent,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun deletePermanently(id: Long) = dao.deleteFileById(id)

    suspend fun emptyRecycleBin() = dao.emptyRecycleBin()

    suspend fun installApp(appId: String) = dao.installApp(InstalledAppEntity(appId = appId))

    suspend fun uninstallApp(appId: String) = dao.uninstallApp(appId)

    suspend fun saveSettings(settings: OsSettingsEntity) = dao.saveSettings(settings)

    suspend fun recordVisit(url: String, title: String) {
        dao.insertHistory(BrowserHistoryEntity(url = url, title = title))
    }

    suspend fun clearHistory() = dao.clearHistory()

    suspend fun addBookmark(url: String, title: String) {
        dao.insertBookmark(BookmarkEntity(url = url, title = title))
    }

    suspend fun removeBookmark(id: Long) = dao.deleteBookmark(id)
}
