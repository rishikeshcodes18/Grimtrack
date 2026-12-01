# M2 Test Report

Date: 2026-12-01
Overall: PASS

## Unit tests (`./gradlew.bat test --rerun-tasks`)

Result: PASS, 82 tests, 0 failures, 0 errors, 0 skipped (9 suites)

| Suite | Tests | Result |
|---|---|---|
| com.rishi.habits.ExampleUnitTest | 1 | PASS |
| com.rishi.habits.logic.FreqTypeTest | 7 | PASS |
| com.rishi.habits.logic.StreakCalculatorTest | 20 | PASS |
| com.rishi.habits.ui.components.HabitIconsTest | 3 | PASS |
| com.rishi.habits.ui.edit.EditHabitViewModelTest | 8 | PASS |
| com.rishi.habits.ui.edit.HabitFormTest | 15 | PASS |
| com.rishi.habits.ui.theme.HabitPaletteContrastTest | 11 | PASS |
| com.rishi.habits.ui.today.DateTitleTest | 2 | PASS |
| com.rishi.habits.ui.today.TodayViewModelTest | 15 | PASS |

## Instrumented tests (`./gradlew.bat connectedDebugAndroidTest`)

Device: CPH2691 - 17 (adb serial 19786a75), connected
Result: PASS, 37 tests, 0 failures, 0 errors, 0 skipped (5 suites)

| Suite | Tests | Result |
|---|---|---|
| com.rishi.habits.ExampleInstrumentedTest | 1 | PASS |
| com.rishi.habits.data.HabitDaoTest | 6 | PASS |
| com.rishi.habits.data.HabitRepositoryTest | 12 | PASS |
| com.rishi.habits.ui.edit.EditHabitScreenTest | 9 | PASS |
| com.rishi.habits.ui.today.TodayScreenTest | 9 | PASS |

Note: DebugSeedTest was removed from the project and is not listed.

## Failures

None.
