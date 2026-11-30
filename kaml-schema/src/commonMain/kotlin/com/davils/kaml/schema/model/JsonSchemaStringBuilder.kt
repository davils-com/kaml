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
 * The keywords of a string schema in [JsonSchemaBuilder.string].
 *
 * @since 1.1.0
 */
@DavilsDsl
public class JsonSchemaStringBuilder internal constructor() {
    /**
     * The `minLength` in code points, or `null` for none.
     *
     * @since 1.1.0
     */
    public var minLength: Int? = null

    /**
     * The `maxLength` in code points, or `null` for none.
     *
     * @since 1.1.0
     */
    public var maxLength: Int? = null

    /**
     * The `pattern`, a regular expression of ECMA-262 that must run in linear time, or `null` for none.
     *
     * @since 1.1.0
     */
    public var pattern: String? = null

    /**
     * The `format`, such as `date-time`, or `null` for none.
     *
     * @since 1.1.0
     */
    public var format: String? = null

    internal fun keywords(): List<Pair<String, YamlNode>> = listOfNotNull(
        minLength?.let { value -> "minLength" to yamlScalar(value) },
        maxLength?.let { value -> "maxLength" to yamlScalar(value) },
        pattern?.let { value -> "pattern" to yamlScalar(value) },
        format?.let { value -> "format" to yamlScalar(value) },
    )
}
