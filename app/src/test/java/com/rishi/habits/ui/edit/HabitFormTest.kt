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

    // M3.4: a stored x_per_week row opens as Every day and saves as daily.
    @Test
    fun fromEntity_legacyPerWeek_opensAsDaily_savesDaily() {
        val legacy = stored.copy(freqType = "x_per_week", freqDays = 3, createdAt = 111L, sortOrder = 4)
        val form = HabitForm.fromEntity(legacy)
        assertEquals(FreqType.DAILY, form.freqType)
        assertEquals(0, form.weekdayMask)
        assertTrue(form.isValid())
        assertEquals("Gym", form.name)
        assertEquals("fitness_center", form.icon)
        assertEquals(legacy.color, form.color)
        val back = form.applyTo(legacy)
        assertEquals("daily", back.freqType)
        assertEquals(0, back.freqDays)
        assertEquals(legacy.id, back.id)
        assertEquals(111L, back.createdAt)
        assertEquals(4, back.sortOrder)
        assertEquals(480, back.reminderTime)
    }

    @Test
    fun toEntity_daily_freqDaysZero() {
        val entity = valid.copy(weekdayMask = 5).toEntity()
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
    fun withFreqType_weekdaysWithoutMask_startsMonToFri() {
        assertEquals(31, valid.withFreqType(FreqType.WEEKDAYS).weekdayMask)
    }

    @Test
    fun switchType_keepsMask_savesOnlySelected() {
        val monWed = weekdayMask(MONDAY, WEDNESDAY)
        val form = valid.withFreqType(FreqType.WEEKDAYS).copy(weekdayMask = monWed)
            .withFreqType(FreqType.DAILY)
            .withFreqType(FreqType.WEEKDAYS)
        assertEquals(monWed, form.weekdayMask)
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
