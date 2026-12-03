# Plan: M5 Reminders

## Goal
Done when (docs/prd.md M5): a reminder arrives within 10 min of its time, including after a reboot.

## Owner request (via lead agent)
- The app reminds the user to complete their habits. Default 8 pm, any time chosen in Settings (new setting).
- Time selector = horizontal ruler-style number picker (reference: Screenshot 2026-12-02 231243.png), adapted to ui.md: accent for the centre number, muted for others, hairline ticks, no shadow, no glow, no lens.
- Bring back what M4 dropped: "Reminders not arriving?" row (app details / battery, with a tip where to tap) and the notification permission row.

## Scope conflicts to clear first (Open questions 1, 7, 8)
- docs/prd.md line 18 says "One reminder per habit". The owner request is one time for all habits. If Q1 = one daily reminder, line 18 changes to "One daily reminder" (owner OK) and `habits.reminder_time` stays unused (always null, HabitForm.kt). No schema change either way in this plan.
- ui.md needs owner-approved lines for the picker and the new rows (Q7).
- AndroidManifest gets 2 permissions and 2 receivers (Q8).
- New package `reminder/` for Android pieces (receivers, scheduler, notifier). CLAUDE.md "Code layout" lists ui/, data/, logic/, provider/ only. Assumption: a 5th package is fine; pure time math still goes in logic/.

## Starting point (what exists)
- `data/AppSettings.kt` (theme, weekStart, rolloverHour, haptics), `SettingsRepository` (StateFlow + update), `DataStoreSettingsRepository` (SettingsKeys object, first value read with runBlocking, bad values fall back, corruption handler). Test fake `FakeSettingsRepository`.
- `AppContainer` (database, repository, settings, IO scope). `GrimTrackApp.onCreate` builds it, so receivers can reach it (Application.onCreate runs before any receiver).
- `logic/DayRollover.habitDay(now, zone, rolloverHour)` = habit day, wall-clock arithmetic.
- `HabitRepository.observeToday(day)` = active habits due that day or done that day, with done flag.
- `SettingsScreen`: DropdownRow (56dp), SwitchRow (accent when on), Group (hairline + header), FadeMenu. `SettingsScreenTest` (androidTest) exists.
- Manifest: no permissions, no receivers. targetSdk 37, minSdk 26. Phone: CPH2691, ColorOS 17 / Android 17.
- No new library needed: AlarmManager, NotificationManagerCompat (core-ktx), RequestPermission contract (activity-compose), LazyRow + snap fling (compose foundation) are all already on the classpath.

## Design

### Settings model
- `AppSettings` + `reminderOn: Boolean = true`, `reminderMinutes: Int = 1200` (minutes after midnight, 20:00).
- `SettingsKeys` + `REMINDER_ON = "reminder_on"`, `REMINDER_MINUTES = "reminder_minutes"` (Q6). Stored minutes outside 0..1435 fall back to 1200; in-range values snap down to a 5-min step (Q4).
- `SettingsViewModel.setReminderOn(Boolean)`, `setReminderMinutes(Int)` (clamped + snapped).

### Time math (logic/ReminderTime.kt, plain Kotlin)
- `nextReminder(now: Instant, zone: ZoneId, minutes: Int): Instant` = today at that wall-clock time in `zone` if strictly after `now`, else tomorrow. Built with `ZonedDateTime.of(date, LocalTime, zone)`: DST gap shifts forward, overlap takes the earlier offset.
- `snapMinutes(minutes: Int): Int` (0..1435, 5-min steps).
- Reminder uses wall-clock time, not the habit day. Which habits count is decided at fire time with `habitDay(now, zone, rolloverHour)`: a 00:30 reminder with "Day ends at 1 am" checks yesterday's habit day (the day not yet ended). Correct by design, tested.

### Which habits to remind about
- `HabitRepository.pendingToday(day): List<HabitEntity>` = `observeToday(day).first()` filtered to not done (due today, active, not done). Empty list = no notification (Q2).

