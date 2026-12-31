package com.example.ui.os.apps

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material.icons.rounded.WebAsset
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FileEntryEntity
import com.example.data.OsSeedData
import com.example.engine.CodeRunner
import com.example.engine.python.PythonInterpreter
import com.example.engine.python.PythonSession
import com.example.ui.theme.FluentEmerald
import com.example.ui.theme.FluentRose
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class VsActivityTab { EXPLORER, SEARCH, RUN, EXTENSIONS, SETTINGS }
private enum class VsPanelTab(val label: String) {
    PROBLEMS("PROBLEMS"),
    OUTPUT("OUTPUT"),
    REPL("REPL >>>"),
    STDIN("STDIN"),
}

private enum class VsReplKind { INFO, PROMPT, OUTPUT, VALUE, ERROR }

@Composable
fun CodeStudioApp(
    files: List<FileEntryEntity>,
    initialFileId: Long?,
    controlMode: String = "touch",
    onSaveFile: (FileEntryEntity, String) -> Unit,
    onCreateCodeFile: (parentPath: String, name: String, content: String) -> Unit,
    onCreateFolder: (parentPath: String, name: String) -> Unit = { _, _ -> },
    onTrashFile: (FileEntryEntity) -> Unit = {},
    onPreviewLocalhost: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val configuration = LocalConfiguration.current

    // Detect physical keyboard / PC mode -> hide mobile key helper bar on PC!
    val hasHardwareKeyboard = configuration.keyboard == Configuration.KEYBOARD_QWERTY &&
        configuration.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO
    val showMobileKeyBar = controlMode != "keyboard" && !hasHardwareKeyboard

    // Real user workspace entries (zero fake/demo files!)
    val workspaceEntries = remember(files) {
        files.filter { !it.isTrashed }
            .sortedWith(compareBy({ it.parentPath.lowercase() }, { !it.isFolder }, { it.name.lowercase() }))
    }
    val userFiles = remember(workspaceEntries) { workspaceEntries.filter { !it.isFolder } }

    // VS Code visual & editor preferences
    var isDarkTheme by remember { mutableStateOf(true) }
    var fontSizeSp by remember { mutableIntStateOf(11) }
    var tabSize by remember { mutableIntStateOf(4) }
    var showMinimap by remember { mutableStateOf(true) }
    var showSideBar by remember { mutableStateOf(true) }
    var showBottomPanel by remember { mutableStateOf(true) }
    var panelExpanded by remember { mutableStateOf(false) }
    var activeActivity by remember { mutableStateOf(VsActivityTab.EXPLORER) }
    var activePanelTab by remember { mutableStateOf(VsPanelTab.OUTPUT) }
    val vs = if (isDarkTheme) VsCodeDarkPalette else VsCodeLightPalette

    // Open editor tabs
    var openTabIds by remember { mutableStateOf(listOfNotNull(initialFileId)) }
    var activeFileId by remember { mutableStateOf(initialFileId) }
    val activeFile = userFiles.firstOrNull { it.id == activeFileId }
    val isPythonFile = activeFile?.name?.endsWith(".py", ignoreCase = true) == true

    // Editor state + undo/redo stack
    var editorValue by remember(activeFile?.id) {
        mutableStateOf(TextFieldValue(activeFile?.content.orEmpty()))
    }
    var undoStack by remember(activeFile?.id) { mutableStateOf(listOf<TextFieldValue>()) }
    var redoStack by remember(activeFile?.id) { mutableStateOf(listOf<TextFieldValue>()) }
    var lastSavedContent by remember(activeFile?.id) { mutableStateOf(activeFile?.content.orEmpty()) }
    var saveStatusText by remember { mutableStateOf("Auto Save") }

    // Auto-save debounce (~450ms after typing stops) + instant flush on file switch / close
    val latestFile by rememberUpdatedState(activeFile)
    val latestText by rememberUpdatedState(editorValue.text)
    val latestSaved by rememberUpdatedState(lastSavedContent)

    LaunchedEffect(activeFile?.id, editorValue.text) {
        val file = activeFile ?: return@LaunchedEffect
        if (editorValue.text != lastSavedContent) {
            saveStatusText = "Đang lưu..."
            delay(450)
            onSaveFile(file, editorValue.text)
            lastSavedContent = editorValue.text
            saveStatusText = "Đã lưu"
        }
    }

    DisposableEffect(activeFile?.id) {
        onDispose {
            val file = latestFile
            if (file != null && latestText != latestSaved) {
                onSaveFile(file, latestText)
            }
        }
    }

    // Mobile modifier key states (Shift / Ctrl / Alt)
    var ctrlActive by remember { mutableStateOf(false) }
    var shiftActive by remember { mutableStateOf(false) }
    var altActive by remember { mutableStateOf(false) }

    // Runtime output & REPL
    var stdinText by remember { mutableStateOf("") }
    var consoleLines by remember {
        mutableStateOf(
            listOf("[${PythonInterpreter.VERSION_BANNER}] Sẵn sàng.")
        )
    }
    var problemLines by remember { mutableStateOf<List<String>>(emptyList()) }
    var errorLine by remember { mutableStateOf<Int?>(null) }
    var isRunning by remember { mutableStateOf(false) }
    var lastDurationMs by remember { mutableStateOf<Long?>(null) }
    var lastHtmlPreview by remember { mutableStateOf<String?>(null) }

    val replSession = remember { PythonSession() }
    var replInput by remember { mutableStateOf("") }
    var replHistory by remember {
        mutableStateOf(
            listOf(
                PythonInterpreter.VERSION_BANNER to VsReplKind.INFO,
            )
        )
    }

    // Search sidebar state
    var searchQuery by remember { mutableStateOf("") }
    var currentCreateParent by remember { mutableStateOf(OsSeedData.ROOT_DRIVE) }
    var showCreateFileDialog by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var dialogName by remember { mutableStateOf("") }
    var openMenuName by remember { mutableStateOf<String?>(null) }

    val pyHighlighter = remember { PythonSyntaxTransformation() }

    // Sync external open-file requests
    LaunchedEffect(initialFileId) {
        if (initialFileId != null) {
            if (initialFileId !in openTabIds) openTabIds = openTabIds + initialFileId
            activeFileId = initialFileId
        }
    }

    // Keep open tabs clean if a file is deleted
    LaunchedEffect(userFiles) {
        val validIds = userFiles.map { it.id }.toSet()
        val pruned = openTabIds.filter { it in validIds }
        if (pruned.size != openTabIds.size) {
            openTabIds = pruned
            if (activeFileId !in validIds) {
                activeFileId = pruned.lastOrNull()
            }
        }
    }

    // Helpers
    fun applyEdit(next: TextFieldValue, recordUndo: Boolean = true) {
        if (recordUndo && next.text != editorValue.text) {
            undoStack = (undoStack + editorValue).takeLast(40)
            redoStack = emptyList()
        }
        editorValue = next
    }

    fun openFile(file: FileEntryEntity) {
        // Flush pending auto-save before switching
        activeFile?.let { cur ->
            if (editorValue.text != lastSavedContent) {
                onSaveFile(cur, editorValue.text)
                lastSavedContent = editorValue.text
            }
        }
        if (file.id !in openTabIds) openTabIds = openTabIds + file.id
        activeFileId = file.id
        errorLine = null
    }

    fun closeTab(id: Long) {
        if (id == activeFile?.id && editorValue.text != lastSavedContent) {
            onSaveFile(activeFile, editorValue.text)
        }
        val nextTabs = openTabIds.filterNot { it == id }
        openTabIds = nextTabs
        if (activeFileId == id) activeFileId = nextTabs.lastOrNull()
    }

    fun insertAtCursor(str: String) {
        val t = editorValue.text
        val s = editorValue.selection.start.coerceIn(0, t.length)
        val e = editorValue.selection.end.coerceIn(0, t.length)
        val updated = t.substring(0, s) + str + t.substring(e)
        val cursor = (s + str.length).coerceIn(0, updated.length)
        applyEdit(TextFieldValue(updated, TextRange(cursor)))
    }

    fun undoEdit() {
        val prev = undoStack.lastOrNull() ?: return
        redoStack = (redoStack + editorValue).takeLast(40)
        undoStack = undoStack.dropLast(1)
        editorValue = prev
    }

    fun redoEdit() {
        val next = redoStack.lastOrNull() ?: return
        undoStack = (undoStack + editorValue).takeLast(40)
        redoStack = redoStack.dropLast(1)
        editorValue = next
    }

    fun toggleCommentCurrentLine() {
        val t = editorValue.text
        val cursor = editorValue.selection.start.coerceIn(0, t.length)
        val lineStart = t.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
        val lineEnd = t.indexOf('\n', cursor).let { if (it < 0) t.length else it }
        val line = t.substring(lineStart, lineEnd)
        val prefix = if (isPythonFile) "# " else "// "
        val replaced = if (line.trimStart().startsWith(prefix.trim())) {
            line.replaceFirst(Regex("^(\\s*)${Regex.escape(prefix.trim())} ?"), "$1")
        } else {
            prefix + line
        }
        val updated = t.substring(0, lineStart) + replaced + t.substring(lineEnd)
        applyEdit(TextFieldValue(updated, TextRange((lineStart + replaced.length).coerceAtMost(updated.length))))
    }

    fun duplicateCurrentLine() {
        val t = editorValue.text
        val cursor = editorValue.selection.start.coerceIn(0, t.length)
        val lineStart = t.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
        val lineEnd = t.indexOf('\n', cursor).let { if (it < 0) t.length else it }
        val line = t.substring(lineStart, lineEnd)
        val updated = t.substring(0, lineEnd) + "\n" + line + t.substring(lineEnd)
        applyEdit(TextFieldValue(updated, TextRange((lineEnd + 1 + line.length).coerceAtMost(updated.length))))
    }

    fun moveCursor(dir: String) {
        val t = editorValue.text
        val cur = editorValue.selection.start.coerceIn(0, t.length)
        val target = when (dir) {
            "left" -> (cur - 1).coerceAtLeast(0)
            "right" -> (cur + 1).coerceAtMost(t.length)
            "up" -> {
                val ls = t.lastIndexOf('\n', (cur - 1).coerceAtLeast(0))
                if (ls <= 0 && cur == 0) 0 else if (ls < 0) 0 else {
                    val col = cur - (ls + 1)
                    val prevStart = t.lastIndexOf('\n', (ls - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
                    val prevLen = ls - prevStart
                    (prevStart + col.coerceAtMost(prevLen)).coerceIn(0, t.length)
                }
            }
            "down" -> {
                val le = t.indexOf('\n', cur)
                if (le < 0) t.length else {
                    val ls = t.lastIndexOf('\n', (cur - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
                    val col = cur - ls
                    val nextEnd = t.indexOf('\n', le + 1).let { if (it < 0) t.length else it }
                    val nextLen = nextEnd - (le + 1)
                    (le + 1 + col.coerceAtMost(nextLen)).coerceIn(0, t.length)
                }
            }
            else -> cur
        }
        editorValue = editorValue.copy(selection = TextRange(target))
    }

    fun moveHomeEnd(isEnd: Boolean) {
        val t = editorValue.text
        val cur = editorValue.selection.start.coerceIn(0, t.length)
        val pos = if (isEnd) {
            t.indexOf('\n', cur).let { if (it < 0) t.length else it }
        } else {
            t.lastIndexOf('\n', (cur - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
        }
        editorValue = editorValue.copy(selection = TextRange(pos))
    }

    fun runCurrentCode() {
        val file = activeFile ?: return
        if (isRunning) return
        val source = editorValue.text
        onSaveFile(file, source)
        lastSavedContent = source
        saveStatusText = "Đã lưu"
        showBottomPanel = true
        activePanelTab = VsPanelTab.OUTPUT
        isRunning = true
        errorLine = null
        scope.launch {
            val result = withContext(Dispatchers.Default) {
                CodeRunner.run(file.name, source, stdinText)
            }
            consoleLines = result.outputLines
            problemLines = if (result.success) emptyList() else result.outputLines.filter {
                it.contains("Error", true) || it.startsWith("  File ")
            }
            errorLine = result.errorLine
            lastDurationMs = result.durationMs
            lastHtmlPreview = result.htmlPreview
            isRunning = false
        }
    }

    fun runReplCommand() {
        val cmd = replInput.trim()
        if (cmd.isEmpty()) return
        replInput = ""
        val next = replHistory.toMutableList()
        next.add(">>> $cmd" to VsReplKind.PROMPT)
        val res = replSession.execute("<stdin>", cmd, stdinText = "", echoLastExpr = true)
        res.outputLines.forEach { out -> next.add(out to if (res.success) VsReplKind.OUTPUT else VsReplKind.ERROR) }
        res.lastExprValue?.let { v -> next.add(v to VsReplKind.VALUE) }
        replHistory = next.takeLast(120)
    }

    fun handleCtrlShortcut(key: String) {
        ctrlActive = false
        when (key) {
            "A" -> editorValue = editorValue.copy(selection = TextRange(0, editorValue.text.length))
            "Z" -> undoEdit()
            "Y" -> redoEdit()
            "D" -> duplicateCurrentLine()
            "/" -> toggleCommentCurrentLine()
            "R" -> runCurrentCode()
            "C" -> {
                val s = editorValue.selection.min.coerceIn(0, editorValue.text.length)
                val e = editorValue.selection.max.coerceIn(0, editorValue.text.length)
                if (e > s) clipboard.setText(AnnotatedString(editorValue.text.substring(s, e)))
            }
            "X" -> {
                val s = editorValue.selection.min.coerceIn(0, editorValue.text.length)
                val e = editorValue.selection.max.coerceIn(0, editorValue.text.length)
                if (e > s) {
                    clipboard.setText(AnnotatedString(editorValue.text.substring(s, e)))
                    applyEdit(
                        TextFieldValue(
                            editorValue.text.removeRange(s, e),
                            TextRange(s),
                        )
                    )
                }
            }
            "V" -> clipboard.getText()?.text?.let { insertAtCursor(it) }
        }
    }

    // Cursor Ln/Col calculation
    val cursorPos = editorValue.selection.start.coerceIn(0, editorValue.text.length)
    val beforeCursor = editorValue.text.substring(0, cursorPos)
    val curLineNumber = beforeCursor.count { it == '\n' } + 1
    val curColNumber = cursorPos - beforeCursor.lastIndexOf('\n')

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(vs.editorBg)) {
        val compactPane = maxWidth < 460.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Classic VS Code Top Menu Bar (minimalist)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(27.dp)
                    .background(vs.titleBar)
                    .border(0.5.dp, vs.border)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(Icons.Rounded.Code, null, tint = Color(0xFF007ACC), modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))

                    // File Menu
                    MenuBarButton("File", openMenuName == "file", vs, onClick = { openMenuName = "file" }) {
                        DropdownMenu(expanded = openMenuName == "file", onDismissRequest = { openMenuName = null }) {
                            DropdownMenuItem(text = { Text("Tệp mới (New File)", fontSize = 11.5.sp) }, onClick = {
                                openMenuName = null; dialogName = ""; showCreateFileDialog = true
                            })
                            DropdownMenuItem(text = { Text("Thư mục mới (New Folder)", fontSize = 11.5.sp) }, onClick = {
                                openMenuName = null; dialogName = ""; showCreateFolderDialog = true
                            })
                            if (activeFile != null) {
                                DropdownMenuItem(text = { Text("Đóng tab hiện tại", fontSize = 11.5.sp) }, onClick = {
                                    openMenuName = null; closeTab(activeFile.id)
                                })
                            }
                        }
                    }

                    // Edit Menu
                    MenuBarButton("Edit", openMenuName == "edit", vs, onClick = { openMenuName = "edit" }) {
                        DropdownMenu(expanded = openMenuName == "edit", onDismissRequest = { openMenuName = null }) {
                            DropdownMenuItem(text = { Text("Hoàn tác (Undo)", fontSize = 11.5.sp) }, onClick = { openMenuName = null; undoEdit() })
                            DropdownMenuItem(text = { Text("Làm lại (Redo)", fontSize = 11.5.sp) }, onClick = { openMenuName = null; redoEdit() })
                            DropdownMenuItem(text = { Text("Bật/tắt ghi chú (Comment)", fontSize = 11.5.sp) }, onClick = { openMenuName = null; toggleCommentCurrentLine() })
                            DropdownMenuItem(text = { Text("Nhân đôi dòng", fontSize = 11.5.sp) }, onClick = { openMenuName = null; duplicateCurrentLine() })
                        }
                    }

                    // View Menu
                    MenuBarButton("View", openMenuName == "view", vs, onClick = { openMenuName = "view" }) {
                        DropdownMenu(expanded = openMenuName == "view", onDismissRequest = { openMenuName = null }) {
                            DropdownMenuItem(text = { Text("Ẩn/hiện Side Bar", fontSize = 11.5.sp) }, onClick = { openMenuName = null; showSideBar = !showSideBar })
                            DropdownMenuItem(text = { Text("Ẩn/hiện Panel", fontSize = 11.5.sp) }, onClick = { openMenuName = null; showBottomPanel = !showBottomPanel })
                            DropdownMenuItem(text = { Text("Ẩn/hiện Minimap", fontSize = 11.5.sp) }, onClick = { openMenuName = null; showMinimap = !showMinimap })
                            DropdownMenuItem(text = { Text(if (isDarkTheme) "Chế độ Sáng (Light+)" else "Chế độ Tối (Dark+)", fontSize = 11.5.sp) }, onClick = {
                                openMenuName = null; isDarkTheme = !isDarkTheme
                            })
                        }
                    }

                    // Run Menu
                    MenuBarButton("Run", openMenuName == "run", vs, onClick = { openMenuName = "run" }) {
                        DropdownMenu(expanded = openMenuName == "run", onDismissRequest = { openMenuName = null }) {
                            DropdownMenuItem(text = { Text("Chạy tệp đang mở", fontSize = 11.5.sp) }, onClick = { openMenuName = null; runCurrentCode() })
                            DropdownMenuItem(text = { Text("Mở Python REPL >>>", fontSize = 11.5.sp) }, onClick = {
                                openMenuName = null; showBottomPanel = true; activePanelTab = VsPanelTab.REPL
                            })
                        }
                    }
                }

                // Right-side VS Code Layout & Quick Run Icons (no manual Save button!)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (activeFile != null) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clickable { runCurrentCode() }
                                .testTag("codestudio_run_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.PlayArrow, "Chạy", tint = FluentEmerald, modifier = Modifier.size(16.dp))
                        }
                    }
                    if (activeFile?.name?.endsWith(".html", true) == true) {
                        Box(
                            modifier = Modifier.size(24.dp).clickable { onPreviewLocalhost() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.WebAsset, "Xem localhost", tint = Color(0xFFFB923C), modifier = Modifier.size(14.dp))
                        }
                    }
                    Box(
                        modifier = Modifier.size(24.dp).clickable { showSideBar = !showSideBar },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.ViewSidebar,
                            "Toggle Side Bar",
                            tint = if (showSideBar) vs.textPrimary else vs.textMuted,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            // 2. Main VS Code Body: Activity Bar | Side Bar | Editor Group (+ Bottom Panel)
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Far-Left Activity Bar
                Column(
                    modifier = Modifier
                        .width(36.dp)
                        .fillMaxHeight()
                        .background(vs.activityBar),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        VsActivityIcon(
                            Icons.Rounded.FileCopy,
                            "Explorer",
                            showSideBar && activeActivity == VsActivityTab.EXPLORER,
                            vs,
                            tag = "vscode_activity_explorer",
                        ) {
                            if (showSideBar && activeActivity == VsActivityTab.EXPLORER) showSideBar = false
                            else { activeActivity = VsActivityTab.EXPLORER; showSideBar = true }
                        }
                        VsActivityIcon(
                            Icons.Rounded.Search,
                            "Search",
                            showSideBar && activeActivity == VsActivityTab.SEARCH,
                            vs,
                            tag = "vscode_activity_search",
                        ) {
                            if (showSideBar && activeActivity == VsActivityTab.SEARCH) showSideBar = false
                            else { activeActivity = VsActivityTab.SEARCH; showSideBar = true }
                        }
                        VsActivityIcon(
                            Icons.Rounded.BugReport,
                            "Run and Debug",
                            showSideBar && activeActivity == VsActivityTab.RUN,
                            vs,
                            tag = "vscode_activity_run",
                        ) {
                            if (showSideBar && activeActivity == VsActivityTab.RUN) showSideBar = false
                            else { activeActivity = VsActivityTab.RUN; showSideBar = true }
                        }
                        VsActivityIcon(
                            Icons.Rounded.Extension,
                            "Python Runtime",
                            showSideBar && activeActivity == VsActivityTab.EXTENSIONS,
                            vs,
                        ) {
                            if (showSideBar && activeActivity == VsActivityTab.EXTENSIONS) showSideBar = false
                            else { activeActivity = VsActivityTab.EXTENSIONS; showSideBar = true }
                        }
                    }

                    VsActivityIcon(
                        Icons.Rounded.Settings,
                        "Editor Settings",
                        showSideBar && activeActivity == VsActivityTab.SETTINGS,
                        vs,
                    ) {
                        if (showSideBar && activeActivity == VsActivityTab.SETTINGS) showSideBar = false
                        else { activeActivity = VsActivityTab.SETTINGS; showSideBar = true }
                    }
                }

                // Primary Collapsible Side Bar
                if (showSideBar) {
                    Column(
                        modifier = Modifier
                            .width(if (compactPane) 138.dp else 168.dp)
                            .fillMaxHeight()
                            .background(vs.sideBar)
                            .border(0.5.dp, vs.border),
                    ) {
                        when (activeActivity) {
                            VsActivityTab.EXPLORER -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("EXPLORER", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = vs.textSecondary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clickable {
                                                    currentCreateParent = OsSeedData.ROOT_DRIVE
                                                    dialogName = ""
                                                    showCreateFileDialog = true
                                                }
                                                .testTag("codestudio_new_file_button"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Rounded.NoteAdd, "Tệp mới", tint = vs.textSecondary, modifier = Modifier.size(13.dp))
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clickable {
                                                    currentCreateParent = OsSeedData.ROOT_DRIVE
                                                    dialogName = ""
                                                    showCreateFolderDialog = true
                                                }
                                                .testTag("codestudio_new_folder_button"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Rounded.CreateNewFolder, "Thư mục mới", tint = vs.textSecondary, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                }
                                HorizontalDivider(thickness = 0.5.dp, color = vs.border)

                                if (workspaceEntries.isEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            "Chưa có tệp hoặc thư mục nào.",
                                            fontSize = 10.sp,
                                            color = vs.textMuted,
                                        )
                                        Surface(
                                            color = vs.accent,
                                            shape = RoundedCornerShape(3.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    currentCreateParent = OsSeedData.ROOT_DRIVE
                                                    dialogName = ""
                                                    showCreateFileDialog = true
                                                },
                                        ) {
                                            Text(
                                                "Tạo tệp mới",
                                                fontSize = 10.sp,
                                                color = Color.White,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            )
                                        }
                                    }
                                } else {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize().padding(vertical = 2.dp),
                                    ) {
                                        items(workspaceEntries, key = { it.id }) { entry ->
                                            val depth = entry.parentPath.trimEnd('\\').count { it == '\\' }.coerceIn(0, 4)
                                            val isSelected = entry.id == activeFile?.id
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(if (isSelected) vs.accent.copy(alpha = 0.25f) else Color.Transparent)
                                                    .clickable {
                                                        if (entry.isFolder) {
                                                            currentCreateParent = OsSeedData.joinPath(entry.parentPath, entry.name)
                                                            dialogName = ""
                                                            showCreateFileDialog = true
                                                        } else {
                                                            openFile(entry)
                                                        }
                                                    }
                                                    .padding(start = (6 + depth * 8).dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            ) {
                                                if (entry.isFolder) {
                                                    Icon(Icons.Rounded.Folder, null, tint = Color(0xFFD9A652), modifier = Modifier.size(13.dp))
                                                } else {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(6.dp)
                                                            .background(extColor(entry.name), CircleShape)
                                                    )
                                                }
                                                Text(
                                                    text = entry.name,
                                                    fontSize = 10.sp,
                                                    fontFamily = JetBrainsMono,
                                                    color = if (isSelected) Color.White else vs.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                if (isSelected || entry.isFolder) {
                                                    Icon(
                                                        Icons.Rounded.DeleteOutline,
                                                        "Xóa",
                                                        tint = vs.textMuted,
                                                        modifier = Modifier
                                                            .size(12.dp)
                                                            .clickable { onTrashFile(entry) },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            VsActivityTab.SEARCH -> {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text("SEARCH", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = vs.textSecondary)
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = TextStyle(fontSize = 10.5.sp, color = vs.textPrimary, fontFamily = JetBrainsMono),
                                        cursorBrush = SolidColor(vs.accent),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(vs.editorBg, RoundedCornerShape(3.dp))
                                            .border(0.8.dp, vs.border, RoundedCornerShape(3.dp))
                                            .padding(horizontal = 6.dp, vertical = 5.dp),
                                        decorationBox = { inner ->
                                            if (searchQuery.isEmpty()) Text("Tìm trong tệp...", fontSize = 10.sp, color = vs.textMuted)
                                            inner()
                                        },
                                    )
                                    if (searchQuery.isNotBlank()) {
                                        val matches = remember(searchQuery, userFiles) {
                                            userFiles.flatMap { f ->
                                                f.content.lines().mapIndexedNotNull { idx, line ->
                                                    if (line.contains(searchQuery, true)) Triple(f, idx + 1, line.trim()) else null
                                                }
                                            }.take(40)
                                        }
                                        Text("${matches.size} kết quả", fontSize = 9.sp, color = vs.textMuted)
                                        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            items(matches) { (f, ln, snippet) ->
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { openFile(f) }
                                                        .padding(vertical = 2.dp),
                                                ) {
                                                    Text("${f.name}:$ln", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = vs.accent)
                                                    Text(snippet, fontSize = 9.sp, fontFamily = JetBrainsMono, color = vs.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            VsActivityTab.RUN -> {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text("RUN & DEBUG", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = vs.textSecondary)
                                    Surface(
                                        color = if (activeFile != null) FluentEmerald else vs.tabInactive,
                                        shape = RoundedCornerShape(3.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = activeFile != null) { runCurrentCode() },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, null, tint = Color(0xFF042416), modifier = Modifier.size(14.dp))
                                            Text(" Chạy ${activeFile?.name ?: ""}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF042416), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    Text("STDIN (input()):", fontSize = 9.sp, color = vs.textSecondary)
                                    BasicTextField(
                                        value = stdinText,
                                        onValueChange = { stdinText = it },
                                        textStyle = TextStyle(fontSize = 10.sp, color = vs.textPrimary, fontFamily = JetBrainsMono),
                                        cursorBrush = SolidColor(vs.accent),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(74.dp)
                                            .background(vs.editorBg, RoundedCornerShape(3.dp))
                                            .border(0.8.dp, vs.border, RoundedCornerShape(3.dp))
                                            .padding(6.dp),
                                    )
                                }
                            }

                            VsActivityTab.EXTENSIONS -> {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text("RUNTIME INSTALLED", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = vs.textSecondary)
                                    Surface(color = vs.editorBg, shape = RoundedCornerShape(4.dp), modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(7.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text("Python (DevPy)", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = FluentEmerald)
                                            Text("v3.12.7 • Built-in Engine", fontSize = 9.sp, color = vs.textSecondary)
                                            Text("math, random, statistics, json, re, collections, time, datetime, string, sys, os", fontSize = 8.5.sp, color = vs.textMuted)
                                        }
                                    }
                                }
                            }

                            VsActivityTab.SETTINGS -> {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(8.dp).verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text("SETTINGS", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = vs.textSecondary)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Dark+ Theme", fontSize = 10.sp, color = vs.textPrimary)
                                        Switch(checked = isDarkTheme, onCheckedChange = { isDarkTheme = it })
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Minimap", fontSize = 10.sp, color = vs.textPrimary)
                                        Switch(checked = showMinimap, onCheckedChange = { showMinimap = it })
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Cỡ chữ: ${fontSizeSp}sp", fontSize = 10.sp, color = vs.textPrimary)
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("-", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = vs.accent, modifier = Modifier.clickable { fontSizeSp = (fontSizeSp - 1).coerceAtLeast(9) }.padding(horizontal = 4.dp))
                                            Text("+", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = vs.accent, modifier = Modifier.clickable { fontSizeSp = (fontSizeSp + 1).coerceAtMost(15) }.padding(horizontal = 4.dp))
                                        }
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Tab Size: $tabSize", fontSize = 10.sp, color = vs.textPrimary)
                                        Text(
                                            if (tabSize == 4) "Đổi thành 2" else "Đổi thành 4",
                                            fontSize = 9.5.sp,
                                            color = vs.accent,
                                            modifier = Modifier.clickable { tabSize = if (tabSize == 4) 2 else 4 },
                                        )
                                    }
                                    Text("Tự động lưu: Luôn bật", fontSize = 9.5.sp, color = FluentEmerald)
                                }
                            }
                        }
                    }
                }

                // Right Area: Tab Bar + Breadcrumb + Editor (+ Minimap) + Bottom Panel
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Editor Tab Bar
                    if (openTabIds.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(27.dp)
                                .background(vs.tabBar)
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            openTabIds.forEach { tid ->
                                val f = userFiles.firstOrNull { it.id == tid } ?: return@forEach
                                val active = f.id == activeFile?.id
                                val isDirty = active && editorValue.text != lastSavedContent
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .background(if (active) vs.tabActive else vs.tabInactive)
                                        .clickable { openFile(f) },
                                ) {
                                    if (active) {
                                        Box(modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().height(1.8.dp).background(vs.accent))
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxHeight().padding(horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Box(modifier = Modifier.size(6.dp).background(extColor(f.name), CircleShape))
                                        Text(f.name, fontSize = 10.sp, fontFamily = JetBrainsMono, color = if (active) vs.textPrimary else vs.textSecondary)
                                        if (isDirty) {
                                            Box(modifier = Modifier.size(5.dp).background(Color(0xFFFBBF24), CircleShape))
                                        }
                                        Icon(
                                            Icons.Rounded.Close,
                                            "Đóng",
                                            tint = vs.textMuted,
                                            modifier = Modifier.size(12.dp).clickable { closeTab(f.id) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Breadcrumb Bar
                    if (activeFile != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(18.dp)
                                .background(vs.editorBg)
                                .border(0.4.dp, vs.border.copy(alpha = 0.4f))
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${activeFile.parentPath.trimEnd('\\')} > ${activeFile.name}",
                                fontSize = 8.5.sp,
                                fontFamily = JetBrainsMono,
                                color = vs.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Editor Pane (or Minimalist Empty Welcome Screen)
                    val editorWeight = when {
                        !showBottomPanel -> 1f
                        panelExpanded -> 0.25f
                        else -> 0.62f
                    }
                    Box(modifier = Modifier.weight(editorWeight).fillMaxWidth().background(vs.editorBg)) {
                        if (activeFile == null) {
                            // Minimalist VS Code Empty State
                            Column(
                                modifier = Modifier.align(Alignment.Center).padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.Code, null, tint = vs.textMuted.copy(alpha = 0.35f), modifier = Modifier.size(44.dp))
                                Text("VS Code (DevOS)", fontSize = 14.sp, fontWeight = FontWeight.Light, color = vs.textSecondary)
                                Text("Tạo tệp mới để bắt đầu viết code • Tự động lưu", fontSize = 10.sp, color = vs.textMuted)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        color = vs.accent,
                                        shape = RoundedCornerShape(3.dp),
                                        modifier = Modifier.clickable {
                                            currentCreateParent = OsSeedData.ROOT_DRIVE
                                            dialogName = ""
                                            showCreateFileDialog = true
                                        },
                                    ) {
                                        Text("New File", fontSize = 10.5.sp, color = Color.White, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                    }
                                    Surface(
                                        color = vs.tabInactive,
                                        shape = RoundedCornerShape(3.dp),
                                        modifier = Modifier.clickable {
                                            currentCreateParent = OsSeedData.ROOT_DRIVE
                                            dialogName = ""
                                            showCreateFolderDialog = true
                                        },
                                    ) {
                                        Text("New Folder", fontSize = 10.5.sp, color = vs.textPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                    }
                                    Surface(
                                        color = vs.tabInactive,
                                        shape = RoundedCornerShape(3.dp),
                                        modifier = Modifier.clickable { showBottomPanel = true; activePanelTab = VsPanelTab.REPL },
                                    ) {
                                        Text("Python REPL", fontSize = 10.5.sp, color = FluentEmerald, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                    }
                                }
                            }
                        } else {
                            Row(modifier = Modifier.fillMaxSize()) {
                                val lineCount = editorValue.text.lines().size.coerceAtLeast(1)
                                val vScroll = rememberScrollState()
                                val hScroll = rememberScrollState()
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .verticalScroll(vScroll)
                                        .padding(top = 4.dp, bottom = 8.dp),
                                ) {
                                    // Line number gutter
                                    Column(
                                        modifier = Modifier.width(34.dp).padding(end = 6.dp),
                                        horizontalAlignment = Alignment.End,
                                    ) {
                                        for (ln in 1..lineCount) {
                                            val isErr = ln == errorLine
                                            val isCur = ln == curLineNumber
                                            Text(
                                                text = ln.toString(),
                                                fontFamily = JetBrainsMono,
                                                fontSize = fontSizeSp.sp,
                                                lineHeight = (fontSizeSp * 1.5f).sp,
                                                fontWeight = if (isErr || isCur) FontWeight.Bold else FontWeight.Normal,
                                                color = when {
                                                    isErr -> Color(0xFFFB7185)
                                                    isCur -> vs.textPrimary
                                                    else -> vs.textMuted
                                                },
                                            )
                                        }
                                    }
                                    Box(modifier = Modifier.weight(1f).horizontalScroll(hScroll)) {
                                        BasicTextField(
                                            value = editorValue,
                                            onValueChange = { next -> applyEdit(next) },
                                            textStyle = TextStyle(
                                                fontFamily = JetBrainsMono,
                                                fontSize = fontSizeSp.sp,
                                                lineHeight = (fontSizeSp * 1.5f).sp,
                                                color = vs.textPrimary,
                                            ),
                                            cursorBrush = SolidColor(vs.accent),
                                            visualTransformation = if (isPythonFile) pyHighlighter else VisualTransformation.None,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("codestudio_editor"),
                                        )
                                    }
                                }

                                if (showMinimap && !compactPane) {
                                    VsCodeMinimap(
                                        code = editorValue.text,
                                        errorLine = errorLine,
                                        vs = vs,
                                    )
                                }
                            }
                        }
                    }

                    // Collapsible Bottom Panel (VS Code Style)
                    if (showBottomPanel) {
                        val panelWeight = if (panelExpanded) 0.75f else 0.38f
                        Column(
                            modifier = Modifier
                                .weight(panelWeight)
                                .fillMaxWidth()
                                .background(vs.panelBg)
                                .border(0.6.dp, vs.border),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(24.dp)
                                    .background(vs.panelBg)
                                    .padding(horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    VsPanelTab.entries.forEach { tab ->
                                        val active = tab == activePanelTab
                                        val label = if (tab == VsPanelTab.PROBLEMS && problemLines.isNotEmpty()) {
                                            "PROBLEMS (${problemLines.size})"
                                        } else tab.label
                                        Column(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .clickable { activePanelTab = tab }
                                                .testTag("console_tab_${tab.name.lowercase()}"),
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            Text(
                                                text = label,
                                                fontSize = 9.sp,
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                                color = if (active) vs.textPrimary else vs.textMuted,
                                            )
                                            if (active) {
                                                Box(modifier = Modifier.width(34.dp).height(1.5.dp).background(vs.accent))
                                            }
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    if (activePanelTab == VsPanelTab.REPL) {
                                        Box(
                                            modifier = Modifier.size(20.dp).clickable {
                                                replSession.reset()
                                                replHistory = listOf("Đã reset phiên Python." to VsReplKind.INFO)
                                            },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Rounded.Refresh, "Reset REPL", tint = vs.textMuted, modifier = Modifier.size(12.dp))
                                        }
                                        Box(
                                            modifier = Modifier.size(20.dp).clickable { replHistory = emptyList() },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Rounded.DeleteSweep, "Xóa", tint = vs.textMuted, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                    Box(
                                        modifier = Modifier.size(20.dp).clickable { panelExpanded = !panelExpanded },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            if (panelExpanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                                            "Phóng to/thu nhỏ panel",
                                            tint = vs.textMuted,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                    Box(
                                        modifier = Modifier.size(20.dp).clickable { showBottomPanel = false },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.Close, "Đóng panel", tint = vs.textMuted, modifier = Modifier.size(12.dp))
                                    }
                                }
                            }

                            when (activePanelTab) {
                                VsPanelTab.PROBLEMS -> {
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(8.dp).verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        if (problemLines.isEmpty()) {
                                            Text("No problems have been detected in the workspace.", fontSize = 10.sp, color = vs.textMuted)
                                        } else {
                                            problemLines.forEach { line ->
                                                Text(line, fontFamily = JetBrainsMono, fontSize = 9.5.sp, color = FluentRose)
                                            }
                                        }
                                    }
                                }

                                VsPanelTab.OUTPUT -> {
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 5.dp).verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        consoleLines.forEach { line ->
                                            Text(
                                                text = line,
                                                fontFamily = JetBrainsMono,
                                                fontSize = 10.sp,
                                                lineHeight = 14.sp,
                                                color = when {
                                                    line.contains("Error", true) || line.startsWith("Traceback") -> Color(0xFFFB7185)
                                                    line.contains("exit code 0") -> Color(0xFF34D399)
                                                    line.startsWith("[") -> Color(0xFF7DD3FC)
                                                    line.startsWith("  File ") -> Color(0xFFFBBF24)
                                                    else -> vs.textPrimary
                                                },
                                            )
                                        }
                                        if (lastHtmlPreview != null && activeFile?.name?.endsWith(".html", true) == true) {
                                            Text(
                                                "Mở xem trước localhost:3000 →",
                                                fontSize = 10.sp,
                                                color = vs.accent,
                                                modifier = Modifier.padding(top = 4.dp).clickable { onPreviewLocalhost() },
                                            )
                                        }
                                    }
                                }

                                VsPanelTab.REPL -> {
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        val rScroll = rememberScrollState()
                                        LaunchedEffect(replHistory.size) { rScroll.animateScrollTo(rScroll.maxValue) }
                                        Column(
                                            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rScroll).padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            replHistory.forEach { (txt, kind) ->
                                                Text(
                                                    text = txt,
                                                    fontFamily = JetBrainsMono,
                                                    fontSize = 10.sp,
                                                    color = when (kind) {
                                                        VsReplKind.INFO -> Color(0xFF7DD3FC)
                                                        VsReplKind.PROMPT -> FluentEmerald
                                                        VsReplKind.VALUE -> Color(0xFFFBBF24)
                                                        VsReplKind.ERROR -> Color(0xFFFB7185)
                                                        VsReplKind.OUTPUT -> vs.textPrimary
                                                    },
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth().background(vs.editorBg).padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Text(">>>", fontFamily = JetBrainsMono, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = FluentEmerald)
                                            BasicTextField(
                                                value = replInput,
                                                onValueChange = { replInput = it },
                                                singleLine = true,
                                                textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp, color = vs.textPrimary),
                                                cursorBrush = SolidColor(FluentEmerald),
                                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                                keyboardActions = KeyboardActions(onSend = { runReplCommand() }),
                                                modifier = Modifier.weight(1f).testTag("python_repl_input"),
                                            )
                                            Icon(
                                                Icons.AutoMirrored.Rounded.Send,
                                                "Chạy",
                                                tint = FluentEmerald,
                                                modifier = Modifier.size(14.dp).clickable { runReplCommand() }.testTag("python_repl_send"),
                                            )
                                        }
                                    }
                                }

                                VsPanelTab.STDIN -> {
                                    Column(modifier = Modifier.fillMaxSize().padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Dữ liệu STDIN cho lệnh input():", fontSize = 9.sp, color = vs.textMuted)
                                        BasicTextField(
                                            value = stdinText,
                                            onValueChange = { stdinText = it },
                                            textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 10.sp, color = vs.textPrimary),
                                            cursorBrush = SolidColor(vs.accent),
                                            modifier = Modifier.fillMaxSize().background(vs.editorBg).border(0.6.dp, vs.border).padding(6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Classic VS Code Status Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .background(if (isRunning) vs.statusBarRun else vs.statusBar)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isRunning) "Running..." else "DevPy 3.12",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                    )
                    Text(
                        text = "⊗ ${if (errorLine != null) 1 else 0}",
                        fontSize = 9.sp,
                        color = Color.White,
                        modifier = Modifier.clickable {
                            showBottomPanel = true
                            activePanelTab = VsPanelTab.PROBLEMS
                        },
                    )
                    Text(
                        text = saveStatusText,
                        fontSize = 8.5.sp,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (activeFile != null) {
                        Text("Ln $curLineNumber, Col $curColNumber", fontSize = 8.5.sp, color = Color.White)
                        Text("Spaces: $tabSize", fontSize = 8.5.sp, color = Color.White)
                        Text(
                            text = lastDurationMs?.let { "${languageLabel(activeFile.name)} (${it}ms)" } ?: languageLabel(activeFile.name),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                        )
                    } else {
                        Text("UTF-8", fontSize = 8.5.sp, color = Color.White)
                    }
                }
            }

            // 4. Mobile-Only Key Helper Bar (strictly hidden on PC / keyboard mode or physical keyboard!)
            if (showMobileKeyBar) {
                MobileKeyHelperBar(
                    vs = vs,
                    ctrlActive = ctrlActive,
                    shiftActive = shiftActive,
                    altActive = altActive,
                    onToggleCtrl = { ctrlActive = !ctrlActive },
                    onToggleShift = { shiftActive = !shiftActive },
                    onToggleAlt = { altActive = !altActive },
                    onEsc = {
                        ctrlActive = false
                        shiftActive = false
                        altActive = false
                        openMenuName = null
                    },
                    onTab = {
                        if (shiftActive) {
                            // Shift+Tab unindent current line
                            val t = editorValue.text
                            val cur = editorValue.selection.start.coerceIn(0, t.length)
                            val ls = t.lastIndexOf('\n', (cur - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
                            val le = t.indexOf('\n', cur).let { if (it < 0) t.length else it }
                            val line = t.substring(ls, le)
                            val removed = line.take(tabSize).takeWhile { it == ' ' }.length
                            if (removed > 0) {
                                val updated = t.removeRange(ls, ls + removed)
                                applyEdit(TextFieldValue(updated, TextRange((cur - removed).coerceAtLeast(ls))))
                            }
                            shiftActive = false
                        } else {
                            insertAtCursor(" ".repeat(tabSize))
                        }
                    },
                    onArrow = { moveCursor(it) },
                    onHomeEnd = { moveHomeEnd(it) },
                    onKeyChar = { ch ->
                        insertAtCursor(ch)
                        if (shiftActive) shiftActive = false
                    },
                    onCtrlShortcut = { handleCtrlShortcut(it) },
                )
            }
        }
    }

    // Create File Dialog (blank file — no demo template code!)
    if (showCreateFileDialog) {
        AlertDialog(
            onDismissRequest = { showCreateFileDialog = false },
            title = { Text("Tạo tệp mới", fontSize = 15.sp) },
            text = {
                OutlinedTextField(
                    value = dialogName,
                    onValueChange = { dialogName = it },
                    label = { Text("Tên tệp (vd: main.py)") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = dialogName.trim()
                    if (name.isNotEmpty()) {
                        onCreateCodeFile(currentCreateParent, name, "")
                    }
                    showCreateFileDialog = false
                }) { Text("Tạo") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFileDialog = false }) { Text("Hủy") }
            },
        )
    }

    // Create Folder Dialog
    if (showCreateFolderDialog) {
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = { Text("Tạo thư mục mới", fontSize = 15.sp) },
            text = {
                OutlinedTextField(
                    value = dialogName,
                    onValueChange = { dialogName = it },
                    label = { Text("Tên thư mục") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = dialogName.trim()
                    if (name.isNotEmpty()) {
                        onCreateFolder(currentCreateParent, name)
                    }
                    showCreateFolderDialog = false
                }) { Text("Tạo") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) { Text("Hủy") }
            },
        )
    }
}

@Composable
private fun MenuBarButton(
    label: String,
    active: Boolean,
    vs: VsCodePalette,
    onClick: () -> Unit,
    menuContent: @Composable () -> Unit,
) {
    Box {
        Text(
            text = label,
            fontSize = 10.sp,
            color = if (active) Color.White else vs.textPrimary,
            modifier = Modifier
                .background(if (active) vs.accent.copy(alpha = 0.35f) else Color.Transparent, RoundedCornerShape(3.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 5.dp, vertical = 3.dp),
        )
        menuContent()
    }
}

private fun extColor(name: String): Color = when {
    name.endsWith(".py", true) -> Color(0xFF34D399)
    name.endsWith(".kt", true) -> Color(0xFFA78BFA)
    name.endsWith(".js", true) -> Color(0xFFFBBF24)
    name.endsWith(".html", true) -> Color(0xFFFB923C)
    name.endsWith(".json", true) -> Color(0xFF22D3EE)
    else -> Color(0xFF94A3B8)
}

private fun languageLabel(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
    "py" -> "Python"
    "kt", "kts" -> "Kotlin"
    "js", "ts" -> "JavaScript"
    "html", "htm" -> "HTML"
    "json" -> "JSON"
    "md" -> "Markdown"
    else -> "Plain Text"
}
