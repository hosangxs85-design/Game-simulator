package com.example.ui.os.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.IconButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.FluentAmber
import com.example.ui.theme.FluentBlue
import com.example.ui.theme.FluentCyan
import com.example.ui.theme.FluentEmerald
import com.example.ui.theme.FluentIndigo
import com.example.ui.theme.FluentRose
import com.example.ui.theme.FluentViolet
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalOsPalette
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class SocialPost(
    val id: Long,
    val author: String,
    val handle: String,
    val avatarColor: Color,
    val timeAgo: String,
    val body: String,
    val tag: String,
    val likes: Int,
    val isLiked: Boolean = false,
    val isBookmarked: Boolean = false,
    val comments: List<Pair<String, String>> = emptyList(),
)

@Composable
fun PulseNetSocialPage(onNavigate: (String) -> Unit) {
    val palette = LocalOsPalette.current
    var composerText by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf("Tất cả") }
    var commentDrafts by remember { mutableStateOf<Map<Long, String>>(emptyMap()) }
    var openCommentPostId by remember { mutableStateOf<Long?>(null) }

    var posts by remember {
        mutableStateOf(
            listOf(
                SocialPost(
                    id = 1L, author = "Minh Khôi", handle = "@khoidev", avatarColor = FluentBlue, timeAgo = "5 phút",
                    body = "Vừa build xong case PC full RGB 7 màu trong studio tối giản! Anh em vào thử cầm bàn phím xoay 360 độ xem mượt không 🔥",
                    tag = "#setup", likes = 42,
                    comments = listOf("@linh_ui" to "Nhìn sạch sẽ quá bác ơi!"),
                ),
                SocialPost(
                    id = 2L, author = "Hoàng Linh", handle = "@linh_ui", avatarColor = FluentViolet, timeAgo = "24 phút",
                    body = "Mẹo nhanh với DevPy 3.12: có thể chạy trực tiếp list comprehension, class kế thừa và đệ quy ngay trong Code Studio & Terminal!",
                    tag = "#python", likes = 89,
                    comments = listOf("@tuan_sys" to "Vừa test fibonacci đệ quy, chạy nhanh lắm."),
                ),
                SocialPost(
                    id = 3L, author = "Tuấn Anh", handle = "@tuan_sys", avatarColor = FluentEmerald, timeAgo = "1 giờ",
                    body = "Ai đang tìm file cấu hình JSON hay template web thì ghé downloads.dev tải thẳng về ổ C:\\ nhé, khỏi gõ lại từ đầu.",
                    tag = "#tools", likes = 31,
                ),
            )
        )
    }

    val stories = listOf(
        "Bạn" to FluentCyan, "Khôi" to FluentBlue, "Linh" to FluentViolet,
        "Tuấn" to FluentEmerald, "Vy" to FluentRose, "Nam" to FluentAmber,
    )

    Column(
        modifier = Modifier.fillMaxSize().background(palette.windowBg).verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Brand Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier.size(28.dp).background(Brush.linearGradient(listOf(FluentCyan, FluentIndigo)), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) { Text("P", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                Column {
                    Text("PulseNet", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    Text("Mạng xã hội lập trình viên", fontSize = 9.sp, color = palette.textMuted)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Tất cả", "#python", "#setup", "#tools").forEach { tag ->
                    val sel = activeFilter == tag
                    Surface(
                        color = if (sel) palette.accentSoft else palette.surfaceElevated,
                        shape = RoundedCornerShape(99.dp),
                        border = BorderStroke(0.7.dp, if (sel) palette.accent else palette.border),
                        modifier = Modifier.clickable { activeFilter = tag },
                    ) {
                        Text(tag, fontSize = 9.5.sp, color = if (sel) palette.accent else palette.textSecondary, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                    }
                }
            }
        }

        // Stories Strip
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            stories.forEach { (name, col) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(
                        modifier = Modifier.size(44.dp).border(2.dp, col, CircleShape).padding(3.dp).background(col.copy(alpha = 0.22f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Text(name.take(1), color = col, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                    Text(name, fontSize = 9.sp, color = palette.textSecondary)
                }
            }
        }

        // Post Composer
        Surface(
            color = palette.surfaceElevated,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(0.8.dp, palette.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surfaceSubtle, RoundedCornerShape(9.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    BasicTextField(
                        value = composerText,
                        onValueChange = { composerText = it },
                        textStyle = TextStyle(fontSize = 11.5.sp, color = palette.textPrimary),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            if (composerText.isEmpty()) Text("Hôm nay bạn đang code gì? Chia sẻ lên PulseNet...", fontSize = 11.sp, color = palette.textMuted)
                            inner()
                        },
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Ghé DevChat →", fontSize = 9.5.sp, color = FluentCyan, modifier = Modifier.clickable { onNavigate("chat.dev") })
                        Text("VidStream →", fontSize = 9.5.sp, color = FluentViolet, modifier = Modifier.clickable { onNavigate("vidstream.dev") })
                    }
                    Button(
                        onClick = {
                            val clean = composerText.trim()
                            if (clean.isEmpty()) return@Button
                            val newPost = SocialPost(
                                id = System.currentTimeMillis(),
                                author = "Bạn (Dev)",
                                handle = "@devuser",
                                avatarColor = palette.accent,
                                timeAgo = "Vừa xong",
                                body = clean,
                                tag = if (clean.contains("py", true)) "#python" else "#setup",
                                likes = 1,
                                isLiked = true,
                            )
                            posts = listOf(newPost) + posts
                            composerText = ""
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF041421)),
                    ) {
                        Text("Đăng bài", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Feed Posts
        posts.filter { activeFilter == "Tất cả" || it.tag == activeFilter }.forEach { post ->
            Surface(
                color = palette.surfaceElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.8.dp, palette.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.size(30.dp).background(post.avatarColor, CircleShape), contentAlignment = Alignment.Center) {
                            Text(post.author.take(1), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(post.author, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                            Text("${post.handle} • ${post.timeAgo}", fontSize = 9.sp, color = palette.textMuted)
                        }
                        Surface(color = palette.accentSoft, shape = RoundedCornerShape(6.dp)) {
                            Text(post.tag, fontFamily = JetBrainsMono, fontSize = 8.5.sp, color = palette.accent, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }

                    Text(post.body, fontSize = 11.5.sp, color = palette.textPrimary, lineHeight = 16.sp)

                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.clickable {
                                posts = posts.map {
                                    if (it.id == post.id) it.copy(isLiked = !it.isLiked, likes = it.likes + if (it.isLiked) -1 else 1) else it
                                }
                            },
                        ) {
                            Icon(if (post.isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Thích", tint = if (post.isLiked) FluentRose else palette.textSecondary, modifier = Modifier.size(16.dp))
                            Text("${post.likes}", fontSize = 10.sp, color = if (post.isLiked) FluentRose else palette.textSecondary)
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.clickable { openCommentPostId = if (openCommentPostId == post.id) null else post.id },
                        ) {
                            Icon(Icons.Rounded.ChatBubbleOutline, "Bình luận", tint = palette.textSecondary, modifier = Modifier.size(15.dp))
                            Text("${post.comments.size}", fontSize = 10.sp, color = palette.textSecondary)
                        }

                        Icon(
                            if (post.isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            "Lưu bài",
                            tint = if (post.isBookmarked) FluentAmber else palette.textSecondary,
                            modifier = Modifier.size(16.dp).clickable {
                                posts = posts.map { if (it.id == post.id) it.copy(isBookmarked = !it.isBookmarked) else it }
                            },
                        )
                    }

                    if (openCommentPostId == post.id) {
                        HorizontalDivider(color = palette.border)
                        post.comments.forEach { (who, msg) ->
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(who, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.accent)
                                Text(msg, fontSize = 9.5.sp, color = palette.textSecondary)
                            }
                        }
                        val draft = commentDrafts[post.id] ?: ""
                        Row(
                            modifier = Modifier.fillMaxWidth().background(palette.surfaceSubtle, RoundedCornerShape(99.dp)).padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicTextField(
                                value = draft,
                                onValueChange = { commentDrafts = commentDrafts + (post.id to it) },
                                singleLine = true,
                                textStyle = TextStyle(fontSize = 10.sp, color = palette.textPrimary),
                                cursorBrush = SolidColor(palette.accent),
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    if (draft.isEmpty()) Text("Viết bình luận...", fontSize = 9.5.sp, color = palette.textMuted)
                                    inner()
                                },
                            )
                            Icon(
                                Icons.AutoMirrored.Rounded.Send, "Gửi",
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp).clickable {
                                    val clean = draft.trim()
                                    if (clean.isEmpty()) return@clickable
                                    posts = posts.map { if (it.id == post.id) it.copy(comments = it.comments + ("@devuser" to clean)) else it }
                                    commentDrafts = commentDrafts - post.id
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class VideoItem(
    val id: Int,
    val title: String,
    val channel: String,
    val views: String,
    val duration: String,
    val gradientStart: Color,
    val gradientEnd: Color,
    val description: String,
)

@Composable
fun VidStreamPage() {
    val palette = LocalOsPalette.current
    val videos = remember {
        listOf(
            VideoItem(1, "Python 3.12 từ cơ bản tới OOP trong 15 phút", "CodeWithKhoi", "124K lượt xem", "15:24", Color(0xFF0EA5E9), Color(0xFF4F46E5), "Hướng dẫn viết hàm, class, vòng lặp và chạy thực tế trên DevPy."),
            VideoItem(2, "Setup bàn lập trình viên tối giản Trắng - Xám - Đen", "StudioMinimal", "88K lượt xem", "09:42", Color(0xFF334155), Color(0xFF0F172A), "Tối ưu góc làm việc với PC case kính LED RGB 7 màu."),
            VideoItem(3, "Lo-fi Beats để Code xuyên đêm (Focus Mix)", "VibeRadio VN", "312K lượt xem", "58:00", Color(0xFF8B5CF6), Color(0xFFEC4899), "Nhạc nền nhẹ nhàng giúp tập trung làm dự án."),
        )
    }
    var selected by remember { mutableStateOf(videos.first()) }
    var isPlaying by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0.18f) }
    var likes by remember { mutableIntStateOf(1420) }
    var subscribed by remember { mutableStateOf(false) }
    var commentText by remember { mutableStateOf("") }
    var comments by remember { mutableStateOf(listOf("@nam_dev" to "Hướng dẫn dễ hiểu quá, cảm ơn kênh!")) }

    LaunchedEffect(isPlaying, selected.id) {
        while (isPlaying) {
            delay(250)
            progress = (progress + 0.01f).let { if (it >= 1f) { isPlaying = false; 0f } else it }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(palette.windowBg).verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(modifier = Modifier.size(26.dp).background(FluentRose, RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Text("VidStream", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
        }

        // Player Screen
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(selected.gradientStart, selected.gradientEnd)))
                .clickable { isPlaying = !isPlaying },
        ) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier.size(48.dp).background(Color.Black.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Text(if (isPlaying) "Đang phát • ${selected.duration}" else "Nhấn để phát video", color = Color.White.copy(alpha = 0.9f), fontSize = 10.5.sp)
            }
            Slider(
                value = progress,
                onValueChange = { progress = it },
                colors = SliderDefaults.colors(thumbColor = FluentRose, activeTrackColor = FluentRose, inactiveTrackColor = Color.White.copy(alpha = 0.3f)),
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 8.dp).height(24.dp),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(selected.title, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${selected.channel} • ${selected.views}", fontSize = 10.sp, color = palette.textMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = palette.surfaceElevated,
                        shape = RoundedCornerShape(99.dp),
                        border = BorderStroke(0.7.dp, palette.border),
                        modifier = Modifier.clickable { likes++ },
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ThumbUp, null, tint = palette.accent, modifier = Modifier.size(13.dp))
                            Text("$likes", fontSize = 10.sp, color = palette.textPrimary)
                        }
                    }
                    Surface(
                        color = if (subscribed) palette.surfaceElevated else FluentRose,
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier.clickable { subscribed = !subscribed },
                    ) {
                        Text(if (subscribed) "Đã đăng ký" else "Đăng ký", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = if (subscribed) palette.textPrimary else Color.White, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                    }
                }
            }
            Text(selected.description, fontSize = 10.5.sp, color = palette.textSecondary)
        }

        // Up next list
        Text("Video đề xuất", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            videos.forEach { vid ->
                val isCur = vid.id == selected.id
                Surface(
                    color = palette.surfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(if (isCur) 1.5.dp else 0.7.dp, if (isCur) palette.accent else palette.border),
                    modifier = Modifier.width(176.dp).clickable { selected = vid; progress = 0f; isPlaying = true },
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(6.dp)).background(Brush.linearGradient(listOf(vid.gradientStart, vid.gradientEnd))))
                        Text(vid.title, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("${vid.channel} • ${vid.duration}", fontSize = 8.5.sp, color = palette.textMuted)
                    }
                }
            }
        }

        // Comments
        Surface(color = palette.surfaceElevated, shape = RoundedCornerShape(10.dp), border = BorderStroke(0.7.dp, palette.border), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Bình luận (${comments.size})", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                comments.forEach { (u, c) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(u, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = palette.accent)
                        Text(c, fontSize = 9.5.sp, color = palette.textSecondary)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().background(palette.surfaceSubtle, RoundedCornerShape(99.dp)).padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 10.sp, color = palette.textPrimary),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner -> if (commentText.isEmpty()) Text("Thêm bình luận...", fontSize = 9.5.sp, color = palette.textMuted); inner() },
                    )
                    Icon(
                        Icons.AutoMirrored.Rounded.Send, "Gửi", tint = palette.accent,
                        modifier = Modifier.size(16.dp).clickable {
                            if (commentText.isNotBlank()) {
                                comments = comments + ("@devuser" to commentText.trim())
                                commentText = ""
                            }
                        },
                    )
                }
            }
        }
    }
}

private data class ChatMsg(val user: String, val color: Color, val time: String, val text: String)

@Composable
fun DevChatPage() {
    val palette = LocalOsPalette.current
    val channels = listOf("general", "python-vn", "showcase")
    var activeChannel by remember { mutableStateOf("general") }
    var draft by remember { mutableStateOf("") }
    var channelMessages by remember {
        mutableStateOf(
            mapOf(
                "general" to listOf(
                    ChatMsg("MinhKhoi", FluentBlue, "09:12", "Chào mọi người! Mạng Wi-Fi 6E phòng studio hôm nay chạy 1200 Mbps mượt cực."),
                    ChatMsg("HoangLinh", FluentViolet, "09:15", "Ai biết phím nào để ném bàn phím trong phòng 3D không?"),
                    ChatMsg("TuanAnh", FluentEmerald, "09:16", "Cầm bằng phím G rồi bấm T để ném, R/V để xoay nha!"),
                ),
                "python-vn" to listOf(
                    ChatMsg("HoangLinh", FluentViolet, "08:40", "DevPy 3.12 hỗ trợ cả class, lambda, list comprehension và try/except rồi!"),
                ),
                "showcase" to listOf(
                    ChatMsg("MinhKhoi", FluentBlue, "10:02", "Vừa lắp xong dàn quạt RGB 7 màu trong case kính cường lực ✨"),
                ),
            )
        )
    }

    Row(modifier = Modifier.fillMaxSize().background(palette.windowBg)) {
        // Left channel sidebar
        Column(
            modifier = Modifier.width(126.dp).fillMaxHeight().background(palette.windowSidebar).padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("DEVCHAT", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = palette.accent, modifier = Modifier.padding(4.dp))
            channels.forEach { ch ->
                val sel = ch == activeChannel
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(if (sel) palette.accentSoft else Color.Transparent).clickable { activeChannel = ch }.padding(horizontal = 7.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Rounded.Tag, null, tint = if (sel) palette.accent else palette.textMuted, modifier = Modifier.size(13.dp))
                    Text(ch, fontSize = 10.5.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal, color = if (sel) palette.textPrimary else palette.textSecondary)
                }
            }
            Spacer(Modifier.weight(1f))
            Text("● 4 Online", fontSize = 9.sp, color = FluentEmerald, modifier = Modifier.padding(4.dp))
        }

        Box(modifier = Modifier.width(0.8.dp).fillMaxHeight().background(palette.border))

        // Right message stream
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Row(
                modifier = Modifier.fillMaxWidth().background(palette.surfaceElevated).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(Icons.Rounded.Tag, null, tint = palette.accent, modifier = Modifier.size(15.dp))
                Text(activeChannel, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            }
            HorizontalDivider(color = palette.border)

            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                (channelMessages[activeChannel] ?: emptyList()).forEach { m ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.size(26.dp).background(m.color, CircleShape), contentAlignment = Alignment.Center) {
                            Text(m.user.take(1), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                        Column {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(m.user, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = m.color)
                                Text(m.time, fontSize = 8.5.sp, color = palette.textMuted)
                            }
                            Text(m.text, fontSize = 11.sp, color = palette.textPrimary)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().background(palette.surfaceElevated).padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier.weight(1f).background(palette.surfaceSubtle, RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 11.sp, color = palette.textPrimary),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner -> if (draft.isEmpty()) Text("Nhắn tin trong #$activeChannel...", fontSize = 10.5.sp, color = palette.textMuted); inner() },
                    )
                }
                IconButton(onClick = {
                    val clean = draft.trim()
                    if (clean.isEmpty()) return@IconButton
                    val stamp = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                    val cur = channelMessages[activeChannel] ?: emptyList()
                    channelMessages = channelMessages + (activeChannel to (cur + ChatMsg("Bạn (Dev)", palette.accent, stamp, clean)))
                    draft = ""
                }) {
                    Icon(Icons.AutoMirrored.Rounded.Send, "Gửi tin nhắn", tint = palette.accent, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
