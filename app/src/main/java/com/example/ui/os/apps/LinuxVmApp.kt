package com.example.ui.os.apps

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.SystemTelemetry
import com.example.model.VmBoundaryContract
import com.example.model.VmGatewayConfig
import com.example.model.VmRuntimeStatus
import com.example.model.VmSessionState
import com.example.model.VmUrlValidator
import com.example.ui.theme.FluentAmber
import com.example.ui.theme.FluentCyan
import com.example.ui.theme.FluentEmerald
import com.example.ui.theme.FluentRose
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalOsPalette

@Composable
fun LinuxVmApp(
    config: VmGatewayConfig,
    status: VmRuntimeStatus,
    pcPowerOn: Boolean,
    wifiEnabled: Boolean,
    telemetry: SystemTelemetry,
    onSaveConfig: (VmGatewayConfig) -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onProbeGateway: () -> Unit,
    onPowerAction: (String) -> Unit,
    onToggleInteractionLock: () -> Unit,
    onTogglePeripheral: (String) -> Unit,
    onViewportResized: (Int, Int) -> Unit,
    onStreamLoaded: (String) -> Unit,
    onStreamError: (String) -> Unit,
    onSyncClipboard: (String) -> Unit,
    onShowToast: (String) -> Unit,
) {
    val palette = LocalOsPalette.current
    val context = LocalContext.current
    var showSidePanel by remember { mutableStateOf(true) }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Gateway, 1 = Bridge API, 2 = Ranh giới
    var streamUrlInput by remember(config.streamUrl) { mutableStateOf(config.streamUrl) }
    var controlUrlInput by remember(config.controlApiUrl) { mutableStateOf(config.controlApiUrl) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var lastReportedW by remember { mutableIntStateOf(0) }
    var lastReportedH by remember { mutableIntStateOf(0) }

    val validatedStreamUrl = remember(config.streamUrl) {
        VmUrlValidator.normalizeAndValidateHttpUrl(config.streamUrl)
    }
    val canRenderStream = status.isConnectedRequested && pcPowerOn && wifiEnabled && validatedStreamUrl != null

    val statusColor = when (status.sessionState) {
        VmSessionState.READY -> FluentEmerald
        VmSessionState.CONNECTING, VmSessionState.BOOTING -> FluentCyan
        VmSessionState.PAUSED_POWER_OFF, VmSessionState.PAUSED_NO_WIFI -> FluentAmber
        VmSessionState.ERROR -> FluentRose
        VmSessionState.DISCONNECTED -> palette.textMuted
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.windowBg),
    ) {
        // Session & Power Control Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.windowHeader)
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            // Live Status Pill
            Surface(
                color = statusColor.copy(alpha = 0.16f),
                shape = RoundedCornerShape(99.dp),
                border = BorderStroke(0.8.dp, statusColor.copy(alpha = 0.55f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (status.sessionState == VmSessionState.CONNECTING || status.sessionState == VmSessionState.BOOTING) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(9.dp),
                            strokeWidth = 1.6.dp,
                            color = statusColor,
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(statusColor, CircleShape),
                        )
                    }
                    Text(
                        text = status.sessionState.label + (status.latencyMs?.let { " • ${it}ms" } ?: ""),
                        fontSize = 9.2.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // Connect / Disconnect
            VmToolbarButton(
                icon = if (status.isConnectedRequested) Icons.Rounded.LinkOff else Icons.Rounded.Link,
                label = if (status.isConnectedRequested) "Ngắt" else "Kết nối",
                tint = if (status.isConnectedRequested) FluentRose else FluentEmerald,
                testTag = "vm_connect_btn",
                onClick = {
                    if (status.isConnectedRequested) {
                        onDisconnect()
                    } else {
                        val trimmedStream = streamUrlInput.trim()
                        val trimmedCtrl = controlUrlInput.trim()
                        if (trimmedStream != config.streamUrl || trimmedCtrl != config.controlApiUrl) {
                            onSaveConfig(config.copy(streamUrl = trimmedStream, controlApiUrl = trimmedCtrl))
                        }
                        onConnect()
                    }
                },
            )

            VmToolbarButton(
                icon = Icons.Rounded.Refresh,
                label = "Tải lại",
                tint = palette.textPrimary,
                testTag = "vm_reload_btn",
                onClick = {
                    reloadNonce++
                    if (!status.isConnectedRequested) onProbeGateway()
                },
            )

            VmToolbarButton(
                icon = Icons.Rounded.PowerSettingsNew,
                label = "Khởi động lại",
                tint = FluentAmber,
                testTag = "vm_restart_btn",
                onClick = { onPowerAction("restart") },
            )

            VmToolbarButton(
                icon = if (status.isInteractionLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                label = if (status.isInteractionLocked) "Mở khóa" else "Khóa",
                tint = if (status.isInteractionLocked) FluentAmber else palette.textSecondary,
                testTag = "vm_lock_btn",
                onClick = onToggleInteractionLock,
            )

            VmToolbarButton(
                icon = Icons.Rounded.ContentPaste,
                label = "Clip",
                tint = FluentCyan,
                testTag = "vm_clipboard_btn",
                onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    val clipText = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                    if (clipText.isBlank()) {
                        onShowToast("Clipboard trống")
                    } else {
                        onSyncClipboard(clipText)
                    }
                },
            )

            VmToolbarButton(
                icon = Icons.Rounded.Tune,
                label = if (showSidePanel) "Ẩn bảng" else "Cấu hình",
                tint = if (showSidePanel) palette.accent else palette.textPrimary,
                testTag = "vm_toggle_panel_btn",
                onClick = { showSidePanel = !showSidePanel },
            )
        }

        HorizontalDivider(color = palette.border)

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isWide = maxWidth >= 560.dp

            Row(modifier = Modifier.fillMaxSize()) {
                // Main Stream Viewport
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(Color(0xFF070C14))
                        .onSizeChanged { size ->
                            if (size.width > 0 && size.height > 0) {
                                val dw = kotlin.math.abs(size.width - lastReportedW)
                                val dh = kotlin.math.abs(size.height - lastReportedH)
                                if (dw >= 24 || dh >= 24) {
                                    lastReportedW = size.width
                                    lastReportedH = size.height
                                    onViewportResized(size.width, size.height)
                                }
                            }
                        }
                        .testTag("vm_stream_viewport"),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        !pcPowerOn -> VmEmptyState(
                            icon = Icons.Rounded.PowerSettingsNew,
                            accent = FluentAmber,
                            title = "PC trong phòng đang tắt nguồn",
                            subtitle = "Bridge API đã tạm dừng phiên stream. Hãy bật nút nguồn trên thùng máy RGB trong phòng 3D để cấp điện lại.",
                        )
                        !wifiEnabled -> VmEmptyState(
                            icon = Icons.Rounded.WifiOff,
                            accent = FluentAmber,
                            title = "Router Wi-Fi đang tắt",
                            subtitle = "Không thể kết nối tới máy chủ VM Linux. Hãy ra bàn làm việc trong phòng 3D để bật lại Bộ phát Wi-Fi.",
                        )
                        !status.isConnectedRequested || validatedStreamUrl == null -> VmEmptyState(
                            icon = Icons.Rounded.DesktopWindows,
                            accent = FluentCyan,
                            title = "Cổng kết nối Linux VM (Stream thật)",
                            subtitle = "Ứng dụng không giả lập máy ảo bên trong sandbox. Nhập URL noVNC / WebRTC / KasmVNC của máy chủ Linux thật ở bảng bên phải rồi nhấn Kết nối.",
                            hint = if (!status.lastError.isNullOrBlank()) "Lỗi gần nhất: ${status.lastError}" else "Hỗ trợ REST Control API: /status • /power/{start|stop|restart} • /bridge/events",
                        )
                        else -> {
                            RealVmStreamWebView(
                                url = validatedStreamUrl,
                                reloadNonce = reloadNonce,
                                allowClipboard = config.allowClipboard,
                                audioEnabled = config.audioEnabled,
                                onPageLoaded = { title -> onStreamLoaded(title) },
                                onPageError = { err -> onStreamError(err) },
                            )
                        }
                    }

                    // Interaction Lock Shield
                    if (canRenderStream && status.isInteractionLocked) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0x66060A12))
                                .clickable { /* Absorb all touches while locked */ },
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                color = Color(0xDD0F172A),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, FluentAmber.copy(alpha = 0.7f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Rounded.Lock, null, tint = FluentAmber, modifier = Modifier.size(16.dp))
                                    Text("Tương tác chuột/phím đang khóa", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }

                    // Resolution Badge in Viewport corner
                    if (status.viewportWidthPx > 0 && status.viewportHeightPx > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(6.dp)
                                .background(Color(0x99000000), RoundedCornerShape(5.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "${status.viewportWidthPx}×${status.viewportHeightPx}px • ${if (canRenderStream) "LIVE STREAM" else "STANDBY"}",
                                fontFamily = JetBrainsMono,
                                fontSize = 8.sp,
                                color = if (canRenderStream) FluentEmerald else Color(0xFF94A3B8),
                            )
                        }
                    }
                }

                // Right Contract / Gateway / Bridge Panel
                AnimatedVisibility(visible = showSidePanel) {
                    Row(modifier = Modifier.fillMaxHeight()) {
                        HorizontalDivider(
                            color = palette.border,
                            modifier = Modifier.width(1.dp).fillMaxHeight(),
                        )
                        Column(
                            modifier = Modifier
                                .width(if (isWide) 256.dp else 210.dp)
                                .fillMaxHeight()
                                .background(palette.windowSidebar),
                        ) {
                            // Segmented Tabs
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(6.dp)
                                    .background(palette.surfaceSubtle, RoundedCornerShape(8.dp))
                                    .padding(2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                listOf("Gateway", "Bridge", "Hợp đồng").forEachIndexed { idx, label ->
                                    val selected = activeTab == idx
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (selected) palette.accent else Color.Transparent)
                                            .clickable { activeTab = idx }
                                            .padding(vertical = 4.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 8.8.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) Color(0xFF041421) else palette.textPrimary,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = palette.border)

                            when (activeTab) {
                                0 -> GatewayConfigTab(
                                    streamUrl = streamUrlInput,
                                    controlUrl = controlUrlInput,
                                    config = config,
                                    status = status,
                                    onStreamUrlChange = { streamUrlInput = it },
                                    onControlUrlChange = { controlUrlInput = it },
                                    onSaveAndConnect = {
                                        onSaveConfig(config.copy(streamUrl = streamUrlInput.trim(), controlApiUrl = controlUrlInput.trim()))
                                        onConnect()
                                    },
                                    onSaveAndProbe = {
                                        onSaveConfig(config.copy(streamUrl = streamUrlInput.trim(), controlApiUrl = controlUrlInput.trim()))
                                        onProbeGateway()
                                    },
                                    onToggleClipboard = { onSaveConfig(config.copy(allowClipboard = it)) },
                                    onToggleAudio = { onSaveConfig(config.copy(audioEnabled = it)) },
                                    onPowerAction = onPowerAction,
                                )
                                1 -> BridgeApiTab(
                                    pcPowerOn = pcPowerOn,
                                    wifiEnabled = wifiEnabled,
                                    telemetry = telemetry,
                                    status = status,
                                    onTogglePeripheral = onTogglePeripheral,
                                )
                                else -> BoundaryContractTab(
                                    onCopySpec = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("VM Gateway Contract", VmBoundaryContract.REST_CONTRACT_SPEC))
                                        onShowToast("Đã sao chép hợp đồng REST/Bridge JSON")
                                    },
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
private fun GatewayConfigTab(
    streamUrl: String,
    controlUrl: String,
    config: VmGatewayConfig,
    status: VmRuntimeStatus,
    onStreamUrlChange: (String) -> Unit,
    onControlUrlChange: (String) -> Unit,
    onSaveAndConnect: () -> Unit,
    onSaveAndProbe: () -> Unit,
    onToggleClipboard: (Boolean) -> Unit,
    onToggleAudio: (Boolean) -> Unit,
    onPowerAction: (String) -> Unit,
) {
    val palette = LocalOsPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Text("Stream Viewport URL", fontSize = 9.2.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
        CompactUrlField(
            value = streamUrl,
            placeholder = "https://vm.server/vnc.html?autoconnect=1",
            onValueChange = onStreamUrlChange,
            testTag = "vm_stream_url_input",
        )
        Text("Control API URL (tùy chọn)", fontSize = 9.2.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
        CompactUrlField(
            value = controlUrl,
            placeholder = "https://vm.server/api/vm",
            onValueChange = onControlUrlChange,
            testTag = "vm_control_url_input",
        )

        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
            Surface(
                color = palette.accent,
                shape = RoundedCornerShape(7.dp),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(7.dp))
                    .clickable(onClick = onSaveAndConnect)
                    .testTag("vm_save_connect_btn"),
            ) {
                Box(modifier = Modifier.padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                    Text("Kết nối VM", fontSize = 9.4.sp, fontWeight = FontWeight.Bold, color = Color(0xFF041421))
                }
            }
            Surface(
                color = palette.surfaceElevated,
                shape = RoundedCornerShape(7.dp),
                border = BorderStroke(0.7.dp, palette.border),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(7.dp))
                    .clickable(onClick = onSaveAndProbe),
            ) {
                Box(modifier = Modifier.padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                    Text("Ping /status", fontSize = 9.4.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                }
            }
        }

        // Power controls calling real Control API
        Surface(
            color = palette.surfaceSubtle,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(0.6.dp, palette.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(7.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Nguồn máy ảo (REST /power/*)", fontSize = 8.8.sp, fontWeight = FontWeight.SemiBold, color = palette.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("start" to "Bật", "restart" to "Restart", "stop" to "Tắt").forEach { (act, lbl) ->
                        Surface(
                            color = palette.surfaceElevated,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.6.dp, palette.border),
                            modifier = Modifier.weight(1f).clickable { onPowerAction(act) },
                        ) {
                            Box(modifier = Modifier.padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                                Text(lbl, fontSize = 8.6.sp, color = palette.textPrimary, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Đồng bộ Clipboard", fontSize = 9.2.sp, color = palette.textPrimary)
            Switch(
                checked = config.allowClipboard,
                onCheckedChange = onToggleClipboard,
                colors = SwitchDefaults.colors(checkedTrackColor = palette.accent),
                modifier = Modifier.height(26.dp),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Cho phép âm thanh stream", fontSize = 9.2.sp, color = palette.textPrimary)
            Switch(
                checked = config.audioEnabled,
                onCheckedChange = onToggleAudio,
                colors = SwitchDefaults.colors(checkedTrackColor = palette.accent),
                modifier = Modifier.height(26.dp),
            )
        }

        if (!status.remoteBanner.isNullOrBlank()) {
            StatusInfoBanner(icon = Icons.Rounded.CheckCircle, tint = FluentEmerald, text = status.remoteBanner)
        }
        if (!status.lastError.isNullOrBlank()) {
            StatusInfoBanner(icon = Icons.Rounded.ErrorOutline, tint = FluentRose, text = status.lastError)
        }
    }
}

@Composable
private fun BridgeApiTab(
    pcPowerOn: Boolean,
    wifiEnabled: Boolean,
    telemetry: SystemTelemetry,
    status: VmRuntimeStatus,
    onTogglePeripheral: (String) -> Unit,
) {
    val palette = LocalOsPalette.current
    Column(
        modifier = Modifier.fillMaxSize().padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            color = palette.surfaceSubtle,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(0.6.dp, palette.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Trạng thái phần cứng đồng bộ", fontSize = 8.8.sp, fontWeight = FontWeight.SemiBold, color = palette.textSecondary)
                Text(
                    "Nguồn: ${if (pcPowerOn) "ON" else "OFF"} • Wi-Fi: ${if (wifiEnabled) "ON" else "OFF"} • Tải CPU: ${telemetry.cpuPercent}%",
                    fontFamily = JetBrainsMono,
                    fontSize = 8.2.sp,
                    color = palette.textPrimary,
                )
            }
        }

        Text("Thiết bị USB / Serial ảo", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
        status.peripherals.forEach { dev ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(7.dp))
                    .background(palette.surfaceElevated)
                    .border(0.6.dp, palette.border, RoundedCornerShape(7.dp))
                    .clickable { onTogglePeripheral(dev.id) }
                    .padding(horizontal = 7.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = if (dev.kind == "serial") Icons.Rounded.Cable else Icons.Rounded.Usb,
                    contentDescription = null,
                    tint = if (dev.attached) FluentEmerald else palette.textMuted,
                    modifier = Modifier.size(13.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(dev.label, fontSize = 8.8.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary, maxLines = 1)
                    Text(dev.kind, fontFamily = JetBrainsMono, fontSize = 7.4.sp, color = palette.textMuted)
                }
                Text(
                    if (dev.attached) "Cắm" else "Rút",
                    fontSize = 7.8.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (dev.attached) FluentEmerald else palette.textMuted,
                )
            }
        }

        Text("Nhật ký Bridge API", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(palette.surfaceSubtle, RoundedCornerShape(7.dp))
                .border(0.6.dp, palette.border, RoundedCornerShape(7.dp))
                .padding(5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (status.bridgeLog.isEmpty()) {
                item {
                    Text("Chưa có sự kiện nào được gửi.", fontSize = 8.sp, color = palette.textMuted, modifier = Modifier.padding(4.dp))
                }
            } else {
                items(status.bridgeLog, key = { it.id }) { log ->
                    Column {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(log.timeText, fontFamily = JetBrainsMono, fontSize = 7.2.sp, color = palette.textMuted)
                            Text(
                                log.eventName,
                                fontFamily = JetBrainsMono,
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = when (log.delivered) {
                                    true -> FluentEmerald
                                    false -> FluentAmber
                                    null -> FluentCyan
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(log.detail, fontSize = 7.4.sp, color = palette.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun BoundaryContractTab(onCopySpec: () -> Unit) {
    val palette = LocalOsPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        BoundarySectionCard(
            title = "OS thật (Qua Stream Gateway)",
            accent = FluentEmerald,
            items = VmBoundaryContract.realStreamItems,
        )
        BoundarySectionCard(
            title = "Mô phỏng trong game",
            accent = FluentAmber,
            items = VmBoundaryContract.inGameSimulatedItems,
        )
        Surface(
            color = palette.surfaceSubtle,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(0.6.dp, palette.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(7.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.SettingsEthernet, null, tint = FluentCyan, modifier = Modifier.size(12.dp))
                        Text("REST / Bridge Contract", fontSize = 8.6.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                    }
                    Text(
                        "Sao chép",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent,
                        modifier = Modifier.clickable(onClick = onCopySpec),
                    )
                }
                Text(
                    VmBoundaryContract.REST_CONTRACT_SPEC,
                    fontFamily = JetBrainsMono,
                    fontSize = 7.1.sp,
                    lineHeight = 9.5.sp,
                    color = palette.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun BoundarySectionCard(title: String, accent: Color, items: List<String>) {
    val palette = LocalOsPalette.current
    Surface(
        color = accent.copy(alpha = 0.08f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.7.dp, accent.copy(alpha = 0.38f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(7.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, fontSize = 8.8.sp, fontWeight = FontWeight.Bold, color = accent)
            items.forEach { line ->
                Text("• $line", fontSize = 7.8.sp, lineHeight = 10.5.sp, color = palette.textPrimary)
            }
        }
    }
}

@Composable
private fun CompactUrlField(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    testTag: String,
) {
    val palette = LocalOsPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surfaceSubtle, RoundedCornerShape(7.dp))
            .border(0.8.dp, palette.borderStrong.copy(alpha = 0.65f), RoundedCornerShape(7.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 8.8.sp, color = palette.textPrimary),
            cursorBrush = SolidColor(palette.accent),
            modifier = Modifier.fillMaxWidth().testTag(testTag),
            decorationBox = { inner ->
                if (value.isEmpty()) Text(placeholder, fontSize = 8.2.sp, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                inner()
            },
        )
    }
}

@Composable
private fun StatusInfoBanner(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, text: String) {
    Surface(
        color = tint.copy(alpha = 0.12f),
        shape = RoundedCornerShape(7.dp),
        border = BorderStroke(0.7.dp, tint.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(6.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(12.dp))
            Text(text, fontSize = 7.8.sp, lineHeight = 10.sp, color = tint)
        }
    }
}

@Composable
private fun VmToolbarButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    val palette = LocalOsPalette.current
    Surface(
        color = palette.surfaceElevated,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.6.dp, palette.border),
        modifier = Modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(12.5.dp))
            Text(label, fontSize = 8.5.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary, maxLines = 1)
        }
    }
}

@Composable
private fun VmEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    hint: String? = null,
) {
    Column(
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(accent.copy(alpha = 0.14f), CircleShape)
                .border(1.dp, accent.copy(alpha = 0.4f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(24.dp))
        }
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text(subtitle, fontSize = 9.8.sp, lineHeight = 14.sp, color = Color(0xFF94A3B8))
        if (!hint.isNullOrBlank()) {
            Surface(
                color = Color(0xFF0F172A),
                shape = RoundedCornerShape(7.dp),
                border = BorderStroke(0.7.dp, Color(0xFF334155)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Rounded.Info, null, tint = accent, modifier = Modifier.size(12.dp))
                    Text(hint, fontFamily = JetBrainsMono, fontSize = 8.sp, color = Color(0xFFCBD5E1))
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun RealVmStreamWebView(
    url: String,
    reloadNonce: Int,
    allowClipboard: Boolean,
    audioEnabled: Boolean,
    onPageLoaded: (String) -> Unit,
    onPageError: (String) -> Unit,
) {
    val context = LocalContext.current
    val webView = remember(context) {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            setBackgroundColor(android.graphics.Color.BLACK)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                loadWithOverviewMode = true
                useWideViewPort = true
                builtInZoomControls = false
                displayZoomControls = false
                mediaPlaybackRequiresUserGesture = !audioEnabled
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            }
            webChromeClient = object : WebChromeClient() {
                override fun onPermissionRequest(request: PermissionRequest?) {
                    // Reject capture permissions for safety; WebRTC/noVNC video playback works without them.
                    request?.deny()
                }
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val scheme = request?.url?.scheme?.lowercase() ?: return true
                    return scheme != "http" && scheme != "https"
                }

                override fun onPageStarted(view: WebView?, pageUrl: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, pageUrl, favicon)
                }

                override fun onPageFinished(view: WebView?, pageUrl: String?) {
                    super.onPageFinished(view, pageUrl)
                    val title = view?.title?.ifBlank { pageUrl.orEmpty() }.orEmpty()
                    if (allowClipboard) {
                        // Safe no-op hint: users paste through native WebView menu or Clip toolbar button
                    }
                    onPageLoaded(title)
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?,
                ) {
                    if (request?.isForMainFrame == true) {
                        onPageError(error?.description?.toString() ?: "Không thể tải khung stream VM")
                    }
                }
            }
        }
    }

    LaunchedEffect(url, reloadNonce, audioEnabled) {
        webView.settings.mediaPlaybackRequiresUserGesture = !audioEnabled
        webView.loadUrl(url)
    }

    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }

    AndroidView(
        factory = { webView },
        modifier = Modifier.fillMaxSize(),
    )
}
