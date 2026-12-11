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

package com.davils.kaml.schema.conformance

import com.davils.kaml.schema.JsonSchemaDialect
import com.davils.kaml.schema.conformance.fixture.Suite
import com.davils.kaml.schema.conformance.fixture.SuiteDraft
import com.davils.kaml.schema.conformance.fixture.draft201909Cases
import com.davils.kaml.schema.conformance.fixture.draft202012Cases
import com.davils.kaml.schema.conformance.fixture.draft7Cases
import com.davils.kaml.schema.conformance.fixture.failuresOf
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe

private const val DRAFT_7_CASES: Int = 1_504
private const val DRAFT_2019_09_CASES: Int = 1_917
private const val DRAFT_2020_12_CASES: Int = 1_957

private val drafts: List<SuiteDraft> = listOf(
    SuiteDraft(name = "draft7", dialect = JsonSchemaDialect.Draft07, files = draft7Cases, cases = DRAFT_7_CASES),
    SuiteDraft(
        name = "draft2019-09",
        dialect = JsonSchemaDialect.Draft201909,
        files = draft201909Cases,
        cases = DRAFT_2019_09_CASES,
    ),
    SuiteDraft(
        name = "draft2020-12",
        dialect = JsonSchemaDialect.Draft202012,
        files = draft202012Cases,
        cases = DRAFT_2020_12_CASES,
    ),
)

private fun holdsEveryCase(draft: SuiteDraft) {
    Suite.casesOf(draft.files).size shouldBe draft.cases
}

class JsonSchemaTestSuiteTest : FunSpec({
    drafts.forEach { draft ->
        context(draft.name) {
            test("holds every case of the pinned copy") {
                holdsEveryCase(draft)
            }

            draft.files.forEach { file ->
                test(file.first) {
                    failuresOf(Suite.casesOf(listOf(file)), draft.dialect).shouldBeEmpty()
                }
            }
        }
    }
})
