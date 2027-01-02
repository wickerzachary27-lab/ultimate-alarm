# T43 The ringing screen says why it rings, and is never empty

Status: open · Wave: 6 · Depends on: T02, T19, T25, T28, T36 · Size: medium

Goal: From the first picture on you see the time, the alarm's name and why it rings. If the challenge was replaced, a line says what and why.

Answers: E-28, A-15, U-27, U-105, U-107, U-113, U-148, V-13. Movement M14. Requirements: R-157, R-158, R-205, and from R-170 "its own challenge takes the place of Math as long as nothing was solved". Decision: ADR-066.
Partly: U-98 (the list repeats the last replacement: T53). R-205 "Your replacement challenge": T51. R-170, the button "Unlock to snooze": T51; until then its place stays empty.

Design:

- `docs/design/screens/ringing-why.png`, `ringing-loading.png`, `ringing-before-first-unlock.png`, `ringing-backup-from-start.png`, `ringing-backup-halfway.png`, `ringing-screen-reader.png`, `ringing-after-sunrise.png`,
  `large-text-small-phone-ringing-loading.png`. In them "1 left" and "Unlock to snooze" are T51's, "or just tap, in 15 min" is T32's, sums and keys T30's.
- `docs/design/spec.md`, "Ringing: what all challenges share": "Why it rings", "Why it's another challenge", "First moment". "Motion": the row "The ring after a sunrise". Page code: `UA.screens.loading` in `docs/design/assets/code/screens-ring.js`.

Decided here:

- (seen) Four sentences the design doesn't have, for the other reasons of R-205: no camera in the phone, text or codes can't be read, a movement can't be counted, nothing scanned yet. They follow the two that it has.
- (seen) One note at a time. What solving does now comes first (the line for a snooze, T25), then the replacement, then an early ring. An early ring is the rarest, and the person has just started it.
- (seen) If Math stands there because the alarm couldn't be read within 2.5 s, no note says so. It is over as soon as the alarm is read, and there is nothing anyone could do.
- (seen) Digits that were typed but not sent are gone when the alarm's own challenge takes over. Only what was solved counts as solved. A wrong answer stays counted.
- (seen) After a sunrise the window stays at full brightness until the ring is over. Without this it would get dark at the moment of getting up (V-13). Only the ground fades. Text and digits change at once when 80 % of the way is done:
  in Cobalt, dark text on white turns into white text on blue, and if both faded, they would be the same grey in the middle (1.0 : 1). This way it is never below 4.1 : 1.
- The name in the head is "Alarm" if the alarm has none, for a nap and for a test too.
- A ring that is carried on, a queued one and a second call keep the reason of the event they stand for, because their kind is the same (T08, T19).
- A turn while the alarm is being read starts the 2.5 s again. That is at most once more, and the sound goes on.
- No copy of the state in the activity any more. The last state stays as the picture until the window is closed, so nothing disappears for a moment at the end.
- What was replaced is remembered only if somebody can do something about it: camera not allowed, no picture, can't scan, no sensor, nothing registered. Not the phone that is locked, not the screen reader, not what the person asked for.
- Deleting an alarm leaves its entry behind. An id is used again only after the alarm file was made anew (T59), and T53 shows an entry only on its own day.

Change: in `app/src/main/kotlin/com/ultimatealarm/app/`, unless a path says otherwise.

