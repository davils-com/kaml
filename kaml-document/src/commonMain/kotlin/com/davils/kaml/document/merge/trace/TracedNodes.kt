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

package com.davils.kaml.document.merge.trace

import com.davils.kaml.core.node.YamlEntry
import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.document.internal.Members
import com.davils.kaml.document.internal.NodeCount
import com.davils.kaml.document.merge.YamlMerged
import com.davils.kaml.document.patch.graph.GraphNodes
import com.davils.kaml.document.pointer.JsonPointer

internal class TracedNodes(private val count: NodeCount) {
    private val origins = ArrayList<Pair<JsonPointer, String>>()

    private val building = DeepRecursiveFunction<Placed, YamlNode> { placed -> built(placed.traced, placed.pointer) }

    fun merged(traced: Traced): YamlMerged {
        val node = building(Placed(traced = traced, pointer = JsonPointer.ROOT))
        return YamlMerged(node, OriginMap(origins))
    }

    private suspend fun DeepRecursiveScope<Placed, YamlNode>.built(traced: Traced, pointer: JsonPointer): YamlNode {
        count.checkDepth(pointer.tokens.size)
        origins.add(pointer to traced.origin)
        return when (traced) {
            is Traced.Whole -> {
                traced.node
            }

            is Traced.Members -> {
                GraphNodes.withEntries(
                    traced.template,
                    traced.entries.map { [key, value] ->
                        val child = pointer.child(Members.tokenOf(key))
                        YamlEntry(key = key, value = callRecursive(Placed(traced = value, pointer = child)))
                    },
                    traced.template.anchor,
                )
            }

            is Traced.Items -> {
                GraphNodes.withItems(
                    traced.template,
                    traced.all.mapIndexed { index, item ->
                        callRecursive(Placed(traced = item, pointer = pointer.child(index)))
                    },
                    traced.template.anchor,
                )
            }
        }
    }

    private class Placed(val traced: Traced, val pointer: JsonPointer)
}
