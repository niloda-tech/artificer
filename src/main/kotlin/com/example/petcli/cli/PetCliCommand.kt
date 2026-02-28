package com.example.petcli.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.subcommands

class PetCliCommand : CliktCommand(
    name = "pet-cli"
) {
    override fun run() = Unit
}

fun createRootCommand(): CliktCommand {
    return PetCliCommand()
        .subcommands(
            RunProcessorCommand()
        )
}
