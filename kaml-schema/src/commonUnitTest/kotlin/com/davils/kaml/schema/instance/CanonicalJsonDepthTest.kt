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
package com.davils.kaml.schema.instance

import com.davils.kaml.core.limit.YamlLimits
import com.davils.kaml.core.node.YamlEntry
import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.yamlMapping
import com.davils.kaml.core.node.yamlScalar
import com.davils.kaml.core.node.yamlSequence
import com.davils.kaml.schema.fixture.deepSequences
import com.davils.kaml.schema.fixture.onWorker
import com.davils.kaml.schema.fixture.relaxedSchemaOf
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

private const val ITEM_DEPTH: Int = YamlLimits.HARD_DEPTH - 1

private fun uniqueItems(): YamlNode =
    yamlMapping(listOf(YamlEntry(key = yamlScalar("uniqueItems"), value = yamlScalar(true))))

class CanonicalJsonDepthTest : FunSpec({
    context("items one level below the hard depth, compared for uniqueness on a worker thread") {
        test("are told apart by their canonical text") {
            val schema = relaxedSchemaOf(uniqueItems())
            val first = deepSequences(levels = ITEM_DEPTH, leaf = yamlScalar("a"))
            val second = deepSequences(levels = ITEM_DEPTH, leaf = yamlScalar("b"))

            onWorker { schema?.run { validate(yamlSequence(listOf(first, second))).isValid } } shouldBe true
        }

        test("are found equal by their canonical text") {
            val schema = relaxedSchemaOf(uniqueItems())
            val item = deepSequences(levels = ITEM_DEPTH, leaf = yamlScalar("a"))

            onWorker { schema?.run { validate(yamlSequence(listOf(item, item))).isValid } } shouldBe false
        }
    }
})
