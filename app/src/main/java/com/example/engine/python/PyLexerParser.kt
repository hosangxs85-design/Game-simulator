package com.example.engine.python

// ---------- AST ----------

sealed class PyStmt(val line: Int) {
    class ExprStmt(val expr: PyExpr, line: Int) : PyStmt(line)
    class Assign(val targets: List<PyExpr>, val value: PyExpr, line: Int) : PyStmt(line)
    class AugAssign(val target: PyExpr, val op: String, val value: PyExpr, line: Int) : PyStmt(line)
    class If(
        val branches: List<Pair<PyExpr, List<PyStmt>>>,
        val elseBody: List<PyStmt>,
        line: Int,
    ) : PyStmt(line)
    class While(val cond: PyExpr, val body: List<PyStmt>, val elseBody: List<PyStmt>, line: Int) : PyStmt(line)
    class For(
        val target: PyExpr,
        val iter: PyExpr,
        val body: List<PyStmt>,
        val elseBody: List<PyStmt>,
        line: Int,
    ) : PyStmt(line)
    class Def(
        val name: String,
        val params: List<PyParam>,
        val varArgName: String?,
        val body: List<PyStmt>,
        line: Int,
    ) : PyStmt(line)
    class ClassDef(
        val name: String,
        val baseName: String?,
        val body: List<PyStmt>,
        line: Int,
    ) : PyStmt(line)
    class Return(val value: PyExpr?, line: Int) : PyStmt(line)
    class Break(line: Int) : PyStmt(line)
    class Continue(line: Int) : PyStmt(line)
    class Pass(line: Int) : PyStmt(line)
    class Import(val modules: List<Pair<String, String?>>, line: Int) : PyStmt(line)
    class FromImport(val module: String, val names: List<Pair<String, String?>>, line: Int) : PyStmt(line)
    class Try(
        val tryBody: List<PyStmt>,
        val handlers: List<ExceptHandler>,
        val finallyBody: List<PyStmt>,
        line: Int,
    ) : PyStmt(line)
    class Raise(val expr: PyExpr?, line: Int) : PyStmt(line)
    class Assert(val cond: PyExpr, val msg: PyExpr?, line: Int) : PyStmt(line)
    class Del(val target: PyExpr, line: Int) : PyStmt(line)
    class Global(val names: List<String>, line: Int) : PyStmt(line)
}

data class ExceptHandler(
    val excType: String?,
    val varName: String?,
    val body: List<PyStmt>,
)

sealed class PyExpr(val line: Int) {
    class Literal(val value: PyValue, line: Int) : PyExpr(line)
    class Name(val id: String, line: Int) : PyExpr(line)
    class FString(val parts: List<FStringPart>, line: Int) : PyExpr(line)
    class ListLit(val items: List<PyExpr>, line: Int) : PyExpr(line)
    class TupleLit(val items: List<PyExpr>, line: Int) : PyExpr(line)
    class SetLit(val items: List<PyExpr>, line: Int) : PyExpr(line)
    class DictLit(val pairs: List<Pair<PyExpr, PyExpr>>, line: Int) : PyExpr(line)
    class ListComp(
        val elem: PyExpr,
        val target: PyExpr,
        val iter: PyExpr,
        val cond: PyExpr?,
        line: Int,
    ) : PyExpr(line)
    class DictComp(
        val key: PyExpr,
        val value: PyExpr,
        val target: PyExpr,
        val iter: PyExpr,
        val cond: PyExpr?,
        line: Int,
    ) : PyExpr(line)
    class SetComp(
        val elem: PyExpr,
        val target: PyExpr,
        val iter: PyExpr,
        val cond: PyExpr?,
        line: Int,
    ) : PyExpr(line)
    class Unary(val op: String, val operand: PyExpr, line: Int) : PyExpr(line)
    class Binary(val left: PyExpr, val op: String, val right: PyExpr, line: Int) : PyExpr(line)
    class Compare(val left: PyExpr, val ops: List<String>, val rights: List<PyExpr>, line: Int) : PyExpr(line)
    class Ternary(val body: PyExpr, val cond: PyExpr, val elseBody: PyExpr, line: Int) : PyExpr(line)
    class Call(
        val callee: PyExpr,
        val posArgs: List<PyExpr>,
        val kwArgs: List<Pair<String, PyExpr>>,
        val starArg: PyExpr?,
        line: Int,
    ) : PyExpr(line)
    class Attr(val target: PyExpr, val name: String, line: Int) : PyExpr(line)
    class Subscript(val target: PyExpr, val index: PyExpr, line: Int) : PyExpr(line)
    class Slice(
        val target: PyExpr,
        val start: PyExpr?,
        val stop: PyExpr?,
        val step: PyExpr?,
        line: Int,
    ) : PyExpr(line)
    class Lambda(val params: List<PyParam>, val body: PyExpr, line: Int) : PyExpr(line)
}

