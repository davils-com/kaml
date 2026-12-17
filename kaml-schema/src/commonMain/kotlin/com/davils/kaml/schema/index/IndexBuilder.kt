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

package com.davils.kaml.schema.index

import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.get
import com.davils.kaml.document.pointer.JsonPointer
import com.davils.kaml.schema.JsonSchemaDialect
import com.davils.kaml.schema.JsonSchemaLimits
import com.davils.kaml.schema.JsonSchemaProblem
import com.davils.kaml.schema.JsonSchemaViolationCodes
import com.davils.kaml.schema.instance.Instances
import com.davils.kaml.schema.read.KeywordShapes
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.OrderedMap
import com.davils.kore.core.collection.OrderedSet
import com.davils.kore.core.validation.violation.ViolationCode

internal class IndexBuilder(private val defaultDialect: JsonSchemaDialect, private val limits: JsonSchemaLimits) {
    private val resources = OrderedMap<String, SchemaAddress>()
    private val metaSchemas = OrderedMap<String, YamlNode>()
    private val anchors = OrderedMap<String, SchemaAddress>()
    private val dynamicAnchors = OrderedMap<String, SchemaAddress>()
    private val recursiveAnchors = OrderedSet<String>()
    private val scopes = OrderedMap<String, SchemaScope>()
    private val patterns = OrderedMap<String, PatternCheck>()
    private val references = ArrayList<Reference>()
    private val problems = ArrayList<JsonSchemaProblem>()
    private val missing = OrderedSet<String>()
    private val missingMetaSchemas = OrderedSet<String>()
    private val unresolved = OrderedSet<String>()
    private val shapes = KeywordShapes(limits)
    private var isRefused = false

    private val walking = DeepRecursiveFunction<Walk, Unit> { walk ->
        walked(walk.address, walk.parent, walk.isResourceRoot)
    }

    private val index: SchemaIndex
        get() = SchemaIndex(
            resources = resources,
            anchors = anchors,
            dynamicAnchors = dynamicAnchors,
            recursiveAnchors = recursiveAnchors,
            scopes = scopes,
            patterns = patterns,
        )

    fun build(documents: List<IndexedDocument>): IndexBuild {
        measure(documents)
        if (!isRefused) indexed(documents)
        return IndexBuild(
            missing = missing.toList(),
            missingMetaSchemas = missingMetaSchemas.toList(),
            unresolved = unresolved.toList(),
            index = index,
            problems = problems.toList(),
            isRefused = isRefused,
        )
    }

    private fun measure(documents: List<IndexedDocument>) {
        val nodes = documents.sumOf { indexed -> NodeCount.of(indexed.document.root) }
        val deep = documents.firstOrNull { indexed -> indexed.document.root.depth > limits.maximumSchemaDepth }
        val last = documents.last()
        val tooLarge = last.takeIf { nodes > limits.maximumSchemaNodes }
        tooLarge?.let { found -> refuse(found.document, JsonSchemaViolationCodes.TOO_MANY_NODES, NODES_MESSAGE) }
        deep?.let { found -> refuse(found.document, JsonSchemaViolationCodes.TOO_DEEP, DEPTH_MESSAGE) }
        val tooMany = last.takeIf { documents.size > limits.maximumResources }
        tooMany?.let { found -> refuse(found.document, JsonSchemaViolationCodes.TOO_MANY_RESOURCES, RESOURCES_MESSAGE) }
    }

    private fun indexed(documents: List<IndexedDocument>) {
        documents.forEach(::registered)
        documents.filter { indexed -> indexed.role == DocumentRole.Schema }.forEach { indexed ->
            val document = indexed.document
            val root = SchemaAddress(document, JsonPointer.ROOT, document.root)
            val scope = SchemaScope(
                baseUri = Uris.withoutFragment(document.uri),
                dialect = defaultDialect,
                vocabularies = Vocabulary.standard,
                resource = root,
            )
            walking(Walk(address = root, parent = scope, isResourceRoot = true))
        }
        resolveReferences()
    }