### Scheduling (reminder/ReminderScheduler.kt)
- One alarm for the app. `AlarmManager.setWindow(RTC_WAKEUP, nextReminder(...), 10 min, pendingIntent)`. Window = [T, T+10 min], matching Done-when. API 31+ treats windows < 10 min as 10 min anyway.
- No SCHEDULE_EXACT_ALARM / USE_EXACT_ALARM: setWindow is inexact and needs neither (PRD risk "Exact alarms denied on Android 14+").
- PendingIntent: explicit broadcast to ReminderReceiver, one request code, `FLAG_UPDATE_CURRENT or FLAG_IMMUTABLE`. Scheduling again replaces the old alarm (idempotent). Off = `cancel(pendingIntent)`.
- One-shot alarm chain, not setRepeating (repeating is inexact and drifts, and needs a recompute after DST anyway).
- `now` and `zone` are parameters (fake clock in tests).

### Who schedules (one source of truth)
- `AppContainer` launches one collector: `settings.map { it.reminderOn to it.reminderMinutes }.distinctUntilChanged()` -> schedule or cancel. Covers: app start (safety net, also after ColorOS force-stop), every Settings change, any future writer.
- `ReminderReceiver` (alarm fired): first schedules tomorrow (so a failure later does not break the chain), then `goAsync()` + container scope: reads settings, `habitDay(Instant.now(), zone, rolloverHour)`, `pendingToday(day)`, posts or skips, `finish()`. Also skips if `reminderOn` is false (race with switch-off).
- `RescheduleReceiver`: BOOT_COMPLETED, MY_PACKAGE_REPLACED, TIME_SET, TIMEZONE_CHANGED -> schedule from current settings. Ignores any other action. All four are protected broadcasts and on the implicit-broadcast exception list.
- No LOCKED_BOOT_COMPLETED: Room and DataStore live in credential storage; the alarm is set after the first unlock.

### Notification (reminder/ReminderNotifier.kt)
- Channel id `reminders`, name "Reminders", IMPORTANCE_DEFAULT, created in `GrimTrackApp.onCreate` (cheap, idempotent).
- Small icon: existing `ic_check` (the tick, monochrome vector). No large icon, no colour except system default.
- Text (Q3): title = plural "%d habits left today" / "1 habit left today"; text = names joined by ", " (system truncates). Category REMINDER, autoCancel, one fixed notification id (a new day replaces the old one).
- Tap (Q9): `PendingIntent.getActivity(MainActivity, NEW_TASK | CLEAR_TASK, IMMUTABLE)` -> app opens on Today (start destination), onResume refreshes the date. No action buttons.
- Before posting: `NotificationManagerCompat.areNotificationsEnabled()` and the channel's importance != NONE. If blocked: skip silently, alarm chain continues.

### Permission (Android 13+)
- `POST_NOTIFICATIONS` runtime permission. Asked once at app start when reminders are on and permission is not granted (key `notif_asked`, Q6), via `rememberLauncherForActivityResult(RequestPermission())` in MainActivity. Android itself stops showing the dialog after 2 denials.
- Below API 33: no runtime ask; only the app/channel switch matters.

### Settings screen (new "Reminders" group, after "Day ends at", before "Feedback")
- Header "Reminders" (existing Group look).
- SwitchRow "Daily reminder" (accent when on).
- When on: a line with the chosen time in the system format ("20:00" or "8:00 pm", `DateFormat.is24HourFormat`), then two ruler strips: hours 00-23, minutes 00-55 in 5s (Q4, Q5). Hidden when off (no animation of size; simple if/else).
- Row "Notifications", value "On"/"Off" on the right. Tap: if API 33+, not granted and the system can still ask -> request; else open `Settings.ACTION_APP_NOTIFICATION_SETTINGS` + `EXTRA_APP_PACKAGE`. Status re-read on every resume (user comes back from system settings).
- Row "Reminders not arriving?" 72dp, second line tip (draft): "App info > Battery: allow background activity and auto launch". Tap: `ACTION_APPLICATION_DETAILS_SETTINGS` for this package. No ColorOS-private component names (change between versions, can crash). Owner confirms the exact ColorOS 17 path on the phone and the tip wording is adjusted.
- SettingsScreen gets params: `notificationsOn: Boolean`, `onReminderOn`, `onReminderMinutes`, `onNotifications`, `onBatteryHelp`. Intents are built in AppNavHost (screen stays testable with callbacks).

