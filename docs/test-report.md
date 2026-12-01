# Test Report: GrimTrack Habits, Module M1

- Date: 2026-12-01
- Overall result: PASS (unit 32/32, instrumented 22/22)

## Unit tests (`./gradlew.bat test --rerun-tasks`)

- Result: PASS, 32 run, 32 passed, 0 failed, 0 errors
- Build: BUILD SUCCESSFUL (testDebugUnitTest executed, not cached)
- Failures: none

| Test class | Tests | Result |
|---|---|---|
| com.rishi.habits.ExampleUnitTest | 1 | PASS |
| com.rishi.habits.logic.FreqTypeTest | 4 | PASS |
| com.rishi.habits.logic.StreakCalculatorTest | 19 | PASS |
| com.rishi.habits.ui.today.DateTitleTest | 2 | PASS |
| com.rishi.habits.ui.today.TodayViewModelTest | 6 | PASS |

## Instrumented tests (`./gradlew.bat connectedDebugAndroidTest`)

- Device: CPH2691 - 17 (adb serial 19786a75, state `device`)
- Result: PASS, 22 run, 22 passed, 0 failed, 0 errors
- Build: BUILD SUCCESSFUL (connectedDebugAndroidTest executed); exit code file reads 0
- Result XML: `app/build/outputs/androidTest-results/connected/debug/TEST-CPH2691 - 17.xml`

| Test class | Tests | Result |
|---|---|---|
| com.rishi.habits.ExampleInstrumentedTest | 1 | PASS |
| com.rishi.habits.data.DebugSeedTest | 2 | PASS |
| com.rishi.habits.data.HabitDaoTest | 6 | PASS |
| com.rishi.habits.data.HabitRepositoryTest | 9 | PASS |
| com.rishi.habits.ui.today.TodayScreenTest | 4 | PASS |

## Notes

- The previous M0 instrumented failures (kotlinx-coroutines-test `NoSuchMethodError` on `runBlockingK$default`) do not reproduce in this run.
- No code was changed.
