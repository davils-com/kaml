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

package com.davils.kaml.core.emit

import com.davils.kaml.core.Yaml
import com.davils.kaml.core.YamlParseResult
import com.davils.kaml.core.event.YamlEvent
import com.davils.kaml.core.fixture.onWorker
import com.davils.kaml.core.limit.YamlLimits
import com.davils.kaml.core.model.YamlCollectionStyle
import com.davils.kaml.core.model.YamlScalarStyle
import com.davils.kaml.core.node.YamlEntry
import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.yamlMapping
import com.davils.kaml.core.node.yamlScalar
import com.davils.kaml.core.node.yamlSequence
import com.davils.kaml.core.yaml
import com.davils.kore.core.text.TextRange
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

private const val DEEPEST: Int = YamlLimits.HARD_DEPTH - 1

private val start: TextRange = TextRange.at(0)
private val relaxed: Yaml = yaml { limits = YamlLimits.Relaxed }

private fun sequences(style: YamlCollectionStyle): YamlNode {
    var node: YamlNode = yamlScalar("leaf")
    repeat(DEEPEST) { node = yamlSequence(items = listOf(node), style = style) }
    return node
}

private fun mappings(style: YamlCollectionStyle): YamlNode {
    var node: YamlNode = yamlScalar("leaf")
    repeat(DEEPEST) {
        node = yamlMapping(entries = listOf(YamlEntry(key = yamlScalar("a"), value = node)), style = style)
    }
    return node
}

private fun keys(): YamlNode {
    var node: YamlNode = yamlScalar("leaf")
    repeat(DEEPEST) { node = yamlMapping(listOf(YamlEntry(key = node, value = yamlScalar("v")))) }
    return node
}

private fun sequenceEvents(): List<YamlEvent> = buildList {
    add(YamlEvent.StreamStart(start))
    add(YamlEvent.DocumentStart(range = start, isExplicit = false, version = null, tagDirectives = emptyList()))
    repeat(DEEPEST) {
        add(YamlEvent.SequenceStart(range = start, anchor = null, tag = null, style = YamlCollectionStyle.Block))
    }
    add(YamlEvent.Scalar(range = start, anchor = null, tag = null, value = "leaf", style = YamlScalarStyle.Plain))
    repeat(DEEPEST) { add(YamlEvent.SequenceEnd(start)) }
    add(YamlEvent.DocumentEnd(range = start, isExplicit = false))
    add(YamlEvent.StreamEnd(start))
}

private fun rootOf(text: String): YamlNode? = (relaxed.parse(text) as? YamlParseResult.Parsed)?.stream?.single?.root

private suspend fun isEmittedOnWorker(node: YamlNode): Boolean {
    val text = onWorker { relaxed.emit(node) }
    return rootOf(text) == node
}

class YamlEmitterDepthTest : FunSpec({
    context("a node one level below the hard depth, emitted on a worker thread") {
        test("is written as block sequences that parse back to the same node") {
            isEmittedOnWorker(sequences(YamlCollectionStyle.Block)) shouldBe true
        }

        test("is written as flow sequences that parse back to the same node") {
            isEmittedOnWorker(sequences(YamlCollectionStyle.Flow)) shouldBe true
        }

        test("is written as block mappings that parse back to the same node") {
            isEmittedOnWorker(mappings(YamlCollectionStyle.Block)) shouldBe true
        }

        test("is written as flow mappings that parse back to the same node") {
            isEmittedOnWorker(mappings(YamlCollectionStyle.Flow)) shouldBe true
        }

        test("is written as nested keys that parse back to the same node") {
            isEmittedOnWorker(keys()) shouldBe true
        }
    }

    context("events one level below the hard depth, emitted on a worker thread") {
        test("are written as text that parses back to the same depth") {
            val text = onWorker { relaxed.emitEvents(sequenceEvents()) }

            rootOf(text)?.depth shouldBe DEEPEST
        }
    }
})
