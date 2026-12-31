package com.example.model

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Unit quaternion for gimbal-lock-free 3D object orientation.
 * Objects preserve their exact impact orientation when dropped or thrown.
 */
@Immutable
data class Quat(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val w: Float = 1f,
) {
    fun normalized(): Quat {
        val len = sqrt(x * x + y * y + z * z + w * w)
        return if (len < 1e-6f) IDENTITY else Quat(x / len, y / len, z / len, w / len)
    }

    operator fun times(o: Quat): Quat = Quat(
        x = w * o.x + x * o.w + y * o.z - z * o.y,
        y = w * o.y - x * o.z + y * o.w + z * o.x,
        z = w * o.z + x * o.y - y * o.x + z * o.w,
        w = w * o.w - x * o.x - y * o.y - z * o.z,
    )

    fun rotate(vx: Float, vy: Float, vz: Float): Triple<Float, Float, Float> {
        val qx = x; val qy = y; val qz = z; val qw = w
        val ix = qw * vx + qy * vz - qz * vy
        val iy = qw * vy + qz * vx - qx * vz
        val iz = qw * vz + qx * vy - qy * vx
        val iw = -qx * vx - qy * vy - qz * vz
        return Triple(
            ix * qw + iw * -qx + iy * -qz - iz * -qy,
            iy * qw + iw * -qy + iz * -qx - ix * -qz,
            iz * qw + iw * -qz + ix * -qy - iy * -qx,
        )
    }

    fun integrateAngularVelocity(wx: Float, wy: Float, wz: Float, dt: Float): Quat {
        val mag = sqrt(wx * wx + wy * wy + wz * wz)
        if (mag < 1e-5f) return this
        val halfAngle = mag * dt * 0.5f
        val s = sin(halfAngle) / mag
        val dq = Quat(wx * s, wy * s, wz * s, cos(halfAngle))
        return (dq * this).normalized()
    }

    companion object {
        val IDENTITY = Quat(0f, 0f, 0f, 1f)

        fun fromAxisAngle(ax: Float, ay: Float, az: Float, angleRad: Float): Quat {
            val len = sqrt(ax * ax + ay * ay + az * az)
            if (len < 1e-6f) return IDENTITY
            val half = angleRad * 0.5f
            val s = sin(half) / len
            return Quat(ax * s, ay * s, az * s, cos(half)).normalized()
        }

        fun fromYawPitchRoll(yaw: Float, pitch: Float, roll: Float = 0f): Quat {
            val qy = fromAxisAngle(0f, 1f, 0f, yaw)
            val qx = fromAxisAngle(1f, 0f, 0f, pitch)
            val qz = fromAxisAngle(0f, 0f, 1f, roll)
            return (qy * qx * qz).normalized()
        }
    }
}

enum class RoomWallTheme(val label: String, val backHex: Long, val sideHex: Long, val ceilingHex: Long, val swatchHex: Long) {
    STUDIO_WHITE("Trắng Studio", 0xFFEAECEF, 0xFFDCE0E6, 0xFFF5F7FA, 0xFFF1F5F9),
    WARM_BEIGE("Be Ấm", 0xFFE9E0D3, 0xFFD9CEBD, 0xFFF5EFE6, 0xFFE5D5C0),
    SAGE_MIST("Xanh Xô Thơm", 0xFFDCE6DF, 0xFFCCD9D0, 0xFFEDF2EE, 0xFFA8C5B2),
    SLATE_DARK("Xám Tối", 0xFF282E38, 0xFF20252E, 0xFF313844, 0xFF334155),
}

enum class DeskFinish(val label: String, val topHex: Long, val edgeHex: Long, val legHex: Long, val swatchHex: Long) {
    LIGHT_OAK("Gỗ Sồi Sáng", 0xFFD8BA96, 0xFFAA8A64, 0xFF1F2329, 0xFFD4B48C),
    WALNUT("Gỗ Óc Chó", 0xFF6B4832, 0xFF472E1E, 0xFF17191E, 0xFF6B4832),
    MATTE_BLACK("Đen Nhám", 0xFF25282E, 0xFF16181C, 0xFF111317, 0xFF27272A),
    MARBLE_WHITE("Đá Trắng", 0xFFF2F4F7, 0xFFCFD4DC, 0xFF242830, 0xFFE5E7EB),
}

