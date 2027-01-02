# T30 Math in the new look

Status: open · Wave: 5 · Depends on: T02, T22, T25 · Size: medium

Goal: The sum stands large over the keys, and the answer itself shows whether it was right, while the next digit gets up. Nothing on this screen has to be searched for or scrolled to, upright, turned and with large text.

Answers:
- U-08, U-60, U-71, U-83, U-95, V-12, M06.
- Q-45: the picture in Hebrew. The shapes and the system's text size are T07's, the domain tests in Turkish T09's.
- R-360. It touches R-147, R-155, R-204 and R-207.

Design:
- `docs/design/screens/ringing-math-start.png` (also `-cobalt`, `-graphite`), `ringing-math-typed.png`, `ringing-math-right.png`, `ringing-math-wrong.png`, `ringing-math-nearly-done.png`, `turned-ringing-math.png`, `still-ringing-math-wrong.png`, `large-text-small-phone-ringing-math.png`, `large-text-small-phone-ringing-math-end.png`. Clock, name, digits, chain and the place of everything are T25's; "2 left" is T51's and "or just tap, in 15 min" is T32's.
- `docs/design/spec.md`: "Math", and in "Motion" the line "An answer is right or wrong". Page code: `UA.screens.math` in `docs/design/assets/code/screens-ring.js`, and `.sum`, `.slot`, `.badge` in `look.css` beside it.

Decided here:
- (seen) A digit gets up in the moment of the right answer, not after the ✓ is gone. The plan wants both at once, and T25 follows the share by itself.
- (seen) The last right answer ends the challenge at once, without the half second. An alarm that is solved has to be silent at once. The box keeps its ✓ until the ring is over; in a chain the next challenge takes its place.
- (seen) On a phone held upright the sums of Hard put their box on a second line at normal text too. "19 × 9 + 19 × 9 = 342" in 36 sp needs about 386 dp, and a phone of 390 dp has 358. The design shows this sum only turned and with large text. Smaller type would be harder to read half asleep.
- (seen) The box takes three digits. The largest answer is 342 (19 × 9 + 19 × 9). Today six fit, and then the box would push the sum off the screen.
- (seen) Two sums in a row are never the same. On Easy one wrong answer in 81 brings the same sum again today, and then it looks as if the tap had done nothing.
- (heard) A screen reader gets the next sum at once, while the eye still sees the old one with its mark. The next key belongs to the next sum, so what is spoken has to be that one. After an answer "empty" isn't spoken, because it would stand between "Correct! 2 to go" and the new sum.
- The message stays until the next answer. So somebody who looks up late still sees what happened.
- A second quick tap on "Submit" does nothing: the box is empty by then.
- While the mark is shown, turning the phone ends it early. What counts (sums, digits, mistakes) is in the run.
- The English messages in `:domain` stay. They belong to the old screens, and a change there gains nothing.

Change:

First commit, before anything else, in `app/src/test/kotlin/com/ultimatealarm/app/ui/challenge/MathScreenshotTest.kt`: `math_start` in `Shape.ALL` and `math_wrong` (one wrong answer) in `Shape.PHONE`, both with `Ring(run)` below, still with today's Math. These are the old pictures for the comparison. Remove `math`, `mathLargeFont`, `mathDark` and the two of `math_half` with their PNGs in the last commit: they show Math without the frame.

    @Composable private fun Ring(run: ChallengeRun)      // RingingScreen (T16) called as RingingRoot calls it, with ringState(clock), clock = ScreenRig.clockAt("06:31"), actions that do nothing
    private fun look(set: LookSet): Theme = { LookTheme(set, LookGround.RINGING, content = it) }

`Ring` takes `RingingScreen` and not `RingingRoot`, because the root asks the settings for the colour set. `ringState` and `runOf` are in `RingingScreenBehaviourTest.kt` (T16).

