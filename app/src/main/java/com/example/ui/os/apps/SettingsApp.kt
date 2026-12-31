package com.example.ui.os.apps

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.OsSeedData
import com.example.data.OsSettingsEntity
import com.example.model.AppId
import com.example.model.WifiRouterConfig
import com.example.model.WifiSignalInfo
import com.example.ui.os.OsAppIconBadge
import com.example.ui.os.WallpaperThumbnail
import com.example.ui.room.SignalBarsIndicator
import com.example.ui.theme.FluentAmber
import com.example.ui.theme.FluentBlue
import com.example.ui.theme.FluentCyan
import com.example.ui.theme.FluentEmerald
import com.example.ui.theme.FluentIndigo
import com.example.ui.theme.FluentRose
import com.example.ui.theme.FluentViolet
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalOsPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class WinSettingsPage(
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val badgeColor: Color,
    val keywords: String,
) {
    SYSTEM("Hệ thống", "Màn hình, âm thanh, lưu trữ & khôi phục", Icons.Rounded.Computer, Color(0xFF3B82F6), "system display brightness sound storage reset about"),
    NETWORK("Mạng & Wi-Fi", "Kết nối, IPv4 & trạng thái Router vật lý", Icons.Rounded.Wifi, Color(0xFF10B981), "wifi network internet router ip dns bluetooth"),
    PERSONALIZATION("Giao diện", "Hình nền, chủ đề tối/sáng & màu nhấn", Icons.Rounded.Brush, Color(0xFF8B5CF6), "theme wallpaper dark light accent personalization"),
    APPS("Ứng dụng", "Quản lý phần mềm đã cài đặt", Icons.Rounded.Apps, Color(0xFFF59E0B), "apps uninstall programs store"),
    ACCOUNTS("Tài khoản", "Hồ sơ cục bộ & bảo mật khóa máy", Icons.Rounded.Person, Color(0xFF06B6D4), "account user profile lock password"),
    TIME("Thời gian & Ngôn ngữ", "Đồng hồ thời gian thực & vùng", Icons.Rounded.Schedule, Color(0xFF6366F1), "time date clock language region"),
    UPDATE("Cập nhật hệ thống", "DevOS 11 Pro 26H2 & bản vá", Icons.Rounded.SystemUpdate, Color(0xFFEC4899), "update version build patch"),
}

