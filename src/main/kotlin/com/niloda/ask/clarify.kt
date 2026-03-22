package com.niloda.ask

import com.niloda.Clarify
import com.niloda.GoalOrientedProcessor
import com.niloda.builder.Buildable

context(processor: GoalOrientedProcessor<B>)
fun <B : Buildable<T, B>, T, V> ValidatedAskBuilder<B, T, V>.clarify(markUnresolvable: (B, String) -> B)
        : Clarify<B, T, V> =
    Clarify(
        maxIterations = 3,
        processor = processor,
        validator = validator,
        markUnresolvable = markUnresolvable,
        field = askBuilder.field
    )