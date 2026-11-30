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

plugins {
    id("kaml.serialization-library")
}

kreate {
    project {
        description = "JSON Schema for kaml: schemas derived from kotlinx.serialization descriptors, a typed schema " +
            "model, a validator of drafts 2020-12, 2019-09 and 07 with linear-time patterns and exact numbers, " +
            "diagnostics on the syntax tree, a registry, associations and hints."
    }
}

dependencies {
    commonMainApi(project(":kaml-core"))
    commonMainApi(project(":kaml-document"))
    commonMainApi(project(":kaml-serialization"))
    commonMainApi(libs.kotlinx.serialization.core)
}
