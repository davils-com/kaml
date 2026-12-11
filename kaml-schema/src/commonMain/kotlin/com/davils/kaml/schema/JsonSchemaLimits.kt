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

import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope
import com.davils.kore.core.validation.validateOrThrow
import kotlin.reflect.KProperty0

/**
 * The limits that bound the work and the memory kaml spends on one schema and on one validation.
 *
 * A schema and an instance may both come from an attacker, so every entry point checks its input against these
 * limits before it does work that grows with the input: a schema is measured before it is indexed, and a validation
 * charges its steps, its depth and the references it follows while it runs, so an oversized schema or instance stops
 * at the first excess. What exceeds a limit is refused or reported; nothing is truncated silently.
 *
 * Every limit is at least 1 and at most a hard ceiling, a `HARD_*` constant of the companion that no preset and no
 * configuration exceeds. [Untrusted] is the default and fits schemas and documents from unknown sources; [Relaxed]
 * raises every limit for trusted, large schemas and is still finite. Other limits are built with [jsonSchemaLimits],
 * which validates them and throws a [com.davils.kore.core.validation.report.ValidationException] for a value below 1
 * or above its ceiling.
 *
 * The limits are an immutable value and safe to share between threads; two limits are equal when every limit is
 * equal.
 *
 * @since 1.1.0
 */
public class JsonSchemaLimits internal constructor(builder: JsonSchemaLimitsBuilder) : Validatable {
    /**
     * The most YAML nodes all documents of one schema may have together, the schema itself, the resources of the
     * registry and every document a loader returns: 100,000 by default, at most [HARD_SCHEMA_NODES].
     *
     * A schema with more nodes is refused before it is indexed, with a [JsonSchemaReading.Invalid] whose problem has
     * the code [JsonSchemaViolationCodes.TOO_MANY_NODES]; a derivation that would build more nodes throws a
     * [JsonSchemaLimitException].
     *
     * @since 1.1.0
     */
    public val maximumSchemaNodes: Long = builder.maximumSchemaNodes

    /**
     * The most levels the nodes of a schema document may nest: 128 by default, at most [HARD_SCHEMA_DEPTH].
     *
     * A deeper schema is refused before it is indexed, with the code [JsonSchemaViolationCodes.TOO_DEEP]; a derivation
     * that would nest deeper throws a [JsonSchemaLimitException].
     *
     * @since 1.1.0
     */
    public val maximumSchemaDepth: Int = builder.maximumSchemaDepth

    /**
     * The most documents one schema may consist of, the schema itself, the resources of the registry and the documents
     * a loader returns: 64 by default, at most [HARD_RESOURCES].
     *
     * Loading stops before the document beyond the limit is requested, and the schema is refused with the code
     * [JsonSchemaViolationCodes.TOO_MANY_RESOURCES].
     *
     * @since 1.1.0
     */
    public val maximumResources: Int = builder.maximumResources

    /**
     * The most subschemas one validation may nest, counting every applicator and every reference it follows: 128 by
     * default, at most [HARD_EVALUATION_DEPTH].
     *
     * A validation that would nest deeper stops that path and reports [JsonSchemaErrorCode.LimitExceeded], which makes
     * the result invalid; the ceiling keeps the stack of every platform safe.
     *
     * @since 1.1.0
     */
    public val maximumEvaluationDepth: Int = builder.maximumEvaluationDepth

    /**
     * The most references one validation may follow in a row without moving into the instance: 64 by default, at most
     * [HARD_REFERENCE_HOPS].
     *
     * A chain of `\$ref`, `\$dynamicRef` or `\$recursiveRef` beyond the limit, such as a schema that refers to itself
     * without end, stops with [JsonSchemaErrorCode.LimitExceeded].
     *
     * @since 1.1.0
     */
    public val maximumReferenceHops: Int = builder.maximumReferenceHops

    /**
     * The most steps one validation may take: 1,000,000 by default, at most [HARD_EVALUATION_STEPS].
     *
     * Every subschema, keyword, item, property, comparison and every code point a pattern or a format reads is a step.
     * A validation beyond the limit stops at once and reports [JsonSchemaErrorCode.LimitExceeded], so no instance and
     * no schema can make a validation run without bound.
     *
     * @since 1.1.0
     */
    public val maximumEvaluationSteps: Long = builder.maximumEvaluationSteps

    /**
     * The most errors one result keeps: 100 by default, at most [HARD_ERRORS].
     *
     * Errors beyond the limit are counted but not kept, and [JsonSchemaResult.isTruncated] says so; the result stays
     * invalid.
     *
     * @since 1.1.0
     */
    public val maximumErrors: Int = builder.maximumErrors

    /**
     * The most UTF-16 code units a pattern of `pattern`, `patternProperties` or the format `regex` may have: 4,096 by
     * default, at most [HARD_REGEXP_LENGTH].
     *
     * A longer pattern is not compiled; it is reported as a problem of the schema with the code
     * [JsonSchemaViolationCodes.PATTERN_TOO_LARGE] and every validation that reaches it reports
     * [JsonSchemaErrorCode.UnsupportedPattern].
     *
     * @since 1.1.0
     */
    public val maximumRegexpLength: Int = builder.maximumRegexpLength

    /**
     * The most instructions the automaton of one pattern may have: 10,000 by default, at most [HARD_REGEXP_SIZE].
     *
     * A pattern that compiles to more, such as a large counted repetition, is treated as one that is too long. The size
     * bounds the steps a pattern takes per code point of its subject.
     *
     * @since 1.1.0
     */
    public val maximumRegexpSize: Int = builder.maximumRegexpSize

    /**
     * The most characters a number of a schema or an instance may have to be compared exactly: 1,000 by default, at
     * most [HARD_NUMBER_LENGTH].
     *
     * A longer number in a schema is a problem with the code [JsonSchemaViolationCodes.INVALID_KEYWORD]; a longer
     * number in an instance is not compared and reports [JsonSchemaErrorCode.LimitExceeded] wherever a keyword needs
     * its value. The exact arithmetic of `multipleOf` takes steps quadratic in this length, which
     * [maximumEvaluationSteps] bounds.
     *
     * @since 1.1.0
     */
    public val maximumNumberLength: Int = builder.maximumNumberLength

    init {
        validateOrThrow(SUBJECT)
    }

    private val bounds: List<Bound>
        get() = listOf(
            Bound(property = ::maximumSchemaNodes, value = maximumSchemaNodes, ceiling = HARD_SCHEMA_NODES),
            Bound(
                property = ::maximumSchemaDepth,
                value = maximumSchemaDepth.toLong(),
                ceiling = HARD_SCHEMA_DEPTH.toLong(),
            ),
            Bound(property = ::maximumResources, value = maximumResources.toLong(), ceiling = HARD_RESOURCES.toLong()),
            Bound(
                property = ::maximumEvaluationDepth,
                value = maximumEvaluationDepth.toLong(),
                ceiling = HARD_EVALUATION_DEPTH.toLong(),
            ),
            Bound(
                property = ::maximumReferenceHops,
                value = maximumReferenceHops.toLong(),
                ceiling = HARD_REFERENCE_HOPS.toLong(),
            ),
            Bound(property = ::maximumEvaluationSteps, value = maximumEvaluationSteps, ceiling = HARD_EVALUATION_STEPS),
            Bound(property = ::maximumErrors, value = maximumErrors.toLong(), ceiling = HARD_ERRORS.toLong()),
            Bound(
                property = ::maximumRegexpLength,
                value = maximumRegexpLength.toLong(),
                ceiling = HARD_REGEXP_LENGTH.toLong(),
            ),
            Bound(
                property = ::maximumRegexpSize,
                value = maximumRegexpSize.toLong(),
                ceiling = HARD_REGEXP_SIZE.toLong(),
            ),
            Bound(
                property = ::maximumNumberLength,
                value = maximumNumberLength.toLong(),
                ceiling = HARD_NUMBER_LENGTH.toLong(),
            ),
        )

    private val values: List<Long> get() = bounds.map(Bound::value)

    /**
     * Checks that every limit lies between 1 and its hard ceiling.
     *
     * @since 1.1.0
     */
    override fun ValidationScope.validate() {
        bounds.forEach { bound -> bounded(bound) }
    }

    /**
     * Returns whether [other] holds the same value for every limit.
     *
     * @param other the object to compare with, which may be `null`.
     * @return `true` if [other] is equal limits, `false` otherwise.
     * @since 1.1.0
     */
    override fun equals(other: Any?): Boolean = other is JsonSchemaLimits && values == other.values

    /**
     * Returns a hash code consistent with [equals].
     *
     * @return the hash code of every limit.
     * @since 1.1.0
     */
    override fun hashCode(): Int = values.hashCode()

    /**
     * Returns every limit by its name, such as `JsonSchemaLimits(maximumSchemaNodes=100000, …)`.
     *
     * @return the limits as text.
     * @since 1.1.0
     */
    override fun toString(): String =
        bounds.joinToString(prefix = "JsonSchemaLimits(", postfix = ")") { [property, value] ->
            property.name + "=" + value
        }

    private fun ValidationScope.bounded(bound: Bound) {
        val value = bound.value
        if (value < 1) fail(bound.property, "must be at least 1, but was $value", JsonSchemaViolationCodes.NOT_POSITIVE)
        if (value > bound.ceiling) {
            val message = "must not exceed ${bound.ceiling}, but was $value"
            fail(bound.property, message, JsonSchemaViolationCodes.ABOVE_HARD_LIMIT)
        }
    }

    private data class Bound(val property: KProperty0<*>, val value: Long, val ceiling: Long)

    /**
     * The hard ceilings of every limit and the presets [Untrusted] and [Relaxed].
     *
     * @since 1.1.0
     */
    public companion object {
        private const val SUBJECT: String = "json schema limits"
        private const val RELAXED_SCHEMA_NODES: Long = 10_000_000L
        private const val RELAXED_SCHEMA_DEPTH: Int = 1_000
        private const val RELAXED_RESOURCES: Int = 10_000
        private const val RELAXED_EVALUATION_DEPTH: Int = 512
        private const val RELAXED_REFERENCE_HOPS: Int = 1_000
        private const val RELAXED_EVALUATION_STEPS: Long = 100_000_000L
        private const val RELAXED_ERRORS: Int = 10_000
        private const val RELAXED_REGEXP_LENGTH: Int = 65_536
        private const val RELAXED_REGEXP_SIZE: Int = 100_000
        private const val RELAXED_NUMBER_LENGTH: Int = 10_000

        /**
         * The ceiling of [maximumSchemaNodes]: 100,000,000.
         *
         * @since 1.1.0
         */
        public const val HARD_SCHEMA_NODES: Long = 100_000_000L

        /**
         * The ceiling of [maximumSchemaDepth]: 1,000.
         *
         * @since 1.1.0
         */
        public const val HARD_SCHEMA_DEPTH: Int = 1_000

        /**
         * The ceiling of [maximumResources]: 100,000.
         *
         * @since 1.1.0
         */
        public const val HARD_RESOURCES: Int = 100_000

        /**
         * The ceiling of [maximumEvaluationDepth]: 512.
         *
         * @since 1.1.0
         */
        public const val HARD_EVALUATION_DEPTH: Int = 512

        /**
         * The ceiling of [maximumReferenceHops]: 10,000.
         *
         * @since 1.1.0
         */
        public const val HARD_REFERENCE_HOPS: Int = 10_000

        /**
         * The ceiling of [maximumEvaluationSteps]: 10,000,000,000.
         *
         * @since 1.1.0
         */
        public const val HARD_EVALUATION_STEPS: Long = 10_000_000_000L

        /**
         * The ceiling of [maximumErrors]: 1,000,000.
         *
         * @since 1.1.0
         */
        public const val HARD_ERRORS: Int = 1_000_000

        /**
         * The ceiling of [maximumRegexpLength]: 1,048,576.
         *
         * @since 1.1.0
         */
        public const val HARD_REGEXP_LENGTH: Int = 1_048_576

        /**
         * The ceiling of [maximumRegexpSize]: 1,000,000.
         *
         * @since 1.1.0
         */
        public const val HARD_REGEXP_SIZE: Int = 1_000_000

        /**
         * The ceiling of [maximumNumberLength]: 100,000.
         *
         * @since 1.1.0
         */
        public const val HARD_NUMBER_LENGTH: Int = 100_000

        /**
         * The default limits, for schemas and documents from sources that are not trusted: the `DEFAULT_*` values of
         * [JsonSchemaLimitsBuilder].
         *
         * @since 1.1.0
         */
        public val Untrusted: JsonSchemaLimits = JsonSchemaLimitsBuilder().build()

        /**
         * Raised limits for large schemas from trusted sources. Every limit stays finite and at most its hard
         * ceiling.
         *
         * @since 1.1.0
         */
        public val Relaxed: JsonSchemaLimits = relaxed()

        private fun relaxed(): JsonSchemaLimits {
            val builder = JsonSchemaLimitsBuilder()
            builder.maximumSchemaNodes = RELAXED_SCHEMA_NODES
            builder.maximumSchemaDepth = RELAXED_SCHEMA_DEPTH
            builder.maximumResources = RELAXED_RESOURCES
            builder.maximumEvaluationDepth = RELAXED_EVALUATION_DEPTH
            builder.maximumReferenceHops = RELAXED_REFERENCE_HOPS
            builder.maximumEvaluationSteps = RELAXED_EVALUATION_STEPS
            builder.maximumErrors = RELAXED_ERRORS
            builder.maximumRegexpLength = RELAXED_REGEXP_LENGTH
            builder.maximumRegexpSize = RELAXED_REGEXP_SIZE
            builder.maximumNumberLength = RELAXED_NUMBER_LENGTH
            return builder.build()
        }
    }
}
