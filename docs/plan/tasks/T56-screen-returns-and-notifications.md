# T56 The ringing screen comes back, notifications say what they are, and the emulator runs a whole morning

Status: open · Wave: 8 · Depends on: T02, T09, T29, T36, T37, T42, T43, T44, T45, T48, T50, T51, T52 · Size: medium

Goal: Whoever leaves the ringing screen has it back after 20 seconds, and at once when the display goes off. While it is in
front, no banner covers the clock. Each notification says what it is, and a script runs a whole morning on every Android
version.

Answers: E-56, U-66, U-133 (the type's name), U-134, U-135, Q-17, Q-21, Q-23. Requirements: R-163, R-164, R-165, R-608. It must
keep R-140, R-142 and R-144.

Design: `docs/design/spec.md`, "Outside the app", and "Left, or the display went off" in "Ringing: what all challenges share".
Pictures in `docs/design/screens/`: `notification-ringing-popup.png`, `notifications-dark.png`, `notifications-light.png`. They
show Android's look roughly; the texts and their order count. ADR-074 has the reasons for the way back.

Decided here:

- (seen) 20 s after leaving, then every 20 s, until the ringing screen is in front. The same if it never opened at the start of
  the ring. When the display goes off: at once, so the power key doesn't put the challenge away.
- (seen) On a phone in use Android shows a banner in place of the screen. That is Android's rule for everyone; a tap on the
  banner opens the challenge.
- (seen) **While the phone's own page for PIN, pattern or password is open after "Unlock to snooze" (T51), the 20 seconds don't
  run.** Otherwise the ringing screen would close the page while somebody types. They begin anew when the page closes; T51
  counts it as open for 60 s at most. If the display goes off, the screen comes back at once all the same.
- (seen) While the ringing screen is in front, the ring's notification is silent and small, on a type of its own. After leaving
  it stays so until the first return; turning the phone therefore changes nothing.
- (seen) The notification shade, a question from Android and turning the phone don't count as leaving: only what really hides
  the screen does.
- (seen) Titles: "Alarm 06:30 · Work", without a name "Alarm 06:30", "Nap", "Test alarm". A snoozed alarm keeps the time it is
  set for. Behind the app's name stands "ringing", as in the picture.
- (seen) "Alarm (backup sound)" becomes "Alarm (emergency sound)", "Reminders" becomes "Bedtime reminder", and each type gets
  one sentence. What someone has switched off or changed for a type stays, because the types keep their ids.
- Without the permission for notifications (Android 13 and later) the screen can't come back by itself from Android 10 on. The
  ring goes on sounding, and the app's icon leads to the challenge, as today.
- The ring's service never leaves the foreground for this, and nothing here touches sound, vibration, volume or the challenge.
  If a step fails, the alarm goes on as before, the notification stays as it was, and the step is tried again three times, after
  2, 5 and 10 s. The fallback notification (1004) comes only when a ring can't enter the foreground at its start.
- Each ring starts anew: a second alarm that follows while the screen is in front begins as in front. A killed process begins as
  not in front, with 1001. Nothing of this is stored, so it works before the first unlock too.
- No further Android versions in the checks (Q-23 names 10, 11, 13 and 15): each costs an emulator for every pull request, and
  R-601 names four. Nor pictures of the list and the setup page that a check compares on an old and a new version: each version
  would need references of its own. `morning.sh` opens both pages on all four versions, and the pull request shows them once
  from the oldest and the newest.

Change:

**First a measurement, before anything is built on it.** What nobody has tried yet: that a service in the foreground can change
the number of its notification while it plays, and that Android then opens the screen.

- **M1.** A branch that is never merged. Today's app, plus a debug command `swap` with the extra `--ez same true|false`. It
  makes RingingService call `startForeground` again with the same notification, under the same number or under the other of 1001
  and 1006, and logs `SWAP id=…`.
- **M2.** On API 26, 31, 34 and the newest, for each case: `ctl test --ei seconds 15`, wait for the ringing screen, `adb shell
  input keyevent HOME`, check in `adb shell dumpsys activity activities` that RingingActivity isn't resumed, `swap`. Only the
  third case has no HOME: there `adb shell dumpsys power` must say that the phone sleeps before each swap. Ten swaps for each
  case, 5 s apart.

  | Case | Expected |
  |---|---|
  | locked, display on | the ringing screen is resumed within 5 s |
  | left, then display off (`input keyevent SLEEP`) | the same, and the display is on |
  | ringing screen in front, no HOME, display off (`input keyevent SLEEP`) | the same, and the display is on. This is somebody half asleep who presses the power key |
  | with a PIN, after a restart, never unlocked | the same |
  | unlocked, home screen in front | a banner; on API 26 perhaps the screen |
  | control: `same=true`, locked | the screen stays away |
  | API 34 and newest: `appops set <package> USE_FULL_SCREEN_INTENT deny` | a banner, and the sound goes on |

- **M3.** Around each swap, every 0.2 s: `dumpsys activity services` says `isForeground=true` with the new `foregroundId`;
  `dumpsys audio` has the same player as before, `state:started`, with `mutedState:none` where it is named. Afterwards exactly
  one notification of the ring is left (`dumpsys notification --noredact`). Ten swaps later it still sounds after another 60 s.
- **M4.** Then the quiet type: a swap to it under the same number takes a banner away and keeps the service in the foreground;
  the next loud one under the other number opens the screen again.

- **It holds** if all of M3 is true in every reading on all four versions, and the first four cases open the screen ten times
  out of ten. If the control opens the screen too, that is no failure: two numbers stay, and the pull request says so.
- **If the service leaves the foreground, or the sound stops, has a gap or moves to another player, on even one version: stop.
  Nothing is built on it, on no version.** The same if the screen doesn't open, or the display stays dark, in one of the first
  four cases. Never pass over a version in silence, and don't try `stopForeground` in between: Android 17 mutes an alarm without
  the foreground (ADR-036).
- Then these parts go into a draft pull request, with a table of all readings: all steps below, with a RingReturn that never
  says OPEN, without the quiet type if that is what failed, and without the steps "left" in the script. The question in it: may
  a second, separate notification open the screen, beside that of the service, which stays as it is? ADR-074 turned it down
  because the ring shows twice, but it never touches the service. Build it only after an answer.
- If it holds, the table goes into the pull request too, and the branch is deleted.

1. First commit: pictures of today's notifications from an emulator on API 34 in the pull request, in light and dark: ringing as
   a banner, ringing over the ringing screen (U-66), and Android's page with the app's notification types.

2. New: `app/src/main/kotlin/com/ultimatealarm/app/ring/RingReturn.kt`, signatures under "Provides".
   - RingReturn only counts: it knows nothing of Android but the clock it is given. `since` is the moment of leaving, of the
     last return, of the last failure or of the start.

   | Call | In front | Not in front |
   |---|---|---|
   | `shown()` | | now in front, a waiting retry is dropped; QUIET if the notification is loud, else NONE |
   | `hidden()` | now away; `since` = now and a waiting retry is dropped, but an OPEN that waits stays as it is; NONE | NONE |
   | `displayOff()` | OPEN, loud, `since` = now | the same |
   | `tick()` | QUIET if it is still loud 2 s after `since`, else NONE | `waits()`: `since` = now, NONE. 20 s since `since`: OPEN, loud, `since` = now. Else NONE |
   | `failed()`, right after a step | the step is taken back: `quiet` is what it was before, `since` = now, and the same step waits for its retry | the same |

   - **The retry:** `tick()` gives the step that failed once more 2, 5 and 10 s (`RETRY_MS`) after the first, second and third
     failure in a row, in front or not. If the third retry fails too: not in front the 20 s go on as always, or the screen would
     never come back; in front nothing more is tried until the next `shown()` or `displayOff()`. `waits()` holds a retry back
     like everything else. A step without a `failed()` after it has worked, and the count starts anew.
   - The 2 s in front: after `displayOff` Android may bring the screen back without ever having hidden it. Then nobody calls
     `shown()`, and the banner would stay.
   - RingScreen keeps the started activities that are `RingingActivity` or `PlainRingingActivity` (T02) and logs `RING_SCREEN
     front=true|false` on each change while a ring is on. No ringing screen has to report anything, so a later one can't forget
     it.

3. `app/src/main/kotlin/com/ultimatealarm/app/UltimateAlarmApp.kt`: `registerActivityLifecycleCallbacks(RingScreen)` in
   `onCreate`, below T02's `if (RescueProcess.isCurrent()) return`. Not in the service: after a refused start the ringing screen
   is there first and starts the service itself, and a service that registers later would never hear of it.

4. New: `app/src/main/kotlin/com/ultimatealarm/app/ring/RingForeground.kt`. `goForeground` and `goForegroundAs` move there from
   RingingService, signatures under "Provides". It knows no player, so it can't touch the sound.
   - `begin`: a ring's first. Under 1001; but if the service still stands in the foreground for an earlier ring, under the other
     number of `RINGING_IDS`. That happens when a ring comes while the end of the one before is still being stored (T19, step 6
     of the end, at most 5 s). Under the same number it would only be an update for Android, the screen would stay away, and
     with the display off the alarm would sound in the dark for 20 s. If Android refuses every type,
     `Notifications.postFallbackFullScreen` as today (R-144), and false. T02 asks for that answer: it leaves a fallback standing
     that this start has just posted.
   - `show`: the same number once more, with another title or form. `swap`: the loud form under the other number of
     `RINGING_IDS`.
   - If `show` or `swap` is refused: log `RING_SWAP_FAIL id=…` with the number that was tried, `id` stays, false, and **never
     the fallback**. Today every refusal posts it: under 1004 a second notification of the same ring would stand until the ring
     ends, and after a refused QUIET its banner would lie over the clock.

   `app/src/main/kotlin/com/ultimatealarm/app/ring/RingingService.kt`:
   - For each ring a new `RingReturn(inFront = RingScreen.inFront.value, waits = { UnlockPrompt.open.value })`, made before its
     first notification, which is `begin` with its `quiet`. One RingForeground for the whole service.
   - From `RingingSession.begin` to the end of the ring one coroutine collects `RingScreen.inFront`, and another calls `tick()`
     each second. `onDisplayOff()` (T12) gets one more line, after the vibration. All three only while
     `RingingSession.isRinging`: "You’re up" (T52) uses the same activity, and nothing is opened for it.
   - QUIET: `show`. OPEN: `swap`, then `tryLaunchActivity()` as at the start of a ring, which Android 8 and 9 still allow, also
     after a refused swap. Log `RING_RETURN why=left|display_off id=…` once the swap has worked. If `show` or `swap` returns
     false: `RingReturn.failed()`, at once.
   - Each step stands in `runCatching` and never ends the coroutine of the volume. No step calls anything of the player.
   - Every other call, such as for a second command or the name that has just been read, is `show` with RingReturn's `quiet`, so
     it keeps number and form. One exception: T02's refused start keeps its own `startForeground` with `Notifications.starting`,
     which is silent and opens nothing. The loud form of `show` could open the ringing screen although nothing rings. A killed
     process can leave 1006 behind: after the `begin` of a ring the number it doesn't stand under is cancelled, and both of
     `RINGING_IDS` are at the end, in `release()` of RingEnd's host (T19), after `stopForeground`. If a new ring has come in by
     then, `release()` isn't called, and its `begin` has taken the other number.
   - The title comes from `Notifications.title(this, RingingSession.state.value)`, which takes `RingState.time` and `label`
     (T36) and `Times.of(context, clock).say` (T07). An alarm whose time isn't known, because neither it nor its copy can be
     read: the name alone, or "Alarm". Once `RingingSession.begin` has run, `show` posts the notification once more, so that the
     title is right before the alarm has been read.

5. `app/src/main/kotlin/com/ultimatealarm/app/ring/Notifications.kt`:
   - New: `ID_RINGING_AGAIN`, `RINGING_IDS`, `CHANNEL_RINGING_QUIET`, `title`, and `quiet` in `ringing`. Quiet: the other type,
     no full-screen intent, `PRIORITY_LOW`; the tap opens the screen as before. Loud: unchanged. Both get
     `setSubText(notify_now)`. Neither gets `setOnlyAlertOnce`, or a return would show no banner.
   - `ensureChannels`: the type `ringing_quiet` with `IMPORTANCE_LOW`, no sound, no vibration, no badge, `VISIBILITY_PUBLIC`.
     Names and sentences (`description`) from the table in step 7. Creating a type that exists changes only those two.
     `deleteNotificationChannel("sunrise")`.
   - Out, without a caller since T29, T45 and T48: `bedtime`, `sunrise`, `CHANNEL_SUNRISE`, `ID_SUNRISE`.

6. `app/src/main/kotlin/com/ultimatealarm/app/ring/SnoozedNotification.kt` (T52): new `clearEnded(context)`. For each of its
   notifications that is showing (tag "snoozed", number = alarm) and whose alarm has no SNOOZE ahead in the mirror: `cancel`. It
   asks `readOrNull()` (T08): null, so nothing readable, and all stay. `read()` can't tell that from an empty list, for which
   all go. `app/src/main/kotlin/com/ultimatealarm/app/di/AppModule.kt` calls it in `onChanged`, after the refresh of the widget
   and in a `runCatching` of its own. So switching off, deleting, changing or loading a file also takes "Work is snoozed" away
   (R-407).

7. New: `app/src/main/res/values/strings_notifications.xml`. In `strings.xml` all of `channel_…`, `bedtime_…`, `wake_check_…`,
   `pre_alarm_title` and `ringing_tap_to_dismiss` go. `ringing_title` "Alarm" stays, AlarmReceiver uses it.

   | Type | Name | Sentence |
   |---|---|---|
   | `ringing` | `notify_ringing` "Ringing alarm" | `notify_ringing_why` "Needed to show the alarm. Keep this on." |
   | `ringing_quiet` | `notify_quiet` "While the alarm screen is open" | `notify_quiet_why` "Small and silent, because the alarm is already in front of you." |
   | `ringing_fallback` | `notify_fallback` "Alarm (emergency sound)" | `notify_fallback_why` "Sounds if the alarm itself can’t play. Keep this on." |
   | `wake_check_2` (T29) | `words_wake_check` (T07) | `notify_check_why` "Asks if you’re up. Without an answer, the alarm rings again." |
   | `reminders` | `words_bedtime` (T07) | `notify_bedtime_why` "Says when to wind down before a morning alarm." |

   Also `notify_title` "Alarm %1$s · %2$s", `notify_title_no_name` "Alarm %1$s", `notify_nap` "Nap", `notify_test` "Test alarm",
   `notify_now` "ringing", `notify_open` "Tap to open the challenge". The types "missed" (T44), "gentle_wake" (T45) and
   "snoozed" (T52) have name and sentence from their own tasks.

8. `app/src/main/kotlin/com/ultimatealarm/app/ring/RingingActivity.kt`, only for Q-17. Make an emulator with API 26 twice, once
   with `hw.mainKeys=no` in its `config.ini` (navigation bar) and once with `yes`. On each, five rings with the phone locked;
   then `adb logcat -d -b crash | grep systemui`.
   - It crashes with the navigation bar too: leave out one window setting of the ringing screen after the other (the flags for
     the lock screen, display on, drawing behind the bars) until it no longer does, and leave out that one on API 26 and 27
     only. The screen must still come over the lock screen with the display on; if it doesn't, keep the setting and report it.
   - It crashes only without the bar, or not at all: change nothing, and say so in the pull request.

9. `app/src/debug/kotlin/com/ultimatealarm/app/debug/DebugControlReceiver.kt`: more extras and commands for the one action, in
   the table under "Provides". `--ei snooze` and `--es challenge` are there since T51; don't add them a second time. `gentle`
   and `check` set a PRE_ALARM or WAKE_CHECK 2 s ahead with `AlarmCoordinator.scheduleOneOff`, so that they take the real way
   through AlarmManager. "The last alarm" is the one with the highest id.

10. New: `scripts/e2e/morning.sh`, line 2 `# API: all`, line 3 `# MINUTES: 30` (T02). It needs about 20 minutes, 24 on Android
    12; the 30 only stop one that hangs. It sources `scripts/e2e-lib.sh`. After each `RING_START`: `wait_for_sound`, and with
    the phone locked `wait_for_ringing_screen`. `stop_ring` stands at the end of steps 7, 9 and 10, because another alarm waits
    behind one that rings, and its `RING_START` would never come.

   | Step | What it does | What it requires |
   |---|---|---|
   | 1 | `ctl alarm --ei minutes 3 --ei gentle 1 --ei snooze 1 --ei check 1`, `sleep_phone` | `PRE_ALARM_START`, then `RING_START … kind=MAIN` |
   | 2 | `ctl snooze` | silence; within 90 s `kind=SNOOZE` |
   | 3 | `ctl solve`, no answer | `WAKE_CHECK_ASK` within 90 s; within another 90 s `kind=WAKE_CHECK_DEADLINE` |
   | 4 | `ctl solve`, after the next `WAKE_CHECK_ASK` `ctl answer` | `WAKE_CHECK_CONFIRMED`; no `RING_START` for 90 s |
   | 5 left | phone locked, `ctl test --ei seconds 15`, screen in front, HOME | `RING_SCREEN front=false`, then within 30 s `RING_RETURN why=left` and the screen; the sound never stops |
   | 6 left | the same ring, screen in front: only `adb shell input keyevent KEYCODE_SLEEP`. `sleep_phone` waits for a phone that sleeps, and here the app wakes it at once | within 10 s `why=display_off`, and the screen |
   | 7 left | the same ring, unlocked with `wm dismiss-keyguard`, HOME | within 30 s `why=left`; exactly one notification of the ring. Then `stop_ring` |
   | 8 | `ctl alarm --ei minutes 2`, `kill_app`, sound again within 40 s, `kill_app`, sound again | the same alarm both times; the normal or the plain screen (T02) |
   | 9 | the same ring: `reboot_phone 300` | sound again within 240 s, same alarm, in the foreground. Then `stop_ring` |
   | 10, API 31 only | `ctl alarm --ei minutes 4`, `appops set $PKG SCHEDULE_EXACT_ALARM deny`, 5 s later `allow` | `RING_START` at its time. Then `stop_ring` |
   | 11, API 33 and later | `pm revoke` of POST_NOTIFICATIONS, `ctl test --ei seconds 15` | it sounds |
   | 12 | `pm clear $PKG`, start `$PKG/$CODE.MainActivity`, tap "Set it up", then the button at the bottom (T42), found with `uiautomator dump` | both pages show; nothing of `$PKG` in `logcat -b crash` |

   At the end, also after a failure: `ctl clear`, `stop_ring`, permissions back.

11. `scripts/e2e/unlock-to-snooze.sh` (T51): on the page for the PIN it waits 30 s before it types. In this time no new
    `RING_RETURN` comes, and RingingActivity isn't resumed again. On versions where T51 leaves the button out, the script skips
    this as it does the rest.

12. `.github/workflows/emulator.yml` and `scripts/emulator-ci.sh` stay as they are: every script in `scripts/e2e/` runs by
    itself on the versions of its second line (T02), on the debug build and, on Android 14, on the release code (T09). Its 30
    minutes fit: `scripts/emulator-ci.sh --plan` gives at most 174 of 200. If it gives more than 200, because another script was
    given more time, raise `timeout-minutes` in `emulator.yml` by that much.

13. `app/src/androidTest/kotlin/com/ultimatealarm/app/RingFallbackTest.kt`:
    `theSunriseNotificationCanOpenTheSunriseScreenFromTheBackground` asks the same of `GentleWakeNotification.build(context,
    "Work", Instant.now(), sunrise)` with a PendingIntent for the sunrise, unless T45 has already done that.

Provides:

- For T57 and T58, package `com.ultimatealarm.app.ring`:

  ```kotlin
  class RingReturn(inFront: Boolean = false, private val waits: () -> Boolean = { false }, private val clock: () -> Long = SystemClock::elapsedRealtime) {
      enum class Step { NONE, QUIET, OPEN }       // QUIET: the small notification, same number; OPEN: the loud one under the other number
      val quiet: Boolean
      fun shown(): Step;  fun hidden(): Step;  fun displayOff(): Step;  fun tick(): Step
      fun failed()                                // right after a step that Android refused
      companion object { const val AGAIN_MS = 20_000L;  const val SETTLE_MS = 2_000L;  val RETRY_MS = listOf(2_000L, 5_000L, 10_000L) }
  }
  class RingForeground(private val service: Service) {
      val id: Int                                                  // the number the ring stands under, first ID_RINGING
      fun begin(title: String, quiet: Boolean): Boolean            // false: refused, and the fallback (1004) is posted
                                                                   // the other number if an earlier ring still holds the foreground
      fun show(title: String, quiet: Boolean): Boolean             // the same number. false: refused, and nothing has changed
      fun swap(title: String): Boolean                             // loud, the other number. false: the same
  }
  object RingScreen : Application.ActivityLifecycleCallbacks { val inFront: StateFlow<Boolean> }     // a ringing screen is started
  // object Notifications
  const val ID_RINGING = 1001;  const val ID_RINGING_AGAIN = 1006;  val RINGING_IDS = setOf(ID_RINGING, ID_RINGING_AGAIN)
  const val CHANNEL_RINGING_QUIET = "ringing_quiet"
  fun title(context: Context, ring: RingState?, clock: Clock = Clock.systemDefaultZone()): String     // no ring, or neither time nor name known: "Alarm"
  fun ringing(context: Context, title: String, quiet: Boolean = false): Notification
  // object SnoozedNotification
  fun clearEnded(context: Context)
  ```

  Whoever looks for the ring's notification, in a test or a script, accepts both numbers.
- Debug commands, in debug and r8Test only, behind the DUMP permission as today. Minutes each.

  | Command | What it does |
  |---|---|
  | `ctl alarm --ei minutes 2 [--ez repeat true] [--ei snooze 1] [--es challenge MEMORY] [--ei check 1] [--ei gentle 1] [--ez sunrise true]` | `snooze`, `challenge`: from T51; `check`: wake-up check after that time; `gentle`: gentle wake so long before. Without the extras as today |
  | `ctl snooze` | as the button |
  | `ctl solve` | ends the ring as solved (`DismissReason.CHALLENGE`), so the wake-up check follows. `stop` stays a TEST |
  | `ctl answer` | `WakeCheckNotifier.confirmAll` (T29) |
  | `ctl gentle`, `ctl check` | the gentle wake or "Are you up?" of the last alarm, now |

- Log lines: `RING_SCREEN front=true|false`, `RING_RETURN why=left|display_off id=1001|1006`, `RING_SWAP_FAIL id=1001|1006`.

Leave alone:

- `WakeCheckNotifier.kt` (T29, T37), `GentleWakeNotification.kt` (T45), `BedtimeNotification.kt` (T48), `UnlockPrompt.kt` (T51),
  `PlainRingingActivity` (T02), the player and the volume (T12).
- The id "ringing": a type's sound and importance can't be changed later, and T11 asks for this one.
- `app/src/debug/AndroidManifest.xml`: one action carries all commands. The DUMP permission stays on it, or any app could stop
  an alarm of a test build.
- The widget's own pictures (T50), and the word "Backup" in settings and editor (T49, T54).

Tests first:

- New: `app/src/test/kotlin/com/ultimatealarm/app/ring/RingReturnTest.kt`, with `var now = 0L` as the clock. The first body of
  each function returns NONE and `quiet` is false, as today's app does nothing. So each test fails at its expectation.
  - `itComesBackTwentySecondsAfterLeaving` (E-56, R-163): `shown()`, at 5 s `hidden()`. `tick()` at 24.9 s is NONE, at 25 s
    OPEN, at 44.9 s NONE, at 45 s OPEN. After `shown()` NONE for five minutes. In a second run nobody ever calls `shown()`: OPEN
    at 20 s.
  - `theDisplayGoingOffBringsItBackAtOnce` (R-163): in front and not in front, `displayOff()` is OPEN.
  - `inFrontTheNotificationIsQuiet` (U-66, R-164): begun away, `quiet` is false; `shown()` is QUIET and `quiet` true; a second
    `shown()` is NONE. Begun in front, `quiet` is true from the start.
  - **`thePinPageIsLeftInPeace`** (R-163, R-170): `hidden()` at 0, `waits` true from 5 s on. `tick()` each second up to 60 s:
    always NONE. `waits` false: NONE at 79 s, OPEN at 80 s. This needs a test of its own beside `itComesBack…`: without the rule
    OPEN comes at 20 s.
  - `theDisplayGoingOffDoesNotWaitForThePinPage`: `waits` true, `displayOff()` is OPEN.
  - `aBannerThatStaysIsTakenAway`: in front, `displayOff()`, no `hidden()`: `tick()` after 1 s NONE, after 2 s QUIET.
  - `aStepThatFailedIsTriedAgain` (R-163, R-164). QUIET: begun away, `shown()` at 0 is QUIET; `failed()`, and `quiet` is false.
    QUIET again at 2, 7 and 17 s, NONE a second before each, `failed()` after each. Then NONE for five minutes, and after
    `hidden()` and `shown()` QUIET again. OPEN: begun in front, `hidden()` at 0, OPEN at 20 s; `failed()`, and `quiet` is true
    again. OPEN at 22, 27 and 37 s, `failed()` after each, and at 57 s. That one works: NONE at 76 s, OPEN at 77 s.
  - `aReturnThatFailedInTheDarkComesAgainSoon` (R-163): in front, `displayOff()` at 0, `failed()`, `hidden()` at 0.3 s: OPEN at
    2 s and not first at 20.3 s. The same with `waits` true and `tick()` each second up to 30 s: always NONE. `waits` false:
    NONE at 31 s, OPEN at 32 s.
  - `turningThePhoneChangesNothing`: begun in front, `hidden`, 300 ms, `shown`: NONE each, and `quiet` stays true.
  - `onlyRingingScreensCount`, Robolectric, `@Config(sdk = [35], application = Application::class)`: `onActivityStarted` with an
    unstarted `PlainRingingActivity` from `Robolectric.buildActivity` sets `inFront`, another Activity doesn't;
    `onActivityStopped` takes it back.
- New: `app/src/test/kotlin/com/ultimatealarm/app/ring/RingForegroundTest.kt`, Robolectric, `@Config(sdk = [26, 35], application
  = Application::class)`, a bare `Service` from `Robolectric.buildService`. `shadowOf(service).setThrowInStartForeground(…)`
  makes Android refuse. The first body of all three functions is today's `goForeground`.
  - `aRefusedReturnLeavesTheRingAsItWas` (R-142, R-164): `begin` works; from then on refused: `swap` and `show(…, quiet = true)`
    are false, `id` is 1001, the service's last notification is still that of `begin`, and there is none under 1004. Today 1004
    is posted. Allowed again: `swap` gives 1006, once more 1001.
  - `aRingAfterTheLastOneTakesTheOtherNumber` (R-163): `begin("Work", quiet = false)`, and without leaving the foreground
    `begin("Run", quiet = false)`: `id` and the service's last foreground number are 1006, its notification says "Run" and has a
    `fullScreenIntent`. A third `begin`: 1001. Today 1001 each time.
  - `aRingThatCantBeginHasTheFallback` (R-144): refused from the start, `begin` is false and 1004 is there. A guard.
- New: `app/src/test/kotlin/com/ultimatealarm/app/ring/NotificationsTest.kt`, Robolectric, `@Config(sdk = [26, 35], application
  = Application::class)`
  - `everyTypeSaysWhatItIsFor` (U-134, R-165): after `ensureChannels`, `GentleWakeNotification.build` and
    `SnoozedNotification.show`, each type has a name and a sentence, the one for missed alarms (T44) too once it is made;
    "ringing" and "ringing_fallback" contain "Keep this on."; no name or sentence contains "backup" (U-133); "sunrise" doesn't
    exist, also if it was there before. Today no type has a sentence.
  - `theTitleNamesTheAlarm` (U-135, R-164): ring of an alarm at 6:30 "Work": "Alarm 06:30 · Work"; with 12 hours "Alarm 6:30 AM
    · Work", its no-break space from `Times.say`; no name: "Alarm 06:30"; before the first unlock, from `copy` (T36), the same;
    NAP "Nap"; TEST "Test alarm"; null "Alarm"; a MAIN whose `time` is null "Work", and without a name "Alarm". Today "Work".
  - `quietHasNoFullScreenIntent` (R-164): `ringing(…, quiet = true)` is on `ringing_quiet`, which has low importance, has no
    `fullScreenIntent` and has a `contentIntent`. Loud is on `ringing`, with both.
  - `anEndedSnoozeTakesItsNotificationAway` (R-407): two notifications "snoozed", a SNOOZE ahead only for alarm 3: after
    `clearEnded` only that of 3 is left. With an empty list (`[]`) in the mirror none. With a damaged text under its key
    `events` both stay.
- New: `app/src/androidTest/kotlin/com/ultimatealarm/app/WidgetTest.kt`, `theWidgetOpens` (Q-23): first line
  `instrumentation.uiAutomation` (T01), then the shell command `appwidget grantbind --package <package> --user 0`, an
  `AppWidgetHost`, `bindAppWidgetIdIfAllowed` with `NextAlarmWidgetReceiver` (T50), `createView` on the main thread; within 20 s
  a TextView has a text. A guard. The host is deleted in `@After`.
- `scripts/e2e/morning.sh`: run steps 5 to 7 against the app without step 4 of "Change" first. They fail at `RING_RETURN`. Steps
  1 to 4 and 8 to 12 are guards for what earlier tasks built.

Check by hand:

- API 34 and the newest, phone in use, an alarm "Work": the banner says "Alarm 06:30 · Work", "Tap to open the challenge". Tap
  it: the ringing screen opens, and nothing covers the clock. Pull the shade down: the notification stands among the silent
  ones. Compare with the design's pictures.
- Open another app. After 20 s the banner comes again, and every 20 s from then on. Two sums that were solved before are still
  solved after the way back, and `adb shell dumpsys vibrator_manager` (API 31 and later) still shows the alarm's vibration
  (R-163).
- With a PIN and after a restart, before unlocking (R-163, R-170): let an alarm with snooze ring, press "Unlock to snooze" and
  wait 40 s on the page. It stays. Go back: the ringing screen is there. Press again, wait 10 s, press the power key: the
  ringing screen comes back at once.
- While "You’re up" is showing after a solved ring, press HOME: nothing comes back.
- Android's page with the notification types: names and sentences as in the table; "Sunrise wake-up light" shows only as a
  deleted type. Switch "While the alarm screen is open" off, ring again, leave the screen: it still comes back.
- Snooze an alarm, then switch it off in the list, which asks for its challenge (T28): "Work is snoozed" is gone.
- On API 26 and the newest: a picture of the setup page and of the list with one alarm (`adb exec-out screencap -p`), side by
  side in the pull request (Q-23). Nothing lies under the bars, and nothing is cut off.
- An emulator has Android's own way with banners and lock screens. What a phone's maker changes there is for the visit with the
  borrowed phone: item 7 of "For the borrowed phone" in `docs/plan/plan.md`.

Documents: only this brief. For T58 to collect: the table of the measurement for ADR-074; the result of Q-17 for the last
paragraph of ADR-033; "(seen)" lines above; `docs/STRINGS.md` and `README.md`, if they name the old types; `morning.sh` in the
list of checks.

Done when:

- The table of the measurement is in the pull request, for all four versions, and the throwaway branch is gone.
- All tests above are green; each but the guards was seen to fail first.
- `morning.sh` is green on API 26, 31, 34 and the newest, and on the release code on 34 (R-608); `scripts/emulator-ci.sh --plan`
  passes.
- During steps 5 to 7 no `RING_SWAP_FAIL` came, `dumpsys audio` showed one and the same player, and `dumpsys activity services`
  never `isForeground=false`.
- `unlock-to-snooze.sh` is green with its 30 s on the page for the PIN.
- The answer to Q-17 is in the pull request, with the log of both emulators.
- `grep -rn "CHANNEL_SUNRISE\|ID_SUNRISE\|backup sound\|R.string.channel_" app/src` finds nothing.

Found on the way:
