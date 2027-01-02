# T01 The alarm test is stable, and the checks hear the alarm

Status: done · Wave: 1 · Depends on: none · Size: small

Goal: A green check means that the alarm was heard. Today a silent alarm, or a ringing screen that never opens,
passes. Nobody who uses the app sees a difference.

Answers: Q-02, Q-14. Requirements: R-606; it holds R-140, R-141 and
R-143 from outside.

Design: none. Nothing on a screen changes.

Decided here:

- This task is merged first, alone. Every later merge relies on its checks.
- The app's own note `PLAYER_START` is not enough, and neither is a running player alone: the note is written by the code
  under test, and a player may be left over from an earlier ring. Both are required, for each ring.
- The last-resort tone (`PLAYER_TONE_FALLBACK`) does not count as sound. On an emulator the real sound has to play; if only
  the tone is left, something is broken.
- If Android names a `mutedState` for the player, it has to be `none`. Older versions don't name one, and then it isn't asked.
- The ringing screen is required only when the phone was dark before. With the phone in use, Android shows a banner and
  no full screen, and that is right.
- A dark emulator is not locked by itself: emulator images come with the lock screen set to "None" (seen on API 26 and 37, where
  sleep and wake led straight back to the app). So `sleep_phone` switches it on first, and asks for it:
  `dumpsys activity activities` has `KeyguardShowing=true` (`mKeyguardShowing=true` on Android 8).
- No retry anywhere. A check that is run again until it passes proves nothing. Each check looks every second until its time
  is up, and then says what it saw.
- The random `NullPointerException` in `AlarmFiresTest.alarmFiresAndRingsUntilDismissed` on Android 8 has a likely cause,
  not a proven one: below Android 12 the test's first connection to `UiAutomation` happens in `tearDown`, right after a
  ring. It can't be made to fail on purpose, so there is no failing test for it. Three green runs in a row are the proof.

Change:

1. First commit, alone: `app/src/androidTest/kotlin/com/ultimatealarm/app/AlarmFiresTest.kt`
   - A new field `private lateinit var ui: UiAutomation`, and `ui = instrumentation.uiAutomation` as the first line of
     `setUp`, before the version checks. `shell()` and `grantRuntimePermission` use `ui`.
   - One comment above that line: `// Connect before the first ring: below Android 12 this was the first call in tearDown,
     and it failed at random there.`
   - Nothing else in this file changes.

2. `scripts/emulator-e2e.sh`, next to `wait_for`. T02 copies these five as they stand into `scripts/e2e-lib.sh`, so they
   use nothing but `adb`, `count` and each other.

   ```bash
   PLAYING="PLAYER_START source="   # "PLAYER_START" alone would also count PLAYER_START_FAIL
   ALARM_PLAYER='USAGE_ALARM|usage=4'   # for grep -E: a player with alarm usage; Android 8 writes the number
   sleep_phone()                    # no parameters
   wait_for_sound()                 # $1 how many PLAYING lines there were before the ring, $2 seconds, 20 if missing
   wait_for_ringing_screen()        # $1 seconds, 20 if missing
   ```

   - **`sleep_phone`** sends `adb shell input keyevent KEYCODE_SLEEP` and looks at `adb shell dumpsys power` each second,
     for at most 10 s, until the word after `mWakefulness=` is something other than `Awake`. No such word counts as
     "not yet". Time is up: `FAIL the phone did not go to sleep`, return 1. Before the key it runs
     `adb shell locksettings set-disabled false`, and it also waits for `KeyguardShowing=true`; without it:
     `FAIL the phone is dark but not locked`. Android 17 has a second line `mWakefulness=1`, so only words count, not digits.
   - **`wait_for_sound`** succeeds when `count "$PLAYING"` is greater than `$1` and one single line of
     `adb shell dumpsys audio` has `state:started` and fits `$ALARM_PLAYER`. A line with `mutedState:` followed by anything but
     `none` doesn't count. On success it prints `heard: ` and that line. Time is up: `FAIL no sound after <n> s`, both counts,
     all lines of `dumpsys audio` that fit `$ALARM_PLAYER`, and the last 20 lines of the app's log; return 1.
   - No script writes `USAGE_ALARM` itself. Whoever looks for a player, or for none, uses `$ALARM_PLAYER`. Otherwise a check for
     silence passes on Android 8 while the alarm sounds.
   - **`wait_for_ringing_screen`** succeeds when a line of `adb shell dumpsys activity activities` has `resumedActivity`
     (any case) and `ring\.RingingActivity`, and `dumpsys power` says `mWakefulness=Awake`. On success it prints `screen: ` and
     that line. Time is up: `FAIL the ringing screen is not in front after <n> s`, every `resumedActivity` line and the
     `mWakefulness` line; return 1.
   - The pattern is `ring\.RingingActivity`, with the dot. T02 adds a `PlainRingingActivity`, whose name contains
     "RingingActivity", and a crash in a normal ring would otherwise pass unnoticed. It also holds after T09 changes the
     app id.
   - The script runs with `pipefail`. So never `adb shell dumpsys … | grep -q`: `grep -q` stops reading at the first hit,
     `adb` then ends with an error, and the whole pipe counts as failed although the line was there. Read the output into a
     variable first, or use `grep` without `-q`. Every `grep` that may find nothing ends in `|| true`.
   - The seconds count the pauses, not the time `dumpsys` takes. That is accurate enough, and none of the waits is endless.

