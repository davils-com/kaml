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

package com.davils.kaml.schema.index

import com.davils.kaml.schema.JsonSchemaDialect
import com.davils.kaml.schema.JsonSchemaReading
import com.davils.kaml.schema.JsonSchemaRegistry
import com.davils.kaml.schema.fixture.accepts
import com.davils.kaml.schema.fixture.yaml
import com.davils.kaml.schema.jsonSchemaRegistry
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf

private const val META: String = "https://example.com/meta.json"
private const val DRAFT_2020: String = "https://json-schema.org/draft/2020-12/schema"
private const val DRAFT_2019: String = "https://json-schema.org/draft/2019-09/schema"
private const val USING_META: String = $$"""{"$schema": "$$META"}"""
private const val UNSUPPORTED_DIALECT: String = "kaml.schema.unsupported-dialect"
private const val INVALID_URI: String = "kaml.schema.invalid-uri"

private fun reading(text: String, registry: JsonSchemaRegistry = JsonSchemaRegistry.Default): JsonSchemaReading =
    registry.parse(text)

private fun codesOf(reading: JsonSchemaReading): List<String> = when (reading) {
    is JsonSchemaReading.Invalid -> reading.problems.map { problem -> problem.code.value }
    is JsonSchemaReading.Read -> reading.schema.problems.map { problem -> problem.code.value }
    is JsonSchemaReading.Unresolved -> reading.references
}

private fun read(text: String, registry: JsonSchemaRegistry = JsonSchemaRegistry.Default) =
    reading(text, registry).shouldBeInstanceOf<JsonSchemaReading.Read>().schema

class IndexBuilderTest : FunSpec({
    context("identifiers") {
        test("reports an identifier that is no URI reference and keeps the base") {
            val schema = read($$"""{"$id": "https://[bad", "type": "string"}""")

            codesOf(JsonSchemaReading.Read(schema)).shouldContainExactly(INVALID_URI)
            schema.accepts("a") shouldBe true
        }

        test("refuses a reference that is no URI reference") {
            val reading = reading($$"""{"$ref": "https://[bad"}""")

            reading.shouldBeInstanceOf<JsonSchemaReading.Unresolved>().references.shouldContainExactly("https://[bad")
        }

        test("follows a reference into a location no keyword holds") {
            val schema = read($$"""{"$ref": "#/$defs/a/x", "$defs": {"a": {"x": {"type": "string"}}}}""")

            schema.accepts("a") shouldBe true
            schema.accepts("1") shouldBe false
        }

        test("follows references to deeper locations first and shallower ones later") {
            val definitions = """{"a": {"x": {"y": {"type": "string"}}}}"""
            val schema = read(
                $$"""{"allOf": [{"$ref": "#/$defs/a/x/y"}, {"$ref": "#/$defs/a/x"}], "$defs": $$definitions}""",
            )

            schema.accepts("a") shouldBe true
            schema.accepts("1") shouldBe false
        }
    }

    context("anchors") {
        test("ignore anchors of other drafts") {
            val draft7 = jsonSchemaRegistry { dialect = JsonSchemaDialect.Draft07 }
            val draft2019 = jsonSchemaRegistry { dialect = JsonSchemaDialect.Draft201909 }

            codesOf(
                reading($$"""{"$anchor": "a", "$ref": "#a"}""", draft7),
            ).shouldContainExactly("kaml:/schema#a")
            codesOf(reading($$"""{"$dynamicAnchor": "a", "$ref": "#a"}""", draft2019))
                .shouldContainExactly("kaml:/schema#a")
            read($$"""{"$recursiveAnchor": true}""").accepts("1") shouldBe true
            val ignored = $$"""{"$id": "#a", "$ref": "#/definitions/b", "definitions": {"b": true}}"""
            read(ignored, draft7).accepts("1") shouldBe true
        }

        test("read a legacy anchor of draft 7") {
            val draft7 = jsonSchemaRegistry { dialect = JsonSchemaDialect.Draft07 }
            val schema = read(
                $$"""{"definitions": {"a": {"$id": "#a", "type": "string"}}, "$ref": "#a"}""",
                draft7,
            )

            schema.accepts("a") shouldBe true
            schema.accepts("1") shouldBe false
        }
    }

    context("meta-schemas") {
        test("refuse a meta-schema that names no known draft") {
            val registry = jsonSchemaRegistry { resource(META, yaml("{}")) }

            codesOf(
                reading(USING_META, registry),
            ).shouldContainExactly(UNSUPPORTED_DIALECT)
        }

        test("read a meta-schema without vocabularies as the standard ones") {
            val registry = jsonSchemaRegistry { resource(META, yaml($$"""{"$schema": "$$DRAFT_2019"}""")) }
            val schema = read($$"""{"$schema": "$$META", "minimum": 2}""", registry)

            schema.dialect shouldBe JsonSchemaDialect.Draft201909
            schema.accepts("1") shouldBe false
        }

        test("ignore an optional unknown vocabulary of any value") {
            val meta = $$"""{"$schema": "$$DRAFT_2020", "$vocabulary": {"https://example.com/vocab/x": {}}}"""
            val registry = jsonSchemaRegistry { resource(META, yaml(meta)) }

            read(USING_META, registry).accepts("1") shouldBe true
        }

        test("report a meta-schema that is not given") {
            codesOf(reading(USING_META)).shouldContainExactly(META)
            codesOf(reading($$"""{"$schema": "https://[bad"}""")).shouldContainExactly("https://[bad")
        }
    }
})
