package com.example.data

import com.example.model.AppId
import com.example.model.DownloadableStarter
import com.example.model.OsAppSpec
import com.example.model.SimulatedRepo
import com.example.model.WallpaperOption

object OsSeedData {
    const val ROOT_DRIVE = "C:\\"
    const val USER_HOME = "C:\\Users\\Dev"
    const val DESKTOP_PATH = "C:\\Users\\Dev\\Desktop"
    const val DOCUMENTS_PATH = "C:\\Users\\Dev\\Documents"
    const val DOWNLOADS_PATH = "C:\\Users\\Dev\\Downloads"
    const val PROJECTS_PATH = "C:\\Users\\Dev\\Projects"
    const val PICTURES_PATH = "C:\\Users\\Dev\\Pictures"

    val wallpapers = listOf(
        WallpaperOption("winmac", "Aura Glass", "Lai Windows 11 Bloom & lụa kính macOS"),
        WallpaperOption("sequoia", "Sequoia Silk", "Dải lụa kính mờ macOS"),
        WallpaperOption("bloom", "Bloom Blue", "Kính xanh sapphire tối giản"),
        WallpaperOption("cyber", "Neon Dusk", "Sóng hoàng hôn ấm tím"),
        WallpaperOption("city", "Rainy Skyline", "Cửa sổ thành phố đêm mưa"),
        WallpaperOption("minimal", "Obsidian Grid", "Tối giản cho lập trình viên"),
    )

    val allApps: List<OsAppSpec> = listOf(
        OsAppSpec(
            appId = AppId.EXPLORER,
            title = "This PC (File Explorer)",
            shortTitle = "This PC",
            description = "Quản lý ổ đĩa, thư mục, tệp tin, tìm kiếm và thùng rác.",
            category = "Hệ thống",
            sizeMb = 18,
            rating = 4.9f,
            isSystem = true,
            accentHex = 0xFF38BDF8,
            version = "11.2.0",
        ),
        OsAppSpec(
            appId = AppId.CODE_STUDIO,
            title = "CodeStudio IDE",
            shortTitle = "CodeStudio",
            description = "Trình soạn thảo mã nguồn với highlight cú pháp, chạy code Kotlin/Python/JS và xem trước HTML.",
            category = "Lập trình",
            sizeMb = 142,
            rating = 4.9f,
            isSystem = true,
            accentHex = 0xFF0EA5E9,
            version = "2.4.1",
        ),
        OsAppSpec(
            appId = AppId.EDGENET,
            title = "Cat Chrome",
            shortTitle = "Cat Chrome",
            description = "Trình duyệt web lấy cảm hứng từ Google Chrome: tìm kiếm thật, duyệt mọi website, đa tab, dấu trang, lịch sử và localhost:3000.",
            category = "Internet",
            sizeMb = 112,
            rating = 4.9f,
            isSystem = true,
            accentHex = 0xFF38BDF8,
            version = "131.0",
        ),
        OsAppSpec(
            appId = AppId.DEV_STORE,
            title = "DevStore",
            shortTitle = "DevStore",
            description = "Kho ứng dụng để tải xuống, cài đặt và gỡ cài đặt phần mềm cho DevOS 11.",
            category = "Hệ thống",
            sizeMb = 24,
            rating = 4.7f,
            isSystem = true,
            accentHex = 0xFF6366F1,
            version = "3.1.0",
        ),
        OsAppSpec(
            appId = AppId.TERMINAL,
            title = "DevShell Terminal",
            shortTitle = "Terminal",
            description = "Cửa sổ dòng lệnh PowerShell giả lập kết nối trực tiếp hệ thống tệp.",
            category = "Lập trình",
            sizeMb = 12,
            rating = 4.9f,
            isSystem = true,
            accentHex = 0xFF10B981,
            version = "7.4.0",
        ),
        OsAppSpec(
            appId = AppId.NOTEPAD,
            title = "Notepad",
            shortTitle = "Notepad",
            description = "Trình ghi chú và chỉnh sửa tệp văn bản nhẹ, nhanh, lưu trực tiếp vào ổ đĩa.",
            category = "Văn phòng",
            sizeMb = 8,
            rating = 4.6f,
            isSystem = true,
            accentHex = 0xFF60A5FA,
            version = "11.4.2",
        ),
        OsAppSpec(
            appId = AppId.TASK_MANAGER,
            title = "Task Manager",
            shortTitle = "Task Mgr",
            description = "Theo dõi biểu đồ CPU, RAM, ổ đĩa, mạng và quản lý tiến trình đang mở.",
            category = "Hệ thống",
            sizeMb = 10,
            rating = 4.8f,
            isSystem = true,
            accentHex = 0xFFF59E0B,
            version = "11.0.5",
        ),
        OsAppSpec(
            appId = AppId.SETTINGS,
            title = "Settings",
            shortTitle = "Settings",
            description = "Cài đặt hình nền, chủ đề sáng/tối, màu nhấn, Wi-Fi, hệ thống và lưu trữ.",
            category = "Hệ thống",
            sizeMb = 16,
            rating = 4.8f,
            isSystem = true,
            accentHex = 0xFF8B5CF6,
            version = "11.2.4",
        ),
        OsAppSpec(
            appId = AppId.RECYCLE_BIN,
            title = "Recycle Bin",
            shortTitle = "Thùng rác",
            description = "Khôi phục tệp đã xóa hoặc dọn sạch thùng rác để giải phóng dung lượng.",
            category = "Hệ thống",
            sizeMb = 2,
            rating = 4.5f,
            isSystem = true,
            accentHex = 0xFF94A3B8,
            version = "11.0.0",
        ),
        OsAppSpec(
            appId = AppId.LINUX_VM,
            title = "Linux VM (Stream Gateway)",
            shortTitle = "Linux VM",
            description = "Khung stream Linux VM thật qua noVNC/WebRTC Gateway, kèm REST Control API và Bridge API đồng bộ nguồn, Wi-Fi, USB/Serial từ phòng 3D.",
            category = "Hệ thống",
            sizeMb = 14,
            rating = 5.0f,
            isSystem = true,
            accentHex = 0xFF10B981,
            version = "1.0.0",
        ),
        // Installable Store Apps
        OsAppSpec(
            appId = AppId.CALC_PRO,
            title = "Calc Pro",
            shortTitle = "Calc Pro",
            description = "Máy tính khoa học và lập trình viên gọn gàng, hỗ trợ phần trăm, lũy thừa, căn bậc hai.",
            category = "Tiện ích",
            sizeMb = 14,
            rating = 4.8f,
            isSystem = false,
            accentHex = 0xFF22D3EE,
            version = "1.8.0",
        ),
        OsAppSpec(
            appId = AppId.SNAKE_IDE,
            title = "Snake IDE",
            shortTitle = "Snake IDE",
            description = "Trò chơi rắn săn mồi phong cách neon retro giải trí ngay giữa giờ code!",
            category = "Giải trí",
            sizeMb = 28,
            rating = 4.9f,
            isSystem = false,
            accentHex = 0xFF34D399,
            version = "2.0.3",
        ),
        OsAppSpec(
            appId = AppId.MUSIC_VIBE,
            title = "Music Vibe",
            shortTitle = "Music Vibe",
            description = "Trình phát lo-fi tập trung với bộ cân bằng sóng âm sống động và danh sách bài hát đêm mưa.",
            category = "Giải trí",
            sizeMb = 36,
            rating = 4.7f,
            isSystem = false,
            accentHex = 0xFFF43F5E,
            version = "1.5.2",
        ),
        OsAppSpec(
            appId = AppId.GIT_PULSE,
            title = "GitPulse",
            shortTitle = "GitPulse",
            description = "Quản lý kho mã nguồn cục bộ, xem diff nhanh và thực hiện commit / push giả lập.",
            category = "Lập trình",
            sizeMb = 44,
            rating = 4.8f,
            isSystem = false,
            accentHex = 0xFFF97316,
            version = "1.3.0",
        ),
        OsAppSpec(
            appId = AppId.MD_NOTES,
            title = "MD Notes",
            shortTitle = "MD Notes",
            description = "Xem trước Markdown trực quan từ thư mục Documents với giao diện đọc sạch sẽ.",
            category = "Văn phòng",
            sizeMb = 19,
            rating = 4.6f,
            isSystem = false,
            accentHex = 0xFFA78BFA,
            version = "1.1.4",
        ),
    )

