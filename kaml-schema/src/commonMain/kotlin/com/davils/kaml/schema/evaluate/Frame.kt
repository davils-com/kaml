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

package com.davils.kaml.schema.evaluate

import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.get
import com.davils.kaml.document.pointer.JsonPointer
import com.davils.kaml.schema.JsonSchemaError
import com.davils.kaml.schema.JsonSchemaErrorCode
import com.davils.kaml.schema.index.SchemaScope

internal class Frame(val visit: Visit, val schema: YamlNode.Mapping, val scope: SchemaScope) {
    val instance: YamlNode get() = visit.instance

    fun keyword(name: String): YamlNode? = schema[name]

    fun has(name: String): Boolean = schema[name] != null

    fun failure(code: JsonSchemaErrorCode, message: String, keyword: String = code.keyword): Outcome =
        Outcome(errors = listOf(error(code, message, keyword)))

    fun undecided(code: JsonSchemaErrorCode, message: String, keyword: String = code.keyword): Outcome =
        Outcome(undecided = listOf(error(code, message, keyword)))

    private fun error(code: JsonSchemaErrorCode, message: String, keyword: String): JsonSchemaError {
        val resourceDepth = scope.resource.pointer.tokens.size
        val relative = visit.address.pointer.tokens
            .drop(resourceDepth)
        return JsonSchemaError(
            code = code,
            instanceLocation = visit.instanceLocation,
            keywordLocation = visit.keywordLocation.child(keyword),
            absoluteKeywordLocation = scope.baseUri + "#" + JsonPointer.of(relative + keyword).text,
            message = message,
        )
    }
}
