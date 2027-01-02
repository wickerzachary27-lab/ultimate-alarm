# T25 The ringing screen in the new look: frame, clock, digits, two ways out

Status: open · Wave: 4 · Depends on: T02, T07, T14, T15, T16, T17, T18, T21, T22 · Size: large
T17 counts as built once its pull request is merged; its status stays `open` until the trial on a phone.

Goal: While the alarm rings, the time, the sleeping digits and the two ways out always stand in the same place, in every challenge, upright, turned and with
large text. The clock no longer stands still, and nothing says "Wake up!" any more.

Answers:
- V-01, V-02, V-21, V-22, V-27, V-28, U-10, U-32, U-67, U-84, U-150, U-152. V-22 and V-27 for what the frame writes itself; the texts of a challenge with
  its own task (T30, T31, T38, T39, T40), which takes `Look.type` and the centred title of the frame.
- R-154, R-155, R-201 (the chain never counts too far), R-207. M03, M04, M07.
- Partly: V-09, V-26, V-31 (the stop has its fixed place; how it fills and answers is T32's). E-16 (the buttons no longer jump after the last answer; that
  they don't react is T19's in the service and T51's on the screen). Q-19 (the digits rest; the rest is T57's).

Design:
- `docs/design/screens/ringing-chain-start.png` and `ringing-chain-second.png`. In them, "Submit", the sum and the keys are T30's, the camera part is T39's,
  "2 left" is T51's and "or just tap, in 15 min" is T32's. Everything else is from here.
- For the other arrangements, place and size only: `turned-ringing-math.png`, `turned-ringing-activity.png`, `turned-ringing-color-hunt.png`,
  `turned-ringing-phrase.png`, `ringing-shake-start.png`, `ringing-phrase-typing.png`, `large-text-small-phone-ringing-math.png`,
  `large-text-small-phone-ringing-color-hunt.png`.
- `docs/design/spec.md`: "Ringing: what all challenges share", "Shared parts" (Chain, Note while ringing, Two ways out), "Motion" (the alarm rings, a step
  is done, the minute changes). Page code: `docs/design/assets/code/ui.js` (`P.head`, `P.bigHead`, `P.stage`, `P.under`) and the `draw` functions in
  `screens-ring.js`.
- ADR-057 in `docs/DECISIONS.md`: the ways out belong to the ringing screen.

Decided here:
- (seen) Under 640 dp of height the strip and the scrolling middle come as with 200 % text. The keys and the ways out need 414 dp, so nothing else would fit
  on a phone of 360 × 640 dp.
- (seen) Under 96 dp the digits leave their stage and stand small beside the clock.
- (seen) On a window wider than 1 000 dp both columns together are 1 000 dp wide and stand in the middle.
- (seen) Until their own task comes, the eight old challenges stand as a dark block on the coloured ground. Nothing is released between waves 4 and 7.
- After the last right answer the solved challenge stays on the screen until the ring ends. Today it is taken away, and the two buttons jump up to where the
  keys were (E-16).
- The digits are described to a screen reader only in a chain ("1 of 2 done"). Within one challenge its own message says how many are left, and two
  different counts for one thing would confuse.
- The 0.4 s stop only touches that begin in them. A hold that is under way when a step ends goes on, and a screen reader's or switch's action always works,
  because nobody gives one by accident.
- Large text begins at 130 % (today 150 %): side by side the emergency stop would need four lines from there on.

Change: all code is in `app/src/main/kotlin/com/ultimatealarm/app/ui/ringing/`, package `com.ultimatealarm.app.ui.ringing`, unless a path says otherwise.

0. First commit, before anything changes: one more picture of today's screen in
   `app/src/test/kotlin/com/ultimatealarm/app/ui/ringing/RingingFrameScreenshotTest.kt`, `ringing_chain_second` (`runOf(MATH, MEMORY)`, the first solved
   with `answerMath()` until the second opens), upright, turned and small. The other pictures (`ringing_math`, `ringing_chain`, `ringing_snooze_asks`,
   `ringing_emergency`, each also `_turned` and `_small`) are there since T16. Then no old picture is missing for the comparison.

