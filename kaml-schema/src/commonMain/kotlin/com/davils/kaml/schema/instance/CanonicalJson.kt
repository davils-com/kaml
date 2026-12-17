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

internal class CanonicalJson(
    private val budget: WorkBudget,
    private val maximumDepth: Int,
    private val maximumNumberLength: Int,
) {
    private val writing = DeepRecursiveFunction<Written, Boolean> { written ->
        write(written.node, written.text, written.depth)
    }

    fun of(node: YamlNode): String? {
        val text = StringBuilder()
        val isWritten = writing(Written(node = node, text = text, depth = 0))
        return text.toString().takeIf { isWritten }
    }

    private suspend fun DeepRecursiveScope<Written, Boolean>.write(
        node: YamlNode,
        text: StringBuilder,
        depth: Int,
    ): Boolean {
        val isAdmitted = depth <= maximumDepth && budget.tryCharge()
        if (!isAdmitted) return false
        return when (node) {
            is YamlNode.Scalar -> scalar(node, text)
            is YamlNode.Sequence -> sequence(node, text, depth)
            is YamlNode.Mapping -> mapping(node, text, depth)
        }
    }

    private fun scalar(node: YamlNode.Scalar, text: StringBuilder): Boolean {
        val value = ScalarValue.of(node, maximumNumberLength).text
        text.append(value)
        return budget.tryCharge(value.length.toLong())
    }

    private suspend fun DeepRecursiveScope<Written, Boolean>.sequence(
        node: YamlNode.Sequence,
        text: StringBuilder,
        depth: Int,
    ): Boolean {
        text.append('[')
        val isWritten = node.items.all { item ->
            text.append(',')
            callRecursive(Written(node = item, text = text, depth = depth + 1))
        }
        text.append(']')
        return isWritten
    }

    private suspend fun DeepRecursiveScope<Written, Boolean>.mapping(
        node: YamlNode.Mapping,
        text: StringBuilder,
        depth: Int,
    ): Boolean {
        val members = Instances.membersOf(node)
        val sorted = members.sortedBy(Member::name)
        text.append('{')
        val isWritten = sorted.all { [name, value] ->
            text.append(',')
            text.append(name.length)
            text.append(':')
            text.append(name)
            text.append('=')
            callRecursive(Written(node = value, text = text, depth = depth + 1))
        }
        text.append('}')
        return isWritten && budget.tryCharge(members.size.toLong())
    }

    private class Written(val node: YamlNode, val text: StringBuilder, val depth: Int)
}
