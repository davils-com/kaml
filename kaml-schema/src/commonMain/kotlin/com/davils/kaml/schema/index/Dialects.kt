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

package com.davils.kaml.schema.index

import com.davils.kaml.schema.JsonSchemaDialect

internal object Dialects {
    private val known: Map<String, JsonSchemaDialect> = mapOf(
        "http://json-schema.org/draft-07/schema" to JsonSchemaDialect.Draft07,
        "https://json-schema.org/draft-07/schema" to JsonSchemaDialect.Draft07,
        "https://json-schema.org/draft/2019-09/schema" to JsonSchemaDialect.Draft201909,
        "https://json-schema.org/draft/2020-12/schema" to JsonSchemaDialect.Draft202012,
    )

    @Suppress("HttpUrlsUsage")
    private val retired: Set<String> = setOf(
        "http://json-schema.org/schema",
        "http://json-schema.org/draft-03/schema",
        "http://json-schema.org/draft-04/schema",
        "http://json-schema.org/draft-06/schema",
    )

    @Suppress("HttpUrlsUsage")
    private val standardPrefixes: List<String> = listOf("https://json-schema.org/", "http://json-schema.org/")

    fun named(uri: String): JsonSchemaDialect? = known[uri.removeSuffix("#")]

    fun isRetired(uri: String): Boolean = uri.removeSuffix("#") in retired

    fun isStandard(uri: String): Boolean = standardPrefixes.any { prefix -> uri.startsWith(prefix) }
}
