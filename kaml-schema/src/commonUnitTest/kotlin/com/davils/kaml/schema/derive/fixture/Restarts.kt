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

import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.yamlScalar
import com.davils.kaml.schema.derive.JsonSchemaExtension
import com.davils.kaml.schema.derive.JsonSchemaProperty
import kotlinx.serialization.descriptors.SerialDescriptor

internal const val RESTART: String = "x-requires-restart"
internal const val SERVER_NAME: String = "com.davils.kaml.schema.derive.fixture.Server"

internal object Restarts : JsonSchemaExtension {
    override fun propertyKeywords(property: JsonSchemaProperty): Map<String, YamlNode> {
        val isMarked = property.annotations.any { annotation -> annotation is RequiresRestart }
        val keywords = mapOf(RESTART to yamlScalar(true)).takeIf { isMarked }
        return keywords.orEmpty()
    }

    override fun classKeywords(descriptor: SerialDescriptor): Map<String, YamlNode> {
        val isServer = descriptor.serialName == SERVER_NAME
        val keywords = mapOf("x-class" to yamlScalar(descriptor.serialName)).takeIf { isServer }
        return keywords.orEmpty()
    }
}
