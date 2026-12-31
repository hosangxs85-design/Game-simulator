package com.example.engine.python

import kotlin.math.abs
import kotlin.math.floor

/**
 * Runtime values and exceptions for the pure-Kotlin DevPy (Python 3.12) interpreter.
 */
sealed class PyValue {
    abstract val typeName: String
    abstract fun isTruthy(): Boolean
    abstract fun toDisplayString(): String
    open fun toRepr(): String = toDisplayString()

    data object PyNone : PyValue() {
        override val typeName = "NoneType"
        override fun isTruthy() = false
        override fun toDisplayString() = "None"
    }

    data class PyBool(val value: Boolean) : PyValue() {
        override val typeName = "bool"
        override fun isTruthy() = value
        override fun toDisplayString() = if (value) "True" else "False"
        override fun equals(other: Any?): Boolean = when (other) {
            is PyBool -> value == other.value
            is PyInt -> (if (value) 1L else 0L) == other.value
            is PyFloat -> (if (value) 1.0 else 0.0) == other.value
            else -> false
        }
        override fun hashCode(): Int = (if (value) 1L else 0L).hashCode()
    }

    data class PyInt(val value: Long) : PyValue() {
        override val typeName = "int"
        override fun isTruthy() = value != 0L
        override fun toDisplayString() = value.toString()
        override fun equals(other: Any?): Boolean = when (other) {
            is PyInt -> value == other.value
            is PyBool -> value == (if (other.value) 1L else 0L)
            is PyFloat -> value.toDouble() == other.value
            else -> false
        }
        override fun hashCode(): Int = value.hashCode()
    }

    data class PyFloat(val value: Double) : PyValue() {
        override val typeName = "float"
        override fun isTruthy() = value != 0.0
        override fun toDisplayString(): String = formatPyFloat(value)
        override fun equals(other: Any?): Boolean = when (other) {
            is PyFloat -> value == other.value
            is PyInt -> value == other.value.toDouble()
            is PyBool -> value == (if (other.value) 1.0 else 0.0)
            else -> false
        }
        override fun hashCode(): Int = if (value == floor(value) && abs(value) < Long.MAX_VALUE) {
            value.toLong().hashCode()
        } else {
            value.hashCode()
        }
    }

    data class PyStr(val value: String) : PyValue() {
        override val typeName = "str"
        override fun isTruthy() = value.isNotEmpty()
        override fun toDisplayString() = value
        override fun toRepr(): String = if (value.contains('\'') && !value.contains('"')) {
            "\"${value.replace("\\", "\\\\").replace("\n", "\\n")}\""
        } else {
            "'${value.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "\\n")}'"
        }
    }

    class PyList(val items: MutableList<PyValue>) : PyValue() {
        override val typeName = "list"
        override fun isTruthy() = items.isNotEmpty()
        override fun toDisplayString() = "[${items.joinToString(", ") { it.toRepr() }}]"
        override fun equals(other: Any?): Boolean = other is PyList && items == other.items
        override fun hashCode(): Int = items.hashCode()
    }

    data class PyTuple(val items: List<PyValue>) : PyValue() {
        override val typeName = "tuple"
        override fun isTruthy() = items.isNotEmpty()
        override fun toDisplayString(): String = if (items.size == 1) {
            "(${items[0].toRepr()},)"
        } else {
            "(${items.joinToString(", ") { it.toRepr() }})"
        }
    }

    class PySet(val items: LinkedHashSet<PyValue>) : PyValue() {
        override val typeName = "set"
        override fun isTruthy() = items.isNotEmpty()
        override fun toDisplayString(): String = if (items.isEmpty()) {
            "set()"
        } else {
            "{${items.joinToString(", ") { it.toRepr() }}}"
        }
        override fun equals(other: Any?): Boolean = other is PySet && items == other.items
        override fun hashCode(): Int = items.hashCode()
    }

    class PyDict(val entries: LinkedHashMap<PyValue, PyValue>) : PyValue() {
        override val typeName = "dict"
        override fun isTruthy() = entries.isNotEmpty()
        override fun toDisplayString() =
            "{${entries.entries.joinToString(", ") { (k, v) -> "${k.toRepr()}: ${v.toRepr()}" }}}"
        override fun equals(other: Any?): Boolean = other is PyDict && entries == other.entries
        override fun hashCode(): Int = entries.hashCode()
    }

