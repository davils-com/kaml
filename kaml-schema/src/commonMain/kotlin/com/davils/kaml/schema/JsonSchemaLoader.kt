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
 * Supplies the documents a schema refers to but the registry does not hold, such as the target of a remote `$ref`
 * or a custom meta-schema named by `$schema`.
 *
 * kaml never fetches anything itself: it asks the loader of the registry, and only from
 * [JsonSchemaRegistry.load]. A loader decides which URIs it serves, for example only those of an allowlist from
 * files the application ships; returning `null` refuses a URI. What it returns is parsed under the limits of the
 * registry and counted against [JsonSchemaLimits.maximumResources] and [JsonSchemaLimits.maximumSchemaNodes].
 *
 * @since 1.1.0
 */
public fun interface JsonSchemaLoader {
    /**
     * Returns the text of the document at [uri], as YAML or JSON, or `null` if the loader does not serve it.
     *
     * @param uri the absolute URI of the document without its fragment; it comes from a schema and so possibly from
     * an attacker.
     * @return the text of the document, or `null`.
     * @since 1.1.0
     */
    public suspend fun load(uri: String): String?
}
