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

import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.schema.JsonSchemaErrorCode

internal class CombinatorKeywords(private val evaluator: Evaluator) {
    private val dependencies = DependencyKeywords(evaluator)

    suspend fun DeepRecursiveScope<*, *>.evaluate(frame: Frame): Outcome {
        val all = branches(frame, ALL_OF, evaluator::joined)
        val any = branches(frame, ANY_OF) { outcomes -> anyOf(frame, outcomes) }
        val one = branches(frame, ONE_OF) { outcomes -> oneOf(frame, outcomes) }
        val combined = evaluator.joined(listOf(all, any, one, not(frame), conditional(frame)))
        return evaluator.joined(listOf(combined, with(dependencies) { evaluate(frame) }))
    }

    private suspend fun DeepRecursiveScope<*, *>.branches(
        frame: Frame,
        keyword: String,
        combine: (List<Outcome>) -> Outcome,
    ): Outcome {
        val schemas = frame.keyword(keyword) as? YamlNode.Sequence ?: return Outcome.Valid
        val outcomes = schemas.items.indices.map { index ->
            with(evaluator) { applied(frame, listOf(keyword, index.toString())) }.annotationsIfValid()
        }
        return combine(outcomes)
    }

    private fun anyOf(frame: Frame, outcomes: List<Outcome>): Outcome {
        val valid = outcomes.filter(Outcome::isValid)
        val undecided = undecidedOf(outcomes)
        if (valid.isNotEmpty()) return evaluator.joined(listOf(evaluator.joined(valid), undecided))
        val failure = frame.failure(JsonSchemaErrorCode.AnyOf, "matches none of the schemas")
        return evaluator.joined(listOf(failure, evaluator.joined(outcomes)))
    }

    private fun oneOf(frame: Frame, outcomes: List<Outcome>): Outcome {
        val valid = outcomes.filter(Outcome::isValid)
        val undecided = undecidedOf(outcomes)
        if (valid.size == 1) return evaluator.joined(listOf(valid.single(), undecided))
        val explained = outcomes.takeIf { valid.isEmpty() } ?: listOf(undecided)
        val failure = frame.failure(JsonSchemaErrorCode.OneOf, "matches ${valid.size} of the schemas instead of one")
        return evaluator.joined(listOf(failure, evaluator.joined(explained)))
    }

    private suspend fun DeepRecursiveScope<*, *>.not(frame: Frame): Outcome {
        if (!frame.has(NOT)) return Outcome.Valid
        val outcome = with(evaluator) { applied(frame, listOf(NOT)) }
        val undecided = Outcome(undecided = outcome.undecided)
        val failure = frame.failure(JsonSchemaErrorCode.Not, "matches a schema it must not match")
        return evaluator.joined(listOf(failure.takeIf { outcome.isValid } ?: Outcome.Valid, undecided))
    }

    private suspend fun DeepRecursiveScope<*, *>.conditional(frame: Frame): Outcome {
        if (!frame.has(IF)) return Outcome.Valid
        val condition = with(evaluator) { applied(frame, listOf(IF)) }
        val branch = THEN.takeIf { condition.isValid } ?: ELSE
        val outcome = branched(frame, branch)
        return evaluator.joined(listOf(condition.annotationsIfValid().withoutErrors(), outcome))
    }

    private suspend fun DeepRecursiveScope<*, *>.branched(frame: Frame, branch: String): Outcome {
        if (!frame.has(branch)) return Outcome.Valid
        return with(evaluator) { applied(frame, listOf(branch)) }.annotationsIfValid()
    }

    private fun undecidedOf(outcomes: List<Outcome>): Outcome =
        evaluator.joined(outcomes.map { outcome -> Outcome(undecided = outcome.undecided) })

    private companion object {
        const val ALL_OF: String = "allOf"
        const val ANY_OF: String = "anyOf"
        const val ONE_OF: String = "oneOf"
        const val NOT: String = "not"
        const val IF: String = "if"
        const val THEN: String = "then"
        const val ELSE: String = "else"
    }
}
