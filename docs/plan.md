# Plan: M4 Settings (overflow menu + Settings screen)

## Goal
Done when (proposed, PRD has no Settings module): on the phone, Today's 3-dot menu opens Settings; changing theme, week start, rollover hour and haptics takes effect at once and survives closing and reopening the app.

## Scope conflicts to clear first (see Open questions 1, 2, 4)
- docs/prd.md row M4 = Reminders (channel, permission, AlarmManager, reboot). This task renames M4 to Settings. Reminders are NOT built: no receiver, no POST_NOTIFICATIONS in the manifest, `reminderTime` is always null (HabitForm.kt:46).
- DataStore is in docs/tech-stack.md and CLAUDE.md but NOT in gradle/libs.versions.toml or app/build.gradle.kts. Adding `androidx.datastore:datastore-preferences` = new library + build.gradle change = owner approval.
- Owner decision: no backup/export in M4 (no JSON, CSV, file picker or import). Overflow menu stays plain (no glass).

## Starting point (what exists)
- `ui/AppNavHost.kt`: routes today, edit?habitId, history/{habitId}. Today header (TodayScreen.kt:229-268): date title + `ic_add` IconButton. Selection header swaps it.
- `MainActivity`: `GrimTrackTheme { ... }` with `darkTheme = isSystemInDarkTheme()` default (Theme.kt). Dynamic colour already gone.
- Today date: `AdminHook.today()` = debug test date or `LocalDate.now()`. Used by TodayViewModel and HistoryViewModel factories. `AdminHook.nowMillis()` feeds the repository clock (createdAt, updatedAt).
- `logic/CalendarMonth.monthGrid(month)` is Monday-first; used by `heatmap()` and `calendarDays()`. Weekday letter rows: TodayScreen.kt:567, HistoryScreen.kt:230, EditHabitScreen.kt:291 (`DayOfWeek.entries`, Monday first).
- `firstDayOf(createdAt, doneDates, zone)` in Completion.kt turns createdAt into a calendar date.
- Haptics: one `performHapticFeedback(LongPress)` on drag start (TodayScreen.kt:295). No haptic on the done tick today.
- Versions: versionName "1.0"; `buildConfig` feature is off (AGP default), read version via PackageManager at runtime (no gradle change).
- SharedPreferences already used by debug admin (`admin`, `admin_test` files).

## Design

### Settings model and storage
- `data/AppSettings.kt`: `data class AppSettings(theme: ThemeMode = SYSTEM, weekStart: DayOfWeek = MONDAY, rolloverHour: Int = 0, haptics: Boolean = true, defaultReminderMinutes: Int? = null)`; `enum class ThemeMode { SYSTEM, LIGHT, DARK }`. rolloverHour in 0..4 (question 3).
- `data/SettingsRepository.kt`: interface `settings: StateFlow<AppSettings>` + `suspend fun update(transform: (AppSettings) -> AppSettings)`.
- Implementation: `data/DataStoreSettingsRepository.kt` (if DataStore approved) or `data/PrefsSettingsRepository.kt` (SharedPreferences, no new library). Key names in one `SettingsKeys` object.
- Must be readable synchronously: `AdminHook.today()` and the theme at first frame are not suspend. DataStore: AppContainer reads the first value once with `runBlocking` at startup (small file, one-time) and then keeps a `StateFlow` (stateIn Eagerly). SharedPreferences: sync by nature. Without this the theme flashes and the first Today date ignores rollover.
- Test fake: `FakeSettingsRepository` (MutableStateFlow) in src/test.

### Rollover hour (logic, plain Kotlin)
- `logic/DayRollover.kt`: `fun habitDay(now: Instant, zone: ZoneId, rolloverHour: Int): LocalDate = now.atZone(zone).minusHours(rolloverHour).toLocalDate()`.
- `AdminHook.today()` becomes: test date if set, else `habitDay(Instant.now(), zone, rollover())`. `AdminHook` gets a `rolloverHour: () -> Int` set by AppContainer (default `{ 0 }`, so tests and release behave as now until set).
- `firstDayOf` must use the same shift, else a habit created at 00:30 with rollover 1 starts "tomorrow" (heatmap BEFORE on today, completion 0/0). Add a `rolloverHour` param (default 0) to `firstDayOf`; Today and History pass it.
- Admin test date wins over rollover (proposed, question 3). `TestClock.nowMillis()` unchanged.
- Streak, completion, heatmap need no other change: they all take `today`. Existing logs are not moved.
- Midnight check in `TodayViewModel.onToggle` (`today() != date.value`) already uses `today()`, so it follows the rollover.

