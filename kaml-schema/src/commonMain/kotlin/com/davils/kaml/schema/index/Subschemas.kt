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

package com.davils.kaml.schema.index

import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.schema.JsonSchemaDialect
import com.davils.kaml.schema.instance.Instances

internal object Subschemas {
    private val every: Set<JsonSchemaDialect> = JsonSchemaDialect.entries.toSet()
    private val legacy: Set<JsonSchemaDialect> = setOf(JsonSchemaDialect.Draft07, JsonSchemaDialect.Draft201909)
    private val modern: Set<JsonSchemaDialect> = setOf(JsonSchemaDialect.Draft201909, JsonSchemaDialect.Draft202012)
    private val latest: Set<JsonSchemaDialect> = setOf(JsonSchemaDialect.Draft202012)
    private val draft07: Set<JsonSchemaDialect> = setOf(JsonSchemaDialect.Draft07)

    private val single: Map<String, Set<JsonSchemaDialect>> = mapOf(
        "additionalItems" to legacy,
        "additionalProperties" to every,
        "contains" to every,
        "else" to every,
        "if" to every,
        "then" to every,
        "items" to every,
        "not" to every,
        "propertyNames" to every,
        "unevaluatedItems" to modern,
        "unevaluatedProperties" to modern,
        "contentSchema" to modern,
    )

    private val lists: Map<String, Set<JsonSchemaDialect>> = mapOf(
        "allOf" to every,
        "anyOf" to every,
        "oneOf" to every,
        "prefixItems" to latest,
        "items" to legacy,
    )

    private val maps: Map<String, Set<JsonSchemaDialect>> = mapOf(
        Keywords.DEFS to modern,
        Keywords.DEFINITIONS to draft07,
        "properties" to every,
        Keywords.PATTERN_PROPERTIES to every,
        "dependentSchemas" to modern,
        "dependencies" to draft07,
    )

    fun of(schema: YamlNode.Mapping, dialect: JsonSchemaDialect): List<List<String>> =
        schema.entries.flatMap { entry -> childrenOf(Instances.keyOf(entry.key), entry.value, dialect) }

    private fun childrenOf(keyword: String, value: YamlNode, dialect: JsonSchemaDialect): List<List<String>> =
        when (value) {
            is YamlNode.Sequence -> listChildren(keyword, value, dialect)
            is YamlNode.Mapping -> mapChildren(keyword, value, dialect) + singleChild(keyword, dialect)
            is YamlNode.Scalar -> singleChild(keyword, dialect)
        }

    private fun singleChild(keyword: String, dialect: JsonSchemaDialect): List<List<String>> {
        val isApplied = dialect in single[keyword].orEmpty()
        return listOf(listOf(keyword)).filter { isApplied }
    }

    private fun listChildren(
        keyword: String,
        value: YamlNode.Sequence,
        dialect: JsonSchemaDialect,
    ): List<List<String>> {
        if (dialect !in lists[keyword].orEmpty()) return emptyList()
        return value.items.indices.map { index -> listOf(keyword, index.toString()) }
    }

    private fun mapChildren(keyword: String, value: YamlNode.Mapping, dialect: JsonSchemaDialect): List<List<String>> {
        if (dialect !in maps[keyword].orEmpty()) return emptyList()
        val schemas = value.entries.filter { member -> member.value !is YamlNode.Sequence }
        return schemas.map { member -> listOf(keyword, Instances.keyOf(member.key)) }
    }
}
