package com.example.engine.python

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.round
import kotlin.random.Random

/**
 * Pure-Kotlin Python 3.12 AST interpreter & stateful REPL session for DevOS 11 (DevPy Engine).
 * Safe execution limits prevent infinite loops / deep recursion from freezing the UI.
 */
object PythonInterpreter {
    const val VERSION_BANNER = "Python 3.12.7 (DevPy Engine on DevOS 11)"

    data class ExecutionResult(
        val success: Boolean,
        val outputLines: List<String>,
        val errorLine: Int? = null,
        val durationMs: Long = 0L,
        val lastExprValue: String? = null,
    )

    fun run(
        fileName: String,
        code: String,
        stdinText: String = "",
        cwd: String = "C:\\Users\\Dev\\Projects",
    ): ExecutionResult {
        val session = PythonSession(cwd = cwd)
        return session.execute(fileName, code, stdinText, echoLastExpr = false)
    }
}

class PythonSession(private val cwd: String = "C:\\Users\\Dev\\Projects") {
    private val globalEnv = PyEnv()
    private val outputBuffer = StringBuilder()
    private var rng = Random(System.currentTimeMillis())
    private var stepCount = 0
    private var callDepth = 0
    private var stdinQueue = ArrayDeque<String>()
    private val maxSteps = 180_000
    private val maxDepth = 110

    private val modules: Map<String, PyValue.PyModule> by lazy {
        PyStdLib.buildModules(
            rngProvider = { rng },
            setSeed = { seed -> rng = Random(seed) },
            cwd = cwd,
        )
    }

    init {
        registerBuiltins()
    }

    fun reset() {
        globalEnv.vars.clear()
        registerBuiltins()
    }

    fun execute(
        fileName: String,
        code: String,
        stdinText: String = "",
        echoLastExpr: Boolean = true,
    ): PythonInterpreter.ExecutionResult {
        val start = System.currentTimeMillis()
        outputBuffer.clear()
        stepCount = 0
        callDepth = 0
        stdinQueue = ArrayDeque(
            if (stdinText.isEmpty()) emptyList() else stdinText.replace("\r\n", "\n").split("\n")
        )
        val sourceLines = code.replace("\r\n", "\n").lines()
        var lastExpr: PyValue? = null

        return try {
            val tokens = PyLexer.tokenize(code)
            val stmts = PyParser(tokens).parseProgram()
            for (idx in stmts.indices) {
                val stmt = stmts[idx]
                if (echoLastExpr && idx == stmts.lastIndex && stmt is PyStmt.ExprStmt) {
                    val v = evalExpr(stmt.expr, globalEnv)
                    lastExpr = v
                } else {
                    execStmt(stmt, globalEnv)
                }
            }
            val outLines = outputBuffer.toString()
                .trimEnd('\n')
                .let { if (it.isEmpty()) emptyList() else it.split('\n') }
            val exprText = if (echoLastExpr && lastExpr != null && lastExpr !is PyValue.PyNone) {
                lastExpr.toRepr()
            } else null
            PythonInterpreter.ExecutionResult(
                success = true,
                outputLines = outLines,
                durationMs = (System.currentTimeMillis() - start).coerceAtLeast(1L),
                lastExprValue = exprText,
            )
        } catch (e: PyException) {
            val partial = outputBuffer.toString().trimEnd('\n')
                .let { if (it.isEmpty()) emptyList() else it.split('\n') }
            val traceback = buildList {
                addAll(partial)
                add("Traceback (most recent call last):")
                val ln = e.line.coerceAtLeast(1)
                add("  File \"$fileName\", line $ln, in <module>")
                sourceLines.getOrNull(ln - 1)?.let { src ->
                    if (src.isNotBlank()) add("    ${src.trim()}")
                }
                add("${e.errorType}: ${e.message}")
            }
            PythonInterpreter.ExecutionResult(
                success = false,
                outputLines = traceback,
                errorLine = if (e.line > 0) e.line else null,
                durationMs = (System.currentTimeMillis() - start).coerceAtLeast(1L),
            )
        } catch (t: Throwable) {
            PythonInterpreter.ExecutionResult(
                success = false,
                outputLines = listOf("RuntimeError: ${t.message ?: "Lỗi thực thi không xác định"}"),
                durationMs = (System.currentTimeMillis() - start).coerceAtLeast(1L),
            )
        }
    }

    private fun tick(line: Int) {
        stepCount++
        if (stepCount > maxSteps) {
            throw PyException("RuntimeError", "Vượt quá giới hạn $maxSteps bước thực thi (kiểm tra vòng lặp vô hạn)", line)
        }
    }

    private fun execBlock(stmts: List<PyStmt>, env: PyEnv) {
        for (s in stmts) execStmt(s, env)
    }

