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

import com.davils.kaml.core.Yaml
import com.davils.kaml.core.YamlParseResult
import com.davils.kaml.core.model.YamlTag
import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.document.pointer.JsonPointer
import com.davils.kaml.schema.JsonSchemaLimits
import com.davils.kaml.schema.JsonSchemaProblem
import com.davils.kaml.schema.JsonSchemaViolationCodes
import com.davils.kaml.schema.index.NodeCount
import com.davils.kaml.schema.instance.InstanceNumber
import com.davils.kaml.schema.instance.Instances
import com.davils.kaml.schema.instance.Member
import com.davils.kaml.schema.model.JsonSchemaBoolean
import com.davils.kaml.schema.model.JsonSchemaNode
import com.davils.kaml.schema.model.JsonSchemaNumber
import com.davils.kaml.schema.model.JsonSchemaObject
import com.davils.kaml.schema.model.JsonSchemaParsing
import com.davils.kaml.schema.model.KeyedView
import com.davils.kaml.schema.model.ObjectParts
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList
import com.davils.kore.core.validation.violation.ViolationCode

internal class ModelReader(private val limits: JsonSchemaLimits) {
    private val problems = ArrayList<JsonSchemaProblem>()
    private val shapes = KeywordShapes(limits)

    private val reading = DeepRecursiveFunction<Located, JsonSchemaNode?> { located ->
        schemaOf(located.node, located.location)
    }

    fun parse(text: String, yaml: Yaml): JsonSchemaParsing {
        val parsed = yaml.parse(text) as? YamlParseResult.Parsed
        val root = parsed?.run { stream.single }?.root
        if (root == null) {
            problem(JsonPointer.ROOT, JsonSchemaViolationCodes.UNREADABLE_TEXT, UNREADABLE)
            return JsonSchemaParsing.Failed(problems)
        }
        return read(root)
    }

    fun read(node: YamlNode): JsonSchemaParsing {
        val isTooLarge = NodeCount.of(node) > limits.maximumSchemaNodes
        val isTooDeep = node.depth > limits.maximumSchemaDepth
        if (isTooLarge) problem(JsonPointer.ROOT, JsonSchemaViolationCodes.TOO_MANY_NODES, TOO_LARGE)
        if (isTooDeep) problem(JsonPointer.ROOT, JsonSchemaViolationCodes.TOO_DEEP, TOO_DEEP)
        val schema = reading(Located(node = node, location = JsonPointer.ROOT)).takeIf { !isTooLarge && !isTooDeep }
        return schema?.takeIf { problems.isEmpty() }?.let(
            JsonSchemaParsing::Parsed,
        ) ?: JsonSchemaParsing.Failed(problems)
    }

    private suspend fun DeepRecursiveScope<Located, JsonSchemaNode?>.schemaOf(
        node: YamlNode,
        location: JsonPointer,
    ): JsonSchemaNode? = when (node) {
        is YamlNode.Mapping -> objectOf(node, location)
        is YamlNode.Scalar -> booleanOf(node, location)
        is YamlNode.Sequence -> notASchema(location)
    }

    private fun booleanOf(node: YamlNode.Scalar, location: JsonPointer): JsonSchemaNode? {
        if (node.tag != YamlTag.BOOLEAN) return notASchema(location)
        return JsonSchemaBoolean.of(node.value == "true")
    }

    private fun notASchema(location: JsonPointer): JsonSchemaNode? {
        problem(location, JsonSchemaViolationCodes.NOT_A_SCHEMA, NOT_A_SCHEMA)
        return null
    }

