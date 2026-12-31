package com.example

import com.example.engine.python.PythonInterpreter
import com.example.engine.python.PythonSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PythonInterpreterTest {

    @Test
    fun testBasicMathFStringsAndComprehensions() {
        val code = """
            name = "Dev"
            nums = [x * x for x in range(1, 6) if x != 3]
            print(f"Hi {name}: {nums}, sum={sum(nums)}")
            print(f"pi={3.14159:.2f}")
        """.trimIndent()
        val res = PythonInterpreter.run("test.py", code)
        assertTrue(res.outputLines.joinToString("\n"), res.success)
        assertEquals("Hi Dev: [1, 4, 16, 25], sum=46", res.outputLines[0])
        assertEquals("pi=3.14", res.outputLines[1])
    }

    @Test
    fun testRecursionAndDefaultParams() {
        val code = """
            def fib(n, memo={}):
                if n <= 1:
                    return n
                if n not in memo:
                    memo[n] = fib(n - 1, memo) + fib(n - 2, memo)
                return memo[n]

            print([fib(i) for i in range(10)])
        """.trimIndent()
        val res = PythonInterpreter.run("fib.py", code)
        assertTrue(res.outputLines.joinToString("\n"), res.success)
        assertEquals("[0, 1, 1, 2, 3, 5, 8, 13, 21, 34]", res.outputLines[0])
    }

    @Test
    fun testClassInheritanceAndMethods() {
        val code = """
            class Base:
                def __init__(self, name):
                    self.name = name
                def hi(self):
                    return f"Hello {self.name}"

            class Child(Base):
                def full(self):
                    return self.hi() + "!"

            c = Child("DevOS")
            print(c.full())
        """.trimIndent()
        val res = PythonInterpreter.run("oop.py", code)
        assertTrue(res.outputLines.joinToString("\n"), res.success)
        assertEquals("Hello DevOS!", res.outputLines[0])
    }

    @Test
    fun testTupleUnpackingAndStdlib() {
        val code = """
            import math, statistics, json
            a, b = 10, 20
            a, b = b, a
            print(a, b, math.gcd(48, 18), math.isqrt(26))
            print(statistics.mean([2, 4, 6]))
            print(json.dumps({"ok": True, "v": 1}))
        """.trimIndent()
        val res = PythonInterpreter.run("std.py", code)
        assertTrue(res.outputLines.joinToString("\n"), res.success)
        assertEquals("20 10 6 5", res.outputLines[0])
        assertEquals("4.0", res.outputLines[1])
        assertEquals("{\"ok\": true, \"v\": 1}", res.outputLines[2])
    }

    @Test
    fun testInputTryExceptAndTraceback() {
        val ioRes = PythonInterpreter.run(
            "io.py",
            "name = input('Name: ')\nage = int(input())\nprint(f'{name}:{age+1}')",
            stdinText = "Minh\n21",
        )
        assertTrue(ioRes.outputLines.joinToString("\n"), ioRes.success)
        assertTrue(ioRes.outputLines.any { it == "Minh:22" })

        val errRes = PythonInterpreter.run("err.py", "x = 1\ny = 10 / 0")
        assertFalse(errRes.success)
        assertEquals(2, errRes.errorLine)
        assertTrue(errRes.outputLines.any { it.contains("ZeroDivisionError") })

        val tryRes = PythonInterpreter.run(
            "try.py",
            """
                try:
                    z = 1 / 0
                except ZeroDivisionError as e:
                    print("caught")
            """.trimIndent(),
        )
        assertTrue(tryRes.success)
        assertEquals("caught", tryRes.outputLines[0])
    }

    @Test
    fun testReplSessionStateAndInlinePython() {
        val session = PythonSession()
        session.execute("<stdin>", "x = 42", echoLastExpr = true)
        val r2 = session.execute("<stdin>", "x * 2", echoLastExpr = true)
        assertTrue(r2.success)
        assertEquals("84", r2.lastExprValue)

        val primeCode = """
            import math
            def is_prime(n):
                if n < 2: return False
                for d in range(2, math.isqrt(n) + 1):
                    if n % d == 0: return False
                return True
            print([x for x in range(2, 20) if is_prime(x)])
        """.trimIndent()
        val primeRes = PythonInterpreter.run("primes.py", primeCode)
        assertTrue(primeRes.outputLines.joinToString("\n"), primeRes.success)
        assertEquals("[2, 3, 5, 7, 11, 13, 17, 19]", primeRes.outputLines[0])
    }
}
