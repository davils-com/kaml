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
import com.davils.kaml.document.pointer.JsonPointer
import com.davils.kaml.schema.JsonSchemaHint
import com.davils.kaml.schema.JsonSchemaLimits
import com.davils.kaml.schema.index.SchemaAddress
import com.davils.kaml.schema.index.SchemaIndex
import com.davils.kaml.schema.instance.Instances
import com.davils.kaml.schema.model.JsonSchemaType
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.budget.WorkBudget

internal class SchemaHints(index: SchemaIndex, limits: JsonSchemaLimits) {
    private val links = SchemaLinks(index, WorkBudget(limits.maximumEvaluationSteps, "maximumEvaluationSteps"))

    fun at(root: SchemaAddress, pointer: JsonPointer): JsonSchemaHint {
        val start = links.expanded(listOf(root))
        val schemas = pointer.tokens.fold(start) { current, token ->
            links.expanded(current.flatMap { schema -> links.childrenOf(schema, token) })
        }
        val nodes = schemas.mapNotNull { schema -> schema.node as? YamlNode.Mapping }
        return JsonSchemaHint(
            types = nodes.flatMap(::typesOf),
            properties = nodes.flatMap(::propertiesOf),
            descriptions = nodes.flatMap(::descriptionsOf),
            required = nodes.flatMap { node -> textsOf(node["required"]) },
            values = nodes.flatMap(::valuesOf),
            default = nodes.firstNotNullOfOrNull { node -> node["default"] },
            title = nodes.firstNotNullOfOrNull { node -> Instances.textOf(node["title"]) },
            description = nodes.firstNotNullOfOrNull { node -> Instances.textOf(node[DESCRIPTION]) },
            isDeprecated = nodes.any { node -> (node["deprecated"] as? YamlNode.Scalar)?.value == "true" },
        )
    }

    private fun typesOf(node: YamlNode.Mapping): List<JsonSchemaType> {
        val type = node["type"] ?: return emptyList()
        val names = textsOf(type).ifEmpty { listOfNotNull(Instances.textOf(type)) }
        return names.mapNotNull(JsonSchemaType::of)
    }

    private fun valuesOf(node: YamlNode.Mapping): List<YamlNode> {
        val values = (node["enum"] as? YamlNode.Sequence)?.items.orEmpty()
        return values + listOfNotNull(node["const"])
    }

    private fun propertiesOf(node: YamlNode.Mapping): List<String> {
        val properties = node[PROPERTIES] as? YamlNode.Mapping ?: return emptyList()
        return properties.keys.map(Instances::keyOf)
    }

    private fun descriptionsOf(node: YamlNode.Mapping): List<Pair<String, String>> {
        val properties = node[PROPERTIES] as? YamlNode.Mapping ?: return emptyList()
        return Instances.membersOf(properties).mapNotNull { member ->
            Instances.textOf(member.value[DESCRIPTION])?.let { text -> member.name to text }
        }
    }

    private fun textsOf(node: YamlNode?): List<String> {
        val items = (node as? YamlNode.Sequence)?.items.orEmpty()
        return items.mapNotNull(Instances::textOf)
    }

    private companion object {
        const val PROPERTIES: String = "properties"
        const val DESCRIPTION: String = "description"
    }
}