sealed class FStringPart {
    data class Text(val text: String) : FStringPart()
    data class Expr(val exprText: String, val formatSpec: String) : FStringPart()
}

// ---------- Tokens ----------

enum class TokType {
    NAME, INT, FLOAT, STRING, FSTRING,
    OP, NEWLINE, INDENT, DEDENT, EOF,
}

data class Token(val type: TokType, val value: String, val line: Int)

private val KEYWORDS = setOf(
    "and", "or", "not", "in", "is", "if", "elif", "else", "for", "while",
    "break", "continue", "pass", "return", "def", "class", "lambda",
    "try", "except", "finally", "raise", "import", "from", "as", "global",
    "True", "False", "None", "del", "assert",
)

private val THREE_CHAR_OPS = setOf("//=", "**=", "<<=", ">>=")
private val TWO_CHAR_OPS = setOf(
    "==", "!=", "<=", ">=", "//", "**", "<<", ">>",
    "+=", "-=", "*=", "/=", "%=", "&=", "|=", "^=", "->",
)

object PyLexer {
    fun tokenize(source: String): List<Token> {
        val src = source.replace("\r\n", "\n").replace("\r", "\n")
        val tokens = mutableListOf<Token>()
        val indentStack = ArrayDeque<Int>().apply { addLast(0) }
        var i = 0
        var line = 1
        var atLineStart = true
        var bracketDepth = 0

        while (i < src.length) {
            if (atLineStart && bracketDepth == 0) {
                var spaces = 0
                val lineStartIdx = i
                while (i < src.length && (src[i] == ' ' || src[i] == '\t')) {
                    spaces += if (src[i] == '\t') 4 else 1
                    i++
                }
                if (i >= src.length) break
                if (src[i] == '\n') {
                    i++
                    line++
                    continue
                }
                if (src[i] == '#') {
                    while (i < src.length && src[i] != '\n') i++
                    continue
                }
                val top = indentStack.last()
                if (spaces > top) {
                    indentStack.addLast(spaces)
                    tokens.add(Token(TokType.INDENT, "", line))
                } else if (spaces < top) {
                    while (indentStack.size > 1 && spaces < indentStack.last()) {
                        indentStack.removeLast()
                        tokens.add(Token(TokType.DEDENT, "", line))
                    }
                    if (indentStack.last() != spaces) {
                        throw PyException("IndentationError", "Thụt lề không khớp (cột $spaces tại dòng $line)", line)
                    }
                }
                atLineStart = false
                if (i == lineStartIdx && spaces == 0) { /* proceed */ }
            }

            if (i >= src.length) break
            val ch = src[i]

            if (ch == ' ' || ch == '\t') {
                i++
                continue
            }
            if (ch == '\\' && i + 1 < src.length && src[i + 1] == '\n') {
                i += 2
                line++
                continue
            }
            if (ch == '#') {
                while (i < src.length && src[i] != '\n') i++
                continue
            }
            if (ch == '\n') {
                if (bracketDepth == 0) {
                    if (tokens.isNotEmpty() && tokens.last().type != TokType.NEWLINE &&
                        tokens.last().type != TokType.INDENT && tokens.last().type != TokType.DEDENT
                    ) {
                        tokens.add(Token(TokType.NEWLINE, "\n", line))
                    }
                    atLineStart = true
                }
                i++
                line++
                continue
            }

            // String prefixes: f"", r"", rf"", fr""
            if ((ch == 'f' || ch == 'F' || ch == 'r' || ch == 'R') && i + 1 < src.length) {
                var prefixEnd = i + 1
                var isF = ch == 'f' || ch == 'F'
                var isR = ch == 'r' || ch == 'R'
                if (prefixEnd < src.length && (src[prefixEnd] == 'f' || src[prefixEnd] == 'F' || src[prefixEnd] == 'r' || src[prefixEnd] == 'R')) {
                    if (src[prefixEnd] == 'f' || src[prefixEnd] == 'F') isF = true
                    if (src[prefixEnd] == 'r' || src[prefixEnd] == 'R') isR = true
                    prefixEnd++
                }
                if (prefixEnd < src.length && (src[prefixEnd] == '\'' || src[prefixEnd] == '"')) {
                    val (strVal, nextIdx, newLine) = readString(src, prefixEnd, line, raw = isR)
                    tokens.add(Token(if (isF) TokType.FSTRING else TokType.STRING, strVal, line))
                    i = nextIdx
                    line = newLine
                    continue
                }
            }

            if (ch == '\'' || ch == '"') {
                val (strVal, nextIdx, newLine) = readString(src, i, line, raw = false)
                tokens.add(Token(TokType.STRING, strVal, line))
                i = nextIdx
                line = newLine
                continue
            }

            // Numbers
            if (ch.isDigit()) {
                val start = i
                var isFloat = false
                if (ch == '0' && i + 1 < src.length && src[i + 1] in "xXbBoO") {
                    i += 2
                    while (i < src.length && (src[i].isLetterOrDigit() || src[i] == '_')) i++
                } else {
                    while (i < src.length && (src[i].isDigit() || src[i] == '_')) i++
                    if (i < src.length && src[i] == '.' && i + 1 < src.length && src[i + 1].isDigit()) {
                        isFloat = true
                        i++
                        while (i < src.length && (src[i].isDigit() || src[i] == '_')) i++
                    }
                    if (i < src.length && (src[i] == 'e' || src[i] == 'E')) {
                        isFloat = true
                        i++
                        if (i < src.length && (src[i] == '+' || src[i] == '-')) i++
                        while (i < src.length && src[i].isDigit()) i++
                    }
                }
                val numText = src.substring(start, i).replace("_", "")
                tokens.add(Token(if (isFloat) TokType.FLOAT else TokType.INT, numText, line))
                continue
            }

            // Identifiers & keywords
            if (ch.isLetter() || ch == '_') {
                val start = i
                while (i < src.length && (src[i].isLetterOrDigit() || src[i] == '_')) i++
                val word = src.substring(start, i)
                tokens.add(Token(TokType.NAME, word, line))
                continue
            }

            // Operators / delimiters
            val rem3 = if (i + 3 <= src.length) src.substring(i, i + 3) else ""
            if (rem3 in THREE_CHAR_OPS) {
                tokens.add(Token(TokType.OP, rem3, line))
                i += 3
                continue
            }
            val rem2 = if (i + 2 <= src.length) src.substring(i, i + 2) else ""
            if (rem2 in TWO_CHAR_OPS) {
                tokens.add(Token(TokType.OP, rem2, line))
                i += 2
                continue
            }
            val s = ch.toString()
            if (ch in "([{" ) bracketDepth++
            if (ch in ")]}" ) bracketDepth = (bracketDepth - 1).coerceAtLeast(0)
            tokens.add(Token(TokType.OP, s, line))
            i++
        }

        if (tokens.isNotEmpty() && tokens.last().type != TokType.NEWLINE &&
            tokens.last().type != TokType.DEDENT
        ) {
            tokens.add(Token(TokType.NEWLINE, "\n", line))
        }
        while (indentStack.size > 1) {
            indentStack.removeLast()
            tokens.add(Token(TokType.DEDENT, "", line))
        }
        tokens.add(Token(TokType.EOF, "", line))
        return tokens
    }

