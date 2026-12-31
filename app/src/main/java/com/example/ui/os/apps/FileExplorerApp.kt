package com.example.ui.os.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FileEntryEntity
import com.example.data.OsSeedData
import com.example.ui.theme.FluentAmber
import com.example.ui.theme.FluentBlue
import com.example.ui.theme.FluentCyan
import com.example.ui.theme.FluentEmerald
import com.example.ui.theme.FluentRose
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalOsPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val PATH_TRASH = "RECYCLE_BIN"

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun FileExplorerApp(
    files: List<FileEntryEntity>,
    initialPath: String?,
    isRecycleBinMode: Boolean,
    clipboardEntry: Pair<FileEntryEntity, Boolean>?,
    onOpenFile: (FileEntryEntity) -> Unit,
    onCreateFolder: (parentPath: String, name: String) -> Unit,
    onCreateFile: (parentPath: String, name: String, content: String) -> Unit,
    onRename: (FileEntryEntity, String) -> Unit,
    onTrash: (FileEntryEntity) -> Unit,
    onRestore: (FileEntryEntity) -> Unit,
    onDeletePermanently: (Long) -> Unit,
    onEmptyRecycleBin: () -> Unit,
    onCopy: (FileEntryEntity) -> Unit,
    onCut: (FileEntryEntity) -> Unit,
    onPaste: (targetParentPath: String) -> Unit,
) {
    val palette = LocalOsPalette.current
    var currentPath by remember {
        mutableStateOf(
            when {
                isRecycleBinMode -> PATH_TRASH
                !initialPath.isNullOrBlank() -> initialPath
                else -> OsSeedData.ROOT_DRIVE
            }
        )
    }
    var searchQuery by remember { mutableStateOf("") }
    var isGridView by remember { mutableStateOf(false) }
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var showCreateDialog by remember { mutableStateOf<Boolean?>(null) } // true=folder, false=file
    var renameTarget by remember { mutableStateOf<FileEntryEntity?>(null) }
    var propertiesTarget by remember { mutableStateOf<FileEntryEntity?>(null) }
    var contextMenuTarget by remember { mutableStateOf<FileEntryEntity?>(null) }
    var dialogText by remember { mutableStateOf("") }

    LaunchedEffect(initialPath, isRecycleBinMode) {
        if (isRecycleBinMode) currentPath = PATH_TRASH
        else if (!initialPath.isNullOrBlank()) currentPath = initialPath
    }

    val visibleItems = remember(files, currentPath, searchQuery) {
        val base = if (currentPath == PATH_TRASH) {
            files.filter { it.isTrashed }
        } else {
            files.filter { !it.isTrashed && it.parentPath.equals(currentPath, ignoreCase = true) }
        }
        if (searchQuery.isBlank()) base
        else base.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    val totalBytes = remember(files) { files.filterNot { it.isTrashed }.sumOf { it.sizeBytes } }
    val trashedCount = remember(files) { files.count { it.isTrashed } }
    val selectedEntry = remember(visibleItems, selectedId) { visibleItems.firstOrNull { it.id == selectedId } }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val showSidebar = maxWidth >= 420.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (showSidebar) {
                Column(
                    modifier = Modifier
                        .width(136.dp)
                        .fillMaxHeight()
                        .background(palette.windowSidebar)
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = "QUICK ACCESS",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textMuted,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                    SidebarNavItem("Trang chủ", Icons.Rounded.Home, currentPath == OsSeedData.USER_HOME) { currentPath = OsSeedData.USER_HOME; selectedId = null }
                    SidebarNavItem("Desktop", Icons.Rounded.DesktopWindows, currentPath == OsSeedData.DESKTOP_PATH) { currentPath = OsSeedData.DESKTOP_PATH; selectedId = null }
                    SidebarNavItem("Documents", Icons.Rounded.Description, currentPath == OsSeedData.DOCUMENTS_PATH) { currentPath = OsSeedData.DOCUMENTS_PATH; selectedId = null }
                    SidebarNavItem("Projects", Icons.Rounded.Code, currentPath == OsSeedData.PROJECTS_PATH) { currentPath = OsSeedData.PROJECTS_PATH; selectedId = null }
                    SidebarNavItem("Downloads", Icons.Rounded.Download, currentPath == OsSeedData.DOWNLOADS_PATH) { currentPath = OsSeedData.DOWNLOADS_PATH; selectedId = null }
                    SidebarNavItem("Pictures", Icons.Rounded.Image, currentPath == OsSeedData.PICTURES_PATH) { currentPath = OsSeedData.PICTURES_PATH; selectedId = null }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = palette.border)
                    SidebarNavItem("Ổ đĩa (C:)", Icons.Rounded.Storage, currentPath == OsSeedData.ROOT_DRIVE) { currentPath = OsSeedData.ROOT_DRIVE; selectedId = null }
                    SidebarNavItem("Thùng rác ($trashedCount)", Icons.Rounded.DeleteOutline, currentPath == PATH_TRASH) { currentPath = PATH_TRASH; selectedId = null }

                    Spacer(Modifier.weight(1f))
                    Surface(
                        color = palette.surfaceSubtle,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text("SSD C:\\ (1 TB)", fontSize = 9.5.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                            LinearProgressIndicator(
                                progress = { (0.14f + totalBytes / 500_000f).coerceIn(0.12f, 0.9f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp),
                                color = palette.accent,
                                trackColor = palette.border,
                            )
                            Text(
                                text = formatBytes(totalBytes),
                                fontSize = 9.sp,
                                color = palette.textMuted,
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                // Compact PC Command Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surfaceSubtle)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (currentPath != PATH_TRASH && currentPath != OsSeedData.ROOT_DRIVE) {
                        CompactToolIcon(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = palette.textPrimary,
                            onClick = {
                                currentPath = if (currentPath.count { it == '\\' } <= 1) OsSeedData.ROOT_DRIVE
                                else currentPath.substringBeforeLast('\\')
                                selectedId = null
                            },
                        )
                    }

                    // Breadcrumb address bar
                    Surface(
                        color = palette.surfaceElevated,
                        shape = RoundedCornerShape(5.dp),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = if (currentPath == PATH_TRASH) "This PC > Thùng rác" else currentPath,
                            fontFamily = JetBrainsMono,
                            fontSize = 10.sp,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }

                    if (currentPath == PATH_TRASH) {
                        if (visibleItems.isNotEmpty()) {
                            Button(
                                onClick = onEmptyRecycleBin,
                                colors = ButtonDefaults.buttonColors(containerColor = FluentRose),
                                modifier = Modifier
                                    .height(28.dp)
                                    .testTag("empty_trash_button"),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            ) {
                                Text("Dọn sạch", fontSize = 10.sp)
                            }
                        }
                    } else {
                        CompactToolIcon(
                            icon = Icons.Rounded.CreateNewFolder,
                            contentDescription = "Thư mục mới",
                            tint = FluentAmber,
                            tag = "explorer_new_folder_button",
                            onClick = {
                                dialogText = ""
                                showCreateDialog = true
                            },
                        )
                        CompactToolIcon(
                            icon = Icons.Rounded.NoteAdd,
                            contentDescription = "Tệp mới",
                            tint = FluentEmerald,
                            tag = "explorer_new_file_button",
                            onClick = {
                                dialogText = "new_file.kt"
                                showCreateDialog = false
                            },
                        )
                        if (selectedEntry != null) {
                            CompactToolIcon(
                                icon = Icons.Rounded.ContentCopy,
                                contentDescription = "Sao chép",
                                tint = palette.textPrimary,
                                onClick = { onCopy(selectedEntry) },
                            )
                            CompactToolIcon(
                                icon = Icons.Rounded.ContentCut,
                                contentDescription = "Cắt",
                                tint = palette.textPrimary,
                                onClick = { onCut(selectedEntry) },
                            )
                        }
                        if (clipboardEntry != null) {
                            Surface(
                                color = palette.accentSoft,
                                shape = RoundedCornerShape(5.dp),
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .clickable { onPaste(currentPath) }
                                    .testTag("explorer_paste_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(Icons.Rounded.ContentPaste, "Dán", tint = palette.accent, modifier = Modifier.size(13.dp))
                                    Text("Dán", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = palette.accent)
                                }
                            }
                        }
                    }

                    CompactToolIcon(
                        icon = if (isGridView) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                        contentDescription = "Đổi kiểu xem",
                        tint = palette.textSecondary,
                        onClick = { isGridView = !isGridView },
                    )
                }

                // Compact quick path chips when sidebar hidden
                if (!showSidebar) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val chips = listOf(
                            "Home" to OsSeedData.USER_HOME,
                            "Projects" to OsSeedData.PROJECTS_PATH,
                            "Docs" to OsSeedData.DOCUMENTS_PATH,
                            "Downloads" to OsSeedData.DOWNLOADS_PATH,
                            "Desktop" to OsSeedData.DESKTOP_PATH,
                            "Thùng rác ($trashedCount)" to PATH_TRASH,
                        )
                        chips.forEach { (label, path) ->
                            val selected = currentPath == path
                            Surface(
                                color = if (selected) palette.accentSoft else palette.surfaceElevated,
                                shape = RoundedCornerShape(99.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) palette.accent else palette.border,
                                ),
                                modifier = Modifier.clickable { currentPath = path; selectedId = null },
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 9.5.sp,
                                    color = if (selected) palette.accent else palette.textSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }

                // Compact search bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Tìm kiếm...", fontSize = 10.5.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(14.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(6.dp),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )

                // File List / Grid (single-tap selects, double-tap opens, long-press opens context menu)
                if (visibleItems.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                if (currentPath == PATH_TRASH) Icons.Rounded.DeleteOutline else Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = palette.textMuted,
                                modifier = Modifier.size(34.dp),
                            )
                            Text(
                                text = if (currentPath == PATH_TRASH) "Thùng rác đang trống" else "Thư mục trống",
                                color = palette.textMuted,
                                fontSize = 11.sp,
                            )
                        }
                    }
                } else if (isGridView) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 86.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(visibleItems, key = { it.id }) { entry ->
                            val isCutGhost = clipboardEntry?.let { it.second && it.first.id == entry.id } == true
                            val isSelected = selectedId == entry.id
                            Box {
                                Surface(
                                    color = if (isSelected) palette.accentSoft else palette.surfaceElevated,
                                    shape = RoundedCornerShape(7.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) palette.accent else palette.border,
                                    ),
                                    modifier = Modifier
                                        .alpha(if (isCutGhost) 0.45f else 1f)
                                        .combinedClickable(
                                            onClick = { selectedId = entry.id },
                                            onDoubleClick = {
                                                if (currentPath != PATH_TRASH) {
                                                    if (entry.isFolder) {
                                                        currentPath = OsSeedData.joinPath(entry.parentPath, entry.name)
                                                        selectedId = null
                                                    } else {
                                                        onOpenFile(entry)
                                                    }
                                                }
                                            },
                                            onLongClick = {
                                                selectedId = entry.id
                                                contextMenuTarget = entry
                                            },
                                        ),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = fileIcon(entry),
                                            contentDescription = entry.name,
                                            tint = fileTint(entry),
                                            modifier = Modifier.size(28.dp),
                                        )
                                        Text(
                                            text = entry.name,
                                            fontSize = 10.sp,
                                            color = palette.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (contextMenuTarget?.id == entry.id) {
                                    FileContextMenu(
                                        entry = entry,
                                        isTrash = currentPath == PATH_TRASH,
                                        onDismiss = { contextMenuTarget = null },
                                        onOpen = {
                                            if (entry.isFolder) currentPath = OsSeedData.joinPath(entry.parentPath, entry.name)
                                            else onOpenFile(entry)
                                            contextMenuTarget = null
                                        },
                                        onCopy = { onCopy(entry); contextMenuTarget = null },
                                        onCut = { onCut(entry); contextMenuTarget = null },
                                        onRename = { dialogText = entry.name; renameTarget = entry; contextMenuTarget = null },
                                        onProperties = { propertiesTarget = entry; contextMenuTarget = null },
                                        onTrash = { onTrash(entry); contextMenuTarget = null },
                                        onRestore = { onRestore(entry); contextMenuTarget = null },
                                        onDeleteForever = { onDeletePermanently(entry.id); contextMenuTarget = null },
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        items(visibleItems, key = { it.id }) { entry ->
                            val isCutGhost = clipboardEntry?.let { it.second && it.first.id == entry.id } == true
                            val isSelected = selectedId == entry.id
                            Box {
                                Surface(
                                    color = if (isSelected) palette.accentSoft else palette.surfaceElevated,
                                    shape = RoundedCornerShape(6.dp),
                                    border = if (isSelected) BorderStroke(1.dp, palette.accent.copy(alpha = 0.6f)) else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .alpha(if (isCutGhost) 0.45f else 1f)
                                        .combinedClickable(
                                            onClick = { selectedId = entry.id },
                                            onDoubleClick = {
                                                if (currentPath != PATH_TRASH) {
                                                    if (entry.isFolder) {
                                                        currentPath = OsSeedData.joinPath(entry.parentPath, entry.name)
                                                        selectedId = null
                                                    } else {
                                                        onOpenFile(entry)
                                                    }
                                                }
                                            },
                                            onLongClick = {
                                                selectedId = entry.id
                                                contextMenuTarget = entry
                                            },
                                        ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    ) {
                                        Icon(
                                            imageVector = fileIcon(entry),
                                            contentDescription = entry.name,
                                            tint = fileTint(entry),
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.name,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = buildString {
                                                    append(if (entry.isFolder) "Thư mục" else formatBytes(entry.sizeBytes))
                                                    append(" • ")
                                                    append(formatDateShort(entry.updatedAt))
                                                },
                                                fontSize = 9.sp,
                                                color = palette.textMuted,
                                            )
                                        }

                                        if (currentPath == PATH_TRASH) {
                                            CompactToolIcon(Icons.Rounded.RestoreFromTrash, "Khôi phục", FluentEmerald) { onRestore(entry) }
                                            CompactToolIcon(Icons.Rounded.DeleteForever, "Xóa vĩnh viễn", FluentRose) { onDeletePermanently(entry.id) }
                                        } else {
                                            CompactToolIcon(Icons.Rounded.ContentCopy, "Sao chép", palette.textSecondary) { onCopy(entry) }
                                            CompactToolIcon(Icons.Rounded.ContentCut, "Cắt", palette.textSecondary) { onCut(entry) }
                                            CompactToolIcon(Icons.Rounded.Info, "Thuộc tính", FluentCyan) { propertiesTarget = entry }
                                            CompactToolIcon(Icons.Rounded.DriveFileRenameOutline, "Đổi tên", palette.textSecondary) {
                                                dialogText = entry.name
                                                renameTarget = entry
                                            }
                                            CompactToolIcon(Icons.Rounded.DeleteOutline, "Xóa", FluentRose) { onTrash(entry) }
                                        }
                                    }
                                }
                                if (contextMenuTarget?.id == entry.id) {
                                    FileContextMenu(
                                        entry = entry,
                                        isTrash = currentPath == PATH_TRASH,
                                        onDismiss = { contextMenuTarget = null },
                                        onOpen = {
                                            if (entry.isFolder) currentPath = OsSeedData.joinPath(entry.parentPath, entry.name)
                                            else onOpenFile(entry)
                                            contextMenuTarget = null
                                        },
                                        onCopy = { onCopy(entry); contextMenuTarget = null },
                                        onCut = { onCut(entry); contextMenuTarget = null },
                                        onRename = { dialogText = entry.name; renameTarget = entry; contextMenuTarget = null },
                                        onProperties = { propertiesTarget = entry; contextMenuTarget = null },
                                        onTrash = { onTrash(entry); contextMenuTarget = null },
                                        onRestore = { onRestore(entry); contextMenuTarget = null },
                                        onDeleteForever = { onDeletePermanently(entry.id); contextMenuTarget = null },
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Status Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surfaceSubtle)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = buildString {
                            append("${visibleItems.size} mục")
                            if (clipboardEntry != null) {
                                append(if (clipboardEntry.second) " • Đã cắt: ${clipboardEntry.first.name}" else " • Đã chép: ${clipboardEntry.first.name}")
                            }
                        },
                        fontSize = 9.sp,
                        color = palette.textMuted,
                    )
                    Text(
                        text = "Nhấp đúp mở • Đè mở menu",
                        fontSize = 9.sp,
                        color = palette.textMuted,
                    )
                }
            }
        }
    }

    // Create Folder / File Dialog
    showCreateDialog?.let { isFolder ->
        AlertDialog(
            onDismissRequest = { showCreateDialog = null },
            title = { Text(if (isFolder) "Tạo thư mục mới" else "Tạo tệp tin mới") },
            text = {
                OutlinedTextField(
                    value = dialogText,
                    onValueChange = { dialogText = it },
                    label = { Text(if (isFolder) "Tên thư mục" else "Tên tệp (vd: demo.kt, page.html)") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (dialogText.isNotBlank()) {
                            if (isFolder) onCreateFolder(currentPath, dialogText)
                            else onCreateFile(currentPath, dialogText, "// Tệp mới tạo trên DevOS 11\n")
                        }
                        showCreateDialog = null
                    }
                ) { Text("Tạo") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = null }) { Text("Hủy") }
            },
        )
    }

    // Rename Dialog
    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Đổi tên") },
            text = {
                OutlinedTextField(
                    value = dialogText,
                    onValueChange = { dialogText = it },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (dialogText.isNotBlank()) onRename(target, dialogText)
                    renameTarget = null
                }) { Text("Lưu") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Hủy") }
            },
        )
    }

    // File Properties Dialog
    propertiesTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { propertiesTarget = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(fileIcon(target), null, tint = fileTint(target), modifier = Modifier.size(22.dp))
                    Text("${target.name} - Thuộc tính", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PropertyRow("Loại tệp", if (target.isFolder) "Thư mục tệp tin" else "Tệp .${target.name.substringAfterLast('.', "txt").uppercase()}")
                    PropertyRow("Vị trí", target.parentPath)
                    PropertyRow("Kích thước", if (target.isFolder) "—" else "${formatBytes(target.sizeBytes)} (${target.sizeBytes} bytes)")
                    PropertyRow("Cập nhật lúc", formatDateShort(target.updatedAt))
                }
            },
            confirmButton = {
                TextButton(onClick = { propertiesTarget = null }) { Text("Đóng") }
            },
        )
    }
}

