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

private const val FEBRUARY: Int = 2
private const val LEAP_CYCLE: Int = 4
private const val CENTURY: Int = 100
private const val GREGORIAN_CYCLE: Int = 400
private const val MINUTES_PER_HOUR: Int = 60
private const val MINUTES_PER_DAY: Int = 1440
private const val LAST_MINUTE: Int = 1439
private const val LEAP_SECOND: Int = 60
private const val LAST_HOUR: Int = 23
private const val LAST_MINUTE_OF_HOUR: Int = 59
private const val YEAR_DIGITS: Int = 4
private const val DATE_LENGTH: Int = 10
private const val CLOCK_LENGTH: Int = 8
private const val OFFSET_LENGTH: Int = 6
private const val MONTH_START: Int = 5
private const val DAY_START: Int = 8
private const val MINUTE_START: Int = 3
private const val SECOND_START: Int = 6
private const val PAIR: Int = 2
private const val DATE_PARTS: Int = 3
private const val CLOCK_PARTS: Int = 3

internal object DateTimes {
    private val days: List<Int> = listOf(31, 29, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)

    fun isDateTime(text: String): Boolean {
        val separator = text.getOrNull(DATE_LENGTH)
        val isSeparated = separator == 'T' || separator == 't'
        val date = text.take(DATE_LENGTH)
        return isSeparated && isDate(date) && isTime(text.substring(minOf(a = DATE_LENGTH + 1, b = text.length)))
    }

    fun isDate(text: String): Boolean {
        val isShaped = text.length == DATE_LENGTH && text[YEAR_DIGITS] == '-' && text[DAY_START - 1] == '-'
        val year = numberAt(text = text, start = 0, length = YEAR_DIGITS)
        val month = numberAt(text = text, start = MONTH_START, length = PAIR)
        val day = numberAt(text = text, start = DAY_START, length = PAIR)
        val parts = listOfNotNull(year, month, day).takeIf { isShaped }
        if (parts == null || parts.size < DATE_PARTS) return false
        return parts[2] in 1..lastDayOf(year = parts[0], month = parts[1])
    }

    fun isTime(text: String): Boolean {
        val clock = clockOf(text.take(CLOCK_LENGTH))
        val zone = withoutFraction(text.drop(CLOCK_LENGTH))?.let(::offsetOf)
        if (clock == null || zone == null) return false
        val minutes = clock.first * MINUTES_PER_HOUR + clock.second
        return clock.third < LEAP_SECOND || isLastMinuteInUtc(minutes, zone)
    }

    private fun lastDayOf(year: Int, month: Int): Int {
        val isLeap = year % LEAP_CYCLE == 0 && (year % CENTURY != 0 || year % GREGORIAN_CYCLE == 0)
        val february = days[1].takeIf { isLeap } ?: days[1].dec()
        return february.takeIf { month == FEBRUARY } ?: days.getOrElse(month - 1) { 0 }
    }

    private fun clockOf(text: String): Triple<Int, Int, Int>? {
        val isShaped = text.length == CLOCK_LENGTH && text[PAIR] == ':' && text[SECOND_START - 1] == ':'
        val hour = numberAt(text = text, start = 0, length = PAIR)?.takeIf { it <= LAST_HOUR }
        val minute = numberAt(text = text, start = MINUTE_START, length = PAIR)?.takeIf { it <= LAST_MINUTE_OF_HOUR }
        val second = numberAt(text = text, start = SECOND_START, length = PAIR)?.takeIf { it <= LEAP_SECOND }
        val parts = listOfNotNull(hour, minute, second).takeIf { isShaped && it.size == CLOCK_PARTS }
        return parts?.let { found -> Triple(first = found[0], second = found[1], third = found[2]) }
    }

    private fun withoutFraction(text: String): String? {
        if (!text.startsWith('.')) return text
        val digits = text.drop(1).takeWhile { character -> character in '0'..'9' }
        return text.drop(digits.length + 1).takeIf { digits.isNotEmpty() }
    }

    private fun offsetOf(text: String): Int? {
        if (text == "Z" || text == "z") return 0
        val sign = (-1).takeIf { text.startsWith('-') } ?: 1.takeIf { text.startsWith('+') }
        val isShaped = text.length == OFFSET_LENGTH && text[MINUTE_START] == ':'
        val hours = numberAt(text = text, start = 1, length = PAIR)?.takeIf { it <= LAST_HOUR }
        val minutes = numberAt(
            text = text,
            start = MINUTE_START + 1,
            length = PAIR,
        )?.takeIf { it <= LAST_MINUTE_OF_HOUR }
        val isValid = isShaped && sign != null && hours != null && minutes != null
        return ((sign ?: 0) * ((hours ?: 0) * MINUTES_PER_HOUR + (minutes ?: 0))).takeIf { isValid }
    }

    private fun isLastMinuteInUtc(minutes: Int, offset: Int): Boolean =
        (minutes - offset).mod(MINUTES_PER_DAY) == LAST_MINUTE

    private fun numberAt(text: String, start: Int, length: Int): Int? {
        val end = minOf(a = start + length, b = text.length)
        val digits = text.substring(startIndex = minOf(a = start, b = end), endIndex = end)
        val isNumber = digits.length == length && digits.all { character -> character in '0'..'9' }
        return digits.takeIf { isNumber }?.toInt()
    }
}
