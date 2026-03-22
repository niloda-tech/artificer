package com.niloda.ask

import ai.koog.agents.core.agent.context.AIAgentFunctionalContext

fun interface ActionExecutor<B> {
    suspend fun execute(context: AIAgentFunctionalContext, state: B): B
}