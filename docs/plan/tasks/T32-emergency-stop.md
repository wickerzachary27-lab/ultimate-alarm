# T32 The emergency stop in the new look

Status: open · Wave: 5 · Depends on: T01, T12, T19, T25 · Size: large

Goal: The emergency stop fills while you hold it, asks its sum with the app's own keys, and the alarm is quieter from that moment. It works in every state
of a ring, and after 15 minutes one tap is enough, for a keyboard and a switch too.

Answers:
- U-57, U-76, U-104, U-112, U-141, U-142, U-144, V-09, V-26, V-31, E-47 (the emergency stop's half; the volume's half is done since T12).
- R-206, R-153, R-207.
- Partly: U-11 (the open question survives turning; the challenges are T22's, T26's, T27's and T38's).

Design:
- `docs/design/screens/`: `ringing-emergency-short-tap.png`, `ringing-emergency-holding.png`, `ringing-emergency-asking.png`, `ringing-emergency-wrong.png`,
  `ringing-emergency-after-15-min.png`, `turned-ringing-emergency-asking.png`, `large-text-small-phone-ringing-emergency-asking.png`. Everything in them
  that isn't the emergency stop is from T25 and T30; "2 left" is T51's.
- `docs/design/spec.md`: "Emergency stop", "Two ways out", "Motion" (hold for emergency stop), the paragraph "TalkBack" under "Ringing: what all challenges
  share". Page code: `math` with `ask` in `docs/design/assets/code/screens-ring.js`, `P.exits` in `ui.js`.
- ADR-061: the 15 minutes run on a clock that can't be set. ADR-057.

Decided here:
- (seen) While the question is open, the chain and the note are hidden, and "Back to the challenge" stands over the full width in place of both ways out.
  Snooze isn't offered there: one thing at a time.
- (seen) A wrong answer keeps the same sum. A new one would only make someone in panic start again.
- (seen) If the 15 minutes end while the question is open, "Emergency stop / Tap to stop the alarm" comes beside "Back to the challenge". Without it, the
  promise of one tap would fail exactly for the person who is already trying.
- (seen) The red cross or the tick stands in the box for 0.7 s. A key pressed meanwhile begins the next answer, as in Math.
- (heard) The alarm goes to 30 % once the hold is complete and with each key, and after 30 s without input back up as always. While it is still rising and
  lower than that, it stays lower.
- The button for one tap ignores touches in its first 0.4 s, but only when it takes the place of the button to hold: a short tap meant for that one must not
  stop the alarm. If the ring is already past 15 minutes as the screen opens, it works at once.
- One sum for each ring, drawn when the question first opens. "Back to the challenge" keeps it and empties the box.
- The time is counted in the process, not in the ring. Why, and what that leaves open, is in ADR-061. Don't store it with the ring: `elapsedRealtime` starts
  at zero after a restart, and a ring is carried on across restarts.
- A screen reader hears minutes, also in the last one ("wait 1 minute"), and never seconds. A name that changes every second would be read again and again.

Change:

