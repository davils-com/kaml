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

package com.davils.kaml.schema.evaluate

import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.document.pointer.JsonPointer
import com.davils.kaml.schema.index.SchemaAddress
import com.davils.kaml.schema.index.SchemaScope

internal data class Visit(
    val address: SchemaAddress,
    val instance: YamlNode,
    val instanceLocation: JsonPointer,
    val keywordLocation: JsonPointer,
    val dynamicScope: List<SchemaScope>,
    val depth: Int,
    val hops: Int,
)