    private fun readString(src: String, start: Int, startLine: Int, raw: Boolean): Triple<String, Int, Int> {
        val quote = src[start]
        val isTriple = start + 2 < src.length && src[start + 1] == quote && src[start + 2] == quote
        var i = if (isTriple) start + 3 else start + 1
        var line = startLine
        val sb = StringBuilder()

        while (i < src.length) {
            val c = src[i]
            if (isTriple) {
                if (c == quote && i + 2 < src.length && src[i + 1] == quote && src[i + 2] == quote) {
                    return Triple(sb.toString(), i + 3, line)
                }
            } else {
                if (c == quote) return Triple(sb.toString(), i + 1, line)
                if (c == '\n') throw PyException("SyntaxError", "Chuỗi chưa được đóng tại dòng $startLine", startLine)
            }
            if (c == '\\' && !raw && i + 1 < src.length) {
                val next = src[i + 1]
                when (next) {
                    'n' -> sb.append('\n')
                    't' -> sb.append('\t')
                    'r' -> sb.append('\r')
                    '\\' -> sb.append('\\')
                    '\'' -> sb.append('\'')
                    '"' -> sb.append('"')
                    '0' -> sb.append('\u0000')
                    else -> { sb.append('\\'); sb.append(next) }
                }
                i += 2
            } else {
                if (c == '\n') line++
                sb.append(c)
                i++
            }
        }
        throw PyException("SyntaxError", "Chuỗi chưa được đóng tại dòng $startLine", startLine)
    }
}

// ---------- Parser ----------

class PyParser(private val tokens: List<Token>) {
    private var pos = 0

    private fun peek(offset: Int = 0): Token =
        tokens.getOrElse(pos + offset) { tokens.last() }

    private fun advance(): Token = tokens[pos++].also { /* move */ }

    private fun matchOp(vararg ops: String): Token? {
        val t = peek()
        if (t.type == TokType.OP && t.value in ops) return advance()
        return null
    }

    private fun matchName(vararg names: String): Token? {
        val t = peek()
        if (t.type == TokType.NAME && t.value in names) return advance()
        return null
    }

