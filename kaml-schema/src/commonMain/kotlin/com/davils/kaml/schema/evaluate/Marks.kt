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

package com.davils.kaml.schema.evaluate

private const val WORD_BITS: Int = 64
private const val WORD_SHIFT: Int = 6

internal class Marks private constructor(private val words: LongArray) {
    val isEmpty: Boolean get() = words.all { word -> word == 0L }

    operator fun contains(index: Int): Boolean {
        val word = wordAt(words, index ushr WORD_SHIFT)
        return word and (1L shl (index and WORD_BITS - 1)) != 0L
    }

    operator fun plus(other: Marks): Marks {
        if (other.isEmpty) return this
        val size = maxOf(a = words.size, b = other.words.size)
        return Marks(LongArray(size) { index -> wordAt(words, index) or wordAt(other.words, index) })
    }

    private fun wordAt(array: LongArray, index: Int): Long {
        if (index >= array.size) return 0L
        return array[index]
    }

    companion object {
        val NONE: Marks = Marks(LongArray(0))

        fun of(indices: Iterable<Int>, size: Int): Marks {
            val words = LongArray(size + WORD_BITS - 1 ushr WORD_SHIFT)
            indices.forEach { index ->
                val position = index ushr WORD_SHIFT
                words[position] = words[position] or (1L shl (index and WORD_BITS - 1))
            }
            return Marks(words)
        }

        fun all(size: Int): Marks = of(0 until size, size)
    }
}
