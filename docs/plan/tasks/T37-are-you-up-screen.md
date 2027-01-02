# T37 Are you up? as a full screen

Status: open · Wave: 5 · Depends on: T04, T07, T13, T14, T15, T18, T29 · Size: medium

Goal: The question fills the screen like the alarm does and counts down, and "I’m up" is the biggest button in the app. Nobody
misses it any more because a banner went away after four seconds.

Answers: U-86. Requirements: R-403 (its full screen; T29 built the rest). Spec rows: M15, D07.

Design: `docs/design/spec.md`, "Sunrise and "Are you up?"" (the part "Are you up?"), the rows ""Are you up?" appears" and
"Sunrise, "Are you up?"" in the tables of movement, the rows ““Are you up?”” in the table of contrasts. Pictures in
`docs/design/screens/`: `wake-check.png`, `wake-check-last-seconds.png`, `still-wake-check.png`, `turned-wake-check.png`,
`without-3d-wake-check.png` (this is what the app shows until T57), `large-text-small-phone-wake-check.png`. The page's code:
`UA.screens.check` in `docs/design/assets/code/screens-ring.js`.

Decided here:

- (seen) The screen opens through the full-screen intent of T29's notification, and in no other way. So Android decides: on a
  locked or dark phone the screen opens, and on one in use a banner with "I’m up" comes, which then waits in the list. Someone
  who is reading something isn't thrown out of it, and that they use the phone says half of it anyway.
- (seen) "I’m up" closes the screen, and the phone is where it was before. There is no "You're up" after it: that came after the
  challenge.
- (seen) The display stays on while the question is open, at most 3 minutes. Otherwise it would go dark after 30 seconds on many
  phones, and the alarm would ring again.
- (seen) When the time is up, the screen stands there with "0 seconds left" until the alarm rings, at most 10 s, also if the
  phone is turned meanwhile. Closing at once would show the lock screen for a moment. An answer before that time closes it at
  once.
- (seen) If another alarm starts to ring, its ringing screen takes the place. The question isn't lost: the notification stays,
  and T29 asks anew if its time runs out meanwhile.
- (seen) With T29's three minutes the line says "3 minutes left, then Work rings again", "2 minutes left …", and from 60 s on
  seconds. Whole minutes are rounded up, so that it starts with the same 3 minutes as the notification.
- The screen only ever says "I'm up". Closing it, Back, Home, turning the phone, the power key or a crash change nothing: the
  deadline of T29 is armed in AlarmManager, and the alarm rings. So this task can break the question, but never the alarm behind
  it.
- A question that comes while an older one still lies in the list would only update that notification, and then Android opens no
  screen. So `ask` takes the old notification away first.
- While the screen is in front, the notification's sentence is renewed each second, silently and without the full-screen intent.
  With it, some versions would try to open the screen each second.
- For TalkBack the time left is the title of the window when it opens, and a live region only in the two seconds in which it
  says 30 and 10. A live region all the time would speak every second. Whoever touches the line hears the time of that moment.

Change:

1. New: `app/src/main/kotlin/com/ultimatealarm/app/wake/WakeCheckScreen.kt`, pure drawing, no clock, no Android call. Signatures
   under "Provides".
   - `LookTheme` is set by the activity. The screen paints `Look.colors.ground` over the whole window, bars included, calls
     `BarIcons()` (T14), and keeps its content clear of bars and camera hole.
   - **One call of `Digits` in the file,** whatever the window looks like, because T57 adds `lively = true` there. Put it into a
     private composable that gets the Modifier and `least`: `Digits(rememberDigits(state.clock.digits, CrowdPose.RISING, done =
     share), modifier, least, spoken = time)`. `share` is `left / window`, held between 0 and 1: 1 stands, 0 lies. `time` is
     `clock.text`, with a space and `clock.half` after it if there is one.
   - Title "Are you up?" (`wake_check_question`), a heading, `Look.type.text62`, with `Look.window.bigText` `text36`.
   - Line: `wake_screen_left` with `WakeCheckNotifier.timeLeft(LocalResources.current, left)` and the name, or
     `wake_check_no_name` ("the alarm"). `Look.type.text20`, with bigText `text16Bold`. In the last 10 s `R.drawable.icon_warn`
     stands before it, 24 dp, 8 dp away, without a description.
   - Button: `MainButton(wake_check_up, onUp, big = true)` (T13), which brings 132 dp, 84 turned and 72 with large text. At most
     `Look.sizes.page` wide, in the middle. After the first tap it does nothing more.

   | Window | Order and sizes |
   |---|---|
   | tall | digits over the full width, as high as what is left; 34 dp; title; 12 dp; line, at least 54 dp high, so that the button doesn't jump when the line gets shorter; 30 dp; button, 16 dp from the sides and the bottom. Text 24 dp from the sides |
   | `bigText` | digits 170 dp high with `least = 430`; title and line scroll in what is left; the button stays at the bottom |
   | `wide` | digits left, 410 dp wide and at most half, 24 dp above the bottom; right, in the middle of the height: title, line, button, 16 dp apart, 24 dp from the sides |
   | neither, and `low` (split screen) | no digits; title and line scroll, the button stays |

