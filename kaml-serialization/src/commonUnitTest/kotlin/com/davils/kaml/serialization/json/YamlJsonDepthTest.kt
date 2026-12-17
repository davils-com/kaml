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

package com.davils.kaml.serialization.json

import com.davils.kaml.core.limit.YamlLimits
import com.davils.kaml.core.node.YamlEntry
import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.yamlMapping
import com.davils.kaml.core.node.yamlScalar
import com.davils.kaml.core.node.yamlSequence
import com.davils.kaml.serialization.fixture.onWorker
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private const val DEEPEST: Int = YamlLimits.HARD_DEPTH - 1
private const val KEY: String = "a"

private fun sequences(): YamlNode = (1..DEEPEST).fold<Int, YamlNode>(yamlScalar(1)) { inner, _ ->
    yamlSequence(listOf(inner))
}

private fun mappings(): YamlNode = (1..DEEPEST).fold<Int, YamlNode>(yamlScalar(1)) { inner, _ ->
    yamlMapping(listOf(YamlEntry(key = yamlScalar(KEY), value = inner)))
}

private fun arrays(): JsonElement = (1..DEEPEST).fold<Int, JsonElement>(JsonPrimitive(1)) { inner, _ ->
    JsonArray(listOf(inner))
}

private fun objects(): JsonElement = (1..DEEPEST).fold<Int, JsonElement>(JsonPrimitive(1)) { inner, _ ->
    JsonObject(mapOf(KEY to inner))
}

private fun depthOf(element: JsonElement): Int {
    var current: JsonElement? = element
    var depth = 0
    while (current is JsonArray || current is JsonObject) {
        depth++
        current = (current as? JsonArray)?.single() ?: (current as? JsonObject)?.get(KEY)
    }
    return depth
}

private fun convertedDepthOf(conversion: YamlJsonConversion): Int? =
    (conversion as? YamlJsonConversion.Converted)?.let { converted -> depthOf(converted.element) }

class YamlJsonDepthTest : FunSpec({
    context("a node one level below the hard depth, converted to JSON on a worker thread") {
        test("converts from nested sequences") {
            val node = sequences()

            convertedDepthOf(onWorker { node.toJsonElement(YamlLimits.Relaxed) }) shouldBe DEEPEST
        }

        test("converts from nested mappings") {
            val node = mappings()

            convertedDepthOf(onWorker { node.toJsonElement(YamlLimits.Relaxed) }) shouldBe DEEPEST
        }
    }

    context("an element one level below the hard depth, converted to YAML on a worker thread") {
        test("converts from nested arrays") {
            val element = arrays()

            onWorker { element.toYamlNode(YamlLimits.Relaxed) }.depth shouldBe DEEPEST
        }

        test("converts from nested objects") {
            val element = objects()

            onWorker { element.toYamlNode(YamlLimits.Relaxed) }.depth shouldBe DEEPEST
        }
    }
})