enum class FloorFinish(val label: String, val baseHex: Long, val seamHex: Long, val swatchHex: Long) {
    MICRO_CEMENT("Xi Măng Mịn", 0xFFCBCFD5, 0xFFBAC0C8, 0xFFC5CAD0),
    WARM_PARQUET("Sàn Gỗ Ấm", 0xFFB89674, 0xFF937352, 0xFFB89674),
    DARK_SLATE("Đá Xám Đậm", 0xFF2B3038, 0xFF1E2228, 0xFF374151),
}

enum class LedStripMode(val label: String, val hex: Long) {
    OFF("Tắt", 0x00000000),
    CYAN("Xanh Cyan", 0xFF38BDF8),
    PURPLE("Tím Neon", 0xFFA855F7),
    WARM_GOLD("Vàng Ấm", 0xFFFBBF24),
    RGB_CYCLE("RGB 7 màu", 0xFFEC4899),
}

enum class LightMood(val label: String, val tintHex: Long, val overlayAlpha: Float) {
    NEUTRAL("Trung tính", 0xFFFFFFFF, 0.0f),
    WARM("Vàng ấm", 0xFFFFE4B5, 0.09f),
    COOL("Trắng lạnh", 0xFFDCEEFF, 0.07f),
    CYBER("Tím Cyber", 0xFFC084FC, 0.11f),
}

enum class DeskMatTheme(val label: String, val topHex: Long, val borderHex: Long) {
    CHARCOAL("Xám Than", 0xFF20242B, 0xFF475569),
    FOREST("Xanh Rêu", 0xFF1F362D, 0xFF4D7C68),
    NAVY("Xanh Navy", 0xFF1D2940, 0xFF4F6C9E),
    SAND("Cát Ấm", 0xFFC8BCA8, 0xFF9C8E78),
}

enum class PosterFrameStyle(val label: String, val hex: Long) {
    MATTE_BLACK("Đen nhám", 0xFF181B20),
    WALNUT_WOOD("Gỗ óc chó", 0xFF6B4832),
    GALLERY_WHITE("Trắng tối giản", 0xFFF1F5F9),
    BRUSHED_GOLD("Vàng đồng", 0xFFB08D57),
}

enum class FanRgbMode(val label: String) {
    RAINBOW("Cầu vồng"),
    CYAN("Xanh băng"),
    PURPLE("Tím neon"),
    WHITE("Trắng studio"),
}

@Immutable
data class RoomCustomConfig(
    val lightsOn: Boolean = true,
    val lightBrightness: Float = 1.0f,
    val lightMood: LightMood = LightMood.NEUTRAL,
    val wallTheme: RoomWallTheme = RoomWallTheme.STUDIO_WHITE,
    val deskFinish: DeskFinish = DeskFinish.LIGHT_OAK,
    val floorFinish: FloorFinish = FloorFinish.WARM_PARQUET,
    val ledStripMode: LedStripMode = LedStripMode.CYAN,
    val deskMatTheme: DeskMatTheme = DeskMatTheme.CHARCOAL,
    val posterFrameStyle: PosterFrameStyle = PosterFrameStyle.MATTE_BLACK,
    val fanRgbMode: FanRgbMode = FanRgbMode.RAINBOW,
    val windowBlindsClosed: Boolean = false,
    val powerStripOn: Boolean = true,
    val customPosterPath: String = "",
    val phoneWallpaperPath: String = "",
    val phoneNotes: String = "Ghi chú nhanh\n• Bật ổ điện dưới gầm bàn trước khi mở PC\n• Đổi tên & mật khẩu Wi-Fi ngay trong app Router trên điện thoại",
    val inventoryItems: Set<String> = emptySet(),
)

