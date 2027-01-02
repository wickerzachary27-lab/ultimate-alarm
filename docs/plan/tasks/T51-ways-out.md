# T51 Ways out: the replacement, snooze, and quieter while you work

Status: open · Wave: 7 · Depends on: T12, T19, T21, T25, T27, T32, T38, T39, T40, T43 · Size: medium

Goal: If a challenge can't be done, its replacement is offered in time. Snooze says how many are left, works after a restart too, and can't be hit by
accident. You see when the alarm will get louder again.

Answers:
- E-16 (the screen's half; the service's is T19's), U-12, U-24, U-53, U-62, U-87, U-140, U-146, V-11 (what is shown; the slow rise is T12's). S03.
- R-213, R-214, R-215, R-216, R-217, R-400.
- R-170: the button, the phone's own page and the script; the rest is T36's and T43's. R-205: only "Your replacement challenge"; the other notes are T43's.
- Partly: U-55: the offer is spoken here in every challenge, except in the dark (T39) and while scanning (T40).

Design:
- `docs/design/screens/`: `ringing-before-first-unlock.png`, `ringing-no-snooze-left.png`, `ringing-snooze-needs-challenge.png`,
  `ringing-snooze-failed.png`, `ringing-math-getting-louder.png`, `ringing-backup-from-start.png`. What isn't a way out, a note or the message in them is
  from T25, T30 and T43.
- For the offer: `ringing-activity-offer.png`. For large text: `large-text-small-phone-ringing-math.png`.
- `docs/design/spec.md`, "Ringing: what all challenges share": "Two ways out", "When the replacement is offered", "States", "TalkBack". Page code: `P.exits`
  and `P.calm` in `docs/design/assets/code/ui.js`.
- ADR-072 in `docs/DECISIONS.md`: snooze before the first unlock needs the unlock. ADR-057: the ways out belong to the ringing screen.

Decided here:
- (seen) With switch access or voice control "Do Math instead" is there from the start in Color Hunt, Scan text and QR / barcode. With a screen reader alone
  it comes after two minutes, because these challenges speak. Shake and Activity are Math from the start with all three (R-214).
- (heard) When the offer comes, a screen reader says once, politely: "You can do Math instead." Whoever can't see the button would otherwise never learn
  that there is a way out. In Scan text and QR / barcode T40 says it, two minutes after the scan began, also if switch access or voice control had the
  button there from the start. In Color Hunt it isn't said if T39 has said it already in the dark.
- (heard) If it gets dark in Color Hunt only after that, T39 still says "Too dark. You can do Math instead.", because its first half is new.
- (seen) One note at a time, in this order: the snooze that couldn't be saved, "Solve this to snooze for 10 min", then T43's note.
- (seen) With "solve first" the second line is "2 left, solve first", in large text all in one line.
- (seen) The ways out look the same after the last right answer; only their reaction goes. A change of colour would draw the eye to the two buttons that
  don't matter any more.
- If the ring is still there 8 s after the last right answer, the emergency stop works again, Snooze doesn't. A command that got lost must not take the last
  way out, and a late tap on Snooze must not bring a solved alarm back. While an end is under way (`RingingSession.ending`, T19), RingEnd ignores every
  further command. That lasts 1 s at most, for a snooze 5 s, so after 8 s the emergency stop is heard.
- (heard) Moving the reading focus keeps the alarm quiet for at most 5 minutes after the last key, button or counted movement. A screen reader also moves
  its focus by itself when something on the screen goes, for example the bar "Quieter while you work". Without this limit the alarm could stay at 30 % all
  morning with nobody there.
- The two minutes go on while the emergency question is open, and survive turning the phone. They start again with a new run and with each new best share.
- Progress means a share higher than every one before. In Scan text with a word and in QR / barcode there is none until it is found, so the offer comes two
  minutes after the start.
- Type a phrase, Math and Memory get no replacement, as R-213 says. The way out of a sentence that someone can't type is the emergency stop.
- "Unlock to snooze" is a plain tap also while movement counts, because it ends nothing.
- Nothing is stored.

Change: all in package `com.ultimatealarm.app.ui.ringing`, folder `app/src/main/kotlin/com/ultimatealarm/app/ui/ringing/`, unless a path says otherwise.