3. The steps in `scripts/emulator-e2e.sh`. "Before a ring" means: `sounds=$(count "$PLAYING")` beside the line that counts
   `RING_START`.

   | Step | Before the ring | After its `wait_for "RING_START"`, before anything else |
   |---|---|---|
   | 1 fires | `sleep_phone`, count | sound, screen |
   | 2 Doze | `sleep_phone` in place of the `KEYCODE_SLEEP` line, count | sound, screen; only then `unforce` and the battery |
   | 4 first ring | count | sound; only then the restart |
   | 4 the ring that comes back | count again right before `adb reboot` | sound, after the `protected` check |
   | 4 the next alarm | right before the `stop_ring` of the ring that came back: count. After it, if there is no new `RING_START` yet: `sleep_phone` | sound; screen only if `sleep_phone` ran |
   | 5 first ring | `sleep_phone`, count | sound, screen |
   | 5 after the kill | count again right before `kill_app` | sound |

   - "The next alarm" is counted before `stop_ring`, because it may come due while the earlier ring still sounds. Then it starts
     about two seconds after the stop, and a count taken after that would miss it. `stop_ring` waits three seconds, so the
     `RING_START` of an alarm that was waiting is there by then. The phone is never sent to sleep while a ring sounds: from
     T56 on the app wakes it at once.
   - After the restart and after the kill the screen is not asked for: the phone is awake then, and T02 checks which
     screen comes after a crash.
   - The comment at the top of the file says what a ring now means: `A ring counts only if a player with alarm usage runs,
     and, where the phone was dark, if the ringing screen is in front.`
   - The app is started without `-W`, and the script waits for its first log line instead. A run now leaves the phone locked, and
     behind the lock screen of Android 8 `am start -W` may never return.
   - `scripts/emulator-ci.sh` stays. Its limit of 32 minutes is for a run that hangs. A wait that succeeds ends at once, and
     one that doesn't ends the run, so the new waits don't add up.
   - `.github/workflows/emulator.yml`: the emulator for API 26 starts with `-prop qemu.hw.mainkeys=0`, which gives it a navigation
     bar. Without one, SystemUI of Android 8.0 crashes as soon as a screen shows over the lock screen (`NavigationBarFragment` is
     null). It then hangs behind its error dialog, and the phone never locks again. The device tests before the script were enough
     for that. A device made with `-d pixel` has the bar, so it can't be seen there.

4. New: `app/src/androidTest/kotlin/com/ultimatealarm/app/SoundFallbackTest.kt`, see "Tests first".

Provides: for T02, which copies them into `scripts/e2e-lib.sh`, and through it for the scripts of T08, T17, T36 and T56:

- `PLAYING`, `ALARM_PLAYER`, `sleep_phone`, `wait_for_sound <before> [seconds]`, `wait_for_ringing_screen [seconds]`, as above.
- How every script asks after every ring:

  ```bash
  sleep_phone
  rings=$(count "RING_START"); sounds=$(count "$PLAYING")
  ctl test --ei seconds 15
  wait_for "RING_START" $((rings + 1)) 90
  wait_for_sound "$sounds"
  wait_for_ringing_screen
  stop_ring
  ```

- `SoundFallbackTest`. T12 rebuilds the player behind it and keeps the test as it is.
- A rule for every new device test: who calls `uiAutomation` or `executeShellCommand` connects in the first line of `setUp`.

Leave alone:

- `AlarmPlayer.kt`, `RingingService.kt` and all other app code. Keeping the sound going is T12's, and crashes are T02's.
- The app id, `run-as` and the log file in the script: T09 changes them.
- The same gap in `RingFallbackTest` and `AlarmFiresTest`, which mostly ask for `RingingSession.isRinging`. The scripts now
  hold the sound, and T12 and T19 change these tests with the code they are about.

Tests first:

