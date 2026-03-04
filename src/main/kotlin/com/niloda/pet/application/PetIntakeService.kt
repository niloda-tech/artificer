package com.niloda.pet.application

import com.niloda.pet.agentdriven.AgentDrivenPetIntakeService
import com.niloda.pet.config.AppProperties
import com.niloda.pet.Pet

interface PetIntakeService {
    suspend fun runIntake(initialState: Pet = Pet.builder().build()): Pet
}

object PetIntakeServices {
    fun fromConfig(): PetIntakeService {
        val properties = AppProperties.load()
        return AgentDrivenPetIntakeService(properties)
    }
}
