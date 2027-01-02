# T40 Scan text and QR in the new look

Status: open · Wave: 6 · Depends on: T25, T26, T27, T32 · Size: large

Goal: You see what the camera has read, a ✓ at what fits, and a clear message at what doesn't. Both challenges look the same and stand in the ringing screen's frame, so the picture and the two ways out are on the screen however the phone is held.

Answers: V-07, V-10.
Requirements: R-322, R-326, R-327, R-324 (the new words on the screen), R-005.
Partly:
- V-07, V-10: the square, the ring and the messages of Color Hunt are T39.
- U-52, U-55, U-75, U-96, U-128, U-139, U-149: scanning here, Color Hunt in T39.
- The offer after two minutes without progress, for every challenge, is T51. Here it counts from the start of the scan.

Design:
- `docs/design/screens/`: `ringing-ocr-word-hunt-start.png`, `ringing-ocr-word-hunt-wrong.png`, `ringing-ocr-registered-text.png`, `ringing-ocr-done.png`, `ringing-qr-start.png`, `ringing-qr-wrong-code.png`, `ringing-qr-done.png`, `turned-ringing-scan-text.png`, `still-ringing-scan-text.png`, `large-text-small-phone-ringing-scan-text.png`, `large-text-small-phone-ringing-scan-text-end.png`, `large-text-small-phone-ringing-qr.png`.
- In them the strip, the digits and the two ways out are T25's; "2 left" is T51's, "or just tap, in 15 min" T32's.
- `docs/design/spec.md`, "Shake, Scan text and QR / barcode". Page code: `P.look` and `UA.screens.scan` in `docs/design/assets/code/screens-ring.js`.

Decided here:
- (seen) "Do Math instead" comes two minutes after the scan began, today after one. It is the time the other challenges get in T51, and a minute is short for finding a fitting word in another room.
- (seen) The message changes at most once a second. The camera reads several times a second, and each time a little differently. A result comes at once.
- (seen) "Got it: milk" and the picture with its ✓ stay for 1.2 s, as in Color Hunt. Today the screen is gone in the same moment, and nobody sees which word it was.
- (seen) While something fits but isn't certain yet: "Hold still". There is no ring as in Color Hunt, because three pictures take less than a second.
- (seen) With only one word in view: "I can read milk. It doesn’t fit."
- (seen) Each word that fits gets the thick frame, but there is one ✓, at the first. Once an own label fits, all its words in the picture get the thick frame.
- (seen) The best match with an own label isn't written, as in the picture. The digits show it, because they never lie down again (R-210).
- (heard) With a screen reader the message and the match change at most every 3 s, and a result at once. The frames aren't read out.
- (heard) When "Do Math instead" appears, the screen reader says once: "You can do Math instead." Whoever can't see the button would otherwise never learn that there is a way out.
- Only a different code is a mistake. Words that don't fit are normal while you search, so the digits don't shiver. A code that stays in view counts once.
- The sentence of a word hunt still comes from `WordRule.describe()` in `:domain`. Its words have to be kept out of the hunt in the same breath, and today's texts are those of the design.

Change:

First commit: `ScanScreenshotTest.kt` shows T27's two views inside `RingingFrame` (helper below), and its pictures are recorded.

`app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ScanState.kt`
- `ScanReading` gets, each with a default: `shown: Found = Found.Nothing`, `spoken: Found = Found.Nothing`, `mistakes: Int = 0`. `found` stays what the latest picture says.
- `internal class Paced(val every: Long)` with `fun update(now: Found, at: Long): Found`, asked with every picture: `shown` with 1,000 ms, `spoken` with 3,000 ms. It gives `now` at once if it is a result, the first time, or if `at` lies before the last change. Otherwise it gives `now` once `every` ms have passed since the last change, and the old one until then.
- `internal val Found.isResult`: `Word`, `Code`, `OtherCode`, and a `Label` whose `match` is at least `need`.
- Each time `shown` turns into `OtherCode`, `mistakes` and the `failures` of `state` go up by one.
- `offer` turns true after 120 s.
- After a find, `run` no longer returns: the watch ends, later scans count for nothing, and the camera stays on until `run` is cancelled. A `run` that begins with something already found returns at once.
- `LabelScanRule`: once it fits, the hits are the boxes whose words (`TextNormalizer.words`) all stand in the label. `CodeScanRule`: the box of the code that fits.
- What serves today's registration window (`ScanHandle`, `rememberScanPreview`) stays as it is: T47.