    private fun registered(indexed: IndexedDocument) {
        val document = indexed.document
        val base = Uris.withoutFragment(document.uri)
        if (indexed.role == DocumentRole.MetaSchema) {
            metaSchemas[base] = document.root
            return
        }
        if (base !in resources) resources[base] = SchemaAddress(document, JsonPointer.ROOT, document.root)
    }

    private suspend fun DeepRecursiveScope<Walk, Unit>.walked(
        address: SchemaAddress,
        parent: SchemaScope,
        isResourceRoot: Boolean,
    ) {
        val schema = address.node as? YamlNode.Mapping
        if (schema == null) {
            scopes[address.key] = parent
            return
        }
        val scope = scopeOf(address = address, schema = schema, parent = parent, isResourceRoot = isResourceRoot)
        scopes[address.key] = scope
        shapesOf(schema, address)
        referencesOf(schema, scope, address)
        patternsOf(schema, address)
        Subschemas.of(schema, scope.dialect).forEach { tokens ->
            address.child(tokens)?.let { child ->
                callRecursive(Walk(address = child, parent = scope, isResourceRoot = false))
            }
        }
    }

    private fun scopeOf(
        address: SchemaAddress,
        schema: YamlNode.Mapping,
        parent: SchemaScope,
        isResourceRoot: Boolean,
    ): SchemaScope {
        val identified = identified(address, schema, parent)
        val isNewResource = identified.baseUri != parent.baseUri || isResourceRoot
        val declared = Instances.textOf(schema[Keywords.SCHEMA])?.takeIf { isNewResource }
        val inherited = DialectChoice(identified.dialect, identified.vocabularies)
        val [dialect, vocabularies] = declared?.let { uri -> dialectOf(uri, address) } ?: inherited
        val scope = identified.copy(
            dialect = dialect,
            vocabularies = vocabularies,
            resource = address.takeIf { isNewResource } ?: identified.resource,
        )
        anchored(address, schema, scope)
        return scope
    }

    private fun identified(address: SchemaAddress, schema: YamlNode.Mapping, parent: SchemaScope): SchemaScope {
        val id = Instances.textOf(schema[Keywords.ID])
        val isLegacy = parent.dialect == JsonSchemaDialect.Draft07
        val isIgnored = isLegacy && (id?.startsWith("#") == true || schema[Keywords.REF] != null)
        val resolved = id?.takeIf { !isIgnored }?.let { reference -> resolvedId(address, parent, reference) }
        if (resolved == null) return parent
        val base = Uris.withoutFragment(resolved)
        if (base !in resources) resources[base] = address
        return parent.copy(baseUri = base, resource = address)
    }

    private fun resolvedId(address: SchemaAddress, parent: SchemaScope, reference: String): String? {
        val resolved = Uris.resolve(base = parent.baseUri, reference = reference)
        if (resolved == null) {
            problem(
                address = address,
                keyword = Keywords.ID,
                code = JsonSchemaViolationCodes.INVALID_URI,
                message = INVALID_ID,
            )
        }
        return resolved
    }

    private fun dialectOf(uri: String, address: SchemaAddress): DialectChoice? {
        val known = Dialects.named(uri)?.let { dialect -> DialectChoice(dialect, Vocabulary.standard) }
        if (known != null || Dialects.isRetired(uri)) return known ?: retired(address)
        return customDialectOf(uri, address)
    }

    private fun retired(address: SchemaAddress): DialectChoice? {
        refuse(
            address = address,
            keyword = Keywords.SCHEMA,
            code = JsonSchemaViolationCodes.UNSUPPORTED_DIALECT,
            message = RETIRED_MESSAGE,
        )
        return null
    }

