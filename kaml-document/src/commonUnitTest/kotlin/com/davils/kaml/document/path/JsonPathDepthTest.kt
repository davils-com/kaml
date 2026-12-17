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

package com.davils.kaml.document.path

import com.davils.kaml.core.Yaml
import com.davils.kaml.core.limit.YamlLimits
import com.davils.kaml.core.yaml
import com.davils.kaml.document.fixture.nodeOf
import com.davils.kaml.document.fixture.onWorker
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

private const val NESTING: Int = YamlLimits.HARD_QUERY_NESTING

private val relaxed: Yaml = yaml { limits = YamlLimits.Relaxed }

private fun nestedFilters(levels: Int): String {
    val inner = (1 until levels).fold("@") { expression, _ -> "@[?$expression]" }
    return "$[?$inner]"
}

private fun nestedGroups(levels: Int): String = "(".repeat(levels) + "a" + ")".repeat(levels)

class JsonPathDepthTest : FunSpec({
    context("a query at the deepest nesting, parsed and evaluated on a worker thread") {
        test("selects through parentheses nested to the limit") {
            val expression = "$[?" + "(".repeat(NESTING - 1) + "@" + ")".repeat(NESTING - 1) + "]"

            val selected = onWorker { JsonPath.parse(expression, YamlLimits.Relaxed).query(nodeOf("[1, 2]")).size }

            selected shouldBe 2
        }

        test("selects through filters nested to the limit") {
            val node = nodeOf("[".repeat(NESTING + 1) + "1" + "]".repeat(NESTING + 1), relaxed)

            val selected = onWorker { JsonPath.parse(nestedFilters(NESTING), YamlLimits.Relaxed).query(node).size }

            selected shouldBe 1
        }

        test("matches an I-Regexp whose groups nest to the limit") {
            val expression = "$[?match(@, '${nestedGroups(NESTING)}')]"

            val selected = onWorker { JsonPath.parse(expression, YamlLimits.Relaxed).query(nodeOf("[a, b]")).size }

            selected shouldBe 1
        }
    }
})
