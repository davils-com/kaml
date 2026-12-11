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

package com.davils.kaml.document.internal

import com.davils.kaml.core.node.YamlNode
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.identityHashCode

@OptIn(ExperimentalNativeApi::class)
internal actual fun identityOrdinals(): (YamlNode) -> Int {
    val nodes = ArrayList<YamlNode>()
    val ordinalsByHash = HashMap<Int, MutableList<Int>>()
    return { node ->
        val ordinals = ordinalsByHash.getOrPut(node.identityHashCode()) { ArrayList(1) }
        val known = ordinals.firstOrNull { ordinal -> nodes[ordinal] === node }
        known ?: appended(node = node, nodes = nodes, ordinals = ordinals)
    }
}

private fun appended(node: YamlNode, nodes: MutableList<YamlNode>, ordinals: MutableList<Int>): Int {
    val ordinal = nodes.size
    nodes.add(node)
    ordinals.add(ordinal)
    return ordinal
}
