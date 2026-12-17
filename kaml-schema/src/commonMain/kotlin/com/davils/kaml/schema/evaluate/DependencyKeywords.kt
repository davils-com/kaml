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
import com.davils.kaml.schema.JsonSchemaDialect
import com.davils.kaml.schema.JsonSchemaErrorCode
import com.davils.kaml.schema.instance.Instances
import com.davils.kaml.schema.instance.Member

internal class DependencyKeywords(private val evaluator: Evaluator) {
    suspend fun DeepRecursiveScope<*, *>.evaluate(frame: Frame): Outcome {
        val isLegacy = frame.scope.dialect == JsonSchemaDialect.Draft07
        val keyword = LEGACY.takeIf { isLegacy } ?: MODERN
        val schemas = frame.keyword(keyword) as? YamlNode.Mapping
        val instance = frame.instance as? YamlNode.Mapping
        if (schemas == null || instance == null) return Outcome.Valid
        val present = Present.of(instance)
        val triggered = Instances.membersOf(schemas).filter { member -> member.name in present }
        return evaluator.joined(
            triggered.map { member ->
                dependency(
                    frame = frame,
                    keyword = keyword,
                    member = member,
                    present = present,
                )
            },
        )
    }

    private suspend fun DeepRecursiveScope<*, *>.dependency(
        frame: Frame,
        keyword: String,
        member: Member,
        present: Present,
    ): Outcome {
        val names = member.value as? YamlNode.Sequence
            ?: return with(evaluator) { applied(frame, listOf(keyword, member.name)) }.annotationsIfValid()
        val missing = names.items.mapNotNull(Instances::textOf).filterNot { name -> name in present }
        return Requirements.missing(
            frame = frame,
            code = JsonSchemaErrorCode.DependentRequired,
            keyword = keyword,
            missing = missing,
        )
    }

    private companion object {
        const val LEGACY: String = "dependencies"
        const val MODERN: String = "dependentSchemas"
    }
}
