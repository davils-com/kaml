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

package com.davils.kaml.schema.evaluate

import com.davils.kaml.schema.JsonSchemaError

internal class Outcome(
    val errors: List<JsonSchemaError> = emptyList(),
    val undecided: List<JsonSchemaError> = emptyList(),
    val properties: Marks = Marks.NONE,
    val items: Marks = Marks.NONE,
    val dropped: Int = 0,
) {
    val isValid: Boolean get() = errors.isEmpty() && undecided.isEmpty() && dropped == 0

    fun withoutAnnotations(): Outcome = Outcome(errors = errors, undecided = undecided, dropped = dropped)

    fun annotationsIfValid(): Outcome = takeIf { isValid } ?: withoutAnnotations()

    fun withoutErrors(): Outcome = Outcome(undecided = undecided, properties = properties, items = items)

    companion object {
        val Valid: Outcome = Outcome()
    }
}
