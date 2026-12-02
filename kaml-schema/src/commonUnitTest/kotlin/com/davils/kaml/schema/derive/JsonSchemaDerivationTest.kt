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
import com.davils.kaml.core.node.yamlScalar
import com.davils.kaml.schema.JsonSchema
import com.davils.kaml.schema.JsonSchemaLimitException
import com.davils.kaml.schema.JsonSchemaReading
import com.davils.kaml.schema.JsonSchemaRegistry
import com.davils.kaml.schema.derive.fixture.Box
import com.davils.kaml.schema.derive.fixture.Boxes
import com.davils.kaml.schema.derive.fixture.Host
import com.davils.kaml.schema.derive.fixture.Mode
import com.davils.kaml.schema.derive.fixture.Numbers
import com.davils.kaml.schema.derive.fixture.RESTART
import com.davils.kaml.schema.derive.fixture.Restarts
import com.davils.kaml.schema.derive.fixture.SERVER_NAME
import com.davils.kaml.schema.derive.fixture.Server
import com.davils.kaml.schema.derive.fixture.Shape
import com.davils.kaml.schema.derive.fixture.pluginModule
import com.davils.kaml.schema.fixture.yaml
import com.davils.kaml.schema.jsonSchemaLimits
import com.davils.kaml.schema.model.JsonSchemaBoolean
import com.davils.kaml.schema.model.JsonSchemaNumber
import com.davils.kaml.schema.model.JsonSchemaObject
import com.davils.kaml.schema.model.JsonSchemaType
import com.davils.kaml.serialization.YamlNamingStrategy
import com.davils.kaml.serialization.YamlPolymorphism
import com.davils.kaml.serialization.yamlFormat
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlin.reflect.KClass

private const val SHAPE: String = "com.davils.kaml.schema.derive.fixture.Shape"
private val shapeSubtypes: List<KClass<out Shape>> = listOf(Shape.Circle::class, Shape.Square::class, Shape.Dot::class)
private const val NUMBERS: String = "com.davils.kaml.schema.derive.fixture.Numbers"
private const val BOX: String = "com.davils.kaml.schema.derive.fixture.Box"
private const val DEPTH_LIMIT: Int = 2
private const val NODE_LIMIT: Long = 10L
private const val VALID_SERVER: String = "{host: a, secret: s, port: 80, tags: [x], labels: {a: 1}, " +
    "modes: {Fast: true}}"

private fun JsonSchemaObject.definition(name: String): JsonSchemaObject = defs.getValue(name).shouldBeInstanceOf()

private fun JsonSchemaObject.property(name: String): JsonSchemaObject = properties.getValue(name).shouldBeInstanceOf()

private fun compiled(schema: JsonSchemaObject): JsonSchema =
    (JsonSchemaRegistry.Default.read(schema) as JsonSchemaReading.Read).schema