1. `app/src/main/kotlin/com/ultimatealarm/app/ui/ringing/EmergencyStop.kt` (T25): all of it behind the same names. First commit, before that:
   `ringing_emergency_wrong` is recorded with today's dialog after one wrong answer, upright, turned and small, in the new
   `app/src/test/kotlin/com/ultimatealarm/app/ui/ringing/EmergencyStopScreenshotTest.kt`. The open question of today is there already as `ringing_emergency`
   (T16, T25) and needs no new picture. In the second commit that case goes from
   `app/src/test/kotlin/com/ultimatealarm/app/ui/ringing/RingingFrameScreenshotTest.kt`, with its three pictures; `ringing_emergency_asking` takes its
   place, and the pull request shows the two beside each other.

   **The button**, `EmergencyStop(state, onDone, modifier, enabled)`, tag `EMERGENCY_STOP` on it in both looks:

   | `state.left` | Part (T21) | First line | Second line | What happens |
   |---|---|---|---|---|
   | above zero | `HoldButton`, 3 s (`policy.longPress`) | "Hold 3 s for emergency stop", while touched and after letting go early "Keep holding" | "or just tap, in 15 min", tag `EMERGENCY_COUNTDOWN` | the question opens |
   | zero | `OutButton` | "Emergency stop" | "Tap to stop the alarm" | `onDone(ESCAPE_TIMEOUT)` |

   - The second line is `Durations.left` (T07): minutes, rounded up, and seconds only in the last minute. Compose it with `derivedStateOf`, so that it is
     drawn anew once a minute and not once a second. `countdown(left)` of T25 goes.
   - For a screen reader it is one stop with one name, `emergency_spoken` with the minutes rounded up, and the action of a long press; after 15 minutes an
     ordinary button. `HoldButton` has both from T21: give `spoken`. Enter and Space held for 3 s count as holding, and after 15 minutes Enter is a tap.
   - `onDone` for one tap is called for every tap. A second one does nothing, because RingEnd (T19) ignores it. No lock here: a lock that stays shut by
     mistake would take the last way out.

   **The question**, `EmergencyPlace(state, onDone, onInteract, challenge)`: while `state.asking` is false it draws `challenge()`. Otherwise it draws only
   this, and the challenge leaves the screen; its state stays in ChallengeRun (T22), and a camera is closed.

   - `FrameSlots(FrameLayout.KEYS, title = …, message = …, side = keys) { sum and box }` (T25).
   - Title "Solve this to stop the alarm" in `text24`, in LOW `text20Heavy`. Message: `Plain` "This will show in your statistics.", after a wrong answer
     `Wrong("Not right, try again", times)` until the next key; `times` goes up with each wrong answer, so that a screen reader says it every time.
   - The sum "7 + 5 =" in `text50`, in LOW `text36`, and beside it the box: at least 1.75 × 1.22 of the text size, corner 18, outline 3 dp in `ink`. With
     digits `main` and `mainInk` without an outline; wrong `error` and `errorInk`, turned by 9 degrees, with a round badge of 32 dp (`icon_cross`) at its
     top right corner; right `lit` and `litInk` with `icon_check`. With animations off it turns without moving. Tags: `EMERGENCY_QUESTION` on the sum,
     `EMERGENCY_ANSWER` on the box. The box says "Your answer: 12" or "Your answer: empty".
   - The sum reads from left to right in every language (`LayoutDirection.Ltr`), as the keys do.
   - Keys: `NumberKeys(submit = "Stop the alarm", ready = something is typed)` (T21). At most three digits. The button is found by `RingPartTags.SUBMIT`.
     Nothing carries `RingingTags.EMERGENCY_SUBMIT` any more; the tests of T16 that use it change to the other tag.
   - Right: `onDone(ESCAPE_LONG_PRESS)` at once, in the same call as the tap. The sound must not wait for the tick. Then the keys are off; if the screen is
     still there 2 s later, they work again, so that a command that was lost can be given once more.
   - Nothing in here calls `onDone` in any other case. "Stop the alarm" with an empty box does nothing.

   **The ways out**, `RingWaysOut(state, onDone, enabled, snooze)`: not asking: `TwoWaysOut(first = snooze, second = EmergencyStop)`. Asking: one
   `OutButton` "Back to the challenge" (`FrameTags.BACK`) over the full width; with `left` zero `TwoWaysOut(first = Back, second = EmergencyStop)`. Back
   closes the question and empties the box.

   **The state**, `rememberEmergency(…)`: `asking`, both numbers of the sum, what is typed and the count of wrong answers are in one `rememberSaveable`
   together with `ringStartedAt`. A saved value of another ring is thrown away, so a new ring always starts closed. `coversChallenge` equals `asking`.
   `EmergencyPlace` gives the state its `onInteract`; the completed hold calls it, then each key and Delete, and turning the phone doesn't.
   - The system's Back does nothing with the question open, as everywhere on this screen (RingingActivity).

   **The time.** A private object of the process keeps, for one `ringStartedAt`, how much had passed when the screen first saw this ring
   (`Duration.between(ringStartedAt, clock.instant())`, never below zero) and `elapsed()` at that moment. From then on: passed = the first value + what
   `elapsed` has gone on. `left` is renewed every second from that. `internal fun forgetEmergencyTime()` empties it, for tests.

2. `domain/src/main/kotlin/com/ultimatealarm/domain/challenge/EscapePolicy.kt`: one function more. The old ones stay as they are, because the plain screen
   after a crash (`PlainRingingActivity`, T02) uses them.

       /** What is left until one tap is enough, for a ring that has lasted [elapsed]. Never negative. */
       fun remaining(elapsed: Duration): Duration

3. New: `app/src/main/res/values/strings_emergency.xml`: `emergency_in` "or just tap, in %1$s" · `emergency_now` "Emergency stop" · `emergency_now_tap` "Tap
   to stop the alarm" · `emergency_title` "Solve this to stop the alarm" · `emergency_shows` "This will show in your statistics." · `emergency_sum` "%1$d +
   %2$d =" · `emergency_answer` "Your answer: %1$s" · `emergency_answer_empty` "Your answer: empty" · `emergency_submit` "Stop the alarm" · `emergency_back`
   "Back to the challenge" · `emergency_wrong` "Not right, try again" · `emergency_spoken`, a plural for the minutes: "Emergency stop. Double-tap and hold
   for 3 seconds, or wait %1$d minute and tap." and "… or wait %1$d minutes and tap."