    private fun expectOp(op: String): Token {
        val t = peek()
        if (t.type == TokType.OP && t.value == op) return advance()
        throw PyException("SyntaxError", "Mong đợi '$op' nhưng gặp '${t.value}' tại dòng ${t.line}", t.line)
    }

    private fun skipNewlines() {
        while (peek().type == TokType.NEWLINE) advance()
    }

    fun parseProgram(): List<PyStmt> {
        val stmts = mutableListOf<PyStmt>()
        skipNewlines()
        while (peek().type != TokType.EOF) {
            stmts.addAll(parseStatement())
            skipNewlines()
        }
        return stmts
    }

    private fun parseSuite(): List<PyStmt> {
        val t = peek()
        if (t.type == TokType.NEWLINE) {
            advance()
            skipNewlines()
            if (peek().type != TokType.INDENT) {
                throw PyException("IndentationError", "Thiếu khối lệnh thụt lề sau ':' tại dòng ${t.line}", t.line)
            }
            advance()
            val body = mutableListOf<PyStmt>()
            skipNewlines()
            while (peek().type != TokType.DEDENT && peek().type != TokType.EOF) {
                body.addAll(parseStatement())
                skipNewlines()
            }
            if (peek().type == TokType.DEDENT) advance()
            return body
        }
        return parseSimpleStmts()
    }

    private fun parseStatement(): List<PyStmt> {
        val t = peek()
        return when {
            t.type == TokType.NAME && t.value == "if" -> listOf(parseIf())
            t.type == TokType.NAME && t.value == "while" -> listOf(parseWhile())
            t.type == TokType.NAME && t.value == "for" -> listOf(parseFor())
            t.type == TokType.NAME && t.value == "def" -> listOf(parseDef())
            t.type == TokType.NAME && t.value == "class" -> listOf(parseClass())
            t.type == TokType.NAME && t.value == "try" -> listOf(parseTry())
            else -> parseSimpleStmts()
        }
    }

    private fun parseSimpleStmts(): List<PyStmt> {
        val stmts = mutableListOf<PyStmt>()
        stmts.add(parseSmallStmt())
        while (matchOp(";") != null) {
            if (peek().type == TokType.NEWLINE || peek().type == TokType.EOF) break
            stmts.add(parseSmallStmt())
        }
        if (peek().type == TokType.NEWLINE) advance()
        return stmts
    }

    private fun parseSmallStmt(): PyStmt {
        val t = peek()
        if (t.type == TokType.NAME) {
            when (t.value) {
                "pass" -> { advance(); return PyStmt.Pass(t.line) }
                "break" -> { advance(); return PyStmt.Break(t.line) }
                "continue" -> { advance(); return PyStmt.Continue(t.line) }
                "return" -> {
                    advance()
                    val value = if (peek().type == TokType.NEWLINE || peek().type == TokType.EOF || (peek().type == TokType.OP && peek().value == ";")) {
                        null
                    } else parseTupleOrExpr()
                    return PyStmt.Return(value, t.line)
                }
                "raise" -> {
                    advance()
                    val expr = if (peek().type == TokType.NEWLINE || peek().type == TokType.EOF) null else parseExpr()
                    return PyStmt.Raise(expr, t.line)
                }
                "assert" -> {
                    advance()
                    val cond = parseExpr()
                    val msg = if (matchOp(",") != null) parseExpr() else null
                    return PyStmt.Assert(cond, msg, t.line)
                }
                "del" -> {
                    advance()
                    return PyStmt.Del(parsePostfix(), t.line)
                }
                "global" -> {
                    advance()
                    val names = mutableListOf<String>()
                    names.add(advance().value)
                    while (matchOp(",") != null) names.add(advance().value)
                    return PyStmt.Global(names, t.line)
                }
                "import" -> return parseImport()
                "from" -> return parseFromImport()
            }
        }

        val first = parseTupleOrExpr()
        val augOp = matchOp("+=", "-=", "*=", "/=", "//=", "%=", "**=", "&=", "|=", "^=")
        if (augOp != null) {
            val rhs = parseTupleOrExpr()
            return PyStmt.AugAssign(first, augOp.value, rhs, first.line)
        }
        if (peek().type == TokType.OP && peek().value == "=") {
            val targets = mutableListOf(first)
            while (matchOp("=") != null) {
                targets.add(parseTupleOrExpr())
            }
            val value = targets.removeAt(targets.lastIndex)
            return PyStmt.Assign(targets, value, first.line)
        }
        return PyStmt.ExprStmt(first, first.line)
    }

    private fun parseImport(): PyStmt {
        val tok = advance()
        val mods = mutableListOf<Pair<String, String?>>()
        do {
            val name = parseDottedName()
            val alias = if (matchName("as") != null) advance().value else null
            mods.add(name to alias)
        } while (matchOp(",") != null)
        return PyStmt.Import(mods, tok.line)
    }

