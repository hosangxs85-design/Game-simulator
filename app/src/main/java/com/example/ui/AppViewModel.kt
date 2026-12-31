package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import com.example.data.BookmarkEntity
import com.example.data.BrowserHistoryEntity
import com.example.data.FileEntryEntity
import com.example.data.OsDatabase
import com.example.data.OsRepository
import com.example.data.OsSeedData
import com.example.data.OsSettingsEntity
import com.example.engine.TerminalAction
import com.example.engine.TerminalEngine
import com.example.engine.VmGatewayClient
import com.example.model.AcState
import com.example.model.AppId
import com.example.model.MovablePropState
import com.example.model.NotificationItem
import com.example.model.RoomControlMode
import com.example.model.RoomCustomConfig
import com.example.model.RoomInteractable
import com.example.model.RoomPersistence
import com.example.model.RoomPlayerState
import com.example.model.ScreenMode
import com.example.model.SystemTelemetry
import com.example.model.TerminalLine
import com.example.model.VmBridgeEvent
import com.example.model.VmBridgeEventType
import com.example.model.VmBridgeLogEntry
import com.example.model.VmGatewayConfig
import com.example.model.VmRuntimeStatus
import com.example.model.VmSessionState
import com.example.model.VmUrlValidator
import com.example.model.WifiRouterConfig
import com.example.model.WifiSignalInfo
import com.example.model.WindowState
import com.example.model.computeWifiSignal
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sin
import kotlin.random.Random

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = OsRepository(OsDatabase.getInstance(application).osDao())

    val allFiles: StateFlow<List<FileEntryEntity>> = repository.allFiles.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val installedAppIds: StateFlow<Set<String>> = repository.installedAppIds.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = OsSeedData.defaultInstalledAppIds.toSet(),
    )

    val settings: StateFlow<OsSettingsEntity> = repository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = OsSettingsEntity(),
    )

    val history: StateFlow<List<BrowserHistoryEntity>> = repository.history.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    private val _screenMode = MutableStateFlow(ScreenMode.ROOM)
    val screenMode: StateFlow<ScreenMode> = _screenMode.asStateFlow()

    private val _pcPowerOn = MutableStateFlow(true)
    val pcPowerOn: StateFlow<Boolean> = _pcPowerOn.asStateFlow()

    private val _isBooting = MutableStateFlow(false)
    val isBooting: StateFlow<Boolean> = _isBooting.asStateFlow()

    private var hasBootedOnce = false

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _windows = MutableStateFlow<List<WindowState>>(emptyList())
    val windows: StateFlow<List<WindowState>> = _windows.asStateFlow()

    private val _isStartMenuOpen = MutableStateFlow(false)
    val isStartMenuOpen: StateFlow<Boolean> = _isStartMenuOpen.asStateFlow()

    private val _isQuickSettingsOpen = MutableStateFlow(false)
    val isQuickSettingsOpen: StateFlow<Boolean> = _isQuickSettingsOpen.asStateFlow()

    private val _isNotificationCenterOpen = MutableStateFlow(false)
    val isNotificationCenterOpen: StateFlow<Boolean> = _isNotificationCenterOpen.asStateFlow()

    private val _isSearchOpen = MutableStateFlow(false)
    val isSearchOpen: StateFlow<Boolean> = _isSearchOpen.asStateFlow()

    private val _notifications = MutableStateFlow(
        listOf(
            NotificationItem(
                id = 1L,
                title = "DevOS Hybrid (Win11 × macOS)",
                message = "Giao diện lai tối ưu quay ngang đã sẵn sàng. Giữ nút phóng to để chia màn hình hoặc mở Spotlight để tính toán nhanh.",
                timestamp = currentTimeShort(),
                appTag = "Hệ thống",
            ),
            NotificationItem(
                id = 2L,
                title = "DevPy 3.12 Runtime",
                message = "Bộ thông dịch Python 3.12 cục bộ đã sẵn sàng trong Code Studio & Terminal.",
                timestamp = currentTimeShort(),
                appTag = "DevPy",
            ),
        )
    )
    val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()

    private val _downloadingProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadingProgress: StateFlow<Map<String, Float>> = _downloadingProgress.asStateFlow()

    private val _terminalCwd = MutableStateFlow(OsSeedData.ROOT_DRIVE)
    val terminalCwd: StateFlow<String> = _terminalCwd.asStateFlow()

    private val _terminalLines = MutableStateFlow(
        listOf(
            TerminalLine(1L, "DevShell 7.4.0 [DevOS 11 Pro 26H2]", TerminalLine.Kind.INFO),
            TerminalLine(2L, "Gõ 'help' để xem các lệnh hỗ trợ.", TerminalLine.Kind.OUTPUT),
        )
    )
    val terminalLines: StateFlow<List<TerminalLine>> = _terminalLines.asStateFlow()

    private val _terminalCommandHistory = MutableStateFlow<List<String>>(emptyList())
    val terminalCommandHistory: StateFlow<List<String>> = _terminalCommandHistory.asStateFlow()

    private val _telemetry = MutableStateFlow(SystemTelemetry())
    val telemetry: StateFlow<SystemTelemetry> = _telemetry.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _clipboardEntry = MutableStateFlow<Pair<FileEntryEntity, Boolean>?>(null)
    val clipboardEntry: StateFlow<Pair<FileEntryEntity, Boolean>?> = _clipboardEntry.asStateFlow()

    private val _desktopIconPositions = MutableStateFlow<Map<String, Pair<Float, Float>>>(emptyMap())
    val desktopIconPositions: StateFlow<Map<String, Pair<Float, Float>>> = _desktopIconPositions.asStateFlow()

    // ---- Linux VM Stream Gateway & Bridge API ----
    private val vmPrefs = application.getSharedPreferences("devos_vm_gateway", Context.MODE_PRIVATE)
    private val _vmGatewayConfig = MutableStateFlow(
        VmGatewayConfig(
            streamUrl = vmPrefs.getString("stream_url", "") ?: "",
            controlApiUrl = vmPrefs.getString("control_api_url", "") ?: "",
            allowClipboard = vmPrefs.getBoolean("allow_clipboard", true),
            audioEnabled = vmPrefs.getBoolean("audio_enabled", true),
        )
    )
    val vmGatewayConfig: StateFlow<VmGatewayConfig> = _vmGatewayConfig.asStateFlow()

    private val _vmStatus = MutableStateFlow(VmRuntimeStatus())
    val vmStatus: StateFlow<VmRuntimeStatus> = _vmStatus.asStateFlow()

    // ---- Persistent 3D Studio Room, Appliances & Wi-Fi Router State (NEVER auto-resets!) ----
    private val roomPrefs = application.getSharedPreferences("devos_room_state", Context.MODE_PRIVATE)

    private val _roomPlayer = MutableStateFlow(
        RoomPersistence.decodePlayer(roomPrefs.getString("player", null))
    )
    val roomPlayer: StateFlow<RoomPlayerState> = _roomPlayer.asStateFlow()

    private val _roomProps = MutableStateFlow(
        RoomPersistence.decodeProps(roomPrefs.getString("props", null))
    )
    val roomProps: StateFlow<Map<RoomInteractable, MovablePropState>> = _roomProps.asStateFlow()

    private val _heldPropId = MutableStateFlow<RoomInteractable?>(null)
    val heldPropId: StateFlow<RoomInteractable?> = _heldPropId.asStateFlow()

    private val _roomConfig = MutableStateFlow(
        RoomPersistence.decodeRoomConfig(roomPrefs.getString("room_config", null))
    )
    val roomConfig: StateFlow<RoomCustomConfig> = _roomConfig.asStateFlow()

    private val _acState = MutableStateFlow(
        RoomPersistence.decodeAcState(roomPrefs.getString("ac_state", null))
    )
    val acState: StateFlow<AcState> = _acState.asStateFlow()

    private val _wifiRouterConfig = MutableStateFlow(
        RoomPersistence.decodeWifiConfig(roomPrefs.getString("wifi_config", null))
    )
    val wifiRouterConfig: StateFlow<WifiRouterConfig> = _wifiRouterConfig.asStateFlow()

    private val _wifiSignal = MutableStateFlow(
        computeWifiSignalNow(
            props = _roomProps.value,
            routerPowerOn = _roomConfig.value.powerStripOn,
            isConnected = _wifiRouterConfig.value.connectedToRouter,
        )
    )
    val wifiSignal: StateFlow<WifiSignalInfo> = _wifiSignal.asStateFlow()

    private val _customPosterBitmap = MutableStateFlow<ImageBitmap?>(null)
    val customPosterBitmap: StateFlow<ImageBitmap?> = _customPosterBitmap.asStateFlow()

    private val _phoneWallpaperBitmap = MutableStateFlow<ImageBitmap?>(null)
    val phoneWallpaperBitmap: StateFlow<ImageBitmap?> = _phoneWallpaperBitmap.asStateFlow()

    private var nextZ = 10
    private var nextLineId = 100L
    private var nextNotifId = 10L
    private var nextVmLogId = 1L
    private var windowCounter = 1
    private var tick = 0
    private var lastThermalAlertHigh = false
    private var lastPersistNanos = 0L

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        viewModelScope.launch(Dispatchers.IO) {
            val posterPath = _roomConfig.value.customPosterPath
            if (posterPath.isNotBlank()) {
                _customPosterBitmap.value = decodeSampledBitmap(posterPath, 1024)
            }
            val wallPath = _roomConfig.value.phoneWallpaperPath
            if (wallPath.isNotBlank()) {
                _phoneWallpaperBitmap.value = decodeSampledBitmap(wallPath, 1024)
            }
        }
        viewModelScope.launch {
            while (true) {
                delay(1100)
                tick++
                val openCount = _windows.value.count { !it.isMinimized }
                val routerPowerOn = settings.value.wifiEnabled && _roomConfig.value.powerStripOn
                val sig = computeWifiSignalNow(
                    props = _roomProps.value,
                    routerPowerOn = routerPowerOn,
                    isConnected = _wifiRouterConfig.value.connectedToRouter,
                )
                _wifiSignal.value = sig
                val isOnline = routerPowerOn && _wifiRouterConfig.value.connectedToRouter && sig.inRange

                val baseCpu = (11 + openCount * 7 + (sin(tick * 0.45) * 6).toInt() + Random.nextInt(-3, 5)).coerceIn(6, 94)
                val baseRam = (34 + openCount * 8 + Random.nextInt(-2, 3)).coerceIn(22, 92)
                val disk = (8 + (openCount * 2) + Random.nextInt(0, 9)).coerceIn(2, 65)
                val net = if (isOnline) {
                    (sig.speedMbps * (0.28f + 0.08f * openCount) + Random.nextFloat() * 4.5f).coerceIn(0.4f, sig.speedMbps)
                } else 0f

                _telemetry.update { prev ->
                    prev.copy(
                        cpuPercent = baseCpu,
                        ramPercent = baseRam,
                        diskPercent = disk,
                        netMbps = net,
                        cpuHistory = (prev.cpuHistory.drop(1) + (baseCpu / 100f)),
                        ramHistory = (prev.ramHistory.drop(1) + (baseRam / 100f)),
                        netHistory = (prev.netHistory.drop(1) + (net / 220f).coerceIn(0f, 1f)),
                        wifiSignalPercent = if (routerPowerOn) sig.percent else 0,
                        wifiBars = if (routerPowerOn) sig.bars else 0,
                        wifiDbm = sig.dbm,
                        wifiDistanceMeters = sig.distanceMeters,
                        wifiSsid = _wifiRouterConfig.value.ssid,
                    )
                }
                val isOverheating = baseCpu >= 82
                if (isOverheating != lastThermalAlertHigh) {
                    lastThermalAlertHigh = isOverheating
                    emitVmBridgeEvent(
                        type = VmBridgeEventType.THERMAL_STATE,
                        payload = mapOf("cpuPercent" to baseCpu, "overheating" to isOverheating),
                        detail = if (isOverheating) "Cảnh báo quá nhiệt mô phỏng (${baseCpu}%)" else "Nhiệt độ bình thường (${baseCpu}%)",
                    )
                }
            }
        }
    }

    private fun computeWifiSignalNow(
        props: Map<RoomInteractable, MovablePropState>,
        routerPowerOn: Boolean,
        isConnected: Boolean,
    ): WifiSignalInfo {
        val router = props[RoomInteractable.WIFI_ROUTER]
        val pc = props[RoomInteractable.PC_WORKSTATION]
        if (router == null || pc == null) {
            return WifiSignalInfo(1.2f, if (routerPowerOn) 95 else 0, if (routerPowerOn) 4 else 0, if (routerPowerOn) -36 else -100, if (routerPowerOn && isConnected) 180f else 0f, routerPowerOn, if (routerPowerOn) "Rất mạnh" else "Router đã tắt")
        }
        return computeWifiSignal(
            routerX = router.x, routerY = router.y, routerZ = router.z,
            pcX = pc.x, pcY = pc.y, pcZ = pc.z,
            routerPowerOn = routerPowerOn,
            isConnected = isConnected,
        )
    }

    fun isEffectiveWifiOnline(): Boolean {
        val sig = _wifiSignal.value
        return settings.value.wifiEnabled && _roomConfig.value.powerStripOn && _wifiRouterConfig.value.connectedToRouter && sig.inRange
    }

    fun updateRoomPlayer(next: RoomPlayerState) {
        _roomPlayer.value = next
    }

    fun updateRoomProps(next: Map<RoomInteractable, MovablePropState>) {
        _roomProps.value = next
        val now = System.nanoTime()
        if (now - lastPersistNanos > 160_000_000L) {
            lastPersistNanos = now
            recomputeWifiSignalImmediate(next)
        }
    }

    fun setHeldPropId(id: RoomInteractable?) {
        _heldPropId.value = id
    }

    fun persistRoomSnapshot() {
        val player = _roomPlayer.value
        val props = _roomProps.value
        roomPrefs.edit()
            .putString("player", RoomPersistence.encodePlayer(player))
            .putString("props", RoomPersistence.encodeProps(props))
            .putString("room_config", RoomPersistence.encodeRoomConfig(_roomConfig.value))
            .putString("ac_state", RoomPersistence.encodeAcState(_acState.value))
            .putString("wifi_config", RoomPersistence.encodeWifiConfig(_wifiRouterConfig.value))
            .apply()
        recomputeWifiSignalImmediate(props)
    }

    private fun recomputeWifiSignalImmediate(props: Map<RoomInteractable, MovablePropState> = _roomProps.value) {
        val routerOn = settings.value.wifiEnabled && _roomConfig.value.powerStripOn
        val sig = computeWifiSignalNow(
            props = props,
            routerPowerOn = routerOn,
            isConnected = _wifiRouterConfig.value.connectedToRouter,
        )
        _wifiSignal.value = sig
        _telemetry.update {
            it.copy(
                wifiSignalPercent = if (routerOn) sig.percent else 0,
                wifiBars = if (routerOn) sig.bars else 0,
                wifiDbm = sig.dbm,
                wifiDistanceMeters = sig.distanceMeters,
                wifiSsid = _wifiRouterConfig.value.ssid,
            )
        }
    }

    fun updateRoomConfig(transform: (RoomCustomConfig) -> RoomCustomConfig) {
        val prev = _roomConfig.value
        val next = transform(prev)
        _roomConfig.value = next
        if (prev.phoneWallpaperPath.isNotBlank() && next.phoneWallpaperPath.isBlank()) {
            _phoneWallpaperBitmap.value = null
        }
        roomPrefs.edit().putString("room_config", RoomPersistence.encodeRoomConfig(next)).apply()
    }

    fun toggleRoomLights() {
        val next = !_roomConfig.value.lightsOn
        updateRoomConfig { it.copy(lightsOn = next) }
        showToast(if (next) "Đã bật đèn trần phòng" else "Đã tắt đèn trần phòng")
    }

    fun togglePowerStrip() {
        val next = !_roomConfig.value.powerStripOn
        updateRoomConfig { it.copy(powerStripOn = next) }
        recomputeWifiSignalImmediate()
        if (!next) {
            closeOverlays()
            if (_screenMode.value != ScreenMode.ROOM) {
                _screenMode.value = ScreenMode.ROOM
            }
            emitVmBridgeEvent(VmBridgeEventType.POWER_CHANGED, mapOf("powerOn" to false, "source" to "power_strip"), "Ổ điện tổng đã ngắt")
            showToast("Đã tắt ổ điện tổng • PC, đèn LED & Router đã ngắt điện")
        } else {
            emitVmBridgeEvent(VmBridgeEventType.POWER_CHANGED, mapOf("powerOn" to _pcPowerOn.value, "source" to "power_strip"), "Ổ điện tổng đã cấp điện")
            showToast("Đã bật ổ điện tổng dưới gầm bàn")
        }
    }

    fun addItemToInventory(item: RoomInteractable) {
        updateRoomConfig { it.copy(inventoryItems = it.inventoryItems + item.name) }
    }

    fun removeItemFromInventory(item: RoomInteractable) {
        updateRoomConfig { it.copy(inventoryItems = it.inventoryItems - item.name) }
    }

    fun updatePhoneNotes(notes: String) {
        updateRoomConfig { it.copy(phoneNotes = notes) }
    }

    fun saveCustomPosterFromUri(uri: Uri) {
        copyAndLoadImage(
            uri = uri,
            fileName = "custom_poster.jpg",
            onLoaded = { path, bmp ->
                _customPosterBitmap.value = bmp
                updateRoomConfig { it.copy(customPosterPath = path) }
                showToast("Đã cập nhật tranh treo tường từ Tệp!")
            },
        )
    }

    fun savePhoneWallpaperFromUri(uri: Uri) {
        copyAndLoadImage(
            uri = uri,
            fileName = "phone_wallpaper.jpg",
            onLoaded = { path, bmp ->
                _phoneWallpaperBitmap.value = bmp
                updateRoomConfig { it.copy(phoneWallpaperPath = path) }
                showToast("Đã đổi hình nền điện thoại từ Tệp!")
            },
        )
    }

    private fun copyAndLoadImage(uri: Uri, fileName: String, onLoaded: (String, ImageBitmap) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val app = getApplication<Application>()
                    val dest = File(app.filesDir, fileName)
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(dest).use { output -> input.copyTo(output) }
                    } ?: return@runCatching null
                    val bmp = decodeSampledBitmap(dest.absolutePath, 1024) ?: return@runCatching null
                    dest.absolutePath to bmp
                }.getOrNull()
            }
            if (result != null) {
                onLoaded(result.first, result.second)
            } else {
                showToast("Không đọc được tệp ảnh đã chọn.")
            }
        }
    }

    private fun decodeSampledBitmap(path: String, maxDim: Int): ImageBitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
        }.getOrNull()
    }

    fun updateAcState(transform: (AcState) -> AcState) {
        val next = transform(_acState.value)
        _acState.value = next
        roomPrefs.edit().putString("ac_state", RoomPersistence.encodeAcState(next)).apply()
    }

    fun updateWifiRouterSetup(ssid: String, password: String, securityEnabled: Boolean) {
        val prev = _wifiRouterConfig.value
        val changedCredentials = (prev.ssid != ssid) || (prev.securityEnabled != securityEnabled) || (securityEnabled && prev.password != password)
        val next = prev.copy(
            ssid = ssid,
            password = password,
            securityEnabled = securityEnabled,
            connectedToRouter = if (changedCredentials) false else prev.connectedToRouter,
            connectedSsid = if (changedCredentials) "" else prev.connectedSsid,
        )
        _wifiRouterConfig.value = next
        roomPrefs.edit().putString("wifi_config", RoomPersistence.encodeWifiConfig(next)).apply()
        recomputeWifiSignalImmediate()
        if (changedCredentials) {
            showToast("Đã cập nhật Wi-Fi '$ssid' • Vào Cài đặt PC để kết nối lại!")
            pushNotification("Bộ phát Wi-Fi 6E", "Mạng đã đổi thành '$ssid'. Vui lòng nhập mật khẩu trong Cài đặt Mạng trên PC.", "Mạng")
        } else {
            showToast("Đã lưu cấu hình Wi-Fi '$ssid'")
        }
    }

    fun connectPcToWifi(ssidInput: String, passwordInput: String): String? {
        if (!_roomConfig.value.powerStripOn) {
            return "Ổ điện tổng dưới gầm bàn đang tắt! Hãy bật ổ điện trước."
        }
        if (!settings.value.wifiEnabled) {
            return "Bộ phát Wi-Fi trong phòng đang tắt! Hãy đi ra bật nút nguồn Router."
        }
        val cfg = _wifiRouterConfig.value
        if (ssidInput.trim() != cfg.ssid) {
            return "Không tìm thấy mạng '$ssidInput'. Kiểm tra tên Wi-Fi trên Router."
        }
        if (cfg.securityEnabled && passwordInput != cfg.password) {
            return "Mật khẩu Wi-Fi không chính xác!"
        }
        val sig = computeWifiSignalNow(_roomProps.value, routerPowerOn = true, isConnected = true)
        if (!sig.inRange) {
            return "Router đặt quá xa PC (${String.format(Locale.US, "%.1f", sig.distanceMeters)} m)! Hãy mang lại gần hơn."
        }
        val next = cfg.copy(
            connectedToRouter = true,
            connectedSsid = cfg.ssid,
            savedPasswordInput = passwordInput,
        )
        _wifiRouterConfig.value = next
        roomPrefs.edit().putString("wifi_config", RoomPersistence.encodeWifiConfig(next)).apply()
        recomputeWifiSignalImmediate()
        showToast("Đã kết nối Wi-Fi '${cfg.ssid}' (${sig.percent}%)")
        pushNotification("Mạng Wi-Fi", "PC đã kết nối '${cfg.ssid}' • Tín hiệu ${sig.label} (${sig.dbm} dBm)", "Mạng")
        return null
    }

    fun disconnectPcWifi() {
        val next = _wifiRouterConfig.value.copy(connectedToRouter = false, connectedSsid = "")
        _wifiRouterConfig.value = next
        roomPrefs.edit().putString("wifi_config", RoomPersistence.encodeWifiConfig(next)).apply()
        recomputeWifiSignalImmediate()
        showToast("Đã ngắt kết nối Wi-Fi trên PC")
    }

    fun showToast(message: String) {
        _toastMessage.value = message
        viewModelScope.launch {
            delay(2600)
            if (_toastMessage.value == message) {
                _toastMessage.value = null
            }
        }
    }

    fun pushNotification(title: String, message: String, appTag: String = "Hệ thống") {
        val item = NotificationItem(
            id = ++nextNotifId,
            title = title,
            message = message,
            timestamp = currentTimeShort(),
            appTag = appTag,
        )
        _notifications.update { listOf(item) + it.take(14) }
    }

    fun dismissNotification(id: Long) {
        _notifications.update { list -> list.filterNot { it.id == id } }
    }

    fun clearNotifications() {
        _notifications.value = emptyList()
    }

    // ---- Room <-> PC Transition & Power ----
    fun enterPcOs() {
        if (_screenMode.value != ScreenMode.ROOM) return
        if (!_roomConfig.value.powerStripOn) {
            showToast("Ổ điện dưới gầm bàn đang tắt! Hãy bật ổ điện trước.")
            return
        }
        if (!_pcPowerOn.value) {
            showToast("PC đang tắt! Hãy bật nút nguồn trên Thùng máy.")
            return
        }
        persistRoomSnapshot()
        viewModelScope.launch {
            _screenMode.value = ScreenMode.ENTERING_PC
            delay(520)
            _screenMode.value = ScreenMode.PC_OS
            if (!hasBootedOnce) {
                _isBooting.value = true
                delay(850)
                _isBooting.value = false
                hasBootedOnce = true
            }
        }
    }

    fun togglePcPower() {
        val next = !_pcPowerOn.value
        _pcPowerOn.value = next
        if (next) {
            hasBootedOnce = false
            showToast("Đã bật nguồn PC • Đèn RGB & quạt đang chạy")
            pushNotification("Nguồn hệ thống", "Thùng máy PC đã khởi động bình thường.", "Phần cứng")
            emitVmBridgeEvent(VmBridgeEventType.POWER_CHANGED, mapOf("powerOn" to true), "PC trong phòng đã bật nguồn")
            if (_vmStatus.value.isConnectedRequested && settings.value.wifiEnabled) {
                _vmStatus.update { it.copy(sessionState = VmSessionState.CONNECTING, lastError = null) }
            }
        } else {
            closeOverlays()
            _isLocked.value = false
            _windows.value = emptyList()
            emitVmBridgeEvent(VmBridgeEventType.POWER_CHANGED, mapOf("powerOn" to false), "PC trong phòng bị ngắt nguồn — tạm dừng stream VM")
            _vmStatus.update {
                if (it.isConnectedRequested) it.copy(sessionState = VmSessionState.PAUSED_POWER_OFF) else it
            }
            if (_screenMode.value != ScreenMode.ROOM) {
                _screenMode.value = ScreenMode.ROOM
            }
            showToast("Đã tắt nguồn PC • Quạt & LED RGB đã ngắt")
        }
    }

    fun shutdownPc() {
        closeOverlays()
        _isLocked.value = false
        _windows.value = emptyList()
        _pcPowerOn.value = false
        hasBootedOnce = false
        viewModelScope.launch {
            _screenMode.value = ScreenMode.EXITING_PC
            delay(360)
            _screenMode.value = ScreenMode.ROOM
            showToast("Đã tắt máy tính DevOS 11")
        }
    }

    fun exitPcOsToRoom() {
        closeOverlays()
        viewModelScope.launch {
            _screenMode.value = ScreenMode.EXITING_PC
            delay(420)
            _screenMode.value = ScreenMode.ROOM
        }
    }

    fun restartPc() {
        closeOverlays()
        _windows.value = emptyList()
        viewModelScope.launch {
            _isBooting.value = true
            delay(1100)
            _isBooting.value = false
            showToast("Đã khởi động lại DevOS 11")
        }
    }

    fun lockPc() {
        closeOverlays()
        _isLocked.value = true
        emitVmBridgeEvent(VmBridgeEventType.LOCK_CHANGED, mapOf("locked" to true), "Khóa màn hình OS")
    }

    fun unlockPc() {
        _isLocked.value = false
        emitVmBridgeEvent(VmBridgeEventType.LOCK_CHANGED, mapOf("locked" to false), "Mở khóa màn hình OS")
    }

    // ---- Overlays ----
    fun closeOverlays() {
        _isStartMenuOpen.value = false
        _isQuickSettingsOpen.value = false
        _isNotificationCenterOpen.value = false
        _isSearchOpen.value = false
    }

    fun toggleStartMenu() {
        val target = !_isStartMenuOpen.value
        closeOverlays()
        _isStartMenuOpen.value = target
    }

    fun toggleQuickSettings() {
        val target = !_isQuickSettingsOpen.value
        closeOverlays()
        _isQuickSettingsOpen.value = target
    }

    fun toggleNotificationCenter() {
        val target = !_isNotificationCenterOpen.value
        closeOverlays()
        _isNotificationCenterOpen.value = target
    }

    fun toggleSearchOverlay() {
        val target = !_isSearchOpen.value
        closeOverlays()
        _isSearchOpen.value = target
    }

    // ---- Multi-Window Manager ----
    fun openApp(
        appId: AppId,
        targetFileId: Long? = null,
        targetPath: String? = null,
        targetUrl: String? = null,
        openMaximized: Boolean = false,
    ) {
        closeOverlays()
        val spec = OsSeedData.specFor(appId)
        val existing = _windows.value.firstOrNull { it.appId == appId }
        if (existing != null && targetFileId == null && targetUrl == null && targetPath == null) {
            _windows.update { list ->
                list.map {
                    if (it.instanceId == existing.instanceId) {
                        it.copy(isMinimized = false, zIndex = ++nextZ)
                    } else it
                }
            }
            return
        }
        if (existing != null && (targetFileId != null || targetUrl != null || targetPath != null)) {
            _windows.update { list ->
                list.map {
                    if (it.instanceId == existing.instanceId) {
                        it.copy(
                            isMinimized = false,
                            zIndex = ++nextZ,
                            targetFileId = targetFileId ?: it.targetFileId,
                            targetPath = targetPath ?: it.targetPath,
                            targetUrl = targetUrl ?: it.targetUrl,
                        )
                    } else it
                }
            }
            return
        }

        val cascadeOffset = ((windowCounter % 5) * 22).toFloat()
        windowCounter++
        val newWin = WindowState(
            instanceId = "${appId.key}_$windowCounter",
            appId = appId,
            title = spec.title,
            isMaximized = openMaximized,
            xDp = 28f + cascadeOffset,
            yDp = 24f + cascadeOffset,
            widthDp = when (appId) {
                AppId.CALC_PRO -> 330f
                AppId.SNAKE_IDE -> 420f
                AppId.MUSIC_VIBE -> 400f
                AppId.NOTEPAD -> 520f
                AppId.TERMINAL -> 600f
                else -> 680f
            },
            heightDp = when (appId) {
                AppId.CALC_PRO -> 460f
                AppId.SNAKE_IDE -> 480f
                AppId.MUSIC_VIBE -> 430f
                else -> 440f
            },
            zIndex = ++nextZ,
            targetFileId = targetFileId,
            targetPath = targetPath,
            targetUrl = targetUrl,
        )
        _windows.update { it + newWin }
    }

    fun openFileInBestApp(entry: FileEntryEntity, openMaximized: Boolean) {
        if (entry.isFolder) {
            openApp(
                AppId.EXPLORER,
                targetPath = OsSeedData.joinPath(entry.parentPath, entry.name),
                openMaximized = openMaximized,
            )
            return
        }
        val ext = entry.name.substringAfterLast('.', "").lowercase()
        when (ext) {
            "kt", "kts", "py", "js", "ts", "html", "htm", "css", "json" ->
                openApp(AppId.CODE_STUDIO, targetFileId = entry.id, openMaximized = openMaximized)
            "md" -> {
                if (AppId.MD_NOTES.key in installedAppIds.value) {
                    openApp(AppId.MD_NOTES, targetFileId = entry.id, openMaximized = openMaximized)
                } else {
                    openApp(AppId.NOTEPAD, targetFileId = entry.id, openMaximized = openMaximized)
                }
            }
            else -> openApp(AppId.NOTEPAD, targetFileId = entry.id, openMaximized = openMaximized)
        }
    }

    fun focusWindow(instanceId: String) {
        _windows.update { list ->
            list.map { if (it.instanceId == instanceId) it.copy(zIndex = ++nextZ, isMinimized = false) else it }
        }
    }

    fun minimizeWindow(instanceId: String) {
        _windows.update { list ->
            list.map { if (it.instanceId == instanceId) it.copy(isMinimized = true) else it }
        }
    }

    fun toggleMaximizeWindow(instanceId: String) {
        _windows.update { list ->
            list.map {
                if (it.instanceId == instanceId) it.copy(isMaximized = !it.isMaximized, zIndex = ++nextZ) else it
            }
        }
    }

    fun moveWindow(instanceId: String, dxDp: Float, dyDp: Float) {
        _windows.update { list ->
            list.map {
                if (it.instanceId == instanceId && !it.isMaximized) {
                    it.copy(
                        xDp = (it.xDp + dxDp).coerceIn(-120f, 960f),
                        yDp = (it.yDp + dyDp).coerceIn(0f, 700f),
                    )
                } else it
            }
        }
    }

    fun resizeWindow(instanceId: String, dwDp: Float, dhDp: Float) {
        _windows.update { list ->
            list.map {
                if (it.instanceId == instanceId && !it.isMaximized) {
                    it.copy(
                        widthDp = (it.widthDp + dwDp).coerceIn(250f, 1100f),
                        heightDp = (it.heightDp + dhDp).coerceIn(190f, 760f),
                    )
                } else it
            }
        }
    }

    fun snapWindow(
        instanceId: String,
        xDp: Float,
        yDp: Float,
        widthDp: Float,
        heightDp: Float,
        isMaximized: Boolean,
    ) {
        _windows.update { list ->
            list.map {
                if (it.instanceId == instanceId) {
                    it.copy(
                        isMaximized = isMaximized,
                        xDp = xDp,
                        yDp = yDp,
                        widthDp = widthDp.coerceAtLeast(240f),
                        heightDp = heightDp.coerceAtLeast(168f),
                        zIndex = ++nextZ,
                    )
                } else it
            }
        }
    }

    fun moveDesktopIcon(appIdKey: String, xDp: Float, yDp: Float) {
        _desktopIconPositions.update { map ->
            map + (appIdKey to (xDp.coerceAtLeast(4f) to yDp.coerceAtLeast(4f)))
        }
    }

    fun resetDesktopIconPositions() {
        _desktopIconPositions.value = emptyMap()
        showToast("Đã sắp xếp lại biểu tượng màn hình nền")
    }

    fun copyToClipboard(entry: FileEntryEntity) {
        _clipboardEntry.value = entry to false
        showToast("Đã sao chép '${entry.name}'")
    }

    fun cutToClipboard(entry: FileEntryEntity) {
        _clipboardEntry.value = entry to true
        showToast("Đã cắt '${entry.name}'")
    }

    fun pasteClipboardTo(targetParentPath: String) {
        val clip = _clipboardEntry.value ?: return
        val (entry, isCut) = clip
        viewModelScope.launch {
            if (isCut) {
                repository.moveEntryToFolder(entry, targetParentPath)
                _clipboardEntry.value = null
                showToast("Đã di chuyển '${entry.name}'")
            } else {
                val copyName = if (entry.isFolder) "${entry.name}_copy" else {
                    val dot = entry.name.lastIndexOf('.')
                    if (dot > 0) "${entry.name.substring(0, dot)}_copy${entry.name.substring(dot)}"
                    else "${entry.name}_copy"
                }
                repository.createFileOrFolder(targetParentPath, copyName, entry.isFolder, entry.content)
                showToast("Đã dán '$copyName'")
            }
        }
    }

    fun closeWindow(instanceId: String) {
        _windows.update { list -> list.filterNot { it.instanceId == instanceId } }
    }

    fun onTaskbarAppTap(appId: AppId, defaultMaximized: Boolean) {
        val existing = _windows.value.firstOrNull { it.appId == appId }
        if (existing == null) {
            openApp(appId, openMaximized = defaultMaximized)
            return
        }
        val topVisible = _windows.value.filter { !it.isMinimized }.maxByOrNull { it.zIndex }
        if (existing.isMinimized) {
            focusWindow(existing.instanceId)
        } else if (topVisible?.instanceId == existing.instanceId) {
            minimizeWindow(existing.instanceId)
        } else {
            focusWindow(existing.instanceId)
        }
    }

    fun showDesktop() {
        closeOverlays()
        val anyVisible = _windows.value.any { !it.isMinimized }
        _windows.update { list -> list.map { it.copy(isMinimized = anyVisible) } }
    }

    // ---- Filesystem CRUD ----
    fun createFolder(parentPath: String, name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createFileOrFolder(parentPath, name, isFolder = true)
            showToast("Đã tạo thư mục $name")
        }
    }

    fun createFile(parentPath: String, name: String, content: String = "") {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createFileOrFolder(parentPath, name, isFolder = false, content = content)
            showToast("Đã tạo tệp $name")
        }
    }

    fun saveFileContent(entry: FileEntryEntity, content: String) {
        viewModelScope.launch {
            repository.updateFileContent(entry, content)
            showToast("Đã lưu ${entry.name}")
        }
    }

    fun renameFile(entry: FileEntryEntity, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repository.renameEntry(entry, newName)
            showToast("Đã đổi tên thành $newName")
        }
    }

    fun trashFile(entry: FileEntryEntity) {
        viewModelScope.launch {
            repository.moveToTrash(entry)
            showToast("Đã chuyển ${entry.name} vào Thùng rác")
        }
    }

    fun restoreFile(entry: FileEntryEntity) {
        viewModelScope.launch {
            repository.restoreFromTrash(entry)
            showToast("Đã khôi phục ${entry.name}")
        }
    }

    fun deletePermanently(id: Long) {
        viewModelScope.launch {
            repository.deletePermanently(id)
            showToast("Đã xóa vĩnh viễn")
        }
    }

    fun emptyRecycleBin() {
        viewModelScope.launch {
            repository.emptyRecycleBin()
            showToast("Đã dọn sạch Thùng rác")
        }
    }

    fun downloadStarterToDownloads(fileName: String, content: String) {
        viewModelScope.launch {
            repository.createFileOrFolder(OsSeedData.DOWNLOADS_PATH, fileName, isFolder = false, content = content)
            pushNotification("Tải xuống hoàn tất", "$fileName đã được lưu vào Downloads")
            showToast("Đã tải $fileName về Downloads")
        }
    }

    fun cloneRepoToProjects(repoName: String, files: List<Pair<String, String>>) {
        viewModelScope.launch {
            val existingFolder = allFiles.value.firstOrNull {
                !it.isTrashed && it.isFolder && it.parentPath == OsSeedData.PROJECTS_PATH && it.name == repoName
            }
            if (existingFolder == null) {
                repository.createFileOrFolder(OsSeedData.PROJECTS_PATH, repoName, isFolder = true)
            }
            val repoPath = OsSeedData.joinPath(OsSeedData.PROJECTS_PATH, repoName)
            files.forEach { (name, content) ->
                repository.createFileOrFolder(repoPath, name, isFolder = false, content = content)
            }
            pushNotification("CodeHub Clone", "Đã clone '$repoName' vào C:\\Users\\Dev\\Projects\\$repoName")
            showToast("Đã clone $repoName thành công!")
        }
    }

    // ---- App Store ----
    fun installAppFromStore(appId: AppId) {
        val key = appId.key
        if (_downloadingProgress.value.containsKey(key) || key in installedAppIds.value) return
        if (!settings.value.wifiEnabled) {
            showToast("Cần bật Wi-Fi để tải ứng dụng!")
            return
        }
        viewModelScope.launch {
            for (step in 1..10) {
                _downloadingProgress.update { it + (key to step / 10f) }
                delay(120)
            }
            repository.installApp(key)
            _downloadingProgress.update { it - key }
            val title = OsSeedData.specFor(appId).shortTitle
            pushNotification("DevStore", "Đã cài đặt thành công $title")
            showToast("Đã cài $title lên màn hình chính!")
        }
    }

    fun uninstallApp(appId: AppId) {
        val spec = OsSeedData.specFor(appId)
        if (spec.isSystem) return
        viewModelScope.launch {
            _windows.update { list -> list.filterNot { it.appId == appId } }
            repository.uninstallApp(appId.key)
            showToast("Đã gỡ cài đặt ${spec.shortTitle}")
        }
    }

    // ---- Browser History & Bookmarks ----
    fun recordBrowserVisit(url: String, title: String) {
        viewModelScope.launch {
            repository.recordVisit(url, title)
        }
    }

    fun toggleBookmark(url: String, title: String) {
        viewModelScope.launch {
            val found = bookmarks.value.firstOrNull { it.url.equals(url, ignoreCase = true) }
            if (found != null) {
                repository.removeBookmark(found.id)
                showToast("Đã bỏ dấu trang")
            } else {
                repository.addBookmark(url, title)
                showToast("Đã thêm dấu trang")
            }
        }
    }

    fun clearBrowserHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            showToast("Đã xóa lịch sử duyệt web")
        }
    }

    // ---- Settings & Room toggles ----
    fun updateSettings(transform: (OsSettingsEntity) -> OsSettingsEntity) {
        viewModelScope.launch {
            repository.saveSettings(transform(settings.value))
        }
    }

    fun toggleLamp() {
        val next = !settings.value.lampOn
        updateSettings { it.copy(lampOn = next) }
        showToast(if (next) "Đã bật đèn bàn" else "Đã tắt đèn bàn")
    }

    fun toggleWifi() {
        val next = !settings.value.wifiEnabled
        updateSettings { it.copy(wifiEnabled = next) }
        val sig = computeWifiSignalNow(_roomProps.value, routerPowerOn = next, isConnected = _wifiRouterConfig.value.connectedToRouter)
        _wifiSignal.value = sig
        val ssid = _wifiRouterConfig.value.ssid
        showToast(if (next) "Đã bật bộ phát Wi-Fi '$ssid'" else "Đã tắt bộ phát Wi-Fi")
        pushNotification(
            "Mạng Wi-Fi",
            if (next) "Router '$ssid' đang phát tín hiệu (${sig.label})" else "Router đã tắt — chế độ ngoại tuyến",
        )
        emitVmBridgeEvent(VmBridgeEventType.WIFI_CHANGED, mapOf("wifiEnabled" to next), if (next) "Router Wi-Fi bật" else "Router Wi-Fi tắt — tạm dừng stream VM")
        _vmStatus.update { cur ->
            when {
                !next && cur.isConnectedRequested -> cur.copy(sessionState = VmSessionState.PAUSED_NO_WIFI)
                next && cur.isConnectedRequested && _pcPowerOn.value -> cur.copy(sessionState = VmSessionState.CONNECTING, lastError = null)
                else -> cur
            }
        }
    }

    fun setControlMode(mode: RoomControlMode) {
        updateSettings { it.copy(controlMode = if (mode == RoomControlMode.KEYBOARD) "keyboard" else "touch") }
    }

    fun saveSnakeHighScore(score: Int) {
        if (score > settings.value.snakeHighScore) {
            updateSettings { it.copy(snakeHighScore = score) }
        }
    }

    fun resetAllDemoData() {
        viewModelScope.launch {
            _windows.value = emptyList()
            repository.resetDemoData()
            showToast("Đã khôi phục dữ liệu mặc định DevOS 11")
        }
    }

    // ---- Terminal ----
    fun runTerminalCommand(rawCommand: String, defaultMaximized: Boolean) {
        val trimmed = rawCommand.trim()
        if (trimmed.isEmpty()) return
        _terminalCommandHistory.update { (listOf(trimmed) + it.filterNot { h -> h == trimmed }).take(20) }
        _terminalLines.update {
            it + TerminalLine(++nextLineId, "${_terminalCwd.value}> $trimmed", TerminalLine.Kind.COMMAND)
        }
        val actions = TerminalEngine.execute(
            rawCommand = trimmed,
            cwd = _terminalCwd.value,
            files = allFiles.value,
            wifiEnabled = settings.value.wifiEnabled,
            username = settings.value.username,
            installedIds = installedAppIds.value,
        )
        actions.forEach { action ->
            when (action) {
                TerminalAction.Clear -> _terminalLines.value = emptyList()
                is TerminalAction.Print -> _terminalLines.update { prev ->
                    prev + action.lines.map { (text, kind) -> TerminalLine(++nextLineId, text, kind) }
                }
                is TerminalAction.ChangeDir -> _terminalCwd.value = action.path
                is TerminalAction.CreateDir -> createFolder(action.parent, action.name)
                is TerminalAction.CreateFile -> createFile(action.parent, action.name, action.content)
                is TerminalAction.DeleteEntry -> trashFile(action.entry)
                is TerminalAction.OpenApp -> openApp(action.appId, targetFileId = action.fileId, openMaximized = defaultMaximized)
                is TerminalAction.SetWifi -> updateSettings { it.copy(wifiEnabled = action.enabled) }
                TerminalAction.CloseTerminal -> _windows.value.firstOrNull { it.appId == AppId.TERMINAL }?.let { closeWindow(it.instanceId) }
            }
        }
    }

    // ---- Linux VM Stream Gateway Actions ----
    fun saveVmGatewayConfig(next: VmGatewayConfig) {
        _vmGatewayConfig.value = next
        vmPrefs.edit()
            .putString("stream_url", next.streamUrl)
            .putString("control_api_url", next.controlApiUrl)
            .putBoolean("allow_clipboard", next.allowClipboard)
            .putBoolean("audio_enabled", next.audioEnabled)
            .apply()
    }

    fun connectVmStream() {
        val streamUrl = VmUrlValidator.normalizeAndValidateHttpUrl(_vmGatewayConfig.value.streamUrl)
        if (streamUrl == null) {
            _vmStatus.update {
                it.copy(
                    sessionState = VmSessionState.ERROR,
                    isConnectedRequested = false,
                    lastError = "Stream URL không hợp lệ. Vui lòng nhập URL http:// hoặc https:// tới máy chủ noVNC/WebRTC thật.",
                )
            }
            showToast("Stream URL không hợp lệ")
            return
        }
        if (!_pcPowerOn.value) {
            _vmStatus.update { it.copy(sessionState = VmSessionState.PAUSED_POWER_OFF, isConnectedRequested = true) }
            return
        }
        if (!settings.value.wifiEnabled) {
            _vmStatus.update { it.copy(sessionState = VmSessionState.PAUSED_NO_WIFI, isConnectedRequested = true) }
            return
        }
        _vmStatus.update {
            it.copy(
                sessionState = VmSessionState.CONNECTING,
                isConnectedRequested = true,
                lastError = null,
                remoteBanner = null,
            )
        }
        appendVmLog("SYS", "stream.connect", "Mở viewport tới $streamUrl", null)
        probeVmGateway(silent = true)
    }

    fun disconnectVmStream() {
        _vmStatus.update {
            it.copy(
                sessionState = VmSessionState.DISCONNECTED,
                isConnectedRequested = false,
                isInteractionLocked = false,
                remoteBanner = null,
                lastError = null,
            )
        }
        appendVmLog("SYS", "stream.disconnect", "Đã ngắt phiên stream từ phía client", null)
        showToast("Đã ngắt kết nối Linux VM")
    }

    fun probeVmGateway(silent: Boolean = false) {
        val ctrl = _vmGatewayConfig.value.controlApiUrl
        val target = ctrl.ifBlank { _vmGatewayConfig.value.streamUrl }
        if (target.isBlank()) {
            if (!silent) showToast("Chưa nhập Stream URL hoặc Control API URL")
            return
        }
        val isCtrl = ctrl.isNotBlank()
        viewModelScope.launch {
            val res = VmGatewayClient.probeEndpoint(target, appendStatusPath = isCtrl)
            _vmStatus.update { cur ->
                cur.copy(
                    latencyMs = res.latencyMs,
                    lastHttpStatus = res.statusCode,
                    remoteBanner = if (res.ok) "HTTP ${res.statusCode} (${res.latencyMs}ms)" + (res.bodySnippet?.let { " • $it" } ?: "") else cur.remoteBanner,
                    lastError = if (!res.ok) res.errorMessage else null,
                )
            }
            appendVmLog(
                direction = "RX",
                eventName = if (isCtrl) "GET /status" else "GET stream",
                detail = if (res.ok) "HTTP ${res.statusCode} (${res.latencyMs}ms)" else (res.errorMessage ?: "Không phản hồi"),
                delivered = res.ok,
            )
            if (!silent) {
                showToast(if (res.ok) "Gateway phản hồi HTTP ${res.statusCode} (${res.latencyMs}ms)" else "Lỗi Gateway: ${res.errorMessage}")
            }
        }
    }

    fun sendVmPowerAction(action: String) {
        val ctrl = _vmGatewayConfig.value.controlApiUrl
        if (ctrl.isBlank()) {
            showToast("Chưa cấu hình Control API URL để gọi /power/$action")
            appendVmLog("TX", "POST /power/$action", "Bỏ qua — chưa cấu hình Control API URL", false)
            return
        }
        if (action == "start" || action == "restart") {
            _vmStatus.update { it.copy(sessionState = VmSessionState.BOOTING, lastError = null) }
        }
        viewModelScope.launch {
            val res = VmGatewayClient.sendPowerAction(ctrl, action)
            appendVmLog(
                direction = "TX",
                eventName = "POST /power/$action",
                detail = if (res.ok) "HTTP ${res.statusCode} (${res.latencyMs}ms)" else (res.errorMessage ?: "Lỗi"),
                delivered = res.ok,
            )
            if (!res.ok) {
                _vmStatus.update { it.copy(sessionState = VmSessionState.ERROR, lastError = "Power '$action' thất bại: ${res.errorMessage}") }
            } else if (action == "stop") {
                _vmStatus.update { it.copy(sessionState = VmSessionState.DISCONNECTED, isConnectedRequested = false) }
            }
            showToast(if (res.ok) "Đã gửi lệnh '$action' tới VM" else "Lỗi lệnh '$action': ${res.errorMessage}")
        }
    }

    fun toggleVmInteractionLock() {
        val next = !_vmStatus.value.isInteractionLocked
        _vmStatus.update { it.copy(isInteractionLocked = next) }
        emitVmBridgeEvent(VmBridgeEventType.LOCK_CHANGED, mapOf("interactionLocked" to next), if (next) "Đã khóa thao tác chuột/phím VM" else "Đã mở khóa thao tác VM")
    }

    fun toggleVmPeripheral(peripheralId: String) {
        var toggledLabel = ""
        var attachedNow = false
        var kind = ""
        _vmStatus.update { cur ->
            val updated = cur.peripherals.map { p ->
                if (p.id == peripheralId) {
                    attachedNow = !p.attached
                    toggledLabel = p.label
                    kind = p.kind
                    p.copy(attached = attachedNow)
                } else p
            }
            cur.copy(peripherals = updated)
        }
        if (toggledLabel.isNotEmpty()) {
            emitVmBridgeEvent(
                type = if (attachedNow) VmBridgeEventType.USB_ATTACHED else VmBridgeEventType.USB_DETACHED,
                payload = mapOf("deviceId" to peripheralId, "label" to toggledLabel, "kind" to kind),
                detail = "${if (attachedNow) "Cắm" else "Rút"} $toggledLabel ($kind)",
            )
            showToast("${if (attachedNow) "Đã cắm" else "Đã rút"} $toggledLabel")
        }
    }

    fun onVmViewportResized(widthPx: Int, heightPx: Int) {
        _vmStatus.update { it.copy(viewportWidthPx = widthPx, viewportHeightPx = heightPx) }
        if (_vmStatus.value.isConnectedRequested) {
            emitVmBridgeEvent(
                type = VmBridgeEventType.VIEWPORT_RESIZED,
                payload = mapOf("width" to widthPx, "height" to heightPx),
                detail = "Viewport ${widthPx}×${heightPx}px",
            )
        }
    }

    fun onVmStreamLoaded(title: String) {
        _vmStatus.update {
            if (it.isConnectedRequested && _pcPowerOn.value && settings.value.wifiEnabled) {
                it.copy(
                    sessionState = VmSessionState.READY,
                    lastError = null,
                    remoteBanner = if (title.isNotBlank()) "Đã tải: ${title.take(60)}" else it.remoteBanner,
                )
            } else it
        }
        appendVmLog("RX", "viewport.loaded", title.ifBlank { "Stream loaded" }, true)
    }

    fun onVmStreamError(error: String) {
        _vmStatus.update {
            it.copy(sessionState = VmSessionState.ERROR, lastError = error)
        }
        appendVmLog("RX", "viewport.error", error, false)
    }

    fun syncVmClipboard(text: String) {
        emitVmBridgeEvent(
            type = VmBridgeEventType.CLIPBOARD_SYNC,
            payload = mapOf("text" to text.take(2048), "length" to text.length),
            detail = "Đồng bộ ${text.length} ký tự qua Bridge API",
        )
        showToast("Đã gửi ${text.length} ký tự vào Bridge API Clipboard")
    }

    private fun emitVmBridgeEvent(type: VmBridgeEventType, payload: Map<String, Any>, detail: String) {
        val ctrl = _vmGatewayConfig.value.controlApiUrl
        if (ctrl.isBlank()) {
            appendVmLog("TX", type.wireName, "$detail (cục bộ — chưa đặt Control API)", null)
            return
        }
        val event = VmBridgeEvent(type = type, payload = payload)
        viewModelScope.launch {
            val res = VmGatewayClient.sendBridgeEvent(ctrl, event)
            appendVmLog(
                direction = "TX",
                eventName = type.wireName,
                detail = if (res.ok) "$detail • HTTP ${res.statusCode}" else "$detail • lỗi: ${res.errorMessage}",
                delivered = res.ok,
            )
        }
    }

    private fun appendVmLog(direction: String, eventName: String, detail: String, delivered: Boolean?) {
        val entry = VmBridgeLogEntry(
            id = nextVmLogId++,
            timeText = VmUrlValidator.formatTimestamp(),
            direction = direction,
            eventName = eventName,
            detail = detail,
            delivered = delivered,
        )
        _vmStatus.update { cur ->
            cur.copy(bridgeLog = (listOf(entry) + cur.bridgeLog).take(30))
        }
    }

    private fun currentTimeShort(): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
}
