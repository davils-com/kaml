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

import com.davils.kaml.schema.model.JsonSchemaObject
import com.davils.kaml.schema.model.JsonSchemaType
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.types.shouldBeInstanceOf

private const val NULLABLE_CHOICES: Int = 2

class InlineDerivationTest : FunSpec({
    context("value classes") {
        test("take the schema of the value they wrap") {
            val schema = jsonSchemaOf<Credentials>()
            val name = Credentials::class.qualifiedName.orEmpty()
            val credentials = schema.defs.getValue(name).shouldBeInstanceOf<JsonSchemaObject>()
            val token = credentials.properties.getValue("token").shouldBeInstanceOf<JsonSchemaObject>()
            val backup = credentials.properties.getValue("backup").shouldBeInstanceOf<JsonSchemaObject>()

            token.types.shouldContainExactly(JsonSchemaType.String)
            backup.anyOf shouldHaveSize NULLABLE_CHOICES
        }
    }
})