enum class AcMode(val label: String) {
    COOL("Làm lạnh"),
    AUTO("Tự động"),
    DRY("Hút ẩm"),
    FAN("Quạt gió"),
}

@Immutable
data class AcState(
    val powerOn: Boolean = false,
    val targetTempC: Int = 24,
    val mode: AcMode = AcMode.COOL,
    val fanSpeed: Int = 2, // 1..3
    val swingOn: Boolean = true,
)

@Immutable
data class WifiRouterConfig(
    val ssid: String = "DevRoom-5G",
    val password: String = "12345678",
    val securityEnabled: Boolean = true,
    val connectedToRouter: Boolean = true,
    val connectedSsid: String = "DevRoom-5G",
    val savedPasswordInput: String = "12345678",
)

@Immutable
data class WifiSignalInfo(
    val distanceMeters: Float,
    val percent: Int,
    val bars: Int, // 0..4
    val dbm: Int,
    val speedMbps: Float,
    val inRange: Boolean,
    val label: String,
)

fun computeWifiSignal(
    routerX: Float,
    routerY: Float,
    routerZ: Float,
    pcX: Float,
    pcY: Float,
    pcZ: Float,
    routerPowerOn: Boolean,
    isConnected: Boolean,
): WifiSignalInfo {
    val dx = routerX - pcX
    val dy = routerY - pcY
    val dz = routerZ - pcZ
    val dist = sqrt(dx * dx + dy * dy + dz * dz)
    if (!routerPowerOn) {
        return WifiSignalInfo(dist, 0, 0, -100, 0f, false, "Router đã tắt")
    }
    if (!isConnected) {
        val rawPct = (100f - ((dist - 0.8f).coerceAtLeast(0f) / 6.2f) * 90f).toInt().coerceIn(5, 100)
        return WifiSignalInfo(dist, rawPct, barsForPercent(rawPct), -34 - ((100 - rawPct) * 0.56f).toInt(), 0f, rawPct > 8, "Chưa kết nối")
    }
    val pct = when {
        dist <= 1.6f -> (100 - (dist * 4f).toInt()).coerceIn(92, 100)
        dist <= 3.2f -> (92 - ((dist - 1.6f) / 1.6f * 26f).toInt()).coerceIn(66, 92)
        dist <= 5.0f -> (66 - ((dist - 3.2f) / 1.8f * 32f).toInt()).coerceIn(34, 66)
        dist <= 6.8f -> (34 - ((dist - 5.0f) / 1.8f * 26f).toInt()).coerceIn(8, 34)
        else -> 0
    }
    val bars = barsForPercent(pct)
    val dbm = if (pct == 0) -100 else (-32 - ((100 - pct) * 0.60f).toInt())
    val speed = when (bars) {
        4 -> 185f + (pct - 80) * 3.5f
        3 -> 95f + (pct - 60) * 2.5f
        2 -> 28f + (pct - 30) * 1.4f
        1 -> 4.5f + pct * 0.35f
        else -> 0f
    }
    val lbl = when (bars) {
        4 -> "Rất mạnh"
        3 -> "Khá mạnh"
        2 -> "Trung bình"
        1 -> "Rất yếu"
        else -> "Ngoài vùng phủ"
    }
    return WifiSignalInfo(dist, pct, bars, dbm, speed, bars > 0, lbl)
}

private fun barsForPercent(pct: Int): Int = when {
    pct >= 78 -> 4
    pct >= 52 -> 3
    pct >= 28 -> 2
    pct >= 8 -> 1
    else -> 0
}

/**
 * Lightweight SharedPreferences JSON serializer so room customizations, router config,
 * AC state, player position, and exact rotated prop poses NEVER reset.
 */