    private fun parseFromImport(): PyStmt {
        val tok = advance()
        val modName = parseDottedName()
        if (matchName("import") == null) {
            throw PyException("SyntaxError", "Mong đợi 'import' sau 'from $modName' tại dòng ${tok.line}", tok.line)
        }
        val names = mutableListOf<Pair<String, String?>>()
        if (matchOp("*") != null) {
            names.add("*" to null)
        } else {
            do {
                val n = advance().value
                val alias = if (matchName("as") != null) advance().value else null
                names.add(n to alias)
            } while (matchOp(",") != null)
        }
        return PyStmt.FromImport(modName, names, tok.line)
    }

    private fun parseDottedName(): String {
        val sb = StringBuilder(advance().value)
        while (matchOp(".") != null) sb.append('.').append(advance().value)
        return sb.toString()
    }

    private fun parseIf(): PyStmt {
        val tok = advance()
        val branches = mutableListOf<Pair<PyExpr, List<PyStmt>>>()
        val cond = parseExpr()
        expectOp(":")
        branches.add(cond to parseSuite())
        skipNewlines()
        while (matchName("elif") != null) {
            val ec = parseExpr()
            expectOp(":")
            branches.add(ec to parseSuite())
            skipNewlines()
        }
        val elseBody = if (matchName("else") != null) {
            expectOp(":")
            parseSuite()
        } else emptyList()
        return PyStmt.If(branches, elseBody, tok.line)
    }

    private fun parseWhile(): PyStmt {
        val tok = advance()
        val cond = parseExpr()
        expectOp(":")
        val body = parseSuite()
        skipNewlines()
        val elseBody = if (matchName("else") != null) {
            expectOp(":")
            parseSuite()
        } else emptyList()
        return PyStmt.While(cond, body, elseBody, tok.line)
    }

    private fun parseFor(): PyStmt {
        val tok = advance()
        val target = parseTargetList()
        if (matchName("in") == null) {
            throw PyException("SyntaxError", "Mong đợi 'in' trong vòng lặp for tại dòng ${tok.line}", tok.line)
        }
        val iter = parseTupleOrExpr()
        expectOp(":")
        val body = parseSuite()
        skipNewlines()
        val elseBody = if (matchName("else") != null) {
            expectOp(":")
            parseSuite()
        } else emptyList()
        return PyStmt.For(target, iter, body, elseBody, tok.line)
    }

    private fun parseTargetList(): PyExpr {
        val first = parseExprNoTernaryOr()
        if (peek().type != TokType.OP || peek().value != ",") return first
        val items = mutableListOf(first)
        while (matchOp(",") != null) {
            if (peek().type == TokType.NAME && peek().value == "in") break
            items.add(parseExprNoTernaryOr())
        }
        return PyExpr.TupleLit(items, first.line)
    }

    private fun parseDef(): PyStmt {
        val tok = advance()
        val nameTok = advance()
        expectOp("(")
        val (params, varArg) = parseParamList(")")
        expectOp(")")
        if (matchOp("->") != null) {
            // Skip optional return type annotation
            skipAnnotation()
        }
        expectOp(":")
        val body = parseSuite()
        return PyStmt.Def(nameTok.value, params, varArg, body, tok.line)
    }

    private fun parseParamList(endOp: String): Pair<List<PyParam>, String?> {
        val params = mutableListOf<PyParam>()
        var varArg: String? = null
        while (!(peek().type == TokType.OP && peek().value == endOp) && peek().type != TokType.EOF) {
            if (matchOp("*") != null) {
                varArg = advance().value
                if (matchOp(":") != null) skipAnnotation()
            } else {
                val pName = advance().value
                if (matchOp(":") != null) skipAnnotation()
                val defExpr = if (matchOp("=") != null) parseExpr() else null
                params.add(PyParam(pName, defExpr))
            }
            if (matchOp(",") == null) break
        }
        return params to varArg
    }

    private fun skipAnnotation() {
        var depth = 0
        while (peek().type != TokType.EOF) {
            val t = peek()
            if (t.type == TokType.OP) {
                if (t.value in listOf("(", "[", "{")) depth++
                else if (t.value in listOf(")", "]", "}")) {
                    if (depth == 0) return
                    depth--
                } else if (depth == 0 && t.value in listOf(",", "=", ":")) {
                    return
                }
            }
            if (t.type == TokType.NEWLINE && depth == 0) return
            advance()
        }
    }

    private fun parseClass(): PyStmt {
        val tok = advance()
        val nameTok = advance()
        var baseName: String? = null
        if (matchOp("(") != null) {
            if (!(peek().type == TokType.OP && peek().value == ")")) {
                baseName = advance().value
                while (!(peek().type == TokType.OP && peek().value == ")") && peek().type != TokType.EOF) advance()
            }
            expectOp(")")
        }
        expectOp(":")
        val body = parseSuite()
        return PyStmt.ClassDef(nameTok.value, baseName, body, tok.line)
    }

