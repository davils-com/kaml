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

package com.davils.kaml.schema.hint

import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.get
import com.davils.kaml.schema.index.Keywords
import com.davils.kaml.schema.index.SchemaAddress
import com.davils.kaml.schema.index.SchemaIndex
import com.davils.kaml.schema.instance.Instances
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.budget.WorkBudget
import com.davils.kore.core.collection.OrderedSet

internal class SchemaLinks(private val index: SchemaIndex, private val budget: WorkBudget) {
    private val references = listOf(Keywords.REF, Keywords.DYNAMIC_REF, Keywords.RECURSIVE_REF)
    private val alternatives = listOf("allOf", "anyOf", "oneOf")
    private val branches = listOf("then", "else")
    private val prefixes = listOf("prefixItems", ITEMS)

    fun expanded(schemas: List<SchemaAddress>): List<SchemaAddress> {
        val seen = OrderedSet<String>()
        val result = ArrayList<SchemaAddress>()
        val pending = ArrayDeque(schemas)
        while (pending.isNotEmpty() && budget.tryCharge()) {
            val schema = pending.removeFirst()
            if (seen.add(schema.key)) {
                result.add(schema)
                pending.addAll(linkedOf(schema))
            }
        }
        return result
    }

    fun childrenOf(address: SchemaAddress, token: String): List<SchemaAddress> {
        val node = address.node as? YamlNode.Mapping ?: return emptyList()
        val members = namedOf(address, node, token)
        val position = token.toIntOrNull()
        val positioned = position?.let { found -> itemsOf(address, node, found) }.orEmpty()
        val isAdditional = node[ADDITIONAL_PROPERTIES] is YamlNode.Mapping
        val additional = address.child(ADDITIONAL_PROPERTIES)?.takeIf { isAdditional }
        return members.ifEmpty { listOfNotNull(additional) } + positioned
    }

    private fun linkedOf(address: SchemaAddress): List<SchemaAddress> {
        val node = address.node as? YamlNode.Mapping ?: return emptyList()
        return linkedOf(address, node)
    }

    private fun linkedOf(address: SchemaAddress, node: YamlNode.Mapping): List<SchemaAddress> {
        val scope = index.scopeOf(address) ?: return emptyList()
        val referenced = references.mapNotNull { keyword ->
            Instances.textOf(node[keyword])?.let { reference -> index.resolve(scope, reference) }
        }
        val combined = alternatives.flatMap { keyword ->
            val count = (node[keyword] as? YamlNode.Sequence)?.run { items.size } ?: 0
            (0 until count).mapNotNull { position -> address.child(listOf(keyword, position.toString())) }
        }
        val conditional = branches.mapNotNull(address::child)
        return buildList {
            addAll(referenced)
            addAll(combined)
            addAll(conditional)
        }
    }

    private fun namedOf(address: SchemaAddress, node: YamlNode.Mapping, token: String): List<SchemaAddress> {
        val named = address.child(listOf(PROPERTIES, token))
        val patterns = (node[Keywords.PATTERN_PROPERTIES] as? YamlNode.Mapping)?.keys.orEmpty().map(Instances::keyOf)
        val matching = patterns.filter { pattern ->
            index.patterns[pattern]?.regexp?.containsMatchIn(token, budget) == true
        }
        val patterned = matching.mapNotNull { pattern -> address.child(listOf(Keywords.PATTERN_PROPERTIES, pattern)) }
        return listOfNotNull(named) + patterned
    }

    private fun itemsOf(address: SchemaAddress, node: YamlNode.Mapping, position: Int): List<SchemaAddress> {
        val prefix = prefixes.firstOrNull { keyword ->
            val items = (node[keyword] as? YamlNode.Sequence)?.items.orEmpty()
            position in items.indices
        }
        val prefixed = prefix?.let { keyword -> address.child(listOf(keyword, position.toString())) }
        val items = address.child(ITEMS)?.takeIf { node[ITEMS] is YamlNode.Mapping }
        return listOfNotNull(prefixed ?: items)
    }

    private companion object {
        const val PROPERTIES: String = "properties"
        const val ADDITIONAL_PROPERTIES: String = "additionalProperties"
        const val ITEMS: String = "items"
    }
}
