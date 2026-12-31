package com.example.ui.os

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R

@Composable
fun WallpaperBackground(
    wallpaperId: String,
    isDarkTheme: Boolean,
    brightnessPercent: Int,
    isNightLight: Boolean,
    modifier: Modifier = Modifier,
) {
    val resId = when (wallpaperId) {
        "cyber" -> R.drawable.img_wallpaper_cyber_1798472336630
        "city" -> R.drawable.img_window_city_1798472336636
        "bloom" -> R.drawable.img_wallpaper_bloom_1798472334750
        "sequoia" -> R.drawable.img_wallpaper_macos_sonoma_1798544140196
        "minimal" -> null
        else -> R.drawable.wallpaper_winmac_bloom_1798547482014
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (resId != null) {
            val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
            AsyncImage(
                model = resId,
                contentDescription = "Hình nền DevOS Hybrid",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (isDarkTheme && wallpaperId == "winmac") {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x6E0B1220))
                )
            } else if (!isDarkTheme && wallpaperId != "winmac") {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = 0.16f))
                )
            }
        } else {
            val bg = if (isDarkTheme) listOf(Color(0xFF0A0D14), Color(0xFF121826)) else listOf(Color(0xFFE5ECF5), Color(0xFFD0DEEE))
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(bg))
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val lineColor = if (isDarkTheme) Color(0x14FFFFFF) else Color(0x14000000)
                val step = 56f
                var x = 0f
                while (x < size.width) {
                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }
            }
        }

        // Brightness dimming simulation
        val dimAlpha = ((100 - brightnessPercent.coerceIn(25, 100)) / 100f) * 0.56f
        if (dimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimAlpha))
            )
        }

        // Night light warm amber tint
        if (isNightLight) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x28FF9E2C))
            )
        }
    }
}

@Composable
fun WallpaperThumbnail(
    wallpaperId: String,
    modifier: Modifier = Modifier,
) {
    val resId = when (wallpaperId) {
        "cyber" -> R.drawable.img_wallpaper_cyber_1798472336630
        "city" -> R.drawable.img_window_city_1798472336636
        "bloom" -> R.drawable.img_wallpaper_bloom_1798472334750
        "sequoia" -> R.drawable.img_wallpaper_macos_sonoma_1798544140196
        "minimal" -> null
        else -> R.drawable.wallpaper_winmac_bloom_1798547482014
    }
    if (resId != null) {
        val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
        AsyncImage(
            model = resId,
            contentDescription = wallpaperId,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier.background(
                Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF1E293B)))
            )
        )
    }
}
