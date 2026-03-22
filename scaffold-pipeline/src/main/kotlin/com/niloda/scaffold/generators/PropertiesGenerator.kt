package com.niloda.scaffold.generators

import com.niloda.scaffold.IntakeSpec

fun generateProperties(spec: IntakeSpec): String {
    val e = spec.entity
    return """
processor.provider=anthropic
processor.model.planner=haiku
processor.model.formatter=haiku
processor.model.validator=haiku
processor.model.clarifier=haiku
processor.maxIterations=40
processor.agentName=${e.agentName}
""".trimIndent() + "\n"
}
