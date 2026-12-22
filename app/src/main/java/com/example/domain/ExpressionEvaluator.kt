package com.example.domain

import java.math.BigDecimal
import java.math.MathContext
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

sealed class EvalResult {
    data class Success(val value: Double, val formatted: String) : EvalResult()
    data class Error(val message: String) : EvalResult()
}

object ExpressionEvaluator {

    fun evaluate(
        expression: String,
        isDegreeMode: Boolean = true,
        precision: Int = 10
    ): EvalResult {
        val cleaned = expression.trim()
        if (cleaned.isEmpty()) return EvalResult.Error("Empty")

        return try {
            val tokens = tokenize(cleaned)
            val parser = Parser(tokens, isDegreeMode)
            val raw = parser.parseExpression()
            if (!parser.isAtEnd()) {
                return EvalResult.Error("Syntax error")
            }
            if (raw.isNaN() || raw.isInfinite()) {
                return EvalResult.Error("Math error")
            }
            val snapped = if (abs(raw) < 1e-12) 0.0 else raw
            EvalResult.Success(snapped, formatNumber(snapped, precision))
        } catch (e: IllegalArgumentException) {
            EvalResult.Error(e.message ?: "Error")
        } catch (_: Exception) {
            EvalResult.Error("Error")
        }
    }

    fun formatNumber(value: Double, precision: Int = 10): String {
        if (value.isNaN() || value.isInfinite()) return "Error"
        val clean = if (abs(value) < 1e-12) 0.0 else value
        val absVal = abs(clean)
        val safePrecision = precision.coerceIn(2, 10)

        if (absVal != 0.0 && (absVal >= 1e12 || absVal < 1e-7)) {
            val sciFormat = DecimalFormat("0.######E0", DecimalFormatSymbols(Locale.US))
            return sciFormat.format(clean)
        }

        val bd = BigDecimal(clean, MathContext(12)).stripTrailingZeros()
        val symbols = DecimalFormatSymbols(Locale.US).apply {
            groupingSeparator = ','
            decimalSeparator = '.'
        }
        val pattern = "#,##0." + "#".repeat(safePrecision)
        val df = DecimalFormat(pattern, symbols)
        df.isGroupingUsed = true
        return df.format(bd)
    }

    private sealed class Token {
        data class Number(val value: Double) : Token()
        data class Func(val name: String) : Token()
        data class Operator(val symbol: Char) : Token()
        data object LParen : Token()
        data object RParen : Token()
        data object Factorial : Token()
        data object Percent : Token()
        data object Square : Token()
        data object Cube : Token()
    }

    private fun tokenize(input: String): List<Token> {
        val rawTokens = mutableListOf<Token>()
        var i = 0
        val n = input.length

        while (i < n) {
            val c = input[i]
            when {
                c.isWhitespace() || c == ',' -> i++
                c.isDigit() || c == '.' -> {
                    val sb = StringBuilder()
                    var dotCount = 0
                    while (i < n && (input[i].isDigit() || input[i] == '.')) {
                        if (input[i] == '.') {
                            dotCount++
                            if (dotCount > 1) throw IllegalArgumentException("Invalid number")
                        }
                        sb.append(input[i])
                        i++
                    }
                    val numStr = sb.toString()
                    val numVal = if (numStr == ".") 0.0 else numStr.toDouble()
                    rawTokens.add(Token.Number(numVal))
                }
                c == 'π' -> {
                    rawTokens.add(Token.Number(PI))
                    i++
                }
                c == 'e' && (i + 1 >= n || !input[i + 1].isLetter()) -> {
                    rawTokens.add(Token.Number(exp(1.0)))
                    i++
                }
                input.startsWith("sin⁻¹", i) -> {
                    rawTokens.add(Token.Func("asin"))
                    i += 5
                }
                input.startsWith("cos⁻¹", i) -> {
                    rawTokens.add(Token.Func("acos"))
                    i += 5
                }
                input.startsWith("tan⁻¹", i) -> {
                    rawTokens.add(Token.Func("atan"))
                    i += 5
                }
                input.startsWith("³√", i) -> {
                    rawTokens.add(Token.Func("cbrt"))
                    i += 2
                }
                c.isLetter() -> {
                    val sb = StringBuilder()
                    while (i < n && input[i].isLetter()) {
                        sb.append(input[i])
                        i++
                    }
                    val name = sb.toString().lowercase(Locale.US)
                    if (name in setOf("sin", "cos", "tan", "asin", "acos", "atan", "log", "ln", "sqrt", "cbrt", "abs")) {
                        rawTokens.add(Token.Func(name))
                    } else if (name == "pi") {
                        rawTokens.add(Token.Number(PI))
                    } else {
                        throw IllegalArgumentException("Unknown function")
                    }
                }
                c == '√' -> {
                    rawTokens.add(Token.Func("sqrt"))
                    i++
                }
                c == '²' -> {
                    rawTokens.add(Token.Square)
                    i++
                }
                c == '³' -> {
                    rawTokens.add(Token.Cube)
                    i++
                }
                c == '(' -> {
                    rawTokens.add(Token.LParen)
                    i++
                }
                c == ')' -> {
                    rawTokens.add(Token.RParen)
                    i++
                }
                c == '!' -> {
                    rawTokens.add(Token.Factorial)
                    i++
                }
                c == '%' -> {
                    rawTokens.add(Token.Percent)
                    i++
                }
                c == '+' || c == '-' || c == '−' || c == '*' || c == '×' || c == '/' || c == '÷' || c == '^' -> {
                    val normalized = when (c) {
                        '−' -> '-'
                        '×' -> '*'
                        '÷' -> '/'
                        else -> c
                    }
                    rawTokens.add(Token.Operator(normalized))
                    i++
                }
                else -> throw IllegalArgumentException("Invalid character")
            }
        }

        val result = mutableListOf<Token>()
        for (idx in rawTokens.indices) {
            val current = rawTokens[idx]
            if (idx > 0) {
                val prev = rawTokens[idx - 1]
                val prevProducesValue = prev is Token.Number ||
                    prev is Token.RParen ||
                    prev is Token.Factorial ||
                    prev is Token.Percent ||
                    prev is Token.Square ||
                    prev is Token.Cube
                val currentAcceptsImplicitMul = current is Token.Number ||
                    current is Token.Func ||
                    current is Token.LParen
                if (prevProducesValue && currentAcceptsImplicitMul) {
                    result.add(Token.Operator('*'))
                }
            }
            result.add(current)
        }
        return result
    }

