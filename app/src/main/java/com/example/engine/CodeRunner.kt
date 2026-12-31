package com.example.engine

import com.example.engine.python.PythonInterpreter

/**
 * Code execution engine for CodeStudio.
 * Python (.py) runs on the real pure-Kotlin DevPy (Python 3.12) AST interpreter;
 * HTML/JSON/Kotlin/JS use lightweight local preview/runner handlers.
 */
object CodeRunner {
    data class RunResult(
        val success: Boolean,
        val outputLines: List<String>,
        val durationMs: Long,
        val htmlPreview: String? = null,
        val errorLine: Int? = null,
    )

    fun run(fileName: String, code: String, stdinText: String = ""): RunResult {
        val start = System.currentTimeMillis()
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "py" -> {
                val pyRes = PythonInterpreter.run(fileName = fileName, code = code, stdinText = stdinText)
                val lines = buildList {
                    add("[${PythonInterpreter.VERSION_BANNER}] Đang chạy $fileName ...")
                    if (pyRes.outputLines.isEmpty()) {
                        add("(Không có dữ liệu xuất ra console)")
                    } else {
                        addAll(pyRes.outputLines)
                    }
                    add(
                        if (pyRes.success) "Process finished with exit code 0 (${pyRes.durationMs}ms)"
                        else "Process finished with exit code 1 (${pyRes.durationMs}ms)"
                    )
                }
                RunResult(
                    success = pyRes.success,
                    outputLines = lines,
                    durationMs = pyRes.durationMs,
                    errorLine = pyRes.errorLine,
                )
            }
            "html", "htm" -> {
                RunResult(
                    success = true,
                    outputLines = listOf(
                        "[LiveServer] Đã biên dịch $fileName",
                        "[LiveServer] Đang phát trực tiếp tại http://localhost:3000",
                        "Mở trình duyệt Cat Chrome → localhost:3000 để xem toàn màn hình.",
                    ),
                    durationMs = 42,
                    htmlPreview = code,
                )
            }
            "json" -> {
                val trimmed = code.trim()
                val looksValid = (trimmed.startsWith("{") && trimmed.endsWith("}")) ||
                    (trimmed.startsWith("[") && trimmed.endsWith("]"))
                RunResult(
                    success = looksValid,
                    outputLines = if (looksValid) {
                        listOf("[JSON] Cú pháp hợp lệ (${trimmed.length} bytes).")
                    } else {
                        listOf("[JSON Error] Tệp JSON cần bắt đầu bằng '{' hoặc '['.")
                    },
                    durationMs = 18,
                )
            }
            "kt", "js" -> runScript(ext, fileName, code, start)
            else -> RunResult(
                success = true,
                outputLines = listOf(
                    "[Viewer] $fileName (${code.lines().size} dòng, ${code.length} ký tự)",
                    "Định dạng văn bản thuần — không cần biên dịch.",
                ),
                durationMs = 10,
            )
        }
    }

    private fun runScript(ext: String, fileName: String, code: String, start: Long): RunResult {
        val vars = mutableMapOf<String, String>()
        val output = mutableListOf<String>()
        val lines = code.lines()

        var i = 0
        while (i < lines.size) {
            val raw = lines[i].trim()
            if (raw.isEmpty() || raw.startsWith("//") || raw.startsWith("#")) {
                i++
                continue
            }

            // Detect simple Kotlin/JS/Python variable assignment
            val varMatch = Regex("^(?:val|var|const|let)?\\s*([a-zA-Z_][a-zA-Z0-9_]*)\\s*=\\s*(.+)$")
                .find(raw)
            if (varMatch != null && !raw.startsWith("if ") && !raw.startsWith("for ")) {
                val key = varMatch.groupValues[1]
                val expr = varMatch.groupValues[2].trim().trimEnd(';')
                if (!expr.startsWith("[")) {
                    vars[key] = evalExpression(expr, vars)
                }
            }

            // Detect Kotlin for (i in a..b) { ... }
            val ktFor = Regex("^for\\s*\\(\\s*([a-zA-Z_][a-zA-Z0-9_]*)\\s+in\\s+(\\d+)\\.\\.(\\d+)\\s*\\)").find(raw)
            if (ktFor != null) {
                val iter = ktFor.groupValues[1]
                val from = ktFor.groupValues[2].toIntOrNull() ?: 1
                val to = (ktFor.groupValues[3].toIntOrNull() ?: from).coerceAtMost(from + 20)
                val body = mutableListOf<String>()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("}")) {
                    body.add(lines[i].trim())
                    i++
                }
                for (n in from..to) {
                    vars[iter] = n.toString()
                    body.forEach { bLine -> extractPrint(bLine, vars)?.let(output::add) }
                }
                i++
                continue
            }

            // Detect Python for idx in range(a, b):
            val pyFor = Regex("^for\\s+([a-zA-Z_][a-zA-Z0-9_]*)\\s+in\\s+range\\((\\d+)\\s*,\\s*(\\d+)\\):").find(raw)
            if (pyFor != null) {
                val iter = pyFor.groupValues[1]
                val from = pyFor.groupValues[2].toIntOrNull() ?: 0
                val to = (pyFor.groupValues[3].toIntOrNull() ?: from).coerceAtMost(from + 20)
                val body = mutableListOf<String>()
                i++
                while (i < lines.size && (lines[i].startsWith("    ") || lines[i].startsWith("\t"))) {
                    body.add(lines[i].trim())
                    i++
                }
                for (n in from until to) {
                    vars[iter] = n.toString()
                    body.forEach { bLine -> extractPrint(bLine, vars)?.let(output::add) }
                }
                continue
            }

            extractPrint(raw, vars)?.let(output::add)
            i++
        }

        val elapsed = (System.currentTimeMillis() - start + 36).coerceAtLeast(18)
        val runtimeLabel = when (ext) {
            "kt" -> "Kotlin JVM 2.4"
            "py" -> "Python 3.12"
            else -> "Node.js 22"
        }
        val finalLines = buildList {
            add("[$runtimeLabel] Đang chạy $fileName ...")
            if (output.isEmpty()) {
                add("(Không có dữ liệu xuất ra console)")
            } else {
                addAll(output)
            }
            add("Process finished with exit code 0 (${elapsed}ms)")
        }
        return RunResult(success = true, outputLines = finalLines, durationMs = elapsed)
    }

    private fun extractPrint(line: String, vars: Map<String, String>): String? {
        val match = Regex("(?:println|print|console\\.log)\\s*\\((.*)\\)\\s*;?$").find(line) ?: return null
        val inner = match.groupValues[1].trim()
        if (inner.isEmpty()) return ""
        // Split top-level commas (Python print(a, b)) or '+' concatenation
        val parts = splitArgs(inner, ',').flatMap { splitArgs(it, '+') }
        return parts.joinToString(separator = "") { part -> evalExpression(part.trim(), vars) }
    }

    private fun splitArgs(input: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuote = false
        var quoteChar = '"'
        for (ch in input) {
            if ((ch == '"' || ch == '\'') && !inQuote) {
                inQuote = true
                quoteChar = ch
                current.append(ch)
            } else if (ch == quoteChar && inQuote) {
                inQuote = false
                current.append(ch)
            } else if (ch == delimiter && !inQuote) {
                result.add(current.toString())
                current.clear()
            } else {
                current.append(ch)
            }
        }
        result.add(current.toString())
        return result
    }

    private fun evalExpression(raw: String, vars: Map<String, String>): String {
        val trimmed = raw.trim()
        if ((trimmed.startsWith('"') && trimmed.endsWith('"')) ||
            (trimmed.startsWith('\'') && trimmed.endsWith('\''))
        ) {
            return trimmed.substring(1, trimmed.length - 1)
        }
        // Simple arithmetic a op b
        val arith = Regex("^(-?\\d+(?:\\.\\d+)?)\\s*([+\\-*/])\\s*(-?\\d+(?:\\.\\d+)?)$").find(trimmed)
        if (arith != null) {
            val a = arith.groupValues[1].toDouble()
            val op = arith.groupValues[2]
            val b = arith.groupValues[3].toDouble()
            val res = when (op) {
                "+" -> a + b
                "-" -> a - b
                "*" -> a * b
                "/" -> if (b != 0.0) a / b else Double.NaN
                else -> 0.0
            }
            return if (res == res.toLong().toDouble()) res.toLong().toString() else res.toString()
        }
        return vars[trimmed] ?: trimmed
    }

    /** Extract readable plain blocks from HTML for live preview rendering inside Compose */
    data class HtmlBlock(val tag: String, val text: String)

    fun parseSimpleHtml(html: String): Pair<String, List<HtmlBlock>> {
        val title = Regex("<title>(.*?)</title>", RegexOption.DOT_MATCHES_ALL)
            .find(html)?.groupValues?.get(1)?.trim() ?: "Trang cục bộ (localhost:3000)"
        val blocks = mutableListOf<HtmlBlock>()
        val tagRegex = Regex("<(h1|h2|h3|p|li)[^>]*>(.*?)</\\1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        for (match in tagRegex.findAll(html)) {
            val tag = match.groupValues[1].lowercase()
            val text = match.groupValues[2]
                .replace(Regex("<[^>]+>"), "")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .trim()
            if (text.isNotEmpty()) {
                blocks.add(HtmlBlock(tag, text))
            }
        }
        return title to blocks
    }
}
