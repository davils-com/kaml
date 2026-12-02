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

import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.yamlScalar
import com.davils.kaml.schema.JsonSchemaLimits
import com.davils.kaml.schema.fixture.yaml
import com.davils.kaml.schema.jsonSchemaLimits
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.maps.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf

private const val FULL: String = $$"""
$id: https://example.com/full
$schema: https://json-schema.org/draft/2020-12/schema
$anchor: full
$dynamicAnchor: meta
$ref: "#/$defs/base"
$dynamicRef: "#meta"
$comment: note
$defs: {base: true}
allOf: [true]
anyOf: [false, true]
oneOf: [{}]
not: false
if: true
then: {}
else: {}
dependentSchemas: {a: {}}
prefixItems: [true]
items: {type: string}
contains: {const: 1}
properties: {b: {type: integer}, a: true}
patternProperties: {"^x": true}
additionalProperties: false
propertyNames: {maxLength: 3}
unevaluatedItems: false
unevaluatedProperties: false
type: [object, "null"]
enum: [1, two]
const: 1
multipleOf: 0.5
maximum: 10
exclusiveMaximum: 11
minimum: -1
exclusiveMinimum: -2
maxLength: 5
minLength: 1.0
pattern: "^a"
maxItems: 4
minItems: 2
uniqueItems: true
maxContains: 3
minContains: 1
maxProperties: 9
minProperties: 0
required: [a, b]
dependentRequired: {a: [b]}
title: Full
description: Every keyword
default: {}
deprecated: true
readOnly: true
writeOnly: true
examples: [1]
format: date
contentEncoding: base64
contentMediaType: application/json
contentSchema: true
x-requires-restart: true
definitions: {legacy: true}
"""

private const val NAME_LENGTH: Long = 3L
private const val INVALID_KEYWORD: String = "kaml.schema.invalid-keyword"
private const val NOT_A_SCHEMA: String = "kaml.schema.not-a-schema"

private fun JsonSchemaObject.number(name: String): JsonSchemaNumber? {
    val scalar = keyword(name).shouldBeInstanceOf<YamlNode.Scalar>()
    return JsonSchemaNumber.parseOrNull(scalar.value)
}

private fun JsonSchemaObject.count(name: String): Long? = number(name)?.run { toString().toLongOrNull() }

private fun parsed(text: String, limits: JsonSchemaLimits = JsonSchemaLimits.Untrusted): JsonSchemaNode =
    (JsonSchemaNode.parse(text, limits) as JsonSchemaParsing.Parsed).schema

private fun problemsOf(text: String, limits: JsonSchemaLimits = JsonSchemaLimits.Untrusted): List<String> =
    (JsonSchemaNode.parse(text, limits) as JsonSchemaParsing.Failed).problems.map { problem -> problem.code.value }

