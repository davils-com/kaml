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

package com.davils.kaml.schema

import com.davils.kaml.schema.derive.fixture.Empty
import com.davils.kaml.schema.derive.fixture.Shape
import com.davils.kaml.schema.derive.jsonSchemaOf
import com.davils.kaml.schema.fixture.RecordingLoader
import com.davils.kaml.schema.fixture.accepts
import com.davils.kaml.schema.fixture.schemaOf
import com.davils.kaml.schema.fixture.yaml
import com.davils.kaml.schema.format.Emails
import com.davils.kaml.schema.model.JsonSchemaBoolean
import com.davils.kaml.schema.model.JsonSchemaNode
import com.davils.kaml.schema.model.JsonSchemaParsing
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

private const val INVALID_KEYWORD: String = "kaml.schema.invalid-keyword"
private const val ONE_A: String = "{a: 1}"
private const val DEPTH_LIMIT: Int = 4

private fun shapeCodes(text: String): List<String> =
    (JsonSchemaNode.parse(text) as JsonSchemaParsing.Failed).problems.map { problem -> problem.code.value }

class JsonSchemaEdgeTest : FunSpec({
    context("results") {
        test("say they are truncated when undecided errors and errors together pass the limit") {
            val registry = jsonSchemaRegistry { limits = jsonSchemaLimits { maximumErrors = 1 } }
            val schema = schemaOf(
                """{"allOf": [{"required": ["x"]}, {"patternProperties": {"(?=a)": true}}]}""",
                registry,
            )

            schema.validate(yaml(ONE_A)).isTruncated shouldBe true
        }
    }

    context("keyword shapes") {
        test("refuse counts and types of the wrong kind") {
            shapeCodes("""{"type": [1]}""").shouldContainExactly(INVALID_KEYWORD)
            shapeCodes("""{"minItems": "a"}""").shouldContainExactly(INVALID_KEYWORD)
            shapeCodes("""{"minItems": 1.5}""").shouldContainExactly(INVALID_KEYWORD)
            shapeCodes("""{"multipleOf": "a"}""").shouldContainExactly(INVALID_KEYWORD)
            shapeCodes("""{"multipleOf": -1}""").shouldContainExactly(INVALID_KEYWORD)
        }
    }

    context("references and anchors") {
        test("resolve a dynamic reference without a fragment statically") {
            val schema = schemaOf(
                $$"""{"$id": "https://example.com/root", "$defs": {"b": {"$dynamicRef": "root"}}, "type": "string"}""",
            )

            schema.accepts("a") shouldBe true
        }

        test("keep the first of two equal anchors and ignore a dialect below a resource") {
            val schema = schemaOf(
                $$"""{"$anchor": "a", "$defs": {"b": {"$anchor": "a", "$schema": "x"}}, "$ref": "#a"}""",
            )

            schema.accepts("1") shouldBe false
        }

        test("refuse a meta-schema that names an unknown draft") {
            val meta = "https://example.com/meta.json"
            val registry = jsonSchemaRegistry {
                resource(
                    meta,
                    yaml($$"""{"$schema": "https://example.com/other"}"""),
                )
            }
            val reading = registry.parse($$"""{"$schema": "$$meta"}""")

            reading.shouldBeInstanceOf<JsonSchemaReading.Invalid>()
        }

        test("ignore the bounds of contains in draft 7") {
            val draft7 = jsonSchemaRegistry { dialect = JsonSchemaDialect.Draft07 }
            val schema = schemaOf("""{"contains": {"const": 1}, "minContains": 3, "maxContains": 1}""", draft7)

            schema.accepts("[1, 1]") shouldBe true
        }

        test("stop asking a loader at the document limit for the second document") {
            val registry = jsonSchemaRegistry {
                limits = jsonSchemaLimits { maximumResources = 1 }
                loader = RecordingLoader()
            }
            val text = $$"""{"allOf": [{"$ref": "https://example.com/a"}, {"$ref": "https://example.com/b"}]}"""

            registry.load(yaml(text)).shouldBeInstanceOf<JsonSchemaReading.Invalid>()
        }
    }

    context("derivation") {
        test("refuses a schema whose nodes nest deeper than the limit") {
            shouldThrow<JsonSchemaLimitException> {
                jsonSchemaOf<Shape>(limits = jsonSchemaLimits { maximumSchemaDepth = DEPTH_LIMIT })
            }
        }

        test("derives an object and a sealed type without subtypes") {
            jsonSchemaOf(Shape.Dot.serializer().descriptor).ref shouldBe $$"#/$defs/dot"
            jsonSchemaOf<Empty>().defs.values.single() shouldBe JsonSchemaBoolean.FALSE
        }
    }

    context("emails") {
        test("refuse a quoted local part with characters beyond ASCII") {
            Emails.isValid("\"é\"@example.com") shouldBe false
        }
    }
})