@Composable
fun SettingsApp(
    settings: OsSettingsEntity,
    fileCount: Int,
    installedIds: Set<String>,
    wifiRouterConfig: WifiRouterConfig = WifiRouterConfig(),
    wifiSignal: WifiSignalInfo = WifiSignalInfo(1.2f, 95, 4, -36, 180f, true, "Rất mạnh"),
    onConnectPcWifi: (ssid: String, password: String) -> String? = { _, _ -> null },
    onDisconnectPcWifi: () -> Unit = {},
    onUpdateSettings: ((OsSettingsEntity) -> OsSettingsEntity) -> Unit,
    onUninstallApp: (AppId) -> Unit,
    onLockPc: () -> Unit,
    onResetData: () -> Unit,
) {
    val palette = LocalOsPalette.current
    var activePage by remember { mutableStateOf(WinSettingsPage.SYSTEM) }
    var searchQuery by remember { mutableStateOf("") }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showWifiConnectDialog by remember { mutableStateOf(false) }
    var wifiSsidInput by remember(wifiRouterConfig.ssid) { mutableStateOf(wifiRouterConfig.ssid) }
    var wifiPassInput by remember { mutableStateOf("") }
    var wifiErrorMsg by remember { mutableStateOf<String?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf("Đã cập nhật • DevOS 11 Pro 26H2 (Build 26200.412)") }
    var liveClock by remember { mutableStateOf(SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(activePage) {
        if (activePage == WinSettingsPage.TIME) {
            while (true) {
                liveClock = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                delay(1000)
            }
        }
    }

    val visiblePages = remember(searchQuery) {
        if (searchQuery.isBlank()) WinSettingsPage.entries
        else WinSettingsPage.entries.filter {
            it.label.contains(searchQuery, true) || it.subtitle.contains(searchQuery, true) || it.keywords.contains(searchQuery, true)
        }.ifEmpty { WinSettingsPage.entries }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(palette.windowBg)) {
        val showSidebar = maxWidth >= 480.dp

        Row(modifier = Modifier.fillMaxSize()) {
            // macOS / Win11 Hybrid Glass Sidebar
            if (showSidebar) {
                Column(
                    modifier = Modifier
                        .width(196.dp)
                        .fillMaxHeight()
                        .background(palette.windowSidebar)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    // User Profile Header Card
                    Surface(
                        color = palette.surfaceElevated.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.7.dp, palette.border),
                        modifier = Modifier.fillMaxWidth().clickable { activePage = WinSettingsPage.ACCOUNTS },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier.size(32.dp).background(palette.accent, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(settings.username.take(1).uppercase(), color = Color(0xFF041421), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Column {
                                Text(settings.username, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Local Admin • PC", fontSize = 9.sp, color = palette.textMuted)
                            }
                        }
                    }

                    // Search bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .height(30.dp)
                            .background(palette.surfaceSubtle, RoundedCornerShape(8.dp))
                            .border(0.8.dp, palette.border, RoundedCornerShape(8.dp))
                            .padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Search, null, tint = palette.textMuted, modifier = Modifier.size(14.dp))
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 10.5.sp, color = palette.textPrimary),
                            cursorBrush = SolidColor(palette.accent),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (searchQuery.isEmpty()) Text("Tìm cài đặt...", fontSize = 10.sp, color = palette.textMuted)
                                inner()
                            },
                        )
                    }

                    visiblePages.forEach { page ->
                        val selected = page == activePage
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) palette.accentSoft else Color.Transparent)
                                .clickable { activePage = page }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .background(page.badgeColor, RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(page.icon, page.label, tint = Color.White, modifier = Modifier.size(13.dp))
                            }
                            Text(
                                text = page.label,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) palette.textPrimary else palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Box(modifier = Modifier.width(0.8.dp).fillMaxHeight().background(palette.border))
            }

            // Right Detail Pane
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                if (!showSidebar) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.windowSidebar)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        WinSettingsPage.entries.forEach { page ->
                            val selected = page == activePage
                            Surface(
                                color = if (selected) palette.accentSoft else Color.Transparent,
                                shape = RoundedCornerShape(7.dp),
                                modifier = Modifier.clickable { activePage = page },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(modifier = Modifier.size(16.dp).background(page.badgeColor, RoundedCornerShape(4.dp)), contentAlignment = Alignment.Center) {
                                        Icon(page.icon, null, tint = Color.White, modifier = Modifier.size(10.dp))
                                    }
                                    Text(page.label, fontSize = 10.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, color = palette.textPrimary)
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Page title + subtitle
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(activePage.label, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        Text(activePage.subtitle, fontSize = 10.5.sp, color = palette.textMuted)
                    }

                    Spacer(Modifier.height(2.dp))

                    when (activePage) {
                        WinSettingsPage.SYSTEM -> {
                            // Rich Device Spec Hero Banner
                            Surface(
                                color = palette.surfaceElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.8.dp, palette.border),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.size(54.dp).background(palette.accentSoft, RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.Computer, null, tint = palette.accent, modifier = Modifier.size(28.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("DEVROOM-WORKSTATION", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                        Text("AMD Ryzen 9 9900X • 32 GB DDR5 RGB • RTX 5080", fontSize = 10.sp, color = palette.textSecondary)
                                        Text("DevOS 11 Pro • Build 26200.412", fontFamily = JetBrainsMono, fontSize = 9.sp, color = palette.accent)
                                    }
                                }
                            }

                            SectionLabel("Hiển thị & Âm thanh")
                            GroupedCard {
                                InsetRow(
                                    icon = Icons.Rounded.DisplaySettings,
                                    iconBg = Color(0xFF0EA5E9),
                                    title = "Độ sáng màn hình",
                                    subtitle = "${settings.brightness}%",
                                ) {
                                    Slider(
                                        value = settings.brightness.toFloat(),
                                        onValueChange = { v -> onUpdateSettings { it.copy(brightness = v.toInt()) } },
                                        valueRange = 30f..100f,
                                        colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
                                        modifier = Modifier.width(120.dp).height(24.dp),
                                    )
                                }
                                HorizontalDivider(color = palette.border)
                                InsetRow(
                                    icon = Icons.Rounded.NightlightRound,
                                    iconBg = Color(0xFFF59E0B),
                                    title = "Ánh sáng ban đêm (Night Light)",
                                    subtitle = "Giảm ánh sáng xanh giúp làm việc ban đêm dễ chịu hơn",
                                ) {
                                    Switch(checked = settings.isNightLight, onCheckedChange = { c -> onUpdateSettings { it.copy(isNightLight = c) } })
                                }
                                HorizontalDivider(color = palette.border)
                                InsetRow(
                                    icon = Icons.Rounded.VolumeUp,
                                    iconBg = Color(0xFF10B981),
                                    title = "Âm lượng đầu ra",
                                    subtitle = "${settings.volume}% • Studio Speakers",
                                ) {
                                    Slider(
                                        value = settings.volume.toFloat(),
                                        onValueChange = { v -> onUpdateSettings { it.copy(volume = v.toInt()) } },
                                        valueRange = 0f..100f,
                                        colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
                                        modifier = Modifier.width(120.dp).height(24.dp),
                                    )
                                }
                            }

                            SectionLabel("Bộ nhớ & Hệ thống")
                            GroupedCard {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            BadgeIcon(Icons.Rounded.Storage, Color(0xFF6366F1))
                                            Text("Local Disk (C:) • NVMe SSD", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                        }
                                        Text("192 GB / 1 TB", fontFamily = JetBrainsMono, fontSize = 10.sp, color = palette.textMuted)
                                    }
                                    LinearProgressIndicator(
                                        progress = { 0.19f },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                        color = palette.accent,
                                        trackColor = palette.border,
                                    )
                                    Text("$fileCount tệp người dùng đang lưu trong ổ đĩa ảo cục bộ", fontSize = 9.5.sp, color = palette.textMuted)
                                }
                                HorizontalDivider(color = palette.border)
                                InsetRow(
                                    icon = Icons.Rounded.RestartAlt,
                                    iconBg = Color(0xFFEF4444),
                                    title = "Khôi phục cài đặt gốc",
                                    subtitle = "Đặt lại ứng dụng, dấu trang và tùy chọn về mặc định",
                                ) {
                                    OutlinedButton(onClick = { showResetConfirm = true }) {
                                        Text("Reset PC", fontSize = 10.5.sp, color = FluentRose)
                                    }
                                }
                            }
                        }

                        WinSettingsPage.NETWORK -> {
                            val isOnline = settings.wifiEnabled && wifiRouterConfig.connectedToRouter && wifiSignal.inRange
                            val distStr = String.format(Locale.US, "%.2f", wifiSignal.distanceMeters)
                            SectionLabel("Kết nối Wi-Fi (tín hiệu theo khoảng cách 3D)")
                            GroupedCard {
                                InsetRow(
                                    icon = if (isOnline) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                                    iconBg = if (isOnline) Color(0xFF10B981) else Color(0xFFEF4444),
                                    title = when {
                                        !settings.wifiEnabled -> "Router trong phòng đang tắt"
                                        isOnline -> "Đã kết nối • ${wifiRouterConfig.ssid}"
                                        !wifiRouterConfig.connectedToRouter -> "Chưa kết nối • Tìm thấy '${wifiRouterConfig.ssid}'"
                                        else -> "Ngoài vùng phủ sóng (${distStr} m)"
                                    },
                                    subtitle = if (settings.wifiEnabled) {
                                        "Khoảng cách tới PC: $distStr m • ${wifiSignal.percent}% (${wifiSignal.dbm} dBm) • ${wifiSignal.label}"
                                    } else {
                                        "Hãy rời PC và bật nút nguồn Bộ phát Wi-Fi trong phòng 3D"
                                    },
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        SignalBarsIndicator(
                                            bars = if (settings.wifiEnabled) wifiSignal.bars else 0,
                                            activeColor = if (isOnline) FluentEmerald else Color(0xFF38BDF8),
                                            inactiveColor = palette.borderStrong,
                                        )
                                        Surface(
                                            color = (if (isOnline) FluentEmerald else FluentRose).copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(99.dp),
                                        ) {
                                            Text(
                                                text = if (isOnline) "ONLINE" else "OFFLINE",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isOnline) FluentEmerald else FluentRose,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = palette.border)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Rounded.Router, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                        Text(
                                            if (wifiRouterConfig.securityEnabled) "Mạng bảo mật WPA3 — cần nhập đúng tên & mật khẩu đã setup trên Router."
                                            else "Mạng mở không mật khẩu — bấm Kết nối để vào mạng.",
                                            fontSize = 9.8.sp,
                                            color = palette.textSecondary,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    if (isOnline) {
                                        OutlinedButton(onClick = onDisconnectPcWifi) {
                                            Text("Ngắt kết nối", fontSize = 10.sp, color = FluentRose)
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                wifiSsidInput = wifiRouterConfig.ssid
                                                wifiPassInput = ""
                                                wifiErrorMsg = null
                                                showWifiConnectDialog = true
                                            },
                                        ) {
                                            Text("Kết nối", fontSize = 10.sp)
                                        }
                                    }
                                }
                            }

                            SectionLabel("Bluetooth & Thông số")
                            GroupedCard {
                                InsetRow(
                                    icon = Icons.Rounded.Bluetooth,
                                    iconBg = Color(0xFF3B82F6),
                                    title = "Bluetooth 5.4",
                                    subtitle = if (settings.bluetoothEnabled) "Sẵn sàng kết nối phụ kiện không dây" else "Đang tắt",
                                ) {
                                    Switch(checked = settings.bluetoothEnabled, onCheckedChange = { c -> onUpdateSettings { it.copy(bluetoothEnabled = c) } })
                                }
                                HorizontalDivider(color = palette.border)
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("Chi tiết card mạng", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                    Text(
                                        text = if (isOnline) {
                                            "SSID: ${wifiRouterConfig.ssid} (Wi-Fi 6E)\nKhoảng cách thực: $distStr m • RSSI: ${wifiSignal.dbm} dBm (${wifiSignal.percent}%)\nIPv4: 192.168.1.42/24 • Gateway: 192.168.1.1\nTốc độ liên kết: ${String.format(Locale.US, "%.0f", wifiSignal.speedMbps)} Mbps"
                                        } else {
                                            "Adapter chưa kết nối Internet (Router ${if (settings.wifiEnabled) "đang phát" else "đang tắt"})."
                                        },
                                        fontFamily = JetBrainsMono,
                                        fontSize = 9.5.sp,
                                        color = palette.textSecondary,
                                        lineHeight = 15.sp,
                                    )
                                }
                            }
                        }

                        WinSettingsPage.PERSONALIZATION -> {
                            SectionLabel("Hình nền Desktop")
                            GroupedCard {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    // Big live wallpaper preview
                                    WallpaperThumbnail(
                                        wallpaperId = settings.wallpaperId,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(92.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, palette.borderStrong, RoundedCornerShape(10.dp)),
                                    )
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OsSeedData.wallpapers.forEach { wp ->
                                            val selected = wp.id == settings.wallpaperId
                                            Column(
                                                modifier = Modifier.weight(1f).clickable { onUpdateSettings { it.copy(wallpaperId = wp.id) } },
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                WallpaperThumbnail(
                                                    wallpaperId = wp.id,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(42.dp)
                                                        .clip(RoundedCornerShape(7.dp))
                                                        .border(if (selected) 2.2.dp else 1.dp, if (selected) palette.accent else palette.border, RoundedCornerShape(7.dp)),
                                                )
                                                Text(wp.label, fontSize = 9.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, color = if (selected) palette.accent else palette.textMuted, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }

                            SectionLabel("Màu sắc & Chủ đề")
                            GroupedCard {
                                InsetRow(
                                    icon = Icons.Rounded.Brush,
                                    iconBg = Color(0xFF8B5CF6),
                                    title = "Chế độ giao diện tối (Dark Mode)",
                                    subtitle = if (settings.isDarkTheme) "Đang dùng giao diện tối" else "Đang dùng giao diện sáng",
                                ) {
                                    Switch(checked = settings.isDarkTheme, onCheckedChange = { c -> onUpdateSettings { it.copy(isDarkTheme = c) } })
                                }
                                HorizontalDivider(color = palette.border)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Màu nhấn hệ thống (Accent)", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(
                                            "sky" to FluentBlue, "emerald" to FluentEmerald, "violet" to FluentViolet,
                                            "indigo" to FluentIndigo, "amber" to FluentAmber, "rose" to FluentRose,
                                        ).forEach { (id, col) ->
                                            val selected = settings.accentId == id
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(col)
                                                    .border(if (selected) 2.5.dp else 0.dp, if (selected) Color.White else Color.Transparent, CircleShape)
                                                    .clickable { onUpdateSettings { it.copy(accentId = id) } },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        WinSettingsPage.APPS -> {
                            val installed = OsSeedData.allApps.filter { it.appId.key in installedIds }
                            SectionLabel("${installed.size} ứng dụng đã cài đặt")
                            GroupedCard {
                                installed.forEachIndexed { idx, spec ->
                                    if (idx > 0) HorizontalDivider(color = palette.border)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        OsAppIconBadge(spec.appId, size = 28.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(spec.title, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                                            Text("${spec.category} • v${spec.version} • ${spec.sizeMb} MB", fontSize = 9.sp, color = palette.textMuted)
                                        }
                                        if (!spec.isSystem) {
                                            TextButton(onClick = { onUninstallApp(spec.appId) }) {
                                                Text("Gỡ cài đặt", fontSize = 10.sp, color = FluentRose)
                                            }
                                        } else {
                                            Surface(color = palette.surfaceSubtle, shape = RoundedCornerShape(6.dp)) {
                                                Text("Hệ thống", fontSize = 9.sp, color = palette.textMuted, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        WinSettingsPage.ACCOUNTS -> {
                            SectionLabel("Hồ sơ người dùng")
                            GroupedCard {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = settings.username,
                                        onValueChange = { name -> onUpdateSettings { it.copy(username = name) } },
                                        label = { Text("Tên hiển thị", fontSize = 10.5.sp) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                HorizontalDivider(color = palette.border)
                                InsetRow(
                                    icon = Icons.Rounded.Lock,
                                    iconBg = Color(0xFF06B6D4),
                                    title = "Khóa màn hình",
                                    subtitle = "Khóa phiên DevOS 11 Pro hiện tại",
                                ) {
                                    OutlinedButton(onClick = onLockPc) { Text("Khóa máy", fontSize = 10.5.sp) }
                                }
                            }
                        }

                        WinSettingsPage.TIME -> {
                            val nowDate = remember { SimpleDateFormat("EEEE, dd/MM/yyyy", Locale("vi", "VN")).format(Date()) }
                            SectionLabel("Đồng hồ hệ thống")
                            GroupedCard {
                                InsetRow(
                                    icon = Icons.Rounded.Schedule,
                                    iconBg = Color(0xFF6366F1),
                                    title = liveClock,
                                    subtitle = "$nowDate • (UTC+07:00) Bangkok, Hanoi, Jakarta",
                                ) {}
                                HorizontalDivider(color = palette.border)
                                InsetRow(
                                    icon = Icons.Rounded.Language,
                                    iconBg = Color(0xFF0EA5E9),
                                    title = "Ngôn ngữ hiển thị",
                                    subtitle = "Tiếng Việt (Việt Nam) • Bàn phím US / Telex",
                                ) {}
                            }
                        }

                        WinSettingsPage.UPDATE -> {
                            SectionLabel("Trạng thái cập nhật")
                            GroupedCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                                        if (checkingUpdate) {
                                            CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.4.dp, color = palette.accent)
                                        } else {
                                            Icon(Icons.Rounded.CheckCircle, null, tint = FluentEmerald, modifier = Modifier.size(28.dp))
                                        }
                                        Column {
                                            Text(
                                                if (checkingUpdate) "Đang kiểm tra cập nhật..." else "Bạn đang dùng phiên bản mới nhất",
                                                fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary,
                                            )
                                            Text(updateResult, fontSize = 9.5.sp, color = palette.textMuted)
                                        }
                                    }
                                    Button(onClick = {
                                        if (checkingUpdate) return@Button
                                        checkingUpdate = true
                                        scope.launch {
                                            delay(1200)
                                            checkingUpdate = false
                                            val stamp = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                                            updateResult = "Kiểm tra lần cuối: $stamp • DevOS 11 Pro 26H2"
                                        }
                                    }) { Text("Kiểm tra", fontSize = 10.5.sp) }
                                }
                            }
                            GroupedCard {
                                InsetRow(Icons.Rounded.Info, Color(0xFF64748B), "Thông tin bản dựng", "DevOS 11 Pro • 26H2 • Kernel DevPy 3.12") {}
                            }
                        }
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Khôi phục cài đặt gốc?") },
            text = { Text("Toàn bộ tùy chọn hệ thống và ứng dụng cài thêm sẽ trở về trạng thái ban đầu.") },
            confirmButton = {
                TextButton(onClick = { onResetData(); showResetConfirm = false }) { Text("Reset PC", color = FluentRose) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Hủy") }
            },
        )
    }

    if (showWifiConnectDialog) {
        AlertDialog(
            onDismissRequest = { showWifiConnectDialog = false },
            containerColor = palette.windowBg,
            title = { Text("Kết nối mạng Wi-Fi", color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Nhập tên Wi-Fi (SSID) và mật khẩu bạn đã thiết lập trên bộ phát Wi-Fi trong phòng 3D.",
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                    )
                    OutlinedTextField(
                        value = wifiSsidInput,
                        onValueChange = { wifiSsidInput = it; wifiErrorMsg = null },
                        label = { Text("Tên Wi-Fi (SSID)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (wifiRouterConfig.securityEnabled) {
                        OutlinedTextField(
                            value = wifiPassInput,
                            onValueChange = { wifiPassInput = it; wifiErrorMsg = null },
                            label = { Text("Mật khẩu Wi-Fi", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (wifiErrorMsg != null) {
                        Text(wifiErrorMsg.orEmpty(), color = FluentRose, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val err = onConnectPcWifi(wifiSsidInput, wifiPassInput)
                        if (err == null) showWifiConnectDialog = false else wifiErrorMsg = err
                    }
                ) { Text("Kết nối") }
            },
            dismissButton = {
                TextButton(onClick = { showWifiConnectDialog = false }) { Text("Hủy") }
            },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    val palette = LocalOsPalette.current
    Text(
        text = text.uppercase(),
        fontSize = 9.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
        color = palette.textMuted,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
    )
}

@Composable
private fun GroupedCard(content: @Composable () -> Unit) {
    val palette = LocalOsPalette.current
    Surface(
        color = palette.surfaceElevated,
        shape = RoundedCornerShape(11.dp),
        border = BorderStroke(0.8.dp, palette.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column { content() }
    }
}

@Composable
private fun BadgeIcon(icon: ImageVector, bg: Color) {
    Box(modifier = Modifier.size(26.dp).background(bg, RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun InsetRow(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    trailing: @Composable (() -> Unit)? = null,
) {
    val palette = LocalOsPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BadgeIcon(icon, iconBg)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
            Text(subtitle, fontSize = 9.5.sp, color = palette.textMuted)
        }
        if (trailing != null) trailing()
        else Icon(Icons.Rounded.ChevronRight, null, tint = palette.textMuted, modifier = Modifier.size(16.dp))
    }
}
