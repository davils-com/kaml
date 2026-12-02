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

package com.davils.kaml.schema.read

internal object TypedKeywords {
    val TEXT: Set<String> = setOf(
        $$"$id", $$"$schema", $$"$anchor", $$"$dynamicAnchor", $$"$ref", $$"$dynamicRef", $$"$comment", "pattern",
        "title", "description", "format", "contentEncoding", "contentMediaType",
    )

    val SCHEMA_MAP: Set<String> = setOf($$"$defs", "dependentSchemas", "properties", "patternProperties")

    val SCHEMAS: Set<String> = setOf("allOf", "anyOf", "oneOf", "prefixItems")

    val SCHEMA: Set<String> = setOf(
        "not", "if", "then", "else", "items", "contains", "additionalProperties", "propertyNames",
        "unevaluatedItems", "unevaluatedProperties", "contentSchema",
    )

    val TYPES: Set<String> = setOf("type")

    val NODES: Set<String> = setOf("enum", "examples")

    val NODE: Set<String> = setOf("const", "default")

    val NUMBER: Set<String> = setOf("multipleOf", "maximum", "exclusiveMaximum", "minimum", "exclusiveMinimum")

    val COUNT: Set<String> = setOf(
        "maxLength",
        "minLength",
        "maxItems",
        "minItems",
        "maxContains",
        "minContains",
        "maxProperties",
        "minProperties",
    )

    val FLAG: Set<String> = setOf("uniqueItems", "deprecated", "readOnly", "writeOnly")

    val NAMES: Set<String> = setOf("required")

    val NAMES_MAP: Set<String> = setOf("dependentRequired")

    val all: Set<String> = buildSet {
        addAll(TEXT)
        addAll(SCHEMA)
        addAll(SCHEMAS)
        addAll(SCHEMA_MAP)
        addAll(NUMBER)
        addAll(COUNT)
        addAll(FLAG)
        addAll(TYPES)
        addAll(NODES)
        addAll(NODE)
        addAll(NAMES)
        addAll(NAMES_MAP)
    }
}
