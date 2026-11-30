/*
 * Copyright 2026 Davils
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.davils.kaml.schema.instance

private const val MAXIMUM_EXPONENT_DIGITS: Int = 15
private const val PLAIN_LOWEST: Long = -5L
private const val PLAIN_HIGHEST: Long = 21L
private const val ZERO: String = "0"
private const val MINUS: Char = '-'
private const val PLUS: Char = '+'

internal class Decimal private constructor(
    val isNegative: Boolean,
    val digits: String,
    val exponent: Long,
) : Comparable<Decimal> {
    private val facts: List<Any> get() = listOf(isNegative, digits, exponent)

    private val magnitude: Long get() = exponent + digits.length

    val isZero: Boolean get() = digits.isEmpty()

    val isInteger: Boolean get() = isZero || exponent >= 0L

    override fun compareTo(other: Decimal): Int {
        val bySign = signOf().compareTo(other.signOf())
        if (bySign != 0) return bySign
        val byMagnitude = compareMagnitudes(other)
        return byMagnitude.takeIf { !isNegative } ?: -byMagnitude
    }

    override fun equals(other: Any?): Boolean = other is Decimal && facts == other.facts

    override fun hashCode(): Int = facts.hashCode()

    override fun toString(): String {
        if (isZero) return ZERO
        val sign = "-".takeIf { isNegative }.orEmpty()
        val isPlain = magnitude in PLAIN_LOWEST..PLAIN_HIGHEST
        return sign + (plain().takeIf { isPlain } ?: scientific())
    }

    private fun signOf(): Int {
        if (isZero) return 0
        return (-1).takeIf { isNegative } ?: 1
    }

    private fun compareMagnitudes(other: Decimal): Int {
        val byMagnitude = magnitude.compareTo(other.magnitude)
        return byMagnitude.takeIf { it != 0 } ?: compareDigits(other.digits)
    }

    private fun compareDigits(otherDigits: String): Int {
        val common = minOf(a = digits.length, b = otherDigits.length)
        val prefix = digits.substring(startIndex = 0, endIndex = common)
        val otherPrefix = otherDigits.substring(startIndex = 0, endIndex = common)
        val byPrefix = prefix.compareTo(otherPrefix).coerceIn(minimumValue = -1, maximumValue = 1)
        return byPrefix.takeIf { it != 0 } ?: digits.length.compareTo(otherDigits.length)
    }

    private fun plain(): String {
        if (exponent >= 0L) return digits + ZERO.repeat(exponent.toInt())
        return fractional(point = digits.length + exponent.toInt())
    }

    private fun fractional(point: Int): String {
        if (point > 0) return digits.substring(startIndex = 0, endIndex = point) + "." + digits.substring(point)
        return "0." + ZERO.repeat(-point) + digits
    }

    private fun scientific(): String {
        val fraction = digits.substring(1)
        val point = ".".takeIf { fraction.isNotEmpty() }.orEmpty()
        return digits.first() + point + fraction + "e" + (magnitude - 1L)
    }

    companion object {
        val ZERO_VALUE: Decimal = Decimal(isNegative = false, digits = "", exponent = 0L)

        fun of(value: Long): Decimal = checkNotNull(parse(value.toString()))

        fun of(isNegative: Boolean, digits: String, exponent: Long): Decimal {
            val unpadded = digits.trimStart('0')
            val significant = unpadded.trimEnd('0')
            val shift = (unpadded.length - significant.length).toLong()
            val isZero = significant.isEmpty()
            return Decimal(
                isNegative = isNegative && !isZero,
                digits = significant,
                exponent = (exponent + shift).takeIf { !isZero } ?: 0L,
            )
        }

        fun parse(text: String): Decimal? = DecimalText(text).read()
    }

    private class DecimalText(private val text: String) {
        private var index = 0

        fun read(): Decimal? {
            val isNegative = accept(MINUS)
            if (!isNegative) accept(PLUS)
            val whole = digitRun()
            val fraction = fraction()
            val hasDigits = whole.isNotEmpty() || fraction.isNotEmpty()
            val exponent = exponent()?.takeIf { hasDigits && index == text.length } ?: return null
            return of(isNegative = isNegative, digits = whole + fraction, exponent = exponent - fraction.length)
        }

        private fun accept(character: Char): Boolean {
            val isFound = index < text.length && text[index] == character
            if (isFound) index++
            return isFound
        }

        private fun digitRun(): String {
            val start = index
            while (index < text.length && text[index] in '0'..'9') index++
            return text.substring(startIndex = start, endIndex = index)
        }

        private fun fraction(): String {
            if (!accept('.')) return ""
            return digitRun()
        }

        private fun exponent(): Long? {
            val hasExponent = accept('e') || accept('E')
            if (!hasExponent) return 0L
            val isNegative = accept(MINUS)
            if (!isNegative) accept(PLUS)
            val run = digitRun()
            val digits = run.trimStart('0').ifEmpty { ZERO }
            val readable = digits.takeIf { run.isNotEmpty() && digits.length <= MAXIMUM_EXPONENT_DIGITS }
            val magnitude = readable?.toLong()
            return magnitude?.let { value -> (-value).takeIf { isNegative } ?: value }
        }
    }
}
