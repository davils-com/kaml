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

package com.davils.kaml.document.path.regexp

private const val HEX_RADIX: Int = 16
private const val CONTROL_MODULUS: Int = 32
private const val BACKSPACE: Int = 0x0008
private const val HEX_PAIR: Int = 2
private const val HEX_QUAD: Int = 4
private const val SURROGATE_SHIFT: Int = 10
private const val SUPPLEMENTARY_START: Int = 0x10000
private const val FIRST_HIGH_SURROGATE: Int = 0xD800
private const val LAST_HIGH_SURROGATE: Int = 0xDBFF
private const val FIRST_LOW_SURROGATE: Int = 0xDC00
private const val LAST_LOW_SURROGATE: Int = 0xDFFF
private const val LAST_CODE_POINT: Int = 0x10FFFF
private const val MISSING: Int = -1
private const val ESCAPED_QUAD: Int = 6

internal class EcmaEscapes(private val cursor: RegexpCursor) {
    private val atomHandlers: Map<Int, () -> CharSet> = mapOf(
        'p'.code to { property(isNegated = false) },
        'P'.code to { property(isNegated = true) },
        'k'.code to ::namedReference,
    )

    private val classHandlers: Map<Int, () -> CharSet> = mapOf(
        'p'.code to { property(isNegated = false) },
        'P'.code to { property(isNegated = true) },
        'b'.code to { CharSet.Single(BACKSPACE) },
        '-'.code to { CharSet.Single('-'.code) },
    )

    private val characterHandlers: Map<Int, () -> CharSet> = mapOf(
        '0'.code to ::nul,
        'c'.code to ::control,
        'x'.code to { CharSet.Single(hex(HEX_PAIR)) },
        'u'.code to ::unicode,
    )

    fun atomEscape(): CharSet {
        cursor.require(!cursor.isAtEnd)
        val codePoint = cursor.next()
        if (codePoint in '1'.code..'9'.code) return backReference()
        val set = EcmaCharSets.classes[codePoint] ?: atomHandlers[codePoint]?.invoke()
        return set ?: character(codePoint)
    }

    fun classEscape(): CharSet {
        cursor.require(!cursor.isAtEnd)
        val codePoint = cursor.next()
        val set = EcmaCharSets.classes[codePoint] ?: classHandlers[codePoint]?.invoke()
        return set ?: character(codePoint)
    }

    private fun character(codePoint: Int): CharSet {
        val control = EcmaCharSets.controls[codePoint]?.let(CharSet::Single)
        val handled = control ?: characterHandlers[codePoint]?.invoke()
        if (handled != null) return handled
        cursor.require(codePoint in EcmaCharSets.syntaxCharacters)
        return CharSet.Single(codePoint)
    }

    private fun nul(): CharSet {
        cursor.require(cursor.peek() !in '0'.code..'9'.code)
        return CharSet.Single(0)
    }

    private fun control(): CharSet {
        val letter = cursor.next()
        val isLetter = letter in 'a'.code..'z'.code || letter in 'A'.code..'Z'.code
        cursor.require(isLetter)
        return CharSet.Single(letter % CONTROL_MODULUS)
    }

    private fun unicode(): CharSet {
        if (cursor.accept('{')) return braced()
        return quad()
    }

    private fun quad(): CharSet {
        val first = hex(HEX_QUAD)
        val isHigh = first in FIRST_HIGH_SURROGATE..LAST_HIGH_SURROGATE
        val low = lowSurrogateAhead().takeIf { isHigh } ?: return CharSet.Single(first)
        repeat(ESCAPED_QUAD) { cursor.next() }
        return CharSet.Single(SUPPLEMENTARY_START + (first - FIRST_HIGH_SURROGATE shl SURROGATE_SHIFT) + low)
    }

    private fun lowSurrogateAhead(): Int? {
        val isEscape = cursor.peek() == '\\'.code && cursor.peek(1) == 'u'.code
        val digits = (0 until HEX_QUAD).map { offset -> digitOf(cursor.peek(offset + 2)) }
        val value = digits.fold(0) { sum, digit -> sum * HEX_RADIX + digit }
        val isLow = isEscape && MISSING !in digits && value in FIRST_LOW_SURROGATE..LAST_LOW_SURROGATE
        return (value - FIRST_LOW_SURROGATE).takeIf { isLow }
    }

    private fun braced(): CharSet {
        var value = 0
        var digits = 0
        while (cursor.isValid && !cursor.isAtEnd && cursor.peek() != '}'.code) {
            val digit = digitOf(cursor.next())
            cursor.require(digit != MISSING)
            value = minOf(a = value * HEX_RADIX + digit, b = LAST_CODE_POINT + 1)
            digits++
        }
        cursor.expect('}')
        cursor.require(digits > 0 && value <= LAST_CODE_POINT)
        return CharSet.Single(value)
    }

    private fun hex(count: Int): Int {
        var value = 0
        repeat(count) {
            val digit = digitOf(cursor.next())
            cursor.require(digit != MISSING)
            value = value * HEX_RADIX + digit
        }
        return value
    }

    private fun digitOf(codePoint: Int): Int {
        val isDecimal = codePoint in '0'.code..'9'.code
        val isLower = codePoint in 'a'.code..'f'.code
        val isUpper = codePoint in 'A'.code..'F'.code
        val decimal = (codePoint - '0'.code).takeIf { isDecimal }
        val letter = (codePoint - 'a'.code + DECIMAL_BASE).takeIf { isLower }
            ?: (codePoint - 'A'.code + DECIMAL_BASE).takeIf { isUpper }
        return decimal ?: letter ?: MISSING
    }

    private fun property(isNegated: Boolean): CharSet {
        cursor.expect('{')
        val name = buildString {
            while (!cursor.isAtEnd && cursor.peek() != '}'.code) append(asciiOf(cursor.next()))
        }
        cursor.expect('}')
        val set = EcmaCharSets.property(name)
        if (set == null) unknownProperty(name)
        val found = set ?: EcmaCharSets.NOTHING
        return CharSet.Union(listOf(found), isNegated).takeIf { isNegated } ?: found
    }

    private fun unknownProperty(name: String) {
        cursor.require(EcmaCharSets.isPropertyName(name))
        cursor.unsupported()
    }

    private fun backReference(): CharSet {
        while (cursor.peek() in '0'.code..'9'.code) cursor.next()
        cursor.unsupported()
        return EcmaCharSets.NOTHING
    }

    private fun namedReference(): CharSet {
        cursor.expect('<')
        var length = 0
        while (!cursor.isAtEnd && cursor.peek() != '>'.code) {
            cursor.next()
            length++
        }
        cursor.expect('>')
        cursor.require(length > 0)
        cursor.unsupported()
        return EcmaCharSets.NOTHING
    }

    private fun asciiOf(codePoint: Int): Char {
        val isAscii = codePoint < ASCII_END
        cursor.require(isAscii)
        return Char(codePoint.takeIf { isAscii } ?: 0)
    }

    private companion object {
        const val DECIMAL_BASE: Int = 10
        const val ASCII_END: Int = 0x80
    }
}
