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

package com.davils.kaml.schema.derive

import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList
import com.davils.kore.core.text.SafeText
import kotlinx.serialization.descriptors.SerialDescriptor

/**
 * A property of a class whose schema a derivation builds, as a [JsonSchemaExtension] sees it.
 *
 * @property owner the descriptor of the class that declares the property.
 * @property index the index of the property among the elements of [owner].
 * @property name the name of the property in YAML, after the naming strategy of the format.
 * @property descriptor the descriptor of the value of the property.
 * @property isOptional whether the property has a default, so a document may leave it out.
 * @since 1.1.0
 */
public class JsonSchemaProperty internal constructor(
    public val owner: SerialDescriptor,
    public val index: Int,
    public val name: String,
    public val descriptor: SerialDescriptor,
    public val isOptional: Boolean,
    annotations: List<Annotation>,
) {
    /**
     * The annotations of the property that kotlinx.serialization keeps, those marked `@SerialInfo`, such as
     * `@YamlComment`.
     *
     * @since 1.1.0
     */
    public val annotations: List<Annotation> = annotations.immutableList()

    /**
     * Returns the class, the index and the name of the property, escaped.
     *
     * @return a text such as `JsonSchemaProperty(owner=com.example.Server, index=0, name=port)`.
     * @since 1.1.0
     */
    override fun toString(): String =
        "JsonSchemaProperty(owner=${SafeText.quoted(owner.serialName)}, index=$index, name=${SafeText.quoted(name)})"
}
