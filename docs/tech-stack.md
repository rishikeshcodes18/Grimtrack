# GrimTrack Habits: tech stack

All free. Versions: latest stable from Android Studio and the Compose BOM. Do not pin versions from blogs.

## Language and build
| Choice | Why |
|---|---|
| Kotlin | Standard for Android, null safety, coroutines |
| Gradle Kotlin DSL + version catalog (libs.versions.toml) | Comes with the Empty Activity template |
| Min SDK 26, target latest | java.time and notification channels without extra libraries |

## UI
| Choice | Why |
|---|---|
| Jetpack Compose + Material 3 | Modern declarative UI, template default |
| Navigation Compose | Moving between Today, Add/Edit and History screens |
| lifecycle-viewmodel-compose | ViewModels inside Compose screens (MVVM) |
| Material Symbols as vector drawables | Icons with no extra library |
| Roboto now, IBM Plex later (res/font) | Free fonts, see .claude/rules/ui.md |

## Data
| Choice | Why |
|---|---|
| Room (SQLite) + KSP | Local tables, SQL for streaks, compile-time checked queries, works with ContentProvider Cursors |
| Kotlin Coroutines + Flow | Room returns Flow, so the UI updates when data changes |
| DataStore (Preferences) | Small settings only, like the theme |
| java.time (LocalDate, epoch day) | Date math for streaks, built in from API 26 |
| android:allowBackup="true" | Free Google backup of the database |

## Reminders
| Choice | Why |
|---|---|
| AlarmManager.setWindow (about 10 min window) | Close to the set time with no special permission. Exact alarms need SCHEDULE_EXACT_ALARM, which Android 14 denies by default |
| BroadcastReceiver on BOOT_COMPLETED | Alarms are lost on reboot, so they get rescheduled |
| Notification channel + POST_NOTIFICATIONS | Required on Android 13+ |

## Architecture
| Choice | Why |
|---|---|
| MVVM: Screen -> ViewModel -> Repository -> DAO | Simple, testable, standard |
| Manual dependency injection (one AppContainer) | No Hilt. One small app does not need a DI framework |
| ContentProvider + signature permission | Lets the future GrimTrack Agent app read and write habits safely |

## Testing
| Choice | Why |
|---|---|
| JUnit 4 (template) | Unit tests for streak and % logic on the laptop JVM |
| kotlinx-coroutines-test | Tests for ViewModels and Flows |
| Instrumented tests on the OnePlus 13R (androidTest) | Room DAO tests on a real device, added from M0 onward |

## Tools
| Choice | Why |
|---|---|
| Android Studio | IDE, SDK, Vector Asset tool, device install |
| Git | Undo agent mistakes, one commit per finished step |
| Claude Code + psmux + PowerShell 7 | Agents: planner (Opus), coder (Sonnet), test-runner (Haiku), reviewer (Opus) |

## Not used, on purpose
Firebase, any login or cloud, Hilt, Realm, RxJava, analytics or ad SDKs, paid libraries.
