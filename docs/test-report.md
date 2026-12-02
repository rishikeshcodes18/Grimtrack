# M4 Settings test report

Date: 2026-12-02
Overall: PASS

## Step 1: Laptop unit tests (`./gradlew.bat test --rerun-tasks`)
- Result: BUILD SUCCESSFUL
- Tests: 234 run, 0 failures, 0 errors, 0 skipped
- Source: app/build/test-results/testDebugUnitTest/*.xml

## Step 2: Phone tests (device CPH2691)
- Install: `installDebug installDebugAndroidTest` succeeded (BUILD SUCCESSFUL)
- Run: `adb shell am instrument -w com.rishi.habits.test/androidx.test.runner.AndroidJUnitRunner`
- Result: OK (127 tests), 0 failures
- Note: connectedDebugAndroidTest, adb uninstall and pm clear were not run.

## Step 3: Release build (`./gradlew.bat assembleRelease`)
- Result: BUILD SUCCESSFUL (app-release-unsigned.apk)
- AdminInitProvider / DebugAdminTools in merged release manifest: none
- AdminInitProvider / DebugAdminTools in release classes.dex: none (0 matches)
- Control: the debug APK classes.dex contains 11 matches, so the check is meaningful.

## Failures
None.
