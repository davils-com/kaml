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

package com.davils.kaml.schema

import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.core.syntax.YamlSyntaxTree
import com.davils.kaml.document.pointer.JsonPointer
import com.davils.kaml.schema.evaluate.Evaluator
import com.davils.kaml.schema.evaluate.Visit
import com.davils.kaml.schema.hint.SchemaHints
import com.davils.kaml.schema.index.SchemaAddress
import com.davils.kaml.schema.index.SchemaIndex
import com.davils.kaml.schema.report.SyntaxDiagnostics
import com.davils.kaml.schema.report.Texts
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList

/**
 * A schema that a [JsonSchemaRegistry] read and indexed, ready to validate YAML documents.
 *
 * A validation evaluates every keyword of the schema's draft, `unevaluatedItems`, `unevaluatedProperties`,
 * `$dynamicRef` and `$recursiveRef` included, with exact arithmetic for numbers and a linear-time engine for
 * patterns, and charges its work to the [limits]: it stops at [JsonSchemaLimits.maximumEvaluationSteps], at
 * [JsonSchemaLimits.maximumEvaluationDepth] and after [JsonSchemaLimits.maximumReferenceHops] references in a row,
 * and reports such a stop as an undecided error, so no input makes it run without bound and no undecided validation is
 * valid. A pattern that is invalid, too large or not regular is never run; a validation that needs it is undecided.
 *
 * A schema is immutable and safe to share between threads; every validation keeps its own state.
 *
 * @property dialect the draft of the root of the schema.
 * @property isFormatAsserted whether `format` is asserted everywhere rather than only where a meta-schema asks for
 * the format-assertion vocabulary.
 * @property limits the limits every validation runs under.
 * @since 1.1.0
 */
public class JsonSchema internal constructor(
    private val index: SchemaIndex,
    private val root: SchemaAddress,
    public val dialect: JsonSchemaDialect,
    public val isFormatAsserted: Boolean,
    public val limits: JsonSchemaLimits,
    problems: List<JsonSchemaProblem>,
) {
    /**
     * The absolute URI of the schema, as the registry resolved it.
     *
     * @since 1.1.0
     */
    public val uri: String = root.document.uri

    /**
     * The root of the schema as it was read.
     *
     * @since 1.1.0
     */
    public val node: YamlNode = root.node

    /**
     * The problems found while the schema was read that did not refuse it, such as a pattern that cannot run in
     * linear time; a validation that reaches such a place is undecided.
     *
     * @since 1.1.0
     */
    public val problems: List<JsonSchemaProblem> = problems.immutableList()

    /**
     * Validates [instance] against this schema.
     *
     * @param instance the value to validate; it may come from an attacker.
     * @return the result, with at most [JsonSchemaLimits.maximumErrors] errors.
     * @since 1.1.0
     */
    public fun validate(instance: YamlNode): JsonSchemaResult {
        val evaluator = Evaluator(index, isFormatAsserted, limits)
        val outcome = evaluator.evaluate(
            Visit(
                address = root,
                instance = instance,
                instanceLocation = JsonPointer.ROOT,
                keywordLocation = JsonPointer.ROOT,
                dynamicScope = emptyList(),
                depth = 0,
                hops = 0,
            ),
        )
        val errors = outcome.undecided + outcome.errors
        val kept = errors.take(limits.maximumErrors)
        return JsonSchemaResult(kept, isTruncated = outcome.dropped + errors.size > kept.size)
    }

    /**
     * Validates the document at [document] of [tree] and places every error on the text of the value it is about.
     *
     * @param tree the syntax tree of the document; it may come from an attacker.
     * @param document the index of the document in the tree, from zero.
     * @return the diagnostics, empty when the document is valid, or a single one with the code
     * [JsonSchemaErrorCode.UnreadableDocument] when the document does not exist or has an error.
     * @since 1.1.0
     */
    public fun validate(tree: YamlSyntaxTree, document: Int = 0): List<JsonSchemaDiagnostic> =
        SyntaxDiagnostics(this).of(tree, document)

    /**
     * Returns what this schema says about the value at [pointer] of a document, for completion and hover.
     *
     * @param pointer the place in the document.
     * @return the hint; empty when no subschema applies there.
     * @since 1.1.0
     */
    public fun hintAt(pointer: JsonPointer): JsonSchemaHint = SchemaHints(index, limits).at(root, pointer)

    /**
     * Returns the draft and the URI of the schema.
     *
     * @return a text such as `JsonSchema(dialect=Draft202012, uri=kaml:/schema)`.
     * @since 1.1.0
     */
    override fun toString(): String = "JsonSchema(dialect=$dialect, uri=${Texts.quoted(uri)})"
}
