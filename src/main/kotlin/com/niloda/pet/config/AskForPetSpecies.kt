package com.niloda.pet.config

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.pet.PetBuilder
import com.niloda.pet.cli.processor.PetGoalOrientedProcessor

fun GOAPPlannerBuilder<PetBuilder>.askForPetSpecies(processor: PetGoalOrientedProcessor) {
    action(
        name = "Ask for pet species",
        precondition = { pet -> pet.species.isNullOrBlank() },
        belief = { pet -> pet.copy(species = "set") },
        cost = { 1.0 }
    ) { _, pet -> pet.copy(species = processor.askNonBlankField("species", pet)) }
}