    val defaultInstalledAppIds: List<String> = allApps.filter { it.isSystem }.map { it.appId.key }

    fun specFor(appId: AppId): OsAppSpec = allApps.first { it.appId == appId }

    fun initialFiles(): List<FileEntryEntity> = emptyList()

    fun initialBookmarks(): List<BookmarkEntity> = listOf(
        BookmarkEntity(url = "https://www.google.com", title = "Google"),
        BookmarkEntity(url = "https://www.youtube.com", title = "YouTube"),
        BookmarkEntity(url = "https://vi.wikipedia.org", title = "Wikipedia"),
        BookmarkEntity(url = "https://github.com", title = "GitHub"),
        BookmarkEntity(url = "social.dev", title = "PulseNet"),
        BookmarkEntity(url = "vidstream.dev", title = "VidStream"),
        BookmarkEntity(url = "chat.dev", title = "DevChat"),
        BookmarkEntity(url = "localhost:3000", title = "Localhost:3000"),
    )

    val simulatedRepos: List<SimulatedRepo> = listOf(
        SimulatedRepo(
            owner = "devuser",
            name = "weather-cli-kt",
            language = "Kotlin",
            stars = 128,
            description = "Công cụ dòng lệnh hiển thị dự báo thời tiết giả lập cực nhanh bằng Kotlin.",
            files = listOf(
                "weather.kt" to """
                    fun main() {
                        val city = "TP. Hồ Chí Minh"
                        val temp = 29
                        println("Thời tiết tại " + city + ": " + temp + "°C - Trời mát mẻ")
                        println("Độ ẩm: 74% | Gió: 12 km/h")
                    }
                """.trimIndent()
            ),
        ),
        SimulatedRepo(
            owner = "devos-labs",
            name = "portfolio-neon",
            language = "HTML",
            stars = 342,
            description = "Mẫu trang web cá nhân hiện đại tương thích trực tiếp với localhost:3000.",
            files = listOf(
                "portfolio.html" to """
                    <!DOCTYPE html>
                    <html>
                    <body>
                      <h1>Neon Portfolio</h1>
                      <p>Thiết kế tối giản cho lập trình viên full-stack.</p>
                      <div class="card">
                        <h2>Liên hệ</h2>
                        <p>Email: dev@devos.local</p>
                      </div>
                    </body>
                    </html>
                """.trimIndent()
            ),
        ),
        SimulatedRepo(
            owner = "vn-python",
            name = "quick-math-py",
            language = "Python",
            stars = 86,
            description = "Tập hợp snippet tính toán chuỗi Fibonacci và thống kê cơ bản.",
            files = listOf(
                "math_demo.py" to """
                    import math

                    def fib(n):
                        a, b = 0, 1
                        out = []
                        for _ in range(n):
                            out.append(a)
                            a, b = b, a + b
                        return out

                    seq = fib(10)
                    print("Fibonacci(10):", seq)
                    print(f"Tổng = {sum(seq)}, GCD(48, 18) = {math.gcd(48, 18)}")
                """.trimIndent()
            ),
        ),
    )

