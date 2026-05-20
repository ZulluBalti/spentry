package com.spentry.app.core.time

import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toLocalDateTime
import java.time.format.DateTimeFormatter

private val shortFormatter = DateTimeFormatter.ofPattern("MMM d")
private val longFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy")

fun today(): LocalDate =
    Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

fun LocalDate.formatRelative(today: LocalDate = today()): String = when (this) {
    today -> "Today"
    today.minus(1, DateTimeUnit.DAY) -> "Yesterday"
    today.plus(1, DateTimeUnit.DAY) -> "Tomorrow"
    else -> formatShortOrLong(today)
}

fun LocalDate.formatShortOrLong(today: LocalDate = today()): String {
    val java = toJavaLocalDate()
    return if (year == today.year) shortFormatter.format(java) else longFormatter.format(java)
}

fun LocalDate.formatLong(): String = longFormatter.format(toJavaLocalDate())
