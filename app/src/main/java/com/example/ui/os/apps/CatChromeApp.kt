package com.example.ui.os.apps

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BookmarkEntity
import com.example.data.BrowserHistoryEntity
import com.example.data.FileEntryEntity
import com.example.ui.theme.FluentAmber
import com.example.ui.theme.FluentBlue
import com.example.ui.theme.FluentCyan
import com.example.ui.theme.FluentEmerald
import com.example.ui.theme.FluentRose
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalOsPalette
import java.net.URLEncoder

private const val NEW_TAB_URL = "cat://newtab"
private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

private enum class SearchEngine(val label: String, val searchPrefix: String) {
    GOOGLE("Google", "https://www.google.com/search?q="),
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q="),
    YOUTUBE("YouTube", "https://www.youtube.com/results?search_query="),
    WIKIPEDIA("Wikipedia", "https://vi.wikipedia.org/w/index.php?search="),
}

private data class CatTab(
    val id: String,
    val title: String,
    val url: String,
    val isIncognito: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val desktopMode: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val backStack: List<String> = emptyList(),
    val forwardStack: List<String> = emptyList(),
)

private data class NtpShortcut(
    val label: String,
    val url: String,
    val icon: ImageVector,
    val tint: Color,
    val bg: Color,
)

private fun isInternalRoute(url: String): Boolean {
    val clean = url.trim().lowercase().removePrefix("https://").removePrefix("http://")
    return clean == "cat://newtab" ||
        clean == "search.dev" ||
        clean.startsWith("social.dev") ||
        clean.startsWith("vidstream.dev") ||
        clean.startsWith("chat.dev") ||
        clean.startsWith("github.local") ||
        clean.startsWith("news.tech.vn") ||
        clean.startsWith("docs.devos.local") ||
        clean.startsWith("downloads.dev") ||
        clean.startsWith("speedtest.net") ||
        clean.startsWith("store.devos.local")
}

private fun isLocalhostRoute(url: String): Boolean {
    val clean = url.trim().lowercase().removePrefix("https://").removePrefix("http://")
    return clean.startsWith("localhost") || clean.startsWith("127.0.0.1")
}

private fun isWebViewRoute(url: String): Boolean =
    isLocalhostRoute(url) || !isInternalRoute(url)

private fun resolveOmniboxInput(raw: String, engine: SearchEngine): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty() || trimmed.equals(NEW_TAB_URL, ignoreCase = true) || trimmed.equals("search.dev", ignoreCase = true)) {
        return NEW_TAB_URL
    }
    val lower = trimmed.lowercase()
    if (isInternalRoute(lower)) {
        return lower.removePrefix("https://").removePrefix("http://")
    }
    if (isLocalhostRoute(lower)) {
        return if (lower.startsWith("http://") || lower.startsWith("https://")) trimmed else "http://$trimmed"
    }
    if (lower.startsWith("http://") || lower.startsWith("https://")) {
        return trimmed
    }
    val hasNoSpaces = !trimmed.contains(' ')
    val looksLikeDomain = hasNoSpaces && (trimmed.contains('.') && trimmed.substringAfterLast('.').length in 2..12)
    return if (looksLikeDomain) {
        "https://$trimmed"
    } else {
        engine.searchPrefix + URLEncoder.encode(trimmed, "UTF-8")
    }
}

private fun titleForInternal(url: String): String {
    val lower = url.lowercase().removePrefix("https://").removePrefix("http://")
    return when {
        lower == NEW_TAB_URL || lower == "search.dev" -> "Tab mới"
        lower.startsWith("localhost") || lower.startsWith("127.0.0.1") -> "localhost:3000"
        lower.startsWith("social.dev") -> "PulseNet"
        lower.startsWith("vidstream.dev") -> "VidStream"
        lower.startsWith("chat.dev") -> "DevChat"
        lower.startsWith("github.local") -> "CodeHub"
        lower.startsWith("news.tech.vn") -> "TechVN Daily"
        lower.startsWith("docs.devos.local") -> "DevMac Docs"
        lower.startsWith("downloads.dev") -> "Downloads Hub"
        lower.startsWith("speedtest.net") -> "SpeedTest"
        else -> lower.removePrefix("www.").substringBefore('/').ifBlank { "Cat Chrome" }
    }
}

