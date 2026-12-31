package com.example.ui.os

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BookmarkEntity
import com.example.data.BrowserHistoryEntity
import com.example.data.FileEntryEntity
import com.example.data.OsSeedData
import com.example.data.OsSettingsEntity
import com.example.model.AppId
import com.example.model.NotificationItem
import com.example.model.OsAppSpec
import com.example.model.SystemTelemetry
import com.example.model.TerminalLine
import com.example.model.VmGatewayConfig
import com.example.model.VmRuntimeStatus
import com.example.model.WifiRouterConfig
import com.example.model.WifiSignalInfo
import com.example.model.WindowState
import com.example.ui.os.apps.CalcProApp
import com.example.ui.os.apps.CodeStudioApp
import com.example.ui.os.apps.DevStoreApp
import com.example.ui.os.apps.CatChromeApp
import com.example.ui.os.apps.FileExplorerApp
import com.example.ui.os.apps.GitPulseApp
import com.example.ui.os.apps.LinuxVmApp
import com.example.ui.os.apps.MdNotesApp
import com.example.ui.os.apps.MusicVibeApp
import com.example.ui.os.apps.NotepadApp
import com.example.ui.os.apps.SettingsApp
import com.example.ui.os.apps.SnakeIdeApp
import com.example.ui.os.apps.TaskManagerApp
import com.example.ui.os.apps.TerminalApp
import com.example.ui.theme.FluentCyan
import com.example.ui.theme.FluentEmerald
import com.example.ui.theme.FluentRose
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalOsPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private sealed interface ContextTarget {
    data object Desktop : ContextTarget
    data class Icon(val spec: OsAppSpec) : ContextTarget
    data class WindowBar(val window: WindowState) : ContextTarget
}

