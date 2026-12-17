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

@file:OptIn(DavilsInternal::class)

package com.davils.kaml.schema.evaluate

import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.yamlScalar
import com.davils.kaml.document.regexp.LinearRegexp
import com.davils.kaml.schema.JsonSchemaErrorCode
import com.davils.kaml.schema.index.Keywords
import com.davils.kaml.schema.instance.Instances
import com.davils.kaml.schema.instance.Member
import com.davils.kore.core.annotation.DavilsInternal

internal class ObjectKeywords(private val evaluator: Evaluator) {
    suspend fun DeepRecursiveScope<*, *>.evaluate(frame: Frame): Outcome {
        val instance = frame.instance as? YamlNode.Mapping ?: return Outcome.Valid
        return members(frame, Instances.membersOf(instance))
    }

    private suspend fun DeepRecursiveScope<*, *>.members(frame: Frame, members: List<Member>): Outcome {
        val patterns = patternsOf(frame, members) ?: return evaluator.exhausted(frame)
        return evaluator.joined(
            listOf(
                properties(frame, members),
                patternProperties(frame, members, patterns),
                additionalProperties(frame, members, patterns),
                propertyNames(frame, members),
            ),
        )
    }

    private suspend fun DeepRecursiveScope<*, *>.properties(frame: Frame, members: List<Member>): Outcome {
        val declared = frame.keyword(PROPERTIES) as? YamlNode.Mapping ?: return Outcome.Valid
        val names = Present.of(declared)
        val indices = members.indices.filter { index -> members[index].name in names }
        return applied(frame, members, indices) { name -> listOf(PROPERTIES, name) }
    }

    private suspend fun DeepRecursiveScope<*, *>.patternProperties(
        frame: Frame,
        members: List<Member>,
        patterns: List<PatternMatch>,
    ): Outcome {
        val outcomes = patterns.map { match ->
            val unsupported = match.unsupported(frame, members)
            unsupported ?: applied(frame, members, match.indices) { listOf(Keywords.PATTERN_PROPERTIES, match.pattern) }
        }
        return evaluator.joined(outcomes)
    }

    private suspend fun DeepRecursiveScope<*, *>.additionalProperties(
        frame: Frame,
        members: List<Member>,
        patterns: List<PatternMatch>,
    ): Outcome {
        if (!frame.has(ADDITIONAL_PROPERTIES)) return Outcome.Valid
        val declared = (frame.keyword(PROPERTIES) as? YamlNode.Mapping)?.let(Present::of)
        val matched = patterns.flatMap(PatternMatch::indices).toSet()
        val indices = members.indices.filter { index ->
            declared?.contains(members[index].name) != true && index !in matched
        }
        val unsupported = patterns.mapNotNull { match -> match.unsupported(frame, members) }
        val outcome = applied(frame, members, indices) { listOf(ADDITIONAL_PROPERTIES) }
        return evaluator.joined(listOf(outcome, evaluator.joined(unsupported)))
    }

    private suspend fun DeepRecursiveScope<*, *>.propertyNames(frame: Frame, members: List<Member>): Outcome {
        if (!frame.has(PROPERTY_NAMES)) return Outcome.Valid
        val outcomes = members.map { member ->
            val name = yamlScalar(member.name)
            val outcome = with(evaluator) {
                child(
                    frame = frame,
                    schemaTokens = listOf(PROPERTY_NAMES),
                    instance = name,
                    instanceToken = null,
                )
            }
            outcome.withoutAnnotations()
        }
        return evaluator.joined(outcomes)
    }

    private suspend fun DeepRecursiveScope<*, *>.applied(
        frame: Frame,
        members: List<Member>,
        indices: List<Int>,
        tokens: (String) -> List<String>,
    ): Outcome {
        val outcomes = indices.map { index ->
            val [name, value] = members[index]
            val outcome = with(evaluator) {
                child(
                    frame = frame,
                    schemaTokens = tokens(name),
                    instance = value,
                    instanceToken = name,
                )
            }
            outcome.withoutAnnotations()
        }
        val annotation = Outcome(properties = Marks.of(indices, members.size))
        return evaluator.joined(listOf(annotation, evaluator.joined(outcomes)))
    }

    private fun patternsOf(frame: Frame, members: List<Member>): List<PatternMatch>? {
        val mapping = frame.keyword(Keywords.PATTERN_PROPERTIES) as? YamlNode.Mapping ?: return emptyList()
        val matches = mapping.keys.map(Instances::keyOf).map { pattern ->
            val regexp = evaluator.index.patterns[pattern]?.regexp
            PatternMatch(pattern, regexp, regexp?.let { found -> matchedIndices(found, members) }.orEmpty())
        }
        return matches.takeIf { !evaluator.budget.isExhausted }
    }

    private fun matchedIndices(regexp: LinearRegexp, members: List<Member>): List<Int> =
        members.indices.filter { index -> regexp.containsMatchIn(members[index].name, evaluator.budget) == true }

    private class PatternMatch(val pattern: String, val regexp: LinearRegexp?, val indices: List<Int>) {
        fun unsupported(frame: Frame, members: List<Member>): Outcome? {
            if (regexp != null || members.isEmpty()) return null
            return frame.undecided(
                code = JsonSchemaErrorCode.UnsupportedPattern,
                message = UNSUPPORTED,
                keyword = Keywords.PATTERN_PROPERTIES,
            )
        }
    }

    private companion object {
        const val PROPERTIES: String = "properties"
        const val ADDITIONAL_PROPERTIES: String = "additionalProperties"
        const val PROPERTY_NAMES: String = "propertyNames"
        const val UNSUPPORTED: String = "The pattern cannot run in linear time within its limits"
    }
}
