package com.example.ui.room

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Blinds
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ElectricalServices
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.AcMode
import com.example.model.AcState
import com.example.model.DeskFinish
import com.example.model.DeskMatTheme
import com.example.model.FanRgbMode
import com.example.model.FloorFinish
import com.example.model.LedStripMode
import com.example.model.LightMood
import com.example.model.PosterFrameStyle
import com.example.model.RoomCustomConfig
import com.example.model.RoomWallTheme
import com.example.model.WifiRouterConfig
import com.example.model.WifiSignalInfo
import com.example.ui.theme.FluentEmerald
import com.example.ui.theme.FluentRose
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class PhoneApp {
    HOME, ROUTER, SMART_HOME, BROWSER, FILES, NOTES, CALC, DEVICE_INFO
}

private data class LiveBatteryStats(
    val percent: Int,
    val isCharging: Boolean,
    val tempC: Float,
    val voltageMv: Int,
)

private fun readLiveBattery(context: Context): LiveBatteryStats {
    val intent = runCatching {
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }.getOrNull()
    if (intent == null) return LiveBatteryStats(100, false, 30.0f, 4100)
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
    val tempC = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 300) / 10f
    val voltMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 4100)
    return LiveBatteryStats(pct, charging, tempC, voltMv)
}

private fun launchSafeIntent(context: Context, intent: Intent, onError: (String) -> Unit) {
    runCatching {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }.onFailure {
        onError("Thiết bị này không hỗ trợ mở ứng dụng hệ thống tương ứng.")
    }
}

/**
 * Modern Pixel / Material You flagship Android overlay with real BatteryManager, Build info,
 * live WebView browser, real Android system Intents, Wi-Fi Router Setup, Smart Home & direct SAF pickers.
 */
