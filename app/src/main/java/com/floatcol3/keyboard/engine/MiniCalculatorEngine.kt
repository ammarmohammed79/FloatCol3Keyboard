package com.floatcol3.keyboard.engine

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

/**
 * Pure-Kotlin recursive-descent arithmetic evaluator for the floating 3-column mini calculator.
 * Supports addition, subtraction, multiplication, division, percent, parentheses, unary signs, and decimals safely.
 */
object MiniCalculatorEngine {

    fun evaluate(rawExpression: String): String? {
        val expr = rawExpression
            .replace('×', '*')
            .replace('÷', '/')
            .replace('−', '-')
            .replace(" ", "")
        if (expr.isEmpty()) return null

        val parser = Parser(expr)
        val value = parser.parseExpression() ?: return null
        if (!parser.isAtEnd()) return null
        if (value.isNaN() || value.isInfinite()) return null

        return formatNumber(value)
    }

    private fun formatNumber(value: Double): String {
        val rounded = BigDecimal.valueOf(value)
            .setScale(8, RoundingMode.HALF_UP)
            .stripTrailingZeros()
        return if (rounded.compareTo(BigDecimal.ZERO) == 0) {
            "0"
        } else if (abs(value) < 1e12) {
            rounded.toPlainString()
        } else {
            rounded.toString()
        }
    }

    private class Parser(private val s: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= s.length

        fun parseExpression(): Double? {
            var left = parseTerm() ?: return null
            while (pos < s.length) {
                when (s[pos]) {
                    '+' -> {
                        pos++
                        val right = parseTerm() ?: return null
                        left += right
                    }
                    '-' -> {
                        pos++
                        val right = parseTerm() ?: return null
                        left -= right
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseTerm(): Double? {
            var left = parseUnary() ?: return null
            while (pos < s.length) {
                when (s[pos]) {
                    '*' -> {
                        pos++
                        val right = parseUnary() ?: return null
                        left *= right
                    }
                    '/' -> {
                        pos++
                        val right = parseUnary() ?: return null
                        if (right == 0.0) return null
                        left /= right
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseUnary(): Double? {
            if (pos < s.length && s[pos] == '+') {
                pos++
                return parseUnary()
            }
            if (pos < s.length && s[pos] == '-') {
                pos++
                val v = parseUnary() ?: return null
                return -v
            }
            return parsePostfix()
        }

        private fun parsePostfix(): Double? {
            var v = parsePrimary() ?: return null
            while (pos < s.length && s[pos] == '%') {
                pos++
                v /= 100.0
            }
            return v
        }

        private fun parsePrimary(): Double? {
            if (pos >= s.length) return null
            if (s[pos] == '(') {
                pos++
                val inner = parseExpression() ?: return null
                if (pos >= s.length || s[pos] != ')') return null
                pos++
                return inner
            }
            val start = pos
            var hasDot = false
            while (pos < s.length) {
                val c = s[pos]
                if (c.isDigit()) {
                    pos++
                } else if (c == '.' && !hasDot) {
                    hasDot = true
                    pos++
                } else {
                    break
                }
            }
            if (start == pos) return null
            return s.substring(start, pos).toDoubleOrNull()
        }
    }
}
