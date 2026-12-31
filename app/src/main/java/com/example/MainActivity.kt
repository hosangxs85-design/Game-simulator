package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.RoomControlMode
import com.example.model.ScreenMode
import com.example.ui.AppViewModel
import com.example.ui.os.OsDesktopScreen
import com.example.ui.room.RoomScreen
import com.example.ui.theme.DevRoomTheme
import com.example.ui.theme.accentColorForId
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DevRoomApp()
        }
    }
}

@Composable
private fun DevRoomApp(vm: AppViewModel = viewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val files by vm.allFiles.collectAsStateWithLifecycle()
    val installedIds by vm.installedAppIds.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val bookmarks by vm.bookmarks.collectAsStateWithLifecycle()
    val screenMode by vm.screenMode.collectAsStateWithLifecycle()
    val windows by vm.windows.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val downloadingProgress by vm.downloadingProgress.collectAsStateWithLifecycle()
    val terminalCwd by vm.terminalCwd.collectAsStateWithLifecycle()
    val terminalLines by vm.terminalLines.collectAsStateWithLifecycle()
    val terminalHistory by vm.terminalCommandHistory.collectAsStateWithLifecycle()
    val telemetry by vm.telemetry.collectAsStateWithLifecycle()
    val clipboardEntry by vm.clipboardEntry.collectAsStateWithLifecycle()
    val desktopIconPositions by vm.desktopIconPositions.collectAsStateWithLifecycle()
    val isBooting by vm.isBooting.collectAsStateWithLifecycle()
    val isLocked by vm.isLocked.collectAsStateWithLifecycle()
    val isStartOpen by vm.isStartMenuOpen.collectAsStateWithLifecycle()
    val isQuickOpen by vm.isQuickSettingsOpen.collectAsStateWithLifecycle()
    val isNotifOpen by vm.isNotificationCenterOpen.collectAsStateWithLifecycle()
    val isSearchOpen by vm.isSearchOpen.collectAsStateWithLifecycle()
    val toast by vm.toastMessage.collectAsStateWithLifecycle()
    val pcPowerOn by vm.pcPowerOn.collectAsStateWithLifecycle()
    val vmGatewayConfig by vm.vmGatewayConfig.collectAsStateWithLifecycle()
    val vmStatus by vm.vmStatus.collectAsStateWithLifecycle()
    val roomPlayer by vm.roomPlayer.collectAsStateWithLifecycle()
    val roomProps by vm.roomProps.collectAsStateWithLifecycle()
    val heldPropId by vm.heldPropId.collectAsStateWithLifecycle()
    val roomConfig by vm.roomConfig.collectAsStateWithLifecycle()
    val acState by vm.acState.collectAsStateWithLifecycle()
    val wifiRouterConfig by vm.wifiRouterConfig.collectAsStateWithLifecycle()
    val wifiSignal by vm.wifiSignal.collectAsStateWithLifecycle()
    val customPosterBitmap by vm.customPosterBitmap.collectAsStateWithLifecycle()
    val phoneWallpaperBitmap by vm.phoneWallpaperBitmap.collectAsStateWithLifecycle()
    val effectivePcPowerOn = pcPowerOn && roomConfig.powerStripOn

    val osGraphicsLayer = rememberGraphicsLayer()
    var pcScreenSnapshot by remember { mutableStateOf<ImageBitmap?>(null) }
    var preCaptureDone by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    suspend fun captureOsSnapshot() {
        try {
            val bmp = osGraphicsLayer.toImageBitmap()
            if (bmp.width > 16 && bmp.height > 16) {
                pcScreenSnapshot = bmp
            }
        } catch (_: Throwable) {
            // Gracefully fall back to live procedural monitor if GPU surface is unavailable
        }
    }

    // Capture the live OS display on mode transitions and once on room startup without continuously polling the GPU
    LaunchedEffect(screenMode, isBooting, pcPowerOn, settings.wallpaperId, settings.isDarkTheme, settings.wifiEnabled) {
        if (screenMode == ScreenMode.PC_OS && !isBooting && pcPowerOn) {
            delay(320)
            captureOsSnapshot()
        } else if (screenMode == ScreenMode.ROOM && pcPowerOn && !preCaptureDone) {
            delay(400)
            captureOsSnapshot()
            preCaptureDone = true
        }
    }

    val enterProgress by animateFloatAsState(
        targetValue = when (screenMode) {
            ScreenMode.ENTERING_PC, ScreenMode.PC_OS -> 1f
            ScreenMode.ROOM, ScreenMode.EXITING_PC -> 0f
        },
        animationSpec = tween(durationMillis = 480),
        label = "pc_zoom",
    )

    DevRoomTheme(
        darkTheme = settings.isDarkTheme,
        accentColor = accentColorForId(settings.accentId),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFE5E7EB)),
        ) {
            // Keep OsDesktopScreen rendered for one-shot startup snapshot capture when !preCaptureDone,
            // and always visible during PC_OS mode (recording real live pixels into osGraphicsLayer).
            val needOsComposition = screenMode == ScreenMode.PC_OS || (pcPowerOn && !preCaptureDone)
            if (needOsComposition) {
                val isHiddenForPreCapture = screenMode != ScreenMode.PC_OS
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = if (isHiddenForPreCapture) 0.01f else 1f
                        }
                        .drawWithContent {
                            osGraphicsLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(osGraphicsLayer)
                        },
                ) {
                    OsDesktopScreen(
                        settings = settings,
                        files = files,
                        installedIds = installedIds,
                        bookmarks = bookmarks,
                        history = history,
                        windows = windows,
                        notifications = notifications,
                        downloadingProgress = downloadingProgress,
                        terminalCwd = terminalCwd,
                        terminalLines = terminalLines,
                        terminalCommandHistory = terminalHistory,
                        telemetry = telemetry,
                        clipboardEntry = clipboardEntry,
                        desktopIconPositions = desktopIconPositions,
                        isBooting = isBooting,
                        isLocked = isLocked,
                        isStartMenuOpen = isStartOpen,
                        isQuickSettingsOpen = isQuickOpen,
                        isNotificationCenterOpen = isNotifOpen,
                        isSearchOpen = isSearchOpen,
                        toastMessage = toast,
                        onOpenApp = vm::openApp,
                        onOpenFile = vm::openFileInBestApp,
                        onTaskbarAppTap = vm::onTaskbarAppTap,
                        onFocusWindow = vm::focusWindow,
                        onMinimizeWindow = vm::minimizeWindow,
                        onToggleMaximizeWindow = vm::toggleMaximizeWindow,
                        onMoveWindow = vm::moveWindow,
                        onResizeWindow = vm::resizeWindow,
                        onSnapWindow = vm::snapWindow,
                        onMoveDesktopIcon = vm::moveDesktopIcon,
                        onResetDesktopIcons = vm::resetDesktopIconPositions,
                        onCloseWindow = vm::closeWindow,
                        onShowDesktop = vm::showDesktop,
                        onToggleStartMenu = vm::toggleStartMenu,
                        onToggleQuickSettings = vm::toggleQuickSettings,
                        onToggleNotificationCenter = vm::toggleNotificationCenter,
                        onToggleSearch = vm::toggleSearchOverlay,
                        onCloseOverlays = vm::closeOverlays,
                        onDismissNotification = vm::dismissNotification,
                        onClearNotifications = vm::clearNotifications,
                        onExitToRoom = {
                            scope.launch {
                                captureOsSnapshot()
                                vm.exitPcOsToRoom()
                            }
                        },
                        onShutdownPc = vm::shutdownPc,
                        onRestartPc = vm::restartPc,
                        onLockPc = vm::lockPc,
                        onUnlockPc = vm::unlockPc,
                        onShowToast = vm::showToast,
                        onCreateFolder = vm::createFolder,
                        onCreateFile = vm::createFile,
                        onSaveFile = vm::saveFileContent,
                        onRenameFile = vm::renameFile,
                        onTrashFile = vm::trashFile,
                        onRestoreFile = vm::restoreFile,
                        onDeletePermanently = vm::deletePermanently,
                        onEmptyRecycleBin = vm::emptyRecycleBin,
                        onCopyFile = vm::copyToClipboard,
                        onCutFile = vm::cutToClipboard,
                        onPasteToFolder = vm::pasteClipboardTo,
                        onInstallApp = vm::installAppFromStore,
                        onUninstallApp = vm::uninstallApp,
                        onRecordVisit = vm::recordBrowserVisit,
                        onToggleBookmark = vm::toggleBookmark,
                        onClearHistory = vm::clearBrowserHistory,
                        onCloneRepo = vm::cloneRepoToProjects,
                        onDownloadStarter = vm::downloadStarterToDownloads,
                        onRunTerminalCommand = vm::runTerminalCommand,
                        onUpdateSettings = vm::updateSettings,
                        onResetDemoData = vm::resetAllDemoData,
                        onSaveSnakeScore = vm::saveSnakeHighScore,
                        pcPowerOn = effectivePcPowerOn,
                        vmGatewayConfig = vmGatewayConfig,
                        vmStatus = vmStatus,
                        onSaveVmConfig = vm::saveVmGatewayConfig,
                        onConnectVm = vm::connectVmStream,
                        onDisconnectVm = vm::disconnectVmStream,
                        onProbeVmGateway = { vm.probeVmGateway(silent = false) },
                        onVmPowerAction = vm::sendVmPowerAction,
                        onToggleVmInteractionLock = vm::toggleVmInteractionLock,
                        onToggleVmPeripheral = vm::toggleVmPeripheral,
                        onVmViewportResized = vm::onVmViewportResized,
                        onVmStreamLoaded = vm::onVmStreamLoaded,
                        onVmStreamError = vm::onVmStreamError,
                        onSyncVmClipboard = vm::syncVmClipboard,
                        wifiRouterConfig = wifiRouterConfig,
                        wifiSignal = wifiSignal,
                        onConnectPcWifi = vm::connectPcToWifi,
                        onDisconnectPcWifi = vm::disconnectPcWifi,
                    )
                }
            }

            // Minimalist White-Black-Gray Architectural Studio Room
            AnimatedVisibility(
                visible = screenMode != ScreenMode.PC_OS,
                enter = fadeIn(tween(240)),
                exit = fadeOut(tween(220)),
            ) {
                RoomScreen(
                    player = roomPlayer,
                    props = roomProps,
                    heldPropId = heldPropId,
                    roomConfig = roomConfig,
                    acState = acState,
                    wifiRouterConfig = wifiRouterConfig,
                    wifiSignal = wifiSignal,
                    wifiOn = settings.wifiEnabled,
                    pcPowerOn = pcPowerOn,
                    isOsDarkTheme = settings.isDarkTheme,
                    openWindows = windows,
                    pcScreenSnapshot = pcScreenSnapshot,
                    customPosterBitmap = customPosterBitmap,
                    phoneWallpaperBitmap = phoneWallpaperBitmap,
                    controlMode = if (settings.controlMode == "keyboard") RoomControlMode.KEYBOARD else RoomControlMode.TOUCH,
                    enterPcProgress = enterProgress,
                    toastMessage = toast,
                    onUpdatePlayer = vm::updateRoomPlayer,
                    onUpdateProps = vm::updateRoomProps,
                    onSetHeldPropId = vm::setHeldPropId,
                    onPersistSnapshot = vm::persistRoomSnapshot,
                    onUpdateRoomConfig = vm::updateRoomConfig,
                    onToggleRoomLights = vm::toggleRoomLights,
                    onTogglePowerStrip = vm::togglePowerStrip,
                    onUpdateAcState = vm::updateAcState,
                    onSaveWifiSetup = vm::updateWifiRouterSetup,
                    onPickPosterUri = vm::saveCustomPosterFromUri,
                    onPickWallpaperUri = vm::savePhoneWallpaperFromUri,
                    onAddToInventory = vm::addItemToInventory,
                    onRemoveFromInventory = vm::removeItemFromInventory,
                    onSavePhoneNotes = vm::updatePhoneNotes,
                    onToggleControlMode = {
                        val next = if (settings.controlMode == "keyboard") RoomControlMode.TOUCH else RoomControlMode.KEYBOARD
                        vm.setControlMode(next)
                        vm.showToast(
                            if (next == RoomControlMode.KEYBOARD) "Chế độ Bàn phím / Chuột"
                            else "Chế độ Cảm ứng"
                        )
                    },
                    onToggleWifiAtRouter = vm::toggleWifi,
                    onTogglePcPower = vm::togglePcPower,
                    onRoomHintToast = vm::showToast,
                    onEnterPc = vm::enterPcOs,
                )
            }
        }
    }
}
