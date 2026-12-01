# Test Report: GrimTrack Habits, Module M0

- Date: 2026-12-01
- Overall result: PASS

## Unit tests (`./gradlew.bat cleanTestDebugUnitTest testDebugUnitTest`)

- Result: PASS, 20 run, 20 passed, 0 failed, 0 errors, 0 skipped
- Failures: none

| Test class | Tests | Result |
|---|---|---|
| com.rishi.habits.ExampleUnitTest | 1 | PASS |
| com.rishi.habits.logic.FreqTypeTest | 3 | PASS |
| com.rishi.habits.logic.StreakCalculatorTest | 16 | PASS |

Note: a plain `./gradlew.bat test` reported the task as UP-TO-DATE (cached), so the test task was forced to re-run with `cleanTestDebugUnitTest`.

## Instrumented tests (`./gradlew.bat connectedDebugAndroidTest`)

- Result: NOT RUN
- Reason: `adb devices` listed no attached devices or emulators.

## Instrumented tests re-run (2026-12-01)

- Date: 2026-12-01
- Command: `./gradlew.bat connectedDebugAndroidTest`
- Device: CPH2691 - 17 (adb serial 19786a75, state `device`)
- Result: FAIL (1 passed, 11 failed, 0 errors, 0 skipped of 12 tests)
- Install: OK (no INSTALL_FAILED errors)
- Result XML: `app/build/outputs/androidTest-results/connected/debug/TEST-CPH2691 - 17.xml`

| Suite | Test | Result |
|---|---|---|
| com.rishi.habits.ExampleInstrumentedTest | useAppContext | PASS |
| com.rishi.habits.data.HabitDaoTest | observeActiveHabits_excludesArchived | FAIL |
| com.rishi.habits.data.HabitDaoTest | observeDoneLogsForDate_returnsOnlyThatDate | FAIL |
| com.rishi.habits.data.HabitDaoTest | insertHabit_thenGetById_returnsSameFields | FAIL |
| com.rishi.habits.data.HabitDaoTest | insertLog_sameHabitAndDateTwice_keepsOneRow | FAIL |
| com.rishi.habits.data.HabitDaoTest | deleteLog_byHabitAndDate_removesIt | FAIL |
| com.rishi.habits.data.HabitDaoTest | deleteHabit_alsoDeletesItsLogs | FAIL |
| com.rishi.habits.data.HabitRepositoryTest | markDoneThenUndo_noLogLeft | FAIL |
| com.rishi.habits.data.HabitRepositoryTest | updateHabit_setsNewUpdatedAtAndSyncedFalse | FAIL |
| com.rishi.habits.data.HabitRepositoryTest | streakFor_sevenSeededDays_returnsSeven | FAIL |
| com.rishi.habits.data.HabitRepositoryTest | markDone_writesDoneLogWithUpdatedAtAndSyncedFalse | FAIL |
| com.rishi.habits.data.HabitRepositoryTest | addHabit_setsCreatedAtUpdatedAtAndSyncedFalse | FAIL |

### Failure details

All 11 failures share the same root error (test setup in `runTest`, before test body runs):

```
java.lang.NoSuchMethodError: No static method runBlockingK$default(Lkotlin/coroutines/CoroutineContext;Lkotlin/jvm/functions/Function2;ILjava/lang/Object;)Ljava/lang/Object; in class Lkotlinx/coroutines/BuildersKt
  at kotlinx.coroutines.test.TestBuildersJvmKt.createTestResult(TestBuildersJvm.kt:10)
  at kotlinx.coroutines.test.TestBuildersKt__TestBuildersKt.runTest-8Mi8wO0(TestBuilders.kt:309)
```

Likely cause: kotlinx-coroutines-test is built against a different kotlinx-coroutines-core version than the one on the instrumented test runtime classpath (version mismatch). Not investigated further; no code was changed.
