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

import com.davils.kaml.document.pointer.JsonPointer
import com.davils.kore.core.Limits
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.text.SafeText
import com.davils.kore.core.validation.violation.ViolationCode

/**
 * A problem of a schema found while it was read, such as a keyword with a value of the wrong shape or a pattern
 * that cannot run in linear time.
 *
 * @property code what the problem is, one of [JsonSchemaViolationCodes].
 * @property location where the problem is in the document named by [uri].
 * @property uri the URI of the document that has the problem, as the reader resolved it.
 * @since 1.1.0
 */
public class JsonSchemaProblem internal constructor(
    public val code: ViolationCode,
    public val location: JsonPointer,
    public val uri: String,
    message: String,
) {
    /**
     * The description of the problem, escaped through [SafeText] and at most [Limits.MAX_MESSAGE_LENGTH] code units
     * long, so it is safe to show and to log.
     *
     * @since 1.1.0
     */
    public val message: String = SafeText.text(message, Limits.MAX_MESSAGE_LENGTH)

    private val facts: List<Any> get() = listOf(code, location.text, uri, message)

    /**
     * Returns whether [other] is a problem with the same code, location, URI and message.
     *
     * @param other the object to compare with, which may be `null`.
     * @return `true` if [other] is an equal problem, `false` otherwise.
     * @since 1.1.0
     */
    override fun equals(other: Any?): Boolean = other is JsonSchemaProblem && facts == other.facts

    /**
     * Returns a hash code consistent with [equals].
     *
     * @return the hash code of the code, the location, the URI and the message.
     * @since 1.1.0
     */
    override fun hashCode(): Int = facts.hashCode()

    /**
     * Returns the problem with every field escaped and bounded, so the text is safe to log.
     *
     * @return a text such as `JsonSchemaProblem(code=kaml.schema.invalid-keyword, location=/minimum, …)`.
     * @since 1.1.0
     */
    override fun toString(): String = "JsonSchemaProblem(code=$code, location=${SafeText.quoted(location.text)}, " +
        "uri=${SafeText.quoted(uri)}, message=$message)"
}