1. New: `RingingFrame.kt`. It places everything and paints the ground. It knows no alarm.
   - **The shape.** From the window without system bars and camera hole, but not without the keyboard, because a keyboard must not turn the arrangement
     over:

     | Shape | When |
     |---|---|
     | WIDE | at least 480 dp wide, and wider than high or under 480 dp high |
     | LOW | otherwise, if the font scale is at least 1.3 or the height is under 640 dp |
     | TALL | otherwise. From 600 dp width everything stands in one column of 600 dp in the middle |

   - **The places,** each list from top to bottom. "Under" is what the caller gives as `under`: chain and note. What is missing takes no room, except the
     message, which keeps its 40 dp.

     | | TALL | WIDE | LOW |
     |---|---|---|---|
     | KEYS | head, under, digits, title, message, task, side | left: head, under, digits 118 dp, title, message, task; right 392 dp: side | strip; scrolls: title, task, message, under, name; fixed: side |
     | MOVE | head, under, title, digits, task, message, offer | left 400 dp: head, under, digits; right: title, task, message, offer | strip; scrolls: under, title, task, message, offer, name |
     | CAMERA | strip 88 dp, under, title, task, message, side with all the height that is left, offer | left 452 dp: side in full height; right: strip 68 dp, under, title, task, message, offer | strip; scrolls: under, title, message, task, side, offer, name |
     | TYPING | strip 88 dp, under, message, task | left: clock and message in one row, under, task; right 400 dp: nothing else | clock and message in one row, task, under, name; no digits |

     In every one of the twelve, `waysOut` is the last thing: at the bottom of the window, in WIDE at the bottom of the left column for KEYS and of the right one for the others. In KEYS and TYPING an offer, if there is one, stands directly above it.
   - Head: 54 dp: the clock in `text36` on the left, the name in `text20Heavy` with at most two lines on the right, `reason` below it in `text16`, 8 dp
     above and 24 at the sides. Strip: clock and, in the 88 and 68 dp ones, the name below or beside it; the digits at the right, 172 × 84 dp (in WIDE 150 ×
     72, in LOW 128 × 62 in a strip of 64). `quietLeft` is T21's `QuieterBar` right after the clock. The title is in `text24`, centred; in CAMERA it starts
     at the left. The sides have 16 dp. Between name and task there are always at least 12 dp.
   - **When the height isn't enough,** in this order: the digits get smaller, down to 96 dp; then they stand in the head as in a strip; then `under` goes to
     the end of the middle and the middle scrolls. If even keys and ways out don't fit together (a window under about 420 dp high and under 480 wide), the
     keys scroll with the middle. The ways out never scroll and are never cut. Measure the parts, don't compute with their sizes: a long name or a font
     between 100 and 130 % changes them.
   - No column in WIDE is wider than 55 % of the window, so that a phone of 568 × 320 dp keeps room for both.
   - **Nothing is built anew when the arrangement changes.** Task, side, digits and ways out are each one `movableContentOf`. A challenge says only while it
     is drawn which layout it wants, so its first frame always stands in KEYS. Without this a camera would open twice, and a hold would break off.
   - Insets: `WindowInsets.safeDrawing` (bars, camera hole and keyboard together) around the content; the ground goes to the edges. Nobody inside adds
     insets.
   - Ground: `Look.colors.ground`. With `FrameGround.NEUTRAL` everything except the strip is wrapped in `LookTheme(Look.set, LookGround.NEUTRAL)` (T04) and
     painted in its `ground`, the ways out too.
   - Order for a screen reader: clock and name, chain, note, title, message, task, side, offer, snooze, emergency stop; set with traversal groups, because
     in WIDE the eye goes another way.
   - **`FrameSlots`** is the one call of a challenge. It hands everything except `task` to the `FrameControl` it finds, in a `DisposableEffect`, and takes
     back only its own values when it leaves, because the next challenge is there before the old one is gone. Without a frame (one challenge alone in a
     picture) it draws title, message, task and side in a column.
   - **`FrameOffer`** draws nothing where it is called. While at least one call is there, the frame shows one `SmallButton` (T13), outlined, over the full
     width, "Do Math instead". A tap calls the newest `onTake`. `FrameControl.offers` is the number of calls that are there. T51 asks it.
   - `ignoresTouch = true`: a layer over the whole frame takes every touch in `PointerEventPass.Initial`, and `waysOut` is told `enabled = false` through
     `LocalFrameControl`, so that a hold under way empties too. It is the only case in which a challenge can touch the ways out; T38 gives it an end of its
     own.
   - **The 0.4 s:** a modifier around `waysOut` swallows, in the Initial pass, each finger that comes down in the 400 ms after `key` or `fresh` has changed,
     until it is lifted. `key` is a parameter of `RingingFrame` (see 4). Nothing is swallowed after the first picture of a ring. Compare the keys while
     composing and don't wait for an effect, or the first frame is open.

