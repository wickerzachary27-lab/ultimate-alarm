# T21 Shared parts for the ringing screen

Status: open · Wave: 3 · Depends on: T13, T14 · Size: large

Goal: Nothing to see yet. The number keys, the message line, the hold button, the two ways out and the progress of the ringing screen exist once, so that
T25 and every challenge after it put the same parts in the same place.

Answers:
- R-153, all of it, for the part; T32 and T51 use it for the emergency stop and for snooze.
- Partly: V-09, V-26, V-31 (the button that fills and answers a short tap; on the screen with T32). V-10 (one line with three looks; in the camera
  challenges with T39 and T40). U-71 (keys from left to right in every language; in Math with T30). A-20 (one status line; the rest is T13, T14, T58).

Design:
- `docs/design/spec.md`: "Shared parts" (Chain, Note while ringing, Quieter while you work, Number keys, Message while ringing, Two ways out, Progress),
  "Two ways out" below that table, "Motion" (hold, short tap, number key), "Type", "Space and shape".
- Pictures in `docs/design/screens/`, for the look of single parts: `ringing-math-typed.png`, `ringing-math-right.png`, `ringing-math-wrong.png`,
  `ringing-emergency-holding.png`, `ringing-emergency-short-tap.png`, `ringing-chain-second.png`, `ringing-snooze-failed.png`,
  `ringing-math-getting-louder.png`, `ringing-activity-squats-nearly-done.png`, `large-text-small-phone-ringing-math.png`, `turned-ringing-math.png`.
- Page code with the exact sizes: `docs/design/assets/code/look.css` (`.keys`, `.submit`, `.say`, `.exits`, `.chain`, `.note`, `.calm`, `.track`), `ui.js`
  (`P.keys`, `P.say`, `P.exits`, `P.calm`, `P.under`).

Decided here:
- (seen) Every early release moves the button 5 dp and says "Keep holding" for 2.5 s, not only a press under 0.6 s. One rule is easier to learn, and someone
  who lets go after 2.5 s needs the words most.
- (seen) The finger may leave the button by 24 dp while it holds. A thumb rolls during 3 s; at 0 dp a hold that was meant would fail, and without a limit a
  finger that slides away would still stop the alarm.
- A hold is measured with the frames that are really drawn, not with `Animatable` and not with the phone's clock. With "Remove animations" an `Animatable`
  is at its end at once: one touch would open the emergency stop. The phone's clock can be set.
- With a keyboard the pad is one stop of its own before its keys. On the pad, Enter submits; on a key, Enter presses that key. Otherwise Enter after "39"
  would type the key that happens to have the focus.
- The bar of `QuieterBar` has no clock of its own. It draws the time it is given, so the caller (T51) decides once a second, and nothing differs with
  animations off.
- Turned means `Look.window.low` (T04, under 480 dp high), large text means a font scale from 1.3. A tablet on its side has the height for the full sizes.

Change: everything is new. Package `com.ultimatealarm.app.ui.ringing.parts`, folder `app/src/main/kotlin/com/ultimatealarm/app/ui/ringing/parts/`. Colours,
type and corners come from `Look` (T04), icons are `R.drawable.icon_…` (T04). `Duration` is `java.time.Duration`. No part knows an alarm, a challenge, the
ringing session or a setting; no part vibrates, because nothing may add a vibration to a ringing alarm. Each part takes its width from its parent.

`NumberKeys.kt`
- `NumberKeys(onDigit, onDelete, onSubmit, modifier, submit, ready, enabled)`: a pad of 3 × 4 keys, at most `Look.sizes.keys` (360 dp) wide and centred, on
  `pad` with `padInk`, corner `Look.shapes.keys` (34). Rows 1 2 3, 4 5 6, 7 8 9, then empty, 0, Delete (`icon_erase`, 32 dp). The submit button stands 10 dp
  below: 68 dp high, corner 26, 24 sp, as wide as the pad. Turned: 6 dp below, 56 dp high, corner 22, 20 sp.
- From font scale 1.3: keys 49 dp high, no button below; the empty place at the bottom left is the ✓ key (`icon_check`, 34 dp), whose top right corner is 22
  dp.
