package com.example.ui.os.apps

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FileEntryEntity
import com.example.ui.theme.FluentAmber
import com.example.ui.theme.FluentBlue
import com.example.ui.theme.FluentCyan
import com.example.ui.theme.FluentEmerald
import com.example.ui.theme.FluentRose
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalOsPalette
import kotlinx.coroutines.delay
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

@Composable
fun CalcProApp() {
    val palette = LocalOsPalette.current
    var display by remember { mutableStateOf("0") }
    var firstOperand by remember { mutableStateOf<Double?>(null) }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var resetNext by remember { mutableStateOf(false) }

    fun pressDigit(d: String) {
        if (resetNext || display == "0") {
            display = d
            resetNext = false
        } else if (display.length < 12) {
            display += d
        }
    }

    fun compute(a: Double, b: Double, op: String): Double = when (op) {
        "+" -> a + b
        "-" -> a - b
        "×" -> a * b
        "÷" -> if (b != 0.0) a / b else Double.NaN
        else -> b
    }

    fun fmt(v: Double): String = when {
        v.isNaN() -> "Lỗi"
        v == v.toLong().toDouble() -> v.toLong().toString()
        else -> String.format("%.4f", v).trimEnd('0').trimEnd('.')
    }

    fun pressOp(op: String) {
        val cur = display.toDoubleOrNull() ?: 0.0
        if (firstOperand != null && pendingOp != null && !resetNext) {
            val res = compute(firstOperand!!, cur, pendingOp!!)
            display = fmt(res)
            firstOperand = res
        } else {
            firstOperand = cur
        }
        pendingOp = op
        resetNext = true
    }

    val rows = listOf(
        listOf("C", "√", "%", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "-"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "⌫", "="),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.windowBg)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            color = palette.surfaceElevated,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(84.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(14.dp), contentAlignment = Alignment.BottomEnd) {
                Text(
                    text = display,
                    fontFamily = JetBrainsMono,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                )
            }
        }
        rows.forEach { r ->
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                r.forEach { key ->
                    val isOp = key in listOf("÷", "×", "-", "+", "=")
                    Surface(
                        color = when {
                            key == "=" -> palette.accent
                            isOp -> palette.accentSoft
                            else -> palette.surfaceElevated
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable {
                                when (key) {
                                    "C" -> {
                                        display = "0"; firstOperand = null; pendingOp = null; resetNext = false
                                    }
                                    "⌫" -> display = if (display.length > 1) display.dropLast(1) else "0"
                                    "√" -> {
                                        val v = display.toDoubleOrNull() ?: 0.0
                                        display = if (v >= 0) fmt(sqrt(v)) else "Lỗi"
                                        resetNext = true
                                    }
                                    "%" -> {
                                        val v = display.toDoubleOrNull() ?: 0.0
                                        display = fmt(v / 100.0)
                                    }
                                    "." -> if (!display.contains(".")) display += "."
                                    "÷", "×", "-", "+" -> pressOp(key)
                                    "=" -> {
                                        val cur = display.toDoubleOrNull() ?: 0.0
                                        if (firstOperand != null && pendingOp != null) {
                                            display = fmt(compute(firstOperand!!, cur, pendingOp!!))
                                            firstOperand = null
                                            pendingOp = null
                                            resetNext = true
                                        }
                                    }
                                    else -> pressDigit(key)
                                }
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = key,
                                fontFamily = JetBrainsMono,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (key == "=") Color(0xFF041421) else if (isOp) palette.accent else palette.textPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SnakeIdeApp(
    highScore: Int,
    onNewHighScore: (Int) -> Unit,
) {
    val grid = 14
    var snake by remember { mutableStateOf(listOf(7 to 7, 6 to 7, 5 to 7)) }
    var dir by remember { mutableStateOf(1 to 0) }
    var food by remember { mutableStateOf(10 to 5) }
    var score by remember { mutableIntStateOf(0) }
    var gameOver by remember { mutableStateOf(false) }

    fun reset() {
        snake = listOf(7 to 7, 6 to 7, 5 to 7)
        dir = 1 to 0
        food = Random.nextInt(grid) to Random.nextInt(grid)
        score = 0
        gameOver = false
    }

    LaunchedEffect(gameOver) {
        while (!gameOver) {
            delay(175)
            val head = snake.first()
            val next = ((head.first + dir.first + grid) % grid) to ((head.second + dir.second + grid) % grid)
            if (next in snake) {
                gameOver = true
                onNewHighScore(score)
                break
            }
            val grown = listOf(next) + snake
            if (next == food) {
                score += 10
                onNewHighScore(score)
                food = generateSequence { Random.nextInt(grid) to Random.nextInt(grid) }.first { it !in grown }
                snake = grown
            } else {
                snake = grown.dropLast(1)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090E16))
            .focusable()
            .onKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown) {
                    when (ev.key) {
                        Key.W, Key.DirectionUp -> if (dir.second == 0) dir = 0 to -1
                        Key.S, Key.DirectionDown -> if (dir.second == 0) dir = 0 to 1
                        Key.A, Key.DirectionLeft -> if (dir.first == 0) dir = -1 to 0
                        Key.D, Key.DirectionRight -> if (dir.first == 0) dir = 1 to 0
                        else -> return@onKeyEvent false
                    }
                    true
                } else false
            }
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("SCORE: $score", fontFamily = JetBrainsMono, color = FluentEmerald, fontWeight = FontWeight.Bold)
            Text("HIGH: $highScore", fontFamily = JetBrainsMono, color = FluentAmber, fontWeight = FontWeight.Bold)
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .aspectRatio(1f)
                .border(1.dp, FluentEmerald.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                .background(Color(0xFF0D1420), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                val cell = size.width / grid
                // Food
                drawCircle(
                    color = FluentRose,
                    radius = cell * 0.4f,
                    center = Offset((food.first + 0.5f) * cell, (food.second + 0.5f) * cell),
                )
                // Snake
                snake.forEachIndexed { idx, (gx, gy) ->
                    drawRoundRect(
                        color = if (idx == 0) FluentCyan else FluentEmerald,
                        topLeft = Offset(gx * cell + 2f, gy * cell + 2f),
                        size = Size(cell - 4f, cell - 4f),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                }
            }

            if (gameOver) {
                Surface(color = Color(0xDD0A0F18), shape = RoundedCornerShape(12.dp)) {
                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("GAME OVER", fontFamily = JetBrainsMono, color = FluentRose, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Spacer(Modifier.height(6.dp))
                        Button(onClick = ::reset) {
                            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                            Text(" Chơi lại")
                        }
                    }
                }
            }
        }

        // Touch D-Pad
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(onClick = { if (dir.second == 0) dir = 0 to -1 }) {
                Icon(Icons.Rounded.ArrowUpward, "Lên", tint = FluentEmerald)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                IconButton(onClick = { if (dir.first == 0) dir = -1 to 0 }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Trái", tint = FluentEmerald)
                }
                IconButton(onClick = { if (dir.second == 0) dir = 0 to 1 }) {
                    Icon(Icons.Rounded.ArrowDownward, "Xuống", tint = FluentEmerald)
                }
                IconButton(onClick = { if (dir.first == 0) dir = 1 to 0 }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Phải", tint = FluentEmerald)
                }
            }
        }
    }
}

@Composable
fun MusicVibeApp() {
    val palette = LocalOsPalette.current
    val tracks = listOf(
        "Midnight Compile" to "Lo-Fi Synth • 3:42",
        "Rain on Window" to "Ambient Beats • 4:15",
        "Kotlin Flow State" to "Deep Focus • 5:01",
    )
    var trackIdx by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(true) }
    var phase by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            delay(80)
            phase += 0.32f
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1320))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("MUSIC VIBE • LO-FI DECK", fontFamily = JetBrainsMono, fontSize = 11.sp, color = FluentRose)
        Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
            val barCount = 16
            val gap = 8f
            val barW = (size.width - gap * (barCount - 1)) / barCount
            for (i in 0 until barCount) {
                val amp = if (isPlaying) (0.28f + 0.68f * kotlin.math.abs(sin(phase + i * 0.52f))) else 0.12f
                val h = size.height * amp
                drawRoundRect(
                    color = if (i % 2 == 0) FluentRose else FluentCyan,
                    topLeft = Offset(i * (barW + gap), size.height - h),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(6f, 6f),
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(tracks[trackIdx].first, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
            Text(tracks[trackIdx].second, style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { trackIdx = (trackIdx - 1 + tracks.size) % tracks.size }) {
                Icon(Icons.Rounded.SkipPrevious, "Trước", tint = Color.White)
            }
            Surface(
                color = FluentRose,
                shape = CircleShape,
                modifier = Modifier
                    .size(54.dp)
                    .clickable { isPlaying = !isPlaying },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Phát / Tạm dừng", tint = Color.White)
                }
            }
            IconButton(onClick = { trackIdx = (trackIdx + 1) % tracks.size }) {
                Icon(Icons.Rounded.SkipNext, "Tiếp", tint = Color.White)
            }
        }
    }
}

