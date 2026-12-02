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

private const val MARKER: String = "yaml-language-server"
private const val KEY: String = $$"$schema="

internal object Modelines {
    fun schemaOf(text: String, maximumLines: Int, maximumLength: Int): String? {
        val head = text.take(maximumLength)
        val lines = head.lineSequence().take(maximumLines)
        val comments = lines.takeWhile { line -> line.isBlank() || line.trimStart().startsWith('#') }
        return comments.firstNotNullOfOrNull(::uriOf)
    }

    private fun uriOf(line: String): String? {
        val comment = line.trim().removePrefix("#")
        val marked = after(text = comment.trimStart(), prefix = MARKER) ?: return null
        val colon = after(text = marked.trimStart(), prefix = ":")
        val value = colon?.let { rest -> after(text = rest.trimStart(), prefix = KEY) }
        val uri = value?.takeWhile { character -> !character.isWhitespace() }
        return uri?.takeIf { it.isNotEmpty() }
    }

    private fun after(text: String, prefix: String): String? {
        if (!text.startsWith(prefix)) return null
        return text.removePrefix(prefix)
    }
}
