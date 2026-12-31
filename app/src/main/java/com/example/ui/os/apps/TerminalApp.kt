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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TerminalLine
import com.example.ui.theme.FluentCyan
import com.example.ui.theme.FluentEmerald
import com.example.ui.theme.FluentRose
import com.example.ui.theme.JetBrainsMono

@Composable
fun TerminalApp(
    cwd: String,
    lines: List<TerminalLine>,
    commandHistory: List<String>,
    onRunCommand: (String) -> Unit,
) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) {
            listState.animateScrollToItem(lines.lastIndex)
        }
    }

    val quickChips = listOf("help", "dir", "neofetch", "ipconfig", "ping search.dev", "apps", "cls")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0F14))
            .padding(10.dp),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(lines, key = { it.id }) { line ->
                val color = when (line.kind) {
                    TerminalLine.Kind.COMMAND -> Color(0xFFFFFFFF)
                    TerminalLine.Kind.ERROR -> FluentRose
                    TerminalLine.Kind.SUCCESS -> FluentEmerald
                    TerminalLine.Kind.INFO -> FluentCyan
                    TerminalLine.Kind.OUTPUT -> Color(0xFFCBD5E1)
                }
                Text(
                    text = line.text,
                    fontFamily = JetBrainsMono,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = color,
                )
            }
        }

        // Quick Command Chips for mobile ease
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            quickChips.forEach { chip ->
                Surface(
                    color = Color(0xFF17222E),
                    shape = RoundedCornerShape(6.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF283A4E)),
                    modifier = Modifier.clickable { onRunCommand(chip) },
                ) {
                    Text(
                        text = chip,
                        fontFamily = JetBrainsMono,
                        fontSize = 10.sp,
                        color = FluentCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    )
                }
            }
            if (commandHistory.isNotEmpty()) {
                commandHistory.take(3).forEach { hist ->
                    Surface(
                        color = Color(0xFF1E293B),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.clickable { input = hist },
                    ) {
                        Text(
                            text = "↺ $hist",
                            fontFamily = JetBrainsMono,
                            fontSize = 10.sp,
                            color = Color(0xFF94A3B8),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }

        // Prompt Input Line
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF111821), RoundedCornerShape(8.dp))
                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${cwd.substringAfterLast('\\').ifBlank { "C:" }}>",
                fontFamily = JetBrainsMono,
                fontSize = 12.sp,
                color = FluentEmerald,
            )
            Spacer(Modifier.width(6.dp))
            BasicTextField(
                value = input,
                onValueChange = { input = it },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = JetBrainsMono,
                    fontSize = 12.sp,
                    color = Color.White,
                ),
                cursorBrush = SolidColor(FluentCyan),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (input.isNotBlank()) {
                            onRunCommand(input)
                            input = ""
                        }
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("terminal_input"),
            )
            IconButton(
                onClick = {
                    if (input.isNotBlank()) {
                        onRunCommand(input)
                        input = ""
                    }
                },
                modifier = Modifier.testTag("terminal_send_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, "Chạy lệnh", tint = FluentCyan, modifier = Modifier.size(18.dp))
            }
        }
    }
}
