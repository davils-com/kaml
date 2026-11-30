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

@file:OptIn(DavilsInternal::class)

package com.davils.kaml.schema.index

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.uri.UriReference

private const val HEX_RADIX: Int = 16
private const val ESCAPE_LENGTH: Int = 3
private const val HEX_DIGITS: String = "0123456789abcdefABCDEF"

internal object Uris {
    fun resolve(base: String, reference: String): String? {
        val parsedBase = UriReference.parseOrNull(base)
        val parsedReference = UriReference.parseOrNull(reference)
        val resolved = parsedReference?.let { found -> parsedBase?.resolve(found) }
        return resolved?.run { normalize().toString() }
    }

    fun isAbsolute(uri: String): Boolean = UriReference.parseOrNull(uri)?.isAbsolute == true

    fun withoutFragment(uri: String): String = uri.substringBefore('#')

    fun fragmentOf(uri: String): String? = uri.substringAfter(delimiter = '#', missingDelimiterValue = "").takeIf {
        '#' in uri
    }

    fun decoded(text: String): String? {
        val bytes = ArrayList<Byte>()
        var index = 0
        var isValid = true
        while (isValid && index < text.length) {
            val escaped = escapeAt(text, index)
            isValid = text[index] != '%' || escaped != null
            if (escaped != null) bytes.add(escaped)
            if (escaped == null) bytes.addAll(encoded(text[index]))
            index += ESCAPE_LENGTH.takeIf { escaped != null } ?: 1
        }
        val decoded = bytes.toByteArray().decodedOrNull()
        return decoded.takeIf { isValid }
    }

    private fun encoded(character: Char): List<Byte> {
        val bytes = character.toString().encodeToByteArray()
        return bytes.asList()
    }

    private fun escapeAt(text: String, index: Int): Byte? {
        val isEscape = text[index] == '%' && index + ESCAPE_LENGTH <= text.length
        val digits = text.substring(
            startIndex = index + 1,
            endIndex = (index + ESCAPE_LENGTH).coerceAtMost(text.length),
        )
        val value = digits.toIntOrNull(HEX_RADIX)?.takeIf { isEscape && digits.all(::isHexDigit) }
        return value?.toByte()
    }

    private fun isHexDigit(character: Char): Boolean = character in HEX_DIGITS

    private fun ByteArray.decodedOrNull(): String? = try {
        decodeToString(throwOnInvalidSequence = true)
    } catch (expected: CharacterCodingException) {
        null
    }
}
