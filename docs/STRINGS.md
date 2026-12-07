# Localization-ready strings audit

Status at v1.0.0: the app ships in **English only**. Notification channels, notification texts, the tile, the
widget and the app name are string resources (`app/src/main/res/values/strings.xml`, 18 strings, 21 uses).
Most screen text is still written inline in Compose. This audit says what has to change before a second
language, in what order, and what is already right. `HardcodedTextTest` keeps the inline count from growing.

## What is already right
- Day names come from `DayOfWeek.getDisplayName(…, locale)`, and the nap end, statistics timestamps and the next
  alarm on the tile and widget use `ofLocalizedTime` / `ofLocalizedDateTime`.
- Numbers the user must type or read back exactly (Math answers, the escape countdown) use ASCII digits on
  purpose (`Locale.ROOT`, #30), because every keyboard can type them.
- The manifest declares `android:supportsRtl="true"`, and the Compose layouts use start/end, not left/right.
- Type-a-phrase sentences are plain ASCII by design (R-361), so they stay as they are in every language.

## Inline UI text (95 places, counted by `HardcodedTextTest`)
| File (under `app/src/main/kotlin/…/app/`) | Inline texts |
|---|---|
| `ui/main/AlarmEditScreen.kt` | 14 |
| `ui/main/AlarmListScreen.kt` | 14 |
| `ui/extras/SettingsScreen.kt` | 11 |
| `ui/ringing/RingingScreen.kt` | 10 |
| `ui/challenge/ColorHuntUi.kt` | 8 |
| `ui/main/PermissionsScreen.kt`, `ui/stats/StatsScreen.kt` | 7 each |
| `ui/extras/NapDialog.kt`, `ui/challenge/ClassicChallenges.kt` | 5 each |
| `ui/challenge/MathChallengeUi.kt`, `ScanChallenges.kt`, `ui/main/ScanRegistrationDialog.kt` | 3 each |
| `ui/challenge/MotionChallenges.kt`, `wake/SunriseActivity.kt` | 2 each |
| `ui/challenge/ChallengeHost.kt` | 1 |

Text built outside Compose that users also see:
- `ui/main/Format.kt`: repeat days ("Once", "Weekdays"), "in 2 h 5 min", challenge type names.
- `core/Permissions.kt`: the permission titles and rationales (18 strings).
- `ui/extras/ExtrasViewModel.kt`, `ui/main/MainViewModel.kt`, `core/PermissionFlow.kt`: snackbar and button texts.
- Spoken TalkBack feedback in the camera challenges ("Seeing: …", colour names).

## Patterns that need more than moving a string
- **Plurals.** Statistics build counts by concatenation ("3 escapes", "1 failed tries"). These need
  `pluralStringResource`, which also fixes the English singulars.
- **Concatenated sentences.** `Format.until` ("in $h h $m min") and the stats day labels join fragments. They need
  one format string per sentence, so a translation can reorder the parts.
- **12/24-hour time.** The ringing clock and the alarm list format times with `"HH:mm"`, and the time picker is
  24-hour (`is24Hour = true`). That is consistent, but ignores the device's 12-hour setting. Use
  `DateFormat.is24HourFormat(context)` for the picker and `ofLocalizedTime(FormatStyle.SHORT)` for display.
- **Colour names** for Color Hunt's spoken feedback come from the domain palette. They need a resource per palette
  entry, keyed by the palette id, not by the English name.
- **Logs stay English.** `LocalLog` lines and debug-only screens (`TraceRecorderActivity`) are not user text.

## Order of work for a second language
1. Ringing path first: `RingingScreen`, the challenge screens and `ChallengeHost`, spoken feedback. A user half
   awake must understand these.
2. Permissions and onboarding (`Permissions.kt`, `PermissionsScreen`, `ScanRegistrationDialog`): wrong texts here
   cost alarms.
3. Alarm list and editor, `Format.kt`, with the 12/24-hour change.
4. Settings, nap, statistics with plurals.
5. Then lower the budget in `HardcodedTextTest` to 0, and add `values-<lang>/strings.xml` plus
   `android:localeConfig` for the per-app language setting (API 33+).