1. New: `app/src/main/res/values/strings_ring_reasons.xml`

   | Name | Text |
   |---|---|
   | `reason_snooze` | Snooze is over |
   | `reason_not_up` | You didn’t answer “Are you up?” |
   | `reason_nap` · `reason_test` | Your nap is over · This is a test |
   | `reason_loading` · `reason_no_name` | Getting your challenge · Alarm |
   | `reason_sunrise_title` | Gentle wake-up |
   | `reason_early_up` | Solve this and the alarm won’t ring |
   | `reason_early_off` · `reason_early_change` · `reason_early_delete` | Solve this to switch the alarm off · Solve this to change the alarm · Solve this to delete the alarm |
   | `reason_note_permission` | %1$s instead of %2$s: the app isn’t allowed to use the camera. |
   | `reason_note_no_camera` | %1$s instead of %2$s: this phone has no camera. |
   | `reason_note_sensor` | %1$s instead of %2$s: this phone can’t count it. |
   | `reason_note_registered` | %1$s instead of %2$s: nothing is scanned for it yet. |
   | `reason_note_no_picture` | The camera gave no picture. Here is your replacement. |
   | `reason_note_cant_scan` | This phone can’t read text or codes right now. Here is your replacement. |
   | `reason_note_locked` | It’s always Math until you’ve unlocked the phone after a restart. |
   | `reason_note_reader` | %1$s instead of %2$s, because a screen reader is on. |

2. New: `app/src/main/kotlin/com/ultimatealarm/app/ring/RingReason.kt`, as under "Provides". `of`: null if `state.early != null` (the note says more). SNOOZE, WAKE_CHECK_DEADLINE, NAP and TEST have a reason, every other kind has none. Write the `when` without `else`, so that a new kind has to be decided.

3. New: `app/src/main/kotlin/com/ultimatealarm/app/ring/ReplacementNotes.kt`, as under "Provides".
   - `Replacement.of(state, run, stepIndex, shown, assistive, hasCamera)`: the first that fits:
     1. `run.standIn == LOCKED` → NOT_UNLOCKED. It stays as long as this run is shown, also after the unlock if something was solved by then.
     2. `run.backupReason(stepIndex)`: NO_CAMERA and NO_PICTURE → NO_PICTURE; CANT_SCAN; NO_SENSOR; NO_CODE → NOTHING_REGISTERED; TOO_DARK and ASKED → ASKED, because someone took the offer.
     3. `steps[stepIndex].missing`, if `substitutedFor` is set: UNLOCKED_STORAGE → NOT_UNLOCKED; CAMERA → NO_PERMISSION, or NO_CAMERA with `hasCamera = false`; ACCELEROMETER, STEP_SOURCE → NO_SENSOR; REGISTERED_CODE, REGISTERED_TEXT → NOTHING_REGISTERED. In this order, if there are two.
     4. `assistive` and `shown` isn't the challenge that would stand here otherwise → SCREEN_READER.
     `asked` is `substitutedFor`, or the step's own type.
   - `internal fun hasCamera(context: Context): Boolean` in the same file: `packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)`, as `Capabilities.available` asks it. Not the permission: whoever only has to allow the camera must read
     NO_PERMISSION. RingingScreen asks it once (`remember`), RingingActivity once in `onCreate` for what it remembers (step 9).
   - `text(res)`: names through `Names.challenge(type)` (T07). ASKED gives null; T51 writes its sentence.
   - `icon`: `R.drawable.icon_lock` for NOT_UNLOCKED, `R.drawable.icon_access` for SCREEN_READER, otherwise `R.drawable.icon_swap`.
   - `ReplacementNotes`: preferences "replacement_notes" in normal storage, key = alarm id, value JSON. In no backup: `app/src/main/res/xml/backup_rules.xml` and `data_extraction_rules.xml` name what is taken along, and this isn't there. Reading never throws; what can't be read is none.

4. `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ChallengeRun.kt`: a last constructor parameter `val standIn: StandIn? = null`, `enum class StandIn { LATE, LOCKED }`: "Math in place of an alarm that hasn't been read". `startOver()` passes null on, so that after a snooze that failed nothing
   solved can be undone any more.