@Composable
fun AndroidPhoneScreen(
    initialApp: PhoneApp = PhoneApp.HOME,
    roomConfig: RoomCustomConfig,
    acState: AcState,
    wifiRouterConfig: WifiRouterConfig,
    wifiSignal: WifiSignalInfo,
    wifiOn: Boolean,
    phoneWallpaper: ImageBitmap?,
    onToggleWifiAtRouter: () -> Unit,
    onSaveWifiSetup: (ssid: String, password: String, securityEnabled: Boolean) -> Unit,
    onUpdateRoomConfig: ((RoomCustomConfig) -> RoomCustomConfig) -> Unit,
    onToggleRoomLights: () -> Unit,
    onTogglePowerStrip: () -> Unit,
    onUpdateAcState: ((AcState) -> AcState) -> Unit,
    onPickPosterFromFiles: () -> Unit,
    onPickWallpaperFromFiles: () -> Unit,
    onSaveNotes: (String) -> Unit,
    onToast: (String) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    var currentApp by remember(initialApp) { mutableStateOf(initialApp) }
    var shadeOpen by remember { mutableStateOf(false) }
    var battery by remember { mutableStateOf(readLiveBattery(context)) }
    var clockText by remember { mutableStateOf(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())) }
    var dateText by remember { mutableStateOf(SimpleDateFormat("EEE, dd/MM", Locale("vi", "VN")).format(Date())) }

    LaunchedEffect(Unit) {
        while (true) {
            battery = readLiveBattery(context)
            val now = Date()
            clockText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
            dateText = SimpleDateFormat("EEE, dd/MM", Locale("vi", "VN")).format(now)
            delay(5000)
        }
    }

    BackHandler {
        when {
            shadeOpen -> shadeOpen = false
            currentApp != PhoneApp.HOME -> currentApp = PhoneApp.HOME
            else -> onClose()
        }
    }

    val effectiveWifiOn = wifiOn && roomConfig.powerStripOn

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8090E17))
            .clickable(enabled = true) { onClose() },
        contentAlignment = Alignment.Center,
    ) {
        // Side close hint pill
        Surface(
            color = Color(0xCC1E293B),
            shape = RoundedCornerShape(99.dp),
            border = BorderStroke(1.dp, Color(0x33FFFFFF)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .testTag("phone_close_button")
                .clip(RoundedCornerShape(99.dp))
                .clickable { onClose() },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Cất điện thoại", tint = Color.White, modifier = Modifier.size(16.dp))
                Text("Cất vào Balo", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Sleek titanium smartphone shell (adapts smoothly to landscape phone screens!)
        Box(
            modifier = Modifier
                .fillMaxHeight(0.95f)
                .widthIn(min = 290.dp, max = 390.dp)
                .fillMaxWidth(0.56f)
                .clickable(enabled = true) {} // absorb taps inside phone
                .background(Color(0xFF1F242D), RoundedCornerShape(34.dp))
                .border(2.5.dp, Color(0xFF525B6C), RoundedCornerShape(34.dp))
                .padding(6.dp),
        ) {
            // Inner OLED screen
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFF0F172A)),
            ) {
                // Wallpaper Layer
                if (phoneWallpaper != null) {
                    Image(
                        bitmap = phoneWallpaper,
                        contentDescription = "Hình nền điện thoại",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.25f)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFF0B2545), Color(0xFF1E3A5F), Color(0xFF334155))
                                )
                            )
                    )
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    // Authentic Android Status Bar with punch-hole camera
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .clickable { shadeOpen = !shadeOpen }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = clockText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                        // Center punch-hole selfie camera
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(Color.Black, CircleShape)
                                .border(1.dp, Color(0xFF1F2937), CircleShape),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Wifi,
                                contentDescription = "Wi-Fi",
                                tint = if (effectiveWifiOn && wifiSignal.inRange) Color.White else Color.White.copy(alpha = 0.4f),
                                modifier = Modifier.size(12.dp),
                            )
                            Icon(
                                imageVector = Icons.Rounded.SignalCellularAlt,
                                contentDescription = "Sóng",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp),
                            )
                            Icon(
                                imageVector = if (battery.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                                contentDescription = "Pin",
                                tint = if (battery.isCharging) Color(0xFF4ADE80) else Color.White,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "${battery.percent}%",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                            )
                        }
                    }

                    // Active App Content
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (currentApp) {
                            PhoneApp.HOME -> PhoneHomeContent(
                                clockText = clockText,
                                dateText = dateText,
                                wifiOn = effectiveWifiOn,
                                wifiSsid = wifiRouterConfig.ssid,
                                acState = acState,
                                lightsOn = roomConfig.lightsOn,
                                battery = battery,
                                onOpenApp = { currentApp = it },
                                onOpenSystemSettings = { launchSafeIntent(context, Intent(Settings.ACTION_SETTINGS), onToast) },
                                onOpenDialer = { launchSafeIntent(context, Intent(Intent.ACTION_DIAL), onToast) },
                                onOpenCamera = { launchSafeIntent(context, Intent(MediaStore.ACTION_IMAGE_CAPTURE), onToast) },
                                onPickPoster = onPickPosterFromFiles,
                            )
                            PhoneApp.ROUTER -> PhoneRouterApp(
                                config = wifiRouterConfig,
                                signal = wifiSignal,
                                routerPowerOn = effectiveWifiOn,
                                masterPowerOn = roomConfig.powerStripOn,
                                onTogglePower = onToggleWifiAtRouter,
                                onSave = onSaveWifiSetup,
                                onBack = { currentApp = PhoneApp.HOME },
                            )
                            PhoneApp.SMART_HOME -> PhoneSmartHomeApp(
                                config = roomConfig,
                                acState = acState,
                                onUpdateConfig = onUpdateRoomConfig,
                                onToggleLights = onToggleRoomLights,
                                onTogglePowerStrip = onTogglePowerStrip,
                                onUpdateAc = onUpdateAcState,
                                onBack = { currentApp = PhoneApp.HOME },
                            )
                            PhoneApp.BROWSER -> PhoneBrowserApp(onBack = { currentApp = PhoneApp.HOME })
                            PhoneApp.FILES -> PhoneFilesApp(
                                hasPoster = roomConfig.customPosterPath.isNotBlank(),
                                hasWallpaper = roomConfig.phoneWallpaperPath.isNotBlank(),
                                onPickPoster = onPickPosterFromFiles,
                                onPickWallpaper = onPickWallpaperFromFiles,
                                onClearWallpaper = {
                                    onUpdateRoomConfig { it.copy(phoneWallpaperPath = "") }
                                    onToast("Đã khôi phục hình nền điện thoại mặc định")
                                },
                                onBack = { currentApp = PhoneApp.HOME },
                            )
                            PhoneApp.NOTES -> PhoneNotesApp(
                                initialText = roomConfig.phoneNotes,
                                onSave = {
                                    onSaveNotes(it)
                                    onToast("Đã lưu ghi chú")
                                },
                                onBack = { currentApp = PhoneApp.HOME },
                            )
                            PhoneApp.CALC -> PhoneCalcApp(onBack = { currentApp = PhoneApp.HOME })
                            PhoneApp.DEVICE_INFO -> PhoneDeviceInfoApp(
                                battery = battery,
                                onOpenRealSettings = { launchSafeIntent(context, Intent(Settings.ACTION_SETTINGS), onToast) },
                                onBack = { currentApp = PhoneApp.HOME },
                            )
                        }
                    }

                    // Gesture Navigation Bar (authentic Android pill)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(20.dp)
                            .clickable {
                                if (shadeOpen) shadeOpen = false
                                else if (currentApp != PhoneApp.HOME) currentApp = PhoneApp.HOME
                                else onClose()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(84.dp)
                                .height(4.dp)
                                .background(Color.White.copy(alpha = 0.85f), RoundedCornerShape(99.dp)),
                        )
                    }
                }

                // Material You Quick Settings Shade overlay
                AnimatedVisibility(
                    visible = shadeOpen,
                    enter = slideInVertically { -it } + fadeIn(),
                    exit = slideOutVertically { -it } + fadeOut(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xF5111827))
                            .padding(14.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("$clockText • $dateText", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                IconButton(onClick = { shadeOpen = false }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Đóng thanh nhanh", tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                QuickTile(
                                    icon = Icons.Rounded.Wifi,
                                    label = if (effectiveWifiOn) wifiRouterConfig.ssid else "Wi-Fi Tắt",
                                    active = effectiveWifiOn,
                                    modifier = Modifier.weight(1f),
                                    onClick = onToggleWifiAtRouter,
                                )
                                QuickTile(
                                    icon = Icons.Rounded.Lightbulb,
                                    label = if (roomConfig.lightsOn) "Đèn Bật" else "Đèn Tắt",
                                    active = roomConfig.lightsOn,
                                    modifier = Modifier.weight(1f),
                                    onClick = onToggleRoomLights,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                QuickTile(
                                    icon = Icons.Rounded.AcUnit,
                                    label = if (acState.powerOn) "AC ${acState.targetTempC}°C" else "AC Tắt",
                                    active = acState.powerOn,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onUpdateAcState { it.copy(powerOn = !it.powerOn) } },
                                )
                                QuickTile(
                                    icon = Icons.Rounded.ElectricalServices,
                                    label = if (roomConfig.powerStripOn) "Ổ điện Bật" else "Ổ điện Tắt",
                                    active = roomConfig.powerStripOn,
                                    modifier = Modifier.weight(1f),
                                    onClick = onTogglePowerStrip,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                QuickTile(
                                    icon = Icons.Rounded.Blinds,
                                    label = if (roomConfig.windowBlindsClosed) "Rèm Đóng" else "Rèm Mở",
                                    active = roomConfig.windowBlindsClosed,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onUpdateRoomConfig { it.copy(windowBlindsClosed = !it.windowBlindsClosed) } },
                                )
                                QuickTile(
                                    icon = Icons.Rounded.Settings,
                                    label = "Cài đặt ĐT",
                                    active = false,
                                    modifier = Modifier.weight(1f),
                                    onClick = { launchSafeIntent(context, Intent(Settings.ACTION_SETTINGS), onToast) },
                                )
                            }
                            Text(
                                text = "Thiết bị thật: ${Build.MANUFACTURER} ${Build.MODEL} • Android ${Build.VERSION.RELEASE} • Pin ${battery.percent}% (${String.format(Locale.US, "%.1f", battery.tempC)}°C)",
                                fontSize = 9.5.sp,
                                color = Color(0xFF94A3B8),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        color = if (active) Color(0xFF7DD3FC) else Color(0xFF1F2937),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = label, tint = if (active) Color(0xFF0F172A) else Color.White, modifier = Modifier.size(17.dp))
            Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = if (active) Color(0xFF0F172A) else Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PhoneHomeContent(
    clockText: String,
    dateText: String,
    wifiOn: Boolean,
    wifiSsid: String,
    acState: AcState,
    lightsOn: Boolean,
    battery: LiveBatteryStats,
    onOpenApp: (PhoneApp) -> Unit,
    onOpenSystemSettings: () -> Unit,
    onOpenDialer: () -> Unit,
    onOpenCamera: () -> Unit,
    onPickPoster: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Material You "At a Glance" header
        Column(modifier = Modifier.padding(top = 4.dp)) {
            Text(dateText.replaceFirstChar { it.uppercase() }, color = Color.White.copy(alpha = 0.9f), fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
            Text(clockText, color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp)
            Text(
                text = "Wi-Fi: ${if (wifiOn) wifiSsid else "Tắt"} • Phòng: ${if (lightsOn) "Sáng" else "Tối"} • AC: ${if (acState.powerOn) "${acState.targetTempC}°C" else "Tắt"}",
                color = Color(0xFFCBD5E1),
                fontSize = 9.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // App icon grid (Pixel circular Material You icons)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                PhoneAppIcon(Icons.Rounded.Router, "Router Wi-Fi", Color(0xFF0284C7), "phone_app_router") { onOpenApp(PhoneApp.ROUTER) }
                PhoneAppIcon(Icons.Rounded.Home, "Smart Home", Color(0xFF059669), "phone_app_home") { onOpenApp(PhoneApp.SMART_HOME) }
                PhoneAppIcon(Icons.Rounded.FolderOpen, "Đổi Tranh", Color(0xFFD97706), "phone_app_poster") { onPickPoster() }
                PhoneAppIcon(Icons.Rounded.Wallpaper, "Tệp & Nền", Color(0xFF7C3AED), "phone_app_files") { onOpenApp(PhoneApp.FILES) }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                PhoneAppIcon(Icons.AutoMirrored.Rounded.StickyNote2, "Ghi chú", Color(0xFFEAB308), "phone_app_notes") { onOpenApp(PhoneApp.NOTES) }
                PhoneAppIcon(Icons.Rounded.Calculate, "Máy tính", Color(0xFF475569), "phone_app_calc") { onOpenApp(PhoneApp.CALC) }
                PhoneAppIcon(Icons.Rounded.Info, "Android thật", Color(0xFF0D9488), "phone_app_device") { onOpenApp(PhoneApp.DEVICE_INFO) }
                PhoneAppIcon(Icons.Rounded.Settings, "Cài đặt ĐT", Color(0xFF334155), "phone_app_sys_settings") { onOpenSystemSettings() }
            }
        }

        // Search pill + Dock
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                color = Color(0xDD1F2937),
                shape = RoundedCornerShape(99.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .clickable { onOpenApp(PhoneApp.BROWSER) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "Tìm kiếm", tint = Color(0xFF93C5FD), modifier = Modifier.size(16.dp))
                    Text("Tìm kiếm web (Chrome thật)...", color = Color(0xFFCBD5E1), fontSize = 10.sp)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                PhoneDockIcon(Icons.Rounded.Call, "Gọi điện", Color(0xFF16A34A), onOpenDialer)
                PhoneDockIcon(Icons.Rounded.Public, "Chrome", Color(0xFF2563EB)) { onOpenApp(PhoneApp.BROWSER) }
                PhoneDockIcon(Icons.Rounded.Router, "Wi-Fi", Color(0xFF0284C7)) { onOpenApp(PhoneApp.ROUTER) }
                PhoneDockIcon(Icons.Rounded.CameraAlt, "Camera", Color(0xFFDC2626), onOpenCamera)
            }
        }
    }
}