private fun buildLocalhostHtml(files: List<FileEntryEntity>): String {
    val htmlFile = files.firstOrNull { !it.isTrashed && it.name.equals("index.html", ignoreCase = true) }
    return htmlFile?.content ?: """
        <!DOCTYPE html>
        <html lang="vi">
        <head>
            <meta charset="UTF-8" />
            <meta name="viewport" content="width=device-width, initial-scale=1.0" />
            <title>localhost:3000</title>
            <style>
                body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif; background: #f8fafc; color: #0f172a; margin: 0; padding: 36px 24px; }
                .card { max-width: 560px; margin: 0 auto; background: #fff; border-radius: 16px; padding: 28px; box-shadow: 0 8px 30px rgba(15,23,42,.08); border: 1px solid #e2e8f0; }
                .pill { display: inline-block; background: #ecfdf5; color: #047857; font-size: 12px; font-weight: 600; padding: 4px 10px; border-radius: 99px; margin-bottom: 14px; }
                code { background: #f1f5f9; padding: 2px 6px; border-radius: 6px; font-size: 13px; }
            </style>
        </head>
        <body>
            <div class="card">
                <div class="pill">● LIVE SERVER • http://localhost:3000</div>
                <h2 style="margin:0 0 10px;">Chưa có tệp <code>index.html</code></h2>
                <p style="margin:0;color:#475569;line-height:1.55;">Hãy mở <strong>Code Studio</strong>, tạo tệp <code>index.html</code> trong thư mục dự án rồi nhấn Xem trước để Cat Chrome hiển thị trang web trực tiếp của bạn.</p>
            </div>
        </body>
        </html>
    """.trimIndent()
}