class JsonSchemaDerivationTest : FunSpec({
    context("classes") {
        val schema = jsonSchemaOf<Server>(extension = Restarts)
        val server = schema.definition(SERVER_NAME)

        test("refers to a definition named after the serial name in draft 2020-12") {
            schema.schema shouldBe "https://json-schema.org/draft/2020-12/schema"
            schema.ref shouldBe $$"#/$defs/$$SERVER_NAME"
            server.types.shouldContainExactly(JsonSchemaType.Object)
            server.additionalProperties shouldBe JsonSchemaBoolean.FALSE
        }

        test("names properties, requires those without a default and allows their alternative names") {
            server.properties.keys.toList().shouldContainExactly(
                "host", "port", "tags", "labels", "modes", "mode", "parent", "secret", "secret-key", "renamed",
                "old-name",
            )
            server.required.shouldContainExactly("host")
            server.allOf shouldHaveSize 1
        }

        test("describes properties with their comments and the keywords of the extension") {
            val host = server.property("host")
            val port = server.property("port")

            host.description shouldBe "The host name\nof the server"
            port.extensions.getValue(RESTART) shouldBe yamlScalar(true)
            port.maximum shouldBe JsonSchemaNumber.of(Int.MAX_VALUE.toLong())
            server.extensions.getValue("x-class") shouldBe yamlScalar(SERVER_NAME)
        }

        test("derives lists, maps, enums, nullable and inline values") {
            val tags = server.property("tags")
            val labels = server.property("labels")
            val modes = server.property("modes")
            val mode = server.property("mode")
            val parent = server.property("parent")
            val secret = server.property("secret")

            tags.types.shouldContainExactly(JsonSchemaType.Array)
            val values = labels.additionalProperties.shouldBeInstanceOf<JsonSchemaObject>()

            values.types.shouldContainExactly(JsonSchemaType.Integer)
            modes.propertyNames
                .shouldBeInstanceOf<JsonSchemaObject>()
                .enum
                .orEmpty() shouldHaveSize 2
            mode.enum shouldBe listOf(yamlScalar(Mode.Fast.name), yamlScalar(Mode.Safe.name))
            parent.anyOf shouldHaveSize 2
            secret.types.shouldContainExactly(JsonSchemaType.String)
        }

        test("validates what the format reads") {
            val compiled = compiled(schema)

            compiled.validate(yaml(VALID_SERVER)).isValid shouldBe true
            compiled.validate(yaml("{host: a, secret-key: s, parent: {host: b, secret: t}}")).isValid shouldBe true
            compiled.validate(yaml("{host: a, port: 99999999999, secret: s}")).isValid shouldBe false
            compiled.validate(yaml("{host: a}")).isValid shouldBe false
            compiled.validate(yaml("{host: a, secret: s, unknown: 1}")).isValid shouldBe false
            compiled.validate(yaml("{host: a, secret: s, mode: Slow}")).isValid shouldBe false
        }

        test("follows the naming strategy and the unknown keys of the format") {
            val format = yamlFormat {
                namingStrategy = YamlNamingStrategy.KebabCase
                isUnknownKeyIgnored = true
            }
            val kebab = jsonSchemaOf<Server>(format = format).definition(SERVER_NAME)

            kebab.properties.keys.first() shouldBe "host"
            kebab.additionalProperties shouldBe null
            val numbers = jsonSchemaOf<Numbers>(
                format = format,
            ).definition(NUMBERS)
            ("unsigned-byte" in numbers.properties.keys) shouldBe true
        }
    }

    context("primitives") {
        test("give every number the range of its type") {
            val numbers = jsonSchemaOf<Numbers>().definition(NUMBERS)
            val byte = numbers.property("byte")
            val unsignedLong = numbers.property("unsignedLong")
            val char = numbers.property("char")

            byte.minimum shouldBe JsonSchemaNumber.of(Byte.MIN_VALUE.toLong())
            unsignedLong.maximum shouldBe JsonSchemaNumber.parseOrNull(ULong.MAX_VALUE.toString())
            unsignedLong.minimum shouldBe JsonSchemaNumber.of(0L)
            char.maxLength shouldBe 1L
            numbers.property("float").types.shouldContainExactly(JsonSchemaType.Number)
            numbers.property("text").anyOf shouldHaveSize 2
        }

        test("derive a schema of a primitive root") {
            jsonSchemaOf(Int.serializer().descriptor).types.shouldContainExactly(JsonSchemaType.Integer)
            jsonSchemaOf<String?>().anyOf shouldHaveSize 2
        }
    }

    context("polymorphism") {
        test("requires the discriminator of each subtype with a property") {
            val schema = jsonSchemaOf<Shape>()
            val shape = schema.definition(SHAPE)
            val compiled = compiled(schema)

            shape.oneOf shouldHaveSize shapeSubtypes.size
            compiled.validate(yaml("{type: circle, radius: 1.5}")).isValid shouldBe true
            compiled.validate(yaml("{type: dot}")).isValid shouldBe true
            compiled.validate(yaml("{type: square, side: 2, corners: [{type: dot}]}")).isValid shouldBe true
            compiled.validate(yaml("{type: square, side: -2}")).isValid shouldBe false
            compiled.validate(yaml("{type: oval}")).isValid shouldBe false
        }

        test("wraps each subtype in its name or allows any subtype for tags") {
            val wrapped = jsonSchemaOf<Shape>(format = yamlFormat { polymorphism = YamlPolymorphism.Wrapped })
            val tagged = jsonSchemaOf<Shape>(format = yamlFormat { polymorphism = YamlPolymorphism.Tag })

            compiled(wrapped).validate(yaml("{circle: {radius: 1}}")).isValid shouldBe true
            compiled(wrapped).validate(yaml("{circle: {radius: 1}, dot: {}}")).isValid shouldBe false
            compiled(tagged).validate(yaml("!circle {radius: 1}")).isValid shouldBe true
            tagged.definition(SHAPE).anyOf shouldHaveSize shapeSubtypes.size
        }

        test("uses the registered subtypes and contextual serializers of the module") {
            val format = yamlFormat { serializersModule = pluginModule }
            val host = jsonSchemaOf<Host>(format = format)
            val compiled = compiled(host)
            val bare = jsonSchemaOf<Host>().definition("com.davils.kaml.schema.derive.fixture.Host")

            compiled.validate(yaml("{plugin: {type: named, name: a}, address: x}")).isValid shouldBe true
            compiled.validate(yaml("{plugin: {type: other}, address: x}")).isValid shouldBe false
            bare.property("plugin").keywords shouldHaveSize 0
            bare.property("address").keywords shouldHaveSize 0
        }
    }

    context("definitions") {
        test("tell apart generic classes of the same serial name") {
            val boxes = jsonSchemaOf<Boxes>()

            boxes.defs.keys.toList().shouldContainExactly(
                "com.davils.kaml.schema.derive.fixture.Boxes",
                BOX,
                "$BOX-2",
            )
            compiled(boxes).validate(yaml("{numbers: {value: 1}, texts: {value: a}}")).isValid shouldBe true
            compiled(boxes).validate(yaml("{numbers: {value: a}, texts: {value: a}}")).isValid shouldBe false
        }

        test("escape the names of definitions in references") {
            Fragments.escaped("a/b~c d%é") shouldBe "a~1b~0c%20d%25%C3%A9"
        }
    }

    context("refusals") {
        test("refuse keywords the derivation sets") {
            val conflicting = object : JsonSchemaExtension {
                override fun propertyKeywords(property: JsonSchemaProperty): Map<String, YamlNode> =
                    mapOf("type" to yamlScalar("string"))
            }
            val reserved = object : JsonSchemaExtension {
                override fun classKeywords(descriptor: SerialDescriptor): Map<String, YamlNode> =
                    mapOf($$"$id" to yamlScalar("x"))
            }
            val wrongShape = object : JsonSchemaExtension {
                override fun propertyKeywords(property: JsonSchemaProperty): Map<String, YamlNode> =
                    mapOf("deprecated" to yamlScalar("yes"))
            }

            shouldThrow<IllegalArgumentException> { jsonSchemaOf<Server>(extension = conflicting) }
            shouldThrow<IllegalArgumentException> { jsonSchemaOf<Server>(extension = reserved) }
            shouldThrow<IllegalArgumentException> { jsonSchemaOf<Server>(extension = wrongShape) }
            JsonSchemaExtension.classKeywords(Int.serializer().descriptor) shouldBe emptyMap()
        }

        test("refuse a schema past its limits") {
            shouldThrow<JsonSchemaLimitException> {
                jsonSchemaOf<Shape>(limits = jsonSchemaLimits { maximumSchemaDepth = DEPTH_LIMIT })
            }.limit shouldBe "maximumSchemaDepth"
            shouldThrow<JsonSchemaLimitException> {
                jsonSchemaOf<Server>(limits = jsonSchemaLimits { maximumSchemaNodes = NODE_LIMIT })
            }.limit shouldBe "maximumSchemaNodes"
        }

        test("shows a property without its values") {
            val shown = object : JsonSchemaExtension {
                var text: String = ""

                override fun propertyKeywords(property: JsonSchemaProperty): Map<String, YamlNode> {
                    text = property.toString()
                    return emptyMap()
                }
            }
            jsonSchemaOf<Box<Int>>(extension = shown)

            shown.text shouldBe """JsonSchemaProperty(owner="$BOX", index=0, name="value")"""
        }
    }
})
