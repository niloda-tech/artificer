package com.niloda

fun interface ResolutionStrategy<T, P> {
    suspend fun resolve(error: InvalidResponse, userResponse: String?, currentState: T, fieldName: String): T

}