- Each digit and Delete is a `KeyButton` (T13) with the height from here; it brings the `hot` flash and the focus outline. The ✓ key and the submit button
  are made with `Modifier.lookTap` (T13), because `KeyButton` has no colours of its own.
- Submit and ✓: `idle` with `idleInk` while `ready` is false, and then they are disabled for touch and screen reader. With `ready`: `lit` with `litInk`, the
  button also with an outline of 3 dp in `ink`.
- `submit = null`: no button and no ✓ key, also with large text.
- `enabled = false` (an answer is being marked): every key looks the same and does nothing.
- The pad sits in `CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr)`, so it is 1 2 3 from left to right in Hebrew and Arabic too.
- Keyboard: the column has `Modifier.focusTarget()` (not `focusable()`, which would be an empty stop for a screen reader), an outline of 3 dp in `ink` while
  it has the focus itself, and `onPreviewKeyEvent` for key-down of 0 to 9, NumPad0 to NumPad9 and Backspace. These work with the focus on the pad or on any
  key in it. Enter and NumPadEnter submit only if the pad itself has the focus and `ready` is true. A held key that repeats counts once
  (`nativeKeyEvent.repeatCount == 0`), except Backspace.
- It reports one call for each tap and holds no text. What a second quick tap on submit means is the caller's business.

`MessageLine.kt`
- `Message` and `MessageLine(message, modifier, size)` as under "Provides". At least 40 dp high, padding 6 × 14 dp, corner 16 (`Look.shapes.message`), icon
  22 dp, 8 dp to the text, as wide as its content and at most as wide as the parent.
- Plain: no icon, no plate. Hint: `icon_hint`, no plate. Wrong: `icon_cross` on `error` with `errorInk`. Right: `icon_check` on `lit` with `litInk` and an
  outline of 3 dp in `ink`. Quieter: `icon_quiet`, Louder: `icon_sound`, both without a plate.
- NORMAL: 20 sp 800, centred. LARGE: 24 sp, centred. SMALL: 16 sp 800, from the left, as beside a camera picture; a hint has no padding at its left.
- `null` draws nothing and keeps the 40 dp, so that the task and the keys don't jump when a message comes.
- It is a polite live region: a new text is spoken once. A live region speaks only when the text changes, so for the same `Wrong` again the caller raises
  `times`; for an odd `times` the spoken text (`contentDescription`) gets a zero-width space at its end.

`HoldButton.kt`
- Look: outline 2 dp in `edge`, corner 24, padding 6 × 12 dp, text in the middle: first line 16 sp 800, second line 16 sp 500, line height 1.25 (1.12 from
  font scale 1.3).
- While held, a second layer with the same words lies on top: `ink` with the text in `ground`, cut off at the share of `hold` that has passed, from the
  left. It has no semantics of its own. The first line says "Keep holding" from the first moment of the touch until the end, so a touch shows at once.
- States, with one finger:

  | State | Ends with | Then |
  |---|---|---|
  | at rest | a finger goes down on it (not consumed by someone else) | holding, `onHolding(true)` |
  | holding | `hold` has passed | `onDone()` once, `onHolding(false)`, empty; done until the finger is up |
  | holding | finger up, touch cancelled, or more than 24 dp outside | `onHolding(false)`, empty, "Keep holding" for 2.5 s and the 5 dp to the left and right within 0.3 s |
  | holding | `enabled` turns false, or the button leaves the screen | `onHolding(false)`, empty, no words, no `onDone` |
  | "Keep holding" | a new touch | holding; the 2.5 s are forgotten |

  Further fingers change nothing. After `onDone` the finger that still lies there does nothing more.
- Time: a loop with `withFrameMillis` that starts at the touch and adds up. With `LocalMotion` (T04) false only the 5 dp are left out; filling goes on,
  because it shows time.
- Keyboard: it can have the focus (3 dp outline in `ink`). Enter, NumPadEnter or Space down starts the hold, the same key up ends it; repeats are ignored;
  losing the focus ends it.