### Ruler picker (ui/components/RulerPicker.kt)
- `RulerPicker(values: List<Int>, selected: Int, label: (Int) -> String, onSelect: (Int) -> Unit, contentDescription: String)`.
- LazyRow with fixed item width (56dp), content padding so the first and last items can reach the centre, `rememberSnapFlingBehavior(state, SnapPosition.Center)`; snap animation = tween with the ui.md easing (no spring bounce).
- Centre item: 24sp, weight 500, tnum, accent (primary). Others: 16sp, weight 400, tnum, muted (outline). Ticks: one major tick under each number in muted, 4 minor ticks between numbers as 1dp hairlines (outlineVariant; if too faint on the phone, muted at lower height, owner decides at manual check). One 1dp centre marker line. No shadow, glow, lens, gradient or edge fade. Strip height 72dp, on background, no card.
- Value is committed when scrolling stops (`isScrollInProgress` false) -> onSelect(centre value). External `selected` changes scroll without animation.
- Accessibility: strip is one node with `contentDescription` ("Hour"/"Minute"), `stateDescription` = value, `progressBarRangeInfo`, `setProgress`, plus scroll actions, so TalkBack can swipe up/down to adjust. Number texts cleared from semantics.
- Taps on a non-centre number scroll it to the centre (small extra; drop if it complicates).

### Testing a time-based alarm without waiting
- Unit: fake `now`/`zone` into `nextReminder` (DST, zone change, midnight, year end).
- Phone, see the alarm: `adb shell dumpsys alarm` and look for `com.rishi.habits` (PowerShell: `adb shell dumpsys alarm | Select-String com.rishi.habits -Context 0,8`): shows the trigger time and window 600000 ms.
- Phone, fire soon: set the reminder to the next 5-min mark in Settings; or turn off automatic time and set the phone clock to 19:57 (TIME_SET -> reschedule) and wait 3-13 min. Turn automatic time back on after.
- Doze: screen off, `adb shell dumpsys deviceidle force-idle`, wait past the time, then `adb shell dumpsys deviceidle unforce`. Records whether ColorOS/Doze defers setWindow (see Risks).
- Reboot: set time ~5 min ahead, `adb reboot`, unlock, do not open the app, wait.
- Phone tests run without uninstall (M3.3 method: installDebug installDebugAndroidTest + `adb shell am instrument`).

## Files
Create (app/src/main/java/com/rishi/habits/):
- logic/ReminderTime.kt
- reminder/ReminderScheduler.kt, reminder/ReminderReceiver.kt, reminder/RescheduleReceiver.kt, reminder/ReminderNotifier.kt
- ui/components/RulerPicker.kt
Change:
- data/AppSettings.kt, data/DataStoreSettingsRepository.kt (keys, read, write), data/HabitRepository.kt (pendingToday)
- ui/settings/SettingsViewModel.kt, ui/settings/SettingsScreen.kt (Reminders group, preview), ui/AppNavHost.kt (wiring, intents, resume status)
- AppContainer.kt (scheduler + collector), GrimTrackApp.kt (channel), MainActivity.kt (one-time permission ask)
- app/src/main/AndroidManifest.xml (Q8 lines)
- app/src/main/res/values/strings.xml (+ plurals)
- .claude/rules/ui.md (owner-approved line only), docs/prd.md line 18 (only if Q1 = daily)
Tests (mirror):
- src/test: logic/ReminderTimeTest.kt (new), data/ReminderPendingTest.kt (new, FakeHabitDao), data/DataStoreSettingsRepositoryTest.kt (+), ui/settings/SettingsViewModelTest.kt (+), ui/theme/HabitPaletteContrastTest.kt (+)
- src/androidTest: reminder/ReminderSchedulerTest.kt (new), reminder/ReminderNotifierTest.kt (new), ui/components/RulerPickerTest.kt (new), ui/settings/SettingsScreenTest.kt (+)

