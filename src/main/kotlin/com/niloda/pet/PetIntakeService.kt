package com.niloda.pet

import arrow.core.raise.Raise
import com.niloda.InvalidResponse
import com.niloda.config.AppProperties
import com.niloda.pet.model.Pet
import com.niloda.pet.model.PetBuilder

interface PetIntakeService {
    context(raise: Raise<InvalidResponse>)
    suspend fun runIntake(initialState: PetBuilder = PetBuilder()): Pet

    companion object {
        fun fromConfig(): PetIntakeService {
            val properties = AppProperties.load()
            return GoalDrivenPetIntakeService(properties)
        }
    }
}