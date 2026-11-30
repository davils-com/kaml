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

@file:Suppress(
    "MaxLineLength",
    "MaximumLineLength",
    "StringLiteralDuplication",
    "StringShouldBeRawString",
)

package com.davils.kaml.schema.conformance.fixture

internal val remoteDocuments: List<Pair<String, String>> = listOf(
    "http://localhost:1234/baseUriChange/folderInteger.json" to
        $$"""{"type": "integer"}""",
    "http://localhost:1234/baseUriChangeFolder/folderInteger.json" to
        $$"""{"type": "integer"}""",
    "http://localhost:1234/baseUriChangeFolderInSubschema/folderInteger.json" to
        $$"""{"type": "integer"}""",
    "http://localhost:1234/draft2019-09/baseUriChange/folderInteger.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2019-09/schema", "type": "integer"}""",
    "http://localhost:1234/draft2019-09/baseUriChangeFolder/folderInteger.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2019-09/schema", "type": "integer"}""",
    "http://localhost:1234/draft2019-09/baseUriChangeFolderInSubschema/folderInteger.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2019-09/schema", "type": "integer"}""",
    "http://localhost:1234/draft2019-09/dependentRequired.json" to
        $$"""{"$id": "http://localhost:1234/draft2019-09/dependentRequired.json", "$schema": "https://json-schema.org/draft/2019-09/schema", "dependentRequired": {"foo": ["bar"]}}""",
    "http://localhost:1234/draft2019-09/detached-ref.json" to
        $$"""{"$id": "http://localhost:1234/draft2019-09/detached-ref.json", "$schema": "https://json-schema.org/draft/2019-09/schema", "$defs": {"foo": {"$ref": "#detached"}, "detached": {"$anchor": "detached", "type": "integer"}}}""",
    "http://localhost:1234/draft2019-09/different-id-ref-string.json" to
        $$"""{"$id": "http://localhost:1234/draft2019-09/real-id-ref-string.json", "$defs": {"bar": {"type": "string"}}, "$ref": "#/$defs/bar"}""",
    "http://localhost:1234/draft2019-09/extendible-dynamic-ref.json" to
        $$"""{"description": "extendible array", "$schema": "https://json-schema.org/draft/2019-09/schema", "$id": "http://localhost:1234/draft2019-09/extendible-dynamic-ref.json", "type": "object", "properties": {"elements": {"type": "array", "items": {"$dynamicRef": "#elements"}}}, "required": ["elements"], "additionalProperties": false, "$defs": {"elements": {"$dynamicAnchor": "elements"}}}""",
    "http://localhost:1234/draft2019-09/ignore-prefixItems.json" to
        $$"""{"$id": "http://localhost:1234/draft2019-09/ignore-prefixItems.json", "$schema": "https://json-schema.org/draft/2019-09/schema", "prefixItems": [{"type": "string"}]}""",
    "http://localhost:1234/draft2019-09/integer.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2019-09/schema", "type": "integer"}""",
    "http://localhost:1234/draft2019-09/locationIndependentIdentifier.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2019-09/schema", "$defs": {"refToInteger": {"$ref": "#foo"}, "A": {"$anchor": "foo", "type": "integer"}}}""",
    "http://localhost:1234/draft2019-09/metaschema-no-validation.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2019-09/schema", "$id": "http://localhost:1234/draft2019-09/metaschema-no-validation.json", "$vocabulary": {"https://json-schema.org/draft/2019-09/vocab/applicator": true, "https://json-schema.org/draft/2019-09/vocab/core": true}, "$recursiveAnchor": true, "allOf": [{"$ref": "https://json-schema.org/draft/2019-09/meta/applicator"}, {"$ref": "https://json-schema.org/draft/2019-09/meta/core"}]}""",
    "http://localhost:1234/draft2019-09/metaschema-optional-vocabulary.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2019-09/schema", "$id": "http://localhost:1234/draft2019-09/metaschema-optional-vocabulary.json", "$vocabulary": {"https://json-schema.org/draft/2019-09/vocab/validation": true, "https://json-schema.org/draft/2019-09/vocab/core": true, "http://localhost:1234/draft/2019-09/vocab/custom": false}, "$recursiveAnchor": true, "allOf": [{"$ref": "https://json-schema.org/draft/2019-09/meta/validation"}, {"$ref": "https://json-schema.org/draft/2019-09/meta/core"}]}""",
    "http://localhost:1234/draft2019-09/name-defs.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2019-09/schema", "$defs": {"orNull": {"anyOf": [{"type": "null"}, {"$ref": "#"}]}}, "type": "string"}""",
    "http://localhost:1234/draft2019-09/nested-absolute-ref-to-string.json" to
        $$"""{"$defs": {"bar": {"$id": "http://localhost:1234/draft2019-09/the-nested-id.json", "type": "string"}}, "$ref": "http://localhost:1234/draft2019-09/the-nested-id.json"}""",
    "http://localhost:1234/draft2019-09/nested/foo-ref-string.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2019-09/schema", "type": "object", "properties": {"foo": {"$ref": "string.json"}}}""",
    "http://localhost:1234/draft2019-09/nested/string.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2019-09/schema", "type": "string"}""",
    "http://localhost:1234/draft2019-09/ref-and-defs.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2019-09/schema", "$id": "http://localhost:1234/draft2019-09/ref-and-defs.json", "$defs": {"inner": {"properties": {"bar": {"type": "string"}}}}, "$ref": "#/$defs/inner"}""",
    "http://localhost:1234/draft2019-09/subSchemas.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2019-09/schema", "$defs": {"integer": {"type": "integer"}, "refToInteger": {"$ref": "#/$defs/integer"}}}""",
    "http://localhost:1234/draft2019-09/urn-ref-string.json" to
        $$"""{"$id": "urn:uuid:feebdaed-ffff-0000-2019-0900deadbeef", "$defs": {"bar": {"type": "string"}}, "$ref": "#/$defs/bar"}""",
    "http://localhost:1234/draft2020-12/baseUriChange/folderInteger.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2020-12/schema", "type": "integer"}""",
    "http://localhost:1234/draft2020-12/baseUriChangeFolder/folderInteger.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2020-12/schema", "type": "integer"}""",
    "http://localhost:1234/draft2020-12/baseUriChangeFolderInSubschema/folderInteger.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2020-12/schema", "type": "integer"}""",
    "http://localhost:1234/draft2020-12/detached-dynamicref.json" to
        $$"""{"$id": "http://localhost:1234/draft2020-12/detached-dynamicref.json", "$schema": "https://json-schema.org/draft/2020-12/schema", "$defs": {"foo": {"$dynamicRef": "#detached"}, "detached": {"$dynamicAnchor": "detached", "type": "integer"}}}""",
    "http://localhost:1234/draft2020-12/detached-ref.json" to
        $$"""{"$id": "http://localhost:1234/draft2020-12/detached-ref.json", "$schema": "https://json-schema.org/draft/2020-12/schema", "$defs": {"foo": {"$ref": "#detached"}, "detached": {"$anchor": "detached", "type": "integer"}}}""",
    "http://localhost:1234/draft2020-12/different-id-ref-string.json" to
        $$"""{"$id": "http://localhost:1234/draft2020-12/real-id-ref-string.json", "$defs": {"bar": {"type": "string"}}, "$ref": "#/$defs/bar"}""",
    "http://localhost:1234/draft2020-12/extendible-dynamic-ref.json" to
        $$"""{"description": "extendible array", "$schema": "https://json-schema.org/draft/2020-12/schema", "$id": "http://localhost:1234/draft2020-12/extendible-dynamic-ref.json", "type": "object", "properties": {"elements": {"type": "array", "items": {"$dynamicRef": "#elements"}}}, "required": ["elements"], "additionalProperties": false, "$defs": {"elements": {"$dynamicAnchor": "elements"}}}""",
    "http://localhost:1234/draft2020-12/format-assertion-false.json" to
        $$"""{"$id": "http://localhost:1234/draft2020-12/format-assertion-false.json", "$schema": "https://json-schema.org/draft/2020-12/schema", "$vocabulary": {"https://json-schema.org/draft/2020-12/vocab/core": true, "https://json-schema.org/draft/2020-12/vocab/format-assertion": false}, "$dynamicAnchor": "meta", "allOf": [{"$ref": "https://json-schema.org/draft/2020-12/meta/core"}, {"$ref": "https://json-schema.org/draft/2020-12/meta/format-assertion"}]}""",
    "http://localhost:1234/draft2020-12/format-assertion-true.json" to
        $$"""{"$id": "http://localhost:1234/draft2020-12/format-assertion-true.json", "$schema": "https://json-schema.org/draft/2020-12/schema", "$vocabulary": {"https://json-schema.org/draft/2020-12/vocab/core": true, "https://json-schema.org/draft/2020-12/vocab/format-assertion": true}, "$dynamicAnchor": "meta", "allOf": [{"$ref": "https://json-schema.org/draft/2020-12/meta/core"}, {"$ref": "https://json-schema.org/draft/2020-12/meta/format-assertion"}]}""",
    "http://localhost:1234/draft2020-12/integer.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2020-12/schema", "type": "integer"}""",
    "http://localhost:1234/draft2020-12/locationIndependentIdentifier.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2020-12/schema", "$defs": {"refToInteger": {"$ref": "#foo"}, "A": {"$anchor": "foo", "type": "integer"}}}""",
    "http://localhost:1234/draft2020-12/metaschema-no-validation.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2020-12/schema", "$id": "http://localhost:1234/draft2020-12/metaschema-no-validation.json", "$vocabulary": {"https://json-schema.org/draft/2020-12/vocab/applicator": true, "https://json-schema.org/draft/2020-12/vocab/core": true}, "$dynamicAnchor": "meta", "allOf": [{"$ref": "https://json-schema.org/draft/2020-12/meta/applicator"}, {"$ref": "https://json-schema.org/draft/2020-12/meta/core"}]}""",
    "http://localhost:1234/draft2020-12/metaschema-optional-vocabulary.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2020-12/schema", "$id": "http://localhost:1234/draft2020-12/metaschema-optional-vocabulary.json", "$vocabulary": {"https://json-schema.org/draft/2020-12/vocab/validation": true, "https://json-schema.org/draft/2020-12/vocab/core": true, "http://localhost:1234/draft/2020-12/vocab/custom": false}, "$dynamicAnchor": "meta", "allOf": [{"$ref": "https://json-schema.org/draft/2020-12/meta/validation"}, {"$ref": "https://json-schema.org/draft/2020-12/meta/core"}]}""",
    "http://localhost:1234/draft2020-12/name-defs.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2020-12/schema", "$defs": {"orNull": {"anyOf": [{"type": "null"}, {"$ref": "#"}]}}, "type": "string"}""",
    "http://localhost:1234/draft2020-12/nested-absolute-ref-to-string.json" to
        $$"""{"$defs": {"bar": {"$id": "http://localhost:1234/draft2020-12/the-nested-id.json", "type": "string"}}, "$ref": "http://localhost:1234/draft2020-12/the-nested-id.json"}""",
    "http://localhost:1234/draft2020-12/nested/foo-ref-string.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2020-12/schema", "type": "object", "properties": {"foo": {"$ref": "string.json"}}}""",
    "http://localhost:1234/draft2020-12/nested/string.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2020-12/schema", "type": "string"}""",
    "http://localhost:1234/draft2020-12/prefixItems.json" to
        $$"""{"$id": "http://localhost:1234/draft2020-12/prefixItems.json", "$schema": "https://json-schema.org/draft/2020-12/schema", "prefixItems": [{"type": "string"}]}""",
    "http://localhost:1234/draft2020-12/ref-and-defs.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2020-12/schema", "$id": "http://localhost:1234/draft2020-12/ref-and-defs.json", "$defs": {"inner": {"properties": {"bar": {"type": "string"}}}}, "$ref": "#/$defs/inner"}""",
    "http://localhost:1234/draft2020-12/subSchemas.json" to
        $$"""{"$schema": "https://json-schema.org/draft/2020-12/schema", "$defs": {"integer": {"type": "integer"}, "refToInteger": {"$ref": "#/$defs/integer"}}}""",
    "http://localhost:1234/draft2020-12/tree.json" to
        $$"""{"description": "tree schema, extensible", "$schema": "https://json-schema.org/draft/2020-12/schema", "$id": "http://localhost:1234/draft2020-12/tree.json", "$dynamicAnchor": "node", "type": "object", "properties": {"data": true, "children": {"type": "array", "items": {"$dynamicRef": "#node"}}}}""",
    "http://localhost:1234/draft2020-12/urn-ref-string.json" to
        $$"""{"$id": "urn:uuid:feebdaed-ffff-0000-2020-1200deadbeef", "$defs": {"bar": {"type": "string"}}, "$ref": "#/$defs/bar"}""",
    "http://localhost:1234/draft7/detached-ref.json" to
        $$"""{"$id": "http://localhost:1234/draft7/detached-ref.json", "$schema": "http://json-schema.org/draft-07/schema#", "definitions": {"foo": {"$ref": "#detached"}, "detached": {"$id": "#detached", "type": "integer"}}}""",
    "http://localhost:1234/draft7/ignore-dependentRequired.json" to
        $$"""{"$id": "http://localhost:1234/draft7/integer.json", "$schema": "http://json-schema.org/draft-07/schema#", "dependentRequired": {"foo": ["bar"]}}""",
    "http://localhost:1234/draft7/locationIndependentIdentifier.json" to
        $$"""{"definitions": {"refToInteger": {"$ref": "#foo"}, "A": {"$id": "#foo", "type": "integer"}}}""",
    "http://localhost:1234/draft7/name.json" to
        $$"""{"definitions": {"orNull": {"anyOf": [{"type": "null"}, {"$ref": "#"}]}}, "type": "string"}""",
    "http://localhost:1234/draft7/ref-and-definitions.json" to
        $$"""{"$id": "http://localhost:1234/draft7/ref-and-definitions.json", "definitions": {"inner": {"properties": {"bar": {"type": "string"}}}}, "allOf": [{"$ref": "#/definitions/inner"}]}""",
    "http://localhost:1234/draft7/subSchemas.json" to
        $$"""{"definitions": {"integer": {"type": "integer"}, "refToInteger": {"$ref": "#/definitions/integer"}}}""",
    "http://localhost:1234/integer.json" to
        $$"""{"type": "integer"}""",
    "http://localhost:1234/nested/foo-ref-string.json" to
        $$"""{"type": "object", "properties": {"foo": {"$ref": "string.json"}}}""",
    "http://localhost:1234/nested/string.json" to
        $$"""{"type": "string"}""",
)
