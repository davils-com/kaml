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

package com.davils.kaml.document.path.evaluate

import com.davils.kaml.core.node.YamlNode
import com.davils.kaml.document.internal.chargeOrFail
import com.davils.kaml.document.path.filter.FilterExpression
import com.davils.kaml.document.path.filter.FilterOperand
import com.davils.kaml.document.path.filter.FunctionArgument
import com.davils.kaml.document.path.filter.FunctionCall
import com.davils.kaml.document.path.function.ArgumentValue
import com.davils.kaml.document.path.function.FunctionContext
import com.davils.kaml.document.path.query.PathQuery
import com.davils.kore.core.annotation.DavilsInternal

internal class FilterEvaluator(
    private val paths: PathEvaluator,
    private val functions: FunctionContext,
    private val comparison: JsonComparison,
) {
    private val calling = DeepRecursiveFunction<Called, ArgumentValue> { request ->
        called(request.call, request.current)
    }

    private val testing = DeepRecursiveFunction<Test, Boolean> { test -> tested(test.expression, test.current) }

    suspend fun DeepRecursiveScope<*, *>.test(expression: FilterExpression, current: YamlNode): Boolean =
        testing.callRecursive(Test(expression = expression, current = current))

    private suspend fun DeepRecursiveScope<*, *>.tested(expression: FilterExpression, current: YamlNode): Boolean {
        functions.budget.chargeOrFail()
        return when (expression) {
            is FilterExpression.Or -> {
                expression.operands.any { test(it, current) }
            }

            is FilterExpression.And -> {
                expression.operands.all { test(it, current) }
            }

            is FilterExpression.Not -> {
                !test(expression.operand, current)
            }

            is FilterExpression.Comparison -> {
                comparison.compare(
                    left = value(expression.left, current),
                    operator = expression.operator,
                    right = value(expression.right, current),
                )
            }

            is FilterExpression.Existence -> {
                evaluated(expression.query, current).isNotEmpty()
            }

            is FilterExpression.Call -> {
                (call(expression.call, current) as ArgumentValue.Logical).isTrue
            }
        }
    }

    private suspend fun DeepRecursiveScope<*, *>.value(operand: FilterOperand, current: YamlNode): YamlNode? {
        functions.budget.chargeOrFail()
        return valueOf(operand, current)
    }

    private suspend fun DeepRecursiveScope<*, *>.valueOf(operand: FilterOperand, current: YamlNode): YamlNode? =
        when (operand) {
            is FilterOperand.Literal -> operand.value
            is FilterOperand.Query -> evaluated(operand.query, current).firstOrNull()?.node
            is FilterOperand.Call -> (call(operand.call, current) as ArgumentValue.Value).node
        }

    suspend fun DeepRecursiveScope<*, *>.call(call: FunctionCall, current: YamlNode): ArgumentValue =
        calling.callRecursive(Called(call = call, current = current))

    private suspend fun DeepRecursiveScope<*, *>.called(call: FunctionCall, current: YamlNode): ArgumentValue {
        val arguments = call.arguments.map { argument -> argumentValue(argument, current) }
        return call.function.evaluate(arguments, functions)
    }

    private suspend fun DeepRecursiveScope<*, *>.argumentValue(
        argument: FunctionArgument,
        current: YamlNode,
    ): ArgumentValue = when (argument) {
        is FunctionArgument.Value -> ArgumentValue.Value(value(argument.operand, current))
        is FunctionArgument.Nodes -> ArgumentValue.Nodes(evaluated(argument.query, current).map { it.node })
    }

    private suspend fun DeepRecursiveScope<*, *>.evaluated(query: PathQuery, current: YamlNode): List<PathMatch> =
        with(paths) { nestedEvaluation(query, current) }

    private class Test(val expression: FilterExpression, val current: YamlNode)

    private class Called(val call: FunctionCall, val current: YamlNode)
}