## Steps (each with its check)
1. Owner answers Q1-Q10; ui.md line and manifest lines approved; prd.md line 18 if Q1 = daily. Check: answers in docs/progress.md M5 step 1; ui.md diff = approved line only.
2. ReminderTimeTest red, then logic/ReminderTime.kt. Check: ReminderTimeTest green.
3. ReminderPendingTest red, then HabitRepository.pendingToday. Check: green.
4. DataStoreSettingsRepositoryTest + SettingsViewModelTest reminder tests red, then AppSettings, SettingsKeys, toSettings/update, ViewModel setters. Check: `./gradlew.bat test` green, old tests unchanged.
5. HabitPaletteContrastTest ruler test (likely green on arrival). Check: green.
6. ReminderSchedulerTest red, then reminder/ReminderScheduler.kt. Check: test green on CPH2691 (no uninstall).
7. ReminderNotifierTest red, then ReminderNotifier (channel, text, blocked check, tap intent), strings + plurals. Check: test green on phone.
8. ReminderReceiver + RescheduleReceiver + manifest lines. Check: assembleDebug green; `adb shell dumpsys package com.rishi.habits` lists both receivers and the BOOT_COMPLETED filter.
9. AppContainer collector + GrimTrackApp channel + MainActivity permission ask. Check: installDebug, open app once, `dumpsys alarm` shows one alarm at the next 20:00 with a 600000 ms window; turn the switch off in Settings -> alarm gone; on -> back.
10. RulerPickerTest + SettingsScreenTest red, then RulerPicker, SettingsScreen group, AppNavHost wiring (intents, resume status). Check: both green on phone; preview compiles.
11. Full run. Check: `./gradlew.bat test --rerun-tasks` green; `./gradlew.bat assembleDebug assembleRelease` green; phone suite green without uninstall.
12. Manual Done-when (owner, phone): (a) time = next 5-min mark, lock phone: arrives within 10 min; (b) reboot, do not open app: arrives within 10 min; (c) all habits done: no notification; no habits: none; (d) deny permission: Settings shows "Off", row opens system page; (e) tap opens Today; (f) Doze force-idle result recorded; (g) clock set manually / timezone change: alarm moves (dumpsys); (h) both help rows open the right system pages on ColorOS, tip path matches.
13. Review + commit (owner).

## Tests to write first
- ReminderTimeTest (JVM)
  - beforeTime_firesToday: 19:00 + 1200 -> today 20:00.
  - exactlyAtTime_firesTomorrow: 20:00:00 -> tomorrow (no double fire right after a fire).
  - afterTime_firesTomorrow; acrossYearEnd: 31 Dec 21:00 -> 1 Jan 20:00.
  - dstGap_shiftsForward: Europe/London 29 Mar 2026, minutes 90 (01:30 does not exist) -> 02:30 BST.
  - dstOverlap_earlierOffset: Europe/London 25 Oct 2026 01:30 -> first occurrence.
  - dstDay_eightPm_isWallClock: on both DST days 20:00 local stays 20:00 local.
  - zoneChange_sameInstant_newWallClock: same `now`, Asia/Kolkata vs Europe/London give each zone's 20:00.
  - snapMinutes_roundsDownTo5_andClamps: 1203 -> 1200, -5 -> 0, 1500 -> 1435.
- ReminderPendingTest (JVM, FakeHabitDao)
  - noHabits_empty; allDone_empty; oneOfThreeDone_returnsOtherTwoInOrder.
  - weekdayHabitNotDueToday_excluded; archived_excluded.
  - rollover1_at0030_checksYesterday: habitDay(00:30, rollover 1) = yesterday; a habit done yesterday is not pending.
- DataStoreSettingsRepositoryTest (+): defaults_reminderOn_1200; reminder_roundTrip; reminderMinutesOutOfRange_fallsBackTo1200; reminderMinutesOffStep_snapsDown.
- SettingsViewModelTest (+): setReminderOn_updatesRepository; setReminderMinutes_clampedAndSnapped.
- HabitPaletteContrastTest (+): rulerCentre_accent_atLeast4_5to1_onBackground (dark + light); rulerOthers_muted_atLeast4_5to1_onBackground.
- ReminderSchedulerTest (phone): schedule_registersAlarm (PendingIntent FLAG_NO_CREATE not null); cancel_removesIt; scheduleTwice_onePendingIntent.
- ReminderNotifierTest (phone; permission granted via UiAutomation.grantRuntimePermission, no new test library): post_showsTitleAndNames (activeNotifications); emptyList_postsNothing; tapIntent_targetsMainActivity.
- RulerPickerTest (phone): showsSelectedInCentre; swipeLeft_selectsLaterValue (onSelect called once after settle); setProgress_semantics_selectsValue; externalSelectedChange_scrolls.
- SettingsScreenTest (+): reminderSwitch_toggles; switchOff_hidesPickers; timeLabel_follows24hFlag; notificationsRow_off_showsOff_andCallsCallback; batteryRow_showsTip_andCallsCallback.

