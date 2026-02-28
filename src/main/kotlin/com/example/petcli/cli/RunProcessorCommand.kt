package com.example.petcli.cli

import com.example.petcli.config.AppProperties
import com.example.petcli.config.KoogExecutors
import com.example.petcli.config.PlannerFactories
import com.example.petcli.model.Pet
import com.example.petcli.processor.PetGoalOrientedProcessor
import com.github.ajalt.clikt.core.CliktCommand
import kotlinx.coroutines.runBlocking

class RunProcessorCommand : CliktCommand(
    name = "run"
) {
    override fun run() = runBlocking {
        val properties = AppProperties.load()
        val promptExecutor = KoogExecutors.googleExecutor(properties.apiKey)
        val model = PlannerFactories.modelFor(properties)

        val processor = PetGoalOrientedProcessor(
            promptExecutor = promptExecutor,
            model = model,
            maxIterations = properties.maxIterations,
            agentName = properties.agentName
        )

        val result = processor.run(Pet())
        echo("Pet intake complete:")
        echo(result.toString())
    }
}
