package com.rishi.habits.logic

import java.time.DayOfWeek

// Seven days in order, starting at the chosen week start.
fun weekDays(start: DayOfWeek): List<DayOfWeek> = List(7) { start.plus(it.toLong()) }