@Composable
fun CatChromeApp(
    wifiEnabled: Boolean,
    files: List<FileEntryEntity>,
    bookmarks: List<BookmarkEntity>,
    history: List<BrowserHistoryEntity>,
    initialUrl: String?,
    onWifiPhysicalNotice: () -> Unit,
    onRecordVisit: (url: String, title: String) -> Unit,
    onToggleBookmark: (url: String, title: String) -> Unit,
    onClearHistory: () -> Unit,
    onCloneRepo: (repoName: String, files: List<Pair<String, String>>) -> Unit,
    onDownloadStarter: (fileName: String, content: String) -> Unit,
    onOpenStore: () -> Unit,
) {
    val palette = LocalOsPalette.current
    val focusManager = LocalFocusManager.current
    var searchEngine by remember { mutableStateOf(SearchEngine.GOOGLE) }
    var tabCounter by remember { mutableIntStateOf(1) }

    val startUrl = remember(initialUrl) {
        if (initialUrl.isNullOrBlank() || initialUrl == "search.dev") NEW_TAB_URL
        else resolveOmniboxInput(initialUrl, SearchEngine.GOOGLE)
    }

    var tabs by remember {
        mutableStateOf(
            listOf(
                CatTab(
                    id = "tab_1",
                    title = titleForInternal(startUrl),
                    url = startUrl,
                )
            )
        )
    }
    var activeTabId by remember { mutableStateOf("tab_1") }
    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    var addressText by remember(activeTab.id, activeTab.url) {
        mutableStateOf(if (activeTab.url == NEW_TAB_URL) "" else activeTab.url)
    }
    var showHistoryPanel by remember { mutableStateOf(false) }

    // Real preserved Android WebView map keyed by tab id
    val webViews = remember { mutableStateMapOf<String, WebView>() }

    DisposableEffect(Unit) {
        onDispose {
            webViews.values.forEach { wv ->
                runCatching {
                    wv.stopLoading()
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    wv.destroy()
                }
            }
            webViews.clear()
        }
    }

    fun updateTab(tabId: String, transform: (CatTab) -> CatTab) {
        tabs = tabs.map { if (it.id == tabId) transform(it) else it }
    }

    fun loadInWebView(tab: CatTab, url: String) {
        val wv = webViews[tab.id] ?: return
        if (isLocalhostRoute(url)) {
            wv.loadDataWithBaseURL("http://localhost:3000/", buildLocalhostHtml(files), "text/html", "UTF-8", null)
        } else if (wifiEnabled && (url.startsWith("http://") || url.startsWith("https://"))) {
            wv.loadUrl(url)
        }
    }

    val navigate: (String) -> Unit = { raw ->
        focusManager.clearFocus()
        val resolved = resolveOmniboxInput(raw, searchEngine)
        if (resolved == "store.devos.local") {
            onOpenStore()
        } else {
            val nextTitle = titleForInternal(resolved)
            val prevTab = activeTab
            updateTab(prevTab.id) {
                it.copy(
                    url = resolved,
                    title = nextTitle,
                    isLoading = isWebViewRoute(resolved) && (wifiEnabled || isLocalhostRoute(resolved)),
                    progress = if (isWebViewRoute(resolved)) 12 else 0,
                    backStack = (it.backStack + it.url).takeLast(15),
                    forwardStack = emptyList(),
                )
            }
            addressText = if (resolved == NEW_TAB_URL) "" else resolved
            showHistoryPanel = false
            if (isWebViewRoute(resolved)) {
                loadInWebView(prevTab, resolved)
            }
            if (!prevTab.isIncognito && resolved != NEW_TAB_URL) {
                onRecordVisit(resolved, nextTitle)
            }
        }
    }

    LaunchedEffect(initialUrl) {
        if (!initialUrl.isNullOrBlank()) {
            val resolved = resolveOmniboxInput(initialUrl, searchEngine)
            if (resolved != activeTab.url && resolved != NEW_TAB_URL) {
                navigate(resolved)
            }
        }
    }

    // Re-render localhost HTML automatically when user edits index.html
    LaunchedEffect(files, activeTab.url) {
        if (isLocalhostRoute(activeTab.url)) {
            webViews[activeTab.id]?.loadDataWithBaseURL(
                "http://localhost:3000/",
                buildLocalhostHtml(files),
                "text/html",
                "UTF-8",
                null,
            )
        }
    }

    fun openNewTab(incognito: Boolean = false) {
        tabCounter += 1
        val newId = "tab_$tabCounter"
        tabs = tabs + CatTab(id = newId, title = if (incognito) "Ẩn danh" else "Tab mới", url = NEW_TAB_URL, isIncognito = incognito)
        activeTabId = newId
        showHistoryPanel = false
    }

    fun closeTab(tabId: String) {
        if (tabs.size <= 1) {
            updateTab(tabId) { CatTab(id = tabId, title = "Tab mới", url = NEW_TAB_URL) }
            webViews.remove(tabId)?.let { wv ->
                runCatching {
                    wv.stopLoading()
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    wv.destroy()
                }
            }
            return
        }
        val nextTabs = tabs.filterNot { it.id == tabId }
        tabs = nextTabs
        if (activeTabId == tabId) activeTabId = nextTabs.last().id
        webViews.remove(tabId)?.let { wv ->
            runCatching {
                wv.stopLoading()
                (wv.parent as? ViewGroup)?.removeView(wv)
                wv.destroy()
            }
        }
    }

    val isDarkChrome = activeTab.isIncognito
    val stripBg = if (isDarkChrome) Color(0xFF1F2128) else palette.windowSidebar
    val toolbarBg = if (isDarkChrome) Color(0xFF2B2E36) else palette.surfaceElevated
    val omniboxBg = if (isDarkChrome) Color(0xFF1B1D23) else palette.surfaceSubtle
    val fgPrimary = if (isDarkChrome) Color(0xFFF1F5F9) else palette.textPrimary
    val fgSecondary = if (isDarkChrome) Color(0xFFCBD5E1) else palette.textSecondary
    val fgMuted = if (isDarkChrome) Color(0xFF94A3B8) else palette.textMuted
    val borderCol = if (isDarkChrome) Color.White.copy(alpha = 0.12f) else palette.border

    val isLocalPage = isLocalhostRoute(activeTab.url)
    val isNewTab = activeTab.url == NEW_TAB_URL
    val isExternalRealWeb = isWebViewRoute(activeTab.url) && !isLocalPage
    val isBookmarked = bookmarks.any { it.url.equals(activeTab.url, ignoreCase = true) }

    Column(modifier = Modifier.fillMaxSize().background(toolbarBg)) {
        // 1. Chrome-style Rounded Tab Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(stripBg)
                .horizontalScroll(rememberScrollState())
                .padding(start = 8.dp, end = 6.dp, top = 5.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            tabs.forEach { tab ->
                val selected = tab.id == activeTab.id
                Surface(
                    color = if (selected) toolbarBg else Color.Transparent,
                    shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp),
                    modifier = Modifier
                        .widthIn(min = 104.dp, max = 186.dp)
                        .height(31.dp)
                        .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                        .clickable {
                            activeTabId = tab.id
                            showHistoryPanel = false
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(start = 9.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        when {
                            tab.isLoading -> CircularProgressIndicator(
                                strokeWidth = 1.6.dp,
                                color = if (tab.isIncognito) Color(0xFF94A3B8) else FluentBlue,
                                modifier = Modifier.size(12.dp),
                            )
                            tab.isIncognito -> Icon(
                                Icons.Rounded.VisibilityOff,
                                null,
                                tint = Color(0xFFA78BFA),
                                modifier = Modifier.size(13.dp),
                            )
                            else -> CatChromeMiniLogo(size = 13.dp)
                        }
                        Text(
                            text = tab.title,
                            fontSize = 10.5.sp,
                            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                            color = if (selected) fgPrimary else fgSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .clickable { closeTab(tab.id) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Close, "Đóng tab", tint = fgMuted, modifier = Modifier.size(11.dp))
                        }
                    }
                }
            }

            // New Tab +
            Box(
                modifier = Modifier
                    .padding(bottom = 2.dp, start = 2.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(fgMuted.copy(alpha = 0.14f))
                    .clickable { openNewTab(incognito = false) }
                    .testTag("cat_chrome_new_tab"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Add, "Tab mới", tint = fgPrimary, modifier = Modifier.size(15.dp))
            }

            // Incognito Tab shortcut
            Box(
                modifier = Modifier
                    .padding(bottom = 2.dp, start = 2.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (activeTab.isIncognito) Color(0xFF6D28D9).copy(alpha = 0.3f) else Color.Transparent)
                    .clickable { openNewTab(incognito = true) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.VisibilityOff, "Tab ẩn danh", tint = fgSecondary, modifier = Modifier.size(13.dp))
            }
        }

        // 2. Google Chrome-inspired Omnibox Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(toolbarBg)
                .padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            ChromeToolbarIcon(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDesc = "Quay lại",
                tint = fgPrimary,
                enabled = activeTab.canGoBack || activeTab.backStack.isNotEmpty(),
                onClick = {
                    val wv = webViews[activeTab.id]
                    if (isWebViewRoute(activeTab.url) && wv != null && wv.canGoBack()) {
                        wv.goBack()
                    } else {
                        val prev = activeTab.backStack.lastOrNull() ?: return@ChromeToolbarIcon
                        updateTab(activeTab.id) {
                            it.copy(
                                url = prev,
                                title = titleForInternal(prev),
                                backStack = it.backStack.dropLast(1),
                                forwardStack = listOf(it.url) + it.forwardStack,
                            )
                        }
                        if (isWebViewRoute(prev)) loadInWebView(activeTab, prev)
                    }
                },
            )
            ChromeToolbarIcon(
                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDesc = "Tiếp theo",
                tint = fgPrimary,
                enabled = activeTab.canGoForward || activeTab.forwardStack.isNotEmpty(),
                onClick = {
                    val wv = webViews[activeTab.id]
                    if (isWebViewRoute(activeTab.url) && wv != null && wv.canGoForward()) {
                        wv.goForward()
                    } else {
                        val next = activeTab.forwardStack.firstOrNull() ?: return@ChromeToolbarIcon
                        updateTab(activeTab.id) {
                            it.copy(
                                url = next,
                                title = titleForInternal(next),
                                backStack = it.backStack + it.url,
                                forwardStack = it.forwardStack.drop(1),
                            )
                        }
                        if (isWebViewRoute(next)) loadInWebView(activeTab, next)
                    }
                },
            )
            ChromeToolbarIcon(
                icon = if (activeTab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                contentDesc = if (activeTab.isLoading) "Dừng" else "Tải lại",
                tint = fgPrimary,
                enabled = !isNewTab,
                onClick = {
                    val wv = webViews[activeTab.id] ?: return@ChromeToolbarIcon
                    if (activeTab.isLoading) wv.stopLoading() else wv.reload()
                },
            )
            ChromeToolbarIcon(
                icon = Icons.Rounded.Home,
                contentDesc = "Trang chủ Cat Chrome",
                tint = fgPrimary,
                enabled = true,
                onClick = { navigate(NEW_TAB_URL) },
            )

            // Omnibox pill
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(31.dp)
                    .background(omniboxBg, RoundedCornerShape(99.dp))
                    .border(0.9.dp, borderCol, RoundedCornerShape(99.dp))
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                val badgeIcon = when {
                    activeTab.isIncognito -> Icons.Rounded.VisibilityOff
                    activeTab.url.startsWith("https://") -> Icons.Rounded.Lock
                    isNewTab -> Icons.Rounded.Search
                    else -> Icons.Rounded.Public
                }
                val badgeTint = when {
                    activeTab.isIncognito -> Color(0xFFA78BFA)
                    activeTab.url.startsWith("https://") -> FluentEmerald
                    else -> fgMuted
                }
                Icon(badgeIcon, null, tint = badgeTint, modifier = Modifier.size(13.dp))
                BasicTextField(
                    value = addressText,
                    onValueChange = { addressText = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 11.sp,
                        color = fgPrimary,
                        fontFamily = if (addressText.startsWith("http") || addressText.contains('.')) JetBrainsMono else TextStyle.Default.fontFamily,
                    ),
                    cursorBrush = SolidColor(FluentBlue),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { navigate(addressText) }),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("browser_url_input"),
                    decorationBox = { inner ->
                        if (addressText.isEmpty()) {
                            Text(
                                "Tìm kiếm trên ${searchEngine.label} hoặc nhập địa chỉ web",
                                fontSize = 10.5.sp,
                                color = fgMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        inner()
                    },
                )
                if (!isNewTab) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = "Dấu trang",
                        tint = if (isBookmarked) FluentAmber else fgMuted,
                        modifier = Modifier
                            .size(15.dp)
                            .clip(CircleShape)
                            .clickable { onToggleBookmark(activeTab.url, activeTab.title) },
                    )
                }
            }

            // Desktop User-Agent toggle
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (activeTab.desktopMode) FluentBlue.copy(alpha = 0.2f) else Color.Transparent)
                    .clickable {
                        val nextDesktop = !activeTab.desktopMode
                        updateTab(activeTab.id) { it.copy(desktopMode = nextDesktop) }
                        webViews[activeTab.id]?.let { wv ->
                            wv.settings.userAgentString = if (nextDesktop) DESKTOP_USER_AGENT else null
                            if (isWebViewRoute(activeTab.url)) wv.reload()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.DesktopWindows,
                    "Chế độ máy tính",
                    tint = if (activeTab.desktopMode) FluentBlue else fgSecondary,
                    modifier = Modifier.size(14.dp),
                )
            }

            ChromeToolbarIcon(
                icon = Icons.Rounded.History,
                contentDesc = "Lịch sử duyệt web",
                tint = if (showHistoryPanel) FluentBlue else fgSecondary,
                enabled = true,
                onClick = { showHistoryPanel = !showHistoryPanel },
            )
        }

        // Animated thin Chrome loading bar
        val progressAnim by animateFloatAsState(
            targetValue = (activeTab.progress / 100f).coerceIn(0f, 1f),
            animationSpec = tween(180),
            label = "chrome_progress",
        )
        if (activeTab.isLoading && activeTab.progress in 1..99) {
            LinearProgressIndicator(
                progress = { progressAnim },
                color = FluentBlue,
                trackColor = Color.Transparent,
                modifier = Modifier.fillMaxWidth().height(2.dp),
            )
        }

        // 3. Bookmarks Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(toolbarBg)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            bookmarks.forEach { bm ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(omniboxBg.copy(alpha = 0.72f))
                        .clickable { navigate(bm.url) }
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.Language, null, tint = FluentCyan, modifier = Modifier.size(11.dp))
                    Text(
                        text = bm.title,
                        fontSize = 9.5.sp,
                        color = fgSecondary,
                        maxLines = 1,
                    )
                }
            }
        }

        HorizontalDivider(thickness = 0.7.dp, color = borderCol)

        // 4. Main Viewport (History / Offline / NTP / Internal DevOS / Real Multi-Tab WebView)
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // Keep Real WebView alive in the tree whenever active tab is a WebView route & allowed online
            val showWebView = !showHistoryPanel && isWebViewRoute(activeTab.url) && (wifiEnabled || isLocalPage)
            if (showWebView) {
                val tabId = activeTab.id
                val targetUrl = activeTab.url
                androidx.compose.runtime.key(tabId) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize().testTag("cat_chrome_webview"),
                        factory = { ctx ->
                            webViews.getOrPut(tabId) {
                                createConfiguredWebView(
                                    context = ctx,
                                    isIncognito = activeTab.isIncognito,
                                    desktopMode = activeTab.desktopMode,
                                    onPageStarted = { url ->
                                        updateTab(tabId) {
                                            it.copy(
                                                url = if (url.startsWith("http://localhost:3000")) "localhost:3000" else url,
                                                isLoading = true,
                                                progress = 15,
                                            )
                                        }
                                        if (tabId == activeTabId && !url.startsWith("http://localhost:3000")) {
                                            addressText = url
                                        }
                                    },
                                    onPageFinished = { wv, url ->
                                        val title = wv.title?.takeIf { it.isNotBlank() } ?: titleForInternal(url)
                                        val displayUrl = if (url.startsWith("http://localhost:3000")) "localhost:3000" else url
                                        updateTab(tabId) {
                                            it.copy(
                                                title = title,
                                                url = displayUrl,
                                                isLoading = false,
                                                progress = 100,
                                                canGoBack = wv.canGoBack(),
                                                canGoForward = wv.canGoForward(),
                                            )
                                        }
                                        if (!activeTab.isIncognito && !url.startsWith("about:")) {
                                            onRecordVisit(displayUrl, title)
                                        }
                                    },
                                    onProgress = { p ->
                                        updateTab(tabId) { it.copy(progress = p, isLoading = p < 100) }
                                    },
                                    onTitle = { t ->
                                        if (!t.isNullOrBlank()) {
                                            updateTab(tabId) { it.copy(title = t) }
                                        }
                                    },
                                    onError = {
                                        updateTab(tabId) { it.copy(isLoading = false, progress = 100) }
                                    },
                                    onRenderCrash = {
                                        webViews.remove(tabId)?.let { crashed ->
                                            runCatching {
                                                (crashed.parent as? ViewGroup)?.removeView(crashed)
                                                crashed.destroy()
                                            }
                                        }
                                        updateTab(tabId) { it.copy(isLoading = false, progress = 0) }
                                    },
                                )
                            }.also { wv ->
                                (wv.parent as? ViewGroup)?.removeView(wv)
                                if (isLocalhostRoute(targetUrl)) {
                                    wv.loadDataWithBaseURL("http://localhost:3000/", buildLocalhostHtml(files), "text/html", "UTF-8", null)
                                } else if (wv.url.isNullOrBlank() && (targetUrl.startsWith("http://") || targetUrl.startsWith("https://"))) {
                                    wv.loadUrl(targetUrl)
                                }
                            }
                        },
                        update = { view ->
                            val desiredUa = if (activeTab.desktopMode) DESKTOP_USER_AGENT else null
                            if (view.settings.userAgentString != desiredUa) {
                                view.settings.userAgentString = desiredUa
                            }
                            if (!isLocalhostRoute(targetUrl) && (targetUrl.startsWith("http://") || targetUrl.startsWith("https://"))) {
                                val current = view.url.orEmpty()
                                val host = runCatching { Uri.parse(targetUrl).host.orEmpty() }.getOrDefault("")
                                if (current.isBlank() || (current != targetUrl && !activeTab.isLoading && (host.isBlank() || !current.contains(host)))) {
                                    view.loadUrl(targetUrl)
                                }
                            }
                        },
                    )
                }
            }

            // Overlay states: History, Offline, New Tab Page, Internal DevOS sites
            when {
                showHistoryPanel -> HistoryOverlay(
                    history = history,
                    isDarkChrome = isDarkChrome,
                    onNavigate = navigate,
                    onClearHistory = onClearHistory,
                    onClose = { showHistoryPanel = false },
                )

                !wifiEnabled && isExternalRealWeb -> OfflineCatPage(
                    isDarkChrome = isDarkChrome,
                    onWifiPhysicalNotice = onWifiPhysicalNotice,
                    onOpenLocalhost = { navigate("localhost:3000") },
                )

                !wifiEnabled && isInternalRoute(activeTab.url) && !isNewTab -> OfflineCatPage(
                    isDarkChrome = isDarkChrome,
                    onWifiPhysicalNotice = onWifiPhysicalNotice,
                    onOpenLocalhost = { navigate("localhost:3000") },
                )

                isNewTab -> CatChromeNewTabPage(
                    isIncognito = activeTab.isIncognito,
                    selectedEngine = searchEngine,
                    onSelectEngine = { searchEngine = it },
                    onSearchSubmit = { q -> navigate(q) },
                    onOpenShortcut = { url ->
                        if (url == "store.devos.local") onOpenStore() else navigate(url)
                    },
                )

                activeTab.url.startsWith("social.dev") -> PulseNetSocialPage(onNavigate = navigate)
                activeTab.url.startsWith("vidstream.dev") -> VidStreamPage()
                activeTab.url.startsWith("chat.dev") -> DevChatPage()
                activeTab.url.startsWith("github.local") -> CodeHubPage(onCloneRepo = onCloneRepo)
                activeTab.url.startsWith("news.tech.vn") -> TechNewsPage()
                activeTab.url.startsWith("docs.devos.local") -> DevDocsPage(onNavigate = navigate)
                activeTab.url.startsWith("downloads.dev") -> DownloadsHubPage(onDownload = onDownloadStarter)
                activeTab.url.startsWith("speedtest.net") -> SpeedTestPage()
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun createConfiguredWebView(
    context: android.content.Context,
    isIncognito: Boolean,
    desktopMode: Boolean,
    onPageStarted: (String) -> Unit,
    onPageFinished: (WebView, String) -> Unit,
    onProgress: (Int) -> Unit,
    onTitle: (String?) -> Unit,
    onError: () -> Unit,
    onRenderCrash: () -> Unit,
): WebView {
    return WebView(context).apply {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = !isIncognito
            loadWithOverviewMode = true
            useWideViewPort = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            if (isIncognito) {
                cacheMode = WebSettings.LOAD_NO_CACHE
            }
            if (desktopMode) {
                userAgentString = DESKTOP_USER_AGENT
            }
        }
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString() ?: return false
                return !(url.startsWith("http://") || url.startsWith("https://") || url.startsWith("about:"))
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                if (url != null) onPageStarted(url)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (view != null && url != null) onPageFinished(view, url)
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                if (request?.isForMainFrame == true) {
                    onError()
                }
            }

            override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?,
            ): Boolean {
                onRenderCrash()
                return true
            }
        }
        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                onProgress(newProgress)
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                onTitle(title)
            }
        }
    }
}

