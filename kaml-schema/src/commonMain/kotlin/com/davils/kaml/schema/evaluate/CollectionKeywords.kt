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

import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.schema.JsonSchemaDialect
import com.davils.kaml.schema.JsonSchemaErrorCode
import com.davils.kaml.schema.instance.Instances
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.OrderedSet

internal class CollectionKeywords(private val evaluator: Evaluator, private val verdicts: Verdicts) {
    fun evaluate(frame: Frame): Outcome = evaluator.joined(listOf(arrays(frame), objects(frame)))

    private fun arrays(frame: Frame): Outcome {
        val array = frame.instance as? YamlNode.Sequence ?: return Outcome.Valid
        val size = array.items.size
        return evaluator.joined(
            listOf(
                verdicts.counted(
                    frame = frame,
                    code = JsonSchemaErrorCode.MinItems,
                    count = size,
                    accepts = { order -> order >= 0 },
                    noun = ITEMS,
                ),
                verdicts.counted(
                    frame = frame,
                    code = JsonSchemaErrorCode.MaxItems,
                    count = size,
                    accepts = { order -> order <= 0 },
                    noun = ITEMS,
                ),
                unique(frame, array),
            ),
        )
    }

    private fun unique(frame: Frame, array: YamlNode.Sequence): Outcome {
        val isRequired = (frame.keyword(UNIQUE_ITEMS) as? YamlNode.Scalar)?.value == TRUE
        if (!isRequired) return Outcome.Valid
        return when (uniquenessOf(array)) {
            Decision.Yes -> Outcome.Valid
            Decision.No -> frame.failure(JsonSchemaErrorCode.UniqueItems, "holds an item more than once")
            Decision.Undecided -> evaluator.exhausted(frame)
        }
    }

    private fun uniquenessOf(array: YamlNode.Sequence): Decision {
        val seen = OrderedSet<String>()
        var decision = Decision.Yes
        val items = array.items.iterator()
        while (decision == Decision.Yes && items.hasNext()) {
            val text = evaluator.canonical.of(items.next())
            decision = Decision.of(text?.let(seen::add))
        }
        return decision
    }

    private fun objects(frame: Frame): Outcome {
        val instance = frame.instance as? YamlNode.Mapping ?: return Outcome.Valid
        val present = Present.of(instance)
        val size = present.size
        return evaluator.joined(
            listOf(
                verdicts.counted(
                    frame = frame,
                    code = JsonSchemaErrorCode.MinProperties,
                    count = size,
                    accepts = { order -> order >= 0 },
                    noun = KEYS,
                ),
                verdicts.counted(
                    frame = frame,
                    code = JsonSchemaErrorCode.MaxProperties,
                    count = size,
                    accepts = { order -> order <= 0 },
                    noun = KEYS,
                ),
                required(frame, present),
                dependentRequired(frame, present),
            ),
        )
    }

    private fun required(frame: Frame, present: Present): Outcome {
        val names = frame.keyword(REQUIRED) as? YamlNode.Sequence ?: return Outcome.Valid
        val missing = names.items.mapNotNull(Instances::textOf).filterNot { name -> name in present }
        return Requirements.missing(
            frame = frame,
            code = JsonSchemaErrorCode.Required,
            keyword = REQUIRED,
            missing = missing,
        )
    }

    private fun dependentRequired(frame: Frame, present: Present): Outcome {
        val isModern = frame.scope.dialect != JsonSchemaDialect.Draft07
        val declared = frame.keyword(DEPENDENT_REQUIRED).takeIf { isModern }
        val dependencies = declared as? YamlNode.Mapping ?: return Outcome.Valid
        val triggered = Instances.membersOf(dependencies).filter { member -> member.name in present }
        val wanted = triggered.flatMap { member -> Instances.itemsOf(member.value) }
        val missing = wanted.mapNotNull(Instances::textOf).filterNot { name -> name in present }
        return Requirements.missing(
            frame = frame,
            code = JsonSchemaErrorCode.DependentRequired,
            keyword = DEPENDENT_REQUIRED,
            missing = missing,
        )
    }

    private companion object {
        const val TRUE: String = "true"
        const val ITEMS: String = "items"
        const val KEYS: String = "keys"
        const val UNIQUE_ITEMS: String = "uniqueItems"
        const val REQUIRED: String = "required"
        const val DEPENDENT_REQUIRED: String = "dependentRequired"
    }
}
