package com.niloda.scaffold.generators

import com.niloda.scaffold.IntakeSpec
import com.niloda.scaffold.toPascalCase

fun generatePlannerFactories(spec: IntakeSpec): String {
    val e = spec.entity
    val builderName = "${e.name}Builder"
    val questionCalls = spec.fields.joinToString("\n                ") {
        "ask${e.name}${it.name.toPascalCase()}(weights)"
    }
    return """
package ${e.pkg}

import ai.koog.agents.planner.goap.GOAPPlanner
import ai.koog.agents.planner.goap.goap
import arrow.core.raise.Raise
import com.niloda.ActionWeights
import com.niloda.GoalOrientedProcessor
import com.niloda.InvalidResponse
import ${e.pkg}.complete.${e.label}Complete
import ${e.pkg}.model.${e.name}Builder
import ${e.pkg}.questions.*
import kotlin.reflect.typeOf

object PlannerFactories {

    @OptIn(ExperimentalStdlibApi::class)
    context(raise: Raise<InvalidResponse>)
    fun planner(processor: GoalOrientedProcessor<${builderName}>): GOAPPlanner<${builderName}> {
        val weights = ActionWeights()

        return goap(typeOf<${builderName}>()) {
            with(processor) {
                $questionCalls
                ${e.label}Complete()
            }
        }
    }

}
""".trimIndent() + "\n"
}
