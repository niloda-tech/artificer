package com.niloda.pet

import arrow.core.raise.Raise
import com.niloda.GoalOrientedProcessor
import com.niloda.QuestionFormatterAgent
import com.niloda.config.AppProperties
import com.niloda.KoogExecutors
import com.niloda.ClarificationAgent
import com.niloda.InvalidResponse
import com.niloda.modelConfigFor
import com.niloda.pet.model.Pet
import com.niloda.pet.model.PetBuilder
import com.niloda.pet.planner.petPlannerConfig

/**
 * [PetIntakeService] implementation that uses a GOAP (Goal-Oriented Action Planning) agent
 * to conversationally collect pet information from the user.
 *
 * Configures a [GoalOrientedProcessor] with pet-specific actions and goals,
 * then iteratively prompts the user until all required fields on [PetBuilder] are populated.
 */
class GoalDrivenPetIntakeService(private val properties: AppProperties) : PetIntakeService {

    context(raise: Raise<InvalidResponse>)
    override suspend fun runIntake(initialState: PetBuilder): Pet {

        val promptExecutor = KoogExecutors.executorFor(properties.provider, properties.apiKey)
        val models = modelConfigFor(properties)
        val entityLabel = "pet"
        val processor = GoalOrientedProcessor(
            promptExecutor = promptExecutor,
            maxIterations = properties.maxIterations,
            agentName = properties.agentName,
            questionFormatterAgent = QuestionFormatterAgent(
                promptExecutor = promptExecutor,
                model = models.formatter,
                analyzeInstruction = "Analyze the 'Current pet state'. If specific details (like name or type) are present, use them to make the question more personal and dynamic.",
                entityLabel = entityLabel
            ),
            plannerFactory = { PlannerFactories.planner(it) },
            agentConfigFactory = { petPlannerConfig(model = models.planner, maxIterations = it) },
            models = models,
            clarificationAgent = ClarificationAgent(
                promptExecutor = promptExecutor,
                model = models.clarifier,
                clarifyingInstruction = "The user's previous answer was invalid. Rephrase the question to clarify what kind of answer is expected, using the current pet state for context.",
                entityLabel = entityLabel
            )
        )

        return processor.run(initialState).build()
    }
}