### Week start (logic)
- `monthGrid(month, weekStart: DayOfWeek = MONDAY)`: leading = (firstOfMonth.dayOfWeek.value - weekStart.value + 7) % 7.
- `heatmap(..., weekStart = MONDAY)` and `calendarDays(..., weekStart = MONDAY)` pass it through. Defaults keep every existing test green.
- `logic/WeekDays.kt`: `fun weekDays(start: DayOfWeek): List<DayOfWeek>` (7 days from start). Used by the 3 letter rows and the Edit day toggles. Stored `freq_days` bit mask is unchanged (bit = Monday-based), only display order changes.
- Streaks: no weekly logic left after M3.4, so week start does not change any streak.
- TodayUiState / HistoryUiState / EditHabitUiState get `weekStart`; ViewModels combine `settings` flow.

### Today overflow menu
- Replace the `ic_add` IconButton in the normal header with a 3-dot IconButton (`ic_more_vert`, Material Symbols Outlined, hand-converted like the others). Plain `DropdownMenu` (raised surface + 1dp hairline, no glass) with "Add habit" and "Settings". Empty-state "Add habit" PrimaryButton stays.
- TodayScreen gets `onOpenSettings: () -> Unit = {}`. Selection header unchanged.

### Settings screen
- Route `settings`. `ui/settings/SettingsScreen.kt` + `SettingsViewModel.kt` (Factory(settingsRepository)).
- One scrolling column, top row back arrow + title "Settings", group headers (proposed order): Reminders, Appearance, Calendar, Feedback, About.
  - Reminders: "Default reminder time" row (opens Material3 TimePicker dialog; "Off" when null) - only if owner keeps it (question 2). "Notifications" row -> `Settings.ACTION_APP_NOTIFICATION_SETTINGS` with `EXTRA_APP_PACKAGE` (API 26+, no permission needed). "Reminders not arriving?" row -> `ACTION_APPLICATION_DETAILS_SETTINGS` for this package (ColorOS puts "Battery usage / Allow background activity" there) plus one line of help text. No ColorOS-private component names (they change between versions and can crash).
  - Appearance: Theme System / Light / Dark (3 radio rows or one segmented control).
  - Calendar: Week starts on Monday / Sunday; Day ends at: Midnight / 1 am / 2 am / 3 am / 4 am.
  - Feedback: Haptics switch.
  - About: app name, version (PackageManager versionName), one line "Works offline. Your data stays on this phone."
- Theme: `MainActivity` collects settings and passes `darkTheme` to `GrimTrackTheme` (SYSTEM -> isSystemInDarkTheme()).
- Haptics: `LocalHaptics` (Boolean) CompositionLocal set in MainActivity; TodayScreen drag haptic checks it; tick haptic on done (question 7).

