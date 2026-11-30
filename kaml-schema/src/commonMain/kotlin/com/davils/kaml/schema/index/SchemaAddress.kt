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

import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.document.pointer.JsonPointer
import com.davils.kaml.document.pointer.at
import com.davils.kore.core.annotation.DavilsInternal

internal class SchemaAddress(val document: SchemaDocument, val pointer: JsonPointer, val node: YamlNode) {
    val key: String = document.ordinal.toString() + "#" + pointer.text

    fun child(tokens: List<String>): SchemaAddress? {
        val relative = JsonPointer.of(tokens)
        val found = node.at(relative) ?: return null
        return SchemaAddress(document, JsonPointer.of(pointer.tokens + tokens), found)
    }

    fun child(keyword: String): SchemaAddress? = child(listOf(keyword))

    override fun equals(other: Any?): Boolean = other is SchemaAddress && key == other.key

    override fun hashCode(): Int = key.hashCode()

    override fun toString(): String = "SchemaAddress($key)"
}
