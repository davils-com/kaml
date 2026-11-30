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

import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.schema.model.JsonSchemaType
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList

/**
 * What a schema says about one place of a document, for completion and hover in an editor: the union of every
 * subschema that can apply there, through references, `allOf`, `anyOf`, `oneOf` and `if`.
 *
 * @property default the first `default` of the subschemas, or `null`.
 * @property title the first `title` of the subschemas, or `null`.
 * @property description the first `description` of the subschemas, or `null`.
 * @property isDeprecated whether a subschema marks the place `deprecated`.
 * @since 1.1.0
 */
public class JsonSchemaHint internal constructor(
    types: List<JsonSchemaType>,
    properties: List<String>,
    descriptions: List<Pair<String, String>>,
    required: List<String>,
    values: List<YamlNode>,
    public val default: YamlNode?,
    public val title: String?,
    public val description: String?,
    public val isDeprecated: Boolean,
) {
    /**
     * The types the subschemas allow, each once.
     *
     * @since 1.1.0
     */
    public val types: List<JsonSchemaType> = types.distinct().immutableList()

    /**
     * The names of the properties the subschemas declare, each once, in the order they are declared.
     *
     * @since 1.1.0
     */
    public val properties: List<String> = properties.distinct().immutableList()

    /**
     * The description of every declared property that has one, as pairs of the name and the description.
     *
     * @since 1.1.0
     */
    public val descriptions: List<Pair<String, String>> = descriptions.immutableList()

    /**
     * The names of the properties the subschemas require, each once.
     *
     * @since 1.1.0
     */
    public val required: List<String> = required.distinct().immutableList()

    /**
     * The values of `enum` and `const` of the subschemas.
     *
     * @since 1.1.0
     */
    public val values: List<YamlNode> = values.immutableList()

    private val facts: List<Any?>
        get() = listOf(types, properties, descriptions, required, values, default, title, description, isDeprecated)

    /**
     * Returns whether [other] is a hint with the same content.
     *
     * @param other the object to compare with, which may be `null`.
     * @return `true` if [other] is an equal hint, `false` otherwise.
     * @since 1.1.0
     */
    override fun equals(other: Any?): Boolean = other is JsonSchemaHint && facts == other.facts

    /**
     * Returns a hash code consistent with [equals].
     *
     * @return the hash code of the content.
     * @since 1.1.0
     */
    override fun hashCode(): Int = facts.hashCode()

    /**
     * Returns the sizes of the hint, never its texts.
     *
     * @return a text such as `JsonSchemaHint(types=1, properties=3, required=1, values=0)`.
     * @since 1.1.0
     */
    override fun toString(): String =
        "JsonSchemaHint(types=${types.size}, properties=${properties.size}, required=${required.size}, " +
            "values=${values.size})"
}
