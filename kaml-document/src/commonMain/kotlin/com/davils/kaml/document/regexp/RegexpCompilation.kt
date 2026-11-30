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
 * What [LinearRegexp.compile] made of a pattern, for the Davils libraries that build on kaml.
 *
 * @since 1.1.0
 */
@DavilsInternal
public sealed interface RegexpCompilation {
    /**
     * The pattern compiled to [regexp].
     *
     * @param regexp the compiled pattern.
     * @since 1.1.0
     */
    public class Compiled internal constructor(regexp: LinearRegexp) : RegexpCompilation {
        /**
         * The compiled pattern.
         *
         * @since 1.1.0
         */
        public val regexp: LinearRegexp = regexp

        /**
         * Returns a short description that never shows the pattern.
         *
         * @return the description.
         * @since 1.1.0
         */
        override fun toString(): String = "Compiled(size=${regexp.size})"
    }

    /**
     * The pattern is not valid in its syntax.
     *
     * @since 1.1.0
     */
    public object Invalid : RegexpCompilation {
        /**
         * Returns the name of this outcome.
         *
         * @return `Invalid`.
         * @since 1.1.0
         */
        override fun toString(): String = "Invalid"
    }

    /**
     * The pattern is valid ECMA-262 but uses a construct that is not regular, such as a back reference or a
     * lookahead, which no linear-time engine can run.
     *
     * @since 1.1.0
     */
    public object Unsupported : RegexpCompilation {
        /**
         * Returns the name of this outcome.
         *
         * @return `Unsupported`.
         * @since 1.1.0
         */
        override fun toString(): String = "Unsupported"
    }

    /**
     * The pattern is longer than its limit, nests its groups deeper than its limit, or compiles to more
     * instructions than its limit allows, for example through a large counted repetition.
     *
     * @since 1.1.0
     */
    public object TooLarge : RegexpCompilation {
        /**
         * Returns the name of this outcome.
         *
         * @return `TooLarge`.
         * @since 1.1.0
         */
        override fun toString(): String = "TooLarge"
    }
}
