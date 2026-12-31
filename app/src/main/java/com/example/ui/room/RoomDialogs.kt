package com.example.ui.room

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.Blinds
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ElectricalServices
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import com.example.model.RoomInteractable
import com.example.model.RoomWallTheme
import com.example.ui.theme.FluentEmerald
import com.example.ui.theme.FluentRose
import com.example.ui.theme.JetBrainsMono

@Composable
fun AcRemoteDialog(
    acState: AcState,
    onUpdateAc: ((AcState) -> AcState) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = Color(0xFFF1F5F9),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, Color(0xFFCBD5E1)),
            modifier = Modifier
                .widthIn(max = 310.dp)
                .fillMaxWidth(0.84f),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("REMOTE ĐIỀU HÒA", fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569))
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Đóng", tint = Color(0xFF475569))
                    }
                }

                Surface(
                    color = if (acState.powerOn) Color(0xFFD8F3FF) else Color(0xFFBFC8D2),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(2.dp, Color(0xFF334155)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (acState.powerOn) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(acState.mode.label.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A), fontFamily = JetBrainsMono)
                                Text("GIÓ ${acState.fanSpeed}/3", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A), fontFamily = JetBrainsMono)
                            }
                            Text(
                                text = "${acState.targetTempC}°C",
                                fontFamily = JetBrainsMono,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0C4A6E),
                            )
                            Text(
                                text = if (acState.swingOn) "Đảo gió: BẬT" else "Đảo gió: TẮT",
                                fontSize = 10.sp,
                                color = Color(0xFF0369A1),
                                fontFamily = JetBrainsMono,
                            )
                        } else {
                            Text("ĐÃ TẮT", fontFamily = JetBrainsMono, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569), modifier = Modifier.padding(vertical = 12.dp))
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RemoteCircleButton(
                        icon = Icons.Rounded.PowerSettingsNew,
                        label = if (acState.powerOn) "Tắt" else "Bật",
                        container = if (acState.powerOn) FluentEmerald else FluentRose,
                        content = Color.White,
                        testTag = "ac_remote_power_button",
                        onClick = { onUpdateAc { it.copy(powerOn = !it.powerOn) } },
                    )
                    RemoteCircleButton(
                        icon = Icons.Rounded.Remove,
                        label = "-1°",
                        container = Color.White,
                        content = Color(0xFF0F172A),
                        onClick = { onUpdateAc { it.copy(powerOn = true, targetTempC = (it.targetTempC - 1).coerceIn(16, 30)) } },
                    )
                    RemoteCircleButton(
                        icon = Icons.Rounded.Add,
                        label = "+1°",
                        container = Color.White,
                        content = Color(0xFF0F172A),
                        onClick = { onUpdateAc { it.copy(powerOn = true, targetTempC = (it.targetTempC + 1).coerceIn(16, 30)) } },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RemotePillButton(
                        icon = Icons.Rounded.AcUnit,
                        label = "Chế độ",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onUpdateAc {
                                val nextIdx = (AcMode.entries.indexOf(it.mode) + 1) % AcMode.entries.size
                                it.copy(powerOn = true, mode = AcMode.entries[nextIdx])
                            }
                        },
                    )
                    RemotePillButton(
                        icon = Icons.Rounded.Air,
                        label = "Gió ${acState.fanSpeed}",
                        modifier = Modifier.weight(1f),
                        onClick = { onUpdateAc { it.copy(powerOn = true, fanSpeed = if (it.fanSpeed >= 3) 1 else it.fanSpeed + 1) } },
                    )
                    RemotePillButton(
                        icon = Icons.Rounded.SwapVert,
                        label = "Đảo",
                        active = acState.swingOn && acState.powerOn,
                        modifier = Modifier.weight(1f),
                        onClick = { onUpdateAc { it.copy(powerOn = true, swingOn = !it.swingOn) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun RemoteCircleButton(
    icon: ImageVector,
    label: String,
    container: Color,
    content: Color,
    testTag: String? = null,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Surface(
            color = container,
            shape = CircleShape,
            border = BorderStroke(1.dp, Color(0x30000000)),
            modifier = Modifier
                .size(50.dp)
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                .clip(CircleShape)
                .clickable(onClick = onClick),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = content, modifier = Modifier.size(22.dp))
            }
        }
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = Color(0xFF475569))
    }
}