    private fun parseTry(): PyStmt {
        val tok = advance()
        expectOp(":")
        val tryBody = parseSuite()
        skipNewlines()
        val handlers = mutableListOf<ExceptHandler>()
        while (matchName("except") != null) {
            var excType: String? = null
            var varName: String? = null
            if (!(peek().type == TokType.OP && peek().value == ":")) {
                excType = advance().value
                if (matchName("as") != null) varName = advance().value
            }
            expectOp(":")
            handlers.add(ExceptHandler(excType, varName, parseSuite()))
            skipNewlines()
        }
        val finallyBody = if (matchName("finally") != null) {
            expectOp(":")
            parseSuite()
        } else emptyList()
        return PyStmt.Try(tryBody, handlers, finallyBody, tok.line)
    }

    private fun parseTupleOrExpr(): PyExpr {
        val first = parseExpr()
        if (peek().type != TokType.OP || peek().value != ",") return first
        val items = mutableListOf(first)
        while (matchOp(",") != null) {
            if (peek().type == TokType.NEWLINE || peek().type == TokType.EOF ||
                (peek().type == TokType.OP && peek().value in listOf("=", ";", ")"))
            ) break
            items.add(parseExpr())
        }
        return PyExpr.TupleLit(items, first.line)
    }

    fun parseExpr(): PyExpr {
        if (peek().type == TokType.NAME && peek().value == "lambda") {
            val tok = advance()
            val (params, _) = parseParamList(":")
            expectOp(":")
            return PyExpr.Lambda(params, parseExpr(), tok.line)
        }
        val expr = parseOr()
        if (matchName("if") != null) {
            val cond = parseOr()
            if (matchName("else") == null) {
                throw PyException("SyntaxError", "Thiếu 'else' trong biểu thức điều kiện tại dòng ${expr.line}", expr.line)
            }
            val elseBody = parseExpr()
            return PyExpr.Ternary(expr, cond, elseBody, expr.line)
        }
        return expr
    }

    private fun parseExprNoTernaryOr(): PyExpr = parseAdd()

    private fun parseOr(): PyExpr {
        var left = parseAnd()
        while (matchName("or") != null) {
            left = PyExpr.Binary(left, "or", parseAnd(), left.line)
        }
        return left
    }

    private fun parseAnd(): PyExpr {
        var left = parseNot()
        while (matchName("and") != null) {
            left = PyExpr.Binary(left, "and", parseNot(), left.line)
        }
        return left
    }

    private fun parseNot(): PyExpr {
        val tok = matchName("not")
        if (tok != null) return PyExpr.Unary("not", parseNot(), tok.line)
        return parseCompare()
    }

    private fun parseCompare(): PyExpr {
        val left = parseBitOr()
        val ops = mutableListOf<String>()
        val rights = mutableListOf<PyExpr>()
        while (true) {
            val op = when {
                peek().type == TokType.OP && peek().value in listOf("==", "!=", "<", "<=", ">", ">=") -> advance().value
                peek().type == TokType.NAME && peek().value == "in" -> { advance(); "in" }
                peek().type == TokType.NAME && peek().value == "not" && peek(1).type == TokType.NAME && peek(1).value == "in" -> {
                    advance(); advance(); "not in"
                }
                peek().type == TokType.NAME && peek().value == "is" -> {
                    advance()
                    if (matchName("not") != null) "is not" else "is"
                }
                else -> break
            }
            ops.add(op)
            rights.add(parseBitOr())
        }
        return if (ops.isEmpty()) left else PyExpr.Compare(left, ops, rights, left.line)
    }

    private fun parseBitOr(): PyExpr {
        var left = parseBitXor()
        while (matchOp("|") != null) left = PyExpr.Binary(left, "|", parseBitXor(), left.line)
        return left
    }

    private fun parseBitXor(): PyExpr {
        var left = parseBitAnd()
        while (matchOp("^") != null) left = PyExpr.Binary(left, "^", parseBitAnd(), left.line)
        return left
    }

    private fun parseBitAnd(): PyExpr {
        var left = parseShift()
        while (matchOp("&") != null) left = PyExpr.Binary(left, "&", parseShift(), left.line)
        return left
    }

    private fun parseShift(): PyExpr {
        var left = parseAdd()
        while (true) {
            val op = matchOp("<<", ">>") ?: break
            left = PyExpr.Binary(left, op.value, parseAdd(), left.line)
        }
        return left
    }

    private fun parseAdd(): PyExpr {
        var left = parseMul()
        while (true) {
            val op = matchOp("+", "-") ?: break
            left = PyExpr.Binary(left, op.value, parseMul(), left.line)
        }
        return left
    }

