# Plan: M1 (theme, Today screen, mark done + undo)

## Goal
On the phone: add a habit with test data, tap done, close and reopen the app, the habit is still done.

## What exists now (from M0)
- data/: HabitEntity, HabitLogEntity (unique habit_id+date, FK cascade), HabitDao (has `observeActiveHabits()` and `observeDoneLogsForDate(date)`), HabitDatabase (`getInstance`), HabitRepository (`markDone`, `undoDone`, `addHabit`, clock injected).
- logic/: FreqType, StreakCalculator. provider/: HabitContract.
- ui/theme/: template Color.kt (Purple), Theme.kt (dynamicColor = true), Type.kt (bodyLarge only, letterSpacing 0.5).
- MainActivity shows the template Greeting. No Application class, no ViewModel.
- Already on classpath: activity-compose (brings activity-ktx `by viewModels` and lifecycle-viewmodel), compose material3, compose ui-test-junit4 (androidTest), coroutines-test (test + androidTest).

## Needs owner approval
- No new library is needed (see open question 1). No build.gradle version change.
- ui.md Direction is marked DRAFT. M1 builds the theme from it (graphite ramp + ember accent, tally-stroke done mark). Owner confirms before step 3 (open question 2).

## Design decisions (coder follows unless owner says otherwise)
- Manual DI: `GrimTrackApp : Application` holds one `AppContainer` (database + repository). Registered in the manifest with `android:name`.
- ViewModel created in MainActivity with `by viewModels { factory }` (activity-ktx, already present). Screen is stateless: `TodayScreen(state, onToggle)`. State collected with `collectAsState()` (compose runtime). No `lifecycle-viewmodel-compose`, no Navigation in M1 (one screen).
- Today list = all active habits (not archived). Filtering by weekday / X-per-week is M2 (its "Done when" covers it). All M1 test data is daily.
- Mark done + undo = one tap toggles: not done -> `markDone`, done -> `undoDone`. No snackbar (open question 3).
- "Today" is a `MutableStateFlow<LocalDate>` in the ViewModel, from an injected `today: () -> LocalDate`. MainActivity calls `viewModel.refreshDate()` in `onResume` so a new day shows after midnight.
- Repository gets `observeToday(date): Flow<List<TodayHabit>>` combining `observeActiveHabits()` and `observeDoneLogsForDate(date)`. `TodayHabit(habit: HabitEntity, done: Boolean)` lives in data/.
- Test data: on first start of a debuggable build with an empty DB, insert 3 realistic daily habits ("Read 20 pages", "Walk 30 min", "Stretch"). Debug check at runtime via `ApplicationInfo.FLAG_DEBUGGABLE` (no `buildConfig` flag, no gradle change). Open question 4.
- Theme (ui.md): `dynamicColor = false`. Dark and light schemes from the graphite ramp: background, surface (card), surfaceContainerHigh (raised), onSurface (text), onSurfaceVariant (secondary), outline (muted), outlineVariant (text at 8% alpha), primary = ember (#E8743B dark / #C2410C light), error per ui.md. tonalElevation 0, surfaceTint = surface color. Font stays Roboto (FontFamily.Default). Typography: sizes 12/14/16/22-28/32-40, weights 400/500, letterSpacing 0 below 16sp, tnum on figure styles.
- Today screen layout: title = date as "Tue 1 Dec" (pattern `EEE d MMM`, device locale), no greeting. One-line rows 56dp: habit name + done toggle (48dp touch target) on the right. Done toggle shows the tally-stroke drawable in accent when done, a neutral hairline box when not. Row background neutral. Toggle animates color only, 120-180ms, ui.md easing. No habit icon in rows yet (icon picker and Material Symbols assets come with M2). Empty state: one line "No habits yet" (Add button arrives in M2).
- Copy in strings.xml, sentence case, no periods or exclamation marks. Content descriptions: "Mark done" / "Undo done" with the habit name.
- Do not rename the app label (stays "GrimTrack").

## Files

### Create (main, under `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\`)
- `GrimTrackApp.kt`: Application, holds AppContainer, runs debug seed
- `AppContainer.kt`: database + repository (manual DI)
- `data\TodayHabit.kt`: `TodayHabit(habit, done)`
- `data\DebugSeed.kt`: `seedIfEmpty(repository)` (inserts the 3 daily habits only when there are none)
- `ui\today\TodayViewModel.kt`: state `TodayUiState(date, habits)`, `onToggle(habitId)`, `refreshDate()`, Factory
- `ui\today\TodayScreen.kt`: stateless screen + row composable + previews
- `ui\today\DateTitle.kt`: `formatTodayTitle(date, locale)` -> "Tue 1 Dec"
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\res\drawable\ic_tally_stroke.xml`: one slanted stroke, 24dp vector (the signature mark)

### Change
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\data\HabitRepository.kt`: add `observeToday(date)` and `hasAnyHabit()` (or reuse `observeActiveHabits().first()` in the seed)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\ui\theme\Color.kt`: replace template colors with ui.md palette
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\ui\theme\Theme.kt`: dynamicColor false, full dark/light schemes
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\ui\theme\Type.kt`: ui.md sizes, weights, letter spacing, tnum
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\MainActivity.kt`: remove Greeting, show TodayScreen, ViewModel via `by viewModels`, `refreshDate()` in onResume
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\AndroidManifest.xml`: `android:name=".GrimTrackApp"`
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\res\values\strings.xml`: Today copy

### Create (tests)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\ui\today\DateTitleTest.kt` (JVM)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\ui\today\TodayViewModelTest.kt` (JVM, real HabitRepository on a fake DAO, `Dispatchers.setMain`)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\data\FakeHabitDao.kt` (JVM test helper, implements HabitDao with in-memory MutableStateFlows)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\androidTest\java\com\rishi\habits\data\HabitRepositoryTest.kt` (add tests below)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\androidTest\java\com\rishi\habits\data\DebugSeedTest.kt` (on phone, in-memory DB)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\androidTest\java\com\rishi\habits\ui\today\TodayScreenTest.kt` (on phone, `createComposeRule`)

## Tests to write first

### DateTitleTest (JVM)
- `formatTodayTitle_tuesday1Dec2026_isTue1Dec`: title format matches ui.md, Locale.UK fixed in the test.
- `formatTodayTitle_singleDigitDay_noLeadingZero`: "Wed 2 Dec", not "02".

### TodayViewModelTest (JVM, fixed clock and fixed today)
- `initialState_listsActiveHabitsNotDone`: state has the date and all active habits with done = false.
- `onToggle_notDone_marksDoneForToday`: a done log for today's epoch day exists, state shows done.
- `onToggle_done_undoes`: second tap removes the log, state shows not done.
- `archivedHabit_notListed`
- `doneYesterday_notDoneToday`: a log for yesterday does not mark today done.
- `refreshDate_nextDay_resetsDoneState`: after the day changes, the habit shows not done and the title date moves.

### HabitRepositoryTest additions (on phone, real Room)
- `observeToday_doneHabitFlaggedOthersNot`: combine of habits + done logs is correct against real SQL.
- `observeToday_emitsAgainAfterUndo`: Flow updates after `undoDone` (what the UI relies on).

### DebugSeedTest (on phone)
- `seedIfEmpty_emptyDb_insertsThreeDailyHabits`
- `seedIfEmpty_runTwice_stillThree`: no duplicates on every app start.

### TodayScreenTest (on phone, stateless screen)
- `showsDateTitleAndHabitNames`
- `tapDoneToggle_callsOnToggleWithHabitId`
- `doneHabit_toggleHasUndoContentDescription`: done state visible to accessibility.
- `emptyList_showsNoHabitsYet`

## Steps (each ends with a check)
1. Owner answers open questions (at least 2 and 4). Check: answers in chat.
2. Write `DateTitleTest`, see it fail, write `ui/today/DateTitle.kt`. Check: `./gradlew.bat test` -> DateTitleTest green.
3. Theme: Color.kt, Theme.kt, Type.kt per ui.md. Check: `./gradlew.bat assembleDebug` green; Compose preview of the template screen shows graphite background in dark and light.
4. Write HabitRepositoryTest additions, then `data/TodayHabit.kt` and `HabitRepository.observeToday`. Check: `./gradlew.bat connectedDebugAndroidTest` -> new repo tests green, old 14 still green.
5. Write `FakeHabitDao` + `TodayViewModelTest`, see it fail, write `ui/today/TodayViewModel.kt`. Check: `./gradlew.bat test` -> TodayViewModelTest green, all M0 JVM tests still green.
6. Write `TodayScreenTest`, then `ic_tally_stroke.xml`, strings.xml entries, `ui/today/TodayScreen.kt`. Check: `./gradlew.bat connectedDebugAndroidTest` -> TodayScreenTest green.
7. Write `DebugSeedTest`, then `data/DebugSeed.kt`, `AppContainer.kt`, `GrimTrackApp.kt`, manifest `android:name`. Check: connectedDebugAndroidTest -> DebugSeedTest green.
8. Wire MainActivity (remove Greeting, `by viewModels`, onResume refresh). Check: `./gradlew.bat assembleDebug` green; app opens on the phone showing the date title and 3 habits.
9. Manual "Done when" on the phone: tap done on one habit, swipe the app away from recents, reopen -> still done. Tap again -> undone, reopen -> still undone. Check in dark and light system theme. Coder records result in docs/progress.md.
10. Full run: `./gradlew.bat test` and `./gradlew.bat connectedDebugAndroidTest` green; test-runner writes docs/test-report.md. Reviewer (Opus) reviews against ui.md (audit format), then commit.

Note: debug seed only touches an empty DB. If the owner already has data from M0 testing, uninstall first or clear app data.

## Open M0 items
None carried over. M1 does not call `streakFor` (Flow.first()), does not change indexes, and does not use X_PER_WEEK streaks.

## Open questions for the owner
1. No new library: ViewModel via `by viewModels` in MainActivity and `collectAsState()`. `lifecycle-viewmodel-compose` and Navigation Compose wait until M2 needs a second screen. OK? Default: yes.
2. Confirm ui.md Direction (graphite ramp, ember accent, slanted tally stroke as the done mark, Roboto for now). Default: confirm as written.
3. Undo = tap the done toggle again (no snackbar). Default: yes.
4. Test data = 3 daily habits auto-inserted on first start of debug builds with an empty DB (since Add screen is M2). Alternative: a debug-only "Add test habit" button. Default: auto-seed.
5. Today shows all active habits in M1; weekday / X-per-week filtering lands in M2. Default: yes.

## Later (not in M1)
- Weekday / X-per-week filtering on Today (M2)
- Add/edit/delete screens, icon picker, Material Symbols drawables, Navigation Compose, lifecycle-viewmodel-compose (M2)
- Streak figure on Today or detail (M3)
- IBM Plex fonts (needs owner OK)
- themes.xml parent is Light: possible white flash on launch in dark mode. Fix only if owner sees it
- Remove debug seed once M2 Add screen exists
