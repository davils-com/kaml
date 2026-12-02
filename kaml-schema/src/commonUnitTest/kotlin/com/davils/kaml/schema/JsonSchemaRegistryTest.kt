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

import com.davils.kaml.core.node.yamlScalar
import com.davils.kaml.schema.fixture.RecordingLoader
import com.davils.kaml.schema.fixture.accepts
import com.davils.kaml.schema.fixture.yaml
import com.davils.kaml.schema.model.JsonSchemaNode
import com.davils.kaml.schema.model.JsonSchemaParsing
import com.davils.kore.core.validation.report.ValidationException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf

private const val COMMON: String = "https://example.com/common.json"
private const val REMOTE: String = "https://example.com/remote.json"
private const val META: String = "https://example.com/meta.json"
private const val REFERENCING_COMMON: String = $$"""{"$ref": "https://example.com/common.json#/$defs/port"}"""
private const val DRAFT_2020_META: String = $$"""{"$schema": "https://json-schema.org/draft/2020-12/schema""""
private const val UNREADABLE: String = "kaml.schema.unreadable-text"
private const val COMMON_TEXT: String = $$"""{"$defs": {"port": {"type": "integer", "maximum": 65535}}}"""

private fun JsonSchemaReading.schema(): JsonSchema = (this as JsonSchemaReading.Read).schema

private fun codesOf(reading: JsonSchemaReading): List<String> =
    (reading as JsonSchemaReading.Invalid).problems.map { problem -> problem.code.value }