    private fun execStmt(stmt: PyStmt, env: PyEnv) {
        tick(stmt.line)
        when (stmt) {
            is PyStmt.Pass -> Unit
            is PyStmt.Break -> throw PyBreakSignal
            is PyStmt.Continue -> throw PyContinueSignal
            is PyStmt.Return -> throw PyReturnSignal(stmt.value?.let { evalExpr(it, env) } ?: PyValue.PyNone)
            is PyStmt.ExprStmt -> { evalExpr(stmt.expr, env) }
            is PyStmt.Global -> env.globalsDeclared.addAll(stmt.names)
            is PyStmt.Assign -> {
                val value = evalExpr(stmt.value, env)
                stmt.targets.forEach { target -> assignTarget(target, value, env, stmt.line) }
            }
            is PyStmt.AugAssign -> {
                val cur = evalExpr(stmt.target, env)
                val rhs = evalExpr(stmt.value, env)
                val op = stmt.op.removeSuffix("=")
                assignTarget(stmt.target, evalBinary(cur, op, rhs, stmt.line), env, stmt.line)
            }
            is PyStmt.If -> {
                var matched = false
                for ((cond, body) in stmt.branches) {
                    if (evalExpr(cond, env).isTruthy()) {
                        execBlock(body, env)
                        matched = true
                        break
                    }
                }
                if (!matched) execBlock(stmt.elseBody, env)
            }
            is PyStmt.While -> {
                var broke = false
                while (evalExpr(stmt.cond, env).isTruthy()) {
                    tick(stmt.line)
                    try {
                        execBlock(stmt.body, env)
                    } catch (_: PyBreakSignal) {
                        broke = true; break
                    } catch (_: PyContinueSignal) {
                        continue
                    }
                }
                if (!broke) execBlock(stmt.elseBody, env)
            }
            is PyStmt.For -> {
                val seq = PyStdLib.toSequence(evalExpr(stmt.iter, env), stmt.line)
                var broke = false
                for (item in seq) {
                    tick(stmt.line)
                    assignTarget(stmt.target, item, env, stmt.line)
                    try {
                        execBlock(stmt.body, env)
                    } catch (_: PyBreakSignal) {
                        broke = true; break
                    } catch (_: PyContinueSignal) {
                        continue
                    }
                }
                if (!broke) execBlock(stmt.elseBody, env)
            }
            is PyStmt.Def -> {
                env.set(stmt.name, PyValue.PyFunction(stmt.name, stmt.params, stmt.varArgName, stmt.body, env))
            }
            is PyStmt.ClassDef -> {
                val baseClass = stmt.baseName?.let { bName ->
                    env.get(bName) as? PyValue.PyClass
                        ?: throw PyException("NameError", "class base '$bName' is not defined", stmt.line)
                }
                val clsEnv = PyEnv(env)
                execBlock(stmt.body, clsEnv)
                val methods = mutableMapOf<String, PyValue>()
                val attrs = mutableMapOf<String, PyValue>()
                clsEnv.vars.forEach { (k, v) ->
                    if (v is PyValue.PyFunction) methods[k] = v else attrs[k] = v
                }
                env.set(stmt.name, PyValue.PyClass(stmt.name, baseClass, methods, attrs))
            }
            is PyStmt.Import -> {
                stmt.modules.forEach { (modName, alias) ->
                    val mod = modules[modName]
                        ?: throw PyException("ModuleNotFoundError", "No module named '$modName'", stmt.line)
                    env.set(alias ?: modName, mod)
                }
            }
            is PyStmt.FromImport -> {
                val mod = modules[stmt.module]
                    ?: throw PyException("ModuleNotFoundError", "No module named '${stmt.module}'", stmt.line)
                stmt.names.forEach { (name, alias) ->
                    if (name == "*") {
                        mod.members.forEach { (k, v) -> env.set(k, v) }
                    } else {
                        val v = mod.members[name]
                            ?: throw PyException("ImportError", "cannot import name '$name' from '${stmt.module}'", stmt.line)
                        env.set(alias ?: name, v)
                    }
                }
            }
            is PyStmt.Try -> {
                try {
                    execBlock(stmt.tryBody, env)
                } catch (e: PyException) {
                    val handler = stmt.handlers.firstOrNull {
                        it.excType == null || it.excType == "Exception" || it.excType == "BaseException" || it.excType == e.errorType
                    } ?: throw e
                    if (handler.varName != null) {
                        env.set(handler.varName, PyValue.PyStr("${e.errorType}: ${e.message}"))
                    }
                    execBlock(handler.body, env)
                } finally {
                    if (stmt.finallyBody.isNotEmpty()) execBlock(stmt.finallyBody, env)
                }
            }
            is PyStmt.Raise -> {
                val v = stmt.expr?.let { evalExpr(it, env) }
                if (v == null) throw PyException("RuntimeError", "No active exception to reraise", stmt.line)
                throw PyException("Exception", v.toDisplayString(), stmt.line)
            }
            is PyStmt.Assert -> {
                if (!evalExpr(stmt.cond, env).isTruthy()) {
                    val msg = stmt.msg?.let { evalExpr(it, env).toDisplayString() } ?: ""
                    throw PyException("AssertionError", msg, stmt.line)
                }
            }
            is PyStmt.Del -> {
                when (val t = stmt.target) {
                    is PyExpr.Name -> env.delete(t.id)
                    is PyExpr.Subscript -> {
                        val col = evalExpr(t.target, env)
                        val key = evalExpr(t.index, env)
                        when (col) {
                            is PyValue.PyDict -> col.entries.remove(key)
                            is PyValue.PyList -> {
                                var i = PyValue.asLong(key, stmt.line).toInt()
                                if (i < 0) i += col.items.size
                                if (i in col.items.indices) col.items.removeAt(i)
                            }
                            else -> throw PyException("TypeError", "'${col.typeName}' does not support item deletion", stmt.line)
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

    private fun assignTarget(target: PyExpr, value: PyValue, env: PyEnv, line: Int) {
        when (target) {
            is PyExpr.Name -> env.set(target.id, value)
            is PyExpr.TupleLit, is PyExpr.ListLit -> {
                val targets = if (target is PyExpr.TupleLit) target.items else (target as PyExpr.ListLit).items
                val seq = PyStdLib.toSequence(value, line)
                if (seq.size != targets.size) {
                    throw PyException("ValueError", "Cannot unpack ${seq.size} values into ${targets.size} targets", line)
                }
                targets.indices.forEach { i -> assignTarget(targets[i], seq[i], env, line) }
            }
            is PyExpr.Attr -> {
                val obj = evalExpr(target.target, env)
                when (obj) {
                    is PyValue.PyInstance -> obj.attrs[target.name] = value
                    is PyValue.PyClass -> obj.classAttrs[target.name] = value
                    else -> throw PyException("AttributeError", "'${obj.typeName}' object has no attribute '${target.name}'", line)
                }
            }
            is PyExpr.Subscript -> {
                val col = evalExpr(target.target, env)
                val key = evalExpr(target.index, env)
                when (col) {
                    is PyValue.PyList -> {
                        var i = PyValue.asLong(key, line).toInt()
                        if (i < 0) i += col.items.size
                        if (i !in col.items.indices) throw PyException("IndexError", "list assignment index out of range", line)
                        col.items[i] = value
                    }
                    is PyValue.PyDict -> col.entries[key] = value
                    else -> throw PyException("TypeError", "'${col.typeName}' object does not support item assignment", line)
                }
            }
            else -> throw PyException("SyntaxError", "Không thể gán giá trị vào biểu thức này", line)
        }
    }

    private fun evalExpr(expr: PyExpr, env: PyEnv): PyValue {
        tick(expr.line)
        return when (expr) {
            is PyExpr.Literal -> expr.value
            is PyExpr.Name -> env.get(expr.id)
                ?: throw PyException("NameError", "name '${expr.id}' is not defined", expr.line)
            is PyExpr.FString -> {
                val sb = StringBuilder()
                expr.parts.forEach { part ->
                    when (part) {
                        is FStringPart.Text -> sb.append(part.text)
                        is FStringPart.Expr -> {
                            val tokens = PyLexer.tokenize(part.exprText)
                            val subExpr = PyParser(tokens).parseExpr()
                            val v = evalExpr(subExpr, env)
                            sb.append(formatPyValue(v, part.formatSpec))
                        }
                    }
                }
                PyValue.PyStr(sb.toString())
            }
            is PyExpr.ListLit -> PyValue.PyList(expr.items.map { evalExpr(it, env) }.toMutableList())
            is PyExpr.TupleLit -> PyValue.PyTuple(expr.items.map { evalExpr(it, env) })
            is PyExpr.SetLit -> PyValue.PySet(LinkedHashSet(expr.items.map { evalExpr(it, env) }))
            is PyExpr.DictLit -> {
                val map = LinkedHashMap<PyValue, PyValue>()
                expr.pairs.forEach { (k, v) -> map[evalExpr(k, env)] = evalExpr(v, env) }
                PyValue.PyDict(map)
            }
            is PyExpr.ListComp -> {
                val out = mutableListOf<PyValue>()
                val compEnv = PyEnv(env)
                for (item in PyStdLib.toSequence(evalExpr(expr.iter, env), expr.line)) {
                    assignTarget(expr.target, item, compEnv, expr.line)
                    if (expr.cond == null || evalExpr(expr.cond, compEnv).isTruthy()) {
                        out.add(evalExpr(expr.elem, compEnv))
                    }
                }
                PyValue.PyList(out)
            }
            is PyExpr.SetComp -> {
                val out = LinkedHashSet<PyValue>()
                val compEnv = PyEnv(env)
                for (item in PyStdLib.toSequence(evalExpr(expr.iter, env), expr.line)) {
                    assignTarget(expr.target, item, compEnv, expr.line)
                    if (expr.cond == null || evalExpr(expr.cond, compEnv).isTruthy()) {
                        out.add(evalExpr(expr.elem, compEnv))
                    }
                }
                PyValue.PySet(out)
            }
            is PyExpr.DictComp -> {
                val out = LinkedHashMap<PyValue, PyValue>()
                val compEnv = PyEnv(env)
                for (item in PyStdLib.toSequence(evalExpr(expr.iter, env), expr.line)) {
                    assignTarget(expr.target, item, compEnv, expr.line)
                    if (expr.cond == null || evalExpr(expr.cond, compEnv).isTruthy()) {
                        out[evalExpr(expr.key, compEnv)] = evalExpr(expr.value, compEnv)
                    }
                }
                PyValue.PyDict(out)
            }
            is PyExpr.Unary -> {
                val v = evalExpr(expr.operand, env)
                when (expr.op) {
                    "not" -> PyValue.ofBool(!v.isTruthy())
                    "-" -> when (v) {
                        is PyValue.PyInt -> PyValue.PyInt(-v.value)
                        is PyValue.PyBool -> PyValue.PyInt(if (v.value) -1L else 0L)
                        is PyValue.PyFloat -> PyValue.PyFloat(-v.value)
                        else -> throw PyException("TypeError", "bad operand type for unary -: '${v.typeName}'", expr.line)
                    }
                    "+" -> if (PyValue.isNumber(v)) v else throw PyException("TypeError", "bad operand type for unary +", expr.line)
                    "~" -> PyValue.PyInt(PyValue.asLong(v, expr.line).inv())
                    else -> v
                }
            }
            is PyExpr.Binary -> {
                if (expr.op == "and") {
                    val l = evalExpr(expr.left, env)
                    return if (!l.isTruthy()) l else evalExpr(expr.right, env)
                }
                if (expr.op == "or") {
                    val l = evalExpr(expr.left, env)
                    return if (l.isTruthy()) l else evalExpr(expr.right, env)
                }
                evalBinary(evalExpr(expr.left, env), expr.op, evalExpr(expr.right, env), expr.line)
            }
            is PyExpr.Compare -> {
                var left = evalExpr(expr.left, env)
                for (i in expr.ops.indices) {
                    val right = evalExpr(expr.rights[i], env)
                    if (!evalComparison(left, expr.ops[i], right, expr.line)) return PyValue.PyBool(false)
                    left = right
                }
                PyValue.PyBool(true)
            }
            is PyExpr.Ternary -> if (evalExpr(expr.cond, env).isTruthy()) evalExpr(expr.body, env) else evalExpr(expr.elseBody, env)
            is PyExpr.Lambda -> PyValue.PyLambda(expr.params, expr.body, env)
            is PyExpr.Attr -> getAttr(evalExpr(expr.target, env), expr.name, expr.line)
            is PyExpr.Subscript -> evalSubscript(evalExpr(expr.target, env), evalExpr(expr.index, env), expr.line)
            is PyExpr.Slice -> evalSlice(expr, env)
            is PyExpr.Call -> {
                val callee = evalExpr(expr.callee, env)
                val posArgs = expr.posArgs.map { evalExpr(it, env) }.toMutableList()
                expr.starArg?.let { posArgs.addAll(PyStdLib.toSequence(evalExpr(it, env), expr.line)) }
                val kwArgs = expr.kwArgs.associate { (k, v) -> k to evalExpr(v, env) }
                invoke(callee, posArgs, kwArgs, expr.line)
            }
        }
    }

    private fun evalBinary(l: PyValue, op: String, r: PyValue, line: Int): PyValue {
        // String/list repetition & concatenation
        if (op == "+" && l is PyValue.PyStr && r is PyValue.PyStr) return PyValue.PyStr(l.value + r.value)
        if (op == "+" && l is PyValue.PyList && r is PyValue.PyList) return PyValue.PyList((l.items + r.items).toMutableList())
        if (op == "+" && l is PyValue.PyTuple && r is PyValue.PyTuple) return PyValue.PyTuple(l.items + r.items)
        if (op == "*" && l is PyValue.PyStr && r is PyValue.PyInt) return PyValue.PyStr(l.value.repeat(r.value.toInt().coerceAtLeast(0)))
        if (op == "*" && l is PyValue.PyInt && r is PyValue.PyStr) return PyValue.PyStr(r.value.repeat(l.value.toInt().coerceAtLeast(0)))
        if (op == "*" && l is PyValue.PyList && r is PyValue.PyInt) {
            val out = mutableListOf<PyValue>()
            repeat(r.value.toInt().coerceAtLeast(0)) { out.addAll(l.items) }
            return PyValue.PyList(out)
        }
        if (op == "%" && l is PyValue.PyStr) {
            return PyValue.PyStr(l.value.replaceFirst("%s", r.toDisplayString()))
        }

        if (PyValue.isNumber(l) && PyValue.isNumber(r)) {
            val isFloat = l is PyValue.PyFloat || r is PyValue.PyFloat
            val ld = PyValue.asDouble(l, line)
            val rd = PyValue.asDouble(r, line)
            return when (op) {
                "+" -> if (isFloat) PyValue.PyFloat(ld + rd) else PyValue.PyInt(PyValue.asLong(l, line) + PyValue.asLong(r, line))
                "-" -> if (isFloat) PyValue.PyFloat(ld - rd) else PyValue.PyInt(PyValue.asLong(l, line) - PyValue.asLong(r, line))
                "*" -> if (isFloat) PyValue.PyFloat(ld * rd) else PyValue.PyInt(PyValue.asLong(l, line) * PyValue.asLong(r, line))
                "/" -> {
                    if (rd == 0.0) throw PyException("ZeroDivisionError", "division by zero", line)
                    PyValue.PyFloat(ld / rd)
                }
                "//" -> {
                    if (rd == 0.0) throw PyException("ZeroDivisionError", "integer division or modulo by zero", line)
                    if (isFloat) PyValue.PyFloat(floor(ld / rd)) else PyValue.PyInt(Math.floorDiv(PyValue.asLong(l, line), PyValue.asLong(r, line)))
                }
                "%" -> {
                    if (rd == 0.0) throw PyException("ZeroDivisionError", "integer modulo by zero", line)
                    if (isFloat) PyValue.PyFloat(((ld % rd) + rd) % rd) else PyValue.PyInt(Math.floorMod(PyValue.asLong(l, line), PyValue.asLong(r, line)))
                }
                "**" -> {
                    val res = ld.pow(rd)
                    if (!isFloat && rd >= 0 && res == floor(res) && abs(res) < 1e15) PyValue.PyInt(res.toLong())
                    else PyValue.PyFloat(res)
                }
                "&" -> PyValue.PyInt(PyValue.asLong(l, line) and PyValue.asLong(r, line))
                "|" -> PyValue.PyInt(PyValue.asLong(l, line) or PyValue.asLong(r, line))
                "^" -> PyValue.PyInt(PyValue.asLong(l, line) xor PyValue.asLong(r, line))
                "<<" -> PyValue.PyInt(PyValue.asLong(l, line) shl PyValue.asLong(r, line).toInt())
                ">>" -> PyValue.PyInt(PyValue.asLong(l, line) shr PyValue.asLong(r, line).toInt())
                else -> throw PyException("TypeError", "unsupported operator '$op'", line)
            }
        }
        throw PyException("TypeError", "unsupported operand type(s) for $op: '${l.typeName}' and '${r.typeName}'", line)
    }

    private fun evalComparison(l: PyValue, op: String, r: PyValue, line: Int): Boolean = when (op) {
        "==" -> l == r
        "!=" -> l != r
        "<" -> PyStdLib.comparePyValues(l, r, line) < 0
        "<=" -> PyStdLib.comparePyValues(l, r, line) <= 0
        ">" -> PyStdLib.comparePyValues(l, r, line) > 0
        ">=" -> PyStdLib.comparePyValues(l, r, line) >= 0
        "is" -> l === r || (l is PyValue.PyNone && r is PyValue.PyNone) || (l is PyValue.PyBool && r is PyValue.PyBool && l.value == r.value)
        "is not" -> !evalComparison(l, "is", r, line)
        "in" -> containsItem(r, l, line)
        "not in" -> !containsItem(r, l, line)
        else -> false
    }

    private fun containsItem(container: PyValue, item: PyValue, line: Int): Boolean = when (container) {
        is PyValue.PyStr -> container.value.contains(item.toDisplayString())
        is PyValue.PyList -> container.items.contains(item)
        is PyValue.PyTuple -> container.items.contains(item)
        is PyValue.PySet -> container.items.contains(item)
        is PyValue.PyDict -> container.entries.containsKey(item)
        is PyValue.PyRange -> PyValue.isNumber(item) && container.toLongList().contains(PyValue.asLong(item, line))
        else -> throw PyException("TypeError", "argument of type '${container.typeName}' is not iterable", line)
    }

    private fun getAttr(target: PyValue, name: String, line: Int): PyValue {
        if (target is PyValue.PyModule) {
            return target.members[name]
                ?: throw PyException("AttributeError", "module '${target.name}' has no attribute '$name'", line)
        }
        if (target is PyValue.PyInstance) {
            target.attrs[name]?.let { return it }
            target.pyClass.findMember(name)?.let { member ->
                return if (member is PyValue.PyFunction || member is PyValue.PyLambda) {
                    PyValue.PyBoundMethod(target, member)
                } else member
            }
            throw PyException("AttributeError", "'${target.pyClass.name}' object has no attribute '$name'", line)
        }
        if (target is PyValue.PyClass) {
            return target.findMember(name)
                ?: throw PyException("AttributeError", "type object '${target.name}' has no attribute '$name'", line)
        }
        PyStdLib.getBuiltinMethod(target, name, ::invoke, line)?.let { return it }
        throw PyException("AttributeError", "'${target.typeName}' object has no attribute '$name'", line)
    }

    private fun evalSubscript(target: PyValue, index: PyValue, line: Int): PyValue = when (target) {
        is PyValue.PyDict -> target.entries[index] ?: throw PyException("KeyError", index.toRepr(), line)
        is PyValue.PyList -> {
            var i = PyValue.asLong(index, line).toInt()
            if (i < 0) i += target.items.size
            if (i !in target.items.indices) throw PyException("IndexError", "list index out of range", line)
            target.items[i]
        }
        is PyValue.PyTuple -> {
            var i = PyValue.asLong(index, line).toInt()
            if (i < 0) i += target.items.size
            if (i !in target.items.indices) throw PyException("IndexError", "tuple index out of range", line)
            target.items[i]
        }
        is PyValue.PyStr -> {
            var i = PyValue.asLong(index, line).toInt()
            if (i < 0) i += target.value.length
            if (i !in target.value.indices) throw PyException("IndexError", "string index out of range", line)
            PyValue.PyStr(target.value[i].toString())
        }
        else -> throw PyException("TypeError", "'${target.typeName}' object is not subscriptable", line)
    }

    private fun evalSlice(expr: PyExpr.Slice, env: PyEnv): PyValue {
        val target = evalExpr(expr.target, env)
        val step = expr.step?.let { PyValue.asLong(evalExpr(it, env), expr.line).toInt() } ?: 1
        if (step == 0) throw PyException("ValueError", "slice step cannot be zero", expr.line)
        val seq = PyStdLib.toSequence(target, expr.line)
        val n = seq.size
        val start = expr.start?.let {
            val s = PyValue.asLong(evalExpr(it, env), expr.line).toInt()
            if (s < 0) (s + n).coerceAtLeast(0) else s.coerceAtMost(if (step < 0) n - 1 else n)
        } ?: if (step > 0) 0 else n - 1
        val stop = expr.stop?.let {
            val s = PyValue.asLong(evalExpr(it, env), expr.line).toInt()
            if (s < 0) (s + n).coerceAtLeast(-1) else s.coerceAtMost(n)
        } ?: if (step > 0) n else -1

        val sliced = mutableListOf<PyValue>()
        var i = start
        if (step > 0) {
            while (i < stop && i in seq.indices) { sliced.add(seq[i]); i += step }
        } else {
            while (i > stop && i in seq.indices) { sliced.add(seq[i]); i += step }
        }
        return when (target) {
            is PyValue.PyStr -> PyValue.PyStr(sliced.joinToString("") { it.toDisplayString() })
            is PyValue.PyTuple -> PyValue.PyTuple(sliced)
            else -> PyValue.PyList(sliced)
        }
    }

    private fun invoke(callee: PyValue, posArgs: List<PyValue>, kwArgs: Map<String, PyValue>, line: Int): PyValue {
        callDepth++
        if (callDepth > maxDepth) {
            callDepth--
            throw PyException("RecursionError", "maximum recursion depth exceeded ($maxDepth)", line)
        }
        try {
            return when (callee) {
                is PyValue.PyBuiltin -> callee.call(posArgs, kwArgs, line)
                is PyValue.PyBoundMethod -> invoke(callee.function, listOf(callee.receiver) + posArgs, kwArgs, line)
                is PyValue.PyFunction -> {
                    val fnEnv = PyEnv(callee.closure)
                    bindParams(callee.params, callee.varArgName, posArgs, kwArgs, fnEnv, callee.closure, line)
                    try {
                        execBlock(callee.body, fnEnv)
                        PyValue.PyNone
                    } catch (ret: PyReturnSignal) {
                        ret.value
                    }
                }
                is PyValue.PyLambda -> {
                    val fnEnv = PyEnv(callee.closure)
                    bindParams(callee.params, null, posArgs, kwArgs, fnEnv, callee.closure, line)
                    evalExpr(callee.body, fnEnv)
                }
                is PyValue.PyClass -> {
                    val inst = PyValue.PyInstance(callee)
                    callee.findMember("__init__")?.let { initFn ->
                        invoke(initFn, listOf(inst) + posArgs, kwArgs, line)
                    }
                    inst
                }
                else -> throw PyException("TypeError", "'${callee.typeName}' object is not callable", line)
            }
        } finally {
            callDepth--
        }
    }

    private fun bindParams(
        params: List<PyParam>,
        varArgName: String?,
        posArgs: List<PyValue>,
        kwArgs: Map<String, PyValue>,
        fnEnv: PyEnv,
        defaultEnv: PyEnv,
        line: Int,
    ) {
        params.forEachIndexed { idx, p ->
            val v = when {
                idx < posArgs.size -> posArgs[idx]
                kwArgs.containsKey(p.name) -> kwArgs[p.name]!!
                p.defaultExpr != null -> evalExpr(p.defaultExpr, defaultEnv)
                else -> throw PyException("TypeError", "missing required argument '${p.name}'", line)
            }
            fnEnv.set(p.name, v)
        }
        if (varArgName != null) {
            val extras = if (posArgs.size > params.size) posArgs.subList(params.size, posArgs.size) else emptyList()
            fnEnv.set(varArgName, PyValue.PyTuple(extras))
        }
    }

    private fun registerBuiltins() {
        fun add(name: String, fn: (List<PyValue>, Map<String, PyValue>, Int) -> PyValue) {
            globalEnv.vars[name] = PyValue.PyBuiltin(name, fn)
        }
        add("print") { args, kw, _ ->
            val sep = kw["sep"]?.toDisplayString() ?: " "
            val end = kw["end"]?.toDisplayString() ?: "\n"
            outputBuffer.append(args.joinToString(sep) { it.toDisplayString() }).append(end)
            PyValue.PyNone
        }
        add("input") { args, _, _ ->
            if (args.isNotEmpty()) outputBuffer.append(args[0].toDisplayString())
            val lineIn = if (stdinQueue.isNotEmpty()) stdinQueue.removeFirst() else ""
            outputBuffer.append(lineIn).append('\n')
            PyValue.PyStr(lineIn)
        }
        add("len") { a, _, l ->
            val s = when (val v = a[0]) {
                is PyValue.PyStr -> v.value.length
                is PyValue.PyList -> v.items.size
                is PyValue.PyTuple -> v.items.size
                is PyValue.PySet -> v.items.size
                is PyValue.PyDict -> v.entries.size
                is PyValue.PyRange -> v.length().toInt()
                else -> throw PyException("TypeError", "object of type '${v.typeName}' has no len()", l)
            }
            PyValue.PyInt(s.toLong())
        }
        add("range") { a, _, l ->
            when (a.size) {
                1 -> PyValue.PyRange(0, PyValue.asLong(a[0], l), 1)
                2 -> PyValue.PyRange(PyValue.asLong(a[0], l), PyValue.asLong(a[1], l), 1)
                3 -> {
                    val step = PyValue.asLong(a[2], l)
                    if (step == 0L) throw PyException("ValueError", "range() arg 3 must not be zero", l)
                    PyValue.PyRange(PyValue.asLong(a[0], l), PyValue.asLong(a[1], l), step)
                }
                else -> throw PyException("TypeError", "range() expects 1 to 3 arguments", l)
            }
        }
        add("int") { a, _, l ->
            if (a.isEmpty()) PyValue.PyInt(0)
            else when (val v = a[0]) {
                is PyValue.PyInt -> v
                is PyValue.PyFloat -> PyValue.PyInt(v.value.toLong())
                is PyValue.PyBool -> PyValue.PyInt(if (v.value) 1L else 0L)
                is PyValue.PyStr -> {
                    val base = if (a.size >= 2) PyValue.asLong(a[1], l).toInt() else 10
                    val parsed = v.value.trim().toLongOrNull(base)
                        ?: throw PyException("ValueError", "invalid literal for int(): '${v.value}'", l)
                    PyValue.PyInt(parsed)
                }
                else -> throw PyException("TypeError", "int() argument invalid", l)
            }
        }
        add("float") { a, _, l ->
            if (a.isEmpty()) PyValue.PyFloat(0.0)
            else when (val v = a[0]) {
                is PyValue.PyFloat -> v
                is PyValue.PyInt -> PyValue.PyFloat(v.value.toDouble())
                is PyValue.PyBool -> PyValue.PyFloat(if (v.value) 1.0 else 0.0)
                is PyValue.PyStr -> PyValue.PyFloat(
                    v.value.trim().toDoubleOrNull()
                        ?: throw PyException("ValueError", "could not convert string to float: '${v.value}'", l)
                )
                else -> throw PyException("TypeError", "float() argument invalid", l)
            }
        }
        add("str") { a, _, _ -> PyValue.PyStr(if (a.isEmpty()) "" else a[0].toDisplayString()) }
        add("bool") { a, _, _ -> PyValue.ofBool(a.isNotEmpty() && a[0].isTruthy()) }
        add("list") { a, _, l ->
            PyValue.PyList(if (a.isEmpty()) mutableListOf() else PyStdLib.toSequence(a[0], l).toMutableList())
        }
        add("tuple") { a, _, l ->
            PyValue.PyTuple(if (a.isEmpty()) emptyList() else PyStdLib.toSequence(a[0], l))
        }
        add("set") { a, _, l ->
            PyValue.PySet(if (a.isEmpty()) LinkedHashSet() else LinkedHashSet(PyStdLib.toSequence(a[0], l)))
        }
        add("dict") { a, kw, _ ->
            val map = LinkedHashMap<PyValue, PyValue>()
            if (a.isNotEmpty() && a[0] is PyValue.PyDict) map.putAll((a[0] as PyValue.PyDict).entries)
            kw.forEach { (k, v) -> map[PyValue.PyStr(k)] = v }
            PyValue.PyDict(map)
        }
        add("abs") { a, _, l ->
            when (val v = a[0]) {
                is PyValue.PyInt -> PyValue.PyInt(abs(v.value))
                is PyValue.PyFloat -> PyValue.PyFloat(abs(v.value))
                else -> PyValue.PyFloat(abs(PyValue.asDouble(v, l)))
            }
        }
        add("round") { a, _, l ->
            val d = PyValue.asDouble(a[0], l)
            if (a.size >= 2) {
                val n = PyValue.asLong(a[1], l).toInt()
                val f = 10.0.pow(n)
                PyValue.PyFloat(round(d * f) / f)
            } else {
                PyValue.PyInt(round(d).toLong())
            }
        }
        add("pow") { a, _, l ->
            val res = PyValue.asDouble(a[0], l).pow(PyValue.asDouble(a[1], l))
            if (a[0] is PyValue.PyInt && a[1] is PyValue.PyInt && PyValue.asLong(a[1], l) >= 0) PyValue.PyInt(res.toLong())
            else PyValue.PyFloat(res)
        }
        add("divmod") { a, _, l ->
            val x = PyValue.asLong(a[0], l); val y = PyValue.asLong(a[1], l)
            PyValue.PyTuple(listOf(PyValue.PyInt(Math.floorDiv(x, y)), PyValue.PyInt(Math.floorMod(x, y))))
        }
        add("min") { a, _, l ->
            val seq = if (a.size == 1) PyStdLib.toSequence(a[0], l) else a
            if (seq.isEmpty()) throw PyException("ValueError", "min() arg is an empty sequence", l)
            seq.reduce { acc, v -> if (PyStdLib.comparePyValues(v, acc, l) < 0) v else acc }
        }
        add("max") { a, _, l ->
            val seq = if (a.size == 1) PyStdLib.toSequence(a[0], l) else a
            if (seq.isEmpty()) throw PyException("ValueError", "max() arg is an empty sequence", l)
            seq.reduce { acc, v -> if (PyStdLib.comparePyValues(v, acc, l) > 0) v else acc }
        }
        add("sum") { a, _, l ->
            val seq = PyStdLib.toSequence(a[0], l)
            var isFloat = false
            var intSum = if (a.size >= 2) PyValue.asLong(a[1], l) else 0L
            var dblSum = intSum.toDouble()
            for (v in seq) {
                if (v is PyValue.PyFloat) { isFloat = true; dblSum += v.value }
                else { val n = PyValue.asLong(v, l); intSum += n; dblSum += n }
            }
            if (isFloat) PyValue.PyFloat(dblSum) else PyValue.PyInt(intSum)
        }
        add("sorted") { a, kw, l ->
            val seq = PyStdLib.toSequence(a[0], l)
            val rev = kw["reverse"]?.isTruthy() == true
            val keyFn = kw["key"]
            val s = seq.sortedWith { x, y ->
                val vx = if (keyFn != null) invoke(keyFn, listOf(x), emptyMap(), l) else x
                val vy = if (keyFn != null) invoke(keyFn, listOf(y), emptyMap(), l) else y
                PyStdLib.comparePyValues(vx, vy, l)
            }
            PyValue.PyList((if (rev) s.reversed() else s).toMutableList())
        }
        add("reversed") { a, _, l -> PyValue.PyList(PyStdLib.toSequence(a[0], l).reversed().toMutableList()) }
        add("enumerate") { a, _, l ->
            val start = if (a.size >= 2) PyValue.asLong(a[1], l) else 0L
            PyValue.PyList(PyStdLib.toSequence(a[0], l).mapIndexed { i, v -> PyValue.PyTuple(listOf(PyValue.PyInt(start + i), v)) }.toMutableList())
        }
        add("zip") { a, _, l ->
            val seqs = a.map { PyStdLib.toSequence(it, l) }
            val minLen = seqs.minOfOrNull { it.size } ?: 0
            PyValue.PyList((0 until minLen).map { i -> PyValue.PyTuple(seqs.map { it[i] }) }.toMutableList())
        }
        add("map") { a, _, l ->
            val fn = a[0]
            PyValue.PyList(PyStdLib.toSequence(a[1], l).map { invoke(fn, listOf(it), emptyMap(), l) }.toMutableList())
        }
        add("filter") { a, _, l ->
            val fn = a[0]
            PyValue.PyList(PyStdLib.toSequence(a[1], l).filter {
                if (fn is PyValue.PyNone) it.isTruthy() else invoke(fn, listOf(it), emptyMap(), l).isTruthy()
            }.toMutableList())
        }
        add("any") { a, _, l -> PyValue.ofBool(PyStdLib.toSequence(a[0], l).any { it.isTruthy() }) }
        add("all") { a, _, l -> PyValue.ofBool(PyStdLib.toSequence(a[0], l).all { it.isTruthy() }) }
        add("chr") { a, _, l -> PyValue.PyStr(PyValue.asLong(a[0], l).toInt().toChar().toString()) }
        add("ord") { a, _, _ -> PyValue.PyInt(a[0].toDisplayString()[0].code.toLong()) }
        add("bin") { a, _, l -> PyValue.PyStr("0b" + java.lang.Long.toBinaryString(PyValue.asLong(a[0], l))) }
        add("hex") { a, _, l -> PyValue.PyStr("0x" + java.lang.Long.toHexString(PyValue.asLong(a[0], l))) }
        add("oct") { a, _, l -> PyValue.PyStr("0o" + java.lang.Long.toOctalString(PyValue.asLong(a[0], l))) }
        add("repr") { a, _, _ -> PyValue.PyStr(a[0].toRepr()) }
        add("type") { a, _, _ -> PyValue.PyStr("<class '${a[0].typeName}'>") }
        add("isinstance") { a, _, _ ->
            val obj = a[0]
            val target = a[1]
            val match = when (target) {
                is PyValue.PyClass -> obj is PyValue.PyInstance && obj.pyClass == target
                else -> obj.typeName == target.toDisplayString()
            }
            PyValue.ofBool(match)
        }
        add("format") { a, _, _ -> PyValue.PyStr(formatPyValue(a[0], a.getOrNull(1)?.toDisplayString().orEmpty())) }
        add("dir") { a, _, _ ->
            if (a.isEmpty()) PyValue.PyList(globalEnv.vars.keys.sorted().map { PyValue.PyStr(it) }.toMutableList())
            else when (val v = a[0]) {
                is PyValue.PyModule -> PyValue.PyList(v.members.keys.sorted().map { PyValue.PyStr(it) }.toMutableList())
                is PyValue.PyInstance -> PyValue.PyList((v.attrs.keys + v.pyClass.methods.keys).distinct().sorted().map { PyValue.PyStr(it) }.toMutableList())
                else -> PyValue.PyList(mutableListOf())
            }
        }
        add("help") { _, _, _ ->
            outputBuffer.append("DevPy 3.12 — hỗ trợ def, class, lambda, list/dict/set comp, f-string, try/except, math, random, statistics, json, re, collections, time.\n")
            PyValue.PyNone
        }
    }
}