`app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ScanPreview.kt`
- The new `ScanPreview` (see "Provides") is a `CameraBox` (T26) with a canvas over the picture. For each box, 4 dp of room around the text, corner 6 dp, then a line of 2 dp in `OnPicture.light` and around it 2 dp in `OnPicture.dark`. For a hit 4 dp light and 3 dp dark. Hits are drawn last.
- The ✓, unless `tick` is false (registering, T47): a disc of 40 dp in `light` with a 2 dp line in `dark`, `R.drawable.icon_check` at 26 dp in `dark`; above the middle of its box, 5 dp from the frame; below it if there is less than 48 dp above, or if it would cover another frame there and has 48 dp of room below; always at least 4 dp inside the picture.
- Today's function stays for the registration window and only calls the new one: `aspectRatio(1f)`, the picture from `AndroidView`, the hits from `highlight`. T47 deletes it. So no colour is left in this file except those of `OnPicture`. `BoxTransform` stays.

`app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/TextScanTask.kt` and `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/CodeScanTask.kt`
- Both keep their functions (T27), lose `RingingTheme`, `TextScanView` and `CodeScanView`, and call one `ScanView` in TextScanTask.kt (see "Provides"). `FinishWhenSolved(args, state, Duration.ofMillis(1_200))` (T22).
- `ScanView` is one call of `FrameSlots(FrameLayout.CAMERA, message, FrameGround.NEUTRAL, title, side) { task }` (T25), and, while `reading.offer`, `FrameOffer(replacement) { if (!reading.done) onReplace() }`. It stays after the find, so that nothing moves, but can no longer swap a solved challenge.

| Slot | What stands there |
|---|---|
| title | what to find, in `text24`, a heading; below it, in `text16`, the label or the code, at most three lines |
| side | the picture: it fills the slot in TALL and WIDE, from 600 dp of window width on at most 400 dp high, and is 220 dp high in LOW. Over its lower right corner, 12 dp from the edges, `FlashlightButton` (T26), if `reading.torch` isn't null. It is a sibling of the picture, not inside it. |
| task | only with an own label: "Match 64 %" in `text20Heavy` at the left, "need 80 %" in `text16` at the right, on a second line if there is no room, and 9 dp below `MatchScale` (T26). In LOW it stands in `side`, below the picture. |

- The match is that of the latest picture, `Found.Label.match`, and 0 while nothing is read. "Match …" is a polite live region whose description follows `reading.spoken`.
- The message comes from `if (screenReaderOn()) reading.spoken else reading.shown` (T14) and the table below; while `reading.tapFirst`, always `camera_tap_first`.
- The picture gets `reportsTouch(stringResource(R.string.camera_start), onTouch)`, everything else `reportsTouch(onTouch)` (T10); the flashlight calls `onTouch` first. What the camera reads never counts as a touch.
- When `reading.offer` turns true and nothing is found yet, `scan_offer_spoken` is said once, politely, with the name from `Names.challenge` (T07). `FrameOffer` (T25) says nothing itself. It is the description of a node of its own at the end of the title's column: 1 dp, nothing drawn, tag `ScanTags.OFFER_SPOKEN`, a polite live region. The node is always there, without words before, and without words again after 5 s, so that it isn't a second stop beside the button. That it was said is kept in `ScanState` (`var offerSaid = false`), which the ring holds: then neither turning nor the question of the emergency stop, which covers the challenge for a moment, makes it come again.
- Percentages through `Counts.percent` (T07).
- `OWN_TEXTS` gets every text of `strings_camera.xml` (T10, T26), `strings_ringing.xml` (T25), `strings_ring_parts.xml` (T21) and `strings_emergency.xml` (T32), and from `strings_words.xml` (T07) the eight names of the challenges, `words_minutes`, `words_seconds`, `words_snooze` and `words_emergency_stop`. The numbers in their placeholders ("Snooze 10 min", "in 15 min") never count anyway (`WordScanRule`, T27).
- `RINGING_WORDS` keeps only the sentences that on that day still stand in the code of `RingingScreen.kt` and `ChallengeHost.kt`. T51 deletes it, after T43 has given them a file.

`app/src/main/res/values/strings_scan.xml`

