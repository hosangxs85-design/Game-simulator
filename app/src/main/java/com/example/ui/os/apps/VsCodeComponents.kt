package com.example.ui.os.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMono

@Immutable
data class VsCodePalette(
    val isDark: Boolean,
    val titleBar: Color,
    val activityBar: Color,
    val sideBar: Color,
    val editorBg: Color,
    val panelBg: Color,
    val tabBar: Color,
    val tabActive: Color,
    val tabInactive: Color,
    val border: Color,
    val activeLine: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val statusBar: Color,
    val statusBarRun: Color,
    val keyBarBg: Color,
    val keyBg: Color,
    val keyActive: Color,
)

val VsCodeDarkPalette = VsCodePalette(
    isDark = true,
    titleBar = Color(0xFF323233),
    activityBar = Color(0xFF333333),
    sideBar = Color(0xFF252526),
    editorBg = Color(0xFF1E1E1E),
    panelBg = Color(0xFF181818),
    tabBar = Color(0xFF252526),
    tabActive = Color(0xFF1E1E1E),
    tabInactive = Color(0xFF2D2D2D),
    border = Color(0xFF3C3C3C),
    activeLine = Color(0xFF2A2D2E),
    textPrimary = Color(0xFFCCCCCC),
    textSecondary = Color(0xFF9D9D9D),
    textMuted = Color(0xFF6E6E6E),
    accent = Color(0xFF007ACC),
    statusBar = Color(0xFF007ACC),
    statusBarRun = Color(0xFF16825D),
    keyBarBg = Color(0xFF1F1F20),
    keyBg = Color(0xFF2D2D30),
    keyActive = Color(0xFF0E639C),
)

val VsCodeLightPalette = VsCodePalette(
    isDark = false,
    titleBar = Color(0xFFDDDDDD),
    activityBar = Color(0xFF2C2C2C),
    sideBar = Color(0xFFF3F3F3),
    editorBg = Color(0xFFFFFFFF),
    panelBg = Color(0xFFF8F8F8),
    tabBar = Color(0xFFECECEC),
    tabActive = Color(0xFFFFFFFF),
    tabInactive = Color(0xFFE5E5E5),
    border = Color(0xFFD4D4D4),
    activeLine = Color(0xFFF0F4F8),
    textPrimary = Color(0xFF24292F),
    textSecondary = Color(0xFF57606A),
    textMuted = Color(0xFF8C959F),
    accent = Color(0xFF0066B8),
    statusBar = Color(0xFF007ACC),
    statusBarRun = Color(0xFF16825D),
    keyBarBg = Color(0xFFE5E7EB),
    keyBg = Color(0xFFFFFFFF),
    keyActive = Color(0xFF0066B8),
)

@Composable
fun VsActivityIcon(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    vs: VsCodePalette,
    tag: String? = null,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .width(36.dp)
            .height(38.dp)
            .let { if (tag != null) it.testTag(tag) else it }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(2.dp)
                    .height(26.dp)
                    .background(Color.White),
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) Color.White else Color(0xFF858585),
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
fun VsCodeMinimap(
    code: String,
    errorLine: Int?,
    vs: VsCodePalette,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .width(48.dp)
            .fillMaxHeight()
            .background(vs.editorBg)
            .padding(vertical = 6.dp, horizontal = 4.dp),
    ) {
        val lines = code.lines().take(90)
        val step = 4f
        lines.forEachIndexed { idx, line ->
            val y = idx * step
            if (y > size.height - 2f) return@forEachIndexed
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEachIndexed
            val indent = line.takeWhile { it == ' ' || it == '\t' }.length.coerceAtMost(16) * 0.8f
            val len = (trimmed.length * 0.7f).coerceIn(3f, size.width - indent)
            val color = when {
                errorLine != null && idx + 1 == errorLine -> Color(0xFFFB7185)
                trimmed.startsWith("#") || trimmed.startsWith("//") -> Color(0xFF6A9955).copy(alpha = 0.65f)
                trimmed.startsWith("def ") || trimmed.startsWith("class ") || trimmed.startsWith("fun ") -> Color(0xFF4EC9B0).copy(alpha = 0.75f)
                trimmed.startsWith("import ") || trimmed.startsWith("from ") || trimmed.startsWith("return") -> Color(0xFFC586C0).copy(alpha = 0.65f)
                else -> vs.textSecondary.copy(alpha = 0.42f)
            }
            drawRect(
                color = color,
                topLeft = Offset(indent, y),
                size = Size(len, 2f),
            )
        }
    }
}

