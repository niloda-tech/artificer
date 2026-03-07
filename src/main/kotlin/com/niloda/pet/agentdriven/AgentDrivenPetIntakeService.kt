package com.niloda.pet.agentdriven

import com.niloda.pet.application.PetIntakeService
import com.niloda.pet.config.AppProperties
import com.niloda.pet.config.KoogExecutors
import com.niloda.pet.Pet
import com.niloda.pet.PetBuilder
import com.niloda.pet.cli.processor.PetGoalOrientedProcessor
import com.niloda.pet.config.modelFor

class AgentDrivenPetIntakeService(
    private val properties: AppProperties
) : PetIntakeService {
    override suspend fun runIntake(initialState: PetBuilder): Pet {
        val promptExecutor = KoogExecutors.googleExecutor(properties.apiKey)
        val model = modelFor(properties)

        val processor = PetGoalOrientedProcessor(
            promptExecutor = promptExecutor,
            model = model,
            maxIterations = properties.maxIterations,
            agentName = properties.agentName
        )

        return processor.run(initialState).build()
    }
}