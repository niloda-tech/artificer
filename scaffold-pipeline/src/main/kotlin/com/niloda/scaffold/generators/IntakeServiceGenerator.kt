package com.niloda.scaffold.generators

import com.niloda.scaffold.IntakeSpec

fun generateIntakeService(spec: IntakeSpec): String {
    val e = spec.entity
    val builderName = "${e.name}Builder"
    return """
package ${e.pkg}

import arrow.core.raise.Raise
import com.niloda.config.AppProperties
import com.niloda.InvalidResponse
import ${e.pkg}.model.${e.name}
import ${e.pkg}.model.${e.name}Builder

interface ${e.name}IntakeService {
    context(raise: Raise<InvalidResponse>)
    suspend fun runIntake(initialState: ${builderName} = ${builderName}()): ${e.name}

    companion object {
        fun fromConfig(): ${e.name}IntakeService {
            val properties = AppProperties.load("${e.propertiesFile}")
            return GoalDriven${e.name}IntakeService(properties)
        }
    }
}
""".trimIndent() + "\n"
}
