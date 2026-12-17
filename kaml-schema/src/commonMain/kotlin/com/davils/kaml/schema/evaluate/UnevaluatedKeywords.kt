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
import com.davils.kaml.schema.instance.Instances

internal class UnevaluatedKeywords(private val evaluator: Evaluator) {
    suspend fun DeepRecursiveScope<*, *>.evaluate(frame: Frame, sofar: Outcome): Outcome = evaluator.joined(
        listOf(items(frame, sofar), properties(frame, sofar)),
    )

    private suspend fun DeepRecursiveScope<*, *>.items(frame: Frame, sofar: Outcome): Outcome {
        val array = (frame.instance as? YamlNode.Sequence)?.takeIf { frame.has(UNEVALUATED_ITEMS) }
            ?: return Outcome.Valid
        val remaining = array.items.indices.filterNot { index -> index in sofar.items }
        val outcomes = remaining.map { index ->
            val outcome = with(evaluator) {
                child(
                    frame = frame,
                    schemaTokens = listOf(UNEVALUATED_ITEMS),
                    instance = array.items[index],
                    instanceToken = index.toString(),
                )
            }
            outcome.withoutAnnotations()
        }
        return evaluator.joined(listOf(Outcome(items = Marks.all(array.items.size)), evaluator.joined(outcomes)))
    }

    private suspend fun DeepRecursiveScope<*, *>.properties(frame: Frame, sofar: Outcome): Outcome {
        val instance = (frame.instance as? YamlNode.Mapping)?.takeIf { frame.has(UNEVALUATED_PROPERTIES) }
            ?: return Outcome.Valid
        val members = Instances.membersOf(instance)
        val remaining = members.indices.filterNot { index -> index in sofar.properties }
        val outcomes = remaining.map { index ->
            val [name, value] = members[index]
            val outcome = with(evaluator) {
                child(
                    frame = frame,
                    schemaTokens = listOf(UNEVALUATED_PROPERTIES),
                    instance = value,
                    instanceToken = name,
                )
            }
            outcome.withoutAnnotations()
        }
        return evaluator.joined(listOf(Outcome(properties = Marks.all(members.size)), evaluator.joined(outcomes)))
    }

    private companion object {
        const val UNEVALUATED_ITEMS: String = "unevaluatedItems"
        const val UNEVALUATED_PROPERTIES: String = "unevaluatedProperties"
    }
}
