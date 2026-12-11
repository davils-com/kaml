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

import com.davils.kaml.core.node.YamlEntry
import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.yamlMapping
import com.davils.kaml.core.node.yamlScalar
import com.davils.kaml.core.node.yamlSequence
import com.davils.kaml.schema.JsonSchemaLimits
import com.davils.kaml.schema.JsonSchemaViolationCodes
import com.davils.kaml.schema.read.ModelReader
import com.davils.kaml.schema.read.TypedKeywords
import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.OrderedMap
import com.davils.kore.core.dsl.ValidatingBuilder
import com.davils.kore.core.text.SafeText
import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope
import com.davils.kore.core.validation.validate
import com.davils.kore.core.validation.violation.ViolationCode
import com.davils.kore.core.validation.violation.ViolationPath

/**
 * The builder of a schema behind [jsonSchema], and of every subschema in it.
 *
 * Each typed block, such as [string] or [integer], adds its type to `type` and its keywords to the schema, so
 * calling two of them allows both types. Building reads the schema into the model, which checks the shape of every
 * keyword, and validates it: a lower bound above its upper bound and a pattern that cannot run in linear time are
 * errors, as is a [keyword] that the builder types itself.
 *
 * A builder is not thread-safe and belongs to the block it is given to.
 *
 * @since 1.1.0
 */
@DavilsDsl
public class JsonSchemaBuilder internal constructor() : ValidatingBuilder<JsonSchemaObject>() {
    override val subject: String get() = "json schema"

    private val types = ArrayList<String>()
    private val keywords = ArrayList<Pair<String, YamlNode>>()
    private val properties = OrderedMap<String, YamlNode>()
    private val required = ArrayList<String>()
    private val oneOf = ArrayList<YamlNode>()
    private val anyOf = ArrayList<YamlNode>()
    private val definitions = OrderedMap<String, YamlNode>()
    private val extensions = OrderedMap<String, YamlNode>()
    private val refused = ArrayList<String>()

    /**
     * The `title`, or `null` for none.
     *
     * @since 1.1.0
     */
    public var title: String? = null

    /**
     * The `description`, or `null` for none.
     *
     * @since 1.1.0
     */
    public var description: String? = null

    /**
     * The `default`, or `null` for none.
     *
     * @since 1.1.0
     */
    public var default: YamlNode? = null

    /**
     * Whether the schema is `deprecated`; `false` by default.
     *
     * @since 1.1.0
     */
    public var isDeprecated: Boolean = false

    /**
     * Whether the value is `readOnly`; `false` by default.
     *
     * @since 1.1.0
     */
    public var isReadOnly: Boolean = false

    /**
     * Whether the value is `writeOnly`, such as a secret; `false` by default.
     *
     * @since 1.1.0
     */
    public var isWriteOnly: Boolean = false

    /**
     * Whether a mapping may have no keys but its [property] ones, which sets `additionalProperties` to `false`;
     * `false` by default.
     *
     * @since 1.1.0
     */
    public var isClosed: Boolean = false

    /**
     * Allows strings, with the keywords [configure] sets.
     *
     * @param configure the block that sets the keywords of strings.
     * @since 1.1.0
     */
    public fun string(configure: JsonSchemaStringBuilder.() -> Unit = {}) {
        val builder = JsonSchemaStringBuilder()
        builder.configure()
        typed(STRING, builder.keywords())
    }

    /**
     * Allows integers, with the keywords [configure] sets.
     *
     * @param configure the block that sets the keywords of integers.
     * @since 1.1.0
     */
    public fun integer(configure: JsonSchemaIntegerBuilder.() -> Unit = {}) {
        val builder = JsonSchemaIntegerBuilder()
        builder.configure()
        typed(INTEGER, builder.keywords())
    }

    /**
     * Allows numbers, with the keywords [configure] sets.
     *
     * @param configure the block that sets the keywords of numbers.
     * @since 1.1.0
     */
    public fun number(configure: JsonSchemaNumberBuilder.() -> Unit = {}) {
        val builder = JsonSchemaNumberBuilder()
        builder.configure()
        typed(NUMBER, builder.keywords())
    }

    /**
     * Allows `true` and `false`.
     *
     * @since 1.1.0
     */
    public fun boolean() {
        typed(BOOLEAN, emptyList())
    }

    /**
     * Allows `null`.
     *
     * @since 1.1.0
     */
    public fun nullable() {
        typed(NULL, emptyList())
    }

    /**
     * Allows sequences, with the keywords [configure] sets.
     *
     * @param configure the block that sets the keywords of sequences.
     * @since 1.1.0
     */
    public fun array(configure: JsonSchemaArrayBuilder.() -> Unit = {}) {
        val builder = JsonSchemaArrayBuilder()
        builder.configure()
        typed(ARRAY, builder.keywords())
    }

    /**
     * Declares the key [name] of a mapping with the schema [configure] builds; the first property allows mappings.
     *
     * @param name the key; a second property with the same key replaces the first.
     * @param isRequired whether a mapping must have the key.
     * @param configure the block that builds the schema of the value.
     * @since 1.1.0
     */
    public fun property(name: String, isRequired: Boolean = false, configure: JsonSchemaBuilder.() -> Unit) {
        if (properties.size == 0) types.add(OBJECT)
        properties[name] = nested(configure)
        if (isRequired && name !in required) required.add(name)
    }

    /**
     * Allows only the strings [values], as `enum`.
     *
     * @param values the allowed strings.
     * @since 1.1.0
     */
    public fun values(vararg values: String) {
        keywords.add(ENUM to yamlSequence(values.map(::yamlScalar)))
    }

