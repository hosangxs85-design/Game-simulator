package com.example.ui.os.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.OsSeedData
import com.example.model.AppId
import com.example.ui.os.OsAppIconBadge
import com.example.ui.theme.FluentAmber
import com.example.ui.theme.FluentEmerald
import com.example.ui.theme.FluentRose
import com.example.ui.theme.LocalOsPalette

@Composable
fun DevStoreApp(
    installedIds: Set<String>,
    downloadingProgress: Map<String, Float>,
    onInstall: (AppId) -> Unit,
    onUninstall: (AppId) -> Unit,
    onOpenApp: (AppId) -> Unit,
) {
    val palette = LocalOsPalette.current
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Tất cả") }
    val categories = listOf("Tất cả", "Giải trí", "Lập trình", "Tiện ích", "Văn phòng", "Hệ thống")

    val catalog = remember(query, category) {
        OsSeedData.allApps.filter { spec ->
            (category == "Tất cả" || spec.category == category) &&
                (query.isBlank() || spec.title.contains(query, true) || spec.description.contains(query, true))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.windowBg)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Store Banner
        Surface(
            color = palette.accentSoft,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("DevStore Marketplace", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                    Text("Tải thêm công cụ, tiện ích và game giải trí ngay trên DevOS 11", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Tìm ứng dụng...", fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            categories.forEach { cat ->
                val selected = cat == category
                Surface(
                    color = if (selected) palette.accent else palette.surfaceSubtle,
                    shape = RoundedCornerShape(99.dp),
                    modifier = Modifier.clickable { category = cat },
                ) {
                    Text(
                        text = cat,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = if (selected) Color(0xFF041421) else palette.textSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(catalog, key = { it.appId.key }) { spec ->
                val installed = spec.appId.key in installedIds
                val progress = downloadingProgress[spec.appId.key]

                Surface(
                    color = palette.surfaceElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OsAppIconBadge(appId = spec.appId, size = 46.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(spec.title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Star, null, tint = FluentAmber, modifier = Modifier.size(12.dp))
                                    Text("${spec.rating} • ${spec.category} • ${spec.sizeMb} MB", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                }
                                Text(spec.description, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                        }

                        if (progress != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth().height(6.dp),
                                    color = palette.accent,
                                )
                                Text("Đang tải xuống ${(progress * 100).toInt()}%...", style = MaterialTheme.typography.labelSmall, color = palette.accent)
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (installed) {
                                    Button(
                                        onClick = { onOpenApp(spec.appId) },
                                        colors = ButtonDefaults.buttonColors(containerColor = FluentEmerald, contentColor = Color(0xFF042114)),
                                        modifier = Modifier.testTag("store_open_${spec.appId.key}"),
                                    ) {
                                        Text("Mở", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    if (!spec.isSystem) {
                                        OutlinedButton(onClick = { onUninstall(spec.appId) }) {
                                            Text("Gỡ cài đặt", fontSize = 12.sp, color = FluentRose)
                                        }
                                    }
                                } else {
                                    Button(
                                        onClick = { onInstall(spec.appId) },
                                        modifier = Modifier.testTag("store_install_${spec.appId.key}"),
                                    ) {
                                        Text("Tải & Cài đặt", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(Modifier.width(4.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