object RoomPersistence {
    fun encodeRoomConfig(cfg: RoomCustomConfig): String = JSONObject().apply {
        put("lightsOn", cfg.lightsOn)
        put("lightBrightness", cfg.lightBrightness.toDouble())
        put("lightMood", cfg.lightMood.name)
        put("wallTheme", cfg.wallTheme.name)
        put("deskFinish", cfg.deskFinish.name)
        put("floorFinish", cfg.floorFinish.name)
        put("ledStripMode", cfg.ledStripMode.name)
        put("deskMatTheme", cfg.deskMatTheme.name)
        put("posterFrameStyle", cfg.posterFrameStyle.name)
        put("fanRgbMode", cfg.fanRgbMode.name)
        put("windowBlindsClosed", cfg.windowBlindsClosed)
        put("powerStripOn", cfg.powerStripOn)
        put("customPosterPath", cfg.customPosterPath)
        put("phoneWallpaperPath", cfg.phoneWallpaperPath)
        put("phoneNotes", cfg.phoneNotes)
        put("inventoryItems", JSONArray(cfg.inventoryItems.toList()))
    }.toString()

    fun decodeRoomConfig(raw: String?): RoomCustomConfig {
        if (raw.isNullOrBlank()) return RoomCustomConfig()
        return runCatching {
            val o = JSONObject(raw)
            val invArr = o.optJSONArray("inventoryItems")
            val invSet = buildSet {
                if (invArr != null) {
                    for (i in 0 until invArr.length()) {
                        add(invArr.optString(i))
                    }
                }
            }
            RoomCustomConfig(
                lightsOn = o.optBoolean("lightsOn", true),
                lightBrightness = o.optDouble("lightBrightness", 1.0).toFloat().coerceIn(0.2f, 1.0f),
                lightMood = LightMood.entries.find { it.name == o.optString("lightMood") } ?: LightMood.NEUTRAL,
                wallTheme = RoomWallTheme.entries.find { it.name == o.optString("wallTheme") } ?: RoomWallTheme.STUDIO_WHITE,
                deskFinish = DeskFinish.entries.find { it.name == o.optString("deskFinish") } ?: DeskFinish.LIGHT_OAK,
                floorFinish = FloorFinish.entries.find { it.name == o.optString("floorFinish") } ?: FloorFinish.WARM_PARQUET,
                ledStripMode = LedStripMode.entries.find { it.name == o.optString("ledStripMode") } ?: LedStripMode.CYAN,
                deskMatTheme = DeskMatTheme.entries.find { it.name == o.optString("deskMatTheme") } ?: DeskMatTheme.CHARCOAL,
                posterFrameStyle = PosterFrameStyle.entries.find { it.name == o.optString("posterFrameStyle") } ?: PosterFrameStyle.MATTE_BLACK,
                fanRgbMode = FanRgbMode.entries.find { it.name == o.optString("fanRgbMode") } ?: FanRgbMode.RAINBOW,
                windowBlindsClosed = o.optBoolean("windowBlindsClosed", false),
                powerStripOn = o.optBoolean("powerStripOn", true),
                customPosterPath = o.optString("customPosterPath", ""),
                phoneWallpaperPath = o.optString("phoneWallpaperPath", ""),
                phoneNotes = o.optString("phoneNotes", "Ghi chú nhanh\n• Bật ổ điện dưới gầm bàn trước khi mở PC\n• Đổi tên & mật khẩu Wi-Fi ngay trong app Router trên điện thoại"),
                inventoryItems = invSet,
            )
        }.getOrDefault(RoomCustomConfig())
    }

    fun encodeAcState(ac: AcState): String = JSONObject().apply {
        put("powerOn", ac.powerOn)
        put("targetTempC", ac.targetTempC)
        put("mode", ac.mode.name)
        put("fanSpeed", ac.fanSpeed)
        put("swingOn", ac.swingOn)
    }.toString()

    fun decodeAcState(raw: String?): AcState {
        if (raw.isNullOrBlank()) return AcState()
        return runCatching {
            val o = JSONObject(raw)
            AcState(
                powerOn = o.optBoolean("powerOn", false),
                targetTempC = o.optInt("targetTempC", 24).coerceIn(16, 30),
                mode = AcMode.entries.find { it.name == o.optString("mode") } ?: AcMode.COOL,
                fanSpeed = o.optInt("fanSpeed", 2).coerceIn(1, 3),
                swingOn = o.optBoolean("swingOn", true),
            )
        }.getOrDefault(AcState())
    }

