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

import com.davils.kaml.schema.JsonSchemaDialect
import com.davils.kaml.schema.index.Keywords
import com.davils.kaml.schema.index.Vocabulary

internal class KeywordStages(private val evaluator: Evaluator) {
    private val references = ReferenceKeywords(evaluator)
    private val combinators = CombinatorKeywords(evaluator)
    private val arrays = ArrayKeywords(evaluator)
    private val objects = ObjectKeywords(evaluator)
    private val values = ValueKeywords(evaluator)
    private val unevaluated = UnevaluatedKeywords(evaluator)

    suspend fun DeepRecursiveScope<*, *>.evaluate(frame: Frame): Outcome {
        val dialect = frame.scope.dialect
        if (dialect == JsonSchemaDialect.Draft07 && frame.has(Keywords.REF)) return with(references) { evaluate(frame) }
        val vocabularies = frame.scope.vocabularies
        val hasApplicators = Vocabulary.Applicator in vocabularies
        val hasValidation = Vocabulary.Validation in vocabularies
        val isLegacyUnevaluated = dialect == JsonSchemaDialect.Draft201909 && hasApplicators
        val isModern = dialect != JsonSchemaDialect.Draft07
        val hasUnevaluated = isModern && (Vocabulary.Unevaluated in vocabularies || isLegacyUnevaluated)
        val applied = evaluator.joined(
            listOf(with(references) { evaluate(frame) }, applicators(frame, hasApplicators, hasValidation)),
        )
        val validated = evaluator.joined(listOf(applied, stage(hasValidation) { values.evaluate(frame) }))
        val remaining = stage(hasUnevaluated) { with(unevaluated) { evaluate(frame, validated) } }
        return evaluator.joined(listOf(validated, remaining))
    }

    private suspend fun DeepRecursiveScope<*, *>.applicators(
        frame: Frame,
        hasApplicators: Boolean,
        hasValidation: Boolean,
    ): Outcome = stage(hasApplicators) {
        val combinations = with(combinators) { evaluate(frame) }
        val combined = evaluator.joined(listOf(combinations, with(arrays) { evaluate(frame, hasValidation) }))
        evaluator.joined(listOf(combined, with(objects) { evaluate(frame) }))
    }

    private inline fun stage(isEnabled: Boolean, block: () -> Outcome): Outcome {
        if (!isEnabled) return Outcome.Valid
        return block()
    }
}
