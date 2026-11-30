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

import com.davils.kaml.core.model.YamlTag
import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.long
import com.davils.kaml.schema.model.JsonSchemaType

private const val HEX_RADIX: Int = 16
private const val OCTAL_RADIX: Int = 8
private const val BINARY_RADIX: Int = 2
private const val PREFIX_LENGTH: Int = 2
private const val INFINITY: String = ".inf"
private const val DECIMAL_RADIX: Int = 10

internal object Instances {
    private val scalarTypes: Map<YamlTag, JsonSchemaType> = mapOf(
        YamlTag.NULL to JsonSchemaType.Null,
        YamlTag.BOOLEAN to JsonSchemaType.Boolean,
        YamlTag.INTEGER to JsonSchemaType.Integer,
        YamlTag.FLOAT to JsonSchemaType.Number,
    )

    private val radixes: Map<String, Int> = mapOf("0x" to HEX_RADIX, "0o" to OCTAL_RADIX, "0b" to BINARY_RADIX)

    fun typeOf(node: YamlNode): JsonSchemaType = when (node) {
        is YamlNode.Sequence -> JsonSchemaType.Array
        is YamlNode.Mapping -> JsonSchemaType.Object
        is YamlNode.Scalar -> scalarTypes[node.tag] ?: JsonSchemaType.String
    }

    fun isType(node: YamlNode, type: JsonSchemaType, maximumNumberLength: Int): Boolean {
        val actual = typeOf(node)
        val isNumber = type == JsonSchemaType.Number && actual == JsonSchemaType.Integer
        val isWholeWanted = type == JsonSchemaType.Integer && actual == JsonSchemaType.Number
        val isWhole = isWholeWanted && isWhole(node, maximumNumberLength)
        return actual == type || isNumber || isWhole
    }

    fun numberOf(node: YamlNode, maximumNumberLength: Int): InstanceNumber? {
        val scalar = node as? YamlNode.Scalar ?: return null
        val isNumber = scalar.tag == YamlTag.INTEGER || scalar.tag == YamlTag.FLOAT
        val number = InstanceNumber.TooLong.takeIf { scalar.value.length > maximumNumberLength } ?: parsed(scalar)
        return number.takeIf { isNumber }
    }

    fun textOf(node: YamlNode?): String? {
        val scalar = node as? YamlNode.Scalar ?: return null
        return scalar.value.takeIf { typeOf(scalar) == JsonSchemaType.String }
    }

    fun keyOf(key: YamlNode): String {
        if (key is YamlNode.Scalar) return key.value
        return key.kind.name
    }

    fun itemsOf(node: YamlNode?): List<YamlNode> {
        if (node is YamlNode.Sequence) return node.items
        return emptyList()
    }

    fun listedOf(node: YamlNode): List<YamlNode> {
        if (node is YamlNode.Sequence) return node.items
        return listOf(node)
    }

    fun membersOf(mapping: YamlNode.Mapping): List<Member> =
        mapping.entries.map { entry -> Member(keyOf(entry.key), entry.value) }

    private fun isWhole(node: YamlNode, maximumNumberLength: Int): Boolean {
        val number = numberOf(node, maximumNumberLength) as? InstanceNumber.Finite ?: return false
        return number.value.isInteger
    }

    private fun parsed(scalar: YamlNode.Scalar): InstanceNumber {
        val exact = integerOf(scalar).takeIf { scalar.tag == YamlTag.INTEGER } ?: floatOf(scalar.value)
        return exact ?: InstanceNumber.NotANumber
    }

    private fun integerOf(scalar: YamlNode.Scalar): InstanceNumber? {
        val long = scalar.long() ?: return radixOf(scalar.value)?.let(InstanceNumber::Finite)
        return InstanceNumber.Finite(Decimal.of(long))
    }

    private fun radixOf(text: String): Decimal? {
        val isNegative = text.startsWith('-')
        val signless = text.trimStart('-', '+')
        val unsigned = signless.filter { character -> character != '_' }
        val prefix = unsigned.take(PREFIX_LENGTH).lowercase()
        val radix = radixes[prefix]
        val digits = unsigned.substring(PREFIX_LENGTH.takeIf { radix != null } ?: 0)
        val decimal = Naturals.decimalOf(digits, radix ?: DECIMAL_RADIX) ?: return null
        return Decimal.of(isNegative = isNegative, digits = decimal, exponent = 0L)
    }

    private fun floatOf(text: String): InstanceNumber? {
        val lowered = text.lowercase()
        val isPositive = lowered == INFINITY || lowered == "+$INFINITY"
        val infinite = InstanceNumber.Infinite(isNegative = false).takeIf { isPositive }
            ?: InstanceNumber.Infinite(isNegative = true).takeIf { lowered == "-$INFINITY" }
        val notANumber = InstanceNumber.NotANumber.takeIf { lowered == ".nan" }
        val decimal = Decimal.parse(text.filter { character -> character != '_' })?.let(InstanceNumber::Finite)
        return decimal ?: infinite ?: notANumber
    }
}
