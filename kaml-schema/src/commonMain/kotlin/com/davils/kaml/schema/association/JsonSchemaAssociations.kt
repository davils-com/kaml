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

package com.davils.kaml.schema.association

import com.davils.kaml.schema.JsonSchemaViolationCodes
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.collection.immutableList
import com.davils.kore.core.validation.Validatable
import com.davils.kore.core.validation.ValidationScope

/**
 * Chooses the schema of a document by its path or by a modeline in its first comments, as editors with a YAML
 * language server do, built with [jsonSchemaAssociations].
 *
 * A modeline is a comment `# yaml-language-server: $schema=<uri>` among the blank and comment lines at the start of
 * the document; it wins over every glob. A glob matches the whole path: a star matches a run of characters without a
 * slash, `?` one character other than a slash, two stars any run, and two stars followed by a slash any run of whole
 * directories, none included. Globs are
 * tried in the order they were added, and matching takes time linear in the length of the path times that of the
 * glob, so no glob or path can make it slow. Paths longer than [MAX_PATH_LENGTH] match no glob, and only the first
 * [MAX_MODELINE_LINES] lines and [MAX_MODELINE_TEXT] characters are searched for a modeline.
 *
 * The associations are immutable and safe to share between threads.
 *
 * @since 1.1.0
 */
public class JsonSchemaAssociations internal constructor(builder: JsonSchemaAssociationsBuilder) : Validatable {
    /**
     * Every glob with the URI of its schema, in the order they were added.
     *
     * @since 1.1.0
     */
    public val globs: List<Pair<String, String>> = builder.globs.immutableList()

    private val matchers: List<Pair<Globs, String>> = globs
        .filter { (glob, _) -> glob.length <= MAX_GLOB_LENGTH }
        .map { (glob, schema) -> Globs.of(glob) to schema }

    /**
     * Returns the URI of the schema of the document at [path] with [text]: that of its modeline, or that of the first
     * glob that matches [path].
     *
     * @param path the path of the document, with `/` between its segments; it may come from an attacker.
     * @param text the text of the document; it may come from an attacker.
     * @return the URI of the schema, or `null` if neither a modeline nor a glob names one.
     * @since 1.1.0
     */
    public fun schemaFor(path: String, text: String): String? {
        val modeline = Modelines.schemaOf(
            text = text,
            maximumLines = MAX_MODELINE_LINES,
            maximumLength = MAX_MODELINE_TEXT,
        )
        val admitted = path.takeIf { it.length <= MAX_PATH_LENGTH }
        val matched = admitted?.let { candidate -> matchers.firstOrNull { (glob, _) -> glob.matches(candidate) } }
        return modeline ?: matched?.second
    }

    /**
     * Checks that every glob is neither empty nor longer than [MAX_GLOB_LENGTH] and names a schema that is not blank.
     *
     * @since 1.1.0
     */
    override fun ValidationScope.validate() {
        each(::globs, globs) { (glob, schema) ->
            if (glob.isEmpty() || glob.length > MAX_GLOB_LENGTH) {
                fail(
                    INVALID_GLOB,
                    JsonSchemaViolationCodes.INVALID_GLOB,
                )
            }
            if (schema.isBlank()) fail(BLANK_SCHEMA, JsonSchemaViolationCodes.BLANK_SCHEMA)
        }
    }

    /**
     * Returns the number of globs, never the globs.
     *
     * @return a text such as `JsonSchemaAssociations(globs=2)`.
     * @since 1.1.0
     */
    override fun toString(): String = "JsonSchemaAssociations(globs=${globs.size})"

    /**
     * The bounds of the associations.
     *
     * @since 1.1.0
     */
    public companion object {
        private const val INVALID_GLOB: String = "must be a glob of 1 to MAX_GLOB_LENGTH characters"
        private const val BLANK_SCHEMA: String = "must name a schema"

        /**
         * The most characters of a glob: 1,024.
         *
         * @since 1.1.0
         */
        public const val MAX_GLOB_LENGTH: Int = 1_024

        /**
         * The most characters of a path a glob is matched against: 4,096.
         *
         * @since 1.1.0
         */
        public const val MAX_PATH_LENGTH: Int = 4_096

        /**
         * The most lines at the start of a document searched for a modeline: 64.
         *
         * @since 1.1.0
         */
        public const val MAX_MODELINE_LINES: Int = 64

        /**
         * The most characters at the start of a document searched for a modeline: 8,192.
         *
         * @since 1.1.0
         */
        public const val MAX_MODELINE_TEXT: Int = 8_192
    }
}
