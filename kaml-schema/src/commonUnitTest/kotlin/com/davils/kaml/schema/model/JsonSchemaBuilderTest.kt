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

import com.davils.kaml.core.node.yamlScalar
import com.davils.kaml.schema.JsonSchemaReading
import com.davils.kaml.schema.JsonSchemaRegistry
import com.davils.kaml.schema.fixture.yaml
import com.davils.kore.core.validation.report.ValidationException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe

private const val NAME: String = "name"
private const val PORT: String = "port"
private const val HIGHEST_PORT: Long = 65_535L
private const val LONGEST_NAME: Int = 64
private const val RATIO: Double = 0.5

private fun codesOf(configure: JsonSchemaBuilder.() -> Unit): List<String> {
    val exception = shouldThrow<ValidationException> { jsonSchema(configure) }
    return exception.report.violations.map { violation -> violation.code.value }
}

class JsonSchemaBuilderTest : FunSpec({
    context("building") {
        test("writes every typed keyword") {
            val schema = jsonSchema {
                title = "Server"
                description = "A server"
                default = yaml("{}")
                isDeprecated = true
                isReadOnly = true
                isWriteOnly = true
                isClosed = true
                property(NAME, isRequired = true) {
                    string {
                        minLength = 1
                        maxLength = LONGEST_NAME
                        pattern = "^[a-z]+$"
                        format = "hostname"
                    }
                }
                property(PORT) { integer { range(1L..HIGHEST_PORT) } }
                property("ratio") {
                    number {
                        minimum = 0.0
                        maximum = 1.0
                        exclusiveMinimum = -RATIO
                        exclusiveMaximum = 1.0 + RATIO
                    }
                }
                property("tags") {
                    array {
                        minItems = 1
                        maxItems = 2
                        isUnique = true
                        items { string() }
                    }
                }
                property("mode") { values("fast", "safe") }
                property("step") { integer { multipleOf = 2L } }
                property("flag") {
                    boolean()
                    nullable()
                }
                oneOf { reference($$"#/$defs/shared") }
                anyOf { string() }
                definition("shared") { string() }
                keyword("x-requires-restart", yamlScalar(true))
            }

            schema.title shouldBe "Server"
            schema.description shouldBe "A server"
            schema.isDeprecated shouldBe true
            schema.isReadOnly shouldBe true
            schema.isWriteOnly shouldBe true
            schema.required.shouldContainExactly(NAME)
            schema.types.shouldContainExactly(JsonSchemaType.Object)
            schema.additionalProperties shouldBe JsonSchemaBoolean.FALSE
            schema.properties.keys
                .toList()
                .shouldContainExactly(NAME, PORT, "ratio", "tags", "mode", "step", "flag")
            (schema.properties.getValue(PORT) as JsonSchemaObject).maximum shouldBe JsonSchemaNumber.of(HIGHEST_PORT)
            (schema.properties.getValue("flag") as JsonSchemaObject)
                .types
                .shouldContainExactly(JsonSchemaType.Boolean, JsonSchemaType.Null)
            schema.extensions.keys
                .toList()
                .shouldContainExactly("x-requires-restart")
            schema.defs.keys
                .toList()
                .shouldContainExactly("shared")
        }

        test("builds a schema the registry compiles") {
            val schema = jsonSchema {
                property(PORT, isRequired = true) { integer { range(1L..HIGHEST_PORT) } }
                property(PORT, isRequired = true) { integer { minimum = 2L } }
            }
            val compiled = (JsonSchemaRegistry.Default.read(schema) as JsonSchemaReading.Read).schema

            compiled.validate(yaml("port: 2")).isValid shouldBe true
            compiled.validate(yaml("port: 1")).isValid shouldBe false
            compiled.validate(yaml("{}")).isValid shouldBe false
            schema.required.shouldContainExactly(PORT)
        }

        test("allows two types when two typed blocks are called") {
            val schema = jsonSchema {
                string()
                string()
                integer()
            }

            schema.types.shouldContainExactly(JsonSchemaType.String, JsonSchemaType.Integer)
        }
    }

    context("validation") {
        test("refuses inverted ranges and patterns that cannot run") {
            val codes = codesOf {
                string {
                    minLength = 2
                    maxLength = 1
                    pattern = "(?=a)"
                }
                property("inner") {
                    integer {
                        minimum = 2L
                        maximum = 1L
                    }
                }
            }

            codes.shouldContainExactlyInAnyOrder(
                "kaml.schema.invalid-range",
                "kaml.schema.unsupported-pattern",
                "kaml.schema.invalid-range",
            )
        }

        test("refuses typed and reserved keywords and keywords of the wrong shape") {
            codesOf { keyword("minimum", yamlScalar(1)) }.shouldContainExactly("kaml.schema.reserved-keyword")
            codesOf { property("a") { keyword($$"$ref", yamlScalar("#")) } }
                .shouldContainExactly("kaml.schema.reserved-keyword")
            codesOf { number { minimum = Double.NaN } }.shouldContainExactly("kaml.schema.invalid-keyword")
            codesOf { integer { multipleOf = 0L } }.shouldContainExactly("kaml.schema.invalid-keyword")
        }
    }
})