## Files
Create (main, under app/src/main/java/com/rishi/habits/):
- data/AppSettings.kt, data/SettingsRepository.kt, data/DataStoreSettingsRepository.kt or data/PrefsSettingsRepository.kt
- logic/DayRollover.kt, logic/WeekDays.kt
- ui/settings/SettingsScreen.kt, ui/settings/SettingsViewModel.kt
- app/src/main/res/drawable/ic_more_vert.xml (ic_arrow_back if not present: check res/drawable)
Change:
- AdminHook.kt (rolloverHour provider), AppContainer.kt (settings repository, set AdminHook.rolloverHour), MainActivity.kt (theme + haptics from settings)
- logic/CalendarMonth.kt, logic/Heatmap.kt, logic/Completion.kt (firstDayOf shift)
- ui/AppNavHost.kt (settings route, menu wiring), ui/today/TodayScreen.kt, TodayViewModel.kt, ui/history/HistoryScreen.kt, HistoryViewModel.kt, ui/edit/EditHabitScreen.kt, EditHabitViewModel.kt (weekStart; default reminder into new habit only if Q2 = store)
- res/values/strings.xml, .claude/rules/ui.md (owner-approved lines only), docs/prd.md module row (only if owner says)
- Only if DataStore approved: gradle/libs.versions.toml, app/build.gradle.kts (one implementation line)
Tests (mirror): src/test data/FakeSettingsRepository.kt, logic/DayRolloverTest, logic/WeekDaysTest, CalendarMonthTest/HeatmapTest/CompletionTest additions, ui/settings/SettingsViewModelTest, TodayViewModelTest/HistoryViewModelTest/EditHabitViewModelTest additions; androidTest SettingsStoreTest, SettingsScreenTest, TodayScreenTest additions.

## Steps (each with its check)
1. Owner answers the open questions; approves DataStore or SharedPreferences and the ui.md lines. Check: answers recorded in docs/progress.md M4 step 1.
2. (If approved) add datastore-preferences to libs.versions.toml + app/build.gradle.kts. Check: `:app:dependencies` shows no other resolved version changed; `./gradlew.bat assembleDebug test` green.
3. DayRolloverTest red, then logic/DayRollover.kt. Check: DayRolloverTest green.
4. CompletionTest firstDayOf rollover tests red, then `firstDayOf(..., rolloverHour = 0)`. Check: CompletionTest green, old tests unchanged.
5. CalendarMonthTest + HeatmapTest + WeekDaysTest Sunday tests red, then monthGrid/heatmap/calendarDays weekStart param and logic/WeekDays.kt. Check: all logic tests green.
6. AdminHookTest rollover tests red, then AdminHook rolloverHour. Check: AdminHookTest, TestClockTest green.
7. Settings model + repository + FakeSettingsRepository; store round-trip androidTest. Check: SettingsStoreTest on CPH2691 (run without uninstall, M3.3 style).
8. SettingsViewModelTest red, then SettingsViewModel. Check: green.
9. TodayViewModelTest / HistoryViewModelTest / EditHabitViewModelTest weekStart + rollover tests red, then the ViewModels. Check: `test` green.
10. ui.md lines added (owner-approved text only). Check: diff shows only those lines.
11. SettingsScreenTest + TodayScreenTest menu tests red, then ic_more_vert, strings, TodayScreen menu, SettingsScreen, letter rows from weekDays(). Check: those androidTests green on phone.
12. AppNavHost route + MainActivity theme/haptics + AppContainer wiring. Check: assembleDebug green; installDebug.
13. Full run. Check: `./gradlew.bat test --rerun-tasks` green; assembleRelease green (admin still absent); phone suite via installDebug installDebugAndroidTest + am instrument (no uninstall).
14. Manual "Done when" on the phone (owner): menu, each setting, reopen app, notification and background rows open the right system pages on ColorOS.

## Tests to write first
- DayRolloverTest
  - rollover0_0030_isSameDay: no change at 0.
  - rollover1_0030_isYesterday, rollover1_0100_isToday: boundary is inclusive at the hour.
  - rollover2_acrossMonthAndYearEnd: 1 Jan 01:30 with 2 -> 31 Dec.
  - dstSpringForward_zoneWithGap_noCrash: shifting by hours across a DST gap gives the expected date.