/**
 * Mobile-only hardware key helper bar (Ctrl, Shift, Alt, Tab, Esc, arrows, coding symbols).
 * Strictly hidden when the user is on PC / keyboard mode or has a physical keyboard attached.
 */
@Composable
fun MobileKeyHelperBar(
    vs: VsCodePalette,
    ctrlActive: Boolean,
    shiftActive: Boolean,
    altActive: Boolean,
    onToggleCtrl: () -> Unit,
    onToggleShift: () -> Unit,
    onToggleAlt: () -> Unit,
    onEsc: () -> Unit,
    onTab: () -> Unit,
    onArrow: (dir: String) -> Unit,
    onHomeEnd: (isEnd: Boolean) -> Unit,
    onKeyChar: (String) -> Unit,
    onCtrlShortcut: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(vs.keyBarBg)
            .border(0.5.dp, vs.border)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 5.dp, vertical = 4.dp)
            .testTag("mobile_key_helper_bar"),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HelperKey("ESC", vs, onClick = onEsc)
        HelperKey("TAB", vs, onClick = onTab)
        HelperKey("CTRL", vs, active = ctrlActive, onClick = onToggleCtrl, tag = "helper_ctrl_key")
        HelperKey("SHIFT", vs, active = shiftActive, onClick = onToggleShift, tag = "helper_shift_key")
        HelperKey("ALT", vs, active = altActive, onClick = onToggleAlt)

        if (ctrlActive) {
            // Live Ctrl shortcut buttons when Ctrl is armed
            listOf("A", "Z", "Y", "C", "X", "V", "D", "/", "R").forEach { k ->
                HelperKey("^$k", vs, active = false, onClick = { onCtrlShortcut(k) })
            }
        } else {
            HelperKey("←", vs, onClick = { onArrow("left") })
            HelperKey("↓", vs, onClick = { onArrow("down") })
            HelperKey("↑", vs, onClick = { onArrow("up") })
            HelperKey("→", vs, onClick = { onArrow("right") })
            HelperKey("HOME", vs, onClick = { onHomeEnd(false) })
            HelperKey("END", vs, onClick = { onHomeEnd(true) })

            val symbols = if (shiftActive) {
                listOf("!", "@", "#", "$", "%", "^", "&", "*", "(", ")", "_", "+", "{", "}", ":", "\"", "<", ">", "?", "|", "~")
            } else {
                listOf("(", ")", "[", "]", "{", "}", ":", "=", "\"", "'", "_", "#", "+", "-", "*", "/", ",", ".", ";", "\\")
            }
            symbols.forEach { sym ->
                HelperKey(sym, vs, onClick = { onKeyChar(sym) })
            }
        }
    }
}

@Composable
private fun HelperKey(
    label: String,
    vs: VsCodePalette,
    active: Boolean = false,
    tag: String? = null,
    onClick: () -> Unit,
) {
    Surface(
        color = if (active) vs.keyActive else vs.keyBg,
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(
            width = 0.6.dp,
            color = if (active) Color(0xFF38BDF8) else vs.border,
        ),
        modifier = Modifier
            .let { if (tag != null) it.testTag(tag) else it }
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMono,
            fontSize = 10.sp,
            fontWeight = if (active || label.length > 1) FontWeight.SemiBold else FontWeight.Medium,
            color = if (active) Color.White else vs.textPrimary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
        )
    }
}
