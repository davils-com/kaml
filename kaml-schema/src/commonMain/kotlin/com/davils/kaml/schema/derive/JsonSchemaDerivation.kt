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

import com.davils.kaml.schema.JsonSchemaLimits
import com.davils.kaml.schema.model.JsonSchemaObject
import com.davils.kaml.serialization.YamlFormat
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.serializer

/**
 * Derives the schema of the values [format] reads into [T], as [jsonSchemaOf] with a descriptor does.
 *
 * @param T the type whose serializer gives the descriptor.
 * @param format the format whose naming, polymorphism and unknown keys the schema follows.
 * @param extension the extension that adds keywords from annotations.
 * @param limits the limits that bound the schema.
 * @return the schema in draft 2020-12.
 * @throws com.davils.kaml.schema.JsonSchemaLimitException if the schema exceeds [limits].
 * @throws IllegalArgumentException if [extension] returns a keyword the derivation sets or one of the wrong shape.
 * @since 1.1.0
 */
public inline fun <reified T> jsonSchemaOf(
    format: YamlFormat = YamlFormat.Default,
    extension: JsonSchemaExtension = JsonSchemaExtension.None,
    limits: JsonSchemaLimits = JsonSchemaLimits.Untrusted,
): JsonSchemaObject = jsonSchemaOf(
    descriptor = serializer<T>().descriptor,
    format = format,
    extension = extension,
    limits = limits,
)

/**
 * Derives the schema in draft 2020-12 of the values [format] reads with a serializer of [descriptor].
 *
 * Every class, object and sealed hierarchy becomes a definition in `$defs`, named after its serial name, and is
 * referred to with `$ref`, so recursive types work; the root refers to the definition of its type. Properties are
 * named as the naming strategy of [format] names them, every property without a default is required, the names of
 * `@YamlNames` are allowed as well, a class allows no other keys unless [format] ignores unknown keys, and the lines
 * of `@YamlComment` become the `description`. A nullable value allows `null` through `anyOf`, an enum lists its
 * names in `enum`, a list becomes an array and a map an object whose keys follow the key type. Numbers get the
 * range of their type, unsigned numbers included. A sealed or registered polymorphic type follows the polymorphism
 * of [format]: with a property, `oneOf` its subtypes, each requiring the discriminator with the name of the subtype as
 * its `const`; wrapped, `oneOf` mappings with the name of the subtype as their only key; with a tag, which a schema
 * cannot see, `anyOf` its subtypes. A contextual or open type without registered subtypes allows any value.
 *
 * @param descriptor the descriptor of the type.
 * @param format the format whose naming, polymorphism and unknown keys the schema follows.
 * @param extension the extension that adds keywords from annotations.
 * @param limits the limits that bound the schema.
 * @return the schema.
 * @throws com.davils.kaml.schema.JsonSchemaLimitException if the schema nests deeper than
 * [JsonSchemaLimits.maximumSchemaDepth] or has more nodes than [JsonSchemaLimits.maximumSchemaNodes].
 * @throws IllegalArgumentException if [extension] returns a keyword the derivation sets or one of the wrong shape.
 * @since 1.1.0
 */
public fun jsonSchemaOf(
    descriptor: SerialDescriptor,
    format: YamlFormat = YamlFormat.Default,
    extension: JsonSchemaExtension = JsonSchemaExtension.None,
    limits: JsonSchemaLimits = JsonSchemaLimits.Untrusted,
): JsonSchemaObject = DescriptorSchemas(format.configuration, extension, limits).of(descriptor)
