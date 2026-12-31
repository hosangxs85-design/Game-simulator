package com.example.model

import androidx.compose.runtime.Immutable
import org.json.JSONObject
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class VmSessionState(val label: String) {
    DISCONNECTED("Chưa kết nối"),
    CONNECTING("Đang kết nối"),
    BOOTING("Đang khởi động VM"),
    READY("Sẵn sàng (Stream thật)"),
    PAUSED_POWER_OFF("Mất nguồn PC trong phòng"),
    PAUSED_NO_WIFI("Router Wi-Fi đã tắt"),
    ERROR("Lỗi kết nối"),
}

enum class VmBridgeEventType(val wireName: String) {
    POWER_CHANGED("power.changed"),
    WIFI_CHANGED("network.wifi_changed"),
    THERMAL_STATE("hardware.thermal"),
    USB_ATTACHED("usb.attached"),
    USB_DETACHED("usb.detached"),
    VIEWPORT_RESIZED("viewport.resized"),
    LOCK_CHANGED("session.lock_changed"),
    CLIPBOARD_SYNC("clipboard.sync"),
}

@Immutable
data class VmPeripheral(
    val id: String,
    val label: String,
    val kind: String,
    val attached: Boolean,
)

@Immutable
data class VmGatewayConfig(
    val streamUrl: String = "",
    val controlApiUrl: String = "",
    val resizeMode: String = "remote",
    val allowClipboard: Boolean = true,
    val audioEnabled: Boolean = true,
)

@Immutable
data class VmBridgeEvent(
    val type: VmBridgeEventType,
    val payload: Map<String, Any>,
    val timestampMs: Long = System.currentTimeMillis(),
) {
    fun toJsonString(): String {
        val obj = JSONObject()
        obj.put("type", type.wireName)
        obj.put("timestamp", timestampMs)
        val data = JSONObject()
        payload.forEach { (k, v) -> data.put(k, v) }
        obj.put("payload", data)
        return obj.toString()
    }
}

@Immutable
data class VmBridgeLogEntry(
    val id: Long,
    val timeText: String,
    val direction: String, // "TX" or "RX" or "SYS"
    val eventName: String,
    val detail: String,
    val delivered: Boolean? = null,
)

@Immutable
data class VmRuntimeStatus(
    val sessionState: VmSessionState = VmSessionState.DISCONNECTED,
    val isConnectedRequested: Boolean = false,
    val isInteractionLocked: Boolean = false,
    val latencyMs: Int? = null,
    val lastHttpStatus: Int? = null,
    val remoteBanner: String? = null,
    val lastError: String? = null,
    val viewportWidthPx: Int = 0,
    val viewportHeightPx: Int = 0,
    val peripherals: List<VmPeripheral> = defaultVmPeripherals(),
    val bridgeLog: List<VmBridgeLogEntry> = emptyList(),
)

fun defaultVmPeripherals(): List<VmPeripheral> = listOf(
    VmPeripheral("usb_flash_64g", "USB Flash 64GB", "usb-storage", attached = false),
    VmPeripheral("mech_kbd", "Bàn phím cơ USB", "hid-keyboard", attached = true),
    VmPeripheral("wireless_mouse", "Chuột không dây", "hid-mouse", attached = true),
    VmPeripheral("serial_tty0", "Cổng Serial ttyUSB0", "serial", attached = false),
)

object VmUrlValidator {
    fun normalizeAndValidateHttpUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val parsed = runCatching { URI(trimmed) }.getOrNull() ?: return null
        val scheme = parsed.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme != "http" && scheme != "https") return null
        val host = parsed.host
        if (host.isNullOrBlank()) return null
        return trimmed
    }

    fun formatTimestamp(ms: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(ms))
}

/**
 * Explicit architecture boundary between real streamed Linux OS and in-game hardware simulation.
 */
object VmBoundaryContract {
    val realStreamItems = listOf(
        "Terminal Linux thật, package manager, compiler, Docker/CLI trên máy chủ VM",
        "Trình duyệt thật, mạng Internet thật, tệp tin thật lưu trên đĩa VM",
        "Khung hình video/audio qua WebRTC / noVNC / KasmVNC gửi thẳng chuột & phím",
        "Trạng thái nguồn/boot/lỗi thật qua REST Control API (nếu cấu hình)",
    )
    val inGameSimulatedItems = listOf(
        "Phòng 3D, bàn làm việc, thùng máy RGB, nút nguồn vật lý & router Wi-Fi",
        "Nhiệt độ/tải CPU mô phỏng và hành vi cúp điện/rút mạng truyền qua Bridge API",
        "Sự kiện cắm/rút USB Flash, bàn phím, chuột, serial ttyUSB0 gửi dạng JSON",
        "Ứng dụng thương mại có anti-cheat (ví dụ Roblox) không được hỗ trợ trên Linux VM/cloud",
    )
    const val REST_CONTRACT_SPEC = """GET  {controlApi}/status
  -> 200 {"state":"ready","vm":"ubuntu-24.04"}

POST {controlApi}/power/start | stop | restart
  -> 200 {"accepted":true}

POST {controlApi}/bridge/events
  Body: {"type":"power.changed|network.wifi_changed|usb.attached|usb.detached|hardware.thermal|viewport.resized|session.lock_changed|clipboard.sync","timestamp":1735450000000,"payload":{...}}"""
}
