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

package com.davils.kaml.schema.format

import com.davils.kaml.document.regexp.LinearRegexp
import com.davils.kaml.document.regexp.RegexpCompilation
import com.davils.kaml.document.regexp.RegexpSyntax
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.budget.WorkBudget

private const val MIDDLE_DOT: Int = 0x00B7
private const val KERAIA: Int = 0x0375
private const val GERESH: Int = 0x05F3
private const val GERSHAYIM: Int = 0x05F4
private const val KATAKANA_MIDDLE_DOT: Int = 0x30FB
private const val ZERO_WIDTH_JOINER: Int = 0x200D
private const val SUPPLEMENTARY_START: Int = 0x10000
private const val SURROGATE_SHIFT: Int = 10
private const val HIGH_SURROGATE_START: Int = 0xD800
private const val LOW_SURROGATE_START: Int = 0xDC00
private const val LOW_BITS: Int = 0x3FF
private const val MARK_STEPS: Long = 64L
private const val PATTERN_LIMIT: Int = 64
private const val HYPHENS_START: Int = 2
private const val HYPHENS_END: Int = 4
private const val FIRST_WIDE: Int = 0x00A0
private const val LETTERS_DIGITS_HYPHEN: String = "abcdefghijklmnopqrstuvwxyz0123456789-"
private const val LIMIT: String = "maximumEvaluationSteps"

internal object IdnaRules {
    private val arabicIndic: IntRange = 0x0660..0x0669
    private val extendedArabicIndic: IntRange = 0x06F0..0x06F9
    private val disallowed: Set<Int> = setOf(
        0x0640, 0x07FA, 0x302E, 0x302F, 0x3031, 0x3032, 0x3033, 0x3034, 0x3035, 0x303B,
    )
    private val greek: List<IntRange> = listOf(
        0x0370..0x0373,
        0x0376..0x0377,
        0x037A..0x037D,
        0x0386..0x03FF,
        0x1F00..0x1FFF,
    )
    private val hebrew: List<IntRange> = listOf(0x0591..0x05F4, 0xFB1D..0xFB4F)
    private val japanese: List<IntRange> = listOf(
        0x3041..0x309F, 0x30A0..0x30FA, 0x30FC..0x30FF, 0x31F0..0x31FF, 0xFF66..0xFF9F, 0x2E80..0x2FDF,
        0x3005..0x3007, 0x3021..0x3029, 0x3038..0x303B, 0x3400..0x4DBF, 0x4E00..0x9FFF, 0xF900..0xFAFF,
        0x20000..0x3134F,
    )
    private val viramas: Set<Int> = setOf(
        0x094D, 0x09CD, 0x0A4D, 0x0ACD, 0x0B4D, 0x0BCD, 0x0C4D, 0x0CCD, 0x0D3B, 0x0D3C, 0x0D4D, 0x0DCA, 0x0E3A,
        0x0EBA, 0x0F84, 0x1039, 0x103A, 0x1714, 0x1734, 0x17D2, 0x1A60, 0x1B44, 0x1BAA, 0x1BAB, 0x1BF2, 0x1BF3,
        0x2D7F, 0xA806, 0xA8C4, 0xA953, 0xA9C0, 0xAAF6, 0xABED, 0x10A3F, 0x11046, 0x1107F, 0x110B9, 0x11133,
        0x11134, 0x111C0, 0x11235, 0x112EA, 0x1134D, 0x11442, 0x114C2, 0x115BF, 0x1163F, 0x116B6, 0x1172B,
        0x11839, 0x119E0, 0x11A34, 0x11A47, 0x11A99, 0x11C3F, 0x11D44, 0x11D45, 0x11D97,
    )
    private val mark: LinearRegexp = (
        LinearRegexp.compile(
            pattern = """\p{M}""",
            syntax = RegexpSyntax.IRegexp,
            maximumLength = PATTERN_LIMIT,
            maximumSize = PATTERN_LIMIT,
            maximumDepth = 1,
        ) as RegexpCompilation.Compiled
        ).regexp
    private val rules: Map<Int, (Int?, Int?, List<Int>) -> Boolean> = mapOf(
        MIDDLE_DOT to { previous, next, _ -> previous == 'l'.code && next == 'l'.code },
        KERAIA to { _, next, _ -> next != null && isIn(next, greek) },
        GERESH to { previous, _, _ -> previous != null && isIn(previous, hebrew) },
        GERSHAYIM to { previous, _, _ -> previous != null && isIn(previous, hebrew) },
        KATAKANA_MIDDLE_DOT to { _, _, points -> points.any { point -> isIn(point, japanese) } },
        ZERO_WIDTH_JOINER to { previous, _, _ -> previous in viramas },
    )

    fun isValid(points: List<Int>): Boolean {
        val hyphens = points.subList(
            fromIndex = HYPHENS_START.coerceAtMost(points.size),
            toIndex = HYPHENS_END.coerceAtMost(points.size),
        )
        val isHyphenated = points.size >= HYPHENS_END && hyphens.all { it == '-'.code }
        val isMarked = points.firstOrNull()?.let(::isMark) != false
        val isMixedDigits = points.any { it in arabicIndic } && points.any { it in extendedArabicIndic }
        val isForbidden = isHyphenated || isMarked || isMixedDigits || points.any(::isDisallowed)
        return !isForbidden && points.indices.all { index -> isContextValid(points, index) }
    }

    private fun isDisallowed(point: Int): Boolean {
        val isLowerLetterOrDigit = point.toChar() in LETTERS_DIGITS_HYPHEN
        val isNarrow = point < FIRST_WIDE && !isLowerLetterOrDigit
        return isNarrow || point in disallowed
    }

    private fun isContextValid(points: List<Int>, index: Int): Boolean {
        val rule = rules[points[index]] ?: return true
        return rule(points.getOrNull(index - 1), points.getOrNull(index + 1), points)
    }

    private fun isMark(point: Int): Boolean {
        val text = textOf(point)
        return mark.matches(text, WorkBudget(MARK_STEPS, LIMIT)) == true
    }

    private fun textOf(point: Int): String {
        if (point < SUPPLEMENTARY_START) return point.toChar().toString()
        val offset = point - SUPPLEMENTARY_START
        val high = (HIGH_SURROGATE_START + (offset shr SURROGATE_SHIFT)).toChar()
        val low = (LOW_SURROGATE_START + (offset and LOW_BITS)).toChar()
        return "$high$low"
    }

    private fun isIn(point: Int, ranges: List<IntRange>): Boolean = ranges.any { range -> point in range }
}
