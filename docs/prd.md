# GrimTrack Habits: PRD (v1)

## 1. Problem and goal
Habit apps are full of logins, ads and noise, and none of them can be driven by a local AI agent.
Goal: a private, offline habit tracker that the owner uses every day, built so that the future GrimTrack Agent app can read and update it.

## 2. Target users
- Primary: the owner, a student, on a OnePlus 13R (ColorOS 17, Android 17)
- Later: friends, and the GrimTrack Agent app through the ContentProvider

## 3. Scope
**v1 (MVP)**
- Add, edit and delete habits (name, icon, color)
- Frequency: daily or specific weekdays
- Today screen: today's habits, mark done in one tap, undo
- Streak: current and best
- History calendar per habit
- One reminder per habit
- ContentProvider for the Agent app

**Out of scope for v1**
Widgets, charts, backup export, count habits (for example 8 glasses), skip day, login, cloud sync, AI inside this app.

## 4. Tech stack
See docs/tech-stack.md.

## 5. Architecture
```
 Compose screens (ui/)
   Today | Add/Edit | History
        |  state (Flow) / events
        v
   ViewModels ----> logic/ (streak, %)   pure Kotlin, unit tested
        |
        v
   Repository
        |
        v
   Room DAO --> habits.db (SQLite, on phone)
        ^
        |  Cursor (signature permission)
   ContentProvider (provider/) <---- GrimTrack Agent app (later)

 AlarmManager --> ReminderReceiver --> Notification
 BOOT_COMPLETED --> reschedule alarms
```

## 6. Modules
Each module ends with something that works. Commit after each one.

| # | Builds | Depends on | Done when | Model |
|---|---|---|---|---|
| M0 | Room entities, DAO, database, Repository, streak logic in logic/ | none | Streak unit tests pass, DAO insert/read test passes on the phone | Opus plans, Sonnet codes |
| M1 | Theme (ui.md palette), Today screen, mark done + undo | M0 | On the phone: add a habit with test data, tap done, close and reopen the app, the habit is still done | Sonnet |
| M2 | Add, edit and delete habit, frequency picker | M1 | A weekday-only habit shows only on its days, and deleting it also removes its logs | Sonnet |
| M3 | History calendar, current and best streak | M0, M2 | A 7-day streak seeded in tests shows as 7 on screen | Sonnet |
| M4 | Settings: overflow menu, theme, week start, day rollover hour, haptics | M3 | On the phone: changing a setting takes effect at once and survives closing and reopening the app | Opus plans, Sonnet codes |
| M5 | Reminders: channel, permission, AlarmManager, reboot reschedule, ColorOS background tip | M2 | Reminder arrives within 10 min of its time, including after a reboot | Opus plans, Sonnet codes |
| M6 | ContentProvider + Contract + signature permission | M0 | A test app signed with the same key reads habits and marks one done | Opus plans, Sonnet codes |

Haiku runs tests in every module. Opus reviews at the end of every module.

## 7. Risks
| Risk | How to reduce it |
|---|---|
| Switching to a new project halfway | Small modules. M0 should take 1-2 days. Do not start Classes or Agent before M3 is done |
| ColorOS kills alarms and background work | M5 shows the user how to allow background activity. Test on the real phone |
| Exact alarms denied on Android 14+ | Use windowed alarms, which are good enough for habits |
| Token limit runs out | Subagents, /clear between modules, UI rules load only for UI files |
| Scope creep | The MVP list in CLAUDE.md is fixed. New ideas go to a "later" list |
| Data lost on uninstall | allowBackup on. JSON export comes in v2 |

## 8. Success metrics
- The owner uses it every day for 14 days in a row
- Marking a habit done takes 1 tap from the Today screen
- All logic and DAO tests pass
- No crashes over one week of daily use
- M0 to M3 finished within 2 weeks
