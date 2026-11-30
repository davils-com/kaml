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
import com.davils.kaml.schema.instance.Instances
import com.davils.kaml.schema.model.JsonSchemaType

internal class ValueKeywords(private val evaluator: Evaluator) {
    private val verdicts = Verdicts(evaluator)
    private val numbers = NumberKeywords(evaluator, verdicts)
    private val texts = TextKeywords(evaluator, verdicts)
    private val collections = CollectionKeywords(evaluator, verdicts)

    fun evaluate(frame: Frame): Outcome = evaluator.joined(
        listOf(
            type(frame),
            enum(frame),
            const(frame),
            numbers.evaluate(frame),
            texts.evaluate(frame),
            collections.evaluate(frame),
        ),
    )

    private fun type(frame: Frame): Outcome {
        val declared = frame.keyword(TYPE) ?: return Outcome.Valid
        val listed = Instances.listedOf(declared)
        val allowed = listed.mapNotNull(Instances::textOf).mapNotNull(JsonSchemaType::of)
        val length = evaluator.limits.maximumNumberLength
        val isAllowed = allowed.any { type -> Instances.isType(frame.instance, type, length) }
        return verdicts.of(frame, JsonSchemaErrorCode.Type, isAllowed) {
            "is ${Instances.typeOf(frame.instance).keyword} but must be " +
                allowed.joinToString(" or ") { type -> type.keyword }
        }
    }

    private fun enum(frame: Frame): Outcome {
        val values = frame.keyword(ENUM) as? YamlNode.Sequence ?: return Outcome.Valid
        var decision = Decision.No
        val candidates = values.items.iterator()
        while (decision == Decision.No && candidates.hasNext()) {
            decision = Decision.of(evaluator.equality.isEqual(left = candidates.next(), right = frame.instance))
        }
        return decided(
            frame = frame,
            decision = decision,
            code = JsonSchemaErrorCode.Enum,
            message = "is not one of the allowed values",
        )
    }

    private fun const(frame: Frame): Outcome {
        val value = frame.keyword(CONST) ?: return Outcome.Valid
        val decision = Decision.of(evaluator.equality.isEqual(left = value, right = frame.instance))
        return decided(
            frame = frame,
            decision = decision,
            code = JsonSchemaErrorCode.Const,
            message = "is not the required value",
        )
    }

    private fun decided(frame: Frame, decision: Decision, code: JsonSchemaErrorCode, message: String): Outcome =
        when (decision) {
            Decision.Yes -> Outcome.Valid
            Decision.No -> frame.failure(code, message)
            Decision.Undecided -> evaluator.exhausted(frame)
        }

    private companion object {
        const val TYPE: String = "type"
        const val ENUM: String = "enum"
        const val CONST: String = "const"
    }
}
