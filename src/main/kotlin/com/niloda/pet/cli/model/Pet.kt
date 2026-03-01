package com.niloda.pet.cli.model

data class Pet(
    val name: String? = null,
    val species: String? = null,
    val breed: String? = null,
    val color: String? = null,
    val age: Int? = null
) {
    fun isComplete(): Boolean {
        return !name.isNullOrBlank() &&
            !species.isNullOrBlank() &&
            !breed.isNullOrBlank() &&
            !color.isNullOrBlank() &&
            age != null
    }
}
