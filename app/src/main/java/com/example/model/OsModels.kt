package com.example.model

import androidx.compose.runtime.Immutable

enum class AppId(val key: String) {
    EXPLORER("explorer"),
    CODE_STUDIO("code_studio"),
    EDGENET("edgenet"),
    DEV_STORE("dev_store"),
    TERMINAL("terminal"),
    NOTEPAD("notepad"),
    TASK_MANAGER("task_manager"),
    SETTINGS("settings"),
    RECYCLE_BIN("recycle_bin"),
    CALC_PRO("calc_pro"),
    SNAKE_IDE("snake_ide"),
    MUSIC_VIBE("music_vibe"),
    GIT_PULSE("git_pulse"),
    MD_NOTES("md_notes"),
    LINUX_VM("linux_vm"),
}

@Immutable
data class OsAppSpec(
    val appId: AppId,
    val title: String,
    val shortTitle: String,
    val description: String,
    val category: String,
    val sizeMb: Int,
    val rating: Float,
    val isSystem: Boolean,
    val showOnDesktopDefault: Boolean = true,
    val accentHex: Long,
    val version: String = "1.0.0",
)

@Immutable
data class WindowState(
    val instanceId: String,
    val appId: AppId,
    val title: String,
    val isMinimized: Boolean = false,
    val isMaximized: Boolean = false,
    val xDp: Float = 40f,
    val yDp: Float = 36f,
    val widthDp: Float = 660f,
    val heightDp: Float = 440f,
    val zIndex: Int = 1,
    val targetFileId: Long? = null,
    val targetPath: String? = null,
    val targetUrl: String? = null,
)

@Immutable
data class BrowserTab(
    val id: String,
    val title: String,
    val url: String,
    val backStack: List<String> = emptyList(),
    val forwardStack: List<String> = emptyList(),
)

@Immutable
data class TerminalLine(
    val id: Long,
    val text: String,
    val kind: Kind = Kind.OUTPUT,
) {
    enum class Kind { COMMAND, OUTPUT, ERROR, SUCCESS, INFO }
}

@Immutable
data class NotificationItem(
    val id: Long,
    val title: String,
    val message: String,
    val timestamp: String,
    val appTag: String = "Hệ thống",
)

@Immutable
data class WallpaperOption(
    val id: String,
    val label: String,
    val subtitle: String,
)

@Immutable
data class SimulatedRepo(
    val owner: String,
    val name: String,
    val language: String,
    val stars: Int,
    val description: String,
    val files: List<Pair<String, String>>,
)

@Immutable
data class DownloadableStarter(
    val fileName: String,
    val mimeType: String,
    val description: String,
    val content: String,
)

enum class RoomControlMode {
    TOUCH, KEYBOARD
}

enum class RoomInteractable(val promptTitle: String, val promptHint: String, val canGrab: Boolean = true) {
    PC_WORKSTATION("Màn hình DevOS Hybrid", "Mở hệ điều hành", canGrab = true),
    PC_TOWER("Thùng máy PC", "Bật / tắt nguồn & cầm di chuyển", canGrab = true),
    KEYBOARD("Bàn phím cơ 75%", "Cầm, xoay tự do 3D hoặc ném", canGrab = true),
    MOUSE("Chuột không dây", "Cầm, xoay tự do 3D hoặc ném", canGrab = true),
    PHONE("Điện thoại Android", "Cất vào balo hoặc mở điện thoại", canGrab = true),
    WIFI_ROUTER("Bộ phát Wi-Fi 6E", "Bật / tắt (cài mật khẩu trên điện thoại)", canGrab = true),
    POWER_STRIP("Ổ điện thông minh", "Bật / tắt nguồn tổng cho bàn PC", canGrab = true),
    OFFICE_CHAIR("Ghế công thái học", "Ngồi xuống hoặc xoay / di chuyển", canGrab = true),
    AC_REMOTE("Điều khiển điều hòa", "Chỉnh nhiệt độ, chế độ, gió", canGrab = true),
    AC_UNIT("Máy lạnh treo tường", "Mở điều khiển điều hòa", canGrab = false),
    LIGHT_SWITCH("Công tắc đèn phòng", "Bật / tắt đèn trần", canGrab = false),
    WALL_POSTER("Tranh treo tường", "Bấm để chọn ảnh trực tiếp từ Tệp", canGrab = false),
}

@Immutable
data class MovablePropState(
    val id: RoomInteractable,
    val x: Float,
    val y: Float,
    val z: Float,
    // Full unit quaternion orientation (zero gimbal lock; preserved when dropped/thrown!)
    val qx: Float = 0f,
    val qy: Float = 0f,
    val qz: Float = 0f,
    val qw: Float = 1f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val vz: Float = 0f,
    // World-space angular velocity (rad/s)
    val wx: Float = 0f,
    val wy: Float = 0f,
    val wz: Float = 0f,
    val holdDist: Float = 0.92f,
    val isHeld: Boolean = false,
    val halfW: Float = 0.14f,
    val halfD: Float = 0.14f,
    val height: Float = 0.25f,
    val hitRadius: Float = 0.30f,
    val focusHeight: Float = 0.15f,
    val mass: Float = 1.0f,
    val canGrab: Boolean = true,
) {
    fun quat(): Quat = Quat(qx, qy, qz, qw).normalized()
}

object RoomPropDefaults {
    const val DESK_TOP_Y = 0.75f

