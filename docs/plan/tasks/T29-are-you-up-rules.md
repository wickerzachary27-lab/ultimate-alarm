# T29 Are you up? is asked once, and audibly

Status: open · Wave: 4 · Depends on: T02, T07, T08, T11, T16, T20 · Size: medium

Goal: "Are you up?" is heard on a phone set to silent. One answer counts for every alarm that still waits for one, nobody is
asked while an alarm rings, and a question that fell into a restart comes afterwards.

Answers: E-32, E-34, E-39, E-40, U-58. Requirements: R-405, R-406. Partly: R-403, whose full screen is T37's.

Design: `docs/design/spec.md`, "Sunrise and "Are you up?"" (the part "Are you up?") and the line "Are you up?" in the table
under "Outside the app"; "Sound and volume". No page picture: this task changes a notification, and Android draws it. ADR-060
has the reasons.

Decided here:

- (heard) The sound is made from the app's own emergency tone: its last two notes, at half speed, an octave lower, soft at both
  ends and about half as loud. Two rising notes, 0.8 s. So it belongs to the app, needs no licence of its own, and can't be
  taken for the alarm. It comes once; a question that is asked again sounds again.
- (heard) One vibration of 400 ms goes with it, on a silent phone too.
- The file is WAV and not OGG. Android itself plays a notification's sound, the emergency tone is WAV as well and is heard that
  way from Android 8.0 on, and 40 KB are not worth a second format.
- (seen) Someone who had switched the old type "Wake-up check" off, or made it silent, has to do it once more. A type's sound
  can't be changed after it was created, so there is a new type and the old one is deleted.
- (seen) The text holds the time that is left when it is posted, "Tap within 60 seconds or Work rings again.", and Android
  counts down in the header by itself. To renew the sentence each second the app would have to stay alive. While T37's screen is
  open, T37 renews it.
- (seen) An alarm without a name is "the alarm": "Tap within 60 seconds or the alarm rings again."
- (seen) With a screen reader or switch access on, the text says "3 minutes". The phone is asked at the moment of the question,
  not when the alarm is saved. What counts as such an aid is `AccessibleAlternatives.assistiveTechOn`, as for the challenges.
- (seen) A tap on the notification's text means "I'm up", as today, and so does the button.
- (seen) A question that is open when another alarm starts stays where it is and can still be answered. If its time runs out
  during that ring, it is asked again once nothing rings. Ringing right after the other challenge would punish someone who is
  clearly awake (E-40).
- (seen) After the other ring it can take up to a minute until the question comes. It is put back by a full minute each time, so
  that an alarm clock is always set for it. Waiting for the end of the ring in memory would lose it with the process.
- (seen) After a restart, an update or a changed clock, a question that is at most 30 minutes late comes five seconds later. An
  older one is dropped: the morning has gone on, and the alarm itself was solved.
- If putting the question back fails, it is asked at once, and a deadline rings at once. A question too many is better than one
  that is lost.
- "I'm up" also counts for a question that is due within the next minute, because that is the same "I'm up".
- Before the first unlock the answer counts, but the history doesn't say so afterwards: the database is still closed. This is so
  today. The alarm doesn't ring again, and that is what matters.
- Without the permission for notifications nobody sees the question, and the alarm rings after the 60 seconds. As today, and on
  the safe side; T11 warns about that permission.

Change:

1. `domain/src/main/kotlin/com/ultimatealarm/domain/schedule/WakeUpCheck.kt`, in `WakeUpCheckMachine`:
   - `val WINDOW: Duration` 60 s, `val ASSISTIVE_WINDOW: Duration` 3 min, `val PUT_BACK: Duration` 60 s, `fun window(assistive:
     Boolean): Duration`.
   - `WakeUpCheckPolicy` keeps every field. `confirmWindowSeconds` is stored with each alarm and in backup files, so it stays,
     but `:app` no longer reads it. A comment says so. The state machine stays as it is.

2. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/AlarmEventKind.kt`, plain functions, no Android:

   ```kotlin
   const val LATE_CHECK_MAX_MS: Long = 30 * 60_000L
   const val LATE_CHECK_GRACE_MS: Long = 5_000L
   fun openChecks(mirror: List<MirroredEvent>, nowMillis: Long, aheadMillis: Long): List<MirroredEvent>
   ```

   - `openChecks`: every WAKE_CHECK_DEADLINE, and every WAKE_CHECK with `atMillis <= nowMillis + aheadMillis`.
   - `retainedOneOffs(mirror, nowMillis)`: a WAKE_CHECK that is past by at most `LATE_CHECK_MAX_MS` is kept, with `atMillis`
     moved to `nowMillis + LATE_CHECK_GRACE_MS`. `AlarmCoordinator.rescheduleAll` then arms and mirrors it with that time and
     needs no change. An older one is dropped, as today.
   - `mirrorRearm(…)`: the same WAKE_CHECK comes back with `nowMillis + LATE_CHECK_GRACE_MS` as the second half of its pair,
     whatever `ringMissed` says. The event itself stays as it was, because this way doesn't write the mirror.
   - Both keep their signatures and what T08 put in. `missedRings` isn't touched: a question is no missed ring. A
     WAKE_CHECK_DEADLINE is one, and keeps the six hours of ADR-027.

3. `app/src/main/kotlin/com/ultimatealarm/app/ring/RingPlans.kt`:

   ```kotlin
   enum class CheckPlan { GO, LATER; companion object { fun of(kind: AlarmEventKind, alarmId: Long, ringing: Long?): CheckPlan } }
   ```

   | Kind | nothing rings | the same alarm rings | another one rings |
   |---|---|---|---|
   | WAKE_CHECK | GO | LATER | LATER |
   | WAKE_CHECK_DEADLINE | GO | GO (it merges, as today) | LATER |
   | every other | GO | GO | GO |

4. `app/src/main/kotlin/com/ultimatealarm/app/wake/WakeCheckNotifier.kt`. Signatures under "Provides".
   - **`ask`**, in this order, the first three under one `mirror.locked`:
     1. Look up the name: the mirrored WAKE_CHECK of this alarm, else any mirrored event of this alarm with a name, else none.
     2. Arm WAKE_CHECK_DEADLINE at `now + window(context)` and mirror it with the name.
     3. Cancel WAKE_CHECK in AlarmManager and remove it from the mirror. Cancelling is not superfluous although it has just
        fired: a reschedule between the alarm clock and this line takes it for a late one and arms it again.
     4. Show the notification for `open(context)`, which may be another alarm whose time runs out first.
   - **`later`**, under one `mirror.locked`: arm WAKE_CHECK at `now + PUT_BACK`, mirror it with the name, then cancel
     WAKE_CHECK_DEADLINE in AlarmManager and in the mirror. First the new one, then the old one goes.
   - **`confirmAll`**: under one `mirror.locked`, cancel everything that `openChecks(mirror.read(), now, PUT_BACK in ms)`
     returns in AlarmManager, remove it from the mirror in one `mutate`, and call `cancel(context)`, still under the lock. Then
     the log line. All of this before it returns. Without the lock a reschedule could arm a deadline again that has just been
     cancelled (ADR-021), and T37 could post the notification once more right after it was taken away. The returned Job writes
     `stats.wakeCheck(id, passed = true)` for each alarm, only if `UserManager.isUserUnlocked`, inside `runCatching`. It gets
     StatsRecorder through an `@EntryPoint` in the same file, read inside the Job, so that nothing of Hilt or the database can
     hold up the answer.
   - It never ends a ring. If the deadline has just fired, the alarm rings and is solved as always.
   - **The notification:** type `Notifications.CHANNEL_WAKE_CHECK`, number `Notifications.ID_WAKE_CHECK` (1002) for all checks
     together, title and text from the strings below, read with `context.inEnglish()` (T09), or an Arabic phone writes other
     digits and a Japanese one "1 seconds", `setWhen(deadline)`, `setShowWhen(true)`, `setUsesChronometer(true)`,
     `setChronometerCountDown(true)`, `setTimeoutAfter` the time left, category ALARM, priority MAX, visibility PUBLIC,
     `setAutoCancel(true)`. Text and the button "I’m up" use one `PendingIntent.getBroadcast` with request code 0 to
     WakeCheckReceiver, immutable. No `setOnlyAlertOnce`, or a second question would be silent. No `deleteIntent`: swiping it
     away is no answer. Posting may fail; it is logged as `WAKE_CHECK_NOTIFY_FAIL`, and the deadline is already set by then.
   - **WakeCheckReceiver** in the same file: no longer `@AndroidEntryPoint`, no extra. `goAsync()`, then
     `WakeCheckNotifier.confirmAll(context).invokeOnCompletion { pending.finish() }`. Its entry in the manifest stays.
   - Whether an aid is on: `AccessibilityManager`, asked as in `rememberAssistiveTechOn` of `ui/challenge/ChallengeHost.kt`, in
     a private function here. If it can't be asked, 60 s.

5. `app/src/main/kotlin/com/ultimatealarm/app/scheduling/AlarmReceiver.kt`:
   - For WAKE_CHECK and WAKE_CHECK_DEADLINE it first asks `CheckPlan.of(kind, alarmId, RingingSession.state.value?.alarmId)`.
     LATER: `WakeCheckNotifier.later`. If that throws, go on as with GO.
   - GO for WAKE_CHECK: `ask`, in `safely` as today.
   - GO for WAKE_CHECK_DEADLINE: `ring`, as today. After the start of RingingService was accepted, and only then, every other
     alarm with a mirrored WAKE_CHECK_DEADLINE is put back with `later`, each in `safely`. Never before: the sound comes first
     (R-144). If the start was refused, they stay as they are and ring one after the other.

6. `app/src/main/kotlin/com/ultimatealarm/app/ring/Notifications.kt`:
   - `CHANNEL_WAKE_CHECK = "wake_check_2"`. `ensureChannels` creates it with the name `R.string.words_wake_check` (T07), high
     importance, `lockscreenVisibility` PUBLIC, vibration on with the pattern `longArrayOf(0, 400)`, the sound
     `wakeCheckSound(context)` and the same AudioAttributes as the fallback type (USAGE_ALARM, CONTENT_TYPE_SONIFICATION). With
     these it follows the alarm volume and isn't muted by the silent mode. Then `deleteNotificationChannel("wake_check")`;
     calling that again does no harm.
   - `fun wakeCheckSound(context: Context): Uri` is
     `"android.resource://${context.packageName}/raw/${context.resources.getResourceEntryName(R.raw.are_you_up)}"`. By name,
     because Android keeps this address for good and the number of a resource changes with every build. Through `R.raw`, because
     otherwise nothing in the code names the file and the release build may leave it out.

7. New: `app/src/main/res/raw/are_you_up.wav`. Made from the repo root with ffmpeg, as one line:

   ```bash
   ffmpeg -y -i app/src/main/res/raw/fallback_alarm.wav -filter_complex "[0]atrim=0.22:0.37,asetpts=PTS-STARTPTS,asetrate=8000,aresample=22050,afade=t=in:d=0.03,afade=t=out:st=0.06:d=0.24:curve=qsin[a];[0]atrim=0.44:0.69,asetpts=PTS-STARTPTS,asetrate=8000,aresample=22050,afade=t=in:d=0.03,afade=t=out:st=0.10:d=0.40:curve=qsin,adelay=320[b];[a][b]amix=inputs=2:duration=longest:normalize=0,lowpass=f=1200,volume=0.5,apad=pad_dur=0.1" -ac 1 -ar 22050 -c:a pcm_s16le -bitexact app/src/main/res/raw/are_you_up.wav
   ```

   - It gives 0.92 s, mono, 22,050 Hz, 16 bit, 40,616 bytes, with its peak at −9.4 dB. The emergency tone has −3.2 dB.
   - Licence: the emergency tone was made for this app in its first commit and is under the licence of the repo (MIT). So is
     what is made from it. Nothing comes from outside.
   - If the owner wants it softer, longer or lower, only the numbers in this line change. Neither the file name nor the type
     does, because Android stores the address and not the tone.

8. New: `app/src/main/res/values/strings_wake_check.xml`

   | Name | Text |
   |---|---|
   | `wake_check_question` | "Are you up?" |
   | `wake_check_notice` | "Tap within %1$s or %2$s rings again." |
   | `wake_check_seconds` (plural) | "%d second", "%d seconds" |
   | `wake_check_minutes` (plural) | "%d minute", "%d minutes" |
   | `wake_check_no_name` | "the alarm" |
   | `wake_check_up` | "I’m up" |

   `wake_check_title`, `wake_check_text`, `wake_check_confirm` and `channel_wake_check` in `app/src/main/res/values/strings.xml`
   have no use any more. They stay there until T56, so that only one task of the later waves changes that file.

Provides:

- For T37, T44, T56, package `com.ultimatealarm.app.wake`, file `WakeCheckNotifier.kt`:

  ```kotlin
  data class OpenCheck(val alarmId: Long, val label: String?, val deadline: Instant)     // label null: no name
  object WakeCheckNotifier {
      fun ask(context: Context, alarmId: Long, now: Instant = Instant.now())
      fun later(context: Context, alarmId: Long, now: Instant = Instant.now())
      fun open(context: Context): OpenCheck?          // the mirrored deadline still ahead that comes first; null: nothing waits
      fun window(context: Context): Duration          // WINDOW or ASSISTIVE_WINDOW, as the phone is set now
      fun timeLeft(res: Resources, left: Duration): String
      fun confirmAll(context: Context): Job           // "I'm up", the only way to answer; twice does no harm
      fun cancel(context: Context)                    // takes the notification away and nothing else
  }
  ```

  `open` reads device-protected storage: it works before the first unlock, never throws, and isn't for the drawing thread.
  `timeLeft`: above 60 s whole minutes, rounded up ("3 minutes"); from 60 s on seconds, rounded up ("52 seconds"); never below
  0. `res` comes from `inEnglish()` (T09), or inside `LookTheme` from `LocalResources`.
- `WakeUpCheckMachine.WINDOW`, `ASSISTIVE_WINDOW`, `PUT_BACK`, `window(assistive)`; `CheckPlan`; `openChecks`,
  `LATE_CHECK_MAX_MS`, `LATE_CHECK_GRACE_MS`; `Notifications.CHANNEL_WAKE_CHECK` = "wake_check_2"; the strings above.
- A check that isn't answered rings like any ring, through RingingService, as WAKE_CHECK_DEADLINE. T44 leaves WAKE_CHECK to the
  two functions of step 2.
- Log lines, in LocalLog and logcat, for T56's script: `WAKE_CHECK_ASK id=… deadline=…`, `WAKE_CHECK_LATER id=… at=…`,
  `WAKE_CHECK_CONFIRMED ids=…` (ids joined by a comma). No names of alarms in the log.

Leave alone:

- The full screen, and the notification while it is open: T37. The sentence of the type in Android's settings, and the old
  strings: T56.
- When the check is set after a ring: `RingEnd` of T19 does it, and doesn't set one whose time is over. `AlarmCoordinator.kt`
  needs no change.
- The delay of the check in the editor, and T08's second calls.
- What counts as an aid: T51 adds Voice Access to `assistiveTechOn`, and this task then follows by itself.

Tests first: New names get a body first that does what today's code does, so that each test fails at its expectation.

- `domain/src/test/kotlin/com/ultimatealarm/domain/schedule/SnoozeAndWakeUpTest.kt`
  - `theAnswerHasThreeMinutesWithAnAid`: `window(false)` is 60 s and `window(true)` 180 s. Today every check has 60 s (U-58,
    R-403).
- `app/src/test/kotlin/com/ultimatealarm/app/scheduling/MirrorRearmTest.kt`, with its `now`, `grace`, `maxAge`
  - `futureRemindersAreKeptAndPastOnesDropped`: the past event becomes a PRE_ALARM. A guard: a gentle wake is never made up for.
  - `aQuestionUpToHalfAnHourLateIsAskedSoon`: alarm 7 with a WAKE_CHECK at `now − 1_800_000`, alarm 8 with one a millisecond
    earlier. `mirrorRearm` returns exactly 7, at `now + 5_000`, with `ringMissed` true and false. Today it returns nothing
    (E-39, R-403).
  - `aRescheduleKeepsALateQuestion`: the same two and a WAKE_CHECK_DEADLINE at `now − 1`. `retainedOneOffs` returns exactly
    alarm 7's event with `atMillis = now + 5_000`. Today the list is empty.
  - `AlarmEventKindTest` and `MissedRingsTest` stay as they are, as guards: a question ahead is kept, and a late one never
    counts as a missed ring.
- `app/src/test/kotlin/com/ultimatealarm/app/ring/RingPlansTest.kt`
  - `aQuestionWaitsWhileAnythingRings`: the table of step 3, each of its nine cases, the last line with every other kind. Today
    everything goes ahead (E-40).
- New: `app/src/test/kotlin/com/ultimatealarm/app/wake/WakeCheckNotifierTest.kt`, with `@RunWith(AndroidJUnit4::class)`,
  `@Config(sdk = [35], application = Application::class)`, a real DirectBootStore that is emptied before each test, and
  Robolectric's list of alarms in AlarmManager. `armed` below means both: the mirror and that list.
  - `oneAnswerCountsForEveryOpenQuestion`: armed are the deadlines of 1 (in 40 s) and 2 (in 55 s), the questions of 3 (in 30 s)
    and 4 (in 5 min), and a NAP. After `confirmAll`, before its Job is waited for, exactly 4's question and the nap are armed,
    and no notification is left. Today only the alarm named in the button is cancelled (E-32, R-403).
  - `theTextNamesTheAlarmAndTheTime`: 3's question is mirrored with "Work"; `ask(context, 3)`. Title "Are you up?", text "Tap
    within 60 seconds or Work rings again.", the chronometer counts down to the deadline. Without a name "Tap within 60 seconds
    or the alarm rings again." The same with `RuntimeEnvironment.setQualifiers("+ar")`. Today neither name nor countdown.
  - `withAScreenReaderThereAreThreeMinutes`: touch exploration on; the deadline is 180 s after `now`, and the text says "3
    minutes". Today 60 (U-58).
  - `swipingItAwayIsNoAnswer`: after `ask` the notification has no `deleteIntent` and the deadline is armed. A guard for R-403.
  - `theTypeSoundsLikeAnAlarmOnce`: create a channel "wake_check", then `ensureChannels`. That channel is gone; "wake_check_2"
    has USAGE_ALARM, a sound ending in `/raw/are_you_up`, the pattern 0, 400 and high importance. Today the type has the phone's
    notification sound (E-34, R-406).
  - `theSoundIsShortAndSoft`: read `src/main/res/raw/are_you_up.wav` from its `data` chunk: mono, 16 bit, shorter than 1.5 s,
    peak under 0.4 of full scale, and above 0.1, so that it isn't empty. The emergency tone has 0.69.
  - `whileAnotherAlarmRingsNobodyIsAsked`: `RingingSession.begin(…)` for alarm 5, then `AlarmReceiver().onReceive` with
    WAKE_CHECK of 3. No notification; 3's question is armed 60 s later, with its name; a second time, the same again. Today it
    is asked at once (E-40, R-405). End the session in `@After`.
  - `aDeadlineDuringAnotherRingAsksAgain`: the same with WAKE_CHECK_DEADLINE of 3. No service is started, 3's question is armed
    60 s later and its deadline isn't. Today RingingService is started, and 3 rings after 5 (second sentence of R-405).
  - `aMissedAnswerRingsAndTheOthersWait`: nothing rings; deadlines of 1 and 2 are mirrored; WAKE_CHECK_DEADLINE of 1 arrives.
    RingingService is started for 1, 2's question is armed 60 s later. The first half is a guard: without an answer the alarm
    rings (R-403).
  - `aLateQuestionComesAfterARestart`: with `SchedulingRig` (T03), 3's question is mirrored at `now − 10 min`; `boot = 2`,
    `scheduler.clear()`. Both `coordinator().rescheduleAll("boot")` and, in a second rig, `rescheduleFromMirror("locked_boot",
    ringMissed = true)` arm it at `now + 5 s`. Today nothing is armed.

Check by hand: on the emulator, with a PIN, alarms saved in the app with Math and "Wake-up check" at 3 minutes, the shortest the
editor offers, and `adb logcat -s UltimateAlarm` in a second window:

- **On a silent phone.** Press a volume key and set the bell in the panel to silent; `adb shell dumpsys audio` says `SILENT`
  under "Ringer mode". Solve the alarm and wait. When `WAKE_CHECK_ASK` comes, `dumpsys audio`, called again every 0.2 s, shows a
  player with `USAGE_ALARM` and `state:started` for about a second, and none afterwards. If you miss it, the history of players
  in the same output has it. Set Android's alarm volume to its lowest step and do it again: the question follows it. How it
  sounds on a phone's small speaker can't be heard here. That is for the visit with the borrowed phone: item 6 of "For the
  borrowed phone" in `docs/plan/plan.md`.
- **Two alarms, one answer.** Alarm B three minutes after A. Solve A at once; B rings when A's question is due. The log says
  `WAKE_CHECK_LATER` and no notification comes. Solve B. Within a minute "Are you up?" comes for A. Tap "I'm up".
  `WAKE_CHECK_CONFIRMED` names A. B's own question, due more than a minute later, still comes: answer it too, and nothing rings
  in the five minutes after it.
- **No answer.** Swipe the notification away. After 60 s from the question the alarm rings with its challenge.
- **A restart.** Solve an alarm and run `adb reboot` two and a half minutes later. Don't unlock. The question is on the lock
  screen within about half a minute of the start, if that is later than its time. Tap "I'm up" there: no ring.
- **The release code.** Build and install the r8Test build and let it ask once: the sound must play there too, because only that
  build leaves out files that nobody names.
- **Android's settings** show "Wake-up check" once among the app's notifications, and no longer the old one.
- If the image has TalkBack (`adb shell pm list packages | grep -i talkback`, or `marvin`), turn it on and let it ask once: "3
  minutes". If not, only the test holds it.

Documents: only this brief. For T58 to collect: the sound, where it comes from and its licence; the change of the type, for the
changelog.

Done when:

- All tests above are green, and each but the guards was seen to fail first.
- On a silent emulator `dumpsys audio` showed the question's player with `USAGE_ALARM`, in the debug and in the r8Test build;
  the lines are in the pull request.
- With two alarms three minutes apart nobody was asked while the second one rang, and after both answers nothing rang for five
  minutes.
- A question that fell into a restart was asked before the first unlock, and answering it there kept the alarm from ringing.
- `grep -rn "wake_check\"" app/src/main/kotlin` finds only the line that deletes the old type.

Before merging: the owner has listened to the new sound of "Are you up?" and said yes. No Android phone is needed: the file is `app/src/main/res/raw/are_you_up.wav` in the pull request's branch and plays on any computer, on a Mac with `afplay app/src/main/res/raw/are_you_up.wav`; `fallback_alarm.wav` beside it is the emergency tone it is made from, for comparison.

Found on the way:
