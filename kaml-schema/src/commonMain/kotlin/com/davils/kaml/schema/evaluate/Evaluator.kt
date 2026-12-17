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

import com.davils.kaml.core.limit.YamlLimits
import com.davils.kaml.core.model.YamlTag
import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.document.pointer.JsonPointer
import com.davils.kaml.schema.JsonSchemaError
import com.davils.kaml.schema.JsonSchemaErrorCode
import com.davils.kaml.schema.JsonSchemaLimits
import com.davils.kaml.schema.index.SchemaAddress
import com.davils.kaml.schema.index.SchemaIndex
import com.davils.kaml.schema.instance.CanonicalJson
import com.davils.kaml.schema.instance.JsonEquality
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.budget.WorkBudget

internal class Evaluator(val index: SchemaIndex, val isFormatAsserted: Boolean, val limits: JsonSchemaLimits) {
    val budget: WorkBudget = WorkBudget(limits.maximumEvaluationSteps, STEPS)

    val equality: JsonEquality = JsonEquality(
        budget = budget,
        maximumDepth = YamlLimits.HARD_DEPTH,
        maximumNumberLength = limits.maximumNumberLength,
    )

    val canonical: CanonicalJson = CanonicalJson(
        budget = budget,
        maximumDepth = YamlLimits.HARD_DEPTH,
        maximumNumberLength = limits.maximumNumberLength,
    )

    private val stages = KeywordStages(this)

    private var isExhausted = false

    private val evaluating = DeepRecursiveFunction<Visit, Outcome> { visit -> refusalOf(visit) ?: evaluated(visit) }

    fun evaluate(visit: Visit): Outcome = evaluating(visit)

    private suspend fun DeepRecursiveScope<*, *>.evaluated(visit: Visit): Outcome {
        val schema = visit.address.node as? YamlNode.Mapping ?: return booleanOutcome(visit)
        return entered(visit, schema)
    }

    suspend fun DeepRecursiveScope<*, *>.child(
        frame: Frame,
        schemaTokens: List<String>,
        instance: YamlNode,
        instanceToken: String?,
    ): Outcome {
        val visit = frame.visit
        val address = visit.address.child(schemaTokens) ?: return Outcome.Valid
        return evaluating.callRecursive(
            Visit(
                address = address,
                instance = instance,
                instanceLocation = locationOf(visit, instanceToken),
                keywordLocation = JsonPointer.of(visit.keywordLocation.tokens + schemaTokens),
                dynamicScope = visit.dynamicScope,
                depth = visit.depth + 1,
                hops = visit.hops.takeIf { instanceToken == null } ?: 0,
            ),
        )
    }

    private fun locationOf(visit: Visit, token: String?): JsonPointer {
        if (token == null) return visit.instanceLocation
        return visit.instanceLocation.child(token)
    }

    suspend fun DeepRecursiveScope<*, *>.applied(frame: Frame, schemaTokens: List<String>): Outcome =
        child(frame = frame, schemaTokens = schemaTokens, instance = frame.instance, instanceToken = null)

    suspend fun DeepRecursiveScope<*, *>.referenced(frame: Frame, keyword: String, target: SchemaAddress): Outcome {
        val visit = frame.visit
        return evaluating.callRecursive(
            visit.copy(
                address = target,
                keywordLocation = visit.keywordLocation.child(keyword),
                depth = visit.depth + 1,
                hops = visit.hops + 1,
            ),
        )
    }

    fun charge(steps: Long): Boolean {
        val isCharged = !isExhausted && budget.tryCharge(steps)
        if (!isCharged) isExhausted = true
        return isCharged
    }

    fun exhausted(frame: Frame): Outcome = frame.undecided(JsonSchemaErrorCode.LimitExceeded, limitMessage(STEPS))

    fun join(left: Outcome, right: Outcome): Outcome {
        if (right === Outcome.Valid) return left
        val errors = capped(left = left.errors, right = right.errors)
        val undecided = capped(left = left.undecided, right = right.undecided)
        val lost = left.errors.size +
            right.errors.size -
            errors.size +
            left.undecided.size +
            right.undecided.size -
            undecided.size
        return Outcome(
            errors = errors,
            undecided = undecided,
            properties = left.properties + right.properties,
            items = left.items + right.items,
            dropped = left.dropped + right.dropped + lost,
        )
    }

    fun joined(outcomes: List<Outcome>): Outcome = outcomes.fold(Outcome.Valid, ::join)

    private fun capped(left: List<JsonSchemaError>, right: List<JsonSchemaError>): List<JsonSchemaError> {
        val room = limits.maximumErrors - left.size
        if (right.isEmpty() || room <= 0) return left
        return left + right.take(room)
    }

    private fun refusalOf(visit: Visit): Outcome? {
        if (isExhausted) return Outcome.Valid
        val size = (visit.address.node as? YamlNode.Mapping)?.run { entries.size } ?: 0
        val isCharged = charge(size + 1L)
        val isTooDeep = visit.depth > limits.maximumEvaluationDepth
        val isTooFar = visit.hops > limits.maximumReferenceHops
        val limit = STEPS.takeIf { !isCharged } ?: DEPTH.takeIf { isTooDeep } ?: HOPS.takeIf { isTooFar }
        return limit?.let { name -> undecided(visit, JsonSchemaErrorCode.LimitExceeded, limitMessage(name)) }
    }

    private suspend fun DeepRecursiveScope<*, *>.entered(visit: Visit, schema: YamlNode.Mapping): Outcome {
        val scope = index.scopeOf(visit.address)
            ?: return undecided(visit, JsonSchemaErrorCode.UnresolvedReference, UNINDEXED)
        val isEntered = visit.dynamicScope.lastOrNull()?.resource != scope.resource
        val entered = visit.copy(dynamicScope = visit.dynamicScope + listOfNotNull(scope.takeIf { isEntered }))
        return with(stages) { evaluate(Frame(entered, schema, scope)) }
    }

    private fun booleanOutcome(visit: Visit): Outcome {
        val node = visit.address.node
        val isFalse = node is YamlNode.Scalar && node.tag == YamlTag.BOOLEAN && node.value == FALSE
        if (!isFalse) return Outcome.Valid
        return Outcome(errors = listOf(errorAt(visit, JsonSchemaErrorCode.FalseSchema, FALSE_MESSAGE)))
    }

    private fun undecided(visit: Visit, code: JsonSchemaErrorCode, message: String): Outcome =
        Outcome(undecided = listOf(errorAt(visit, code, message)))

    private fun errorAt(visit: Visit, code: JsonSchemaErrorCode, message: String): JsonSchemaError {
        val address = visit.address
        val base = index.scopeOf(address)?.baseUri ?: address.document.uri
        return JsonSchemaError(
            code = code,
            instanceLocation = visit.instanceLocation,
            keywordLocation = visit.keywordLocation,
            absoluteKeywordLocation = base + "#" + address.pointer.text,
            message = message,
        )
    }

    private fun limitMessage(limit: String): String = "The validation needs more than the limit $limit allows"

    private companion object {
        const val STEPS: String = "maximumEvaluationSteps"
        const val DEPTH: String = "maximumEvaluationDepth"
        const val HOPS: String = "maximumReferenceHops"
        const val FALSE: String = "false"
        const val FALSE_MESSAGE: String = "is not allowed here"
        const val UNINDEXED: String = "The schema reached a location that was not indexed"
    }
}
