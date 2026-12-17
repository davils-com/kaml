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

package com.davils.kaml.document.fixture

import com.davils.kaml.core.limit.YamlLimits
import com.davils.kaml.core.node.YamlEntry
import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.yamlMapping
import com.davils.kaml.core.node.yamlScalar
import com.davils.kaml.core.node.yamlSequence

internal const val DEEPEST: Int = YamlLimits.HARD_DEPTH - 1

internal fun deepMappings(leaf: String, levels: Int = DEEPEST): YamlNode =
    (1..levels).fold<Int, YamlNode>(yamlScalar(leaf)) { inner, _ ->
        yamlMapping(listOf(YamlEntry(key = yamlScalar("a"), value = inner)))
    }

internal fun deepSequences(leaf: String, levels: Int = DEEPEST): YamlNode =
    (1..levels).fold<Int, YamlNode>(yamlScalar(leaf)) { inner, _ -> yamlSequence(listOf(inner)) }

internal fun deepKeyedItems(leaf: String, levels: Int = DEEPEST): YamlNode =
    (1..levels / 2).fold<Int, YamlNode>(yamlScalar(leaf)) { inner, _ ->
        val item = yamlMapping(
            listOf(
                YamlEntry(key = yamlScalar("id"), value = yamlScalar("x")),
                YamlEntry(key = yamlScalar("c"), value = inner),
            ),
        )
        yamlSequence(listOf(item))
    }
