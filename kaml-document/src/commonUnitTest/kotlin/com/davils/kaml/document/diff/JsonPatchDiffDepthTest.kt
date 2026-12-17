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

package com.davils.kaml.document.diff

import com.davils.kaml.core.limit.YamlLimits
import com.davils.kaml.document.fixture.DEEPEST
import com.davils.kaml.document.fixture.deepMappings
import com.davils.kaml.document.fixture.deepSequences
import com.davils.kaml.document.fixture.onWorker
import com.davils.kaml.document.patch.JsonPatch
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class JsonPatchDiffDepthTest : FunSpec({
    context("values one level below the hard depth, compared on a worker thread") {
        test("differ by one replacement at the bottom of nested mappings") {
            val source = deepMappings("a")
            val target = deepMappings("b")

            val patch = onWorker { JsonPatch.diff(source = source, target = target, limits = YamlLimits.Relaxed) }

            val operation = patch.operations.single()

            operation.path.tokens.size shouldBe DEEPEST
        }

        test("differ by one replacement at the bottom of nested sequences") {
            val source = deepSequences("a")
            val target = deepSequences("b")

            val patch = onWorker { JsonPatch.diff(source = source, target = target, limits = YamlLimits.Relaxed) }

            val operation = patch.operations.single()

            operation.path.tokens.size shouldBe DEEPEST
        }
    }
})
