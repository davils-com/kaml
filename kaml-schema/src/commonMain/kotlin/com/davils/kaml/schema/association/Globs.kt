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

package com.davils.kaml.schema.association

internal class Globs private constructor(private val tokens: List<Token>) {
    fun matches(path: String): Boolean {
        var states = closure(setOf(0))
        var index = 0
        while (states.isNotEmpty() && index < path.length) {
            states = closure(step(states, path[index]))
            index++
        }
        return tokens.size in states
    }

    private fun closure(states: Set<Int>): Set<Int> {
        val result = LinkedHashSet<Int>()
        val pending = ArrayDeque(states)
        while (pending.isNotEmpty()) {
            val state = pending.removeLast()
            if (result.add(state)) pending.addAll(skips(state))
        }
        return result
    }

    private fun skips(state: Int): List<Int> = when (tokens.getOrNull(state)) {
        Token.Star, Token.AnyRun -> listOf(state + 1)
        Token.DirectoryEnter -> listOf(state + 1, state + 2)
        Token.DirectoryInside, Token.AnyCharacter, is Token.Literal, null -> emptyList()
    }

    private fun step(states: Set<Int>, character: Char): Set<Int> {
        val next = states.flatMap { state -> targets(state, character) }
        return next.toSet()
    }

    private fun targets(state: Int, character: Char): List<Int> = when (val token = tokens.getOrNull(state)) {
        is Token.Literal -> listOf(state + 1).filter { token.character == character }
        Token.AnyCharacter -> listOf(state + 1).filter { character != '/' }
        Token.Star -> listOf(state).filter { character != '/' }
        Token.AnyRun -> listOf(state)
        Token.DirectoryInside -> listOf(state) + listOf(state + 1).filter { character == '/' }
        Token.DirectoryEnter, null -> emptyList()
    }

    private sealed interface Token {
        class Literal(val character: Char) : Token

        object AnyCharacter : Token

        object Star : Token

        object AnyRun : Token

        object DirectoryEnter : Token

        object DirectoryInside : Token
    }

    companion object {
        private const val DIRECTORY_LENGTH: Int = 3
        private const val RUN_LENGTH: Int = 2
        private val singles: Map<Char, List<Token>> = mapOf(
            '*' to listOf(Token.Star),
            '?' to listOf(Token.AnyCharacter),
        )

        fun of(glob: String): Globs {
            val tokens = ArrayList<Token>()
            var index = 0
            while (index < glob.length) {
                val isDirectory = glob.startsWith("**/", index)
                val isRun = !isDirectory && glob.startsWith("**", index)
                val wildcards = listOf(Token.DirectoryEnter, Token.DirectoryInside).takeIf { isDirectory }
                    ?: listOf(Token.AnyRun).takeIf { isRun }
                    ?: single(glob[index])
                tokens.addAll(wildcards)
                index += DIRECTORY_LENGTH.takeIf { isDirectory } ?: RUN_LENGTH.takeIf { isRun } ?: 1
            }
            return Globs(tokens)
        }

        private fun single(character: Char): List<Token> = singles[character] ?: listOf(Token.Literal(character))
    }
}
