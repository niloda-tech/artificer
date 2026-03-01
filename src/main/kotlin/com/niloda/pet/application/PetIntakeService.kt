package com.niloda.pet.application

import com.niloda.pet.agentdriven.AgentDrivenPetIntakeService
import com.niloda.pet.cli.config.AppProperties
import com.niloda.pet.cli.model.Pet

interface PetIntakeService {
    suspend fun runIntake(initialState: Pet = Pet()): Pet
}

object PetIntakeServices {
    fun fromConfig(): PetIntakeService {
        val properties = AppProperties.load()
        return AgentDrivenPetIntakeService(properties)
    }
}
