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
 * Builds a registry, such as `jsonSchemaRegistry { resource("https://example.com/common.json", common) }`.
 *
 * @param configure the block that configures the registry.
 * @return the validated registry.
 * @throws com.davils.kore.core.validation.report.ValidationException if a resource has a relative URI or two
 * resources share a URI; the report names every such problem.
 * @since 1.1.0
 */
public fun jsonSchemaRegistry(configure: JsonSchemaRegistryBuilder.() -> Unit = {}): JsonSchemaRegistry {
    val builder = JsonSchemaRegistryBuilder()
    builder.configure()
    return builder.build()
}