    fun encodeWifiConfig(cfg: WifiRouterConfig): String = JSONObject().apply {
        put("ssid", cfg.ssid)
        put("password", cfg.password)
        put("securityEnabled", cfg.securityEnabled)
        put("connectedToRouter", cfg.connectedToRouter)
        put("connectedSsid", cfg.connectedSsid)
        put("savedPasswordInput", cfg.savedPasswordInput)
    }.toString()

    fun decodeWifiConfig(raw: String?): WifiRouterConfig {
        if (raw.isNullOrBlank()) return WifiRouterConfig()
        return runCatching {
            val o = JSONObject(raw)
            WifiRouterConfig(
                ssid = o.optString("ssid", "DevRoom-5G").ifBlank { "DevRoom-5G" },
                password = o.optString("password", "12345678"),
                securityEnabled = o.optBoolean("securityEnabled", true),
                connectedToRouter = o.optBoolean("connectedToRouter", true),
                connectedSsid = o.optString("connectedSsid", "DevRoom-5G"),
                savedPasswordInput = o.optString("savedPasswordInput", ""),
            )
        }.getOrDefault(WifiRouterConfig())
    }

    fun encodePlayer(p: RoomPlayerState): String = JSONObject().apply {
        put("x", p.x.toDouble())
        put("z", p.z.toDouble())
        put("yaw", p.yaw.toDouble())
        put("pitch", p.pitch.toDouble())
        put("isSeated", p.isSeated)
    }.toString()

    fun decodePlayer(raw: String?): RoomPlayerState {
        if (raw.isNullOrBlank()) return RoomPlayerState()
        return runCatching {
            val o = JSONObject(raw)
            RoomPlayerState(
                x = o.optDouble("x", 0.0).toFloat(),
                z = o.optDouble("z", 1.65).toFloat(),
                yaw = o.optDouble("yaw", 0.0).toFloat(),
                pitch = o.optDouble("pitch", -0.04).toFloat(),
                isSeated = o.optBoolean("isSeated", false),
            )
        }.getOrDefault(RoomPlayerState())
    }

    fun encodeProps(props: Map<RoomInteractable, MovablePropState>): String {
        val arr = JSONArray()
        props.values.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id.name)
                put("x", p.x.toDouble())
                put("y", p.y.toDouble())
                put("z", p.z.toDouble())
                put("qx", p.qx.toDouble())
                put("qy", p.qy.toDouble())
                put("qz", p.qz.toDouble())
                put("qw", p.qw.toDouble())
                put("holdDist", p.holdDist.toDouble())
            })
        }
        return arr.toString()
    }

    fun decodeProps(raw: String?): Map<RoomInteractable, MovablePropState> {
        val defaults = RoomPropDefaults.initialProps().toMutableMap()
        if (raw.isNullOrBlank()) return defaults
        return runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = RoomInteractable.entries.find { it.name == o.optString("id") } ?: continue
                val base = defaults[id] ?: continue
                val q = Quat(
                    x = o.optDouble("qx", 0.0).toFloat(),
                    y = o.optDouble("qy", 0.0).toFloat(),
                    z = o.optDouble("qz", 0.0).toFloat(),
                    w = o.optDouble("qw", 1.0).toFloat(),
                ).normalized()
                defaults[id] = base.copy(
                    x = o.optDouble("x", base.x.toDouble()).toFloat(),
                    y = o.optDouble("y", base.y.toDouble()).toFloat(),
                    z = o.optDouble("z", base.z.toDouble()).toFloat(),
                    qx = q.x, qy = q.y, qz = q.z, qw = q.w,
                    holdDist = o.optDouble("holdDist", base.holdDist.toDouble()).toFloat().coerceIn(0.45f, 2.2f),
                    isHeld = false,
                    vx = 0f, vy = 0f, vz = 0f,
                    wx = 0f, wy = 0f, wz = 0f,
                )
            }
            defaults
        }.getOrDefault(defaults)
    }

    fun absDiff(a: Float, b: Float): Float = abs(a - b)
}
