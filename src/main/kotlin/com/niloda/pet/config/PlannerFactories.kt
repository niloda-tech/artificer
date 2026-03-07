package com.niloda.pet.config

import ai.koog.agents.planner.goap.GOAPPlanner
import ai.koog.agents.planner.goap.goap
import com.niloda.pet.PetBuilder
import com.niloda.pet.cli.processor.PetGoalOrientedProcessor
import kotlin.reflect.typeOf

object PlannerFactories {

    @OptIn(ExperimentalStdlibApi::class)
    fun planner(processor: PetGoalOrientedProcessor): GOAPPlanner<PetBuilder> =
        goap(typeOf<PetBuilder>()) {
            askForPetName(processor)
            askForPetSpecies(processor)
            askForPetBreed(processor)
            askForPetColor(processor)
            askForPetAge(processor)
            goalPetComplete()
        }

}