- Screen reader and switches: one node with `Role.Button`, `contentDescription = spoken` (or both lines), a long-click action that calls `onDone()` at once,
  and while the words are shown `stateDescription` "Keep holding". It has no click action: a double tap is then a short touch and says "Keep holding". With
  `spoken` the inner texts have no semantics.
- `enabled = false`: looks the same, reacts to nothing, `disabled()` for a screen reader.

`TwoWaysOut.kt`
- `TwoWaysOut(first, second, modifier, stacked)`. Side by side: padding 8 dp above, 4 below, 16 at the sides, 10 between; both at least 76 dp high and
  equally high (`IntrinsicSize.Min`), so 88 dp in all. Turned 6 above, 2 below, buttons 70, so 78 in all. `first` has 142 dp, and more if its longest word
  needs it; `second` takes the rest.
- Stacked: each over the full width, `first` above `second`, each at least 48 dp high, 6 dp between, padding 6 above, 2 below, 12 at the sides.
- `first = null`: side by side its 142 dp stay empty and `second` stands where it always stands. Stacked: `second` alone.
- `OutButton`: the same look as `HoldButton` without holding, made with `lookTap` (97 % while pressed). `enabled = false` as there.

`ChainBar.kt`: a row of one segment for each name, 10 dp high, corner 5, 6 dp apart, outline 2 dp in `ink`; finished ones filled with `ink`, the current one
filled by `share` from the left. Below it "1 of 2: Math" in 16 sp 800, then ", then Color Hunt" in 16 sp 500, in one text that may wrap. Padding 6 above, 2
below, 24 at the sides. `index` is limited to the last step. One name: it draws nothing. One stop for a screen reader: "Challenge 1 of 2: Math, then Color
Hunt".

`NotePlate.kt`: `soft` with `ink`, corner 16, 8 dp above it, 16 at the sides, padding 8 × 14, icon 24 dp, 10 dp to the text, 16 sp 700. `strong`: `error`
with `errorInk`. A polite live region.

`QuieterBar.kt`: `icon_quiet` 22 dp, 6 dp, then a bar of 48 × 10 dp, corner 5, outline 2 dp in `ink`, filled with `ink` from the left. The fill is `left` ÷
10 s, at most 1. `null` draws nothing. Spoken: "Quieter while you work".

`StepSegments.kt`: `segments` bars, 26 dp high, corner 13, 8 dp apart, outline 3 dp in `ink`. `share` fills them one after another from the left: with four
segments and 0.6 the first two are full, the third is 40 % full. A share outside 0 to 1 is limited. Spoken: "3 of 15".

`app/src/main/res/values/strings_ring_parts.xml` (new): `ring_key_delete` "Delete" · `ring_key_submit` "Submit" · `ring_keep_holding` "Keep holding" ·
`ring_quieter` "Quieter while you work" · `ring_louder` "Getting louder" · `ring_chain_now` "%1$d of %2$d: %3$s" · `ring_chain_then` ", then %1$s" ·
`ring_chain_spoken` "Challenge %1$d of %2$d: %3$s" · `ring_segments_spoken` "%1$d of %2$d".