2. New: `app/src/main/kotlin/com/ultimatealarm/app/wake/WakeCheckActivity.kt`, a plain `ComponentActivity` without Hilt, so that
   nothing of the database stands between the person and the answer.
   - `onCreate`: over the lock screen, display on and kept on, in the same way as `showOverLockScreen` in
     `ring/RingingActivity.kt` (two forms, because Android 8.0 knows only the window flags). It doesn't ask for unlocking.
     `enableEdgeToEdge()`. Then `LookTheme(rememberChosenLook(), LookGround.UP)` (T18, T04) around the screen.
   - It reads `WakeCheckNotifier.renew(context)` away from the drawing thread: once before the first picture, and while the
     activity is started each time the time left reaches a whole second, until 10 s after the deadline. So no second is skipped,
     also not 30 and 10. The same when it comes to the front again.
   - **What it shows then** is `asked = stillAsked(asked, renew(…), now)`, signature under "Provides". `now` is read after
     `renew` has come back: read before it, a call right at the deadline would look like an answer and close the screen. `asked`
     is the question it showed last. `renew` is null both after an answer and once the time is up, and only the deadline tells
     the two apart:

     | The last question | `renew` | Shown |
     |---|---|---|
     | none, or its deadline is ahead | a question | that one |
     | none, or its deadline is ahead | null | nothing: it was answered, or its alarm was deleted. Close at once |
     | deadline over, less than 10 s ago | whatever it gives | the last question, "0 seconds left" |
     | deadline 10 s ago or more | a question, or null | that one, or nothing: close |

   - The window of `done` is `WakeCheckNotifier.window(context)`, read once. The time shown is
     `rememberTimes(Clock.systemDefaultZone()).at(now)` (T07).
   - Before the first picture it sets the activity's `title` to the question and the line, with the resources of `inEnglish()`
     (T09): TalkBack says it when the window opens.
   - `onUp`: `WakeCheckNotifier.confirmAll(applicationContext)`, then `finish()`. On the main thread and in this order: when the
     screen is gone, the answer counts. Nothing waits for the returned Job.
   - It closes when `stillAsked` is null, and 2 s after `RingingSession.state` has a ring. Those 2 s are needed: as long as the
     app has a screen in front, Android lets the service open the ringing screen.
   - Back closes it. `onSaveInstanceState` keeps `asked`, and nothing else: alarm, name and deadline (`asked_alarm`,
     `asked_label`, `asked_until` in milliseconds). `onCreate` takes it from there as the last question. Without it a phone
     turned after the deadline would find nothing in T29's mirror and close. With it an old one does no harm: more than 10 s
     after its deadline it counts for nothing.

3. `app/src/main/AndroidManifest.xml`, beside SunriseActivity:

   ```xml
   <activity
       android:name=".wake.WakeCheckActivity"
       android:directBootAware="true"
       android:excludeFromRecents="true"
       android:exported="false"
       android:launchMode="singleInstance"
       android:showWhenLocked="true"
       android:taskAffinity="com.ultimatealarm.app.wakecheck"
       android:turnScreenOn="true" />
   ```

4. `app/src/main/kotlin/com/ultimatealarm/app/wake/WakeCheckNotifier.kt`:
   - In `ask`, before the notification is posted: `cancel(context)`.
   - The notification that `ask` posts gets `setFullScreenIntent(screen, true)`. `screen` is `PendingIntent.getActivity(context,
     2, WakeCheckActivity.intent(context), FLAG_IMMUTABLE or FLAG_UPDATE_CURRENT)`. Text and button still mean "I'm up".
   - New: `fun renew(context: Context): OpenCheck?`. Under `mirror.locked`: what `open` gives; if there is one, its notification
     again with the time that is left now, `setOnlyAlertOnce(true)` and no full-screen intent. Under the lock because
     `confirmAll` takes the notification away under the same lock; otherwise it could come back right after the answer. Never
     throws.

