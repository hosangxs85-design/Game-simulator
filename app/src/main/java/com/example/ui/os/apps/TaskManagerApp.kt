package com.example.ui.os.apps

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SystemTelemetry
import com.example.model.WindowState
import com.example.ui.os.OsAppIconBadge
import com.example.ui.theme.FluentAmber
import com.example.ui.theme.FluentBlue
import com.example.ui.theme.FluentEmerald
import com.example.ui.theme.FluentRose
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalOsPalette

@Composable
fun TaskManagerApp(
    telemetry: SystemTelemetry,
    openWindows: List<WindowState>,
    wifiEnabled: Boolean,
    onEndTask: (instanceId: String) -> Unit,
) {
    val palette = LocalOsPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.windowBg)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Live Telemetry Charts Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TelemetryChartCard(
                label = "CPU",
                valueText = "${telemetry.cpuPercent}%",
                series = telemetry.cpuHistory,
                color = FluentBlue,
                modifier = Modifier.weight(1f),
            )
            TelemetryChartCard(
                label = "RAM",
                valueText = "${telemetry.ramPercent}%",
                series = telemetry.ramHistory,
                color = FluentAmber,
                modifier = Modifier.weight(1f),
            )
            TelemetryChartCard(
                label = if (wifiEnabled) "Wi-Fi" else "Offline",
                valueText = if (wifiEnabled) "${String.format("%.1f", telemetry.netMbps)} Mb" else "0 Mb",
                series = telemetry.netHistory,
                color = if (wifiEnabled) FluentEmerald else FluentRose,
                modifier = Modifier.weight(1f),
            )
        }

        Text(
            text = "Ứng dụng đang chạy (${openWindows.size})",
            style = MaterialTheme.typography.titleSmall,
            color = palette.textPrimary,
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(openWindows, key = { it.instanceId }) { win ->
                Surface(
                    color = palette.surfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OsAppIconBadge(appId = win.appId, size = 28.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(win.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = palette.textPrimary)
                            Text(
                                text = if (win.isMinimized) "Đang thu nhỏ • ~64 MB RAM" else "Đang hoạt động • ~128 MB RAM",
                                fontFamily = JetBrainsMono,
                                fontSize = 10.sp,
                                color = palette.textMuted,
                            )
                        }
                        TextButton(
                            onClick = { onEndTask(win.instanceId) },
                            colors = ButtonDefaults.textButtonColors(contentColor = FluentRose),
                        ) {
                            Text("Kết thúc", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryChartCard(
    label: String,
    valueText: String,
    series: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val palette = LocalOsPalette.current
    Surface(
        color = palette.surfaceElevated,
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                Text(valueText, fontFamily = JetBrainsMono, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color)
            }
            Canvas(modifier = Modifier.fillMaxWidth().height(46.dp)) {
                if (series.size < 2) return@Canvas
                val stepX = size.width / (series.size - 1)
                val linePath = Path()
                val fillPath = Path()
                series.forEachIndexed { idx, v ->
                    val x = idx * stepX
                    val y = size.height - (v.coerceIn(0f, 1f) * size.height)
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, size.height)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                }
                fillPath.lineTo(size.width, size.height)
                fillPath.close()
                drawPath(fillPath, color.copy(alpha = 0.16f))
                drawPath(linePath, color, style = Stroke(width = 2.5f))
                // Grid line
                drawLine(palette.border.copy(alpha = 0.5f), Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), 1f)
            }
        }
    }
}