**Is it there, and does it work?** In every state of a ring. The third column is the test that holds it.

| State | Emergency stop | Held by |
|---|---|---|
| The alarm is still being read | works as always; an open question stays when the alarm has been read | `itWorksInEveryState` with `locked = false, alarm = null`; the first picture itself is T43's |
| First challenge, next step of a chain, replacement | works; the first 0.4 s of a step ignore new touches (T25) | `itWorksInEveryState` |
| Solving for a snooze | works | `itWorksInEveryState` |
| No snooze left, or an alarm without snooze | works | `itWorksInEveryState` |
| Before the first unlock | works, and needs no unlock | `itWorksInEveryState` with `locked = true`; on the phone under "Check by hand" |
| A nap, a test | works | `itWorksInEveryState` with `NAP` and `TEST` |
| After a snooze that failed | works again: a new run keeps it (T25) | `theQuestionSurvivesANewRun`; RingEnd is T19's |
| A second alarm waits | stops the one in front; the next one sounds 2 s later and starts with its question closed | `aNewRingStartsClosed`; on the phone under "Check by hand" |
| After a crash | the plain screen has its own, with the old rules | T02's tests, not touched |
| The last right answer is given, the ring is ending | visible; T51 takes its reaction away, and T19 ignores it anyway | T19 |
| A hand or a pocket covers the phone during squats or shaking | no touch counts, at most 30 s long (T38) | `aCoveredPhoneReactsToNothing` of T25 |

If the builder has to stop in between: step 2 alone can be merged. Of step 1, only the whole.

Provides:
- The names and parameters in `EmergencyStop.kt` are those of T25, with one more at the end that only tests give:

      @Composable fun rememberEmergency(ringStartedAt: Instant, policy: EscapePolicy, clock: Clock, random: Random, elapsed: () -> Long = SystemClock::elapsedRealtime): EmergencyState

- `EscapePolicy.remaining(elapsed: Duration): Duration`.
- For T44 and T35: nothing new is stored. `DismissReason.ESCAPE_LONG_PRESS` and `ESCAPE_TIMEOUT` stay the two values, and a person reads "emergency stop"
  for both (`words_emergency_stop`, T07).
- For T51: while `state.asking` is true, `RingWaysOut` doesn't draw `snooze`.
- Tests of other tasks: `holdEmergencyStop()` of T16 opens the question, as before. The answer is typed with `RingPartTags.key(n)`.
- For the tests of T51 and T52, in `RingingScreenBehaviourTest.kt`, package `com.ultimatealarm.app.ui.ringing`; what it does stands under "Tests first":

      fun ComposeTestRule.pass(time: Duration)      // java.time.Duration; moves SystemClock and compose.mainClock together

Leave alone:
- `RingingScreen.kt`, `RingingFrame.kt`, `SnoozeButton.kt` (T25, T51): they already call what is here. `RingingService`, `RingEnd`, `VolumePolicy` (T12,
  T19).
- `PlainRingingActivity` and `strings_plain.xml` (T02). The emergency stop there has to work when everything here fails, so it shares no code with this one.
- "You used the emergency stop" after the ring: T52. Statistics: T35.

Tests first:

`domain/src/test/kotlin/com/ultimatealarm/domain/challenge/EscapePolicyTest.kt` (new):
- `whatIsLeftNeverGoesBelowZero`: 0 → 15 min, 14:59 → 1 s, 15:00 → zero, 3 h → zero, −5 min → 15 min. Fails today: the function isn't there.
- `theOldFunctionsStay`: `timeEscapeAvailable` and `remaining(start, now)` at 14:59 and 15:00. Guard for T02.

`app/src/test/kotlin/com/ultimatealarm/app/ui/ringing/RingingScreenBehaviourTest.kt`, with the helpers of T16 and `forgetEmergencyTime()` before each test.

First one helper more, beside those of T16. `rememberEmergency` counts with `SystemClock.elapsedRealtime()`. In Robolectric that clock stands still while
`compose.mainClock` moves, so the 15 minutes would never end in a test. **Don't give the app another clock because of that:** with the wall clock one tap
would be enough as soon as somebody sets the phone's clock forward (E-47).

    /** Lets [time] go by for the screen and for SystemClock. */
    fun ComposeTestRule.pass(time: Duration) {
        var left = time.toMillis()
        while (left > 0) {
            val step = minOf(left, 100L)
            ShadowSystemClock.advanceBy(Duration.ofMillis(step))
            mainClock.advanceTimeBy(step, ignoreFrameDuration = true)
            left -= step
        }
    }

