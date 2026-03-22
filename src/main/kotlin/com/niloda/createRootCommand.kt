package com.niloda

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.subcommands

fun createRootCommand(subcommands: List<CliktCommand>): CliktCommand =
    object : CliktCommand(name = "goal-driven-cli") {
        override fun run() = Unit
    }
        .subcommands(subcommands)