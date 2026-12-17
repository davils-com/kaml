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

import com.davils.kaml.core.node.get
import com.davils.kaml.schema.JsonSchemaDialect
import com.davils.kaml.schema.JsonSchemaErrorCode
import com.davils.kaml.schema.index.Keywords
import com.davils.kaml.schema.index.SchemaAddress
import com.davils.kaml.schema.index.Uris
import com.davils.kaml.schema.instance.Instances
import com.davils.kore.core.annotation.DavilsInternal

internal class ReferenceKeywords(private val evaluator: Evaluator) {
    private val index get() = evaluator.index

    suspend fun DeepRecursiveScope<*, *>.evaluate(frame: Frame): Outcome {
        val dialect = frame.scope.dialect
        val referenced = followed(frame, Keywords.REF) { _, target -> target }
        val dynamic = Keywords.DYNAMIC_REF.takeIf { dialect == JsonSchemaDialect.Draft202012 }?.let { keyword ->
            followed(frame, keyword) { reference, target -> dynamicTarget(frame, reference, target) }
        }
        val recursive = Keywords.RECURSIVE_REF.takeIf { dialect == JsonSchemaDialect.Draft201909 }?.let { keyword ->
            followed(frame, keyword) { _, target -> recursiveTarget(frame, target) }
        }
        val references = evaluator.joined(listOf(referenced, dynamic ?: Outcome.Valid))
        return evaluator.joined(listOf(references, recursive ?: Outcome.Valid))
    }

    private suspend fun DeepRecursiveScope<*, *>.followed(
        frame: Frame,
        keyword: String,
        retarget: (String, SchemaAddress) -> SchemaAddress,
    ): Outcome {
        val reference = Instances.textOf(frame.keyword(keyword)) ?: return Outcome.Valid
        return resolved(frame = frame, keyword = keyword, reference = reference, retarget = retarget)
    }

    private suspend fun DeepRecursiveScope<*, *>.resolved(
        frame: Frame,
        keyword: String,
        reference: String,
        retarget: (String, SchemaAddress) -> SchemaAddress,
    ): Outcome {
        val target = index.resolve(frame.scope, reference) ?: return unresolved(frame, keyword)
        return visited(frame, keyword, retarget(reference, target))
    }

    private fun unresolved(frame: Frame, keyword: String): Outcome =
        frame.undecided(code = JsonSchemaErrorCode.UnresolvedReference, message = UNRESOLVED, keyword = keyword)

    private suspend fun DeepRecursiveScope<*, *>.visited(
        frame: Frame,
        keyword: String,
        target: SchemaAddress,
    ): Outcome = with(evaluator) { referenced(frame, keyword, target) }.annotationsIfValid()

    private fun dynamicTarget(frame: Frame, reference: String, target: SchemaAddress): SchemaAddress {
        val anchor = Uris.fragmentOf(reference)?.takeIf { it.isNotEmpty() && !it.startsWith("/") }
        val declared = Instances.textOf(target.node[Keywords.DYNAMIC_ANCHOR])
        val isBookended = anchor != null && declared == anchor
        val outermost = anchor?.takeIf { isBookended }?.let { name ->
            frame.visit.dynamicScope.firstNotNullOfOrNull { scope -> index.dynamicAnchors["${scope.baseUri}#$name"] }
        }
        return outermost ?: target
    }

    private fun recursiveTarget(frame: Frame, target: SchemaAddress): SchemaAddress {
        val isRecursive = target.key in index.recursiveAnchors
        val outermost = frame.visit.dynamicScope.firstOrNull { scope -> scope.resource.key in index.recursiveAnchors }
        val resource = outermost?.resource
        return resource?.takeIf { isRecursive } ?: target
    }

    private companion object {
        const val UNRESOLVED: String = "The reference has no target"
    }
}
