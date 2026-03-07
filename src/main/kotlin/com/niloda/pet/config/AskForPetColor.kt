package com.niloda.pet.config

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.pet.PetBuilder
import com.niloda.pet.cli.processor.PetGoalOrientedProcessor

fun GOAPPlannerBuilder<PetBuilder>.askForPetColor(processor: PetGoalOrientedProcessor) {
    action(
        name = "Ask for pet color",
        precondition = { pet -> pet.color.isNullOrBlank() },
        belief = { pet -> pet.copy(color = "set") },
        cost = { 1.0 }
    ) { _, pet -> pet.copy(color = processor.askNonBlankField("color", pet)) }
}
