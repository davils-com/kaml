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

package com.davils.kaml.schema.index

import com.davils.kaml.document.pointer.JsonPointer
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.OrderedMap
import com.davils.kore.core.collection.OrderedSet

internal class SchemaIndex(
    val resources: OrderedMap<String, SchemaAddress>,
    val anchors: OrderedMap<String, SchemaAddress>,
    val dynamicAnchors: OrderedMap<String, SchemaAddress>,
    val recursiveAnchors: OrderedSet<String>,
    val scopes: OrderedMap<String, SchemaScope>,
    val patterns: OrderedMap<String, PatternCheck>,
) {
    fun scopeOf(address: SchemaAddress): SchemaScope? {
        var pointer: JsonPointer? = address.pointer
        var scope: SchemaScope? = null
        while (scope == null && pointer != null) {
            scope = scopes[address.document.ordinal.toString() + "#" + pointer.text]
            pointer = pointer.parent
        }
        return scope
    }

    fun resolve(scope: SchemaScope, reference: String): SchemaAddress? {
        val absolute = Uris.resolve(base = scope.baseUri, reference = reference)
        return absolute?.let(::located)
    }

    fun located(absolute: String): SchemaAddress? {
        val base = Uris.withoutFragment(absolute)
        val resource = resources[base] ?: return null
        return within(resource, base, Uris.fragmentOf(absolute).orEmpty())
    }

    private fun within(resource: SchemaAddress, base: String, fragment: String): SchemaAddress? {
        if (fragment.startsWith("/")) return pointed(resource, fragment)
        return resource.takeIf { fragment.isEmpty() } ?: anchors["$base#$fragment"]
    }

    private fun pointed(resource: SchemaAddress, fragment: String): SchemaAddress? {
        val decoded = Uris.decoded(fragment)
        val pointer = decoded?.let { text -> JsonPointer.parseOrNull(text) }
        return pointer?.let { found -> resource.child(found.tokens) }
    }
}
