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

private const val TAB: Int = 0x0009
private const val LINE_FEED: Int = 0x000A
private const val LINE_TABULATION: Int = 0x000B
private const val FORM_FEED: Int = 0x000C
private const val CARRIAGE_RETURN: Int = 0x000D
private const val SPACE: Int = 0x0020
private const val NO_BREAK_SPACE: Int = 0x00A0
private const val OGHAM_SPACE: Int = 0x1680
private const val EN_QUAD: Int = 0x2000
private const val HAIR_SPACE: Int = 0x200A
private const val LINE_SEPARATOR: Int = 0x2028
private const val PARAGRAPH_SEPARATOR: Int = 0x2029
private const val NARROW_NO_BREAK_SPACE: Int = 0x202F
private const val MEDIUM_MATHEMATICAL_SPACE: Int = 0x205F
private const val IDEOGRAPHIC_SPACE: Int = 0x3000
private const val BYTE_ORDER_MARK: Int = 0xFEFF
private const val LAST_ASCII: Int = 0x7F
private const val CASED_LETTER: String = "LC"
private const val FIRST_SURROGATE: Int = 0xD800
private const val LAST_SURROGATE: Int = 0xDFFF

internal object EcmaCharSets {
    val DIGIT: CharSet = CharSet.Range(first = '0'.code, last = '9'.code)

    val WORD: CharSet = CharSet.Union(
        listOf(
            CharSet.Range(first = 'a'.code, last = 'z'.code),
            CharSet.Range(first = 'A'.code, last = 'Z'.code),
            DIGIT,
            CharSet.Single('_'.code),
        ),
        isNegated = false,
    )

    val SPACE_SET: CharSet = CharSet.Union(
        listOf(
            CharSet.Range(first = TAB, last = CARRIAGE_RETURN),
            CharSet.Single(SPACE),
            CharSet.Single(NO_BREAK_SPACE),
            CharSet.Single(OGHAM_SPACE),
            CharSet.Range(first = EN_QUAD, last = HAIR_SPACE),
            CharSet.Range(first = LINE_SEPARATOR, last = PARAGRAPH_SEPARATOR),
            CharSet.Single(NARROW_NO_BREAK_SPACE),
            CharSet.Single(MEDIUM_MATHEMATICAL_SPACE),
            CharSet.Single(IDEOGRAPHIC_SPACE),
            CharSet.Single(BYTE_ORDER_MARK),
        ),
        isNegated = false,
    )

    val ANY_BUT_LINE_TERMINATOR: CharSet = CharSet.Union(
        listOf(
            CharSet.Single(LINE_FEED),
            CharSet.Single(CARRIAGE_RETURN),
            CharSet.Range(first = LINE_SEPARATOR, last = PARAGRAPH_SEPARATOR),
        ),
        isNegated = true,
    )

    val NOTHING: CharSet = CharSet.Union(emptyList(), isNegated = false)

    val EVERYTHING: CharSet = CharSet.Union(emptyList(), isNegated = true)

    val controls: Map<Int, Int> = mapOf(
        'f'.code to FORM_FEED,
        'n'.code to LINE_FEED,
        'r'.code to CARRIAGE_RETURN,
        't'.code to TAB,
        'v'.code to LINE_TABULATION,
    )

    val classes: Map<Int, CharSet> = mapOf(
        'd'.code to DIGIT,
        'D'.code to CharSet.Union(listOf(DIGIT), isNegated = true),
        'w'.code to WORD,
        'W'.code to CharSet.Union(listOf(WORD), isNegated = true),
        's'.code to SPACE_SET,
        'S'.code to CharSet.Union(listOf(SPACE_SET), isNegated = true),
    )

    val syntaxCharacters: Set<Int> = "^$\\.*+?()[]{}|/".map(Char::code).toSet()

    private val categoryNames: Map<String, String> = mapOf(
        "Letter" to "L", "Cased_Letter" to CASED_LETTER, "Uppercase_Letter" to "Lu", "Lowercase_Letter" to "Ll",
        "Titlecase_Letter" to "Lt", "Modifier_Letter" to "Lm", "Other_Letter" to "Lo", "Mark" to "M",
        "Combining_Mark" to "M", "Nonspacing_Mark" to "Mn", "Spacing_Mark" to "Mc", "Enclosing_Mark" to "Me",
        "Number" to "N", "Decimal_Number" to "Nd", "digit" to "Nd", "Letter_Number" to "Nl", "Other_Number" to "No",
        "Punctuation" to "P", "punct" to "P", "Connector_Punctuation" to "Pc", "Dash_Punctuation" to "Pd",
        "Open_Punctuation" to "Ps", "Close_Punctuation" to "Pe", "Initial_Punctuation" to "Pi",
        "Final_Punctuation" to "Pf", "Other_Punctuation" to "Po", "Symbol" to "S", "Math_Symbol" to "Sm",
        "Currency_Symbol" to "Sc", "Modifier_Symbol" to "Sk", "Other_Symbol" to "So", "Separator" to "Z",
        "Space_Separator" to "Zs", "Line_Separator" to "Zl", "Paragraph_Separator" to "Zp", "Other" to "C",
        "Control" to "Cc", "cntrl" to "Cc", "Format" to "Cf", "Surrogate" to "Cs", "Private_Use" to "Co",
        "Unassigned" to "Cn",
    )

    private val shortCategories: Set<String> = categoryNames.values.toSet()

    private val binaryProperties: Map<String, CharSet> = mapOf(
        "Any" to EVERYTHING,
        "ASCII" to CharSet.Range(first = 0, last = LAST_ASCII),
    )

    private val categoryKeys: Set<String> = setOf("General_Category", "gc")

    fun property(name: String): CharSet? {
        val separator = name.indexOf('=')
        if (separator < 0) return lone(name)
        val key = name.substring(startIndex = 0, endIndex = separator)
        val value = name.substring(separator + 1)
        return category(value).takeIf { key in categoryKeys }
    }

    fun isPropertyName(name: String): Boolean {
        val isNamed = name.isNotEmpty() && name.all { character -> character.isLetterOrDigit() || character in "_=" }
        return isNamed && name.count { character -> character == '=' } <= 1
    }

    private fun lone(name: String): CharSet? = binaryProperties[name] ?: category(name)

    private fun category(name: String): CharSet? {
        val short = categoryNames[name] ?: name.takeIf { it in shortCategories }
        return short?.let(::categorySet)
    }

    private fun categorySet(short: String): CharSet {
        if (short == CASED_LETTER) return casedLetter()
        return CharSet.Category(categoryTest(short), isNegated = false)
    }

    private fun casedLetter(): CharSet = CharSet.Union(
        listOf("Lu", "Ll", "Lt").map { category -> CharSet.Category(categoryTest(category), isNegated = false) },
        isNegated = false,
    )

    fun isScalarValue(codePoint: Int): Boolean = codePoint !in FIRST_SURROGATE..LAST_SURROGATE
}