## Risks
- Doze: setWindow alarms are deferred in deep Doze until a maintenance window (can be over an hour). A phone lying still with the screen off at 20:00 may miss the 10-min goal. Step 12f measures it. Fallback (owner choice, Q10): `setAndAllowWhileIdle` (no exact permission, fires in Doze, but its delivery window is set by the OS).
- ColorOS: swiping the app away or "smart power saving" can force-stop it, which clears alarms and blocks BOOT_COMPLETED until next launch. Mitigation: the tip row, reschedule on every app start. Cannot be fixed in code.
- ColorOS 17 menu path for background activity / auto launch is not documented; tip text must be checked on the phone.
- Permission: user denies twice -> the system dialog never shows again; the row then opens system settings. Notifications blocked per channel are also detected.
- Time changes: TIME_SET and TIMEZONE_CHANGED reschedule; DST needs nothing at fire time because each fire computes the next one in the current zone.
- Receiver work must finish in ~10 s (goAsync): one Room query, fine.
- Settings tests and androidTests that construct `SettingsScreen` need the new params (defaults keep old tests compiling).
- Running androidTests uninstalls the app (wipes data and alarms): use the no-uninstall method.

## Open questions for the owner (recommended default first)
1. One daily reminder for all habits (default; reminder_time column stays unused, prd.md line 18 -> "One daily reminder") or per-habit reminder_time (needs Edit screen field, N alarms, more tests)?
2. Skip the notification when every habit due today is done, and when there are no habits / none due today (default yes to both)?
3. Notification text (default): title "2 habits left today" (plural "1 habit left today"), text "Read 20 pages, Walk 30 min". No exclamation marks.
4. Picker: two strips, hours 00-23 and minutes in 5-min steps (default; 24 and 12 items), or one strip of 288 times in 5-min steps (long swipes from 08:00 to 20:00)? Allow 1-min steps (60 items)?
5. 12h vs 24h (default): strips show 24h numbers; the time label above follows the phone's 12/24h setting. Alternative: hour strip shows "8 pm" style labels in 12h mode.
6. DataStore keys (default): `reminder_on` (Boolean, true), `reminder_minutes` (Int, 1200), `notif_asked` (Boolean, false). Reminders on/off switch in Settings (default yes, on).
7. ui.md line (draft, owner OK needed), added after the M4 settings line:
   "Owner approved (M5 reminders): Settings has a Reminders group: a Daily reminder switch; when on, the time in the phone's format and two horizontal ruler strips (hours 00-23, minutes in 5s) on the background: numbers in a row over tick marks (major tick under each number in muted, minor ticks as 1dp hairlines), the centre number 24sp weight 500 tnum in the accent, others 16sp tnum muted, one 1dp centre line, swipe to move, snaps to the centre with the one easing, no shadow, glow, lens, gradient or edge fade. Then a Notifications row (On/Off on the right) and a two-line Reminders not arriving? row with a muted tip on where to tap. Nowhere else"
8. Manifest lines (default):
   - `<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />`
   - `<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />`
   - `<receiver android:name=".reminder.ReminderReceiver" android:exported="false" />`
   - `<receiver android:name=".reminder.RescheduleReceiver" android:exported="true">` with one intent-filter: `android.intent.action.BOOT_COMPLETED`, `android.intent.action.MY_PACKAGE_REPLACED`, `android.intent.action.TIME_SET`, `android.intent.action.TIMEZONE_CHANGED` (all protected broadcasts, other apps cannot send them). No exact-alarm permission.
9. Notification: tap opens Today, no action buttons (default). A "Mark all done" action is Later.
10. If the Doze test (step 12f) shows late delivery: switch to `setAndAllowWhileIdle` (default: yes, still no exact permission) or keep setWindow per CLAUDE.md?
Also: permission ask once at app start when reminders are on (default), or only from the Settings row?

## Later (not planned)
- Per-habit reminder times (reminder_time column), Edit screen time field
- Action buttons on the notification (mark done, snooze), cancel the notification when the last habit is marked done
- Haptic tick on each picker step, wrap-around strips, 1-min steps
- ColorOS-private deep links to background-activity / auto-launch pages
- Exact alarms (SCHEDULE_EXACT_ALARM / USE_EXACT_ALARM)
- Widgets, skip day, count habits, charts, backup (out of MVP)
