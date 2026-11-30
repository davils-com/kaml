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

package com.davils.kaml.schema.hint

import com.davils.kaml.document.pointer.JsonPointer
import com.davils.kaml.schema.JsonSchemaDialect
import com.davils.kaml.schema.fixture.schemaOf
import com.davils.kaml.schema.jsonSchemaRegistry
import com.davils.kaml.schema.model.JsonSchemaType
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

private const val FIRST: String = "0"

class SchemaHintsTest : FunSpec({
    context("links") {
        test("skip boolean subschemas and references of every kind") {
            val schema = schemaOf(
                $$"""{"anyOf": [true, {"$dynamicRef": "#/$defs/a"}], "$defs": {"a": {"type": "string"}}}""",
            )

            schema.hintAt(JsonPointer.ROOT).types.shouldContainExactly(JsonSchemaType.String)
        }

        test("follow items of the legacy array form") {
            val draft2019 = jsonSchemaRegistry { dialect = JsonSchemaDialect.Draft201909 }
            val schema = schemaOf(
                """{"items": [{"type": "string"}], "additionalItems": {"type": "integer"}}""",
                draft2019,
            )

            schema.hintAt(JsonPointer.of(FIRST)).types.shouldContainExactly(JsonSchemaType.String)
            schema.hintAt(JsonPointer.of("1")).types.shouldBeEmpty()
        }

        test("stop at a pattern it cannot run and at values that are no schema") {
            val schema = schemaOf("""{"patternProperties": {"(?=a)": {"title": "A"}}, "properties": {"b": 5}}""")

            schema.hintAt(JsonPointer.of("a")).title shouldBe null
            schema.hintAt(JsonPointer.of("b")).types.shouldBeEmpty()
            schema.hintAt(JsonPointer.of("b", FIRST)).types.shouldBeEmpty()
        }

        test("read a single type, a list of types and skip names that are no type") {
            val types = schemaOf("""{"type": ["string", "integer"]}""").hintAt(JsonPointer.ROOT)
            val described = schemaOf("""{"properties": {"a": {"description": ""}, "b": {"description": "B"}}}""")
            val hint = described.hintAt(JsonPointer.ROOT)

            types.types.shouldContainExactly(JsonSchemaType.String, JsonSchemaType.Integer)
            hint.descriptions.shouldContainExactly("a" to "", "b" to "B")
        }
    }
})