2. New: `EmergencyStop.kt`. `EscapeButton` and `EscapeMathDialog` of today's RingingScreen move here with what they do; T32 rewrites this file and no other.
   - Look: outline 2 dp in `edge`, corner 24, "Hold 3 s for emergency stop" in `text16Heavy`, below it "or tap in 14:59" in `text16`. The bar while holding
     lies on the lower edge of the button, so that it doesn't grow.
   - The dialog and its texts stay as they are, inside `UltimateAlarmTheme(dark = true)`. `internal fun countdown(left: Duration): String` comes from
     `RingingControlsLayout`. `coversChallenge` is always false.
   - `EmergencyState.left` is renewed once a second from `clock`. `RingWaysOut` puts both into T21's `TwoWaysOut`, stacked from font scale 1.3 and in a
     column under 300 dp.

3. New: `SnoozeButton.kt`. `SnoozeState.of(alarm, solvingForSnooze)`: null without an alarm, if `alarm.snooze.canSnooze(alarm.snoozeCount)` is false, or
   while someone solves for a snooze; otherwise `Ready(minutes = nextLength, left = snoozes that are left, solveFirst = challengeToSnooze)`. The two other
   states are drawn by T51; until then `of` never gives them. Look: T21's `OutButton`, "Snooze 10 min", with `solveFirst` the second line "solve first".
   `left` and `hold` aren't drawn yet.