@Composable
fun OsDesktopScreen(
    settings: OsSettingsEntity,
    files: List<FileEntryEntity>,
    installedIds: Set<String>,
    bookmarks: List<BookmarkEntity>,
    history: List<BrowserHistoryEntity>,
    windows: List<WindowState>,
    notifications: List<NotificationItem>,
    downloadingProgress: Map<String, Float>,
    terminalCwd: String,
    terminalLines: List<TerminalLine>,
    terminalCommandHistory: List<String>,
    telemetry: SystemTelemetry,
    clipboardEntry: Pair<FileEntryEntity, Boolean>?,
    desktopIconPositions: Map<String, Pair<Float, Float>>,
    isBooting: Boolean,
    isLocked: Boolean,
    isStartMenuOpen: Boolean,
    isQuickSettingsOpen: Boolean,
    isNotificationCenterOpen: Boolean,
    isSearchOpen: Boolean,
    toastMessage: String?,
    onOpenApp: (AppId, Long?, String?, String?, Boolean) -> Unit,
    onOpenFile: (FileEntryEntity, Boolean) -> Unit,
    onTaskbarAppTap: (AppId, Boolean) -> Unit,
    onFocusWindow: (String) -> Unit,
    onMinimizeWindow: (String) -> Unit,
    onToggleMaximizeWindow: (String) -> Unit,
    onMoveWindow: (String, Float, Float) -> Unit,
    onResizeWindow: (String, Float, Float) -> Unit,
    onSnapWindow: (String, Float, Float, Float, Float, Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onMoveDesktopIcon: (String, Float, Float) -> Unit,
    onResetDesktopIcons: () -> Unit,
    onCloseWindow: (String) -> Unit,
    onShowDesktop: () -> Unit,
    onToggleStartMenu: () -> Unit,
    onToggleQuickSettings: () -> Unit,
    onToggleNotificationCenter: () -> Unit,
    onToggleSearch: () -> Unit,
    onCloseOverlays: () -> Unit,
    onDismissNotification: (Long) -> Unit,
    onClearNotifications: () -> Unit,
    onExitToRoom: () -> Unit,
    onShutdownPc: () -> Unit,
    onRestartPc: () -> Unit,
    onLockPc: () -> Unit,
    onUnlockPc: () -> Unit,
    onShowToast: (String) -> Unit,
    onCreateFolder: (String, String) -> Unit,
    onCreateFile: (String, String, String) -> Unit,
    onSaveFile: (FileEntryEntity, String) -> Unit,
    onRenameFile: (FileEntryEntity, String) -> Unit,
    onTrashFile: (FileEntryEntity) -> Unit,
    onRestoreFile: (FileEntryEntity) -> Unit,
    onDeletePermanently: (Long) -> Unit,
    onEmptyRecycleBin: () -> Unit,
    onCopyFile: (FileEntryEntity) -> Unit,
    onCutFile: (FileEntryEntity) -> Unit,
    onPasteToFolder: (String) -> Unit,
    onInstallApp: (AppId) -> Unit,
    onUninstallApp: (AppId) -> Unit,
    onRecordVisit: (String, String) -> Unit,
    onToggleBookmark: (String, String) -> Unit,
    onClearHistory: () -> Unit,
    onCloneRepo: (String, List<Pair<String, String>>) -> Unit,
    onDownloadStarter: (String, String) -> Unit,
    onRunTerminalCommand: (String, Boolean) -> Unit,
    onUpdateSettings: ((OsSettingsEntity) -> OsSettingsEntity) -> Unit,
    onResetDemoData: () -> Unit,
    onSaveSnakeScore: (Int) -> Unit,
    pcPowerOn: Boolean = true,
    vmGatewayConfig: VmGatewayConfig = VmGatewayConfig(),
    vmStatus: VmRuntimeStatus = VmRuntimeStatus(),
    onSaveVmConfig: (VmGatewayConfig) -> Unit = {},
    onConnectVm: () -> Unit = {},
    onDisconnectVm: () -> Unit = {},
    onProbeVmGateway: () -> Unit = {},
    onVmPowerAction: (String) -> Unit = {},
    onToggleVmInteractionLock: () -> Unit = {},
    onToggleVmPeripheral: (String) -> Unit = {},
    onVmViewportResized: (Int, Int) -> Unit = { _, _ -> },
    onVmStreamLoaded: (String) -> Unit = {},
    onVmStreamError: (String) -> Unit = {},
    onSyncVmClipboard: (String) -> Unit = {},
    wifiRouterConfig: WifiRouterConfig = WifiRouterConfig(),
    wifiSignal: WifiSignalInfo = WifiSignalInfo(1.2f, 95, 4, -36, 180f, true, "Rất mạnh"),
    onConnectPcWifi: (ssid: String, password: String) -> String? = { _, _ -> null },
    onDisconnectPcWifi: () -> Unit = {},
) {
    val palette = LocalOsPalette.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var clockTime by remember { mutableStateOf(formatTime()) }
    var clockDate by remember { mutableStateOf(formatDate()) }
    var selectedIconIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var iconSizeMode by remember { mutableIntStateOf(1) } // 0=Small, 1=Medium, 2=Large
    var desktopRefreshAlpha by remember { mutableFloatStateOf(1f) }
    var showRefreshMessage by remember { mutableStateOf(false) }

    // Virtual Windows arrow mouse cursor position (in workspace px)
    var cursorPos by remember { mutableStateOf(Offset(260f, 220f)) }

    // Rubber-band marquee selection rectangle on empty desktop
    var marqueeStart by remember { mutableStateOf<Offset?>(null) }
    var marqueeEnd by remember { mutableStateOf<Offset?>(null) }

    // Floating hold-to-pick Mouse Button selector (Chuột trái / Chuột phải)
    var mousePickerState by remember { mutableStateOf<Pair<Offset, ContextTarget>?>(null) }

    // Authentic Windows 11 Context Menu
    var contextMenuState by remember { mutableStateOf<Pair<Offset, ContextTarget>?>(null) }

    // App Properties Dialog
    var propertiesApp by remember { mutableStateOf<OsAppSpec?>(null) }

    // 50/50 Hybrid Shell States (Widgets, Hidden Tray, Mission Control + Spaces, Snap Preview, Quick Look, Auto-Hide Taskbar)
    var isWidgetsOpen by remember { mutableStateOf(false) }
    var isTrayOverflowOpen by remember { mutableStateOf(false) }
    var isMissionControlOpen by remember { mutableStateOf(false) }
    var activeSpace by remember { mutableIntStateOf(1) }
    val windowSpaces = remember { mutableStateMapOf<String, Int>() }
    var snapPreviewZone by remember { mutableStateOf<SnapZone?>(null) }
    var quickLookFile by remember { mutableStateOf<FileEntryEntity?>(null) }
    var autoHideTaskbar by remember { mutableStateOf(false) }
    var taskbarRevealed by remember { mutableStateOf(false) }

    LaunchedEffect(windows) {
        val activeIds = windows.map { it.instanceId }.toSet()
        windows.forEach { win ->
            if (!windowSpaces.containsKey(win.instanceId)) {
                windowSpaces[win.instanceId] = activeSpace
            }
        }
        windowSpaces.keys.filter { it !in activeIds }.forEach { windowSpaces.remove(it) }
    }

    fun dismissLocalShellPanels() {
        isWidgetsOpen = false
        isTrayOverflowOpen = false
        isMissionControlOpen = false
    }

    fun dismissAllShellOverlays() {
        dismissLocalShellPanels()
        onCloseOverlays()
    }

    fun dismissFloatingMenus() {
        mousePickerState = null
        contextMenuState = null
    }

    fun triggerDesktopRefresh() {
        dismissFloatingMenus()
        scope.launch {
            desktopRefreshAlpha = 0.25f
            delay(95)
            desktopRefreshAlpha = 1f
            showRefreshMessage = true
            delay(1300)
            showRefreshMessage = false
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            clockTime = formatTime()
            clockDate = formatDate()
            delay(15_000)
        }
    }

    BackHandler {
        when {
            quickLookFile != null -> quickLookFile = null
            isMissionControlOpen -> isMissionControlOpen = false
            mousePickerState != null || contextMenuState != null -> dismissFloatingMenus()
            propertiesApp != null -> propertiesApp = null
            isStartMenuOpen || isQuickSettingsOpen || isNotificationCenterOpen || isSearchOpen || isWidgetsOpen || isTrayOverflowOpen -> dismissAllShellOverlays()
            windows.any { !it.isMinimized && (windowSpaces[it.instanceId] ?: 1) == activeSpace } -> {
                val top = windows.filter { !it.isMinimized && (windowSpaces[it.instanceId] ?: 1) == activeSpace }.maxByOrNull { it.zIndex }
                if (top != null) onMinimizeWindow(top.instanceId)
            }
            else -> onExitToRoom()
        }
    }

    val installedSpecs = remember(installedIds) {
        OsSeedData.allApps.filter { it.appId.key in installedIds }
    }

    val pinnedTaskbarApps = remember(installedIds, windows) {
        val base = listOf(AppId.EXPLORER, AppId.EDGENET, AppId.CODE_STUDIO, AppId.LINUX_VM, AppId.TERMINAL, AppId.DEV_STORE, AppId.SETTINGS)
        val runningExtras = windows.map { it.appId }.filterNot { it in base || it == AppId.RECYCLE_BIN }.distinct()
        (base + runningExtras).filter { it.key in installedIds }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val desktopWidthDp = maxWidth
        val isLandscape = maxWidth > maxHeight && maxHeight < 520.dp
        val isWide = desktopWidthDp >= 620.dp
        val isCompact = desktopWidthDp < 620.dp && !isLandscape
        val taskbarHeightDp = if (isLandscape) 36.dp else 42.dp

        val hasMaximizedInSpace = remember(windows, activeSpace, windowSpaces.size) {
            windows.any { !it.isMinimized && it.isMaximized && (windowSpaces[it.instanceId] ?: 1) == activeSpace }
        }
        val showTaskbar = !autoHideTaskbar || !hasMaximizedInSpace || taskbarRevealed ||
            isStartMenuOpen || isQuickSettingsOpen || isNotificationCenterOpen || isSearchOpen ||
            isWidgetsOpen || isTrayOverflowOpen || isMissionControlOpen

        val desktopHeightDp = (maxHeight - if (showTaskbar) taskbarHeightDp else 0.dp).coerceAtLeast(220.dp)
        val desktopWidthPx = with(density) { desktopWidthDp.toPx() }
        val desktopHeightPx = with(density) { desktopHeightDp.toPx() }

        val iconBadgeDp = when {
            isLandscape && iconSizeMode == 1 -> 26.dp
            isLandscape && iconSizeMode == 0 -> 22.dp
            isLandscape -> 32.dp
            iconSizeMode == 0 -> 28.dp
            iconSizeMode == 2 -> 40.dp
            else -> 33.dp
        }
        val iconSlotW = when {
            isLandscape && iconSizeMode == 1 -> 54.dp
            isLandscape && iconSizeMode == 0 -> 48.dp
            isLandscape -> 64.dp
            iconSizeMode == 0 -> 58.dp
            iconSizeMode == 2 -> 76.dp
            else -> 66.dp
        }
        val iconSlotH = when {
            isLandscape && iconSizeMode == 1 -> 58.dp
            isLandscape && iconSizeMode == 0 -> 50.dp
            isLandscape -> 68.dp
            iconSizeMode == 0 -> 62.dp
            iconSizeMode == 2 -> 82.dp
            else -> 72.dp
        }
        val iconFontSp = when {
            isLandscape && iconSizeMode == 1 -> 8.2.sp
            isLandscape && iconSizeMode == 0 -> 7.6.sp
            isLandscape -> 9.2.sp
            iconSizeMode == 0 -> 8.5.sp
            iconSizeMode == 2 -> 10.5.sp
            else -> 9.5.sp
        }

        // Default column-first icon positions (authentic Windows desktop grid)
        val slotWPx = with(density) { iconSlotW.toPx() }
        val slotHPx = with(density) { iconSlotH.toPx() }
        val stepX = (iconSlotW.value + 6f)
        val stepY = (iconSlotH.value + 6f)
        val rowsPerCol = max(1, ((desktopHeightDp.value - 20f) / stepY).toInt())

        val latestInstalledSpecs by rememberUpdatedState(installedSpecs)
        val latestIconPositions by rememberUpdatedState(desktopIconPositions)
        val latestDesktopWidthDp by rememberUpdatedState(desktopWidthDp)
        val latestDesktopHeightDp by rememberUpdatedState(desktopHeightDp)
        val latestRowsPerCol by rememberUpdatedState(rowsPerCol)
        val latestStepX by rememberUpdatedState(stepX)
        val latestStepY by rememberUpdatedState(stepY)
        val latestIconSlotW by rememberUpdatedState(iconSlotW)
        val latestIconSlotH by rememberUpdatedState(iconSlotH)

        fun iconPosDp(spec: OsAppSpec, index: Int): Pair<Float, Float> {
            latestIconPositions[spec.appId.key]?.let { return it }
            val col = index / latestRowsPerCol
            val row = index % latestRowsPerCol
            return (10f + col * latestStepX) to (10f + row * latestStepY)
        }

        // Desktop Wallpaper Layer
        WallpaperBackground(
            wallpaperId = settings.wallpaperId,
            isDarkTheme = settings.isDarkTheme,
            brightnessPercent = settings.brightness,
            isNightLight = settings.isNightLight,
        )

        // Main Desktop Workspace (respects notch/status bar safely)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .pointerInput(Unit) {
                    // Track virtual Windows arrow cursor globally (non-consuming pass)
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull() ?: continue
                            cursorPos = change.position
                            // Real hardware mouse right-click support
                            if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                mousePickerState = null
                                contextMenuState = change.position to ContextTarget.Desktop
                            }
                        }
                    }
                },
        ) {
            // Main Desktop Workspace above Bottom Taskbar
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                selectedIconIds = emptySet()
                                taskbarRevealed = false
                                dismissFloatingMenus()
                                dismissAllShellOverlays()
                            },
                            onLongPress = { offset ->
                                dismissAllShellOverlays()
                                contextMenuState = null
                                mousePickerState = offset to ContextTarget.Desktop
                            },
                        )
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                dismissFloatingMenus()
                                dismissAllShellOverlays()
                                marqueeStart = offset
                                marqueeEnd = offset
                                selectedIconIds = emptySet()
                            },
                            onDragEnd = {
                                marqueeStart = null
                                marqueeEnd = null
                            },
                            onDragCancel = {
                                marqueeStart = null
                                marqueeEnd = null
                            },
                        ) { change, dragAmount ->
                            change.consume()
                            val nextEnd = (marqueeEnd ?: change.position) + dragAmount
                            marqueeEnd = nextEnd
                            val start = marqueeStart ?: return@detectDragGestures
                            val selectionRect = Rect(
                                left = min(start.x, nextEnd.x),
                                top = min(start.y, nextEnd.y),
                                right = max(start.x, nextEnd.x),
                                bottom = max(start.y, nextEnd.y),
                            )
                            val wPx = with(density) { latestIconSlotW.toPx() }
                            val hPx = with(density) { latestIconSlotH.toPx() }
                            val hit = mutableSetOf<String>()
                            latestInstalledSpecs.forEachIndexed { idx, spec ->
                                val (ixDp, iyDp) = iconPosDp(spec, idx)
                                val ix = with(density) { ixDp.dp.toPx() }
                                val iy = with(density) { iyDp.dp.toPx() }
                                val iconRect = Rect(ix, iy, ix + wPx, iy + hPx)
                                if (selectionRect.overlaps(iconRect)) {
                                    hit.add(spec.appId.key)
                                }
                            }
                            selectedIconIds = hit
                        }
                    },
            ) {
                // Freely Positioned Draggable Desktop Icons Layer
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(desktopRefreshAlpha),
                ) {
                    installedSpecs.forEachIndexed { idx, spec ->
                        val (xDp, yDp) = iconPosDp(spec, idx)
                        val isSelected = spec.appId.key in selectedIconIds
                        val latestIdx by rememberUpdatedState(idx)

                        Column(
                            modifier = Modifier
                                .offset {
                                    val px = with(density) { xDp.dp.toPx() }.roundToInt()
                                    val py = with(density) { yDp.dp.toPx() }.roundToInt()
                                    IntOffset(px, py)
                                }
                                .width(iconSlotW)
                                .height(iconSlotH)
                                .testTag("desktop_icon_${spec.appId.key}")
                                .background(
                                    if (isSelected) palette.accent.copy(alpha = 0.28f) else Color.Transparent,
                                    RoundedCornerShape(6.dp),
                                )
                                .border(
                                    width = if (isSelected) 1.dp else 0.dp,
                                    color = if (isSelected) palette.accent.copy(alpha = 0.78f) else Color.Transparent,
                                    shape = RoundedCornerShape(6.dp),
                                )
                                .pointerInput(spec.appId.key) {
                                    detectTapGestures(
                                        onTap = {
                                            dismissFloatingMenus()
                                            onCloseOverlays()
                                            selectedIconIds = setOf(spec.appId.key)
                                        },
                                        onDoubleTap = {
                                            dismissFloatingMenus()
                                            selectedIconIds = setOf(spec.appId.key)
                                            onOpenApp(spec.appId, null, null, null, isCompact)
                                        },
                                        onLongPress = { localOffset ->
                                            onCloseOverlays()
                                            contextMenuState = null
                                            selectedIconIds = setOf(spec.appId.key)
                                            val curPos = iconPosDp(spec, latestIdx)
                                            val globalX = with(density) { curPos.first.dp.toPx() } + localOffset.x
                                            val globalY = with(density) { curPos.second.dp.toPx() } + localOffset.y
                                            mousePickerState = Offset(globalX, globalY) to ContextTarget.Icon(spec)
                                        },
                                    )
                                }
                                .pointerInput(spec.appId.key) {
                                    var curX = 0f
                                    var curY = 0f
                                    detectDragGestures(
                                        onDragStart = {
                                            dismissFloatingMenus()
                                            selectedIconIds = setOf(spec.appId.key)
                                            val startPos = iconPosDp(spec, latestIdx)
                                            curX = startPos.first
                                            curY = startPos.second
                                        },
                                    ) { change, dragAmount ->
                                        change.consume()
                                        with(density) {
                                            curX = (curX + dragAmount.x.toDp().value)
                                                .coerceIn(4f, (latestDesktopWidthDp.value - latestIconSlotW.value - 4f).coerceAtLeast(4f))
                                            curY = (curY + dragAmount.y.toDp().value)
                                                .coerceIn(4f, (latestDesktopHeightDp.value - latestIconSlotH.value - 4f).coerceAtLeast(4f))
                                        }
                                        onMoveDesktopIcon(spec.appId.key, curX, curY)
                                    }
                                }
                                .padding(horizontal = 3.dp, vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            OsAppIconBadge(
                                appId = spec.appId,
                                size = iconBadgeDp,
                                isShortcut = !spec.isSystem,
                            )
                            Text(
                                text = spec.shortTitle,
                                fontSize = iconFontSp,
                                lineHeight = (iconFontSp.value + 1.5f).sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .background(Color(0x66000000), RoundedCornerShape(3.dp))
                                    .padding(horizontal = 3.dp, vertical = 0.5.dp),
                            )
                        }
                    }
                }

                // Rubber-band Marquee Selection Rectangle
                val ms = marqueeStart
                val me = marqueeEnd
                if (ms != null && me != null) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val left = min(ms.x, me.x)
                        val top = min(ms.y, me.y)
                        val w = max(ms.x, me.x) - left
                        val h = max(ms.y, me.y) - top
                        drawRect(
                            color = Color(0x3338BDF8),
                            topLeft = Offset(left, top),
                            size = Size(w, h),
                        )
                        drawRect(
                            color = Color(0xCC38BDF8),
                            topLeft = Offset(left, top),
                            size = Size(w, h),
                            style = Stroke(width = 1.5f),
                        )
                    }
                }

                // Windows 11 Snap Ghost Preview Overlay
                snapPreviewZone?.let { zone ->
                    val (posPair, sizePair) = snapBoundsFor(zone, desktopWidthDp.value, desktopHeightDp.value)
                    Box(
                        modifier = Modifier
                            .offset(posPair.first.dp, posPair.second.dp)
                            .size(sizePair.first.dp, sizePair.second.dp)
                            .padding(3.dp)
                            .background(palette.accent.copy(alpha = 0.22f), RoundedCornerShape(10.dp))
                            .border(2.dp, palette.accent.copy(alpha = 0.85f), RoundedCornerShape(10.dp)),
                    )
                }

                // Multi-Window Stack filtered by Active Virtual Desktop Space (sorted by zIndex)
                val visibleWindows = remember(windows, activeSpace, windowSpaces.size) {
                    windows.filter { !it.isMinimized && (windowSpaces[it.instanceId] ?: 1) == activeSpace }
                        .sortedBy { it.zIndex }
                }
                val topWindowId = visibleWindows.lastOrNull()?.instanceId

                visibleWindows.forEach { win ->
                    OsWindowFrame(
                        window = win,
                        isActive = win.instanceId == topWindowId,
                        isLandscape = isLandscape,
                        desktopWidth = desktopWidthDp,
                        desktopHeight = desktopHeightDp,
                        onFocus = {
                            dismissFloatingMenus()
                            taskbarRevealed = false
                            onFocusWindow(win.instanceId)
                        },
                        onMinimize = { onMinimizeWindow(win.instanceId) },
                        onToggleMaximize = { onToggleMaximizeWindow(win.instanceId) },
                        onSnapToZone = { zone ->
                            if (zone == SnapZone.MAXIMIZE) {
                                onSnapWindow(win.instanceId, 0f, 0f, desktopWidthDp.value, desktopHeightDp.value, true)
                            } else {
                                val (pos, size) = snapBoundsFor(zone, desktopWidthDp.value, desktopHeightDp.value)
                                onSnapWindow(win.instanceId, pos.first, pos.second, size.first, size.second, false)
                            }
                        },
                        onSnapPreview = { zone -> snapPreviewZone = zone },
                        onClose = { onCloseWindow(win.instanceId) },
                        onMove = { dx, dy -> onMoveWindow(win.instanceId, dx, dy) },
                        onResize = { dw, dh -> onResizeWindow(win.instanceId, dw, dh) },
                        onTitleLongPress = { pos ->
                            dismissAllShellOverlays()
                            contextMenuState = null
                            mousePickerState = pos to ContextTarget.WindowBar(win)
                        },
                    ) {
                        RenderAppContent(
                            window = win,
                            settings = settings,
                            files = files,
                            installedIds = installedIds,
                            bookmarks = bookmarks,
                            history = history,
                            openWindows = windows,
                            downloadingProgress = downloadingProgress,
                            terminalCwd = terminalCwd,
                            terminalLines = terminalLines,
                            terminalCommandHistory = terminalCommandHistory,
                            telemetry = telemetry,
                            clipboardEntry = clipboardEntry,
                            onOpenApp = { appId, url -> onOpenApp(appId, null, null, url, isCompact) },
                            onOpenFile = { entry -> onOpenFile(entry, isCompact) },
                            onCreateFolder = onCreateFolder,
                            onCreateFile = onCreateFile,
                            onSaveFile = onSaveFile,
                            onRenameFile = onRenameFile,
                            onTrashFile = onTrashFile,
                            onRestoreFile = onRestoreFile,
                            onDeletePermanently = onDeletePermanently,
                            onEmptyRecycleBin = onEmptyRecycleBin,
                            onCopyFile = onCopyFile,
                            onCutFile = onCutFile,
                            onPasteToFolder = onPasteToFolder,
                            onInstallApp = onInstallApp,
                            onUninstallApp = onUninstallApp,
                            onRecordVisit = onRecordVisit,
                            onToggleBookmark = onToggleBookmark,
                            onClearHistory = onClearHistory,
                            onCloneRepo = onCloneRepo,
                            onDownloadStarter = onDownloadStarter,
                            onRunTerminalCommand = { cmd -> onRunTerminalCommand(cmd, isCompact) },
                            onUpdateSettings = onUpdateSettings,
                            onLockPc = onLockPc,
                            onResetDemoData = onResetDemoData,
                            onEndTask = onCloseWindow,
                            onSaveSnakeScore = onSaveSnakeScore,
                            onShowToast = onShowToast,
                            pcPowerOn = pcPowerOn,
                            vmGatewayConfig = vmGatewayConfig,
                            vmStatus = vmStatus,
                            onSaveVmConfig = onSaveVmConfig,
                            onConnectVm = onConnectVm,
                            onDisconnectVm = onDisconnectVm,
                            onProbeVmGateway = onProbeVmGateway,
                            onVmPowerAction = onVmPowerAction,
                            onToggleVmInteractionLock = onToggleVmInteractionLock,
                            onToggleVmPeripheral = onToggleVmPeripheral,
                            onVmViewportResized = onVmViewportResized,
                            onVmStreamLoaded = onVmStreamLoaded,
                            onVmStreamError = onVmStreamError,
                            onSyncVmClipboard = onSyncVmClipboard,
                            wifiRouterConfig = wifiRouterConfig,
                            wifiSignal = wifiSignal,
                            onConnectPcWifi = onConnectPcWifi,
                            onDisconnectPcWifi = onDisconnectPcWifi,
                        )
                    }
                }

                // Hold-to-Choose Mouse Button Picker (Chuột trái / Chuột phải)
                mousePickerState?.let { (anchor, target) ->
                    val pickerW = with(density) { 186.dp.toPx() }
                    val pickerH = with(density) { 108.dp.toPx() }
                    val px = anchor.x.coerceIn(8f, (desktopWidthPx - pickerW - 8f).coerceAtLeast(8f))
                    val py = anchor.y.coerceIn(8f, (desktopHeightPx - pickerH - 8f).coerceAtLeast(8f))

                    MouseButtonPicker(
                        target = target,
                        offsetPx = IntOffset(px.roundToInt(), py.roundToInt()),
                        onLeftClick = {
                            mousePickerState = null
                            when (target) {
                                ContextTarget.Desktop -> {
                                    selectedIconIds = emptySet()
                                    onCloseOverlays()
                                }
                                is ContextTarget.Icon -> {
                                    selectedIconIds = setOf(target.spec.appId.key)
                                }
                                is ContextTarget.WindowBar -> {
                                    onFocusWindow(target.window.instanceId)
                                }
                            }
                        },
                        onRightClick = {
                            mousePickerState = null
                            contextMenuState = anchor to target
                        },
                        onDismiss = { mousePickerState = null },
                    )
                }

                // Authentic Windows 11 Context Menu
                contextMenuState?.let { (anchor, target) ->
                    val menuW = with(density) { 212.dp.toPx() }
                    val estH = with(density) {
                        when (target) {
                            ContextTarget.Desktop -> 286.dp.toPx()
                            is ContextTarget.Icon -> 136.dp.toPx()
                            is ContextTarget.WindowBar -> 124.dp.toPx()
                        }
                    }
                    val mx = anchor.x.coerceIn(8f, (desktopWidthPx - menuW - 8f).coerceAtLeast(8f))
                    val my = anchor.y.coerceIn(8f, (desktopHeightPx - estH - 8f).coerceAtLeast(8f))

                    WindowsContextMenu(
                        target = target,
                        offsetPx = IntOffset(mx.roundToInt(), my.roundToInt()),
                        iconSizeMode = iconSizeMode,
                        canPaste = clipboardEntry != null,
                        onCycleIconSize = {
                            iconSizeMode = (iconSizeMode + 1) % 3
                            dismissFloatingMenus()
                        },
                        onSortIcons = {
                            onResetDesktopIcons()
                            dismissFloatingMenus()
                        },
                        onRefresh = { triggerDesktopRefresh() },
                        onNewFolder = {
                            onCreateFolder(OsSeedData.DESKTOP_PATH, "NewFolder_${System.currentTimeMillis() % 100}")
                            dismissFloatingMenus()
                        },
                        onNewTextFile = {
                            onCreateFile(OsSeedData.DESKTOP_PATH, "Note_${System.currentTimeMillis() % 100}.txt", "Ghi chú mới từ Desktop\n")
                            dismissFloatingMenus()
                        },
                        onPasteDesktop = {
                            onPasteToFolder(OsSeedData.DESKTOP_PATH)
                            dismissFloatingMenus()
                        },
                        onOpenTerminal = {
                            onOpenApp(AppId.TERMINAL, null, null, null, isCompact)
                            dismissFloatingMenus()
                        },
                        onOpenSettings = {
                            onOpenApp(AppId.SETTINGS, null, null, null, isCompact)
                            dismissFloatingMenus()
                        },
                        onExitToRoom = {
                            dismissFloatingMenus()
                            onExitToRoom()
                        },
                        onOpenAppIcon = { spec ->
                            onOpenApp(spec.appId, null, null, null, isCompact)
                            dismissFloatingMenus()
                        },
                        onAppProperties = { spec ->
                            propertiesApp = spec
                            dismissFloatingMenus()
                        },
                        onUninstallIcon = { spec ->
                            onUninstallApp(spec.appId)
                            dismissFloatingMenus()
                        },
                        onWindowToggleMax = { win ->
                            onToggleMaximizeWindow(win.instanceId)
                            dismissFloatingMenus()
                        },
                        onWindowMinimize = { win ->
                            onMinimizeWindow(win.instanceId)
                            dismissFloatingMenus()
                        },
                        onWindowClose = { win ->
                            onCloseWindow(win.instanceId)
                            dismissFloatingMenus()
                        },
                    )
                }

                // HyperDroid Acrylic Start Menu (Bottom-Center above Taskbar)
                androidx.compose.animation.AnimatedVisibility(
                    visible = isStartMenuOpen,
                    enter = fadeIn() + slideInVertically { it / 6 } + scaleIn(
                        initialScale = 0.92f,
                        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
                    ),
                    exit = fadeOut() + slideOutVertically { it / 6 } + scaleOut(targetScale = 0.95f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp, start = 10.dp, end = 10.dp),
                ) {
                    StartMenuPanel(
                        username = settings.username,
                        installedSpecs = installedSpecs,
                        recentFiles = files.filter { !it.isTrashed && !it.isFolder }.take(4),
                        maxHeightDp = (desktopHeightDp - 14.dp).coerceAtLeast(220.dp),
                        onOpenApp = { appId -> onOpenApp(appId, null, null, null, isCompact) },
                        onOpenFile = { entry -> onOpenFile(entry, isCompact) },
                        onExitToRoom = onExitToRoom,
                        onLock = onLockPc,
                        onRestart = onRestartPc,
                        onShutdown = onShutdownPc,
                    )
                }

                // macOS Spotlight Search with Live Calculator & Quick Look (Top-Center)
                androidx.compose.animation.AnimatedVisibility(
                    visible = isSearchOpen,
                    enter = fadeIn() + scaleIn(
                        initialScale = 0.94f,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
                    ) + slideInVertically { -it / 5 },
                    exit = fadeOut() + scaleOut(targetScale = 0.96f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 18.dp, start = 14.dp, end = 14.dp),
                ) {
                    SearchFlyout(
                        installedSpecs = installedSpecs,
                        files = files.filterNot { it.isTrashed },
                        maxHeightDp = (desktopHeightDp - 28.dp).coerceAtLeast(200.dp),
                        onOpenApp = { appId -> onOpenApp(appId, null, null, null, isCompact) },
                        onOpenFile = { entry -> onOpenFile(entry, isCompact) },
                        onOpenUrl = { url -> onOpenApp(AppId.EDGENET, null, null, url, isCompact) },
                        onQuickLookFile = { entry ->
                            dismissAllShellOverlays()
                            quickLookFile = entry
                        },
                    )
                }

                // Windows 11 Widgets Board (Bottom-Start sliding horizontally)
                androidx.compose.animation.AnimatedVisibility(
                    visible = isWidgetsOpen,
                    enter = fadeIn() + slideInHorizontally { -it / 2 },
                    exit = fadeOut() + slideOutHorizontally { -it / 2 },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(bottom = 8.dp, start = 8.dp),
                ) {
                    WidgetsPanel(
                        wifiEnabled = settings.wifiEnabled && wifiRouterConfig.connectedToRouter && wifiSignal.inRange,
                        telemetry = telemetry,
                        maxHeightDp = (desktopHeightDp - 14.dp).coerceAtLeast(220.dp),
                        onOpenApp = { appId ->
                            dismissLocalShellPanels()
                            onOpenApp(appId, null, null, null, isCompact)
                        },
                        onWifiPhysicalNotice = { onShowToast("Hãy rời PC và đi tới Bộ phát Wi-Fi trên bàn để bật / tắt mạng!") },
                    )
                }

                // System Tray Hidden Background Icons Popup (^ Overflow)
                androidx.compose.animation.AnimatedVisibility(
                    visible = isTrayOverflowOpen,
                    enter = fadeIn() + slideInVertically { it / 4 },
                    exit = fadeOut() + slideOutVertically { it / 4 },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 8.dp, end = 86.dp),
                ) {
                    HiddenTrayPopup(
                        wifiEnabled = settings.wifiEnabled && wifiRouterConfig.connectedToRouter && wifiSignal.inRange,
                        bluetoothEnabled = settings.bluetoothEnabled,
                        onOpenTaskManager = {
                            dismissLocalShellPanels()
                            onOpenApp(AppId.TASK_MANAGER, null, null, null, isCompact)
                        },
                        onOpenCatLocalhost = {
                            dismissLocalShellPanels()
                            onOpenApp(AppId.EDGENET, null, null, "localhost:3000", isCompact)
                        },
                        onWifiPhysicalNotice = { onShowToast("Hãy rời PC và đi tới Bộ phát Wi-Fi trên bàn để bật / tắt mạng!") },
                    )
                }

                // Hybrid Control Center (Bottom-End above Taskbar)
                androidx.compose.animation.AnimatedVisibility(
                    visible = isQuickSettingsOpen,
                    enter = fadeIn() + slideInVertically { it / 6 } + scaleIn(
                        initialScale = 0.93f,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
                    ),
                    exit = fadeOut() + slideOutVertically { it / 6 },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 8.dp, end = 8.dp),
                ) {
                    QuickSettingsPanel(
                        settings = settings,
                        maxHeightDp = (desktopHeightDp - 14.dp).coerceAtLeast(220.dp),
                        wifiSsid = wifiRouterConfig.ssid,
                        wifiSignalPercent = if (wifiRouterConfig.connectedToRouter) wifiSignal.percent else 0,
                        autoHideTaskbar = autoHideTaskbar,
                        onToggleAutoHideTaskbar = {
                            autoHideTaskbar = !autoHideTaskbar
                            taskbarRevealed = true
                            onShowToast(if (autoHideTaskbar) "Đã bật tự động ẩn Taskbar khi phóng to" else "Taskbar luôn hiển thị")
                        },
                        onUpdateSettings = onUpdateSettings,
                        onWifiPhysicalNotice = { onOpenApp(AppId.SETTINGS, null, null, null, isCompact) },
                        onOpenSettings = { onOpenApp(AppId.SETTINGS, null, null, null, isCompact) },
                        onExitToRoom = onExitToRoom,
                    )
                }

                // Hybrid Notification Center & Calendar (Bottom-End above Taskbar)
                androidx.compose.animation.AnimatedVisibility(
                    visible = isNotificationCenterOpen,
                    enter = fadeIn() + slideInVertically { it / 6 } + scaleIn(
                        initialScale = 0.93f,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
                    ),
                    exit = fadeOut() + slideOutVertically { it / 6 },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 8.dp, end = 8.dp),
                ) {
                    NotificationCenterPanel(
                        notifications = notifications,
                        maxHeightDp = (desktopHeightDp - 14.dp).coerceAtLeast(220.dp),
                        onDismiss = onDismissNotification,
                        onClearAll = onClearNotifications,
                    )
                }

                // OS Toast Pill tucked cleanly above the bottom Taskbar
                val activeToast = toastMessage ?: if (showRefreshMessage) "Đã làm mới màn hình nền" else null
                androidx.compose.animation.AnimatedVisibility(
                    visible = activeToast != null,
                    enter = fadeIn() + slideInVertically { it / 3 },
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = if (showTaskbar) 12.dp else 26.dp),
                ) {
                    Surface(
                        color = palette.taskbarBg.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(99.dp),
                        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.25f)),
                    ) {
                        Text(
                            text = activeToast.orEmpty(),
                            fontSize = 11.sp,
                            color = palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }

                // Auto-Hide Taskbar Reveal Handle Pill
                if (!showTaskbar) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .width(136.dp)
                            .height(18.dp)
                            .clickable { taskbarRevealed = true }
                            .testTag("taskbar_reveal_handle"),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(bottom = 4.dp)
                                .width(84.dp)
                                .height(4.dp)
                                .background(Color.White.copy(alpha = 0.55f), CircleShape)
                        )
                    }
                }
            }

            // Full-Width Compact Hybrid Bottom Taskbar (Windows 11 + macOS spring bounce)
            AnimatedVisibility(
                visible = showTaskbar,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                WinMacTaskbar(
                    isLandscape = isLandscape,
                    isWide = isWide,
                    pinnedApps = pinnedTaskbarApps,
                    windows = windows,
                    activeSpace = activeSpace,
                    wifiEnabled = settings.wifiEnabled && wifiRouterConfig.connectedToRouter && wifiSignal.inRange,
                    unreadCount = notifications.size,
                    clockTime = clockTime,
                    clockDate = clockDate,
                    isStartOpen = isStartMenuOpen,
                    isSearchOpen = isSearchOpen,
                    isWidgetsOpen = isWidgetsOpen,
                    isTrayOverflowOpen = isTrayOverflowOpen,
                    isQuickSettingsOpen = isQuickSettingsOpen,
                    isNotificationsOpen = isNotificationCenterOpen,
                    isMissionControlOpen = isMissionControlOpen,
                    onToggleWidgets = {
                        val next = !isWidgetsOpen
                        dismissAllShellOverlays()
                        isWidgetsOpen = next
                    },
                    onToggleMissionControl = {
                        val next = !isMissionControlOpen
                        dismissAllShellOverlays()
                        isMissionControlOpen = next
                    },
                    onToggleStart = {
                        dismissLocalShellPanels()
                        dismissFloatingMenus()
                        onToggleStartMenu()
                    },
                    onToggleSearch = {
                        dismissLocalShellPanels()
                        dismissFloatingMenus()
                        onToggleSearch()
                    },
                    onAppTap = { appId ->
                        dismissLocalShellPanels()
                        dismissFloatingMenus()
                        val existing = windows.firstOrNull { it.appId == appId }
                        if (existing != null) {
                            activeSpace = windowSpaces[existing.instanceId] ?: activeSpace
                        }
                        onTaskbarAppTap(appId, isCompact)
                    },
                    onToggleTrayOverflow = {
                        val next = !isTrayOverflowOpen
                        dismissAllShellOverlays()
                        isTrayOverflowOpen = next
                    },
                    onToggleQuickSettings = {
                        dismissLocalShellPanels()
                        dismissFloatingMenus()
                        onToggleQuickSettings()
                    },
                    onToggleNotifications = {
                        dismissLocalShellPanels()
                        dismissFloatingMenus()
                        onToggleNotificationCenter()
                    },
                )
            }
        }

        // Virtual Classic Arrow Mouse Cursor (non-interactive overlay)
        if (!isBooting && !isLocked) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                val tip = cursorPos
                val arrow = Path().apply {
                    moveTo(tip.x, tip.y)
                    lineTo(tip.x, tip.y + 20f)
                    lineTo(tip.x + 5.2f, tip.y + 15.2f)
                    lineTo(tip.x + 9.2f, tip.y + 23f)
                    lineTo(tip.x + 12.2f, tip.y + 21.5f)
                    lineTo(tip.x + 8.2f, tip.y + 13.8f)
                    lineTo(tip.x + 14.5f, tip.y + 13.8f)
                    close()
                }
                val shadowArrow = Path().apply {
                    addPath(arrow, Offset(1.5f, 1.5f))
                }
                drawPath(shadowArrow, Color(0x55000000))
                drawPath(arrow, Color.White)
                drawPath(
                    arrow,
                    Color(0xFF0F172A),
                    style = Stroke(width = 1.4f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }

        // Mission Control & Virtual Desktop Spaces Overlay
        AnimatedVisibility(
            visible = isMissionControlOpen,
            enter = fadeIn() + scaleIn(initialScale = 1.04f),
            exit = fadeOut() + scaleOut(targetScale = 1.04f),
        ) {
            MissionControlOverlay(
                windows = windows,
                activeSpace = activeSpace,
                onSelectSpace = { space ->
                    activeSpace = space
                    isMissionControlOpen = false
                },
                onFocusWindow = { instanceId ->
                    activeSpace = windowSpaces[instanceId] ?: activeSpace
                    onFocusWindow(instanceId)
                    isMissionControlOpen = false
                },
                onCloseWindow = { instanceId -> onCloseWindow(instanceId) },
                onDismiss = { isMissionControlOpen = false },
            )
        }

        // macOS Quick Look Instant File Preview Modal
        quickLookFile?.let { file ->
            QuickLookModal(
                file = file,
                onOpenInCode = {
                    quickLookFile = null
                    onOpenFile(file, isCompact)
                },
                onClose = { quickLookFile = null },
            )
        }

        // Hybrid Windows 11 + macOS Boot Sequence Overlay
        AnimatedVisibility(
            visible = isBooting,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            HybridBootOverlay()
        }

        // Hybrid Lock Screen Overlay
        AnimatedVisibility(
            visible = isLocked,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            HybridLockOverlay(
                clockTime = clockTime,
                clockDate = clockDate,
                username = settings.username,
                onUnlock = onUnlockPc,
            )
        }

        // App Properties Dialog
        propertiesApp?.let { spec ->
            AlertDialog(
                onDismissRequest = { propertiesApp = null },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OsAppIconBadge(appId = spec.appId, size = 26.dp)
                        Text("${spec.title} - Thuộc tính", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        PropLine("Loại", if (spec.isSystem) "Ứng dụng hệ thống" else "Ứng dụng DevStore")
                        PropLine("Danh mục", spec.category)
                        PropLine("Phiên bản", spec.version)
                        PropLine("Dung lượng", "${spec.sizeMb} MB")
                        PropLine("Đường dẫn", "C:\\Program Files\\DevOS\\${spec.appId.key}.exe")
                        Text(spec.description, fontSize = 11.sp, color = palette.textSecondary, modifier = Modifier.padding(top = 4.dp))
                    }
                },
                confirmButton = {
                    TextButton(onClick = { propertiesApp = null }) { Text("Đóng") }
                },
            )
        }
    }
}

