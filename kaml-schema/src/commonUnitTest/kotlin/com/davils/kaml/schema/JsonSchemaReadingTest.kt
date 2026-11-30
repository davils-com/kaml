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
import com.davils.kaml.schema.fixture.accepts
import com.davils.kaml.schema.fixture.yaml
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf

private const val META: String = "https://example.com/meta.json"
private const val OTHER: String = "https://example.com/other.json"
private const val DRAFT_2020: String = "https://json-schema.org/draft/2020-12/schema"

class JsonSchemaReadingTest : FunSpec({
    context("loading") {
        test("upgrades a meta-schema that a later document refers to") {
            val loader = RecordingLoader(
                mapOf(
                    META to $$"""{"$schema": "$$DRAFT_2020", "type": "integer"}""",
                    OTHER to $$"""{"$ref": "$$META"}""",
                ),
            )
            val registry = jsonSchemaRegistry { this.loader = loader }
            val reading = registry.load(yaml($$"""{"$schema": "$$META", "$ref": "$$OTHER"}"""))
            val schema = reading.shouldBeInstanceOf<JsonSchemaReading.Read>().schema

            schema.accepts("1") shouldBe true
            schema.accepts("a") shouldBe false
            loader.requests.shouldContainExactly(OTHER, META)
        }

        test("reads a schema with more than one document as unreadable") {
            val reading = JsonSchemaRegistry.Default.parse("--- {}\n--- {}\n")

            reading
                .shouldBeInstanceOf<JsonSchemaReading.Invalid>()
                .problems
                .single()
                .code shouldBe
                JsonSchemaViolationCodes.UNREADABLE_TEXT
        }

        test("shows a compiled schema and the problems of an invalid one") {
            val read = JsonSchemaRegistry.Default.parse("{}").shouldBeInstanceOf<JsonSchemaReading.Read>()
            val invalid = JsonSchemaRegistry.Default.parse("[]").shouldBeInstanceOf<JsonSchemaReading.Invalid>()

            read.toString() shouldContain "Read(JsonSchema("
            invalid.toString() shouldContain "kaml.schema.not-a-schema"
        }
    }
})