class JsonSchemaNodeTest : FunSpec({
    context("reading") {
        test("types every keyword of draft 2020-12") {
            val schema = parsed(FULL) as JsonSchemaObject

            schema.id shouldBe "https://example.com/full"
            schema.schema shouldBe "https://json-schema.org/draft/2020-12/schema"
            schema.anchor shouldBe "full"
            schema.dynamicAnchor shouldBe "meta"
            schema.ref shouldBe $$"#/$defs/base"
            schema.dynamicRef shouldBe "#meta"
            schema.comment shouldBe "note"
            schema.defs.keys
                .toList()
                .shouldContainExactly("base")
            schema.allOf shouldHaveSize 1
            schema.anyOf.shouldContainExactly(JsonSchemaBoolean.FALSE, JsonSchemaBoolean.TRUE)
            schema.oneOf shouldHaveSize 1
            schema.not shouldBe JsonSchemaBoolean.FALSE
            schema.ifSchema shouldBe JsonSchemaBoolean.TRUE
            schema.thenSchema.shouldBeInstanceOf<JsonSchemaObject>()
            schema.elseSchema.shouldBeInstanceOf<JsonSchemaObject>()
            schema.dependentSchemas.keys
                .toList()
                .shouldContainExactly("a")
            schema.prefixItems shouldHaveSize 1
            schema.items
                .shouldBeInstanceOf<JsonSchemaObject>()
                .types
                .shouldContainExactly(JsonSchemaType.String)
            schema.contains.shouldBeInstanceOf<JsonSchemaObject>().const shouldBe yaml("1")
            schema.properties.keys
                .toList()
                .shouldContainExactly("b", "a")
            schema.properties["a"] shouldBe JsonSchemaBoolean.TRUE
            schema.properties["missing"] shouldBe null
            schema.properties.containsKey("b") shouldBe true
            schema.patternProperties.keys
                .toList()
                .shouldContainExactly("^x")
            schema.additionalProperties shouldBe JsonSchemaBoolean.FALSE
            schema.propertyNames.shouldBeInstanceOf<JsonSchemaObject>().maxLength shouldBe NAME_LENGTH
            schema.unevaluatedItems shouldBe JsonSchemaBoolean.FALSE
            schema.unevaluatedProperties shouldBe JsonSchemaBoolean.FALSE
            schema.types.shouldContainExactly(JsonSchemaType.Object, JsonSchemaType.Null)
            schema.enum.orEmpty() shouldHaveSize 2
            schema.multipleOf shouldBe JsonSchemaNumber.parseOrNull("0.5")
            schema.maximum shouldBe schema.number("maximum")
            schema.exclusiveMaximum shouldBe schema.number("exclusiveMaximum")
            schema.minimum shouldBe schema.number("minimum")
            schema.exclusiveMinimum shouldBe schema.number("exclusiveMinimum")
            schema.maxLength shouldBe schema.count("maxLength")
            schema.minLength shouldBe schema.count("minLength")
            schema.pattern shouldBe "^a"
            schema.maxItems shouldBe schema.count("maxItems")
            schema.minItems shouldBe schema.count("minItems")
            schema.isUniqueItems shouldBe true
            schema.maxContains shouldBe schema.count("maxContains")
            schema.minContains shouldBe schema.count("minContains")
            schema.maxProperties shouldBe schema.count("maxProperties")
            schema.minProperties shouldBe schema.count("minProperties")
            schema.required.shouldContainExactly("a", "b")
            schema.dependentRequired["a"].shouldNotBe(null)
            schema.title shouldBe "Full"
            schema.description shouldBe "Every keyword"
            schema.default shouldBe yaml("{}")
            schema.isDeprecated shouldBe true
            schema.isReadOnly shouldBe true
            schema.isWriteOnly shouldBe true
            schema.examples shouldBe listOf(yaml("1"))
            schema.format shouldBe "date"
            schema.contentEncoding shouldBe "base64"
            schema.contentMediaType shouldBe "application/json"
            schema.contentSchema shouldBe JsonSchemaBoolean.TRUE
            schema.extensions.keys
                .toList()
                .shouldContainExactly("x-requires-restart", "definitions")
            schema.keyword("x-requires-restart") shouldBe yamlScalar(true)
            schema.keywords.first() shouldBe $$"$id"
        }

        test("leaves out what the schema does not have") {
            val schema = parsed("{}") as JsonSchemaObject

            schema.types.shouldBeEmpty()
            schema.required.shouldBeEmpty()
            schema.properties.shouldBeEmpty()
            schema.dependentRequired.shouldBeEmpty()
            schema.enum shouldBe null
            schema.maximum shouldBe null
            schema.isDeprecated shouldBe false
            schema.extensions.shouldBeEmpty()
        }

        test("keeps the node it was read from") {
            val node = yaml(FULL)
            val schema = JsonSchemaNode.of(node) as JsonSchemaParsing.Parsed

            schema.schema.toYaml() shouldBe node
            schema.schema shouldBe parsed(FULL)
            schema.schema.hashCode() shouldBe parsed(FULL).hashCode()
            schema.toString() shouldContain "Parsed"
            schema.schema.toString() shouldBe "JsonSchemaObject(keywords=58)"
            JsonSchemaBoolean.of(true).toYaml() shouldBe yamlScalar(true)
            JsonSchemaBoolean.TRUE.toString() shouldBe "JsonSchemaBoolean(true)"
            JsonSchemaBoolean.TRUE.hashCode() shouldBe true.hashCode()
        }

        test("refuses keywords of the wrong shape") {
            val wrong = """{"minimum": "a", "maxLength": -1, "type": ["string", "string"], "required": [1], """ +
                """"uniqueItems": 1, "title": 2, "enum": 3, "dependentRequired": {"a": 1}, "multipleOf": 0, """ +
                """"allOf": [], "properties": [], "not": 1, "type2": 1}"""
            val codes = problemsOf(wrong).toSet()

            codes shouldBe setOf(INVALID_KEYWORD, NOT_A_SCHEMA)
            problemsOf("""{"type": "nothing"}""").shouldContainExactly(INVALID_KEYWORD)
            problemsOf("""{"type": []}""").shouldContainExactly(INVALID_KEYWORD)
            problemsOf("""{"dependentRequired": []}""").shouldContainExactly(INVALID_KEYWORD)
            problemsOf("[1]").shouldContainExactly(NOT_A_SCHEMA)
            problemsOf("text").shouldContainExactly(NOT_A_SCHEMA)
            problemsOf("a: [").shouldContainExactly("kaml.schema.unreadable-text")
            problemsOf("{1: a, \"1\": b}").shouldContainExactly(INVALID_KEYWORD)
        }

        test("refuses a schema past its limits") {
            problemsOf("{not: {not: {}}}", jsonSchemaLimits { maximumSchemaDepth = 1 })
                .shouldContainExactly("kaml.schema.too-deep")
            problemsOf("{a: 1}", jsonSchemaLimits { maximumSchemaNodes = 1L })
                .shouldContainExactly("kaml.schema.too-many-nodes")
            val atLimit = parsed("{a: 1}", jsonSchemaLimits { maximumSchemaNodes = NAME_LENGTH })

            atLimit.shouldBeInstanceOf<JsonSchemaObject>().extensions.size shouldBe 1
        }

        test("lists the entries of its maps in order") {
            val schema = parsed("{properties: {z: true, a: false}}") as JsonSchemaObject
            val entries = schema.properties.entries.map { entry -> entry.key to entry.value }

            entries.shouldContainExactly("z" to JsonSchemaBoolean.TRUE, "a" to JsonSchemaBoolean.FALSE)
            schema.properties.size shouldBe 2
            (schema.toYaml() as YamlNode.Mapping).entries shouldHaveSize 1
        }
    }
})
