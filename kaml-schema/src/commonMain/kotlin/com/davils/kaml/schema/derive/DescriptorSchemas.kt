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

@file:OptIn(ExperimentalSerializationApi::class, DavilsInternal::class)

package com.davils.kaml.schema.derive

import com.davils.kaml.core.node.YamlEntry
import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.node.yamlMapping
import com.davils.kaml.core.node.yamlScalar
import com.davils.kaml.core.node.yamlSequence
import com.davils.kaml.schema.JsonSchemaDialect
import com.davils.kaml.schema.JsonSchemaLimitException
import com.davils.kaml.schema.JsonSchemaLimits
import com.davils.kaml.schema.JsonSchemaViolationCodes
import com.davils.kaml.schema.instance.Instances
import com.davils.kaml.schema.model.JsonSchemaObject
import com.davils.kaml.schema.model.JsonSchemaParsing
import com.davils.kaml.schema.read.ModelReader
import com.davils.kaml.serialization.YamlFormatConfiguration
import com.davils.kaml.serialization.YamlPolymorphism
import com.davils.kaml.serialization.annotation.YamlComment
import com.davils.kaml.serialization.annotation.YamlNames
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.OrderedMap
import com.davils.kore.core.text.SafeText
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.descriptors.PolymorphicKind
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.SerialKind
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.descriptors.elementDescriptors
import kotlinx.serialization.descriptors.getContextualDescriptor
import kotlinx.serialization.descriptors.getPolymorphicDescriptors

