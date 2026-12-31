package com.example.ui.os.apps

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.OsSeedData
import com.example.ui.theme.FluentAmber
import com.example.ui.theme.FluentBlue
import com.example.ui.theme.FluentCyan
import com.example.ui.theme.FluentEmerald
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalOsPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun CodeHubPage(onCloneRepo: (String, List<Pair<String, String>>) -> Unit) {
    val palette = LocalOsPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("CodeHub Repositories", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        Text("Nhấn Clone để sao chép mã nguồn trực tiếp vào C:\\Users\\Dev\\Projects", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
        OsSeedData.simulatedRepos.forEach { repo ->
            Surface(
                color = palette.surfaceSubtle,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${repo.owner}/${repo.name}", fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = FluentBlue)
                        Text("★ ${repo.stars} • ${repo.language}", style = MaterialTheme.typography.labelSmall, color = FluentAmber)
                    }
                    Text(repo.description, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    Button(
                        onClick = { onCloneRepo(repo.name, repo.files) },
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Icon(Icons.Rounded.CloudDownload, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Clone về Projects", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
internal fun TechNewsPage() {
    val palette = LocalOsPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("TechVN Daily", style = MaterialTheme.typography.titleLarge, color = palette.accent, fontWeight = FontWeight.Bold)
        OsSeedData.newsArticles.forEach { (title, summary, meta) ->
            Surface(
                color = palette.surfaceSubtle,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(meta, style = MaterialTheme.typography.labelSmall, color = palette.accent)
                    Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                    Text(summary, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }
        }
    }
}

@Composable
internal fun DevDocsPage(onNavigate: (String) -> Unit) {
    val palette = LocalOsPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Tài liệu DevMac OS", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        listOf(
            "1. Tương tác phòng Studio 3D" to "Dùng cần tròn trái / WASD để đi lại, Q/E xoay camera. Cầm/đặt đồ bằng nút cảm ứng hoặc phím G, ném bằng T, xoay ngang R, xoay tròn V, kéo gần/đẩy xa Z/X.",
            "2. Nguồn PC & Wi-Fi vật lý" to "Tiến lại gần Thùng máy PC và nhấn F để bật/tắt nguồn (LED RGB 7 màu & quạt quay). Để bật/tắt Wi-Fi, bạn phải đi tới Bộ phát Wi-Fi trên bàn và nhấn F.",
            "3. Python 3.12 (DevPy Engine)" to "Viết và chạy mã Python thực tế trực tiếp trong Code Studio (tự động lưu) hoặc Terminal bằng lệnh: python ten_file.py.",
            "4. Cat Chrome & Web thực tế" to "Cat Chrome nhúng trình duyệt Web thực thụ để tìm kiếm Google, xem YouTube, Wikipedia, GitHub... đồng thời hỗ trợ localhost:3000, social.dev, vidstream.dev và chat.dev.",
        ).forEach { (head, body) ->
            Surface(color = palette.surfaceSubtle, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(head, style = MaterialTheme.typography.titleSmall, color = palette.accent)
                    Text(body, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }
        }
        Button(onClick = { onNavigate("cat://newtab") }) { Text("Về trang Tab mới") }
    }
}

@Composable
internal fun DownloadsHubPage(onDownload: (String, String) -> Unit) {
    val palette = LocalOsPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Downloads Hub", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        Text("Tải các tệp dữ liệu và mã nguồn mẫu trực tiếp vào thư mục Downloads.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
        OsSeedData.downloadableStarters.forEach { item ->
            Surface(
                color = palette.surfaceSubtle,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.fileName, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = palette.textPrimary)
                        Text(item.description, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { onDownload(item.fileName, item.content) }) {
                        Icon(Icons.Rounded.CloudDownload, null, modifier = Modifier.size(16.dp))
                        Text(" Tải", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
internal fun SpeedTestPage() {
    val palette = LocalOsPalette.current
    val scope = rememberCoroutineScope()
    var testing by remember { mutableStateOf(false) }
    var targetMbps by remember { mutableFloatStateOf(0f) }
    var pingMs by remember { mutableIntStateOf(12) }
    var uploadMbps by remember { mutableFloatStateOf(0f) }
    val animMbps by animateFloatAsState(targetValue = targetMbps, animationSpec = tween(420), label = "mbps")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.Speed, null, tint = FluentCyan)
            Text("SpeedTest Wi-Fi 6E", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        }

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(180.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 18f, cap = StrokeCap.Round)
                drawArc(
                    color = palette.border,
                    startAngle = 140f,
                    sweepAngle = 260f,
                    useCenter = false,
                    style = stroke,
                    topLeft = Offset(18f, 18f),
                    size = Size(size.width - 36f, size.height - 36f),
                )
                drawArc(
                    color = FluentCyan,
                    startAngle = 140f,
                    sweepAngle = (animMbps / 500f).coerceIn(0f, 1f) * 260f,
                    useCenter = false,
                    style = stroke,
                    topLeft = Offset(18f, 18f),
                    size = Size(size.width - 36f, size.height - 36f),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = String.format("%.0f", animMbps),
                    style = MaterialTheme.typography.displayLarge,
                    color = palette.textPrimary,
                )
                Text("Mbps Download", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("PING", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                Text("$pingMs ms", fontFamily = JetBrainsMono, color = FluentEmerald, fontWeight = FontWeight.Bold)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("UPLOAD", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                Text("${String.format("%.0f", uploadMbps)} Mbps", fontFamily = JetBrainsMono, color = FluentBlue, fontWeight = FontWeight.Bold)
            }
        }

        Button(
            onClick = {
                if (testing) return@Button
                testing = true
                scope.launch {
                    val steps = listOf(84f, 196f, 278f, 342f, 386f, 412f)
                    for (s in steps) {
                        targetMbps = s
                        delay(260)
                    }
                    pingMs = 9
                    uploadMbps = 294f
                    testing = false
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = FluentCyan, contentColor = Color(0xFF041421)),
            shape = CircleShape,
        ) {
            Text(if (testing) "Đang đo..." else "Bắt đầu kiểm tra", fontWeight = FontWeight.Bold)
        }
    }
}
