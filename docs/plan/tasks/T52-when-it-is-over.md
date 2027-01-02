# T52 When it's over: You're up, Snoozed, and the others

Status: open · Wave: 7 · Depends on: T07, T13, T15, T19, T32, T33, T34, T35, T38, T43, T45 · Size: large

Goal: After the last right answer the sound stops, the digits stand and wave, and one sentence says what comes next. After Snooze you see when it rings
again. Nothing waits for this screen, and a new ring replaces it at once.

Answers:
- U-30, U-31, U-81 (here the question afterwards; "Lock your phone now, the alarm rings in 10 seconds" is T34's), U-100 (T33 hides the button after a passed
  test; here a test can pass), U-106.
- R-161, R-162, R-407, R-515. Rows M08 and D06: in 2D here, in 3D with T57.

Design:
- `docs/design/screens/`: `up-solved.png`, `up-solved-cobalt.png`, `up-solved-graphite.png`, `up-wake-up-check.png`, `up-snoozed.png`, `up-emergency.png`,
  `up-nap.png`, `up-test.png`, `up-next-alarm.png`, `still-up-solved.png`, `still-up-snoozed.png`, `turned-up-solved.png`,
  `twelve-hour-clock-up-solved.png`, `without-3d-up-solved.png`, `without-3d-up-snoozed.png` (this is what the app shows until T57),
  `large-text-small-phone-up-emergency.png`, `large-text-small-phone-up-snoozed.png`, `large-text-small-phone-up-test.png`,
  `large-text-small-phone-up-wake-up-check.png`.
- `docs/design/spec.md`, "When it's over". Page code: `OVER` and `UA.screens.up` in `docs/design/assets/code/screens-ring.js`. The notification: the row
  "Snoozed" in the table of notifications, `notifications-light.png`.
- ADR-073 in `docs/DECISIONS.md`: first silence, then the screen; it keeps nothing running and isn't stored.

There is no screen of today: the window just closes. The pull request says so in place of a comparison.

Decided here:
- (seen) The streak is shown from two mornings on. "1 morning in a row" says nothing.
- (seen) After a chain the line is "2 challenges in 1 min 11 s"; challenges that count nothing have their name: "Color Hunt in 48 seconds". The time is the
  one from the first sound, as in the statistics.
- (seen) After an emergency stop a wake-up check comes too, as today. So that screen also says "I’ll ask if you’re up at 06:37", and stays 20 s.
- (seen) After a nap the emergency stop has no line about the statistics, because naps aren't in them. After a test it asks the question all the same: the
  test did ring.
- (seen) "Next alarm" also says what became of the first one: "Work is done", "Work was stopped", "Work rings again at 06:41". Without a name: "The first
  alarm is done", "The next alarm rings in 2 seconds".
- (seen) If the phone's storage hangs, the screen comes all the same, at most half a second after the silence. It says how this ring ended, and nothing of a
  wake-up check or of another alarm, because nobody knows that yet. Once it is known, "I’ll ask if you’re up at 06:37" is added, or the screen turns into
  "Next alarm" and it rings 2 s later. Until then "You’re up" can stand there although another alarm waits. It is true for the one that was solved.
- (seen) A nap then says "14:36. Your nap is over." and stays with it, though its length is known later. A sentence doesn't change while someone reads it.
- (seen) With the last snooze used: "That was the last snooze".
- (seen) Back closes the screen like its button. After a test Back counts as not answered, and the test stays where it was.
- (seen) "No, I had to open it" opens the place for the first thing that hides the screen: notifications (the app's own "Permissions and battery", which can
  ask), the alarm's notification type, full-screen alarms (Android's pages). If none of them is missing, or Android has no page for it, "Permissions and
  battery" opens too.
- (seen) The display may go dark as the phone is set. Only a ring keeps it on. Otherwise the question after a test would light it all night.
- (seen) If the person wanted to change a snoozed alarm (T28), no such screen comes: the editor opens, as T28 does it.
- (seen) After a restart of the phone "Work is snoozed" doesn't come back, though the alarm rings. The list says it (T33).
- The buttons ignore touches for the first 0.4 s. The last tap on a number key lands where "Yes, by itself" appears, and a test must not pass by a double
  tap.
- "Next alarm" closes after 10 s if nothing rings. Then the next alarm is late, and the clocks of T19 and T08 bring it; a screen that says "in 2 seconds"
  for an hour would be wrong.
- After a crash the plain ringing screen (T02) closes as before, without "You're up".
- The length of a nap is written down when it starts, because nothing else knows it afterwards.

