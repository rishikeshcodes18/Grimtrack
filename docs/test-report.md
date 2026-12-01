# M3 Test Report (after review fixes)

Date: 2026-12-01
Overall: PASS

## Unit tests, laptop (`./gradlew.bat test --rerun-tasks`)

Result: PASS, 115 tests, 0 failures, 0 errors, 0 skipped (13 suites)

| Suite | Tests | Result |
|---|---|---|
| com.rishi.habits.ExampleUnitTest | 1 | PASS |
| com.rishi.habits.logic.CalendarMonthTest | 6 | PASS |
| com.rishi.habits.logic.FlameAnimationTest | 3 | PASS |
| com.rishi.habits.logic.FreqTypeTest | 7 | PASS |
| com.rishi.habits.logic.StreakCalculatorTest | 20 | PASS |
| com.rishi.habits.ui.components.HabitIconsTest | 4 | PASS |
| com.rishi.habits.ui.edit.EditHabitViewModelTest | 11 | PASS |
| com.rishi.habits.ui.edit.HabitFormTest | 17 | PASS |
| com.rishi.habits.ui.history.HistoryViewModelTest | 13 | PASS |
| com.rishi.habits.ui.history.MonthTitleTest | 1 | PASS |
| com.rishi.habits.ui.theme.HabitPaletteContrastTest | 15 | PASS |
| com.rishi.habits.ui.today.DateTitleTest | 2 | PASS |
| com.rishi.habits.ui.today.TodayViewModelTest | 15 | PASS |

## Instrumented tests, phone (`./gradlew.bat connectedDebugAndroidTest`)

Device: CPH2691 - 17 (adb serial 19786a75), connected
Result: PASS, 53 tests, 0 failures, 0 errors, 0 skipped (7 suites)

| Suite | Tests | Result |
|---|---|---|
| com.rishi.habits.ExampleInstrumentedTest | 1 | PASS |
| com.rishi.habits.data.HabitDaoTest | 8 | PASS |
| com.rishi.habits.data.HabitRepositoryTest | 14 | PASS |
| com.rishi.habits.ui.edit.EditHabitScreenTest | 11 | PASS |
| com.rishi.habits.ui.history.HistoryDoneWhenTest | 1 | PASS |
| com.rishi.habits.ui.history.HistoryScreenTest | 9 | PASS |
| com.rishi.habits.ui.today.TodayScreenTest | 9 | PASS |

## Install

`./gradlew.bat installDebug`: BUILD SUCCESSFUL, installed on 1 device (CPH2691).

## Failures

None.
