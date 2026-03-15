package com.niloda

import java.util.concurrent.ConcurrentHashMap

enum class ActionOutcome { SUCCESS, CLARIFICATION, UNRESOLVABLE }

class ActionWeights(private val baseCost: Double = 1.0) {
    private val outcomes = ConcurrentHashMap<String, ActionOutcome>()
    private val dependencies = ConcurrentHashMap<String, Set<String>>() // child → parents

    fun dependsOn(child: String, vararg parents: String) {
        dependencies[child] = parents.toSet()
    }

    fun recordOutcome(actionName: String, outcome: ActionOutcome) {
        outcomes[actionName] = outcome
    }

    fun weightFor(actionName: String): Double {
        val parentOutcomes = dependencies[actionName]
            ?.mapNotNull { outcomes[it] }
            ?: return baseCost

        if (parentOutcomes.any { it == ActionOutcome.UNRESOLVABLE }) {
            return Double.MAX_VALUE
        }

        val parentPenalty = parentOutcomes.count {
            it == ActionOutcome.CLARIFICATION
        } * 0.5

        return baseCost + parentPenalty
    }
}