0. **Measure first**, before the button is built for good. On API 26, 31, 34 and the newest, with a PIN, restarted, not unlocked, while an alarm rings: call
   step 4 from the button and look at three things.
   - Does the page for the PIN come up over the ringing screen (`adb shell uiautomator dump` shows a field of `com.android.systemui`)?
   - Is RingingActivity stopped meanwhile (`adb shell dumpsys activity activities`, its `state=`)? T56 wants to know.
   - Does Back on that page lead to the ringing screen, and does `onDismissCancelled` come?

   The pull request has a table with the answers. **If the page doesn't come up on a version,** `UnlockPrompt` gets `val comesUp: Boolean`, false there, and
   the button stays away there: the place is empty as before this task. The pull request says so, and T58 adds the exception to R-170 and ADR-072. Don't
   build a page for the PIN, and don't unlock in any other way.

1. `domain/src/main/kotlin/com/ultimatealarm/domain/challenge/ReplacementOffer.kt`, new: `ReplacementOffer` and `canBeReplaced()` as under "Provides". The
   first call of `isDue` starts the two minutes. `mustSay` is asked once the offer is there. It remembers that it was asked: from the second time on it is
   false. The first time it is false for OCR and QR_BARCODE, and if `others` is true.

2. `domain/src/main/kotlin/com/ultimatealarm/domain/challenge/AccessibleAlternative.kt`:
   - `assistiveTechOn` also knows ids with "voiceaccess" (Google's Voice Access). "Are you up?" follows by itself and waits 3 minutes (T29).
   - New `offerAtOnce(enabledServiceIds)`: true with switch access or voice control, never for a screen reader alone.

   `domain/src/main/kotlin/com/ultimatealarm/domain/challenge/ChallengeInput.kt`: new `READING_FOCUS(true)`, and `class ReadingFocus` as under "Provides". A
   move counts, unless the screen has changed by itself less than 1 s ago, or the last real input is more than 5 minutes ago (without one: the first move).

3. `app/src/main/kotlin/com/ultimatealarm/app/core/Capabilities.kt`: new `fun enabledServiceIds(context: Context): List<String>`, which is the call that
   stands in `ChallengeHost.kt` today; an empty list if reading fails. The line for `REGISTERED_TEXT` stays (T41).

   `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ChallengeRun.kt`: new `fun offer(step: Int, aids: Boolean): ReplacementOffer`, kept for each step
   like the challenges. `startOver()` starts without any.

   `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ChallengeHost.kt`:
   - Once a second: `run.offer(step, aids).isDue(run.stateOf(step).progress, elapsed)` with `SystemClock.elapsedRealtime()`. If it is due, `canBeReplaced()`
     is true for the type that is shown, `run.usesBackup(step)` is false, and the challenge isn't done: `FrameOffer(replacement) { … }` (T25) with the same
     call as `TaskArgs.onUseReplacement(ASKED)`.
   - The first answer is asked while composing, so with aids the offer is in the first picture.
   - **Spoken once (U-55).** Once the offer has been drawn, the next look asks `offer.mustSay(type, others)`. `others` is true if `control.offers` is more
     than one. `control` is `LocalFrameControl.current`, and `offers` (T25) counts the calls of `FrameOffer`: one is this one, and a second is T39's, which
     has then said it. Nothing else tells what was spoken. The answer is kept with the offer in the run, so neither turning the phone nor the emergency
     question makes it speak again.
   - If it is true, `scan_offer_spoken` (T40) with `Names.challenge(replacement)` (T07) becomes the description of a node of its own, in a `Box` with the
     challenge, as in T40: 1 dp, nothing drawn, polite live region, tag `OFFER_SPOKEN`. The node is always there, without words before, and without words
     again after 5 s. A live region that is new together with its words isn't read out.
   - It is drawn beside the challenge, never in its place. The offers of T39 (20 s in the dark) and T40 stay; the frame makes one button of all of them.

4. `UnlockPrompt.kt`, new. `ask(activity)`:
   - Does nothing while `open` is true. Otherwise `open` is true at once, and `KeyguardManager.requestDismissKeyguard(activity, callback)` is called inside
     `runCatching`.
   - `onDismissSucceeded`, `onDismissCancelled`, `onDismissError`, an exception and 60 s each end it: `open` is false, nothing else. Each `ask` has a
     number, and an answer to an older one does nothing.
   - It keeps no reference to the activity. Log: `UNLOCK_PROMPT asked`, then `unlocked`, `cancelled`, `failed` or `late`.
   - **It never calls anything that ends, snoozes or changes a ring.** What the unlock does is in RingingService (T36), which hears it from Android itself,
     also if the person unlocks in another way.

5. `SnoozeButton.kt`. `of` asks in this order: `unlockFirst` → `UnlockFirst`; no alarm, or `maxSnoozes` 0 → null; none left → `NoneLeft`; `solvingForSnooze`
   → `SolvingForSnooze`; else `Ready`, with `hold = moves`.

   | State | Part (T21) | First line | Second line | A tap |
   |---|---|---|---|---|
   | `Ready` | `OutButton` | "Snooze 10 min" | "2 left", or "2 left, solve first" | as in T25 |
   | `Ready`, `hold` | `HoldButton`, 1 s | "Hold to snooze 10 min", while touched "Keep holding" | the same | nothing; the full second does it |
   | `SolvingForSnooze` | `OutButton` | "Switch it off instead" | | back to switching off |
   | `NoneLeft` | text in the same place and height, weight 500, no outline | "No snoozes left" | | nothing |
   | `UnlockFirst` | `OutButton` | "Unlock to snooze" | | `UnlockPrompt.ask` |

   From font scale 1.3 both lines of `Ready` without `hold` are one: "Snooze 10 min, 2 left". All five have the tag `RingingTags.SNOOZE`. `NoneLeft` has no
   click action, so a screen reader reads it and offers nothing.

6. `RingingScreen.kt`:
   - `SnoozeState.of(state.alarm, snoozeMode, moves = control.layout == FrameLayout.MOVE, unlockFirst = state.unlockToSnooze)`. `control` is the frame's
     `FrameControl` (T25); `unlockToSnooze` is T36's.
   - `key` of `RingingFrame` also holds which of the five states it is. Then the 0.4 s of T25 begin whenever another button comes under the finger: a second
     tap on "Unlock to snooze" can't hit Snooze, and a double tap on Snooze can't hit "Switch it off instead".
   - The tap: first `onInteract()`, always. `SolvingForSnooze` then sets `snoozeMode` to false here and in `run`; nothing solved is lost. `UnlockFirst`
     calls `UnlockPrompt.ask(activity)` with `LocalActivity.current` (`androidx.activity.compose`); without an activity nothing happens.
   - **After the last right answer:** `over` is true if the run is complete, or if its last step is shown and `run.stateOf(stepIndex).isDone`. That is
     before the pause in which the ✓ is seen, not after it. `SnoozeButton(enabled = !over)`, `RingWaysOut(enabled = !over || 8 s have passed)`. A new run (a
     snooze that failed, T19) is not over, so both work again by themselves. Don't ask `RingingSession.ending` in place of `over`: it is there only once the
     command has arrived, which is after that pause, and Compose doesn't notice when it changes.
   - **Notes** in `under`, tag `RingingTags.NOTE`: `state.snoozeFailed` → `NotePlate("The snooze couldn’t be saved, so the alarm keeps ringing.", icon_warn,
     strong = true)`. `snoozeMode` → "Solve this to snooze for 10 min" with `icon_snooze`, in place of T25's sentence. Then T43's, with "Your replacement
     challenge" and `icon_swap` where `Replacement.text(res)` is null. All three disappear while the emergency question covers the challenge (T25).
   - **Quieter:** `VolumePolicy.of(state.alarm?.rampSeconds, state.activityIdleWindow)` (T12), the same as the service builds. Once a second with `now`:
     `quietLeft(now, state.lastInteraction)` → `FrameHeader.quietLeft`, `isRisingBack(…)` → `FrameHeader.louder`. The screen only shows; it never sets a
     volume.
   - **Reading focus:** Compose sends each move of the focus through the parent of its view. `LocalView.current.parent` gets an `AccessibilityDelegate`
     whose `onRequestSendAccessibilityEvent` looks for `TYPE_VIEW_ACCESSIBILITY_FOCUSED`, passes every event on unchanged, and is taken away again on
     leaving. Only while touch exploration is on, and only if `ReadingFocus.counts`: `onInteract()`. `screenChanged` is called when `key`, the message, or
     "`quietLeft` is null" changes; `touched` with every real input.

7. `app/src/main/res/values/strings_exits.xml`, new: `exits_left` "%1$d left" · `exits_left_solve_first` "%1$d left, solve first" · `exits_snooze_line`
   "%1$s, %2$s" (large text: both lines in one) · `exits_hold_snooze` "Hold to snooze %1$d min" · `exits_none_left` "No snoozes left" · `exits_switch_off`
   "Switch it off instead" · `exits_solve_to_snooze` "Solve this to snooze for %1$d min" · `exits_snooze_failed` "The snooze couldn’t be saved, so the alarm
   keeps ringing." · `exits_replacement` "Your replacement challenge" · `exits_unlock` "Unlock to snooze". No-break space before "min", "left" and "first".
   "Snooze %1$d min" stays `ring_snooze` (T25); `ring_solve_first` has no use left and goes with T58.

   `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/TextScanTask.kt`: `OWN_TEXTS` gets every id of `strings_exits.xml` and of
   `strings_ring_reasons.xml` (T43). Otherwise the camera could read "instead" or "replacement" off this screen's reflection and call it found (R-324).
   `RINGING_WORDS` in the same file goes: its sentences stand in these files now.

8. `app/src/debug/kotlin/com/ultimatealarm/app/debug/DebugControlReceiver.kt`: `alarm` takes two extras more, `--ei snooze 1` (three snoozes of that many
   minutes) and `--es challenge MEMORY` (the name of a `ChallengeType`). Without them as today. T56 adds the others.

9. `scripts/e2e/unlock-to-snooze.sh`, new, line 2 `# API: all`, line 3 `# MINUTES: 15`. It sources `scripts/e2e-lib.sh`. The PIN is set, typed and removed
   with the same commands as in `scripts/e2e/locked.sh` (T36); a `trap` on EXIT removes it and calls `ctl clear`, also after a failure. `tap_text` is a
   function of this script: `uiautomator dump`, up to five tries, the middle of the bounds of the text, `input tap`.

   | Step | What it does | What it requires |
   |---|---|---|
   | 1 | PIN, `ctl alarm --ei minutes 4 --ez repeat true --ei snooze 1 --es challenge MEMORY`, `reboot_phone`, don't unlock | `RING_START … kind=MAIN locked=true`, `wait_for_sound`, `wait_for_ringing_screen` |
   | 2 | tap "Unlock to snooze" | `UNLOCK_PROMPT asked`; within 5 s the page for the PIN |
   | 3 | Back (`input keyevent 4`) | `UNLOCK_PROMPT cancelled`, "Unlock to snooze" is there again |
   | 4 | the same tap, type the PIN, Enter | `UNLOCK_PROMPT unlocked`; `RING_UNLOCKED … alarm=true` at most 2 s later, by the times in the log |
   | 5 | look | "3 left" and "Show again" (Memory, T31) are there; "Unlock to snooze" and "until you’ve unlocked" are not |
   | 6 | tap "Snooze 1 min" | `SNOOZED`; silence; within 90 s `RING_START … kind=SNOOZE` and `wait_for_sound` |

   After each of the steps 2 to 5: no new `RING_START`, no `RING_STOP`, and `dumpsys audio` has the same player with USAGE_ALARM, `state:started`.

If the builder has to stop in between: steps 1 to 3, steps 5 to 7 without `UnlockFirst`, and the unlock (4, 8, 9 and `UnlockFirst`) are three pieces that
each can be merged alone, in this order.

**Is it there, and does it work?** In every state of a ring. The last column is the test that holds it. The emergency stop alone is in the same table of
T32.

| State | In Snooze's place | Emergency stop | Held by |
|---|---|---|---|
| The alarm is still being read | nothing | works | `eachStateHasItsWaysOut` with `alarm = null`; the first picture is T43's |
| First challenge, next step of a chain, replacement | Snooze, works; new touches not in the first 0.4 s (T25) | works | `eachStateHasItsWaysOut`; `aTapMeantForTheLastStepDoesNothing` (T25) |
| Activity or Shake | Snooze, held for 1 s | works | `snoozeIsHeldWhileMovementCounts` |
| Solving for a snooze | "Switch it off instead", works | works | `switchItOffInsteadKeepsWhatIsSolved` |
| No snoozes left | "No snoozes left", nothing to tap | works | `noSnoozesLeftIsSaid` |
| An alarm without snooze, a nap, a test | nothing | works | `eachStateHasItsWaysOut` |
| The emergency question is open | nothing, "Back to the challenge" stands there | the question | T32 |
| Before the first unlock, a snooze left | "Unlock to snooze": opens the phone's page | works, no unlock needed | `unlockToSnoozeStandsInItsPlace`; the script |
| Before the first unlock, none left | nothing | works | `unlockToSnoozeStandsInItsPlace` |
| Unlocked during the ring | the alarm's own Snooze within 2 s, new touches not in the first 0.4 s | works | `afterTheUnlockSnoozeNeedsItsOwnTap`; the script |
| The phone's page for the PIN is open | covered by it; the alarm sounds | covered; Back leads to it | the script |
| The last right answer is given | there, doesn't react | there, doesn't react for 8 s | `afterTheLastAnswerNothingReacts` |
| A snooze is being set, 5 s at most (`RingingSession.ending` is there) | there; another tap counts for nothing | the hold opens the question; its answer counts only after a snooze that failed | `twoTapsAreOneSnooze`, `aSnoozeThatCantBeSetRingsOn` (T19) |
| A snooze that failed | works again, with the note; the challenges start over | works | `aFailedSnoozeSaysSoAndBothWorkAgain` |
| A second alarm waits | snoozes the one in front; the next one sounds 2 s later with its own count | works | `aNewRingHasItsOwnSnooze`; by hand |
| A hand or a pocket covers the phone in Activity or Shake | no touch counts, at most 30 s long | the same | T38, `aCoveredPhoneReactsToNothing` (T25) |
| After a crash | the plain screen has no Snooze and no "Unlock to snooze" | its own | T02's tests, not touched |

Provides:

    // ReplacementOffer.kt, package com.ultimatealarm.domain.challenge. `elapsed` comes from a clock that only goes forward
    class ReplacementOffer(private val aids: Boolean, private val after: Duration = Duration.ofMinutes(2)) {
        fun isDue(share: Float, elapsed: Duration): Boolean
        fun mustSay(type: ChallengeType, others: Boolean): Boolean      // true at most once
    }
    fun ChallengeType.canBeReplaced(): Boolean              // COLOR_HUNT, OCR, QR_BARCODE, ACTIVITY, SHAKE
    // AccessibleAlternatives: fun offerAtOnce(enabledServiceIds: List<String>): Boolean
    // ChallengeInput.kt: READING_FOCUS(true)
    class ReadingFocus { fun counts(elapsed: Duration): Boolean;  fun screenChanged(elapsed: Duration);  fun touched(elapsed: Duration) }
    // Capabilities: fun enabledServiceIds(context: Context): List<String>
    // ChallengeHost.kt: internal const val OFFER_SPOKEN = "offer_spoken"
    // SnoozeButton.kt
    SnoozeState.UnlockFirst;  SnoozeState.of(alarm: Alarm?, solvingForSnooze: Boolean, moves: Boolean = false, unlockFirst: Boolean = false): SnoozeState?
    // UnlockPrompt.kt, main thread
    object UnlockPrompt { val open: StateFlow<Boolean>;  fun ask(activity: Activity) }

- **For T56:** while `UnlockPrompt.open.value` is true, somebody is typing a PIN and the ringing screen must not be brought back after 20 s. It is true for
  60 s at most. When the display goes off, the screen comes back as always. The script's third line gives 15 minutes, 5 of them for what T56 adds.
- For T56: `ctl alarm` has `--ei snooze` and `--es challenge` already.
- For T57 and T58: nothing else here is called from outside.

Leave alone:
- `ChallengeRun.snoozeMode`, `RingingRoot.kt`, `RingingFrame.kt` (T25), `EmergencyStop.kt` (T32), `ReplacementNotes.kt` (T43), the eight challenges (T30,
  T31, T38, T39, T40): they already have what is needed here.
- `RingingActivity.kt`: T52 changes it in this wave. Its comment "Do not request keyguard dismissal" gets its exception there: only after a tap, in
  `UnlockPrompt`.
- What a snooze does, and the limit of 5 s: `RingEnd` (T19). The volume itself: `VolumePolicy` (T12). What is read after the unlock: T36.
- Snoozing before the first unlock without the database was turned down (ADR-072). Don't keep a snooze anywhere else, not even for a minute.

Tests first: two things hold for all tests of the screen.
- Time goes by with `pass(time)` of T32 (`fun ComposeTestRule.pass(time: Duration)` in RingingScreenBehaviourTest.kt), which moves Robolectric's
  `SystemClock` and `compose.mainClock` together. The offer is looked at once a second, so it is there up to a second late: hence 2:01 below.
- Activity and Shake need a sensor that works. Without one they hand over to Math at once, and with one that sends nothing after 5 s (T38). So each test and
  picture with one of the two stands in `CompositionLocalProvider(LocalMotionSource provides { FakeMotionSource() })` (T38, `MotionStateTest.kt`). It sends
  one sample of a phone that lies still, and that is enough. They are `theReplacementIsOfferedAfterTwoMinutes`, `turningThePhoneKeepsTheTwoMinutes`,
  `theOfferIsSaidOnce`, `snoozeIsHeldWhileMovementCounts`, the lines of `eachStateHasItsWaysOut` with Activity or Shake, `ringing_snooze_hold` and
  `ringing_offer`.

`domain/src/test/kotlin/com/ultimatealarm/domain/challenge/ReplacementOfferTest.kt` (new; fails today, because the class isn't there):
- `theOfferComesAfterTwoMinutesWithoutProgress`: 0 at 0 s, no; 1:59, no; 2:00, yes. (R-213, U-12)
- `everyBitOfProgressStartsItAgain`: 0.1 at 1:59, then no until 3:59. A share that falls and comes back to 0.1 starts nothing. Once due it stays due without
  new progress.
- `withAidsItIsThereAtOnce`. (R-213, U-62)
- `itIsSaidOnceAndNotAfterSomeoneElse`: `mustSay(SHAKE, false)`: true, then false. `mustSay(COLOR_HUNT, true)`: false, and `mustSay(COLOR_HUNT, false)`
  after that: false too. OCR and QR_BARCODE: never. (U-55)
- `onlyCameraAndMovementCanBeReplaced`: the five, and not Math, Type a phrase, Memory.

`domain/src/test/kotlin/com/ultimatealarm/domain/challenge/AccessibleAlternativeTest.kt`:
- `voiceControlCountsAsAnAid`: "com.google.android.apps.accessibility.voiceaccess/.JustSpeakService": `assistiveTechOn` is true, Shake and Activity become
  Math. Fails today. (R-214, U-146)
- `onlySwitchesAndVoiceGetTheOfferAtOnce`: both kinds of switch access and voice: true; TalkBack's id, a password manager's, none: false. Fails today: not
  there.

`domain/src/test/kotlin/com/ultimatealarm/domain/color/CameraEngagementTest.kt`: `onlyDeliberateUserInputCountsAsEngagement` also lists `READING_FOCUS`.
New: `aReadingFocusCountsOnlyAsLongAsSomeoneIsThere`: a move counts; 0.9 s after `screenChanged` it doesn't, 1.1 s after it does; a move every 20 s counts
until 5:00 and no longer; after `touched` again for 5 minutes. And with `VolumePolicy`: a move every 20 s for 10 minutes ends at full volume. (R-215, U-87)

`app/src/test/kotlin/com/ultimatealarm/app/ui/ringing/RingingScreenBehaviourTest.kt`. Two tests of T16 require something else from here on, because all five
states have the tag SNOOZE now. The rules behind them stay: no snooze when none is left, and none without the challenge if the alarm wants it.
- `noSnoozeLeft`: with `snoozeCount = 3` `SNOOZE` has no click action, and `snoozed` is 0. With `alarm = null` there is still no node `SNOOZE`.
- `snoozeAsksForTheChallenge`: after the tap `snoozed` is 0, and `SNOOZE` says "Switch it off instead". Three right: `[(0, true)]`, as before.

New:
- `theReplacementIsOfferedAfterTwoMinutes`: `runOf(SHAKE)`: no OFFER at 1:59, one at 2:01; a tap: `usesBackup(0)`, a sum is there, `solved` and `stopped`
  are empty, "Your replacement challenge" is there. Math solved: `solved` has one entry. Fails today: no offer. (R-213, R-205, U-12)
- `turningThePhoneKeepsTheTwoMinutes`: `runOf(SHAKE)`, 1:30, `rig.recreate()`, 0:31 more: the offer.
- `theOfferIsSaidOnce`: `runOf(SHAKE)`: at 1:59 `OFFER_SPOKEN` has no words; at 2:02 "You can do Math instead.", a polite live region; 6 s later no words,
  and none after `rig.recreate()` or after the emergency question and "Back to the challenge". Fails today: nobody says it. (U-55)
- `switchAccessGetsTheOfferAtOnce`: the service id set in `ShadowAccessibilityManager`: in `runOf(QR_BARCODE)` the offer is in the first picture, in
  `runOf(MATH)` there is none. With touch exploration alone it isn't. Fails today. (U-62)
- `snoozeSaysHowLongAndHowMany`: counts 0, 1 and 2 of 3 with 10, 7, 5: "Snooze 10 min" and "3 left", "Snooze 7 min" and "2 left", "Snooze 5 min" and "1
  left"; with `challengeToSnooze` "3 left, solve first"; at 200 % one line. Fails today. (R-400, U-140)
- `noSnoozesLeftIsSaid`: 3 of 3: "No snoozes left", no click action; `maxSnoozes` 0: nothing. Fails today: nothing in both. (R-400, U-140)
- `snoozeIsHeldWhileMovementCounts`: `runOf(ACTIVITY)` and `runOf(SHAKE)`: a tap of 100 ms: 0 snoozes, "Keep holding"; 1 100 ms: 1. After the replacement a
  tap is enough. Fails today: 1. (R-400, U-24)
- `switchItOffInsteadKeepsWhatIsSolved`: `runOf(MATH, MEMORY)` with `challengeToSnooze`, Math solved, Snooze: note "Solve this to snooze for 10 min"; 450 ms
  later "Switch it off instead": the note is gone, the chain says "2 of 2"; Memory solved: `solved` is `[(0, false)]`. Again without the second tap: `(0,
  true)`. A double tap within 300 ms leaves it on snoozing. Fails today: no way back. (R-400, U-53)
- `afterTheLastAnswerNothingReacts`: the last of three sums is right: at once, after 300 ms and after 5 s a tap on SNOOZE and a hold of 3 100 ms: `snoozed`
  0, no question. After 8 s the hold opens the question and the tap still does nothing. A hold that was under way when the answer came opens nothing. Fails
  today: 1. (R-217, E-16)
- `aFailedSnoozeSaysSoAndBothWorkAgain`: the same, then `run.startOver()` and `snoozeFailed = true`: the sentence is there; 450 ms later a tap counts and
  the hold opens the question. Fails today: no sentence. (R-217)
- `theScreenShowsHowLongItStaysQuiet`: `lastInteraction` now: QUIETER is there; 25 s later it still is (how full, is in the picture); 30 s: gone, "Getting
  louder"; 34 s: gone too. With `activityIdleWindow` 10 s earlier. Without an input: neither. Fails today. (R-216, V-11)
- `gettingLouderDoesNotHideAMistake`: "Not right" stays while it rises. Guard.
- `theReadingFocusCountsAsInput`: touch exploration on, `accessibilityNodeProvider.performAction(<id of EMERGENCY_STOP>, ACTION_ACCESSIBILITY_FOCUS, null)`
  on the view 1 100 ms after the start: `touched` is 1; with touch exploration off 0. Fails today. (R-215, U-87)
- `unlockToSnoozeStandsInItsPlace`: `alarm = null, locked = true` and a `copy` (T36) with 3 snoozes: the button is there, with the height and place of
  Snooze. With none left, for NAP and for TEST: nothing. Fails today: no button. (R-170)
- `unlockToSnoozeOnlyOpensThePhonesPage`: a tap: `UnlockPrompt.open` is true, `touched` 1, `snoozed` 0, `stopped` and `solved` empty. A second tap: still
  one request. `ShadowKeyguardManager.setKeyguardLocked(true)` (cancelled): false, the button is there. Ask again, 60 s: false. An answer that comes after
  that changes nothing. (R-170)
- `afterTheUnlockSnoozeNeedsItsOwnTap`: a sum solved, `setKeyguardLocked(false)`, then the state with `alarm` and `locked = false`: "Snooze 10 min" is
  there, `snoozed` 0; a tap after 200 ms: 0; after 500 ms: 1. The solved sum is still solved. (R-170)
- `solvingAndStoppingNeedNoUnlock`: `locked = true`: three sums: `solved` 1; hold and sum: `[ESCAPE_LONG_PRESS]`; `open` was never true. Guard. (R-170)
- `eachStateHasItsWaysOut`: the table above, one line after the other. (R-154)
- `aNewRingHasItsOwnSnooze`: none left, then a state with another `alarmId` and `startedAt`: "3 left".

`app/src/test/kotlin/com/ultimatealarm/app/ui/ringing/RingingFrameScreenshotTest.kt`: `ringing_snooze_asks` is recorded anew. New: `ringing_no_snooze_left`,
`ringing_snooze_failed`, `ringing_snooze_hold`, `ringing_unlock_first`, `ringing_getting_louder`, `ringing_quieter` (5 s left), `ringing_offer`, each
upright, `_turned`, `_small`; `ringing_unlock_first_cobalt` and `_graphite`.

Every picture that shows the Snooze button is recorded anew and looked at; only that button may differ. Merge `main` in first. They are the other
`ringing_*` of T16, T25, T32 and T43, and of the challenges `math_*` (T30), `phrase_*` and `memory_*` (T31), `activity_*` and `shake_*` (T38), `hunt_*`
(T39) and `scan_*` (T40), as far as both ways out are in them.

`app/src/test/kotlin/com/ultimatealarm/app/ui/challenge/ScanStateTest.kt`: `FILES` also has `strings_exits.xml` and `strings_ring_reasons.xml`.
`everyTextOfTheScreenIsListed` fails until step 7. (R-324)

Check by hand, beyond step 6 of `docs/prompts/4-build.md`:
- Step 0, with its table.
- `scripts/e2e/unlock-to-snooze.sh` on all four versions. Once by hand on the newest: on the page for the PIN type a wrong one, then switch the display off
  and on: the alarm sounds all the time, and the ringing screen is there.
- Before the first unlock: solve Math without touching "Unlock to snooze": silence, and nothing asks for the PIN.
- An alarm with Shake, and nobody moves the emulator for 2 minutes: "Do Math instead". Take it, solve it.
- An alarm with Memory: tap twice, then leave it: the bar runs out in the last 10 s, "Getting louder" comes, and `adb shell dumpsys audio` shows the volume
  rising within 4 s.
- Two alarms one minute apart, the first left ringing: snooze the first. The second sounds after 2 s with its own number of snoozes, and the first again
  after its time.
- Solve the last sum and tap Snooze as fast as you can, five times: no snooze in the log.
- Make a snooze fail: `adb root`, then `(echo "BEGIN EXCLUSIVE;"; sleep 40) | adb shell sqlite3
  /data/data/com.ultimatealarm.app.debug/databases/ultimate-alarm.db`, which locks the database for 40 s. Tap Snooze at once: within 5 s the note, and the
  alarm sounds the whole time. After the 40 s tap again: it snoozes.
- What TalkBack, Switch Access and Voice Access really do can't be shown on an emulator without these apps. The tests cover ids, names and events. Nobody
  can check it before the visit with the borrowed phone; it is part of the final demo after T58. If the focus event didn't arrive there, the alarm would be
  as loud for a blind person as today, never quieter.

Documents: this brief. For the pull request (T58): R-213 to R-217, R-400, R-170 and ADR-072 are written already; only R-170 and ADR-072 get an exception, if
step 0 finds one. Ten strings for `docs/STRINGS.md`; `docs/STORE.md`, "Accessible", may now name voice control; `docs/DEMO.md` where it shows Snooze.

Done when:
- Every test above passes, and each that says "Fails today" was seen failing.
- The pull request has the table of step 0, and the table "Is it there, and does it work?" with what was seen on the emulator for "before the first unlock",
  "unlocked during the ring", "a second alarm waits" and "a snooze that failed".
- `scripts/e2e/unlock-to-snooze.sh` is green on API 26, 31, 34 and the newest, on the release code too, or skips only from step 2 on, on a version that step
  0 names.
- `scripts/emulator-ci.sh --plan` passes: its limit is 200 minutes, and the 15 of `unlock-to-snooze.sh` are counted in (T09: 174 with all scripts that
  come).
- `RingingService`, `RingEnd`, `RingingActivity`, and no file of the eight challenges has changed, except `OWN_TEXTS` and `RINGING_WORDS`.

Found on the way:
