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

package com.davils.kaml.document.patch

import com.davils.kaml.core.limit.YamlLimits
import com.davils.kaml.core.syntax.YamlSyntaxTree
import com.davils.kaml.core.yaml
import com.davils.kaml.document.fixture.DEEPEST
import com.davils.kaml.document.fixture.deepMappings
import com.davils.kaml.document.fixture.onWorker
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

private fun deepText(leaf: String): String = "{a: ".repeat(DEEPEST) + leaf + "}".repeat(DEEPEST)

class JsonMergePatchDepthTest : FunSpec({
    context("a merge patch one level below the hard depth, applied on a worker thread") {
        test("replaces the value at the bottom of nested mappings") {
            val patch = JsonMergePatch(deepMappings("b"), YamlLimits.Relaxed)

            val merged = onWorker { patch.apply(deepMappings("a")) }

            (merged == deepMappings("b")) shouldBe true
        }

        test("edits the value at the bottom of a syntax tree of nested mappings") {
            val patch = JsonMergePatch(deepMappings("b"), YamlLimits.Relaxed)
            val source = YamlSyntaxTree.parse(deepText("a"), yaml { limits = YamlLimits.Relaxed })

            val edit = onWorker { patch.apply(source) }

            (edit as? JsonPatchEdit.Edited)?.run { tree.text == deepText("b") } shouldBe true
        }
    }
})
