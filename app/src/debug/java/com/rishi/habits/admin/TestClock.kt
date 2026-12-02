package com.rishi.habits.admin

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// Fixed test date over the real clock. override == null means the real date.
class TestClock(
    load: () -> Long?,
    private val save: (Long?) -> Unit,
    private val realToday: () -> LocalDate = LocalDate::now,
    private val realNow: () -> Instant = Instant::now,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) {
    var override: LocalDate? = load()?.let(LocalDate::ofEpochDay)
        private set

    fun today(): LocalDate = override ?: realToday()

    // Test date at the real time of day, so createdAt falls on the test date in the zone.
    fun nowMillis(): Long {
        val day = override ?: return realNow().toEpochMilli()
        val z = zone()
        return ZonedDateTime.of(day, realNow().atZone(z).toLocalTime(), z).toInstant().toEpochMilli()
    }

    // Setting the real date clears the override.
    fun set(date: LocalDate) {
        override = date.takeIf { it != realToday() }
        save(override?.toEpochDay())
    }

    fun plusDays(n: Long) = set(today().plusDays(n))

    fun reset() {
        override = null
        save(null)
    }
}

fun canToggle(date: LocalDate, today: LocalDate): Boolean = !date.isAfter(today)

fun testDateLabel(date: LocalDate, locale: Locale): String =
    "Test date: " + date.format(DateTimeFormatter.ofPattern("d MMM", locale))

// Material DatePicker gives UTC midnight millis.
fun pickerMillisToDate(millis: Long): LocalDate = LocalDate.ofEpochDay(Math.floorDiv(millis, 86_400_000L))
