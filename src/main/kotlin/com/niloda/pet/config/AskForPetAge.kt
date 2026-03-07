package com.niloda.pet.config

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.pet.PetBuilder
import com.niloda.pet.cli.processor.PetGoalOrientedProcessor

fun GOAPPlannerBuilder<PetBuilder>.askForPetAge(processor: PetGoalOrientedProcessor) {
    action(
        name = "Ask for pet age",
        precondition = { pet -> pet.age == null },
        belief = { pet -> pet.copy(age = 1) },
        cost = { 1.0 }
    ) { _, pet -> pet.copy(age = processor.askAge(pet)) }
}
