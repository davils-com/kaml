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

package com.davils.kaml.document.merge

import com.davils.kaml.core.limit.YamlLimits
import com.davils.kaml.document.fixture.DEEPEST
import com.davils.kaml.document.fixture.deepKeyedItems
import com.davils.kaml.document.fixture.deepMappings
import com.davils.kaml.document.fixture.deepSequences
import com.davils.kaml.document.fixture.onWorker
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class YamlMergerDepthTest : FunSpec({
    context("layers one level below the hard depth, merged on a worker thread") {
        test("merge nested mappings into the deeper value of the top layer") {
            val merger = YamlMerger(limits = YamlLimits.Relaxed)
            val layers = listOf(YamlLayer("base", deepMappings("a")), YamlLayer("top", deepMappings("b")))

            val merged = onWorker { merger.merge(layers) }

            (merged.node == deepMappings("b")) shouldBe true
            merged.origins.size shouldBe DEEPEST + 1
        }

        test("strip a single layer of nested sequences") {
            val merger = YamlMerger(limits = YamlLimits.Relaxed)

            val merged = onWorker { merger.merge(listOf(YamlLayer("only", deepSequences("a")))) }

            merged.node.depth shouldBe DEEPEST
        }

        test("merge nested sequences of keyed items") {
            val options = yamlMergeOptions { sequences = YamlSequenceMerge.ByKey("id") }
            val merger = YamlMerger(options = options, limits = YamlLimits.Relaxed)
            val layers = listOf(YamlLayer("base", deepKeyedItems("a")), YamlLayer("top", deepKeyedItems("b")))

            val merged = onWorker { merger.merge(layers) }

            (merged.node == deepKeyedItems("b")) shouldBe true
        }
    }
})