4. Change: `RingingScreen.kt`. Name and parameters stay. It loses its drawing, and keeps what it does for the chain (ADR-036: `chain.advance(step)` counts a
   step once; `stepIndex` follows the chain every second).
   - `now` comes from `clock` once a second and is read by everything that shows a time. Clock: `rememberTimes(clock).at(now)` (T07).
   - One `rememberDigits(clock.digits, CrowdPose.RINGING, done, between, moves)` (T15). `done` is `chain.overall(run.stateOf(stepIndex).progress)`, or
     `chain.overall(0f)` while the emergency question covers the challenge; `between` in Shake and Activity; `moves = false` on the neutral ground. One more
     in `stateOf(step).failures`, or another `Message.Wrong` in the frame while the question covers the challenge: `mistake()`. In MOVE each rise of
     `progress`: `rep()`.
   - `Digits(…)` is called in one place, in the lambda `digits` of the frame: `least = DIGITS_RING` in MOVE, otherwise `DIGITS_PAGE`; `spoken` =
     `ring_digits_done` in a chain, otherwise null; `lively` is true from the moment `run.challenge(0)` (T22) isn't null, and stays true for this ring
     (T17).
   - `under`, left out while `emergency.coversChallenge`: `ChainBar(names, stepIndex, share = progress)` (T21) with `Names.challenge(type)` (T07), then at
     most one `NotePlate`: why another challenge stands here, or that the phone hasn't been unlocked (both with today's sentence, tag `RingingTags.NOTE`),
     or "Complete the challenge to snooze" with `icon_snooze`. Their new words are T43's and T51's.
   - `RingingFrame(key = Triple(run, stepIndex, emergency.coversChallenge), …) { EmergencyPlace(…) { ChallengeHost(…) } }`. The step that is shown is at
     most the last one, so the last challenge stays and the chain never says "3 of 2".
   - **A challenge that doesn't call `FrameSlots` yet** has light text in Material's dark colours. `private fun OldPlate` stands around every
     `ChallengeHost`: `UltimateAlarmTheme(dark = true)`, and while the frame has no slots a plate behind it in `Look.colors.pad`, corner 26, with
     `LocalContentColor` from `onBackground`, otherwise no plate and `ink`. It is always there and only its colours change, because a wrapper that comes and
     goes would build the challenge anew. Read whether there are slots while drawing, then not even the first frame shows a plate that isn't wanted. T58
     deletes it.
   - `Modifier.semantics { paneTitle = … }` on the frame: "Alarm ringing: Work", without a name "Alarm ringing". T43 gives the window this title and takes
     the line out.
   - Snooze does what it does today: `onInteract()`, then either `snoozeMode = true` here and in `run`, or `onSnoozeNoChallenge()`.
   - **A new ChallengeRun starts the challenge anew, not the screen.** It comes when the alarm has been read late (T43, T36) and after a snooze that failed
     (T19). Today `RingingRoot` builds everything anew for it (`key(run)`). Now only what belongs to the challenge does: `stepIndex`, `snoozeMode` and
     `EmergencyPlace`'s challenge use `remember(run)` and `key(run)`. `rememberEmergency`, the digits and the frame stand outside, so a hold that is under
     way and an open question go on.
   - **A new ring starts all of it anew.** When a second alarm follows in the same screen, its digits must tumble like the first one's. So
     `rememberDigits(…)` and the `lively` above stand in `key(state.alarmId, state.startedAt)`, and never in a key with the run: a changed challenge is no
     new ring. `eventId` is no part of the key, because it comes later in the same ring. `rememberEmergency` throws away what belongs to another
     `ringStartedAt` by itself.

5. Change: `RingingRoot.kt`. `LookTheme(rememberChosenLook(), LookGround.RINGING)` (T04, T18) in place of `RingingTheme`, and `BarIcons()` (T14) inside it.
   The private function `TrialPlace` and its one call go (T17). Parameters stay.

6. Change: `app/src/main/kotlin/com/ultimatealarm/app/ring/RingingActivity.kt`, in `onCreate` only: `enableEdgeToEdge()` before `super.onCreate`, and
   `window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)`. Without them the ground ends below the status bar up to Android 14, and
   Android 10 and older never say how high the keyboard is, which would leave the ways out under it in Type a phrase.

7. New: `app/src/main/res/values/strings_ringing.xml`: `ring_screen` "Alarm ringing: %1$s" · `ring_screen_no_name` "Alarm ringing" · `ring_digits_done`
   "%1$d of %2$d done" · `ring_offer` "Do %1$s instead" · `ring_emergency_hold` "Hold 3 s for emergency stop" · `ring_snooze` "Snooze %1$d min" (no-break
   space before "min") · `ring_solve_first` "solve first".

8. Delete: `RingingControlsLayout.kt` and `app/src/test/kotlin/com/ultimatealarm/app/ui/ringing/RingingControlsLayoutTest.kt`. Its five cases move (see the
   tests).

If the builder has to stop in between: steps 1 to 3 can be merged without 4 to 8, because nothing calls them; 4 to 8 only together.

