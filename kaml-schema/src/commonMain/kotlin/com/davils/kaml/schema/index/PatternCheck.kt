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

package com.davils.kaml.schema.index

import com.davils.kaml.document.regexp.LinearRegexp
import com.davils.kaml.document.regexp.RegexpCompilation
import com.davils.kaml.document.regexp.RegexpSyntax
import com.davils.kaml.schema.JsonSchemaLimits
import com.davils.kaml.schema.JsonSchemaViolationCodes
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.validation.violation.ViolationCode

internal class PatternCheck private constructor(val regexp: LinearRegexp?, val problem: ViolationCode?) {
    companion object {
        fun of(pattern: String, limits: JsonSchemaLimits): PatternCheck {
            val compilation = LinearRegexp.compile(
                pattern = pattern,
                syntax = RegexpSyntax.EcmaScript,
                maximumLength = limits.maximumRegexpLength,
                maximumSize = limits.maximumRegexpSize,
                maximumDepth = limits.maximumSchemaDepth,
            )
            return when (compilation) {
                is RegexpCompilation.Compiled -> {
                    PatternCheck(compilation.regexp, problem = null)
                }

                RegexpCompilation.Invalid -> {
                    PatternCheck(regexp = null, JsonSchemaViolationCodes.INVALID_PATTERN)
                }

                RegexpCompilation.Unsupported -> {
                    PatternCheck(
                        regexp = null,
                        JsonSchemaViolationCodes.UNSUPPORTED_PATTERN,
                    )
                }

                RegexpCompilation.TooLarge -> {
                    PatternCheck(regexp = null, JsonSchemaViolationCodes.PATTERN_TOO_LARGE)
                }
            }
        }
    }
}
