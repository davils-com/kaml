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

package com.davils.kaml.schema.instance

import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.boolean
import com.davils.kaml.schema.model.JsonSchemaType

internal class ScalarValue private constructor(val text: String) {
    fun isEqualTo(other: ScalarValue): Boolean = text == other.text

    companion object {
        private const val NOT_A_NUMBER: String = "NaN"

        fun of(scalar: YamlNode.Scalar, maximumNumberLength: Int): ScalarValue {
            val number = Instances.numberOf(scalar, maximumNumberLength)
            val numeric = number?.let { found -> "n" + numberText(found, scalar.value) }
            return ScalarValue(numeric ?: plain(scalar))
        }

        private fun plain(scalar: YamlNode.Scalar): String {
            val type = Instances.typeOf(scalar)
            val truth = ("b" + (scalar.boolean() == true)).takeIf { type == JsonSchemaType.Boolean }
            val nothing = "z".takeIf { type == JsonSchemaType.Null }
            val text = "s" + scalar.value.length + ":" + scalar.value
            return nothing ?: truth ?: text
        }

        private fun numberText(number: InstanceNumber, text: String): String = when (number) {
            is InstanceNumber.Finite -> number.value.toString()
            is InstanceNumber.Infinite -> "-inf".takeIf { number.isNegative } ?: "+inf"
            InstanceNumber.NotANumber -> NOT_A_NUMBER
            InstanceNumber.TooLong -> "x$text"
        }
    }
}
