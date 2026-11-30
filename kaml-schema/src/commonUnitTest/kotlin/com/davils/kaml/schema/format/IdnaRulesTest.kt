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

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

private const val MIDDLE_DOT: Int = 0x00B7
private const val KERAIA: Int = 0x0375
private const val GREEK_ALPHA: Int = 0x03B1
private const val GERESH: Int = 0x05F3
private const val GERSHAYIM: Int = 0x05F4
private const val HEBREW_ALEF: Int = 0x05D0
private const val KATAKANA_MIDDLE_DOT: Int = 0x30FB
private const val HIRAGANA_A: Int = 0x3042
private const val ZERO_WIDTH_JOINER: Int = 0x200D
private const val DEVANAGARI_VIRAMA: Int = 0x094D
private const val DEVANAGARI_KA: Int = 0x0915
private const val COMBINING_GRAVE: Int = 0x0300
private const val ARABIC_INDIC_ONE: Int = 0x0661
private const val EXTENDED_ARABIC_INDIC_ONE: Int = 0x06F1
private const val TATWEEL: Int = 0x0640
private const val CONTROL: Int = 0x0080
private const val GOTHIC_AHSA: Int = 0x10330
private const val LETTER_L: Int = 'l'.code
private const val LETTER_A: Int = 'a'.code

class IdnaRulesTest : FunSpec({
    context("contextual rules of RFC 5892") {
        test("allow a middle dot only between two l") {
            IdnaRules.isValid(listOf(LETTER_L, MIDDLE_DOT, LETTER_L)) shouldBe true
            IdnaRules.isValid(listOf(LETTER_A, MIDDLE_DOT, LETTER_L)) shouldBe false
            IdnaRules.isValid(listOf(LETTER_L, MIDDLE_DOT)) shouldBe false
        }

        test("allow a keraia only before Greek") {
            IdnaRules.isValid(listOf(GREEK_ALPHA, KERAIA, GREEK_ALPHA)) shouldBe true
            IdnaRules.isValid(listOf(GREEK_ALPHA, KERAIA, LETTER_A)) shouldBe false
            IdnaRules.isValid(listOf(GREEK_ALPHA, KERAIA)) shouldBe false
        }

        test("allow geresh and gershayim only after Hebrew") {
            IdnaRules.isValid(listOf(HEBREW_ALEF, GERESH)) shouldBe true
            IdnaRules.isValid(listOf(HEBREW_ALEF, GERSHAYIM)) shouldBe true
            IdnaRules.isValid(listOf(LETTER_A, GERESH)) shouldBe false
            IdnaRules.isValid(listOf(GERSHAYIM)) shouldBe false
        }

        test("allow a katakana middle dot only with Japanese") {
            IdnaRules.isValid(listOf(HIRAGANA_A, KATAKANA_MIDDLE_DOT)) shouldBe true
            IdnaRules.isValid(listOf(LETTER_A, KATAKANA_MIDDLE_DOT)) shouldBe false
        }

        test("allow a zero width joiner only after a virama") {
            IdnaRules.isValid(listOf(DEVANAGARI_KA, DEVANAGARI_VIRAMA, ZERO_WIDTH_JOINER)) shouldBe true
            IdnaRules.isValid(listOf(DEVANAGARI_KA, ZERO_WIDTH_JOINER)) shouldBe false
        }
    }

    context("other rules") {
        test("refuse a leading mark, mixed digits, disallowed and narrow code points") {
            IdnaRules.isValid(listOf(COMBINING_GRAVE, LETTER_A)) shouldBe false
            IdnaRules.isValid(listOf(ARABIC_INDIC_ONE, EXTENDED_ARABIC_INDIC_ONE)) shouldBe false
            IdnaRules.isValid(listOf(ARABIC_INDIC_ONE)) shouldBe true
            IdnaRules.isValid(listOf(TATWEEL)) shouldBe false
            IdnaRules.isValid(listOf(CONTROL)) shouldBe false
            IdnaRules.isValid(listOf(GOTHIC_AHSA)) shouldBe true
            IdnaRules.isValid("ab--c".map(Char::code)) shouldBe false
            IdnaRules.isValid(emptyList()) shouldBe false
        }
    }
})
