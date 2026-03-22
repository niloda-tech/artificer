package com.niloda.appointment.model

import com.niloda.builder.Builder

@Builder
data class Appointment(
    val patientName: String,
    val doctorName: String,
    val date: String,
    val time: String,
    val reason: String
)
