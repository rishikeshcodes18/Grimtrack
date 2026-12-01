# Progress

## M0
- Step 2: added KSP 2.3.14, Room 2.8.5 (runtime, ktx, compiler), kotlinx-coroutines-test 1.11.0; ksp schemaLocation; renamed to com.rishi.habits (namespace, applicationId, 6 files moved, MainActivity import + instrumented assert updated). Files: gradle/libs.versions.toml, build.gradle.kts, app/build.gradle.kts, app/src/*/java/com/rishi/habits/**. assembleDebug + test: green.
- Step 3: created provider/HabitContract.kt (table/column/freq_type/status constants). assembleDebug: green.
- Step 4: FreqTypeTest (3 tests) then logic/FreqType.kt (enum + dayBit/weekdayMask/isScheduled). test: green.
- Step 5: StreakCalculatorTest (16 tests: plan's 15 + weekdays_todayUnscheduled_missedLastScheduledDay_breaksCurrent, added after finding a bug) then logic/StreakCalculator.kt (Streak + calculate). test: green.
- Step 6: HabitDaoTest (androidTest, 6 tests: plan's 5 + observeDoneLogsForDate) then data/HabitEntity.kt, HabitLogEntity.kt (FK cascade, unique habit_id+date), HabitDao.kt, HabitDatabase.kt. assembleDebug: green, app/schemas/com.rishi.habits.data.HabitDatabase/1.json generated. connectedDebugAndroidTest: NOT RUN (no device).
- Step 7: HabitRepositoryTest (androidTest, 5 tests) then data/HabitRepository.kt (clock injected; addHabit/updateHabit/deleteHabit/markDone/undoDone/streakFor). Compiles (assembleDebugAndroidTest green). connectedDebugAndroidTest: NOT RUN (adb devices empty).
- Step 8: ./gradlew.bat test green (20 JVM tests: Example 1, FreqType 3, StreakCalculator 16). assembleDebug green. Instrumented tests (HabitDaoTest 6, HabitRepositoryTest 5, ExampleInstrumentedTest) written but NOT RUN: no device. docs/test-report.md not written (test-runner's job).
- Step 9 (review + commit): not done, left for reviewer/owner.
- Notes: renamed files also needed MainActivity's theme import updated. Index on habit_id kept per plan though the unique (habit_id, date) index already covers it.
- Fix loop 1 (instrumented tests): gradle/libs.versions.toml coroutinesTest 1.11.0 -> 1.9.0 to match coroutines-core 1.9.0 resolved on app/androidTest classpath (NoSuchMethodError runBlockingK). test: 20/20 pass. connectedDebugAndroidTest on CPH2691: 12/12 pass.
- Fix loop 2 (review): StreakCalculatorTest +weekdays_todayScheduledNotDoneYet_keepsStreak (passed without code change), +xPerWeek_freqDaysOutOfRange_throws; StreakCalculator.kt require(freqDays in 1..7) for X_PER_WEEK. test: 22/22 pass. connectedDebugAndroidTest on CPH2691: 12/12 pass.
- Fix loop 3 (review nits 4-6): HabitRepositoryTest +streakFor_unknownHabit_returnsZero, +streakFor_skipLog_notCountedAsDone (both passed, no code change); StreakCalculatorTest +xPerWeek_acrossYearBoundary_countsBothWeeks (passed, no code change); FreqTypeTest +fromDb_unknownValue_throwsIllegalState (red, then FreqType.kt fromDb -> firstOrNull ?: error("Unknown freq_type: $value")). test --rerun-tasks: 24/24 pass. connectedDebugAndroidTest on device: 14/14 pass.
