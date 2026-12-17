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

package com.davils.kaml.document.diff

import com.davils.kaml.core.limit.YamlLimits
import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.document.YamlDocumentLimitException
import com.davils.kaml.document.internal.chargeOrFail
import com.davils.kaml.document.patch.JsonPatchOperation
import com.davils.kaml.document.pointer.JsonPointer
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.budget.WorkBudget

internal class GraphDiff(private val limits: YamlLimits) {
    private val budget = WorkBudget(limits.maximumNodes, "maximumNodes")
    private val found = ArrayList<JsonPatchOperation>()

    private val comparing = DeepRecursiveFunction<Comparison, Unit> { comparison -> between(comparison) }

    fun operations(source: YamlNode, target: YamlNode): List<JsonPatchOperation> {
        comparing(Comparison(source = source, target = target, pointer = JsonPointer.ROOT, isHashTrusted = true))
        return found
    }

    private suspend fun DeepRecursiveScope<Comparison, Unit>.between(comparison: Comparison) {
        val source = comparison.source
        val target = comparison.target
        val pointer = comparison.pointer
        val isHashTrusted = comparison.isHashTrusted
        budget.chargeOrFail()
        if (pointer.tokens.size > limits.maximumDepth) throw YamlDocumentLimitException("maximumDepth")
        val isHashEqual = isHashTrusted && source.hashCode() == target.hashCode()
        val isProvenEqual = isHashEqual && source == target
        val isEqual = source === target || isProvenEqual
        if (isEqual) return
        val isSameTag = source.tag == target.tag
        val below = Comparison(
            source = source,
            target = target,
            pointer = pointer,
            isHashTrusted = isHashTrusted && !isHashEqual,
        )
        val isNested = isSameTag && isNestedBetween(below)
        val isReplaced = !isNested && (isHashTrusted || source != target)
        if (isReplaced) add(JsonPatchOperation.Replace(pointer, target))
    }

    private suspend fun DeepRecursiveScope<Comparison, Unit>.isNestedBetween(comparison: Comparison): Boolean {
        val isMapping = with(MappingDiff) { between(diff = this@GraphDiff, comparison = comparison) }
        if (isMapping) return true
        return with(SequenceDiff) { between(diff = this@GraphDiff, comparison = comparison) }
    }

    fun add(operation: JsonPatchOperation) {
        if (found.size >= limits.maximumPatchOperations) throw YamlDocumentLimitException("maximumPatchOperations")
        found.add(operation)
    }
}
