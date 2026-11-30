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

import com.davils.kaml.serialization.annotation.YamlComment
import com.davils.kaml.serialization.annotation.YamlNames
import kotlinx.serialization.Serializable

private const val DEFAULT_PORT: Int = 8080

@Serializable
internal data class Server(
    @YamlComment("The host name", "of the server")
    val host: String,
    @RequiresRestart
    val port: Int = DEFAULT_PORT,
    val tags: List<String> = emptyList(),
    val labels: Map<String, Long> = emptyMap(),
    val modes: Map<Mode, Boolean> = emptyMap(),
    val mode: Mode = Mode.Fast,
    val parent: Server? = null,
    @YamlNames("secret-key")
    val secret: String,
    @YamlNames("old-name")
    val renamed: String = "",
)
