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

import com.davils.kaml.schema.JsonSchemaLimits
import com.davils.kaml.schema.fixture.deepNot
import com.davils.kaml.schema.fixture.onWorker
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class JsonSchemaNodeDepthTest : FunSpec({
    context("a schema nested to the hard schema depth, read on a worker thread") {
        test("is read into the typed model") {
            val schema = deepNot()

            val parsing = onWorker { JsonSchemaNode.of(schema, JsonSchemaLimits.Relaxed) }

            (parsing is JsonSchemaParsing.Parsed) shouldBe true
        }
    }
})
