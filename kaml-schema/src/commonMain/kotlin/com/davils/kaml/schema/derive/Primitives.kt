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

package com.davils.kaml.schema.derive

import com.davils.kaml.core.model.YamlTag
import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.yamlScalar
import com.davils.kaml.core.node.yamlTagged
import kotlinx.serialization.descriptors.PrimitiveKind

internal object Primitives {
    private const val TYPE: String = "type"
    private const val INTEGER: String = "integer"
    private const val STRING: String = "string"
    private const val NUMBER: String = "number"
    private const val MINIMUM: String = "minimum"
    private const val MAXIMUM: String = "maximum"

    private val schemas: Map<PrimitiveKind, List<Pair<String, YamlNode>>> = mapOf(
        PrimitiveKind.BOOLEAN to listOf(TYPE to yamlScalar("boolean")),
        PrimitiveKind.STRING to listOf(TYPE to yamlScalar(STRING)),
        PrimitiveKind.CHAR to listOf(
            TYPE to yamlScalar(STRING),
            "minLength" to yamlScalar(1),
            "maxLength" to yamlScalar(1),
        ),
        PrimitiveKind.BYTE to integer(minimum = Byte.MIN_VALUE.toString(), maximum = Byte.MAX_VALUE.toString()),
        PrimitiveKind.SHORT to integer(minimum = Short.MIN_VALUE.toString(), maximum = Short.MAX_VALUE.toString()),
        PrimitiveKind.INT to integer(minimum = Int.MIN_VALUE.toString(), maximum = Int.MAX_VALUE.toString()),
        PrimitiveKind.LONG to integer(minimum = Long.MIN_VALUE.toString(), maximum = Long.MAX_VALUE.toString()),
        PrimitiveKind.FLOAT to listOf(TYPE to yamlScalar(NUMBER)),
        PrimitiveKind.DOUBLE to listOf(TYPE to yamlScalar(NUMBER)),
    )

    private val unsigned: Map<String, List<Pair<String, YamlNode>>> = mapOf(
        "kotlin.UByte" to integer(minimum = "0", maximum = UByte.MAX_VALUE.toString()),
        "kotlin.UShort" to integer(minimum = "0", maximum = UShort.MAX_VALUE.toString()),
        "kotlin.UInt" to integer(minimum = "0", maximum = UInt.MAX_VALUE.toString()),
        "kotlin.ULong" to integer(minimum = "0", maximum = ULong.MAX_VALUE.toString()),
    )

    fun of(kind: PrimitiveKind): List<Pair<String, YamlNode>> = schemas.getValue(kind)

    fun unsignedOf(serialName: String): List<Pair<String, YamlNode>>? = unsigned[serialName.removeSuffix("?")]

    private fun integer(minimum: String, maximum: String): List<Pair<String, YamlNode>> = listOf(
        TYPE to yamlScalar(INTEGER),
        MINIMUM to yamlTagged(minimum, YamlTag.INTEGER),
        MAXIMUM to yamlTagged(maximum, YamlTag.INTEGER),
    )
}
