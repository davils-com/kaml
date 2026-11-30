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

package com.davils.kaml.schema.report

import com.davils.kaml.core.YamlParseResult
import com.davils.kaml.core.syntax.YamlSyntaxTree
import com.davils.kaml.core.syntax.ast.YamlValueSyntax
import com.davils.kaml.document.pointer.JsonPointer
import com.davils.kaml.document.pointer.nearest
import com.davils.kaml.schema.JsonSchema
import com.davils.kaml.schema.JsonSchemaDiagnostic
import com.davils.kaml.schema.JsonSchemaError
import com.davils.kaml.schema.JsonSchemaErrorCode
import com.davils.kore.core.text.TextRange

internal class SyntaxDiagnostics(private val schema: JsonSchema) {
    fun of(tree: YamlSyntaxTree, document: Int): List<JsonSchemaDiagnostic> {
        val composed = tree.compose() as? YamlParseResult.Parsed
        val documents = composed?.run { stream.documents }.orEmpty()
        val root = documents.getOrNull(document)?.root ?: return listOf(unreadable())
        return schema.validate(root).errors.map { error ->
            val syntax = tree.nearest(error.instanceLocation, document)
            JsonSchemaDiagnostic(range = rangeOf(syntax), error = error)
        }
    }

    private fun rangeOf(syntax: YamlValueSyntax?): TextRange {
        if (syntax == null) return TextRange.of(start = 0, length = 0)
        return syntax.node.range
    }

    private fun unreadable(): JsonSchemaDiagnostic {
        val error = JsonSchemaError(
            code = JsonSchemaErrorCode.UnreadableDocument,
            instanceLocation = JsonPointer.ROOT,
            keywordLocation = JsonPointer.ROOT,
            absoluteKeywordLocation = "",
            message = "The document does not exist or has an error, so it was not validated",
        )
        return JsonSchemaDiagnostic(range = TextRange.of(start = 0, length = 0), error = error)
    }
}
