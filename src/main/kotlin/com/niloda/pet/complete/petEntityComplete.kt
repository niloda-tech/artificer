package com.niloda.pet.complete

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.goalEntityComplete
import com.niloda.pet.model.PetBuilder

context(planner: GOAPPlannerBuilder<PetBuilder>)
fun petComplete() {
    goalEntityComplete("Pet")
}