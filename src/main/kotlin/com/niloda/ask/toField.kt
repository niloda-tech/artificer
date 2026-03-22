package com.niloda.ask

import com.niloda.Field
import com.niloda.builder.Buildable
import kotlin.reflect.KProperty1

fun <B: Buildable<T, B>, T, V> toField(
    property: KProperty1<B, V?>,
    entityName: String,
    setValue: (B, V?) -> B,
    name: String = property.name,
    isNullOrBlank: (V?) -> Boolean = { it?.toString().isNullOrBlank() },
) = Field(
    entityName = entityName,
    name = name,
    getValue = { property.getter(it) },
    setValue = setValue,
    isNullOrBlank = isNullOrBlank,
)