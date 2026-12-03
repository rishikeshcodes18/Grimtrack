package com.rishi.habits

import android.content.Context

// True only under instrumentation: the test APK, and androidx.test with it, is then loaded into this process.
// The app itself does not depend on androidx.test, so a normal debug run gets false.
fun runningUnderTest(context: Context): Boolean = runCatching {
    Class.forName("androidx.test.platform.app.InstrumentationRegistry", false, context.classLoader)
}.isSuccess
