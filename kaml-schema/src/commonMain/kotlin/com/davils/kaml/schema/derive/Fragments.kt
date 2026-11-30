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

package com.davils.kaml.schema.derive

private const val HEX_DIGITS: String = "0123456789ABCDEF"
private const val NIBBLE: Int = 4
private const val LOW_NIBBLE: Int = 0x0F
private const val BYTE_MASK: Int = 0xFF
private const val ALLOWED: String = "-._~!$&'()*+,;=:@/?"
private const val ASCII_END: Int = 0x80

internal object Fragments {
    fun escaped(name: String): String {
        val tilde = name.replace(oldValue = "~", newValue = "~0")
        val token = tilde.replace(oldValue = "/", newValue = "~1")
        val encoded = StringBuilder()
        token.encodeToByteArray().forEach { byte -> encoded.append(encodedOf(byte.toInt() and BYTE_MASK)) }
        return encoded.toString()
    }

    private fun encodedOf(value: Int): String {
        val character = value.toChar()
        val isAllowed = value < ASCII_END && (character.isLetterOrDigit() || character in ALLOWED)
        if (isAllowed) return character.toString()
        return "%" + HEX_DIGITS[value shr NIBBLE] + HEX_DIGITS[value and LOW_NIBBLE]
    }
}