    class PyRange(val start: Long, val stop: Long, val step: Long) : PyValue() {
        override val typeName = "range"
        override fun isTruthy() = length() > 0
        override fun toDisplayString(): String =
            if (step == 1L) "range($start, $stop)" else "range($start, $stop, $step)"

        fun length(): Long {
            if (step > 0 && start < stop) return ((stop - start - 1) / step) + 1
            if (step < 0 && start > stop) return ((start - stop - 1) / (-step)) + 1
            return 0L
        }

        fun toLongList(maxLimit: Int = 50_000): List<Long> {
            val out = ArrayList<Long>()
            var cur = start
            if (step > 0) {
                while (cur < stop && out.size < maxLimit) {
                    out.add(cur)
                    cur += step
                }
            } else if (step < 0) {
                while (cur > stop && out.size < maxLimit) {
                    out.add(cur)
                    cur += step
                }
            }
            return out
        }
    }

    class PyFunction(
        val name: String,
        val params: List<PyParam>,
        val varArgName: String?,
        val body: List<PyStmt>,
        val closure: PyEnv,
    ) : PyValue() {
        override val typeName = "function"
        override fun isTruthy() = true
        override fun toDisplayString() = "<function $name>"
    }

    class PyLambda(
        val params: List<PyParam>,
        val body: PyExpr,
        val closure: PyEnv,
    ) : PyValue() {
        override val typeName = "function"
        override fun isTruthy() = true
        override fun toDisplayString() = "<function <lambda>>"
    }

    class PyBuiltin(
        val name: String,
        val call: (posArgs: List<PyValue>, kwArgs: Map<String, PyValue>, line: Int) -> PyValue,
    ) : PyValue() {
        override val typeName = "builtin_function_or_method"
        override fun isTruthy() = true
        override fun toDisplayString() = "<built-in function $name>"
    }

    class PyBoundMethod(
        val receiver: PyValue,
        val function: PyValue,
    ) : PyValue() {
        override val typeName = "method"
        override fun isTruthy() = true
        override fun toDisplayString() = "<bound method of ${receiver.typeName}>"
    }

    class PyClass(
        val name: String,
        val base: PyClass?,
        val methods: MutableMap<String, PyValue>,
        val classAttrs: MutableMap<String, PyValue> = mutableMapOf(),
    ) : PyValue() {
        override val typeName = "type"
        override fun isTruthy() = true
        override fun toDisplayString() = "<class '$name'>"

        fun findMember(attr: String): PyValue? {
            methods[attr]?.let { return it }
            classAttrs[attr]?.let { return it }
            return base?.findMember(attr)
        }
    }

    class PyInstance(
        val pyClass: PyClass,
        val attrs: MutableMap<String, PyValue> = mutableMapOf(),
    ) : PyValue() {
        override val typeName get() = pyClass.name
        override fun isTruthy() = true
        override fun toDisplayString() = "<${pyClass.name} object>"
    }

    class PyModule(
        val name: String,
        val members: MutableMap<String, PyValue>,
    ) : PyValue() {
        override val typeName = "module"
        override fun isTruthy() = true
        override fun toDisplayString() = "<module '$name'>"
    }

    companion object {
        fun ofBool(b: Boolean): PyBool = if (b) PyBool(true) else PyBool(false)

        fun formatPyFloat(v: Double): String {
            if (v.isNaN()) return "nan"
            if (v.isInfinite()) return if (v > 0) "inf" else "-inf"
            if (v == floor(v) && abs(v) < 1e15) {
                return "${v.toLong()}.0"
            }
            return v.toString()
        }

        fun asDouble(v: PyValue, line: Int): Double = when (v) {
            is PyInt -> v.value.toDouble()
            is PyBool -> if (v.value) 1.0 else 0.0
            is PyFloat -> v.value
            else -> throw PyException("TypeError", "Expected number, got '${v.typeName}'", line)
        }

        fun asLong(v: PyValue, line: Int): Long = when (v) {
            is PyInt -> v.value
            is PyBool -> if (v.value) 1L else 0L
            is PyFloat -> v.value.toLong()
            else -> throw PyException("TypeError", "Expected int, got '${v.typeName}'", line)
        }

        fun isNumber(v: PyValue): Boolean = v is PyInt || v is PyFloat || v is PyBool
    }
}

