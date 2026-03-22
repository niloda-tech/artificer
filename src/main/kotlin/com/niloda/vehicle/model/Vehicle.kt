package com.niloda.vehicle.model

import com.niloda.builder.Builder

@Builder
data class Vehicle(
    val make: String,
    val model: String,
    val year: Int,
    val color: String,
    val vin: String
)
