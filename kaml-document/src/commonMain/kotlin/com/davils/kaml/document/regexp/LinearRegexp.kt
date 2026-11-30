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

package com.davils.kaml.document.regexp

import com.davils.kaml.document.internal.CodePoints
import com.davils.kaml.document.path.regexp.EcmaRegexpParser
import com.davils.kaml.document.path.regexp.Instruction
import com.davils.kaml.document.path.regexp.RegexpCompiler
import com.davils.kaml.document.path.regexp.RegexpMachine
import com.davils.kaml.document.path.regexp.RegexpNode
import com.davils.kaml.document.path.regexp.RegexpParser
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.budget.WorkBudget

/**
 * A compiled pattern that runs in linear time, for the Davils libraries that build on kaml, such as the
 * `pattern` keyword of JSON Schema.
 *
 * A pattern is compiled with [compile] to a nondeterministic automaton that is simulated breadth first, so a run
 * takes at most the number of its instructions, [size], times the number of code points of the subject in steps,
 * whatever the pattern and the subject are; no input can make it backtrack. Every run charges its steps to a
 * [WorkBudget] and stops with `null` when the budget is spent.
 *
 * A compiled pattern is immutable and safe to share between threads: every run allocates its own state.
 *
 * @since 1.1.0
 */
@DavilsInternal
public class LinearRegexp private constructor(private val program: List<Instruction>) {
    /**
     * The number of instructions of the automaton, which bounds the steps a run takes per code point.
     *
     * @since 1.1.0
     */
    public val size: Int = program.size

    /**
     * Returns whether the pattern matches the whole of [subject], as the `match()` function of JSONPath asks.
     *
     * @param subject the text to match; it may come from an attacker.
     * @param budget the budget the steps of the run are charged to.
     * @return whether the pattern matches, or `null` when [budget] ran out before the answer was known.
     * @since 1.1.0
     */
    public fun matches(subject: String, budget: WorkBudget): Boolean? = run(subject, isWhole = true, budget = budget)

    /**
     * Returns whether the pattern matches a part of [subject], as the `pattern` keyword of JSON Schema and the
     * `search()` function of JSONPath ask.
     *
     * @param subject the text to search; it may come from an attacker.
     * @param budget the budget the steps of the run are charged to.
     * @return whether the pattern matches somewhere, or `null` when [budget] ran out before the answer was known.
     * @since 1.1.0
     */
    public fun containsMatchIn(subject: String, budget: WorkBudget): Boolean? =
        run(subject, isWhole = false, budget = budget)

    /**
     * Returns a short description that never shows the pattern.
     *
     * @return the description, such as `LinearRegexp(size=12)`.
     * @since 1.1.0
     */
    override fun toString(): String = "LinearRegexp(size=$size)"

    private fun run(subject: String, isWhole: Boolean, budget: WorkBudget): Boolean? {
        if (!budget.tryCharge(subject.length.toLong())) return null
        return RegexpMachine(program).run(CodePoints.of(subject), isWhole, budget)
    }

    /**
     * Compiles patterns.
     *
     * @since 1.1.0
     */
    public companion object {
        private const val COMPILE_STEPS_PER_INSTRUCTION: Long = 4L
        private const val LIMIT: String = "maximumRegexpSize"

        /**
         * Compiles [pattern] in [syntax], within the given limits.
         *
         * The work is linear in the length of the pattern and in [maximumSize]; nothing is compiled from a pattern
         * longer than [maximumLength].
         *
         * @param pattern the pattern; it may come from an attacker.
         * @param syntax the syntax to read the pattern in.
         * @param maximumLength the most UTF-16 code units the pattern may have.
         * @param maximumSize the most instructions the automaton may have; a counted repetition beyond it makes the
         * pattern [RegexpCompilation.TooLarge].
         * @param maximumDepth the most levels the groups of the pattern may nest.
         * @return the compiled pattern, or why it was not compiled.
         * @since 1.1.0
         */
        public fun compile(
            pattern: String,
            syntax: RegexpSyntax,
            maximumLength: Int,
            maximumSize: Int,
            maximumDepth: Int,
        ): RegexpCompilation {
            if (pattern.length > maximumLength) return RegexpCompilation.TooLarge
            val parsed = when (syntax) {
                RegexpSyntax.IRegexp -> iRegexp(pattern, maximumSize, maximumDepth)
                RegexpSyntax.EcmaScript -> ecmaScript(pattern, maximumSize, maximumDepth)
            }
            return when (parsed) {
                is Parsed.Node -> compiled(parsed.node, maximumSize)
                is Parsed.Refused -> parsed.compilation
            }
        }

        private fun compiled(node: RegexpNode, maximumSize: Int): RegexpCompilation {
            val budget = WorkBudget(maximumSize.toLong() * COMPILE_STEPS_PER_INSTRUCTION + 1L, LIMIT)
            val program = RegexpCompiler(maximumSize, budget).compile(node)
            return program?.let { instructions -> RegexpCompilation.Compiled(LinearRegexp(instructions)) }
                ?: RegexpCompilation.TooLarge
        }

        private fun iRegexp(pattern: String, maximumSize: Int, maximumDepth: Int): Parsed {
            val node = RegexpParser(pattern, maximumDepth = maximumDepth, maximumRepeat = maximumSize).parse()
            return node?.let(Parsed::Node) ?: Parsed.Refused(RegexpCompilation.Invalid)
        }

        private fun ecmaScript(pattern: String, maximumSize: Int, maximumDepth: Int): Parsed {
            val parser = EcmaRegexpParser(pattern, maximumDepth = maximumDepth, maximumRepeat = maximumSize)
            val node = parser.parse()
            if (node != null) return Parsed.Node(node)
            val invalid = RegexpCompilation.Invalid.takeIf { !parser.isValid }
            val refusal = RegexpCompilation.TooLarge.takeIf { parser.isTooLarge } ?: invalid
            return Parsed.Refused(refusal ?: RegexpCompilation.Unsupported)
        }
    }

    private sealed interface Parsed {
        class Node(val node: RegexpNode) : Parsed

        class Refused(val compilation: RegexpCompilation) : Parsed
    }
}
