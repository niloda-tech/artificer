package com.niloda.scaffold

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class IntakeSpec(
    val entity: EntitySpec,
    val fields: List<FieldSpec>,
    val cli: CliSpec
)

@Serializable
data class EntitySpec(
    val name: String,
    val label: String,
    @SerialName("package") val pkg: String,
    val systemPrompt: String,
    val agentName: String,
    val propertiesFile: String,
    val analyzeInstruction: String,
    val clarifyingInstruction: String
)

@Serializable
data class FieldSpec(
    val name: String,
    val type: String,
    val fieldLabel: String,
    val default: String,
    val validator: ValidatorSpec,
    val isNullOrBlank: String? = null
)

@Serializable
data class ValidatorSpec(
    val kind: String,
    val values: List<String>? = null,
    val errorReason: String? = null,
    val parseExpression: String? = null,
    val predicate: String? = null,
    val validationPrompt: String? = null
)

@Serializable
data class CliSpec(
    val intakeName: String
)