@Composable
private fun PropLine(label: String, value: String) {
    val palette = LocalOsPalette.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("$label:", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textSecondary, modifier = Modifier.width(74.dp))
        Text(value, fontSize = 10.5.sp, fontFamily = JetBrainsMono, color = palette.textPrimary)
    }
}

@Composable
private fun MouseButtonPicker(
    target: ContextTarget,
    offsetPx: IntOffset,
    onLeftClick: () -> Unit,
    onRightClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalOsPalette.current
    val leftHint = when (target) {
        ContextTarget.Desktop -> "Bỏ chọn"
        is ContextTarget.Icon -> "Chọn"
        is ContextTarget.WindowBar -> "Chọn cửa sổ"
    }
    Surface(
        color = palette.windowBg.copy(alpha = 0.96f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, palette.borderStrong),
        modifier = Modifier
            .offset { offsetPx }
            .width(186.dp)
            .shadow(16.dp, RoundedCornerShape(10.dp))
            .testTag("mouse_button_picker"),
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Chọn thao tác chuột",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textSecondary,
                )
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Đóng",
                    tint = palette.textMuted,
                    modifier = Modifier
                        .size(14.dp)
                        .clickable(onClick = onDismiss),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Left Mouse Button Card
                Surface(
                    color = palette.surfaceElevated,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onLeftClick)
                        .testTag("mouse_left_button"),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        MiniMouseGlyph(highlightLeft = true, highlightRight = false)
                        Text("Chuột trái", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                        Text(leftHint, fontSize = 8.5.sp, color = palette.textMuted, maxLines = 1)
                    }
                }
                // Right Mouse Button Card
                Surface(
                    color = palette.surfaceElevated,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, FluentCyan.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onRightClick)
                        .testTag("mouse_right_button"),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        MiniMouseGlyph(highlightLeft = false, highlightRight = true)
                        Text("Chuột phải", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                        Text("Menu ngữ cảnh", fontSize = 8.5.sp, color = palette.textMuted, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMouseGlyph(highlightLeft: Boolean, highlightRight: Boolean) {
    Canvas(modifier = Modifier.size(width = 22.dp, height = 28.dp)) {
        val w = size.width
        val h = size.height
        // Mouse body
        drawRoundRect(
            color = Color(0xFF334155),
            topLeft = Offset(1f, 1f),
            size = Size(w - 2f, h - 2f),
            cornerRadius = CornerRadius(w / 2f, w / 2f),
        )
        // Left button highlight
        if (highlightLeft) {
            drawRoundRect(
                color = Color(0xFF3B82F6),
                topLeft = Offset(2.5f, 2.5f),
                size = Size(w / 2f - 3f, h * 0.42f),
                cornerRadius = CornerRadius(w / 2.2f, w / 2.2f),
            )
        }
        // Right button highlight
        if (highlightRight) {
            drawRoundRect(
                color = Color(0xFF06B6D4),
                topLeft = Offset(w / 2f + 0.5f, 2.5f),
                size = Size(w / 2f - 3f, h * 0.42f),
                cornerRadius = CornerRadius(w / 2.2f, w / 2.2f),
            )
        }
        // Divider lines
        drawLine(Color(0xFF0F172A), Offset(w / 2f, 1f), Offset(w / 2f, h * 0.46f), 1.4f)
        drawLine(Color(0xFF0F172A), Offset(1f, h * 0.46f), Offset(w - 1f, h * 0.46f), 1.4f)
    }
}

@Composable
private fun WindowsContextMenu(
    target: ContextTarget,
    offsetPx: IntOffset,
    iconSizeMode: Int,
    canPaste: Boolean,
    onCycleIconSize: () -> Unit,
    onSortIcons: () -> Unit,
    onRefresh: () -> Unit,
    onNewFolder: () -> Unit,
    onNewTextFile: () -> Unit,
    onPasteDesktop: () -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenSettings: () -> Unit,
    onExitToRoom: () -> Unit,
    onOpenAppIcon: (OsAppSpec) -> Unit,
    onAppProperties: (OsAppSpec) -> Unit,
    onUninstallIcon: (OsAppSpec) -> Unit,
    onWindowToggleMax: (WindowState) -> Unit,
    onWindowMinimize: (WindowState) -> Unit,
    onWindowClose: (WindowState) -> Unit,
) {
    val palette = LocalOsPalette.current
    val sizeLabel = when (iconSizeMode) {
        0 -> "Nhỏ"
        2 -> "Lớn"
        else -> "Vừa"
    }

    Surface(
        color = palette.windowBg.copy(alpha = 0.97f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, palette.borderStrong),
        modifier = Modifier
            .offset { offsetPx }
            .width(212.dp)
            .shadow(18.dp, RoundedCornerShape(8.dp))
            .testTag("windows_context_menu"),
    ) {
        Column(modifier = Modifier.padding(4.dp)) {
            when (target) {
                ContextTarget.Desktop -> {
                    ContextMenuItem(Icons.Rounded.GridView, "Xem: Biểu tượng $sizeLabel", onClick = onCycleIconSize)
                    ContextMenuItem(Icons.Rounded.Add, "Sắp xếp biểu tượng", onClick = onSortIcons)
                    ContextMenuItem(Icons.Rounded.Refresh, "Làm mới (Refresh)", onClick = onRefresh)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 3.dp), color = palette.border)
                    ContextMenuItem(Icons.Rounded.CreateNewFolder, "Mới: Thư mục", onClick = onNewFolder)
                    ContextMenuItem(Icons.Rounded.NoteAdd, "Mới: Tệp văn bản (.txt)", onClick = onNewTextFile)
                    if (canPaste) {
                        ContextMenuItem(Icons.Rounded.ContentPaste, "Dán vào Desktop", onClick = onPasteDesktop)
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 3.dp), color = palette.border)
                    ContextMenuItem(Icons.Rounded.Terminal, "Open in Terminal", onClick = onOpenTerminal)
                    ContextMenuItem(Icons.Rounded.Settings, "Display settings", onClick = onOpenSettings)
                    ContextMenuItem(Icons.Rounded.Palette, "Personalization", onClick = onOpenSettings)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 3.dp), color = palette.border)
                    ContextMenuItem(Icons.AutoMirrored.Rounded.ExitToApp, "Rời máy tính", tint = FluentCyan, onClick = onExitToRoom)
                }
                is ContextTarget.Icon -> {
                    ContextMenuItem(Icons.Rounded.OpenInNew, "Mở ${target.spec.shortTitle}", onClick = { onOpenAppIcon(target.spec) })
                    ContextMenuItem(Icons.Rounded.Info, "Thuộc tính (Properties)", onClick = { onAppProperties(target.spec) })
                    if (!target.spec.isSystem) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 3.dp), color = palette.border)
                        ContextMenuItem(Icons.Rounded.DeleteOutline, "Gỡ cài đặt", tint = FluentRose, onClick = { onUninstallIcon(target.spec) })
                    }
                }
                is ContextTarget.WindowBar -> {
                    ContextMenuItem(
                        Icons.Rounded.CropSquare,
                        if (target.window.isMaximized) "Khôi phục (Restore)" else "Phóng to (Maximize)",
                        onClick = { onWindowToggleMax(target.window) },
                    )
                    ContextMenuItem(Icons.Rounded.Minimize, "Thu nhỏ (Minimize)", onClick = { onWindowMinimize(target.window) })
                    HorizontalDivider(modifier = Modifier.padding(vertical = 3.dp), color = palette.border)
                    ContextMenuItem(Icons.Rounded.Close, "Đóng cửa sổ (Close)", tint = FluentRose, onClick = { onWindowClose(target.window) })
                }
            }
        }
    }
}

