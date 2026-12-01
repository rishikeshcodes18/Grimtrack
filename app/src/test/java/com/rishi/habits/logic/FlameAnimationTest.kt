package com.rishi.habits.logic

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlameAnimationTest {

    @Test
    fun zeroStreak_static() = assertFalse(flameAnimates(0, true))

    @Test
    fun animationsOff_static() = assertFalse(flameAnimates(7, false))

    @Test
    fun positiveStreakAnimationsOn_animates() = assertTrue(flameAnimates(1, true))
}
