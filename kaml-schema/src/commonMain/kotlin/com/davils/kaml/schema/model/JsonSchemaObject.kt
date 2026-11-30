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
import com.davils.kaml.schema.JsonSchemaLimits
import com.davils.kaml.schema.read.ObjectRules
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope

/**
 * A schema that is a mapping of keywords, read into types a caller can walk, such as to compare two versions of a
 * schema.
 *
 * Every keyword of the vocabularies of draft 2020-12 has a typed property: a subschema is a [JsonSchemaNode], a number
 * an exact [JsonSchemaNumber], a count a [Long] and a list or a map an immutable collection whose maps keep the order
 * of the schema and find keys by comparison, never by hash code. A property is `null`, empty or `false` when the
 * schema does not have its keyword. Every other keyword, such as `x-requires-restart` or the `definitions` of draft
 * 7, is kept as it is in [extensions].
 *
 * The object holds the mapping it was read from, so [toYaml] returns it unchanged. It is immutable and safe to share
 * between threads.
 *
 * @since 1.1.0
 */
public class JsonSchemaObject internal constructor(private val parts: ObjectParts) : JsonSchemaNode, Validatable {
    /**
     * The `$id`: the URI that identifies this schema as a resource.
     *
     * @since 1.1.0
     */
    public val id: String? = parts.text("\$id")

    /**
     * The `$schema`: the URI of the dialect or meta-schema.
     *
     * @since 1.1.0
     */
    public val schema: String? = parts.text("\$schema")

    /**
     * The `$anchor`: a plain name other schemas can refer to.
     *
     * @since 1.1.0
     */
    public val anchor: String? = parts.text("\$anchor")

    /**
     * The `$dynamicAnchor`: a name `$dynamicRef` resolves in the dynamic scope.
     *
     * @since 1.1.0
     */
    public val dynamicAnchor: String? = parts.text("\$dynamicAnchor")

    /**
     * The `$ref`: the URI reference of the schema this one applies.
     *
     * @since 1.1.0
     */
    public val ref: String? = parts.text("\$ref")

    /**
     * The `$dynamicRef`: a reference resolved in the dynamic scope.
     *
     * @since 1.1.0
     */
    public val dynamicRef: String? = parts.text("\$dynamicRef")

    /**
     * The `$comment`: a note for maintainers that validation ignores.
     *
     * @since 1.1.0
     */
    public val comment: String? = parts.text("\$comment")

    /**
     * The `$defs`: the definitions this schema holds, by name.
     *
     * @since 1.1.0
     */
    public val defs: Map<String, JsonSchemaNode> = parts.schemaMap("\$defs")

    /**
     * The `allOf`: schemas a value must match all of.
     *
     * @since 1.1.0
     */
    public val allOf: List<JsonSchemaNode> = parts.schemas("allOf")

    /**
     * The `anyOf`: schemas a value must match one or more of.
     *
     * @since 1.1.0
     */
    public val anyOf: List<JsonSchemaNode> = parts.schemas("anyOf")

    /**
     * The `oneOf`: schemas a value must match exactly one of.
     *
     * @since 1.1.0
     */
    public val oneOf: List<JsonSchemaNode> = parts.schemas("oneOf")

    /**
     * The `not`: a schema a value must not match.
     *
     * @since 1.1.0
     */
    public val not: JsonSchemaNode? = parts.schema("not")

    /**
     * The `if`: the condition that chooses between [thenSchema] and [elseSchema].
     *
     * @since 1.1.0
     */
    public val ifSchema: JsonSchemaNode? = parts.schema("if")

    /**
     * The `then`: the schema a value that matches [ifSchema] must match.
     *
     * @since 1.1.0
     */
    public val thenSchema: JsonSchemaNode? = parts.schema("then")

    /**
     * The `else`: the schema a value that does not match [ifSchema] must match.
     *
     * @since 1.1.0
     */
    public val elseSchema: JsonSchemaNode? = parts.schema("else")

    /**
     * The `dependentSchemas`: schemas a mapping must match when it has the key they are named by.
     *
     * @since 1.1.0
     */
    public val dependentSchemas: Map<String, JsonSchemaNode> = parts.schemaMap("dependentSchemas")

    /**
     * The `prefixItems`: the schemas of the first items of a sequence, by position.
     *
     * @since 1.1.0
     */
    public val prefixItems: List<JsonSchemaNode> = parts.schemas("prefixItems")

    /**
     * The `items`: the schema of every item after [prefixItems].
     *
     * @since 1.1.0
     */
    public val items: JsonSchemaNode? = parts.schema("items")