Provides:

    // NumberKeys.kt: T30, T32, T41 (the editor's own keys, submit = null)
    @Composable fun NumberKeys(
        onDigit: (Int) -> Unit, onDelete: () -> Unit, onSubmit: () -> Unit, modifier: Modifier = Modifier,
        submit: String? = stringResource(R.string.ring_key_submit), ready: Boolean = false, enabled: Boolean = true)
    object RingPartTags {
        fun key(n: Int) = "ring_key_$n";  const val DELETE = "ring_key_delete";  const val SUBMIT = "ring_key_submit"     // the button or the ✓ key
        const val MESSAGE = "ring_message";  const val CHAIN = "ring_chain";  const val NOTE = "ring_note_plate";  const val QUIETER = "ring_quieter" }
    // MessageLine.kt: only the frame (T25) draws it; challenges hand over a Message
    sealed interface Message { val text: String
        data class Plain(override val text: String) : Message;  data class Hint(override val text: String) : Message
        data class Wrong(override val text: String, val times: Int = 0) : Message;  data class Right(override val text: String) : Message
        data class Quieter(override val text: String) : Message;  data class Louder(override val text: String) : Message }
    enum class MessageSize { SMALL, NORMAL, LARGE }
    @Composable fun MessageLine(message: Message?, modifier: Modifier = Modifier, size: MessageSize = MessageSize.NORMAL)
    // HoldButton.kt: T32 (3 s), T51 (1 s)
    @Composable fun HoldButton(text: String, hold: Duration, onDone: () -> Unit, modifier: Modifier = Modifier,
        second: String? = null, spoken: String? = null, enabled: Boolean = true, onHolding: (Boolean) -> Unit = {})
    // TwoWaysOut.kt: T25, T32, T51
    @Composable fun TwoWaysOut(first: (@Composable (Modifier) -> Unit)?, second: @Composable (Modifier) -> Unit,
        modifier: Modifier = Modifier, stacked: Boolean = LocalDensity.current.fontScale >= 1.3f)
    @Composable fun OutButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
        second: String? = null, spoken: String? = null, enabled: Boolean = true)
    // T25 (ChainBar, QuieterBar), T43 and T51 (NotePlate), T38 (StepSegments)
    @Composable fun ChainBar(steps: List<String>, index: Int, modifier: Modifier = Modifier, share: Float = 0f)
    @Composable fun NotePlate(text: String, modifier: Modifier = Modifier, @DrawableRes icon: Int = R.drawable.icon_swap, strong: Boolean = false)
    @Composable fun QuieterBar(left: Duration?, modifier: Modifier = Modifier)
    @Composable fun StepSegments(done: Int, of: Int, share: Float = if (of == 0) 0f else done / of.toFloat(), modifier: Modifier = Modifier, segments: Int = 4)

- `first` and `second` of `TwoWaysOut` must put the Modifier they get on their button; it holds width and height.
- `key(n)`, `DELETE` and `SUBMIT` have the values of `RingingTags` (T16) on purpose: when T30 puts `NumberKeys` in place of today's keys, every test that
  types goes on working.

Leave alone:
- The ringing screen and today's keys, messages and buttons: T25 and the tasks of the challenges. No file of today is changed.
- Where the parts stand, the digits and the 0.4 s without touches: T25. What the emergency stop asks: T32. The words "2 left": T51.
- The box for an answer and its ✓ and ✕ (T30), the tiles of Memory (T31), the scale of a match (T39).
- The vibration of a key in the editor: T41 calls `Feedback.key()` (T14) in its own callbacks.

Tests first: both files are new, in `app/src/test/kotlin/com/ultimatealarm/app/ui/ringing/parts/`, with `ScreenRig` (T07) and the theme `{
LookTheme(LookSet.DAYBREAK, LookGround.RINGING, content = it) }`. None of the parts exists. With empty functions in place every test fails, because what it
looks for isn't there.

`RingPartsBehaviourTest.kt`. "Hold n" is: finger down in the middle, `mainClock.advanceTimeBy(n)`, finger up. The button is `HoldButton("Hold 3 s",
Duration.ofSeconds(3), { done++ })`.
- `aShortHoldDoesNothingAndSaysKeepHolding`: hold 2 900 ms: `done` is 0 and "Keep holding" is shown; 2 600 ms later "Hold 3 s" is back. (R-153)
- `aFullHoldActsOnce`: down, 3 100 ms: `done` is 1 while the finger still lies there; 4 000 ms more and up: still 1. (same)
- `theFingerMayRollButNotLeave`: down, move to 20 dp below the lower edge, 3 100 ms: 1. Again with 30 dp: still 1, and "Keep holding" is shown. (same)
- `holdingTakesAsLongWithoutAnimations`: `Phone(noAnimations = true)`; hold 100 ms: 0; hold 3 100 ms: 1. It fails if someone fills the button with
  `Animatable`. (same)
- `enterAndSpaceHold`: focus on the button, key down, 3 100 ms, key up, for Enter and for Space: 2. Enter for 500 ms: still 2. (same)
- `aScreenReaderActsAtOnce`: the semantics action `OnLongClick`: 1, without any time passing. With `spoken = "Stop it"` the node is called "Stop it", and no
  other node says "Hold 3 s". (same)