@Composable
fun GitPulseApp(files: List<FileEntryEntity>) {
    val palette = LocalOsPalette.current
    var commitMsg by remember { mutableStateOf("feat: update workspace") }
    var commits by remember {
        mutableStateOf(
            listOf(
                "a8f2c10 • init: khởi tạo cấu trúc DevRoom OS",
                "d44b912 • feat: thêm Hello.kt và index.html",
            )
        )
    }

    val projectFiles = remember(files) { files.filter { !it.isTrashed && !it.isFolder && it.parentPath.contains("Projects") } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.windowBg)
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("GitPulse • branch: main", fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, color = palette.accent)
        Surface(color = palette.surfaceElevated, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Tệp đang theo dõi (${projectFiles.size})", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                projectFiles.forEach {
                    Text("M  ${it.name}", fontFamily = JetBrainsMono, fontSize = 11.sp, color = FluentAmber)
                }
            }
        }
        OutlinedTextField(
            value = commitMsg,
            onValueChange = { commitMsg = it },
            label = { Text("Commit message") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                if (commitMsg.isNotBlank()) {
                    val hash = Integer.toHexString(commitMsg.hashCode()).take(7)
                    commits = listOf("$hash • $commitMsg") + commits
                    commitMsg = ""
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = FluentEmerald, contentColor = Color(0xFF042114)),
        ) {
            Text("Commit & Push (giả lập)", fontWeight = FontWeight.Bold)
        }
        Text("Lịch sử Commit", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
        commits.forEach { c ->
            Text(c, fontFamily = JetBrainsMono, fontSize = 11.sp, color = palette.textSecondary)
        }
    }
}

@Composable
fun MdNotesApp(files: List<FileEntryEntity>, initialFileId: Long?) {
    val palette = LocalOsPalette.current
    val mdFiles = remember(files) { files.filter { !it.isTrashed && !it.isFolder && it.name.endsWith(".md") } }
    val active = mdFiles.firstOrNull { it.id == initialFileId } ?: mdFiles.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.surfaceElevated)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(active?.name ?: "Chưa có tệp Markdown", fontFamily = JetBrainsMono, fontSize = 11.sp, color = palette.accent)
        (active?.content ?: "# Ghi chú trống\nTạo tệp .md trong Documents để xem tại đây.").lines().forEach { line ->
            when {
                line.startsWith("# ") -> Text(line.removePrefix("# "), style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                line.startsWith("## ") -> Text(line.removePrefix("## "), style = MaterialTheme.typography.titleMedium, color = palette.accent, fontWeight = FontWeight.SemiBold)
                line.startsWith("- ") -> Text("• ${line.removePrefix("- ")}", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                else -> Text(line, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            }
        }
    }
}