    private fun parseMul(): PyExpr {
        var left = parseUnary()
        while (true) {
            val op = matchOp("*", "/", "//", "%") ?: break
            left = PyExpr.Binary(left, op.value, parseUnary(), left.line)
        }
        return left
    }

    private fun parseUnary(): PyExpr {
        val op = matchOp("+", "-", "~")
        if (op != null) return PyExpr.Unary(op.value, parseUnary(), op.line)
        return parsePower()
    }

    private fun parsePower(): PyExpr {
        val base = parsePostfix()
        if (matchOp("**") != null) {
            return PyExpr.Binary(base, "**", parseUnary(), base.line)
        }
        return base
    }

    private fun parsePostfix(): PyExpr {
        var expr = parseAtom()
        while (true) {
            when {
                matchOp(".") != null -> {
                    val nameTok = advance()
                    expr = PyExpr.Attr(expr, nameTok.value, expr.line)
                }
                matchOp("(") != null -> {
                    val posArgs = mutableListOf<PyExpr>()
                    val kwArgs = mutableListOf<Pair<String, PyExpr>>()
                    var starArg: PyExpr? = null
                    while (!(peek().type == TokType.OP && peek().value == ")") && peek().type != TokType.EOF) {
                        if (matchOp("*") != null) {
                            starArg = parseExpr()
                        } else if (peek().type == TokType.NAME && peek(1).type == TokType.OP && peek(1).value == "=") {
                            val k = advance().value
                            advance() // '='
                            kwArgs.add(k to parseExpr())
                        } else {
                            posArgs.add(parseExpr())
                        }
                        if (matchOp(",") == null) break
                    }
                    expectOp(")")
                    expr = PyExpr.Call(expr, posArgs, kwArgs, starArg, expr.line)
                }
                matchOp("[") != null -> {
                    var start: PyExpr? = null
                    var stop: PyExpr? = null
                    var step: PyExpr? = null
                    var isSlice = false
                    if (!(peek().type == TokType.OP && peek().value == ":")) {
                        start = parseExpr()
                    }
                    if (matchOp(":") != null) {
                        isSlice = true
                        if (!(peek().type == TokType.OP && (peek().value == ":" || peek().value == "]"))) {
                            stop = parseExpr()
                        }
                        if (matchOp(":") != null) {
                            if (!(peek().type == TokType.OP && peek().value == "]")) {
                                step = parseExpr()
                            }
                        }
                    }
                    expectOp("]")
                    expr = if (isSlice) {
                        PyExpr.Slice(expr, start, stop, step, expr.line)
                    } else {
                        PyExpr.Subscript(expr, start ?: PyExpr.Literal(PyValue.PyNone, expr.line), expr.line)
                    }
                }
                else -> break
            }
        }
        return expr
    }

