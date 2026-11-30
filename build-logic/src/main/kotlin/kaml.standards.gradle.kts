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

import java.time.Duration

plugins {
    id("kaml.base")
}

kreate {
    assurance {
        standards {
            enabled = true
            reviewEvery = Duration.ofDays(365)

            inventory {
                includes.set(setOf("*.md", "docs/**", "kaml-*/src/**"))
                excludes.set(
                    setOf(
                        "kaml-core/src/jvmUnitTest/resources/yaml-test-suite/**",
                        "kaml-schema/src/commonUnitTest/kotlin/com/davils/kaml/schema/conformance/fixture/**",
                    ),
                )
            }

            github("yaml/yaml-spec") {
                note = "YAML 1.2.2: the parser, composer and emitter and the failsafe, JSON and core schemas of kaml-core."
                tags = """^\d+\.\d+\.\d+$"""
            }
            github("yaml/yaml-test-suite") {
                note = "The conformance cases kaml-core runs on the JVM; THIRDPARTY.md pins the commit of its data branch."
                tags = """^v\d{4}-\d{2}-\d{2}$"""
            }
            document("YAML 1.1 types") {
                note = "The YAML 1.1 schema of kaml-core: booleans, sexagesimal and base 2 numbers, timestamps and merge keys."
                url = "https://yaml.org/type/"
            }
            rfc(3629) {
                note = "The strict UTF-8 decoder of YAML sources in kaml-core."
            }
            rfc(2781) {
                note = "The strict UTF-16 decoder of YAML sources in kaml-core."
            }
            rfc(3986) {
                note = "The percent-encoding of global tags that the emitter of kaml-core writes."
            }
            unicode {
                note = "General categories of I-Regexp and the safe display of text follow the tables of the platform."
            }
            rfc(6901) {
                note = "JSON Pointer of kaml-document."
            }
            rfc(6902) {
                note = "JSON Patch of kaml-document and the patches its diff writes."
            }
            rfc(7396) {
                note = "JSON Merge Patch of kaml-document."
            }
            rfc(9485) {
                note = "The linear-time I-Regexp engine behind match() and search() of JSONPath."
            }
            rfc(9535) {
                note = "JSONPath of kaml-document and the paths of a redaction."
            }
            draft("draft-bhutton-json-schema") {
                note = "JSON Schema 2020-12 core of kaml-schema: references, dynamic scopes, vocabularies, the " +
                    "applicators, the unevaluated keywords and the output formats; drafts 2019-09 and 7 as well."
            }
            draft("draft-bhutton-json-schema-validation") {
                note = "JSON Schema 2020-12 validation of kaml-schema: exact numbers, ECMA-262 patterns in linear " +
                    "time and the format assertions."
            }
            draft("draft-bhutton-relative-json-pointer") {
                note = "The format relative-json-pointer of kaml-schema."
            }
            github("json-schema-org/JSON-Schema-Test-Suite") {
                note = "The conformance cases kaml-schema runs on the JVM and on Wasm; its test resources pin the tag."
            }
            rfc(3339) {
                note = "The formats date-time, date, time and duration of kaml-schema."
            }
            rfc(1123) {
                note = "The format hostname of kaml-schema."
            }
            rfc(3492) {
                note = "Punycode, which the format hostname of kaml-schema decodes to check A-labels."
            }
            rfc(5892) {
                note = "The contextual rules of IDNA that the format hostname of kaml-schema checks."
            }
            rfc(5321) {
                note = "The format email of kaml-schema."
            }
            rfc(4291) {
                note = "The format ipv6 of kaml-schema."
            }
            rfc(9562) {
                note = "The format uuid of kaml-schema."
            }
        }
    }
}
