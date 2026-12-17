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
package com.davils.kaml.schema.evaluate

import com.davils.kaml.core.node.YamlEntry
import com.davils.kaml.core.node.yamlMapping
import com.davils.kaml.core.node.yamlScalar
import com.davils.kaml.schema.fixture.EVALUATION_DEPTH
import com.davils.kaml.schema.fixture.deepNot
import com.davils.kaml.schema.fixture.deepSequences
import com.davils.kaml.schema.fixture.nested
import com.davils.kaml.schema.fixture.onWorker
import com.davils.kaml.schema.fixture.relaxedSchemaOf
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class EvaluatorDepthTest : FunSpec({
    context("a validation as deep as the hard evaluation depth, run on a worker thread") {
        test("validates nested items down to the bottom of the instance") {
            val leaf = yamlMapping(listOf(YamlEntry(key = yamlScalar("type"), value = yamlScalar("integer"))))
            val schema = relaxedSchemaOf(nested(keyword = "items", levels = EVALUATION_DEPTH, leaf = leaf))
            val instance = deepSequences(levels = EVALUATION_DEPTH, leaf = yamlScalar(1))

            onWorker { schema?.run { validate(instance).isValid } } shouldBe true
        }

        test("stops a deeper chain of subschemas as undecided") {
            val schema = relaxedSchemaOf(deepNot())

            onWorker { schema?.run { validate(yamlScalar(1)).isUndecided } } shouldBe true
        }
    }
})
