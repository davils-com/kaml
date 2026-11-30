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

import com.davils.kaml.core.Yaml
import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.schema.JsonSchemaLimits
import com.davils.kaml.schema.read.ModelReader

/**
 * A schema read into types: either a [JsonSchemaBoolean], `true` or `false`, or a [JsonSchemaObject], a mapping of
 * keywords.
 *
 * A schema is read with [of] from a YAML node or with [parse] from YAML or JSON text, which check the shape of every
 * keyword the model types and refuse a schema that is too large or too deep for its [JsonSchemaLimits]. The model is
 * what a caller walks to compare two versions of a schema; [com.davils.kaml.schema.JsonSchemaRegistry] compiles it
 * for validation.
 *
 * @since 1.1.0
 */
public sealed interface JsonSchemaNode {
    /**
     * Returns the YAML node this schema was read from, unchanged, which the emitter of kaml writes as YAML or JSON.
     *
     * @return the node.
     * @since 1.1.0
     */
    public fun toYaml(): YamlNode

    /**
     * Reads schemas into the model.
     *
     * @since 1.1.0
     */
    public companion object {
        /**
         * Reads [node] as a schema.
         *
         * The node is measured against [JsonSchemaLimits.maximumSchemaNodes] and [JsonSchemaLimits.maximumSchemaDepth]
         * before it is read. Every keyword of draft 2020-12 must have the shape the meta-schema gives it, such as a
         * non-negative integer for `minLength`; a keyword with another shape is a problem with the code
         * [com.davils.kaml.schema.JsonSchemaViolationCodes.INVALID_KEYWORD]. Other keywords are kept as they are.
         *
         * @param node the schema; it may come from an attacker.
         * @param limits the limits that bound the work.
         * @return the schema, or every problem found.
         * @since 1.1.0
         */
        public fun of(node: YamlNode, limits: JsonSchemaLimits = JsonSchemaLimits.Untrusted): JsonSchemaParsing =
            ModelReader(limits).read(node)

        /**
         * Parses [text] as YAML or JSON with [yaml] and reads its single document as a schema, as [of] does.
         *
         * @param text the text of the schema; it may come from an attacker.
         * @param limits the limits that bound the work.
         * @param yaml the YAML reader whose limits bound the parse; [Yaml.Default] by default.
         * @return the schema, or every problem found, with the code
         * [com.davils.kaml.schema.JsonSchemaViolationCodes.UNREADABLE_TEXT] when the text does not parse as a single
         * document.
         * @since 1.1.0
         */
        public fun parse(
            text: String,
            limits: JsonSchemaLimits = JsonSchemaLimits.Untrusted,
            yaml: Yaml = Yaml.Default,
        ): JsonSchemaParsing = ModelReader(limits).parse(text, yaml)
    }
}
