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

import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.get
import com.davils.kaml.core.node.string
import com.davils.kaml.core.syntax.YamlSyntaxTree
import com.davils.kaml.document.pointer.JsonPointer
import com.davils.kaml.schema.fixture.accepts
import com.davils.kaml.schema.fixture.schemaOf
import com.davils.kaml.schema.fixture.yaml
import com.davils.kaml.schema.model.JsonSchemaType
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf

private const val SERVER: String = """
type: object
properties:
  host: {type: string, description: The host name}
  port: {type: integer, minimum: 1, maximum: 65535, default: 8080}
  mode: {enum: [fast, safe], title: Mode, deprecated: true}
required: [host]
additionalProperties: false
"""
private const val PORT_LOCATION: String = "/port"
private const val DATE_FORMAT: String = "{format: date}"
private const val NOT_A_DATE: String = "not a date"
private const val ERRORS: String = "errors"
private const val SERVER_KEYWORDS: Int = 4
private const val UNSUPPORTED: String = """{"pattern": "(?=a)"}"""

class JsonSchemaTest : FunSpec({
    val server = schemaOf(SERVER)

    context("validation") {
        test("accepts a valid document") {
            server.accepts("host: example.com\nport: 443") shouldBe true
        }

        test("reports every error with its locations") {
            val result = server.validate(yaml("port: 70000\nextra: 1"))

            result.isValid shouldBe false
            result.isUndecided shouldBe false
            result.isTruncated shouldBe false
            result.errors.map { error -> error.code }.shouldContainExactly(
                JsonSchemaErrorCode.Maximum,
                JsonSchemaErrorCode.FalseSchema,
                JsonSchemaErrorCode.Required,
            )
            val maximum = result.errors.first()
            maximum.instanceLocation.text shouldBe PORT_LOCATION
            maximum.keywordLocation.text shouldBe "/properties/port/maximum"
            maximum.absoluteKeywordLocation shouldBe "kaml:/schema#/properties/port/maximum"
            maximum.code.keyword shouldBe "maximum"
        }

        test("follows references through the keyword location") {
            val schema = schemaOf($$"""{"$defs": {"p": {"minimum": 1}}, "$ref": "#/$defs/p"}""")
            val error = schema.validate(yaml("0")).errors.single()

            error.keywordLocation.text shouldBe $$"/$ref/minimum"
            error.absoluteKeywordLocation shouldBe $$"kaml:/schema#/$defs/p/minimum"
        }

        test("compares numbers exactly") {
            val tenth = schemaOf("multipleOf: 0.1")
            val big = schemaOf("maximum: 18446744073709551615")

            tenth.accepts("0.3") shouldBe true
            tenth.accepts("0.35") shouldBe false
            big.accepts("18446744073709551615") shouldBe true
            big.accepts("18446744073709551616") shouldBe false
            big.accepts("0xFFFFFFFFFFFFFFFF") shouldBe true
            big.accepts("0x10000000000000000") shouldBe false
        }

        test("orders infinities and refuses not-a-number against every bound") {
            val bounded = schemaOf("{minimum: 0, maximum: 10}")
            val integral = schemaOf("{type: integer}")

            bounded.accepts(".inf") shouldBe false
            bounded.accepts("-.inf") shouldBe false
            bounded.accepts(".nan") shouldBe false
            schemaOf("{minimum: 0}").accepts(".inf") shouldBe true
            schemaOf("{multipleOf: 2}").accepts(".inf") shouldBe false
            integral.accepts("1.0") shouldBe true
            integral.accepts("1.5") shouldBe false
            integral.accepts("0o17") shouldBe true
        }

        test("reads YAML types as the JSON data model") {
            val text = schemaOf("{type: string}")

            text.accepts("!!str 12") shouldBe true
            text.accepts("12") shouldBe false
            text.accepts("2001-12-14") shouldBe true
            schemaOf("{type: [\"null\", boolean]}").accepts("~") shouldBe true
            schemaOf("{type: object, propertyNames: {pattern: \"^[0-9]+$\"}}").accepts("1: a") shouldBe true
        }

        test("is undecided at a pattern that cannot run, also under not") {
            val schema = schemaOf(UNSUPPORTED)
            val negated = schemaOf("""{"not": $UNSUPPORTED}""")
            val result = schema.validate(yaml("a"))

            schema.problems.map { problem -> problem.code }.shouldContainExactly(
                JsonSchemaViolationCodes.UNSUPPORTED_PATTERN,
            )
            result.isUndecided shouldBe true
            result.errors.single().code shouldBe JsonSchemaErrorCode.UnsupportedPattern
            negated.validate(yaml("a")).isUndecided shouldBe true
            schemaOf("""{"anyOf": [true, $UNSUPPORTED]}""").validate(yaml("a")).isUndecided shouldBe true
            schemaOf("""{"patternProperties": {"(?=a)": true}}""").accepts("{}") shouldBe true
            schemaOf("""{"patternProperties": {"(?=a)": true}}""").validate(yaml("a: 1")).isUndecided shouldBe true
            schemaOf("""{"patternProperties": {"(?=a)": true}, "additionalProperties": false}""")
                .validate(yaml("a: 1"))
                .isUndecided shouldBe true
        }

        test("asserts formats when the registry asks for it") {
            val asserting = jsonSchemaRegistry { isFormatAsserted = true }

            val annotated = schemaOf(DATE_FORMAT)
            val asserted = schemaOf(DATE_FORMAT, asserting)
            val unknown = schemaOf("{format: unknown-format}", asserting)

            annotated.accepts(NOT_A_DATE) shouldBe true
            asserted.accepts(NOT_A_DATE) shouldBe false
            asserted.accepts("2024-02-29") shouldBe true
            unknown.accepts("x") shouldBe true
            unknown.isFormatAsserted shouldBe true
        }
    }

    context("output formats") {
        val result = server.validate(yaml("port: 0"))

        test("write only whether the value is valid as a flag") {
            result.output(JsonSchemaOutputFormat.Flag)["valid"].string() shouldBe "false"
            val valid = server.validate(yaml("host: a"))

            valid.output(JsonSchemaOutputFormat.Flag)[ERRORS] shouldBe null
        }

        test("write every error flat as basic") {
            val errors = result.output(JsonSchemaOutputFormat.Basic)[ERRORS].shouldBeInstanceOf<YamlNode.Sequence>()
            val first = errors.items.first()

            errors.items shouldHaveSize 2
            first["instanceLocation"].string() shouldBe PORT_LOCATION
            first["error"].string().orEmpty() shouldContain "minimum"
        }

        test("nest errors below the keywords that applied them as detailed") {
            val nested = schemaOf("""{"allOf": [{"properties": {"a": {"type": "string"}}}]}""")
            val output = nested.validate(yaml("a: 1")).output(JsonSchemaOutputFormat.Detailed)
            val top = output[ERRORS].shouldBeInstanceOf<YamlNode.Sequence>().items.single()

            top["keywordLocation"].string() shouldBe "/allOf/0/properties/a/type"
        }
    }

    context("diagnostics on the syntax tree") {
        test("place an error on the value it is about") {
            val text = "host: a\nport: 0\n"
            val diagnostics = server.validate(YamlSyntaxTree.parse(text))
            val diagnostic = diagnostics.single()

            text.substring(startIndex = diagnostic.range.start, endIndex = diagnostic.range.end) shouldBe "0"
            diagnostic.error.code shouldBe JsonSchemaErrorCode.Minimum
        }

        test("place a missing key on its mapping") {
            val diagnostics = server.validate(YamlSyntaxTree.parse("port: 1\n"))

            diagnostics.single().error.code shouldBe JsonSchemaErrorCode.Required
            diagnostics.single().range.start shouldBe 0
        }

        test("report a document that does not exist or does not parse") {
            val missing = server.validate(YamlSyntaxTree.parse("host: a\n"), document = 1).single()
            val broken = server.validate(YamlSyntaxTree.parse("host: [\n")).single()

            missing.error.code shouldBe JsonSchemaErrorCode.UnreadableDocument
            broken.error.code shouldBe JsonSchemaErrorCode.UnreadableDocument
            server.validate(YamlSyntaxTree.parse("host: a\n")).shouldBeEmpty()
        }
    }

    context("hints") {
        test("describe the root and a property") {
            val root = server.hintAt(JsonPointer.ROOT)
            val port = server.hintAt(JsonPointer.of(PORT_LOCATION.drop(1)))
            val mode = server.hintAt(JsonPointer.of("mode"))

            root.types.shouldContainExactly(JsonSchemaType.Object)
            root.properties.shouldContainExactly("host", "port", "mode")
            root.required.shouldContainExactly("host")
            root.descriptions.shouldContainExactly("host" to "The host name")
            port.default?.let { node -> (node as YamlNode.Scalar).value } shouldBe "8080"
            mode.isDeprecated shouldBe true
            mode.title shouldBe "Mode"
            mode.values shouldHaveSize 2
            server.hintAt(JsonPointer.of("host")).description shouldBe "The host name"
        }

        test("follow references, combinators, conditions, patterns and items") {
            val list = $$"""{"prefixItems": [{"type": "string"}], "items": {"$ref": "#/$defs/item"}}"""
            val definitions = $$""""$defs": {"item": {"type": "integer", "const": 1}}"""
            val conditions = """"if": true, "then": {"patternProperties": {"^x": {"title": "X"}}}, """ +
                """"else": {"additionalProperties": {"title": "Other"}}"""
            val schema = schemaOf("""{$definitions, "allOf": [{"properties": {"list": $list}}], $conditions}""")

            schema.hintAt(JsonPointer.of("list", "0")).types.shouldContainExactly(JsonSchemaType.String)
            schema.hintAt(JsonPointer.of("list", "1")).types.shouldContainExactly(JsonSchemaType.Integer)
            schema.hintAt(JsonPointer.of("xy")).title shouldBe "X"
            schema.hintAt(JsonPointer.of("other")).title shouldBe "Other"
            schema.hintAt(JsonPointer.of("list", "1")).values shouldHaveSize 1
            schema.hintAt(JsonPointer.of("none", "deeper")).types.shouldBeEmpty()
        }
    }

    context("text") {
        test("names the dialect and the URI") {
            server.toString() shouldBe "JsonSchema(dialect=Draft202012, uri=\"kaml:/schema\")"
            server.uri shouldBe JsonSchemaRegistry.DEFAULT_URI
            server.dialect shouldBe JsonSchemaDialect.Draft202012
            server.limits shouldBe JsonSchemaLimits.Untrusted
            server.node.shouldBeInstanceOf<YamlNode.Mapping>().entries shouldHaveSize SERVER_KEYWORDS
        }
    }
})
