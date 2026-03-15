package com.niloda.scaffold.generators

import com.niloda.scaffold.IntakeSpec

fun generateModel(spec: IntakeSpec): String {
    val e = spec.entity
    val fields = spec.fields.joinToString(",\n    ") { "val ${it.name}: ${it.type}" }
    return """
package ${e.pkg}.model

import com.niloda.builder.Builder

@Builder
data class ${e.name}(
    $fields
)
""".trimIndent() + "\n"
}
