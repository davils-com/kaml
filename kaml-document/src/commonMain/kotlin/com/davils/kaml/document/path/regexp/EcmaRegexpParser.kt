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

package com.davils.kaml.document.path.regexp

private const val DECIMAL_RADIX: Int = 10

internal class EcmaRegexpParser(pattern: String, private val maximumDepth: Int, private val maximumRepeat: Int) {
    private val cursor = RegexpCursor(pattern)
    private val escapes = EcmaEscapes(cursor)
    private var depth = 0

    private val atoms: Map<Int, () -> RegexpNode> = mapOf(
        '.'.code to { RegexpNode.Chars(EcmaCharSets.ANY_BUT_LINE_TERMINATOR) },
        '\\'.code to { RegexpNode.Chars(escapes.atomEscape()) },
        '['.code to { RegexpNode.Chars(charClass()) },
    )

    private val assertions: Map<Int, RegexpAssertion> = mapOf(
        '^'.code to RegexpAssertion.Start,
        '$'.code to RegexpAssertion.End,
    )

    private val boundaries: Map<Int, RegexpAssertion> = mapOf(
        'b'.code to RegexpAssertion.WordBoundary,
        'B'.code to RegexpAssertion.NotWordBoundary,
    )

    private val forbiddenAtoms: Set<Int> = "*+?{}])|".map(Char::code).toSet()

    val isValid: Boolean get() = cursor.isValid

    val isTooLarge: Boolean get() = cursor.isTooLarge

    private val parsing = DeepRecursiveFunction<Unit, RegexpNode> { alternation() }

    fun parse(): RegexpNode? {
        val node = parsing(Unit)
        cursor.require(cursor.isAtEnd)
        return node.takeIf { cursor.isValid && cursor.isSupported && !cursor.isTooLarge }
    }

    private suspend fun DeepRecursiveScope<Unit, RegexpNode>.alternation(): RegexpNode {
        val branches = arrayListOf(branch())
        while (cursor.isValid && cursor.accept('|')) branches.add(branch())
        return branches.singleOrNull() ?: RegexpNode.Alternation(branches)
    }

    private suspend fun DeepRecursiveScope<Unit, RegexpNode>.branch(): RegexpNode {
        val items = ArrayList<RegexpNode>()
        while (cursor.isValid && !isBranchEnd()) items.add(term())
        return items.singleOrNull() ?: RegexpNode.Sequence(items)
    }

    private fun isBranchEnd(): Boolean = cursor.isAtEnd || cursor.peek() == '|'.code || cursor.peek() == ')'.code

    private suspend fun DeepRecursiveScope<Unit, RegexpNode>.term(): RegexpNode {
        val assertion = assertion() ?: return quantified(atom())
        cursor.require(!isQuantifier())
        return RegexpNode.Assertion(assertion)
    }

    private fun assertion(): RegexpAssertion? {
        val anchor = assertions[cursor.peek()]
        if (anchor != null) {
            cursor.next()
            return anchor
        }
        return boundary()
    }

    private fun boundary(): RegexpAssertion? {
        val boundary = boundaries[cursor.peek(1)]?.takeIf { cursor.peek() == '\\'.code }
        if (boundary != null) {
            cursor.next()
            cursor.next()
        }
        return boundary
    }

    private fun isQuantifier(): Boolean = cursor.peek() in QUANTIFIERS

    private suspend fun DeepRecursiveScope<Unit, RegexpNode>.atom(): RegexpNode {
        val codePoint = cursor.next()
        cursor.require(codePoint !in forbiddenAtoms && EcmaCharSets.isScalarValue(codePoint))
        if (codePoint == '('.code) return group()
        return atoms[codePoint]?.invoke() ?: RegexpNode.Chars(CharSet.Single(codePoint))
    }

    private fun quantified(atom: RegexpNode): RegexpNode {
        val repeat = repeatOf(atom) ?: return atom
        cursor.accept('?')
        return repeat
    }

    private fun repeatOf(atom: RegexpNode): RegexpNode? {
        val simple = simpleRepeats[cursor.peek()]
        if (simple != null) {
            cursor.next()
            return RegexpNode.Repeat(atom, least = simple.first, most = simple.second)
        }
        val isCounted = cursor.accept('{')
        return isCounted.takeIf { it }?.let { ranged(atom) }
    }

