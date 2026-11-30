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

package com.davils.kaml.schema.instance

import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.schema.fixture.yaml
import com.davils.kaml.schema.model.JsonSchemaType
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.budget.WorkBudget
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

private const val LENGTH: Int = 100
private const val SHORT: Int = 3
private const val PLENTY: Long = 1_000L
private const val STEPS: String = "maximumEvaluationSteps"
private const val NESTED: String = "[[1]]"
private const val SHALLOW: Int = 1

private fun numberOf(text: String, length: Int = LENGTH): InstanceNumber? = Instances.numberOf(yaml(text), length)

private fun canonical(text: String): String? = CanonicalJson(
    budget = WorkBudget(PLENTY, STEPS),
    maximumDepth = SHALLOW,
    maximumNumberLength = LENGTH,
).of(yaml(text))

private fun isEqual(left: String, right: String): Boolean? = JsonEquality(
    budget = WorkBudget(PLENTY, STEPS),
    maximumDepth = SHALLOW,
    maximumNumberLength = LENGTH,
).isEqual(left = yaml(left), right = yaml(right))

class InstancesTest : FunSpec({
    context("numbers") {
        test("read integers of every radix and sign exactly") {
            val small = numberOf("0x1F").shouldBeInstanceOf<InstanceNumber.Finite>()
            val large = numberOf("0x10000000000000000").shouldBeInstanceOf<InstanceNumber.Finite>()

            small.value.toString() shouldBe "31"
            large.value.toString() shouldBe "18446744073709551616"
            numberOf("0o777777777777777777777777").shouldBeInstanceOf<InstanceNumber.Finite>()
            numberOf("99999999999999999999").shouldBeInstanceOf<InstanceNumber.Finite>()
        }

        test("read infinities and not-a-number") {
            numberOf(".inf").shouldBeInstanceOf<InstanceNumber.Infinite>().isNegative shouldBe false
            numberOf("-.Inf").shouldBeInstanceOf<InstanceNumber.Infinite>().isNegative shouldBe true
            numberOf("+.inf").shouldBeInstanceOf<InstanceNumber.Infinite>().isNegative shouldBe false
            numberOf(".nan") shouldBe InstanceNumber.NotANumber
            numberOf("12345", length = SHORT) shouldBe InstanceNumber.TooLong
            numberOf("text") shouldBe null
            numberOf("[1]") shouldBe null
        }

        test("count a whole float as an integer, but not one that is not a number") {
            Instances.isType(yaml("2.0"), JsonSchemaType.Integer, LENGTH) shouldBe true
            Instances.isType(yaml(".nan"), JsonSchemaType.Integer, LENGTH) shouldBe false
            Instances.isType(yaml("2.5"), JsonSchemaType.Integer, SHORT) shouldBe false
            Instances.isType(yaml("2"), JsonSchemaType.Number, LENGTH) shouldBe true
        }
    }

    context("members") {
        test("name a key that is not a scalar by its kind") {
            val mapping = yaml("? [a]\n: 1\nb: 2") as YamlNode.Mapping

            val names = Instances.membersOf(mapping).map(Member::name)

            names.shouldContainExactly("Sequence", "b")
        }
    }

    context("equality and canonical text") {
        test("compare numbers, infinities and not-a-number by value") {
            isEqual(left = "1", right = "1.0") shouldBe true
            isEqual(left = ".inf", right = ".inf") shouldBe true
            isEqual(left = ".inf", right = "-.inf") shouldBe false
            isEqual(left = ".nan", right = ".nan") shouldBe true
            isEqual(left = "true", right = "true") shouldBe true
            isEqual(left = "~", right = "null") shouldBe true
            isEqual(left = "a", right = "1") shouldBe false
            isEqual(left = "[1]", right = "[1, 2]") shouldBe false
            isEqual(left = "{a: 1}", right = "{b: 1}") shouldBe false
            isEqual(left = "{a: 1}", right = "[1]") shouldBe false
        }

        test("stop at their depth") {
            isEqual(left = NESTED, right = NESTED) shouldBe null
            canonical(NESTED) shouldBe null
            canonical("[1, .inf, -.inf, .nan, ~, false, b]") shouldBe
                "[,n1,n+inf,n-inf,nNaN,z,bfalse,s1:b]"
            canonical("{b: 1, a: 2}") shouldBe "{,1:a=n2,1:b=n1}"
            canonical("{a: [[1]]}") shouldBe null
            Decimal.of(1L).equals("1") shouldBe false
        }
    }
})