    private fun customDialectOf(uri: String, address: SchemaAddress): DialectChoice? {
        val resolved = Uris.resolve(base = address.document.uri, reference = uri) ?: uri
        val base = Uris.withoutFragment(resolved)
        val meta = metaSchemas[base] ?: resources[base]?.node
        if (meta == null) missingMetaSchemas.add(base)
        return meta?.let { found -> metaDialectOf(found, address) }
    }

    private fun metaDialectOf(meta: YamlNode, address: SchemaAddress): DialectChoice? {
        val declared = Instances.textOf(meta[Keywords.SCHEMA])
        val dialect = declared?.let(Dialects::named) ?: return retired(address)
        val vocabularies = meta[Keywords.VOCABULARY] as? YamlNode.Mapping
        return DialectChoice(dialect, vocabulariesOf(vocabularies, address))
    }

    private fun vocabulariesOf(mapping: YamlNode.Mapping?, address: SchemaAddress): Set<Vocabulary> {
        if (mapping == null) return Vocabulary.standard
        val members = Instances.membersOf(mapping)
        val unknown = members.filter { member -> Vocabulary.named(member.name) == null }
        val isRequiredUnknown = unknown.any { member -> (member.value as? YamlNode.Scalar)?.value == TRUE }
        if (isRequiredUnknown) {
            refuse(
                address = address,
                keyword = Keywords.SCHEMA,
                code = JsonSchemaViolationCodes.UNKNOWN_VOCABULARY,
                message = VOCABULARY_MESSAGE,
            )
        }
        return members.mapNotNull { member -> Vocabulary.named(member.name) }.toSet() + Vocabulary.Core
    }

    private fun anchored(address: SchemaAddress, schema: YamlNode.Mapping, scope: SchemaScope) {
        val legacy = legacyAnchorOf(schema, scope)
        val modern = Instances.textOf(schema[Keywords.ANCHOR])?.takeIf {
            scope.dialect != JsonSchemaDialect.Draft07
        }
        listOfNotNull(legacy, modern).forEach { anchor -> anchors.putIfAbsent("${scope.baseUri}#$anchor", address) }
        val isLatest = scope.dialect == JsonSchemaDialect.Draft202012
        val dynamic = Instances.textOf(schema[Keywords.DYNAMIC_ANCHOR])?.takeIf { isLatest }
        dynamic?.let { anchor -> registerDynamic("${scope.baseUri}#$anchor", address) }
        val isRecursive = (schema[Keywords.RECURSIVE_ANCHOR] as? YamlNode.Scalar)?.value == TRUE
        if (isRecursive && scope.dialect == JsonSchemaDialect.Draft201909) recursiveAnchors.add(address.key)
    }

    private fun registerDynamic(key: String, address: SchemaAddress) {
        anchors.putIfAbsent(key, address)
        dynamicAnchors.putIfAbsent(key, address)
    }

    private fun shapesOf(schema: YamlNode.Mapping, address: SchemaAddress) {
        shapes.problemsOf(schema).forEach { [keyword, message] ->
            refuse(
                address = address,
                keyword = keyword,
                code = JsonSchemaViolationCodes.INVALID_KEYWORD,
                message = message,
            )
        }
    }

    private fun referencesOf(schema: YamlNode.Mapping, scope: SchemaScope, address: SchemaAddress) {
        referenceKeywords.forEach { keyword ->
            val text = Instances.textOf(schema[keyword])
            text?.let { reference ->
                references.add(
                    Reference(scope = scope, text = reference, address = address, keyword = keyword),
                )
            }
        }
    }

    private fun patternsOf(schema: YamlNode.Mapping, address: SchemaAddress) {
        val pattern = Instances.textOf(schema[Keywords.PATTERN])
        pattern?.let { text -> compiled(text, address, Keywords.PATTERN) }
        val keyed = schema[Keywords.PATTERN_PROPERTIES] as? YamlNode.Mapping
        keyed?.run { keys.forEach { key -> compiled(Instances.keyOf(key), address, Keywords.PATTERN_PROPERTIES) } }
    }

