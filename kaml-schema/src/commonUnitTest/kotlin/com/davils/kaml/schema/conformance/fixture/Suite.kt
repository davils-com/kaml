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

package com.davils.kaml.schema.conformance.fixture

import com.davils.kaml.core.Yaml
import com.davils.kaml.core.YamlParseResult
import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.boolean
import com.davils.kaml.core.node.get
import com.davils.kaml.core.node.string
import com.davils.kaml.schema.JsonSchemaLoader

internal object Suite {
    private val documents: Map<String, String> = (remoteDocuments + metaSchemaDocuments).toMap()

    val loader: JsonSchemaLoader = JsonSchemaLoader { uri -> documents[uri.removeSuffix("#")] }

    fun casesOf(files: List<Pair<String, String>>): List<SuiteCase> = files.flatMap { [file, text] ->
        val groups = parsed(text) as YamlNode.Sequence
        groups.items.flatMap { group -> casesOf(file, group) }
    }

    private fun casesOf(file: String, group: YamlNode): List<SuiteCase> {
        val tests = checkNotNull(group["tests"]) as YamlNode.Sequence
        return tests.items.map { test ->
            SuiteCase(
                file = file,
                group = group["description"].string().orEmpty(),
                description = test["description"].string().orEmpty(),
                schema = checkNotNull(group["schema"]),
                data = checkNotNull(test["data"]),
                isValid = test["valid"].boolean() == true,
            )
        }
    }

    private fun parsed(text: String): YamlNode {
        val result = Yaml.Default.parse(text) as YamlParseResult.Parsed
        return checkNotNull(result.stream.single).root
    }
}