5. New: `app/src/main/res/values/strings_wake_screen.xml`: `wake_screen_left` "%1$s left, then %2$s rings again".

Provides:

- For T57, package `com.ultimatealarm.app.wake`:

  ```kotlin
  data class WakeCheckState(val clock: ClockText, val label: String?, val left: Duration, val window: Duration)   // label null: no name
  @Composable fun WakeCheckScreen(state: WakeCheckState, onUp: () -> Unit, modifier: Modifier = Modifier)
  object WakeCheckTags { const val LEFT = "wake_check_left"; const val UP = "wake_check_up" }
  ```

- For T56, whose script looks for it: `class WakeCheckActivity : ComponentActivity() { companion object { fun intent(context:
  Context): Intent } }`; `dumpsys activity activities` names it `.wake.WakeCheckActivity`.
- `WakeCheckNotifier.renew(context)`.
- In `WakeCheckActivity.kt`, pure: `internal fun stillAsked(last: OpenCheck?, open: OpenCheck?, now: Instant): OpenCheck?` and
  `internal val WAIT_FOR_RING: Duration` (10 s). Null: close.

Leave alone:

- When it is asked, how long the time is, the sound, and what an answer does: T29.
- 3D: T57 adds it in the one call of `Digits`.
- Bringing a screen back after the power key: that is for a ring (T56). Here the alarm itself follows within the minute.

Tests first: The first commit adds the names with empty bodies: a screen that draws nothing, an activity that stays open.

- New: `app/src/test/kotlin/com/ultimatealarm/app/wake/WakeCheckScreenshotTest.kt`, with the class header and `ScreenRig` of
  T07, `LookTheme(LookSet.…, LookGround.UP)`
  - Pictures, always with `ScreenRig.fixedClock`'s 06:30 and "Work": `wake_check` (52 of 60 s) in `Shape.ALL`, in Cobalt and
    Graphite `wake_check_cobalt`, `wake_check_graphite`; `wake_check_last_seconds` (8 s); `wake_check_minutes` (170 s of 180);
    `wake_check_half_day` with `Phone(hours24 = false)`; `wake_check_still` with `noAnimations`; `wake_check_long_name` in
    `Shape.SMALL` with the name "Early shift at the hospital, take the blue folder and the keys"; `wake_check_low` in
    `Shape("low", 411, 300)`. Before each, 2500 ms of the compose clock.
  - `theLineCountsDown`: 52 s "52 seconds left, then Work rings again"; 170 s "3 minutes left, …"; 1 s "1 second left, …";
    without a name "… then the alarm rings again" (R-403).
  - `itIsSaidAloudAtThirtyAndTen`: the node `LEFT` has a live region with 30 and with 10 s left, and none with 52, 31, 29 and 9.
  - `theButtonIsTheBiggest`: `UP` is at least 132 dp high, turned 84, in `SMALL` 72, and lies inside the window in every shape
    of `Shape.ALL`.
  - `aSecondTapDoesNothing`: two clicks, one call.
- `app/src/test/kotlin/com/ultimatealarm/app/wake/WakeCheckNotifierTest.kt` (from T29)
  - `theQuestionOpensTheScreen`: after `ask` the notification's `fullScreenIntent` starts WakeCheckActivity. Today it is null:
    U-86.
  - `renewingIsSilent`: `renew` 20 s after `ask` posts "Tap within 40 seconds or Work rings again." with `FLAG_ONLY_ALERT_ONCE`
    and without a full-screen intent. After `confirmAll` it returns null and posts nothing.
- New: `app/src/test/kotlin/com/ultimatealarm/app/wake/WakeCheckActivityTest.kt`, `@Config(sdk = [26, 35], application =
  Application::class)`, `ActivityScenario`, T29's checks in the real mirror
  - `theLastQuestionStaysForTenSeconds`, without an activity: each line of the table in step 2, with A's deadline at D and B's
    later. Last A and null: a second before D null; at D, 3 s and 9.9 s after it A; 10 s after it null. Last A and B: 3 s after
    D A, 10 s after it B. No last one: what `renew` gives.
  - `withNothingToAskItCloses`.
  - `anAnswerInTheNotificationClosesIt`: a deadline in 40 s; once the screen is there, `confirmAll`; at the next second it is
    finished.
  - `imUpCountsForAllAndCloses`: two deadlines; tap `UP`; neither is armed, and the activity is finished (R-403: one answer
    counts for every open check).
  - `leavingIsNoAnswer`: one deadline; Back, and in a second run `recreate()` and stop: the deadline is still armed, and after
    `recreate()` the same alarm and time stand there. A guard for "Leaving the screen … is no answer" in R-403: it passes with
    the empty activity too, and fails as soon as somebody confirms in `onStop`.
  - `aRingTakesItsPlace`: `RingingSession.begin` for another alarm; 2 s later it is finished, and the deadline is still armed.
  - `whenTheTimeIsUpItWaitsForTheRing`: a deadline one second ahead, and the test waits for it in real time, because `open` asks
    `Instant.now()`. Then "0 seconds left, then Work rings again" stands there, and after `recreate()` too, although the mirror
    has nothing open.
  - `aTurnedPhoneKnowsTheLastQuestion`: `Robolectric.buildActivity(WakeCheckActivity::class.java).setup(bundle)` with an empty
    mirror and the three values of the saved state. Deadline 3 s ago: "0 seconds left". 11 s ago, and in a third run 20 s ahead:
    finished.
- `app/src/test/kotlin/com/ultimatealarm/app/ManifestExposureTest.kt`: `theWakeCheckScreenIsOnlyForTheApp`:
  `.wake.WakeCheckActivity` has `exported="false"`, `directBootAware="true"` and `showWhenLocked="true"`. The helper `receiver`
  becomes `entry(manifest, tag, name)`; the tests that are there keep what they ask. Nobody but the app itself may open a screen
  that says "I'm up".

Check by hand: on the emulator, alarm "Work" with a wake-up check of 3 minutes, the shortest there is, Math:

- **Locked and dark.** Solve the alarm, press the power key. After 3 minutes the display goes on by itself and the screen stands
  over the lock screen, beside `wake-check.png`. Tap "I'm up": the lock screen is there, and nothing rings for five minutes.
- **No answer.** The same again. Press Home after ten seconds; 60 s after the question the alarm rings with its challenge. Once
  more, and let the screen stand: from "0 seconds left" to the ringing screen the lock screen isn't seen. The same once more,
  and turn the phone in these seconds.
- **In use.** Stay in Android's settings: a banner comes, no screen. Its button answers.
- **Before the first unlock.** With a PIN: solve, `adb reboot` two and a half minutes later, don't unlock. The screen comes, in
  the chosen colour set, and "I'm up" works without the PIN.
- **Two alarms** three minutes apart, the second one rings while the first one's question is due, then solve it: the screen
  comes within a minute after.
- **A second question while the first one lies in the list.** Alarms at 7:00 and 7:01; solve the first at about 7:00:50 and the
  second at 7:01:05, and darken the display. When the first question's screen is there, press Home and the power key. Fifteen
  seconds after it the second question must open the screen once more: that is the `cancel` in `ask`, and no unit test sees it.
- Turn the phone while it is open: the seconds go on. Dark mode: the screen stays light. Large text 200 % and a display 320 dp
  wide: the button is whole and doesn't move.
- Android 8.0 knows only the window flags, so do the first check on an API 26 image as well. If you can't start one here, say so
  in the pull request; then only `WakeCheckActivityTest` with SDK 26 holds it.
- TalkBack, if the image has it: the question and "3 minutes left …" when the screen opens, then 30 and 10. If it hasn't, only
  the tests hold this; nobody hears it before 1.0.

Documents: only this brief. For T58 to collect: "Are you up?" is a full screen now.

Done when:

- All tests above are green, and each but the guard was seen to fail first.
- The new pictures are recorded, and the pull request shows `wake_check`, `_turned`, `_small` and `wake_check_last_seconds`
  beside the design's `without-3d-wake-check.png` and its other shapes.
- On an emulator with a locked, dark display the screen opened by itself, and `dumpsys activity activities` names
  `.wake.WakeCheckActivity` as resumed; the line is in the pull request.
- Leaving the screen was followed by a ring, and "I'm up" by none, before the first unlock too.

Found on the way:
