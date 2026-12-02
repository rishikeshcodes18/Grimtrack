# Plan: M3.1 delta (month heatmap with X days, review fixes)

## Goal
On Today, a 7-day streak shows "7" on the row badge, and each row's heatmap shows the whole current month (Mon-first, letter header, 4-6 rows) with the right done cells and, for a "Some days" habit, an X on every unscheduled day of the month.
(M3.1 is not in the PRD module table. Owner addition after M3, commit 49a88ae.)

## Starting point (M3.1 as built, uncommitted)
- Built per the previous M3.1 plan, see docs/progress.md "M3.1" steps 1-9. `./gradlew.bat test` 134 pass, `connectedDebugAndroidTest` 62 pass on CPH2691.
- `logic/Heatmap.kt`: `HeatCell { DONE, DUE, EMPTY }`, `heatmapStart`, `heatmap(...)` = 28 cells, last 4 Mon-Sun weeks.
- `TodayViewModel(repository, zone: ZoneId, today)`, `TodayRow(habit, done, streak, inWeeks, heatmap)`, Factory `(repository, today, zone)`.
- `TodayScreen.kt`: `HabitRowCard`, `Heatmap` (4x7, 12dp, gap 4, r4, `clearAndSetSemantics { testTag = "heatmap" }`), `StreakBadge` (`clearAndSetSemantics { contentDescription; text = figure; testTag }`).
- Data: `observeToday` = 2 Room flows (active habits + all done logs). Unchanged by this delta.
- Everything not named below stays as built (badge look, FireLayers, colours, card padding, tap -> History).

## Owner decisions (recorded)
- Range: whole current calendar month, resets on the 1st. 4-6 rows as the month needs, 7 columns, Monday first.
- Header: letter row "M T W T F S S" above the grid.
- X: for "Some days" (WEEKDAYS) habits, every unscheduled day of the month shows an X, future included. Muted grey.
- Card grows for 5- and 6-week months. Accepted.

## Design (coder follows unless owner says otherwise)

### Cells (logic, plain Kotlin)
- `enum class HeatCell { DONE, DUE, FUTURE, OFF, EMPTY }`. OFF = X. EMPTY = nothing drawn.
- `heatmap(freqType, freqDays, doneDates, firstDay, today): List<HeatCell>` keeps its name and params. Grid = existing `monthGrid(YearMonth.from(today))` from `logic/CalendarMonth.kt` (Mon-first, null blanks, size 28/35/42). `heatmapStart` and `WEEKS` deleted (no other user).
- Per cell, first rule that matches:
  1. null (before the 1st / after the last day) -> EMPTY
  2. date in doneDates -> DONE (also on an unscheduled day, as now)
  3. date before firstDay -> EMPTY (question 2)
  4. WEEKDAYS and not scheduled -> OFF (past and future)
  5. date after today -> FUTURE
  6. else -> DUE (daily, X-per-week every day, scheduled weekday)

### Data (no N+1)
- No change. The all-done-logs query stays: the streak needs logs older than the month, so limiting the query to the month would need a second query. Still 2 Room flows for the whole list.

### ViewModel (`TodayViewModel.kt`)
- Fix 4: `zone: () -> ZoneId = { ZoneId.systemDefault() }`, read in `toRow` each time (`zone()`).
- Fix 5: Factory params `(repository, zone: () -> ZoneId = { ZoneId.systemDefault() }, today: () -> LocalDate = LocalDate::now)`, same order as the constructor. `MainActivity` call `Factory(repository)` unchanged.
- Test call sites change from `TodayViewModel(repo, ZoneOffset.UTC) { today }` to `TodayViewModel(repo, { ZoneOffset.UTC }) { today }` (TodayViewModelTest, TodayDoneWhenTest). `TodayViewModel(repo) { today }` still compiles.
- Month reset: `refreshDate()` on resume already re-subscribes with the new day, so the grid switches month on the 1st. No new code.