@Composable
private fun PhoneAppIcon(
    icon: ImageVector,
    label: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(60.dp)
            .testTag(tag)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(tint, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(2.dp))
        Text(label, fontSize = 8.5.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

@Composable
private fun PhoneDockIcon(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(tint)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun PhoneAppHeader(title: String, onBack: () -> Unit, trailing: @Composable (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0F172A))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Quay lại", tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        trailing?.invoke()
    }
}

/**
 * Wi-Fi 6E Router Setup — MOVED directly onto the smartphone as requested!
 */
@Composable
private fun PhoneRouterApp(
    config: WifiRouterConfig,
    signal: WifiSignalInfo,
    routerPowerOn: Boolean,
    masterPowerOn: Boolean,
    onTogglePower: () -> Unit,
    onSave: (ssid: String, password: String, securityEnabled: Boolean) -> Unit,
    onBack: () -> Unit,
) {
    var ssid by remember(config.ssid) { mutableStateOf(config.ssid) }
    var password by remember(config.password) { mutableStateOf(config.password) }
    var securityOn by remember(config.securityEnabled) { mutableStateOf(config.securityEnabled) }
    var showPassword by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC)),
    ) {
        PhoneAppHeader("Quản trị Wi-Fi 6E", onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!masterPowerOn) {
                Surface(color = Color(0xFFFEE2E2), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Ổ điện dưới bàn đang TẮT! Hãy bật ổ điện để cấp nguồn cho Router.",
                        fontSize = 10.sp,
                        color = Color(0xFF991B1B),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SignalBarsIndicator(bars = if (routerPowerOn) signal.bars else 0)
                        Column {
                            Text(
                                text = if (routerPowerOn) "BẬT • ${signal.percent}% (${signal.dbm} dBm)" else "Router đã tắt",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (routerPowerOn) FluentEmerald else FluentRose,
                            )
                            Text(
                                text = "Cách PC ${String.format(Locale.US, "%.2f", signal.distanceMeters)} m • ${signal.label}",
                                fontSize = 9.sp,
                                color = Color(0xFF64748B),
                                fontFamily = JetBrainsMono,
                            )
                        }
                    }
                    Switch(checked = routerPowerOn, onCheckedChange = { onTogglePower() })
                }
            }

            OutlinedTextField(
                value = ssid,
                onValueChange = { ssid = it; statusMsg = null },
                label = { Text("Tên Wi-Fi (SSID)", fontSize = 10.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("phone_wifi_ssid_input"),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it; statusMsg = null },
                label = { Text("Mật khẩu", fontSize = 10.sp) },
                singleLine = true,
                enabled = securityOn,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, "Hiện mật khẩu", modifier = Modifier.size(16.dp))
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("phone_wifi_password_input"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(if (securityOn) Icons.Rounded.Lock else Icons.Rounded.LockOpen, null, tint = Color(0xFF475569), modifier = Modifier.size(14.dp))
                    Text(if (securityOn) "Bảo mật WPA3" else "Mạng mở", fontSize = 10.5.sp, color = Color(0xFF334155))
                }
                Switch(checked = securityOn, onCheckedChange = { securityOn = it })
            }
            if (statusMsg != null) {
                Text(statusMsg.orEmpty(), fontSize = 10.sp, color = FluentRose, fontWeight = FontWeight.Medium)
            }
            Button(
                onClick = {
                    val clean = ssid.trim()
                    if (clean.length < 2) { statusMsg = "Tên Wi-Fi tối thiểu 2 ký tự."; return@Button }
                    if (securityOn && password.length < 4) { statusMsg = "Mật khẩu WPA3 tối thiểu 4 ký tự."; return@Button }
                    onSave(clean, password, securityOn)
                    onBack()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                modifier = Modifier.fillMaxWidth().testTag("phone_wifi_save_button"),
            ) {
                Icon(Icons.Rounded.Wifi, null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text("Áp dụng cho Router", fontSize = 11.5.sp)
            }
        }
    }
}

