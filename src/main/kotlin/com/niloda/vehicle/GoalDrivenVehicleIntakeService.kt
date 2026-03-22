package com.niloda.vehicle

import arrow.core.raise.Raise
import com.niloda.GoalOrientedProcessor
import com.niloda.QuestionFormatterAgent
import com.niloda.config.AppProperties
import com.niloda.KoogExecutors
import com.niloda.ClarificationAgent
import com.niloda.InvalidResponse
import com.niloda.modelConfigFor
import com.niloda.vehicle.model.Vehicle
import com.niloda.vehicle.model.VehicleBuilder
import com.niloda.vehicle.planner.vehiclePlannerConfig

class GoalDrivenVehicleIntakeService(private val properties: AppProperties) : VehicleIntakeService {

    context(raise: Raise<InvalidResponse>)
    override suspend fun runIntake(initialState: VehicleBuilder): Vehicle {

        val promptExecutor = KoogExecutors.executorFor(properties.provider, properties.apiKey)
        val models = modelConfigFor(properties)
        val entityLabel = "vehicle"
        val processor = GoalOrientedProcessor(
            promptExecutor = promptExecutor,
            maxIterations = properties.maxIterations,
            agentName = properties.agentName,
            questionFormatterAgent = QuestionFormatterAgent(
                promptExecutor = promptExecutor,
                model = models.formatter,
                analyzeInstruction = "Analyze the 'Current vehicle state'. If specific details (like make or model) are present, use them to make the question more personal and dynamic.",
                entityLabel = entityLabel
            ),
            plannerFactory = { PlannerFactories.planner(it) },
            agentConfigFactory = { vehiclePlannerConfig(model = models.planner, maxIterations = it) },
            models = models,
            clarificationAgent = ClarificationAgent(
                promptExecutor = promptExecutor,
                model = models.clarifier,
                clarifyingInstruction = "The user's previous answer was invalid. Rephrase the question to clarify what kind of answer is expected, using the current vehicle state for context.",
                entityLabel = entityLabel
            )
        )

        return processor.run(initialState).build()
    }
}
