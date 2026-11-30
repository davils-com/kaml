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

package com.davils.kaml.schema.instance

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.long
import io.kotest.property.arbitrary.positiveLong
import io.kotest.property.checkAll

private const val SMALL: Long = 1_000_000L

private fun decimal(text: String): Decimal = checkNotNull(Decimal.parse(text))

private fun isMultiple(dividend: String, divisor: String): Boolean = Naturals.isMultiple(
    dividend = decimal(dividend),
    divisor = decimal(divisor),
)

class DecimalTest : FunSpec({
    context("multiples") {
        test("are exact for decimal fractions") {
            isMultiple(dividend = "0.3", divisor = "0.1") shouldBe true
            isMultiple(dividend = "0.0075", divisor = "0.0001") shouldBe true
            isMultiple(dividend = "1e308", divisor = "0.123456789") shouldBe false
            isMultiple(dividend = "12345678901234567890", divisor = "5") shouldBe true
            isMultiple(dividend = "12345678901234567891", divisor = "5") shouldBe false
            isMultiple(dividend = "0.5", divisor = "1") shouldBe false
            isMultiple(dividend = "10", divisor = "100") shouldBe false
            isMultiple(dividend = "0", divisor = "7") shouldBe true
            isMultiple(dividend = "7", divisor = "0") shouldBe false
            isMultiple(dividend = "1e1000000", divisor = "4") shouldBe true
        }

        test("agree with the remainder of longs") {
            checkAll(genA = Arb.long(-SMALL..SMALL), genB = Arb.positiveLong(SMALL)) { dividend, divisor ->
                Naturals.isMultiple(
                    dividend = Decimal.of(dividend),
                    divisor = Decimal.of(divisor),
                ) shouldBe (dividend % divisor == 0L)
            }
        }
    }

    context("conversion") {
        test("reads other radixes exactly") {
            Naturals.decimalOf("ff", radix = 16) shouldBe "255"
            Naturals.decimalOf("10000000000000000000000", radix = 16) shouldBe "309485009821345068724781056"
            Naturals.decimalOf("zz", radix = 16) shouldBe null
            Naturals.decimalOf("", radix = 2) shouldBe null
            Naturals.decimalOf("000", radix = 8) shouldBe "0"
        }

        test("gives every value one canonical text") {
            decimal("0.000001").toString() shouldBe "0.000001"
            decimal("0.0000001").toString() shouldBe "1e-7"
            decimal("123e18").toString() shouldBe "123000000000000000000"
            decimal("123e19").toString() shouldBe "1.23e21"
            decimal("1e22").toString() shouldBe "1e22"
            decimal("-1.50").toString() shouldBe "-1.5"
            Decimal.ZERO_VALUE.toString() shouldBe "0"
            decimal("2") shouldBe decimal("2.00")
        }
    }
})
