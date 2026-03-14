package com.niloda.agent.model

import com.niloda.builder.Builder

@Builder
data class Agent(
    val name: String,
    val purpose: String,
    val tools: List<String>
)
