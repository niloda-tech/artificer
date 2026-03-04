package com.niloda.pet.config

import ai.koog.agents.core.agent.config.AIAgentConfig
import ai.koog.agents.planner.goap.GOAPPlanner
import ai.koog.agents.planner.goap.goap
import ai.koog.prompt.dsl.prompt
import ai.koog.prompt.executor.clients.google.GoogleModels
import com.niloda.pet.cli.processor.PetGoalOrientedProcessor
import com.niloda.pet.Pet
import kotlin.reflect.typeOf

object PlannerFactories {
    fun modelFor(properties: AppProperties) = when (properties.model.lowercase()) {
        "gemini-2.5-flash", "gemini2_5flashlite" -> GoogleModels.Gemini2_5FlashLite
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
                belief = { pet -> pet.toBuilder().name("set").build() },
                cost = { 1.0 }
            ) { _, pet ->
                pet.toBuilder()
                    .name(processor.askNonBlankField("name", pet))
                    .build()
            }

            action(
                name = "Ask for pet species",
                precondition = { pet -> pet.species.isNullOrBlank() },
                belief = { pet -> pet.toBuilder().species("set").build() },
                cost = { 1.0 }
            ) { _, pet ->
                pet.toBuilder()
                    .species(processor.askNonBlankField("species", pet))
                    .build()
            }

            action(
                name = "Ask for pet breed",
                precondition = { pet -> pet.breed.isNullOrBlank() },
                belief = { pet -> pet.toBuilder().breed("set").build() },
                cost = { 1.0 }
            ) { _, pet ->
                pet.toBuilder()
                    .breed(processor.askNonBlankField("breed", pet))
                    .build()
            }

            action(
                name = "Ask for pet color",
                precondition = { pet -> pet.color.isNullOrBlank() },
                belief = { pet -> pet.toBuilder().color("set").build() },
                cost = { 1.0 }
            ) { _, pet ->
                pet.toBuilder()
                    .color(processor.askNonBlankField("color", pet))
                    .build()
            }

            action(
                name = "Ask for pet age",
                precondition = { pet -> pet.age == null },
                belief = { pet -> pet.toBuilder().age(1).build() },
                cost = { 1.0 }
            ) { _, pet ->
                pet.toBuilder()
                    .age(processor.askAge(pet))
                    .build()
            }

            goal(
                name = "Pet record complete",
                description = "Pet has all required fields collected",
                condition = { pet -> pet.isComplete() }
            )
        }
    }
}
