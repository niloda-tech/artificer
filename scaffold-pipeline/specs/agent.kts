#!/usr/bin/env kotlin

data class Agent(
    val name: String,
    val purpose: String,
    val tools: List<String>
)