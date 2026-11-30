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

import com.davils.kore.core.text.TextRange

/**
 * An error of a validation placed on the text of a document, for an editor or a report that points at the source.
 *
 * @property range the range of the value the error is about, or of its nearest ancestor in the text when the value
 * does not exist there, such as the mapping that misses a required key.
 * @property error the error.
 * @since 1.1.0
 */
public class JsonSchemaDiagnostic internal constructor(public val range: TextRange, public val error: JsonSchemaError) {
    private val facts: List<Any> get() = listOf(range, error)

    /**
     * Returns whether [other] is a diagnostic with the same range and error.
     *
     * @param other the object to compare with, which may be `null`.
     * @return `true` if [other] is an equal diagnostic, `false` otherwise.
     * @since 1.1.0
     */
    override fun equals(other: Any?): Boolean = other is JsonSchemaDiagnostic && facts == other.facts

    /**
     * Returns a hash code consistent with [equals].
     *
     * @return the hash code of the range and the error.
     * @since 1.1.0
     */
    override fun hashCode(): Int = facts.hashCode()

    /**
     * Returns the range and the escaped error.
     *
     * @return a text such as `JsonSchemaDiagnostic(range=12..16, error=JsonSchemaError(…))`.
     * @since 1.1.0
     */
    override fun toString(): String = "JsonSchemaDiagnostic(range=$range, error=$error)"
}
