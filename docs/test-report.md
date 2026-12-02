# Test report: M3.2 final (select, delete many, reorder, month label and dots, review fixes)

Date: 2026-12-02
Result: PASS

## Commands
- `./gradlew.bat test --rerun-tasks`: BUILD SUCCESSFUL
- `./gradlew.bat connectedDebugAndroidTest` on CPH2691 (Android 17): BUILD SUCCESSFUL (app data wiped by the run, as accepted)
- `./gradlew.bat installDebug`: BUILD SUCCESSFUL

## Unit tests (app/build/test-results/testDebugUnitTest)
- 215 tests, 0 failures, 0 errors, 0 skipped

## Instrumented tests (app/build/outputs/androidTest-results/connected/debug/TEST-CPH2691 - 17.xml)
- 112 tests, 0 failures, 0 errors, 0 skipped
- Suites: ExampleInstrumentedTest 1, HabitDaoTest 12, HabitMigrationTest 4, HabitRepositoryTest 21, EditHabitScreenTest 11, HistoryDoneWhenTest 1, HistoryScreenTest 10, TodayDoneWhenTest 1, TodayScreenTest 49, TodaySelectReorderDoneWhenTest 2

## Failures
None.
