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

package com.davils.kaml.schema.derive

import com.davils.kaml.core.node.YamlNode
import kotlinx.serialization.descriptors.SerialDescriptor

/**
 * Adds keywords to a schema that a derivation builds, such as `deprecated`, `writeOnly` for a secret or an
 * extension keyword like `x-requires-restart`, from the annotations of a descriptor.
 *
 * The keywords an extension returns are added to the schema of the property or the class they belong to. A keyword
 * the derivation already sets there, such as `type`, `$ref`, `properties` or `description`, and every keyword that
 * starts with `$` is refused, so an extension can add to a schema but never change its structure. Keywords that the
 * model types, such as `deprecated`, must have the shape draft 2020-12 gives them.
 *
 * An extension is called while the schema is built, once per property and once per class, on the caller's thread.
 *
 * @since 1.1.0
 */
public interface JsonSchemaExtension {
    /**
     * Returns the keywords to add to the schema of [property].
     *
     * @param property the property.
     * @return the keywords by name; empty by default.
     * @since 1.1.0
     */
    public fun propertyKeywords(property: JsonSchemaProperty): Map<String, YamlNode> = emptyMap()

    /**
     * Returns the keywords to add to the schema of the class [descriptor] describes.
     *
     * @param descriptor the descriptor of the class.
     * @return the keywords by name; empty by default.
     * @since 1.1.0
     */
    public fun classKeywords(descriptor: SerialDescriptor): Map<String, YamlNode> = emptyMap()

    /**
     * The extension that adds nothing.
     *
     * @since 1.1.0
     */
    public companion object None : JsonSchemaExtension
}
