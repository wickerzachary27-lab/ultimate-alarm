# T35 Statistics in the new look

Status: open · Wave: 5 · Depends on: T07, T09, T13, T14, T15, T18, T23 · Size: large

Goal: The statistics say what each bar means, which day it is and what keeps the streak, and read well with large text.

Answers:
- U-23, U-50, U-72, U-78, U-125, U-126, U-129, U-130, V-08, V-29.
- Partly: U-127 and U-128 (this page; the words and number forms came with T07, other pages are their own tasks'), U-64 (this page at 200 %).
- R-310, R-502.

Design:
- `docs/design/spec.md`: "Statistics." in "Registering, first launch, permissions, nap, statistics, settings".
- `docs/design/assets/code/screens-home.js`, `UA.screens.stats`; `look.css`, the lines with `.days`. 1 px there is 1 dp.
- Pictures in `docs/design/screens/`: `statistics-dark.png`, `statistics-dark-end.png`, `statistics-light.png`, `statistics-light-end.png`, `statistics-empty-dark.png`, `statistics-empty-light.png`, `large-text-small-phone-statistics-light.png`, `large-text-small-phone-statistics-dark-middle.png`.

Decided here:
- (seen) Best streak, number of wake-ups, failed tries, wake-up checks and the colour streak are no longer shown: the approved page doesn't have them. What is stored stays as it is.
- A day with a solved and an emergency-stopped alarm is a day with an emergency stop, as today: the streak ends there, so the chart has to show why.
- (seen) A day on which an alarm rang but has no end, for example while it is snoozed, shows the dash and its snoozes, and is spoken "not stopped". A bar would claim an end that isn't known.
- (seen) A colour that wasn't found has a crossed-out "Yours", as the text of the design says. The picture leaves "Yours" out; then the row would say less than the words "not found".
- (seen) Snoozes are never cut off: a day with eight has eight rings, and the chart grows.
- (heard) A screen reader hears "Friday" for the last six days, "Last Tuesday" for the day a week ago and "Friday, Oct 16" for older ones, because each weekday is there twice.
- **The average starts with the sound** (U-50) and is named that way. Measuring from the first touch would need a new column and would hide the minutes somebody slept through the alarm.
- `:domain` returns values, the page makes the sentence. Then drawn and spoken can't differ.

Change:

1. `domain/src/main/kotlin/com/ultimatealarm/domain/stats/WakeStats.kt`. `WakeRecord`, `HISTORY_DAYS` and `isEscape` stay. The rest becomes:

   ```kotlin
   enum class DayEnd { NONE, OPEN, UP, EMERGENCY_STOP }
   data class DayResult(val date: LocalDate, val end: DayEnd, val snoozes: Int, val emergencyStops: Int)
   data class WakeSummary(val empty: Boolean, val currentStreak: Int, val timeToStop: Duration?, val averageMatch: Int?, val lastDays: List<DayResult>)
   object WakeStats {
       const val HISTORY_DAYS = 14
       fun day(records: List<WakeRecord>, date: LocalDate, zone: ZoneId): DayResult
       fun summarize(records: List<WakeRecord>, colors: List<ColorRecord>, today: LocalDate, zone: ZoneId): WakeSummary
   }
   ```

   | End | When (rings of that day, without `TEST`) | Streak |
   |---|---|---|
   | `EMERGENCY_STOP` | at least one `reason.isEscape` | breaks it |
   | `UP` | otherwise, at least one `CHALLENGE` | counts |
   | `OPEN` | otherwise, at least one ring | neither |
   | `NONE` | no ring | neither |

   - The day of a ring is the day it began, in `zone`. `currentStreak` walks back from `today` over all records, not only over 14 days. Rings after `today` (the clock was set back) don't count.
   - `timeToStop`: average of `challengeMillis` of the rings with `CHALLENGE`, null without any. `averageMatch`: average of `bestPercent` of the colours with `passed`, rounded, null without any.
   - `lastDays`: 14 days, oldest first. `empty`: no ring without `TEST` has a reason.
   - In `day`, write the question "which reason is this" as a `when` over all values of `DismissReason` without `else`: then a new reason can't be forgotten. T44 adds one.
   - Gone: `DayEntry` and the fields `wakeUps`, `viaChallenge`, `escapes`, `snoozes`, `averageChallengeSeconds`, `failedAttempts`, `wakeChecksPassed`, `wakeChecksMissed`, `bestStreak`.
2. `domain/src/main/kotlin/com/ultimatealarm/domain/color/ColorHunt.kt`: delete `ColorStreaks`; nothing calls it any more. `ColorRecord` stays.
3. `app/src/main/kotlin/com/ultimatealarm/app/ui/stats/StatsViewModel.kt`:

   ```kotlin
   data class StatsUi(val wake: WakeSummary, val colors: List<HuntedColor>)
   data class HuntedColor(val name: String, val target: String, val yours: String?, val percent: Int?, val on: LocalDate)
   ```

   - The 20 latest of `ColorHistoryEntity`, newest first. Not `passed`: `yours` and `percent` are null, also if a colour had been tried. `target` and `yours` are the stored "#RRGGBB".
   - `stats` keeps its name and its null while the data loads. Today's date is asked for anew each time the data or the page comes back, as now.
   - A reason that this version doesn't know stays null, so the day is `OPEN`.
4. `app/src/main/kotlin/com/ultimatealarm/app/ui/stats/StatsScreen.kt`: `StatsScreen(stats: StatsUi?, clock: Clock, onBack: () -> Unit)`, anew with `LookPage(title = words_statistics, onBack)` (T14).
   - **Loading** (null): title and empty ground. No word: it lasts a moment.
   - **Empty** (`wake.empty`): `stage = { Digits(rememberDigits(now as digits, CrowdPose.ASLEEP), it) }` with `rememberNow(clock)` (T23) and `rememberTimes(clock).at(now).digits` (T07); silent. With `bigText` or `wide` the heap is the first item of the content, 150 dp high, `least` 480 or 900, in one column of at most 600 dp. Below: `statistics_empty` in `text36`, a
     heading, and `statistics_empty_about` in `text16`, both centred, 26 dp above, 10 between.
   - **Streak**, 18 dp from the top: the number 150 sp, ExtraBold, line height 0.8, letter spacing −0.06 em; with `bigText` 120 sp fixed (`dp.toSp()`, because 200 % of 150 doesn't fit). At its foot, 14 dp away, `statistics_row_one` or `_many` in `text24`; if fewer than 130 dp are left for it, it goes below (`FlowRow`). Number and words are one node for the screen
     reader: "5 days in a row". 16 dp below, `statistics_row_about` in `text16`, `quiet`.
   - **Two facts**, 20 dp below, each at least 60 dp high, `RowLine` between: name left in `text16Bold`, value right in `text24`. If the name has fewer than 150 dp, the value goes below it. `statistics_time` with `Durations.exact`, `statistics_match` with `Counts.percent`. Without a value the row isn't there.
   - **Last 14 days**, 28 dp below: `SectionHeading(statistics_days)`, 14 dp, the chart, 16 dp, the key.
     - The chart: 14 columns of equal width, at least 110 dp high, everything standing on the same line above the letters. From below: the letter (`DayOfWeek.getDisplayName(TextStyle.NARROW, Locale.ENGLISH)`, `text16Bold`, at most 20 dp whatever the text size), 8 dp, the mark of the day, and above it one ring for each snooze, 4 dp apart.
     - Marks: UP a standing bar, 12 × 40, corner 6, `on`. EMERGENCY_STOP a lying bar, 23 × 12, corner 6, `error`. NONE and OPEN a dash, 12 × 3, `edge`. Snooze a ring, 11 dp, line 3, `accent`.
     - Today's letter stands on `chosen` in `chosenInk`, corner 7, 3 dp at the sides.
     - Each column is one stop, its text is the spoken day (below). The chart has `collectionInfo`, 14 columns.
     - The key: "Got up", "Snooze", "Emergency stop", each with its mark, in a `FlowRow`, 20 dp and 8 dp apart. Silent: the days say the words themselves.
   - **Color Hunt**, 34 dp below, only with at least one colour: `SectionHeading(words_color_hunt)`. A row has 12 dp above and below and a `RowLine` between. First line: the name in `text16Bold` and below it `Times.pastDay(on)` in `text16`, `quiet`; right `Counts.percent` or `statistics_not_found` in `text20`. 8 dp below: `ColorSample(target)` and "Target", 16 dp, `ColorSample(yours)`
     and "Yours" in a `FlowRow`. A row is one stop (`mergeDescendants`): "Tomato red, Today, 91 %", or "Navy blue, Friday, not found"; the samples and their two words are silent.
   - Turned: one column of at most 600 dp, which `LookPage` gives by itself.
   - Numbers and words stand in one `Text` each, built from a string. Together with the left-to-right pages of T18 that keeps "91 %" from turning around on a Hebrew or Arabic phone (U-72).
5. `internal fun spokenDay(res: Resources, times: Times, day: DayResult, today: LocalDate): String` in `StatsScreen.kt`: "<day>: <what>".
   - Day: the weekday, FULL, English. Today: "Tuesday, today". Seven days ago: `Times.pastDay` alone, "Last Tuesday". Eight and more: the weekday, a comma and `Times.pastDay`, "Friday, Oct 16".
   - What: `NONE` "no alarm". `UP` "got up with a challenge, " and `Counts.of(SNOOZES)`. `EMERGENCY_STOP` `Counts.of(EMERGENCY_STOPS)`, ", ", snoozes. `OPEN` "not stopped, " and snoozes.
6. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/StatsRoute.kt`: `ChosenLookTheme` (T18) in place of `UltimateAlarmTheme`, and the clock.
7. `app/src/main/res/values/strings_statistics.xml` (new):

   | Name | Text |
   |---|---|
   | `statistics_empty` | "Nothing here yet" |
   | `statistics_empty_about` | "Your wake-ups appear here after your first alarm. Tests and naps don’t count." |
   | `statistics_row_one`, `statistics_row_many` | "day in a row", "days in a row" |
   | `statistics_row_about` | "Days on which you stopped the alarm with a challenge. Days without an alarm don’t break it." |
   | `statistics_time`, `statistics_match` | "Time to stop the alarm", "Average color match" |
   | `statistics_days` | "Last 14 days" |
   | `statistics_got_up` | "Got up" |
   | `statistics_day`, `statistics_day_today` | "%1$s: %2$s", "%1$s, today: %2$s" |
   | `statistics_day_up`, `statistics_day_open`, `statistics_day_none` | "got up with a challenge, %1$s", "not stopped, %1$s", "no alarm" |
   | `statistics_day_stopped` | "%1$s, %2$s" |
   | `statistics_target`, `statistics_yours`, `statistics_not_found` | "Target", "Yours", "not found" |

   "Snooze", "Emergency stop", "Color Hunt" and "Statistics" are T07's `words_…`.

Provides:
- For T44, package `com.ultimatealarm.domain.stats`: everything in 1. A new `DismissReason` needs one branch in `WakeStats.day` and its place in `DismissReason.isEscape`; chart, streak and spoken day follow.
- `StatsUi`, `HuntedColor`, `StatsScreen(stats, clock, onBack)` as above, package `com.ultimatealarm.app.ui.stats`.
- T58 takes its store picture from `StatsScreenshotTest`, `statistics_dark`.

Leave alone:
- What is stored, and when: `StatsRecorder.kt`, `RingStatsPlan.kt`, the database. `DismissReason.STOPPED_OUTSIDE`: T44.
- `ColorSample`, `RowLine`: T13. Color Hunt's own samples: T39.
- `AppNav.kt`, and how the page opens: T18.

Tests first. Stub: `WakeStats.day` returns `NONE`, `spokenDay` "".

`domain/src/test/kotlin/com/ultimatealarm/domain/stats/WakeStatsTest.kt` (today is Sunday, 6 December 2026)
- `aDayHasOneEnd` (R-502): the four rows of the table, and a day with both a solved and an emergency-stopped alarm is `EMERGENCY_STOP` with 1. A `TEST` alone is `NONE`.
- `fourteenDaysOldestFirst` (R-502): 23 November to 6 December; a ring of 22 November is in none of them. Fails: newest first today.
- `snoozesBelongToTheirDay` (R-502): two alarms on one day, 1 and 2 snoozes: 3.
- `theStreak…`: today's six cases stay with the new fields (`emptyHistory`, `streakSurvives…`, `todayEscapeBreaksStreak`, `daysWithoutAlarmsDoNotBreakTheStreak`, `ringInProgressTodayIsNeutral`, `aDayWithOnlyTestRingsIsNeutral`), without `bestStreak`. Guards: the rule doesn't change. `countsAndAverages` goes; the new cases below cover what is left of it. New: a streak of 20 days is 20, not 14; a ring of tomorrow doesn't count.
- `averages` (R-502): 20 s and 40 s solved, 90 s with an emergency stop: 30 s. Colours 91 and 88 found, 40 not found: 90. Nothing solved, nothing found: null.
- `emptyUntilTheFirstEnd` (R-502): a test, and a ring without an end: `empty`. One solved: not.

`domain/src/test/kotlin/com/ultimatealarm/domain/color/PaletteAndHuntTest.kt`: `streaks` goes with `ColorStreaks`.

`app/src/test/kotlin/com/ultimatealarm/app/ui/stats/StatsScreenshotTest.kt` (from T23; `ScreenRig(checkAccessibility = true)` (T09), clock 23:18 on Tuesday, 27 October 2026)
- First commit: none new; `stats_filled` in three shapes and `stats_empty` (T23) are the pictures from before, and go in the second commit.
- The data of the pictures, from 14 October on: up; up 1; up 2; –; –; up; stop 1; up; up 1; up; –; –; up 1; up. Streak 5. 71 s, 91 %. Colours: Tomato red `#D7322B`/`#C93A2C` 91 today, Mustard `#D4A12A`/`#C79A35` 88 yesterday, Navy blue `#1F2F57` not found on Friday, Snow white `#F7F7F2`/`#ECE8DF` 94 last Tuesday.
- Pictures: `statistics_dark` in `Shape.ALL`, `statistics_light`, `statistics_graphite`, `statistics_cobalt`, `statistics_empty` in `Shape.ALL`, `statistics_empty_light`, `statistics_hard_days_light` (today open with 2 snoozes, one day with 8, a day with 2 emergency stops, streak 0), `statistics_hebrew` (`Phone(language = "iw")`).
- `eachDaySaysItself` (R-502, U-23): in the chart 14 nodes; "Tuesday, today: got up with a challenge, 0 snoozes", "Friday: got up with a challenge, 0 snoozes", "Friday, Oct 16: got up with a challenge, 2 snoozes", "Saturday: no alarm", "Last Tuesday: 1 emergency stop, 1 snooze". The space after a number and in "Oct 16" is a no-break one: `ScreenRig.nb` (T07). Fails: computer dates.
- `barsStandOnOneLine` (V-08): in `captureToImage()` the lowest pixel in `on`, `error` and `edge` of each column is in the same row, and the highest of an `UP` day without snoozes is 40 dp above. Fails: they hang from the top.
- `theStreakIsOneSentence` (R-502, U-129): "5 days in a row", with 1 "1 day in a row", and the rule stands on the page.
- `nothingYet` (R-502, U-125): with `empty` only the heading and the sentence, no "Last 14 days", no "Color Hunt". Fails: zeros and a key.
- `aColorThatWasntFound` (R-310, U-130): the row says "Navy blue, Friday, not found", nowhere "0 %"; with the same target found, the percent. "Target" and "Yours" stand in both rows (`useUnmergedTree`).
- `largeTextKeepsNamesWhole` (U-78): `Shape.SMALL`: "Tomato red" has one line (`getTextLayoutResult`), and the width of a name is at least 130 dp.
- `thePageAsksForTwentyColors` (R-310), with `StatsViewModel` and a `StatsDao` in memory: 25 stored, 20 shown, the newest first; an abandoned one (percent 0, empty hex) has `yours` and `percent` null.
- T23's `theNumbersComeFromTheStoredRings` stays with the new fields. Guards the way from the database.

Check by hand:
- Compare with the pictures under "Design", above all the chart: bars stand, letters in one line, today marked.
- On the emulator with a debug build: `adb shell am broadcast -a com.ultimatealarm.app.debug.CONTROL -p com.ultimatealarm.app.debug --es cmd alarm --ei minutes 1`, snooze once, open the statistics: today has a dash and a ring, TalkBack says "not stopped, 1 snooze". Solve it: a bar and a ring. The next one with the emergency stop: a lying bar, streak 0.
- `--es cmd test --ei seconds 5`, and a nap: nothing changes.
- TalkBack: one swipe for each day, the key is skipped, the colours are one stop each. At 200 % the 14 columns fit beside each other on 320 dp.

Documents:
- Only this brief. For T58, in the pull request: `docs/STRINGS.md` loses the inline texts of `StatsScreen.kt`, and the numbers that are no longer shown.

Done when:
- All tests above pass and, apart from the guards, were seen failing first. The full check and the connected tests are green.
- `grep -rni "escape" app/src/main/kotlin/com/ultimatealarm/app/ui/stats` finds nothing (U-126).
- `grep -rn "ColorStreaks\|DayEntry\|bestStreak" app/src domain/src` finds nothing.
- `:domain:koverVerify` still reports at least 90 %.

Found on the way:
