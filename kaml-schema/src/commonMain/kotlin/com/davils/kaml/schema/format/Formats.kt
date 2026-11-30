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

package com.davils.kaml.schema.format

import com.davils.kaml.document.regexp.LinearRegexp
import com.davils.kaml.document.regexp.RegexpCompilation
import com.davils.kaml.document.regexp.RegexpSyntax
import com.davils.kaml.schema.JsonSchemaLimits
import com.davils.kore.core.annotation.DavilsInternal
import com.davils.kore.core.budget.WorkBudget
import com.davils.kore.core.text.SafeText

private const val STEPS_PER_CHARACTER: Long = 4L

internal class Formats(private val limits: JsonSchemaLimits) {
    private val checks: Map<String, (String) -> Boolean> = mapOf(
        "date-time" to DateTimes::isDateTime,
        "date" to DateTimes::isDate,
        "time" to DateTimes::isTime,
        "duration" to Durations::isValid,
        "email" to Emails::isValid,
        "hostname" to Hostnames::isValid,
        "ipv4" to IpAddresses::isIpv4,
        "ipv6" to IpAddresses::isIpv6,
        "uri" to UriFormats::isUri,
        "uri-reference" to UriFormats::isUriReference,
        "uuid" to Identifiers::isUuid,
        "json-pointer" to Identifiers::isJsonPointer,
        "relative-json-pointer" to Identifiers::isRelativeJsonPointer,
        "regex" to ::isRegex,
    )

    fun accepts(name: String, text: String, budget: WorkBudget): Boolean? {
        val check = checks[name] ?: return true
        val isCharged = budget.tryCharge(text.length * STEPS_PER_CHARACTER + 1L)
        return check.takeIf { isCharged }?.invoke(text)
    }

    fun shownName(name: String): String = name.takeIf { it in checks } ?: SafeText.quoted(name)

    private fun isRegex(text: String): Boolean {
        val compilation = LinearRegexp.compile(
            pattern = text,
            syntax = RegexpSyntax.EcmaScript,
            maximumLength = limits.maximumRegexpLength,
            maximumSize = limits.maximumRegexpSize,
            maximumDepth = limits.maximumSchemaDepth,
        )
        return compilation != RegexpCompilation.Invalid
    }

    companion object {
        val names: Set<String> = setOf(
            "date-time", "date", "time", "duration", "email", "hostname", "ipv4", "ipv6", "uri", "uri-reference",
            "uuid", "json-pointer", "relative-json-pointer", "regex",
        )
    }
}