    private fun parseAtom(): PyExpr {
        val t = peek()
        return when (t.type) {
            TokType.INT -> {
                advance()
                val v = when {
                    t.value.startsWith("0x", true) -> t.value.substring(2).toLong(16)
                    t.value.startsWith("0b", true) -> t.value.substring(2).toLong(2)
                    t.value.startsWith("0o", true) -> t.value.substring(2).toLong(8)
                    else -> t.value.toLong()
                }
                PyExpr.Literal(PyValue.PyInt(v), t.line)
            }
            TokType.FLOAT -> { advance(); PyExpr.Literal(PyValue.PyFloat(t.value.toDouble()), t.line) }
            TokType.STRING -> { advance(); PyExpr.Literal(PyValue.PyStr(t.value), t.line) }
            TokType.FSTRING -> { advance(); PyExpr.FString(parseFStringParts(t.value), t.line) }
            TokType.NAME -> when (t.value) {
                "True" -> { advance(); PyExpr.Literal(PyValue.PyBool(true), t.line) }
                "False" -> { advance(); PyExpr.Literal(PyValue.PyBool(false), t.line) }
                "None" -> { advance(); PyExpr.Literal(PyValue.PyNone, t.line) }
                else -> {
                    if (t.value in KEYWORDS) {
                        throw PyException("SyntaxError", "Từ khóa không hợp lệ '${t.value}' tại dòng ${t.line}", t.line)
                    }
                    advance()
                    PyExpr.Name(t.value, t.line)
                }
            }
            TokType.OP -> when (t.value) {
                "(" -> {
                    advance()
                    if (matchOp(")") != null) return PyExpr.TupleLit(emptyList(), t.line)
                    val first = parseExpr()
                    if (peek().type == TokType.NAME && peek().value == "for") {
                        // Generator expression evaluated eagerly as list
                        advance()
                        val target = parseTargetList()
                        matchName("in") ?: throw PyException("SyntaxError", "Mong đợi 'in'", t.line)
                        val iter = parseOr()
                        val cond = if (matchName("if") != null) parseOr() else null
                        expectOp(")")
                        return PyExpr.ListComp(first, target, iter, cond, t.line)
                    }
                    if (matchOp(",") != null) {
                        val items = mutableListOf(first)
                        while (!(peek().type == TokType.OP && peek().value == ")") && peek().type != TokType.EOF) {
                            items.add(parseExpr())
                            if (matchOp(",") == null) break
                        }
                        expectOp(")")
                        return PyExpr.TupleLit(items, t.line)
                    }
                    expectOp(")")
                    first
                }
                "[" -> {
                    advance()
                    if (matchOp("]") != null) return PyExpr.ListLit(emptyList(), t.line)
                    val first = parseExpr()
                    if (matchName("for") != null) {
                        val target = parseTargetList()
                        matchName("in") ?: throw PyException("SyntaxError", "Mong đợi 'in'", t.line)
                        val iter = parseOr()
                        val cond = if (matchName("if") != null) parseOr() else null
                        expectOp("]")
                        return PyExpr.ListComp(first, target, iter, cond, t.line)
                    }
                    val items = mutableListOf(first)
                    while (matchOp(",") != null) {
                        if (peek().type == TokType.OP && peek().value == "]") break
                        items.add(parseExpr())
                    }
                    expectOp("]")
                    PyExpr.ListLit(items, t.line)
                }
                "{" -> {
                    advance()
                    if (matchOp("}") != null) return PyExpr.DictLit(emptyList(), t.line)
                    val first = parseExpr()
                    if (matchOp(":") != null) {
                        val firstVal = parseExpr()
                        if (matchName("for") != null) {
                            val target = parseTargetList()
                            matchName("in") ?: throw PyException("SyntaxError", "Mong đợi 'in'", t.line)
                            val iter = parseOr()
                            val cond = if (matchName("if") != null) parseOr() else null
                            expectOp("}")
                            return PyExpr.DictComp(first, firstVal, target, iter, cond, t.line)
                        }
                        val pairs = mutableListOf(first to firstVal)
                        while (matchOp(",") != null) {
                            if (peek().type == TokType.OP && peek().value == "}") break
                            val k = parseExpr()
                            expectOp(":")
                            val v = parseExpr()
                            pairs.add(k to v)
                        }
                        expectOp("}")
                        return PyExpr.DictLit(pairs, t.line)
                    }
                    if (matchName("for") != null) {
                        val target = parseTargetList()
                        matchName("in") ?: throw PyException("SyntaxError", "Mong đợi 'in'", t.line)
                        val iter = parseOr()
                        val cond = if (matchName("if") != null) parseOr() else null
                        expectOp("}")
                        return PyExpr.SetComp(first, target, iter, cond, t.line)
                    }
                    val items = mutableListOf(first)
                    while (matchOp(",") != null) {
                        if (peek().type == TokType.OP && peek().value == "}") break
                        items.add(parseExpr())
                    }
                    expectOp("}")
                    PyExpr.SetLit(items, t.line)
                }
                else -> throw PyException("SyntaxError", "Ký tự không mong đợi '${t.value}' tại dòng ${t.line}", t.line)
            }
            else -> throw PyException("SyntaxError", "Cú pháp không hợp lệ tại dòng ${t.line}", t.line)
        }
    }

    private fun parseFStringParts(raw: String): List<FStringPart> {
        val parts = mutableListOf<FStringPart>()
        val text = StringBuilder()
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c == '{' && i + 1 < raw.length && raw[i + 1] == '{') {
                text.append('{'); i += 2; continue
            }
            if (c == '}' && i + 1 < raw.length && raw[i + 1] == '}') {
                text.append('}'); i += 2; continue
            }
            if (c == '{') {
                if (text.isNotEmpty()) { parts.add(FStringPart.Text(text.toString())); text.clear() }
                var depth = 1
                var j = i + 1
                while (j < raw.length && depth > 0) {
                    if (raw[j] == '{') depth++
                    else if (raw[j] == '}') depth--
                    j++
                }
                val inside = raw.substring(i + 1, (j - 1).coerceAtLeast(i + 1))
                // Split top-level ':' for format specifier (ignoring dicts inside braces)
                var colonIdx = -1
                var d = 0
                for (k in inside.indices) {
                    when (inside[k]) {
                        '(', '[', '{' -> d++
                        ')', ']', '}' -> d--
                        ':' -> if (d == 0) colonIdx = k
                    }
                }
                if (colonIdx >= 0) {
                    parts.add(FStringPart.Expr(inside.substring(0, colonIdx), inside.substring(colonIdx + 1)))
                } else {
                    parts.add(FStringPart.Expr(inside, ""))
                }
                i = j
            } else {
                text.append(c)
                i++
            }
        }
        if (text.isNotEmpty()) parts.add(FStringPart.Text(text.toString()))
        return parts
    }
}
