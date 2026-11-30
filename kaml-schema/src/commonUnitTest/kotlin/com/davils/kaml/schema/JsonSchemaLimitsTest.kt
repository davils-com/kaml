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

import com.davils.kaml.schema.fixture.RecordingLoader
import com.davils.kaml.schema.fixture.yaml
import com.davils.kore.core.validation.report.ValidationException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain

private const val SEARCH_CEILING: Int = 10_000
private const val TYPE_STRING: String = """{"type": "string"}"""
private const val LIMIT_EXCEEDED: String = "LimitExceeded"
private const val VALID: String = "valid"
private const val CHAIN_LENGTH: Int = 5
private const val NESTING: Int = 6
private const val NUMBER: String = "123456789"
private const val TYPE_STRING_NODES: Long = 3L
private const val PATTERN_LENGTH: Int = 4
private const val ERRORS: Int = 3
private const val THREE_ERRORS: String = "[1, 2, 3]"
private const val TINY_BUDGET: Long = 3L
private const val TOO_MANY_RESOURCES: String = "kaml.schema.too-many-resources"
private const val PATTERN_TOO_LARGE: String = "kaml.schema.pattern-too-large"

private fun registryWith(configure: JsonSchemaLimitsBuilder.() -> Unit): JsonSchemaRegistry {
    val chosen = jsonSchemaLimits(configure = configure)
    return jsonSchemaRegistry { limits = chosen }
}

private fun codesOf(reading: JsonSchemaReading): List<String> = when (reading) {
    is JsonSchemaReading.Invalid -> reading.problems.map { problem -> problem.code.value }
    is JsonSchemaReading.Read -> reading.schema.problems.map { problem -> problem.code.value }
    is JsonSchemaReading.Unresolved -> listOf("unresolved")
}

private fun compiled(registry: JsonSchemaRegistry, schema: String): JsonSchema =
    (registry.parse(schema) as JsonSchemaReading.Read).schema

private fun outcomeOf(registry: JsonSchemaRegistry, schema: String, instance: String): String {
    val result = compiled(registry, schema).validate(yaml(instance))
    val code = result.errors.firstOrNull()?.code
    return code?.name ?: VALID
}

private fun lowestPassing(check: (Int) -> Boolean): Int = (1..SEARCH_CEILING).first(check)

private fun nestedItems(depth: Int): String = """{"items": """.repeat(depth) + "true" + "}".repeat(depth)

private fun nestedArray(depth: Int): String = "[".repeat(depth) + "]".repeat(depth)

private fun referenceChain(length: Int): String {
    val definitions = (0 until length).joinToString(", ") { index ->
        $$""""d$$index": {"$ref": "#/$defs/d$${index + 1}"}"""
    }
    return $$"""{"$ref": "#/$defs/d0", "$defs": {$$definitions, "d$$length": {"type": "integer"}}}"""
}

