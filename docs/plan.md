# Plan: M0 (data layer + streak logic)

## Goal
Streak unit tests pass, and the DAO insert/read test passes on the phone (OnePlus 13R).

## What exists now
- Empty Activity template. AGP 9.5.3 (built-in Kotlin, no kotlin-android plugin), Kotlin 2.2.10, compileSdk/targetSdk 37, minSdk 26, Java 11.
- Package is still `com.example.habits` (namespace, applicationId, sources, tests). CLAUDE.md says `com.rishi.habits`.
- No Room, no KSP, no coroutines-test in `gradle/libs.versions.toml`.
- `allowBackup="true"` already set in the manifest. Nothing to change there for M0.

## Needs owner approval BEFORE step 1 (blocking)
1. New libraries / plugins (CLAUDE.md: no new library without asking). All are in docs/tech-stack.md, but none are in the project yet:
   - Plugin `com.google.devtools.ksp` (must be a KSP version that supports AGP 9 built-in Kotlin and Kotlin 2.2.10)
   - `androidx.room:room-runtime`, `androidx.room:room-ktx`, `androidx.room:room-compiler` (ksp)
   - `org.jetbrains.kotlinx:kotlinx-coroutines-test` (testImplementation + androidTestImplementation)
   - Versions: latest stable as offered by Android Studio. Coder must not guess from blogs. If Gradle sync fails on KSP + AGP 9, stop and report, do not change AGP/Kotlin versions.
2. Package rename `com.example.habits` -> `com.rishi.habits` in `app/build.gradle.kts` (`namespace`, `applicationId`). This is a build.gradle change (not a version change). It should happen now: the provider authority and signature permission depend on it, and renaming after daily use means a new app id and lost data.
3. Add to `app/build.gradle.kts`: `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` so schema JSON is committed for future migrations.

## Design decisions (coder follows these unless owner says otherwise)
- Dates in DB: `habit_logs.date` = epoch day (Long). `created_at`, `updated_at` = epoch millis (Long). `reminder_time` = minutes after midnight (Int, nullable). No local date strings.
- `freq_type`: TEXT, one of `daily`, `weekdays`, `x_per_week`.
- `freq_days`: for `weekdays` a bitmask Mon=1, Tue=2, Wed=4, Thu=8, Fri=16, Sat=32, Sun=64. For `x_per_week` it holds X (1..7). For `daily` it is 0. (See open question 1.)
- `target_count` stays 1 (count habits are out of scope). `habit_logs.count` stays 1.
- `status`: TEXT, only `done` is written in v1 (skip is out of scope). Logic ignores any `skip` row.
- `color`: Int (ARGB). `icon`: String (drawable resource name). `archived`, `synced`: Boolean (stored 0/1).
- `habit_logs`: foreign key to `habits.id` with `ON DELETE CASCADE`, index on `habit_id`, UNIQUE index on (`habit_id`, `date`). One row per habit per day.
- Mark done = insert log (ignore if it already exists). Undo = delete that day's log row.
- Every write in the Repository sets `updated_at = clock()` and `synced = false`. Repository takes a `clock: () -> Long` so tests can fix the time.
- All table and column names live in `provider/HabitContract.kt`; entities use those constants in `@ColumnInfo`/`@Entity`. Only the constants are built now, the ContentProvider itself is M5.
- logic/ does not import Room or Android. It takes `FreqType`, `freqDays`, a set of done `LocalDate`s and `today`.

### Streak rules (pure Kotlin, logic/StreakCalculator.kt)
- Result: `Streak(current: Int, best: Int)`. `best >= current` always.
- daily: count of consecutive done days ending today. If today is not done yet, count from yesterday (today does not break the streak until it is over).
- weekdays: only scheduled days count. Unscheduled days are skipped (never break, never add). A missed scheduled day breaks it. Today unscheduled or not done yet does not break it. Done logs on unscheduled days are ignored.
- x_per_week: unit is weeks (ISO weeks, Monday start). A week counts if done days in it >= X. Current week in progress counts only if already met; if not met yet it does not break the streak.
- Duplicate dates count once. Dates after `today` are ignored.

## Files

### Change
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\gradle\libs.versions.toml` (add ksp plugin, room, coroutines-test; approval item 1)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\build.gradle.kts` (ksp plugin `apply false`)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\build.gradle.kts` (ksp plugin, deps, namespace/applicationId, schemaLocation)
- Move (package line only, no other edits) from `com\example\habits` to `com\rishi\habits`:
  - `app\src\main\java\com\rishi\habits\MainActivity.kt`
  - `app\src\main\java\com\rishi\habits\ui\theme\Color.kt`, `Theme.kt`, `Type.kt`
  - `app\src\test\java\com\rishi\habits\ExampleUnitTest.kt`
  - `app\src\androidTest\java\com\rishi\habits\ExampleInstrumentedTest.kt` (its asserted package name becomes `com.rishi.habits`)
  - Delete the empty `com\example\habits` folders afterwards.

### Create (main, under `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\`)
- `provider\HabitContract.kt`: table + column name constants, `freq_type` and `status` values
- `data\HabitEntity.kt`: `habits` table
- `data\HabitLogEntity.kt`: `habit_logs` table (FK cascade, indexes)
- `data\HabitDao.kt`: insert/update/delete habit, get by id, observe active (not archived) habits as Flow, insert log (IGNORE), delete log by habit+date, observe logs for a habit, observe done logs for a date (for Today in M1)
- `data\HabitDatabase.kt`: `@Database(version = 1, exportSchema = true)`, `getInstance(context)` singleton
- `data\HabitRepository.kt`: wraps DAO, sets `updated_at`/`synced`, `markDone`, `undoDone`, `streakFor(habitId, today)` using logic/
- `logic\FreqType.kt`: enum + weekday bitmask helpers (`isScheduled(mask, date)`)
- `logic\StreakCalculator.kt`: `Streak` data class + `calculate(...)`

### Create (tests)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\logic\FreqTypeTest.kt`
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\logic\StreakCalculatorTest.kt`
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\androidTest\java\com\rishi\habits\data\HabitDaoTest.kt` (in-memory Room DB)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\androidTest\java\com\rishi\habits\data\HabitRepositoryTest.kt` (in-memory Room DB, fixed clock)
- Generated and committed: `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\schemas\com.rishi.habits.data.HabitDatabase\1.json`

## Tests to write first

### FreqTypeTest (JVM)
- `weekdayMask_monWedFri_isScheduledOnlyThoseDays`: bitmask maps to the right DayOfWeek.
- `weekdayMask_zero_isNeverScheduled`: empty mask schedules nothing.

### StreakCalculatorTest (JVM, fixed `today`, no system clock)
- `noLogs_currentAndBestZero`
- `daily_sevenDaysEndingToday_currentSeven`: also the number M3 must show.
- `daily_todayNotDoneYet_keepsStreakFromYesterday`
- `daily_missedYesterdayAndToday_currentZero`
- `daily_gap_bestKeepsLongerOldRun`: best is the longest run, current only the latest.
- `daily_duplicateDates_countedOnce`
- `daily_futureDates_ignored`
- `weekdays_unscheduledDaysDoNotBreak`: Mon/Wed/Fri all done over 2 weeks = 6.
- `weekdays_missedScheduledDay_breaksCurrent`
- `weekdays_doneOnUnscheduledDay_ignored`
- `weekdays_todayUnscheduled_keepsStreak`
- `xPerWeek_threeWeeksMeetingTarget_currentThree`
- `xPerWeek_currentWeekNotMetYet_doesNotBreak`
- `xPerWeek_pastWeekBelowTarget_breaksCurrent`
- `best_neverLessThanCurrent`

### HabitDaoTest (androidTest, on phone)
- `insertHabit_thenGetById_returnsSameFields`: the PRD "DAO insert/read" check.
- `observeActiveHabits_excludesArchived`
- `insertLog_sameHabitAndDateTwice_keepsOneRow`: unique index works.
- `deleteLog_byHabitAndDate_removesIt`
- `deleteHabit_alsoDeletesItsLogs`: cascade (needed by M2 "Done when").

### HabitRepositoryTest (androidTest, on phone)
- `addHabit_setsCreatedAtUpdatedAtAndSyncedFalse`
- `updateHabit_setsNewUpdatedAtAndSyncedFalse`
- `markDone_writesDoneLogWithUpdatedAtAndSyncedFalse`
- `markDoneThenUndo_noLogLeft`
- `streakFor_sevenSeededDays_returnsSeven`: repository passes DB data to logic correctly.

## Steps (each ends with a check)
1. Owner approves libraries + rename (section above). Check: owner says yes in chat.
2. Add KSP, Room, coroutines-test to the version catalog and build files. Rename namespace/applicationId. Move the 6 existing files to `com.rishi.habits` (package line only). Check: `./gradlew.bat assembleDebug` succeeds, and `./gradlew.bat test` runs ExampleUnitTest green.
3. Create `provider/HabitContract.kt`. Check: compiles (`./gradlew.bat assembleDebug`).
4. Write `FreqTypeTest`, see it fail, then write `logic/FreqType.kt`. Check: `./gradlew.bat test` -> FreqTypeTest green.
5. Write `StreakCalculatorTest` (all cases above), see it fail, then write `logic/StreakCalculator.kt`. Check: `./gradlew.bat test` -> all StreakCalculatorTest green. (First half of "Done when".)
6. Write `HabitDaoTest`, then entities, DAO, database. Check: `./gradlew.bat assembleDebug` creates `app/schemas/.../1.json`; `./gradlew.bat connectedDebugAndroidTest` on the phone -> HabitDaoTest green. (Second half of "Done when".)
7. Write `HabitRepositoryTest`, then `data/HabitRepository.kt`. Check: `./gradlew.bat connectedDebugAndroidTest` -> HabitRepositoryTest green.
8. Full run. Check: `./gradlew.bat test` and `./gradlew.bat connectedDebugAndroidTest` both green; test-runner writes `docs/test-report.md`; coder updates `docs/progress.md`.
9. Reviewer (Opus) reviews M0, then commit (includes `app/schemas/`).

Note for the phone run: USB debugging on, and on ColorOS also "Install via USB" (and possibly "Disable permission monitoring") or the test APK install fails.

## Open questions for the owner
1. X-per-week: OK to store X in `freq_days` (and weekday bitmask there for weekday habits)? Alternative is to use `target_count` for X, but that column is meant for count habits later.
2. X-per-week streak counts weeks, not days. OK? And week starts Monday?
3. Undo deletes the log row (simple). OK, or keep the row and mark it undone (only useful for future sync, which is not planned)?
4. Approve the new libraries/plugins listed above (KSP, Room runtime/ktx/compiler, coroutines-test)?
5. Approve the package rename to `com.rishi.habits` in app/build.gradle.kts now?
6. Done logs on unscheduled weekdays are ignored for the streak. OK?

## Later (not in M0)
- AppContainer / Application class for manual DI (M1, first screen needs it)
- Completion % calculation (not in MVP list)
- ContentProvider, permission, manifest entries (M5)
- Skip day, count habits, backup export (out of v1 scope)
- Room migrations (only when schema changes after v1)
