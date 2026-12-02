# M3.4 Test Report (removal of per-week frequency)

Date: 2026-12-02
Result: PASS (laptop 200/200, phone 114/114, release has no AdminInitProvider or DebugAdminTools)

## Laptop unit tests
- Command: `./gradlew.bat test --rerun-tasks`
- Result: BUILD SUCCESSFUL. 200 tests in 20 classes, 0 failures, 0 errors, 0 skipped.
- Note: M3.3 reported 237 tests; the drop is consistent with removing the per-week frequency tests. Not verified test-by-test.

## Phone instrumentation tests (CPH2691, serial 19786a75)
- Install: `./gradlew.bat installDebug installDebugAndroidTest` (install over existing app, no uninstall, no pm clear, no connectedDebugAndroidTest).
- Run: `adb shell am instrument -w com.rishi.habits.test/androidx.test.runner.AndroidJUnitRunner`
- Result: OK (114 tests). No failures.
- Note: M3.3 reported 117 tests; the difference is not investigated here.

## Release build check
- Command: `./gradlew.bat assembleRelease`. BUILD SUCCESSFUL. APK `app/build/outputs/apk/release/app-release-unsigned.apk`.
- `AdminInitProvider`: not found in any dex file.
- `DebugAdminTools`: not found in any dex file.
- `AdminHook` / `AdminTools`: present in release dex. These are main-source seam types (`app/src/main/java/com/rishi/habits/AdminHook.kt`), not debug admin UI.

## Debug install
- `./gradlew.bat installDebug` run last; app installed on CPH2691 with data kept.

## Failures
None.
