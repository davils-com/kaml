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

package com.davils.kaml.schema.format

private const val IPV4_PARTS: Int = 4
private const val BYTE_MAX: Int = 255
private const val GROUP_DIGITS: Int = 4
private const val IPV6_GROUPS: Int = 8
private const val IPV4_GROUPS: Int = 2
private const val MAX_IPV4_DIGITS: Int = 3
private const val ASCII_END: Int = 0x80
private const val COMPRESSION: String = "::"

internal object IpAddresses {
    fun isIpv4(text: String): Boolean {
        val parts = text.split('.')
        return parts.size == IPV4_PARTS && parts.all(::isOctet)
    }

    fun isIpv6(text: String): Boolean {
        val lastColon = text.lastIndexOf(':')
        val isAscii = text.all { character -> character.code < ASCII_END }
        if (!isAscii || lastColon < 0) return false
        val tail = text.substring(lastColon + 1)
        val hasIpv4 = '.' in tail
        val head = text.substring(startIndex = 0, endIndex = lastColon + 1)
        val embedded = (head.takeIf { it.endsWith(COMPRESSION) } ?: head.dropLast(1)).takeIf { hasIpv4 }
        val reserved = IPV4_GROUPS.takeIf { hasIpv4 } ?: 0
        val isTailValid = !hasIpv4 || isIpv4(tail)
        return isTailValid && isGroups(embedded ?: text, reserved)
    }

    private fun isGroups(text: String, reserved: Int): Boolean {
        val halves = text.split(COMPRESSION)
        val groups = halves.map { half ->
            val parts = half.takeIf { it.isNotEmpty() }?.split(':')
            parts.orEmpty()
        }
        val isShaped = halves.size <= 2 && groups.flatten().all(::isGroup)
        val total = groups.sumOf { list -> list.size } + reserved
        val isCompressed = halves.size == 2
        val isShortened = isCompressed && total < IPV6_GROUPS
        val isComplete = !isCompressed && total == IPV6_GROUPS
        val isCount = isShortened || isComplete
        return isShaped && isCount
    }

    private fun isGroup(group: String): Boolean = group.length in 1..GROUP_DIGITS && group.all(::isHexDigit)

    private fun isHexDigit(character: Char): Boolean =
        character in '0'..'9' || character in 'a'..'f' || character in 'A'..'F'

    private fun isOctet(part: String): Boolean {
        val isDigits = part.length in 1..MAX_IPV4_DIGITS && part.all { character -> character in '0'..'9' }
        val isCanonical = part == "0" || !part.startsWith('0')
        return isDigits && isCanonical && part.toInt() <= BYTE_MAX
    }
}
