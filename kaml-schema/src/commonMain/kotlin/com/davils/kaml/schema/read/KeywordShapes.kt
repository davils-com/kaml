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

package com.davils.kaml.schema.read

import com.davils.kaml.core.model.YamlTag
import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.schema.JsonSchemaLimits
import com.davils.kaml.schema.instance.InstanceNumber
import com.davils.kaml.schema.instance.Instances
import com.davils.kaml.schema.instance.Member
import com.davils.kaml.schema.model.JsonSchemaType

internal class KeywordShapes(private val limits: JsonSchemaLimits) {
    private val checks: List<Pair<Set<String>, (YamlNode) -> String?>> = listOf(
        TypedKeywords.TEXT to { node -> TEXT.takeIf { Instances.textOf(node) == null } },
        TypedKeywords.NUMBER to { node -> NUMBER.takeIf { finiteOf(node) == null } },
        TypedKeywords.COUNT to { node -> COUNT.takeIf { !isCount(node) } },
        TypedKeywords.FLAG to { node -> FLAG.takeIf { node.tag != YamlTag.BOOLEAN } },
        TypedKeywords.TYPES to { node -> TYPES.takeIf { !isTypes(node) } },
        TypedKeywords.NODES to { node -> LIST.takeIf { node !is YamlNode.Sequence } },
        TypedKeywords.NAMES to { node -> NAMES.takeIf { !isNames(node) } },
        TypedKeywords.NAMES_MAP to { node -> NAMES_MAP.takeIf { !isNamesMap(node) } },
    )

    fun problemsOf(mapping: YamlNode.Mapping): List<Pair<String, String>> {
        val members = Instances.membersOf(mapping)
        val shaped = members.mapNotNull { member -> problemOf(member)?.let { message -> member.name to message } }
        val divisor = members.firstOrNull { member -> member.name == MULTIPLE_OF }?.run { finiteOf(value) }
        val isPositive = divisor?.run { !value.isNegative && !value.isZero }
        val isDivisorPositive = isPositive != false
        return shaped + listOfNotNull((MULTIPLE_OF to POSITIVE).takeIf { !isDivisorPositive })
    }

    private fun problemOf(member: Member): String? {
        val check = checks.firstOrNull { (keywords, _) -> member.name in keywords }?.second
        return check?.invoke(member.value)
    }

    private fun finiteOf(node: YamlNode): InstanceNumber.Finite? =
        Instances.numberOf(node, limits.maximumNumberLength) as? InstanceNumber.Finite

    private fun isCount(node: YamlNode): Boolean {
        val number = finiteOf(node) ?: return false
        return number.value.isInteger && !number.value.isNegative
    }

    private fun isTypes(node: YamlNode): Boolean {
        val names = Instances.listedOf(node).map(Instances::textOf)
        val types = names.map(::typeOf)
        val isList = node !is YamlNode.Sequence || types.isNotEmpty()
        return isList && null !in types && types.toSet().size == types.size
    }

    private fun typeOf(name: String?): JsonSchemaType? {
        if (name == null) return null
        return JsonSchemaType.of(name)
    }

    private fun isNames(node: YamlNode): Boolean {
        val names = (node as? YamlNode.Sequence)?.run { items.map(Instances::textOf) } ?: return false
        return null !in names
    }

    private fun isNamesMap(node: YamlNode): Boolean {
        val mapping = node as? YamlNode.Mapping ?: return false
        return mapping.entries.all { entry -> isNames(entry.value) }
    }

    private companion object {
        const val MULTIPLE_OF: String = "multipleOf"
        const val TEXT: String = "The keyword must hold a string"
        const val NUMBER: String = "The keyword must hold a finite number within maximumNumberLength"
        const val COUNT: String = "The keyword must hold a non-negative integer"
        const val FLAG: String = "The keyword must hold a boolean"
        const val TYPES: String = "The keyword must hold a type name or a list of distinct type names"
        const val LIST: String = "The keyword must hold a list"
        const val NAMES: String = "The keyword must hold a list of strings"
        const val NAMES_MAP: String = "The keyword must hold a mapping of lists of strings"
        const val POSITIVE: String = "The keyword must hold a number above zero"
    }
}
