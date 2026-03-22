# ADR-0010: Multi-Provider LLM Abstraction

## Status

Accepted

## Context

The system needs LLM capabilities for planning, formatting, validation, and clarification. Locking into a single provider limits flexibility for cost optimization, local development (Ollama), and provider-specific model strengths.

## Decision

Abstract LLM access through Koog's `PromptExecutor` interface. `KoogExecutors` maps a provider string to the appropriate executor, and `resolveModel` maps model names to Koog `LLModel` instances. Provider and model are configured per-domain via properties files.

Supported providers: Anthropic (Claude), Google (Gemini), Ollama (local models).

## Consequences

- Switching providers requires only a properties file change — no code modifications
- Local development uses Ollama with no API key needed
- All four agent roles within a domain share the same provider (cross-provider mixing is not supported)
- Adding a new provider requires a new executor mapping in `KoogExecutors` and model mappings in `resolveModel`
- Model name strings are provider-specific and resolved at startup
