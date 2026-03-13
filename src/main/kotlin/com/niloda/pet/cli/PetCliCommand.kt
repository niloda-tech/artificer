package com.niloda.pet.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.subcommands

class GoalDrivenCli : CliktCommand(name = "goal-driven-cli") {
    override fun run() = Unit
}

fun createRootCommand(subcommands: List<CliktCommand>): CliktCommand =
    GoalDrivenCli()
        .subcommands(subcommands)
