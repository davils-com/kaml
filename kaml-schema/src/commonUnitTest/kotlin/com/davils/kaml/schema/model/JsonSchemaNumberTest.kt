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

package com.davils.kaml.schema.model

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.long
import io.kotest.property.checkAll
import kotlin.math.sign

private fun number(text: String): JsonSchemaNumber = checkNotNull(JsonSchemaNumber.parseOrNull(text))

class JsonSchemaNumberTest : FunSpec({
    context("reading") {
        test("reads decimals exactly and gives their canonical text") {
            number("1e2").toString() shouldBe "100"
            number("5e-1").toString() shouldBe "0.5"
            number("-0.000001").toString() shouldBe "-0.000001"
            number("1e30").toString() shouldBe "1e30"
            number("1.5e-10").toString() shouldBe "1.5e-10"
            number("-0").toString() shouldBe "0"
            number("+12.50").toString() shouldBe "12.5"
            number("1.").toString() shouldBe "1"
            number(".5").toString() shouldBe "0.5"
        }

        test("refuses what is no decimal or too long") {
            JsonSchemaNumber.parseOrNull("") shouldBe null
            JsonSchemaNumber.parseOrNull("1e") shouldBe null
            JsonSchemaNumber.parseOrNull("1e1234567890123456") shouldBe null
            JsonSchemaNumber.parseOrNull("abc") shouldBe null
            JsonSchemaNumber.parseOrNull(".") shouldBe null
            JsonSchemaNumber.parseOrNull("12", maximumLength = 1) shouldBe null
        }
    }

    context("comparison") {
        test("orders values exactly") {
            number("0.1") shouldBeLessThan number("0.10000000000000001")
            number("-2") shouldBeLessThan number("-1.5")
            number("0") shouldBeLessThan number("1e-300")
            number("99") shouldBeLessThan number("1e2")
            number("1.0") shouldBe number("1")
            number("1.0").hashCode() shouldBe number("1").hashCode()
            number("2").isInteger shouldBe true
            number("2.5").isInteger shouldBe false
            number("0").isInteger shouldBe true
        }

        test("agrees with the order of longs") {
            checkAll(genA = Arb.long(), genB = Arb.long()) { left, right ->
                val order = JsonSchemaNumber.of(left).compareTo(JsonSchemaNumber.of(right))
                order.sign shouldBe left.compareTo(right).sign
            }
        }
    }
})
