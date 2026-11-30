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

import com.davils.kaml.schema.instance.Decimal

/**
 * A number of a schema, such as the value of `maximum`, held exactly as the decimal it was written as.
 *
 * Numbers compare by value, exactly and without rounding, so `1.0` equals `1` and `0.1` is below `0.10000000000000001`,
 * on the JVM and on Wasm alike. [toString] gives the canonical text of the value, such as `100` for `1e2` and
 * `0.5` for `5e-1`.
 *
 * @since 1.1.0
 */
public class JsonSchemaNumber internal constructor(internal val decimal: Decimal) : Comparable<JsonSchemaNumber> {
    /**
     * Whether the value is a whole number.
     *
     * @since 1.1.0
     */
    public val isInteger: Boolean get() = decimal.isInteger

    /**
     * Compares the values of this and [other] exactly.
     *
     * @param other the number to compare with.
     * @return a negative number, zero or a positive number as this value is below, equal to or above that of
     * [other].
     * @since 1.1.0
     */
    override fun compareTo(other: JsonSchemaNumber): Int = decimal.compareTo(other.decimal)

    /**
     * Returns whether [other] is a number of the same value.
     *
     * @param other the object to compare with, which may be `null`.
     * @return `true` if [other] has the same value, `false` otherwise.
     * @since 1.1.0
     */
    override fun equals(other: Any?): Boolean = other is JsonSchemaNumber && decimal == other.decimal

    /**
     * Returns a hash code consistent with [equals].
     *
     * @return the hash code of the value.
     * @since 1.1.0
     */
    override fun hashCode(): Int = decimal.hashCode()

    /**
     * Returns the canonical text of the value: plain notation for moderate magnitudes and scientific notation, such
     * as `1e30`, otherwise.
     *
     * @return the text.
     * @since 1.1.0
     */
    override fun toString(): String = decimal.toString()

    /**
     * Creates numbers.
     *
     * @since 1.1.0
     */
    public companion object {
        private const val DEFAULT_LENGTH: Int = 1_000

        /**
         * Returns the number of [value].
         *
         * @param value the value.
         * @return the number.
         * @since 1.1.0
         */
        public fun of(value: Long): JsonSchemaNumber = JsonSchemaNumber(Decimal.of(value))

        /**
         * Reads [text] as a JSON number or a YAML decimal, such as `-1.5e3`, exactly.
         *
         * @param text the text; it may come from an attacker.
         * @param maximumLength the most characters [text] may have.
         * @return the number, or `null` if [text] is longer than [maximumLength] or is no decimal number.
         * @since 1.1.0
         */
        public fun parseOrNull(text: String, maximumLength: Int = DEFAULT_LENGTH): JsonSchemaNumber? {
            val admitted = text.takeIf { it.length <= maximumLength }
            return admitted?.let(Decimal::parse)?.let(::JsonSchemaNumber)
        }
    }
}
