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

package com.davils.kaml.schema.format

import com.davils.kaml.schema.JsonSchemaLimits
import com.davils.kaml.schema.fixture.shouldBeSafeToShow
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.budget.WorkBudget
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll

private const val PLENTY: Long = 1_000_000L
private const val STEPS: String = "maximumEvaluationSteps"
private const val LONGEST: Int = 300
private const val LONG_LABEL: Int = 64

private const val F_DATE: String = "date"
private const val F_DATE_TIME: String = "date-time"
private const val F_DURATION: String = "duration"
private const val F_EMAIL: String = "email"
private const val F_HOSTNAME: String = "hostname"
private const val F_IPV4: String = "ipv4"
private const val F_IPV6: String = "ipv6"
private const val F_JSON_POINTER: String = "json-pointer"
private const val F_REGEX: String = "regex"
private const val F_RELATIVE_JSON_POINTER: String = "relative-json-pointer"
private const val F_TIME: String = "time"
private const val F_UNKNOWN: String = "unknown"
private const val F_URI: String = "uri"
private const val F_URI_REFERENCE: String = "uri-reference"
private const val F_UUID: String = "uuid"

private val formats = Formats(JsonSchemaLimits.Untrusted)

private fun accepts(format: String, text: String): Boolean? = formats.accepts(format, text, WorkBudget(PLENTY, STEPS))

private val validCases: List<Pair<String, String>> = listOf(
    F_DATE_TIME to "1963-06-19T08:30:06.283185Z",
    F_DATE_TIME to "1998-12-31T23:59:60Z",
    F_DATE_TIME to "1998-12-31T15:59:60.123-08:00",
    F_DATE to "2020-02-29",
    F_DATE to "2000-02-29",
    F_TIME to "08:30:06.5z",
    F_DURATION to "P4DT12H30M5S",
    F_DURATION to "P2W",
    F_EMAIL to "joe.bloggs@example.com",
    F_EMAIL to "\"joe bloggs\"@example.com",
    F_EMAIL to "joe@[127.0.0.1]",
    F_EMAIL to "joe@[IPv6:::1]",
    F_HOSTNAME to "www.example.com",
    F_HOSTNAME to "xn--4gbwdl.xn--wgbh1c",
    F_HOSTNAME to "xn--ihqwcrb4cv8a8dqg056pqjye",
    F_IPV4 to "192.168.0.1",
    F_IPV6 to "::1",
    F_IPV6 to "1:2:3:4:5:6:7:8",
    F_IPV6 to "::ffff:192.168.0.1",
    F_IPV6 to "1:2:3:4:5:6:192.168.0.1",
    F_URI to "https://example.com/a?b#c",
    F_URI_REFERENCE to "/relative",
    F_UUID to "2EB8AA08-AA98-11EA-B4AA-73B441D16380",
    F_JSON_POINTER to "/a~0b/c~1d",
    F_RELATIVE_JSON_POINTER to "0#",
    F_RELATIVE_JSON_POINTER to "12/a",
    F_REGEX to "^[a-z]+$",
    F_REGEX to "(?=lookahead)",
    F_UNKNOWN to "anything",
)

private val invalidCases: List<Pair<String, String>> = listOf(
    F_DATE_TIME to "1998-12-31T23:58:60Z",
    F_DATE_TIME to "1963-06-19 08:30:06Z",
    F_DATE_TIME to "1963-06-19T08:30:06+25:00",
    F_DATE to "2021-02-29",
    F_DATE to "1900-02-29",
    F_DATE to "2020-13-01",
    F_DATE to "20200101",
    F_TIME to "08:30:06",
    F_TIME to "08:30:06.Z",
    F_DURATION to "P1Y2D",
    F_DURATION to "PT1H1S",
    F_DURATION to "P1W1D",
    F_DURATION to "PT",
    F_DURATION to "P",
    F_DURATION to "4D",
    F_EMAIL to "\"bad\\",
    F_EMAIL to "joe@[300.0.0.1]",
    F_EMAIL to "joe..bloggs@example.com",
    F_EMAIL to "@example.com",
    F_HOSTNAME to "ab--cd.example",
    F_HOSTNAME to "xn--a",
    F_HOSTNAME to "-a.example",
    F_HOSTNAME to "a".repeat(LONG_LABEL),
    F_HOSTNAME to "",
    F_IPV4 to "192.168.0.01",
    F_IPV4 to "256.0.0.1",
    F_IPV6 to "1::2::3",
    F_IPV6 to "1:2:3:4:5:6:7:8:9",
    F_IPV6 to "12345::",
    F_IPV6 to "fe80::1%eth0",
    F_URI to "/relative",
    F_URI_REFERENCE to "\\\\WINDOWS",
    F_UUID to "2eb8aa08-aa98-11ea-b4aa-73b441d1638",
    F_UUID to "2eb8aa08aa98-11ea-b4aa-73b441d16380-",
    F_JSON_POINTER to "/a~2",
    F_JSON_POINTER to "a",
    F_RELATIVE_JSON_POINTER to "01/a",
    F_RELATIVE_JSON_POINTER to "#",
    F_REGEX to "^(abc]",
)

class FormatsTest : FunSpec({
    context("formats") {
        test("accept and refuse as their grammars say") {
            val wronglyRefused = validCases.filter { [format, text] -> accepts(format = format, text = text) != true }
            val wronglyAccepted = invalidCases.filter { [format, text] ->
                accepts(
                    format = format,
                    text = text,
                ) != false
            }

            wronglyRefused.shouldBeEmpty()
            wronglyAccepted.shouldBeEmpty()
        }

        test("stop when the budget is spent") {
            formats.accepts(name = F_DATE, text = "2020-01-01", budget = WorkBudget(1L, STEPS)) shouldBe null
            formats.shownName(F_DATE) shouldBe F_DATE
            formats.shownName("x\u0000").shouldBeSafeToShow()
        }

        test("never throw for any text") {
            checkAll(Arb.string(0..LONGEST)) { text ->
                Formats.names.forEach { name -> accepts(format = name, text = text) }
                Punycode.decoded(text)
            }
        }
    }
})
