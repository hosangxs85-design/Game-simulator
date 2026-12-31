package com.example.ui.os

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FileEntryEntity
import com.example.data.OsSettingsEntity
import com.example.model.AppId
import com.example.model.NotificationItem
import com.example.model.OsAppSpec
import com.example.ui.theme.FluentAmber
import com.example.ui.theme.FluentCyan
import com.example.ui.theme.FluentEmerald
import com.example.ui.theme.FluentRose
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalOsPalette
import kotlinx.coroutines.delay
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.sqrt

@Composable
fun StartMenuPanel(
    username: String,
    installedSpecs: List<OsAppSpec>,
    recentFiles: List<FileEntryEntity>,
    maxHeightDp: Dp = 420.dp,
    onOpenApp: (AppId) -> Unit,
    onOpenFile: (FileEntryEntity) -> Unit,
    onExitToRoom: () -> Unit,
    onLock: () -> Unit,
    onRestart: () -> Unit,
    onShutdown: () -> Unit,
) {
    val palette = LocalOsPalette.current
    var query by remember { mutableStateOf("") }
    var sortAsc by remember { mutableStateOf(true) }
    var selectedCategory by remember { mutableStateOf("Tất cả") }
    var categoryMenuOpen by remember { mutableStateOf(false) }
    var powerMenuOpen by remember { mutableStateOf(false) }

    val categories = remember(installedSpecs) {
        val dynamic = installedSpecs.map { it.category }.distinct().sorted()
        listOf("Tất cả") + dynamic
    }

    val filteredApps = remember(query, installedSpecs, sortAsc, selectedCategory) {
        val byCat = if (selectedCategory == "Tất cả") installedSpecs
        else installedSpecs.filter { it.category.equals(selectedCategory, ignoreCase = true) }
        val byQuery = if (query.isBlank()) byCat
        else byCat.filter {
            it.title.contains(query, true) ||
                it.shortTitle.contains(query, true) ||
                it.category.contains(query, true)
        }
        if (sortAsc) byQuery.sortedBy { it.shortTitle.lowercase() }
        else byQuery.sortedByDescending { it.shortTitle.lowercase() }
    }

    val safeMaxHeight = maxHeightDp.coerceAtLeast(220.dp)
    val isTight = safeMaxHeight < 330.dp
    val gridHeight = (safeMaxHeight - if (recentFiles.isEmpty()) 170.dp else 210.dp)
        .coerceIn(104.dp, 224.dp)

    Surface(
        color = palette.windowBg.copy(alpha = 0.90f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, palette.borderStrong),
        modifier = Modifier
            .widthIn(max = 468.dp)
            .fillMaxWidth()
            .heightIn(max = safeMaxHeight)
            .shadow(28.dp, RoundedCornerShape(18.dp))
            .testTag("start_menu_panel"),
    ) {
        Column {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = if (isTight) 10.dp else 13.dp),
                verticalArrangement = Arrangement.spacedBy(if (isTight) 7.dp else 10.dp),
            ) {
                // HyperDroid Acrylic Header: "Ứng dụng" + Sort ↑↓ + Category Filter Dropdown "Tất cả ⌄"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Ứng dụng",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = palette.surfaceElevated,
                            shape = RoundedCornerShape(7.dp),
                            border = BorderStroke(0.7.dp, palette.border),
                            modifier = Modifier
                                .testTag("start_sort_toggle")
                                .clip(RoundedCornerShape(7.dp))
                                .clickable { sortAsc = !sortAsc },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.SwapVert,
                                    contentDescription = "Sắp xếp",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = if (sortAsc) "A-Z" else "Z-A",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary,
                                )
                            }
                        }

                        Box {
                            Surface(
                                color = palette.surfaceElevated,
                                shape = RoundedCornerShape(7.dp),
                                border = BorderStroke(0.7.dp, palette.border),
                                modifier = Modifier
                                    .testTag("start_category_dropdown")
                                    .clip(RoundedCornerShape(7.dp))
                                    .clickable { categoryMenuOpen = true },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = selectedCategory,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                    )
                                    Icon(
                                        Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Chọn danh mục",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = categoryMenuOpen,
                                onDismissRequest = { categoryMenuOpen = false },
                            ) {
                                categories.forEach { cat ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                cat,
                                                fontSize = 11.sp,
                                                fontWeight = if (cat == selectedCategory) FontWeight.Bold else FontWeight.Normal,
                                                color = if (cat == selectedCategory) palette.accent else palette.textPrimary,
                                            )
                                        },
                                        onClick = {
                                            selectedCategory = cat
                                            categoryMenuOpen = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // Inline filter search bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isTight) 29.dp else 32.dp)
                        .background(palette.surfaceSubtle, RoundedCornerShape(99.dp))
                        .border(0.8.dp, palette.borderStrong.copy(alpha = 0.7f), RoundedCornerShape(99.dp))
                        .padding(horizontal = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Icon(Icons.Rounded.Search, null, tint = palette.accent, modifier = Modifier.size(14.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 10.8.sp, color = palette.textPrimary),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (query.isEmpty()) Text("Tìm ứng dụng đã cài...", fontSize = 10.2.sp, color = palette.textMuted)
                            inner()
                        },
                    )
                    if (query.isNotEmpty()) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Xóa tìm kiếm",
                            tint = palette.textMuted,
                            modifier = Modifier.size(13.dp).clickable { query = "" },
                        )
                    }
                }

                // 5-Column HyperDroid App Grid (shows ↗ shortcut badge for Store apps)
                if (filteredApps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Không tìm thấy ứng dụng phù hợp", fontSize = 10.sp, color = palette.textMuted)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        modifier = Modifier.height(gridHeight),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        items(filteredApps, key = { it.appId.key }) { spec ->
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenApp(spec.appId) }
                                    .padding(vertical = 4.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                OsAppIconBadge(
                                    appId = spec.appId,
                                    size = if (isTight) 27.dp else 31.dp,
                                    isShortcut = !spec.isSystem,
                                )
                                Text(
                                    text = spec.shortTitle,
                                    fontSize = if (isTight) 8.6.sp else 9.2.sp,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }

                // Recommended / Recent files strip (compact so it never pushes footer off-screen)
                if (recentFiles.isNotEmpty()) {
                    Text("Tệp gần đây", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = palette.textSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        recentFiles.take(2).forEach { file ->
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(palette.surfaceSubtle.copy(alpha = 0.78f))
                                    .clickable { onOpenFile(file) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.Description, null, tint = palette.accent, modifier = Modifier.size(14.dp))
                                Text(
                                    file.name,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (recentFiles.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            // HyperDroid / Windows 11 Footer Bar ("This PC" + Power button)
            HorizontalDivider(color = palette.border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.windowSidebar.copy(alpha = 0.90f))
                    .padding(horizontal = 16.dp, vertical = if (isTight) 6.dp else 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .clickable { onOpenApp(AppId.SETTINGS) }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .background(Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF2563EB))), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            username.take(1).uppercase(),
                            fontSize = 11.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Column {
                        Text(
                            "This PC ($username)",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text("DevOS Hybrid • Win11 × macOS", fontSize = 8.sp, color = palette.textMuted)
                    }
                }

                Box {
                    Surface(
                        color = palette.surfaceElevated,
                        shape = RoundedCornerShape(7.dp),
                        border = BorderStroke(0.8.dp, palette.border),
                        modifier = Modifier
                            .testTag("start_power_button")
                            .clip(RoundedCornerShape(7.dp))
                            .clickable { powerMenuOpen = true },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.PowerSettingsNew, "Nguồn", tint = palette.textPrimary, modifier = Modifier.size(14.dp))
                            Text("Nguồn", fontSize = 9.8.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                        }
                    }

                    DropdownMenu(expanded = powerMenuOpen, onDismissRequest = { powerMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Khóa máy (Lock)", fontSize = 11.5.sp) },
                            leadingIcon = { Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(16.dp)) },
                            onClick = { powerMenuOpen = false; onLock() },
                        )
                        DropdownMenuItem(
                            text = { Text("Khởi động lại (Restart)", fontSize = 11.5.sp) },
                            leadingIcon = { Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp)) },
                            onClick = { powerMenuOpen = false; onRestart() },
                        )
                        DropdownMenuItem(
                            text = { Text("Tắt nguồn PC (Shut down)", fontSize = 11.5.sp, color = FluentRose) },
                            leadingIcon = { Icon(Icons.Rounded.PowerSettingsNew, null, tint = FluentRose, modifier = Modifier.size(16.dp)) },
                            onClick = { powerMenuOpen = false; onShutdown() },
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Rời PC về phòng Studio", fontSize = 11.5.sp, color = FluentCyan) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ExitToApp, null, tint = FluentCyan, modifier = Modifier.size(16.dp)) },
                            onClick = { powerMenuOpen = false; onExitToRoom() },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SearchFlyout(
    installedSpecs: List<OsAppSpec>,
    files: List<FileEntryEntity>,
    maxHeightDp: Dp = 360.dp,
    onOpenApp: (AppId) -> Unit,
    onOpenFile: (FileEntryEntity) -> Unit,
    onOpenUrl: (String) -> Unit,
    onQuickLookFile: (FileEntryEntity) -> Unit = {},
) {
    val palette = LocalOsPalette.current
    var q by remember { mutableStateOf("") }
    val mathResult = remember(q) { evalSimpleMath(q) }
    val matchedApps = installedSpecs.filter { q.isBlank() || it.title.contains(q, true) || it.shortTitle.contains(q, true) }.take(5)
    val matchedFiles = files.filter { !it.isFolder && (q.isBlank() || it.name.contains(q, true)) }.take(4)
    val webShortcuts = listOf(
        "https://www.google.com" to "Google • Tìm kiếm thực tế",
        "https://www.youtube.com" to "YouTube • Video trực tuyến",
        "social.dev" to "PulseNet • Mạng xã hội Dev",
        "vidstream.dev" to "VidStream • Video công nghệ",
        "chat.dev" to "DevChat • Phòng chat cộng đồng",
        "github.local/devuser" to "CodeHub • Kho mã nguồn",
    ).filter { q.isBlank() || it.first.contains(q, true) || it.second.contains(q, true) }.take(4)

    Surface(
        color = palette.windowBg.copy(alpha = 0.92f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, palette.borderStrong),
        modifier = Modifier
            .widthIn(max = 456.dp)
            .fillMaxWidth()
            .heightIn(max = maxHeightDp.coerceAtLeast(200.dp))
            .shadow(28.dp, RoundedCornerShape(18.dp))
            .testTag("spotlight_panel"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .background(palette.surfaceSubtle, RoundedCornerShape(99.dp))
                    .border(1.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(99.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Search, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                BasicTextField(
                    value = q,
                    onValueChange = { q = it },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 11.5.sp, color = palette.textPrimary),
                    cursorBrush = SolidColor(palette.accent),
                    modifier = Modifier.weight(1f).testTag("spotlight_input"),
                    decorationBox = { inner ->
                        if (q.isEmpty()) Text("Spotlight: tìm app, tệp, web hoặc tính toán (vd 125*8)...", fontSize = 10.5.sp, color = palette.textMuted)
                        inner()
                    },
                )
                if (q.isNotEmpty()) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Xóa",
                        tint = palette.textMuted,
                        modifier = Modifier.size(14.dp).clickable { q = "" },
                    )
                }
            }

            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // macOS Spotlight Built-in Live Calculator
                if (mathResult != null) {
                    Surface(
                        color = palette.accentSoft,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth().testTag("spotlight_math_result"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .background(palette.accent, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Calculate, "Máy tính", tint = Color(0xFF041421), modifier = Modifier.size(18.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(q.trim(), fontSize = 9.5.sp, fontFamily = JetBrainsMono, color = palette.textSecondary, maxLines = 1)
                                Text(
                                    "= $mathResult",
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = JetBrainsMono,
                                    color = palette.textPrimary,
                                )
                            }
                            Text("Spotlight Calc", fontSize = 8.5.sp, color = palette.accent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (matchedApps.isNotEmpty()) {
                    Text("Ứng dụng", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textMuted)
                    matchedApps.forEach { spec ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .clickable { onOpenApp(spec.appId) }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OsAppIconBadge(spec.appId, size = 21.dp, isShortcut = !spec.isSystem)
                            Text(spec.title, color = palette.textPrimary, fontSize = 10.8.sp, modifier = Modifier.weight(1f))
                            Text("Mở", fontSize = 9.sp, color = palette.accent)
                        }
                    }
                }

                if (matchedFiles.isNotEmpty()) {
                    Text("Tệp tin của bạn", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textMuted)
                    matchedFiles.forEach { file ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .background(palette.surfaceSubtle.copy(alpha = 0.7f))
                                .clickable { onOpenFile(file) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.Description, null, tint = palette.accent, modifier = Modifier.size(14.dp))
                            Text(
                                file.name,
                                fontFamily = JetBrainsMono,
                                fontSize = 9.8.sp,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                color = palette.surfaceElevated,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(0.6.dp, palette.border),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onQuickLookFile(file) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(Icons.Rounded.Visibility, "Xem nhanh", tint = palette.accent, modifier = Modifier.size(12.dp))
                                    Text("Quick Look", fontSize = 8.2.sp, color = palette.textPrimary)
                                }
                            }
                        }
                    }
                }

                if (webShortcuts.isNotEmpty()) {
                    Text("Trang web trên Cat Chrome", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textMuted)
                    webShortcuts.forEach { (url, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .clickable { onOpenUrl(url) }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Language, null, tint = FluentCyan, modifier = Modifier.size(14.dp))
                            Text(label, fontSize = 10.2.sp, color = palette.textPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(url.removePrefix("https://www."), fontFamily = JetBrainsMono, fontSize = 8.5.sp, color = palette.textMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickSettingsPanel(
    settings: OsSettingsEntity,
    maxHeightDp: Dp = 420.dp,
    wifiSsid: String = "DevRoom-5G",
    wifiSignalPercent: Int = 95,
    autoHideTaskbar: Boolean = false,
    onToggleAutoHideTaskbar: () -> Unit = {},
    onUpdateSettings: ((OsSettingsEntity) -> OsSettingsEntity) -> Unit,
    onWifiPhysicalNotice: () -> Unit,
    onOpenSettings: () -> Unit,
    onExitToRoom: () -> Unit,
) {
    val palette = LocalOsPalette.current
    var focusMode by remember { mutableStateOf(false) }

    Surface(
        color = palette.windowBg.copy(alpha = 0.94f),
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(1.dp, palette.borderStrong),
        modifier = Modifier
            .width(310.dp)
            .heightIn(max = maxHeightDp.coerceAtLeast(220.dp))
            .shadow(26.dp, RoundedCornerShape(15.dp))
            .testTag("quick_settings_panel"),
    ) {
        Column {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Trung tâm điều khiển", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)

                // Wi-Fi is strictly READ-ONLY — must toggle at physical router in 3D room!
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                    ControlTile(
                        title = "Wi-Fi",
                        subtitle = if (settings.wifiEnabled && wifiSignalPercent > 0) "$wifiSsid • $wifiSignalPercent%" else if (!settings.wifiEnabled) "Đã tắt tại Router" else "Mất sóng / Chưa nối",
                        icon = if (settings.wifiEnabled && wifiSignalPercent > 0) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                        active = settings.wifiEnabled && wifiSignalPercent > 0,
                        activeColor = if (settings.wifiEnabled && wifiSignalPercent > 0) FluentEmerald else FluentRose,
                        modifier = Modifier.weight(1f),
                        onClick = onWifiPhysicalNotice,
                    )
                    ControlTile(
                        title = "Bluetooth",
                        subtitle = if (settings.bluetoothEnabled) "Đã bật" else "Đã tắt",
                        icon = Icons.Rounded.Bluetooth,
                        active = settings.bluetoothEnabled,
                        activeColor = palette.accent,
                        modifier = Modifier.weight(1f),
                        onClick = { onUpdateSettings { it.copy(bluetoothEnabled = !it.bluetoothEnabled) } },
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                    ControlTile(
                        title = "Đèn đêm",
                        subtitle = if (settings.isNightLight) "Màu ấm dịu mắt" else "Tắt",
                        icon = Icons.Rounded.NightlightRound,
                        active = settings.isNightLight,
                        activeColor = FluentAmber,
                        modifier = Modifier.weight(1f),
                        onClick = { onUpdateSettings { it.copy(isNightLight = !it.isNightLight) } },
                    )
                    ControlTile(
                        title = if (settings.isDarkTheme) "Chế độ tối" else "Chế độ sáng",
                        subtitle = if (settings.isDarkTheme) "Dark Acrylic" else "Light Acrylic",
                        icon = if (settings.isDarkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                        active = settings.isDarkTheme,
                        activeColor = palette.accent,
                        modifier = Modifier.weight(1f),
                        onClick = { onUpdateSettings { it.copy(isDarkTheme = !it.isDarkTheme) } },
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                    ControlTile(
                        title = "Tập trung",
                        subtitle = if (focusMode) "Không làm phiền" else "Tắt",
                        icon = Icons.Rounded.DoNotDisturbOn,
                        active = focusMode,
                        activeColor = FluentCyan,
                        modifier = Modifier.weight(1f),
                        onClick = { focusMode = !focusMode },
                    )
                    ControlTile(
                        title = "Ẩn Taskbar",
                        subtitle = if (autoHideTaskbar) "Tự động ẩn" else "Luôn hiện",
                        icon = Icons.Rounded.VerticalAlignBottom,
                        active = autoHideTaskbar,
                        activeColor = palette.accent,
                        modifier = Modifier.weight(1f).testTag("toggle_autohide_taskbar"),
                        onClick = onToggleAutoHideTaskbar,
                    )
                }

                // Glass Slider Cards (macOS style)
                Surface(
                    color = palette.surfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.8.dp, palette.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Rounded.Brightness6, null, tint = palette.textSecondary, modifier = Modifier.size(13.dp))
                                Text("Độ sáng màn hình", fontSize = 9.8.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                            }
                            Text("${settings.brightness}%", fontFamily = JetBrainsMono, fontSize = 9.sp, color = palette.accent)
                        }
                        Slider(
                            value = settings.brightness.toFloat(),
                            onValueChange = { v -> onUpdateSettings { it.copy(brightness = v.toInt()) } },
                            valueRange = 30f..100f,
                            colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
                            modifier = Modifier.height(24.dp),
                        )
                    }
                }

                Surface(
                    color = palette.surfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.8.dp, palette.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Rounded.VolumeUp, null, tint = palette.textSecondary, modifier = Modifier.size(13.dp))
                                Text("Âm lượng đầu ra", fontSize = 9.8.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                            }
                            Text("${settings.volume}%", fontFamily = JetBrainsMono, fontSize = 9.sp, color = palette.accent)
                        }
                        Slider(
                            value = settings.volume.toFloat(),
                            onValueChange = { v -> onUpdateSettings { it.copy(volume = v.toInt()) } },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
                            modifier = Modifier.height(24.dp),
                        )
                    }
                }
            }

            HorizontalDivider(color = palette.border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.windowSidebar.copy(alpha = 0.88f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.BatteryChargingFull, null, tint = FluentEmerald, modifier = Modifier.size(14.dp))
                    Text("Nguồn AC • 100%", fontSize = 9.5.sp, color = palette.textSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onOpenSettings),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Settings, "Mở Cài đặt", tint = palette.textPrimary, modifier = Modifier.size(15.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onExitToRoom),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ExitToApp, "Rời PC", tint = FluentCyan, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    active: Boolean,
    activeColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val palette = LocalOsPalette.current
    Surface(
        color = if (active) activeColor.copy(alpha = 0.16f) else palette.surfaceElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (active) activeColor.copy(alpha = 0.55f) else palette.border),
        modifier = modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .background(if (active) activeColor else palette.surfaceSubtle, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (active) Color(0xFF041421) else palette.textPrimary,
                    modifier = Modifier.size(14.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 9.6.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, fontSize = 8.sp, color = if (active) activeColor else palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun NotificationCenterPanel(
    notifications: List<NotificationItem>,
    maxHeightDp: Dp = 440.dp,
    onDismiss: (Long) -> Unit,
    onClearAll: () -> Unit,
) {
    val palette = LocalOsPalette.current
    var liveTime by remember { mutableStateOf(formatFullTime()) }
    var monthOffset by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            liveTime = formatFullTime()
            delay(1000)
        }
    }

    val todayCal = remember { Calendar.getInstance() }
    val displayCal = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val monthTitle = remember(monthOffset) {
        SimpleDateFormat("'Tháng' MM, yyyy", Locale.getDefault()).format(displayCal.time)
    }
    val fullDateStr = remember {
        SimpleDateFormat("EEEE, dd 'tháng' MM, yyyy", Locale("vi", "VN")).format(Date())
    }

    val firstDayOfWeek = displayCal.get(Calendar.DAY_OF_WEEK)
    val leadingBlanks = (firstDayOfWeek + 5) % 7
    val daysInMonth = displayCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val cells = buildList<Int?> {
        repeat(leadingBlanks) { add(null) }
        for (d in 1..daysInMonth) add(d)
        while (size % 7 != 0) add(null)
    }

    Column(
        modifier = Modifier
            .width(304.dp)
            .heightIn(max = maxHeightDp.coerceAtLeast(220.dp))
            .verticalScroll(rememberScrollState())
            .testTag("notification_center_panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            color = palette.windowBg.copy(alpha = 0.94f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, palette.borderStrong),
            modifier = Modifier.fillMaxWidth().shadow(22.dp, RoundedCornerShape(14.dp)),
        ) {
            Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Notifications, null, tint = palette.accent, modifier = Modifier.size(14.dp))
                        Text("Thông báo", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                        if (notifications.isNotEmpty()) {
                            Box(
                                modifier = Modifier.background(palette.accentSoft, CircleShape).padding(horizontal = 6.dp, vertical = 1.dp),
                            ) {
                                Text("${notifications.size}", fontSize = 8.5.sp, color = palette.accent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (notifications.isNotEmpty()) {
                        Surface(
                            color = palette.surfaceElevated,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.6.dp, palette.border),
                            modifier = Modifier.clickable(onClick = onClearAll),
                        ) {
                            Text("Xóa hết", fontSize = 9.sp, color = palette.textSecondary, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                        }
                    }
                }

                if (notifications.isEmpty()) {
                    Text(
                        "Không có thông báo mới. Bạn đã xem hết mọi cập nhật.",
                        fontSize = 9.5.sp,
                        color = palette.textMuted,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                } else {
                    Column(
                        modifier = Modifier.heightIn(max = 128.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        notifications.forEach { n ->
                            Surface(
                                color = palette.surfaceElevated,
                                shape = RoundedCornerShape(9.dp),
                                border = BorderStroke(0.7.dp, palette.border),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Text(n.appTag.uppercase(), fontSize = 7.8.sp, fontWeight = FontWeight.Bold, color = palette.accent)
                                            Text("• ${n.timestamp}", fontSize = 8.sp, color = palette.textMuted)
                                        }
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Bỏ thông báo",
                                            tint = palette.textMuted,
                                            modifier = Modifier.size(13.dp).clickable { onDismiss(n.id) },
                                        )
                                    }
                                    Text(n.title, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                                    Text(n.message, fontSize = 9.sp, color = palette.textSecondary, lineHeight = 12.5.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        Surface(
            color = palette.windowBg.copy(alpha = 0.94f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, palette.borderStrong),
            modifier = Modifier.fillMaxWidth().shadow(22.dp, RoundedCornerShape(14.dp)),
        ) {
            Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(liveTime, fontFamily = JetBrainsMono, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        Text(fullDateStr, fontSize = 9.sp, color = palette.textMuted)
                    }
                    Surface(
                        color = palette.accentSoft,
                        shape = RoundedCornerShape(99.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.WbSunny, null, tint = FluentAmber, modifier = Modifier.size(13.dp))
                            Text("28°C", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                        }
                    }
                }

                HorizontalDivider(color = palette.border)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(monthTitle, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Icon(
                            Icons.Rounded.ChevronLeft,
                            "Tháng trước",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(20.dp).clip(CircleShape).clickable { monthOffset-- },
                        )
                        Icon(
                            Icons.Rounded.ChevronRight,
                            "Tháng sau",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(20.dp).clip(CircleShape).clickable { monthOffset++ },
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEach { wd ->
                        Text(
                            text = wd,
                            fontSize = 8.2.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(1.5.dp)) {
                    cells.chunked(7).forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            week.forEach { day ->
                                val isToday = day != null &&
                                    displayCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
                                    displayCal.get(Calendar.MONTH) == todayCal.get(Calendar.MONTH) &&
                                    day == todayCal.get(Calendar.DAY_OF_MONTH)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(21.dp)
                                        .background(if (isToday) palette.accent else Color.Transparent, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = day?.toString() ?: "",
                                        fontSize = 9.sp,
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isToday) Color(0xFF041421) else palette.textPrimary,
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

@Composable
fun QuickLookModal(
    file: FileEntryEntity,
    onOpenInCode: () -> Unit,
    onClose: () -> Unit,
) {
    val palette = LocalOsPalette.current
    val ext = file.name.substringAfterLast('.', "txt").uppercase()
    val sizeBytes = file.content.toByteArray().size.coerceAtLeast(file.sizeBytes.toInt())

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x88060B14))
            .clickable(onClick = onClose)
            .padding(horizontal = 24.dp, vertical = 18.dp)
            .testTag("quick_look_modal"),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = palette.windowBg.copy(alpha = 0.96f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, palette.borderStrong),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .shadow(30.dp, RoundedCornerShape(16.dp))
                .clickable(enabled = false) {},
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.windowHeader)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .background(palette.accentSoft, RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                        ) {
                            Text(ext, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = JetBrainsMono, color = palette.accent)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(file.name, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${file.parentPath} • $sizeBytes bytes", fontSize = 8.2.sp, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = palette.accent,
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier.clip(RoundedCornerShape(7.dp)).clickable(onClick = onOpenInCode),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.Code, null, tint = Color(0xFF041421), modifier = Modifier.size(13.dp))
                                Text("Mở trong CodeStudio", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF041421))
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onClose),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Close, "Đóng Quick Look", tint = palette.textPrimary, modifier = Modifier.size(15.dp))
                        }
                    }
                }
                HorizontalDivider(color = palette.border)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 280.dp)
                        .background(palette.surfaceSubtle.copy(alpha = 0.6f))
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                ) {
                    Text(
                        text = file.content.ifBlank { "(Tệp rỗng — chưa có nội dung)" },
                        fontFamily = JetBrainsMono,
                        fontSize = 10.2.sp,
                        lineHeight = 15.sp,
                        color = palette.textPrimary,
                    )
                }
            }
        }
    }
}

private fun formatFullTime(): String = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

/**
 * Pure-Kotlin safe arithmetic evaluator for Spotlight live calculations.
 * Supports +, -, *, /, %, unary minus, parentheses, and sqrt(...).
 */
private fun evalSimpleMath(raw: String): String? {
    val expr = raw.trim().replace(" ", "").replace("×", "*").replace("÷", "/")
    if (expr.isEmpty() || expr.length > 64) return null
    val hasOperator = expr.any { it in "+-*/%(" } || expr.startsWith("sqrt(", ignoreCase = true)
    if (!hasOperator) return null
    if (!expr.any { it.isDigit() }) return null

    val parser = object {
        var i = 0
        fun ch(): Char? = if (i < expr.length) expr[i] else null
        fun parseExpr(): Double? {
            var left = parseT() ?: return null
            while (true) {
                when (ch()) {
                    '+' -> { i++; left += parseT() ?: return null }
                    '-' -> { i++; left -= parseT() ?: return null }
                    else -> return left
                }
            }
        }
        fun parseT(): Double? {
            var left = parseF() ?: return null
            while (true) {
                when (ch()) {
                    '*' -> { i++; left *= parseF() ?: return null }
                    '/' -> { i++; val r = parseF() ?: return null; if (r == 0.0) return null; left /= r }
                    '%' -> { i++; val r = parseF() ?: return null; if (r == 0.0) return null; left %= r }
                    else -> return left
                }
            }
        }
        fun parseF(): Double? {
            val c = ch() ?: return null
            if (c == '+') { i++; return parseF() }
            if (c == '-') { i++; return parseF()?.let { -it } }
            if (c == '(') {
                i++
                val v = parseExpr() ?: return null
                if (ch() != ')') return null
                i++
                return v
            }
            if (expr.startsWith("sqrt(", startIndex = i, ignoreCase = true)) {
                i += 5
                val v = parseExpr() ?: return null
                if (v < 0.0 || ch() != ')') return null
                i++
                return sqrt(v)
            }
            val start = i
            while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) i++
            if (i == start) return null
            return expr.substring(start, i).toDoubleOrNull()
        }
    }

    val value = parser.parseExpr() ?: return null
    if (parser.i != expr.length || value.isNaN() || value.isInfinite()) return null
    return if (value % 1.0 == 0.0 && kotlin.math.abs(value) < 1e14) {
        DecimalFormat("#,###").format(value.toLong()).replace(",", " ")
    } else {
        DecimalFormat("#,##0.######").format(value)
    }
}
