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

private const val TOO_LONG: Int = 300

class PunycodeTest : FunSpec({
    context("decoding") {
        test("refuses a basic part that is not ASCII and input that is too long") {
            Punycode.decoded("é-a") shouldBe null
            Punycode.decoded("a".repeat(TOO_LONG)) shouldBe null
        }

        test("refuses digits it does not know and values beyond the last code point") {
            Punycode.decoded("a-!") shouldBe null
            Punycode.decoded("99999999999") shouldBe null
        }
    }
})
