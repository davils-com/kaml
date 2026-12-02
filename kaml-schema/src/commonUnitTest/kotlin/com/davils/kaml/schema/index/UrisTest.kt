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

package com.davils.kaml.schema.index

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

private const val BAD: String = "https://[bad"
private const val BASE: String = "https://example.com/a/b.json"

class UrisTest : FunSpec({
    context("resolution") {
        test("resolves a reference against an absolute base") {
            Uris.resolve(base = BASE, reference = "../c.json#x") shouldBe "https://example.com/c.json#x"
            Uris.resolve(base = "HTTPS://Example.com/a", reference = "") shouldBe "https://example.com/a"
        }

        test("gives nothing for a malformed base or reference") {
            Uris.resolve(base = "relative", reference = "x") shouldBe null
            Uris.resolve(base = BASE, reference = BAD) shouldBe null
            Uris.resolve(base = BAD, reference = "x") shouldBe null
        }

        test("tells absolute URIs apart") {
            Uris.isAbsolute(BASE) shouldBe true
            Uris.isAbsolute("relative") shouldBe false
            Uris.isAbsolute(BAD) shouldBe false
        }

        test("splits off the fragment") {
            Uris.withoutFragment("$BASE#frag") shouldBe BASE
            Uris.fragmentOf("$BASE#frag") shouldBe "frag"
            Uris.fragmentOf(BASE) shouldBe null
        }
    }

    context("percent-decoding") {
        test("decodes escapes of UTF-8 in either case") {
            Uris.decoded("/a%25b%c3%a9%C3%A9") shouldBe "/a%béé"
            Uris.decoded("/plain") shouldBe "/plain"
        }

        test("refuses broken escapes and invalid UTF-8") {
            Uris.decoded("%4") shouldBe null
            Uris.decoded("%G1") shouldBe null
            Uris.decoded("%1g") shouldBe null
            Uris.decoded("%FF") shouldBe null
            Uris.decoded("%") shouldBe null
            Uris.decoded("%/0") shouldBe null
            Uris.decoded("%:0") shouldBe null
            Uris.decoded("%g0") shouldBe null
            Uris.decoded("%4a%4F") shouldBe "JO"
        }
    }
})
