package com.example.engine.python

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.log
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.truncate
import kotlin.random.Random

/**
 * Pure-Kotlin standard library modules and method dispatchers for DevPy (Python 3.12).
 */
internal object PyStdLib {
    private fun gcdLong(a: Long, b: Long): Long {
        var x = abs(a)
        var y = abs(b)
        while (y != 0L) {
            val t = x % y
            x = y
            y = t
        }
        return x
    }

    private fun factLong(n: Long, line: Int): Long {
        if (n < 0) throw PyException("ValueError", "factorial() not defined for negative values", line)
        if (n > 20) throw PyException("OverflowError", "factorial() argument too large (max 20)", line)
        var r = 1L
        for (i in 2..n) r *= i
        return r
    }

    fun buildModules(
        rngProvider: () -> Random,
        setSeed: (Long) -> Unit,
        cwd: String,
    ): Map<String, PyValue.PyModule> {
        val mathMod = PyValue.PyModule(
            "math",
            mutableMapOf(
                "pi" to PyValue.PyFloat(PI),
                "e" to PyValue.PyFloat(Math.E),
                "tau" to PyValue.PyFloat(PI * 2.0),
                "inf" to PyValue.PyFloat(Double.POSITIVE_INFINITY),
                "nan" to PyValue.PyFloat(Double.NaN),
                "sqrt" to PyValue.PyBuiltin("sqrt") { a, _, l -> PyValue.PyFloat(sqrt(PyValue.asDouble(a[0], l))) },
                "pow" to PyValue.PyBuiltin("pow") { a, _, l -> PyValue.PyFloat(PyValue.asDouble(a[0], l).pow(PyValue.asDouble(a[1], l))) },
                "sin" to PyValue.PyBuiltin("sin") { a, _, l -> PyValue.PyFloat(sin(PyValue.asDouble(a[0], l))) },
                "cos" to PyValue.PyBuiltin("cos") { a, _, l -> PyValue.PyFloat(cos(PyValue.asDouble(a[0], l))) },
                "tan" to PyValue.PyBuiltin("tan") { a, _, l -> PyValue.PyFloat(tan(PyValue.asDouble(a[0], l))) },
                "asin" to PyValue.PyBuiltin("asin") { a, _, l -> PyValue.PyFloat(asin(PyValue.asDouble(a[0], l))) },
                "acos" to PyValue.PyBuiltin("acos") { a, _, l -> PyValue.PyFloat(acos(PyValue.asDouble(a[0], l))) },
                "atan" to PyValue.PyBuiltin("atan") { a, _, l -> PyValue.PyFloat(atan(PyValue.asDouble(a[0], l))) },
                "atan2" to PyValue.PyBuiltin("atan2") { a, _, l -> PyValue.PyFloat(atan2(PyValue.asDouble(a[0], l), PyValue.asDouble(a[1], l))) },
                "radians" to PyValue.PyBuiltin("radians") { a, _, l -> PyValue.PyFloat(Math.toRadians(PyValue.asDouble(a[0], l))) },
                "degrees" to PyValue.PyBuiltin("degrees") { a, _, l -> PyValue.PyFloat(Math.toDegrees(PyValue.asDouble(a[0], l))) },
                "floor" to PyValue.PyBuiltin("floor") { a, _, l -> PyValue.PyInt(floor(PyValue.asDouble(a[0], l)).toLong()) },
                "ceil" to PyValue.PyBuiltin("ceil") { a, _, l -> PyValue.PyInt(ceil(PyValue.asDouble(a[0], l)).toLong()) },
                "trunc" to PyValue.PyBuiltin("trunc") { a, _, l -> PyValue.PyInt(truncate(PyValue.asDouble(a[0], l)).toLong()) },
                "fabs" to PyValue.PyBuiltin("fabs") { a, _, l -> PyValue.PyFloat(abs(PyValue.asDouble(a[0], l))) },
                "log" to PyValue.PyBuiltin("log") { a, _, l ->
                    val x = PyValue.asDouble(a[0], l)
                    if (a.size >= 2) PyValue.PyFloat(log(x, PyValue.asDouble(a[1], l))) else PyValue.PyFloat(ln(x))
                },
                "log10" to PyValue.PyBuiltin("log10") { a, _, l -> PyValue.PyFloat(log10(PyValue.asDouble(a[0], l))) },
                "log2" to PyValue.PyBuiltin("log2") { a, _, l -> PyValue.PyFloat(log2(PyValue.asDouble(a[0], l))) },
                "exp" to PyValue.PyBuiltin("exp") { a, _, l -> PyValue.PyFloat(exp(PyValue.asDouble(a[0], l))) },
                "hypot" to PyValue.PyBuiltin("hypot") { a, _, l -> PyValue.PyFloat(hypot(PyValue.asDouble(a[0], l), PyValue.asDouble(a[1], l))) },
                "gcd" to PyValue.PyBuiltin("gcd") { a, _, l ->
                    var g = 0L
                    a.forEach { g = gcdLong(g, PyValue.asLong(it, l)) }
                    PyValue.PyInt(g)
                },
                "lcm" to PyValue.PyBuiltin("lcm") { a, _, l ->
                    val x = PyValue.asLong(a[0], l)
                    val y = PyValue.asLong(a[1], l)
                    val g = gcdLong(x, y)
                    PyValue.PyInt(if (g == 0L) 0L else abs(x / g * y))
                },
                "factorial" to PyValue.PyBuiltin("factorial") { a, _, l -> PyValue.PyInt(factLong(PyValue.asLong(a[0], l), l)) },
                "isqrt" to PyValue.PyBuiltin("isqrt") { a, _, l ->
                    val n = PyValue.asLong(a[0], l)
                    if (n < 0) throw PyException("ValueError", "isqrt() argument must be nonnegative", l)
                    PyValue.PyInt(sqrt(n.toDouble()).toLong())
                },
                "isnan" to PyValue.PyBuiltin("isnan") { a, _, l -> PyValue.ofBool(PyValue.asDouble(a[0], l).isNaN()) },
                "isinf" to PyValue.PyBuiltin("isinf") { a, _, l -> PyValue.ofBool(PyValue.asDouble(a[0], l).isInfinite()) },
                "comb" to PyValue.PyBuiltin("comb") { a, _, l ->
                    val n = PyValue.asLong(a[0], l)
                    val k = PyValue.asLong(a[1], l)
                    if (k < 0 || k > n) PyValue.PyInt(0)
                    else PyValue.PyInt(factLong(n, l) / (factLong(k, l) * factLong(n - k, l)))
                },
                "perm" to PyValue.PyBuiltin("perm") { a, _, l ->
                    val n = PyValue.asLong(a[0], l)
                    val k = if (a.size >= 2) PyValue.asLong(a[1], l) else n
                    if (k < 0 || k > n) PyValue.PyInt(0)
                    else PyValue.PyInt(factLong(n, l) / factLong(n - k, l))
                },
            ),
        )

        val randomMod = PyValue.PyModule(
            "random",
            mutableMapOf(
                "random" to PyValue.PyBuiltin("random") { _, _, _ -> PyValue.PyFloat(rngProvider().nextDouble()) },
                "randint" to PyValue.PyBuiltin("randint") { a, _, l ->
                    val lo = PyValue.asLong(a[0], l)
                    val hi = PyValue.asLong(a[1], l)
                    if (lo > hi) throw PyException("ValueError", "empty range for randint($lo, $hi)", l)
                    PyValue.PyInt(rngProvider().nextLong(lo, hi + 1))
                },
                "uniform" to PyValue.PyBuiltin("uniform") { a, _, l ->
                    val lo = PyValue.asDouble(a[0], l)
                    val hi = PyValue.asDouble(a[1], l)
                    PyValue.PyFloat(lo + rngProvider().nextDouble() * (hi - lo))
                },
                "choice" to PyValue.PyBuiltin("choice") { a, _, l ->
                    val list = toSequence(a[0], l)
                    if (list.isEmpty()) throw PyException("IndexError", "Cannot choose from an empty sequence", l)
                    list[rngProvider().nextInt(list.size)]
                },
                "sample" to PyValue.PyBuiltin("sample") { a, _, l ->
                    val list = toSequence(a[0], l).toMutableList()
                    val k = PyValue.asLong(a[1], l).toInt()
                    if (k < 0 || k > list.size) throw PyException("ValueError", "Sample larger than population", l)
                    list.shuffle(rngProvider())
                    PyValue.PyList(list.take(k).toMutableList())
                },
                "shuffle" to PyValue.PyBuiltin("shuffle") { a, _, l ->
                    val target = a[0] as? PyValue.PyList
                        ?: throw PyException("TypeError", "shuffle() expects a list", l)
                    target.items.shuffle(rngProvider())
                    PyValue.PyNone
                },
                "seed" to PyValue.PyBuiltin("seed") { a, _, l ->
                    setSeed(if (a.isNotEmpty()) PyValue.asLong(a[0], l) else System.currentTimeMillis())
                    PyValue.PyNone
                },
            ),
        )

        val timeMod = PyValue.PyModule(
            "time",
            mutableMapOf(
                "time" to PyValue.PyBuiltin("time") { _, _, _ -> PyValue.PyFloat(System.currentTimeMillis() / 1000.0) },
                "monotonic" to PyValue.PyBuiltin("monotonic") { _, _, _ -> PyValue.PyFloat(System.nanoTime() / 1e9) },
                "strftime" to PyValue.PyBuiltin("strftime") { a, _, _ ->
                    val fmt = (a.firstOrNull() as? PyValue.PyStr)?.value ?: "%Y-%m-%d %H:%M:%S"
                    val javaFmt = fmt
                        .replace("%Y", "yyyy").replace("%m", "MM").replace("%d", "dd")
                        .replace("%H", "HH").replace("%M", "mm").replace("%S", "ss")
                    PyValue.PyStr(SimpleDateFormat(javaFmt, Locale.getDefault()).format(Date()))
                },
                "sleep" to PyValue.PyBuiltin("sleep") { _, _, _ -> PyValue.PyNone },
            ),
        )

        val statsMod = PyValue.PyModule(
            "statistics",
            mutableMapOf(
                "mean" to PyValue.PyBuiltin("mean") { a, _, l ->
                    val xs = toSequence(a[0], l).map { PyValue.asDouble(it, l) }
                    if (xs.isEmpty()) throw PyException("StatisticsError", "mean requires at least one data point", l)
                    PyValue.PyFloat(xs.average())
                },
                "median" to PyValue.PyBuiltin("median") { a, _, l ->
                    val xs = toSequence(a[0], l).map { PyValue.asDouble(it, l) }.sorted()
                    if (xs.isEmpty()) throw PyException("StatisticsError", "no median for empty data", l)
                    val m = xs.size / 2
                    PyValue.PyFloat(if (xs.size % 2 == 1) xs[m] else (xs[m - 1] + xs[m]) / 2.0)
                },
                "variance" to PyValue.PyBuiltin("variance") { a, _, l ->
                    val xs = toSequence(a[0], l).map { PyValue.asDouble(it, l) }
                    if (xs.size < 2) throw PyException("StatisticsError", "variance requires at least two data points", l)
                    val mu = xs.average()
                    PyValue.PyFloat(xs.sumOf { (it - mu) * (it - mu) } / (xs.size - 1))
                },
                "stdev" to PyValue.PyBuiltin("stdev") { a, _, l ->
                    val xs = toSequence(a[0], l).map { PyValue.asDouble(it, l) }
                    if (xs.size < 2) throw PyException("StatisticsError", "stdev requires at least two data points", l)
                    val mu = xs.average()
                    PyValue.PyFloat(sqrt(xs.sumOf { (it - mu) * (it - mu) } / (xs.size - 1)))
                },
            ),
        )

        val reMod = PyValue.PyModule(
            "re",
            mutableMapOf(
                "findall" to PyValue.PyBuiltin("findall") { a, _, _ ->
                    val pattern = a[0].toDisplayString()
                    val text = a[1].toDisplayString()
                    PyValue.PyList(Regex(pattern).findAll(text).map { PyValue.PyStr(it.value) }.toMutableList())
                },
                "sub" to PyValue.PyBuiltin("sub") { a, _, _ ->
                    val pattern = a[0].toDisplayString()
                    val repl = a[1].toDisplayString()
                    val text = a[2].toDisplayString()
                    PyValue.PyStr(Regex(pattern).replace(text, repl))
                },
                "split" to PyValue.PyBuiltin("split") { a, _, _ ->
                    val pattern = a[0].toDisplayString()
                    val text = a[1].toDisplayString()
                    PyValue.PyList(Regex(pattern).split(text).map { PyValue.PyStr(it) }.toMutableList())
                },
                "search" to PyValue.PyBuiltin("search") { a, _, _ ->
                    val m = Regex(a[0].toDisplayString()).find(a[1].toDisplayString())
                    if (m == null) PyValue.PyNone else PyValue.PyStr(m.value)
                },
                "match" to PyValue.PyBuiltin("match") { a, _, _ ->
                    val m = Regex("^" + a[0].toDisplayString()).find(a[1].toDisplayString())
                    if (m == null) PyValue.PyNone else PyValue.PyStr(m.value)
                },
            ),
        )

        val jsonMod = PyValue.PyModule(
            "json",
            mutableMapOf(
                "dumps" to PyValue.PyBuiltin("dumps") { a, kw, _ ->
                    val indent = (kw["indent"] as? PyValue.PyInt)?.value?.toInt()
                    PyValue.PyStr(toJsonString(a[0], indent, 0))
                },
                "loads" to PyValue.PyBuiltin("loads") { a, _, l ->
                    fromJsonString(a[0].toDisplayString(), l)
                },
            ),
        )

        val collectionsMod = PyValue.PyModule(
            "collections",
            mutableMapOf(
                "Counter" to PyValue.PyBuiltin("Counter") { a, _, l ->
                    val map = LinkedHashMap<PyValue, PyValue>()
                    if (a.isNotEmpty()) {
                        for (item in toSequence(a[0], l)) {
                            val cur = (map[item] as? PyValue.PyInt)?.value ?: 0L
                            map[item] = PyValue.PyInt(cur + 1L)
                        }
                    }
                    PyValue.PyDict(map)
                },
            ),
        )

        val stringMod = PyValue.PyModule(
            "string",
            mutableMapOf(
                "ascii_lowercase" to PyValue.PyStr("abcdefghijklmnopqrstuvwxyz"),
                "ascii_uppercase" to PyValue.PyStr("ABCDEFGHIJKLMNOPQRSTUVWXYZ"),
                "ascii_letters" to PyValue.PyStr("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"),
                "digits" to PyValue.PyStr("0123456789"),
                "punctuation" to PyValue.PyStr("!\"#\$%&'()*+,-./:;<=>?@[\\]^_`{|}~"),
            ),
        )

        val datetimeMod = PyValue.PyModule(
            "datetime",
            mutableMapOf(
                "now" to PyValue.PyBuiltin("now") { _, _, _ ->
                    PyValue.PyStr(SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))
                },
                "today" to PyValue.PyBuiltin("today") { _, _, _ ->
                    PyValue.PyStr(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()))
                },
            ),
        )

        val sysMod = PyValue.PyModule(
            "sys",
            mutableMapOf(
                "version" to PyValue.PyStr("3.12.7 (DevPy Pure-Kotlin Engine)"),
                "platform" to PyValue.PyStr("devos11"),
                "maxsize" to PyValue.PyInt(Long.MAX_VALUE),
            ),
        )

        val osMod = PyValue.PyModule(
            "os",
            mutableMapOf(
                "name" to PyValue.PyStr("devnt"),
                "getcwd" to PyValue.PyBuiltin("getcwd") { _, _, _ -> PyValue.PyStr(cwd) },
            ),
        )

        return mapOf(
            "math" to mathMod,
            "random" to randomMod,
            "time" to timeMod,
            "statistics" to statsMod,
            "re" to reMod,
            "json" to jsonMod,
            "collections" to collectionsMod,
            "string" to stringMod,
            "datetime" to datetimeMod,
            "sys" to sysMod,
            "os" to osMod,
        )
    }

    fun toSequence(value: PyValue, line: Int): List<PyValue> = when (value) {
        is PyValue.PyList -> value.items.toList()
        is PyValue.PyTuple -> value.items
        is PyValue.PySet -> value.items.toList()
        is PyValue.PyDict -> value.entries.keys.toList()
        is PyValue.PyStr -> value.value.map { PyValue.PyStr(it.toString()) }
        is PyValue.PyRange -> value.toLongList().map { PyValue.PyInt(it) }
        else -> throw PyException("TypeError", "'${value.typeName}' object is not iterable", line)
    }

    fun getBuiltinMethod(
        receiver: PyValue,
        attr: String,
        invokeFn: (PyValue, List<PyValue>, Map<String, PyValue>, Int) -> PyValue,
        line: Int,
    ): PyValue? = when (receiver) {
        is PyValue.PyStr -> stringMethod(receiver.value, attr)
        is PyValue.PyList -> listMethod(receiver, attr, invokeFn)
        is PyValue.PyDict -> dictMethod(receiver, attr)
        is PyValue.PySet -> setMethod(receiver, attr)
        is PyValue.PyTuple -> when (attr) {
            "count" -> PyValue.PyBuiltin("count") { a, _, _ -> PyValue.PyInt(receiver.items.count { it == a[0] }.toLong()) }
            "index" -> PyValue.PyBuiltin("index") { a, _, l ->
                val idx = receiver.items.indexOfFirst { it == a[0] }
                if (idx < 0) throw PyException("ValueError", "tuple.index(x): x not in tuple", l)
                PyValue.PyInt(idx.toLong())
            }
            else -> null
        }
        else -> null
    }

    private fun stringMethod(s: String, attr: String): PyValue? = when (attr) {
        "upper" -> PyValue.PyBuiltin(attr) { _, _, _ -> PyValue.PyStr(s.uppercase()) }
        "lower" -> PyValue.PyBuiltin(attr) { _, _, _ -> PyValue.PyStr(s.lowercase()) }
        "title" -> PyValue.PyBuiltin(attr) { _, _, _ ->
            PyValue.PyStr(s.split(" ").joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } })
        }
        "capitalize" -> PyValue.PyBuiltin(attr) { _, _, _ ->
            PyValue.PyStr(s.lowercase().replaceFirstChar { it.uppercase() })
        }
        "swapcase" -> PyValue.PyBuiltin(attr) { _, _, _ ->
            PyValue.PyStr(s.map { if (it.isUpperCase()) it.lowercaseChar() else it.uppercaseChar() }.joinToString(""))
        }
        "strip" -> PyValue.PyBuiltin(attr) { a, _, _ ->
            if (a.isEmpty()) PyValue.PyStr(s.trim())
            else {
                val chars = a[0].toDisplayString().toCharArray()
                PyValue.PyStr(s.trim(*chars))
            }
        }
        "lstrip" -> PyValue.PyBuiltin(attr) { _, _, _ -> PyValue.PyStr(s.trimStart()) }
        "rstrip" -> PyValue.PyBuiltin(attr) { _, _, _ -> PyValue.PyStr(s.trimEnd()) }
        "split" -> PyValue.PyBuiltin(attr) { a, _, _ ->
            val parts = if (a.isEmpty() || a[0] is PyValue.PyNone) {
                s.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            } else {
                val sep = a[0].toDisplayString()
                if (a.size >= 2) s.split(sep, limit = PyValue.asLong(a[1], 0).toInt() + 1)
                else s.split(sep)
            }
            PyValue.PyList(parts.map { PyValue.PyStr(it) }.toMutableList())
        }
        "splitlines" -> PyValue.PyBuiltin(attr) { _, _, _ ->
            PyValue.PyList(s.lines().map { PyValue.PyStr(it) }.toMutableList())
        }
        "join" -> PyValue.PyBuiltin(attr) { a, _, l ->
            PyValue.PyStr(toSequence(a[0], l).joinToString(s) { it.toDisplayString() })
        }
        "replace" -> PyValue.PyBuiltin(attr) { a, _, _ ->
            PyValue.PyStr(s.replace(a[0].toDisplayString(), a[1].toDisplayString()))
        }
        "find" -> PyValue.PyBuiltin(attr) { a, _, l ->
            val start = if (a.size >= 2) PyValue.asLong(a[1], l).toInt().coerceAtLeast(0) else 0
            PyValue.PyInt(s.indexOf(a[0].toDisplayString(), start).toLong())
        }
        "rfind" -> PyValue.PyBuiltin(attr) { a, _, _ ->
            PyValue.PyInt(s.lastIndexOf(a[0].toDisplayString()).toLong())
        }
        "count" -> PyValue.PyBuiltin(attr) { a, _, _ ->
            val sub = a[0].toDisplayString()
            if (sub.isEmpty()) PyValue.PyInt((s.length + 1).toLong())
            else {
                var idx = 0; var c = 0
                while (true) {
                    val found = s.indexOf(sub, idx)
                    if (found < 0) break
                    c++; idx = found + sub.length
                }
                PyValue.PyInt(c.toLong())
            }
        }
        "startswith" -> PyValue.PyBuiltin(attr) { a, _, _ -> PyValue.ofBool(s.startsWith(a[0].toDisplayString())) }
        "endswith" -> PyValue.PyBuiltin(attr) { a, _, _ -> PyValue.ofBool(s.endsWith(a[0].toDisplayString())) }
        "isdigit" -> PyValue.PyBuiltin(attr) { _, _, _ -> PyValue.ofBool(s.isNotEmpty() && s.all { it.isDigit() }) }
        "isalpha" -> PyValue.PyBuiltin(attr) { _, _, _ -> PyValue.ofBool(s.isNotEmpty() && s.all { it.isLetter() }) }
        "isalnum" -> PyValue.PyBuiltin(attr) { _, _, _ -> PyValue.ofBool(s.isNotEmpty() && s.all { it.isLetterOrDigit() }) }
        "isspace" -> PyValue.PyBuiltin(attr) { _, _, _ -> PyValue.ofBool(s.isNotEmpty() && s.all { it.isWhitespace() }) }
        "islower" -> PyValue.PyBuiltin(attr) { _, _, _ -> PyValue.ofBool(s.any { it.isLetter() } && s.filter { it.isLetter() }.all { it.isLowerCase() }) }
        "isupper" -> PyValue.PyBuiltin(attr) { _, _, _ -> PyValue.ofBool(s.any { it.isLetter() } && s.filter { it.isLetter() }.all { it.isUpperCase() }) }
        "zfill" -> PyValue.PyBuiltin(attr) { a, _, l -> PyValue.PyStr(s.padStart(PyValue.asLong(a[0], l).toInt(), '0')) }
        "center" -> PyValue.PyBuiltin(attr) { a, _, l ->
            val w = PyValue.asLong(a[0], l).toInt()
            val pad = (w - s.length).coerceAtLeast(0)
            val left = pad / 2
            PyValue.PyStr(" ".repeat(left) + s + " ".repeat(pad - left))
        }
        "ljust" -> PyValue.PyBuiltin(attr) { a, _, l -> PyValue.PyStr(s.padEnd(PyValue.asLong(a[0], l).toInt())) }
        "rjust" -> PyValue.PyBuiltin(attr) { a, _, l -> PyValue.PyStr(s.padStart(PyValue.asLong(a[0], l).toInt())) }
        "format" -> PyValue.PyBuiltin(attr) { a, kw, _ ->
            var idx = 0
            val out = Regex("\\{([^}:]*)(?::([^}]*))?\\}").replace(s) { m ->
                val key = m.groupValues[1]
                val spec = m.groupValues[2]
                val v = when {
                    key.isEmpty() -> a.getOrNull(idx++) ?: PyValue.PyStr("")
                    key.toIntOrNull() != null -> a.getOrNull(key.toInt()) ?: PyValue.PyStr("")
                    else -> kw[key] ?: PyValue.PyStr("")
                }
                formatPyValue(v, spec)
            }
            PyValue.PyStr(out)
        }
        else -> null
    }

    private fun listMethod(
        list: PyValue.PyList,
        attr: String,
        invokeFn: (PyValue, List<PyValue>, Map<String, PyValue>, Int) -> PyValue,
    ): PyValue? = when (attr) {
        "append" -> PyValue.PyBuiltin(attr) { a, _, _ -> list.items.add(a[0]); PyValue.PyNone }
        "extend" -> PyValue.PyBuiltin(attr) { a, _, l -> list.items.addAll(toSequence(a[0], l)); PyValue.PyNone }
        "insert" -> PyValue.PyBuiltin(attr) { a, _, l ->
            val idx = PyValue.asLong(a[0], l).toInt().coerceIn(0, list.items.size)
            list.items.add(idx, a[1])
            PyValue.PyNone
        }
        "pop" -> PyValue.PyBuiltin(attr) { a, _, l ->
            if (list.items.isEmpty()) throw PyException("IndexError", "pop from empty list", l)
            var idx = if (a.isEmpty()) list.items.lastIndex else PyValue.asLong(a[0], l).toInt()
            if (idx < 0) idx += list.items.size
            if (idx !in list.items.indices) throw PyException("IndexError", "pop index out of range", l)
            list.items.removeAt(idx)
        }
        "remove" -> PyValue.PyBuiltin(attr) { a, _, l ->
            val idx = list.items.indexOfFirst { it == a[0] }
            if (idx < 0) throw PyException("ValueError", "list.remove(x): x not in list", l)
            list.items.removeAt(idx)
            PyValue.PyNone
        }
        "clear" -> PyValue.PyBuiltin(attr) { _, _, _ -> list.items.clear(); PyValue.PyNone }
        "reverse" -> PyValue.PyBuiltin(attr) { _, _, _ -> list.items.reverse(); PyValue.PyNone }
        "copy" -> PyValue.PyBuiltin(attr) { _, _, _ -> PyValue.PyList(list.items.toMutableList()) }
        "count" -> PyValue.PyBuiltin(attr) { a, _, _ -> PyValue.PyInt(list.items.count { it == a[0] }.toLong()) }
        "index" -> PyValue.PyBuiltin(attr) { a, _, l ->
            val idx = list.items.indexOfFirst { it == a[0] }
            if (idx < 0) throw PyException("ValueError", "${a[0].toRepr()} is not in list", l)
            PyValue.PyInt(idx.toLong())
        }
        "sort" -> PyValue.PyBuiltin(attr) { _, kw, l ->
            val rev = kw["reverse"]?.isTruthy() == true
            val keyFn = kw["key"]
            val sorted = list.items.sortedWith { x, y ->
                val vx = if (keyFn != null) invokeFn(keyFn, listOf(x), emptyMap(), l) else x
                val vy = if (keyFn != null) invokeFn(keyFn, listOf(y), emptyMap(), l) else y
                comparePyValues(vx, vy, l)
            }
            list.items.clear()
            list.items.addAll(if (rev) sorted.reversed() else sorted)
            PyValue.PyNone
        }
        else -> null
    }

    private fun dictMethod(dict: PyValue.PyDict, attr: String): PyValue? = when (attr) {
        "get" -> PyValue.PyBuiltin(attr) { a, _, _ ->
            dict.entries[a[0]] ?: a.getOrNull(1) ?: PyValue.PyNone
        }
        "keys" -> PyValue.PyBuiltin(attr) { _, _, _ -> PyValue.PyList(dict.entries.keys.toMutableList()) }
        "values" -> PyValue.PyBuiltin(attr) { _, _, _ -> PyValue.PyList(dict.entries.values.toMutableList()) }
        "items" -> PyValue.PyBuiltin(attr) { _, _, _ ->
            PyValue.PyList(dict.entries.entries.map { PyValue.PyTuple(listOf(it.key, it.value)) }.toMutableList())
        }
        "pop" -> PyValue.PyBuiltin(attr) { a, _, l ->
            if (dict.entries.containsKey(a[0])) dict.entries.remove(a[0])!!
            else a.getOrNull(1) ?: throw PyException("KeyError", a[0].toRepr(), l)
        }
        "setdefault" -> PyValue.PyBuiltin(attr) { a, _, _ ->
            dict.entries.getOrPut(a[0]) { a.getOrNull(1) ?: PyValue.PyNone }
        }
        "update" -> PyValue.PyBuiltin(attr) { a, kw, l ->
            if (a.isNotEmpty()) {
                val other = a[0] as? PyValue.PyDict
                    ?: throw PyException("TypeError", "dict.update() expects dict", l)
                dict.entries.putAll(other.entries)
            }
            kw.forEach { (k, v) -> dict.entries[PyValue.PyStr(k)] = v }
            PyValue.PyNone
        }
        "clear" -> PyValue.PyBuiltin(attr) { _, _, _ -> dict.entries.clear(); PyValue.PyNone }
        "copy" -> PyValue.PyBuiltin(attr) { _, _, _ -> PyValue.PyDict(LinkedHashMap(dict.entries)) }
        else -> null
    }

    private fun setMethod(set: PyValue.PySet, attr: String): PyValue? = when (attr) {
        "add" -> PyValue.PyBuiltin(attr) { a, _, _ -> set.items.add(a[0]); PyValue.PyNone }
        "remove" -> PyValue.PyBuiltin(attr) { a, _, l ->
            if (!set.items.remove(a[0])) throw PyException("KeyError", a[0].toRepr(), l)
            PyValue.PyNone
        }
        "discard" -> PyValue.PyBuiltin(attr) { a, _, _ -> set.items.remove(a[0]); PyValue.PyNone }
        "clear" -> PyValue.PyBuiltin(attr) { _, _, _ -> set.items.clear(); PyValue.PyNone }
        "copy" -> PyValue.PyBuiltin(attr) { _, _, _ -> PyValue.PySet(LinkedHashSet(set.items)) }
        "union" -> PyValue.PyBuiltin(attr) { a, _, l ->
            val res = LinkedHashSet(set.items)
            a.forEach { res.addAll(toSequence(it, l)) }
            PyValue.PySet(res)
        }
        "intersection" -> PyValue.PyBuiltin(attr) { a, _, l ->
            val other = toSequence(a[0], l).toSet()
            PyValue.PySet(LinkedHashSet(set.items.filter { it in other }))
        }
        "difference" -> PyValue.PyBuiltin(attr) { a, _, l ->
            val other = toSequence(a[0], l).toSet()
            PyValue.PySet(LinkedHashSet(set.items.filterNot { it in other }))
        }
        else -> null
    }

    fun comparePyValues(a: PyValue, b: PyValue, line: Int): Int {
        if (PyValue.isNumber(a) && PyValue.isNumber(b)) {
            return PyValue.asDouble(a, line).compareTo(PyValue.asDouble(b, line))
        }
        if (a is PyValue.PyStr && b is PyValue.PyStr) {
            return a.value.compareTo(b.value)
        }
        if (a is PyValue.PyTuple && b is PyValue.PyTuple) {
            for (i in 0 until minOf(a.items.size, b.items.size)) {
                val c = comparePyValues(a.items[i], b.items[i], line)
                if (c != 0) return c
            }
            return a.items.size.compareTo(b.items.size)
        }
        throw PyException("TypeError", "Không thể so sánh '${a.typeName}' và '${b.typeName}'", line)
    }

    private fun toJsonString(v: PyValue, indent: Int?, depth: Int): String = when (v) {
        is PyValue.PyNone -> "null"
        is PyValue.PyBool -> if (v.value) "true" else "false"
        is PyValue.PyInt -> v.value.toString()
        is PyValue.PyFloat -> v.toDisplayString()
        is PyValue.PyStr -> "\"${v.value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")}\""
        is PyValue.PyList -> v.items.joinToString(
            prefix = if (indent != null) "[\n${" ".repeat((depth + 1) * indent)}" else "[",
            separator = if (indent != null) ",\n${" ".repeat((depth + 1) * indent)}" else ", ",
            postfix = if (indent != null) "\n${" ".repeat(depth * indent)}]" else "]",
        ) { toJsonString(it, indent, depth + 1) }
        is PyValue.PyTuple -> toJsonString(PyValue.PyList(v.items.toMutableList()), indent, depth)
        is PyValue.PyDict -> v.entries.entries.joinToString(
            prefix = if (indent != null) "{\n${" ".repeat((depth + 1) * indent)}" else "{",
            separator = if (indent != null) ",\n${" ".repeat((depth + 1) * indent)}" else ", ",
            postfix = if (indent != null) "\n${" ".repeat(depth * indent)}}" else "}",
        ) { (k, valObj) -> "\"${k.toDisplayString()}\": ${toJsonString(valObj, indent, depth + 1)}" }
        else -> "\"${v.toDisplayString()}\""
    }

    private fun fromJsonString(json: String, line: Int): PyValue {
        var idx = 0
        fun skipWs() { while (idx < json.length && json[idx].isWhitespace()) idx++ }
        fun parseVal(): PyValue {
            skipWs()
            if (idx >= json.length) throw PyException("JSONDecodeError", "Unexpected end of JSON", line)
            return when (json[idx]) {
                '{' -> {
                    idx++
                    val map = LinkedHashMap<PyValue, PyValue>()
                    skipWs()
                    if (idx < json.length && json[idx] == '}') { idx++; return PyValue.PyDict(map) }
                    while (idx < json.length) {
                        skipWs()
                        val k = parseVal()
                        skipWs()
                        if (idx < json.length && json[idx] == ':') idx++
                        map[k] = parseVal()
                        skipWs()
                        if (idx < json.length && json[idx] == ',') { idx++; continue }
                        if (idx < json.length && json[idx] == '}') { idx++; break }
                        break
                    }
                    PyValue.PyDict(map)
                }
                '[' -> {
                    idx++
                    val list = mutableListOf<PyValue>()
                    skipWs()
                    if (idx < json.length && json[idx] == ']') { idx++; return PyValue.PyList(list) }
                    while (idx < json.length) {
                        list.add(parseVal())
                        skipWs()
                        if (idx < json.length && json[idx] == ',') { idx++; continue }
                        if (idx < json.length && json[idx] == ']') { idx++; break }
                        break
                    }
                    PyValue.PyList(list)
                }
                '"' -> {
                    idx++
                    val sb = StringBuilder()
                    while (idx < json.length && json[idx] != '"') {
                        if (json[idx] == '\\' && idx + 1 < json.length) {
                            idx++
                            sb.append(when (json[idx]) { 'n' -> '\n'; 't' -> '\t'; else -> json[idx] })
                        } else sb.append(json[idx])
                        idx++
                    }
                    if (idx < json.length) idx++
                    PyValue.PyStr(sb.toString())
                }
                't' -> { idx += 4; PyValue.PyBool(true) }
                'f' -> { idx += 5; PyValue.PyBool(false) }
                'n' -> { idx += 4; PyValue.PyNone }
                else -> {
                    val start = idx
                    while (idx < json.length && (json[idx].isDigit() || json[idx] in "-+.eE")) idx++
                    val tok = json.substring(start, idx)
                    if (tok.contains('.') || tok.contains('e', true)) PyValue.PyFloat(tok.toDouble())
                    else PyValue.PyInt(tok.toLong())
                }
            }
        }
        return parseVal()
    }
}
