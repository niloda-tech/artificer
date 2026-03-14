package com.niloda

import arrow.core.getOrElse
import arrow.core.raise.either
import com.github.ajalt.clikt.core.main
import com.niloda.pet.model.Pet
import com.niloda.pet.PetIntakeService
import com.niloda.pet.cli.createRootCommand
import com.niloda.vehicle.model.Vehicle
import com.niloda.vehicle.VehicleIntakeService

fun main(args: Array<String>) {
    createRootCommand(
        listOf(
            RunProcessorCommand(
                commandName = "pet",
                intakeName = "Pet intake",
                service = {
                    either<InvalidResponse, Pet> { PetIntakeService.fromConfig().runIntake() }
                        .getOrElse { e -> throw IllegalStateException("Validation failed for ${e.fieldName}: ${e.reason}") }
                }
            ),
            RunProcessorCommand(
                commandName = "vehicle",
                intakeName = "Vehicle intake",
                service = {
                    either<InvalidResponse, Vehicle> { VehicleIntakeService.fromConfig().runIntake() }
                        .getOrElse { e -> throw IllegalStateException("Validation failed for ${e.fieldName}: ${e.reason}") }
                }
            )
        )
    ).main(args)
}