    private fun compiled(pattern: String, address: SchemaAddress, keyword: String) {
        val check = patterns.getOrPut(pattern) { PatternCheck.of(pattern, limits) }
        check.problem?.let { code ->
            problem(
                address = address,
                keyword = keyword,
                code = code,
                message = PATTERN_MESSAGE,
            )
        }
    }

    private fun resolveReferences() {
        var position = 0
        while (position < references.size) {
            val reference = references[position]
            position++
            val absolute = Uris.resolve(base = reference.scope.baseUri, reference = reference.text)
            if (absolute == null) invalidReference(reference)
            absolute?.let(::target)
        }
    }

    private fun invalidReference(reference: Reference) {
        problem(
            address = reference.address,
            keyword = reference.keyword,
            code = JsonSchemaViolationCodes.INVALID_URI,
            message = INVALID_REF,
        )
        unresolved.add(reference.text)
    }

    private fun target(absolute: String) {
        val base = Uris.withoutFragment(absolute)
        if (base !in resources) {
            missing.add(base)
            unresolved.add(absolute)
            return
        }
        val target = index.located(absolute)
        if (target == null) unresolved.add(absolute)
        val unwalked = target?.takeIf { found -> found.key !in scopes }
        val scope = unwalked?.let(index::scopeOf)
        if (unwalked != null && scope != null) walking(Walk(address = unwalked, parent = scope, isResourceRoot = false))
    }

    private fun refuse(document: SchemaDocument, code: ViolationCode, message: String) {
        isRefused = true
        problems.add(JsonSchemaProblem(code = code, location = JsonPointer.ROOT, uri = document.uri, message = message))
    }

    private fun refuse(address: SchemaAddress, keyword: String, code: ViolationCode, message: String) {
        isRefused = true
        problem(address = address, keyword = keyword, code = code, message = message)
    }

    private fun problem(address: SchemaAddress, keyword: String, code: ViolationCode, message: String) {
        val location = address.pointer.child(keyword)
        problems.add(JsonSchemaProblem(code = code, location = location, uri = address.document.uri, message = message))
    }

    private class Walk(val address: SchemaAddress, val parent: SchemaScope, val isResourceRoot: Boolean)

    private data class DialectChoice(val dialect: JsonSchemaDialect, val vocabularies: Set<Vocabulary>)

    private companion object {
        const val TRUE: String = "true"
        const val NODES_MESSAGE: String = "The schema has more nodes than maximumSchemaNodes allows"
        const val DEPTH_MESSAGE: String = "The schema nests deeper than maximumSchemaDepth allows"
        const val RESOURCES_MESSAGE: String = "The schema needs more documents than maximumResources allows"
        const val RETIRED_MESSAGE: String = "The schema names a draft that is not supported"
        const val VOCABULARY_MESSAGE: String = "The meta-schema requires a vocabulary that is not supported"
        const val PATTERN_MESSAGE: String = "The pattern cannot run in linear time within its limits"
        const val INVALID_ID: String = $$"The $id is not a URI reference"
        const val INVALID_REF: String = "The reference is not a URI reference"
        val referenceKeywords: List<String> = listOf(Keywords.REF, Keywords.DYNAMIC_REF, Keywords.RECURSIVE_REF)
    }
}

private fun <V : Any> OrderedMap<String, V>.putIfAbsent(key: String, value: V) {
    if (key !in this) this[key] = value
}

private fun legacyAnchorOf(schema: YamlNode.Mapping, scope: SchemaScope): String? {
    val isLegacy = scope.dialect == JsonSchemaDialect.Draft07 && schema[Keywords.REF] == null
    val id = Instances.textOf(schema[Keywords.ID])?.takeIf { isLegacy } ?: return null
    val fragment = Uris.resolve(base = scope.baseUri, reference = id)?.let(Uris::fragmentOf)
    return fragment?.takeIf { it.isNotEmpty() }
}