class JsonSchemaRegistryTest : FunSpec({
    context("reading") {
        test("resolves references to resources of the registry") {
            val registry = jsonSchemaRegistry { resource(COMMON, yaml(COMMON_TEXT)) }
            val schema = registry.parse(REFERENCING_COMMON).schema()

            schema.accepts("80") shouldBe true
            schema.accepts("70000") shouldBe false
            registry.resources.shouldContainExactly(COMMON)
        }

        test("reads a schema of the model and a resource of the model") {
            val common = (JsonSchemaNode.parse(COMMON_TEXT) as JsonSchemaParsing.Parsed).schema
            val root = (JsonSchemaNode.parse(REFERENCING_COMMON) as JsonSchemaParsing.Parsed).schema
            val registry = jsonSchemaRegistry { resource(COMMON, common) }

            val compiled = registry.read(root).schema()

            compiled.accepts("1") shouldBe true
        }

        test("reports every reference without a target") {
            val reading = JsonSchemaRegistry.Default.parse(REFERENCING_COMMON)
            val local = JsonSchemaRegistry.Default.parse($$"""{"$ref": "#/$defs/missing"}""")

            (reading as JsonSchemaReading.Unresolved).references.shouldContainExactly($$"$$COMMON#/$defs/port")
            (local as JsonSchemaReading.Unresolved).references.shouldContainExactly($$"kaml:/schema#/$defs/missing")
            reading.toString() shouldContain "Unresolved"
        }

        test("refuses what is not a schema") {
            val registry = JsonSchemaRegistry.Default

            codesOf(registry.parse("[1, 2]")).shouldContainExactly("kaml.schema.not-a-schema")
            codesOf(registry.parse("a: [")).shouldContainExactly(UNREADABLE)
            codesOf(registry.read(yaml("{}"), uri = "relative")).shouldContainExactly("kaml.schema.invalid-uri")
        }

        test("reads a boolean schema") {
            val refusing = JsonSchemaRegistry.Default.read(yamlScalar(false))
            val accepting = JsonSchemaRegistry.Default.read(yamlScalar(true))

            refusing.schema().accepts("1") shouldBe false
            accepting.schema().accepts("1") shouldBe true
        }

        test("refuses a retired draft and a meta-schema that requires an unknown vocabulary") {
            val retired = $$"""{"$schema": "http://json-schema.org/draft-04/schema#"}"""
            val meta = DRAFT_2020_META + $$""","$vocabulary": {"https://example.com/vocab/unknown": true}}"""
            val registry = jsonSchemaRegistry { resource(META, yaml(meta)) }

            val unknown = registry.parse($$"""{"$schema": "$$META"}""")

            codesOf(JsonSchemaRegistry.Default.parse(retired)).shouldContainExactly("kaml.schema.unsupported-dialect")
            codesOf(unknown).shouldContainExactly("kaml.schema.unknown-vocabulary")
        }

        test("follows the dialect of a custom meta-schema and its vocabularies") {
            val vocabularies = """"https://json-schema.org/draft/2020-12/vocab/core": true,""" +
                """"https://example.com/vocab/optional": false"""
            val meta = DRAFT_2020_META + $$""","$vocabulary": {$$vocabularies}}"""
            val registry = jsonSchemaRegistry { resource(META, yaml(meta)) }
            val reading = registry.parse($$"""{"$schema": "$$META", "minimum": 5}""")
            val schema = reading.schema()

            schema.accepts("1") shouldBe true
            schema.dialect shouldBe JsonSchemaDialect.Draft202012
        }

        test("reads a schema without a meta-schema of its own in the dialect of the registry") {
            val draft7 = jsonSchemaRegistry { dialect = JsonSchemaDialect.Draft07 }
            val schema = draft7.parse($$"""{"$ref": "#/definitions/a", "maximum": 1, "definitions": {"a": true}}""")

            schema.schema().accepts("5") shouldBe true
            schema.schema().dialect shouldBe JsonSchemaDialect.Draft07
        }
    }

    context("loading") {
        test("asks the loader only for what is missing") {
            val loader = RecordingLoader(mapOf(COMMON to COMMON_TEXT))
            val registry = jsonSchemaRegistry { this.loader = loader }
            val reading = registry.load(yaml(REFERENCING_COMMON))
            val schema = reading.schema()

            schema.accepts("70000") shouldBe false
            loader.requests.shouldContainExactly(COMMON)
        }

        test("loads a schema by its URI and its custom meta-schema") {
            val meta = $$"""{"$schema": "https://json-schema.org/draft/2019-09/schema"}"""
            val loader = RecordingLoader(
                mapOf(REMOTE to $$"""{"$schema": "$$META", "type": "string"}""", META to meta),
            )
            val registry = jsonSchemaRegistry { this.loader = loader }
            val schema = registry.load(REMOTE).schema()

            schema.accepts("text") shouldBe true
            schema.dialect shouldBe JsonSchemaDialect.Draft201909
            loader.requests.shouldContainExactly(REMOTE, META)
        }

        test("upgrades a meta-schema that is referenced as a schema too") {
            val meta = """$DRAFT_2020_META, "type": "integer"}"""
            val loader = RecordingLoader(mapOf(META to meta))
            val registry = jsonSchemaRegistry { this.loader = loader }
            val reading = registry.load(yaml($$"""{"$schema": "$$META", "$ref": "$$META"}"""))
            val schema = reading.schema()

            schema.accepts("1") shouldBe true
            schema.accepts("a") shouldBe false
        }

        test("reports what the loader does not serve") {
            val registry = jsonSchemaRegistry { loader = RecordingLoader() }

            registry.load(REMOTE).shouldBeInstanceOf<JsonSchemaReading.Unresolved>()
            registry.load(yaml(REFERENCING_COMMON)).shouldBeInstanceOf<JsonSchemaReading.Unresolved>()
            JsonSchemaRegistry.Default.load(REMOTE).shouldBeInstanceOf<JsonSchemaReading.Unresolved>()
            JsonSchemaRegistry.Default.load(yaml("{}")).shouldBeInstanceOf<JsonSchemaReading.Read>()
            val broken = jsonSchemaRegistry { loader = RecordingLoader(mapOf(REMOTE to "a: [")) }
            codesOf(broken.load(REMOTE)).shouldContainExactly(UNREADABLE)
        }
    }

    context("configuration") {
        test("refuses relative and duplicate resource URIs") {
            val exception = shouldThrow<ValidationException> {
                jsonSchemaRegistry {
                    resource("relative.json", yaml("{}"))
                    resource(COMMON, yaml("{}"))
                    resource(COMMON, yaml("{}"))
                }
            }

            exception.report.violations.map { violation -> violation.code.value }.shouldContainExactly(
                "kaml.schema.invalid-uri",
                "kaml.schema.duplicate-resource",
            )
        }

        test("shows its settings, never its resources") {
            val registry = jsonSchemaRegistry {
                dialect = JsonSchemaDialect.Draft201909
                isFormatAsserted = true
                limits = JsonSchemaLimits.Relaxed
                resource(COMMON, yaml("{}"))
            }

            registry.toString() shouldBe
                "JsonSchemaRegistry(dialect=Draft201909, isFormatAsserted=true, resources=1, hasLoader=false)"
            registry.limits shouldBe JsonSchemaLimits.Relaxed
            registry.loader shouldBe null
            val shown = registry.yaml.toString()
            shown shouldContain "Yaml"
        }

        test("cannot change after it was built") {
            val builder = JsonSchemaRegistryBuilder()
            builder.build()

            shouldThrow<IllegalStateException> { builder.dialect = JsonSchemaDialect.Draft07 }
            shouldThrow<IllegalStateException> { builder.resource(COMMON, yaml("{}")) }
        }
    }
})