internal class DescriptorSchemas(
    private val configuration: YamlFormatConfiguration,
    private val extension: JsonSchemaExtension,
    private val limits: JsonSchemaLimits,
) {
    private val definitions = OrderedMap<String, YamlNode>()
    private val signatures = OrderedMap<String, String>()

    fun of(descriptor: SerialDescriptor): JsonSchemaObject {
        val root = schemaOf(descriptor, depth = 0)
        val defined = (DEFS to mapping(definitions.entries)).takeIf { definitions.size > 0 }
        val members = buildList {
            add(SCHEMA to yamlScalar(JsonSchemaDialect.Draft202012.uri))
            addAll(membersOf(root))
            addAll(listOfNotNull(defined))
        }
        return when (val parsing = ModelReader(limits).read(mapping(members))) {
            is JsonSchemaParsing.Parsed -> parsing.schema as JsonSchemaObject
            is JsonSchemaParsing.Failed -> throw failureOf(parsing)
        }
    }

    private fun failureOf(parsing: JsonSchemaParsing.Failed): RuntimeException {
        val codes = parsing.problems.map { problem -> problem.code }
        val limit = NODES.takeIf { JsonSchemaViolationCodes.TOO_MANY_NODES in codes }
            ?: DEPTH.takeIf { JsonSchemaViolationCodes.TOO_DEEP in codes }
        return limit?.let(::JsonSchemaLimitException)
            ?: IllegalArgumentException("An extension returned a keyword of the wrong shape: ${parsing.problems}")
    }

    private fun schemaOf(descriptor: SerialDescriptor, depth: Int): YamlNode {
        if (depth > limits.maximumSchemaDepth) throw JsonSchemaLimitException(DEPTH)
        val plain = plainSchemaOf(descriptor, depth)
        if (!descriptor.isNullable) return plain
        return mapping(listOf(ANY_OF to yamlSequence(listOf(plain, mapping(listOf(TYPE to yamlScalar(NULL)))))))
    }

    private fun plainSchemaOf(descriptor: SerialDescriptor, depth: Int): YamlNode {
        if (descriptor.isInline) return inlineOf(descriptor, depth)
        return when (val kind = descriptor.kind) {
            is PrimitiveKind -> {
                mapping(Primitives.of(kind))
            }

            SerialKind.ENUM -> {
                enumOf(descriptor)
            }

            StructureKind.CLASS, StructureKind.OBJECT -> {
                referenced(descriptor) { classOf(descriptor, emptyList(), depth) }
            }

            StructureKind.LIST -> {
                mapping(listOf(TYPE to yamlScalar(ARRAY), ITEMS to element(descriptor, 0, depth)))
            }

            StructureKind.MAP -> {
                mapOf(descriptor, depth)
            }

            PolymorphicKind.SEALED -> {
                referenced(descriptor) { polymorphic(sealedSubclasses(descriptor), depth) }
            }

            PolymorphicKind.OPEN -> {
                openOf(descriptor, depth)
            }

            SerialKind.CONTEXTUAL -> {
                contextualOf(descriptor, depth)
            }
        }
    }

    private fun inlineOf(descriptor: SerialDescriptor, depth: Int): YamlNode {
        val unsigned = Primitives.unsignedOf(descriptor.serialName)
        if (unsigned != null) return mapping(unsigned)
        return element(descriptor, 0, depth)
    }

    private fun element(descriptor: SerialDescriptor, index: Int, depth: Int): YamlNode =
        schemaOf(descriptor.getElementDescriptor(index), depth + 1)

    private fun enumOf(descriptor: SerialDescriptor): YamlNode {
        val names = (0 until descriptor.elementsCount).map { index -> yamlScalar(descriptor.getElementName(index)) }
        return mapping(listOf(ENUM to yamlSequence(names)))
    }

    private fun mapOf(descriptor: SerialDescriptor, depth: Int): YamlNode {
        val key = descriptor.getElementDescriptor(0)
        val names = (enumOf(key) as YamlNode.Mapping).takeIf { key.kind == SerialKind.ENUM }
        val members = listOf(TYPE to yamlScalar(OBJECT), ADDITIONAL_PROPERTIES to element(descriptor, 1, depth))
        return mapping(members + listOfNotNull(names?.let { found -> PROPERTY_NAMES to found }))
    }

    private fun referenced(descriptor: SerialDescriptor, build: () -> YamlNode): YamlNode {
        val signature = signatureOf(descriptor)
        val name = signatures[signature] ?: defined(descriptor, signature, build)
        return mapping(listOf(REF to yamlScalar("#/$DEFS/" + Fragments.escaped(name))))
    }

    private fun defined(descriptor: SerialDescriptor, signature: String, build: () -> YamlNode): String {
        val serialName = descriptor.serialName.removeSuffix("?")
        var name = serialName
        var suffix = 1
        while (name in definitions) {
            suffix++
            name = "$serialName-$suffix"
        }
        signatures[signature] = name
        definitions[name] = mapping(emptyList())
        definitions[name] = build()
        return name
    }

    private fun signatureOf(descriptor: SerialDescriptor): String {
        val elements = descriptor.elementDescriptors.joinToString(",") { element -> element.serialName }
        return descriptor.serialName.removeSuffix("?") + "(" + elements + ")" + descriptor.kind
    }

    private fun classOf(descriptor: SerialDescriptor, extra: List<Pair<String, YamlNode>>, depth: Int): YamlNode {
        val properties = (0 until descriptor.elementsCount).map { index -> propertyOf(descriptor, index, depth) }
        val required = extra.map { [name, _] -> name } +
            properties.filter { [_, aliases, isRequired] -> isRequired && aliases.isEmpty() }.map(
                DerivedProperty::name,
            )
        val alternatives = properties.filter { [_, aliases, isRequired] -> isRequired && aliases.isNotEmpty() }
        val members = listOfNotNull(
            TYPE to yamlScalar(OBJECT),
            PROPERTIES to mapping(extra + properties.flatMap(DerivedProperty::entries)),
            (REQUIRED to yamlSequence(required.map(::yamlScalar))).takeIf { required.isNotEmpty() },
            (ALL_OF to yamlSequence(alternatives.map(::requirementOf))).takeIf { alternatives.isNotEmpty() },
            (ADDITIONAL_PROPERTIES to yamlScalar(false)).takeIf { !configuration.isUnknownKeyIgnored },
        )
        return mapping(merged(members, extension.classKeywords(descriptor)))
    }

    private fun propertyOf(descriptor: SerialDescriptor, index: Int, depth: Int): DerivedProperty {
        val name = configuration.namingStrategy.nameOf(descriptor, index, descriptor.getElementName(index))
        val element = descriptor.getElementDescriptor(index)
        val annotations = descriptor.getElementAnnotations(index)
        val isOptional = descriptor.isElementOptional(index)
        val schema = membersOf(schemaOf(element, depth + 1))
        val comment = annotations.filterIsInstance<YamlComment>().firstOrNull()
        val described = comment?.let { found -> DESCRIPTION to yamlScalar(found.lines.joinToString("\n")) }
        val property = JsonSchemaProperty(
            owner = descriptor,
            index = index,
            name = name,
            descriptor = element,
            isOptional = isOptional,
            annotations = annotations,
        )
        val node = mapping(merged(schema + listOfNotNull(described), extension.propertyKeywords(property)))
        val aliases = annotations.filterIsInstance<YamlNames>().flatMap { names -> names.names.asList() }
        return DerivedProperty(name = name, aliases = aliases, isRequired = !isOptional, schema = node)
    }

    private fun requirementOf(property: DerivedProperty): YamlNode {
        val names = listOf(property.name) + property.aliases
        val choices = names.map { name -> mapping(listOf(REQUIRED to yamlSequence(listOf(yamlScalar(name))))) }
        return mapping(listOf(ANY_OF to yamlSequence(choices)))
    }

    private fun merged(base: List<Pair<String, YamlNode>>, added: Map<String, YamlNode>): List<Pair<String, YamlNode>> {
        val taken = base.map { [keyword, _] -> keyword }.toSet()
        val refused = added.keys.filter { keyword -> keyword in taken || keyword.startsWith("$") }
        require(refused.isEmpty()) {
            "An extension returned keywords the derivation sets: ${refused.joinToString { SafeText.quoted(it) }}"
        }
        return base + added.toList()
    }

    private fun polymorphic(subclasses: List<SerialDescriptor>, depth: Int): YamlNode {
        if (subclasses.isEmpty()) return yamlScalar(false)
        return when (configuration.polymorphism) {
            YamlPolymorphism.Property -> choice(ONE_OF, subclasses.map { subclass -> discriminated(subclass, depth) })
            YamlPolymorphism.Tag -> choice(ANY_OF, subclasses.map { subclass -> bodyOf(subclass, emptyList(), depth) })
            YamlPolymorphism.Wrapped -> choice(ONE_OF, subclasses.map { subclass -> wrapped(subclass, depth) })
        }
    }

    private fun choice(keyword: String, schemas: List<YamlNode>): YamlNode = mapping(
        listOf(keyword to yamlSequence(schemas)),
    )

    private fun discriminated(subclass: SerialDescriptor, depth: Int): YamlNode {
        val constant = mapping(listOf(CONST to yamlScalar(subclass.serialName)))
        return bodyOf(subclass, listOf(configuration.classDiscriminator to constant), depth)
    }

    private fun wrapped(subclass: SerialDescriptor, depth: Int): YamlNode {
        val name = subclass.serialName
        return mapping(
            listOf(
                TYPE to yamlScalar(OBJECT),
                PROPERTIES to mapping(listOf(name to bodyOf(subclass, emptyList(), depth))),
                REQUIRED to yamlSequence(listOf(yamlScalar(name))),
                ADDITIONAL_PROPERTIES to yamlScalar(false),
            ),
        )
    }

    private fun bodyOf(subclass: SerialDescriptor, extra: List<Pair<String, YamlNode>>, depth: Int): YamlNode {
        val isClass = subclass.kind == StructureKind.CLASS || subclass.kind == StructureKind.OBJECT
        if (!isClass) return schemaOf(subclass, depth + 1)
        return classOf(subclass, extra, depth + 1)
    }

    private fun sealedSubclasses(descriptor: SerialDescriptor): List<SerialDescriptor> =
        descriptor.getElementDescriptor(1).elementDescriptors.toList()

    private fun openOf(descriptor: SerialDescriptor, depth: Int): YamlNode {
        val subclasses = configuration.serializersModule.getPolymorphicDescriptors(descriptor)
        if (subclasses.isEmpty()) return mapping(emptyList())
        return referenced(descriptor) { polymorphic(subclasses, depth) }
    }

    private fun contextualOf(descriptor: SerialDescriptor, depth: Int): YamlNode {
        val resolved = configuration.serializersModule.getContextualDescriptor(descriptor)
            ?: return mapping(emptyList())
        return schemaOf(resolved, depth + 1)
    }

    private fun membersOf(schema: YamlNode): List<Pair<String, YamlNode>> {
        val mapping = schema as? YamlNode.Mapping ?: return listOf(NOT to mapping(emptyList()))
        return Instances.membersOf(mapping).map { [name, value] -> name to value }
    }

    private companion object {
        const val SCHEMA: String = $$"$schema"
        const val DEFS: String = $$"$defs"
        const val REF: String = $$"$ref"
        const val TYPE: String = "type"
        const val OBJECT: String = "object"
        const val ARRAY: String = "array"
        const val NULL: String = "null"
        const val ITEMS: String = "items"
        const val ENUM: String = "enum"
        const val CONST: String = "const"
        const val NOT: String = "not"
        const val ANY_OF: String = "anyOf"
        const val ONE_OF: String = "oneOf"
        const val ALL_OF: String = "allOf"
        const val PROPERTIES: String = "properties"
        const val REQUIRED: String = "required"
        const val DESCRIPTION: String = "description"
        const val PROPERTY_NAMES: String = "propertyNames"
        const val ADDITIONAL_PROPERTIES: String = "additionalProperties"
        const val NODES: String = "maximumSchemaNodes"
        const val DEPTH: String = "maximumSchemaDepth"
    }
}

private fun mapping(members: List<Pair<String, YamlNode>>): YamlNode.Mapping =
    yamlMapping(members.map { [key, value] -> YamlEntry(yamlScalar(key), value) })
