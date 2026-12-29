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

package com.davils.kaml.schema.instance

import com.davils.kaml.core.node.YamlNode
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.budget.WorkBudget

internal class JsonEquality(
    private val budget: WorkBudget,
    private val maximumDepth: Int,
    private val maximumNumberLength: Int,
) {
    fun isEqual(left: YamlNode, right: YamlNode): Boolean? {
        val pending = ArrayDeque<Pending>()
        pending.addLast(Pending(left = left, right = right, depth = 0))
        var isEqual = true
        var isAdmitted = true
        while (isEqual && isAdmitted && pending.isNotEmpty()) {
            val pair = pending.removeLast()
            isAdmitted = pair.depth <= maximumDepth && budget.tryCharge()
            isEqual = isAdmitted && isShallowEqual(pair, pending)
        }
        return isEqual.takeIf { isAdmitted }
    }

    private fun isShallowEqual(pair: Pending, pending: ArrayDeque<Pending>): Boolean = when (val left = pair.left) {
        is YamlNode.Scalar -> {
            (pair.right as? YamlNode.Scalar)?.let { right -> isScalarEqual(left, right) } == true
        }

        is YamlNode.Sequence -> {
            (pair.right as? YamlNode.Sequence)?.let { right ->
                itemsQueued(left = left, right = right, depth = pair.depth + 1, pending = pending)
            } == true
        }

        is YamlNode.Mapping -> {
            (pair.right as? YamlNode.Mapping)?.let { right ->
                membersQueued(left = left, right = right, depth = pair.depth + 1, pending = pending)
            } == true
        }
    }

    private fun isScalarEqual(left: YamlNode.Scalar, right: YamlNode.Scalar): Boolean {
        val leftValue = ScalarValue.of(left, maximumNumberLength)
        return leftValue.isEqualTo(ScalarValue.of(right, maximumNumberLength))
    }

    private fun itemsQueued(
        left: YamlNode.Sequence,
        right: YamlNode.Sequence,
        depth: Int,
        pending: ArrayDeque<Pending>,
    ): Boolean {
        if (left.items.size != right.items.size) return false
        left.items.forEachIndexed { index, item ->
            pending.addLast(Pending(left = item, right = right.items[index], depth = depth))
        }
        return true
    }

    private fun membersQueued(
        left: YamlNode.Mapping,
        right: YamlNode.Mapping,
        depth: Int,
        pending: ArrayDeque<Pending>,
    ): Boolean {
        val leftMembers = sortedMembers(left)
        val rightMembers = sortedMembers(right)
        val names = leftMembers.map(Member::name)
        val isSameNames = names == rightMembers.map(Member::name)
        if (isSameNames) {
            leftMembers.forEachIndexed { index, member ->
                pending.addLast(Pending(left = member.value, right = rightMembers[index].value, depth = depth))
            }
        }
        return isSameNames
    }

    private fun sortedMembers(mapping: YamlNode.Mapping): List<Member> {
        val members = Instances.membersOf(mapping)
        return members.sortedBy(Member::name)
    }

    private data class Pending(val left: YamlNode, val right: YamlNode, val depth: Int)
}
