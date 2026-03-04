package com.niloda.pet

import com.niloda.pet.builder.GenerateBuilder
import java.time.LocalDate

@GenerateBuilder
data class Schedule(
    val type: ScheduleType,
    val frequency: Frequency,
    val startDate: LocalDate
)

enum class ScheduleType {
    FEEDING,
    WALKING,
    MEDICATION,
    GROOMING,
    OTHER
}

enum class Frequency {
    DAILY,
    WEEKLY,
    MONTHLY,
    ONCE
}
