package com.example.ui.os

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.WindowState
import com.example.ui.theme.LocalOsPalette
import kotlin.math.roundToInt

enum class SnapZone {
    LEFT_HALF,
    RIGHT_HALF,
    LEFT_TWO_THIRDS,
    RIGHT_THIRD,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    MAXIMIZE,
}

private val WinCloseRed = Color(0xFFC42B1C)

@Composable
fun OsWindowFrame(
    window: WindowState,
    isActive: Boolean,
    isLandscape: Boolean,
    desktopWidth: Dp,
    desktopHeight: Dp,
    onFocus: () -> Unit,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onSnapToZone: (SnapZone) -> Unit,
    onSnapPreview: (SnapZone?) -> Unit,
    onClose: () -> Unit,
    onMove: (dxDp: Float, dyDp: Float) -> Unit,
    onResize: (dwDp: Float, dhDp: Float) -> Unit,
    onTitleLongPress: (globalPos: Offset) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val palette = LocalOsPalette.current
    val density = LocalDensity.current
    var snapMenuOpen by remember { mutableStateOf(false) }

    // Fluid macOS interruptible spring entrance & focus animations
    var appeared by remember(window.instanceId) { mutableStateOf(false) }
    LaunchedEffect(window.instanceId) { appeared = true }

    val openScale by animateFloatAsState(
        targetValue = if (!appeared) 0.90f else if (isActive || window.isMaximized) 1f else 0.994f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
        label = "win_scale",
    )
    val openAlpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(160),
        label = "win_alpha",
    )
    val openTranslateY by animateFloatAsState(
        targetValue = if (appeared) 0f else 22f,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
        label = "win_ty",
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (window.isMaximized) 0.dp else 11.dp,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMedium),
        label = "win_corner",
    )
    val shadowElevation by animateDpAsState(
        targetValue = when {
            window.isMaximized -> 0.dp
            isActive -> 22.dp
            else -> 8.dp
        },
        animationSpec = tween(160),
        label = "win_shadow",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isActive) palette.borderStrong else palette.border,
        animationSpec = tween(150),
        label = "win_border",
    )

    val titleBarHeight = if (isLandscape) 28.dp else 32.dp
    val shape = RoundedCornerShape(cornerRadius)
    val frameModifier = if (window.isMaximized) {
        Modifier.fillMaxSize()
    } else {
        val w = window.widthDp.dp.coerceAtMost(desktopWidth - 4.dp).coerceAtLeast(240.dp)
        val h = window.heightDp.dp.coerceAtMost(desktopHeight - 4.dp).coerceAtLeast(168.dp)
        val clampedX = window.xDp.coerceIn(0f, (desktopWidth.value - w.value).coerceAtLeast(0f))
        val clampedY = window.yDp.coerceIn(0f, (desktopHeight.value - h.value).coerceAtLeast(0f))
        Modifier
            .offset {
                val xPx = with(density) { clampedX.dp.toPx() }
                val yPx = with(density) { clampedY.dp.toPx() }
                IntOffset(xPx.roundToInt(), yPx.roundToInt())
            }
            .width(w)
            .height(h)
    }

    Surface(
        shape = shape,
        color = palette.windowBg,
        modifier = frameModifier
            .graphicsLayer {
                scaleX = openScale
                scaleY = openScale
                alpha = openAlpha
                translationY = openTranslateY
            }
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.34f),
                spotColor = Color.Black.copy(alpha = 0.40f),
            )
            .border(
                width = if (window.isMaximized) 0.dp else 0.9.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = if (isActive) 0.36f else 0.16f), borderColor)
                ),
                shape = shape,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFocus,
            )
            .testTag("window_${window.appId.key}"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // 50/50 Hybrid Title Bar: sleek frosted slim bar + Win11 right controls + Snap Layouts
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(titleBarHeight)
                        .background(if (isActive) palette.windowHeader else palette.windowSidebar)
                        .pointerInput(window.instanceId, window.isMaximized, desktopWidth) {
                            detectTapGestures(
                                onTap = { onFocus() },
                                onDoubleTap = { onToggleMaximize() },
                                onLongPress = { offset ->
                                    onFocus()
                                    val gx = with(density) { (if (window.isMaximized) 0f else window.xDp).dp.toPx() } + offset.x
                                    val gy = with(density) { (if (window.isMaximized) 0f else window.yDp).dp.toPx() } + offset.y
                                    onTitleLongPress(Offset(gx, gy))
                                },
                            )
                        }
                        .pointerInput(window.instanceId, window.isMaximized, desktopWidth) {
                            if (!window.isMaximized) {
                                var lastZone: SnapZone? = null
                                val edgePx = with(density) { 18.dp.toPx() }
                                val deskWPx = with(density) { desktopWidth.toPx() }
                                detectDragGestures(
                                    onDragStart = { onFocus() },
                                    onDragEnd = {
                                        lastZone?.let { onSnapToZone(it) }
                                        lastZone = null
                                        onSnapPreview(null)
                                    },
                                    onDragCancel = {
                                        lastZone = null
                                        onSnapPreview(null)
                                    },
                                ) { change, dragAmount ->
                                    change.consume()
                                    with(density) {
                                        onMove(dragAmount.x.toDp().value, dragAmount.y.toDp().value)
                                    }
                                    val approxX = with(density) { window.xDp.dp.toPx() } + change.position.x
                                    val approxY = with(density) { window.yDp.dp.toPx() } + change.position.y
                                    val detected = when {
                                        approxY <= edgePx * 0.85f -> SnapZone.MAXIMIZE
                                        approxX <= edgePx -> SnapZone.LEFT_HALF
                                        approxX >= deskWPx - edgePx -> SnapZone.RIGHT_HALF
                                        else -> null
                                    }
                                    if (detected != lastZone) {
                                        lastZone = detected
                                        onSnapPreview(detected)
                                    }
                                }
                            }
                        }
                        .padding(start = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OsAppIconBadge(appId = window.appId, size = if (isLandscape) 14.dp else 16.dp)
                        Text(
                            text = window.title,
                            fontSize = if (isLandscape) 10.2.sp else 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isActive) palette.textPrimary else palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Right Windows 11 Controls (—  □/Snap  ×) with red close accent
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .testTag("win_min_${window.appId.key}")
                                .size(width = 34.dp, height = titleBarHeight)
                                .clickable(onClick = onMinimize),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Remove, "Thu nhỏ", tint = palette.textSecondary, modifier = Modifier.size(13.dp))
                        }

                        Box {
                            Box(
                                modifier = Modifier
                                    .testTag("win_max_${window.appId.key}")
                                    .size(width = 34.dp, height = titleBarHeight)
                                    .pointerInput(Unit) {
                                        detectTapGestures(
                                            onTap = { onToggleMaximize() },
                                            onLongPress = { snapMenuOpen = true },
                                        )
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    if (window.isMaximized) Icons.Rounded.FilterNone else Icons.Rounded.CropSquare,
                                    if (window.isMaximized) "Khôi phục" else "Phóng to / Snap Layouts",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(11.5.dp),
                                )
                            }

                            // Authentic Windows 11 Snap Layouts Dropdown
                            DropdownMenu(expanded = snapMenuOpen, onDismissRequest = { snapMenuOpen = false }) {
                                SnapLayoutsMenuContent(
                                    onPick = { zone ->
                                        snapMenuOpen = false
                                        onSnapToZone(zone)
                                    },
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .testTag("win_close_${window.appId.key}")
                                .size(width = 38.dp, height = titleBarHeight)
                                .background(if (isActive) WinCloseRed.copy(alpha = 0.08f) else Color.Transparent)
                                .clickable(onClick = onClose),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                "Đóng cửa sổ",
                                tint = if (isActive) WinCloseRed else palette.textMuted,
                                modifier = Modifier.size(13.5.dp),
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 0.6.dp, color = palette.border)

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    content()
                }
            }

            // Bottom-Right Resize Grip
            if (!window.isMaximized) {
                Canvas(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(20.dp)
                        .pointerInput(window.instanceId) {
                            detectDragGestures(onDragStart = { onFocus() }) { change, dragAmount ->
                                change.consume()
                                with(density) { onResize(dragAmount.x.toDp().value, dragAmount.y.toDp().value) }
                            }
                        }
                ) {
                    val col = palette.textMuted.copy(alpha = 0.58f)
                    drawLine(col, Offset(size.width - 5f, size.height - 13f), Offset(size.width - 13f, size.height - 5f), 1.6f)
                    drawLine(col, Offset(size.width - 5f, size.height - 9f), Offset(size.width - 9f, size.height - 5f), 1.6f)
                }
            }
        }
    }
}

