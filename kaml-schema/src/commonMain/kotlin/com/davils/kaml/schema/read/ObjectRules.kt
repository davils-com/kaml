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

package com.davils.kaml.schema.read

import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.get
import com.davils.kaml.document.pointer.JsonPointer
import com.davils.kaml.schema.JsonSchemaLimits
import com.davils.kaml.schema.JsonSchemaViolationCodes
import com.davils.kaml.schema.index.Keywords
import com.davils.kaml.schema.index.PatternCheck
import com.davils.kaml.schema.instance.InstanceNumber
import com.davils.kaml.schema.instance.Instances
import com.davils.kaml.schema.instance.Member
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText
import com.davils.kore.core.validation.violation.ViolationCode

internal object ObjectRules {
    private val values: Set<String> = setOf("enum", "const", "default", "examples")

    private val ranges: List<Pair<String, String>> = listOf(
        "minLength" to "maxLength",
        "minimum" to "maximum",
        "exclusiveMinimum" to "exclusiveMaximum",
        "minItems" to "maxItems",
        "minProperties" to "maxProperties",
        "minContains" to "maxContains",
    )

    fun problemsOf(node: YamlNode, limits: JsonSchemaLimits): List<Pair<ViolationCode, String>> {
        val problems = ArrayList<Pair<ViolationCode, String>>()
        val pending = ArrayDeque<Pair<YamlNode, JsonPointer>>()
        pending.addLast(node to JsonPointer.ROOT)
        while (pending.isNotEmpty()) {
            val [current, location] = pending.removeLast()
            val mapping = current as? YamlNode.Mapping
            mapping?.let { found -> problems.addAll(ownProblems(found, location, limits)) }
            childrenOf(current, location).forEach(pending::addLast)
        }
        return problems
    }

    private fun ownProblems(
        mapping: YamlNode.Mapping,
        location: JsonPointer,
        limits: JsonSchemaLimits,
    ): List<Pair<ViolationCode, String>> {
        val place = SafeText.quoted(location.text)
        val inverted = ranges.filter { [lower, upper] ->
            isInverted(mapping = mapping, lower = lower, upper = upper, limits = limits)
        }
        val ranged = inverted.map { [lower, upper] ->
            JsonSchemaViolationCodes.INVALID_RANGE to "$lower must not exceed $upper at $place"
        }
        val pattern = Instances.textOf(mapping[Keywords.PATTERN])
        val keyed = (mapping[Keywords.PATTERN_PROPERTIES] as? YamlNode.Mapping)?.keys.orEmpty()
        val texts = listOfNotNull(pattern) + keyed.map(Instances::keyOf)
        val problems = texts.mapNotNull { text -> PatternCheck.of(text, limits).problem }
        return ranged + problems.map { code -> code to "the pattern at $place cannot run" }
    }

    private fun isInverted(mapping: YamlNode.Mapping, lower: String, upper: String, limits: JsonSchemaLimits): Boolean {
        val minimum = boundOf(mapping[lower], limits)
        val maximum = boundOf(mapping[upper], limits)
        return minimum != null && maximum != null && minimum.value > maximum.value
    }

    private fun boundOf(node: YamlNode?, limits: JsonSchemaLimits): InstanceNumber.Finite? =
        Instances.numberOf(node ?: return null, limits.maximumNumberLength) as? InstanceNumber.Finite

    private fun childrenOf(node: YamlNode, location: JsonPointer): List<Pair<YamlNode, JsonPointer>> = when (node) {
        is YamlNode.Scalar -> emptyList()
        is YamlNode.Sequence -> node.items.mapIndexed { index, item -> item to location.child(index.toString()) }
        is YamlNode.Mapping -> schemaMembersOf(node).map { member -> member.value to location.child(member.name) }
    }

    private fun schemaMembersOf(mapping: YamlNode.Mapping): List<Member> {
        val members = Instances.membersOf(mapping)
        return members.filter { member -> member.name !in values }
    }
}
