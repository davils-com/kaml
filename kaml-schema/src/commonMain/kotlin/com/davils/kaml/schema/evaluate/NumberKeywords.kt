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

import com.davils.kaml.schema.JsonSchemaErrorCode
import com.davils.kaml.schema.instance.Decimal
import com.davils.kaml.schema.instance.InstanceNumber
import com.davils.kaml.schema.instance.Instances
import com.davils.kaml.schema.instance.Naturals

internal class NumberKeywords(private val evaluator: Evaluator, private val verdicts: Verdicts) {
    fun evaluate(frame: Frame): Outcome {
        val number = Instances.numberOf(frame.instance, evaluator.limits.maximumNumberLength) ?: return Outcome.Valid
        return evaluator.joined(
            listOf(
                verdicts.compared(frame, JsonSchemaErrorCode.Minimum, number) { order -> order >= 0 },
                verdicts.compared(frame, JsonSchemaErrorCode.Maximum, number) { order -> order <= 0 },
                verdicts.compared(frame, JsonSchemaErrorCode.ExclusiveMinimum, number) { order -> order > 0 },
                verdicts.compared(frame, JsonSchemaErrorCode.ExclusiveMaximum, number) { order -> order < 0 },
                multipleOf(frame, number),
            ),
        )
    }

    private fun multipleOf(frame: Frame, number: InstanceNumber): Outcome {
        val code = JsonSchemaErrorCode.MultipleOf
        val divisor = verdicts.bound(frame.keyword(code.keyword)) ?: return Outcome.Valid
        return multipleOf(frame, number, divisor)
    }

    private fun multipleOf(frame: Frame, number: InstanceNumber, divisor: Decimal): Outcome {
        val finite = number as? InstanceNumber.Finite
            ?: return verdicts.uncomparable(frame, JsonSchemaErrorCode.MultipleOf, number)
        return divided(frame, finite.value, divisor)
    }

    private fun divided(frame: Frame, dividend: Decimal, divisor: Decimal): Outcome {
        val isAffordable = evaluator.charge(Naturals.costOfMultiple(dividend, divisor))
        if (!isAffordable) return evaluator.exhausted(frame)
        val isMultiple = Naturals.isMultiple(dividend, divisor)
        return verdicts.of(frame, JsonSchemaErrorCode.MultipleOf, isMultiple) { "is not a multiple of $divisor" }
    }
}
