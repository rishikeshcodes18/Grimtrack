# M3.3 Test Report (debug admin options)

Date: 2026-12-02
Result: PASS (laptop 237/237, phone 117/117, release has no admin provider or debug tools)

## Laptop unit tests
- Command: `./gradlew.bat test --rerun-tasks`
- Result: BUILD SUCCESSFUL. 237 tests, 0 failures, 0 errors, 0 skipped.

## Phone instrumentation tests (CPH2691, serial 19786a75)
- Install: `./gradlew.bat installDebug installDebugAndroidTest` (data kept, no uninstall or pm clear).
- Run: `adb shell am instrument -w com.rishi.habits.test/androidx.test.runner.AndroidJUnitRunner`
- Result: OK (117 tests). No failures.
- Safety check: HabitMigrationTest uses its own file `migration-test.db`, not the app's `habits.db`.

## Release build check
- Command: `./gradlew.bat assembleRelease`, APK `app/build/outputs/apk/release/app-release-unsigned.apk`.
- `AdminInitProvider`: not found in dex.
- `DebugAdminTools`: not found in dex.
- `AdminHook`: found (2 matches). It is the main-source seam (`object AdminHook`, nullable tools, falls back to `LocalDate.now()`), not admin UI code. Note for review.
- Control: debug APK contains `AdminInitProvider` (3 matches) and `DebugAdminTools` (10 matches).

## Failures
None.
