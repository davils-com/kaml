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

package com.davils.kaml.document.regexp

import com.davils.kore.core.annotation.DavilsInternal

/**
 * The syntax a [LinearRegexp] reads, for the Davils libraries that build on kaml.
 *
 * Both syntaxes compile to the same automaton, which runs in time linear in the length of the pattern times the
 * length of the subject and never backtracks.
 *
 * @since 1.1.0
 */
@DavilsInternal
public enum class RegexpSyntax {
    /**
     * I-Regexp of RFC 9485, the interoperable subset that JSONPath uses: no anchors, no shorthand classes and no
     * groups other than plain parentheses.
     *
     * @since 1.1.0
     */
    IRegexp,

    /**
     * The regular subset of the patterns of ECMA-262 with the `u` flag, as JSON Schema uses them: I-Regexp plus the
     * anchors `^` and `$`, the word boundaries `\b` and `\B`, the classes `\d`, `\w`, `\s` and their negations,
     * non-capturing and named groups, lazy quantifiers, the escapes `\f`, `\v`, `\0`, `\cX`, `\xHH`, `\uHHHH` and
     * `\u{H…}` and the general categories of `\p{…}` by their short or long names.
     *
     * Back references, lookahead, lookbehind and the scripts and binary properties of `\p{…}` other than `Any` and
     * `ASCII` are valid ECMA-262 but not regular, so they are reported as [RegexpCompilation.Unsupported] and never
     * run.
     *
     * @since 1.1.0
     */
    EcmaScript,
}
