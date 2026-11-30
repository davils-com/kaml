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

internal sealed interface InstanceNumber {
    fun compareTo(bound: Decimal): Int?

    class Finite(value: Decimal) : InstanceNumber {
        val value: Decimal = value

        override fun compareTo(bound: Decimal): Int = value.compareTo(bound)
    }

    class Infinite(isNegative: Boolean) : InstanceNumber {
        val isNegative: Boolean = isNegative

        override fun compareTo(bound: Decimal): Int = (-1).takeIf { isNegative } ?: 1
    }

    object NotANumber : InstanceNumber {
        override fun compareTo(bound: Decimal): Int? = null
    }

    object TooLong : InstanceNumber {
        override fun compareTo(bound: Decimal): Int? = null
    }
}
