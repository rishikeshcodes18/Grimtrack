package com.rishi.habits.ui.edit

import com.rishi.habits.data.HabitEntity
import com.rishi.habits.logic.FreqType
import com.rishi.habits.logic.weekdayMask
import com.rishi.habits.ui.theme.HabitPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.WEDNESDAY

class HabitFormTest {

    private val valid = HabitForm(name = "Read")

    @Test
    fun blankName_invalid() {
        assertFalse(valid.copy(name = "   ").isValid())
        assertTrue(valid.isValid())
    }

    @Test
    fun blankName_withDefaultName_validAndSavesDefault() {
        val blank = valid.copy(name = "  ")
        assertTrue(blank.isValid("Read"))
        assertEquals("Read", blank.toEntity("Read").name)
        assertEquals("Read", blank.applyTo(stored, "Read").name)
    }

    @Test
    fun typedName_keptOverDefaultName() {
        assertEquals("Swim", valid.copy(name = " Swim ").toEntity("Read").name)
        assertEquals("Swim", valid.copy(name = "Swim").applyTo(stored, "Gym").name)
    }

    @Test
    fun name_isTrimmedOnSave() {
        assertEquals("Read", valid.copy(name = " Read ").toEntity().name)
    }

    @Test
    fun weekdays_noDaySelected_invalid() {
        assertFalse(valid.copy(freqType = FreqType.WEEKDAYS, weekdayMask = 0).isValid())
    }

    @Test
    fun perWeek_countOutOfRange_invalid() {
        val perWeek = valid.copy(freqType = FreqType.X_PER_WEEK)
        assertFalse(perWeek.copy(perWeek = 0).isValid())
        assertFalse(perWeek.copy(perWeek = 7).isValid())
        assertTrue(perWeek.copy(perWeek = 1).isValid())
        assertTrue(perWeek.copy(perWeek = 6).isValid())
    }

    @Test
    fun withPerWeek_staysInOneToSix() {
        assertEquals(1, valid.withPerWeek(0).perWeek)
        assertEquals(6, valid.withPerWeek(7).perWeek)
    }

    @Test
    fun toEntity_daily_freqDaysZero() {
        val entity = valid.copy(weekdayMask = 5, perWeek = 4).toEntity()
        assertEquals(FreqType.DAILY.dbValue, entity.freqType)
        assertEquals(0, entity.freqDays)
    }

    @Test
    fun toEntity_weekdays_freqDaysIsMask() {
        val entity = valid.withFreqType(FreqType.WEEKDAYS).copy(weekdayMask = 0)
            .toggleDay(MONDAY).toggleDay(WEDNESDAY).toEntity()
        assertEquals("weekdays", entity.freqType)
        assertEquals(5, entity.freqDays)
    }

    @Test
    fun toEntity_perWeek_freqDaysIsCount() {
        val entity = valid.withFreqType(FreqType.X_PER_WEEK).withPerWeek(3).toEntity()
        assertEquals("x_per_week", entity.freqType)
        assertEquals(3, entity.freqDays)
    }

    @Test
    fun withFreqType_weekdaysWithoutMask_startsMonToFri() {
        assertEquals(31, valid.withFreqType(FreqType.WEEKDAYS).weekdayMask)
    }

    @Test
    fun switchType_keepsMaskAndCount_savesOnlySelected() {
        val monWed = weekdayMask(MONDAY, WEDNESDAY)
        val form = valid.withFreqType(FreqType.WEEKDAYS).copy(weekdayMask = monWed)
            .withFreqType(FreqType.X_PER_WEEK).withPerWeek(2)
            .withFreqType(FreqType.WEEKDAYS)
        assertEquals(monWed, form.weekdayMask)
        assertEquals(2, form.perWeek)
        assertEquals(0, form.withFreqType(FreqType.DAILY).toEntity().freqDays)
    }

    @Test
    fun newForm_defaultColorFromPalette() {
        assertEquals(HabitPalette.default, HabitForm().toEntity().color)
    }

    @Test
    fun toEntity_keepsChosenColorAndIcon() {
        val color = HabitPalette.colors.last()
        val entity = valid.copy(color = color, icon = "code").toEntity()
        assertEquals(color, entity.color)
        assertEquals("code", entity.icon)
    }

    // Old habit with color 0: shown with the default shade, but saved as 0 unless a colour is picked.
    @Test
    fun fromEntity_colorNotInPalette_keepsStoredValueOnSave() {
        val old = stored.copy(color = 0)
        val form = HabitForm.fromEntity(old)
        assertEquals(HabitPalette.default, HabitPalette.resolve(form.color))
        assertEquals(0, form.copy(name = "Gym 2").applyTo(old).color)
        val picked = HabitPalette.colors[4]
        assertEquals(picked, form.copy(color = picked).applyTo(old).color)
    }

    // A per-week count stored outside 1..6 (e.g. 7) loads clamped, so the form stays valid.
    @Test
    fun fromEntity_perWeekOutOfRange_clampedAndValid() {
        val seven = stored.copy(freqType = FreqType.X_PER_WEEK.dbValue, freqDays = 7)
        val form = HabitForm.fromEntity(seven)
        assertEquals(6, form.perWeek)
        assertTrue(form.isValid())
        assertEquals(1, HabitForm.fromEntity(seven.copy(freqDays = 0)).perWeek)
    }

    private val stored = HabitEntity(
        id = 9,
        name = "Gym",
        icon = "fitness_center",
        color = HabitPalette.colors[2],
        freqType = FreqType.WEEKDAYS.dbValue,
        freqDays = weekdayMask(MONDAY, WEDNESDAY),
        reminderTime = 480,
        createdAt = 111L,
        updatedAt = 222L,
        synced = true,
    )

    @Test
    fun fromEntity_roundTrip() {
        val form = HabitForm.fromEntity(stored)
        assertEquals("Gym", form.name)
        assertEquals("fitness_center", form.icon)
        assertEquals(FreqType.WEEKDAYS, form.freqType)
        assertEquals(stored.freqDays, form.weekdayMask)
        val back = form.copy(name = "Gym 2").applyTo(stored)
        assertEquals(stored.copy(name = "Gym 2"), back)
    }

    @Test
    fun applyTo_keepsSortOrder() {
        val back = valid.copy(name = "Gym 2").applyTo(stored.copy(sortOrder = 5))
        assertEquals(5, back.sortOrder)
    }
}
