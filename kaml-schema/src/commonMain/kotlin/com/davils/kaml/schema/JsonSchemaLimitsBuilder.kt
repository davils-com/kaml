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

import com.davils.kore.core.annotation.DavilsDsl
import com.davils.kore.core.dsl.ValidatingBuilder

/**
 * The builder of [JsonSchemaLimits] behind [jsonSchemaLimits].
 *
 * Every property starts from the limits the block is based on, [JsonSchemaLimits.Untrusted] unless a base is given,
 * and means what the property of the same name of [JsonSchemaLimits] means. Building validates every value: one below
 * 1 or above its hard ceiling makes the build throw a [com.davils.kore.core.validation.report.ValidationException]
 * whose report names every such limit.
 *
 * A builder is not thread-safe and belongs to the block it is given to; once the block has been built, setting a
 * property throws an [IllegalStateException].
 *
 * @since 1.1.0
 */
@DavilsDsl
public class JsonSchemaLimitsBuilder internal constructor() : ValidatingBuilder<JsonSchemaLimits>() {
    override val subject: String get() = "json schema limits"

    /**
     * The value of [JsonSchemaLimits.maximumSchemaNodes]; [DEFAULT_SCHEMA_NODES] unless the base says otherwise.
     *
     * @throws IllegalStateException if it is set after the block was built.
     * @since 1.1.0
     */
    public var maximumSchemaNodes: Long = DEFAULT_SCHEMA_NODES
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The value of [JsonSchemaLimits.maximumSchemaDepth]; [DEFAULT_SCHEMA_DEPTH] unless the base says otherwise.
     *
     * @throws IllegalStateException if it is set after the block was built.
     * @since 1.1.0
     */
    public var maximumSchemaDepth: Int = DEFAULT_SCHEMA_DEPTH
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The value of [JsonSchemaLimits.maximumResources]; [DEFAULT_RESOURCES] unless the base says otherwise.
     *
     * @throws IllegalStateException if it is set after the block was built.
     * @since 1.1.0
     */
    public var maximumResources: Int = DEFAULT_RESOURCES
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The value of [JsonSchemaLimits.maximumEvaluationDepth]; [DEFAULT_EVALUATION_DEPTH] unless the base says
     * otherwise.
     *
     * @throws IllegalStateException if it is set after the block was built.
     * @since 1.1.0
     */
    public var maximumEvaluationDepth: Int = DEFAULT_EVALUATION_DEPTH
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The value of [JsonSchemaLimits.maximumReferenceHops]; [DEFAULT_REFERENCE_HOPS] unless the base says otherwise.
     *
     * @throws IllegalStateException if it is set after the block was built.
     * @since 1.1.0
     */
    public var maximumReferenceHops: Int = DEFAULT_REFERENCE_HOPS
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The value of [JsonSchemaLimits.maximumEvaluationSteps]; [DEFAULT_EVALUATION_STEPS] unless the base says
     * otherwise.
     *
     * @throws IllegalStateException if it is set after the block was built.
     * @since 1.1.0
     */
    public var maximumEvaluationSteps: Long = DEFAULT_EVALUATION_STEPS
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The value of [JsonSchemaLimits.maximumErrors]; [DEFAULT_ERRORS] unless the base says otherwise.
     *
     * @throws IllegalStateException if it is set after the block was built.
     * @since 1.1.0
     */
    public var maximumErrors: Int = DEFAULT_ERRORS
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The value of [JsonSchemaLimits.maximumRegexpLength]; [DEFAULT_REGEXP_LENGTH] unless the base says otherwise.
     *
     * @throws IllegalStateException if it is set after the block was built.
     * @since 1.1.0
     */
    public var maximumRegexpLength: Int = DEFAULT_REGEXP_LENGTH
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The value of [JsonSchemaLimits.maximumRegexpSize]; [DEFAULT_REGEXP_SIZE] unless the base says otherwise.
     *
     * @throws IllegalStateException if it is set after the block was built.
     * @since 1.1.0
     */
    public var maximumRegexpSize: Int = DEFAULT_REGEXP_SIZE
        set(value) {
            checkOpen()
            field = value
        }

    /**
     * The value of [JsonSchemaLimits.maximumNumberLength]; [DEFAULT_NUMBER_LENGTH] unless the base says otherwise.
     *
     * @throws IllegalStateException if it is set after the block was built.
     * @since 1.1.0
     */
    public var maximumNumberLength: Int = DEFAULT_NUMBER_LENGTH
        set(value) {
            checkOpen()
            field = value
        }

    internal fun from(limits: JsonSchemaLimits) {
        maximumSchemaNodes = limits.maximumSchemaNodes
        maximumSchemaDepth = limits.maximumSchemaDepth
        maximumResources = limits.maximumResources
        maximumEvaluationDepth = limits.maximumEvaluationDepth
        maximumReferenceHops = limits.maximumReferenceHops
        maximumEvaluationSteps = limits.maximumEvaluationSteps
        maximumErrors = limits.maximumErrors
        maximumRegexpLength = limits.maximumRegexpLength
        maximumRegexpSize = limits.maximumRegexpSize
        maximumNumberLength = limits.maximumNumberLength
    }

    override fun assemble(): JsonSchemaLimits = JsonSchemaLimits(this)

    /**
     * The default of every limit.
     *
     * @since 1.1.0
     */
    public companion object {
        /**
         * The default of [maximumSchemaNodes]: 100,000.
         *
         * @since 1.1.0
         */
        public const val DEFAULT_SCHEMA_NODES: Long = 100_000L

        /**
         * The default of [maximumSchemaDepth]: 128.
         *
         * @since 1.1.0
         */
        public const val DEFAULT_SCHEMA_DEPTH: Int = 128

        /**
         * The default of [maximumResources]: 64.
         *
         * @since 1.1.0
         */
        public const val DEFAULT_RESOURCES: Int = 64

        /**
         * The default of [maximumEvaluationDepth]: 128.
         *
         * @since 1.1.0
         */
        public const val DEFAULT_EVALUATION_DEPTH: Int = 128

        /**
         * The default of [maximumReferenceHops]: 64.
         *
         * @since 1.1.0
         */
        public const val DEFAULT_REFERENCE_HOPS: Int = 64

        /**
         * The default of [maximumEvaluationSteps]: 1,000,000.
         *
         * @since 1.1.0
         */
        public const val DEFAULT_EVALUATION_STEPS: Long = 1_000_000L

        /**
         * The default of [maximumErrors]: 100.
         *
         * @since 1.1.0
         */
        public const val DEFAULT_ERRORS: Int = 100

        /**
         * The default of [maximumRegexpLength]: 4,096.
         *
         * @since 1.1.0
         */
        public const val DEFAULT_REGEXP_LENGTH: Int = 4_096

        /**
         * The default of [maximumRegexpSize]: 10,000.
         *
         * @since 1.1.0
         */
        public const val DEFAULT_REGEXP_SIZE: Int = 10_000

        /**
         * The default of [maximumNumberLength]: 1,000.
         *
         * @since 1.1.0
         */
        public const val DEFAULT_NUMBER_LENGTH: Int = 1_000
    }
}
