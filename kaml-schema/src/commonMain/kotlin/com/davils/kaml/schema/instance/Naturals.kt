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

private const val DECIMAL_RADIX: Int = 10
private const val TWO: Int = 2
private const val FIVE: Int = 5

internal object Naturals {
    fun costOfMultiple(dividend: Decimal, divisor: Decimal): Long {
        val width = divisor.digits.length.toLong() + 1L
        return (dividend.digits.length.toLong() + width) * width * DECIMAL_RADIX
    }

    fun isMultiple(dividend: Decimal, divisor: Decimal): Boolean {
        val shift = dividend.exponent - divisor.exponent
        if (dividend.isZero || divisor.isZero) return !divisor.isZero
        val reduced = withoutFactor(digits = withoutFactor(divisor.digits, TWO, shift), factor = FIVE, most = shift)
        return shift >= 0L && isDivisible(dividend = dividend.digits, divisor = reduced)
    }

    fun decimalOf(digits: String, radix: Int): String? {
        val result = ArrayList<Int>()
        var isValid = digits.isNotEmpty()
        digits.forEach { character ->
            val digit = character.digitToIntOrNull(radix)
            isValid = isValid && digit != null
            multiplyAdd(littleEndian = result, factor = radix, addend = digit ?: 0)
        }
        val joined = result.asReversed().joinToString("")
        val text = joined.trimStart('0').ifEmpty { "0" }
        return text.takeIf { isValid }
    }

    private fun multiplyAdd(littleEndian: MutableList<Int>, factor: Int, addend: Int) {
        var carry = addend
        for (index in littleEndian.indices) {
            val value = littleEndian[index] * factor + carry
            littleEndian[index] = value % DECIMAL_RADIX
            carry = value / DECIMAL_RADIX
        }
        while (carry > 0) {
            littleEndian.add(carry % DECIMAL_RADIX)
            carry /= DECIMAL_RADIX
        }
    }

    private fun withoutFactor(digits: String, factor: Int, most: Long): String {
        var current = digits
        var removed = 0L
        while (removed < most && isDivisibleBySmall(current, factor)) {
            current = dividedBySmall(current, factor)
            removed++
        }
        return current
    }

    private fun isDivisibleBySmall(digits: String, divisor: Int): Boolean =
        digits.fold(0) { remainder, character -> (remainder * DECIMAL_RADIX + (character - '0')) % divisor } == 0

    private fun dividedBySmall(digits: String, divisor: Int): String {
        var remainder = 0
        val quotient = StringBuilder()
        digits.forEach { character ->
            val value = remainder * DECIMAL_RADIX + (character - '0')
            quotient.append('0' + value / divisor)
            remainder = value % divisor
        }
        return quotient.toString().trimStart('0')
    }

    private fun isDivisible(dividend: String, divisor: String): Boolean {
        val width = divisor.length + 1
        val modulus = IntArray(width) { index -> divisor.getOrNull(index - 1)?.let { it - '0' } ?: 0 }
        val remainder = IntArray(width)
        dividend.forEach { character ->
            remainder.copyInto(remainder, destinationOffset = 0, startIndex = 1)
            remainder[width - 1] = character - '0'
            while (compare(left = remainder, right = modulus) >= 0) subtract(minuend = remainder, subtrahend = modulus)
        }
        return remainder.all { digit -> digit == 0 }
    }

    private fun compare(left: IntArray, right: IntArray): Int {
        val index = left.indices.firstOrNull { position -> left[position] != right[position] } ?: return 0
        return left[index].compareTo(right[index])
    }

    private fun subtract(minuend: IntArray, subtrahend: IntArray) {
        var borrow = 0
        for (index in minuend.indices.reversed()) {
            val value = minuend[index] - subtrahend[index] - borrow
            borrow = 1.takeIf { value < 0 } ?: 0
            minuend[index] = value + DECIMAL_RADIX * borrow
        }
    }
}
