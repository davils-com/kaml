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
package com.davils.kaml.schema.fixture

import com.davils.kaml.core.node.YamlEntry
import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.yamlMapping
import com.davils.kaml.core.node.yamlScalar
import com.davils.kaml.core.node.yamlSequence
import com.davils.kaml.schema.JsonSchema
import com.davils.kaml.schema.JsonSchemaLimits
import com.davils.kaml.schema.JsonSchemaReading
import com.davils.kaml.schema.JsonSchemaRegistry
import com.davils.kaml.schema.jsonSchemaRegistry

internal const val SCHEMA_DEPTH: Int = JsonSchemaLimits.HARD_SCHEMA_DEPTH
internal const val EVALUATION_DEPTH: Int = JsonSchemaLimits.HARD_EVALUATION_DEPTH

internal val relaxedRegistry: JsonSchemaRegistry = jsonSchemaRegistry { limits = JsonSchemaLimits.Relaxed }

internal fun nested(keyword: String, levels: Int, leaf: YamlNode): YamlNode =
    (1..levels).fold(leaf) { inner, _ -> yamlMapping(listOf(YamlEntry(key = yamlScalar(keyword), value = inner))) }

internal fun deepNot(): YamlNode = nested(keyword = "not", levels = SCHEMA_DEPTH - 1, leaf = yamlMapping(emptyList()))

internal fun deepSequences(levels: Int, leaf: YamlNode): YamlNode =
    (1..levels).fold(leaf) { inner, _ -> yamlSequence(listOf(inner)) }

internal fun relaxedSchemaOf(schema: YamlNode): JsonSchema? =
    (relaxedRegistry.read(schema) as? JsonSchemaReading.Read)?.schema