    private suspend fun DeepRecursiveScope<Located, JsonSchemaNode?>.objectOf(
        mapping: YamlNode.Mapping,
        location: JsonPointer,
    ): JsonSchemaNode {
        val members = Instances.membersOf(mapping)
        val names = members.map(Member::name)
        if (names.size != names.toSet().size) problem(location, JsonSchemaViolationCodes.INVALID_KEYWORD, DUPLICATE)
        shapes.problemsOf(mapping).forEach { [keyword, message] ->
            problem(location.child(keyword), JsonSchemaViolationCodes.INVALID_KEYWORD, message)
        }
        val typed = members.filter { member -> member.name in TypedKeywords.all }
        val subschemas = typed.filter { member -> member.name in TypedKeywords.SCHEMA }.mapNotNull { [name, value] ->
            callRecursive(Located(node = value, location = location.child(name)))?.let { schema -> name to schema }
        }
        val lists = typed.filter { member -> member.name in TypedKeywords.SCHEMAS }.map { member ->
            member.name to schemaListOf(member, location.child(member.name))
        }
        val maps = typed.filter { member -> member.name in TypedKeywords.SCHEMA_MAP }.map { member ->
            member.name to schemaMapOf(member, location.child(member.name))
        }
        val numbers = typed.filter { member -> member.name in NUMERIC }.mapNotNull { [name, value] ->
            numberOf(value)?.let { number -> name to number }
        }
        val nameMaps = typed.filter { member -> member.name in TypedKeywords.NAMES_MAP }.map { [name, value] ->
            name to nameMapOf(value)
        }
        val parts = ObjectParts(
            node = mapping,
            subschemas = subschemas.toMap(),
            schemaLists = lists.toMap(),
            schemaMaps = maps.toMap(),
            numbers = numbers.toMap(),
            nameMaps = nameMaps.toMap(),
            keywords = names.immutableList(),
            extensions = KeyedView(
                members.filter { member -> member.name !in TypedKeywords.all }.map { [name, value] -> name to value },
            ),
        )
        return JsonSchemaObject(parts)
    }

    private suspend fun DeepRecursiveScope<Located, JsonSchemaNode?>.schemaListOf(
        member: Member,
        location: JsonPointer,
    ): List<JsonSchemaNode> {
        val items = (member.value as? YamlNode.Sequence)?.items
        if (items.isNullOrEmpty()) problem(location, JsonSchemaViolationCodes.INVALID_KEYWORD, NOT_A_LIST)
        val schemas = items.orEmpty().mapIndexedNotNull { index, item ->
            callRecursive(Located(node = item, location = location.child(index.toString())))
        }
        return schemas.immutableList()
    }

    private suspend fun DeepRecursiveScope<Located, JsonSchemaNode?>.schemaMapOf(
        member: Member,
        location: JsonPointer,
    ): Map<String, JsonSchemaNode> {
        val mapping = member.value as? YamlNode.Mapping
        if (mapping == null) problem(location, JsonSchemaViolationCodes.INVALID_KEYWORD, NOT_A_MAP)
        val members = mapping?.let(Instances::membersOf).orEmpty()
        val entries = members.mapNotNull { [name, value] ->
            callRecursive(Located(node = value, location = location.child(name)))?.let { schema -> name to schema }
        }
        return KeyedView(entries)
    }

    private fun numberOf(node: YamlNode): JsonSchemaNumber? {
        val number = Instances.numberOf(node, limits.maximumNumberLength) as? InstanceNumber.Finite
        return number?.run { JsonSchemaNumber(value) }
    }

    private fun nameMapOf(node: YamlNode): Map<String, List<String>> {
        val members = (node as? YamlNode.Mapping)?.let(Instances::membersOf).orEmpty()
        return KeyedView(
            members.map { [name, value] ->
                val names = (value as? YamlNode.Sequence)?.items.orEmpty().mapNotNull(Instances::textOf)
                name to names.immutableList()
            },
        )
    }

    private fun problem(location: JsonPointer, code: ViolationCode, message: String) {
        problems.add(JsonSchemaProblem(code = code, location = location, uri = SOURCE, message = message))
    }

    private class Located(val node: YamlNode, val location: JsonPointer)

    private companion object {
        const val SOURCE: String = ""
        const val UNREADABLE: String = "The text is not a single YAML or JSON document"
        const val TOO_LARGE: String = "The schema has more nodes than maximumSchemaNodes allows"
        const val TOO_DEEP: String = "The schema nests deeper than maximumSchemaDepth allows"
        const val NOT_A_SCHEMA: String = "A schema must be a mapping or a boolean"
        const val NOT_A_LIST: String = "The keyword must hold a non-empty list of schemas"
        const val NOT_A_MAP: String = "The keyword must hold a mapping of schemas"
        const val DUPLICATE: String = "The schema names a keyword twice"
        val NUMERIC: Set<String> = TypedKeywords.NUMBER + TypedKeywords.COUNT
    }
}
