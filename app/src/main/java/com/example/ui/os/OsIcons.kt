package com.example.ui.os

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.compose.material.icons.rounded.NorthEast
import com.example.R
import com.example.model.AppId

/**
 * Windows 11 x macOS glass 4-pane Start button mark with subtle diagonal sky-to-cobalt gradient.
 */
@Composable
fun HybridWinLogo(
    size: Dp = 18.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val gap = w * 0.09f
        val cell = (w - gap) / 2f
        val radius = androidx.compose.ui.geometry.CornerRadius(cell * 0.18f, cell * 0.18f)
        val brush = Brush.linearGradient(
            colors = listOf(Color(0xFF38BDF8), Color(0xFF0078D4), Color(0xFF005FB8)),
            start = Offset.Zero,
            end = Offset(w, h),
        )
        drawRoundRect(brush, Offset(0f, 0f), androidx.compose.ui.geometry.Size(cell, cell), radius)
        drawRoundRect(brush, Offset(cell + gap, 0f), androidx.compose.ui.geometry.Size(cell, cell), radius)
        drawRoundRect(brush, Offset(0f, cell + gap), androidx.compose.ui.geometry.Size(cell, cell), radius)
        drawRoundRect(brush, Offset(cell + gap, cell + gap), androidx.compose.ui.geometry.Size(cell, cell), radius)
    }
}

/**
 * Minimalist macOS-inspired studio brand mark (sleek rounded cat-ear silhouette inside soft squircle)
 * kept for hybrid branding.
 */
@Composable
fun MacStudioLogo(
    size: Dp = 18.dp,
    tint: Color = Color.White,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            // Left ear -> crown -> right ear -> rounded face base
            moveTo(w * 0.16f, h * 0.56f)
            lineTo(w * 0.18f, h * 0.14f)
            lineTo(w * 0.40f, h * 0.34f)
            lineTo(w * 0.60f, h * 0.34f)
            lineTo(w * 0.82f, h * 0.14f)
            lineTo(w * 0.84f, h * 0.56f)
            cubicTo(w * 0.84f, h * 0.84f, w * 0.68f, h * 0.90f, w * 0.50f, h * 0.90f)
            cubicTo(w * 0.32f, h * 0.90f, w * 0.16f, h * 0.84f, w * 0.16f, h * 0.56f)
            close()
        }
        drawPath(path, color = tint)
        // Minimal sparkle dot cutout feel
        drawCircle(
            color = Color.Black.copy(alpha = 0.25f),
            radius = w * 0.055f,
            center = Offset(w * 0.50f, h * 0.60f),
        )
    }
}

fun appIconVector(appId: AppId): ImageVector = when (appId) {
    AppId.EXPLORER -> Icons.Rounded.Folder
    AppId.CODE_STUDIO -> Icons.Rounded.Code
    AppId.EDGENET -> Icons.Rounded.Language
    AppId.DEV_STORE -> Icons.Rounded.ShoppingBag
    AppId.TERMINAL -> Icons.Rounded.Terminal
    AppId.NOTEPAD -> Icons.Rounded.Description
    AppId.TASK_MANAGER -> Icons.Rounded.MonitorHeart
    AppId.SETTINGS -> Icons.Rounded.Settings
    AppId.RECYCLE_BIN -> Icons.Rounded.DeleteOutline
    AppId.CALC_PRO -> Icons.Rounded.Calculate
    AppId.SNAKE_IDE -> Icons.Rounded.SportsEsports
    AppId.MUSIC_VIBE -> Icons.Rounded.Equalizer
    AppId.GIT_PULSE -> Icons.Rounded.Workspaces
    AppId.MD_NOTES -> Icons.Rounded.MenuBook
    AppId.LINUX_VM -> Icons.Rounded.DesktopWindows
}

fun appIconGradient(appId: AppId): List<Color> = when (appId) {
    AppId.EXPLORER -> listOf(Color(0xFF60A5FA), Color(0xFF2563EB))
    AppId.CODE_STUDIO -> listOf(Color(0xFF38BDF8), Color(0xFF1D4ED8))
    AppId.EDGENET -> listOf(Color(0xFFFFFFFF), Color(0xFFEFF6FF))
    AppId.DEV_STORE -> listOf(Color(0xFF60A5FA), Color(0xFF4F46E5))
    AppId.TERMINAL -> listOf(Color(0xFF27272A), Color(0xFF09090B))
    AppId.NOTEPAD -> listOf(Color(0xFFFDE047), Color(0xFFF59E0B))
    AppId.TASK_MANAGER -> listOf(Color(0xFF34D399), Color(0xFF059669))
    AppId.SETTINGS -> listOf(Color(0xFF94A3B8), Color(0xFF475569))
    AppId.RECYCLE_BIN -> listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8))
    AppId.CALC_PRO -> listOf(Color(0xFFFB923C), Color(0xFFEA580C))
    AppId.SNAKE_IDE -> listOf(Color(0xFF34D399), Color(0xFF047857))
    AppId.MUSIC_VIBE -> listOf(Color(0xFFFB7185), Color(0xFFE11D48))
    AppId.GIT_PULSE -> listOf(Color(0xFFFB923C), Color(0xFFDC2626))
    AppId.MD_NOTES -> listOf(Color(0xFFC4B5FD), Color(0xFF7C3AED))
    AppId.LINUX_VM -> listOf(Color(0xFF10B981), Color(0xFF0F766E))
}

@Composable
fun OsAppIconBadge(
    appId: AppId,
    size: Dp = 44.dp,
    isShortcut: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(size * 0.24f)

    Box(modifier = modifier.size(size)) {
        if (appId == AppId.EDGENET) {
            val previewPainter = if (LocalInspectionMode.current) {
                painterResource(R.drawable.img_cat_chrome_icon_1798544140461)
            } else null
            Box(
                modifier = Modifier
                    .size(size)
                    .shadow(if (size >= 24.dp) 3.dp else 1.dp, shape)
                    .clip(shape)
                    .background(Color.White)
                    .border(0.6.dp, Color.Black.copy(alpha = 0.08f), shape),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = R.drawable.img_cat_chrome_icon_1798544140461,
                    contentDescription = "Cat Chrome",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(size * 1.18f),
                )
            }
        } else {
            val colors = appIconGradient(appId)
            val iconColor = when (appId) {
                AppId.TERMINAL -> Color(0xFF34D399)
                AppId.RECYCLE_BIN -> Color(0xFF334155)
                else -> Color.White
            }
            Box(
                modifier = Modifier
                    .size(size)
                    .shadow(if (size >= 24.dp) 2.5.dp else 0.dp, shape)
                    .background(brush = Brush.verticalGradient(colors), shape = shape)
                    .border(
                        width = 0.7.dp,
                        color = Color.White.copy(alpha = 0.36f),
                        shape = shape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = appIconVector(appId),
                    contentDescription = appId.key,
                    tint = iconColor,
                    modifier = Modifier.size(size * 0.56f),
                )
            }
        }

        // Authentic Windows 11 / HyperDroid shortcut arrow badge
        if (isShortcut && size >= 22.dp) {
            val badgeSize = (size * 0.34f).coerceAtLeast(9.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(badgeSize)
                    .clip(RoundedCornerShape(badgeSize * 0.28f))
                    .background(Color.White)
                    .border(0.5.dp, Color.Black.copy(alpha = 0.14f), RoundedCornerShape(badgeSize * 0.28f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.NorthEast,
                    contentDescription = null,
                    tint = Color(0xFF0078D4),
                    modifier = Modifier.size(badgeSize * 0.78f),
                )
            }
        }
    }
}