class JsonSchemaLimitsTest : FunSpec({
    context("presets and configuration") {
        test("start from the defaults and keep every value within its ceiling") {
            val untrusted = JsonSchemaLimits.Untrusted

            untrusted.maximumSchemaNodes shouldBe JsonSchemaLimitsBuilder.DEFAULT_SCHEMA_NODES
            untrusted.maximumEvaluationSteps shouldBe JsonSchemaLimitsBuilder.DEFAULT_EVALUATION_STEPS
            JsonSchemaLimits.Relaxed.maximumSchemaDepth shouldBe JsonSchemaLimits.HARD_SCHEMA_DEPTH
            JsonSchemaLimits.Relaxed shouldNotBe untrusted
            jsonSchemaLimits(JsonSchemaLimits.Relaxed) {} shouldBe JsonSchemaLimits.Relaxed
            jsonSchemaLimits {} shouldBe untrusted
            jsonSchemaLimits {}.hashCode() shouldBe untrusted.hashCode()
            untrusted.toString() shouldContain "maximumErrors=100"
        }

        test("refuse a value below 1 and one above its ceiling") {
            val exception = shouldThrow<ValidationException> {
                jsonSchemaLimits {
                    maximumErrors = 0
                    maximumEvaluationDepth = JsonSchemaLimits.HARD_EVALUATION_DEPTH + 1
                }
            }
            val codes = exception.report.violations.map { violation -> violation.code.value }

            codes.shouldContainExactlyInAnyOrder("kaml.schema.not-positive", "kaml.schema.above-hard-limit")
        }

        test("cannot change after the block was built") {
            val builder = JsonSchemaLimitsBuilder()
            builder.build()

            shouldThrow<IllegalStateException> { builder.maximumErrors = 1 }
        }
    }

    context("reading") {
        test("refuses a schema past its node limit and reads one at it") {
            val atLimit = registryWith { maximumSchemaNodes = TYPE_STRING_NODES }
            val pastLimit = registryWith { maximumSchemaNodes = TYPE_STRING_NODES - 1L }

            codesOf(atLimit.parse(TYPE_STRING)).shouldBeEmpty()
            codesOf(pastLimit.parse(TYPE_STRING)).shouldContainExactly("kaml.schema.too-many-nodes")
        }

        test("refuses a schema past its depth limit and reads one at it") {
            val schema = nestedItems(NESTING)
            val depth = yaml(schema).depth

            codesOf(registryWith { maximumSchemaDepth = depth }.parse(schema)).shouldBeEmpty()
            val pastLimit = registryWith { maximumSchemaDepth = depth - 1 }

            codesOf(pastLimit.parse(schema)).shouldContainExactly("kaml.schema.too-deep")
        }

        test("refuses a schema that needs more documents than its limit") {
            val common = "https://example.com/c.json"
            val atLimit = jsonSchemaRegistry {
                limits = jsonSchemaLimits { maximumResources = 2 }
                resource(common, yaml("{}"))
            }
            val pastLimit = jsonSchemaRegistry {
                limits = jsonSchemaLimits { maximumResources = 1 }
                resource(common, yaml("{}"))
            }

            codesOf(atLimit.parse("{}")).shouldBeEmpty()
            codesOf(pastLimit.parse("{}")).shouldContainExactly(TOO_MANY_RESOURCES)
        }

        test("stops asking the loader at its document limit") {
            val loader = RecordingLoader(mapOf("https://example.com/a.json" to "{}"))
            val registry = jsonSchemaRegistry {
                limits = jsonSchemaLimits { maximumResources = 1 }
                this.loader = loader
            }
            val reading = registry.load(yaml($$"""{"$ref": "https://example.com/a.json"}"""))

            codesOf(reading).shouldContainExactly(TOO_MANY_RESOURCES)
            loader.requests.shouldBeEmpty()
        }

        test("reports a pattern past its length or size limit as a problem") {
            val pattern = """{"pattern": "abcd"}"""
            val size = lowestPassing { size ->
                val registry = registryWith { maximumRegexpSize = size }
                codesOf(registry.parse(pattern)).isEmpty()
            }
            val tooSmall = registryWith { maximumRegexpSize = size - 1 }

            codesOf(registryWith { maximumRegexpLength = PATTERN_LENGTH }.parse(pattern)).shouldBeEmpty()
            codesOf(registryWith { maximumRegexpLength = PATTERN_LENGTH - 1 }.parse(pattern))
                .shouldContainExactly(PATTERN_TOO_LARGE)
            codesOf(tooSmall.parse(pattern)).shouldContainExactly(PATTERN_TOO_LARGE)
        }

        test("refuses a number of a schema past its length limit") {
            val schema = """{"minimum": $NUMBER}"""

            codesOf(registryWith { maximumNumberLength = NUMBER.length }.parse(schema)).shouldBeEmpty()
            codesOf(registryWith { maximumNumberLength = NUMBER.length - 1 }.parse(schema))
                .shouldContainExactly("kaml.schema.invalid-keyword")
        }
    }

    context("validation") {
        test("stops at its depth limit") {
            val schema = nestedItems(NESTING)
            val instance = nestedArray(NESTING + 1)
            val depth = lowestPassing { limit ->
                outcomeOf(
                    registry = registryWith { maximumEvaluationDepth = limit },
                    schema = schema,
                    instance = instance,
                ) == VALID
            }

            outcomeOf(
                registry = registryWith { maximumEvaluationDepth = depth - 1 },
                schema = schema,
                instance = instance,
            ) shouldBe LIMIT_EXCEEDED
        }

        test("stops after its reference hops and on a reference to itself") {
            val schema = referenceChain(CHAIN_LENGTH)

            outcomeOf(
                registry = registryWith { maximumReferenceHops = CHAIN_LENGTH + 1 },
                schema = schema,
                instance = "1",
            ) shouldBe VALID
            outcomeOf(
                registry = registryWith { maximumReferenceHops = CHAIN_LENGTH },
                schema = schema,
                instance = "1",
            ) shouldBe LIMIT_EXCEEDED
            outcomeOf(
                registry = JsonSchemaRegistry.Default,
                schema = $$"""{"$ref": "#"}""",
                instance = "1",
            ) shouldBe LIMIT_EXCEEDED
        }

        test("stops at its step limit") {
            val schema = """{"properties": {"a": {"type": "string"}, "b": {"minimum": 0}}, "uniqueItems": true}"""
            val instance = "{a: x, b: 1}"
            val steps = lowestPassing { limit ->
                outcomeOf(
                    registry = registryWith { maximumEvaluationSteps = limit.toLong() },
                    schema = schema,
                    instance = instance,
                ) == VALID
            }

            outcomeOf(
                registry = registryWith { maximumEvaluationSteps = steps - 1L },
                schema = schema,
                instance = instance,
            ) shouldBe LIMIT_EXCEEDED
        }

        test("keeps errors up to its limit and says when it dropped some") {
            val schema = """{"items": {"type": "string"}}"""
            val atLimit = compiled(registryWith { maximumErrors = ERRORS }, schema).validate(yaml(THREE_ERRORS))
            val pastLimit = compiled(registryWith { maximumErrors = ERRORS - 1 }, schema).validate(yaml(THREE_ERRORS))

            atLimit.isTruncated shouldBe false
            atLimit.errors shouldHaveSize ERRORS
            pastLimit.isTruncated shouldBe true
            pastLimit.errors shouldHaveSize ERRORS - 1
        }

        test("does not compare a number of an instance past its length limit") {
            val schema = """{"minimum": 0}"""

            outcomeOf(
                registry = registryWith { maximumNumberLength = NUMBER.length },
                schema = schema,
                instance = NUMBER,
            ) shouldBe VALID
            outcomeOf(
                registry = registryWith { maximumNumberLength = NUMBER.length - 1 },
                schema = schema,
                instance = NUMBER,
            ) shouldBe LIMIT_EXCEEDED
        }

        test("stops a quadratic multipleOf at its step limit") {
            val digits = "7".repeat(NESTING * NESTING)
            val schema = """{"multipleOf": 0.$digits}"""
            val registry = registryWith { maximumEvaluationSteps = NESTING.toLong() }

            outcomeOf(registry = registry, schema = schema, instance = digits) shouldBe LIMIT_EXCEEDED
        }

        test("stops unique items, enum, const and patterns at its step limit") {
            val registry = registryWith { maximumEvaluationSteps = TINY_BUDGET }
            val pair = "[1, 2]"

            outcomeOf(
                registry = registry,
                schema = """{"uniqueItems": true}""",
                instance = "[$pair, $pair]",
            ) shouldBe LIMIT_EXCEEDED
            outcomeOf(registry = registry, schema = """{"enum": [$pair]}""", instance = pair) shouldBe LIMIT_EXCEEDED
            outcomeOf(registry = registry, schema = """{"const": $pair}""", instance = pair) shouldBe LIMIT_EXCEEDED
            outcomeOf(
                registry = registry,
                schema = """{"pattern": "a"}""",
                instance = "b".repeat(NESTING),
            ) shouldBe LIMIT_EXCEEDED
        }
    }
})