Provides:

    // RingingFrame.kt. A challenge: T30, T31, T32, T38, T39, T40
    @Composable fun FrameSlots(layout: FrameLayout, message: Message? = null, ground: FrameGround = FrameGround.COLOUR, ignoresTouch: Boolean = false,
        fresh: Any? = null, largeMessage: Boolean = false, title: (@Composable () -> Unit)? = null, side: (@Composable () -> Unit)? = null, task: @Composable () -> Unit)
    enum class FrameLayout { KEYS, MOVE, CAMERA, TYPING };  enum class FrameGround { COLOUR, NEUTRAL }
    @Composable fun FrameOffer(replacement: ChallengeType, onTake: () -> Unit)                        // T39, T40, T51
    enum class FrameShape { TALL, WIDE, LOW };  val LocalFrameShape: ProvidableCompositionLocal<FrameShape>     // T31, T39, T40
    // the screen: T43, T51, T57
    @Composable fun RingingFrame(header: FrameHeader, digits: @Composable (DigitsPlace, Modifier) -> Unit, waysOut: @Composable () -> Unit, modifier: Modifier = Modifier,
        key: Any? = null, control: FrameControl = rememberFrameControl(), under: @Composable () -> Unit = {}, task: @Composable () -> Unit)
    data class FrameHeader(val clock: ClockText, val name: String?, val reason: String? = null, val quietLeft: Duration? = null, val louder: Boolean = false)
    enum class DigitsPlace { STAGE, STRIP }                                 // not called where there are no digits
    @Stable class FrameControl { val layout: FrameLayout; val ground: FrameGround; val offers: Int; val ignoresTouch: Boolean; val message: Message? }
    @Composable fun rememberFrameControl(): FrameControl;  val LocalFrameControl: ProvidableCompositionLocal<FrameControl?>        // null outside a frame
    object FrameTags { const val CLOCK = "frame_clock"; const val NAME = "frame_name"; const val DIGITS = "frame_digits"; const val OFFER = "frame_offer"; const val BACK = "frame_back" }
    // EmergencyStop.kt: T32
    @Stable class EmergencyState { val asking: Boolean; val coversChallenge: Boolean; val left: Duration }          // left ZERO: one tap stops
    @Composable fun rememberEmergency(ringStartedAt: Instant, policy: EscapePolicy, clock: Clock, random: Random): EmergencyState      // one for each ring, also across a new run
    @Composable fun EmergencyStop(state: EmergencyState, onDone: (DismissReason) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true)
    @Composable fun EmergencyPlace(state: EmergencyState, onDone: (DismissReason) -> Unit, onInteract: () -> Unit, challenge: @Composable () -> Unit)
    @Composable fun RingWaysOut(state: EmergencyState, onDone: (DismissReason) -> Unit, enabled: Boolean = true, snooze: (@Composable (Modifier) -> Unit)?)
    // SnoozeButton.kt: T51
    sealed interface SnoozeState { data class Ready(val minutes: Int, val left: Int, val solveFirst: Boolean = false, val hold: Boolean = false) : SnoozeState
        data object SolvingForSnooze : SnoozeState;  data object NoneLeft : SnoozeState
        companion object { fun of(alarm: Alarm?, solvingForSnooze: Boolean): SnoozeState? } }
    @Composable fun SnoozeButton(state: SnoozeState, onSnooze: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true)

- A `side` uses `fillMaxSize()` in CAMERA, in TALL and WIDE (TALL from 600 dp width: at most 400 dp high), and has a height of its own in LOW. It gets at
  least 200 dp; below that the middle scrolls.
- The message stands at 20 sp in the middle, with `largeMessage` at 24 sp, in CAMERA at 16 sp from the left (`MessageSize` of T21). `louder` and `quietLeft`
  are drawn here and filled by T51; `louder` puts `Message.Louder` in the place of a Plain, a Hint or none.
- `reason` is filled by T43. Every later task keeps the tags of `RingingTags` (T16, T22) on what it redraws.

