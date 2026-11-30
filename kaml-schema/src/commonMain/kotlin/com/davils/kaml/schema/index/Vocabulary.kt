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

package com.davils.kaml.schema.index

internal enum class Vocabulary(val names: List<String>) {
    Core(listOf("core")),
    Applicator(listOf("applicator")),
    Unevaluated(listOf("unevaluated")),
    Validation(listOf("validation")),
    MetaData(listOf("meta-data")),
    FormatAnnotation(listOf("format-annotation", "format")),
    FormatAssertion(listOf("format-assertion")),
    Content(listOf("content")),
    ;

    companion object {
        private const val PREFIX_2019: String = "https://json-schema.org/draft/2019-09/vocab/"
        private const val PREFIX_2020: String = "https://json-schema.org/draft/2020-12/vocab/"

        val standard: Set<Vocabulary> = entries.toSet() - FormatAssertion

        fun named(uri: String): Vocabulary? {
            val name = uri.removePrefix(PREFIX_2020).takeIf { uri.startsWith(PREFIX_2020) }
                ?: uri.removePrefix(PREFIX_2019).takeIf { uri.startsWith(PREFIX_2019) }
            return name?.let { found -> entries.firstOrNull { vocabulary -> found in vocabulary.names } }
        }
    }
}
