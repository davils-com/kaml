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

package com.davils.kaml.core.conformance

import com.davils.kaml.core.compose.EventReading
import com.davils.kaml.core.conformance.fixture.EventNotation
import com.davils.kaml.core.conformance.fixture.SuiteCases
import com.davils.kore.core.validation.violation.Severity
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe

class YamlTestSuiteTest : FunSpec({
    context("the yaml-test-suite") {
        SuiteCases.all.forEach { (val id, val name, val text = yaml, val expectedEvents = events, val isError) ->
            test("$id $name") {
                val [root, events, diagnostics] = EventReading.of(text)
                val errors = diagnostics.filter { it.severity == Severity.Error }

                root.text shouldBe text
                if (isError) errors.shouldNotBeEmpty()
                if (!isError) {
                    errors.shouldBeEmpty()
                    EventNotation.of(events) shouldBe expectedEvents.orEmpty().trimEnd()
                }
            }
        }
    }
})
