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

package com.davils.kaml.schema.format

private const val BASE: Int = 36
private const val T_MIN: Int = 1
private const val T_MAX: Int = 26
private const val SKEW: Int = 38
private const val DAMP: Int = 700
private const val INITIAL_BIAS: Int = 72
private const val INITIAL_N: Int = 128
private const val LAST_CODE_POINT: Int = 0x10FFFF
private const val MAXIMUM_INPUT: Int = 256

internal object Punycode {
    private val digits: Map<Char, Int> = ('a'..'z').associateWith { it - 'a' } +
        ('A'..'Z').associateWith { it - 'A' } +
        ('0'..'9').associateWith { it - '0' + T_MAX }

    fun decoded(input: String): List<Int>? {
        val delimiter = input.lastIndexOf('-')
        val basic = input.substring(startIndex = 0, endIndex = delimiter.coerceAtLeast(0))
        val isBasic = basic.all { it.code < INITIAL_N } && input.length <= MAXIMUM_INPUT
        val state = DecodeState(basic.map { it.code }.toMutableList(), (delimiter + 1).coerceAtLeast(0))
        return decodedFrom(input, state).takeIf { isBasic }
    }

    private fun decodedFrom(input: String, state: DecodeState): List<Int>? {
        var isValid = true
        while (isValid && state.position < input.length) {
            val delta = deltaOf(input, state)
            isValid = delta != null && state.insert(delta)
        }
        return state.output.toList().takeIf { isValid }
    }

    private fun deltaOf(input: String, state: DecodeState): Int? {
        val start = state.index
        var weight = 1L
        var k = BASE
        var isDone = false
        var isValid = true
        while (isValid && !isDone) {
            val digit = input.getOrNull(state.position)?.let(digits::get)
            val value = digit ?: 0
            state.position++
            val index = state.index + value * weight
            val threshold = (k - state.bias).coerceIn(minimumValue = T_MIN, maximumValue = T_MAX)
            isValid = digit != null && index <= LAST_CODE_POINT.toLong() * BASE
            state.index = index.toInt().takeIf { isValid } ?: 0
            isDone = value < threshold
            weight *= BASE - threshold
            k += BASE
        }
        return (state.index - start).takeIf { isValid }
    }

    private fun adapted(delta: Int, points: Int, isFirst: Boolean): Int {
        var scaled = delta / (DAMP.takeIf { isFirst } ?: 2)
        scaled += scaled / points
        var k = 0
        while (scaled > (BASE - T_MIN) * T_MAX / 2) {
            scaled /= BASE - T_MIN
            k += BASE
        }
        return k + (BASE - T_MIN + 1) * scaled / (scaled + SKEW)
    }

    private class DecodeState(val output: MutableList<Int>, var position: Int) {
        var index: Int = 0
        var bias: Int = INITIAL_BIAS
        private var n: Int = INITIAL_N
        private var isFirst: Boolean = true

        fun insert(delta: Int): Boolean {
            bias = adapted(delta, output.size + 1, isFirst)
            isFirst = false
            n += index / (output.size + 1)
            index %= output.size + 1
            output.add(index, n)
            index++
            return n <= LAST_CODE_POINT
        }
    }
}
