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

import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.yamlScalar
import com.davils.kore.core.annotation.DavilsDsl

/**
 * The keywords of an array schema in [JsonSchemaBuilder.array].
 *
 * @since 1.1.0
 */
@DavilsDsl
public class JsonSchemaArrayBuilder internal constructor() {
    private var items: YamlNode? = null

    /**
     * The `minItems`, or `null` for none.
     *
     * @since 1.1.0
     */
    public var minItems: Int? = null

    /**
     * The `maxItems`, or `null` for none.
     *
     * @since 1.1.0
     */
    public var maxItems: Int? = null

    /**
     * Whether `uniqueItems` forbids an item twice; `false` by default.
     *
     * @since 1.1.0
     */
    public var isUnique: Boolean = false

    /**
     * Sets the schema of every item.
     *
     * @param configure the block that builds the schema.
     * @since 1.1.0
     */
    public fun items(configure: JsonSchemaBuilder.() -> Unit) {
        val builder = JsonSchemaBuilder()
        builder.configure()
        items = builder.node()
    }

    internal fun keywords(): List<Pair<String, YamlNode>> = listOfNotNull(
        items?.let { schema -> "items" to schema },
        minItems?.let { value -> "minItems" to yamlScalar(value) },
        maxItems?.let { value -> "maxItems" to yamlScalar(value) },
        ("uniqueItems" to yamlScalar(true)).takeIf { isUnique },
    )
}
