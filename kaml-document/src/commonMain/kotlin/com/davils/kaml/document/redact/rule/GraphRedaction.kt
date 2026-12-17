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

@file:OptIn(DavilsInternal::class)

package com.davils.kaml.document.redact.rule

import com.davils.kaml.core.node.YamlEntry
import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.yamlScalar
import com.davils.kaml.document.YamlDocumentLimitException
import com.davils.kaml.document.internal.NodeSet
import com.davils.kaml.document.internal.chargeOrFail
import com.davils.kaml.document.internal.identityOrdinals
import com.davils.kaml.document.patch.graph.GraphNodes
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.budget.WorkBudget

internal class GraphRedaction(private val rules: RedactionRules) {
    private val budget = WorkBudget(rules.limits.maximumNodes, "maximumNodes")
    private val ordinalOf = identityOrdinals()
    private val rewritten = HashMap<Int, YamlNode>()

    private val rewriting = DeepRecursiveFunction<Rewrite, YamlNode> { rewrite ->
        rewrittenOf(rewrite.node, rewrite.targets, rewrite.depth)
    }

    fun redacted(root: YamlNode): YamlNode {
        val targets = Targets(rules, budget, ordinalOf).of(root)
        return rewriting(Rewrite(node = root, targets = targets, depth = 0))
    }

    private suspend fun DeepRecursiveScope<Rewrite, YamlNode>.rewrittenOf(
        node: YamlNode,
        targets: NodeSet,
        depth: Int,
    ): YamlNode {
        if (node in targets) return yamlScalar(rules.replacement)
        return rewritten.getOrPut(ordinalOf(node)) { changed(node, targets, depth) }
    }

    private suspend fun DeepRecursiveScope<Rewrite, YamlNode>.changed(
        node: YamlNode,
        targets: NodeSet,
        depth: Int,
    ): YamlNode {
        budget.chargeOrFail()
        if (depth > rules.limits.maximumDepth) throw YamlDocumentLimitException("maximumDepth")
        return when (node) {
            is YamlNode.Scalar -> scalar(node)
            is YamlNode.Sequence -> sequence(node, targets, depth + 1)
            is YamlNode.Mapping -> mapping(node, targets, depth + 1)
        }
    }

    private suspend fun DeepRecursiveScope<Rewrite, YamlNode>.sequence(
        node: YamlNode.Sequence,
        targets: NodeSet,
        depth: Int,
    ): YamlNode {
        val items = node.items.map { item -> callRecursive(Rewrite(node = item, targets = targets, depth = depth)) }
        val isSame = items.indices.all { index -> items[index] === node.items[index] }
        return node.takeIf { isSame } ?: GraphNodes.withItems(node, items, node.anchor)
    }

    private suspend fun DeepRecursiveScope<Rewrite, YamlNode>.mapping(
        node: YamlNode.Mapping,
        targets: NodeSet,
        depth: Int,
    ): YamlNode {
        val entries = node.entries.map { entry ->
            val key = keyOf(entry.key, targets, depth)
            YamlEntry(key = key, value = callRecursive(Rewrite(node = entry.value, targets = targets, depth = depth)))
        }
        val isSame = entries.indices.all { index ->
            entries[index].key === node.entries[index].key && entries[index].value === node.entries[index].value
        }
        return node.takeIf { isSame } ?: unique(node, entries)
    }

    private suspend fun DeepRecursiveScope<Rewrite, YamlNode>.keyOf(
        key: YamlNode,
        targets: NodeSet,
        depth: Int,
    ): YamlNode {
        if (key !is YamlNode.Scalar) return callRecursive(Rewrite(node = key, targets = targets, depth = depth))
        return yamlScalar(rules.replacement).takeIf { key in targets } ?: key
    }

    private fun unique(node: YamlNode.Mapping, entries: List<YamlEntry>): YamlNode = try {
        GraphNodes.withEntries(node, entries, node.anchor)
    } catch (repeated: IllegalArgumentException) {
        throw IllegalStateException("The redacted graph would hold a key of a mapping twice", repeated)
    }

    private fun scalar(node: YamlNode.Scalar): YamlNode {
        val redacted = rules.value(node.value) ?: throw YamlDocumentLimitException("maximumPatternInputLength")
        if (redacted == node.value) return node
        return yamlScalar(redacted)
    }

    private class Rewrite(val node: YamlNode, val targets: NodeSet, val depth: Int)
}