1. `domain/src/main/kotlin/com/ultimatealarm/domain/challenge/MathChallenge.kt`
   - `val left: Int get() = params.problems - solved`; `enum class Mark { RIGHT, WRONG }` inside the class; `var mark: Mark? = null`, private set, set in `submit`: what the last answer was. Null before the first one.
   - A private `next()` makes the next sum and tries again while its text is the same as the one before, at most 20 times. It stops there, so that a fixed `Random` in a test can't hang a ring.
   - `submit`, `problem`, `solved`, `state` and every message stay. `PlainRingingActivity` (T02) uses `problem` and what `submit` returns; its pictures must not change.
   - The sign "−" is still accepted by `submit` (today's test `acceptsUnicodeMinus`). Only the key goes.

2. `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/MathTask.kt`, drawn anew. `MathTask(args: TaskArgs)`, `args.run.challenge(…)`, `args.run.typed(args.step)` and `FinishWhenSolved(args, challenge)` stay as T22 made them. `RingingTheme` goes.
   - State that is only for the eye: `private data class Marked(val problem: MathProblem, val answer: String, val right: Boolean)` in `remember`, null at the start. `LaunchedEffect(marked)`: after 500 ms (right) or 700 ms (wrong) it is null again; with a solved challenge it stays.
   - Shown sum: `marked?.problem ?: challenge.problem`. Shown answer: `marked?.answer ?: typed`.
   - A digit: `args.onInteract()`, `marked = null`, then `typed = (typed + digit).take(3)`. Delete: `onInteract()`, `marked = null`, `typed.dropLast(1)`.
   - Submit: return if `typed` is empty or the challenge is solved. Ask the values themselves, because a second tap can come before the next frame. Then `onInteract()`, remember sum and answer, `challenge.submit(typed)`, `typed = ""`, and set `marked` from `challenge.mark`.
   - One call: `FrameSlots(FrameLayout.KEYS, message = …, fresh = shown sum, side = { NumberKeys(…) }) { the row }` (T25). `NumberKeys` (T21) gets `ready = typed.isNotEmpty()` and is never switched off, so that the next answer can start while the mark is shown. With large text it has the ✓ key in place of "Submit" by itself. No scrolling, no insets, no digits and no message line here: the frame has them.
   - Message: nothing answered yet: `Plain` "3 sums to go". After a right answer: `Right` "Correct! 2 to go", after the last one `Right` "Done". After a wrong one: `Wrong("Not quite. Still 2 to go", times = failures)`. `times` makes the same words heard again after a second mistake.
   - Nothing here vibrates (R-147).

3. The row, in `CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr)` and with `textDirection = TextDirection.Ltr` in every text of it. Without both, a phone in Hebrew, Arabic or Persian shows "39 − 16" as "16 − 39" (U-08).
   - `problem.text`, a space, "=", 12 dp, the box; centred; `Look.colors.ink`.
   - Size: the first of these that fits the width with room for three digits in the box. Measure it with `rememberTextMeasurer()`, always with "000" in the box, so that the row never jumps while someone types.

     | | Font scale under 1.3 | From 1.3 |
     |---|---|---|
     | up to 9 characters in `problem.text` | `text50`, then `text36`, one line | `text36`, one line, then two |
     | longer | `text36` one line, then two | `text24`, two lines |

     With two lines "= " and the box stand on the second one, 4 dp below.
   - The box: at least 1.75 em wide and 1.22 em high (em is the size of the sum's text), 0.2 em at the sides, corner `Look.shapes.field`.

     | | Fill | Text | Outline 3 dp `ink` | Badge |
     |---|---|---|---|---|
     | empty | none | – | yes | – |
     | typed | `main` | `mainInk` | no | – |
     | right | `lit` | `litInk` | yes | `icon_check` |
     | wrong | `error` | `errorInk` | no | `icon_cross` |

     The badge: a disc of 32 dp in `ink` with the icon in `ground`, 24 dp, and a ring of 3 dp in `ground` around it; its centre lies 2 dp inside the box's right edge and at its top edge. Don't clip it. It has the tag `MathTags.MARK`.
   - Wrong: turned by −9° and 2 dp lower, with `tween(300, easing = CubicBezierEasing(0.3f, 1.8f, 0.5f, 1f))`, which goes slightly too far and comes back. With `LocalMotion.current` (T04) false it isn't turned; fill and ✕ stay.

4. For a screen reader and for tests. The visible texts have `clearAndSetSemantics { }`; a box around each has the meaning:
   - Tag `RingingTags.QUESTION`: `text` "76 + 32 = ?" of `challenge.problem`, `contentDescription` "76 plus 32 equals", polite live region. On Hard "12 times 5 plus 13 times 4 equals".
   - Tag `RingingTags.ANSWER`: `text` what has been typed, one space while that is empty (as today, so that the tests of T16 and T22 read the same), `contentDescription` "Your answer: 40" or "Your answer: empty". A polite live region, except from an answer until the next key.
   - Both take the sum and the answer that count now, not the ones with the mark.
   - Both also hand on `getTextLayoutResult` of their visible text, kept from its `onTextLayout`; an empty box has none. `clearAndSetSemantics { }` takes it away with everything else, and `theSumIsReadable` reads the colours there.
   - `internal object MathTags { const val MARK = "math_mark" }` at the end of the file.

5. New `app/src/main/res/values/strings_math.xml`: `math_to_go` (plural) "%1$d sum to go", "%1$d sums to go" · `math_right` "Correct! %1$d to go" · `math_done` "Done" · `math_wrong` "Not quite. Still %1$d to go" · `math_answer` "Your answer: %1$s" · `math_empty` "empty" · `math_spoken` "%1$s equals" · `math_plus` "plus" · `math_minus` "minus" · `math_times` "times".

`T32` draws the box of the emergency question itself, with the same measures. Both tasks are in this wave, so nothing is shared.

Provides:

    // com.ultimatealarm.domain.challenge (nobody outside Math needs more)
    class MathChallenge(…) : Challenge { val left: Int;  enum class Mark { RIGHT, WRONG };  val mark: Mark? }
    // com.ultimatealarm.app.ui.challenge: MathTask(args: TaskArgs), unchanged from T22

- `QUESTION` always holds the sum that the next key answers, `ANSWER` what has been typed for it. A test may answer the next sum without waiting for the mark.

Leave alone: `ChallengeHost.kt`, `ChallengeRun.kt`, `RingingTags.kt` (T22), the app's code in `ui/ringing/` (T25, T32), `PlainRingingActivity` (T02). The offer after two minutes and "Getting louder" are T51's. `RingingTheme` goes with T58.

Tests first:

`domain/src/test/kotlin/com/ultimatealarm/domain/challenge/MathChallengeTest.kt`
- `aWrongAnswerTakesNothingAway`: Normal, `Random(1)`: one right answer, one wrong: `left` 2, `mark` WRONG, progress still 1/3, `problem` is another one, not solved; then two right ones: solved, `left` 0, `mark` RIGHT. R-360. Fails because `left` and `mark` are empty shells.
- `theNextSumIsAnotherOne`: `MathChallenge(MathParams(10_001, MathLevel.SINGLE_DIGIT_ADD), Random(1))`, 10,000 right answers: no sum has the text of the one before. Today about 123 have it (1 in 81).
- `aStuckRandomDoesNotHang`: a `Random` whose `nextInt(from, until)` always gives `until - 1`, two right answers: `problem` is "9 + 9". Guard for the limit of 20.
- `noAnswerIsNegative`: 10,000 sums of each level with `Random(7)`: each answer is at least 0 and at most 342. R-360. Guard: nobody brings back a sum that needs the minus key.
- `eachLevelAsksAsManyAsTheSpecSays`: 3, 3, 4. R-360. Guard. What a level asks is held by today's `generatedAnswersMatchText`, and the default replacement by today's first test in `ChallengeResolverTest.kt`.

`app/src/test/kotlin/com/ultimatealarm/app/ui/challenge/MathScreenshotTest.kt`, with `Ring(run)`, `look(LookSet.DAYBREAK)` and `run = runOf(MATH)`. Where a mark is concerned, `mainClock.autoAdvance = false`. "Right" and "wrong" type the answer of `QUESTION` (or the answer + 1) and press SUBMIT.
- `theAnswerKeepsItsMark`: right: `MARK` is there after 450 ms and gone after 550; wrong: there after 650 and gone after 750. V-12. Today there is no mark.
- `aKeyDuringTheMarkStartsTheNextAnswer`: wrong, 100 ms, `key(4)`: `MARK` is gone, `ANSWER` is "4", and still "4" after 1,000 ms. Fails today at the mark; later it guards against an end of the pause that empties the box.
- `itAlwaysSaysHowManyAreLeft`: the node `RingPartTags.MESSAGE` says "3 sums to go"; right "Correct! 2 to go"; wrong "Not quite. Still 2 to go"; wrong again the same text, and another `contentDescription`; right "Correct! 1 to go"; right "Done". Today: "Solve 3 problems" and "Not quite — try this one".
- `theBoxTakesThreeDigits`: 1, 2, 3, 4: `ANSWER` is "123". Today "1234".
- `aSecondTapOnSubmitDoesNothing`: right, and SUBMIT again at once: `failures` 0, `left` 2. Guard.
- `whatIsTypedIsSpoken`: after `key(4)`, `key(0)`: `ANSWER` has "Your answer: 40" and a polite live region; after two deletes "Your answer: empty", still with it; after an answer "Your answer: empty" without it, and `QUESTION` already has the next sum. U-60. Today there is no live region.
- `theSumIsSpokenInWords`: Hard: the `contentDescription` of `QUESTION` has no "×", "+" or "−", and ends with "equals". Today it starts with "Problem:".
- `thereIsNoMinusKey`: inside `RingingTags.TASK` and in the keys no node is called "Toggle minus", and no node has exactly the text "−". U-95. Today both are there.
- `everyKeyIsInSightInEveryShape`: `Shape.ALL`: `key(0)` to `key(9)`, DELETE, SUBMIT, QUESTION and ANSWER lie whole inside the window, without scrolling. U-83. Today the keys in TURNED and SMALL lie below the edge or in the part that scrolls.
- `theLongestSumIsWhole`: a run with `run.challenge(0, MATH) { MathChallenge(DifficultyPresets.math(HARD), highest) }`, `highest` as in `aStuckRandomDoesNotHang`; type 342: in `Shape.ALL` QUESTION and ANSWER lie 16 dp or more inside the window (SMALL: 12), and their place is the same before and after typing.
- `sumAndKeysRunFromLeftToRight`: `Phone(language = "iw")`: ANSWER is to the right of QUESTION, `key(1)` to the left of `key(3)`. U-08, U-71. Today the keys are mirrored. The order inside the sum is what the picture `math_hebrew` shows.
- `turnedDuringTheMark`: right, 100 ms, `recreate(Shape.TURNED)`: no mark, the next sum, `left` 2. Guard.

`app/src/test/kotlin/com/ultimatealarm/app/ui/ringing/RingingThemeTest.kt`
- `theSumIsReadable` (T16) changes: `RingingRoot` with `runOf(MATH)` and one digit typed, for each `LookSet`, chosen before with `chooseLook(set)` (T18). The colour of `QUESTION` against `ground` and that of `ANSWER` against `main`, both from `LookSets.colors(set, LookGround.RINGING)`: at least 4.5 to 1. It reads the two colours as before (`SemanticsActions.GetTextLayoutResult`, `layoutInput.style.color`). R-207. It measured against Material's dark background, on which the dark ink of Daybreak would have 1.1 to 1. Fails with today's light Math: under 2 to 1 on the ground of Daybreak and of Graphite. The other tests there stay.

Pictures in `app/src/test/screenshots/`, all with `Ring`:
- `math_start` in `Shape.ALL`; `math_start_cobalt`, `math_start_graphite`; `math_typed` (two digits).
- `math_right` and `math_wrong` 400 ms after the answer, when the tilt has come to rest; `math_wrong_still` with `Phone(noAnimations = true)`; `math_nearly_done` (one sum left, two digits typed).
- `math_long` with the longest sum and "342" in PHONE, TURNED and SMALL; `math_hebrew` with a minus sum on the screen (take the first seed that gives one).
- Every picture that shows `MathTask` is recorded anew with its own test and looked at; only sum, message and keys may differ. Merge `main` in first, whichever of T31 and T32 came before: they change other parts of the same pictures, and a picture that is new here would fail only after the merge.

Check by hand, beyond step 6 of `docs/prompts/4-build.md`:
1. Ring with Math, Normal. Answer wrong, then press a key at once: the digit is there, and the ✕ is gone. Answer right: box, message and digit change together. Record it (`adb shell screenrecord`) and count the frames with ✓: 0.5 s, and 0.7 s with ✕.
2. The same with `adb shell settings put global animator_duration_scale 0`: no tilt, the same times. Put it back to 1.
3. `adb shell cmd locale set-app-locales com.ultimatealarm.app.debug --locales he` (Android 13 or newer): sum and keys run from left to right. Take it back with an empty list.
4. Font 200 % on 320 × 640: the ✓ key is there, sum and box are in sight, and the message can be reached by scrolling at most.
5. `uiautomator dump` after typing 4 and 0: "… equals", "Your answer: 40", ten digits, "Delete", "Submit". The emulator images without TalkBack can't show how it sounds; the tests hold the words. Somebody hears it at the final demo with `docs/DEMO.md` after T58.

Documents: only this brief. The row R-360 in `docs/SPEC.md` is written. For T58 to collect: `CHANGELOG.md` "Math shows right and wrong at the answer itself, and its sums and keys run from left to right in every language."; section 12 of `docs/DEMO.md` still names the minus key; the ten strings for `docs/STRINGS.md`; the number in `HardcodedTextTest` can go down.

Done when:
- All tests above are green, and each but the guards was seen failing for the reason given.
- `app/src/androidTest/kotlin/com/ultimatealarm/app/SolveMathWhileRingingTest.kt` (T16) is green on an emulator with 320 × 640 and required nothing else than before. It may change only where it waits.
- The pictures of `PlainRingingActivity` are unchanged, and no file of `ui/ringing/` under `app/src/main` has changed.
- The pull request shows `math_start`, `math_right`, `math_wrong`, `math_start_turned` and `math_start_small` beside the design's pictures, and the recording of step 1.
- After the last right answer `adb shell dumpsys audio` has no started player with USAGE_ALARM any more, and after a wrong one it still has.

Found on the way: (filled in by the builder)
