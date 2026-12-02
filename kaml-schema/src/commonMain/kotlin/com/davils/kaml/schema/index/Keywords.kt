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

package com.davils.kaml.schema.index

internal object Keywords {
    const val ID: String = $$"$id"
    const val SCHEMA: String = $$"$schema"
    const val REF: String = $$"$ref"
    const val ANCHOR: String = $$"$anchor"
    const val DYNAMIC_REF: String = $$"$dynamicRef"
    const val DYNAMIC_ANCHOR: String = $$"$dynamicAnchor"
    const val RECURSIVE_REF: String = $$"$recursiveRef"
    const val RECURSIVE_ANCHOR: String = $$"$recursiveAnchor"
    const val VOCABULARY: String = $$"$vocabulary"
    const val DEFS: String = $$"$defs"
    const val DEFINITIONS: String = "definitions"
    const val PATTERN: String = "pattern"
    const val PATTERN_PROPERTIES: String = "patternProperties"
}
