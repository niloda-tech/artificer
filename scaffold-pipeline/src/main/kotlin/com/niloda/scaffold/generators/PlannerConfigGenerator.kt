package com.niloda.scaffold.generators

import com.niloda.scaffold.IntakeSpec

fun generatePlannerConfig(spec: IntakeSpec): String {
    val e = spec.entity
    return """
package ${e.pkg}.planner

import ai.koog.prompt.llm.LLModel
import com.niloda.plannerConfig

fun ${e.label}PlannerConfig(model: LLModel, maxIterations: Int) =
    plannerConfig(
        entityName = "${e.label}",
        systemPrompt = "${e.systemPrompt}",
        maxIterations = maxIterations,
        model = model
    )
""".trimIndent() + "\n"
}