5. `app/src/main/kotlin/com/ultimatealarm/app/ring/RingingSession.kt`
   - `challengeRun(standIn: StandIn? = null, resolve)`. New `val hasRun: Boolean`.
   - `takeLateAlarm(resolve): Boolean`, `@Synchronized`, called on the main thread, where answers are counted too. False without a run, without a `standIn`, if `chain.index > 0`, or if the share of `run.challenge(0).value` is above 0. Otherwise a new run with the steps of `resolve()`, the same `random`,
     `awake` and `failures`, no `standIn`, and `runGeneration` goes up. Log: `CHALLENGE_LATE taken=true|false`.
   - Nothing here changes `startedAt`. The digits and the emergency stop hang on it (T25, T32).

6. `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ChallengeHost.kt`
   - `internal fun shownType(step, stepIndex, alarm, run, assistive): ChallengeType` comes out of the host, which uses it. So note and challenge can't disagree.
   - `rememberAssistiveTechOn()` becomes `internal`. The sentence "Accessibility is on: …" and its column go; the log line stays. The note stands in the frame now.

7. `app/src/main/kotlin/com/ultimatealarm/app/ui/ringing/RingingScreen.kt`
   - `FrameHeader(name = state.label.ifEmpty { reason_no_name }, reason = RingReason.of(state))`. T25's `paneTitle` goes: the window has the title now, and with both it would be spoken twice.
   - New parameters `loading: Boolean = false` and `assistive: Boolean = rememberAssistiveTechOn()`. It asks once and gives the answer to host and note.
   - With `loading`: the frame as always with an unused run, no Snooze, no note, `EmergencyPlace` as always, and in place of `ChallengeHost` `FrameSlots(FrameLayout.KEYS, title = { "Getting your challenge" }) { Spacer(150 dp, in LOW and WIDE 0) }`. KEYS, because that is how the first frame of each challenge stands
     (T25), so clock, name and stop don't move when it comes. The line is a `LiveRegionMode.Polite`. The digits are the same object before and after, so they don't jump.
   - In `under`: T25's line for a snooze; else `Replacement.of(…)?.text(res)` with its icon; else the early ring: `early.then` null → `reason_early_up` with `icon_sun`, otherwise `reason_early_off`, `_change`, `_delete` with `icon_bell`. One `NotePlate` (T21), tag `RingingTags.NOTE`.

8. `app/src/main/kotlin/com/ultimatealarm/app/ui/ringing/RingingRoot.kt`: `loading`, `afterSunrise` and `assistive`, all with a default. With `afterSunrise` the theme is `LookTheme(set, LookGround.RINGING, colors = dawnTo(set, share))`:
   `dawnTo` = `(if (share < 0.8f) dawn else ring).copy(ground = lerp(dawn, ring, share).ground)`, `dawn` and `ring` from `LookSets.colors`. `share` is 0 for 2 s, then goes to 1 in 1 s; without `LocalMotion` it jumps after 2 s. At 1 hand over exactly the colours of RINGING, or a picture would
   differ by rounding. The theme stays the same call all the time: a second one around it would build the challenge anew.

