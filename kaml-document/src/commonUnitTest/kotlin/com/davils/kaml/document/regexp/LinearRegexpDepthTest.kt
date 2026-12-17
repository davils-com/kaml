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

@file:OptIn(DavilsInternal::class)

package com.davils.kaml.document.regexp

import com.davils.kaml.core.limit.YamlLimits
import com.davils.kaml.document.fixture.onWorker
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.budget.WorkBudget
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

private const val LEVELS: Int = YamlLimits.HARD_DEPTH
private const val SIZE: Int = 4 * LEVELS
private const val STEPS: Long = 100L * LEVELS * LEVELS

private fun nestedGroups(): String = "(a".repeat(LEVELS) + ")".repeat(LEVELS)

private fun matchesOnce(syntax: RegexpSyntax): Boolean? {
    val compilation = LinearRegexp.compile(
        pattern = nestedGroups(),
        syntax = syntax,
        maximumLength = nestedGroups().length,
        maximumSize = SIZE,
        maximumDepth = LEVELS,
    )
    val regexp = (compilation as? RegexpCompilation.Compiled)?.regexp
    return regexp?.matches("a".repeat(LEVELS), WorkBudget(STEPS, "steps"))
}

class LinearRegexpDepthTest : FunSpec({
    context("a pattern whose groups nest a thousand levels, compiled on a worker thread") {
        test("matches in the syntax of ECMAScript") {
            onWorker { matchesOnce(RegexpSyntax.EcmaScript) } shouldBe true
        }

        test("matches in the syntax of I-Regexp") {
            onWorker { matchesOnce(RegexpSyntax.IRegexp) } shouldBe true
        }
    }
})
