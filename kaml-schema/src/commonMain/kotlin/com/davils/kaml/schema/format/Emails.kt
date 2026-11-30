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

private const val IPV6_TAG: String = "IPv6:"
private const val ATOM_SPECIALS: String = "!#$%&'*+/=?^_`{|}~-"
private const val PRINTABLE_FIRST: Char = ' '
private const val PRINTABLE_LAST: Char = '~'

internal object Emails {
    fun isValid(text: String): Boolean {
        val at = text.lastIndexOf('@')
        val local = text.substring(startIndex = 0, endIndex = at.coerceAtLeast(0))
        val domain = text.substring(at + 1)
        return at > 0 && (isDotAtom(local) || isQuoted(local)) && isDomain(domain)
    }

    private fun isDotAtom(local: String): Boolean {
        val atoms = local.split('.')
        return atoms.all { atom -> atom.isNotEmpty() && atom.all(::isAtomCharacter) }
    }

    private fun isAtomCharacter(character: Char): Boolean {
        val isAlphanumeric = character in 'a'..'z' || character in 'A'..'Z' || character in '0'..'9'
        return isAlphanumeric || character in ATOM_SPECIALS
    }

    private fun isQuoted(local: String): Boolean {
        val isWrapped = local.length >= 2 && local.startsWith('"') && local.endsWith('"')
        val inner = local.substring(1).dropLast(1)
        var index = 0
        var isValid = isWrapped
        while (isValid && index < inner.length) {
            val character = inner[index]
            val isEscape = character == '\\'
            val escaped = inner.getOrNull(index + 1)
            val isEscapeValid = isEscape && escaped != null && escaped in PRINTABLE_FIRST..PRINTABLE_LAST
            val isPlainValid = !isEscape && character != '"' && character in PRINTABLE_FIRST..PRINTABLE_LAST
            isValid = isEscapeValid || isPlainValid
            index += 2.takeIf { isEscape } ?: 1
        }
        return isValid
    }

    private fun isDomain(domain: String): Boolean {
        val isLiteral = domain.startsWith('[') && domain.endsWith(']')
        if (!isLiteral) return Hostnames.isValid(domain)
        return isLiteral(domain.substring(startIndex = 1, endIndex = domain.length - 1))
    }

    private fun isLiteral(literal: String): Boolean {
        val isIpv6 = literal.startsWith(IPV6_TAG, ignoreCase = true)
        val ipv6 = literal.substring(IPV6_TAG.length.coerceAtMost(literal.length)).takeIf { isIpv6 }
        return ipv6?.let(IpAddresses::isIpv6) ?: IpAddresses.isIpv4(literal)
    }
}
