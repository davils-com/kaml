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
import com.davils.kaml.schema.instance.Decimal
import com.davils.kaml.schema.instance.InstanceNumber
import com.davils.kaml.schema.instance.Instances

internal class Verdicts(private val evaluator: Evaluator) {
    fun of(frame: Frame, code: JsonSchemaErrorCode, isValid: Boolean, message: () -> String): Outcome {
        if (isValid) return Outcome.Valid
        return frame.failure(code, message())
    }

    fun bound(node: YamlNode?): Decimal? {
        val number = node?.let { found -> Instances.numberOf(found, evaluator.limits.maximumNumberLength) }
        return (number as? InstanceNumber.Finite)?.value
    }

    fun counted(frame: Frame, code: JsonSchemaErrorCode, count: Int, accepts: (Int) -> Boolean, noun: String): Outcome {
        val bound = bound(frame.keyword(code.keyword)) ?: return Outcome.Valid
        val isValid = accepts(Decimal.of(count.toLong()).compareTo(bound))
        return of(frame, code, isValid) { "has $count $noun, which ${code.keyword} $bound does not allow" }
    }

    fun compared(frame: Frame, code: JsonSchemaErrorCode, actual: InstanceNumber, accepts: (Int) -> Boolean): Outcome {
        val bound = bound(frame.keyword(code.keyword)) ?: return Outcome.Valid
        return ordered(frame = frame, code = code, actual = actual, bound = bound, accepts = accepts)
    }

    private fun ordered(
        frame: Frame,
        code: JsonSchemaErrorCode,
        actual: InstanceNumber,
        bound: Decimal,
        accepts: (Int) -> Boolean,
    ): Outcome {
        val order = actual.compareTo(bound) ?: return uncomparable(frame, code, actual)
        return of(frame, code, accepts(order)) { "is not allowed by ${code.keyword} $bound" }
    }

    fun uncomparable(frame: Frame, code: JsonSchemaErrorCode, actual: InstanceNumber): Outcome {
        if (actual == InstanceNumber.TooLong) {
            return frame.undecided(code = JsonSchemaErrorCode.LimitExceeded, message = TOO_LONG, keyword = code.keyword)
        }
        return frame.failure(code, "is not a number ${code.keyword} can compare")
    }

    private companion object {
        const val TOO_LONG: String = "The number is longer than the limit maximumNumberLength allows"
    }
}
