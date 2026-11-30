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

package com.davils.kaml.schema

/**
 * The output formats of section 12 of JSON Schema 2020-12 that [JsonSchemaResult.output] writes.
 *
 * @since 1.1.0
 */
public enum class JsonSchemaOutputFormat {
    /**
     * Only `valid`, `true` or `false`.
     *
     * @since 1.1.0
     */
    Flag,

    /**
     * `valid` and a flat list of `errors`, each with its `keywordLocation`, `absoluteKeywordLocation`,
     * `instanceLocation` and `error`.
     *
     * @since 1.1.0
     */
    Basic,

    /**
     * `valid` and the errors nested by their keyword locations, so an error of a subschema sits below the error of
     * the keyword that applied it.
     *
     * @since 1.1.0
     */
    Detailed,
}
