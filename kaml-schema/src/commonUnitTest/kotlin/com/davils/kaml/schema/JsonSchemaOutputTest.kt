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
import com.davils.kaml.schema.fixture.schemaOf
import com.davils.kaml.schema.fixture.yaml
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.types.shouldBeInstanceOf

private const val ERRORS: String = "errors"

class JsonSchemaOutputTest : FunSpec({
    context("detailed output") {
        test("keeps an error of the root schema at the top") {
            val result = schemaOf("false").validate(yaml("1"))
            val output = result.output(JsonSchemaOutputFormat.Detailed)

            output[ERRORS].shouldBeInstanceOf<YamlNode.Sequence>().items shouldHaveSize 1
        }

        test("nests the errors of a combinator below it") {
            val schema = schemaOf("""{"anyOf": [{"type": "string"}, {"type": "boolean"}]}""")
            val output = schema.validate(yaml("1")).output(JsonSchemaOutputFormat.Detailed)
            val top = output[ERRORS].shouldBeInstanceOf<YamlNode.Sequence>().items.single()

            top[ERRORS].shouldBeInstanceOf<YamlNode.Sequence>().items shouldHaveSize 2
        }
    }
})
