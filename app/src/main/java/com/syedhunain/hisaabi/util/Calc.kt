package com.syedhunain.hisaabi.util

import kotlin.math.roundToLong

/**
 * Tiny calculator for amount fields: "500+250×2" -> 1000.
 * Only whole numbers and + − × ÷ (× and ÷ first). The result is rounded to whole rupees.
 */
object Calc {
    const val PLUS = '+'
    const val MINUS = '-'
    const val TIMES = '×'
    const val DIVIDE = '÷'
    private val OPS = setOf(PLUS, MINUS, TIMES, DIVIDE)
    private const val MAX = 99_999_999_999.0
    private const val MAX_LEN = 30

    fun isOp(c: Char) = c in OPS

    fun hasOp(text: String) = text.any { it in OPS }

    /** Cleans what the user typed: maps * x / to × ÷, no leading operator, never two in a row. */
    fun clean(input: String): String {
        val sb = StringBuilder()
        for (raw in input) {
            val c = when (raw) {
                '*', 'x', 'X' -> TIMES
                '/' -> DIVIDE
                '−' -> MINUS
                else -> raw
            }
            when {
                c.isDigit() -> {
                    // No leading zeros inside a number ("007" -> "7").
                    val start = sb.indexOfLast { it in OPS } + 1
                    if (c == '0' && sb.length == start) continue
                    sb.append(c)
                }
                c in OPS -> {
                    if (sb.isEmpty()) continue
                    if (sb.last() in OPS) sb.setCharAt(sb.lastIndex, c) else sb.append(c)
                }
            }
        }
        return sb.toString().take(MAX_LEN)
    }

    /** Adds one key (digit or operator) to the expression. */
    fun press(text: String, key: Char): String = clean(text + key)

    /** Value of the expression, or null if it is empty, broken (÷ 0) or negative. */
    fun eval(text: String): Long? {
        val e = text.trimEnd { it in OPS }
        if (e.isEmpty()) return null
        val nums = mutableListOf<Double>()
        val ops = mutableListOf<Char>()
        val num = StringBuilder()
        for (c in e) {
            when {
                c.isDigit() -> num.append(c)
                c in OPS -> {
                    if (num.isEmpty()) return null
                    nums += num.toString().toDouble(); num.clear(); ops += c
                }
                else -> return null
            }
        }
        if (num.isEmpty()) return null
        nums += num.toString().toDouble()

        // × and ÷ first.
        val terms = mutableListOf(nums[0])
        val addOps = mutableListOf<Char>()
        for (i in ops.indices) {
            val b = nums[i + 1]
            when (ops[i]) {
                TIMES -> terms[terms.lastIndex] = terms.last() * b
                DIVIDE -> {
                    if (b == 0.0) return null
                    terms[terms.lastIndex] = terms.last() / b
                }
                else -> {
                    addOps += ops[i]; terms += b
                }
            }
        }
        var r = terms[0]
        for (i in addOps.indices) r = if (addOps[i] == PLUS) r + terms[i + 1] else r - terms[i + 1]
        if (r.isNaN() || r < 0 || r > MAX) return null
        return r.roundToLong()
    }
}