Change: in package `com.ultimatealarm.app.ring`, folder `app/src/main/kotlin/com/ultimatealarm/app/ring/`, unless a path says otherwise. The order matters:
1 to 4 change nothing that can be seen, so the ring stays whole if the work stops there.

1. `OverState.kt`, new: everything under "Provides", and
   - `internal data class AfterSilence(val next: RingingRecord?, val nextName: String?, val checkAt: Instant?, val napped: Duration?)`: what step 3 of the end
     (T19) has set and read.
   - `internal fun OverState.with(after: AfterSilence): OverState`, for what comes late: `checkAt`, and if `next` is there, kind NEXT_ALARM with `nextName`
     and `before` = the kind it was. A NEXT_ALARM stays as it is. `napped` isn't taken over.
   - `internal fun overOf(ended: Ended, after: AfterSilence?, again: Alarm?, done: OverState.Done?): OverState?`. `after` is null if step 3 isn't done yet.
     `again` is the alarm as the snooze has just been saved, null for every other end. The first row that fits counts:

     | Ended | Kind |
     |---|---|
     | `ended.ring.early?.then` is EDIT (T28) and `again` is null | no screen |
     | another ring waits (`after?.next`) | NEXT_ALARM, with `before` = the kind it would have been |
     | `again` isn't null | SNOOZED |
     | a ring of kind TEST, however it ended | TEST |
     | `ended.reason.isEscape` | STOPPED |
     | a ring of kind NAP | NAP |
     | everything else | SOLVED |

     Ask the **kind** of the ring for a test, never the reason: the debug command `stop` ends a real alarm with the reason TEST.
   - `internal fun doneOf(run: ChallengeRun, took: Duration): OverState.Done?`. Several steps: how many. One step: look at the challenge that the run kept
     (`run.challenge(0).value`, T22), not at the step, because a replacement may have taken its place. `MathChallenge`: its `solved`, which equals the
     number of sums once it is done. `MotionState` (T38): its `kind` and `goal`. Everything else: no number. A run that isn't complete: null.
   - `internal enum class RingWindow { RING, OVER, CLOSE }` with `of(ring: RingState?, over: OverState?, opened: Boolean)`: a ring → RING; else an `over`
     and `opened` → OVER; else CLOSE. `opened`: this window has shown a ring, or was rebuilt (`savedInstanceState != null`). A window that is opened fresh
     never shows an old "You're up"; it does what `RingRecovery.withoutSession` says, as today, and that may be to start the alarm.
   - `internal fun hidingPage(problems: List<Problem>): SystemPage?`: the `page` of the first of `NOTIFICATIONS`, `RINGING_TYPE`, `FULL_SCREEN` (T11) in
     `problems`; null if none is there or it has no page.
   - `object NapLength { fun keep(context: Context, minutes: Int?); fun take(context: Context): Duration? }`: key `nap_minutes` in `phonePrefs(context)`
     (T18), readable before the first unlock and in no backup. `take` reads and removes. Missing or unreadable: null, and the sentence is "14:36. Your nap
     is over."

2. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/NapViewModel.kt` (T23): `start` calls `NapLength.keep(context, minutes)` once the nap is set, `cancel`
   with null. It gets `@ApplicationContext context: Context` as its last parameter. Both inside `runCatching`, and after the nap is set: it must ring also
   if this fails.

   `app/src/main/kotlin/com/ultimatealarm/app/data/StatsRecorder.kt`: `suspend fun streak(now: Instant, zone: ZoneId): Int`. All events as `WakeRecord`,
   then `WakeStats.summarize(records, emptyList(), today, zone).currentStreak` (T35), so that this screen and the statistics can't differ.

3. `SnoozedNotification.kt`, new, as under "Provides". Own channel, `IMPORTANCE_LOW`, `setShowBadge(false)`; `ic_alarm`, title, text, `VISIBILITY_PUBLIC`,
   `setOnlyAlertOnce(true)`, `setTimeoutAfter` until `until`; a tap opens `MainActivity`. **No button**: there is no way out without the challenge. Texts
   through `context.inEnglish()` (T09). Everything in `runCatching`; without the permission for notifications nothing happens.

4. `app/src/main/res/values/strings_over.xml`, new, see the table below.

5. `app/src/main/kotlin/com/ultimatealarm/app/ui/ringing/OverScreen.kt`, new, package `com.ultimatealarm.app.ui.ringing`. Pure drawing, signature under
   "Provides".
   - `LookTheme(rememberChosenLook(), LookGround.UP)`, for SNOOZED `LookGround.DARK` (T18, T04), ground over the whole window, `BarIcons()` (T14), content
     clear of bars and camera hole. At most `Look.sizes.page` wide, in the middle.
   - **One call of `Digits` in the file**, in a private composable that gets Modifier and `least`, because T57 adds `lively = true` there.
     `rememberDigits(times.at(state.at).digits, pose)`: SNOOZED ASLEEP, all others STANDING. SOLVED and NAP call `wave()` once when they appear. Without
     `spoken`: the time stands in the sentence.

     | Window (`Look.window`, T04) | Digits | Word | Text |
     |---|---|---|---|
     | tall | full width, 330 dp high, lower if the text needs the room, left out under 96 dp | `text78`; over 9 characters `text62`, over 10 `text50` | 30 dp below, 26 dp from the sides; the facts 20 dp below the sentence |
     | `wide` | left, 400 dp and at most half, 300 dp high, `DIGITS_RING` | `text62`, over 10 characters `text50` | right, in the middle of the height, 24 dp from the sides; the facts 8 dp below |
     | `bigText` | 150 dp high, 20 dp from the sides, `least = 440` | `text36` | 20 dp from the sides; digits and text scroll together |
     | `low`, not `wide` | none | `text50` | scrolls |

   - The word is a heading, tag `OverTags.TITLE`. 12 dp below it the sentence, `text20Heavy`, with `bigText` `text16Heavy`. Each fact: icon 24 dp without a
     description, 12 dp, `text16`, at least 40 dp high; the line that says what was solved has the tag `OverTags.DONE`.
   - Buttons at the bottom, 16 dp from the sides, 10 dp apart, never scrolling: `MainButton`, and for TEST `SecondButton(tall = true)` below it (T13).
     NEXT_ALARM has none.
   - For a screen reader: `paneTitle` = word and sentence, so both are said once when the screen appears. Facts that come later are not announced; who moves
     the focus there hears them.
   - It closes by itself `closesAfter` after it first appeared (`SystemClock.elapsedRealtime()`, kept in `rememberSaveable`, so turning the phone doesn't
     start anew). It looks at that clock again in `LifecycleStartEffect`, because nothing runs while the phone sleeps: whoever comes back after 30 s finds
     it closing. With `staysOpen` it never does, except NEXT_ALARM.
   - `state` can change while the screen is there. `closesAfter` is asked of the new one: with a `checkAt` that comes late it stays 20 s in all. If the kind
     changes, the time starts anew (`rememberSaveable(state.kind)`), because the next alarm needs its 2 s.

6. `RingingSession.kt`:
   - `begin` sets the new ring first and then calls `Over.clear()`. So a ring and an old "You're up" can never both be there for the window.
   - New `fun done(at: Instant): OverState.Done?`: `doneOf` of the ring's run, null without one.

7. `RingEnd.kt` (T19). It gets `context: Context`, the application's, as its last parameter: for the notification, the length of a nap and two names.
   In the tests only `SchedulingRig.ringEnd` in `RingEndTest.kt` (T19) builds one; it hands over `ApplicationProvider.getApplicationContext()`.
   - **Step 3** runs off the main thread, and step 4 waits for it 0.5 s at most. That stays. When everything in it is set, it also reads what the screen
     says, and gives all of it back as one `AfterSilence`:
     - `next`, and `checkAt`, the time that is really set for the wake-up check; null if that failed.
     - `nextName`: `over_nap` or `over_test` for those kinds, otherwise the name from `mirror.copies()` (T36). No name, or an error: null.
     - `napped`: `NapLength.take`, only after a nap. An error: null.
   - **Step 4.** `quiet(ended, next)` becomes `quiet(ended, after: AfterSilence?, again: Alarm?)`, and **moves right before `RingingSession.end()`**, still
     after the silence. Otherwise the window sees a moment with neither ring nor "You're up" and closes, and `done` has nothing left to count. `quiet` runs
     inside `runCatching`, and `end()` follows in any case. Until then the end is under way (`RingingSession.ending`), and `quiet` leaves that alone.
   - In `quiet`: `overOf(…)?.let(Over::show)`. For a snooze also `SnoozedNotification.show`, with a waiting alarm too.
   - **Nothing in `quiet` may wait:** no database, no coroutine, and no look into the mirror or a preference. It is on the main thread, and there each of
     them would wait for a write that hangs. All it needs is in `ended`, `after`, `again` and the run.
   - **If step 3 isn't done by then,** `after` is null. Only once `quiet` has shown the screen does a coroutine in `appScope` wait for step 3, so nothing gets
     lost between the two. Then `Over.add(alarmId) { it.with(after) }`. If the screen is closed by then, or a ring is there, that does nothing. If step 3
     fails, nothing is added.
   - What takes time anyway comes in `saved(ended)`, after the history is stored and everything is set again: `Over.add(alarmId) { it.copy(streak = …,
     nextAlarm = …) }`, each value in its own `runCatching`. `nextAlarm` is `nextRinging(mirror.read(), now)`. Before the first unlock there is no streak.
   - `finishSaving` and `interrupted` never show or add anything: nobody is in front of that ring any more, or it sounds again in 5 s.

8. `RingingService.kt`: it hands `applicationContext` to `RingEnd`, and at the start of every ring, after the sound has begun, it calls
   `SnoozedNotification.cancel(this, alarmId)`. Nothing else. The service ends as before and knows nothing of the screen.

9. `RingingActivity.kt`:
   - It follows `RingingSession.state` and `Over.state` together and shows what `RingWindow.of` says. RING as T43 left it, with everything of one ring
     inside `key(ring.alarmId, ring.startedAt)`. CLOSE: `finish()`.
   - **A new ring in a window that is still open:** first `CrashGuard.screen(this)` (T02). If it names another class, start that one and `finish()`.
     Otherwise `CrashGuard.screenOpened()` before the first frame of this ring. Then the ring loads like the first one (T43), with its own plan and run.
   - `FLAG_KEEP_SCREEN_ON` only while a ring is shown. `setShowWhenLocked` and `setTurnScreenOn` stay as they are, all the time: an alarm at night must
     light the display also if the question of a test is still open behind it.
   - Back: during a ring nothing, as today; on OVER like the button.
   - `staysOpen`: a private function here, asked once when the screen appears: `AccessibilityManager.isTouchExplorationEnabled` and the ids of its
     `getEnabledAccessibilityServiceList(FEEDBACK_ALL_MASK)`, both given to `AccessibleAlternatives.assistiveTechOn(…)`, which knows switch access. The one
     in `ChallengeHost.kt` is private, and T51 works on that file in this wave. If it can't be asked: false.
   - `onClose`: `Over.clear()`, `finish()`. `onOpenedByItself`: `settings.markTestPassed()` (T33), then the same.
   - `onHadToOpen`: `val page = hidingPage(Health.problems(Phone.of(this)))` (T11), asked at the tap. With the phone locked,
     `KeyguardManager.requestDismissKeyguard` first, because Android opens its settings only on an unlocked phone; cancelled: the question is still there.
     Then `page?.let { SettingsPages.open(this, it) }`; if that is null or false, `startActivity(OpenApp.permissions(this))` (T18). Then `Over.clear()`,
     `finish()`. A second tap while the phone's page is open does nothing.
   - The comment "Do not request keyguard dismissal" gets: "only after a tap: here, and in `UnlockPrompt` (T51)".

`strings_over.xml`. `_` is a no-break space. `t` is a time from `Times.say`, `n` a name:

| Name | Text | Where |
|---|---|---|
| `over_up`, `over_stopped`, `over_snoozed`, `over_nap_over`, `over_rang`, `over_next` | "You’re up", "Alarm stopped", "Snoozed", "Nap’s over", "It rang", "Next alarm" | the word |
| `over_up_line` | "%1$s. The alarm is off." | t |
| `over_stopped_line` | "%1$s. You used the emergency stop." | t |
| `over_again` | "Rings again at %1$s" | SNOOZED, and the notification |
| `over_nap_line`, `over_nap_line_short` | "%1$s. You napped for %2$s.", "%1$s. Your nap is over." | t, `Durations.of` |
| `over_question` | "Did this screen open by itself on the locked phone?" | TEST |
| `over_next_line` | "%1$s rings in 2_seconds" | n |
| `over_next_none`, `over_first_none`, `over_nap`, `over_test` | "The next alarm", "The first alarm", "Your nap", "The test" | in place of a name |
| `over_before_done`, `over_before_stopped`, `over_before_again` | "%1$s is done", "%1$s was stopped", "%1$s rings again at %2$s" | `icon_check`, `icon_check`, `icon_snooze` |
| `over_done` | "%1$s in %2$s" | `icon_check` |
| `over_sum_one`, `over_sums`, `over_shakes`, `over_challenges` | "1_sum", "%1$s_sums", "%1$s_shakes", "%1$s_challenges" | the first half; steps, squats and jumping jacks from `Counts` (T07) |
| `over_second`, `over_seconds` | "1_second", "%1$s_seconds" | the second half, under a minute; from then on `Durations.exact` |
| `over_streak` | "%1$s mornings in a row" | `icon_stats`, SOLVED |
| `over_marked` | "It’s marked in your statistics" | `icon_stats`, STOPPED |
| `over_next_at` | "Next alarm %1$s" | `icon_bell`, `Times.dayAt`: "tomorrow at 06:30" |
| `over_ask` | "I’ll ask if you’re up at %1$s" | `icon_ask`, always the first fact |
| `over_left`, `over_left_none` | "%1$s left after this one", "That was the last snooze" | `icon_snooze`, `Counts.of(SNOOZES, …)` |
| `over_close`, `over_ok`, `over_yes`, `over_no` | "Done", "OK", "Yes, by itself", "No, I had to open it" | buttons |
| `over_snoozed_title`, `over_snoozed_no_name` | "%1$s is snoozed", "Your alarm is snoozed" | the notification |
| `over_channel_snoozed`, `over_channel_snoozed_why` | "Snoozed alarms", "Says when a snoozed alarm rings again." | its type in Android's settings |

Which facts a screen has, in this order. A value that isn't known is no line, never a gap or a zero:

| Kind | Facts |
|---|---|
| SOLVED | the question to come, what was solved, the streak; the next alarm only without a wake-up check, as in `up-wake-up-check.png` |
| STOPPED | the question to come, "marked" (not for a nap); the next alarm only without a wake-up check |
| NAP | the next alarm |
| SNOOZED | the snoozes left |
| NEXT_ALARM | what became of the first one |
| TEST | none |

**What can happen meanwhile**

| What | What follows | Held by |
|---|---|---|
| Another alarm was waiting | "Next alarm", 2 s later it rings; "You're up" only after the last one | `twoAlarmsOneSecondApart`; by hand |
| An alarm, a nap or "Are you up?" becomes due while the screen is there | the ring takes the window at once, with sound as always | `aNewRingReplacesIt`; by hand |
| The question of a test stays open all night | the display goes dark; the alarm lights it and rings | by hand |
| A second tap on the button | nothing: the window is closing | `aSecondTapDoesNothing` |
| The phone is turned | same screen, the time goes on | `turningGoesOn` |
| Home or the display goes off | it closes by itself behind it | by hand |
| The process ends, or this screen crashes | no such screen; everything was set before it appeared, and a waiting alarm has its RESCUE | `twoAlarmsOneSecondApart`; by hand |
| The alarm was solved before the first unlock | "You're up" without the streak | `beforeTheFirstUnlock` |
| The phone's storage hangs | silence after 0.5 s, the screen after 0.5 s more, with what is known; the rest is added | `aStorageThatHangsHoldsNothingUp`, `whatComesLateFindsItsPlace` |
| Notifications are not allowed | the screen as always, no notification | `withoutThePermissionNothingHappens` |

Provides:

    // OverState.kt, package com.ultimatealarm.app.ring
    enum class OverKind { SOLVED, STOPPED, SNOOZED, NAP, TEST, NEXT_ALARM }
    data class OverState(
        val kind: OverKind, val at: Instant, val alarmId: Long, val name: String? = null, val done: Done? = null, val streak: Int? = null,
        val nextAlarm: Instant? = null, val checkAt: Instant? = null, val ringsAgainAt: Instant? = null, val snoozesLeft: Int? = null,
        val napped: Duration? = null, val nextName: String? = null, val before: OverKind? = null, val inStatistics: Boolean = true) {
        data class Done(val what: What, val count: Int?, val type: ChallengeType?, val took: Duration)
        enum class What { SUMS, STEPS, SQUATS, JUMPING_JACKS, SHAKES, CHALLENGES, ONE }      // ONE: no number, the name of `type`
        val closesAfter: Duration?           // NEXT_ALARM 10 s, SNOOZED 5 s, TEST null; the others 20 s with checkAt, else 10 s
    }
    object Over { val state: StateFlow<OverState?>;  fun show(state: OverState);  fun add(alarmId: Long, change: (OverState) -> OverState);  fun clear() }
    // OverScreen.kt, package com.ultimatealarm.app.ui.ringing
    class OverActions(val onClose: () -> Unit, val onOpenedByItself: () -> Unit, val onHadToOpen: () -> Unit)
    @Composable fun OverScreen(state: OverState, actions: OverActions, clock: Clock = Clock.systemDefaultZone(), staysOpen: Boolean = false)
    object OverTags { const val TITLE = "over_title";  const val DONE = "over_done";  const val YES = "over_yes";  const val NO = "over_no" }
    // SnoozedNotification.kt, package com.ultimatealarm.app.ring. Tag "snoozed", number = alarm
    object SnoozedNotification { const val CHANNEL = "snoozed";  fun show(context: Context, alarmId: Long, name: String?, until: Instant);  fun cancel(context: Context, alarmId: Long) }
    // StatsRecorder: suspend fun streak(now: Instant, zone: ZoneId): Int

- `Over.add` does nothing if no screen is there, or the screen is another alarm's. It may be called on any thread.
- **For T56 and every script:** RingingActivity in front no longer means that something rings. Ask `RingingSession.isRinging`, or `state:started` in
  `dumpsys audio`. `wait_for_ringing_screen` in `scripts/e2e-lib.sh` stays right as it is used: after `sleep_phone` and a new `RING_START`.
- For T56: a snooze that ends on the list (switched off, deleted, changed) still has its notification until its time has passed. T56 takes it away.
- For T57: one call of `Digits` in `OverScreen.kt`.
- Stored: `nap_minutes`, see step 1. `test_passed` (T33) gets its first true here.

Leave alone:
- The order of an end, its 0.5 s and 5 s, and what is set: T19. Only `quiet` moves, by one line, and step 3 reads two things more after everything is set.
  The gap of 2 s between two alarms, and the queue (ADR-023, ADR-028).
- `PlainRingingActivity` (T02), the player and the focus for music (T12, T45): whoever stops the player has ended both.
- `RingingScreen.kt`, `SnoozeButton.kt` (T51, same wave). `TestSection.kt`, `ListRoute.kt` and the sentence they show when a test has been started,
  `test_alarm_scheduled` in `strings.xml`: T34 wrote it, and T53 works on the list in this wave.
- "Are you up?" and its "I'm up" (T37): no "You're up" follows it.

Tests first:

`app/src/test/kotlin/com/ultimatealarm/app/ring/OverStateTest.kt` (new; all fail today, because nothing of it exists):
- `eachEndHasItsScreen`: each row of the table in step 1, for MAIN, SNOOZE and WAKE_CHECK_DEADLINE too; an alarm that ended with the reason TEST is SOLVED.
  (R-161)
- `itClosesInTime`: 10 s, 20 s with a check (STOPPED too), 5 s, TEST never, NEXT_ALARM 10 s, also with a check. (R-162)
- `aNewRingReplacesIt`: `Over.show`, then `RingingSession.begin`: `Over.state` is null, and at no moment are ring and Over both null (collect both). (R-161)
- `lateFactsNeedTheirScreen`: `add` after `clear`, and for another alarm: nothing. `with` a waiting alarm, twice: NEXT_ALARM, and `before` is SOLVED both
  times. `with` an `AfterSilence` of nulls: the same state.
- `whatTheWindowShows`: a ring and an Over: RING. No ring, an Over, `opened`: OVER. The same, not opened: CLOSE. Nothing: CLOSE.
- `itSaysWhatWasSolved`: three sums; Math as the replacement of Shake: three sums; 40 shakes; 60 steps; Color Hunt: no number; two steps: two challenges; a
  run that isn't complete: null. (U-30)
- `noOpensWhatIsInTheWay`: only FULL_SCREEN: its page; RINGING_TYPE and FULL_SCREEN: the first; NOTIFICATIONS: null; BATTERY_RESTRICTED alone: null. (R-515)
- `aNapRemembersItsLength`: `keep(20)`, `take` 20 min, `take` again null; `keep(20)`, `keep(null)`: null.
- `theSnoozedNotificationIsQuiet`: "Work is snoozed", "Rings again at 06:41", importance LOW, no action, no sound, a timeout at 06:41, one for each of two
  alarms; `cancel` takes only its own. Language "ja": the same text. (R-407, U-31)
- `withoutThePermissionNothingHappens`: `ShadowNotificationManager.setNotificationsEnabled(false)`: no exception.

`app/src/test/kotlin/com/ultimatealarm/app/ring/RingEndTest.kt` (from T19, with its `FakeHost`):
- `theSilenceComesFirst`: solved, emergency stop, snoozed: when `Over.state` first has a value, `FakeHost.silent` is true; and `RingingSession.state` is
  null only after that. Fails today: no value. (R-161)
- `nothingWaitsForTheScreen`: a `StatsDao` that never answers: after at most 5 s the next ring is set and `FakeHost.released` is true; the screen is there
  without streak and next alarm. Guard, and the last half fails today.
- `twoAlarmsOneSecondApart`: the second waits: NEXT_ALARM with "Work" and "Class", and the RESCUE of the second is set 2 s ahead **before** `Over` has a
  value. It begins: `Over` is null. Solved: SOLVED. Fails today. (R-162, U-106)
- `aSnoozeSaysWhen`: `ringsAgainAt` is the time that is set, `snoozesLeft` 1; the notification is there. A snooze that failed: neither. Fails today. (R-407,
  U-31)
- `theCheckIsPromisedOnlyIfItIsSet`: the scheduler throws for WAKE_CHECK: `checkAt` null. Otherwise exactly the time that is set. (R-161)
- `aStorageThatHangsHoldsNothingUp`: the rig of `aMirrorThatHangsDoesntEither` (T19), with a real thread for `appScope`: from `endRing` on every member of
  the mirror blocks at a latch. `mirror.onCall` also notes the thread, and on the main thread it throws instead of blocking, or the test would wait for itself. A with "Are you up?" after 5 minutes, alarm 2, "Class", in the queue. Fails today: no
  value. It also fails if `quiet` reads the name itself. (R-161, R-162)
  - Solved: at most 0.5 s after the silence `Over.state` is SOLVED, with `checkAt`, `nextName` and `nextAlarm` null, and `RingingSession.state` is null. A
    task posted to the main thread in between has run. The latch opens: NEXT_ALARM with "Class", `before` SOLVED, and the RESCUE of 2 was set before that.
  - The same without alarm 2: after the latch SOLVED with `checkAt` 07:21. With `Over.clear()` before the latch opens: null, and it stays null.
  - A nap of 20 min: `napped` is null, and still null after the latch. Snoozed: SNOOZED with `ringsAgainAt` 07:26 at once.
  - In none of them was a member of the mirror called on the main thread.
- `lateFactsComeAfterTheHistory`: streak 6 counts today's ring, `nextAlarm` tomorrow 06:30.
- `noScreenForOthers`: EDIT asked for (T28), `interrupted`, `finishSaving`: `Over.state` stays null. Guard.
- `beforeTheFirstUnlock`: locked, solved: SOLVED, no streak, no look into the database.

`app/src/test/kotlin/com/ultimatealarm/app/ui/ringing/OverScreenshotTest.kt` (new), `ScreenRig(checkAccessibility = true)`, each 2,500 ms after it appeared,
nothing of it exists today. In every test here `compose.mainClock.autoAdvance = false` stands before `show`, and time goes by only with `pass(time)` of T32
(`fun ComposeTestRule.pass(time: Duration)` in `RingingScreenBehaviourTest.kt`, same package). The screen counts with `SystemClock.elapsedRealtime()`, and
that stands still in Robolectric if only `compose.mainClock` moves: then the screen would never close, and a test that wants it to stay would pass for the
wrong reason.
- Pictures: `over_solved`, `over_check`, `over_snoozed`, `over_stopped`, `over_nap`, `over_test`, `over_next` in `Shape.ALL`; `over_solved_cobalt`,
  `_graphite`, `_twelve` (`Phone(hours24 = false)`), `_still` (`noAnimations`), `over_snoozed_still`, `over_facts_missing`, `over_long_name`.
- `whatIsMissingLeavesNoGap` (picture `over_facts_missing`): SOLVED without any fact: only word, sentence and button; NAP without a length: "14:36. Your nap
  is over."
- `itClosesByItself`: after 9.9 s `onClose` 0 times, after 10.1 s once. With `checkAt` at 20 s, SNOOZED at 5 s, TEST after 5 minutes not. (R-162)
- `itStaysForAScreenReader`: `staysOpen`: after 5 minutes none has closed, but NEXT_ALARM after 10 s. (R-162)
- `turningGoesOn`: 6 s, `rig.recreate(Shape.TURNED)`, 4.1 s: closed once.
- `whatComesLateFindsItsPlace`: SOLVED, `checkAt` comes after 6 s: its line is the first fact, and it closes at 20 s, not at 10 s. SOLVED turns into
  NEXT_ALARM after 9 s: "Next alarm", "Class rings in 2 seconds", "Work is done", `paneTitle` too; it closes at 19 s. (R-162)
- `aTapRightAwayIsNoAnswer`: TEST, a tap on YES after 200 ms: nothing. After 450 ms: once. (R-515)
- `aSecondTapDoesNothing`: two taps on "Done": `onClose` once. YES, then NO: only the first.
- `backIsTheButton`: Back: `onClose` once; for TEST neither answer is called.
- `wordAndSentenceAreOneTitle`: `paneTitle` is "You’re up. 06:32. The alarm is off."; the word is a heading.
- `everythingIsInSight`: `Shape.ALL`: the buttons lie whole inside the window; in `SMALL` every fact can be scrolled to.

`app/src/test/kotlin/com/ultimatealarm/app/data/StatsRecorderTest.kt`: `theStreakIsTheOneOfTheStatistics`: six solved days: 6; an emergency stop today: 0.
Fails today: not there.

`app/src/test/kotlin/com/ultimatealarm/app/ui/main/NapViewModelTest.kt` (T23): the new parameter, with Robolectric's context; `start(20)` keeps 20 min,
`cancel` nothing. Fails today: nothing keeps it.

Check by hand, beyond step 6 of `docs/prompts/4-build.md`, with a PIN set and the phone locked. `ctl` is `adb shell am broadcast -a
com.ultimatealarm.app.debug.CONTROL -p com.ultimatealarm.app.debug --es cmd`:
- `ctl alarm --ei minutes 1`, solve: silence, then "You’re up" over the lock screen, closed after 10 s. While it is there, `adb shell dumpsys activity
  services com.ultimatealarm.app.debug` has no RingingService, and `adb shell dumpsys power` no wake lock of the app. (R-161)
- `ctl alarm --ei minutes 2` twice within the same minute. Solve the first: "Next alarm", 2 s later the second sounds (`dumpsys audio`: `state:started`,
  `USAGE_ALARM`), with its own challenge from the start and tumbling digits. Solve it: "You’re up". Once more with an emergency stop and once with a snooze
  for the first. (R-162)
- `ctl test --ei seconds 5`, solve, leave the question open, wait until the display is dark. `ctl alarm --ei minutes 1`: the display lights up, the alarm
  rings in the same window, and solving ends it. On API 26, 31, 34 and the newest.
- The same with the question open and the app killed: `adb root`, then `adb shell kill -9 <pid>` with the number from `adb shell pidof
  com.ultimatealarm.app.debug`. Ask `pidof` again: it must print nothing, or another number. No screen comes back, and the alarm rings. (`run-as … kill`
  looks as if it worked, but doesn't on API 31.)
- An alarm with a wake-up check, set in the editor: "I’ll ask if you’re up at …" is the time at which the question comes.
- Snooze: 5 s "Snoozed", dark; the notification lies there silently, has no button, a tap opens the list; it is gone when the alarm rings. (R-407)
- Test, as the list starts it: "Lock your phone now, …" (T34), lock: "Yes, by itself": the list has only "New alarm". Then `adb shell pm clear
  com.ultimatealarm.app.debug`, on API 34 or later `adb shell appops set com.ultimatealarm.app.debug USE_FULL_SCREEN_INTENT deny`, test again: the sound
  comes, the display stays dark; open it from the notification, solve, "No, I had to open it": the PIN, then Android's page for full-screen alarms. (R-515,
  U-81)
- A nap of 10 min: "You napped for 10 min."
- What TalkBack says can't be heard on an emulator without it. The test holds the title of the pane; the final demo after T58 is the first time somebody
  hears it.

Documents: this brief. For the pull request (T58): R-161, R-162, R-407, R-515 and ADR-073 are written already and stay as they are. `docs/STRINGS.md` gets
the strings of `strings_over.xml`; `docs/DEMO.md` the seven screens; `PRIVACY.md` needs nothing (the length of a nap is removed when it rang).

Done when:
- Every test above passes, and each that fails today was seen failing.
- The pull request shows the seven screens upright, `over_solved` turned and with large text, each beside its picture of the design, and says that today the
  window just closes.
- The pull request has, for API 26, 31, 34 and the newest, the lines of `dumpsys audio` for the second of two alarms and for the alarm behind an open
  question.
- `scripts/emulator-e2e.sh` and every script in `scripts/e2e/` are green on all four versions: a screen that stays open after a ring must not disturb them.
- `RingEnd` has changed only in its parameters, at the end of step 3, around `quiet` and in `saved`.

Found on the way:
