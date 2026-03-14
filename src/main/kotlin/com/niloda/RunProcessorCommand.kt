package com.niloda

import com.github.ajalt.clikt.core.CliktCommand
import kotlinx.coroutines.runBlocking

class RunProcessorCommand<T>(
    private val intakeName: String,
    private val service: suspend () -> T,
    commandName: String = "run"
) : CliktCommand(commandName) {

    override fun run() = runBlocking {
        val result = service()
        echo("$intakeName complete:")
        echo(result.toString())
    }
}