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

private const val MAXIMUM_LENGTH: Int = 253
private const val MAXIMUM_LABEL: Int = 63
private const val PREFIX: String = "xn--"
private const val HYPHENS_START: Int = 2
private const val HYPHENS_END: Int = 4

internal object Hostnames {
    fun isValid(text: String): Boolean {
        val labels = text.split('.')
        val isShaped = text.isNotEmpty() && text.length <= MAXIMUM_LENGTH && labels.all(::isLabelShaped)
        return isShaped && labels.all(::isLabelValid)
    }

    private fun isLabelShaped(label: String): Boolean {
        val isLength = label.length in 1..MAXIMUM_LABEL
        val isAlphabet = label.all { character -> character.isLetterOrDigitAscii() || character == '-' }
        return isLength && isAlphabet && !label.startsWith('-') && !label.endsWith('-')
    }

    private fun isLabelValid(label: String): Boolean {
        val isHyphenated = label.length >= HYPHENS_END &&
            label.substring(
                startIndex = HYPHENS_START,
                endIndex = HYPHENS_END,
            ) == "--"
        if (!isHyphenated) return true
        val encoded = label.takeIf { candidate -> candidate.startsWith(PREFIX, ignoreCase = true) }
        val decoded = encoded?.let { candidate -> Punycode.decoded(candidate.substring(PREFIX.length)) }
        return decoded?.let(IdnaRules::isValid) == true
    }

    private fun Char.isLetterOrDigitAscii(): Boolean = this in 'a'..'z' || this in 'A'..'Z' || this in '0'..'9'
}
