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

package com.davils.kaml.schema.association

import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.dsl.ValidatingBuilder

/**
 * The builder of [JsonSchemaAssociations] behind [jsonSchemaAssociations].
 *
 * A builder is not thread-safe and belongs to the block it is given to.
 *
 * @since 1.1.0
 */
@DavilsDsl
public class JsonSchemaAssociationsBuilder internal constructor() : ValidatingBuilder<JsonSchemaAssociations>() {
    override val subject: String get() = "json schema associations"

    internal val globs: MutableList<Pair<String, String>> = ArrayList()

    /**
     * Associates the paths [glob] matches with the schema at [schema].
     *
     * @param glob the glob, such as `config/` followed by two stars, a slash, a star and `.yaml`.
     * @param schema the URI of the schema.
     * @throws IllegalStateException if it is called after the block was built.
     * @since 1.1.0
     */
    public fun associate(glob: String, schema: String) {
        checkOpen()
        globs.add(glob to schema)
    }

    override fun assemble(): JsonSchemaAssociations = JsonSchemaAssociations(this)
}
