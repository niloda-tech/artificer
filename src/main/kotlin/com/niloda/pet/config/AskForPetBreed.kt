package com.niloda.pet.config

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.pet.PetBuilder
import com.niloda.pet.cli.processor.PetGoalOrientedProcessor

fun GOAPPlannerBuilder<PetBuilder>.askForPetBreed(processor: PetGoalOrientedProcessor) {
    action(
        name = "Ask for pet breed",
        precondition = { pet -> pet.breed.isNullOrBlank() },
        belief = { pet -> pet.copy(breed = "set") },
        cost = { 1.0 }
    ) { _, pet -> pet.copy(breed = processor.askNonBlankField("breed", pet)) }
}
