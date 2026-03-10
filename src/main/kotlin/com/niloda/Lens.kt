package com.niloda

import com.niloda.pet.builder.Buildable

/**
 * A read/write accessor for a single property of type [V] on a target type [T].
 *
 * Use [on] to bind a source instance and obtain a [Wither] for immutable updates.
 *
 * @param T the type that owns the property
 * @param V the type of the property
 * @property name human-readable label for the property (e.g. "breed")
 * @property from getter — extracts [V] from an instance of [T]
 * @property set copy-setter — returns a new [T] with the property replaced by the given [V]
 */
data class Lens<B, V>(
    val name: String,
    val from: (B) -> V?,
    val set: (B, V?) -> B
    /** Creates a [Wither] by binding [source] to this lens. */
) where B: Buildable<*, B> {
    fun on(source: B): Wither<B, V> = Wither { v -> set(source, v) }
}