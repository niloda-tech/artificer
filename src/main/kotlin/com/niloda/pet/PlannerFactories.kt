package com.niloda.pet

import ai.koog.agents.planner.goap.GOAPPlanner
import ai.koog.agents.planner.goap.goap
import arrow.core.raise.Raise
import com.niloda.GoalOrientedProcessor
import com.niloda.InvalidResponse
import com.niloda.pet.complete.petComplete
import com.niloda.pet.model.PetBuilder
import com.niloda.pet.questions.*
import kotlin.reflect.typeOf

object PlannerFactories {

    @OptIn(ExperimentalStdlibApi::class)
    context(raise: Raise<InvalidResponse>)
    fun planner(processor: GoalOrientedProcessor<PetBuilder>): GOAPPlanner<PetBuilder> =
        goap(typeOf<PetBuilder>()) {
            with(processor) {
                askPetName()
                askPetSpecies()
                askPetBreed()
                askPetColor()
                askPetAge()
                petComplete()
            }
        }

}