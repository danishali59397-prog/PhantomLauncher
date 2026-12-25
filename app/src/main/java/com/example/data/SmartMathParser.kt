package com.example.data

import java.text.DecimalFormat

/**
 * Tiny, zero-dependency offline math calculator (+, -, *, /, %, parentheses)
 * and smart app initials/prefix matcher for the isolated Quick Search Bar.
 */
object SmartMathParser {

    private val MATH_CHARS = Regex("^[0-9+\\-*/%.()\\s]+$")
    private val HAS_OPERATOR = Regex("[+\\-*/%]")
    private val FORMATTER = DecimalFormat("0.######")

    fun tryEvaluate(rawInput: String): String? {
        val expr = rawInput.trim()
        if (expr.length < 3) return null
        if (!MATH_CHARS.matches(expr) || !HAS_OPERATOR.containsMatchIn(expr)) return null
        // Ignore lone negative numbers like "-5"
        if (expr.startsWith("-") && !HAS_OPERATOR.containsMatchIn(expr.drop(1))) return null

        val value = runCatching { Parser(expr).parse() }.getOrNull() ?: return null
        if (value.isNaN() || value.isInfinite()) return null
        return FORMATTER.format(value)
    }

    /**
     * Smart app matcher: exact substring OR prefix OR word initials (e.g. "wa" -> "WhatsApp", "yt" -> "YouTube").
     */
    fun matchesAppQuery(displayLabel: String, query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        val lower = displayLabel.lowercase()
        if (lower.contains(q)) return true
        // Build word initials
        val words = lower.split(' ', '-', '_', '.')
            .filter { it.isNotEmpty() }
        if (words.size >= 2) {
            val initials = buildString { words.forEach { append(it[0]) } }
            if (initials.startsWith(q)) return true
        }
        // Check camel/consonant prefix shortcut like "wa" -> "WhatsApp"
        if (q.length in 2..4 && lower[0] == q[0]) {
            var qIdx = 1
            for (i in 1 until lower.length) {
                if (qIdx == q.length) return true
                if (lower[i] == q[qIdx]) qIdx++
            }
            if (qIdx == q.length) return true
        }
        return false
    }

    private class Parser(private val src: String) {
        private var pos = 0

        fun parse(): Double {
            val result = parseExpression()
            skipSpaces()
            if (pos < src.length) error("Unexpected character")
            return result
        }

        private fun parseExpression(): Double {
            var value = parseTerm()
            while (true) {
                skipSpaces()
                value = when {
                    consume('+') -> value + parseTerm()
                    consume('-') -> value - parseTerm()
                    else -> return value
                }
            }
        }

        private fun parseTerm(): Double {
            var value = parseFactor()
            while (true) {
                skipSpaces()
                value = when {
                    consume('*') -> value * parseFactor()
                    consume('/') -> {
                        val denom = parseFactor()
                        if (denom == 0.0) error("Divide by zero")
                        value / denom
                    }
                    consume('%') -> {
                        // Treat trailing '%' like percentage if not followed by digit/paren
                        skipSpaces()
                        val nextCh = src.getOrNull(pos)
                        if (nextCh != null && (nextCh.isDigit() || nextCh == '(' || nextCh == '.')) {
                            value % parseFactor()
                        } else {
                            value / 100.0
                        }
                    }
                    else -> return value
                }
            }
        }

        private fun parseFactor(): Double {
            skipSpaces()
            if (consume('+')) return parseFactor()
            if (consume('-')) return -parseFactor()
            if (consume('(')) {
                val inner = parseExpression()
                skipSpaces()
                if (!consume(')')) error("Missing closing parenthesis")
                return inner
            }
            val start = pos
            while (pos < src.length && (src[pos].isDigit() || src[pos] == '.')) pos++
            if (start == pos) error("Expected number")
            return src.substring(start, pos).toDouble()
        }

        private fun skipSpaces() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        private fun consume(expected: Char): Boolean {
            if (pos < src.length && src[pos] == expected) {
                pos++
                return true
            }
            return false
        }
    }
}
