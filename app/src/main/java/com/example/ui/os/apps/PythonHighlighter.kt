package com.example.ui.os.apps

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

private val PY_KEYWORDS = setOf(
    "def", "class", "if", "elif", "else", "for", "while", "in", "not", "and", "or",
    "return", "break", "continue", "pass", "import", "from", "as", "try", "except",
    "finally", "raise", "lambda", "global", "del", "assert", "is",
)

private val PY_CONSTANTS = setOf("True", "False", "None")

private val PY_BUILTINS = setOf(
    "print", "input", "len", "range", "int", "float", "str", "bool", "list", "dict",
    "set", "tuple", "sum", "min", "max", "abs", "round", "sorted", "reversed",
    "enumerate", "zip", "map", "filter", "any", "all", "type", "isinstance", "pow",
    "divmod", "chr", "ord", "bin", "hex", "oct", "repr", "format", "dir", "help", "self",
)

/**
 * Live Python 3 syntax highlighter for CodeStudio's BasicTextField.
 */
class PythonSyntaxTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val builder = AnnotatedString.Builder(raw)

        val commentColor = Color(0xFF6A9955)
        val stringColor = Color(0xFFCE9178)
        val keywordColor = Color(0xFFC586C0)
        val constColor = Color(0xFF569CD6)
        val builtinColor = Color(0xFFDCDCAA)
        val numberColor = Color(0xFFB5CEA8)
        val classFnColor = Color(0xFF4EC9B0)

        var i = 0
        var prevWord = ""
        while (i < raw.length) {
            val ch = raw[i]

            // Comment
            if (ch == '#') {
                val end = raw.indexOf('\n', i).let { if (it < 0) raw.length else it }
                builder.addStyle(SpanStyle(color = commentColor), i, end)
                i = end
                continue
            }

            // Strings (incl. f"", r"", triple quotes)
            val isPrefix = (ch == 'f' || ch == 'F' || ch == 'r' || ch == 'R') &&
                i + 1 < raw.length && (raw[i + 1] == '\'' || raw[i + 1] == '"')
            if (ch == '\'' || ch == '"' || isPrefix) {
                val start = i
                val qIdx = if (isPrefix) i + 1 else i
                val quote = raw[qIdx]
                val triple = qIdx + 2 < raw.length && raw[qIdx + 1] == quote && raw[qIdx + 2] == quote
                var j = if (triple) qIdx + 3 else qIdx + 1
                while (j < raw.length) {
                    if (raw[j] == '\\' && j + 1 < raw.length) {
                        j += 2; continue
                    }
                    if (triple) {
                        if (raw[j] == quote && j + 2 < raw.length && raw[j + 1] == quote && raw[j + 2] == quote) {
                            j += 3; break
                        }
                    } else if (raw[j] == quote || raw[j] == '\n') {
                        if (raw[j] == quote) j++
                        break
                    }
                    j++
                }
                builder.addStyle(SpanStyle(color = stringColor), start, j.coerceAtMost(raw.length))
                i = j
                prevWord = ""
                continue
            }

            // Numbers
            if (ch.isDigit()) {
                val start = i
                while (i < raw.length && (raw[i].isLetterOrDigit() || raw[i] == '.' || raw[i] == '_')) i++
                builder.addStyle(SpanStyle(color = numberColor), start, i)
                prevWord = ""
                continue
            }

            // Identifiers / keywords
            if (ch.isLetter() || ch == '_') {
                val start = i
                while (i < raw.length && (raw[i].isLetterOrDigit() || raw[i] == '_')) i++
                val word = raw.substring(start, i)
                val style = when {
                    word in PY_KEYWORDS -> SpanStyle(color = keywordColor, fontWeight = FontWeight.Medium)
                    word in PY_CONSTANTS -> SpanStyle(color = constColor, fontWeight = FontWeight.Medium)
                    prevWord == "def" || prevWord == "class" -> SpanStyle(color = classFnColor, fontWeight = FontWeight.SemiBold)
                    word in PY_BUILTINS -> SpanStyle(color = builtinColor)
                    else -> null
                }
                if (style != null) builder.addStyle(style, start, i)
                prevWord = word
                continue
            }

            if (!ch.isWhitespace()) prevWord = ""
            i++
        }

        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }
}
