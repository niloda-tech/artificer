package com.niloda.pet.agentdriven

import com.niloda.pet.application.PetIntakeService
import com.niloda.pet.cli.config.AppProperties
import com.niloda.pet.cli.config.KoogExecutors
import com.niloda.pet.cli.config.PlannerFactories
import com.niloda.pet.cli.model.Pet
import com.niloda.pet.cli.processor.PetGoalOrientedProcessor

class AgentDrivenPetIntakeService(
    private val properties: AppProperties
) : PetIntakeService {
    override suspend fun runIntake(initialState: Pet): Pet {
        val promptExecutor = KoogExecutors.googleExecutor(properties.apiKey)
        val model = PlannerFactories.modelFor(properties)

        val processor = PetGoalOrientedProcessor(
            promptExecutor = promptExecutor,
            model = model,
            maxIterations = properties.maxIterations,
            agentName = properties.agentName
        )

        return processor.run(initialState)
    }
}