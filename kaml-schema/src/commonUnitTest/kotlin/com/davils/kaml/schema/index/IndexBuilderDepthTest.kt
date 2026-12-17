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
package com.davils.kaml.schema.index

import com.davils.kaml.core.node.YamlEntry
import com.davils.kaml.core.node.yamlMapping
import com.davils.kaml.core.node.yamlScalar
import com.davils.kaml.schema.fixture.SCHEMA_DEPTH
import com.davils.kaml.schema.fixture.deepNot
import com.davils.kaml.schema.fixture.onWorker
import com.davils.kaml.schema.fixture.relaxedSchemaOf
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class IndexBuilderDepthTest : FunSpec({
    context("a schema nested to the hard schema depth, compiled on a worker thread") {
        test("is indexed") {
            val schema = deepNot()

            (onWorker { relaxedSchemaOf(schema) } != null) shouldBe true
        }

        test("compiles a pattern whose groups nest as deep") {
            val pattern = "(a".repeat(SCHEMA_DEPTH) + ")".repeat(SCHEMA_DEPTH)
            val schema = yamlMapping(listOf(YamlEntry(key = yamlScalar("pattern"), value = yamlScalar(pattern))))

            val compiled = onWorker { relaxedSchemaOf(schema) }

            compiled?.run { validate(yamlScalar("a".repeat(SCHEMA_DEPTH))).isValid } shouldBe true
        }
    }
})
