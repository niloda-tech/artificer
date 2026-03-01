package com.niloda.pet.cli.cli

import com.niloda.pet.application.PetIntakeServices
import com.github.ajalt.clikt.core.CliktCommand
import kotlinx.coroutines.runBlocking

class RunProcessorCommand : CliktCommand(
    name = "run"
) {
    override fun run() = runBlocking {
        val service = PetIntakeServices.fromConfig()
        val result = service.runIntake()
        echo("Pet intake complete:")
        echo(result.toString())
    }
}