| What was found | Look (T21) | Text | Name |
|---|---|---|---|
| fits, but nobody is there | Hint | "Tap the picture first" | `camera_tap_first` (T10) |
| no words | Hint | "Point the camera at printed text" | `scan_hint_word` |
| several words | Hint | "I can read milk, whole, litre and fresh. None of them fits." | `scan_read_none` "I can read %1$s. None of them fits." |
| one word | Hint | "I can read milk. It doesn’t fit." | `scan_read_one` "I can read %1$s. It doesn’t fit." |
| a label below the needed match, or none | Hint | "Move closer and keep it level" | `scan_hint_label` |
| no code | Hint | "Point the camera at the code you registered" | `scan_hint_code` |
| a different code | Wrong, `times = mistakes` | "That’s a different code" | `scan_other_code` |
| it fits, not settled | Hint | "Hold still" | `scan_hold` |
| a word, settled | Right | "Got it: milk" | `scan_got_word` "Got it: %1$s" |
| a label or a code, settled | Right | "Got it" | `scan_got` |

Also new: `scan_match` "Match %1$s" · `scan_need` "need %1$s" · `scan_words_last` "%1$s and %2$s" (the words before the last are joined by ", ") · `scan_offer_spoken` "You can do %1$s instead.". They stay: `scan_title_label` "Scan the text you registered" with `scan_label` and `oneLine(label)`, `scan_title_code` "Scan your code" with `codeName(…)`, the four `scan_code_…`. They go: `scan_best`, `scan_seeing`, `scan_seeing_none`, `scan_offer`, `scan_light_off`, `scan_light_on`.

What comes in between: a second tap on the flashlight switches it back. Turning, unfolding, dark mode and the display going off and on keep rule, best match, offer and mistakes (T27); in the 1.2 s after the find the picture may then be black, and the ring ends all the same. The question of the emergency stop (T32) takes the challenge off the screen; afterwards it goes on. Another alarm, a killed process, no permission and the time before the first unlock: as in T27.

Provides:

Package `com.ultimatealarm.app.ui.challenge`. `TextScanTask(args)` and `CodeScanTask(args)` keep their names.

    @Composable fun ScanPreview(                      // ScanPreview.kt, for T47
        picture: @Composable (Modifier) -> Unit,      // the PreviewView, or a painted box in tests
        scan: TextScan?,                              // a frame around every box in it; null: only the picture
        modifier: Modifier = Modifier,                // gives the size
        hits: Set<TextBox> = emptySet(),              // what fits: a thicker frame each
        tick: Boolean = true)                         // and a ✓ of 40 dp at the first of them
    @Composable internal fun ScanView(title: String, below: String?, hint: String, need: Int?, reading: ScanReading, replacement: ChallengeType,     // need: only with an own label
        onTorch: (Boolean) -> Unit, onReplace: () -> Unit, onTouch: () -> Unit, picture: @Composable (Modifier) -> Unit)
    internal object ScanTags { const val PICTURE = "scan_picture"; const val MATCH = "scan_match"; const val OFFER_SPOKEN = "scan_offer_spoken" }

- `ScanPreview` says nothing to a screen reader except `camera_picture`; whoever calls it says in a message what was read.
- In wave 7, T51 adds `strings_exits.xml` and `strings_ring_reasons.xml` to `OWN_TEXTS` and to `FILES` in ScanStateTest.kt, and deletes `RINGING_WORDS`. T47 changes ScanState.kt and ScanPreview.kt in that wave.
- No picture is kept, written or logged, and what was read is neither stored nor logged (R-005).

Leave alone:
- How many pictures in a row, which similarity, what a word is, which code is the same: T10, T27.
- `app/src/main/kotlin/com/ultimatealarm/app/ui/main/ScanRegistrationDialog.kt`: T47. It has to go on working.
- `CameraParts.kt` and everything with "Hunt" in its name: T39, in the same wave. The frame and the ways out: T25, T32, T51.

Tests first. Each one fails after the first commit unless it is called a guard. Those that need a new name fail to compile; give the name first a body that does what the old code did, and see the test fail for its own reason.

