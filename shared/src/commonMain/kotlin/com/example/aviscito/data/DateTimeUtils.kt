package com.example.aviscito.data

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

fun daysOfWeekToText(daysOfWeek: Int): String {
    val selected = dayNames.filterIndexed { i, _ -> (daysOfWeek and (1 shl i)) != 0 }
    return when {
        selected.isEmpty() -> "Never"
        selected.size == 7 -> "Every day"
        selected.size == 5 && selected == dayNames.take(5) -> "Weekdays"
        selected.size == 2 && selected == dayNames.takeLast(2) -> "Weekends"
        else -> selected.joinToString(", ")
    }
}

internal val LocalDate.weekdayBit: Int
    get() = 1 shl dayOfWeek.ordinal

internal fun observeLocalDate(
    clock: Clock = Clock.System,
    timeZone: () -> TimeZone = TimeZone::currentSystemDefault
) = flow {
    while (true) {
        emit(clock.now().toLocalDateTime(timeZone()).date)
        delay(1_000)
    }
}.distinctUntilChanged()
