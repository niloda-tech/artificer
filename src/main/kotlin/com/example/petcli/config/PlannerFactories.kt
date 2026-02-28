package com.example.petcli.config

import ai.koog.agents.core.agent.config.AIAgentConfig
import ai.koog.agents.planner.goap.GOAPPlanner
import ai.koog.agents.planner.goap.goap
import ai.koog.prompt.dsl.prompt
import ai.koog.prompt.executor.clients.google.GoogleModels
import com.example.petcli.processor.PetGoalOrientedProcessor
import com.example.petcli.model.Pet
import kotlin.reflect.typeOf

object PlannerFactories {
    fun modelFor(properties: AppProperties) = when (properties.model.lowercase()) {
        "gemini-2.5-flash-lite", "gemini2_5flashlite" -> GoogleModels.Gemini2_5FlashLite
        else -> GoogleModels.Gemini2_5FlashLite
    }

    fun plannerConfig(maxIterations: Int): AIAgentConfig {
        return AIAgentConfig(
            prompt = prompt("pet-intake-goap") {
                system("You are a goal-oriented pet intake planner.")
            },
            model = GoogleModels.Gemini2_5FlashLite,
            maxAgentIterations = maxIterations
        )
    }

    @OptIn(ExperimentalStdlibApi::class)
    fun planner(processor: PetGoalOrientedProcessor): GOAPPlanner<Pet> {
        return goap(
            stateType = typeOf<Pet>()
        ) {
            action(
                name = "Ask for pet name",
                precondition = { pet -> pet.name.isNullOrBlank() },
                belief = { pet -> pet.copy(name = "set") },
                cost = { 1.0 }
            ) { _, pet ->
                pet.copy(name = processor.askNonBlankField("name", pet))
            }

            action(
                name = "Ask for pet species",
                precondition = { pet -> pet.species.isNullOrBlank() },
                belief = { pet -> pet.copy(species = "set") },
                cost = { 1.0 }
            ) { _, pet ->
                pet.copy(species = processor.askNonBlankField("species", pet))
            }

            action(
                name = "Ask for pet breed",
                precondition = { pet -> pet.breed.isNullOrBlank() },
                belief = { pet -> pet.copy(breed = "set") },
                cost = { 1.0 }
            ) { _, pet ->
                pet.copy(breed = processor.askNonBlankField("breed", pet))
            }

            action(
                name = "Ask for pet color",
                precondition = { pet -> pet.color.isNullOrBlank() },
                belief = { pet -> pet.copy(color = "set") },
                cost = { 1.0 }
            ) { _, pet ->
                pet.copy(color = processor.askNonBlankField("color", pet))
            }

            action(
                name = "Ask for pet age",
                precondition = { pet -> pet.age == null },
                belief = { pet -> pet.copy(age = 1) },
                cost = { 1.0 }
            ) { _, pet ->
                pet.copy(age = processor.askAge(pet))
            }

            goal(
                name = "Pet record complete",
                description = "Pet has all required fields collected",
                condition = { pet -> pet.isComplete() }
            )
        }
    }
}
