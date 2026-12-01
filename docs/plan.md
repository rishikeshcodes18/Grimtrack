# Plan: M2 (add, edit, delete habit, frequency picker)

## Goal
A weekday-only habit shows only on its days, and deleting it also removes its logs.

## What exists now (M0 + M1)
- data/: HabitEntity (name, icon String, color Int, freqType, freqDays, reminderTime, archived...), HabitLogEntity (FK CASCADE, unique habit_id+date), HabitDao (`insertHabit`, `updateHabit`, `deleteHabit(entity)`, `getHabitById`, `observeActiveHabits`, `countHabits`, logs), HabitRepository (`addHabit`, `updateHabit`, `deleteHabit`, `observeToday(date)` = all active habits, no schedule filter), TodayHabit, DebugSeed.
- logic/: FreqType (`fromDb`, `dayBit`, `weekdayMask`, `isScheduled(mask, date)`, Mon=bit 1 ... Sun=bit 64), StreakCalculator.
- ui/: theme per ui.md, Today screen (stateless `TodayScreen(state, onToggle)`), TodayViewModel (`SharingStarted.Eagerly`), MainActivity shows Today only (`collectAsState`).
- DAO test `deleteHabit_alsoDeletesItsLogs` already proves the cascade in SQL. M2 proves it end to end through the repository and the edit screen.
- Build: lifecycle-runtime-ktx declared 2.6.1, but the Compose BOM already resolves lifecycle 2.9.4 (lifecycle-runtime-compose 2.9.4 is in the Gradle cache). No Navigation Compose on the classpath.

## Needs owner approval (before step 1)
- New libraries (questions 1-2):
  - `androidx.lifecycle:lifecycle-runtime-compose` and `androidx.lifecycle:lifecycle-viewmodel-compose`, version 2.9.4 (the version already resolved transitively; coder confirms with `./gradlew.bat :app:dependencies --configuration debugRuntimeClasspath` before adding).
  - `androidx.navigation:navigation-compose`, latest stable 2.9.x. I could not check online: coder reads the exact latest stable patch from Android Studio / Google Maven and reports it before adding. String routes only (no kotlinx-serialization plugin).
- build.gradle version change: `lifecycleRuntimeKtx` 2.6.1 -> 2.9.4 in libs.versions.toml so all lifecycle artifacts share one `lifecycle` version ref. No real classpath change (2.9.4 already wins resolution).
- No schema change, no migration (Room stays version 1).
- Look change to the Today screen (add button, habit icon, tap row to edit): ui.md asks for owner OK on look changes. Approving this plan counts as that OK.