`app/src/test/kotlin/com/ultimatealarm/app/ui/challenge/ScanStateTest.kt`, a picture every 200 ms from 0 on:
- `theMessageChangesOnceASecond`: words "milk" at 0, "milk, whole" from 200, "whole" from 400: `shown` is the first until 800, and "whole" at 1,000. "milk" that fits at 1,200: at once. Then nothing fits: `shown` keeps "milk" until 2,200.
- `whatWasReadIsSpokenEveryThreeSeconds` (R-326): other words in every picture: `spoken` changes at 0, 3,000 and 6,000, not in between. A different code at 3,400: at once.
- `onlyADifferentCodeIsAMistake` (R-327): 20 pictures with a word that doesn't fit: `mistakes` 0. Another code in 20 pictures: 1. None for two seconds, then the other one again: 2. `failures` is the same each time. No code at all, for a minute: 0, and `shown` is `Nothing`.
- `theOfferComesAfterTwoMinutes`, in place of T27's test: false at 119 s, true by 121 s, still true after a new `run`. Today: at 60 s.
- `thePictureStaysWhileTheResultStands`: found: the fake's `stopped` is still false a second later, and a picture with another word changes nothing; `run` cancelled: true. A new `run` returns at once, and its source was never started. Ten `failRead()` after the find throw nothing.
- `aLabelThatFitsIsFramed` (R-322): label "Organic Whole Milk", boxes "Organic", "Whole", "Milk", "500": three hits. At 72 %: none. A code that fits beside another: its box only.
- `everyTextOfTheScreenIsListed` (R-324): `FILES` is now `strings_scan.xml`, `strings_camera.xml`, `strings_ringing.xml`, `strings_ring_parts.xml`, `strings_emergency.xml`; the names of the challenges and `words_minutes` are checked one by one.
- T27's other tests stay. `enoughIsLeftToFind` is the guard that the longer list still leaves a word for every rule.

`app/src/test/kotlin/com/ultimatealarm/app/ui/challenge/ScanScreenshotTest.kt`, `ScreenRig(checkAccessibility = true)` (T09). A private helper draws `LookTheme(set, LookGround.RINGING) { RingingFrame(FrameHeader(ClockText("06:31", null), name), digits, waysOut) { ScanView(…) } }` with `Digits` (T15), `RingWaysOut` and `SnoozeButton` (T25). The picture is a painted box: light grey with the four words, or with black bars.

| Picture | Shapes | Compare with |
|---|---|---|
| `scan_word` (nothing read) | ALL | `ringing-ocr-word-hunt-start`, `still-…` |
| `scan_word_none` | PHONE | `ringing-ocr-word-hunt-wrong` |
| `scan_word_hit` ("Got it: milk"; TURNED "Got it: whole" with the offer) | PHONE, TURNED | `ringing-ocr-done`, `turned-ringing-scan-text` |
| `scan_word_cobalt`, `scan_word_graphite` | PHONE | only the strip differs |
| `scan_word_small`, `scan_word_small_end` (scrolled to the name) | SMALL | `large-text-small-phone-ringing-scan-text`, `…-end` |
| `scan_label` (64 %, need 80 %) | PHONE, SMALL | `ringing-ocr-registered-text` |
| `scan_code`, `scan_code_other`, `scan_code_done` | PHONE; the second also SMALL | the three `ringing-qr-…`, `large-text-small-phone-ringing-qr` |

