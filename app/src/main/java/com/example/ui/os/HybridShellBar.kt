package com.example.ui.os

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppId
import com.example.model.SystemTelemetry
import com.example.model.WindowState
import com.example.ui.theme.FluentAmber
import com.example.ui.theme.FluentBlue
import com.example.ui.theme.FluentCyan
import com.example.ui.theme.FluentEmerald
import com.example.ui.theme.FluentIndigo
import com.example.ui.theme.FluentRose
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalOsPalette
import kotlinx.coroutines.launch

@Composable
internal fun WinMacTaskbar(
    isLandscape: Boolean,
    isWide: Boolean,
    pinnedApps: List<AppId>,
    windows: List<WindowState>,
    activeSpace: Int,
    wifiEnabled: Boolean,
    unreadCount: Int,
    clockTime: String,
    clockDate: String,
    isStartOpen: Boolean,
    isSearchOpen: Boolean,
    isWidgetsOpen: Boolean,
    isTrayOverflowOpen: Boolean,
    isQuickSettingsOpen: Boolean,
    isNotificationsOpen: Boolean,
    isMissionControlOpen: Boolean,
    onToggleWidgets: () -> Unit,
    onToggleMissionControl: () -> Unit,
    onToggleStart: () -> Unit,
    onToggleSearch: () -> Unit,
    onAppTap: (AppId) -> Unit,
    onToggleTrayOverflow: () -> Unit,
    onToggleQuickSettings: () -> Unit,
    onToggleNotifications: () -> Unit,
) {
    val palette = LocalOsPalette.current
    val barHeight = if (isLandscape) 36.dp else 42.dp
    val topWindowId = remember(windows) {
        windows.filter { !it.isMinimized }.maxByOrNull { it.zIndex }?.instanceId
    }

    Surface(
        color = palette.taskbarBg.copy(alpha = 0.86f),
        modifier = Modifier
            .fillMaxWidth()
            .height(barHeight)
            .testTag("winmac_taskbar"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Specular top highlight border (Acrylic glass edge)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(0.8.dp)
                    .background(Color.White.copy(alpha = if (palette.isDark) 0.22f else 0.72f))
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // LEFT: Widgets + Mission Control / Space badge (HyperDroid + macOS!)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    TaskbarIconBtn(
                        tag = "taskbar_widgets_btn",
                        active = isWidgetsOpen,
                        barHeight = barHeight,
                        onClick = onToggleWidgets,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(19.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF0078D4)))),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.ViewAgenda, "Widgets", tint = Color.White, modifier = Modifier.size(12.dp))
                        }
                    }

                    Row(
                        modifier = Modifier
                            .testTag("taskbar_mission_control_btn")
                            .height(barHeight - 8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isMissionControlOpen) palette.taskbarHighlight else Color.Transparent)
                            .clickable(onClick = onToggleMissionControl)
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Dashboard,
                            "Mission Control",
                            tint = if (isMissionControlOpen) palette.accent else palette.textSecondary,
                            modifier = Modifier.size(13.5.dp),
                        )
                        if (isLandscape || isWide) {
                            Text(
                                text = "$activeSpace",
                                fontFamily = JetBrainsMono,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary,
                            )
                        }
                    }
                }

                // CENTER: Win11 Start + Search/Spotlight Pill (with Weather!) + Bouncy Apps
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val scope = rememberCoroutineScope()
                    val startBounce = remember { Animatable(1f) }
                    Box(
                        modifier = Modifier
                            .testTag("taskbar_start_button")
                            .size(width = 34.dp, height = barHeight - 6.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isStartOpen) palette.taskbarHighlight else Color.Transparent)
                            .graphicsLayer {
                                scaleX = startBounce.value
                                scaleY = startBounce.value
                            }
                            .clickable {
                                scope.launch {
                                    startBounce.snapTo(0.84f)
                                    startBounce.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
                                }
                                onToggleStart()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        HybridWinLogo(size = if (isLandscape) 16.dp else 18.dp)
                    }

                    // HyperDroid-style Search Pill with Sun Weather Icon (compact on portrait!)
                    if (isLandscape || isWide) {
                        Row(
                            modifier = Modifier
                                .testTag("taskbar_search_button")
                                .width(if (isWide) 172.dp else 132.dp)
                                .height(barHeight - 10.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(
                                    if (palette.isDark) Color(0xFF282D3A).copy(alpha = 0.9f)
                                    else Color.White.copy(alpha = 0.92f)
                                )
                                .border(
                                    0.8.dp,
                                    if (isSearchOpen) palette.accent else palette.borderStrong.copy(alpha = 0.6f),
                                    RoundedCornerShape(99.dp),
                                )
                                .clickable(onClick = onToggleSearch)
                                .padding(horizontal = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Rounded.Search, "Tìm kiếm", tint = palette.textSecondary, modifier = Modifier.size(13.dp))
                            Text(
                                "Tìm kiếm",
                                fontSize = 9.8.sp,
                                color = palette.textMuted,
                                maxLines = 1,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(Icons.Rounded.WbSunny, null, tint = FluentAmber, modifier = Modifier.size(12.dp))
                        }
                    } else {
                        TaskbarIconBtn(
                            tag = "taskbar_search_button",
                            active = isSearchOpen,
                            barHeight = barHeight,
                            onClick = onToggleSearch,
                        ) {
                            Icon(Icons.Rounded.Search, "Tìm kiếm", tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                        }
                    }

                    // App Icons with macOS spring bounce + Windows 11 expanding pill indicator
                    pinnedApps.forEach { appId ->
                        val win = windows.firstOrNull { it.appId == appId }
                        val isRunning = win != null
                        val isActive = win != null && !win.isMinimized && win.instanceId == topWindowId

                        HybridTaskbarAppIcon(
                            appId = appId,
                            barHeight = barHeight,
                            iconSize = if (isLandscape) 21.dp else 23.dp,
                            isRunning = isRunning,
                            isActive = isActive,
                            onClick = { onAppTap(appId) },
                        )
                    }
                }

                // RIGHT: System Tray (^ Overflow + Wi-Fi/Vol/Battery + Stacked Clock + Bell)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    if (isLandscape || isWide) {
                        Box(
                            modifier = Modifier
                                .testTag("taskbar_tray_overflow")
                                .size(width = 20.dp, height = barHeight - 8.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (isTrayOverflowOpen) palette.taskbarHighlight else Color.Transparent)
                                .clickable(onClick = onToggleTrayOverflow),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.KeyboardArrowUp,
                                "Biểu tượng ẩn",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }

                    // Quick Settings cluster
                    Row(
                        modifier = Modifier
                            .testTag("taskbar_quick_settings")
                            .height(barHeight - 8.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (isQuickSettingsOpen) palette.taskbarHighlight else Color.Transparent)
                            .clickable(onClick = onToggleQuickSettings)
                            .padding(horizontal = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            if (wifiEnabled) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                            "Wi-Fi",
                            tint = if (wifiEnabled) FluentEmerald else FluentRose,
                            modifier = Modifier.size(12.5.dp),
                        )
                        Icon(Icons.Rounded.VolumeUp, "Âm lượng", tint = palette.textPrimary, modifier = Modifier.size(12.5.dp))
                        if (isLandscape || isWide) {
                            Icon(Icons.Rounded.BatteryFull, "Pin", tint = palette.textPrimary, modifier = Modifier.size(12.5.dp))
                        }
                    }

                    // Stacked Clock & Date + Notification Bell
                    Row(
                        modifier = Modifier
                            .testTag("taskbar_clock_button")
                            .height(barHeight - 8.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (isNotificationsOpen) palette.taskbarHighlight else Color.Transparent)
                            .clickable(onClick = onToggleNotifications)
                            .padding(horizontal = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = clockTime,
                                fontSize = 8.8.sp,
                                lineHeight = 9.2.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                            )
                            Text(
                                text = if (isLandscape) clockDate else clockDate.take(5),
                                fontSize = 7.4.sp,
                                lineHeight = 8.2.sp,
                                color = palette.textMuted,
                            )
                        }
                        Box {
                            Icon(Icons.Rounded.Notifications, "Thông báo", tint = palette.textPrimary, modifier = Modifier.size(13.dp))
                            if (unreadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(5.dp)
                                        .background(palette.accent, CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskbarIconBtn(
    tag: String,
    active: Boolean,
    barHeight: Dp,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val palette = LocalOsPalette.current
    Box(
        modifier = Modifier
            .testTag(tag)
            .size(width = 30.dp, height = barHeight - 8.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) palette.taskbarHighlight else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun HybridTaskbarAppIcon(
    appId: AppId,
    barHeight: Dp,
    iconSize: Dp,
    isRunning: Boolean,
    isActive: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalOsPalette.current
    val scope = rememberCoroutineScope()
    val bounceY = remember { Animatable(0f) }
    val scale by animateFloatAsState(
        targetValue = if (isActive) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "tb_icon_scale",
    )
    val pillWidth by animateDpAsState(
        targetValue = when {
            isActive -> 14.dp
            isRunning -> 6.dp
            else -> 0.dp
        },
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "tb_pill_w",
    )

    Box(
        modifier = Modifier
            .testTag("taskbar_app_${appId.key}")
            .size(width = 33.dp, height = barHeight - 5.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (isActive) palette.taskbarHighlight else Color.Transparent)
            .clickable {
                scope.launch {
                    bounceY.snapTo(-9f)
                    bounceY.animateTo(0f, spring(dampingRatio = 0.44f, stiffness = Spring.StiffnessMedium))
                }
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = bounceY.value - 1f
            },
        ) {
            OsAppIconBadge(appId = appId, size = iconSize)
        }
        if (pillWidth > 0.dp) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 1.5.dp)
                    .width(pillWidth)
                    .height(2.5.dp)
                    .background(if (isActive) palette.accent else palette.textMuted, CircleShape)
            )
        }
    }
}

@Composable
internal fun WidgetsPanel(
    wifiEnabled: Boolean,
    telemetry: SystemTelemetry,
    maxHeightDp: Dp,
    onOpenApp: (AppId) -> Unit,
    onWifiPhysicalNotice: () -> Unit,
) {
    val palette = LocalOsPalette.current
    Surface(
        color = palette.windowBg.copy(alpha = 0.90f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.9.dp, palette.borderStrong),
        modifier = Modifier
            .width(264.dp)
            .heightIn(max = maxHeightDp.coerceAtLeast(220.dp))
            .shadow(24.dp, RoundedCornerShape(16.dp))
            .testTag("widgets_panel"),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Text("Widgets & Bảng điều khiển", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)

            // Weather Hero Card
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF0284C7), Color(0xFF1D4ED8))),
                        RoundedCornerShape(12.dp),
                    ),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("TP. Hồ Chí Minh", fontSize = 10.sp, color = Color.White.copy(alpha = 0.85f))
                        Text("28°C", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Nắng nhẹ • Gió 11 km/h", fontSize = 9.sp, color = Color.White.copy(alpha = 0.82f))
                    }
                    Icon(Icons.Rounded.WbSunny, null, tint = Color(0xFFFDE047), modifier = Modifier.size(34.dp))
                }
            }

            // Live Telemetry Card
            Surface(
                color = palette.surfaceElevated,
                shape = RoundedCornerShape(11.dp),
                border = BorderStroke(0.7.dp, palette.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.Memory, null, tint = FluentCyan, modifier = Modifier.size(13.dp))
                        Text("Hiệu năng PC", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                    }
                    TelemetryMiniBar("CPU", telemetry.cpuPercent, FluentBlue)
                    TelemetryMiniBar("RAM", telemetry.ramPercent, FluentIndigo)
                }
            }

            // Network Card (read-only physical router link!)
            Surface(
                color = palette.surfaceElevated,
                shape = RoundedCornerShape(11.dp),
                border = BorderStroke(0.7.dp, if (wifiEnabled) FluentEmerald.copy(alpha = 0.5f) else FluentRose.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onWifiPhysicalNotice),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        if (wifiEnabled) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                        null,
                        tint = if (wifiEnabled) FluentEmerald else FluentRose,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (wifiEnabled) "${telemetry.wifiSsid} • ${telemetry.wifiSignalPercent}%" else "Wi-Fi ngắt / Router tắt",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary,
                        )
                        Text(
                            if (wifiEnabled) "Khoảng cách ${String.format(java.util.Locale.US, "%.1f", telemetry.wifiDistanceMeters)} m • ${telemetry.wifiDbm} dBm" else "Chỉnh trực tiếp tại Router trên bàn 3D",
                            fontSize = 8.3.sp,
                            color = palette.textMuted,
                        )
                    }
                }
            }

            // Quick Launch Chips
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                QuickChip(Icons.Rounded.Public, "Cat Chrome", Modifier.weight(1f)) { onOpenApp(AppId.EDGENET) }
                QuickChip(Icons.Rounded.Code, "CodeStudio", Modifier.weight(1f)) { onOpenApp(AppId.CODE_STUDIO) }
                QuickChip(Icons.Rounded.Terminal, "Terminal", Modifier.weight(1f)) { onOpenApp(AppId.TERMINAL) }
            }
        }
    }
}