    /**
     * The `contains`: a schema some items must match.
     *
     * @since 1.1.0
     */
    public val contains: JsonSchemaNode? = parts.schema("contains")

    /**
     * The `properties`: the schemas of the keys of a mapping, by name.
     *
     * @since 1.1.0
     */
    public val properties: Map<String, JsonSchemaNode> = parts.schemaMap("properties")

    /**
     * The `patternProperties`: the schemas of the keys that match a pattern, by pattern.
     *
     * @since 1.1.0
     */
    public val patternProperties: Map<String, JsonSchemaNode> = parts.schemaMap("patternProperties")

    /**
     * The `additionalProperties`: the schema of every key neither [properties] nor [patternProperties] covers.
     *
     * @since 1.1.0
     */
    public val additionalProperties: JsonSchemaNode? = parts.schema("additionalProperties")

    /**
     * The `propertyNames`: the schema every key of a mapping must match.
     *
     * @since 1.1.0
     */
    public val propertyNames: JsonSchemaNode? = parts.schema("propertyNames")

    /**
     * The `unevaluatedItems`: the schema of every item no other keyword evaluated.
     *
     * @since 1.1.0
     */
    public val unevaluatedItems: JsonSchemaNode? = parts.schema("unevaluatedItems")

    /**
     * The `unevaluatedProperties`: the schema of every key no other keyword evaluated.
     *
     * @since 1.1.0
     */
    public val unevaluatedProperties: JsonSchemaNode? = parts.schema("unevaluatedProperties")

    /**
     * The `type`: the types a value may have, empty when the schema does not restrict the type.
     *
     * @since 1.1.0
     */
    public val types: List<JsonSchemaType> = parts.types("type")

    /**
     * The `enum`: the values a value must be one of, or `null` when the schema has no `enum`.
     *
     * @since 1.1.0
     */
    public val enum: List<YamlNode>? = parts.nodes("enum")

    /**
     * The `const`: the value a value must equal.
     *
     * @since 1.1.0
     */
    public val const: YamlNode? = parts.node("const")

    /**
     * The `multipleOf`: the number a number must be a multiple of.
     *
     * @since 1.1.0
     */
    public val multipleOf: JsonSchemaNumber? = parts.number("multipleOf")

    /**
     * The `maximum`: the number a number must not exceed.
     *
     * @since 1.1.0
     */
    public val maximum: JsonSchemaNumber? = parts.number("maximum")

    /**
     * The `exclusiveMaximum`: the number a number must stay below.
     *
     * @since 1.1.0
     */
    public val exclusiveMaximum: JsonSchemaNumber? = parts.number("exclusiveMaximum")

    /**
     * The `minimum`: the number a number must not fall below.
     *
     * @since 1.1.0
     */
    public val minimum: JsonSchemaNumber? = parts.number("minimum")

    /**
     * The `exclusiveMinimum`: the number a number must stay above.
     *
     * @since 1.1.0
     */
    public val exclusiveMinimum: JsonSchemaNumber? = parts.number("exclusiveMinimum")

    /**
     * The `maxLength`: the most code points of a text.
     *
     * @since 1.1.0
     */
    public val maxLength: Long? = parts.count("maxLength")

    /**
     * The `minLength`: the fewest code points of a text.
     *
     * @since 1.1.0
     */
    public val minLength: Long? = parts.count("minLength")

    /**
     * The `pattern`: the regular expression of ECMA-262 a text must match somewhere.
     *
     * @since 1.1.0
     */
    public val pattern: String? = parts.text("pattern")

    /**
     * The `maxItems`: the most items of a sequence.
     *
     * @since 1.1.0
     */
    public val maxItems: Long? = parts.count("maxItems")

    /**
     * The `minItems`: the fewest items of a sequence.
     *
     * @since 1.1.0
     */
    public val minItems: Long? = parts.count("minItems")

    /**
     * Whether `uniqueItems` forbids a sequence to hold an item twice.
     *
     * @since 1.1.0
     */
    public val isUniqueItems: Boolean = parts.flag("uniqueItems")

    /**
     * The `maxContains`: the most items that may match [contains].
     *
     * @since 1.1.0
     */
    public val maxContains: Long? = parts.count("maxContains")

    /**
     * The `minContains`: the fewest items that must match [contains].
     *
     * @since 1.1.0
     */
    public val minContains: Long? = parts.count("minContains")

    /**
     * The `maxProperties`: the most keys of a mapping.
     *
     * @since 1.1.0
     */
    public val maxProperties: Long? = parts.count("maxProperties")

