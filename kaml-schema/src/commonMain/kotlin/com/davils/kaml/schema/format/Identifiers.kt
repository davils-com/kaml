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

private const val UUID_LENGTH: Int = 36
private val hyphens: Set<Int> = setOf(8, 13, 18, 23)

internal object Identifiers {
    fun isUuid(text: String): Boolean {
        val isLength = text.length == UUID_LENGTH
        return isLength && text.indices.all { index -> isUuidCharacter(text[index], index in hyphens) }
    }

    fun isJsonPointer(text: String): Boolean {
        val isRooted = text.isEmpty() || text.startsWith('/')
        return isRooted && isEscaped(text)
    }

    fun isRelativeJsonPointer(text: String): Boolean {
        val digits = text.takeWhile { character -> character in '0'..'9' }
        val rest = text.substring(digits.length)
        val isPrefix = digits.isNotEmpty() && (digits == "0" || !digits.startsWith('0'))
        return isPrefix && (rest == "#" || isJsonPointer(rest))
    }

    private fun isUuidCharacter(character: Char, isHyphen: Boolean): Boolean {
        val isHex = character in '0'..'9' || character in 'a'..'f' || character in 'A'..'F'
        val isHyphenValid = isHyphen && character == '-'
        val isHexValid = !isHyphen && isHex
        return isHyphenValid || isHexValid
    }

    private fun isEscaped(text: String): Boolean = text.indices.all { index ->
        text[index] != '~' || text.getOrNull(index + 1) == '0' || text.getOrNull(index + 1) == '1'
    }
}