SystemClock goes first, so that what the screen does once a second never sees an old time. Without `ignoreFrameDuration` each step would be rounded up to a
whole frame, and the two clocks would drift apart.

Three tests that are there change their steps. What they require stays:
- `afterFifteenMinutesOneTapEndsIt` (T16): the 4 s become `pass(5 s)`. The shake after the first tap runs ahead of the phone's clock by about 0.3 s, so the button changes at about 3.7 s and ignores touches for 0.4 s after that.
- `theScreenFollowsItsClock` (T16): at the start "06:30" and "or just tap, in 15 min"; after `pass(61 s)` "06:31" and "in 14 min". Clock and countdown both
  go on by themselves.
- The countdown with the phone in Arabic (T25, from `RingingControlsLayoutTest`): it reads the node `EMERGENCY_COUNTDOWN` in place of `countdown(left)`, and
  the digits are still 0 to 9.

New:
- `aShortTapSaysKeepHolding`: a tap of 100 ms: no question, nothing stopped, "Keep holding" is there; 2 600 ms later "Hold 3 s for emergency stop". Fails
  today: nothing changes. (V-26, V-31, R-153)
- `theButtonFillsAndKeepsItsPlace`: the bounds of EMERGENCY_STOP are the same before, after 1 500 ms of holding, and after letting go. Guard for V-09; what
  fills is in the picture.
- `theQuestionStandsInTheChallengesPlace`: after the hold there is no dialog, the title, the sum and the keys are there, QUESTION of the challenge isn't,
  and neither is SNOOZE. Fails today. (U-76, U-142, R-206)
- `aWrongAnswerSaysSoAndChangesNothingElse`: a wrong sum: `stopped` is empty, "Not right, try again" is there, the box is empty 800 ms later, the sum is the
  same; a second wrong answer has another content description; the next key takes the message away. Fails today: no text. (U-104, R-206)
- `theRightAnswerStopsOnceAndAtOnce`: `stopped` is `[ESCAPE_LONG_PRESS]` without the clock moving; a second tap on submit adds nothing; 2 100 ms later a
  right answer adds one more. (R-206)
- `anEmptyBoxStopsNothing`. Guard.
- `theHoldAndEachKeyCountAsInput`: `onInteract` 1 after the hold, 3 after two keys; a tap of 100 ms adds none; after `rig.recreate()` still 3. Fails today:
  0. (U-112, U-142, R-206)
- `oneTapIsEnoughAfterFifteenMinutes`: `rungFor` 15 min: one click gives `[ESCAPE_TIMEOUT]`; so does `OnClick` from semantics, and Enter with the focus on
  it; `OnLongClick` isn't there. 14 min 59 s: a click gives nothing. Fails today for semantics and Enter. (U-57, R-206)
- `theTapDoesNotComeTooEarly`: `rungFor` 14 min 59 s, `pass(100 ms)` until the button has changed. A finger down and up in the next 300 ms: nothing; 500 ms
  after the change: stopped.
- `theFifteenMinutesCanEndWhileTheQuestionIsOpen`: `rungFor` 14 min 57 s, hold, `pass(5 s)`: both buttons are there; the sum still stops it with
  ESCAPE_LONG_PRESS, the tap with ESCAPE_TIMEOUT.
- `changingTheClockDoesNotBringItCloser`: `rememberEmergency` with a clock that jumps 20 minutes ahead while `elapsed` goes on by 1 s: 14:59 left. One hour
  back: 14:59 as well. Then `rig.recreate()`: the same. Fails today: zero, and 75 minutes. (E-47, R-206)
- `theTimeIsInMinutesAndThenInSeconds`: "or just tap, in 15 min" at 0 and after `pass(30 s)`; with `rungFor` 14:00 "in 1 min", with 14:18 "in 42 s". Fails
  today: "14:30". (U-141)
- `aScreenReaderHearsOneSentence`: one node in the button, named "Emergency stop. Double-tap and hold for 3 seconds, or wait 15 minutes and tap.", after
  `pass(30 s)` the same name. `OnLongClick` opens the question at once. Fails today: three nodes. (U-144)