@Composable
private fun SnapLayoutsMenuContent(onPick: (SnapZone) -> Unit) {
    val palette = LocalOsPalette.current
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Snap Layouts (Chia màn hình)", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = palette.textSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SnapThumb(label = "50 / 50") {
                Row(Modifier.fillMaxSize().padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    SnapPane(Modifier.weight(1f)) { onPick(SnapZone.LEFT_HALF) }
                    SnapPane(Modifier.weight(1f)) { onPick(SnapZone.RIGHT_HALF) }
                }
            }
            SnapThumb(label = "66 / 34") {
                Row(Modifier.fillMaxSize().padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    SnapPane(Modifier.weight(2f)) { onPick(SnapZone.LEFT_TWO_THIRDS) }
                    SnapPane(Modifier.weight(1f)) { onPick(SnapZone.RIGHT_THIRD) }
                }
            }
            SnapThumb(label = "2×2") {
                Column(Modifier.fillMaxSize().padding(3.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        SnapPane(Modifier.weight(1f)) { onPick(SnapZone.TOP_LEFT) }
                        SnapPane(Modifier.weight(1f)) { onPick(SnapZone.TOP_RIGHT) }
                    }
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        SnapPane(Modifier.weight(1f)) { onPick(SnapZone.BOTTOM_LEFT) }
                        SnapPane(Modifier.weight(1f)) { onPick(SnapZone.BOTTOM_RIGHT) }
                    }
                }
            }
        }
        Surface(
            color = palette.accentSoft,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier.fillMaxWidth().clickable { onPick(SnapZone.MAXIMIZE) },
        ) {
            Text(
                "Phóng to toàn màn hình",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                color = palette.accent,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
private fun SnapThumb(label: String, content: @Composable () -> Unit) {
    val palette = LocalOsPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(
            modifier = Modifier
                .size(width = 64.dp, height = 40.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(palette.surfaceSubtle)
                .border(0.7.dp, palette.borderStrong, RoundedCornerShape(5.dp)),
        ) {
            content()
        }
        Text(label, fontSize = 8.sp, color = palette.textMuted)
    }
}

@Composable
private fun SnapPane(modifier: Modifier, onClick: () -> Unit) {
    val palette = LocalOsPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(2.5.dp))
            .background(palette.accent.copy(alpha = 0.25f))
            .border(0.6.dp, palette.accent.copy(alpha = 0.7f), RoundedCornerShape(2.5.dp))
            .clickable(onClick = onClick),
    )
}
