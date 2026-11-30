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
 * Thrown when building a schema needs more than one of the [JsonSchemaLimits] it runs under allows, such as a
 * derivation from a descriptor that nests deeper than [JsonSchemaLimits.maximumSchemaDepth].
 *
 * The work stops at the first excess and returns nothing. The message names only the limit, never the input.
 *
 * @property limit the name of the property of [JsonSchemaLimits] that was exceeded, such as `maximumSchemaDepth`.
 * @since 1.1.0
 */
public class JsonSchemaLimitException internal constructor(public val limit: String) :
    IllegalStateException("Building the schema needs more than the limit $limit of JsonSchemaLimits allows")