@Composable
private fun PhoneSmartHomeApp(
    config: RoomCustomConfig,
    acState: AcState,
    onUpdateConfig: ((RoomCustomConfig) -> RoomCustomConfig) -> Unit,
    onToggleLights: () -> Unit,
    onTogglePowerStrip: () -> Unit,
    onUpdateAc: ((AcState) -> AcState) -> Unit,
    onBack: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF8FAFC))) {
        PhoneAppHeader("Smart Home Studio", onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Core toggles
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniSwitchCard(Icons.Rounded.Lightbulb, "Đèn trần", config.lightsOn, Modifier.weight(1f), onToggleLights)
                MiniSwitchCard(Icons.Rounded.ElectricalServices, "Ổ điện tổng", config.powerStripOn, Modifier.weight(1f), onTogglePowerStrip)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniSwitchCard(Icons.Rounded.Blinds, "Rèm cửa sổ", config.windowBlindsClosed, Modifier.weight(1f)) {
                    onUpdateConfig { it.copy(windowBlindsClosed = !it.windowBlindsClosed) }
                }
                MiniSwitchCard(Icons.Rounded.AcUnit, if (acState.powerOn) "AC ${acState.targetTempC}°C" else "AC Tắt", acState.powerOn, Modifier.weight(1f)) {
                    onUpdateAc { it.copy(powerOn = !it.powerOn) }
                }
            }

            if (config.lightsOn) {
                Text("Độ sáng đèn: ${(config.lightBrightness * 100).toInt()}%", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF334155))
                Slider(
                    value = config.lightBrightness,
                    onValueChange = { b -> onUpdateConfig { it.copy(lightBrightness = b) } },
                    valueRange = 0.25f..1.0f,
                    colors = SliderDefaults.colors(thumbColor = Color(0xFF0284C7), activeTrackColor = Color(0xFFF59E0B)),
                )
            }

            // AC quick row
            Surface(color = Color.White, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, Color(0xFFE2E8F0)), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = { onUpdateAc { it.copy(powerOn = true, targetTempC = (it.targetTempC - 1).coerceIn(16, 30)) } }) {
                        Icon(Icons.Rounded.Remove, "Giảm nhiệt", modifier = Modifier.size(16.dp))
                    }
                    Text("${acState.targetTempC}°C • ${acState.mode.label}", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0369A1))
                    IconButton(onClick = { onUpdateAc { it.copy(powerOn = true, targetTempC = (it.targetTempC + 1).coerceIn(16, 30)) } }) {
                        Icon(Icons.Rounded.Add, "Tăng nhiệt", modifier = Modifier.size(16.dp))
                    }
                }
            }

            PhoneChipRow("Tông ánh sáng", LightMood.entries, config.lightMood, { it.label }) { m -> onUpdateConfig { it.copy(lightMood = m) } }
            PhoneChipRow("LED gầm bàn", LedStripMode.entries, config.ledStripMode, { it.label }) { m -> onUpdateConfig { it.copy(ledStripMode = m) } }
            PhoneChipRow("RGB quạt PC", FanRgbMode.entries, config.fanRgbMode, { it.label }) { m -> onUpdateConfig { it.copy(fanRgbMode = m) } }
            PhoneChipRow("Lót chuột", DeskMatTheme.entries, config.deskMatTheme, { it.label }) { m -> onUpdateConfig { it.copy(deskMatTheme = m) } }
            PhoneChipRow("Khung tranh", PosterFrameStyle.entries, config.posterFrameStyle, { it.label }) { m -> onUpdateConfig { it.copy(posterFrameStyle = m) } }
            PhoneChipRow("Màu tường", RoomWallTheme.entries, config.wallTheme, { it.label }) { m -> onUpdateConfig { it.copy(wallTheme = m) } }
            PhoneChipRow("Mặt bàn", DeskFinish.entries, config.deskFinish, { it.label }) { m -> onUpdateConfig { it.copy(deskFinish = m) } }
            PhoneChipRow("Sàn nhà", FloorFinish.entries, config.floorFinish, { it.label }) { m -> onUpdateConfig { it.copy(floorFinish = m) } }
        }
    }
}