- **The script, step 1, with a silent alarm.** Before you change the script, comment out `p.start(null,
  VibrationPattern.STANDARD)` in `RingingService.startRinging`, install that build and run the script. Today it prints
  `PASS fires`: that is Q-02. With the new functions the same build has to stop in step 1 with `FAIL no sound`.
  For R-606, first sentence.
- **The script, step 1, without a screen.** The same with `tryLaunchActivity()` in `startRinging` and
  `.setFullScreenIntent(open, true)` in `Notifications.ringing` commented out. Today `PASS fires`: that is Q-14. Afterwards
  `heard: …`, then `FAIL the ringing screen is not in front`. For the second sentence of the same requirement.
- Take both changes back and don't commit them. Put the four outputs into the pull request.
- **`SoundFallbackTest.anUnreadableSoundStillPlaysAnAlarmSound`**, a guard: it passes today, and holds R-143 on a real
  player, which until now only `AlarmOutputChainTest` held, without Android.
  - `AlarmPlayer(context)`, then on the main thread (`instrumentation.runOnMainSync`)
    `start("content://com.ultimatealarm.missing/sound", VibrationPattern.NONE)`. No app answers to that address.
  - Within 10 s `activeSource` is `"system"` or `"bundled"`, and `AudioManager.activePlaybackConfigurations` has an entry with
    `AudioAttributes.USAGE_ALARM`. Read `activeSource` on the main thread too, and look every 250 ms: after T12 the sound
    starts on a thread of its own, and the test must pass then without a change.
  - `tearDown` stops the player on the main thread.
  - See it fail once: comment out the two lines in `AlarmPlayer.start` that add the system and the bundled sound. Then only
    the tone is left, and the test has to fail. Take it back.

Check by hand:

- Before you write the functions, look at the real lines. On each version you can start here, let an alarm ring with the
  phone dark (`ctl test` is the broadcast in `docs/prompts/1-review.md`), then look at `adb shell dumpsys audio`,
  `adb shell dumpsys activity activities` and `adb shell dumpsys power`. The words above are only partly proven, and only on API 37;
  `usage=4` is what `docs/prompts/5-second-review.md` says about Android 8. If a version writes a player differently, widen
  `ALARM_PLAYER`, so that every script gets it, and never leave a version out.
- The lock screen, on each version you can start here: `adb shell input keyevent KEYCODE_SLEEP`, two seconds later
  `KEYCODE_WAKEUP`, then `adb exec-out screencap -p > lock.png`. It shows the lock screen and not the app. If a version shows the
  app, a ring there isn't "locked" (R-606): let `sleep_phone` set that up first, and say so in the pull request.
- Run the whole script once on the emulator: `./scripts/emulator-e2e.sh` with the exports from `docs/prompts/1-review.md`.
  Every step prints `PASS`, with a `heard:` line for each of its rings and a `screen:` line wherever the table asks for one.
- In the pull request's emulator jobs for API 26, 31, 34 and 37, read the output even when it is green: seven `heard:` and
  four `screen:` lines on each (three where the next alarm of step 4 had been waiting). Then start the workflow for the same commit twice more, one after the other: a second start on the
  same branch cancels the first. Keep the pull request a draft until all three are through.
- If the `NullPointerException` comes back in one of these runs, say so in the pull request with its stack trace. Don't add a
  retry and don't switch the test off.

Documents: only this brief. For T58 to collect: nothing.

Done when:

- Both broken builds were reported by the script, each with its own message, and the four outputs are in the pull request.
- `SoundFallbackTest` is green on all four versions, and was seen to fail with only the tone left.
- The emulator workflow was green three times on API 26, 31, 34 and 37 for the same commit, or the pull request says which run
  failed, where, and why that isn't this task's fault.
- Each of these runs shows seven `heard:` lines and four `screen:` lines for each version, or three where the next alarm of step 4 had been waiting.
- The diff touches the two test files, `scripts/emulator-e2e.sh`, one option in
  `.github/workflows/emulator.yml` and this brief, and no app code.

Found on the way:

- **On Android 8 no check covers Doze.** Step 2 prints `Unable to go deep idle; not enabled` there and `ACTIVE` instead of `IDLE`,
  on CI too, and still says `PASS doze`. The ring it checks is an ordinary one. Android 12, 14 and 17 do go to `IDLE`. Nothing
  says that an alarm fails in Doze on Android 8, but no check would notice. `adb shell dumpsys deviceidle enable` before
  `force-idle` is enough to get to `IDLE` there. Prompt for the fix: "In step 2 of `scripts/emulator-e2e.sh`, run
  `adb shell dumpsys deviceidle enable` before `force-idle`, and fail the step unless `dumpsys deviceidle get deep` then says
  `IDLE`. Show that line for API 26, 31, 34 and 37 in the pull request."