### Screen (`TodayScreen.kt`, `Heatmap` and `StreakBadge` only)
- Header row above the grid, inside the same `clearAndSetSemantics` container (hidden from TalkBack): 7 letters from `DayOfWeek.getDisplayName(TextStyle.NARROW, locale)`, same source as History's weekday row (no strings exist for letters; History and Edit use java.time, so no strings.xml change). Each letter in a 12dp-wide box, 4dp gap, centred, `bodySmall` (12sp), `colorScheme.outline`, maxLines 1, no wrap. Then 4dp gap, then the grid.
- Grid rows = cells.size / 7 (4, 5 or 6). Cells 12dp, 4dp gap, r4 as now.
  - DONE: fill `HabitPalette.shade(color)` (as now)
  - DUE: fill `HeatDueDark/Light` (as now)
  - FUTURE: no fill, 1dp border in `HeatDueDark/Light`, r4 (question 1)
  - OFF: X = two diagonal lines, `drawBehind`, inset 3dp, stroke 1.5dp, round caps, `colorScheme.outline` (muted #85858b / #737373). No new drawable.
  - EMPTY: nothing
- Size: header 20dp (16 line + 4 gap) + grid 16n-4dp. Vs the built 4-week grid (60dp): 4-row month +20dp, 5-row +36dp, 6-row +52dp. All rows in one list share the month, so row heights stay equal (question 4).
- Fix 1 (TalkBack): badge Row uses `Modifier.semantics(mergeDescendants = true) { contentDescription = description; testTag = "streak_badge" }` instead of `clearAndSetSemantics { ...; text = figure }`. The badge becomes its own node, so the card's merged node is the name only ("Walk"), TalkBack reads the badge as "Current streak 7 days" (description wins over the "7" text), then the toggle. Fire icons keep `contentDescription = null`.
- Previews: previewDay Tue 15 Dec 2026, existing 4 rows (Gym is the Some days habit, so X shows), plus one light/dark pair stays. No other change.

### Contrast
- X and header letters use `outline`, already pinned >= 4.5:1 on the card by `streakBadgeFigure_atLeast4_5to1_onCard`. FUTURE border = due grey, faint by design (pinned >= 1.4:1 by `heatDueGrey_visibleOnCard`). No new colour, no new contrast test.

### Proposed ui.md M3.1 line (replaces the current one, only after owner OK in their own words)
"Owner approved (M3.1): each Today row is a card (r12) with a streak badge top-right above the done button: the M3 two-layer fire at 16dp (same colours, no animation) and the current streak figure 14sp tnum weight 500 in fire orange, both muted grey at 0. Below the name a heatmap of the current calendar month, Monday first, 4-6 rows, with a narrow weekday letter row above it (12sp, muted): 12dp cells, 4dp gap, r4; done = habit shade (>= 3:1 on card), due not done (past and today) = faint grey (#3A3A3D / #D4D4D8), future due = 1dp faint grey outline, unscheduled day of a Some days habit = thin X in muted grey, outside the month and before the habit's first day = empty. No intensity, labels beyond the letters, or motion. Rows grow past 56/72dp for this. Nowhere else"

## Files

### Change
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\logic\Heatmap.kt`: new enum values, month grid, rules above
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\ui\today\TodayViewModel.kt`: zone lambda, Factory order, `TodayRow` comment ("28-cell" -> month)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\ui\today\TodayScreen.kt`: `Heatmap` (header, rows, FUTURE, OFF), `StreakBadge` semantics, previews
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\.claude\rules\ui.md`: M3.1 line replaced, ONLY after owner OK
- Not changed: DAO, repository, `TodayHabit`, `Color.kt`, `strings.xml`, `MainActivity.kt`, `HistoryScreen.kt`, build files

### Tests
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\logic\HeatmapTest.kt` (JVM, rewrite)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\ui\today\TodayViewModelTest.kt` (JVM, update M3.1 tests + add)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\androidTest\java\com\rishi\habits\ui\today\TodayScreenTest.kt` (phone, update + add)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\androidTest\java\com\rishi\habits\ui\today\TodayDoneWhenTest.kt` (phone, rewrite)

## Tests to write first
Reference month Dec 2026: Dec 1 = Tue, grid 35 cells, index 0 blank (Mon 30 Nov), Dec d = index d, indexes 32-34 blank. Some days mask in tests = Mon+Wed+Fri: X days are Tue/Thu/Sat/Sun = 1,3,5,6,8,10,12,13,15,17,19,20,22,24,26,27,29,31 (18 cells).

### HeatmapTest (JVM, replaces the 4-week tests)
- `decemberGrid_35cells_mondayFirst_blanksOutsideMonth`: today Dec 1 -> size 35, index 0 and 32..34 EMPTY, index 1 DUE.
- `sixWeekMonth_42cells`: today Aug 2026 (1st = Sat) -> 42, index 5 = Aug 1.
- `fourWeekMonth_28cells`: today Feb 2027 (1st = Mon) -> 28, index 0 = Feb 1.
- `daily_pastNotDoneDue_todayDue_futureFuture`: today Dec 15 -> 1..15 DUE, 16..31 FUTURE.
- `doneDays_areDone`: done Dec 9..15 -> those 7 DONE.
- `someDays_everyUnscheduledDayIsOff_includingFuture`: Mon/Wed/Fri, today Dec 15 -> the 18 X indexes OFF; 16, 18, 21 FUTURE; 2, 4 DUE.
- `someDays_doneOnUnscheduledDay_showsDone`.
- `beforeFirstDay_empty_evenIfUnscheduled`: firstDay Dec 10, Mon/Wed/Fri -> 1..9 EMPTY (pins question 2), 10 OFF, 11 DUE.
- `perWeek_noOff_pastDueFutureFuture`: X_PER_WEEK 3, today Dec 15 -> no OFF, 1..15 DUE or DONE, 16..31 FUTURE.
- `firstOfMonth_previousMonthNotShown`: today Jan 1 2027, done Dec 31 2026 -> no DONE, index 4 = Jan 1 DUE.

### TodayViewModelTest (JVM)
- Update the 6 M3.1 tests to the month grid and the `{ ZoneOffset.UTC }` lambda: e.g. `sevenSeededDays_rowStreakSeven_...` uses today Dec 15, done Dec 9..15 -> streak 7, indexes 9..15 DONE, DONE count 7; `markDone_updatesStreakAndTodayCell` checks today's index; `refreshDate_nextMonday_movesWindow` becomes `refreshDate_firstOfNextMonth_resetsGrid` (Dec 31 done -> refresh to Jan 1 2027 -> 0 DONE, index 4 DUE).
- Fix 7 `createdLateUtc_firstDayIsNextDateInZone`: createdAt Dec 1 23:30 UTC, zone `{ ZoneOffset.ofHoursMinutes(5, 30) }`, today Dec 3 -> index 1 (Dec 1) EMPTY, index 2 (Dec 2) DUE. (With UTC index 1 would be DUE.)
- Fix 8 `perWeekStreak_lastWeekThreeOfThree_thisWeekInProgress_isOneWeek`: X_PER_WEEK 3, today Tue Dec 1, done Mon 23, Wed 25, Fri 27 Nov, nothing this week -> streak 1, inWeeks true.
- `zone_readEachTime`: zone lambda returns a var; change the var, call `refreshDate()` with a new day -> row uses the new zone (createdAt near midnight flips firstDay). Proves fix 4.
- `oneLogsFlowForAllRows` unchanged (no N+1).

### TodayScreenTest (phone)
- Fix 1 `card_mergedNodeIsNameOnly_badgeIsOwnNode`: merged node with text "Walk" has no ContentDescription and text ["Walk"]; merged node tag "streak_badge" has description "Current streak 7 days".
- The 3 `streakBadge_*` tests and `streakBadge_aboveDoneButton` switch to the merged tree (`useUnmergedTree = false`) since the figure is now a child Text; assertions unchanged.
- Fix 2 `heatmap_hiddenFromAccessibility` rewritten: heatmap node (unmerged) `onChildren().assertCountEquals(0)` (header letters are Text nodes, so this now fails if clearing breaks) and `onAllNodesWithText("M", useUnmergedTree = true).assertCountEquals(0)`. The old last assert (card description = badge) is dropped, it pinned the bug.
- `heatmap_sixWeekMonth_taller`: row with 42 cells vs 35 cells -> heatmap height grows by 16dp.
- `tapHeatmap_callsOnOpenHabitWithId` unchanged.

### TodayDoneWhenTest (phone, real Room) - the "Done when"
- `sevenDayStreak_showsSeven_monthHeatmapDoneAndXCells`: today Tue 15 Dec 2026, zone `{ ZoneOffset.UTC }`, created Nov 1. "Walk" daily done Dec 9..15; "Gym" Some days Mon/Wed/Fri done Dec 2, 4, 7, 9, 11, 14.
  - UI: Walk badge (merged, tag) text "7", description "Current streak 7 days".
  - State: Walk DONE exactly at 9..15; Gym DONE exactly at 2,4,7,9,11,14, OFF exactly at the 18 X indexes, FUTURE at 16,18,21,23,25,28,30.
  - Pixels (captureToImage of Gym's heatmap node): centre of Dec 2 cell = Gym shade, centre of Dec 1 cell = `outline` (X crossing). If this proves flaky on the phone, coder drops the pixel part and reports, state checks stay.

## Steps (each ends with a check)
1. Owner answers the questions and OKs the new ui.md line in their own words; line replaced. Check: answers in docs/progress.md, ui.md line present.
2. Logic: rewrite HeatmapTest, see red, change `Heatmap.kt`. Check: HeatmapTest green; VM/screen tests may be red until step 3/4.
3. ViewModel: TodayViewModelTest updates + 3 new, see red, zone lambda + Factory order. Check: `./gradlew.bat test` green (all JVM).
4. Screen: TodayScreenTest + TodayDoneWhenTest, see red, then `Heatmap` header/FUTURE/OFF/rows, `StreakBadge` semantics, previews, per ui.md + new M3.1 line. Check: `./gradlew.bat assembleDebug` green; TodayScreenTest and TodayDoneWhenTest green on CPH2691.
5. Full run: `./gradlew.bat test --rerun-tasks` and `./gradlew.bat connectedDebugAndroidTest` on CPH2691, then `installDebug` (connected tests uninstall the app). Test-runner writes docs/test-report.md.
6. Manual on phone (owner): (a) heatmap shows December, header M T W T F S S, Mon-first; (b) Some days habit has an X on every unscheduled day incl. future; (c) future due days read as outlines; (d) done/undo today fills/empties today's cell and moves the badge; (e) TalkBack: card says the name, then "Current streak N days", then the toggle; header and cells skipped; (f) dark and light. Result in docs/progress.md.
7. Reviewer (Opus) against ui.md, then commit "M3.1: Today month heatmap and streak badge".

## Open questions for the owner (defaults in brackets)
1. Future due days: empty or 1dp faint grey outline? [Outline: with an empty future, a daily habit on the 1st shows one cell under a full letter row and the grid shape is lost.]
2. Unscheduled days before the habit's first day: X or blank? [Blank: "before first day = blank" wins, the habit did not exist yet.]
3. X colour: muted grey `outline` (#85858b / #737373, ~5:1) is louder than the faint due grey (~1.5:1). Keep muted, or use the faint grey? [Muted, as asked, thin 1.5dp stroke.]
4. Card height: header adds 20dp on top of the extra rows, so vs the built card: +20dp (4-row month), +36dp (5-row), +52dp (6-row), not ~30dp. OK? [Yes.]
5. Header letters from java.time NARROW (same as History, locale-aware) instead of new strings? [Yes, no strings.xml change.]
6. Fix 1: badge as its own TalkBack stop (3 stops per row: name, streak, toggle)? [Yes.]
7. Done-when pixel check on 2 cells, dropped if flaky? [Yes.]
8. New ui.md M3.1 wording above? [Yes, added only after the owner says so directly.]

## Later (not in M3.1)
- Review item 3: `flowOn(Dispatchers.Default)` for the row mapping if Today stutters
- Review item 6: Today date does not tick at midnight while in the foreground (only on resume or tap)
- Limit the all-done-logs query (e.g. stop at the first gap) if Today gets slow with years of logs
- Heatmap summary for TalkBack ("12 of 20 done this month")
- History reuses one shared firstDay helper with Today (now duplicated rule, 2 places)
- Mark or unmark past days from the calendar (backfill)
- "2 of 3 this week" progress for X per week habits (Today and calendar); hide when week is met
- History "today" refresh after midnight while the screen stays open
- Unsaved-changes prompt on back from edit
- Archive UI (column exists)
- Drop redundant habit_id index (Room v2 migration)
- Name max length
- Form edits lost on process death (no SavedStateHandle), reviewer issue 11, owner deferred
- Possible nav-bar gap above the keyboard on edit (Scaffold innerPadding + imePadding, consumeWindowInsets in MainActivity): check on phone
- Review item 9 (4dp end padding): no change, recorded only

---

# M3.1 delta 2: completion ring

## Goal
Each Today card shows a static ring right of the heatmap: arc in the habit shade = done/live since the habit's first day (owner rules below), "60%" and "3/5" in the centre, "0%" and "0/0" with only the track (no arc) when live = 0; TalkBack reads "60 percent, 3 of 5 days" as its own stop; X-per-week habits created mid-week have a partial first week that is ignored by the streak (adds nothing, never breaks).

## Starting point (M3.1 + delta 1 + nits/tick, built, uncommitted)
- docs/progress.md "M3.1 delta" and "M3.1 nits + tick": `./gradlew.bat test` 137 pass, `connectedDebugAndroidTest` 67 pass on CPH2691. Heatmap at padding start 12dp, 12dp cells, fire badge, tick icons.
- `TodayViewModel.toRow` computes `firstDay = min(created day in zone, earliest done)`; `HistoryViewModel` has the same rule (line 55-56). The new function and the streak take this firstDay.
- `StreakCalculator.calculate(freqType, freqDays, doneDates, today)`: X-per-week weeks run from `weekStart(first done)`; the current week never breaks the run.
- Not changed: DAO, entities, Room schema, `Heatmap.kt`, `Color.kt`, `HabitPalette.kt`, build files, Edit.
- The earlier "month %" design (MonthProgress, figure under the toggle, "this month") is dropped, never built.

## Owner decisions (recorded, final)
- Period: all time since firstDay. No monthly reset.
- Daily / Some days: live = scheduled days from firstDay through yesterday; today counts (+1 done, +1 live) only when ticked, untick removes both. A tick on an unscheduled (X) day counts in neither, so % <= 100.
- X-per-week (Mon-Sun, target T):
  - Current (unfinished) week: each tick +1 done +1 live (done/done). Never breaks the streak.
  - Finished week: done >= req -> done/done (extra ticks count, 5 ticks = 5/5); done < req -> done/req (shortfall added to live), streak breaks.
  - req = T. Partial first week (firstDay not a Monday): req = 0 for the %, ticks still count +1 done +1 live, no shortfall at its end. Created Monday = full first week, normal rule (req T).
  - Streak: the partial first week is dropped from the streak units, so it adds nothing and never breaks, even with ticks. From the first Monday on the normal rule applies. Replaces the earlier reduced-requirement (fake days) rule.
- Look: ring in the empty area right of the heatmap, left of the badge/toggle column, vertically centred on the heatmap. Arc = habit shade, track = faint grey. Centre "60%" in primary text, "3/5" (done/live) smaller and muted under it.
- No new library, no build.gradle change, no DB change. Tests first.

## Design (coder follows unless owner says otherwise)

### Logic: new `logic/Completion.kt` (plain Kotlin)
```kotlin
// All-time done vs live counts. percent is a non-null Int, floored, 0 when live = 0.
data class Completion(val done: Int, val live: Int) {
    val percent: Int get() = if (live == 0) 0 else done * 100 / live
}
fun completion(freqType: FreqType, freqDays: Int, doneDates: Set<LocalDate>, firstDay: LocalDate, today: LocalDate): Completion
```
- Only dates in firstDay..today count (doneDates after today ignored, as StreakCalculator does).
- DAILY / WEEKDAYS: for d in firstDay..today with `isDueOn(freqType, freqDays, d)`: if d < today -> live++, and done++ if d in doneDates; if d == today and d in doneDates -> both ++.
- X_PER_WEEK: for each week w from weekStart(firstDay) to weekStart(today): n = done dates in w (>= firstDay, <= today).
  - w == weekStart(today): done += n, live += n.
  - else req = if (w == weekStart(firstDay)) max(0, T - (firstDay.dayOfWeek.value - 1)) else T; done += n; live += max(n, req).
- Own private one-line `weekStart` (StreakCalculator's is private; one line duplicated, no shared helper yet).
- Loop cost: one pass per day since firstDay (years = ~1000 iterations per row). Fine for MVP; noted under Later.

### Logic: `StreakCalculator.calculate` first-week change
- New last param `firstDay: LocalDate? = null`. null = old behaviour, so existing tests pass unchanged. `HabitRepository.streakFor` now passes firstDay too (see below).
- X_PER_WEEK only: if `isPartialFirstWeek(firstDay)`, the week `weekStart(firstDay)` is removed from the units (adds nothing, never breaks). Other weeks need count >= T. DAILY / WEEKDAYS ignore it.
- Callers that pass it: `TodayViewModel.toRow`, `HistoryViewModel`, `HabitRepository.streakFor`, the Today preview helper.
- First-week rule shared: `firstDayOf(createdAtMillis, doneDates, zone)` in `Completion.kt` (created day in zone or earliest done) is used by Today, History and the repository; `isPartialFirstWeek` is used by Completion and StreakCalculator. `streakFor(habitId, today, zone = systemDefault)` so the agent / ContentProvider streak matches Today and History.

### History
- Yes, affected: History passes firstDay too, so its current and best week streak match the Today badge. Only X-per-week habits created mid-week change: their partial first week is ignored. Daily / Some days unchanged. History UI untouched.

### ViewModel (`TodayViewModel.kt`)
- `TodayRow` + `val completion: Completion = Completion(0, 0)` (default keeps fixtures compiling).
- `toRow`: `completion = completion(freqType, habit.freqDays, item.doneDates, firstDay, day)`; streak call gets `firstDay`. Nothing else. Untick removes the log -> flow re-emits -> both counts drop by 1.

### Screen (`TodayScreen.kt`)
- `HabitRowCard` left column: `Heatmap(...)` is wrapped in `Row(verticalAlignment = CenterVertically) { Heatmap(..., Modifier.padding(start = 12.dp)); Box(Modifier.weight(1f), contentAlignment = Center) { CompletionRing(row.completion, habitColor) } }`. Ring is centred horizontally in the free space between heatmap and the right column, vertically on the heatmap (question 4).
- New private `CompletionRing(c: Completion, color: Color)`:
  - `Box(Modifier.size(72.dp)...)` with `Canvas(Modifier.matchParentSize())`: stroke 6dp, inset 3dp; track = full `drawArc(360)` in `HeatDueDark/Light` (the heatmap's faint grey); arc = `drawArc(startAngle = -90f, sweep = 360f * done / live, useCenter = false, Stroke(6dp, cap = Round))` in the habit shade. No arc when done = 0 (a round cap would draw a dot). No animation.
  - Centre Column(CenterHorizontally): percent `stringResource(today_completion_pct, p)` ("60%") 16sp weight 500 tnum, `colorScheme.onSurface`; fraction `today_completion_fraction` ("3/5") 12sp tnum, `colorScheme.outline`. Both maxLines 1, softWrap false, unbounded width (spill evenly at large font scale, no clip). live = 0: same layout, "0%" and "0/0", track only, no arc (owner decision, question 1).
  - Semantics, same pattern as `StreakBadge`: `clearAndSetSemantics { contentDescription = description; testTag = "completion_ring" }` (the figure texts stay out of TalkBack). description = plurals `today_completion_description` ("%1$d percent, %2$d of %3$d days", one: "... of %3$d day") keyed on live; live = 0 reads "0 percent, 0 of 0 days". Ring is `requiredSize(72.dp)` so it stays a circle on narrow widths.
  - TalkBack order per card (layout order): name, ring, streak badge, toggle (question 5).
- strings.xml (new): `today_completion_pct` "%1$d%%", `today_completion_fraction` "%1$d/%2$d", plurals `today_completion_description`. No `today_completion_none*` strings.
- Previews: `previewRow` also sets `completion = completion(...)` with its firstDay; streak call gets the same firstDay. One preview row created "today" (firstDay = previewDay, not done) shows "0%" and "0/0".

### Card height and width
- Height does NOT change. Heatmap column = 16 letters + 4 + grid (16n - 4) = 76 / 92 / 108dp for 4/5/6 rows; ring 72dp < 76, so the Row height stays the heatmap's. At large font scales the letter row grows, the ring stays 72dp.
- Width at 360dp: card 328, minus padding 20 and right column 48 = left column 260; heatmap 12 + 108 = 120; free 140dp for a 72dp ring. Name row untouched.
- Inner ring opening = 60dp. "100%" at 16sp ~ 36dp; "999/999" at 12sp ~ 45dp. At font scale 1.5 long fractions may touch the stroke; accepted (no clip), checked manually.

### Contrast
- Arc >= 3:1 on card and vs the grey track: already pinned by `heatDone_everyShade_atLeast3to1_onCardAndDueGrey`.
- Fraction in `outline`: pinned >= 4.5:1 on card by `streakBadgeFigure_atLeast4_5to1_onCard`.
- "60%" in `onSurface` on card: not pinned yet. Add `completionPercent_onSurface_atLeast4_5to1_onCard` (both themes). Expected green on arrival.

### Proposed ui.md line (replaces the earlier month % draft; added only after the owner OKs the wording directly)
"Owner approved (M3.1 completion ring): on each Today card, right of the heatmap and centred on it, one static ring 72dp, 6dp stroke, round caps: arc in the habit shade (>= 3:1 on card and track) for done/live since the habit started, rest a faint grey track (#3A3A3D / #D4D4D8); inside \"60%\" 16sp weight 500 tnum in primary text and \"3/5\" 12sp tnum muted under it; \"0%\" and \"0/0\" with no arc when nothing counts yet. No other rings or bars, no colour change by value, no motion. Nowhere else"

## Files

### Create
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\logic\Completion.kt`
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\logic\CompletionTest.kt`

### Change
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\logic\StreakCalculator.kt`: `firstDay` param, first-week req
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\ui\today\TodayViewModel.kt`: `TodayRow.completion`, `toRow`
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\ui\history\HistoryViewModel.kt`: pass firstDay to the streak (1 line)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\ui\today\TodayScreen.kt`: heatmap Row, `CompletionRing`, previews
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\res\values\strings.xml`: strings above
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\logic\StreakCalculatorTest.kt`: + first-week tests
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\ui\today\TodayViewModelTest.kt`: +3
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\ui\history\HistoryViewModelTest.kt`: +1
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\ui\theme\HabitPaletteContrastTest.kt`: +1
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\androidTest\java\com\rishi\habits\ui\today\TodayScreenTest.kt`: +4, 1 updated
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\androidTest\java\com\rishi\habits\ui\today\TodayDoneWhenTest.kt`: createdAt Dec 1 + ring asserts
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\.claude\rules\ui.md`: new line, ONLY after owner OK
- Not changed: DAO, entities, schema, `Heatmap.kt`, `Color.kt`, `HabitPalette.kt`, `HistoryScreen.kt`, build files

## Tests to write first
Reference Dec 2026: Tue 1 Dec. Weeks Mon 30 Nov-Sun 6, Mon 7-13, Mon 14-20, Mon 21-27. Some days mask = Mon+Wed+Fri. T = 3 unless named. Note: test habits must set createdAt; createdAt = 0L makes firstDay 1970 and live huge.

### CompletionTest (JVM, new)
Daily / Some days:
- `daily_liveThroughYesterday_todayUnticked_notCounted`: firstDay Dec 1, today Sat Dec 6, done 1, 2, 4 -> (3, 5), 60%.
- `daily_todayTicked_addsOneDoneOneLive`: + done Dec 6 -> (4, 6), 66% (pins floor, question 3).
- `daily_createdToday_unticked_isZeroZero_percentZero`: firstDay = today -> (0, 0), percent 0.
- `daily_createdToday_ticked_isOneOne`: -> (1, 1), 100%.
- `daily_allTime_noMonthlyReset`: firstDay Nov 20, today Dec 2, done Nov 20..30 -> (11, 12).
- `someDays_onlyScheduledDaysLive`: firstDay Mon Dec 7, today Mon Dec 14 unticked, done 7, 9 -> live 7, 9, 11 -> (2, 3).
- `someDays_tickOnXDay_ignored_neverAbove100`: as above + done Tue 8, Thu 10 -> (2, 3); all scheduled + X days done -> (3, 3) = 100.
- `someDays_todayScheduledTicked_counts`: + done Dec 14 -> (3, 4).
- `someDays_todayUnscheduledTicked_ignored`: today Tue Dec 15, done 7, 9, 11, 14, 15 -> (4, 4).
X-per-week:
- `perWeek_currentWeek_eachTickAddsOneOne`: firstDay Mon Dec 7, today Thu Dec 10, done 7, 8 -> (2, 2); none -> (0, 0).
- `perWeek_finishedWeekMet_doneOverDone`: done 7, 9, 11, today Mon Dec 14 -> (3, 3).
- `perWeek_extraTicksCount_fiveOfFive`: done 7..11 -> (5, 5).
- `perWeek_finishedWeekShort_addsShortfall`: done 7 only, today Dec 14 -> (1, 3), 33%.
- `perWeek_shortWeekThenMetWeek`: done 7 + 14, 15, 16, today Mon Dec 21 -> (4, 6), 66%.
- `perWeek_createdSunday_oneTick_isOneOne`: firstDay Sun Dec 13, done 13, today Mon Dec 14 -> (1, 1).
- `perWeek_createdSunday_noTick_isZeroZero`: -> (0, 0), percent 0.
- `perWeek_createdWednesday_oneTick_countsOneOne_noShortfall`: firstDay Wed Dec 9, done 10, today Dec 14 -> (1, 1); done 9..12 -> (4, 4).
- `perWeek_createdWednesday_noTick_noShortfall`: -> (0, 0), 0%.
- `perWeek_createdWednesday_secondWeekNotExempt`: done 10 + 14, today Mon Dec 21 -> (2, 4).
- `perWeek_createdMonday_normalRule`: firstDay Mon Dec 7, done 7, today Dec 14 -> (1, 3).
- `perWeek_createdMidWeek_stillCurrentWeek_onlyTicks`: firstDay Wed Dec 9, today Fri Dec 11, done 9 -> (1, 1).

### StreakCalculatorTest (JVM, add; existing tests unchanged = null firstDay)
- `perWeek_createdSunday_oneTick_partialWeekAddsNothing`: firstDay Sun Dec 13, done 13, today Mon Dec 14 -> (0, 0).
- `perWeek_createdWednesday_partialWeekWithThreeTicks_addsNothing`: done 9, 10, 11 -> (0, 0).
- `perWeek_createdWednesday_partialWeekTicks_thenMetWeek_isOne`: done 10, 14, 15, 16, today Mon Dec 21 -> (1, 1).
- `perWeek_createdWednesday_noTickFirstWeek_notAdded_notBroken`: done 14, 15, 16 only -> (1, 1).
- `perWeek_createdWednesday_shortPartialWeek_neverBreaks`: partial week 1 tick, then two met weeks -> (2, 2).
- `perWeek_createdMonday_fullFirstWeek_metAddsOne`: firstDay Mon Dec 7, done 7, 8, 9, today Dec 14 -> (1, 1).
- `perWeek_createdMonday_shortFirstWeek_breaks`: done 7 + 14, 15, 16, today Dec 21 -> (1, 1).
- `perWeek_secondWeekShort_breaks`: firstDay Wed Dec 9, done 10 + 14, today Dec 21 -> (0, 0).
- `perWeek_currentWeekIsPartialFirstWeek_isZero`.
- `daily_firstDayIgnored`: same result with and without firstDay.

### HabitPaletteContrastTest (JVM)
- `completionPercent_onSurface_atLeast4_5to1_onCard`: dark and light. Expected green on arrival.

### TodayViewModelTest (JVM)
- `row_completion_fromLogs`: daily, created Dec 1 (UTC), today Sat Dec 6, done 1, 2, 4 -> completion (3, 5).
- `toggleToday_completionUpOneOne_untickBack`: same; `onToggle` -> (4, 6); `onToggle` again -> (3, 5).
- `perWeek_createdSunday_streakUsesFirstDay`: X_PER_WEEK 3, created Sun Dec 13, done 13, today Mon Dec 14 -> streak 0, completion (1, 1).

### HistoryViewModelTest (JVM)
- `perWeek_createdSunday_streakMatchesToday`: same fixture -> History current streak 0.

### TodayScreenTest (phone)
- `completionRing_showsPercentAndFraction_ownTalkBackStop`: completion (3, 5) -> merged node tag "completion_ring" has description "60 percent, 3 of 5 days"; unmerged texts "60%" and "3/5" exist.
- `completionRing_liveZero_showsZeroPercentZeroZero`: (0, 0) -> "0%" and "0/0" present, no "–", description "0 percent, 0 of 0 days".
- `completionRing_rightOfHeatmap_leftOfToggle_centredOnHeatmap`: ring size 72dp; ring left >= heatmap right; ring right <= toggle left (and badge left); ring centre Y == heatmap centre Y (+-1dp).
- `card_heightUnchanged_byRing`: 4-row month card: card bottom - heatmap bottom == 16dp.
- Update `card_mergedNodeIsNameOnly_badgeIsOwnNode`: fixture gets completion (3, 5); card text still ["Walk"], no description.

### TodayDoneWhenTest (phone, real Room)
- Fixture createdAt -> Dec 1 2026 00:00 UTC for both habits (heatmap asserts unchanged: Dec 1 is not before firstDay). Today Tue Dec 15:
  - Walk daily, done 9..15: live Dec 1..14 = 14 + today ticked = 15, done 7 -> "46%" (46.7 floored), "7/15", description "46 percent, 7 of 15 days".
  - Gym Mon/Wed/Fri, done 2, 4, 7, 9, 11, 14: scheduled Dec 1..14 = those 6, today Tue unscheduled -> "100%", "6/6".

## Steps (each ends with a check)
1. Owner answers the questions and OKs the ui.md line in their own words; line added (the month % draft is not used). Check: answers in docs/progress.md, line in ui.md.
2. Logic: CompletionTest, see red, write `Completion.kt`. Check: CompletionTest green.
3. Streak: new StreakCalculatorTest cases, see red, add `firstDay`. Check: all StreakCalculatorTest green (old ones unchanged).
4. Contrast: add the test. Check: green on arrival (record); if red, stop and report, no colour change without owner.
5. ViewModels: Today +3, History +1, see red, `TodayRow.completion`, `toRow`, History streak call. Check: `./gradlew.bat test` green (137 + 21 + 6 + 1 + 4 = 169).
6. Screen: TodayScreenTest + TodayDoneWhenTest, see red, then strings, `CompletionRing`, heatmap Row, previews, per ui.md + new line. Check: `./gradlew.bat assembleDebug` green; both test classes green on CPH2691.
7. Full run: `./gradlew.bat test --rerun-tasks`, `./gradlew.bat connectedDebugAndroidTest` on CPH2691, then `installDebug`. Test-runner writes docs/test-report.md.
8. Manual on phone (owner, with M3.1 step 6): (a) ring right of the heatmap, centred on it, card not taller; (b) % and fraction match a hand count for one daily and one X-per-week habit; (c) tick/untick today moves both numbers by 1; (d) a habit created today shows "0%" and "0/0" and an empty track, then 100% "1/1" after tick; (e) TalkBack: name, "N percent, D of L days", streak, toggle; (f) dark and light; (g) largest font: text readable, nothing clipped. Result in docs/progress.md.
9. Reviewer (Opus) against ui.md, then one commit for all M3.1 work: "M3.1: Today month heatmap, streak badge, completion ring".

## Open questions for the owner (defaults in brackets)
1. live = 0: (decided by owner) "0%" and "0/0", track only, no arc.
2. X-per-week partial first week (owner decided): ignored for the streak, ticks count in the % but add no shortfall.
3. Rounding: floor or nearest? [Floor: 100% only when nothing missed; 2/3 shows 66%, Done-when Walk 46%.]
4. Ring horizontal spot: centred in the free space between heatmap and the right column, or right next to the heatmap (16dp gap)? [Centred.]
5. TalkBack order name, ring, streak, toggle (ring first because it sits left)? [Yes.]
6. History streak also uses the new first-week rule so Today and History agree? [Yes.]
7. ui.md: the ring line above (exception to "no rings"), replacing the month % draft? [Yes, added only after the owner OKs the wording directly.]
8. One commit for all M3.1 work? [Yes.]

## Later (not in this delta)
- Shared `weekStart` / firstDay helpers (now duplicated in Completion, StreakCalculator, Today and History VMs)
- Completion loop is one pass per day since creation; cache or compute per week if Today gets slow
- Completion in History
- Weekly "2 of 3 this week" on Today for X-per-week habits (already listed above)
- TalkBack summary of the heatmap (already listed above)

---

# M3.2: select, delete many, reorder

## Goal
On the phone (Today screen): long-press and drag a habit to a new place, close and reopen the app, the order stays; long-press to select two habits, delete them after the confirm, they and their logs are gone and selection mode ends.

## Scope note (recorded)
- Both features are outside the MVP list in CLAUDE.md ("MVP scope (do not add more)"). The owner chose to add them (via lead agent). Not in the PRD module table; owner addition after M3.1.
- The owner OKs a new `habits.sort_order` column. CLAUDE.md "Data (Room)" line changes as part of this plan (step 1), only after the owner OKs the exact edit directly.

## Starting point
- M3.1 (+ delta 1, delta 2, first-week rule) built, uncommitted: `./gradlew.bat test` 180 pass, `connectedDebugAndroidTest` 74 pass on CPH2691 (docs/progress.md). Question 1: commit M3.1 first.
- DB version 1, `exportSchema = true`, `ksp room.schemaLocation = app/schemas`, only `1.json` exists. No migration yet. No `room-testing` dependency.
- `HabitDao.observeActiveHabits` orders by `created_at`. `deleteHabit(entity)` is single; logs go by FK `ON DELETE CASCADE` (pinned by HabitRepositoryTest from M2).
- Today shows only habits due today (or done today), not all habits. Header row = date title + "+" `IconButton`. Card = `clickable` (opens History) + `DoneToggle` (toggleable). `LazyColumn` item 0 = header, then optional empty item, then cards keyed by `habit.id`.
- There is no ContentProvider yet (M5). Only `provider/HabitContract.kt` exists.
- Drawables: no close or delete icon yet.

## Owner decisions (recorded, gesture option A)
- Long-press a card -> selection mode; a long-press released without moving selects that card.
- Selection mode: tap toggles; selected = tick + raised surface; top bar "N selected", bin, close; Back exits; done toggles and "+" disabled; reorder disabled.
- Delete: confirm "Delete N habits?" that says their history goes too; no undo; selection ends after delete; one batched DAO delete.
- Long-press then drag moves the card up/down, auto-scroll near the edges. Hand-written Compose gestures, no library. Order persists at drag end in `sort_order`; new habits at the bottom (max + 1); archived habits keep a stable place.
- Tests first; JVM tests for the reorder logic.

## Design (coder follows unless owner says otherwise)

### Contract and entity
- `HabitContract.Habits.SORT_ORDER = "sort_order"`.
- `HabitEntity` + `@ColumnInfo(name = Habits.SORT_ORDER, defaultValue = "0") val sortOrder: Int = 0` (last field). `defaultValue` must match the migration's `DEFAULT 0` or Room's schema check fails.
- `HabitForm.applyTo` copies the entity, so edit keeps `sortOrder` (pinned by a test). `toEntity` leaves 0; `addHabit` overwrites it.

### Migration (`data/Migrations.kt`, new)
```kotlin
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE habits ADD COLUMN sort_order INTEGER NOT NULL DEFAULT 0")
        // Backfill: current order = created_at, then id. 0..n-1, archived included.
        db.execSQL("UPDATE habits SET sort_order = (SELECT COUNT(*) FROM habits h2 WHERE h2.created_at < habits.created_at OR (h2.created_at = habits.created_at AND h2.id < habits.id))")
    }
}
```
- Use Contract constants in the SQL strings. Backfill does not touch `updated_at`/`synced` (question 5).
- `HabitDatabase`: `version = 2`, `.addMigrations(MIGRATION_1_2)` in `getInstance`. KSP writes `app/schemas/.../2.json`; commit it with `1.json`.
- No destructive fallback.

### DAO (`HabitDao.kt`)
- `observeActiveHabits`: `ORDER BY sort_order, id` (id breaks ties).
- `@Query("SELECT * FROM habits ORDER BY sort_order, id") suspend fun getAllHabitsOrdered(): List<HabitEntity>` (archived included, for renumbering).
- `@Query("SELECT COALESCE(MAX(sort_order) + 1, 0) FROM habits") suspend fun nextSortOrder(): Int`.
- `@Query("DELETE FROM habits WHERE id IN (:ids)") suspend fun deleteHabits(ids: List<Long>): Int` - one statement, logs cascade.
- `@Update suspend fun updateHabits(habits: List<HabitEntity>)` - Room runs a list update in one transaction, so one invalidation and one Today emission.
- `FakeHabitDao` mirrors all five (sort by sortOrder then id, cascade, counters `deleteHabitsCalls`, `updateHabitsCalls`).

### Logic (`logic/Reorder.kt`, new, plain Kotlin)
```kotlin
// Item at `from` moved to `to`; others shift. from == to returns the same order.
fun <T> List<T>.moved(from: Int, to: Int): List<T>
// Today shows a subset. Visible ids take the slots the visible ids held in `all`; hidden ids keep their slots.
fun mergeOrder(all: List<Long>, visibleInNewOrder: List<Long>): List<Long>
// New sort_order = index in `order`. Returns only ids whose value changes.
fun renumber(current: Map<Long, Int>, order: List<Long>): Map<Long, Int>
```
- `moved` requires both indexes in range (require, like `FreqType`).
- `mergeOrder` requires `visibleInNewOrder` to be a permutation of the visible ids in `all`; ids not in `all` (deleted meanwhile) are dropped.
- Archived and not-due-today habits are "hidden": they never move, so the order is stable for them (question 4).

### Repository (`HabitRepository.kt`)
- `addHabit`: `sortOrder = dao.nextSortOrder()` plus the existing createdAt/updatedAt/synced.
- `deleteHabits(ids: Collection<Long>)` -> `dao.deleteHabits(ids.toList())`; empty = no call.
- `saveOrder(visibleInNewOrder: List<Long>)`: `all = dao.getAllHabitsOrdered()`; `order = mergeOrder(all ids, visible)`; `changes = renumber(...)`; `dao.updateHabits(changed rows .copy(sortOrder, updatedAt = clock(), synced = false))`; no change = no write. Read-then-write is not in one transaction; a concurrent add during a drop is a negligible race in a single-user app (noted under Later).

### ViewModel (`TodayViewModel.kt`)
- `TodayUiState` + `selected: Set<Long> = emptySet()`; `val selecting get() = selected.isNotEmpty()`.
- Selection kept in a `MutableStateFlow<Set<Long>>` combined into `state`; pruned to ids still in the list on each emission (a selected habit that leaves Today is dropped).
- Events: `onLongPress(id)` (adds id; while selecting, toggles), `onSelectToggle(id)`, `clearSelection()`, `deleteSelected()` (one `deleteHabits` call, guarded against double tap, clears selection after the write), `onMove(visibleInNewOrder)`, `moveBy(id, delta)` (TalkBack: `moved(i, i + delta)` on the visible ids, no-op at the edges).
- Deselecting the last card ends selection mode (question 2).
- `onToggle` ignored while selecting. `onMove` / `moveBy` ignored while selecting.
- Order override: `onMove` sets `pendingOrder` (visible ids) combined into `state`, so the list does not snap back for a frame between drop and Room's emission; cleared when the emitted order equals it or the write fails.
- Rows are not recomputed during a drag (the drag order is screen state, same `TodayRow` instances). After the drop, one `updateHabits` = one emission = one `toRow` pass for all rows, same cost as a done tap today.

### Screen (`TodayScreen.kt`)
New params: `onLongPress`, `onSelectToggle`, `onClearSelection`, `onDeleteSelected`, `onMove`, `onMoveBy`. `AppNavHost` wires them to the VM.

Header:
- Not selecting: as now.
- Selecting: close `IconButton` (ic_close, "Close selection"), title `pluralStringResource(today_selected_count, n)` ("2 selected", headlineSmall, heading), bin `IconButton` (ic_delete, "Delete selected"). Icons tinted `onSurfaceVariant` as the "+". The "+" is not shown (replaced by the bin), so it cannot be tapped. Header swap is instant (no animation).
- `BackHandler(enabled = selecting) { onClearSelection() }` (activity-compose, already a dependency).

Delete confirm:
- `AlertDialog` like Edit's: title plurals `delete_many_title` "Delete %d habits?" (one: "Delete 1 habit?"), text plurals `delete_many_text` "Their history is deleted too. This can't be undone" (one: "Its history ..."), confirm `delete_confirm` in `colorScheme.error`, dismiss `delete_cancel`. `rememberSaveable` flag. After confirm: `onDeleteSelected()`; the VM clears selection.

Card in selection mode:
- Tap = `onSelectToggle(id)`; `clickable(onClickLabel = "Select" / "Deselect")`; `semantics { selected = isSelected }`.
- Selected: background `surfaceVariant` (raised #232325 / #f4f4f5) + 1dp `outlineVariant` hairline, r12; the 24dp habit icon slot shows `ic_check` in the accent `colorScheme.primary` (question 7; ui.md: accent is for selection). Unselected cards look as now. Colour change uses `animateColorAsState` 150ms, the one easing.
- `DoneToggle` disabled (`toggleable(enabled = false)`), drawn at alpha 0.38.
- Heatmap, ring and badge unchanged.

Gesture (one `pointerInput` per card, keyed on `selecting` and the id):
- `detectDragGesturesAfterLongPress(onDragStart, onDrag, onDragEnd, onDragCancel)`.
  - onDragStart (long-press timeout reached): haptic `LongPress` (`LocalHapticFeedback`, platform, question 10); if selecting -> `onLongPress(id)` and the rest of the gesture is ignored; else mark the card lifted.
  - onDrag: add `dragAmount.y` to `dragOffset` (a `mutableFloatStateOf`), swap with a neighbour when the lifted card's centre passes the neighbour's centre (from `listState.layoutInfo.visibleItemsInfo`, cards only, header/empty items skipped), update a screen-local `dragOrder` with `moved(from, to)` and correct `dragOffset` by the neighbour's height + 8dp gap.
  - onDragEnd: if total movement < touch slop and no swap -> `onLongPress(id)` (select). Else -> `onMove(dragOrder ids)`.
  - onDragCancel: reset, no write.
- Clickable tap must not fire after a long-press release: the drag detector consumes the up; pinned by `longPressRelease_selects_doesNotOpenHistory`. If Compose still fires the tap, fallback is `combinedClickable(onLongClick = select)` for the select path and drag after long-press only once movement starts; coder reports which one was needed.
- Lifted card: `zIndex(1f)`, `graphicsLayer { translationY = dragOffset }` (offset read in the layer block, so a drag frame does not recompose the list), raised surface + hairline as selected, no shadow, no scale (question 8).
- Other cards: `Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null, placementSpec = tween(180, easing = ToggleEasing))`; the lifted card gets `placementSpec = null` so it does not fight the finger.
- Auto-scroll: while lifted, a `LaunchedEffect` loop checks the lifted card's bounds vs the viewport; within 48dp of top/bottom it calls `listState.scrollBy(+-speed)` per frame (speed grows with closeness, max ~20dp/frame) and adds the same amount to `dragOffset`. Pure Compose, no library.
- A new list emission during a drag (another write, midnight) cancels the drag without saving.
- Not while selecting: the drag path is off (keyed on `selecting`).

TalkBack (question 9):
- Card `semantics { customActions = ... }`: not selecting -> "Move up" (not on first), "Move down" (not on last) -> `onMoveBy(id, -1 / +1)`, "Select" -> `onLongPress(id)`. Selecting -> none (tap already toggles, with the Select/Deselect label).

Strings (new): `today_selected_count` (plurals), `selection_close` "Close selection", `selection_delete` "Delete selected", `delete_many_title` (plurals), `delete_many_text` (plurals), `action_select` "Select", `action_deselect` "Deselect", `action_move_up` "Move up", `action_move_down` "Move down".

Drawables (new): `ic_close.xml`, `ic_delete.xml` hand-converted from official Material Symbols Outlined 24px (weight 400, 960 viewport), as in M2/M3.

### Contrast
- Accent tick on raised surface: add `selectionTick_accent_atLeast3to1_onRaised` (dark #FF7A00 / light #C2410C on #232325 / #f4f4f5). Expected green on arrival; if red stop and report.

### CLAUDE.md edit (after owner OK only)
- Data line becomes `habits(id, name, icon, color, freq_type, freq_days, target_count, reminder_time, archived, sort_order, created_at, updated_at, synced)` plus a line "- sort_order: Today list order, new habit = max + 1".

### Proposed ui.md lines (under "Layout and details", only after owner OK in their own words)
- "Owner approved (M3.2 selection): long-press a Today card to select it. A selected card = raised surface (#232325 / #f4f4f5) + 1dp hairline, its habit icon swapped for a tick in the accent; done buttons inactive at 38% alpha. The title row becomes close, \"N selected\", bin (icons muted). Delete asks \"Delete N habits?\" and says their history goes too. Nowhere else"
- "Owner approved (M3.2 reorder): long-press and drag a Today card to move it. The lifted card = raised surface + 1dp hairline above the others, no shadow and no scale, moved by graphicsLayer translationY; other cards slide to their new place in 180ms with the one easing. Nowhere else"

## Files

### Create
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\data\Migrations.kt`
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\logic\Reorder.kt`
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\res\drawable\ic_close.xml`
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\res\drawable\ic_delete.xml`
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\schemas\com.rishi.habits.data.HabitDatabase\2.json` (generated by KSP)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\logic\ReorderTest.kt`
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\androidTest\java\com\rishi\habits\data\HabitMigrationTest.kt`
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\androidTest\java\com\rishi\habits\ui\today\TodaySelectReorderDoneWhenTest.kt`

### Change
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\provider\HabitContract.kt`: `SORT_ORDER`
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\data\HabitEntity.kt`: `sortOrder`
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\data\HabitDatabase.kt`: version 2, migration
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\data\HabitDao.kt`: order, 4 new methods
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\data\HabitRepository.kt`: addHabit order, deleteHabits, saveOrder
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\ui\today\TodayViewModel.kt`: selection, delete, move, override
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\ui\today\TodayScreen.kt`: header, dialog, card selection, drag, custom actions, previews (one selecting pair)
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\java\com\rishi\habits\ui\AppNavHost.kt`: wire new callbacks
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\main\res\values\strings.xml`: strings above
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\data\FakeHabitDao.kt`: new methods, order
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\ui\today\TodayViewModelTest.kt`: + selection/move tests
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\ui\edit\HabitFormTest.kt`: + applyTo keeps sortOrder
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\test\java\com\rishi\habits\ui\theme\HabitPaletteContrastTest.kt`: +1
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\androidTest\java\com\rishi\habits\data\HabitDaoTest.kt`: +3
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\androidTest\java\com\rishi\habits\data\HabitRepositoryTest.kt`: +5
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\app\src\androidTest\java\com\rishi\habits\ui\today\TodayScreenTest.kt`: + selection/drag tests, new params in the call helper
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\CLAUDE.md`: data line, ONLY after owner OK
- `C:\Users\rishi\AndroidStudioProjects\GrimTrack\.claude\rules\ui.md`: 2 lines, ONLY after owner OK
- Not changed: build files, `libs.versions.toml`, History, Edit screen, logs table, `StreakCalculator`, `Heatmap`, `Completion`

## Tests to write first

### ReorderTest (JVM, new)
- `moved_down_shiftsOthersUp`: [a,b,c,d] 0->2 = [b,c,a,d].
- `moved_up_shiftsOthersDown`: 3->1 = [a,d,b,c].
- `moved_sameIndex_unchanged`.
- `moved_toEnds`: 0->3 and 3->0.
- `moved_outOfRange_throws`.
- `mergeOrder_allVisible_isNewOrder`.
- `mergeOrder_hiddenKeepTheirSlots`: all [1,2,3,4,5], visible [1,3,5] reordered [5,1,3] -> [5,2,1,4,3].
- `mergeOrder_archivedNeverMoves`: archived id in all, not visible -> same index after merge.
- `mergeOrder_unknownVisibleIdDropped`.
- `renumber_returnsOnlyChanged`: current {1:0,2:1,3:2}, order [1,3,2] -> {3:1,2:2}.
- `renumber_closesGapsAndTies`: after deletes {1:0,4:5,7:5} order [1,4,7] -> {4:1,7:2}.
- `renumber_sameOrder_empty`.

### TodayViewModelTest (JVM, + FakeHabitDao)
- `longPress_entersSelection_withThatCard`.
- `selecting_tapTogglesCard`; `deselectLast_endsSelection`.
- `clearSelection_endsSelection` (Back and close use it).
- `onToggle_ignoredWhileSelecting`: no log written.
- `deleteSelected_oneBatchedCall_logsGone_selectionEnds`: `deleteHabitsCalls == 1`, both habits and their logs gone.
- `deleteSelected_doubleTap_oneCall` (gate like insertHabitGate).
- `selection_prunedWhenRowLeavesList`.
- `onMove_persistsSortOrder_updatedAtAndSyncedSet`: clock value in `updatedAt`, `synced == false`, rows emitted in the new order.
- `onMove_hiddenHabitKeepsSlot`: weekday habit not due today keeps its sortOrder rank.
- `onMove_noFlickerBackToOldOrder`: with a gate on `updateHabits`, state already shows the new order before the write finishes.
- `onMove_ignoredWhileSelecting`; `moveBy_up_down_edgesNoOp`.
- `addHabit_goesToBottom`: new habit after a reorder is last.

### HabitFormTest (JVM)
- `applyTo_keepsSortOrder`.

### HabitPaletteContrastTest (JVM)
- `selectionTick_accent_atLeast3to1_onRaised`.

### HabitDaoTest (phone, real Room in-memory)
- `observeActiveHabits_ordersBySortOrderThenId`.
- `deleteHabits_removesAllGivenAndCascadesLogs_keepsOthers`.
- `nextSortOrder_emptyIsZero_elseMaxPlusOne`.

### HabitRepositoryTest (phone)
- `addHabit_sortOrderMaxPlusOne`.
- `deleteHabits_logsGone`.
- `saveOrder_setsOrderUpdatedAtSynced_onlyChangedRows`.
- `saveOrder_archivedKeepsSlot`.
- `updateHabit_keepsSortOrder`.

### HabitMigrationTest (phone, no new library)
Room's `MigrationTestHelper` lives in `androidx.room:room-testing`, which is not a dependency (question 6). Hand-written instead:
1. Delete then create a file DB `migration-test.db` with the framework `SQLiteDatabase.openOrCreateDatabase`, run the v1 `createSql` strings copied from `1.json` (both tables, both indexes, `room_master_table` with the v1 identity hash `4df9185e51e6a6606a975a710ee7677c`), `PRAGMA user_version = 1`.
2. Insert 4 habits: created_at 300, 100, 200, 100 (tie, higher id), one archived; logs for two of them. Close.
3. Open with `Room.databaseBuilder(context, HabitDatabase::class.java, "migration-test.db").addMigrations(MIGRATION_1_2).build()` and query. Room validates the migrated schema against v2 on open and throws if columns/defaults differ, so this also proves the schema matches.
- `migrate1To2_keepsHabitsAndLogs`: same rows, names, archived flag, log count.
- `migrate1To2_backfillsByCreatedAtThenId`: sort_order 0..3 in (created_at, id) order, archived included.
- `migrate1To2_emptyDb_opens`.
- `afterMigration_newHabitAtBottom`: `addHabit` -> sort_order 4.
- Uses the file name only in the test; deletes the file in @After.

### TodayScreenTest (phone, `performTouchInput`)
- `longPressRelease_selects_doesNotOpenHistory`: `onNodeWithText("Walk").performTouchInput { longClick() }` -> `onLongPress(id)` once, `onOpenHabit` never.
- `selecting_header_showsCountBinClose_noAdd`: state selected {1,2} -> "2 selected", nodes "Delete selected" and "Close selection", no "Add habit".
- `selecting_tapCallsSelectToggle_notOpen`.
- `selecting_doneToggleDisabled`: `assertIsNotEnabled`, `onToggle` never.
- `selecting_selectedCardHasSelectedSemanticsAndTick`.
- `selecting_back_callsClear`: `Espresso.pressBack()` -> `onClearSelection` once.
- `bin_showsConfirm_countAndHistoryText_confirmCallsDelete`; `confirmCancel_noDelete`.
- `drag_down_callsOnMoveWithNewOrder`: `performTouchInput { down(center); advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100); repeat(20) { moveBy(Offset(0f, step)) }; up() }` with step so the total = 1.5 card heights -> `onMove([b, a, c])`. If the long-press timeout does not trigger from event time alone, coder adds `mainClock.advanceTimeBy` before the first move and records it.
- `drag_whileSelecting_noMove`.
- `drag_heatmapRingBadgeStillShown`: during the drag (before `up`), the lifted card's `heatmap`, `completion_ring`, `streak_badge` nodes are displayed and the lifted card's top has moved down by the drag amount (+-2dp).
- `customActions_moveUpDownSelect`: `performSemanticsAction` with the `CustomActions` labels -> `onMoveBy(id, -1/+1)`, `onLongPress(id)`; first card has no "Move up", last no "Move down".

### TodaySelectReorderDoneWhenTest (phone, real Room, the "Done when")
- `dragThenRecreate_orderKept`: 3 habits A, B, C (created in that order); drag C above A by touch; new `TodayViewModel` on the same DB -> order C, A, B; `sort_order` rows 0, 1, 2; `synced` false.
- `selectTwoDelete_habitsAndLogsGone_selectionEnds`: A and B have logs; long-press A, tap B, bin, confirm -> only C shown, header back to the date, DAO: A/B and their logs gone.

## Steps (each ends with a check)
1. Owner commits M3.1 (question 1), answers the questions, OKs the ui.md lines and the CLAUDE.md data line in their own words; lines added. Check: answers in docs/progress.md; lines present.
2. Logic: ReorderTest red, then `Reorder.kt`. Check: ReorderTest green.
3. Schema: Contract `SORT_ORDER`, entity field, `Migrations.kt`, DB version 2. HabitMigrationTest written first (red: unresolved `MIGRATION_1_2`). Check: `assembleDebug` green and `2.json` generated; HabitMigrationTest green on CPH2691.
4. DAO + fake: HabitDaoTest +3 red, then DAO methods and order; FakeHabitDao mirrors. Check: HabitDaoTest green on CPH2691; `./gradlew.bat test` green.
5. Repository: HabitRepositoryTest +5 and HabitFormTest +1 red, then `addHabit`, `deleteHabits`, `saveOrder`. Check: HabitRepositoryTest green on CPH2691; JVM green.
6. Contrast: add the test. Check: green on arrival (record); if red stop, no colour change without owner.
7. ViewModel: TodayViewModelTest new tests red, then selection, delete, move, override. Check: `./gradlew.bat test` green.
8. Screen (read ui.md first): strings, drawables, TodayScreenTest new tests red, then header, dialog, card selection, gesture, animateItem, auto-scroll, custom actions, previews; AppNavHost wiring. Check: `assembleDebug` green; TodayScreenTest green on CPH2691.
9. Done when: TodaySelectReorderDoneWhenTest red then green. Check: green on CPH2691.
10. Full run: `./gradlew.bat test --rerun-tasks`, `./gradlew.bat connectedDebugAndroidTest` on CPH2691, then `installDebug`. Test-runner writes docs/test-report.md.
11. Upgrade check on the phone (owner): install the M3.1 build (commit from step 1), add 3 habits with ticks, then `installDebug` the M3.2 build over it (no uninstall) -> habits and ticks kept, order = creation order.
12. Manual on phone (owner): (a) long-press + release selects with a buzz; tap toggles; "N selected"; Back and close exit; (b) bin -> dialog text -> delete -> gone, History of a deleted habit not reachable; (c) drag up and down, cards slide, auto-scroll on a list longer than the screen; (d) swipe from recents, reopen -> order kept; (e) a weekday habit hidden today keeps its place tomorrow; (f) new habit lands at the bottom; (g) TalkBack: Actions menu has Move up, Move down, Select; (h) heatmap, ring, badge look right while lifted, no stutter; (i) dark and light. Result in docs/progress.md.
13. Reviewer (Opus) against ui.md, then commit "M3.2: select, delete many, reorder".

## Open questions for the owner (defaults in brackets)
1. Commit M3.1 before starting, so the v1 -> v2 migration has a clean base and the upgrade check (step 11) has a v1 build? [Yes.]
2. Deselecting the last selected card ends selection mode? [Yes, "0 selected" is never shown.]
3. Long-press while already selecting: toggles that card (no drag)? [Yes.]
4. Today shows only today's habits, so a drag reorders among those; hidden (not due today) and archived habits keep their slots. OK? [Yes; a full-list reorder screen is Later.]
5. Migration backfill: leave `updated_at`/`synced` as they are (no user edit; all rows are still synced = 0 since there is no sync)? [Yes. Alternative: set synced = 0 and updated_at = now in the migration.]
6. Migration test: hand-written (v1 SQL from 1.json + Room open validates v2), or add `androidx.room:room-testing` at the existing Room version (new artifact, no version change) for `MigrationTestHelper`? [Hand-written, no new library.]
7. Selected tick colour: accent (ui.md lists selection as an accent use) or habit colour? [Accent, replacing the habit icon while selected.]
8. Lifted card: raised surface + hairline, no shadow, no scale? [Yes; ui.md bans coloured shadows and decoration, and the 0.97 press scale would read as pushed, not lifted.]
9. TalkBack custom actions "Move up", "Move down", "Select" in scope now? [Yes, drag is not usable with TalkBack.]
10. Haptic buzz on long-press (platform `LocalHapticFeedback`, no library)? [Yes.]
11. Drop the redundant `habit_id` index in this same migration (listed under Later)? [No, keep M3.2 to sort_order only.]
12. The two ui.md lines and the CLAUDE.md data line above? [Yes, added only after the owner OKs the wording directly.]

## Later (not in M3.2)
- ContentProvider (M5): list habits `ORDER BY sort_order, id` using `HabitContract.Habits.SORT_ORDER`; add the column to its projection
- Full-list reorder screen (habits not due today)
- Select all
- Undo after delete (snackbar)
- `saveOrder` read + write in one Room transaction (DAO `@Transaction` or `withTransaction`) if adds during a drop ever race
- Drop redundant habit_id index (needs its own migration)
- Delete many from History or Edit
