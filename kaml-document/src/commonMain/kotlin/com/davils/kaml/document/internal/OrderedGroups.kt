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

package com.davils.kaml.document.internal

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.OrderedIndex

internal class OrderedGroups<K : Comparable<K>, V> {
    private val index = OrderedIndex<K>()

    val keys: List<K>
        field = ArrayList<K>()

    val values: List<List<V>>
        field = ArrayList<MutableList<V>>()

    val size: Int get() = values.size

    fun add(key: K, value: V) {
        val ordinal = index.ordinalFor(key)
        if (ordinal == values.size) {
            keys.add(key)
            values.add(ArrayList())
        }
        values[ordinal].add(value)
    }

    operator fun get(key: K): List<V>? = index.ordinalOf(key)?.let(values::get)

    fun firstOf(key: K?): V? {
        val ordinal = key?.let(index::ordinalOf) ?: return null
        return values[ordinal].first()
    }

    operator fun contains(key: K): Boolean = index.ordinalOf(key) != null

    fun all(predicate: (K, List<V>) -> Boolean): Boolean = keys.indices.all { at -> predicate(keys[at], values[at]) }

    fun forEach(action: (K, List<V>) -> Unit) {
        keys.forEachIndexed { at, key -> action(key, values[at]) }
    }
}
