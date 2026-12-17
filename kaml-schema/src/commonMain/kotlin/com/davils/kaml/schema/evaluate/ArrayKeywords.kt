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
import com.davils.kaml.schema.JsonSchemaDialect
import com.davils.kaml.schema.JsonSchemaErrorCode
import com.davils.kaml.schema.instance.Decimal

internal class ArrayKeywords(private val evaluator: Evaluator) {
    private val verdicts = Verdicts(evaluator)

    suspend fun DeepRecursiveScope<*, *>.evaluate(frame: Frame, hasValidation: Boolean): Outcome {
        val array = frame.instance as? YamlNode.Sequence ?: return Outcome.Valid
        return evaluator.joined(listOf(items(frame, array), contains(frame, array, hasValidation)))
    }

    private suspend fun DeepRecursiveScope<*, *>.items(frame: Frame, array: YamlNode.Sequence): Outcome {
        val isLatest = frame.scope.dialect == JsonSchemaDialect.Draft202012
        val prefixKeyword = PREFIX_ITEMS.takeIf { isLatest } ?: ITEMS
        val prefix = frame.keyword(prefixKeyword) as? YamlNode.Sequence
        val prefixSize = minOf(a = prefix?.run { items.size } ?: 0, b = array.items.size)
        val prefixed = evaluated(frame, array, 0 until prefixSize) { index -> listOf(prefixKeyword, index.toString()) }
        val restKeyword = ADDITIONAL_ITEMS.takeIf { !isLatest && prefix != null } ?: ITEMS
        val isRestSchema = frame.has(restKeyword) && frame.keyword(restKeyword) !is YamlNode.Sequence
        val rest = (prefixSize until array.items.size).takeIf { isRestSchema } ?: IntRange.EMPTY
        return evaluator.joined(listOf(prefixed, evaluated(frame, array, rest) { listOf(restKeyword) }))
    }

    private suspend fun DeepRecursiveScope<*, *>.evaluated(
        frame: Frame,
        array: YamlNode.Sequence,
        indices: IntRange,
        tokens: (Int) -> List<String>,
    ): Outcome {
        val outcomes = indices.map { index ->
            val outcome = with(evaluator) {
                child(
                    frame = frame,
                    schemaTokens = tokens(index),
                    instance = array.items[index],
                    instanceToken = index.toString(),
                )
            }
            outcome.withoutAnnotations()
        }
        return evaluator.joined(
            listOf(Outcome(items = Marks.of(indices, array.items.size)), evaluator.joined(outcomes)),
        )
    }

    private suspend fun DeepRecursiveScope<*, *>.contains(
        frame: Frame,
        array: YamlNode.Sequence,
        hasValidation: Boolean,
    ): Outcome {
        if (!frame.has(CONTAINS)) return Outcome.Valid
        val outcomes = array.items.indices.map { index ->
            with(evaluator) {
                child(
                    frame = frame,
                    schemaTokens = listOf(CONTAINS),
                    instance = array.items[index],
                    instanceToken = index.toString(),
                )
            }
        }
        val matched = outcomes.indices.filter { index -> outcomes[index].isValid }
        val isLatest = frame.scope.dialect == JsonSchemaDialect.Draft202012
        val annotated = Marks.of(matched, array.items.size).takeIf { isLatest } ?: Marks.NONE
        val undecided = evaluator.joined(outcomes.map { outcome -> Outcome(undecided = outcome.undecided) })
        val annotation = evaluator.joined(listOf(Outcome(items = annotated), undecided))
        return evaluator.joined(listOf(annotation, counted(frame, matched.size, hasValidation)))
    }

    private fun counted(frame: Frame, count: Int, hasValidation: Boolean): Outcome {
        val isBounded = frame.scope.dialect != JsonSchemaDialect.Draft07 && hasValidation
        val minimum = verdicts.bound(frame.keyword(MIN_CONTAINS)?.takeIf { isBounded }) ?: Decimal.of(1L)
        val maximum = verdicts.bound(frame.keyword(MAX_CONTAINS)?.takeIf { isBounded })
        val actual = Decimal.of(count.toLong())
        val isTooFew = actual < minimum
        val many = maximum?.takeIf { found -> actual > found }?.let { found ->
            frame.failure(JsonSchemaErrorCode.MaxContains, "has $count matching items, more than $found")
        }
        val few = frame.failure(JsonSchemaErrorCode.Contains, "has $count matching items, fewer than $minimum")
        return few.takeIf { isTooFew } ?: many ?: Outcome.Valid
    }

    private companion object {
        const val ITEMS: String = "items"
        const val PREFIX_ITEMS: String = "prefixItems"
        const val ADDITIONAL_ITEMS: String = "additionalItems"
        const val CONTAINS: String = "contains"
        const val MIN_CONTAINS: String = "minContains"
        const val MAX_CONTAINS: String = "maxContains"
    }
}