## Design decisions (coder follows unless owner says otherwise)
- Schedule rule, pure Kotlin in logic/FreqType.kt: `isDueOn(freqType: FreqType, freqDays: Int, date: LocalDate): Boolean`. DAILY -> true. WEEKDAYS -> `isScheduled(freqDays, date)`. X_PER_WEEK -> true (shown every day; the user picks which days).
- Today list = active habits where `isDueOn(...)` OR already done on that date (so a habit edited from daily to weekdays after being marked today does not vanish with a done log). Filter lives in `HabitRepository.observeToday`.
- freq_days meaning (unchanged from M0): DAILY = 0, WEEKDAYS = bitmask (Mon=1 ... Sun=64), X_PER_WEEK = count. Form range for X_PER_WEEK: 1..6 (7 = daily). StreakCalculator still accepts 1..7.
- Form defaults for a new habit: name "", first icon in the set, Daily. Switching to Weekdays starts at Mon-Fri (mask 31) if no mask yet; switching to per week starts at 3. The form keeps the mask and count while the user switches types, and only the selected type is saved.
- Validation (plain Kotlin `HabitForm`): name trimmed and not blank; WEEKDAYS mask != 0; X_PER_WEEK count in 1..6. Save button disabled while invalid. No max name length (row already ellipsizes).
- Color: not offered in M2 (see question 3). Column kept, new habits save color = 0, edits keep the existing value.
- Icons: fixed set of 12 Material Symbols Outlined vector drawables (24dp). Stored in `habits.icon` as a stable key string (the Material Symbols name, e.g. `menu_book`), mapped to a drawable in `ui/components/HabitIcons.kt`. Unknown or "" key -> empty icon box of the same width. Set: menu_book, directions_walk, fitness_center, self_improvement, water_drop, bedtime, school, code, music_note, restaurant, edit_note, check_circle. Plus UI icons: add, arrow_back, remove (stepper minus). See question 4 for who generates them.
- Navigation: `ui/AppNavHost.kt` with two string routes: `today` and `edit?habitId={habitId}` (no id = new habit). M3 adds history later.
- ViewModels: created in the NavHost with `viewModel(factory = ...)` (lifecycle-viewmodel-compose). `EditHabitViewModel(repository, habitId: Long?)` with its own Factory. State collected with `collectAsStateWithLifecycle()`.
- Edit ViewModel: `EditHabitUiState(form: HabitForm, isNew: Boolean, loading: Boolean, finished: Boolean)`. Events: `onNameChange`, `onIconSelect`, `onFreqTypeSelect`, `onDayToggle(DayOfWeek)`, `onPerWeekChange(Int)`, `save()`, `delete()`. Save/delete set `finished = true` after the write; the screen pops back in a `LaunchedEffect`. A second save/delete while one is in flight is ignored (same pending idea as Today). Unknown habitId -> `finished = true`.
- Save: new -> `repository.addHabit(form.toEntity())`; edit -> `repository.updateHabit(form.applyTo(loaded))` (keeps id, createdAt, color, reminderTime, archived; logs untouched).
- Delete: hard delete through `repository.deleteHabit(loaded)`; logs go by FK cascade. Confirm dialog first. No archive UI (MVP says delete).
- Repository additions: `suspend fun getHabit(id: Long): HabitEntity?`. No other new DAO query.
- Today screen changes: title row = date title + trailing 48dp icon button (add icon, tint onSurfaceVariant, content description "Add habit"). Row = 24dp habit icon (tint onSurfaceVariant, same box width every row, 12dp gap) + name; tapping the row (outside the done toggle) opens edit. Empty state = "No habits yet" + one "Add habit" button (ui.md empty state rule).
- Edit screen layout (ui.md): top row = back icon button + title "New habit" / "Edit habit" (titleLarge). Side padding 16dp, 24dp between groups, 8dp inside a group. Groups: Name (OutlinedTextField, 8dp radius, single line, capitalize sentences); Icon (grid of 48dp cells, 6 per row, selected = surface step + hairline + icon in onSurface, others onSurfaceVariant; no accent); Frequency (SingleChoiceSegmentedButtonRow: "Every day" / "Some days" / "Per week", shape radius 8dp, not pills); if Some days: 7 equal day toggles Mon-first, 48dp tall, narrow locale letter shown, full day name as content description, selected = accent text + hairline; if Per week: minus button, "3 times a week" (plurals, tnum), plus button, buttons disabled at 1 and 6. Bottom: one primary "Save" button (8dp radius; on dark #ededed with dark text per ui.md). Edit mode only: "Delete habit" text button in error color under Save. Confirm dialog: title "Delete habit", text "Deletes %1$s and all its history", buttons "Delete" (error) and "Cancel".
- Motion: segmented selection and day toggles animate color only, 150ms, ui.md easing. No entrance animation.
- No unsaved-changes prompt on back (Later).
- Reminder time is M4: form does not touch it.
- Copy (strings.xml, sentence case, no periods): add_habit "Add habit", edit_title_new "New habit", edit_title_edit "Edit habit", edit_back "Back", edit_name "Name", edit_icon "Icon", edit_frequency "Frequency", freq_daily "Every day", freq_weekdays "Some days", freq_per_week "Per week", per_week_count plurals ("%d time a week" / "%d times a week"), per_week_less "Fewer", per_week_more "More", edit_save "Save", edit_delete "Delete habit", delete_title "Delete habit", delete_text "Deletes %1$s and all its history", delete_confirm "Delete", delete_cancel "Cancel", plus one content description per icon key ("Book", "Walk", ...).

## Open items from earlier reviews
- M1 nit 5 (Eagerly + collectAsState): FIXED in M2 (step 3). TodayViewModel uses `SharingStarted.WhileSubscribed(5_000)`, screens use `collectAsStateWithLifecycle()`. TodayViewModelTest collects `state` in `backgroundScope` so `state.value` stays live.
- M0 X_PER_WEEK `require(freqDays in 1..7)` after the empty-logs return: FIXED in M2 (step 2), since M2 is what writes X_PER_WEEK habits. Move the require above the early return.
- Debug seed: REMOVED in M2 (step 9), see question 5. Also remove `countHabits` (DAO, repository, FakeHabitDao), which only the seed uses.
- M0 #3 (`streakFor` uses Flow.first()): STILL OPEN, M2 does not call streakFor. Fits M3.
- M0 #7 (redundant habit_id index): STILL OPEN, see question 6.

## Files

### Create (main, under `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\`)
- `ui\AppNavHost.kt`: NavHost, routes `today` and `edit?habitId={habitId}`, builds ViewModels with factories
- `ui\edit\HabitForm.kt`: plain Kotlin form data + `isValid`, `toEntity(now-free)`, `applyTo(existing)`, `fromEntity(entity)`
- `ui\edit\EditHabitViewModel.kt`: state, events, Factory
- `ui\edit\EditHabitScreen.kt`: stateless screen + delete dialog + dark/light previews
- `ui\components\HabitIcons.kt`: icon key list + key -> drawable + key -> content description string
- Drawables in `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\res\drawable\`: `ic_menu_book.xml`, `ic_directions_walk.xml`, `ic_fitness_center.xml`, `ic_self_improvement.xml`, `ic_water_drop.xml`, `ic_bedtime.xml`, `ic_school.xml`, `ic_code.xml`, `ic_music_note.xml`, `ic_restaurant.xml`, `ic_edit_note.xml`, `ic_check_circle.xml`, `ic_add.xml`, `ic_arrow_back.xml`, `ic_remove.xml` (all Material Symbols Outlined, 24dp, weight 400)

### Change
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\gradle\libs.versions.toml`: lifecycle ref 2.9.4, add lifecycle-runtime-compose, lifecycle-viewmodel-compose, navigation-compose
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\build.gradle.kts`: 3 `implementation` lines
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\logic\FreqType.kt`: `isDueOn`
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\logic\StreakCalculator.kt`: move the X_PER_WEEK require above the empty return
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\data\HabitRepository.kt`: schedule filter in `observeToday`, `getHabit(id)`, remove `countHabits`
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\data\HabitDao.kt`: remove `countHabits`
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\ui\today\TodayViewModel.kt`: WhileSubscribed(5_000)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\ui\today\TodayScreen.kt`: add button, row icon, row tap -> `onOpenHabit(id)`, empty state button; new params `onAdd`, `onOpenHabit`
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\MainActivity.kt`: `setContent { GrimTrackTheme { AppNavHost(container) } }`; keep `refreshDate()` on resume (see note in step 8)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\GrimTrackApp.kt`: remove seed call
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\res\values\strings.xml`: copy above (and `res\values\plurals` inside the same file)
- Delete: `data\DebugSeed.kt`, `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\androidTest\java\com\rishi\habits\data\DebugSeedTest.kt`

### Tests (create or change)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\logic\FreqTypeTest.kt` (JVM, add)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\logic\StreakCalculatorTest.kt` (JVM, add)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\ui\edit\HabitFormTest.kt` (JVM, new)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\ui\edit\EditHabitViewModelTest.kt` (JVM, new, FakeHabitDao)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\ui\today\TodayViewModelTest.kt` (JVM, add + backgroundScope collector)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\data\FakeHabitDao.kt` (remove countHabits)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\androidTest\java\com\rishi\habits\data\HabitRepositoryTest.kt` (phone, add)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\androidTest\java\com\rishi\habits\ui\edit\EditHabitScreenTest.kt` (phone, new)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\androidTest\java\com\rishi\habits\ui\today\TodayScreenTest.kt` (phone, add; update `show()` for new params)

## Tests to write first
Fixed date in tests: 2026-12-01 is a Tuesday.

### FreqTypeTest additions (JVM)
- `isDueOn_daily_everyDay`: true for all 7 days of one week.
- `isDueOn_weekdaysMonWed_onlyMonAndWed`: Mon and Wed true, the other 5 false. Core of the "Done when".
- `isDueOn_xPerWeek_everyDay`: true for all 7 days.

### StreakCalculatorTest addition (JVM)
- `xPerWeek_freqDaysOutOfRange_noLogs_throws`: freqDays 0 with empty doneDates throws (today it returns 0,0).

### HabitFormTest (JVM)
- `blankName_invalid`: "   " is invalid.
- `name_isTrimmedOnSave`: " Read " -> entity name "Read".
- `weekdays_noDaySelected_invalid`.
- `perWeek_countOutOfRange_invalid`: 0 and 7 invalid, 1 and 6 valid.
- `toEntity_daily_freqDaysZero`.
- `toEntity_weekdays_freqDaysIsMask`: Mon+Wed -> 5, freq_type "weekdays".
- `toEntity_perWeek_freqDaysIsCount`: 3 -> 3, freq_type "x_per_week".
- `switchType_keepsMaskAndCount_savesOnlySelected`: set mask, switch to per week and back, mask still there; saving daily writes 0.
- `fromEntity_roundTrip`: weekdays habit -> form -> applyTo keeps id, createdAt, color, reminderTime.

### EditHabitViewModelTest (JVM, FakeHabitDao, UnconfinedTestDispatcher)
- `new_save_insertsHabitAndFinishes`: one habit with the form values, `finished` true.
- `new_blankName_saveDoesNothing`: no insert, not finished.
- `edit_loadsExistingValues`: name, icon, type and mask from the stored habit.
- `edit_save_updatesKeepsCreatedAtAndLogs`: createdAt same, updatedAt new, synced false, existing logs still there.
- `edit_delete_removesHabitAndItsLogs`: the "Done when" second half at ViewModel level (fake mirrors cascade).
- `save_tappedTwiceWhileWriting_insertsOnce`: double tap guard.
- `edit_unknownId_finishes`.

### TodayViewModelTest additions (JVM)
- `weekdayHabit_notScheduledToday_hidden`: Mon+Wed habit is not listed on Tue 1 Dec, a daily habit is.
- `weekdayHabit_scheduledToday_shown`: Tue habit is listed on Tue.
- `refreshDate_toScheduledDay_showsWeekdayHabit`: today moves Tue -> Wed, Mon+Wed habit appears.
- `weekdayHabit_doneTodayButUnscheduled_stillShown`: done log today + mask without today -> still listed, done = true.
- `xPerWeekHabit_shownEveryDay`.
- Existing tests: start a `backgroundScope.launch { vm.state.collect {} }` collector (needed after WhileSubscribed). All must stay green.

### HabitRepositoryTest additions (phone, real Room)
- `observeToday_weekdayHabit_onlyOnScheduledDays`: Mon+Wed habit present for Mon 30 Nov 2026, absent for Tue 1 Dec.
- `deleteHabit_removesHabitAndItsLogs`: add, mark done on 3 days, delete via repository -> habit gone, `observeLogsForHabit` empty. The "Done when" against real SQL.
- `getHabit_returnsStoredHabit_nullForUnknown`.

### EditHabitScreenTest (phone, stateless, createComposeRule)
- `newHabit_blankName_saveDisabled`.
- `someDays_showsSevenDayToggles_tapCallsOnDayToggle`: Wednesday toggle calls back with WEDNESDAY.
- `perWeek_minusDisabledAtOne_plusDisabledAtSix`.
- `newHabit_noDeleteButton`.
- `editHabit_deleteAsksConfirm_thenCallsOnDelete`: tap "Delete habit" -> dialog -> "Delete" -> onDelete called once; "Cancel" does not call it.

### TodayScreenTest additions (phone)
- `addButton_callsOnAdd`.
- `tapRowName_callsOnOpenHabitWithId`: and the done toggle still calls only onToggle.
- `emptyList_showsAddHabitButton`.

## Steps (each ends with a check)
1. Owner answers questions 1-6. Coder runs the dependencies task, confirms lifecycle 2.9.4 resolved, looks up navigation-compose latest stable, reports it. Then edits libs.versions.toml and app/build.gradle.kts. Check: `./gradlew.bat assembleDebug` and `./gradlew.bat test` green (35 tests), dependencies output shows no lifecycle version other than 2.9.4.
2. Logic: write FreqTypeTest + StreakCalculatorTest additions, see red, add `isDueOn`, move the require. Check: `./gradlew.bat test` green.
3. Nit 5: add the backgroundScope collector to TodayViewModelTest, switch TodayViewModel to `WhileSubscribed(5_000)`. Check: `./gradlew.bat test` green (no behaviour change).
4. Today filter: write TodayViewModelTest additions, see red, change `HabitRepository.observeToday` (filter `isDueOn || done`) and add `getHabit`. Write HabitRepositoryTest additions. Check: `./gradlew.bat test` green; `./gradlew.bat connectedDebugAndroidTest` new repo tests green.
5. Form: write HabitFormTest, see red, write `ui/edit/HabitForm.kt`. Check: `./gradlew.bat test` green.
6. Edit ViewModel: write EditHabitViewModelTest, see red, write `ui/edit/EditHabitViewModel.kt`. Check: `./gradlew.bat test` green.
7. Icons: the 15 drawables (question 4) + `ui/components/HabitIcons.kt`. Check: `./gradlew.bat assembleDebug` green; every key in the set maps to a drawable (a JVM test `HabitIconsTest.everyKeyHasDrawableAndLabel` if R ids are reachable on JVM, else checked in the edit screen preview).
8. Screens: write EditHabitScreenTest and TodayScreenTest additions, then strings.xml, `EditHabitScreen.kt`, TodayScreen changes, `AppNavHost.kt`, MainActivity (`collectAsStateWithLifecycle`; `refreshDate()` stays in `onResume`, called on the Today ViewModel obtained from the activity's ViewModelStore so Today in the NavHost and onResume share one instance). Check: `./gradlew.bat connectedDebugAndroidTest` all green; previews checked dark + light.
9. Remove the debug seed: delete DebugSeed.kt, DebugSeedTest.kt, the GrimTrackApp call, `countHabits` (DAO, repository, FakeHabitDao). Check: `./gradlew.bat test` and `./gradlew.bat assembleDebug` green. Seeded habits already on the phone stay; the owner deletes them in the manual check.
10. Full run: `./gradlew.bat test --rerun-tasks` and `./gradlew.bat connectedDebugAndroidTest` green; test-runner writes docs/test-report.md. connectedDebugAndroidTest uninstalls the app, so it runs BEFORE step 11.
11. Manual "Done when" on the phone (owner, after `./gradlew.bat installDebug`), on Tue 1 Dec 2026 or any day:
    a. Add "Gym" with Some days = today's weekday + one other day. Add "Piano" with Some days that excludes today. Today shows Gym, not Piano.
    b. Edit Piano, add today's weekday, save -> Piano appears. Remove it again -> Piano disappears.
    c. Mark Gym done, open Gym, Delete habit -> confirm -> back on Today, Gym gone. Add a new habit named "Gym" again -> shows not done (old log gone).
    d. Add a "Per week" habit with 3 -> shows today. Dark and light theme look right. Back gesture from edit returns to Today without saving.
    Coder or owner records the result in docs/progress.md.
12. Reviewer (Opus) reviews against ui.md (audit format), then commit "M2: add, edit, delete habit, frequency picker".

## Open questions for the owner
1. Add lifecycle-runtime-compose + lifecycle-viewmodel-compose 2.9.4 (already resolved via Compose BOM) and bump `lifecycleRuntimeKtx` 2.6.1 -> 2.9.4 to match? Default: yes.
2. Add navigation-compose (latest stable 2.9.x, exact patch reported by coder before adding), string routes, no serialization plugin? Alternative: no library, a simple screen state + BackHandler in MainActivity. Default: navigation-compose (tech-stack already lists it; M3 adds History).
3. Per-habit color: ui.md allows one accent and says icons are never their own color, which conflicts with the PRD's "color". Default: no color picker in M2, keep the column (0), move to Later.
4. Icons: who makes the 15 Material Symbols drawables? (a) owner runs Android Studio Vector Asset (about 10 minutes, names listed above) at step 7, or (b) coder converts the official Material Symbols Outlined SVGs (Apache 2.0) to vector XML by hand. Default: (a), more reliable.
5. Remove the debug seed now that Add exists (and delete the 3 seeded habits on the phone during the manual check)? Default: yes.
6. Drop the redundant habit_id index (M0 #7)? It needs Room version 2 + an AutoMigration, and a proper migration test needs `room-testing` (new library). It is harmless. Default: leave it, stays open (Later).
7. X per week habits show on Today every day (no "2 of 3 this week" text, not hidden when the week target is met). Default: yes.

## Later (not in M2)
- Per-habit color picker (if owner wants it despite ui.md)
- "2 of 3 this week" progress for X per week habits; hide when week is met
- Unsaved-changes prompt on back from edit
- Archive UI (column exists)
- Drop redundant habit_id index (Room v2 migration)
- `streakFor` with a suspend DAO query (M3)
- Name max length
- Form edits lost on process death (no SavedStateHandle), reviewer issue 11, owner deferred
