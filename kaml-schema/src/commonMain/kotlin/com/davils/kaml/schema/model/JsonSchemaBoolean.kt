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

import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.yamlScalar

/**
 * The schema `true`, which every value matches, or `false`, which no value matches.
 *
 * @property isAccepting whether the schema is `true`.
 * @since 1.1.0
 */
public class JsonSchemaBoolean private constructor(public val isAccepting: Boolean) : JsonSchemaNode {
    /**
     * Returns the scalar `true` or `false`.
     *
     * @return the scalar.
     * @since 1.1.0
     */
    override fun toYaml(): YamlNode = yamlScalar(isAccepting)

    /**
     * Returns whether [other] is the same boolean schema.
     *
     * @param other the object to compare with, which may be `null`.
     * @return `true` if [other] is equal, `false` otherwise.
     * @since 1.1.0
     */
    override fun equals(other: Any?): Boolean = other is JsonSchemaBoolean && isAccepting == other.isAccepting

    /**
     * Returns a hash code consistent with [equals].
     *
     * @return the hash code of [isAccepting].
     * @since 1.1.0
     */
    override fun hashCode(): Int = isAccepting.hashCode()

    /**
     * Returns `JsonSchemaBoolean(true)` or `JsonSchemaBoolean(false)`.
     *
     * @return the text.
     * @since 1.1.0
     */
    override fun toString(): String = "JsonSchemaBoolean($isAccepting)"

    /**
     * The two boolean schemas.
     *
     * @since 1.1.0
     */
    public companion object {
        /**
         * The schema `true`.
         *
         * @since 1.1.0
         */
        public val TRUE: JsonSchemaBoolean = JsonSchemaBoolean(isAccepting = true)

        /**
         * The schema `false`.
         *
         * @since 1.1.0
         */
        public val FALSE: JsonSchemaBoolean = JsonSchemaBoolean(isAccepting = false)

        /**
         * Returns [TRUE] or [FALSE].
         *
         * @param isAccepting whether every value matches the schema.
         * @return the schema.
         * @since 1.1.0
         */
        public fun of(isAccepting: Boolean): JsonSchemaBoolean = TRUE.takeIf { isAccepting } ?: FALSE
    }
}
