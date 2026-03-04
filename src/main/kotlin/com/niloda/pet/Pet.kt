package com.niloda.pet

import com.niloda.pet.builder.GenerateBuilder

@GenerateBuilder
data class Pet(
    val name: String,
    val species: String,
    val breed: String,
    val color: String,
    val age: Int
) {

    companion object {
        fun builder(): PetBuilder = PetBuilder()
    }
}