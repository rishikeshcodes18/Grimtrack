# GrimTrack

Android habit tracker: GrimTrack Habits. Part 1 of 3 isolated apps (GrimTrack Habits, GrimTrack Classes, GrimTrack Agent).
Package: com.rishi.habits. Owner is a student. Free tools only.

## Stack
- Kotlin, Jetpack Compose (Material 3), min SDK 26
- Room (SQLite) + KSP. DataStore for settings only
- MVVM: Screen -> ViewModel -> Repository -> Room DAO
- AlarmManager (setWindow) for reminders. Coroutines + Flow
- Full stack with reasons: docs/tech-stack.md. Plan and modules: docs/prd.md
- No login, no cloud, no social, no ads

## Commands
- Test: ./gradlew.bat test
- Build: ./gradlew.bat assembleDebug
- Windows. Use ./gradlew.bat (works in PowerShell and Git Bash), never plain ./gradlew

## Code layout (under app/src/main/java/com/rishi/habits/)
- ui/: screens, components, theme
- data/: Room entities, DAO, database, repository
- logic/: streak and % calculations, plain Kotlin
- provider/: ContentProvider and Contract
- Tests mirror this under app/src/test/java/com/rishi/habits/

## Data (Room)
habits(id, name, icon, color, freq_type, freq_days, target_count,
       reminder_time, archived, sort_order, created_at, updated_at, synced)
habit_logs(id, habit_id, date, count, status[done/skip], note,
           updated_at, synced)
- Dates stored as epoch day or ISO yyyy-MM-dd. Never local strings
- Every write sets updated_at and synced=0
- Streak and % are plain Kotlin code with unit tests. No AI here

## Agent-ready (build from day 1)
- ContentProvider planned: read habits/logs, mark done, add habit
- Authority: com.rishi.habits.provider
- Permission: com.rishi.habits.ACCESS, protectionLevel=signature
- Keep column names in one Contract object so it can move to a shared module

## MVP scope (do not add more)
Add/edit/delete habit, daily/weekday/X-per-week, mark done + undo,
Today screen, streak current+best, reminder, history calendar.
Not now: widgets, charts, backup, count habits, skip day.

## Rules
- Write the test first, then the code
- No new library without asking
- Do not touch build.gradle versions without asking
- Handle ColorOS: reminders use windowed alarms, reschedule on boot, tell user
  to allow background activity
- Current module: M0 (see docs/prd.md). Commit at the end of each session
- Comments short. Names clear
- UI work: read .claude/rules/ui.md before writing or changing any screen

## Handoff files
- docs/plan.md: planner writes
- docs/progress.md: coder updates
- docs/test-report.md: test-runner writes
- Agents report max 20 lines. Put details in files

## Agents (.claude/agents)
planner (opus), coder (sonnet), test-runner (haiku), reviewer (opus)

## More rules (.claude/rules/)
- behaviour.md: how to work. Loads every session
- ui.md: UI rules. Loads only when ui/, strings.xml or drawables are touched
