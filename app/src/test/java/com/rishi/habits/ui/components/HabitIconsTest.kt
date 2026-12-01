package com.rishi.habits.ui.components

import com.rishi.habits.ui.edit.HabitForm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitIconsTest {

    @Test
    fun everyKeyHasDrawableAndLabel() {
        assertEquals(12, HabitIcons.all.size)
        assertEquals(HabitIcons.all.size, HabitIcons.all.map { it.key }.toSet().size)
        assertTrue(HabitIcons.all.all { it.drawable != 0 && it.label != 0 })
        HabitIcons.all.forEach { assertEquals(it, HabitIcons.forKey(it.key)) }
    }

    // Text is checked non-blank on device (EditHabitScreenTest).
    @Test
    fun everyIconHasDefaultName_separateFromLabel() {
        HabitIcons.all.forEach {
            assertTrue(it.defaultName != 0)
            assertTrue(it.defaultName != it.label)
        }
    }

    @Test
    fun unknownOrEmptyKey_null() {
        assertNull(HabitIcons.forKey(""))
        assertNull(HabitIcons.forKey("rocket"))
    }

    @Test
    fun formDefaultIcon_isFirstInSet() {
        assertEquals(HabitIcons.all.first().key, HabitForm.DEFAULT_ICON)
    }
}
