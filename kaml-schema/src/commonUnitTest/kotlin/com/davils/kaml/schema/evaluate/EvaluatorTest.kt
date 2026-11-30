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

import com.davils.kaml.schema.JsonSchemaDialect
import com.davils.kaml.schema.JsonSchemaErrorCode
import com.davils.kaml.schema.fixture.accepts
import com.davils.kaml.schema.fixture.schemaOf
import com.davils.kaml.schema.fixture.yaml
import com.davils.kaml.schema.jsonSchemaRegistry
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

private const val MANY: Int = 70
private const val NAMES: Int = 12

class EvaluatorTest : FunSpec({
    context("subschemas") {
        test("accept every scalar but false as a schema") {
            schemaOf("""{"items": 5}""").accepts("[1]") shouldBe true
            schemaOf("""{"items": false}""").accepts("[1]") shouldBe false
        }

        test("mark items beyond the first word of annotations") {
            val items = (0 until MANY).joinToString(", ") { index -> index.toString() }
            val schema = schemaOf("""{"prefixItems": [true], "contains": {"minimum": 0}, "unevaluatedItems": false}""")

            schema.accepts("[$items]") shouldBe true
            schemaOf("""{"items": {"type": "integer"}, "unevaluatedItems": false}""").accepts("[$items]") shouldBe true
        }
    }

    context("references") {
        test("leave a reference to a dynamic anchor in another resource unchanged") {
            val schema = schemaOf($$"""{"$dynamicRef": "#/$defs/a", "$defs": {"a": {"type": "string"}}}""")

            schema.accepts("a") shouldBe true
            schema.accepts("1") shouldBe false
        }

        test("resolve a dynamic reference without an anchor fragment statically") {
            val schema = schemaOf(
                $$"""{"$dynamicAnchor": "a", "$defs": {"b": {"$dynamicRef": "#"}}, "type": "string"}""",
            )

            schema.accepts("a") shouldBe true
        }

        test("follow a recursive reference without a recursive anchor statically") {
            val draft2019 = jsonSchemaRegistry { dialect = JsonSchemaDialect.Draft201909 }
            val schema = schemaOf(
                $$"""{"$recursiveRef": "#/$defs/a", "$defs": {"a": {"type": "string"}}}""",
                draft2019,
            )

            schema.accepts("a") shouldBe true
            schema.accepts("1") shouldBe false
        }
    }

    context("keywords") {
        test("count contains within its bounds") {
            val schema = schemaOf("""{"contains": {"const": 1}, "minContains": 2, "maxContains": 3}""")

            schema.accepts("[1, 1]") shouldBe true
            schema.accepts("[1]") shouldBe false
            schema.accepts("[1, 1, 1, 1]") shouldBe false
            schema
                .validate(yaml("[1, 1, 1, 1]"))
                .errors
                .single()
                .code shouldBe JsonSchemaErrorCode.MaxContains
        }

        test("require dependent keys and ignore dependencies that are no list") {
            val schema = schemaOf("""{"dependentRequired": {"a": ["b"], "c": ["d"]}}""")

            schema.accepts("{a: 1, b: 2}") shouldBe true
            schema.accepts("{a: 1}") shouldBe false
            schema.accepts("{c: 1}") shouldBe false
        }

        test("name at most ten missing keys") {
            val names = (0 until NAMES).joinToString(", ") { index -> "\"k$index\"" }
            val result = schemaOf("""{"required": [$names]}""").validate(yaml("{}"))
            val message = result.errors.single().message

            message shouldContain "and 2 more"
        }

        test("refuse a number that is not a multiple and accept the multiples of a fraction") {
            schemaOf("""{"multipleOf": 0.25}""").accepts("1.75") shouldBe true
            schemaOf("""{"multipleOf": 0.25}""").accepts("1.7") shouldBe false
            schemaOf("""{"multipleOf": 2}""").accepts(".nan") shouldBe false
        }

        test("ignore keywords that do not apply to the value") {
            schemaOf("""{"minLength": 2, "minItems": 2, "minProperties": 2, "minimum": 2}""").accepts("~") shouldBe true
        }
    }
})