Leave alone:
- How the emergency stop looks, fills and asks, and its words: T32. "2 left", "No snoozes left", "Switch it off instead", the offer after two minutes,
  holding to snooze: T51.
- The eight challenges, their keys and their colours: T30, T31, T38, T39, T40. Reasons, notes and the moment before the alarm is read: T43. 3D: T57. What
  comes after the ring: T52.
- `RingingTheme.kt`: nothing on the ringing screen uses it any more; its test stays until T58 deletes both. `PlainRingingActivity` (T02) has nothing of this
  and never changes.

Tests first: in `app/src/test/kotlin/com/ultimatealarm/app/ui/ringing/`. "Filler" is a coloured box with `FrameSlots`, 2 000 dp high where it says so. Every
test of T16 stays; where a second tap follows a new step, 500 ms are put between, and what a test requires doesn't change.

`RingingScreenBehaviourTest.kt`, new cases:
- `theWaysOutStandInTheSamePlaceInEveryLayout`: the frame with filler in KEYS, MOVE, CAMERA and TYPING, upright and small: the bounds of SNOOZE and
  EMERGENCY_STOP are equal in all four. (R-154, U-32) Fails today: there is one column, and no frame.
- `theWaysOutAreWholeInEveryShape`: each of the four layouts with 2 000 dp of filler in `Shape.ALL`, in TURNED at 200 %, and in 360 × 592, 568 × 320 and 411
  × 300 dp: both lie inside the window without scrolling and are at least 48 dp high. (R-154, U-10, U-84, V-01, V-21)
- `theWaysOutStandAboveTheKeyboard`: TYPING; the view gets `WindowInsetsCompat` with 300 dp of `ime()`: both end above it, and the shape is the same as
  before. (R-154)
- `aCameraHoleAtTheSideCoversNothing`: TURNED with a `displayCutout()` of 52 dp at the left: no button, key or text starts left of 52 dp. Fails today at 16
  dp. (U-152)
- `theWaysOutWorkWithoutAChallenge`: `RingingFrame` with a task that draws nothing: a tap on Snooze counts once, holding the stop opens the question.
  (R-154, second sentence)
- `aTapMeantForTheLastStepDoesNothing`: `runOf(MATH, MATH)`, `answerMath()`, at once a tap on SNOOZE: 0; 450 ms later: 1. The same with a hold of the
  emergency stop that begins at once. Fails today: 1 at once. (R-155, U-32)
- `theChallengeItselfReactsAtOnce`: the same, but `key(1)` right after the step: the digit is there. Guard: nobody puts the 0.4 s around everything. (R-155,
  last sentence)
- `aHoldUnderWayGoesOnWhenAStepEnds`: finger on the stop, the step is reported as solved after 1 s, 2 100 ms more: the question is open. Guard.
- `theClockMovesOn`: 06:30, then 60 s on the compose clock: "06:31", and the digits say so. Fails today. (U-67)
- `theChainNeverCountsTooFar`: after the last step of two the chain says "2 of 2", and the last challenge is still there. Fails today with "3 of 2". (U-150,
  R-201)
- `theDigitsSayHowFarTheChainIs`: after the first of two: "1 of 2 done". With one challenge the digits have no description. Fails today. (V-02)
- `aCoveredPhoneReactsToNothing`: filler with `ignoresTouch = true`: tap on Snooze and hold on the stop: nothing; a hold under way empties; with false both
  work again. (ADR-057)
- `aNewRunKeepsTheEmergencyStop`: hold for 2 s, hand in another ChallengeRun, hold for 1 100 ms more: the question is open. With an open question: it stays
  open, and behind it stands the first step of the new run. Fails today. (R-154)
- `aNewRunKeepsTheDigitsAndANewRingTumbles`: 2 500 ms after the start, when the digits rest, hand in another ChallengeRun: the next three pictures of the
  digits' place are equal. Then a state with another `alarmId` and `startedAt`: 100 ms and 300 ms later the pictures differ, and 2 500 ms later the digits
  rest again. Compare with `captureToImage()` of `FrameTags.DIGITS`. Fails today: there are no digits. (M03)
