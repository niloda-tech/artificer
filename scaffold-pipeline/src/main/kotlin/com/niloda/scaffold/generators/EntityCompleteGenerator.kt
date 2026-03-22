package com.niloda.scaffold.generators

import com.niloda.scaffold.IntakeSpec

fun generateEntityComplete(spec: IntakeSpec): String {
    val e = spec.entity
    val builderName = "${e.name}Builder"
    return """
package ${e.pkg}.complete

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.goalEntityComplete
import ${e.pkg}.model.${builderName}

context(planner: GOAPPlannerBuilder<${builderName}>)
fun ${e.label}Complete() {
    goalEntityComplete("${e.name}")
}
""".trimIndent() + "\n"
}
