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
 * The drafts of JSON Schema kaml reads and validates.
 *
 * A schema names its draft with `$schema`; a schema without `$schema` is read in the draft of the registry that reads
 * it, [Draft202012] by default. A schema that names an older draft, such as draft-04, is refused.
 *
 * @property uri the URI that names the draft in `$schema`.
 * @since 1.1.0
 */
public enum class JsonSchemaDialect(public val uri: String) {
    /**
     * Draft 7, where `$ref` replaces its siblings, `definitions` holds definitions and `dependencies` combines
     * required properties and schemas.
     *
     * @since 1.1.0
     */
    Draft07("http://json-schema.org/draft-07/schema#"),

    /**
     * Draft 2019-09, with vocabularies, `$defs`, `$anchor`, `$recursiveRef`, `dependentRequired`,
     * `dependentSchemas` and the `unevaluated` keywords.
     *
     * @since 1.1.0
     */
    Draft201909("https://json-schema.org/draft/2019-09/schema"),

    /**
     * Draft 2020-12, with `prefixItems`, `$dynamicRef` and `$dynamicAnchor`; the draft kaml derives schemas in.
     *
     * @since 1.1.0
     */
    Draft202012("https://json-schema.org/draft/2020-12/schema"),
}
