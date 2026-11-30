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

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList
import com.davils.kore.core.text.SafeText

/**
 * What a [JsonSchemaRegistry] made of a schema: a [JsonSchema] ready to validate, the references it could not
 * resolve, or the problems that kept it from being read.
 *
 * @since 1.1.0
 */
public sealed interface JsonSchemaReading {
    /**
     * The schema was read and every reference it holds resolved.
     *
     * @param schema the compiled schema.
     * @since 1.1.0
     */
    public class Read internal constructor(schema: JsonSchema) : JsonSchemaReading {
        /**
         * The compiled schema.
         *
         * @since 1.1.0
         */
        public val schema: JsonSchema = schema

        /**
         * Returns a short description of the schema.
         *
         * @return the description.
         * @since 1.1.0
         */
        override fun toString(): String = "Read($schema)"
    }

    /**
     * The schema refers to documents or locations the registry does not hold and its loader did not supply.
     *
     * @since 1.1.0
     */
    public class Unresolved internal constructor(references: List<String>) : JsonSchemaReading {
        /**
         * The absolute URIs of every reference that has no target, each once.
         *
         * @since 1.1.0
         */
        public val references: List<String> = references.distinct().immutableList()

        /**
         * Returns the references, escaped and bounded.
         *
         * @return the description.
         * @since 1.1.0
         */
        override fun toString(): String = "Unresolved(${references.joinToString { SafeText.quoted(it) }})"
    }

    /**
     * The schema was refused.
     *
     * @since 1.1.0
     */
    public class Invalid internal constructor(problems: List<JsonSchemaProblem>) : JsonSchemaReading {
        /**
         * Every problem that made the schema refused, at least one.
         *
         * @since 1.1.0
         */
        public val problems: List<JsonSchemaProblem> = problems.immutableList()

        /**
         * Returns the problems, escaped.
         *
         * @return the description.
         * @since 1.1.0
         */
        override fun toString(): String = "Invalid($problems)"
    }
}