    private fun ranged(atom: RegexpNode): RegexpNode {
        val least = number()
        val upper = upperBound(least)
        cursor.expect('}')
        val most = upper ?: least
        cursor.require(most >= least)
        if (most > maximumRepeat) cursor.tooLarge()
        return RegexpNode.Repeat(atom, least = least, most = upper)
    }

    private fun upperBound(least: Int): Int? {
        if (!cursor.accept(',')) return least
        val isOpen = cursor.peek() == '}'.code
        return isOpen.takeIf { !it }?.let { number() }
    }

    private fun number(): Int {
        var value = 0
        var digits = 0
        while (cursor.peek() in '0'.code..'9'.code) {
            value = minOf(a = value * DECIMAL_RADIX + (cursor.next() - '0'.code), b = maximumRepeat + 1)
            digits++
        }
        cursor.require(digits > 0)
        return value
    }

    private suspend fun DeepRecursiveScope<Unit, RegexpNode>.group(): RegexpNode {
        depth++
        if (depth > maximumDepth) refuseDepth()
        val isLookaround = cursor.peek() == '?'.code && groupPrefix()
        val node = callRecursive(Unit)
        cursor.expect(')')
        depth--
        if (isLookaround) cursor.require(!isQuantifier())
        return node
    }

    private fun refuseDepth() {
        cursor.tooLarge()
        cursor.require(false)
    }

    private fun groupPrefix(): Boolean {
        cursor.next()
        if (cursor.accept(':')) return false
        return lookaround()
    }

    private fun lookaround(): Boolean {
        if (cursor.accept('<')) return namedOrLookbehind()
        val isLookahead = cursor.accept('=') || cursor.accept('!')
        cursor.require(isLookahead)
        cursor.unsupported()
        return true
    }

    private fun namedOrLookbehind(): Boolean {
        val isLookbehind = cursor.accept('=') || cursor.accept('!')
        if (isLookbehind) cursor.unsupported()
        if (!isLookbehind) groupName()
        return isLookbehind
    }

    private fun groupName() {
        var length = 0
        while (cursor.isValid && !cursor.isAtEnd && cursor.peek() != '>'.code) {
            val codePoint = cursor.next()
            val isBasic = codePoint in 0 until BASIC_PLANE_END
            val isNamePart = isBasic && (codePoint == '_'.code || Char(codePoint).isLetterOrDigit())
            cursor.require(isNamePart || codePoint == '$'.code)
            length++
        }
        cursor.expect('>')
        cursor.require(length > 0)
    }

    private fun charClass(): CharSet {
        val isNegated = cursor.accept('^')
        val members = ArrayList<CharSet>()
        while (cursor.isValid && !cursor.isAtEnd && cursor.peek() != ']'.code) members.add(classRange())
        cursor.expect(']')
        return CharSet.Union(members, isNegated)
    }

    private fun classRange(): CharSet {
        val first = classAtom()
        val isRange = cursor.peek() == '-'.code && cursor.peek(1) != ']'.code && cursor.peek(1) != -1
        if (!isRange) return first
        cursor.next()
        val last = classAtom()
        val low = first as? CharSet.Single
        val high = last as? CharSet.Single
        val isOrdered = low != null && high != null && low.codePoint <= high.codePoint
        cursor.require(isOrdered)
        return CharSet.Range(first = low?.codePoint ?: 0, last = high?.codePoint ?: 0)
    }

    private fun classAtom(): CharSet {
        val codePoint = cursor.next()
        if (codePoint == '\\'.code) return escapes.classEscape()
        cursor.require(EcmaCharSets.isScalarValue(codePoint))
        return CharSet.Single(codePoint)
    }

    private companion object {
        const val BASIC_PLANE_END: Int = 0x10000
        val QUANTIFIERS: Set<Int> = "*+?{".map(Char::code).toSet()
        val simpleRepeats: Map<Int, Pair<Int, Int?>> = mapOf(
            '*'.code to (0 to null),
            '+'.code to (1 to null),
            '?'.code to (0 to 1),
        )
    }
}