@Composable
private fun FileContextMenu(
    entry: FileEntryEntity,
    isTrash: Boolean,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onRename: () -> Unit,
    onProperties: () -> Unit,
    onTrash: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit,
) {
    DropdownMenu(expanded = true, onDismissRequest = onDismiss) {
        if (isTrash) {
            DropdownMenuItem(text = { Text("Khôi phục", fontSize = 12.sp) }, onClick = onRestore)
            DropdownMenuItem(text = { Text("Xóa vĩnh viễn", fontSize = 12.sp, color = FluentRose) }, onClick = onDeleteForever)
        } else {
            DropdownMenuItem(text = { Text(if (entry.isFolder) "Mở thư mục" else "Mở", fontSize = 12.sp) }, onClick = onOpen)
            DropdownMenuItem(text = { Text("Sao chép", fontSize = 12.sp) }, onClick = onCopy)
            DropdownMenuItem(text = { Text("Cắt", fontSize = 12.sp) }, onClick = onCut)
            DropdownMenuItem(text = { Text("Đổi tên", fontSize = 12.sp) }, onClick = onRename)
            DropdownMenuItem(text = { Text("Thuộc tính (Properties)", fontSize = 12.sp) }, onClick = onProperties)
            DropdownMenuItem(text = { Text("Chuyển vào Thùng rác", fontSize = 12.sp, color = FluentRose) }, onClick = onTrash)
        }
    }
}

