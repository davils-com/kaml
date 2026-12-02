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

package com.davils.kaml.schema.association

import com.davils.kore.core.validation.report.ValidationException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.list
import io.kotest.property.checkAll

private const val CONFIG: String = "kaml:/config"
private const val DEPLOY: String = "kaml:/deploy"
private const val OTHER: String = "kaml:/other"
private const val PIECES: Int = 12
private const val APP: String = "config/app.yaml"

class JsonSchemaAssociationsTest : FunSpec({
    val associations = jsonSchemaAssociations {
        associate(glob = "config/*.yaml", schema = CONFIG)
        associate(glob = "deploy/**/" + "*.y?ml", schema = DEPLOY)
        associate(glob = "**", schema = OTHER)
    }

    context("globs") {
        test("match a star within a directory") {
            associations.schemaFor(path = APP, text = "") shouldBe CONFIG
            associations.schemaFor(path = "config/sub/app.yaml", text = "") shouldBe OTHER
        }

        test("match any directories, none included, and a single character") {
            associations.schemaFor(path = "deploy/app.yaml", text = "") shouldBe DEPLOY
            associations.schemaFor(path = "deploy/app.yml", text = "") shouldBe OTHER
            associations.schemaFor(path = "deploy/a/b/app.yaml", text = "") shouldBe DEPLOY
            associations.schemaFor(path = "deploy/a/b/app.json", text = "") shouldBe OTHER
            associations.schemaFor(path = "deploy/a/b", text = "") shouldBe OTHER
        }

        test("match nothing past the path limit") {
            associations.schemaFor(
                path = "x".repeat(JsonSchemaAssociations.MAX_PATH_LENGTH + 1),
                text = "",
            ) shouldBe null
            associations.schemaFor(path = "x".repeat(JsonSchemaAssociations.MAX_PATH_LENGTH), text = "") shouldBe OTHER
            val single = jsonSchemaAssociations { associate(glob = "a?c", schema = CONFIG) }

            single.schemaFor(path = "a/c", text = "") shouldBe null
        }

        test("never throw for any glob and path") {
            val pieces = listOf("*", "**", "**/", "?", "/", "a", "b", ".")
            checkAll(
                genA = Arb.list(Arb.element(pieces), 1..PIECES),
                genB = Arb.list(Arb.element(pieces), 0..PIECES),
            ) { glob, path ->
                val chosen = jsonSchemaAssociations { associate(glob = glob.joinToString(""), schema = CONFIG) }
                chosen.schemaFor(path = path.joinToString(""), text = "")
            }
        }
    }

    context("modelines") {
        test("win over every glob") {
            val text = listOf(
                "",
                "# a comment",
                $$"#  yaml-language-server :  $schema=kaml:/inline  trailing",
                "key: value",
            ).joinToString(separator = "\n")

            associations.schemaFor(path = APP, text = text) shouldBe "kaml:/inline"
        }

        test("count only among the leading comments") {
            associations.schemaFor(path = APP, text = $$"key: 1\n# yaml-language-server: $schema=kaml:/late") shouldBe
                CONFIG
            associations.schemaFor(path = APP, text = $$"# yaml-language-server: $schema=") shouldBe CONFIG
            associations.schemaFor(path = APP, text = $$"# yaml-language-server $schema=kaml:/x") shouldBe CONFIG
            associations.schemaFor(path = APP, text = "# yaml-language-server: schema=kaml:/x") shouldBe CONFIG
            associations.schemaFor(path = APP, text = "# other") shouldBe CONFIG
        }
    }

    context("configuration") {
        test("refuses empty and long globs and blank schemas") {
            val exception = shouldThrow<ValidationException> {
                jsonSchemaAssociations {
                    associate(glob = "", schema = CONFIG)
                    associate(glob = "x".repeat(JsonSchemaAssociations.MAX_GLOB_LENGTH + 1), schema = CONFIG)
                    associate(glob = "a", schema = " ")
                }
            }

            exception.report.violations.map { violation -> violation.code.value }.shouldContainExactlyInAnyOrder(
                "kaml.schema.invalid-glob",
                "kaml.schema.invalid-glob",
                "kaml.schema.blank-schema",
            )
        }

        test("keeps its globs in order and never shows them") {
            associations.globs.map { (_, schema) -> schema } shouldBe listOf(CONFIG, DEPLOY, OTHER)
            associations.toString() shouldBe "JsonSchemaAssociations(globs=3)"
        }

        test("cannot change after it was built") {
            val builder = JsonSchemaAssociationsBuilder()
            builder.build()

            shouldThrow<IllegalStateException> { builder.associate(glob = "a", schema = CONFIG) }
        }
    }
})
