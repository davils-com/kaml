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

import com.davils.kaml.core.Yaml
import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.schema.model.JsonSchemaNode
import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.dsl.ValidatingBuilder

/**
 * The builder of [JsonSchemaRegistry] behind [jsonSchemaRegistry].
 *
 * A builder is not thread-safe and belongs to the block it is given to; once the block has been built, changing it
 * throws an [IllegalStateException].
 *
 * @since 1.1.0
 */
@DavilsDsl
public class JsonSchemaRegistryBuilder internal constructor() : ValidatingBuilder<JsonSchemaRegistry>() {
    override val subject: String get() = "json schema registry"

    internal val documents: MutableList<Pair<String, YamlNode>> = ArrayList()

    /**
     * The value of [JsonSchemaRegistry.dialect]; [JsonSchemaDialect.Draft202012] by default.
     *
     * @throws IllegalStateException if it is set after the block was built.
     * @since 1.1.0
     */
    public var dialect: JsonSchemaDialect = JsonSchemaDialect.Draft202012
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The value of [JsonSchemaRegistry.isFormatAsserted]; `false` by default.
     *
     * @throws IllegalStateException if it is set after the block was built.
     * @since 1.1.0
     */
    public var isFormatAsserted: Boolean = false
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The value of [JsonSchemaRegistry.limits]; [JsonSchemaLimits.Untrusted] by default.
     *
     * @throws IllegalStateException if it is set after the block was built.
     * @since 1.1.0
     */
    public var limits: JsonSchemaLimits = JsonSchemaLimits.Untrusted
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The value of [JsonSchemaRegistry.yaml]; [Yaml.Default] by default.
     *
     * @throws IllegalStateException if it is set after the block was built.
     * @since 1.1.0
     */
    public var yaml: Yaml = Yaml.Default
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The value of [JsonSchemaRegistry.loader]; `null`, no loader, by default.
     *
     * @throws IllegalStateException if it is set after the block was built.
     * @since 1.1.0
     */
    public var loader: JsonSchemaLoader? = null
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * Adds [schema] as a resource with the absolute [uri], so references to [uri] and to the `$id` of its subschemas
     * resolve to it.
     *
     * @param uri the absolute URI of the resource, unique in the registry.
     * @param schema the schema.
     * @throws IllegalStateException if it is called after the block was built.
     * @since 1.1.0
     */
    public fun resource(uri: String, schema: YamlNode) {
        checkOpen()
        documents.add(uri to schema)
    }

    /**
     * Adds the schema of the model [schema] as a resource, as [resource] with a node does.
     *
     * @param uri the absolute URI of the resource, unique in the registry.
     * @param schema the schema.
     * @throws IllegalStateException if it is called after the block was built.
     * @since 1.1.0
     */
    public fun resource(uri: String, schema: JsonSchemaNode) {
        resource(uri, schema.toYaml())
    }

    override fun assemble(): JsonSchemaRegistry = JsonSchemaRegistry(this)
}