9. `app/src/main/kotlin/com/ultimatealarm/app/ring/RingingActivity.kt`. `show()` and its copy `s` go.
   - New in this file `@Composable internal fun LiveRinging(before, services, clock, escape, afterSunrise, resolve: (RingState) -> List<ResolvedChallenge>, actions: (RingState, ChallengeRun) -> RingingActions)`. It follows `RingingSession.state`; if that becomes null, it goes on showing the last one.
   - Everything of one ring stands in `key(state.alarmId, state.startedAt)`. In it: `waited` becomes true 2.5 s (`LOAD_WAIT_MS`) after the first picture. Ready is: `hasRun`, or the alarm is there, or `locked`, or a nap or a test (`alarmId < 0`), or `waited`. Until then `loading = true`. Once ready, never again.
   - Then `RingingSession.challengeRun(standIn) { resolve(state) }`, remembered by generation: `standIn` is null with an alarm, a nap or a test; otherwise LOCKED if `locked`, else LATE.
   - `LaunchedEffect(state.alarm)`: with an alarm `takeLateAlarm { resolve(state) }`. After the unlock the alarm arrives in the same way (T36).
   - `before`: while this screen still has to start the ring itself (`RingFromScreen`, T02), `RingState(id and kind from the intent, clock.instant(), alarm = null, locked = false)` always shows `loading`. It never goes into the session. An emergency stop in that time calls `RingFromScreen.stop()`, which from
     now on also keeps it from starting a sound again, and is handed to the service as soon as the ring is there. Otherwise the stop would do nothing, and that is the one button that always has to work.
   - `setContent` comes at once in `onCreate`. `CrashGuard.screen` stays first and `CrashGuard.screenOpened()` right before `setContent` (T02). When the state becomes null: `finish()`, as today.
   - `setTitle(ringTitle(resources, label))` before `setContent`, and again if the name comes later: `ring_screen` with the name, otherwise `ring_screen_no_name` (T25).
   - `bright` = `SunriseActivity.justShown`, read once in `onCreate` without a saved state, kept in `onSaveInstanceState`. `afterSunrise` is `bright` only without a saved state, so a turn doesn't begin the 2 s again. While `bright`, a `DisposableEffect` inside the ring's `key` sets the window's `screenBrightness` to 1 and on
     leaving to `BRIGHTNESS_OVERRIDE_NONE`. In that place, because from T52 on the window stays open after the ring.
   - Remembering: when a ring ends with a solved challenge or the emergency stop, not for a snooze, and only with `state.alarm != null` and `alarmId >= 0`. Of the steps up to the one that was reached, the first with one of the five causes → `put`, with `at = state.startedAt`. Solved, and no step was replaced at all → `clear`. In
     `appScope.keepGoing("REPLACEMENT_NOTE_FAIL")` (T03), after the command to the service: a write must not hold up the end of a ring.

10. `app/src/main/kotlin/com/ultimatealarm/app/wake/SunriseActivity.kt`: `companion object { val justShown: Boolean }`: true while it is in front, and up to 3 s after `onPause`, measured with `SystemClock.elapsedRealtime()`. Nothing else; T55 rewrites the file and keeps this.

11. `app/src/main/AndroidManifest.xml`: `android:label` of RingingActivity is `@string/ring_screen_no_name`, of SunriseActivity `@string/reason_sunrise_title`. Android reads the label before any of our code runs.

Provides:

```kotlin
// com.ultimatealarm.app.ring
enum class RingReason(@StringRes val text: Int) { SNOOZE_OVER, NOT_UP, NAP_OVER, TEST; companion object { fun of(state: RingState): RingReason? } }
@Serializable enum class ReplacementCause { NOT_UNLOCKED, SCREEN_READER, NO_PERMISSION, NO_CAMERA, NO_PICTURE, CANT_SCAN, NO_SENSOR, NOTHING_REGISTERED, ASKED }
data class Replacement(val asked: ChallengeType, val used: ChallengeType, val cause: ReplacementCause, val at: Instant) {
    @get:DrawableRes val icon: Int;  fun text(res: Resources): String?                       // null for ASKED until T51
    companion object { fun of(state: RingState, run: ChallengeRun, stepIndex: Int, shown: ChallengeType, assistive: Boolean, hasCamera: Boolean): Replacement? } }
object ReplacementNotes { fun last(context: Context, alarmId: Long): Replacement?            // never throws
    fun put(context: Context, alarmId: Long, replacement: Replacement);  fun clear(context: Context, alarmId: Long) }
RingingSession.takeLateAlarm(resolve: () -> List<ResolvedChallenge>): Boolean;  val RingingSession.hasRun: Boolean
// com.ultimatealarm.app.ui.ringing
RingingRoot(…, loading: Boolean = false, afterSunrise: Boolean = false, assistive: Boolean = rememberAssistiveTechOn())
// com.ultimatealarm.app.wake
SunriseActivity.justShown: Boolean
```

- T52 and T56 change RingingActivity next. They keep: no copy of the state, `setContent` at once, everything of one ring inside its `key`, and no ring without a way to end it. T57: while `loading` is true no challenge is open.
- T51 fills in the sentence for ASKED, draws "Unlock to snooze", and takes T25's line for a snooze out.

