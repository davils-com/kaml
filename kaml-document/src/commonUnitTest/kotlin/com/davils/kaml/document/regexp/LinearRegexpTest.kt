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

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.budget.WorkBudget
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.longs.shouldBeLessThanOrEqual
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.property.Arb
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.list
import io.kotest.property.checkAll

private const val PLENTY: Long = 1_000_000_000L
private const val STEPS: String = "maximumRegexpSteps"
private const val LENGTH: Int = 1_000
private const val SIZE: Int = 1_000
private const val DEPTH: Int = 16
private const val TINY: Long = 3L
private const val LONG_SUBJECT: Int = 10_000
private const val PATTERN_PIECES: Int = 12
private const val SUBJECT_REPEATS: Int = 3
private const val ANY_LETTERS: String = "^[a-z]+$"
private const val WORD_BOUNDARY: String = """\bcat\b"""

private val valid: List<String> = listOf(
    "", "a", "^a$", "^$", "a|b", "(a)", "(?:a)", "(?<name>a)", "a*?", "a+?", "a??", "a{2}?", "a{2,}", "a{2,3}?",
    """\d\D\w\W\s\S""", """\bx\B""", """[\d-]""", """[\w\s]""", "[]", "[^]", "[a-z]", "[-a]", "[a-]",
    """[\b]""", """[\-]""", """\f\n\r\t\v\0""", """\cJ""", """\x41""", """\u0041""", """\u{1F600}""",
    """\uD83D\uDE00""", """\uD83Dx\uDE00""", """\uD83D\u0041""", """\/""", """\^\$\.\*""", """\p{L}""",
    """\p{Letter}""", """\P{Lu}""", """\p{gc=Nd}""", """\p{General_Category=Lowercase_Letter}""", """\p{digit}""",
    """\p{Any}""", """\p{ASCII}""", """\p{LC}""", ".", "😀", "[😀-😂]", """\0a""", """\0/""", """\cj""",
    $$"(?<$a>x)", "(?<a1>x)", """\uD83D\uE000""",
)

