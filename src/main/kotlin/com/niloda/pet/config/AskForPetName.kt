package com.niloda.pet.config

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.pet.PetBuilder
import com.niloda.pet.cli.processor.PetGoalOrientedProcessor

fun GOAPPlannerBuilder<PetBuilder>.askForPetName(processor: PetGoalOrientedProcessor) {
    action(
        name = "Ask for pet name",
        precondition = { pet -> pet.name.isNullOrBlank() },
        belief = { pet -> pet.copy(name = "set") },
        cost = { 1.0 }
    ) { _, pet -> pet.copy(name = processor.askNonBlankField("name", pet)) }
}