    private class Parser(
        private val tokens: List<Token>,
        private val isDegreeMode: Boolean
    ) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= tokens.size
        private fun peek(): Token? = tokens.getOrNull(pos)
        private fun consume(): Token = tokens[pos++]

        fun parseExpression(): Double {
            var left = parseTerm()
            while (true) {
                val op = (peek() as? Token.Operator)?.symbol
                if (op == '+' || op == '-') {
                    consume()
                    val right = parseTerm()
                    left = if (op == '+') left + right else left - right
                } else {
                    break
                }
            }
            return left
        }

        private fun parseTerm(): Double {
            var left = parsePower()
            while (true) {
                val op = (peek() as? Token.Operator)?.symbol
                if (op == '*' || op == '/') {
                    consume()
                    val right = parsePower()
                    if (op == '/') {
                        if (abs(right) < 1e-15) throw IllegalArgumentException("Divide by 0")
                        left /= right
                    } else {
                        left *= right
                    }
                } else {
                    break
                }
            }
            return left
        }

        private fun parsePower(): Double {
            val base = parseUnary()
            val op = (peek() as? Token.Operator)?.symbol
            return if (op == '^') {
                consume()
                val exponent = parsePower()
                base.pow(exponent)
            } else {
                base
            }
        }

        private fun parseUnary(): Double {
            val op = (peek() as? Token.Operator)?.symbol
            return when (op) {
                '-' -> {
                    consume()
                    -parseUnary()
                }
                '+' -> {
                    consume()
                    parseUnary()
                }
                else -> parsePostfix()
            }
        }

        private fun parsePostfix(): Double {
            var value = parsePrimary()
            while (true) {
                when (peek()) {
                    is Token.Factorial -> {
                        consume()
                        value = factorial(value)
                    }
                    is Token.Percent -> {
                        consume()
                        value /= 100.0
                    }
                    is Token.Square -> {
                        consume()
                        value *= value
                    }
                    is Token.Cube -> {
                        consume()
                        value = value * value * value
                    }
                    else -> break
                }
            }
            return value
        }

        private fun parsePrimary(): Double {
            val token = peek() ?: throw IllegalArgumentException("Incomplete")
            return when (token) {
                is Token.Number -> {
                    consume()
                    token.value
                }
                is Token.LParen -> {
                    consume()
                    val value = parseExpression()
                    if (peek() is Token.RParen) consume()
                    value
                }
                is Token.Func -> {
                    consume()
                    val arg = if (peek() is Token.LParen) {
                        consume()
                        val inside = parseExpression()
                        if (peek() is Token.RParen) consume()
                        inside
                    } else {
                        parseUnary()
                    }
                    applyFunction(token.name, arg)
                }
                else -> throw IllegalArgumentException("Unexpected token")
            }
        }

        private fun applyFunction(name: String, arg: Double): Double {
            val angle = if (isDegreeMode) Math.toRadians(arg) else arg
            return when (name) {
                "sin" -> sin(angle)
                "cos" -> cos(angle)
                "tan" -> {
                    if (abs(cos(angle)) < 1e-12) throw IllegalArgumentException("Undefined")
                    tan(angle)
                }
                "asin" -> {
                    if (arg < -1.0 || arg > 1.0) throw IllegalArgumentException("Domain error")
                    val rad = asin(arg)
                    if (isDegreeMode) Math.toDegrees(rad) else rad
                }
                "acos" -> {
                    if (arg < -1.0 || arg > 1.0) throw IllegalArgumentException("Domain error")
                    val rad = acos(arg)
                    if (isDegreeMode) Math.toDegrees(rad) else rad
                }
                "atan" -> {
                    val rad = atan(arg)
                    if (isDegreeMode) Math.toDegrees(rad) else rad
                }
                "log" -> {
                    if (arg <= 0.0) throw IllegalArgumentException("Domain error")
                    log10(arg)
                }
                "ln" -> {
                    if (arg <= 0.0) throw IllegalArgumentException("Domain error")
                    ln(arg)
                }
                "sqrt" -> {
                    if (arg < 0.0) throw IllegalArgumentException("Domain error")
                    sqrt(arg)
                }
                "cbrt" -> cbrt(arg)
                "abs" -> abs(arg)
                else -> throw IllegalArgumentException("Unknown function")
            }
        }

        private fun factorial(x: Double): Double {
            val rounded = kotlin.math.round(x)
            if (x < 0 || abs(x - rounded) > 1e-9 || rounded > 170) {
                throw IllegalArgumentException("Invalid factorial")
            }
            var acc = 1.0
            for (k in 2..rounded.toInt()) {
                acc *= k
            }
            return acc
        }
    }
}
