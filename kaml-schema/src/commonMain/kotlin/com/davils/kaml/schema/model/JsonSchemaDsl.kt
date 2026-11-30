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
 * Builds a schema in draft 2020-12, such as
 * `jsonSchema { property("port", isRequired = true) { integer { range(1L..65535L) } } }`.
 *
 * @param configure the block that builds the schema.
 * @return the validated schema.
 * @throws com.davils.kore.core.validation.report.ValidationException if a lower bound exceeds its upper bound, a
 * pattern cannot run in linear time, a keyword has the wrong shape or [JsonSchemaBuilder.keyword] was given a
 * keyword the builder types; the report names every such problem.
 * @since 1.1.0
 */
public fun jsonSchema(configure: JsonSchemaBuilder.() -> Unit): JsonSchemaObject {
    val builder = JsonSchemaBuilder()
    builder.configure()
    return builder.build()
}
