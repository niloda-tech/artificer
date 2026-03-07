package com.niloda.pet.config

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.pet.PetBuilder

fun GOAPPlannerBuilder<PetBuilder>.goalPetComplete() {
    goal(
        name = "Pet record complete",
        description = "Pet has all required fields collected",
        condition = { pet -> pet.isComplete() }
    )
}
