# Plan: M3 (history calendar, current and best streak)

## Goal
A 7-day streak seeded in tests shows as 7 on screen.

## What exists now (M0-M2)
- logic/: `StreakCalculator.calculate(freqType, freqDays, doneDates, today): Streak(current, best)` (daily = days, weekdays = scheduled days, x_per_week = Mon-start weeks), `FreqType.isScheduled`, `isDueOn`. 24+ unit tests.
- data/: `HabitDao` (no `observeHabitById`, no suspend logs query), `HabitRepository.streakFor` reads logs with `observeLogsForHabit(id).first()` (M0 #3). `FakeHabitDao` in JVM tests.
- ui/: `AppNavHost` routes `today`, `edit?habitId=`. Today row tap opens edit (`onOpenHabit`, onClickLabel "Edit habit"). `HabitPalette.shade(color)` / `HabitPalette.resolve(id, dark)` + `LocalIsDarkTheme` for per-habit colour; palette shades already tested >= 3:1 on background, card and raised in both themes (HabitPaletteContrastTest). `ic_tally_stroke` (done mark).
- Baseline: `./gradlew.bat test` 88 pass, `connectedDebugAndroidTest` 39 pass on CPH2691.

## Needs owner approval
- No new library, no build.gradle change, no Room schema change (two new DAO queries only, Room stays version 1).
- New screen (History) and a Today change (row tap opens History): approving this plan counts as the ui.md look-change OK.
- Streak fire symbol (fixed orange + yellow) with a looping animation, and the streak number in orange (owner decisions): break current ui.md rules, see "ui.md conflict" and question 8. The rule file is changed only after the owner OKs it in their own words.
- Open questions below.

## ui.md conflict (owner request vs current rules)
The owner asked for a fire symbol above the streak number, orange with yellow, with a small looping animation, and the number in the fire's orange. Current ui.md says:
- Layout and details: "Streak = label, big figure, "best 31". No sparklines, icons or decoration added"
- Motion: "No infinite or pulsing animation"
- Color: "Never: hue gradients, gradient text ...". The default below (two flat layers, solid orange number) does not break this. A gradient fire would (question 12); gradient number text is ruled out for the same reason.
- Color: orange = the app accent, allowed for "one key figure": the streak number in orange fits that rule.
- (Icons: "No emoji anywhere, including fire streaks": not broken, the fire is a Material Symbols vector, not an emoji.)
Proposed exception line for ui.md (added the way M2's per-habit colour line was, only after owner OK): "Owner approved (M3): History streak block shows the Material Symbols local_fire_department icon above the figure, outer flame in orange (#FF7A00 / #C2410C), inner flame in yellow (#FFF01F / #876400), same for every habit; the figure is solid orange too. Fire and figure are muted grey at 0. One gentle flicker loop on the fire only (graphicsLayer scale 1.0-1.06 + alpha, 1200ms), off when system animations are off. Nowhere else."

## Design decisions (coder follows unless owner says otherwise)
- Flow: Today row tap -> History screen for that habit. History top row: back icon, habit name (titleLarge, ellipsized), trailing edit icon button -> edit screen. (Question 1.)
- History is read-only in M3: no tapping days to mark them (question 2).
- Streak shown only on History (question 3).
- Streak block, top to bottom, centred:
  1. Label "Current streak" (bodyMedium, secondary) (question 9).
  2. Fire, 40dp, `testTag("streak_fire")`, decorative (contentDescription null). Two layers in one Box, same size and position:
     - outer flame `ic_fire_outer.xml` tinted orange (dark #FF7A00, light #C2410C)
     - inner flame `ic_fire_inner.xml` tinted yellow (dark #FFF01F, light #876400)
     - The two drawables come from the Material Symbols Outlined `local_fire_department` path, split into its outer and inner subpaths by the coder (same 960 viewport, so they line up). If the path does not split cleanly, coder stops and reports.
     - Colours are fixed (not the habit colour), read from `ui/theme/FireColors.kt`, which reuses the palette orange and yellow shades for the current theme (`HabitPalette.resolve(HabitPalette.colors[0|1], dark)`), so the existing 3:1 contrast checks cover them.
  3. Figure: 40sp, tnum, weight 500, solid orange `FireColors.outer(dark)` (owner decision, resolves Q4/Q11). No gradient text. Unit after or under the figure in secondary text: plurals "day/days" for daily and weekdays, "week/weeks" for per week.
     - Contrast (large text needs >= 3:1, computed with the WCAG formula): dark #FF7A00 on background #141415 = 7.0:1, on card #19191b about 6.7:1; light #C2410C on background #fafafa = 5.0:1, on card #ffffff = 5.2:1. All pass, even the 4.5:1 normal-text bar. Pinned by a JVM test.
  4. "best %1$d" in secondary text.
  - Streak 0: fire layers and figure all muted grey (`outline`: dark #85858b, light #737373), fire static. Muted grey on background: about 5.3:1 dark, 4.6:1 light, passes.
  - Figure node keeps `Modifier.testTag("streak_current")`, best line `testTag("streak_best")` (the calendar also shows "7" as a day number, so tests cannot match by text alone).
- Fire animation (Compose `rememberInfiniteTransition`, already on the classpath via the Compose BOM, no new library):
  - Scale 1.0 -> 1.06 and alpha 1.0 -> 0.85, 1200ms per direction, `RepeatMode.Reverse`, ui.md easing `CubicBezierEasing(0.22f, 1f, 0.36f, 1f)`. Applied once with `graphicsLayer` on the fire Box only (both layers move together; the number does not animate), `transformOrigin = TransformOrigin(0.5f, 1f)` so it flickers from its base. No size or padding animation.
  - Runs only when `flameAnimates(current, animationsOn)` is true: current > 0 and system animations on. Plain Kotlin in `logic/FlameAnimation.kt` (one function, JVM tested).
  - `animationsOn` = `Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f`, read in `AppNavHost` and passed into `HistoryScreen(animationsOn = ...)`. When false the infinite transition is not composed at all.
- Streak data is reactive: History observes the habit and its logs, so it updates without re-reading. Streak computed with `StreakCalculator` in the ViewModel, today from an injected `today: () -> LocalDate`.
- M0 #3 fix: add `suspend fun getLogsForHabit(habitId): List<HabitLogEntity>` to the DAO; `streakFor` uses it instead of `Flow.first()`. `streakFor` stays (for M5 ContentProvider); History does not call it.
- Calendar (pure Kotlin, logic/CalendarMonth.kt):
  - `monthGrid(month: YearMonth): List<LocalDate?>`: Monday-first, null for leading/trailing blanks, size a multiple of 7.
  - `CalendarDay(date, done, isToday, inRange, scheduled)`: inRange = firstDay <= date <= today; scheduled = `isDueOn(freqType, freqDays, date)`.
  - `firstDay` = min(createdAt as local date in the system zone, earliest done date). Zone injected (`ZoneId`) for tests.
  - Month range: from firstDay's month to today's month. Prev disabled at the first month, next disabled at the current month (question 6).
- Calendar look (ui.md: accent only on done days, everything else neutral steps):
  - Card on `surface`, radius 12dp, padding 16dp. Header row: prev chevron (48dp), month title "December 2026" (titleMedium, locale `MMMM yyyy`), next chevron (48dp). Weekday letter row (12sp, muted, narrow locale names, Mon first). 7 equal columns, 44dp tall cells, day number 14sp tnum.
  - Done: the tally stroke (`ic_tally_stroke`, 24dp) drawn across the number in the habit shade, number stays onSurface (question 5).
  - Today: 1dp hairline box (active state = hairline), radius 8dp.
  - In range and scheduled, not done: onSurfaceVariant number. Unscheduled (weekdays habit), before firstDay, or future: muted (outline) number. No red, no "missed" mark.
  - Each cell has a content description: "1 December, done" / "1 December" (full date, locale).
  - No entrance animation, no month swipe, no size animation. Month change is instant.
- Deleted habit: if History's habit becomes null (deleted from edit, or unknown id), state `gone = true` and the route pops back to Today. Edit's own close already pops only the edit route.
- No SavedStateHandle needed: habitId comes from the nav route argument, which survives process death; the shown month resets to the current month (fine).
- The keyboard nav-bar gap (M2 carry-over) is not touched: History has no text field.
- Copy (strings.xml, sentence case, no periods): `history_open` "Show history" (Today row onClickLabel), `history_edit` "Edit habit", `streak_current` "Current streak", plurals `streak_days` (one "day", other "days"), plurals `streak_weeks` (one "week", other "weeks"), `streak_best` "best %1$d", `month_previous` "Previous month", `month_next` "Next month", `calendar_day_done` "%1$s, done". Back reuses `edit_back`.
- Drawables (Material Symbols Outlined 24px, weight 400, hand-converted like M2): `ic_chevron_left.xml`, `ic_chevron_right.xml`, `ic_edit.xml`, `ic_fire_outer.xml` + `ic_fire_inner.xml` (both from `local_fire_department`) (question 7).

## Files

### Create (under `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\`)
- `logic\CalendarMonth.kt`: `monthGrid`, `CalendarDay`, `calendarDays(month, doneDates, freqType, freqDays, firstDay, today)`
- `logic\FlameAnimation.kt`: `fun flameAnimates(current: Int, animationsOn: Boolean): Boolean`
- `data\HabitHistory.kt`: `data class HabitHistory(val habit: HabitEntity, val doneDates: Set<LocalDate>)`
- `ui\theme\FireColors.kt`: `object FireColors { fun outer(dark: Boolean): Color; fun inner(dark: Boolean): Color }` (palette orange / yellow shades; `outer` is also the streak number colour)
- `ui\history\MonthTitle.kt`: `formatMonthTitle(month: YearMonth, locale: Locale)` (like DateTitle)
- `ui\history\HistoryViewModel.kt`: `HistoryUiState(habit, streak, month, days, canGoBack, canGoForward, loading, gone)`, `previousMonth()`, `nextMonth()`, Factory(repository, habitId, today = LocalDate::now, zone = ZoneId.systemDefault())
- `ui\history\HistoryScreen.kt`: stateless screen (state, animationsOn, onBack, onEdit, onPreviousMonth, onNextMonth), streak block with fire, calendar card, dark/light previews (previews pass animationsOn = false; one preview at streak 0)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\res\drawable\ic_chevron_left.xml`, `ic_chevron_right.xml`, `ic_edit.xml`, `ic_fire_outer.xml`, `ic_fire_inner.xml`

### Change
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\data\HabitDao.kt`: `observeHabitById(id): Flow<HabitEntity?>`, `suspend getLogsForHabit(habitId): List<HabitLogEntity>`
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\data\HabitRepository.kt`: `observeHistory(habitId): Flow<HabitHistory?>` (combine habit + logs, DONE status only); `streakFor` uses `getLogsForHabit`; drop the `first` import
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\ui\AppNavHost.kt`: route `history/{habitId}`; Today `onOpenHabit` -> history; History `onEdit` -> `edit?habitId=`; `gone` -> pop history route (resumed guard like Today); reads the animator duration scale for `animationsOn`
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\ui\today\TodayScreen.kt`: row onClickLabel `history_open` (one line)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\res\values\strings.xml`: copy above
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\.claude\rules\ui.md`: one exception line (see "ui.md conflict"), ONLY after the owner OKs it directly

### Tests (create or change)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\logic\CalendarMonthTest.kt` (JVM, new)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\logic\FlameAnimationTest.kt` (JVM, new)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\ui\theme\HabitPaletteContrastTest.kt` (JVM, add fire and number tests)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\ui\history\MonthTitleTest.kt` (JVM, new)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\ui\history\HistoryViewModelTest.kt` (JVM, new, FakeHabitDao)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\data\FakeHabitDao.kt` (add the 2 queries)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\androidTest\java\com\rishi\habits\data\HabitDaoTest.kt` (phone, add)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\androidTest\java\com\rishi\habits\data\HabitRepositoryTest.kt` (phone, add)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\androidTest\java\com\rishi\habits\ui\history\HistoryScreenTest.kt` (phone, new, stateless)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\androidTest\java\com\rishi\habits\ui\history\HistoryDoneWhenTest.kt` (phone, new: real in-memory Room + repository + ViewModel + screen)

## Tests to write first
Fixed date: today = Tue 2026-12-01. Feb 2027 starts on a Monday and has 28 days. Tests use `ZoneOffset.UTC`.

### Infinite animation in screen tests (no hangs)
- An infinite transition keeps the Compose test clock busy, so `waitForIdle` / auto-advance can hang or time out.
- Default for all screen tests: pass `animationsOn = false`, so the transition is never composed.
- Tests that need the animated path set `composeRule.mainClock.autoAdvance = false` before `setContent`, then `mainClock.advanceTimeBy(...)` by hand. Data that loads off the clock (Room in HistoryDoneWhenTest) is awaited with `composeRule.waitUntil(5_000) { onAllNodesWithTag("streak_current").fetchSemanticsNodes().isNotEmpty() }`.
- Coder confirms on the phone that each animated test finishes in seconds; if one still hangs, fall back to `animationsOn = false` there and note it in progress.md.

### CalendarMonthTest (JVM)
- `monthGrid_dec2026_oneLeadingBlankThen31Days`: first cell null, second = Dec 1, 31 dates, size % 7 == 0.
- `monthGrid_feb2027_startsMonday_exactlyFourWeeks`: size 28, no nulls.
- `monthGrid_trailingBlanksCompleteLastWeek`: Dec 2026 ends Thu -> 3 trailing nulls, size 35.
- `calendarDays_doneAndTodayFlags`: done set marks only those dates; only Dec 1 isToday.
- `calendarDays_futureAndBeforeFirstDay_notInRange`.
- `calendarDays_weekdaysHabit_unscheduledDayFlagged`: Mon+Wed mask -> Tue not scheduled, Mon scheduled.

### FlameAnimationTest (JVM)
- `zeroStreak_static`: (0, true) -> false.
- `animationsOff_static`: (7, false) -> false.
- `positiveStreakAnimationsOn_animates`: (1, true) -> true.

### HabitPaletteContrastTest additions (JVM)
- `fireColors_arePaletteOrangeAndYellowShades`: dark outer #FF7A00, inner #FFF01F; light outer #C2410C, inner #876400.
- `fireColors_atLeast3to1_onAllSurfaces`: both layers >= 3:1 on background, card, raised, dark and light (non-text graphic rule).
- `streakNumber_atLeast3to1_onBackgroundAndCard`: `FireColors.outer` vs background and card, dark and light, >= 3:1 (large text). Expected about 7.0 / 6.7 dark, 5.0 / 5.2 light. Passes on the current values; the tests pin them if colours change.

### MonthTitleTest (JVM)
- `formatMonthTitle_english`: Dec 2026, Locale.UK -> "December 2026".

### HistoryViewModelTest (JVM, FakeHabitDao, UnconfinedTestDispatcher, backgroundScope collector)
- `sevenSeededDays_streakSevenBestSeven`: Done when at ViewModel level (Nov 25 - Dec 1 done).
- `brokenStreak_keepsBest`: 5 days, gap, 2 days -> current 2, best 5.
- `markDoneElsewhere_updatesStreak`: repository.markDone(today) after load -> current goes up without a new ViewModel (proves reactive, no one-shot read).
- `perWeekHabit_streakUnitIsWeeks`.
- `startsOnTodaysMonth_nextDisabled`.
- `previousMonth_stopsAtFirstDayMonth`: habit created in Oct 2026 -> can go back to Oct, not Sep.
- `doneLogBeforeCreatedAt_extendsRange`: earliest done date earlier than createdAt -> that month reachable.
- `skipLog_notShownAsDone`.
- `habitDeleted_gone` and `unknownId_gone`.

### HabitDaoTest additions (phone)
- `observeHabitById_emitsHabitThenNullAfterDelete`.
- `getLogsForHabit_returnsOnlyThatHabitsLogsInDateOrder`.

### HabitRepositoryTest additions (phone)
- `observeHistory_doneDatesOnly_skipExcluded`.
- `observeHistory_nullAfterDelete`.
- Existing `streakFor_*` (3) stay green after the M0 #3 change.

### HistoryScreenTest (phone, stateless, animationsOn = false unless noted)
- `showsCurrentAndBest`: tag streak_current has text "7", streak_best has "best 12".
- `perWeek_showsWeeksUnit`.
- `fireIcon_shownAboveNumber`: node with tag `streak_fire` exists and its bounds top < streak_current top.
- `animatedFire_doesNotHang`: animationsOn = true, autoAdvance off, advanceTimeBy(600), streak_current still shows "7".
- `doneDay_hasDoneDescription`: "1 December, done" exists, a not-done day has no ", done".
- `prevDisabledAtFirstMonth_nextCallsOnNextMonth`.
- `editButton_callsOnEdit_backCallsOnBack`.
- Fire and number colours (orange/yellow vs muted at 0) are checked in the dark/light previews and on the phone, not by a screen test; the values are pinned by the JVM contrast tests.

### HistoryDoneWhenTest (phone) - the "Done when"
- `sevenSeededDays_showsSevenOnScreen`: in-memory Room, add habit, markDone Nov 25 - Dec 1 2026, HistoryViewModel(repo, id, today = Dec 1, UTC), autoAdvance off, set content `HistoryScreen(state, animationsOn = true, ...)`, `waitUntil` the tag appears, assert tag streak_current shows "7". (Runs the real animated path; fallback per the note above.)

### TodayScreenTest
- No new test. `tapRowName_callsOnOpenHabitWithId` must stay green (callback name unchanged).

## Steps (each ends with a check)
1. Owner answers the open questions, including the ui.md exception (question 8). If OK, the exception line is added to ui.md. Check: answers recorded in docs/progress.md, ui.md line present.
2. DAO: write HabitDaoTest additions + FakeHabitDao methods, see red (compile), add the 2 queries. Check: `./gradlew.bat test` green (88); `./gradlew.bat connectedDebugAndroidTest` HabitDaoTest green.
3. M0 #3: switch `streakFor` to `getLogsForHabit`. Check: existing HabitRepositoryTest streakFor tests green on the phone.
4. Repository: write the 2 HabitRepositoryTest additions, then `HabitHistory` + `observeHistory`. Check: HabitRepositoryTest green on the phone.
5. Logic: write CalendarMonthTest and FlameAnimationTest, see red, write `logic/CalendarMonth.kt` and `logic/FlameAnimation.kt`. Check: `./gradlew.bat test` green.
6. Fire colours: write the 3 HabitPaletteContrastTest additions, see red (compile), write `ui/theme/FireColors.kt`. Check: `./gradlew.bat test` green.
7. MonthTitleTest then `ui/history/MonthTitle.kt`. Check: `./gradlew.bat test` green.
8. HistoryViewModelTest, see red, write `HistoryViewModel.kt`. Check: `./gradlew.bat test` green.
9. Drawables (5, fire split into outer + inner) + strings.xml. Check: `./gradlew.bat assembleDebug` green; outer + inner overlay matches the original icon (preview or phone).
10. Screen: write HistoryScreenTest + HistoryDoneWhenTest, see red, write `HistoryScreen.kt` per ui.md (+ the exception). Check: both test classes green on the phone and finish without hanging; previews dark + light, streak 0 and 7 (owner, no IDE for coder).
11. Navigation: history route, Today row -> History, History edit -> Edit, gone -> pop, `animationsOn` from the animator duration scale; Today onClickLabel. Check: `./gradlew.bat assembleDebug` green, TodayScreenTest + EditHabitScreenTest still green.
12. Full run: `./gradlew.bat test --rerun-tasks` and `./gradlew.bat connectedDebugAndroidTest` green; test-runner writes docs/test-report.md. Runs BEFORE install, since connected tests uninstall the app.
13. Manual on phone (owner, after `./gradlew.bat installDebug`):
    a. Add a daily habit, tap its row -> History shows "Current streak", a grey still fire, grey 0 days, "best 0", this month, today boxed, next disabled.
    b. Back, mark it done, open again -> orange fire with yellow inner flame, gently flickering, orange "1", same for habits of any colour; best 1, today has the tally stroke. Undo -> 0, fire and number grey, fire still.
    c. Developer options -> Animator duration scale off -> fire still at 1 day. Turn back on.
    d. Weekdays habit: unscheduled days look muted.
    e. Edit icon -> edit -> save -> back on History with the new name. Edit -> delete -> lands on Today.
    f. Dark and light themes. Record result in docs/progress.md.
    (A 7-day streak cannot be made by hand in M3; HistoryDoneWhenTest proves it.)
14. Reviewer (Opus) reviews against ui.md (with the M3 exception), then commit "M3: history calendar and streaks".

## Open questions for the owner
1. Today row tap opens History (edit moves to a pencil icon on History)? Alternative: keep tap -> edit and add a history icon per row. Default: tap -> History.
2. History read-only (no marking past days)? Default: read-only; backfill goes to Later.
3. Streak only on History, not on Today rows? Default: History only.
4. ANSWERED (owner): streak number is solid orange like the fire (#FF7A00 dark, #C2410C light), muted at 0. Gradient text not used (ui.md bans it and solid orange already passes contrast).
5. Done day = tally stroke across the day number in the habit shade, today = hairline box? Default: yes.
6. Calendar goes back to the habit's created month (or earliest log), forward to the current month? Default: yes.
7. New icons (chevron left/right, edit, and local_fire_department split into outer + inner) hand-converted from Material Symbols like M2? Default: yes.
8. The fire, its loop and the orange number need the one exception line in "ui.md conflict" (History streak only). OK to add it? Default: yes, since the owner asked for it; the line is added only after the owner says so directly.
9. Keep the "Current streak" label above the fire? Default: yes (says what the number is; the fire is decorative to screen readers).
10. ANSWERED (owner): at streak 0 fire and number are both muted grey.
11. ANSWERED with 4.
12. Fire style: two flat layers (orange outer, yellow inner flame) or a yellow-to-orange vertical gradient? A gradient breaks ui.md "Never: hue gradients" and needs a second exception plus a brush instead of a tint. Default: two flat layers.
13. With the number now orange, the habit colour shows on History only in the calendar tally strokes. Fine? Default: yes.

## Later (not in M3)
- Mark or unmark past days from the calendar (backfill)
- Streak number on Today rows
- "2 of 3 this week" progress for X per week habits (Today and calendar); hide when week is met
- History "today" refresh after midnight while the screen stays open
- Unsaved-changes prompt on back from edit
- Archive UI (column exists)
- Drop redundant habit_id index (Room v2 migration)
- Name max length
- Form edits lost on process death (no SavedStateHandle), reviewer issue 11, owner deferred
- Possible nav-bar gap above the keyboard on edit (Scaffold innerPadding + imePadding, consumeWindowInsets in MainActivity): check on phone, not M3
