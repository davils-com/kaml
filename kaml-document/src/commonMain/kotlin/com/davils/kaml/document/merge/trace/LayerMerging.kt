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

package com.davils.kaml.document.merge.trace

import com.davils.kaml.core.limit.YamlLimits
import com.davils.kaml.core.node.YamlEntry
import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.document.internal.KeyedSlots
import com.davils.kaml.document.internal.Members
import com.davils.kaml.document.internal.NodeCount
import com.davils.kaml.document.merge.YamlLayer
import com.davils.kaml.document.merge.YamlMergeOptions
import com.davils.kaml.document.merge.YamlMerged
import com.davils.kaml.document.merge.YamlSequenceMerge
import com.davils.kaml.document.pointer.JsonPointer
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.budget.WorkBudget

private const val ANY: String = "*"

internal class LayerMerging(private val options: YamlMergeOptions, limits: YamlLimits) {
    private val budget = WorkBudget(limits.maximumNodes, "maximumNodes")
    private val count = NodeCount(budget, limits.maximumDepth)
    private val markers = DeletionMarkers(options.deletion, count)
    private val keyed = KeyedItems(this, markers, budget)

    private val merging = DeepRecursiveFunction<OverlayMerge, Traced> { merge -> overlaid(merge.base, merge.overlay) }

    fun merged(layers: List<YamlLayer>): YamlMerged {
        val first = layers.first()
        val initial: Traced = whole(first.node, first.name, 0)
        val overlays = layers.drop(1)
        val traced = overlays.fold(initial) { base, layer ->
            merging(OverlayMerge(base = base, overlay = Overlay(layer.node, layer.name, JsonPointer.ROOT)))
        }
        return TracedNodes(count).merged(traced)
    }

    private suspend fun DeepRecursiveScope<OverlayMerge, Traced>.overlaid(base: Traced, overlay: Overlay): Traced {
        count.checkDepth(overlay.pattern.tokens.size)
        return when (val node = overlay.node) {
            is YamlNode.Scalar -> whole(node, overlay.layer, overlay.pattern.tokens.size)
            is YamlNode.Mapping -> mergedMapping(base, node, overlay)
            is YamlNode.Sequence -> mergedSequence(base, node, overlay)
        }
    }

    fun whole(node: YamlNode, layer: String, depth: Int): Traced = Traced.Whole(markers.stripped(node, depth), layer)

    private suspend fun DeepRecursiveScope<OverlayMerge, Traced>.mergedMapping(
        base: Traced,
        mapping: YamlNode.Mapping,
        overlay: Overlay,
    ): Traced {
        val [template, slots] = membersOf(base) ?: return whole(mapping, overlay.layer, overlay.pattern.tokens.size)
        mapping.entries.forEach { entry -> withEntry(slots, entry, overlay) }
        return Traced.Members(template, slots, overlay.layer)
    }

    private fun membersOf(traced: Traced): Traced.Members? = when (traced) {
        is Traced.Members -> traced
        is Traced.Items -> null
        is Traced.Whole -> (traced.node as? YamlNode.Mapping)?.let { mapping -> indexed(mapping, traced.origin) }
    }

    private fun indexed(mapping: YamlNode.Mapping, origin: String): Traced.Members {
        val entries = mapping.entries.map { entry -> TracedEntry(entry.key, Traced.Whole(entry.value, origin)) }
        val slots = KeyedSlots(
            items = entries,
            budget = budget,
            keyOf = { entry -> Members.tokenOf(entry.key) },
            nodeOf = TracedEntry::key,
        )
        return Traced.Members(mapping, slots, origin)
    }

    private suspend fun DeepRecursiveScope<OverlayMerge, Traced>.mergedSequence(
        base: Traced,
        sequence: YamlNode.Sequence,
        overlay: Overlay,
    ): Traced {
        val items = itemsOf(base) ?: return whole(sequence, overlay.layer, overlay.pattern.tokens.size)
        return mergedItems(items, sequence, overlay)
    }

    private fun itemsOf(traced: Traced): Traced.Items? = when (traced) {
        is Traced.Items -> traced
        is Traced.Members -> null
        is Traced.Whole -> (traced.node as? YamlNode.Sequence)?.let { sequence -> unkeyed(sequence, traced.origin) }
    }

    private fun unkeyed(sequence: YamlNode.Sequence, origin: String): Traced.Items {
        val items = sequence.items.map { item -> Traced.Whole(item, origin) }
        val slots = KeyedSlots<Traced>(items, budget, keyOf = { null })
        return Traced.Items(template = sequence, slots = slots, key = null, origin = origin)
    }

    private suspend fun DeepRecursiveScope<OverlayMerge, Traced>.withEntry(
        slots: KeyedSlots<TracedEntry>,
        entry: YamlEntry,
        overlay: Overlay,
    ) {
        val token = Members.tokenOf(entry.key)
        val position = slots.positionOf(token, entry.key)
        if (markers.isDeletion(entry.value)) return slots.remove(position)
        val existing = position?.let(slots::at)
        val child = overlay.child(entry.value, token)
        val replacement = TracedEntry(existing?.key ?: entry.key, mergedOrWhole(existing?.value, child))
        if (position == null) return slots.append(replacement)
        slots.replace(position, replacement)
    }

    private suspend fun DeepRecursiveScope<OverlayMerge, Traced>.mergedOrWhole(
        existing: Traced?,
        overlay: Overlay,
    ): Traced {
        if (existing == null) return whole(overlay.node, overlay.layer, overlay.pattern.tokens.size)
        return callRecursive(OverlayMerge(base = existing, overlay = overlay))
    }

    private suspend fun DeepRecursiveScope<OverlayMerge, Traced>.mergedItems(
        base: Traced.Items,
        sequence: YamlNode.Sequence,
        overlay: Overlay,
    ): Traced = when (val merge = options.sequenceMergeAt(overlay.pattern)) {
        YamlSequenceMerge.Replace -> {
            whole(sequence, overlay.layer, overlay.pattern.tokens.size)
        }

        YamlSequenceMerge.Append -> {
            appendedTo(base, sequence, overlay)
        }

        is YamlSequenceMerge.ByKey -> {
            with(keyed) {
                merged(
                    base = base,
                    sequence = sequence,
                    items = overlay.child(sequence, ANY),
                    key = merge.key,
                )
            }
        }
    }

    private fun appendedTo(base: Traced.Items, sequence: YamlNode.Sequence, overlay: Overlay): Traced {
        appended(sequence, overlay).forEach(base.slots::append)
        return Traced.Items(template = base.template, slots = base.slots, key = base.key, origin = overlay.layer)
    }

    private fun appended(sequence: YamlNode.Sequence, overlay: Overlay): List<Traced> {
        val kept = sequence.items.filterNot(markers::isDeletion)
        return kept.map { item -> whole(item, overlay.layer, overlay.pattern.tokens.size + 1) }
    }
}