- `theOpenQuestionSurvivesTurning`: open, type 1, `rig.recreate(Shape.TURNED)`: open, the same sum, "1" in the box. Fails today. (U-11, R-206)
- `theQuestionSurvivesANewRun`: open, hand in another ChallengeRun: open with the same sum; Back shows the new run's first step. Guard.
- `aNewRingStartsClosed`: open, then a state with another `startedAt`: the challenge is there, 15 min are left.
- `backKeepsTheChallenge`: one of three sums solved, hold, Back: two sums are left.
- `itWorksInEveryState`: for each of `runOf(MATH)`, step 2 of `runOf(MATH, MEMORY)`, a replacement (`useBackup`), solving for a snooze, no snooze left,
  `alarm = null`, `locked = true`, `NAP`, `TEST`: hold, answer, `[ESCAPE_LONG_PRESS]`. And for each with `rungFor` 15 min: one tap. Guard. (R-206)
- `theWholeQuestionFits`: TURNED at 200 %, SMALL, 360 × 592 and 411 × 300 dp: sum, box, the submit key and Back can be reached; the two last ones without
  scrolling, except at 411 × 300 dp, where the keys scroll (T25). Fails today. (U-76, R-207)

`EmergencyStopScreenshotTest.kt`: `ringing_emergency_short_tap`, `ringing_emergency_holding` (after 2 s), `ringing_emergency_asking` (also `_turned`,
`_small`, `_unfolded`, `_tablet`, `_cobalt`, `_graphite`), `ringing_emergency_typed`, `ringing_emergency_wrong`, `ringing_emergency_after_15_min` (also
`_small`), `ringing_emergency_asking_after_15_min`.

Every picture that shows the emergency button is recorded anew and looked at; only its words may differ. Merge `main` in first. They are: in
`RingingFrameScreenshotTest.kt` `ringing_math`, `ringing_chain`, `ringing_chain_second`, `ringing_snooze_asks`, `ringing_chain_cobalt`, `_graphite`,
`_share` and `ringing_frame_*`, each in every shape it has; and those of T30 (`math_*`) and T31 (`phrase_*`, `memory_*`) that show the whole screen, if they
were merged before.

`app/src/androidTest/kotlin/com/ultimatealarm/app/RingingScreenFontScaleTest.kt`: the texts it looks for are the new ones; it still requires both buttons
whole at 200 %. `app/src/androidTest/kotlin/com/ultimatealarm/app/AlarmFiresTest.kt`, new `theEmergencyStopEndsARealRing`: a TEST ring, `RingingActivity` in
front, hold, one wrong answer: `RingingSession.isRinging` is true and T01's check hears the alarm; the right answer: within 2 s nothing rings, and the log
has `DISMISS_REQUEST reason=ESCAPE_LONG_PRESS`. It finds everything by tag.

Check by hand, beyond step 6 of `docs/prompts/4-build.md`:
- During a ring: hold, then `adb shell dumpsys audio | grep -A3 USAGE_ALARM` after 1 s: the volume has gone down, the player is still `started`. Leave the
  question alone for 35 s: it is loud again. A key: quieter again.
- During a ring: `adb shell cmd alarm set-time $(( ($(date +%s) + 1200) * 1000 ))`: the button still says about 15 min. Put the clock right again (`adb
  shell settings put global auto_time 1`).
- Wait out the 15 minutes once for real, with the screen on, and stop the alarm with one tap. Once more with `adb shell input keyevent 61` (Tab) until the
  button has its outline, then 66 (Enter).
- PIN set, restart, don't unlock, let it ring: hold, sum, silence. Nothing asks for the PIN.
- Two alarms one minute apart, the first left ringing: stop it. The second sounds after 2 s with its question closed, and the statistics later have one
  emergency stop.
- Hold for 2 s and turn the phone: nothing has opened. Open the question and turn the phone: it is still open.
- `uiautomator dump`: one node for the button, `long-clickable`, class `android.widget.Button`, after 15 minutes `clickable`.
- What TalkBack, Voice Access or a switch really does can't be shown on an emulator without those apps. The tree and the tests cover names and actions.
  Nobody can hear it before the visit with the borrowed phone; it belongs to the final demo after T58. Without it the risk is small, because a long press
  from a screen reader takes the same path as in the test.

Documents: this brief. For the pull request (T58): R-206 and ADR-061 are written already; twelve strings for `docs/STRINGS.md`; `docs/DEMO.md` where it
describes the emergency stop.

Done when:
- Every test above passes, each that says "Fails today" was seen failing, and the tests of T16 and T25 still require what they required.
- In `app/src/main` nothing calls `EscapePolicy.timeEscapeAvailable` or `remaining(ringStartedAt, now)` except `PlainRingingActivity`.
- The table "Is it there, and does it work?" is in the pull request with what was seen on the emulator for "before the first unlock", "a second alarm waits"
  and "the alarm is still being read".
- `scripts/emulator-e2e.sh` is green on API 26, 31, 34 and the newest.

Found on the way:
