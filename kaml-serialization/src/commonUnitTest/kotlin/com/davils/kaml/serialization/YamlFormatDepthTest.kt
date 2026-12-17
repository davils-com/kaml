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

package com.davils.kaml.serialization

import com.davils.kaml.core.limit.YamlLimits
import com.davils.kaml.serialization.fixture.Nest
import com.davils.kaml.serialization.fixture.onWorker
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

private const val DEFAULT_DEPTH: Int = 256

private fun levelsOf(nest: Nest): Int {
    var current: Nest? = nest
    var levels = 0
    while (current != null) {
        levels++
        current = current.next
    }
    return levels
}

class YamlFormatDepthTest : FunSpec({
    context("a value of a recursive type at the default depth, on a worker thread") {
        val deepest = DEFAULT_DEPTH - 1

        test("is encoded to text and decoded back") {
            val format = YamlFormat.Default
            val nest = Nest.of(deepest)

            val decoded = onWorker { format.decodeFromString<Nest>(format.encodeToString(nest)) }

            levelsOf(decoded) shouldBe deepest
        }

        test("is encoded to a node and decoded back") {
            val format = YamlFormat.Default
            val nest = Nest.of(deepest)

            val decoded = onWorker { format.decodeFromNode<Nest>(format.encodeToNode(nest)) }

            levelsOf(decoded) shouldBe deepest
        }

        test("stays within the default depth of the limits") {
            YamlLimits.Untrusted.maximumDepth shouldBe DEFAULT_DEPTH
        }
    }
})
