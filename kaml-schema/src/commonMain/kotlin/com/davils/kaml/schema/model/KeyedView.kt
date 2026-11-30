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

package com.davils.kaml.schema.model

internal class KeyedView<V : Any>(pairs: List<Pair<String, V>>) : AbstractMap<String, V>() {
    private val ordered: List<Pair<String, V>> = pairs.toList()
    private val sorted: List<Pair<String, V>> = ordered.sortedBy { pair -> pair.first }

    override val entries: Set<Map.Entry<String, V>> = EntrySet(ordered)

    override val size: Int get() = ordered.size

    override fun get(key: String): V? {
        val position = sorted.binarySearch { pair -> pair.first.compareTo(key) }
        return sorted.getOrNull(position)?.second
    }

    override fun containsKey(key: String): Boolean = get(key) != null

    private class EntrySet<V>(private val pairs: List<Pair<String, V>>) : AbstractSet<Map.Entry<String, V>>() {
        override val size: Int get() = pairs.size

        override fun iterator(): Iterator<Map.Entry<String, V>> {
            val entries = pairs.map { pair -> Entry(key = pair.first, value = pair.second) }
            return entries.iterator()
        }
    }

    private data class Entry<V>(override val key: String, override val value: V) : Map.Entry<String, V>
}
