package com.niloda

import com.niloda.pet.builder.Buildable

/**
 * A read/write accessor for a single property of type [V] on an entity builder [T].
 *
 * Use [on] to bind a source instance and obtain a [Wither] for immutable updates.
 *
 * @param T the builder type that owns the property
 * @param V the type of the property
 * @property entityName human-readable name of the entity being built (e.g. "pet")
 * @property name human-readable label for the property (e.g. "breed")
 * @property getValue extracts [V] from an instance of [T]
 * @property setValue returns a new [T] with the property replaced by the given [V]
 * @property isNullOrBlank predicate that determines whether the current value is still missing
 */
data class Field<T, V>(
    val entityName: String,
    val name: String,
    val getValue: (T) -> V?,
    val setValue: (T, V?) -> T,
    val isNullOrBlank: (V?) -> Boolean = { it?.toString().isNullOrBlank() },
) where T: Buildable<*, T> {
    fun on(source: T): Wither<T, V> = Wither { v -> setValue(source, v) }

}