@Composable
private fun ChromeToolbarIcon(
    icon: ImageVector,
    contentDesc: String,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = if (enabled) tint else tint.copy(alpha = 0.3f),
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun CatChromeMiniLogo(size: androidx.compose.ui.unit.Dp) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_cat_chrome_icon_1798544140461)
    } else null
    AsyncImage(
        model = R.drawable.img_cat_chrome_icon_1798544140461,
        contentDescription = "Cat Chrome",
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(size)
            .clip(CircleShape),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CatChromeNewTabPage(
    isIncognito: Boolean,
    selectedEngine: SearchEngine,
    onSelectEngine: (SearchEngine) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onOpenShortcut: (String) -> Unit,
) {
    val palette = LocalOsPalette.current
    var query by remember { mutableStateOf("") }
    val bgBrush = if (isIncognito) {
        Brush.verticalGradient(listOf(Color(0xFF1A1C23), Color(0xFF111318)))
    } else {
        Brush.verticalGradient(listOf(palette.surfaceElevated, palette.surfaceSubtle))
    }
    val fg = if (isIncognito) Color(0xFFF8FAFC) else palette.textPrimary
    val muted = if (isIncognito) Color(0xFF94A3B8) else palette.textMuted
    val pillBg = if (isIncognito) Color(0xFF2B2E36) else Color.White

    val shortcuts = remember {
        listOf(
            NtpShortcut("Google", "https://www.google.com", Icons.Rounded.Search, Color(0xFF2563EB), Color(0xFFDBEAFE)),
            NtpShortcut("YouTube", "https://www.youtube.com", Icons.Rounded.PlayCircle, Color(0xFFDC2626), Color(0xFFFEE2E2)),
            NtpShortcut("Wikipedia", "https://vi.wikipedia.org", Icons.Rounded.Language, Color(0xFF334155), Color(0xFFE2E8F0)),
            NtpShortcut("GitHub", "https://github.com", Icons.Rounded.Code, Color(0xFF0F172A), Color(0xFFE2E8F0)),
            NtpShortcut("PulseNet", "social.dev", Icons.Rounded.Forum, Color(0xFF7C3AED), Color(0xFFEDE9FE)),
            NtpShortcut("VidStream", "vidstream.dev", Icons.Rounded.PlayCircle, Color(0xFFE11D48), Color(0xFFFFE4E6)),
            NtpShortcut("DevChat", "chat.dev", Icons.Rounded.Forum, Color(0xFF0284C7), Color(0xFFE0F2FE)),
            NtpShortcut("localhost", "localhost:3000", Icons.Rounded.Computer, Color(0xFF059669), Color(0xFFD1FAE5)),
            NtpShortcut("CodeHub", "github.local/devuser", Icons.Rounded.Code, Color(0xFFEA580C), Color(0xFFFFEDD5)),
            NtpShortcut("Downloads", "downloads.dev", Icons.Rounded.Download, Color(0xFF0891B2), Color(0xFFCFFAFE)),
            NtpShortcut("TechVN", "news.tech.vn", Icons.Rounded.Newspaper, Color(0xFF4F46E5), Color(0xFFE0E7FF)),
            NtpShortcut("SpeedTest", "speedtest.net", Icons.Rounded.Speed, Color(0xFF0D9488), Color(0xFFCCFBF1)),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Spacer(Modifier.height(6.dp))

        // Cat Chrome hero mark
        Surface(
            shape = CircleShape,
            color = if (isIncognito) Color(0xFF2B2E36) else Color.White,
            shadowElevation = 8.dp,
            modifier = Modifier.size(66.dp),
        ) {
            if (isIncognito) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.VisibilityOff, "Ẩn danh", tint = Color(0xFFA78BFA), modifier = Modifier.size(34.dp))
                }
            } else {
                CatChromeMiniLogo(size = 66.dp)
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = if (isIncognito) "Cat Chrome Ẩn danh" else "Cat Chrome",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                color = fg,
            )
            Text(
                text = if (isIncognito) "Lịch sử duyệt web không được lưu trong phiên này."
                else "Tìm kiếm mọi thứ trực tiếp trên Internet thực tế",
                fontSize = 11.sp,
                color = muted,
            )
        }

        // Google Chrome-style floating search omnibox
        Row(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .height(44.dp)
                .shadow(if (isIncognito) 0.dp else 10.dp, RoundedCornerShape(99.dp))
                .background(pillBg, RoundedCornerShape(99.dp))
                .border(1.dp, if (isIncognito) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f), RoundedCornerShape(99.dp))
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Rounded.Search, null, tint = if (isIncognito) Color(0xFFA78BFA) else FluentBlue, modifier = Modifier.size(18.dp))
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = TextStyle(fontSize = 12.5.sp, color = if (isIncognito) Color.White else Color(0xFF0F172A)),
                cursorBrush = SolidColor(FluentBlue),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { if (query.isNotBlank()) onSearchSubmit(query) }),
                modifier = Modifier.weight(1f).testTag("cat_chrome_ntp_search"),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(
                            "Tìm trên ${selectedEngine.label} hoặc nhập URL (vd: wikipedia.org)",
                            fontSize = 11.5.sp,
                            color = Color(0xFF64748B),
                        )
                    }
                    inner()
                },
            )
            if (query.isNotBlank()) {
                Surface(
                    color = FluentBlue,
                    shape = CircleShape,
                    modifier = Modifier.size(26.dp).clickable { onSearchSubmit(query) },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Tìm kiếm", tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        // Search engine switcher pills
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SearchEngine.entries.forEach { engine ->
                val selected = engine == selectedEngine
                Surface(
                    color = if (selected) FluentBlue.copy(alpha = 0.16f) else if (isIncognito) Color(0xFF23262E) else palette.surfaceElevated,
                    shape = RoundedCornerShape(99.dp),
                    border = BorderStroke(0.9.dp, if (selected) FluentBlue else Color.Gray.copy(alpha = 0.22f)),
                    modifier = Modifier.clip(RoundedCornerShape(99.dp)).clickable { onSelectEngine(engine) },
                ) {
                    Text(
                        text = engine.label,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) FluentBlue else fg,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                    )
                }
            }
        }

        // Circular shortcuts grid (classic Chrome NTP style)
        FlowRow(
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            shortcuts.forEach { sc ->
                Column(
                    modifier = Modifier
                        .width(68.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onOpenShortcut(sc.url) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(if (isIncognito) Color(0xFF2B2E36) else sc.bg, CircleShape)
                            .border(0.6.dp, Color.Black.copy(alpha = 0.06f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(sc.icon, sc.label, tint = if (isIncognito) Color(0xFFE2E8F0) else sc.tint, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        text = sc.label,
                        fontSize = 9.5.sp,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        // Quick DevStore link pill
        Surface(
            color = palette.accentSoft,
            shape = RoundedCornerShape(99.dp),
            modifier = Modifier.clip(RoundedCornerShape(99.dp)).clickable { onOpenShortcut("store.devos.local") },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.Storefront, null, tint = palette.accent, modifier = Modifier.size(14.dp))
                Text("Mở DevStore để cài thêm ứng dụng", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = palette.accent)
            }
        }
    }
}

@Composable
private fun OfflineCatPage(
    isDarkChrome: Boolean,
    onWifiPhysicalNotice: () -> Unit,
    onOpenLocalhost: () -> Unit,
) {
    val palette = LocalOsPalette.current
    val bg = if (isDarkChrome) Color(0xFF1A1C23) else palette.surfaceElevated
    val fg = if (isDarkChrome) Color.White else palette.textPrimary
    val muted = if (isDarkChrome) Color(0xFF94A3B8) else palette.textMuted

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Rounded.WifiOff, null, tint = FluentRose, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(12.dp))
        Text("Meow! Không có kết nối Internet", style = MaterialTheme.typography.titleLarge, color = fg, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Bộ phát Wi-Fi trong phòng Studio 3D đang tắt. Hãy rời máy tính và nhấn F trực tiếp tại Router trên bàn — hoặc mở localhost:3000 để xem trang web cục bộ của bạn.",
            style = MaterialTheme.typography.bodySmall,
            color = muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 400.dp),
        )
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onWifiPhysicalNotice,
                colors = ButtonDefaults.buttonColors(containerColor = FluentBlue, contentColor = Color.White),
                shape = CircleShape,
            ) {
                Text("Hướng dẫn bật Wi-Fi", fontSize = 11.5.sp)
            }
            OutlinedButton(onClick = onOpenLocalhost, shape = CircleShape) {
                Text("Mở localhost:3000", fontSize = 11.5.sp)
            }
        }
    }
}