@Composable
private fun ContextMenuItem(
    icon: ImageVector,
    label: String,
    tint: Color? = null,
    onClick: () -> Unit,
) {
    val palette = LocalOsPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, null, tint = tint ?: palette.textSecondary, modifier = Modifier.size(14.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = tint ?: palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun RenderAppContent(
    window: WindowState,
    settings: OsSettingsEntity,
    files: List<FileEntryEntity>,
    installedIds: Set<String>,
    bookmarks: List<BookmarkEntity>,
    history: List<BrowserHistoryEntity>,
    openWindows: List<WindowState>,
    downloadingProgress: Map<String, Float>,
    terminalCwd: String,
    terminalLines: List<TerminalLine>,
    terminalCommandHistory: List<String>,
    telemetry: SystemTelemetry,
    clipboardEntry: Pair<FileEntryEntity, Boolean>?,
    onOpenApp: (AppId, String?) -> Unit,
    onOpenFile: (FileEntryEntity) -> Unit,
    onCreateFolder: (String, String) -> Unit,
    onCreateFile: (String, String, String) -> Unit,
    onSaveFile: (FileEntryEntity, String) -> Unit,
    onRenameFile: (FileEntryEntity, String) -> Unit,
    onTrashFile: (FileEntryEntity) -> Unit,
    onRestoreFile: (FileEntryEntity) -> Unit,
    onDeletePermanently: (Long) -> Unit,
    onEmptyRecycleBin: () -> Unit,
    onCopyFile: (FileEntryEntity) -> Unit,
    onCutFile: (FileEntryEntity) -> Unit,
    onPasteToFolder: (String) -> Unit,
    onInstallApp: (AppId) -> Unit,
    onUninstallApp: (AppId) -> Unit,
    onRecordVisit: (String, String) -> Unit,
    onToggleBookmark: (String, String) -> Unit,
    onClearHistory: () -> Unit,
    onCloneRepo: (String, List<Pair<String, String>>) -> Unit,
    onDownloadStarter: (String, String) -> Unit,
    onRunTerminalCommand: (String) -> Unit,
    onUpdateSettings: ((OsSettingsEntity) -> OsSettingsEntity) -> Unit,
    onLockPc: () -> Unit,
    onResetDemoData: () -> Unit,
    onEndTask: (String) -> Unit,
    onSaveSnakeScore: (Int) -> Unit,
    onShowToast: (String) -> Unit,
    pcPowerOn: Boolean,
    vmGatewayConfig: VmGatewayConfig,
    vmStatus: VmRuntimeStatus,
    onSaveVmConfig: (VmGatewayConfig) -> Unit,
    onConnectVm: () -> Unit,
    onDisconnectVm: () -> Unit,
    onProbeVmGateway: () -> Unit,
    onVmPowerAction: (String) -> Unit,
    onToggleVmInteractionLock: () -> Unit,
    onToggleVmPeripheral: (String) -> Unit,
    onVmViewportResized: (Int, Int) -> Unit,
    onVmStreamLoaded: (String) -> Unit,
    onVmStreamError: (String) -> Unit,
    onSyncVmClipboard: (String) -> Unit,
    wifiRouterConfig: WifiRouterConfig,
    wifiSignal: WifiSignalInfo,
    onConnectPcWifi: (ssid: String, password: String) -> String?,
    onDisconnectPcWifi: () -> Unit,
) {
    val effectiveWifiOn = settings.wifiEnabled && wifiRouterConfig.connectedToRouter && wifiSignal.inRange
    when (window.appId) {
        AppId.EXPLORER -> FileExplorerApp(
            files = files,
            initialPath = window.targetPath,
            isRecycleBinMode = false,
            clipboardEntry = clipboardEntry,
            onOpenFile = onOpenFile,
            onCreateFolder = onCreateFolder,
            onCreateFile = onCreateFile,
            onRename = onRenameFile,
            onTrash = onTrashFile,
            onRestore = onRestoreFile,
            onDeletePermanently = onDeletePermanently,
            onEmptyRecycleBin = onEmptyRecycleBin,
            onCopy = onCopyFile,
            onCut = onCutFile,
            onPaste = onPasteToFolder,
        )
        AppId.RECYCLE_BIN -> FileExplorerApp(
            files = files,
            initialPath = null,
            isRecycleBinMode = true,
            clipboardEntry = clipboardEntry,
            onOpenFile = onOpenFile,
            onCreateFolder = onCreateFolder,
            onCreateFile = onCreateFile,
            onRename = onRenameFile,
            onTrash = onTrashFile,
            onRestore = onRestoreFile,
            onDeletePermanently = onDeletePermanently,
            onEmptyRecycleBin = onEmptyRecycleBin,
            onCopy = onCopyFile,
            onCut = onCutFile,
            onPaste = onPasteToFolder,
        )
        AppId.CODE_STUDIO -> CodeStudioApp(
            files = files,
            initialFileId = window.targetFileId,
            controlMode = settings.controlMode,
            onSaveFile = onSaveFile,
            onCreateCodeFile = onCreateFile,
            onCreateFolder = onCreateFolder,
            onTrashFile = onTrashFile,
            onPreviewLocalhost = { onOpenApp(AppId.EDGENET, "localhost:3000") },
        )
        AppId.EDGENET -> CatChromeApp(
            wifiEnabled = effectiveWifiOn,
            files = files,
            bookmarks = bookmarks,
            history = history,
            initialUrl = window.targetUrl,
            onWifiPhysicalNotice = { onShowToast("Kiểm tra bộ phát Wi-Fi trong phòng 3D hoặc Cài đặt Mạng trên PC!") },
            onRecordVisit = onRecordVisit,
            onToggleBookmark = onToggleBookmark,
            onClearHistory = onClearHistory,
            onCloneRepo = onCloneRepo,
            onDownloadStarter = onDownloadStarter,
            onOpenStore = { onOpenApp(AppId.DEV_STORE, null) },
        )
        AppId.DEV_STORE -> DevStoreApp(
            installedIds = installedIds,
            downloadingProgress = downloadingProgress,
            onInstall = onInstallApp,
            onUninstall = onUninstallApp,
            onOpenApp = { appId -> onOpenApp(appId, null) },
        )
        AppId.TERMINAL -> TerminalApp(
            cwd = terminalCwd,
            lines = terminalLines,
            commandHistory = terminalCommandHistory,
            onRunCommand = onRunTerminalCommand,
        )
        AppId.NOTEPAD -> NotepadApp(
            files = files,
            initialFileId = window.targetFileId,
            onSaveFile = onSaveFile,
            onCreateNoteFile = onCreateFile,
        )
        AppId.TASK_MANAGER -> TaskManagerApp(
            telemetry = telemetry,
            openWindows = openWindows,
            wifiEnabled = effectiveWifiOn,
            onEndTask = onEndTask,
        )
        AppId.SETTINGS -> SettingsApp(
            settings = settings,
            fileCount = files.count { !it.isTrashed },
            installedIds = installedIds,
            wifiRouterConfig = wifiRouterConfig,
            wifiSignal = wifiSignal,
            onConnectPcWifi = onConnectPcWifi,
            onDisconnectPcWifi = onDisconnectPcWifi,
            onUpdateSettings = onUpdateSettings,
            onUninstallApp = onUninstallApp,
            onLockPc = onLockPc,
            onResetData = onResetDemoData,
        )
        AppId.CALC_PRO -> CalcProApp()
        AppId.SNAKE_IDE -> SnakeIdeApp(highScore = settings.snakeHighScore, onNewHighScore = onSaveSnakeScore)
        AppId.MUSIC_VIBE -> MusicVibeApp()
        AppId.GIT_PULSE -> GitPulseApp(files = files)
        AppId.MD_NOTES -> MdNotesApp(files = files, initialFileId = window.targetFileId)
        AppId.LINUX_VM -> LinuxVmApp(
            config = vmGatewayConfig,
            status = vmStatus,
            pcPowerOn = pcPowerOn,
            wifiEnabled = effectiveWifiOn,
            telemetry = telemetry,
            onSaveConfig = onSaveVmConfig,
            onConnect = onConnectVm,
            onDisconnect = onDisconnectVm,
            onProbeGateway = onProbeVmGateway,
            onPowerAction = onVmPowerAction,
            onToggleInteractionLock = onToggleVmInteractionLock,
            onTogglePeripheral = onToggleVmPeripheral,
            onViewportResized = onVmViewportResized,
            onStreamLoaded = onVmStreamLoaded,
            onStreamError = onVmStreamError,
            onSyncClipboard = onSyncVmClipboard,
            onShowToast = onShowToast,
        )
    }
}

private fun snapBoundsFor(
    zone: SnapZone,
    deskW: Float,
    deskH: Float,
): Pair<Pair<Float, Float>, Pair<Float, Float>> {
    val gap = 2f
    val halfW = (deskW - gap) / 2f
    val halfH = (deskH - gap) / 2f
    val twoThirdW = deskW * 0.66f - gap / 2f
    val thirdW = deskW * 0.34f - gap / 2f
    return when (zone) {
        SnapZone.LEFT_HALF -> (0f to 0f) to (halfW to deskH)
        SnapZone.RIGHT_HALF -> ((halfW + gap) to 0f) to (halfW to deskH)
        SnapZone.LEFT_TWO_THIRDS -> (0f to 0f) to (twoThirdW to deskH)
        SnapZone.RIGHT_THIRD -> ((twoThirdW + gap) to 0f) to (thirdW to deskH)
        SnapZone.TOP_LEFT -> (0f to 0f) to (halfW to halfH)
        SnapZone.TOP_RIGHT -> ((halfW + gap) to 0f) to (halfW to halfH)
        SnapZone.BOTTOM_LEFT -> (0f to (halfH + gap)) to (halfW to halfH)
        SnapZone.BOTTOM_RIGHT -> ((halfW + gap) to (halfH + gap)) to (halfW to halfH)
        SnapZone.MAXIMIZE -> (0f to 0f) to (deskW to deskH)
    }
}

private fun formatTime(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
private fun formatDate(): String = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
