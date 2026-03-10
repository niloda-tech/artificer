package com.niloda.pet.builder

interface Buildable<T, Self : Buildable<T, Self>> {
    fun isComplete(): Boolean
    fun build(): T
    fun unresolvable(fieldName: String): Self
}
