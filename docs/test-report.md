# M5 Reminders test report

Date: 2026-12-03
Overall: PASS

## Step 1: Unit tests (./gradlew.bat test --rerun-tasks)
- Result: BUILD SUCCESSFUL
- Counts: 237 tests, 0 failures, 0 errors, 0 skipped (summed from app/build/test-results/testDebugUnitTest)

## Step 2: Phone instrumented tests (installDebug, installDebugAndroidTest, then adb am instrument)
- Install: installed on device CPH2691 - 17 (both APKs), BUILD SUCCESSFUL
- Instrumentation: OK (149 tests), 0 failures, 0 skipped
- Suites: ExampleInstrumentedTest, HabitDaoTest, HabitMigrationTest, HabitRepositoryTest, ReminderNotifierTest, ReminderSchedulerTest, FadeMenuTest, RulerPickerTest, EditHabitScreenTest, HistoryDoneWhenTest, HistoryScreenTest, SettingsScreenTest, TodayDoneWhenTest, TodayScreenTest, TodaySelectReorderDoneWhenTest

## Step 3: Release build (./gradlew.bat assembleRelease)
- Result: BUILD SUCCESSFUL

## Failures
None.

## Limits observed
No connectedDebugAndroidTest, adb uninstall, pm clear, logcat, screenshots, uiautomator, input events, or app/settings changes were run.
