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
private const val NAME_LENGTH: Int = 2
private const val UNASSIGNED: String = "Cn"
private const val LAST_CODE_POINT: Int = 0x10FFFF

internal class CategoryRuns(encoded: String) {
    private val starts: IntArray
    private val names: Array<String>

    init {
        val entries = encoded.split(' ')
        starts = IntArray(entries.size) { index -> entries[index].dropLast(NAME_LENGTH).toInt(HEX_RADIX) }
        names = Array(entries.size) { index -> entries[index].takeLast(NAME_LENGTH) }
    }

    fun categoryOf(codePoint: Int): String {
        val isCodePoint = codePoint in 0..LAST_CODE_POINT
        if (!isCodePoint) return UNASSIGNED
        var low = 0
        var high = starts.lastIndex
        while (low < high) {
            val middle = low + high + 1 ushr 1
            val isAtOrAfter = codePoint >= starts[middle]
            if (isAtOrAfter) low = middle
            if (!isAtOrAfter) high = middle - 1
        }
        return names[low]
    }
}
