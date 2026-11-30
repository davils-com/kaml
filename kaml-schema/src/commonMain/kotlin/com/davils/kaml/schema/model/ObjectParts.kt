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

package com.davils.kaml.schema.model

import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.get
import com.davils.kaml.schema.instance.Instances
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList

internal class ObjectParts(
    val node: YamlNode.Mapping,
    private val subschemas: Map<String, JsonSchemaNode>,
    private val schemaLists: Map<String, List<JsonSchemaNode>>,
    private val schemaMaps: Map<String, Map<String, JsonSchemaNode>>,
    private val numbers: Map<String, JsonSchemaNumber>,
    private val nameMaps: Map<String, Map<String, List<String>>>,
    val keywords: List<String>,
    val extensions: Map<String, YamlNode>,
) {
    fun text(keyword: String): String? = Instances.textOf(node[keyword])

    fun schema(keyword: String): JsonSchemaNode? = subschemas[keyword]

    fun schemas(keyword: String): List<JsonSchemaNode> = schemaLists[keyword].orEmpty()

    fun schemaMap(keyword: String): Map<String, JsonSchemaNode> = schemaMaps[keyword] ?: KeyedView(emptyList())

    fun number(keyword: String): JsonSchemaNumber? = numbers[keyword]

    fun count(keyword: String): Long? = numbers[keyword]?.run { toString().toLongOrNull() }

    fun flag(keyword: String): Boolean = (node[keyword] as? YamlNode.Scalar)?.value == "true"

    fun types(keyword: String): List<JsonSchemaType> {
        val value = node[keyword] ?: return emptyList()
        val names = Instances.listedOf(value)
        val types = names.mapNotNull(Instances::textOf).mapNotNull(JsonSchemaType::of)
        return types.immutableList()
    }

    fun nodes(keyword: String): List<YamlNode>? = (node[keyword] as? YamlNode.Sequence)?.items

    fun node(keyword: String): YamlNode? = node[keyword]

    fun names(keyword: String): List<String> {
        val items = Instances.itemsOf(node[keyword])
        return items.mapNotNull(Instances::textOf).immutableList()
    }

    fun namesMap(keyword: String): Map<String, List<String>> = nameMaps[keyword] ?: KeyedView(emptyList())
}
