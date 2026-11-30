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
 * The keywords of a number schema in [JsonSchemaBuilder.number]. Every bound must be finite.
 *
 * @since 1.1.0
 */
@DavilsDsl
public class JsonSchemaNumberBuilder internal constructor() {
    /**
     * The `minimum`, or `null` for none.
     *
     * @since 1.1.0
     */
    public var minimum: Double? = null

    /**
     * The `maximum`, or `null` for none.
     *
     * @since 1.1.0
     */
    public var maximum: Double? = null

    /**
     * The `exclusiveMinimum`, or `null` for none.
     *
     * @since 1.1.0
     */
    public var exclusiveMinimum: Double? = null

    /**
     * The `exclusiveMaximum`, or `null` for none.
     *
     * @since 1.1.0
     */
    public var exclusiveMaximum: Double? = null

    internal fun keywords(): List<Pair<String, YamlNode>> = listOfNotNull(
        minimum?.let { value -> "minimum" to yamlScalar(value) },
        maximum?.let { value -> "maximum" to yamlScalar(value) },
        exclusiveMinimum?.let { value -> "exclusiveMinimum" to yamlScalar(value) },
        exclusiveMaximum?.let { value -> "exclusiveMaximum" to yamlScalar(value) },
    )
}
