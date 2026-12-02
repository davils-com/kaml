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

package com.davils.kaml.schema

/**
 * What a [JsonSchemaError] reports: the keyword a value fails, or why a validation could not decide.
 *
 * A code whose [isUndecided] is `true` reports that the validation stopped or skipped a keyword, for example at a
 * limit or at a pattern that cannot run in linear time. Such an error is never discarded by `anyOf`, `oneOf`, `not`
 * or `if`, so a validation that could not decide is never valid.
 *
 * @property keyword the keyword the code belongs to, such as `minimum`; it starts with `$` for the codes that report
 * an undecided validation.
 * @property isUndecided whether the code reports that the validation could not decide rather than that the value
 * fails a keyword.
 * @since 1.1.0
 */
public enum class JsonSchemaErrorCode(public val keyword: String, public val isUndecided: Boolean) {
    /**
     * The schema `false` or a subschema that is `false`, such as `additionalProperties: false`, refuses the value.
     *
     * @since 1.1.0
     */
    FalseSchema("false", isUndecided = false),

    /**
     * The value has none of the types `type` allows.
     *
     * @since 1.1.0
     */
    Type("type", isUndecided = false),

    /**
     * The value is none of the values of `enum`.
     *
     * @since 1.1.0
     */
    Enum("enum", isUndecided = false),

    /**
     * The value is not the value of `const`.
     *
     * @since 1.1.0
     */
    Const("const", isUndecided = false),

    /**
     * The number is not a multiple of `multipleOf`, computed exactly.
     *
     * @since 1.1.0
     */
    MultipleOf("multipleOf", isUndecided = false),

    /**
     * The number is above `maximum`.
     *
     * @since 1.1.0
     */
    Maximum("maximum", isUndecided = false),

    /**
     * The number is not below `exclusiveMaximum`.
     *
     * @since 1.1.0
     */
    ExclusiveMaximum("exclusiveMaximum", isUndecided = false),

    /**
     * The number is below `minimum`.
     *
     * @since 1.1.0
     */
    Minimum("minimum", isUndecided = false),

    /**
     * The number is not above `exclusiveMinimum`.
     *
     * @since 1.1.0
     */
    ExclusiveMinimum("exclusiveMinimum", isUndecided = false),

    /**
     * The text has more code points than `maxLength`.
     *
     * @since 1.1.0
     */
    MaxLength("maxLength", isUndecided = false),

    /**
     * The text has fewer code points than `minLength`.
     *
     * @since 1.1.0
     */
    MinLength("minLength", isUndecided = false),

    /**
     * The text does not match `pattern`.
     *
     * @since 1.1.0
     */
    Pattern("pattern", isUndecided = false),

    /**
     * The text is not in the `format` the schema asserts.
     *
     * @since 1.1.0
     */
    Format("format", isUndecided = false),

    /**
     * The sequence has more items than `maxItems`.
     *
     * @since 1.1.0
     */
    MaxItems("maxItems", isUndecided = false),

    /**
     * The sequence has fewer items than `minItems`.
     *
     * @since 1.1.0
     */
    MinItems("minItems", isUndecided = false),

    /**
     * The sequence holds an item twice although `uniqueItems` forbids it.
     *
     * @since 1.1.0
     */
    UniqueItems("uniqueItems", isUndecided = false),

    /**
     * Fewer items match `contains` than `minContains` asks, one unless it says otherwise.
     *
     * @since 1.1.0
     */
    Contains("contains", isUndecided = false),

    /**
     * More items match `contains` than `maxContains` allows.
     *
     * @since 1.1.0
     */
    MaxContains("maxContains", isUndecided = false),

    /**
     * The mapping has more entries than `maxProperties`.
     *
     * @since 1.1.0
     */
    MaxProperties("maxProperties", isUndecided = false),

    /**
     * The mapping has fewer entries than `minProperties`.
     *
     * @since 1.1.0
     */
    MinProperties("minProperties", isUndecided = false),

    /**
     * The mapping misses a key `required` names.
     *
     * @since 1.1.0
     */
    Required("required", isUndecided = false),

    /**
     * The mapping has a key whose dependent keys of `dependentRequired` or `dependencies` it misses.
     *
     * @since 1.1.0
     */
    DependentRequired("dependentRequired", isUndecided = false),

    /**
     * The value matches none of the schemas of `anyOf`.
     *
     * @since 1.1.0
     */
    AnyOf("anyOf", isUndecided = false),

    /**
     * The value matches none or more than one of the schemas of `oneOf`.
     *
     * @since 1.1.0
     */
    OneOf("oneOf", isUndecided = false),

    /**
     * The value matches the schema of `not`.
     *
     * @since 1.1.0
     */
    Not("not", isUndecided = false),

    /**
     * A reference that has no target in the schema, which only a meta-schema that was read for its vocabularies can
     * hold. The validation could not decide.
     *
     * @since 1.1.0
     */
    UnresolvedReference($$"$ref", isUndecided = true),

    /**
     * A pattern of `pattern` or `patternProperties` that is invalid, too large or not regular, so it was not run. The
     * validation could not decide.
     *
     * @since 1.1.0
     */
    UnsupportedPattern("pattern", isUndecided = true),

    /**
     * A limit of [JsonSchemaLimits] was reached, such as [JsonSchemaLimits.maximumEvaluationSteps]; the message names
     * it. The validation could not decide.
     *
     * @since 1.1.0
     */
    LimitExceeded($$"$limit", isUndecided = true),

    /**
     * The document of a syntax tree that was to be validated does not exist or has an error, so it was not validated.
     *
     * @since 1.1.0
     */
    UnreadableDocument($$"$document", isUndecided = true),
}
