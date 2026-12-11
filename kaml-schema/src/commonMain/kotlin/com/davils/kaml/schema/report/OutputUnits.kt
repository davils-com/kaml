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

import com.davils.kaml.core.node.YamlEntry
import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.yamlMapping
import com.davils.kaml.core.node.yamlScalar
import com.davils.kaml.core.node.yamlSequence
import com.davils.kaml.schema.JsonSchemaError
import com.davils.kaml.schema.JsonSchemaOutputFormat
import com.davils.kaml.schema.JsonSchemaResult

internal object OutputUnits {
    private const val ERRORS: String = "errors"

    fun of(result: JsonSchemaResult, format: JsonSchemaOutputFormat): YamlNode = when (format) {
        JsonSchemaOutputFormat.Flag -> unit(result.isValid, emptyList())
        JsonSchemaOutputFormat.Basic -> unit(result.isValid, result.errors.map { error -> error(error, emptyList()) })
        JsonSchemaOutputFormat.Detailed -> unit(result.isValid, nested(result.errors, depth = 0))
    }

    private fun nested(errors: List<JsonSchemaError>, depth: Int): List<YamlNode> {
        val roots = errors.filter { error -> errors.none { other -> isBelow(error, other) } }
        return roots.map { root ->
            val below = errors.filter { error -> isBelow(error, root) }
            error(root, nested(below, depth + 1))
        }
    }

    private fun isBelow(error: JsonSchemaError, other: JsonSchemaError): Boolean {
        val isDeeper = error.keywordLocation.tokens.size > other.keywordLocation.tokens.size
        val parent = other.keywordLocation.parent
        return isDeeper && parent != null && error.keywordLocation.startsWith(parent)
    }

    private fun unit(isValid: Boolean, errors: List<YamlNode>): YamlNode {
        val nestedErrors = listOfNotNull((ERRORS to yamlSequence(errors)).takeIf { errors.isNotEmpty() })
        return mapping(listOf("valid" to yamlScalar(isValid)) + nestedErrors)
    }

    private fun error(error: JsonSchemaError, errors: List<YamlNode>): YamlNode {
        val fields = listOf(
            "keywordLocation" to yamlScalar(error.keywordLocation.text),
            "absoluteKeywordLocation" to yamlScalar(error.absoluteKeywordLocation),
            "instanceLocation" to yamlScalar(error.instanceLocation.text),
            "error" to yamlScalar(error.message),
        )
        return mapping(fields + listOfNotNull((ERRORS to yamlSequence(errors)).takeIf { errors.isNotEmpty() }))
    }

    private fun mapping(fields: List<Pair<String, YamlNode>>): YamlNode =
        yamlMapping(fields.map { [key, value] -> YamlEntry(yamlScalar(key), value) })
}
