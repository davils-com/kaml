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

import com.davils.kaml.core.syntax.YamlSyntaxTree
import com.davils.kaml.document.pointer.JsonPointer
import com.davils.kaml.schema.fixture.RecordingLoader
import com.davils.kaml.schema.fixture.schemaOf
import com.davils.kaml.schema.fixture.yaml
import com.davils.kaml.schema.model.JsonSchemaBoolean
import com.davils.kaml.schema.model.JsonSchemaNumber
import com.davils.kaml.schema.model.JsonSchemaObject
import com.davils.kaml.schema.model.jsonSchema
import com.davils.kore.core.validation.report.ValidationException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain

private const val OTHER: String = "other"

class JsonSchemaEqualityTest : FunSpec({
    context("value types") {
        test("are not equal to values of another type") {
            val schema = schemaOf("{type: object, properties: {a: {type: string}}}")
            val result = schema.validate(yaml("a: 1"))
            val diagnostic = schema.validate(YamlSyntaxTree.parse("a: 1\n")).single()
            val problem = JsonSchemaProblem(
                code = JsonSchemaViolationCodes.TOO_DEEP,
                location = JsonPointer.ROOT,
                uri = OTHER,
                message = OTHER,
            )
            val values: List<Any> = listOf(
                result,
                result.errors.single(),
                diagnostic,
                problem,
                schema.hintAt(JsonPointer.ROOT),
                JsonSchemaLimits.Untrusted,
                JsonSchemaBoolean.TRUE,
                checkNotNull(JsonSchemaNumber.parseOrNull("1")),
                jsonSchema {},
            )

            values.forEach { value -> value.equals(OTHER) shouldBe false }
            JsonSchemaBoolean.TRUE shouldNotBe JsonSchemaBoolean.FALSE
            jsonSchema {} shouldBe jsonSchema {}
            jsonSchema {}.hashCode() shouldBe jsonSchema {}.hashCode()
            jsonSchema { title = OTHER } shouldNotBe jsonSchema {}
        }

        test("answer whether a map of the model holds a key") {
            val schema = jsonSchema { property(OTHER) { string() } }

            schema.properties.containsKey(OTHER) shouldBe true
            schema.properties.containsKey("missing") shouldBe false
        }
    }

    context("builders") {
        test("leave out every keyword that is not set") {
            val schema = jsonSchema {
                number()
                array()
                property("list") { array { items { boolean() } } }
            }

            (schema.properties.getValue("list") as JsonSchemaObject).items shouldNotBe null
            schema.minimum shouldBe null
            schema.isUniqueItems shouldBe false
        }

        test("refuse a keyword that starts with a dollar") {
            val report = JsonSchemaRegistryBuilder().validate()

            report.isValid shouldBe true
            shouldThrowReserved()
        }
    }

    context("registry text") {
        test("says whether it has a loader") {
            jsonSchemaRegistry { loader = RecordingLoader() }.toString() shouldContain "hasLoader=true"
        }
    }
})

private fun shouldThrowReserved() {
    val exception = shouldThrow<ValidationException> { jsonSchema { keyword("\$comment2", yaml("1")) } }

    val violation = exception.report.violations.single()

    violation.code.value shouldBe "kaml.schema.reserved-keyword"
}
