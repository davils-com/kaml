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

import com.davils.kaml.core.node.YamlEntry
import com.davils.kaml.core.node.yamlMapping
import com.davils.kaml.core.node.yamlScalar
import com.davils.kaml.core.node.yamlSequence
import com.davils.kaml.core.syntax.YamlSyntaxTree
import com.davils.kaml.document.pointer.JsonPointer
import com.davils.kaml.schema.fixture.hostileText
import com.davils.kaml.schema.fixture.schemaOf
import com.davils.kaml.schema.fixture.shouldBeSafeToShow
import com.davils.kaml.schema.fixture.yaml
import com.davils.kaml.schema.model.JsonSchemaNode
import com.davils.kaml.schema.model.JsonSchemaParsing
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldNotContain
import io.kotest.property.Arb
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll

private const val LONGEST: Int = 200
private const val PIECES: Int = 24
private const val SECRET: String = "s3cr3t-value"

private val schemaPieces: List<String> = listOf(
    "{", "}", "[", "]", ",", ":", " ", "\"type\"", "\"string\"", $$"\"$ref\"", "\"#\"", "\"items\"", "\"not\"",
    "\"pattern\"", "\"(a|b)*\"", "\"minimum\"", "1e999", "-0.5", "\"properties\"", "\"anyOf\"", "true", "false",
    $$"\"$defs\"", $$"\"$dynamicRef\"", "\"#x\"", $$"\"$dynamicAnchor\"", "\"x\"", "\"uniqueItems\"", "null",
)

class JsonSchemaSafetyTest : FunSpec({
    context("sinks") {
        test("escape every hostile text in errors, problems and their text") {
            checkAll(hostileText) { text ->
                val node = yamlMapping(
                    listOf(
                        YamlEntry(key = yamlScalar("required"), value = yamlSequence(listOf(yamlScalar(text)))),
                        YamlEntry(key = yamlScalar("pattern"), value = yamlScalar("^a")),
                    ),
                )
                val schema = (JsonSchemaRegistry.Default.read(node) as JsonSchemaReading.Read).schema
                val result = schema.validate(yaml("{}"))
                schema.validate(yamlScalar(text)).errors.forEach { error -> error.message.shouldBeSafeToShow() }
                val problem = JsonSchemaProblem(
                    code = JsonSchemaViolationCodes.INVALID_KEYWORD,
                    location = JsonPointer.of(text),
                    uri = text,
                    message = text,
                )

                result.errors.forEach { error ->
                    error.message.shouldBeSafeToShow()
                    error.toString().shouldBeSafeToShow()
                }
                problem.message.shouldBeSafeToShow()
                problem.toString().shouldBeSafeToShow()
                val unresolved = JsonSchemaReading.Unresolved(listOf(text))
                unresolved.toString().shouldBeSafeToShow()
            }
        }

        test("never show the value that failed") {
            val schema = schemaOf("""{"properties": {"token": {"maxLength": 3, "enum": ["a"], "const": "a"}}}""")
            val result = schema.validate(yaml("token: $SECRET"))

            result.errors.forEach { error -> error.message shouldNotContain SECRET }
            result.toString() shouldNotContain SECRET
        }
    }

    context("value types") {
        test("compare by their content") {
            val first = schemaOf("{minimum: 1}").validate(yaml("0"))
            val second = schemaOf("{minimum: 1}").validate(yaml("0"))
            val problem = JsonSchemaProblem(
                code = JsonSchemaViolationCodes.TOO_DEEP,
                location = JsonPointer.ROOT,
                uri = "u",
                message = "m",
            )

            first shouldBe second
            first.hashCode() shouldBe second.hashCode()
            first.errors.single() shouldBe second.errors.single()
            first.errors.single().hashCode() shouldBe second.errors.single().hashCode()
            first.toString() shouldBe "JsonSchemaResult(isValid=false, errors=1, isTruncated=false)"
            problem shouldBe JsonSchemaProblem(
                code = JsonSchemaViolationCodes.TOO_DEEP,
                location = JsonPointer.ROOT,
                uri = "u",
                message = "m",
            )
            problem.hashCode() shouldNotBe 0
            JsonSchemaLimitException("maximumErrors").message shouldBe
                "Building the schema needs more than the limit maximumErrors of JsonSchemaLimits allows"
        }

        test("compare diagnostics and hints by their content") {
            val schema = schemaOf("{type: object, properties: {a: {type: string}}}")
            val tree = YamlSyntaxTree.parse("a: 1\n")
            val first = schema.validate(tree).single()
            val hint = schema.hintAt(JsonPointer.ROOT)

            val second = schema.validate(tree).single()

            first shouldBe second
            first.hashCode() shouldBe second.hashCode()
            first.toString().shouldBeSafeToShow()
            hint shouldBe schema.hintAt(JsonPointer.ROOT)
            hint.hashCode() shouldBe schema.hintAt(JsonPointer.ROOT).hashCode()
            hint.toString() shouldBe "JsonSchemaHint(types=1, properties=1, required=0, values=0)"
        }
    }

    context("adversarial input") {
        test("never throws for any schema text and any instance") {
            checkAll(Arb.list(Arb.element(schemaPieces), 1..PIECES), Arb.string(0..LONGEST)) { pieces, instance ->
                val text = pieces.joinToString("")
                val reading = JsonSchemaRegistry.Default.parse(text)
                val schema = (reading as? JsonSchemaReading.Read)?.schema
                schema?.validate(yamlScalar(instance))
                schema?.validate(
                    yamlMapping(listOf(YamlEntry(key = yamlScalar(instance), value = yamlScalar(instance)))),
                )
                JsonSchemaNode.parse(text)
            }
        }

        test("never throws for random text as a schema") {
            checkAll(Arb.string(0..LONGEST)) { text ->
                JsonSchemaRegistry.Default.parse(text)
                (JsonSchemaNode.parse(text) as? JsonSchemaParsing.Parsed)?.run { schema.toYaml() }
            }
        }
    }
})
