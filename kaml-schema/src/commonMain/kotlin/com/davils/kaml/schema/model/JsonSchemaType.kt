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

package com.davils.kaml.schema.model

/**
 * The seven types of the JSON data model that the `type` keyword of a schema names.
 *
 * A YAML node has the type its resolved tag gives it: `!!null` is [Null], `!!bool` is [Boolean], `!!int` is
 * [Integer], `!!float` is [Number], a sequence is [Array], a mapping is [Object] and every other scalar is [String].
 * A number whose value is whole, such as `1.0`, is an [Integer] as well, and every [Integer] is a [Number].
 *
 * @property keyword the name of the type in a schema, such as `integer`.
 * @since 1.1.0
 */
public enum class JsonSchemaType(public val keyword: String) {
    /**
     * The type of `null`.
     *
     * @since 1.1.0
     */
    Null("null"),

    /**
     * The type of `true` and `false`.
     *
     * @since 1.1.0
     */
    Boolean("boolean"),

    /**
     * The type of whole numbers.
     *
     * @since 1.1.0
     */
    Integer("integer"),

    /**
     * The type of every number.
     *
     * @since 1.1.0
     */
    Number("number"),

    /**
     * The type of text.
     *
     * @since 1.1.0
     */
    String("string"),

    /**
     * The type of sequences.
     *
     * @since 1.1.0
     */
    Array("array"),

    /**
     * The type of mappings.
     *
     * @since 1.1.0
     */
    Object("object"),
    ;

    /**
     * Finds types by their keyword.
     *
     * @since 1.1.0
     */
    public companion object {
        /**
         * Returns the type named [keyword], such as [Integer] for `integer`.
         *
         * @param keyword the name of the type; it may come from an attacker.
         * @return the type, or `null` if no type has that name.
         * @since 1.1.0
         */
        public fun of(keyword: kotlin.String): JsonSchemaType? = entries.firstOrNull { type -> type.keyword == keyword }
    }
}