- `aNewArrangementBuildsNothingAnew`: filler that counts how often it is created, changing from KEYS to CAMERA: once. Guard for `movableContentOf`.
- `twoOffersAreOneButton`: two `FrameOffer` calls: one node with OFFER; a tap calls one of them; `offers` is 2, and 0 once both are gone.
- `theScreenHasAName`: pane title "Alarm ringing: Work", and "Alarm ringing" without a name. "Wake up!" is nowhere.
- From `RingingControlsLayoutTest`: both at least 48 dp high at 100, 130, 150 and 200 %; side by side at 100 and 115 %, one above the other from 130 % (new
  limit, see "Decided here"); the countdown has the digits 0 to 9 with the phone in Arabic (`countdown`).

`RingingThemeTest.kt`: the case of today stays. New `theOldChallengesKeepLightTextOnADarkPlate`: inside `OldPlate` without slots the content colour is
`onBackground`, and with slots it is `ink`; the content is created once. New `textWithoutAColourIsReadableInEverySet`: for each `LookSet`,
`LocalContentColor` inside `RingingFrame` is that set's `ink`, and on the neutral ground that of NEUTRAL.

`RingingFrameScreenshotTest.kt`: the pictures of T16 and of step 0 are recorded anew. New, with filler and the filler's name written on it:
`ringing_frame_move`, `ringing_frame_camera`, `ringing_frame_typing`, each upright, `_turned`, `_small`, `_unfolded`, `_tablet`; `ringing_chain_cobalt` and
`ringing_chain_graphite`; `ringing_chain_share`, Math and Memory after the first sum, so that the first segment is partly full.

On the device, `app/src/androidTest/kotlin/com/ultimatealarm/app/`: `RingingScreenFontScaleTest.kt` drops its `performScrollTo`, because nothing has to be
scrolled to any more; it requires the same. `ChainStepOnceTest.kt`: what it requires stays; only what it reads of the chain changes, if it reads it.

Check by hand, beyond step 6 of `docs/prompts/4-build.md`:
- API 26, 34 and the newest: the ground reaches behind both bars, the icons of the status bar are dark on all three colours, and with Type a phrase the two
  ways out stand above the keyboard, upright and turned.
- Newest: `adb shell cmd overlay enable com.android.internal.display.cutout.emulation.tall`, then turned both ways: nothing under the hole. Switch it off
  again.
- A chain of Math and Color Hunt: compare with the two design pictures (place of clock, name, chain, digits, ways out). Turn the phone while holding the
  emergency stop: the hold is gone, the alarm sounds, and it can be held again.
- Two alarms one minute apart, the first left ringing: both ways out work for the first, and 2 s after it ends the second rings with its own name.
- The digits rest: ring, wait 5 s, `adb shell dumpsys gfxinfo com.ultimatealarm.app.debug reset`, leave it alone for 60 s, read "Total frames rendered": at
  most 90 (Q-19).
- `uiautomator dump`: the order of the texts is the one under 1.

Documents: this brief. For the pull request (T58): R-201, R-206 and R-207 as far as they name today's column; the seven strings for `docs/STRINGS.md`;
`RingingControlsLayout` is gone from the code.

Done when:
- Every test above passes, every test of T16 passes with what it required before, and each new one that isn't called a guard was seen failing.
- No challenge file, no file in `ring/` except the two lines in `RingingActivity.kt`, and no file of `:domain` has changed.
- `RingingControlsLayout` and `TrialPlace` are nowhere in `app/src`.
- On the emulator with API 26, 31, 34 and the newest, `scripts/emulator-e2e.sh` is green, with the alarm heard until the last right answer.
- The pull request shows the old and the new pictures side by side, and the number of frames in an untouched minute.

Found on the way:
