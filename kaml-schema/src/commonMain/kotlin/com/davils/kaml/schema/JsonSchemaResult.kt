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

@file:OptIn(DavilsInternal::class)

package com.davils.kaml.schema

import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.schema.report.OutputUnits
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList

/**
 * The outcome of validating one value against a [JsonSchema].
 *
 * @property isTruncated whether there were more errors than [JsonSchemaLimits.maximumErrors] allows, so [errors]
 * holds only the first of them.
 * @since 1.1.0
 */
public class JsonSchemaResult internal constructor(errors: List<JsonSchemaError>, public val isTruncated: Boolean) {
    /**
     * Every error the value has, at most [JsonSchemaLimits.maximumErrors] of them, in the order the schema found
     * them; empty when the value is valid.
     *
     * @since 1.1.0
     */
    public val errors: List<JsonSchemaError> = errors.immutableList()

    private val facts: List<Any> get() = listOf(errors, isTruncated)

    /**
     * Whether the value is valid: whether it has no error, which includes no error whose code
     * [is undecided][JsonSchemaErrorCode.isUndecided].
     *
     * @since 1.1.0
     */
    public val isValid: Boolean get() = errors.isEmpty()

    /**
     * Whether the validation stopped or skipped a keyword without deciding, at a limit or at a pattern it could not
     * run; such a result is never valid.
     *
     * @since 1.1.0
     */
    public val isUndecided: Boolean get() = errors.any { error -> error.code.isUndecided }

    /**
     * Returns this result in one of the output formats of JSON Schema, as a YAML mapping that the emitter of kaml can
     * write as YAML or JSON.
     *
     * @param format the format to write.
     * @return the output unit, such as `{valid: false, errors: [...]}`.
     * @since 1.1.0
     */
    public fun output(format: JsonSchemaOutputFormat): YamlNode = OutputUnits.of(this, format)

    /**
     * Returns whether [other] is a result with the same errors.
     *
     * @param other the object to compare with, which may be `null`.
     * @return `true` if [other] is an equal result, `false` otherwise.
     * @since 1.1.0
     */
    override fun equals(other: Any?): Boolean = other is JsonSchemaResult && facts == other.facts

    /**
     * Returns a hash code consistent with [equals].
     *
     * @return the hash code of the errors.
     * @since 1.1.0
     */
    override fun hashCode(): Int = facts.hashCode()

    /**
     * Returns whether the value is valid and how many errors it has.
     *
     * @return a text such as `JsonSchemaResult(isValid=false, errors=2)`.
     * @since 1.1.0
     */
    override fun toString(): String =
        "JsonSchemaResult(isValid=$isValid, errors=${errors.size}, isTruncated=$isTruncated)"
}
