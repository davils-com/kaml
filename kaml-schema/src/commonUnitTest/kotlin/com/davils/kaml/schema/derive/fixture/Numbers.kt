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

package com.davils.kaml.schema.derive.fixture

import kotlinx.serialization.Serializable

@Serializable
internal data class Numbers(
    val byte: Byte,
    val short: Short,
    val long: Long,
    val float: Float,
    val char: Char,
    val isFlag: Boolean,
    val unsignedByte: UByte,
    val unsignedShort: UShort,
    val unsignedLong: ULong,
    val text: String?,
)