- `aButtonSwitchedOffDuringAHoldEmpties`: down, 1 500 ms, `enabled = false`, 3 000 ms: 0. Then `enabled = true`, hold 3 100 ms: 1.
- `keysRunFromLeftToRightInEveryLanguage`: in `LayoutDirection.Rtl` the left edge of `key(1)` is left of `key(3)`, and DELETE is right of `key(0)`. (U-71)
- `submitWaitsForAnAnswer`: `ready = false`: SUBMIT is disabled, a tap calls nothing. `ready = true`: one call.
- `aKeyboardTypes`: focus on the pad; 5, NumPad7, Backspace: `onDigit(5)`, `onDigit(7)`, `onDelete()`; Enter with `ready = true`: one `onSubmit`. Focus on
  `key(1)`, Enter: `onDigit(1)` and no second `onSubmit`.
- `withLargeTextTheTickIsAKey`: `Shape.SMALL`: SUBMIT is at the same height as `key(0)`, is called "Submit", and lies left of it.
- `aMessageKeepsItsHeightAndIsSpokenAgain`: `null` is at least 40 dp high. `Wrong("Not right", 0)` and then `Wrong("Not right", 1)` have different content
  descriptions, and the same text on the screen.
- `theChainNeverCountsTooFar`: `ChainBar(listOf("Math", "Color Hunt"), index = 2)` says "2 of 2: Color Hunt". With one name the tag CHAIN isn't there.
  (U-150)
- `theEmergencyStopStaysWhereItIs`: the bounds of `second` are the same with `first` and with `first = null`. In `Shape.SMALL` `first` is above `second` and
  both are equally wide.
- `theTightestCaseFits`: the frame below, in `Shape.SMALL` and in `Shape.TURNED.copy(suffix = "turned_200", fontScale = 2f)`: all twelve keys, both ways out
  and their texts lie whole inside the window, and at least 80 dp are left for what scrolls.

`RingPartsScreenshotTest.kt`, pictures in `app/src/test/screenshots/`:
- `ring_parts_daybreak`, `ring_parts_cobalt`, `ring_parts_graphite`: one column 390 dp wide with a chain at step 2 of 2, a note, a strong note, the bar with
  4 s left, one message of each of the six kinds, segments at 0.6, the keys with `ready`, and the two ways out. `ring_parts_neutral`: the same on
  `LookGround.NEUTRAL`. The window is 390 × 1 400 dp (`Shape("", 390, 1400)`).
- `ring_parts_holding`: the hold button after 1 500 ms, half filled. `ring_parts_short_tap`: 400 ms after a tap of 100 ms, when the button is back in its
  place and says "Keep holding".
- `ring_parts_tightest_small` and `ring_parts_tightest_turned_200`: an empty frame with everything at once, built only in this test. Small: a strip of 64
  dp, a part that scrolls with chain, note, an empty place of 52 dp for a sum and a message, then the keys and the ways out. Turned: that strip, the
  scrolling part and the ways out at the left, the keys in 392 dp at the right. This picture exists so that what doesn't fit shows up here and not in T25.

Check by hand: nothing on the emulator, because no screen uses a part yet; the first look on a screen is in T25, T30 and T32. Put each recorded picture next
to the pictures named under "Design" and compare sizes, corners, icons and line breaks. In `ring_parts_holding` the cut runs through the letters, light on
the left and dark on the right, as in `ringing-emergency-holding.png`. What a screen reader really says can be heard only on a phone with TalkBack; T32
names that check.

Documents: only this brief. For the pull request (T58 collects it): the nine strings for `docs/STRINGS.md`.

Done when:
- All tests above pass, and each was seen failing before its part existed.
- The eight pictures are recorded, and none of today's pictures has changed.
- No file outside this task's list has changed, and nothing outside the two test files calls a part.
- No text in Kotlin and no colour outside `Look`: `HardcodedTextTest` and `ColorLiteralTest` (T04) pass without a change to them.
- The full check of `docs/prompts/4-build.md`, step 7, is green.

Found on the way:
