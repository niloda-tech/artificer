package com.niloda

import com.niloda.builder.Buildable

data class Field<B:Buildable<T, B>, T, V>(
    val entityName: String,
    val name: String,
    val getValue: (B) -> V?,
    val setValue: (B, V?) -> B,
    val isNullOrBlank: (V?) -> Boolean = { it?.toString().isNullOrBlank() },
) {
    fun on(source: B): Wither<B, V> = Wither { v -> setValue(source, v) }

}