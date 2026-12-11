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

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

private const val RUNS: String = "0000Cc 0041Lu 005BPo 0061Ll"
private const val LAST_CODE_POINT: Int = 0x10FFFF
private const val LINE_SEPARATOR: Int = 0x2028
private const val GRINNING_FACE: Int = 0x1F600

class CategoryRunsTest : FunSpec({
    context("the category of a code point") {
        val runs = CategoryRuns(RUNS)

        test("is the category of the run the code point lies in") {
            runs.categoryOf(0) shouldBe "Cc"
            runs.categoryOf('@'.code) shouldBe "Cc"
            runs.categoryOf('A'.code) shouldBe "Lu"
            runs.categoryOf('Z'.code) shouldBe "Lu"
            runs.categoryOf('['.code) shouldBe "Po"
            runs.categoryOf('a'.code) shouldBe "Ll"
        }

        test("is the category of the last run up to the last code point") {
            runs.categoryOf(LAST_CODE_POINT) shouldBe "Ll"
        }

        test("is unassigned for a value outside the code points") {
            runs.categoryOf(-1) shouldBe "Cn"
            runs.categoryOf(LAST_CODE_POINT + 1) shouldBe "Cn"
        }
    }

    context("the general categories that the native targets read") {
        val runs = CategoryRuns(GENERAL_CATEGORY_RUNS)

        test("name the category of letters, digits and separators") {
            runs.categoryOf('a'.code) shouldBe "Ll"
            runs.categoryOf('Ä'.code) shouldBe "Lu"
            runs.categoryOf('7'.code) shouldBe "Nd"
            runs.categoryOf(LINE_SEPARATOR) shouldBe "Zl"
            runs.categoryOf(GRINNING_FACE) shouldBe "So"
        }
    }
})