@Composable
private fun PropertyRow(label: String, value: String) {
    val palette = LocalOsPalette.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("$label:", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.textSecondary, modifier = Modifier.width(86.dp))
        Text(value, fontSize = 11.sp, fontFamily = JetBrainsMono, color = palette.textPrimary)
    }
}

@Composable
private fun CompactToolIcon(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    tag: String? = null,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .let { if (tag != null) it.testTag(tag) else it }
            .clickable(onClick = onClick)
            .border(0.dp, Color.Transparent, RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun SidebarNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalOsPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) palette.accentSoft else Color.Transparent, RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) palette.accent else palette.textSecondary,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) palette.textPrimary else palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun fileIcon(entry: FileEntryEntity): ImageVector = when {
    entry.isFolder -> Icons.Rounded.Folder
    entry.name.endsWith(".kt") || entry.name.endsWith(".py") || entry.name.endsWith(".js") || entry.name.endsWith(".html") -> Icons.Rounded.Code
    else -> Icons.Rounded.Description
}

private fun fileTint(entry: FileEntryEntity): Color = when {
    entry.isFolder -> FluentAmber
    entry.name.endsWith(".kt") -> Color(0xFFA78BFA)
    entry.name.endsWith(".py") -> Color(0xFF34D399)
    entry.name.endsWith(".js") -> Color(0xFFFBBF24)
    entry.name.endsWith(".html") -> Color(0xFFFB923C)
    else -> FluentBlue
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> String.format("%.1f MB", bytes / (1024f * 1024f))
}

private fun formatDateShort(ms: Long): String =
    SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(ms))
