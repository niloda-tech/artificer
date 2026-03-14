package com.niloda.agent

import arrow.core.raise.Raise
import com.niloda.config.AppProperties
import com.niloda.InvalidResponse
import com.niloda.agent.model.Agent
import com.niloda.agent.model.AgentBuilder

interface AgentIntakeService {
    context(raise: Raise<InvalidResponse>)
    suspend fun runIntake(initialState: AgentBuilder = AgentBuilder()): Agent

    companion object {
        fun fromConfig(): AgentIntakeService {
            val properties = AppProperties.load("agent-processor.properties")
            return GoalDrivenAgentIntakeService(properties)
        }
    }
}
