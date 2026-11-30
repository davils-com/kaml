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

internal object Durations {
    private val dateUnits: List<Char> = listOf('Y', 'M', 'D')
    private val timeUnits: List<Char> = listOf('H', 'M', 'S')

    fun isValid(text: String): Boolean {
        if (!text.startsWith('P')) return false
        val body = text.substring(1)
        val isWeek = body.length > 1 &&
            body.endsWith(
                'W',
            ) &&
            body.dropLast(1).all { character -> character.isDecimalDigit() }
        return isWeek || isDateAndTime(body)
    }

    private fun isDateAndTime(body: String): Boolean {
        val separator = body.indexOf('T')
        val date = body.substring(startIndex = 0, endIndex = separator.takeIf { it >= 0 } ?: body.length)
        val time = body.substring(separator + 1).takeIf { separator >= 0 }
        val isDateValid = isChain(date, dateUnits)
        val isTimeValid = time?.let { found -> found.isNotEmpty() && isChain(found, timeUnits) } != false
        return isDateValid && isTimeValid && (date.isNotEmpty() || time != null)
    }

    private fun isChain(text: String, units: List<Char>): Boolean {
        val found = unitsOf(text) ?: return false
        val start = found.firstOrNull()?.let(units::indexOf) ?: 0
        return start >= 0 && found == units.drop(start).take(found.size)
    }

    private fun unitsOf(text: String): List<Char>? {
        val units = ArrayList<Char>()
        var digits = 0
        var isValid = true
        text.forEach { character ->
            val isDigit = character.isDecimalDigit()
            isValid = isValid && (isDigit || digits > 0)
            if (!isDigit) units.add(character)
            digits = (digits + 1).takeIf { isDigit } ?: 0
        }
        return units.takeIf { isValid && digits == 0 }
    }

    private fun Char.isDecimalDigit(): Boolean = this in '0'..'9'
}
