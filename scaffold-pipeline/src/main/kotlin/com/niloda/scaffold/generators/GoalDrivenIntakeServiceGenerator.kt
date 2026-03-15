package com.niloda.scaffold.generators

import com.niloda.scaffold.IntakeSpec

fun generateGoalDrivenIntakeService(spec: IntakeSpec): String {
    val e = spec.entity
    val builderName = "${e.name}Builder"
    return """
package ${e.pkg}

import arrow.core.raise.Raise
import com.niloda.GoalOrientedProcessor
import com.niloda.QuestionFormatterAgent
import com.niloda.config.AppProperties
import com.niloda.KoogExecutors
import com.niloda.ClarificationAgent
import com.niloda.InvalidResponse
import com.niloda.modelConfigFor
import ${e.pkg}.model.${e.name}
import ${e.pkg}.model.${e.name}Builder
import ${e.pkg}.planner.${e.label}PlannerConfig

class GoalDriven${e.name}IntakeService(private val properties: AppProperties) : ${e.name}IntakeService {

    context(raise: Raise<InvalidResponse>)
    override suspend fun runIntake(initialState: ${builderName}): ${e.name} {

        val promptExecutor = KoogExecutors.executorFor(properties.provider, properties.apiKey)
        val models = modelConfigFor(properties)
        val entityLabel = "${e.label}"
        val processor = GoalOrientedProcessor(
            promptExecutor = promptExecutor,
            maxIterations = properties.maxIterations,
            agentName = properties.agentName,
            questionFormatterAgent = QuestionFormatterAgent(
                promptExecutor = promptExecutor,
                model = models.formatter,
                analyzeInstruction = "${e.analyzeInstruction}",
                entityLabel = entityLabel
            ),
            plannerFactory = { PlannerFactories.planner(it) },
            agentConfigFactory = { ${e.label}PlannerConfig(model = models.planner, maxIterations = it) },
            models = models,
            clarificationAgent = ClarificationAgent(
                promptExecutor = promptExecutor,
                model = models.clarifier,
                clarifyingInstruction = "${e.clarifyingInstruction}",
                entityLabel = entityLabel
            )
        )

        return processor.run(initialState).build()
    }
}
""".trimIndent() + "\n"
}
