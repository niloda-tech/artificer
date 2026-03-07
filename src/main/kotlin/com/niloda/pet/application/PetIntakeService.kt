package com.niloda.pet.application

import com.niloda.pet.agentdriven.AgentDrivenPetIntakeService
import com.niloda.pet.config.AppProperties
import com.niloda.pet.Pet
import com.niloda.pet.PetBuilder

interface PetIntakeService {
    suspend fun runIntake(initialState: PetBuilder = PetBuilder()): Pet
}

object PetIntakeServices {
    fun fromConfig(): PetIntakeService {
        val properties = AppProperties.load()
        return AgentDrivenPetIntakeService(properties)
    }
}