- CompletionTest: firstDayOf_createdAt0030_rollover1_isPreviousDay; firstDayOf_rollover0_unchanged.
- CalendarMonthTest: sundayStart_dec2026_leadingTwo (Dec 1 2026 is Tue: Mon-first leading 1, Sun-first leading 2); sundayStart_monthStartingSunday_noLeading; sizes stay 28/35/42 multiple of 7.
- HeatmapTest: sundayStart_offAndBeforeCellsShiftWithGrid.
- WeekDaysTest: monday_isMonToSun; sunday_isSunToSat.
- AdminHookTest: today_noTools_usesRollover; today_testDateSet_ignoresRollover (debug, testDebug).
- SettingsViewModelTest: setTheme_updatesRepository; setRollover_clampedTo0to4; setWeekStart_onlyMondayOrSunday; setHaptics_updatesRepository.
- TodayViewModelTest: weekStartSunday_heatmapLeadingShifts; rollover1_at0030_dateIsYesterday_markDoneWritesYesterday; settingsChange_rowsRecomputeWithoutResume.
- HistoryViewModelTest: weekStartSunday_calendarDaysShift.
- EditHabitViewModelTest (only if Q2 = store): newHabit_getsDefaultReminder; editHabit_keepsOwnReminder.
- SettingsStoreTest (phone): writeThenNewInstance_readsSameValues; defaults_whenEmpty.
- SettingsScreenTest (phone): themeRow_select_callsCallback; weekStart_select; rollover_select; haptics_switch_toggles; version_shown.
- TodayScreenTest (phone): overflow_opensMenu_withAddAndSettings; menuAdd_callsOnAdd; menuSettings_callsOnOpenSettings; selecting_hidesOverflow; lettersSundayFirst_whenWeekStartSunday.

## Risks
- Rollover touches every "today": TodayViewModel, HistoryViewModel, repository clock (createdAt), firstDayOf, admin test date. Missing one gives off-by-one heatmap/completion. Mitigated by one `habitDay` function and the firstDayOf shift tests.
- Changing rollover while open: Today date changes on the next resume or tap; a log made at 00:30 under rollover 0 stays on the calendar day it was written (no data rewrite).
- DataStore is async: sync first read needed (runBlocking once on start) or a theme flash. SharedPreferences avoids this.
- ColorOS background settings have no public intent; the app details page is the safe target, the user still taps 2 levels down. Text must tell them where.
- Week start changes 3 screens and existing androidTests that assert "M" first (TodayScreenTest letters); defaults keep them green.
- Phone test runs must not uninstall (owner data): use the M3.3 method.

## Open questions for the owner
1. PRD M4 is Reminders. Rename M4 to Settings and move Reminders to M5 (ContentProvider to M6)? Update docs/prd.md table?
2. Reminders do not exist yet. Default reminder time: (a) drop it until Reminders are built (default), (b) store it and copy into new habits' reminder_time with no alarm yet, or (c) build Reminders first. Same for the notification permission row: show it now (it opens system settings, harmless) or wait?
3. Rollover: admin test date wins over rollover (default)? Heatmap and History follow the shifted "today" (default yes). Range 0-4 am (default) or up to 6?
4. DataStore needs a new dependency and a build.gradle change. Approve `androidx.datastore:datastore-preferences` (latest stable), or use SharedPreferences (built in, sync, no approval; default recommended for simplicity)?
5. Settings layout: one scrolling list with group headers (default), theme as 3 radio rows or one 3-way segmented control (Edit screen already uses segmented)?
6. ui.md lines needed (draft, owner approves wording):
   - "Owner approved (M4 menu): Today title row ends in one 3-dot icon (muted) opening a menu with "Add habit" and "Settings". Menu = raised surface + 1dp hairline, r8, no shadow, 160-220ms fade. The empty state keeps its Add habit button. Nowhere else"
   - "Owner approved (M4 settings): one scrolling list, group headers 14sp secondary, rows 56dp (72dp with a second line), radio/switch selected in the accent, off in muted, hairline between groups only. No icons on rows. Nowhere else"
7. Haptics: today only drag start vibrates. Add a light tick on mark done (and undo?) when Haptics is on (default: done only)?
8. Theme change applies at once (default) - confirm System is the default.
9. Week start also reorders the day toggles on the Edit screen (default yes).

## Later (not planned)
- Backup/export (JSON, CSV, file picker) and import/restore
- Reminders module itself (AlarmManager, boot reschedule, channel, POST_NOTIFICATIONS request)
- ColorOS-specific deep links to the background-activity page
- Per-habit rollover, Saturday week start, more theme options, dynamic colour
- Widgets, skip day, count habits, charts, accounts or sync (out of MVP)