data class PyParam(
    val name: String,
    val defaultExpr: PyExpr? = null,
)

class PyEnv(val parent: PyEnv? = null) {
    val vars: MutableMap<String, PyValue> = LinkedHashMap()
    val globalsDeclared: MutableSet<String> = mutableSetOf()

    fun get(name: String): PyValue? {
        if (name in vars) return vars[name]
        return parent?.get(name)
    }

    fun set(name: String, value: PyValue) {
        if (name in globalsDeclared) {
            root().vars[name] = value
        } else {
            vars[name] = value
        }
    }

    fun delete(name: String): Boolean {
        if (name in vars) {
            vars.remove(name)
            return true
        }
        return false
    }

    fun root(): PyEnv {
        var cur: PyEnv = this
        while (cur.parent != null) cur = cur.parent!!
        return cur
    }
}

class PyException(
    val errorType: String,
    override val message: String,
    val line: Int = 0,
) : RuntimeException("$errorType: $message")

internal class PyReturnSignal(val value: PyValue) : RuntimeException()
internal object PyBreakSignal : RuntimeException()
internal object PyContinueSignal : RuntimeException()

/** Format a Python value using simple PEP-3101 format specifiers (e.g. `.2f`, `04d`, `>10`). */
fun formatPyValue(value: PyValue, spec: String): String {
    if (spec.isBlank()) return value.toDisplayString()
    val s = spec.trim()

    // Alignment + width e.g. >10, <10, ^10, 05d
    val floatMatch = Regex("^\\.(\\d+)f$").find(s)
    if (floatMatch != null) {
        val dec = floatMatch.groupValues[1].toInt()
        val num = when (value) {
            is PyValue.PyFloat -> value.value
            is PyValue.PyInt -> value.value.toDouble()
            is PyValue.PyBool -> if (value.value) 1.0 else 0.0
            else -> return value.toDisplayString()
        }
        return String.format(java.util.Locale.US, "%.${dec}f", num)
    }

    val percentMatch = Regex("^\\.(\\d+)%$").find(s)
    if (percentMatch != null) {
        val dec = percentMatch.groupValues[1].toInt()
        val num = when (value) {
            is PyValue.PyFloat -> value.value * 100.0
            is PyValue.PyInt -> value.value * 100.0
            else -> return value.toDisplayString()
        }
        return String.format(java.util.Locale.US, "%.${dec}f%%", num)
    }

    val intPadMatch = Regex("^0(\\d+)d$").find(s)
    if (intPadMatch != null && value is PyValue.PyInt) {
        val width = intPadMatch.groupValues[1].toInt()
        return value.value.toString().padStart(width, '0')
    }

    val alignMatch = Regex("^([<>^])(\\d+)$").find(s)
    if (alignMatch != null) {
        val dir = alignMatch.groupValues[1]
        val width = alignMatch.groupValues[2].toInt()
        val txt = value.toDisplayString()
        return when (dir) {
            ">" -> txt.padStart(width)
            "<" -> txt.padEnd(width)
            "^" -> {
                val pad = (width - txt.length).coerceAtLeast(0)
                val left = pad / 2
                " ".repeat(left) + txt + " ".repeat(pad - left)
            }
            else -> txt
        }
    }

    if (s == "x" && value is PyValue.PyInt) return java.lang.Long.toHexString(value.value)
    if (s == "X" && value is PyValue.PyInt) return java.lang.Long.toHexString(value.value).uppercase()
    if (s == "b" && value is PyValue.PyInt) return java.lang.Long.toBinaryString(value.value)
    if (s == "o" && value is PyValue.PyInt) return java.lang.Long.toOctalString(value.value)
    if (s == "," && value is PyValue.PyInt) return String.format(java.util.Locale.US, "%,d", value.value)

    return value.toDisplayString()
}
