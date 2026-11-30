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

package com.davils.kaml.schema

import com.davils.kaml.core.Yaml
import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.schema.index.Uris
import com.davils.kaml.schema.load.SchemaLoading
import com.davils.kaml.schema.model.JsonSchemaNode
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList
import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope

/**
 * Reads schemas, resolves their references and compiles them to a [JsonSchema], built with [jsonSchemaRegistry].
 *
 * A registry holds the settings every schema it reads shares: the [dialect] of a schema without `$schema`, whether
 * `format` is asserted, the [limits], the [resources] that references may point to, such as a shared definitions file,
 * and the [loader] that supplies other documents. kaml never touches the network: a reference resolves only to the
 * schema itself, to a resource or to what the loader returns, and only [load] asks the loader. The meta-schemas of
 * the drafts are not bundled; a schema that refers to one needs it as a resource or from the loader, while
 * `$schema` with the URI of a known draft needs nothing.
 *
 * A registry is immutable and safe to share between threads.
 *
 * @since 1.1.0
 */
public class JsonSchemaRegistry internal constructor(builder: JsonSchemaRegistryBuilder) : Validatable {
    /**
     * The draft of a schema that names none with `$schema`.
     *
     * @since 1.1.0
     */
    public val dialect: JsonSchemaDialect = builder.dialect

    /**
     * Whether `format` is asserted in every draft rather than only where a meta-schema asks for the
     * format-assertion vocabulary.
     *
     * @since 1.1.0
     */
    public val isFormatAsserted: Boolean = builder.isFormatAsserted

    /**
     * The limits of reading and of every validation.
     *
     * @since 1.1.0
     */
    public val limits: JsonSchemaLimits = builder.limits

    /**
     * The YAML reader that parses text, whose limits bound every parse.
     *
     * @since 1.1.0
     */
    public val yaml: Yaml = builder.yaml

    /**
     * The loader of documents the registry does not hold, or `null` for none.
     *
     * @since 1.1.0
     */
    public val loader: JsonSchemaLoader? = builder.loader

    private val documents: List<Pair<String, YamlNode>> = builder.documents.immutableList()

    /**
     * The URIs of the resources of the registry, in the order they were added.
     *
     * @since 1.1.0
     */
    public val resources: List<String> = documents.map { (uri, _) -> uri }.immutableList()

    /**
     * Reads [schema] with [uri] as its base URI and resolves its references against itself and the resources, without
     * asking the loader.
     *
     * @param schema the schema, a mapping or a boolean; it may come from an attacker.
     * @param uri the absolute URI of the schema, which relative references resolve against; [DEFAULT_URI] by default.
     * @return the compiled schema, the references that have no target, or the problems that refused the schema.
     * @since 1.1.0
     */
    public fun read(schema: YamlNode, uri: String = DEFAULT_URI): JsonSchemaReading = loading().read(schema, uri)

    /**
     * Reads the schema of the model [schema] as [read] does.
     *
     * @param schema the schema.
     * @param uri the absolute URI of the schema; [DEFAULT_URI] by default.
     * @return the compiled schema, the references that have no target, or the problems that refused the schema.
     * @since 1.1.0
     */
    public fun read(schema: JsonSchemaNode, uri: String = DEFAULT_URI): JsonSchemaReading = read(schema.toYaml(), uri)

    /**
     * Parses [text] as YAML or JSON with [yaml] and reads its single document as [read] does.
     *
     * @param text the text of the schema; it may come from an attacker.
     * @param uri the absolute URI of the schema; [DEFAULT_URI] by default.
     * @return the compiled schema, the references that have no target, or the problems that refused the schema, with
     * the code [JsonSchemaViolationCodes.UNREADABLE_TEXT] when the text is not a single document.
     * @since 1.1.0
     */
    public fun parse(text: String, uri: String = DEFAULT_URI): JsonSchemaReading = loading().parse(text, uri)

    /**
     * Reads [schema] as [read] does and asks the [loader] for every document a reference or a `$schema` needs that
     * the registry does not hold, until every reference resolves or the loader has no more to give.
     *
     * Every document the loader returns counts against [JsonSchemaLimits.maximumResources]; the loader is not asked
     * for more than that.
     *
     * @param schema the schema, a mapping or a boolean; it may come from an attacker.
     * @param uri the absolute URI of the schema; [DEFAULT_URI] by default.
     * @return the compiled schema, the references that have no target, or the problems that refused the schema.
     * @since 1.1.0
     */
    public suspend fun load(schema: YamlNode, uri: String = DEFAULT_URI): JsonSchemaReading {
        val source = loader ?: return read(schema, uri)
        return loading().load(schema, uri, source)
    }

    /**
     * Asks the [loader] for the schema at [uri] and reads it as [load] does.
     *
     * @param uri the absolute URI of the schema.
     * @return the compiled schema, the references that have no target, or the problems that refused the schema; the
     * schema itself is unresolved when there is no loader or the loader does not serve it.
     * @since 1.1.0
     */
    public suspend fun load(uri: String): JsonSchemaReading {
        val source = loader ?: return JsonSchemaReading.Unresolved(listOf(uri))
        return loading().load(uri, source)
    }

    /**
     * Checks that every resource has an absolute URI of its own and warns that draft 7 treats formats as
     * annotations unless asserted.
     *
     * @since 1.1.0
     */
    override fun ValidationScope.validate() {
        val relative = resources.filterNot(Uris::isAbsolute)
        val sorted = resources.sorted()
        val isDuplicated = sorted.zipWithNext().any { (first, second) -> first == second }
        if (relative.isNotEmpty()) fail(::resources, RELATIVE, JsonSchemaViolationCodes.INVALID_URI)
        if (isDuplicated) fail(::resources, DUPLICATE, JsonSchemaViolationCodes.DUPLICATE_RESOURCE)
    }

    /**
     * Returns the settings of the registry, never its resources.
     *
     * @return a text such as `JsonSchemaRegistry(dialect=Draft202012, isFormatAsserted=false, resources=2)`.
     * @since 1.1.0
     */
    override fun toString(): String =
        "JsonSchemaRegistry(dialect=$dialect, isFormatAsserted=$isFormatAsserted, resources=${resources.size}, " +
            "hasLoader=${loader != null})"

    private fun loading(): SchemaLoading = SchemaLoading(
        dialect = dialect,
        isFormatAsserted = isFormatAsserted,
        limits = limits,
        yaml = yaml,
        resources = documents,
    )

    /**
     * The default URI and the default registry.
     *
     * @since 1.1.0
     */
    public companion object {
        private const val RELATIVE: String = "every resource needs an absolute URI"
        private const val DUPLICATE: String = "every resource needs a URI of its own"

        /**
         * The URI of a schema read without one, `kaml:/schema`.
         *
         * @since 1.1.0
         */
        public const val DEFAULT_URI: String = "kaml:/schema"

        /**
         * A registry for draft 2020-12 with [JsonSchemaLimits.Untrusted], no resources, no loader and `format` as an
         * annotation.
         *
         * @since 1.1.0
         */
        public val Default: JsonSchemaRegistry = JsonSchemaRegistryBuilder().build()
    }
}