@Composable
private fun MiniSwitchCard(icon: ImageVector, label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        color = if (on) Color(0xFF0F172A) else Color.White,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (on) Color(0xFF0F172A) else Color(0xFFCBD5E1)),
        modifier = modifier.height(44.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, label, tint = if (on) Color(0xFF38BDF8) else Color(0xFF64748B), modifier = Modifier.size(16.dp))
            Text(label, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = if (on) Color.White else Color(0xFF1E293B), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun <T> PhoneChipRow(
    title: String,
    items: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF475569))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            items.forEach { item ->
                val isSel = item == selected
                Surface(
                    color = if (isSel) Color(0xFF0284C7) else Color.White,
                    shape = RoundedCornerShape(99.dp),
                    border = BorderStroke(1.dp, if (isSel) Color(0xFF0284C7) else Color(0xFFCBD5E1)),
                    modifier = Modifier.clip(RoundedCornerShape(99.dp)).clickable { onSelect(item) },
                ) {
                    Text(labelOf(item), fontSize = 9.sp, color = if (isSel) Color.White else Color(0xFF1E293B), modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PhoneBrowserApp(onBack: () -> Unit) {
    var urlInput by remember { mutableStateOf("https://www.google.com") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        PhoneAppHeader("Chrome", onBack) {
            Row {
                IconButton(onClick = { webViewRef?.goBack() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Trước", tint = Color.White, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = { webViewRef?.reload() }) {
                    Icon(Icons.Rounded.Refresh, "Tải lại", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().background(Color(0xFFF1F5F9)).padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = {
                val clean = urlInput.trim().let { if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it" }
                webViewRef?.loadUrl(clean)
            }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Đi", modifier = Modifier.size(18.dp))
            }
        }
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (!url.isNullOrBlank()) urlInput = url
                        }
                    }
                    webChromeClient = WebChromeClient()
                    loadUrl(urlInput)
                    webViewRef = this
                }
            },
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )
    }
}

@Composable
private fun PhoneFilesApp(
    hasPoster: Boolean,
    hasWallpaper: Boolean,
    onPickPoster: () -> Unit,
    onPickWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
    onBack: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF8FAFC))) {
        PhoneAppHeader("Tệp & Hình ảnh", onBack)
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Image, null, tint = Color(0xFFD97706), modifier = Modifier.size(18.dp))
                        Text("Tranh treo tường 3D", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF0F172A))
                    }
                    Text(if (hasPoster) "Đã gắn ảnh từ thư mục Tệp." else "Đang dùng tranh mặc định.", fontSize = 10.sp, color = Color(0xFF64748B))
                    Button(
                        onClick = onPickPoster,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Mở Tệp chọn ảnh tranh", fontSize = 11.sp)
                    }
                }
            }

            Surface(
                color = Color.White,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Wallpaper, null, tint = Color(0xFF7C3AED), modifier = Modifier.size(18.dp))
                        Text("Hình nền điện thoại", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF0F172A))
                    }
                    Button(
                        onClick = onPickWallpaper,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Mở Tệp chọn hình nền", fontSize = 11.sp)
                    }
                    if (hasWallpaper) {
                        Text(
                            "Khôi phục hình nền mặc định",
                            fontSize = 10.sp,
                            color = Color(0xFFEF4444),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { onClearWallpaper() }.padding(top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneNotesApp(initialText: String, onSave: (String) -> Unit, onBack: () -> Unit) {
    var text by remember(initialText) { mutableStateOf(initialText) }
    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFFFFBEB))) {
        PhoneAppHeader("Ghi chú", onBack) {
            Text(
                "Lưu",
                color = Color(0xFF38BDF8),
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier.clickable { onSave(text) }.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text("Viết ghi chú...") },
            modifier = Modifier.weight(1f).fillMaxWidth().padding(10.dp),
        )
    }
}

