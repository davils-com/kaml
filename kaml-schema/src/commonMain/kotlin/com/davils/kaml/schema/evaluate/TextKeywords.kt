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

package com.davils.kaml.schema.evaluate

import com.davils.kaml.document.regexp.LinearRegexp
import com.davils.kaml.schema.JsonSchemaErrorCode
import com.davils.kaml.schema.format.Formats
import com.davils.kaml.schema.index.Keywords
import com.davils.kaml.schema.index.Vocabulary
import com.davils.kaml.schema.instance.Instances
import com.davils.kore.core.annotation.DavilsInternal

internal class TextKeywords(private val evaluator: Evaluator, private val verdicts: Verdicts) {
    private val formats = Formats(evaluator.limits)

    fun evaluate(frame: Frame): Outcome {
        val text = Instances.textOf(frame.instance) ?: return Outcome.Valid
        return charged(frame, text)
    }

    private fun charged(frame: Frame, text: String): Outcome {
        if (!evaluator.charge(text.length.toLong())) return evaluator.exhausted(frame)
        val length = codePointsOf(text)
        return evaluator.joined(
            listOf(
                verdicts.counted(
                    frame = frame,
                    code = JsonSchemaErrorCode.MinLength,
                    count = length,
                    accepts = { order -> order >= 0 },
                    noun = CHARACTERS,
                ),
                verdicts.counted(
                    frame = frame,
                    code = JsonSchemaErrorCode.MaxLength,
                    count = length,
                    accepts = { order -> order <= 0 },
                    noun = CHARACTERS,
                ),
                pattern(frame, text),
                format(frame, text),
            ),
        )
    }

    private fun pattern(frame: Frame, text: String): Outcome {
        val pattern = Instances.textOf(frame.keyword(Keywords.PATTERN)) ?: return Outcome.Valid
        return matched(frame, evaluator.index.patterns[pattern]?.regexp, text)
    }

    private fun matched(frame: Frame, regexp: LinearRegexp?, text: String): Outcome {
        if (regexp == null) return frame.undecided(code = JsonSchemaErrorCode.UnsupportedPattern, message = UNSUPPORTED)
        val decision = Decision.of(regexp.containsMatchIn(text, evaluator.budget))
        return decided(frame, decision, JsonSchemaErrorCode.Pattern) { "does not match the pattern" }
    }

    private fun format(frame: Frame, text: String): Outcome {
        val isAsserted = evaluator.isFormatAsserted || Vocabulary.FormatAssertion in frame.scope.vocabularies
        val declared = frame.keyword(FORMAT)?.takeIf { isAsserted }
        val name = Instances.textOf(declared) ?: return Outcome.Valid
        val decision = Decision.of(formats.accepts(name, text, evaluator.budget))
        return decided(frame, decision, JsonSchemaErrorCode.Format) { "is not a valid ${formats.shownName(name)}" }
    }

    private fun decided(frame: Frame, decision: Decision, code: JsonSchemaErrorCode, message: () -> String): Outcome =
        when (decision) {
            Decision.Yes -> Outcome.Valid
            Decision.No -> frame.failure(code, message())
            Decision.Undecided -> evaluator.exhausted(frame)
        }

    private fun codePointsOf(text: String): Int {
        var count = 0
        var index = 0
        while (index < text.length) {
            val isPair = text[index].isHighSurrogate() && text.getOrNull(index + 1)?.isLowSurrogate() == true
            index += 2.takeIf { isPair } ?: 1
            count++
        }
        return count
    }

    private companion object {
        const val FORMAT: String = "format"
        const val CHARACTERS: String = "characters"
        const val UNSUPPORTED: String = "The pattern cannot run in linear time within its limits"
    }
}
