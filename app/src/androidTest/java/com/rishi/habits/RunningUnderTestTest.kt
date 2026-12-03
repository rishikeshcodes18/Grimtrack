package com.rishi.habits

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// MainActivity asks for no permission (and stores nothing) while this is true. Checked without launching it.
@RunWith(AndroidJUnit4::class)
class RunningUnderTestTest {
    @Test
    fun instrumentationIsDetected() {
        assertTrue(runningUnderTest(InstrumentationRegistry.getInstrumentation().targetContext))
    }
}
