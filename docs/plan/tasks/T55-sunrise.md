# T55 The sunrise in the new look, with a way to say you are up

Status: open · Wave: 8 · Depends on: T07, T15, T18, T20, T28, T43, T45 · Size: medium

Goal: The light fills the whole screen and shows the time and when the alarm rings. "I’m up" leads to the challenge early, and
never past it. Turning the phone changes nothing, and the light never stays on for good.

Answers: E-31, A-17, U-85, V-23, V-24, V-34. Requirements: R-402.

Design: `docs/design/spec.md`, "Sunrise and "Are you up?"" (the part "Sunrise."), the row "Sunrise, "Are you up?"" in the table
of movement. Pictures in `docs/design/screens/`: `sunrise-start.png`, `sunrise-middle.png`, `sunrise-end.png`,
`still-sunrise.png`, `turned-sunrise.png`, `without-3d-sunrise.png` (this is what the app shows until T57),
`large-text-small-phone-sunrise.png`. The page's code: `UA.sunrise` and `UA.screens.sunrise` in
`docs/design/assets/code/screens-ring.js`.

Decided here:

- (seen) "I’m up" starts the alarm's real ring early (`ringNow`, T28): sound, screen, challenge. There is no way to switch the
  alarm off from here. The ringing screen then says "Solve this and the alarm won’t ring" with the sun; T43 makes this note from
  the ring itself, and nothing has to be handed over for it.
- (seen) Until the ring sounds, which can take up to 10 s, more taps do nothing. If it couldn't start, the screen stays and the
  button works again. There is no message: "Work rings at 06:30" still stands there, and it is true.
- (seen) If the alarm has been switched off, skipped, deleted or moved to another time since the light began, "I’m up" only
  closes the screen. Starting a ring that is no longer wanted would be wrong.
- (seen) Before the first unlock after a restart the button is missing, because the alarm can't be read then (R-402). In
  practice the light doesn't come at all before that, as today: what a locked phone knows of an alarm (T36) doesn't say whether
  it has a sunrise. The gentle sound and the alarm come all the same. The rule is there so that a screen that is open all the
  same never has a button that does nothing.
- (seen) The bars stay visible, and the light lies behind them. V-34 would have hidden them; the approved design has the status
  bar in the colour of the text, and the phone's own clock is useful here.
- (seen) The screen closes two minutes after the planned time, also if the alarm was only switched off. Before that someone may
  still look at the time.
- When a ring starts, the screen closes two seconds later and not at once. As long as the app has a screen in front, Android
  lets the service open the ringing screen.
- The colours are computed in `:domain`, all from the progress, and are the same in the three sets (A-17: the text styles come
  from the look, the sky does not).
- The light follows `ringsAt` from the intent. Nothing is stored: a turned phone, a second opening or a new process computes the
  same light again (V-23).

Change:

1. First commit, pictures only: in `SunriseActivity.kt` today's `Box` with its text becomes `@Composable internal fun
   SunriseLight(progress: Float)`, moved without a change. `SunriseScreenshotTest` takes `sunrise_start` (0), `sunrise_middle`
   (0.5) and `sunrise_end` (1), each in `PHONE` and `TURNED`.

2. `domain/src/main/kotlin/com/ultimatealarm/domain/wake/Sunrise.kt`. `colorAt`, `brightnessAt` and `MIN_BRIGHTNESS` stay. New:
   - `progressAt(now, ringsAt, minutes)`: `1 − (ringsAt − now) / minutes`, held between 0 and 1. `minutes` is at least 1.
   - `isOver(now, ringsAt)`: from two minutes after `ringsAt` on.
   - `darkText(progress)`: `progress > 0.51`.
   - `colorsAt(progress)`. `blend(a, b, t)` mixes each of red, green and blue and rounds; `at` is `colorAt`:

   | Value | p up to | then |
   |---|---|---|
   | `ground` | `at(p)` | |
   | `ink` | 0.51: `blend(#b98f80, #ffffff, min(1, p / 0.3))` | `#000000` |
   | `flat` | below 0.6: `at(p + 0.24)` | `at(p * 0.62)` |
   | `shade` | `blend(at(p), #000000, 0.45)` | |
   | `dig` | below 0.5: `at(p + 0.26)` | `blend(#ffb765, #ff8a30, (p − 0.5) * 2)` |
   | `deep` | below 0.5: `at(p * 0.5)` | `#a83208` |
   | `rim` | `at(p + 0.4)` | |
   | `key` | `0.12 + 0.6 * p` | |

3. New: `app/src/main/kotlin/com/ultimatealarm/app/wake/SunriseScreen.kt`, pure drawing. Signatures under "Provides".
   - Its own theme: `LookTheme(LookSet.DAYBREAK, LookGround.DAWN, colors)`, where `colors` is `LookSets.colors(LookSet.DAYBREAK,
     LookGround.DAWN).copy(ground, ink, quiet = ink, edge = ink, digits = DigitColors(flat, shade, dig, deep, rim, key))` (T04).
     Always DAYBREAK: that only fills the roles that aren't drawn here. In this ground nothing vibrates.
   - `ground` over the whole window, bars included, and `BarIcons()` (T14) inside the theme: it turns the status bar icons dark
     at the same moment as the text (V-24).
   - Time: `clockText(clock.text, clock.half, …)` in `Look.type.text78`. Line: `sunrise_rings` with the name, or
     `sunrise_no_name`, in `text20`. Button: `SecondButton(sunrise_up, onUp, tall = true)` (T13), whose outline and text take
     `edge` and `ink`; with `onUp` null it isn't drawn.
   - **One call of `Digits` in the file** (T15), in a private composable that gets the Modifier, whatever the window looks like,
     because T57 adds `lively = true` there: `rememberDigits(clock.digits, CrowdPose.RISING, done = progress)`. No `spoken`: the
     time stands there as text.

   | Window | Order and sizes |
   |---|---|
   | tall | text from 88 dp below the top edge, 24 dp from the sides; 10 dp between time and line; free space; digits 330 dp high or what is left; 70 dp; button, 16 dp from the sides, 32 dp from the bottom |
   | `bigText` | text from 24 dp below the status bar; digits 200 dp; 10 dp; button. If it doesn't fit, the text scrolls and the button stays |
   | `wide` | digits left, 420 dp wide and at most half, 30 dp above the bottom; right, in the middle of the height: time, line, button, 30 dp apart, 24 dp from the sides |
   | neither, and `low` | no digits |

   Nothing ever lies under a bar or the camera hole.

4. `app/src/main/kotlin/com/ultimatealarm/app/wake/SunriseActivity.kt`. `justShown` and the title from T43 stay. `SunriseLight`
   and "Good morning" go.
   - `intent(context, alarm, ringsAt)` is the one place that makes this intent. Extras: `EXTRA_MINUTES` "minutes" (Int, as
     today, `alarm.schedule.preAlarmMinutes`), `EXTRA_ALARM_ID` "alarm_id" (Long), `EXTRA_RINGS_AT` "rings_at" (Long,
     milliseconds), `EXTRA_LABEL` "label".
   - `enableEdgeToEdge()`; over the lock screen and display on as today. A second intent (`onNewIntent`) replaces the first.
   - Every second while it is started: progress, window brightness (`brightnessAt`), clock. Without a loop condition on the
     progress: today the loop ends at full brightness, and with it the look for a ring (E-31).
   - It closes when `Sunrise.isOver`, and 2 s after `RingingSession.state` has a ring. An intent without `EXTRA_RINGS_AT` can
     only be a leftover of an older version: it closes at once, and the alarm isn't touched.
   - `onUp` is null while `UserManager.isUserUnlocked` is false, asked again each second.
   - The tap: if none is running, `appScope.keepGoing("SUNRISE_UP_FAIL") { upEarly(…) }` (T03), so that it goes on if the screen
     closes. `GONE`: close. `STAYS` or an exception: the button works again. `RINGS`: nothing, the ring closes the screen.
     Repository, coordinator and scope come from an `@EntryPoint` in this file, read in the tap. The activity itself stays
     without Hilt, so that the light and the time don't depend on the database.
   - `upEarly`: read the alarm; `GONE` if it is missing or `NextFireCalculator.nextOccurrence(alarm.schedule, now, zone)` isn't
     `ringsAt`; else `if (coordinator.ringNow(alarm)) RINGS else STAYS`. The planned ring is taken back by `ringNow` itself, and
     only once the early one sounds.

5. `app/src/main/kotlin/com/ultimatealarm/app/wake/PreAlarmService.kt` (as T45 left it): the sunrise's PendingIntent for
   `GentleWakeNotification.build(…, sunrise)` and the direct `startActivity` both take `SunriseActivity.intent(this, alarm,
   ringsAt)`, with `FLAG_UPDATE_CURRENT`. `ringsAt` is the one that the notification names. If it is null, there is no sunrise.
   Nothing else changes: sound, 60 seconds and the button "Stop the soft sound" are T45's.

6. New: `app/src/main/res/values/strings_sunrise.xml`: `sunrise_rings` "%1$s rings at %2$s", `sunrise_no_name` "The alarm",
   `sunrise_up` "I’m up".

Provides:

- For T57, package `com.ultimatealarm.app.wake`:

  ```kotlin
  data class SunriseState(val clock: ClockText, val label: String?, val ringsAt: String, val progress: Float)     // label null: no name; ringsAt: "06:30", "6:30 AM"
  @Composable fun SunriseScreen(state: SunriseState, onUp: (() -> Unit)?, modifier: Modifier = Modifier)     // null: no button
  object SunriseTags { const val UP = "sunrise_up"; const val RINGS = "sunrise_rings" }
  ```

- Package `com.ultimatealarm.domain.wake`:

  ```kotlin
  data class SunriseColors(val ground: Int, val ink: Int, val flat: Int, val shade: Int, val dig: Int, val deep: Int, val rim: Int, val key: Float)
  // object Sunrise
  fun progressAt(now: Instant, ringsAt: Instant, minutes: Int): Float
  fun isOver(now: Instant, ringsAt: Instant): Boolean
  fun darkText(progress: Float): Boolean
  fun colorsAt(progress: Float): SunriseColors
  ```

- In `SunriseActivity.kt`: `fun intent(context: Context, alarm: Alarm, ringsAt: Instant): Intent` in the companion, beside
  `justShown`, which RingingActivity reads for the bright ground (T43); `internal enum class Early { RINGS, STAYS, GONE }` and
  `internal suspend fun upEarly(alarmId: Long, ringsAt: Instant, repository: AlarmRepository, coordinator: AlarmCoordinator,
  now: Instant, zone: ZoneId): Early`.

Leave alone:

- `GentleWakeNotification.kt` and the gentle sound (T45), the ringing screen and its bright first seconds (T43), `ringNow`
  (T28).
- `Notifications.sunrise` and its type: nobody calls them any more, and T56 deletes them in the same wave. Don't use them.
- 3D (T57). The alarm's planned ring: this screen never stops, moves or skips one, and if it can't open, the alarm rings at its
  time.

Tests first: New names get a body first that does what today's code does: progress from the moment of opening, white text, no
end.

- `domain/src/test/kotlin/com/ultimatealarm/domain/wake/SunriseTest.kt`; the three tests of today stay as guards of the ramp
  - `theLightFollowsThePlannedTime`: 10 minutes before 6:30. 6:15 and 6:20 give 0, 6:25 gives 0.5, 6:30 and 6:31 give 1 (V-23,
    R-402: a turned or reopened screen goes on where it was).
  - `itIsOverTwoMinutesAfterItsTime`: 6:31:59 no, 6:32:00 yes (E-31, R-402).
  - `theTextCanBeReadAllTheWay`: for 0 to 1 in steps of 0.001, `ink` on `ground` is at least 4.5 to 1. The worst is 4.56, at
    0.51. Today's text goes down to 1.1 (V-24, R-207).
  - `theColoursAreTheDesigns`: 0: ink `#b98f80`; 0.3: white; 0.51: white; 0.52: black; 0.5: dig `#ffb765`, deep `#a83208`, key
    0.42.
- New: `app/src/test/kotlin/com/ultimatealarm/app/wake/SunriseActivityTest.kt`, Robolectric, `@Config(sdk = [26, 35],
  application = Application::class)`, `ActivityScenario`, times counted from now
  - `turningGoesOnWhereItWas`: 5 of 10 minutes left; the window's brightness is that of 0.5, give or take 0.02; after
    `recreate()` too. Today it is the one of 0 (V-23).
  - `itClosesByItself`: one minute after the planned time it is open and at full brightness, 121 s after it is finished. Today
    it stays (E-31, R-402).
  - `aRingClosesItAlsoAtFullLight`: progress 1, then `RingingSession.begin`; finished within 3 s (R-402). Today it stays. End
    the session in `@After`.
  - `imUpRingsTheAlarmNow`, with `SchedulingRig` (T03) and a daily alarm at 7:00, `now` 6:55, `ringsAt` 7:00: `upEarly` gives
    `RINGS`, and `rig.started` holds this alarm once, as MAIN (U-85, R-402).
  - `aFailedStartLeavesEverything`: `rig.starts = false`: `STAYS`, and MAIN is still armed for 7:00 (R-402: never off without
    the challenge).
  - `whatIsNoLongerWantedDoesNotRing`: switched off, `skipDate` today, deleted, moved to 7:30: each `GONE`, and nothing was
    started.
- `app/src/test/kotlin/com/ultimatealarm/app/wake/SunriseScreenshotTest.kt`, always "Work" and 06:30: `sunrise_start` (0.02,
  06:20), `sunrise_middle` (0.5, 06:25) in `Shape.ALL`, `sunrise_end` (1, 06:30), `sunrise_just_dark` (0.52), `sunrise_half_day`
  with `Phone(hours24 = false)`, `sunrise_no_name`, `sunrise_still` with `noAnimations`, `sunrise_low` in `Shape("low", 411,
  300)`. Before each, 2500 ms of the compose clock.
  - `theTimeAndTheButtonAreThereFromTheStart`: at progress 0, "06:20", "Work rings at 06:30" and "I’m up" are shown, and a click
    calls `onUp` (U-85, R-402).
  - `withoutTheAlarmThereIsNoButton`: `onUp = null`: no node with `SunriseTags.UP`; time and line are there (R-402). In
    `SunriseActivityTest` the same with `shadowOf(userManager).setUserUnlocked(false)`.
  - `theColoursAreTheSameInEverySet`: with Cobalt and Graphite as the theme around it, the picture is `sunrise_middle` again.

Check by hand: on the emulator, with an alarm 7 minutes ahead, Math, gentle wake 5 minutes, sunrise on, the phone locked and
dark:

- The screen opens 5 minutes before, over the lock screen, dark red behind both bars. The line names the alarm. Turn the phone
  at half time: the light goes on where it was. Shortly after half time the text and the status bar icons turn black together.
- Let it run to the end: the alarm rings at its time, the ringing screen starts bright, and the sunrise is gone from `adb shell
  dumpsys activity activities`.
- Again, and tap "I’m up" after a minute, twice quickly: one ring, with "Solve this and the alarm won’t ring" and the sun. `adb
  shell dumpsys audio` shows one player with `USAGE_ALARM`. Solve it: nothing rings at the planned time, and a repeating alarm
  is set for its next day.
- Again, tap "I’m up" and run `kill_app` of `scripts/e2e-lib.sh` (T09) while it rings: the ring comes back. So it did count as
  one.
- Again, and delete all alarms under the open light with `ctl clear` (T09). Tap "I’m up": the screen closes and nothing rings.
  Once more without a tap: it closes two minutes after the planned time, and the display goes dark afterwards.
- With the phone in use, the notification comes as a banner; a tap on it does what T45 says.
- An emulator shows the colours, but not how much light a real display gives in a dark room. That is for the visit with the
  borrowed phone: item 6 of "For the borrowed phone" in `docs/plan/plan.md`.

Documents: only this brief. For T58 to collect: the sunrise shows time and alarm, and "I’m up".

Done when:

- All tests above are green, and each but the guards was seen to fail first.
- The pull request shows `sunrise_start`, `_middle`, `_end` and the turned ones from the first commit beside the new ones and
  the design's pictures.
- "I’m up" led to one ring with its challenge, and after solving it the planned time passed without a ring; the log lines of
  both are in the pull request.
- The screen closed by itself two minutes after the time of an alarm that was deleted meanwhile.
- `grep -n "Color(0x\|Color\.\(White\|Black\)\|Good morning" app/src/main/kotlin/com/ultimatealarm/app/wake/Sunrise*.kt` finds
  nothing.

Found on the way:
