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

/**
 * One reason a value fails a schema, in the terms of the output formats of JSON Schema.
 *
 * @property code what the error reports.
 * @property instanceLocation where in the validated value the error is, such as `/server/port`.
 * @property keywordLocation the path through the schema to the failing keyword, through every reference that was
 * followed, such as `/properties/server/$ref/properties/port/maximum`.
 * @property absoluteKeywordLocation the absolute URI of the failing keyword in the document that holds it, such as
 * `kaml:/schema#/$defs/server/properties/port/maximum`.
 * @since 1.1.0
 */
public class JsonSchemaError internal constructor(
    public val code: JsonSchemaErrorCode,
    public val instanceLocation: JsonPointer,
    public val keywordLocation: JsonPointer,
    public val absoluteKeywordLocation: String,
    message: String,
) {
    /**
     * The description of the error, escaped through [SafeText] and at most [Limits.MAX_MESSAGE_LENGTH] code units
     * long, so it is safe to show and to log. It never holds the value that failed, only names and bounds of the
     * schema.
     *
     * @since 1.1.0
     */
    public val message: String = SafeText.text(message, Limits.MAX_MESSAGE_LENGTH)

    private val facts: List<Any> get() = listOf(code, instanceLocation.text, keywordLocation.text, message)

    /**
     * Returns whether [other] is an error with the same code, locations and message.
     *
     * @param other the object to compare with, which may be `null`.
     * @return `true` if [other] is an equal error, `false` otherwise.
     * @since 1.1.0
     */
    override fun equals(other: Any?): Boolean = other is JsonSchemaError && facts == other.facts

    /**
     * Returns a hash code consistent with [equals].
     *
     * @return the hash code of the code, the locations and the message.
     * @since 1.1.0
     */
    override fun hashCode(): Int = facts.hashCode()

    /**
     * Returns the error with every field escaped and bounded, so the text is safe to log.
     *
     * @return a text such as `JsonSchemaError(code=Maximum, instanceLocation=/port, …)`.
     * @since 1.1.0
     */
    override fun toString(): String = "JsonSchemaError(code=$code, " +
        "instanceLocation=${SafeText.quoted(instanceLocation.text)}, " +
        "keywordLocation=${SafeText.quoted(keywordLocation.text)}, message=$message)"
}