private val invalid: List<String> = listOf(
    "(", ")", "a)", "*", "+a", "?", "a**", "{", "}", "]", "a{", "a{2", "a{3,2}", "[", "[a", "[z-a]", """[\d-z]""",
    """\""", """\a""", """\c1""", """\x4""", """\u12""", """\u{}""", """\u{110000}""", """\00""", """\p{""",
    """\p{L""", """\p{}""", "(?", "(?x)", "^*", """\b+""", "(?<>a)", "(?<a-b>a)", """\k""", "(?=a)*", "a\uD800",
    "[\uDC00]", """\p{é}""", """\c[""", """\c{""", "[a-", """[a-\d]""", "(?<a", "(?<😀>a)", """\u{1F600""",
    """\u{G}""", """\uD83D\uDE0G""", """\p{a=b=c}""",
)

private val unsupported: List<String> = listOf(
    """(a)\1""",
    "(?=a)",
    "(?!a)",
    "(?<=a)",
    "(?<!a)",
    """(?<n>a)\k<n>""",
    """\p{Script=Greek}""",
    """\p{Alphabetic}""", """(a)\12""", """\p{Foo=Bar}""",
)

private val searches: List<Search> = listOf(
    Search(pattern = "^a", subject = "ab", isFound = true),
    Search(pattern = "^a", subject = "ba", isFound = false),
    Search(pattern = "a$", subject = "ba", isFound = true),
    Search(pattern = "a$", subject = "ab", isFound = false),
    Search(pattern = "^abc$", subject = "abc\n", isFound = false),
    Search(pattern = "^$", subject = "", isFound = true),
    Search(pattern = ANY_LETTERS, subject = "kaml", isFound = true),
    Search(pattern = ANY_LETTERS, subject = "ka ml", isFound = false),
    Search(pattern = """\d+""", subject = "a12", isFound = true),
    Search(pattern = """^\d+$""", subject = "١٢", isFound = false),
    Search(pattern = """^\w+$""", subject = "abc_09", isFound = true),
    Search(pattern = """^\w$""", subject = "é", isFound = false),
    Search(pattern = """^\s$""", subject = "\u00A0", isFound = true),
    Search(pattern = """^\s$""", subject = "\u2003", isFound = true),
    Search(pattern = """^\S$""", subject = " ", isFound = false),
    Search(pattern = WORD_BOUNDARY, subject = "a cat sat", isFound = true),
    Search(pattern = WORD_BOUNDARY, subject = "concatenate", isFound = false),
    Search(pattern = """\Bcat""", subject = "concatenate", isFound = true),
    Search(pattern = "^.$", subject = "\u2028", isFound = false),
    Search(pattern = "^[^]$", subject = "\n", isFound = true),
    Search(pattern = "^[]$", subject = "a", isFound = false),
    Search(pattern = """^\p{Letter}+$""", subject = "Ωmega", isFound = true),
    Search(pattern = """^\p{digit}+$""", subject = "٣", isFound = true),
    Search(pattern = """^\P{L}$""", subject = "a", isFound = false),
    Search(pattern = """^\p{LC}$""", subject = "a", isFound = true),
    Search(pattern = """^\p{ASCII}+$""", subject = "plain", isFound = true),
    Search(pattern = """^\p{ASCII}$""", subject = "é", isFound = false),
    Search(pattern = """^\x41\u0042\u{43}$""", subject = "ABC", isFound = true),
    Search(pattern = """^\uD83D\uDE00$""", subject = "😀", isFound = true),
    Search(pattern = """^\cJ$""", subject = "\n", isFound = true),
    Search(pattern = """^[\b]$""", subject = "\b", isFound = true),
    Search(pattern = "^a{2,}?$", subject = "aaa", isFound = true),
    Search(pattern = "^(?:ab)+$", subject = "abab", isFound = true),
    Search(pattern = "^(?<pair>ab)$", subject = "ab", isFound = true),
    Search(pattern = "^(a|b)*c$", subject = "ababc", isFound = true),
)

private fun compile(pattern: String, syntax: RegexpSyntax = RegexpSyntax.EcmaScript): RegexpCompilation =
    LinearRegexp.compile(
        pattern = pattern,
        syntax = syntax,
        maximumLength = LENGTH,
        maximumSize = SIZE,
        maximumDepth = DEPTH,
    )

private fun regexpOf(pattern: String, syntax: RegexpSyntax = RegexpSyntax.EcmaScript): LinearRegexp =
    (compile(pattern, syntax) as RegexpCompilation.Compiled).regexp

private fun plenty(): WorkBudget = WorkBudget(PLENTY, STEPS)

class LinearRegexpTest : FunSpec({
    context("the ECMA-262 syntax") {
        test("compiles every regular pattern") {
            valid.filter { pattern -> compile(pattern) !is RegexpCompilation.Compiled }.shouldBeEmpty()
        }

        test("refuses every pattern that is not valid") {
            invalid.filter { pattern -> compile(pattern) != RegexpCompilation.Invalid }.shouldBeEmpty()
        }

        test("reports valid patterns that no linear engine can run as unsupported") {
            unsupported.filter { pattern -> compile(pattern) != RegexpCompilation.Unsupported }.shouldBeEmpty()
        }

        test("searches as ECMA-262 does") {
            val wrong = searches.filter { (val pattern, val subject, val isFound) ->
                regexpOf(pattern).containsMatchIn(subject, plenty()) != isFound
            }
            wrong.shouldBeEmpty()
        }

        test("matches the whole text") {
            regexpOf("a|ab").matches("ab", plenty()) shouldBe true
            regexpOf("b").matches("ab", plenty()) shouldBe false
        }
    }

    context("the I-Regexp syntax") {
        test("reads anchors as plain characters") {
            regexpOf("^a$", RegexpSyntax.IRegexp).matches("^a$", plenty()) shouldBe true
        }

        test("refuses shorthand classes") {
            compile("\\d", RegexpSyntax.IRegexp) shouldBe RegexpCompilation.Invalid
        }
    }

    context("limits") {
        test("refuse a pattern longer than its limit") {
            val compilation = LinearRegexp.compile(
                pattern = "abc",
                syntax = RegexpSyntax.EcmaScript,
                maximumLength = 2,
                maximumSize = SIZE,
                maximumDepth = DEPTH,
            )

            compilation shouldBe RegexpCompilation.TooLarge
        }

        test("refuse a pattern at its length") {
            val compilation = LinearRegexp.compile(
                pattern = "ab",
                syntax = RegexpSyntax.EcmaScript,
                maximumLength = 2,
                maximumSize = SIZE,
                maximumDepth = DEPTH,
            )

            compilation.shouldBeInstanceOf<RegexpCompilation.Compiled>()
        }

        test("refuse groups deeper than their limit") {
            compile("(".repeat(DEPTH + 1) + ")".repeat(DEPTH + 1)) shouldBe RegexpCompilation.TooLarge
            compile("(".repeat(DEPTH) + ")".repeat(DEPTH)).shouldBeInstanceOf<RegexpCompilation.Compiled>()
        }

        test("refuse repetitions that compile beyond the size") {
            compile("a{${SIZE + 1}}") shouldBe RegexpCompilation.TooLarge
            compile("(a{100}){100}") shouldBe RegexpCompilation.TooLarge
            compile("(a{100}){100}", RegexpSyntax.IRegexp) shouldBe RegexpCompilation.TooLarge
            compile("(", RegexpSyntax.IRegexp) shouldBe RegexpCompilation.Invalid
        }

        test("stop a run when the budget is spent") {
            val regexp = regexpOf("(a|b)*c")

            regexp.containsMatchIn("ab".repeat(LONG_SUBJECT), WorkBudget(TINY, STEPS)).shouldBeNull()
        }

        test("charge no more than the size times the length of the subject") {
            val regexp = regexpOf("(a*)*b")
            val budget = plenty()
            val subject = "a".repeat(LONG_SUBJECT)

            regexp.containsMatchIn(subject, budget) shouldBe false
            budget.spent shouldBeLessThanOrEqual (regexp.size.toLong() + 2L) * (subject.length + 1L) * subject.length
        }
    }

    context("adversarial input") {
        test("never throws for any pattern and any subject") {
            val pieces = listOf(
                "a", "b", "(", ")", "(?:", "(?=", "[", "]", "^", "$", """\""", """\b""", """\d""", """\p{L}""", "*",
                "+", "?", "{2}", "{1,", "}", "|", "-", ".", "😀", """\u""", """\x4""", """\k<a>""", """\1""",
            )
            checkAll(Arb.list(Arb.element(pieces), 0..PATTERN_PIECES)) { parts ->
                val compilation = compile(parts.joinToString(""))
                val reversed = parts.asReversed().joinToString("")
                val subject = reversed.repeat(SUBJECT_REPEATS)
                val regexp = (compilation as? RegexpCompilation.Compiled)?.regexp
                regexp?.containsMatchIn(subject, plenty())
            }
        }
    }

    context("text") {
        test("never shows the pattern") {
            regexpOf("secret").toString() shouldBe "LinearRegexp(size=7)"
            compile("secret").toString() shouldBe "Compiled(size=7)"
            RegexpCompilation.Invalid.toString() shouldBe "Invalid"
            RegexpCompilation.Unsupported.toString() shouldBe "Unsupported"
            RegexpCompilation.TooLarge.toString() shouldBe "TooLarge"
        }
    }
})