@Composable
private fun TelemetryMiniBar(label: String, percent: Int, color: Color) {
    val palette = LocalOsPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 8.8.sp, color = palette.textMuted)
            Text("$percent%", fontFamily = JetBrainsMono, fontSize = 8.8.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
        }
        LinearProgressIndicator(
            progress = { (percent / 100f).coerceIn(0f, 1f) },
            color = color,
            trackColor = palette.border,
            modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
        )
    }
}

@Composable
private fun QuickChip(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    val palette = LocalOsPalette.current
    Surface(
        color = palette.surfaceElevated,
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(0.6.dp, palette.border),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(icon, label, tint = palette.accent, modifier = Modifier.size(14.dp))
            Text(label, fontSize = 7.8.sp, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun HiddenTrayPopup(
    wifiEnabled: Boolean,
    bluetoothEnabled: Boolean,
    onOpenTaskManager: () -> Unit,
    onOpenCatLocalhost: () -> Unit,
    onWifiPhysicalNotice: () -> Unit,
) {
    val palette = LocalOsPalette.current
    Surface(
        color = palette.windowBg.copy(alpha = 0.94f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.8.dp, palette.borderStrong),
        modifier = Modifier
            .width(204.dp)
            .shadow(20.dp, RoundedCornerShape(12.dp)),
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Tiến trình nền", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = palette.textMuted, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
            TrayServiceRow(Icons.Rounded.Code, "DevPy Engine 3.12", "Sẵn sàng", FluentEmerald, onOpenTaskManager)
            TrayServiceRow(Icons.Rounded.Dns, "Live Server :3000", "Đang chạy", FluentCyan, onOpenCatLocalhost)
            TrayServiceRow(Icons.Rounded.Bluetooth, "Bluetooth", if (bluetoothEnabled) "Đang bật" else "Đã tắt", if (bluetoothEnabled) FluentBlue else palette.textMuted, {})
            TrayServiceRow(Icons.Rounded.Router, "Router Wi-Fi 6E", if (wifiEnabled) "Online" else "Offline", if (wifiEnabled) FluentEmerald else FluentRose, onWifiPhysicalNotice)
        }
    }
}

@Composable
private fun TrayServiceRow(icon: ImageVector, name: String, state: String, dot: Color, onClick: () -> Unit) {
    val palette = LocalOsPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(icon, name, tint = dot, modifier = Modifier.size(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(name, fontSize = 9.6.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
            Text(state, fontSize = 8.sp, color = palette.textMuted)
        }
        Box(modifier = Modifier.size(6.dp).background(dot, CircleShape))
    }
}

@Composable
internal fun MissionControlOverlay(
    windows: List<WindowState>,
    activeSpace: Int,
    onSelectSpace: (Int) -> Unit,
    onFocusWindow: (String) -> Unit,
    onCloseWindow: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalOsPalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x9A070C17))
            .clickable(onClick = onDismiss)
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .testTag("mission_control_overlay"),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Virtual Desktop Spaces Bar (macOS Spaces + Windows Task View)
            Surface(
                color = Color(0xCC1E293B),
                shape = RoundedCornerShape(99.dp),
                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.25f)),
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(1 to "Màn 1: Làm việc", 2 to "Màn 2: Web & Giải trí").forEach { (id, label) ->
                        val active = id == activeSpace
                        Surface(
                            color = if (active) palette.accent else Color.Transparent,
                            shape = RoundedCornerShape(99.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .clickable { onSelectSpace(id) },
                        ) {
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) Color(0xFF041421) else Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }

            if (windows.isEmpty()) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text("Chưa có cửa sổ nào đang mở trên Desktop này.", color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 158.dp),
                    modifier = Modifier.weight(1f).widthIn(max = 820.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(windows, key = { it.instanceId }) { win ->
                        Surface(
                            color = palette.windowBg.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .height(102.dp)
                                .clickable { onFocusWindow(win.instanceId) },
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(10.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                        OsAppIconBadge(win.appId, size = 20.dp)
                                        Text(win.title, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Icon(
                                        Icons.Rounded.Close,
                                        "Đóng",
                                        tint = palette.textMuted,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .clickable { onCloseWindow(win.instanceId) },
                                    )
                                }
                                Surface(
                                    color = palette.surfaceSubtle,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 6.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            if (win.isMinimized) "Đang thu nhỏ • Nhấn để mở lại" else "Nhấn để chuyển tới cửa sổ",
                                            fontSize = 8.8.sp,
                                            color = palette.textMuted,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun HybridBootOverlay() {
    val infinite = rememberInfiniteTransition(label = "hybrid_boot")
    val progress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1450, easing = LinearEasing)),
        label = "hybrid_boot_bar",
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060B14)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            HybridWinLogo(size = 56.dp)
            Text("DevOS Hybrid", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Color.White, letterSpacing = 0.5.sp)
            Box(
                modifier = Modifier
                    .width(168.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress.coerceIn(0.1f, 1f))
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(FluentCyan, FluentBlue))),
                )
            }
        }
    }
}

@Composable
internal fun HybridLockOverlay(
    clockTime: String,
    clockDate: String,
    username: String,
    onUnlock: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0x7A091122), Color(0xBD060A14))))
            .clickable(onClick = onUnlock),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(clockDate, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.9f))
            Text(clockTime, fontSize = 58.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp, color = Color.White)
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF2563EB))))
                    .border(1.4.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(username.take(1).uppercase(), fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Text(username, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            Surface(
                color = Color.White.copy(alpha = 0.18f),
                shape = CircleShape,
                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.34f)),
                modifier = Modifier.clickable(onClick = onUnlock),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Lock, null, tint = Color.White, modifier = Modifier.size(13.dp))
                    Text("Nhấn để mở khóa", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Color.White)
                }
            }
        }
    }
}
