package com.example.ui.os.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FileEntryEntity
import com.example.data.OsSeedData
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalOsPalette

@Composable
fun NotepadApp(
    files: List<FileEntryEntity>,
    initialFileId: Long?,
    onSaveFile: (FileEntryEntity, String) -> Unit,
    onCreateNoteFile: (parentPath: String, name: String, content: String) -> Unit,
) {
    val palette = LocalOsPalette.current
    val textFiles = remember(files) {
        files.filter { !it.isTrashed && !it.isFolder }
    }
    var selectedId by remember {
        mutableStateOf(
            initialFileId ?: textFiles.firstOrNull { it.name == "welcome.txt" }?.id ?: textFiles.firstOrNull()?.id
        )
    }
    val activeFile = textFiles.firstOrNull { it.id == selectedId }
    var text by remember(activeFile?.id) { mutableStateOf(activeFile?.content.orEmpty()) }
    var fontSizeSp by remember { mutableFloatStateOf(14f) }

    LaunchedEffect(initialFileId) {
        if (initialFileId != null) selectedId = initialFileId
    }

    LaunchedEffect(activeFile?.id) {
        if (activeFile != null) text = activeFile.content
    }

    Column(modifier = Modifier.fillMaxSize().background(palette.surfaceElevated)) {
        // Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surfaceSubtle)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                textFiles.take(8).forEach { file ->
                    val active = file.id == activeFile?.id
                    Surface(
                        color = if (active) palette.accentSoft else palette.surfaceElevated,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.clickable { selectedId = file.id },
                    ) {
                        Text(
                            text = file.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) palette.accent else palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            IconButton(onClick = { fontSizeSp = (fontSizeSp - 1f).coerceAtLeast(10f) }) {
                Icon(Icons.Rounded.Remove, "Giảm cỡ chữ", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = { fontSizeSp = (fontSizeSp + 1f).coerceAtMost(24f) }) {
                Icon(Icons.Rounded.Add, "Tăng cỡ chữ", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
            }
            Button(
                onClick = {
                    if (activeFile != null) onSaveFile(activeFile, text)
                    else onCreateNoteFile(OsSeedData.DOCUMENTS_PATH, "note_${System.currentTimeMillis() % 1000}.txt", text)
                },
                modifier = Modifier.testTag("notepad_save_button"),
            ) {
                Icon(Icons.Rounded.Save, null, modifier = Modifier.size(16.dp))
                Text(" Lưu", fontSize = 12.sp)
            }
        }

        HorizontalDivider(color = palette.border)

        BasicTextField(
            value = text,
            onValueChange = { text = it },
            textStyle = TextStyle(
                fontFamily = JetBrainsMono,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.48f).sp,
                color = palette.textPrimary,
            ),
            cursorBrush = SolidColor(palette.accent),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
        )

        HorizontalDivider(color = palette.border)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surfaceSubtle)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Dòng: ${text.lines().size}  |  Ký tự: ${text.length}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
            )
            Text(
                text = "UTF-8 • ${fontSizeSp.toInt()}sp",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
            )
        }
    }
}
