package com.niloda.pet.model

import com.niloda.builder.Builder

@Builder
data class Pet(
    val name: String,
    val species: String,
    val breed: String,
    val color: String,
    val age: Int
)