Leave alone: what the service does and when it reads the alarm (T19, T36), `app/src/main/kotlin/com/ultimatealarm/app/ring/RingPlans.kt`, `PlainRingingActivity` (T02), the eight challenges, the notification's text (T56), the sunrise's own look (T55).

Tests first:

New: `app/src/test/kotlin/com/ultimatealarm/app/ui/ringing/RingReasonsTest.kt`, form and helpers of `RingingScreenBehaviourTest` (T16: `ringState`, `runOf`, `Recorded`, `answerMath`, `holdEmergencyStop`). `RingingSession.end()` before and after each test. "Live" is `LiveRinging` with a real `RingingSession`; its
`resolve` gives Math without an alarm and the alarm's own plan with one.

- `theFirstPictureHasEverythingButTheChallenge` (R-157, U-113), live: a ring without an alarm, no time has passed: "06:30", "Alarm", "Getting your challenge", `EMERGENCY_STOP`; no `QUESTION`, no `SNOOZE`. Held for 3.1 s, the stop answers. Before: `LiveRinging` doesn't exist, and the activity draws nothing.
- `aLateNameAppears` (A-15): then `RingingSession.update` with the alarm "Work", Memory, 3 snoozes: "Work", the tiles and `SNOOZE`, without "Getting your challenge". The bounds of clock and `EMERGENCY_STOP` are the same as before.
- `afterTwoAndAHalfSecondsMath` (R-157): at 2.4 s still loading, at 2.6 s `QUESTION`, without a note.
- `theAlarmThatComesLateTakesOver` (E-28): Math after 2.6 s, then the alarm with Memory: the tiles, `SNOOZE`. Turned (`rig.recreate()`): still the tiles.
- `whatIsSolvedStays`: the alarm arrives after: nothing; "4" typed; a wrong answer; one right sum; all three. The first three times Memory takes over, and `failures` stays 1 after the wrong one; the last two times Math stays, and `onSolved` comes once.
- `beforeTheFirstUnlock` (R-170, R-205, U-107), live, `locked = true`, a copy with "Work": Math at once, "Work", the note about the restart, no `SNOOZE`. `RingingSession.update { it.unlocked(alarm) }`: Memory, no note, `SNOOZE`. The same after one right sum: Math and the note stay, `SNOOZE` is there.
- `anOpenQuestionStays`: the emergency stop's sum is open while the alarm takes over: it still is, and its answer ends the ring.
- `theServiceIsNotThereYet`: `before` and no session: the first picture as above. The stop held: `onEmergencyStop` once. `RingingSession.begin(…)`: the ring goes on from there.
- `whyItRings` (R-158, U-105): SNOOZE, WAKE_CHECK_DEADLINE, NAP, TEST: the four sentences. MAIN, RESCUE: none. Before: "Wake up!" or nothing for all.
- `anEarlyRingSaysWhatSolvingDoes` (R-158): `EarlyRing(null)`, SWITCH_OFF, EDIT, DELETE: the four notes, no reason in the head.
- `eachReplacementSaysWhy` (R-205, U-27): a table with every `ReplacementReason` and every `Requirement` with its sentence and icon, and Shake with `assistive = true`. Camera halfway: `useBackup(0, NO_PICTURE)` while it is shown: the note appears with Math. `TOO_DARK` and `ASKED`: no note yet.
- `aCameraThatIsntAllowedIsStillACamera` (R-205): Color Hunt replaced because of `Requirement.CAMERA`, the permission not given: with `shadowOf(packageManager).setSystemFeature(FEATURE_CAMERA_ANY, true)` the note says "the app isn’t allowed to use the camera", with `false` "this phone has no camera".
- `oneNoteAtATime`: early ring, screen reader and `snoozeMode` at once: one node `NOTE`, the one about the snooze; without it the replacement.
- `remembered`: `put`, then `last` gives it back, also as JSON with an unknown cause or a broken text: null. Another alarm has none. `clear` takes it away.
- `theTitleSaysWhichAlarm` (R-158, U-148): `ringTitle`: "Alarm ringing: Work", "Alarm ringing". `theScreenHasAName` in `app/src/test/kotlin/com/ultimatealarm/app/ui/ringing/RingingScreenBehaviourTest.kt` keeps "Wake up!" is nowhere and asks for no pane title any more.
- `theBrightGroundGoes` (V-13, M14), for all three sets: a pixel of the ground at 0 s, 1.9 s and 3.1 s: #ffe9cb twice, then the set's own. With `noAnimations` at 2.1 s the set's own. A typed digit survives the change.
- `textCanBeReadAllTheWay`: `dawnTo` for shares 0 to 1 in steps of 0.01 and all sets: `ink` on `ground` at least 4.1. With both fading it is 1.0 in Cobalt.
- `justShown`: `Robolectric.buildActivity(SunriseActivity::class.java)`: false before, true in front, true 2.9 s after `pause()`, false after 3.1 s.

