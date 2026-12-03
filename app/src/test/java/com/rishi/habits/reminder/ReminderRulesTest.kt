package com.rishi.habits.reminder

import android.content.Intent
import com.rishi.habits.data.AppSettings
import com.rishi.habits.data.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class ReminderRulesTest {

    private fun follow(vararg settings: AppSettings): List<String> = runBlocking {
        val calls = mutableListOf<String>()
        flowOf(*settings).followReminder(
            onStart = { on, minutes -> calls += "start $on $minutes" },
            onChange = { on, minutes -> calls += "change $on $minutes" },
        )
        calls
    }

    @Test
    fun firstValue_isTheStart_laterValuesAreChanges() {
        val first = AppSettings()
        assertEquals(
            listOf("start true 1200", "change true 455", "change false 455"),
            follow(first, first.copy(reminderMinutes = 455), first.copy(reminderMinutes = 455, reminderOn = false)),
        )
    }

    @Test
    fun otherSettings_doNotTouchTheReminder() {
        assertEquals(listOf("start true 1200"), follow(AppSettings(), AppSettings(theme = ThemeMode.DARK)))
    }

    @Test
    fun onlyClockAndZoneChanges_replaceTheAlarm() {
        assertTrue(replacesAlarm(Intent.ACTION_TIME_CHANGED))
        assertTrue(replacesAlarm(Intent.ACTION_TIMEZONE_CHANGED))
        assertFalse(replacesAlarm(Intent.ACTION_BOOT_COMPLETED))
        assertFalse(replacesAlarm(Intent.ACTION_MY_PACKAGE_REPLACED))
    }

    @Test
    fun failedDelivery_isReported_notThrown() = runBlocking {
        val seen = mutableListOf<Exception>()
        val error = IOException("database")
        reportingFailure({ seen += it }) { throw error }
        assertEquals(listOf<Exception>(error), seen)
    }

    @Test
    fun cancellation_isRethrown_notReported() {
        val seen = mutableListOf<Exception>()
        assertThrows(CancellationException::class.java) {
            runBlocking { reportingFailure({ seen += it }) { throw CancellationException("stop") } }
        }
        assertTrue(seen.isEmpty())
    }
}
