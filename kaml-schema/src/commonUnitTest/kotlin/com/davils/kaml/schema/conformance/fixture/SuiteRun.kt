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

package com.davils.kaml.schema.conformance.fixture

import com.davils.kaml.schema.JsonSchemaDialect
import com.davils.kaml.schema.JsonSchemaReading
import com.davils.kaml.schema.jsonSchemaRegistry

internal suspend fun failuresOf(cases: List<SuiteCase>, dialect: JsonSchemaDialect): List<String> {
    val asserted = jsonSchemaRegistry {
        this.dialect = dialect
        isFormatAsserted = true
        loader = Suite.loader
    }
    val annotated = jsonSchemaRegistry {
        this.dialect = dialect
        loader = Suite.loader
    }
    return cases.filter { case -> case.key !in skipped }.mapNotNull { case ->
        val registry = asserted.takeIf { case.file.startsWith("optional/format/") } ?: annotated
        val reading = registry.load(case.schema)
        val schema = (reading as? JsonSchemaReading.Read)?.schema
        val isValid = schema?.run { validate(case.data).isValid }
        "${case.key}: expected ${case.isValid} but was ${isValid ?: reading}".takeIf { isValid != case.isValid }
    }
}