    val downloadableStarters: List<DownloadableStarter> = listOf(
        DownloadableStarter(
            fileName = "api_mock.json",
            mimeType = "application/json",
            description = "Dữ liệu JSON mẫu chứa danh sách người dùng và trạng thái server.",
            content = """
                {
                  "service": "DevOS Cloud API",
                  "status": "online",
                  "region": "ap-southeast-1",
                  "latencyMs": 14,
                  "users": [
                    { "id": 1, "name": "Minh Dev", "role": "Android Engineer" },
                    { "id": 2, "name": "Linh UI", "role": "Product Designer" }
                  ]
                }
            """.trimIndent(),
        ),
        DownloadableStarter(
            fileName = "timer_demo.js",
            mimeType = "text/javascript",
            description = "Script JavaScript minh họa bộ đếm Pomodoro tập trung.",
            content = """
                const session = "Pomodoro 25 phút";
                console.log("Bắt đầu phiên: " + session);
                console.log("Gợi ý: Tắt thông báo để tập trung sâu.");
                console.log("Hoàn thành khởi tạo!");
            """.trimIndent(),
        ),
        DownloadableStarter(
            fileName = "checklist_release.md",
            mimeType = "text/markdown",
            description = "Danh sách kiểm tra trước khi phát hành ứng dụng.",
            content = """
                # Checklist Phát Hành

                - Kiểm tra giao diện trên màn hình dọc & ngang
                - Kiểm tra lưu trữ dữ liệu cục bộ
                - Kiểm tra mất kết nối Wi-Fi giả lập
                - Dọn dẹp các tệp tạm trong Downloads
            """.trimIndent(),
        ),
    )

    val newsArticles = listOf(
        Triple(
            "DevOS 11 26H2 chính thức tối ưu chế độ đa cửa sổ cảm ứng",
            "Bản cập nhật mới nâng cấp thanh tác vụ kính mờ, quản lý tệp đồng bộ và trình chạy code trực tiếp ngay trên máy tính.",
            "Hôm nay • Công nghệ",
        ),
        Triple(
            "5 thói quen giúp lập trình viên làm việc tập trung hơn vào ban đêm",
            "Sử dụng ánh sáng đèn bàn ấm, chia nhỏ công việc thành sprint 25 phút và bật âm nhạc lo-fi dịu nhẹ.",
            "2 giờ trước • Lối sống",
        ),
        Triple(
            "Jetpack Compose và Kotlin dẫn đầu xu hướng phát triển Android hiện đại",
            "Kiến trúc khai báo UI giúp rút ngắn thời gian dựng màn hình, hỗ trợ adaptive layout mượt mà trên điện thoại và máy tính bảng.",
            "5 giờ trước • Lập trình",
        ),
        Triple(
            "Tại sao giả lập hệ điều hành cục bộ là công cụ học tập tuyệt vời?",
            "Người mới có thể tự do thử nghiệm lệnh Terminal, cấu trúc thư mục và HTTP localhost mà không lo hỏng hệ thống thật.",
            "Hôm qua • Giáo dục",
        ),
    )

    fun mimeTypeFor(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "kt", "kts" -> "text/x-kotlin"
            "py" -> "text/x-python"
            "js", "ts" -> "text/javascript"
            "html", "htm" -> "text/html"
            "css" -> "text/css"
            "md" -> "text/markdown"
            "json" -> "application/json"
            else -> "text/plain"
        }
    }

    fun joinPath(parent: String, child: String): String {
        return if (parent.endsWith("\\")) "$parent$child" else "$parent\\$child"
    }
}
