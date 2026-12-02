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

package com.davils.kaml.document.redact.rule

import com.davils.kaml.core.YamlParseResult
import com.davils.kaml.core.node.YamlStream
import com.davils.kaml.core.syntax.YamlSyntaxTree
import com.davils.kaml.document.YamlDocumentLimitException
import com.davils.kaml.document.patch.syntax.ContentRanges
import com.davils.kaml.document.redact.YamlRedactionRefusal
import com.davils.kaml.document.redact.YamlRedactionResult
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.budget.WorkBudget
import com.davils.kore.core.text.TextEdit

internal class SyntaxRedaction(private val rules: RedactionRules) {
    private val undecidable = YamlRedactionResult.Refused(YamlRedactionRefusal.Undecidable)

    fun redacted(tree: YamlSyntaxTree): YamlRedactionResult {
        val stream = (tree.compose() as? YamlParseResult.Parsed)?.stream
            ?: return YamlRedactionResult.Refused(YamlRedactionRefusal.InvalidDocument)
        return bounded(tree, stream)
    }

    private fun bounded(tree: YamlSyntaxTree, stream: YamlStream): YamlRedactionResult = try {
        planned(tree, stream)?.let { edits -> verified(tree, edits) }
            ?: undecidable
    } catch (_: YamlDocumentLimitException) {
        YamlRedactionResult.Refused(YamlRedactionRefusal.LimitExceeded)
    }

    private fun planned(tree: YamlSyntaxTree, stream: YamlStream): List<TextEdit>? {
        val budget = WorkBudget(rules.limits.maximumNodes, "maximumNodes")
        val targets = SyntaxTargets(rules, budget)
        val walk = SyntaxWalk(tree, budget, rules.limits.maximumDepth)
        val graphNodes = targets.graphNodes(stream, walk) ?: return null
        val dropped = DroppedEntries(tree = tree, stream = stream, walk = walk, budget = budget)
        val firstNodes = buildList {
            addAll(graphNodes)
            addAll(targets.keyedNodes(walk))
            addAll(dropped.nodes)
        }
        val first = Coverage(firstNodes.map(ContentRanges::of))
        val nodes = firstNodes + targets.duplicateNodes(walk, first)
        val covered = Coverage(nodes.map(ContentRanges::of))
        val isDecided = dropped.unmatched.all(covered::contains)
        val edits = RedactionEdits(tree, rules, nodes)
        return edits.all(walk).takeIf { isDecided }
    }

    private fun verified(tree: YamlSyntaxTree, edits: List<TextEdit>): YamlRedactionResult = try {
        val redacted = tree.edit(edits)
        val isComposed = redacted.compose() is YamlParseResult.Parsed
        YamlRedactionResult.Redacted(edits, redacted).takeIf { isComposed } ?: undecidable
    } catch (_: IllegalArgumentException) {
        undecidable
    }
}