@Composable
private fun RemotePillButton(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        color = if (active) Color(0xFF0284C7) else Color.White,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (active) Color(0xFF0284C7) else Color(0xFFCBD5E1)),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, tint = if (active) Color.White else Color(0xFF0F172A), modifier = Modifier.size(16.dp))
            Text(label, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = if (active) Color.White else Color(0xFF334155))
        }
    }
}

@Composable
fun InventoryDialog(
    inventoryItems: Set<String>,
    onOpenPhone: () -> Unit,
    onPlaceItem: (RoomInteractable) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = Color(0xFFF8FAFC),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(0.88f)
                .heightIn(max = 340.dp),
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Backpack, null, tint = Color(0xFF0F172A), modifier = Modifier.size(19.dp))
                        Text("Balo đồ đạc (${inventoryItems.size})", fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = Color(0xFF0F172A))
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Đóng", tint = Color(0xFF475569))
                    }
                }

                if (inventoryItems.isEmpty()) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Balo đang trống. Hãy lại gần Điện thoại trên bàn cạnh chuột (hoặc bất kỳ vật phẩm nào) để nhặt vào balo!",
                            fontSize = 11.5.sp,
                            color = Color(0xFF64748B),
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                } else {
                    inventoryItems.forEach { key ->
                        val item = RoomInteractable.entries.find { it.name == key } ?: return@forEach
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier.size(34.dp).background(Color(0xFF0EA5E9).copy(alpha = 0.14f), RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (item == RoomInteractable.PHONE) Icons.Rounded.Smartphone else Icons.Rounded.Place,
                                            contentDescription = null,
                                            tint = Color(0xFF0284C7),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Column {
                                        Text(item.promptTitle, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                                        Text(
                                            text = if (item == RoomInteractable.PHONE) "Mở Android để chỉnh Wi-Fi, Smart Home, Web..." else "Đặt lại vào phòng",
                                            fontSize = 9.5.sp,
                                            color = Color(0xFF64748B),
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (item == RoomInteractable.PHONE) {
                                        Button(
                                            onClick = { onDismiss(); onOpenPhone() },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                                        ) {
                                            Text("Mở", fontSize = 11.sp)
                                        }
                                    }
                                    OutlinedButton(onClick = { onPlaceItem(item) }) {
                                        Text("Đặt ra", fontSize = 10.5.sp)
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
fun RoomCustomizeDialog(
    config: RoomCustomConfig,
    onUpdateConfig: ((RoomCustomConfig) -> RoomCustomConfig) -> Unit,
    onTogglePowerStrip: () -> Unit,
    onPickPosterFromFiles: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = Color(0xFFF8FAFC),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxWidth(0.92f)
                .heightIn(max = 365.dp),
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = Color(0xFF0F172A), modifier = Modifier.size(19.dp))
                        Text("Tùy biến phòng Studio 3D", fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = Color(0xFF0F172A))
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Đóng", tint = Color(0xFF475569))
                    }
                }

                // Lighting + Master Power + Blinds
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Lightbulb, null, tint = if (config.lightsOn) Color(0xFFF59E0B) else Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
                                Text("Đèn trần phòng", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                            }
                            Switch(checked = config.lightsOn, onCheckedChange = { c -> onUpdateConfig { it.copy(lightsOn = c) } })
                        }
                        if (config.lightsOn) {
                            Slider(
                                value = config.lightBrightness,
                                onValueChange = { b -> onUpdateConfig { it.copy(lightBrightness = b) } },
                                valueRange = 0.25f..1.0f,
                                colors = SliderDefaults.colors(thumbColor = Color(0xFF0F172A), activeTrackColor = Color(0xFFF59E0B)),
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.ElectricalServices, null, tint = if (config.powerStripOn) FluentEmerald else FluentRose, modifier = Modifier.size(18.dp))
                                Text("Ổ điện tổng dưới gầm bàn", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                            }
                            Switch(checked = config.powerStripOn, onCheckedChange = { onTogglePowerStrip() })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Blinds, null, tint = Color(0xFF475569), modifier = Modifier.size(18.dp))
                                Text("Đóng rèm cửa sổ", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                            }
                            Switch(checked = config.windowBlindsClosed, onCheckedChange = { c -> onUpdateConfig { it.copy(windowBlindsClosed = c) } })
                        }
                    }
                }

                // Direct poster upload button
                OutlinedButton(
                    onClick = { onDismiss(); onPickPosterFromFiles() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Image, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Đổi tranh treo tường trực tiếp từ Tệp", fontSize = 11.5.sp)
                }

                HorizontalDivider(color = Color(0xFFE2E8F0))

                CustomizeSection("Tông ánh sáng phòng") {
                    LightMood.entries.forEach { mood ->
                        ColorSwatchChip(mood.label, Color(mood.tintHex), config.lightMood == mood) { onUpdateConfig { it.copy(lightMood = mood) } }
                    }
                }
                CustomizeSection("Màu tường studio") {
                    RoomWallTheme.entries.forEach { theme ->
                        ColorSwatchChip(theme.label, Color(theme.swatchHex), config.wallTheme == theme) { onUpdateConfig { it.copy(wallTheme = theme) } }
                    }
                }
                CustomizeSection("Chất liệu bàn làm việc") {
                    DeskFinish.entries.forEach { finish ->
                        ColorSwatchChip(finish.label, Color(finish.swatchHex), config.deskFinish == finish) { onUpdateConfig { it.copy(deskFinish = finish) } }
                    }
                }
                CustomizeSection("Lót chuột & bàn phím") {
                    DeskMatTheme.entries.forEach { mat ->
                        ColorSwatchChip(mat.label, Color(mat.topHex), config.deskMatTheme == mat) { onUpdateConfig { it.copy(deskMatTheme = mat) } }
                    }
                }
                CustomizeSection("Chất liệu sàn nhà") {
                    FloorFinish.entries.forEach { finish ->
                        ColorSwatchChip(finish.label, Color(finish.swatchHex), config.floorFinish == finish) { onUpdateConfig { it.copy(floorFinish = finish) } }
                    }
                }
                CustomizeSection("Đèn LED gầm bàn") {
                    LedStripMode.entries.forEach { mode ->
                        ColorSwatchChip(mode.label, if (mode == LedStripMode.OFF) Color(0xFFCBD5E1) else Color(mode.hex), config.ledStripMode == mode) { onUpdateConfig { it.copy(ledStripMode = mode) } }
                    }
                }
                CustomizeSection("Chế độ RGB quạt PC") {
                    FanRgbMode.entries.forEach { rgb ->
                        ColorSwatchChip(
                            label = rgb.label,
                            swatch = when (rgb) {
                                FanRgbMode.RAINBOW -> Color(0xFFEC4899)
                                FanRgbMode.CYAN -> Color(0xFF38BDF8)
                                FanRgbMode.PURPLE -> Color(0xFFA855F7)
                                FanRgbMode.WHITE -> Color(0xFFF1F5F9)
                            },
                            selected = config.fanRgbMode == rgb,
                        ) { onUpdateConfig { it.copy(fanRgbMode = rgb) } }
                    }
                }
                CustomizeSection("Kiểu khung tranh") {
                    PosterFrameStyle.entries.forEach { st ->
                        ColorSwatchChip(st.label, Color(st.hex), config.posterFrameStyle == st) { onUpdateConfig { it.copy(posterFrameStyle = st) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomizeSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF475569))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun ColorSwatchChip(
    label: String,
    swatch: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) Color(0xFF0F172A) else Color.White,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) Color(0xFF0F172A) else Color(0xFFCBD5E1)),
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .background(swatch, CircleShape)
                    .border(1.dp, Color(0x33000000), CircleShape),
            )
            Text(
                text = label,
                fontSize = 9.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else Color(0xFF1E293B),
                maxLines = 1,
            )
        }
    }
}

@Composable
fun SignalBarsIndicator(bars: Int, activeColor: Color = Color(0xFF0EA5E9), inactiveColor: Color = Color(0xFFCBD5E1)) {
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.height(14.dp),
    ) {
        for (i in 1..4) {
            val h = (4 + i * 2.5f).dp
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(h)
                    .background(if (i <= bars) activeColor else inactiveColor, RoundedCornerShape(1.5.dp)),
            )
        }
    }
}