    /**
     * Adds an alternative to `oneOf`.
     *
     * @param configure the block that builds the alternative.
     * @since 1.1.0
     */
    public fun oneOf(configure: JsonSchemaBuilder.() -> Unit) {
        oneOf.add(nested(configure))
    }

    /**
     * Adds an alternative to `anyOf`.
     *
     * @param configure the block that builds the alternative.
     * @since 1.1.0
     */
    public fun anyOf(configure: JsonSchemaBuilder.() -> Unit) {
        anyOf.add(nested(configure))
    }

    /**
     * Refers to the schema at [uri] with `$ref`, such as `#/$defs/server`.
     *
     * @param uri the URI reference.
     * @since 1.1.0
     */
    public fun reference(uri: String) {
        keywords.add(REF to yamlScalar(uri))
    }

    /**
     * Adds the definition [name] to `$defs`, which `#/$defs/<name>` refers to.
     *
     * @param name the name of the definition.
     * @param configure the block that builds the definition.
     * @since 1.1.0
     */
    public fun definition(name: String, configure: JsonSchemaBuilder.() -> Unit) {
        definitions[name] = nested(configure)
    }

    /**
     * Adds a keyword the builder does not type, such as `x-requires-restart`.
     *
     * A keyword the model types, such as `minimum`, or one that starts with `$` is an error of the build; set it
     * through its typed function instead.
     *
     * @param name the name of the keyword.
     * @param value the value.
     * @since 1.1.0
     */
    public fun keyword(name: String, value: YamlNode) {
        if (name in TypedKeywords.all || name.startsWith("$")) refused.add(name)
        extensions[name] = value
    }

    override fun assemble(): JsonSchemaObject {
        val parsing = ModelReader(JsonSchemaLimits.Untrusted).read(node())
        val reserved = refused.map { name ->
            JsonSchemaViolationCodes.RESERVED_KEYWORD to "${SafeText.quoted(name)} has a typed function or is reserved"
        }
        val shaped = (parsing as? JsonSchemaParsing.Failed)?.problems.orEmpty().map { problem ->
            problem.code to "${SafeText.quoted(problem.location.text)}: ${problem.message}"
        }
        val report = Rejections(reserved + shaped).validate(subject)
        adopt(report.violations, ViolationPath.ROOT)
        val schema = (parsing as? JsonSchemaParsing.Parsed)?.schema as? JsonSchemaObject
        return schema ?: EMPTY
    }

    internal fun node(): YamlNode {
        val annotations = listOfNotNull(
            title?.let { value -> "title" to yamlScalar(value) },
            description?.let { value -> "description" to yamlScalar(value) },
            default?.let { value -> "default" to value },
            ("deprecated" to yamlScalar(true)).takeIf { isDeprecated },
            ("readOnly" to yamlScalar(true)).takeIf { isReadOnly },
            ("writeOnly" to yamlScalar(true)).takeIf { isWriteOnly },
        )
        val type = typeNode()
        val structure = listOfNotNull(
            (TYPE to type).takeIf { types.isNotEmpty() },
            ("properties" to mapping(properties.entries)).takeIf { properties.size > 0 },
            ("required" to yamlSequence(required.map(::yamlScalar))).takeIf { required.isNotEmpty() },
            ("additionalProperties" to yamlScalar(false)).takeIf { isClosed },
            ("oneOf" to yamlSequence(oneOf.toList())).takeIf { oneOf.isNotEmpty() },
            ("anyOf" to yamlSequence(anyOf.toList())).takeIf { anyOf.isNotEmpty() },
            ($$"$defs" to mapping(definitions.entries)).takeIf { definitions.size > 0 },
        )
        val all = buildList {
            addAll(annotations)
            addAll(structure)
            addAll(keywords)
            addAll(extensions.entries)
        }
        val unique = all.distinctBy { [name, _] -> name }
        return mapping(unique)
    }

    private fun typeNode(): YamlNode {
        if (types.size == 1) return yamlScalar(types.single())
        return yamlSequence(types.map(::yamlScalar))
    }

    private fun nested(configure: JsonSchemaBuilder.() -> Unit): YamlNode {
        val builder = JsonSchemaBuilder()
        builder.configure()
        refused.addAll(builder.refused)
        return builder.node()
    }

    private fun typed(type: String, rules: List<Pair<String, YamlNode>>) {
        if (type !in types) types.add(type)
        keywords.addAll(rules)
    }

    private fun mapping(members: List<Pair<String, YamlNode>>): YamlNode =
        yamlMapping(members.map { [key, value] -> YamlEntry(yamlScalar(key), value) })

    private class Rejections(private val problems: List<Pair<ViolationCode, String>>) : Validatable {
        override fun ValidationScope.validate() {
            problems.forEach { [code, message] -> fail(message, code) }
        }
    }

    private companion object {
        const val TYPE: String = "type"
        const val STRING: String = "string"
        const val INTEGER: String = "integer"
        const val NUMBER: String = "number"
        const val BOOLEAN: String = "boolean"
        const val NULL: String = "null"
        const val ARRAY: String = "array"
        const val OBJECT: String = "object"
        const val ENUM: String = "enum"
        const val REF: String = $$"$ref"
        val EMPTY: JsonSchemaObject = emptyObject()
    }
}

private fun emptyObject(): JsonSchemaObject {
    val parsing = ModelReader(JsonSchemaLimits.Untrusted).read(yamlMapping(emptyList()))
    return (parsing as JsonSchemaParsing.Parsed).schema as JsonSchemaObject
}