@Composable
private fun PhoneCalcApp(onBack: () -> Unit) {
    var display by remember { mutableStateOf("0") }
    var firstVal by remember { mutableStateOf<Double?>(null) }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var fresh by remember { mutableStateOf(true) }

    fun pressDigit(d: String) {
        display = if (fresh || display == "0") d else display + d
        fresh = false
    }

    fun applyOp(op: String) {
        val cur = display.toDoubleOrNull() ?: 0.0
        if (firstVal != null && pendingOp != null && !fresh) {
            val res = when (pendingOp) {
                "+" -> firstVal!! + cur
                "-" -> firstVal!! - cur
                "×" -> firstVal!! * cur
                "÷" -> if (cur != 0.0) firstVal!! / cur else Double.NaN
                else -> cur
            }
            display = if (res.isNaN()) "Lỗi" else if (res % 1.0 == 0.0) res.toLong().toString() else String.format(Locale.US, "%.4f", res).trimEnd('0').trimEnd('.')
            firstVal = if (res.isNaN()) null else res
        } else {
            firstVal = cur
        }
        pendingOp = op
        fresh = true
    }

    val rows = listOf(
        listOf("C", "⌫", "÷", "×"),
        listOf("7", "8", "9", "-"),
        listOf("4", "5", "6", "+"),
        listOf("1", "2", "3", "="),
    )

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0F172A))) {
        PhoneAppHeader("Máy tính", onBack)
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), contentAlignment = Alignment.CenterEnd) {
            Text(display, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Light, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(modifier = Modifier.weight(1f).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { key ->
                        val isOp = key in listOf("÷", "×", "-", "+", "=")
                        Surface(
                            color = if (key == "=") Color(0xFF0284C7) else if (isOp) Color(0xFF1E3A5F) else Color(0xFF1F2937),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(14.dp)).clickable {
                                when (key) {
                                    "C" -> { display = "0"; firstVal = null; pendingOp = null; fresh = true }
                                    "⌫" -> display = if (display.length <= 1) "0" else display.dropLast(1)
                                    "+", "-", "×", "÷" -> applyOp(key)
                                    "=" -> { applyOp("="); pendingOp = null; fresh = true }
                                    else -> pressDigit(key)
                                }
                            },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(key, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneDeviceInfoApp(battery: LiveBatteryStats, onOpenRealSettings: () -> Unit, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF8FAFC))) {
        PhoneAppHeader("Thông tin Android thật", onBack)
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            InfoRow("Thiết bị", "${Build.MANUFACTURER} ${Build.MODEL}")
            InfoRow("Phiên bản Android", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            InfoRow("Mã bản dựng", Build.DISPLAY.take(28))
            InfoRow("Pin thực tế", "${battery.percent}% • ${if (battery.isCharging) "Đang sạc" else "Không sạc"}")
            InfoRow("Nhiệt độ & Áp pin", "${String.format(Locale.US, "%.1f", battery.tempC)}°C • ${battery.voltageMv} mV")
            HorizontalDivider(color = Color(0xFFE2E8F0))
            Text(
                text = "Lưu ý trung thực: Không thể chạy nhân hệ điều hành Android thứ hai độc lập bên trong sandbox ứng dụng. Điện thoại này kết hợp giao diện Pixel Android cùng dữ liệu phần cứng, WebView và các ứng dụng hệ thống thật của máy.",
                fontSize = 9.5.sp,
                color = Color(0xFF475569),
            )
            Button(
                onClick = onOpenRealSettings,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F172A)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Settings, null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text("Mở Cài đặt Android thật", fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Surface(color = Color.White, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, Color(0xFFE2E8F0)), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text(label, fontSize = 9.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
            Text(value, fontSize = 11.sp, color = Color(0xFF0F172A), fontWeight = FontWeight.SemiBold, fontFamily = JetBrainsMono)
        }
    }
}
