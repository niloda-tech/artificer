package com.niloda

/**
 * A partially applied lens that returns a new copy of [T] with a field replaced by the given [V].
 */
fun interface Wither<T, V> {
    fun withValue(value: V?): T
}