@Composable
private fun HistoryOverlay(
    history: List<BrowserHistoryEntity>,
    isDarkChrome: Boolean,
    onNavigate: (String) -> Unit,
    onClearHistory: () -> Unit,
    onClose: () -> Unit,
) {
    val palette = LocalOsPalette.current
    val bg = if (isDarkChrome) Color(0xFF1F2128) else palette.surfaceElevated
    val fg = if (isDarkChrome) Color.White else palette.textPrimary

    AnimatedVisibility(visible = true, enter = fadeIn(), exit = fadeOut()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bg)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Lịch sử Cat Chrome", style = MaterialTheme.typography.titleMedium, color = fg, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onClearHistory, shape = RoundedCornerShape(99.dp)) {
                        Text("Xóa lịch sử", fontSize = 11.sp)
                    }
                    Button(onClick = onClose, shape = RoundedCornerShape(99.dp)) {
                        Text("Đóng", fontSize = 11.sp)
                    }
                }
            }
            if (history.isEmpty()) {
                Text("Chưa có lịch sử duyệt web.", color = palette.textMuted, fontSize = 11.5.sp)
            } else {
                history.forEach { h ->
                    Surface(
                        color = if (isDarkChrome) Color(0xFF2B2E36) else palette.surfaceSubtle,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onNavigate(h.url) },
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(h.title, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(h.url, fontFamily = JetBrainsMono, fontSize = 9.5.sp, color = FluentBlue, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = palette.textMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
