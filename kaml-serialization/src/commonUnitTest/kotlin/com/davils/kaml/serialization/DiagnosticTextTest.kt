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

package com.davils.kaml.serialization

import com.davils.kaml.core.Yaml
import com.davils.kaml.core.YamlParseResult
import com.davils.kaml.core.diagnostic.YamlDiagnosticCode
import com.davils.kore.core.Limits
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.string.shouldStartWith
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer

private const val VALUE_START: Int = 9
private val POSITION: Regex = Regex("\\d+:\\d+")

private fun beyondLineMap(): String {
    val characters = CharArray(Limits.MAX_LINE_MAP_LENGTH + 1) { 'a' }
    characters[0] = '#'
    return characters.concatToString()
}

class DiagnosticTextTest : FunSpec({
    context("a text longer than a line map indexes") {
        test("is refused with a decoding exception that names its diagnostic") {
            val failure = shouldThrow<YamlDecodingException> {
                YamlFormat.Default.decodeFromString(Int.serializer(), beyondLineMap())
            }
            failure.diagnostics.map { it.code } shouldContainExactly listOf(YamlDiagnosticCode.InputTooLong)
            failure.message.orEmpty() shouldNotContain POSITION
        }
    }

    context("the position of a problem") {
        test("is shown for a text") {
            val failure = shouldThrow<YamlDecodingException> {
                YamlFormat.Default.decodeFromString(MapSerializer(String.serializer(), Int.serializer()), "a: 1\nb: x")
            }

            failure.message.orEmpty().lines()[1] shouldStartWith "2:4 "
        }

        test("is left out for a node, whose text is unknown") {
            val parsed = Yaml.Default.parse("\n\nvalue: x").shouldBeInstanceOf<YamlParseResult.Parsed>()
            val document = parsed.stream.single.shouldNotBeNull()
            val failure = shouldThrow<YamlDecodingException> {
                YamlFormat.Default.decodeFromNode(MapSerializer(String.serializer(), Int.serializer()), document.root)
            }

            failure.message.orEmpty() shouldNotContain POSITION
            failure.diagnostics.map { it.range.start } shouldContainExactly listOf(VALUE_START)
        }
    }
})
