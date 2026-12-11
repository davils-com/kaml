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

package com.davils.kaml.schema.load

import com.davils.kaml.core.Yaml
import com.davils.kaml.core.YamlParseResult
import com.davils.kaml.core.model.YamlTag
import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.document.pointer.JsonPointer
import com.davils.kaml.schema.JsonSchema
import com.davils.kaml.schema.JsonSchemaDialect
import com.davils.kaml.schema.JsonSchemaLimits
import com.davils.kaml.schema.JsonSchemaLoader
import com.davils.kaml.schema.JsonSchemaProblem
import com.davils.kaml.schema.JsonSchemaReading
import com.davils.kaml.schema.JsonSchemaViolationCodes
import com.davils.kaml.schema.index.DocumentRole
import com.davils.kaml.schema.index.IndexBuild
import com.davils.kaml.schema.index.IndexBuilder
import com.davils.kaml.schema.index.IndexedDocument
import com.davils.kaml.schema.index.SchemaAddress
import com.davils.kaml.schema.index.SchemaDocument
import com.davils.kaml.schema.index.Uris
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.OrderedSet
import com.davils.kore.core.validation.violation.ViolationCode

internal class SchemaLoading(
    private val dialect: JsonSchemaDialect,
    private val isFormatAsserted: Boolean,
    private val limits: JsonSchemaLimits,
    private val yaml: Yaml,
    private val resources: List<Pair<String, YamlNode>>,
) {
    private val fetched = ArrayList<Pair<String, IndexedSource>>()
    private val tried = OrderedSet<String>()
    private var isOverResources = false

    fun read(schema: YamlNode, uri: String): JsonSchemaReading = when (val attempt = attempt(schema, uri)) {
        is LoadAttempt.Done -> attempt.reading
        is LoadAttempt.Pending -> unresolved(attempt)
    }

    fun parse(text: String, uri: String): JsonSchemaReading {
        val root = parsed(text) ?: return refused(uri, JsonSchemaViolationCodes.UNREADABLE_TEXT, UNREADABLE)
        return read(root, uri)
    }

    suspend fun load(schema: YamlNode, uri: String, loader: JsonSchemaLoader): JsonSchemaReading {
        var attempt = attempt(schema, uri)
        var isProgressing = true
        while (attempt is LoadAttempt.Pending && isProgressing) {
            (val missing, val missingMetaSchemas) = attempt.build
            val upgrades = missing.filter(::isMetaSchema)
            upgrades.forEach(::upgrade)
            val wanted = (missing + missingMetaSchemas).filter { base -> base !in tried }
            isProgressing = wanted.isNotEmpty() || upgrades.isNotEmpty()
            wanted.forEach { base -> fetch(base, base in missing, loader) }
            attempt = attempt(schema, uri)
        }
        return when (attempt) {
            is LoadAttempt.Done -> attempt.reading
            is LoadAttempt.Pending -> unresolved(attempt)
        }
    }

    suspend fun load(uri: String, loader: JsonSchemaLoader): JsonSchemaReading {
        val base = Uris.withoutFragment(uri)
        val text = loader.load(base) ?: return JsonSchemaReading.Unresolved(listOf(uri))
        return loadText(text, base, loader)
    }

    private suspend fun loadText(text: String, base: String, loader: JsonSchemaLoader): JsonSchemaReading {
        val root = parsed(text) ?: return refused(base, JsonSchemaViolationCodes.UNREADABLE_TEXT, UNREADABLE)
        return load(root, base, loader)
    }

    private fun isMetaSchema(base: String): Boolean =
        fetched.any { [source, indexed] -> source == base && indexed.role == DocumentRole.MetaSchema }

    private fun upgrade(base: String) {
        val position = fetched.indexOfFirst { [source, _] -> source == base }
        val [source, indexed] = fetched[position]
        fetched[position] = source to IndexedSource(indexed.root, DocumentRole.Schema)
    }

    private suspend fun fetch(base: String, isSchema: Boolean, loader: JsonSchemaLoader) {
        tried.add(base)
        val count = 1 + resources.size + fetched.size
        isOverResources = isOverResources || count >= limits.maximumResources
        val text = loader.takeIf { !isOverResources }?.load(base)
        val root = text?.let(::parsed)
        val role = DocumentRole.Schema.takeIf { isSchema } ?: DocumentRole.MetaSchema
        root?.let { node -> fetched.add(base to IndexedSource(node, role)) }
    }

    private fun attempt(schema: YamlNode, uri: String): LoadAttempt {
        val isSchema = schema is YamlNode.Mapping || (schema as? YamlNode.Scalar)?.tag == YamlTag.BOOLEAN
        val problem = notASchema(uri).takeIf { !isSchema } ?: notAbsolute(uri).takeIf { !Uris.isAbsolute(uri) }
            ?: tooManyResources(uri).takeIf { isOverResources }
        if (problem != null) return LoadAttempt.Done(JsonSchemaReading.Invalid(listOf(problem)))
        return built(documentsOf(schema, uri))
    }

    private fun built(documents: List<IndexedDocument>): LoadAttempt {
        val build = IndexBuilder(dialect, limits).build(documents)
        val isPending =
            build.missing.isNotEmpty() || build.missingMetaSchemas.isNotEmpty() || build.unresolved.isNotEmpty()
        val refused = JsonSchemaReading.Invalid(build.problems).takeIf { build.isRefused }
        val waiting = refused?.let(LoadAttempt::Done) ?: LoadAttempt.Pending(build).takeIf { isPending }
        return waiting ?: compiled(documents, build)
    }

    private fun compiled(documents: List<IndexedDocument>, build: IndexBuild): LoadAttempt {
        val document = documents.first().document
        val root = SchemaAddress(document, JsonPointer.ROOT, document.root)
        val rootDialect = build.index.scopeOf(root)?.dialect ?: dialect
        val compiled = JsonSchema(
            index = build.index,
            root = root,
            dialect = rootDialect,
            isFormatAsserted = isFormatAsserted,
            limits = limits,
            problems = build.problems,
        )
        return LoadAttempt.Done(JsonSchemaReading.Read(compiled))
    }

    private fun documentsOf(schema: YamlNode, uri: String): List<IndexedDocument> {
        val sources = buildList {
            add(uri to IndexedSource(schema, DocumentRole.Schema))
            addAll(resources.map { [resource, node] -> resource to IndexedSource(node, DocumentRole.Schema) })
            addAll(fetched)
        }
        return sources.mapIndexed { ordinal, [source, indexed] ->
            IndexedDocument(SchemaDocument(indexed.root, source, ordinal), indexed.role)
        }
    }

    private fun unresolved(attempt: LoadAttempt.Pending): JsonSchemaReading {
        (val unresolved, val missingMetaSchemas) = attempt.build
        return JsonSchemaReading.Unresolved(unresolved + missingMetaSchemas)
    }

    private fun parsed(text: String): YamlNode? {
        val result = yaml.parse(text) as? YamlParseResult.Parsed ?: return null
        return result.stream.single?.root
    }

    private fun refused(uri: String, code: ViolationCode, message: String): JsonSchemaReading =
        JsonSchemaReading.Invalid(
            listOf(JsonSchemaProblem(code = code, location = JsonPointer.ROOT, uri = uri, message = message)),
        )

    private fun notASchema(uri: String): JsonSchemaProblem = JsonSchemaProblem(
        code = JsonSchemaViolationCodes.NOT_A_SCHEMA,
        location = JsonPointer.ROOT,
        uri = uri,
        message = NOT_A_SCHEMA,
    )

    private fun tooManyResources(uri: String): JsonSchemaProblem = JsonSchemaProblem(
        code = JsonSchemaViolationCodes.TOO_MANY_RESOURCES,
        location = JsonPointer.ROOT,
        uri = uri,
        message = TOO_MANY_RESOURCES,
    )

    private fun notAbsolute(uri: String): JsonSchemaProblem = JsonSchemaProblem(
        code = JsonSchemaViolationCodes.INVALID_URI,
        location = JsonPointer.ROOT,
        uri = uri,
        message = NOT_ABSOLUTE,
    )

    private data class IndexedSource(val root: YamlNode, val role: DocumentRole)

    private companion object {
        const val UNREADABLE: String = "The text is not a single YAML or JSON document"
        const val NOT_A_SCHEMA: String = "A schema must be a mapping or a boolean"
        const val NOT_ABSOLUTE: String = "The URI of a schema must be absolute"
        const val TOO_MANY_RESOURCES: String = "The schema needs more documents than maximumResources allows"
    }
}
