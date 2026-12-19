package ir.holoonext.app.core.money

import ir.holoonext.app.core.jalali.JalaliDate
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Safe recursive-descent arithmetic evaluator for transaction entry keypad.
 * Supports +, -, *, /, parentheses, Persian/Arabic digits, and grouping commas.
 * Uses zero scripting engines or eval().
 */
object MathExpressionEvaluator {
    private const val MAX_EXPR_LENGTH = 128
    private const val MAX_DEPTH = 32

    fun normalize(raw: String): String {
        val latin = JalaliDate.normalizeDigitsToLatin(raw)
        val sb = StringBuilder(latin.length)
        for (ch in latin) {
            when (ch) {
                ',', '،', '٬', ' ', '\u200C' -> continue
                '×', 'x', 'X' -> sb.append('*')
                '÷' -> sb.append('/')
                '−', '–', '—' -> sb.append('-')
                '٫' -> sb.append('.')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun evaluate(raw: String): Long? {
        val expr = normalize(raw)
        if (expr.isBlank() || expr.length > MAX_EXPR_LENGTH) return null
        val parser = Parser(expr)
        val value = runCatching { parser.parseExpression() }.getOrNull() ?: return null
        if (!parser.isAtEnd()) return null
        return runCatching {
            value.setScale(0, RoundingMode.HALF_UP).longValueExact()
        }.getOrNull()
    }

    fun hasOperator(raw: String): Boolean {
        val n = normalize(raw)
        if (n.isEmpty()) return false
        return n.anyIndexed { idx, ch ->
            ch == '*' || ch == '/' || ch == '+' || ch == '(' || ch == ')' || (ch == '-' && idx > 0)
        }
    }

    fun appendOperator(current: String, operator: String): String {
        if (current.isEmpty()) {
            return if (operator == "−" || operator == "-") "−" else current
        }
        val last = current.last()
        return if (last in charArrayOf('+', '-', '−', '*', '×', '/', '÷')) {
            current.dropLast(1) + operator
        } else {
            current + operator
        }
    }

    private inline fun String.anyIndexed(predicate: (Int, Char) -> Boolean): Boolean {
        for (i in indices) {
            if (predicate(i, this[i])) return true
        }
        return false
    }

    private class Parser(private val s: String) {
        private var pos = 0
        private var depth = 0

        fun isAtEnd(): Boolean = pos >= s.length

        private fun peek(): Char? = if (pos < s.length) s[pos] else null

        fun parseExpression(): BigDecimal {
            var left = parseTerm()
            while (true) {
                when (peek()) {
                    '+' -> {
                        pos++
                        left = left.add(parseTerm())
                    }
                    '-' -> {
                        pos++
                        left = left.subtract(parseTerm())
                    }
                    else -> return left
                }
            }
        }

        private fun parseTerm(): BigDecimal {
            var left = parseFactor()
            while (true) {
                when (peek()) {
                    '*' -> {
                        pos++
                        left = left.multiply(parseFactor())
                    }
                    '/' -> {
                        pos++
                        val divisor = parseFactor()
                        require(divisor.compareTo(BigDecimal.ZERO) != 0) { "Division by zero" }
                        left = left.divide(divisor, 8, RoundingMode.HALF_UP)
                    }
                    else -> return left
                }
            }
        }

        private fun parseFactor(): BigDecimal {
            depth++
            if (depth > MAX_DEPTH) {
                depth--
                throw IllegalArgumentException("Expression too deep")
            }
            return try {
                val ch = peek() ?: error("Unexpected end of expression")
                when (ch) {
                    '+' -> {
                        pos++
                        parseFactor()
                    }
                    '-' -> {
                        pos++
                        parseFactor().negate()
                    }
                    '(' -> {
                        pos++
                        val inner = parseExpression()
                        require(peek() == ')') { "Missing closing parenthesis" }
                        pos++
                        inner
                    }
                    else -> parseNumber()
                }
            } finally {
                depth--
            }
        }

        private fun parseNumber(): BigDecimal {
            val start = pos
            var seenDot = false
            while (pos < s.length) {
                val c = s[pos]
                if (c in '0'..'9') {
                    pos++
                } else if (c == '.' && !seenDot) {
                    seenDot = true
                    pos++
                } else {
                    break
                }
            }
            require(pos > start) { "Expected number at $start" }
            val token = s.substring(start, pos)
            require(token != ".") { "Standalone decimal point" }
            return BigDecimal(token)
        }
    }
}