    /**
     * The `minProperties`: the fewest keys of a mapping.
     *
     * @since 1.1.0
     */
    public val minProperties: Long? = parts.count("minProperties")

    /**
     * The `required`: the keys a mapping must have.
     *
     * @since 1.1.0
     */
    public val required: List<String> = parts.names("required")

    /**
     * The `dependentRequired`: the keys a mapping must have when it has the key they are named by.
     *
     * @since 1.1.0
     */
    public val dependentRequired: Map<String, List<String>> = parts.namesMap("dependentRequired")

    /**
     * The `title`.
     *
     * @since 1.1.0
     */
    public val title: String? = parts.text("title")

    /**
     * The `description`.
     *
     * @since 1.1.0
     */
    public val description: String? = parts.text("description")

    /**
     * The `default`: the value a missing value stands for.
     *
     * @since 1.1.0
     */
    public val default: YamlNode? = parts.node("default")

    /**
     * Whether `deprecated` marks the value as one that should not be used.
     *
     * @since 1.1.0
     */
    public val isDeprecated: Boolean = parts.flag("deprecated")

    /**
     * Whether `readOnly` marks the value as one the owner of the data manages.
     *
     * @since 1.1.0
     */
    public val isReadOnly: Boolean = parts.flag("readOnly")

    /**
     * Whether `writeOnly` marks the value as one that is never returned, such as a secret.
     *
     * @since 1.1.0
     */
    public val isWriteOnly: Boolean = parts.flag("writeOnly")

    /**
     * The `examples`, or `null` when the schema has none.
     *
     * @since 1.1.0
     */
    public val examples: List<YamlNode>? = parts.nodes("examples")

    /**
     * The `format`: the name of the format a text has, such as `date-time`.
     *
     * @since 1.1.0
     */
    public val format: String? = parts.text("format")

    /**
     * The `contentEncoding`, such as `base64`.
     *
     * @since 1.1.0
     */
    public val contentEncoding: String? = parts.text("contentEncoding")

    /**
     * The `contentMediaType`, such as `application/json`.
     *
     * @since 1.1.0
     */
    public val contentMediaType: String? = parts.text("contentMediaType")

    /**
     * The `contentSchema`: the schema of the decoded content.
     *
     * @since 1.1.0
     */
    public val contentSchema: JsonSchemaNode? = parts.schema("contentSchema")

    /**
     * The names of every keyword of the schema, in the order of the schema.
     *
     * @since 1.1.0
     */
    public val keywords: List<String> = parts.keywords

    /**
     * Every keyword without a typed property, such as an extension `x-…` or a keyword of an older draft, with its
     * value as it is in the schema, in the order of the schema.
     *
     * @since 1.1.0
     */
    public val extensions: Map<String, YamlNode> = parts.extensions

    /**
     * Returns the value of the keyword [name] as it is in the schema, whether or not it has a typed property.
     *
     * @param name the name of the keyword, such as `minimum`.
     * @return the value, or `null` if the schema does not have the keyword.
     * @since 1.1.0
     */
    public fun keyword(name: String): YamlNode? = parts.node[name]

    /**
     * Checks the schema for mistakes its shape allows: a lower bound above its upper bound, such as a `minLength`
     * above the `maxLength` of the same schema, and a pattern that is invalid, not regular or too large to run, in
     * this schema and every subschema, under [JsonSchemaLimits.Untrusted].
     *
     * @since 1.1.0
     */
    override fun ValidationScope.validate() {
        val problems = ObjectRules.problemsOf(parts.node, JsonSchemaLimits.Untrusted)
        problems.forEach { (code, message) -> fail(message, code) }
    }

    /**
     * Returns the mapping this schema was read from.
     *
     * @return the mapping, unchanged.
     * @since 1.1.0
     */
    override fun toYaml(): YamlNode = parts.node

    /**
     * Returns whether [other] is a schema of an equal mapping.
     *
     * @param other the object to compare with, which may be `null`.
     * @return `true` if [other] is an equal schema, `false` otherwise.
     * @since 1.1.0
     */
    override fun equals(other: Any?): Boolean = other is JsonSchemaObject && parts.node == other.parts.node

    /**
     * Returns a hash code consistent with [equals].
     *
     * @return the hash code of the mapping.
     * @since 1.1.0
     */
    override fun hashCode(): Int = parts.node.hashCode()

    /**
     * Returns the names of the keywords, never their values.
     *
     * @return a text such as `JsonSchemaObject(keywords=[type, properties])`.
     * @since 1.1.0
     */
    override fun toString(): String = "JsonSchemaObject(keywords=${keywords.size})"
}