- `theFramesCanBeSeenOnWhite` (V-07, R-322): `ScanPreview` over pure white with one box. Across its left edge, from outside in: 2 dp #121212, 2 dp #f4f4f4. The same over black. As a hit: 3 dp and 4 dp. Today: one white line, which is not there on white.
- `whatFitsHasATick` (R-322): two hits: one ✓, above the first. The box at the upper edge: below it. "whole" fits and the frame of "milk" lies right above it, as in `turned-ringing-scan-text.png`: below it too; with no room below: above. A box as high as the picture, and one in a corner: the disc lies wholly inside the picture. Not for boxes that don't fit.
- `everyMessage` (V-10, R-327): each row of the table gives its text and its look (`Hint`, `Wrong`, `Right` by their icon). Five words read: only four named.
- `theMatchOfAnOwnLabel`: "Match 64 %" and "need 80 %" each once; with a word or a code neither.
- `theScreenReaderHearsItSlowly` (R-326): touch exploration on (Robolectric's shadow of `AccessibilityManager`), `shown` and `spoken` differ: the message and the description of "Match …" follow `spoken`. Off: the message follows `shown`.
- `theScreenIsNotItsOwnAnswer` (R-324): `TextScanTask` in the frame, alarm "Work", in a chain with Memory: all texts of the semantics tree together as one scan. For 200 rules of each difficulty from `Random(7)`, with the title in the scan replaced by that rule's own text, `WordScanRule(rule, ownWords, awake).read(scan)` (T27) with the real `ownWords` and an `awake` that was touched never gives `Found.Word`. Not through `WordHunt.findMatches`: the numbers of a time are only taken out in `WordScanRule`. See it fail once with one of the new files missing from `OWN_TEXTS`.
- `everythingIsInReach` (U-52, U-75, U-139): in `Shape.ALL`, 411 × 450 and 320 × 640 at 200 %: the flashlight is at least 48 dp high and wide. In PHONE, TURNED, UNFOLDED and TABLET it, the title and the message lie in the window without scrolling, and the picture is at least 200 dp high, in the last two at most 400. In SMALL everything can be scrolled to.
- `theFlashlightSaysWhatItDoes` (U-96, U-149): a switch "Flashlight", on or off as `reading.torch` says; none with null.
- `theOfferIsSaidOnce` (U-55): `offer` false: OFFER_SPOKEN has no words. It turns true: "You can do Math instead.", a polite live region, and nowhere else in the tree. After 5 s no words; also after new pictures, after `rig.recreate()`, and after the task was taken off the screen and put back with the same `ScanState`, with `offer` still true. With `done` and `offer`: no words. Today: nothing says it.
- `theOfferSwapsNothingAfterTheFind`: `offer` and `done`: a tap on the button, `FrameTags.OFFER` (T25), calls nothing. Without `done`: `onReplace` once.
- `foundIsReportedOnce`, from T27: `onDone` once, 1,200 ms after the find and not before. `turnedItLooksForTheSameWord` and `aCameraThatFailsGivesTheReplacement` stay.
- T26's `noCodeCanKeepAPicture` in `HuntStateTest.kt` stays green: camera frames are never stored or logged, and this task adds no line to the log (R-005).

`app/src/androidTest/kotlin/com/ultimatealarm/app/ScanPreviewBoundsTest.kt`, guards for ADR-033: the three tests use the new `ScanPreview` in a square box of the screen's width, over a dark green ground that fills the screen, and look for `OnPicture.light` in place of today's green line. No test uses the old function, so T47 can delete it.

Check by hand, on an emulator started with `-camera-back imagefile:<picture.png>` ("Running the app on this Mac" in `docs/prompts/1-review.md`): 1280 × 960, white, "MILK", "WHOLE 1 LITRE", "FRESH" in large black print around 360 × 480, and a second one with a barcode:
1. Scan text with a word hunt, Easy, until a rule comes that one of the words fits, and one that none fits: the messages, the frames on white, the ✓, then the end. Turn the phone both ways while it rings.
2. Your own label, registered with today's window in the editor: the match rises and falls with the picture (cover a word in the file, screen off and on), the digits don't lie down again.
3. A code, then another one in the file: "That’s a different code", and the digits shiver once.
4. `adb shell settings put system font_scale 2.0`: scroll to the picture; the ways out stay. Back to 1.0.
5. Nothing fitting for two minutes: "Do Math instead". Tap it: Math, and the alarm goes on sounding.
6. With a rule about the digit 1, because only that one shows whether "Snooze 10 min" and "in 15 min" count. It comes in one of 27 rings on Easy, so for this check put `WordRule.ContainsDigit(1)` in place of the drawn rule in TextScanTask.kt, and take it out again before you commit. Do it at a time without a 1, such as 08:22 (`adb shell cmd alarm set-time <milliseconds>`), because the screenshot keeps the old time while the clock goes on. `adb exec-out screencap -p` of the ringing screen, its upper half into the left 720 pixels of the camera's picture, a tap on the picture: it reads its own screen and goes on ringing, for two minutes.
7. `adb shell run-as com.ultimatealarm.app.debug find . -type f` before and after: no new file but those of the database and the log. `adb logcat -d -s UltimateAlarm | grep -i "milk\|litre"` finds nothing (R-005).

What an emulator can't show: reading by hand, in bad light and at a distance, a real flash, how quickly the words change, and how it sounds with TalkBack. The owner has no Android phone. It is looked at on the borrowed one: a real label and a real code in point 3 under "For the borrowed phone" in `docs/plan/plan.md`, the rest in the final demo after T58. Until then the offer after two minutes and the emergency stop are the ways out.

Documents: this brief. For T58 to collect: the lines "(seen)" and "(heard)"; the new words in the scanning sections of `docs/DEMO.md`; `ScanPreview.kt` has no colour of its own left.

Done when:
- All tests above are green, and each one that isn't called a guard was seen to fail for its own reason.
- The pull request shows the pictures of the first and of the last commit side by side, and next to the design pictures named above. Every difference from the design is named.
- `grep -rn "TextScanView\|CodeScanView\|RingingTheme" app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/TextScanTask.kt app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/CodeScanTask.kt` finds nothing.
- `git diff origin/main...HEAD -- app/src/main/kotlin/com/ultimatealarm/app/ui/main` is empty.
- Steps 1 to 7 by hand were done, and the pull request says what each one showed.

Found on the way: (filled in by the builder)
