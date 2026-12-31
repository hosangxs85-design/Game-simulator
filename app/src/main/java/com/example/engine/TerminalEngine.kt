package com.example.engine

import com.example.data.FileEntryEntity
import com.example.data.OsSeedData
import com.example.engine.python.PythonInterpreter
import com.example.model.AppId
import com.example.model.TerminalLine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface TerminalAction {
    data object Clear : TerminalAction
    data class Print(val lines: List<Pair<String, TerminalLine.Kind>>) : TerminalAction
    data class ChangeDir(val path: String) : TerminalAction
    data class CreateDir(val parent: String, val name: String) : TerminalAction
    data class CreateFile(val parent: String, val name: String, val content: String) : TerminalAction
    data class DeleteEntry(val entry: FileEntryEntity) : TerminalAction
    data class OpenApp(val appId: AppId, val fileId: Long? = null) : TerminalAction
    data class SetWifi(val enabled: Boolean) : TerminalAction
    data object CloseTerminal : TerminalAction
}

object TerminalEngine {
    fun execute(
        rawCommand: String,
        cwd: String,
        files: List<FileEntryEntity>,
        wifiEnabled: Boolean,
        username: String,
        installedIds: Set<String>,
    ): List<TerminalAction> {
        val cmdLine = rawCommand.trim()
        if (cmdLine.isEmpty()) return emptyList()

        // Support echo "text" > file
        val redirectMatch = Regex("^echo\\s+(.+?)\\s*>\\s*([^\\s]+)$", RegexOption.IGNORE_CASE).find(cmdLine)
        if (redirectMatch != null) {
            val text = redirectMatch.groupValues[1].trim().trim('"', '\'')
            val fileName = redirectMatch.groupValues[2].trim()
            return listOf(
                TerminalAction.CreateFile(cwd, fileName, text),
                TerminalAction.Print(listOf("Đã ghi vào $cwd\\$fileName" to TerminalLine.Kind.SUCCESS)),
            )
        }

        val parts = cmdLine.split(Regex("\\s+"))
        val cmd = parts[0].lowercase()
        val arg = cmdLine.substringAfter(' ', "").trim()

        return when (cmd) {
            "help", "?" -> listOf(
                TerminalAction.Print(
                    listOf(
                        "Các lệnh hỗ trợ trong DevShell:" to TerminalLine.Kind.INFO,
                        "  dir / ls          Liệt kê tệp và thư mục hiện tại" to TerminalLine.Kind.OUTPUT,
                        "  cd <folder>       Chuyển thư mục (vd: cd Projects, cd ..)" to TerminalLine.Kind.OUTPUT,
                        "  pwd               Hiển thị đường dẫn hiện tại" to TerminalLine.Kind.OUTPUT,
                        "  mkdir <tên>       Tạo thư mục mới" to TerminalLine.Kind.OUTPUT,
                        "  touch <tệp>       Tạo tệp trống mới" to TerminalLine.Kind.OUTPUT,
                        "  echo nội_dung>tệp Ghi nội dung vào tệp" to TerminalLine.Kind.OUTPUT,
                        "  cat / type <tệp>  Đọc nội dung tệp" to TerminalLine.Kind.OUTPUT,
                        "  python <tệp.py>   Chạy tệp Python (hoặc: python -c \"code\", python --version)" to TerminalLine.Kind.OUTPUT,
                        "  rm / del <tên>    Chuyển tệp vào Thùng rác" to TerminalLine.Kind.OUTPUT,
                        "  open <app>        Mở ứng dụng (code, browser, store, files, calc, snake)" to TerminalLine.Kind.OUTPUT,
                        "  wifi on / off     Bật hoặc tắt kết nối Wi-Fi giả lập" to TerminalLine.Kind.OUTPUT,
                        "  ping <host>       Kiểm tra kết nối mạng giả lập" to TerminalLine.Kind.OUTPUT,
                        "  ipconfig          Hiển thị thông tin địa chỉ IP" to TerminalLine.Kind.OUTPUT,
                        "  neofetch          Thông tin hệ thống DevOS 11" to TerminalLine.Kind.OUTPUT,
                        "  apps              Danh sách ứng dụng đã cài" to TerminalLine.Kind.OUTPUT,
                        "  date              Xem ngày giờ hiện tại" to TerminalLine.Kind.OUTPUT,
                        "  whoami            Xem tên người dùng" to TerminalLine.Kind.OUTPUT,
                        "  cls / clear       Xóa màn hình console" to TerminalLine.Kind.OUTPUT,
                        "  exit              Đóng cửa sổ Terminal" to TerminalLine.Kind.OUTPUT,
                    )
                )
            )
            "cls", "clear" -> listOf(TerminalAction.Clear)
            "pwd" -> listOf(TerminalAction.Print(listOf(cwd to TerminalLine.Kind.OUTPUT)))
            "whoami" -> listOf(TerminalAction.Print(listOf("devroom\\${username.lowercase().replace(' ', '_')}" to TerminalLine.Kind.OUTPUT)))
            "date" -> {
                val now = SimpleDateFormat("EEEE, dd/MM/yyyy HH:mm:ss", Locale("vi", "VN")).format(Date())
                listOf(TerminalAction.Print(listOf(now to TerminalLine.Kind.OUTPUT)))
            }
            "dir", "ls" -> {
                val items = files.filter { !it.isTrashed && it.parentPath.equals(cwd, ignoreCase = true) }
                if (items.isEmpty()) {
                    listOf(TerminalAction.Print(listOf("(Thư mục trống)" to TerminalLine.Kind.INFO)))
                } else {
                    val lines = mutableListOf<Pair<String, TerminalLine.Kind>>()
                    lines.add(" Directory of $cwd" to TerminalLine.Kind.INFO)
                    items.forEach {
                        val tag = if (it.isFolder) "<DIR>     " else "${it.sizeBytes.toString().padStart(7)} B "
                        lines.add(" $tag ${it.name}" to TerminalLine.Kind.OUTPUT)
                    }
                    listOf(TerminalAction.Print(lines))
                }
            }
            "cd" -> {
                when {
                    arg.isEmpty() -> listOf(TerminalAction.Print(listOf(cwd to TerminalLine.Kind.OUTPUT)))
                    arg == ".." -> {
                        val parent = if (cwd.count { it == '\\' } <= 1) OsSeedData.ROOT_DRIVE else cwd.substringBeforeLast('\\')
                        listOf(TerminalAction.ChangeDir(parent))
                    }
                    arg == "~" -> listOf(TerminalAction.ChangeDir(OsSeedData.USER_HOME))
                    else -> {
                        val target = files.firstOrNull {
                            !it.isTrashed && it.isFolder &&
                                it.parentPath.equals(cwd, ignoreCase = true) &&
                                it.name.equals(arg, ignoreCase = true)
                        }
                        if (target != null) {
                            listOf(TerminalAction.ChangeDir(OsSeedData.joinPath(cwd, target.name)))
                        } else {
                            listOf(TerminalAction.Print(listOf("Không tìm thấy thư mục: $arg" to TerminalLine.Kind.ERROR)))
                        }
                    }
                }
            }
            "mkdir" -> {
                if (arg.isEmpty()) {
                    listOf(TerminalAction.Print(listOf("Cú pháp: mkdir <ten_thu_muc>" to TerminalLine.Kind.ERROR)))
                } else {
                    listOf(
                        TerminalAction.CreateDir(cwd, arg),
                        TerminalAction.Print(listOf("Đã tạo thư mục: $arg" to TerminalLine.Kind.SUCCESS)),
                    )
                }
            }
            "touch" -> {
                if (arg.isEmpty()) {
                    listOf(TerminalAction.Print(listOf("Cú pháp: touch <ten_tep>" to TerminalLine.Kind.ERROR)))
                } else {
                    listOf(
                        TerminalAction.CreateFile(cwd, arg, ""),
                        TerminalAction.Print(listOf("Đã tạo tệp: $arg" to TerminalLine.Kind.SUCCESS)),
                    )
                }
            }
            "cat", "type" -> {
                val target = files.firstOrNull {
                    !it.isTrashed && !it.isFolder &&
                        it.parentPath.equals(cwd, ignoreCase = true) &&
                        it.name.equals(arg, ignoreCase = true)
                }
                if (target != null) {
                    val contentLines = target.content.ifBlank { "(Tệp trống)" }.lines()
                        .map { it to TerminalLine.Kind.OUTPUT }
                    listOf(TerminalAction.Print(contentLines))
                } else {
                    listOf(TerminalAction.Print(listOf("Không tìm thấy tệp: $arg" to TerminalLine.Kind.ERROR)))
                }
            }
            "rm", "del" -> {
                val target = files.firstOrNull {
                    !it.isTrashed &&
                        it.parentPath.equals(cwd, ignoreCase = true) &&
                        it.name.equals(arg, ignoreCase = true)
                }
                if (target != null) {
                    listOf(
                        TerminalAction.DeleteEntry(target),
                        TerminalAction.Print(listOf("Đã chuyển '${target.name}' vào Thùng rác." to TerminalLine.Kind.SUCCESS)),
                    )
                } else {
                    listOf(TerminalAction.Print(listOf("Không tìm thấy: $arg" to TerminalLine.Kind.ERROR)))
                }
            }
            "echo" -> listOf(TerminalAction.Print(listOf(arg.trim('"', '\'') to TerminalLine.Kind.OUTPUT)))
            "wifi" -> when (arg.lowercase()) {
                "on", "off" -> listOf(
                    TerminalAction.Print(
                        listOf("Không thể bật/tắt Wi-Fi từ xa! Hãy rời PC và bấm vào Bộ phát Wi-Fi trên bàn trong phòng 3D." to TerminalLine.Kind.ERROR)
                    )
                )
                else -> listOf(
                    TerminalAction.Print(
                        listOf("Wi-Fi hiện tại: ${if (wifiEnabled) "ĐÃ KẾT NỐI (DevRoom-5G)" else "NGẮT KẾT NỐI (Router đang tắt)"}" to TerminalLine.Kind.INFO)
                    )
                )
            }
            "ipconfig" -> listOf(
                TerminalAction.Print(
                    if (wifiEnabled) {
                        listOf(
                            "Wireless LAN adapter Wi-Fi 6E:" to TerminalLine.Kind.INFO,
                            "   Connection-specific DNS : devroom.local" to TerminalLine.Kind.OUTPUT,
                            "   IPv4 Address            : 192.168.1.42" to TerminalLine.Kind.OUTPUT,
                            "   Subnet Mask             : 255.255.255.0" to TerminalLine.Kind.OUTPUT,
                            "   Default Gateway         : 192.168.1.1" to TerminalLine.Kind.OUTPUT,
                        )
                    } else {
                        listOf("Wireless LAN adapter Wi-Fi: Media disconnected" to TerminalLine.Kind.ERROR)
                    }
                )
            )
            "ping" -> {
                val host = arg.ifBlank { "search.dev" }
                if (!wifiEnabled && host != "localhost" && host != "127.0.0.1") {
                    listOf(TerminalAction.Print(listOf("Ping request could not find host $host. Hãy bật Wi-Fi!" to TerminalLine.Kind.ERROR)))
                } else {
                    listOf(
                        TerminalAction.Print(
                            listOf(
                                "Pinging $host [192.168.1.10] with 32 bytes of data:" to TerminalLine.Kind.INFO,
                                "Reply from 192.168.1.10: bytes=32 time=11ms TTL=64" to TerminalLine.Kind.SUCCESS,
                                "Reply from 192.168.1.10: bytes=32 time=13ms TTL=64" to TerminalLine.Kind.SUCCESS,
                                "Packets: Sent = 2, Received = 2, Lost = 0 (0% loss)" to TerminalLine.Kind.OUTPUT,
                            )
                        )
                    )
                }
            }
            "neofetch", "systeminfo" -> listOf(
                TerminalAction.Print(
                    listOf(
                        "   ▄▄▄▄▄  ▄▄▄▄▄     $username@DevRoom-PC" to TerminalLine.Kind.INFO,
                        "   ██  █  █  ██     ----------------------" to TerminalLine.Kind.INFO,
                        "   ▀▀▀▀▀  ▀▀▀▀▀     OS: DevOS 11 Pro 26H2" to TerminalLine.Kind.OUTPUT,
                        "   ▄▄▄▄▄  ▄▄▄▄▄     Kernel: DevNT 11.4.2" to TerminalLine.Kind.OUTPUT,
                        "   ██  █  █  ██     CPU: Ryzen 9 9900X (12 cores)" to TerminalLine.Kind.OUTPUT,
                        "   ▀▀▀▀▀  ▀▀▀▀▀     RAM: 32 GB DDR5 @ 6000MHz" to TerminalLine.Kind.OUTPUT,
                        "                    Storage: 1 TB NVMe SSD" to TerminalLine.Kind.OUTPUT,
                        "                    Network: ${if (wifiEnabled) "Wi-Fi 6E Online" else "Offline"}" to TerminalLine.Kind.OUTPUT,
                    )
                )
            )
            "apps" -> {
                val installed = OsSeedData.allApps.filter { it.appId.key in installedIds }
                listOf(
                    TerminalAction.Print(
                        installed.map { "• ${it.shortTitle} (v${it.version}) - ${it.category}" to TerminalLine.Kind.OUTPUT }
                    )
                )
            }
            "open", "code" -> {
                val targetApp = when (arg.lowercase()) {
                    "code", "codestudio", "ide" -> AppId.CODE_STUDIO
                    "browser", "edgenet", "web", "cat", "chrome", "catchrome" -> AppId.EDGENET
                    "store", "devstore" -> AppId.DEV_STORE
                    "files", "explorer", "pc" -> AppId.EXPLORER
                    "notepad", "note" -> AppId.NOTEPAD
                    "settings" -> AppId.SETTINGS
                    "task", "taskmgr" -> AppId.TASK_MANAGER
                    "calc" -> AppId.CALC_PRO
                    "snake" -> AppId.SNAKE_IDE
                    "music" -> AppId.MUSIC_VIBE
                    "vm", "linux", "novnc", "webrtc" -> AppId.LINUX_VM
                    else -> null
                }
                if (targetApp != null) {
                    listOf(
                        TerminalAction.OpenApp(targetApp),
                        TerminalAction.Print(listOf("Đang mở ${OsSeedData.specFor(targetApp).title}..." to TerminalLine.Kind.SUCCESS)),
                    )
                } else {
                    val fileMatch = files.firstOrNull {
                        !it.isTrashed && !it.isFolder &&
                            it.parentPath.equals(cwd, ignoreCase = true) &&
                            it.name.equals(arg, ignoreCase = true)
                    }
                    if (fileMatch != null) {
                        listOf(TerminalAction.OpenApp(AppId.CODE_STUDIO, fileMatch.id))
                    } else {
                        listOf(TerminalAction.Print(listOf("Không tìm thấy ứng dụng/tệp: $arg" to TerminalLine.Kind.ERROR)))
                    }
                }
            }
            "python", "python3", "py" -> {
                when {
                    arg.isEmpty() || arg == "--version" || arg == "-V" -> {
                        listOf(
                            TerminalAction.Print(
                                listOf(
                                    PythonInterpreter.VERSION_BANNER to TerminalLine.Kind.INFO,
                                    "Dùng: python <tệp.py>  |  python -c \"print(2**10)\"  |  hoặc mở tab REPL trong CodeStudio." to TerminalLine.Kind.OUTPUT,
                                )
                            )
                        )
                    }
                    arg.startsWith("-c ") -> {
                        val inlineCode = arg.removePrefix("-c ").trim().let { raw ->
                            if ((raw.startsWith('"') && raw.endsWith('"')) || (raw.startsWith('\'') && raw.endsWith('\''))) {
                                raw.substring(1, raw.length - 1)
                            } else raw
                        }
                        val res = PythonInterpreter.run("<string>", inlineCode, cwd = cwd)
                        val kind = if (res.success) TerminalLine.Kind.OUTPUT else TerminalLine.Kind.ERROR
                        val lines = if (res.outputLines.isEmpty()) {
                            listOf("(Hoàn tất trong ${res.durationMs}ms)" to TerminalLine.Kind.SUCCESS)
                        } else {
                            res.outputLines.map { it to kind }
                        }
                        listOf(TerminalAction.Print(lines))
                    }
                    else -> {
                        val target = files.firstOrNull {
                            !it.isTrashed && !it.isFolder &&
                                it.parentPath.equals(cwd, ignoreCase = true) &&
                                it.name.equals(arg, ignoreCase = true)
                        } ?: files.firstOrNull {
                            !it.isTrashed && !it.isFolder &&
                                it.parentPath.equals(OsSeedData.PROJECTS_PATH, ignoreCase = true) &&
                                it.name.equals(arg, ignoreCase = true)
                        }
                        if (target == null) {
                            listOf(
                                TerminalAction.Print(
                                    listOf("python: can't open file '$arg': [Errno 2] No such file or directory" to TerminalLine.Kind.ERROR)
                                )
                            )
                        } else {
                            val res = PythonInterpreter.run(target.name, target.content, cwd = cwd)
                            val kind = if (res.success) TerminalLine.Kind.OUTPUT else TerminalLine.Kind.ERROR
                            val lines = buildList {
                                res.outputLines.forEach { add(it to kind) }
                                if (res.outputLines.isEmpty()) add("(Không có output)" to TerminalLine.Kind.INFO)
                                add(
                                    (if (res.success) "Exit code 0 (${res.durationMs}ms)" else "Exit code 1 (${res.durationMs}ms)") to
                                        if (res.success) TerminalLine.Kind.SUCCESS else TerminalLine.Kind.ERROR
                                )
                            }
                            listOf(TerminalAction.Print(lines))
                        }
                    }
                }
            }
            "exit" -> listOf(TerminalAction.CloseTerminal)
            else -> listOf(
                TerminalAction.Print(
                    listOf("Lệnh '$cmd' không tồn tại. Gõ 'help' để xem danh sách lệnh." to TerminalLine.Kind.ERROR)
                )
            )
        }
    }
}
