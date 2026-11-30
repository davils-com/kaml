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

import com.davils.kore.core.validation.violation.ViolationCode

/**
 * The codes of the problems kaml-schema reports: those of a [JsonSchemaProblem] when a schema is read and those of
 * the [com.davils.kore.core.validation.report.ValidationException] its builders throw for an invalid configuration.
 *
 * Every code starts with `kaml.schema.`.
 *
 * @since 1.1.0
 */
public object JsonSchemaViolationCodes {
    /**
     * A limit of [JsonSchemaLimits] below 1.
     *
     * @since 1.1.0
     */
    public val NOT_POSITIVE: ViolationCode = ViolationCode("kaml.schema.not-positive")

    /**
     * A limit of [JsonSchemaLimits] above its hard ceiling.
     *
     * @since 1.1.0
     */
    public val ABOVE_HARD_LIMIT: ViolationCode = ViolationCode("kaml.schema.above-hard-limit")

    /**
     * A schema, or a subschema where the model reads one, that is neither a mapping nor a boolean.
     *
     * @since 1.1.0
     */
    public val NOT_A_SCHEMA: ViolationCode = ViolationCode("kaml.schema.not-a-schema")

    /**
     * A schema whose documents have more nodes than [JsonSchemaLimits.maximumSchemaNodes] allows.
     *
     * @since 1.1.0
     */
    public val TOO_MANY_NODES: ViolationCode = ViolationCode("kaml.schema.too-many-nodes")

    /**
     * A schema document that nests deeper than [JsonSchemaLimits.maximumSchemaDepth] allows.
     *
     * @since 1.1.0
     */
    public val TOO_DEEP: ViolationCode = ViolationCode("kaml.schema.too-deep")

    /**
     * A schema that needs more documents than [JsonSchemaLimits.maximumResources] allows.
     *
     * @since 1.1.0
     */
    public val TOO_MANY_RESOURCES: ViolationCode = ViolationCode("kaml.schema.too-many-resources")

    /**
     * A keyword whose value has the wrong shape, such as a `minimum` that is not a number or a `required` that is not a
     * list of names.
     *
     * @since 1.1.0
     */
    public val INVALID_KEYWORD: ViolationCode = ViolationCode("kaml.schema.invalid-keyword")

    /**
     * A lower bound above its upper bound, such as a `minLength` above the `maxLength` of the same schema.
     *
     * @since 1.1.0
     */
    public val INVALID_RANGE: ViolationCode = ViolationCode("kaml.schema.invalid-range")

    /**
     * A pattern that is not a valid regular expression of ECMA-262.
     *
     * @since 1.1.0
     */
    public val INVALID_PATTERN: ViolationCode = ViolationCode("kaml.schema.invalid-pattern")

    /**
     * A valid pattern that uses a construct no linear-time engine can run, such as a back reference or a lookahead.
     *
     * @since 1.1.0
     */
    public val UNSUPPORTED_PATTERN: ViolationCode = ViolationCode("kaml.schema.unsupported-pattern")

    /**
     * A pattern longer than [JsonSchemaLimits.maximumRegexpLength] or one that compiles beyond
     * [JsonSchemaLimits.maximumRegexpSize].
     *
     * @since 1.1.0
     */
    public val PATTERN_TOO_LARGE: ViolationCode = ViolationCode("kaml.schema.pattern-too-large")

    /**
     * A `\$schema` that names a draft kaml does not read, such as draft-04.
     *
     * @since 1.1.0
     */
    public val UNSUPPORTED_DIALECT: ViolationCode = ViolationCode("kaml.schema.unsupported-dialect")

    /**
     * A meta-schema that requires a vocabulary kaml does not know.
     *
     * @since 1.1.0
     */
    public val UNKNOWN_VOCABULARY: ViolationCode = ViolationCode("kaml.schema.unknown-vocabulary")

    /**
     * A URI of a resource, an `\$id` or a reference that is not a URI reference of RFC 3986, or a resource URI that is
     * not absolute.
     *
     * @since 1.1.0
     */
    public val INVALID_URI: ViolationCode = ViolationCode("kaml.schema.invalid-uri")

    /**
     * A URI that names two resources of a registry.
     *
     * @since 1.1.0
     */
    public val DUPLICATE_RESOURCE: ViolationCode = ViolationCode("kaml.schema.duplicate-resource")

    /**
     * The text of a schema that does not parse as a single YAML or JSON document.
     *
     * @since 1.1.0
     */
    public val UNREADABLE_TEXT: ViolationCode = ViolationCode("kaml.schema.unreadable-text")

    /**
     * A glob of [com.davils.kaml.schema.association.JsonSchemaAssociations] that is empty or longer than its limit.
     *
     * @since 1.1.0
     */
    public val INVALID_GLOB: ViolationCode = ViolationCode("kaml.schema.invalid-glob")

    /**
     * An association to a blank schema URI.
     *
     * @since 1.1.0
     */
    public val BLANK_SCHEMA: ViolationCode = ViolationCode("kaml.schema.blank-schema")

    /**
     * A keyword that a [com.davils.kaml.schema.derive.JsonSchemaExtension] returns although the derivation sets it,
     * such as `type` or `\$ref`.
     *
     * @since 1.1.0
     */
    public val RESERVED_KEYWORD: ViolationCode = ViolationCode("kaml.schema.reserved-keyword")
}