`app/src/test/kotlin/com/ultimatealarm/app/ring/ChallengeRunTest.kt`: `aLateAlarmKeepsThePerson`: `takeLateAlarm` keeps `random`, `awake` and `failures`, `runGeneration` goes up by one, and a second call is false. `afterAFailedSnoozeNothingTakesOver`: a LOCKED run after `startOver()`: false. `withoutAStandInNever`: false.

`app/src/test/kotlin/com/ultimatealarm/app/ui/ringing/RingingFrameScreenshotTest.kt`: `ringing_why`, `ringing_loading` (PHONE, SMALL, TURNED), `ringing_locked`, `ringing_replaced_start`, `ringing_replaced_halfway`, `ringing_reader` (PHONE, SMALL), `ringing_early_off`, `ringing_after_sunrise` in each set. Look at each beside its picture in `docs/design/screens/`.
Every picture that shows the head of the ringing screen is recorded anew and looked at, because the name now stands there; only the head may differ. Merge `main` in first, whichever of T38 and T43 came before.

`app/src/androidTest/kotlin/com/ultimatealarm/app/AccessibleAlternativeNoticeTest.kt`: `RingingRoot` with Shake and `assistive = true`; `NOTE` says "Math instead of Shake, because a screen reader is on." and ends above `TASK`.

Check by hand:

1. Snooze a ring and let it come back: "Snooze is over". A nap of a minute and the debug command `test`: their sentences.
2. Color Hunt with the camera not allowed: the note, and Math from the start. With the camera allowed, take it away under "Privacy" in the phone's quick settings (Android 12 and newer) while it rings: after about 5 s the note and Math.
3. PIN set, restarted, not unlocked: the note and the name. Unlock without solving: the alarm's own challenge is there within 2 s, and the sound doesn't stop. Once more, and solve one sum first: Math stays.
4. An alarm with gentle wake and the sunrise, brightness of the phone at its lowest: the screen stays bright when the ring begins, and `adb shell dumpsys window` shows `sbrt=1.0` for the ringing window until the ring is over. An emulator shows the value, not the light; the borrowed phone shows that.
5. TalkBack on, or `adb shell dumpsys accessibility | grep title=` with any such service on: "Alarm ringing: Work" when the screen opens, once.

Documents: this brief. For T58 in the pull request: "The ringing screen says why it rings, and why another challenge stands there."

Done when:

- All tests above are green and, apart from `withoutAStandInNever`, were seen failing first.
- `grep -rn "Wake up!\|Accessibility is on\|isn't available right now" app/src/main` finds nothing.
- `grep -n "paneTitle" app/src/main/kotlin/com/ultimatealarm/app/ui/ringing/RingingScreen.kt` finds nothing.
- Checks 1 to 3 and 5 by hand were done on Android 14 and the newest.

Found on the way:
