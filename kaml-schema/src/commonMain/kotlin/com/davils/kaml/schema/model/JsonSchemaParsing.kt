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

import com.davils.kaml.schema.JsonSchemaProblem
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList

/**
 * What reading a schema into the model gave: the schema or the problems that kept it from being read.
 *
 * @since 1.1.0
 */
public sealed interface JsonSchemaParsing {
    /**
     * The schema was read.
     *
     * @param schema the schema.
     * @since 1.1.0
     */
    public class Parsed internal constructor(schema: JsonSchemaNode) : JsonSchemaParsing {
        /**
         * The schema.
         *
         * @since 1.1.0
         */
        public val schema: JsonSchemaNode = schema

        /**
         * Returns a short description of the schema.
         *
         * @return the description.
         * @since 1.1.0
         */
        override fun toString(): String = "Parsed($schema)"
    }

    /**
     * The schema was not read.
     *
     * @since 1.1.0
     */
    public class Failed internal constructor(problems: List<JsonSchemaProblem>) : JsonSchemaParsing {
        /**
         * Every problem found, at least one.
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
        override fun toString(): String = "Failed($problems)"
    }
}