    fun initialProps(): Map<RoomInteractable, MovablePropState> = mapOf(
        RoomInteractable.PC_WORKSTATION to MovablePropState(
            id = RoomInteractable.PC_WORKSTATION,
            x = -0.10f, y = DESK_TOP_Y, z = -2.14f,
            holdDist = 1.08f, halfW = 0.56f, halfD = 0.14f, height = 0.74f,
            hitRadius = 0.62f, focusHeight = 0.42f, mass = 2.6f,
        ),
        RoomInteractable.PC_TOWER to MovablePropState(
            id = RoomInteractable.PC_TOWER,
            x = 0.78f, y = DESK_TOP_Y, z = -2.02f,
            holdDist = 1.12f, halfW = 0.15f, halfD = 0.28f, height = 0.56f,
            hitRadius = 0.36f, focusHeight = 0.28f, mass = 3.2f,
        ),
        RoomInteractable.KEYBOARD to MovablePropState(
            id = RoomInteractable.KEYBOARD,
            x = -0.18f, y = DESK_TOP_Y + 0.006f, z = -1.835f,
            holdDist = 0.72f, halfW = 0.25f, halfD = 0.105f, height = 0.036f,
            hitRadius = 0.25f, focusHeight = 0.03f, mass = 0.9f,
        ),
        RoomInteractable.MOUSE to MovablePropState(
            id = RoomInteractable.MOUSE,
            x = 0.28f, y = DESK_TOP_Y + 0.006f, z = -1.82f,
            holdDist = 0.62f, halfW = 0.042f, halfD = 0.068f, height = 0.044f,
            hitRadius = 0.16f, focusHeight = 0.03f, mass = 0.35f,
        ),
        RoomInteractable.PHONE to MovablePropState(
            id = RoomInteractable.PHONE,
            x = 0.44f, y = DESK_TOP_Y + 0.006f, z = -1.80f,
            holdDist = 0.50f, halfW = 0.042f, halfD = 0.084f, height = 0.014f,
            hitRadius = 0.15f, focusHeight = 0.02f, mass = 0.20f,
        ),
        RoomInteractable.WIFI_ROUTER to MovablePropState(
            id = RoomInteractable.WIFI_ROUTER,
            x = -1.06f, y = DESK_TOP_Y, z = -2.14f,
            holdDist = 0.76f, halfW = 0.12f, halfD = 0.085f, height = 0.18f,
            hitRadius = 0.24f, focusHeight = 0.07f, mass = 0.65f,
        ),
        RoomInteractable.POWER_STRIP to MovablePropState(
            id = RoomInteractable.POWER_STRIP,
            x = 0.90f, y = 0.0f, z = -2.36f,
            holdDist = 0.80f, halfW = 0.17f, halfD = 0.055f, height = 0.042f,
            hitRadius = 0.25f, focusHeight = 0.03f, mass = 0.55f,
        ),
        RoomInteractable.AC_REMOTE to MovablePropState(
            id = RoomInteractable.AC_REMOTE,
            x = -0.84f, y = DESK_TOP_Y, z = -1.80f,
            holdDist = 0.58f, halfW = 0.032f, halfD = 0.078f, height = 0.022f,
            hitRadius = 0.14f, focusHeight = 0.02f, mass = 0.22f,
        ),
        RoomInteractable.OFFICE_CHAIR to MovablePropState(
            id = RoomInteractable.OFFICE_CHAIR,
            x = -0.10f, y = 0.0f, z = -0.90f,
            holdDist = 1.28f, halfW = 0.30f, halfD = 0.30f, height = 1.16f,
            hitRadius = 0.44f, focusHeight = 0.62f, mass = 3.8f,
        ),
        RoomInteractable.AC_UNIT to MovablePropState(
            id = RoomInteractable.AC_UNIT,
            x = -0.10f, y = 2.28f, z = -2.56f,
            halfW = 0.52f, halfD = 0.14f, height = 0.29f,
            hitRadius = 0.58f, focusHeight = 0.14f, mass = 12f, canGrab = false,
        ),
        RoomInteractable.LIGHT_SWITCH to MovablePropState(
            id = RoomInteractable.LIGHT_SWITCH,
            x = 1.62f, y = 1.28f, z = -2.67f,
            halfW = 0.06f, halfD = 0.03f, height = 0.10f,
            hitRadius = 0.18f, focusHeight = 0.05f, mass = 0.5f, canGrab = false,
        ),
        RoomInteractable.WALL_POSTER to MovablePropState(
            id = RoomInteractable.WALL_POSTER,
            x = 2.33f, y = 1.15f, z = -2.68f,
            halfW = 0.38f, halfD = 0.03f, height = 0.88f,
            hitRadius = 0.52f, focusHeight = 0.44f, mass = 2f, canGrab = false,
        ),
    )
}

@Immutable
data class RoomPlayerState(
    val x: Float = 0.0f,
    val z: Float = 1.65f,
    val yaw: Float = 0f, // 0 = looking toward -Z (desk & PC)
    val pitch: Float = -0.04f,
    val isSeated: Boolean = false,
    val walkBobPhase: Float = 0f,
    val focusedObject: RoomInteractable? = null,
    val roomMessage: String? = null,
)

enum class ScreenMode {
    ROOM,
    ENTERING_PC,
    PC_OS,
    EXITING_PC,
}

@Immutable
data class SystemTelemetry(
    val cpuPercent: Int = 18,
    val ramPercent: Int = 42,
    val diskPercent: Int = 14,
    val netMbps: Float = 12.4f,
    val cpuHistory: List<Float> = List(24) { 0.16f },
    val ramHistory: List<Float> = List(24) { 0.42f },
    val netHistory: List<Float> = List(24) { 0.12f },
    val wifiSignalPercent: Int = 95,
    val wifiBars: Int = 4,
    val wifiDbm: Int = -36,
    val wifiDistanceMeters: Float = 1.2f,
    val wifiSsid: String = "DevRoom-5G",
)
