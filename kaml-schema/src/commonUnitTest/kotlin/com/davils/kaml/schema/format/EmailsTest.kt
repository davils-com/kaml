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

package com.davils.kaml.schema.format

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

private const val ESCAPED_CONTROL: String = """"a\""" + "\u0001" + """"@example.com"""

class EmailsTest : FunSpec({
    context("quoted local parts") {
        test("allow escaped and printable characters") {
            Emails.isValid(""""a\"b"@example.com""") shouldBe true
            Emails.isValid(""""a b"@example.com""") shouldBe true
        }

        test("refuse unescaped quotes, controls and escapes of controls") {
            Emails.isValid(""""a"b"@example.com""") shouldBe false
            Emails.isValid("\"a\u0001b\"@example.com") shouldBe false
            Emails.isValid(ESCAPED_CONTROL) shouldBe false
            Emails.isValid(""""a\"@example.com""") shouldBe false
            Emails.isValid("\"@example.com") shouldBe false
        }

        test("refuse a literal that is not closed") {
            Emails.isValid("a@[127.0.0.1") shouldBe false
            Emails.isValid("a@[IPv6:zz]") shouldBe false
        }
    }
})
