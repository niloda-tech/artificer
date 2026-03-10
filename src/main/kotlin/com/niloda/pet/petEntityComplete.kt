package com.niloda.pet

import ai.koog.agents.planner.goap.GOAPPlannerBuilder
import com.niloda.goalEntityComplete

context(planner: GOAPPlannerBuilder<PetBuilder>)
fun petComplete() {
    goalEntityComplete("Pet")
}