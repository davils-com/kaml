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

package com.davils.kaml.schema.evaluate

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

private const val WIDE: Int = 130
private const val LATE: Int = 129
private const val EARLY: Int = 3

class MarksTest : FunSpec({
    context("marks") {
        test("join sets of any width") {
            val narrow = Marks.of(listOf(EARLY), EARLY + 1)
            val wide = Marks.of(listOf(LATE), WIDE)

            (LATE in narrow + wide) shouldBe true
            (EARLY in wide + narrow) shouldBe true
            (LATE in narrow) shouldBe false
            (EARLY in Marks.NONE) shouldBe false
            narrow + Marks.NONE shouldBe narrow
            Marks.all(WIDE).isEmpty shouldBe false
            Marks.NONE.isEmpty shouldBe true
        }
    }
})
