# T12 The sound and the vibration keep going, start low and never jump

Status: open · Wave: 2 · Depends on: T01, T02 · Size: medium

Goal: The alarm keeps sounding if its sound file hangs or fails, keeps vibrating after the power button or a call,
starts at its lowest step, and never gets louder because you touch it.

Answers: E-20, E-45, E-46, E-49, E-55, E-67. Requirements: R-143, R-203, R-404; it touches R-141 and R-344.
Partly: E-47 (the volume no longer follows the phone's clock; the emergency stop does until T32), V-11 (the volume rises
back over 4 s here; the words "Getting louder" and the bar come with T51).

Design: `docs/design/spec.md`, "Sound and volume": the rows "The alarm starts", "30 s without input, 20 s in Activity"
and those on the vibration.

Decided here:

- (heard) Every ring begins at 20 % and rises as if the alarm had a rise of 30 s, until the alarm has been read. That
  takes a moment. An alarm without a rise then goes to full volume at once. Before the first unlock nothing can be read,
  so it stays with 30 s until the phone is unlocked. That holds after T36 too: its copy knows the sound, not the rise.
- (heard) A sound that stops in the middle is started once more. If it stops a second time in the same ring, the next
  one of the chain takes over.
- (heard) If the phone's clock is set back during a ring, the alarm goes to full volume at the end of its rise all the
  same, and a touch that now lies in the future no longer keeps it quiet. Loud is the safe side.
- (heard) The last resort, the tone, always plays at full alarm volume. `ToneGenerator` can't change its volume while it
  plays, and when it is needed everything else has failed.
- (heard) The vibration starts again after a whole number of its patterns, at most 10 s, so that nobody feels a break.
- (heard) The sound that a ringing screen plays by itself, when the service can't start, stays at full volume. Something
  has gone wrong then.
- The alarm's own sound is opened while the phone's alarm sound plays. The change comes when the new one really plays,
  so there is no gap.
- A hanging player is left behind on its thread and let go when it comes back. Nothing ever waits for it, not even the
  end of the ring.
- (heard) If a player that plays gives no answer for 2 s, it counts as stopped, and its sound is started anew. If the old
  one was sounding all the same, both are heard until it is let go. Two sounds are better than none.
- The tone counts as playing as soon as Android has taken it. Nothing can be asked about it afterwards, and nothing would
  come after it.
- Whether the position moves is asked only for the alarm's own and the phone's sound. The app's own sound moves on only
  if the player itself says that it doesn't play. Some phone may count positions wrongly, and that must not end at the
  tone.

Change:

1. `domain/src/main/kotlin/com/ultimatealarm/domain/audio/VolumePolicy.kt`. A new last parameter `riseBack` of 4 s, and
   the functions under "Provides". With `rise(t)` the volume without any input, and a touch at `u`:

   | When | Volume |
   |---|---|
   | no touch, or a touch more than 2 s in the future | `rise(now)` |
   | less than `idleTimeout` since `u` | the lower of `engagedFraction` and `rise(now)` |
   | then for `riseBack` | `q + (rise(now) − q) × part of the 4 s`, with `q` the lower of `engagedFraction` and `rise(u + idleTimeout)` |
   | after that | `rise(now)` |

   `rise` for a start more than 2 s in the future is 1. Up to 2 s count as now: a phone that corrects its clock by a
   second must not jump to full volume.
2. `domain/src/main/kotlin/com/ultimatealarm/domain/audio/AlarmOutputChain.kt`: `fun onPlaybackStopped()`: the current
   stage has played and then stopped. The first time in a ring it plays again; the second time it is `onStageFailed()`.
   Counted for each stage. The rest stays: the order, the 5 s before the last stage is tried again, and that nothing
   here throws. Add no stage and take none away.
3. `app/src/main/kotlin/com/ultimatealarm/app/ring/AlarmPlayer.kt`. It is called on the main thread as today, and no
   function of it waits.
   - `private fun play(stage: Int)` starts an attempt with a number. A thread of its own makes the `MediaPlayer`, sets
     the source, `prepare()`, volume, `start()`. Opening can hang as well as preparing, so `prepareAsync` isn't enough.
   - **Every call to a player runs on the thread of its attempt,** from the first to `release()`: `setVolume` (every
     500 ms), `isPlaying`, `currentPosition`, `stop()` too. All of them ask the same service of Android, and each can
     hang. The thread lives until its player has been let go. The main thread keeps the volume, hands work over with
     `private fun onPlayer(call: (MediaPlayer) -> Unit)` and gets the answers; it never touches a player. `setVolume`
     hands over only if the last one is done, and the volume is read when the call runs, so nothing piles up behind a
     player that hangs.
   - The thread asks whether its number is still the current one before `start()`, and hands the result to the main
     thread. Is it current: the old player goes, the new one is `player`, the volume is set once more. Is it not: it is
     let go.
   - 2 s after the start of an attempt that hasn't played: `PLAYER_SOURCE_FAIL source=… why=late` and the next stage.
     `onError`: `why=error`.
   - "Plays" is: `start()` came back and `isPlaying` is true. Only then `activeSource`, `playing = true`, and the log
     line `PLAYER_START source=… volume=0.20`. The scripts count `PLAYER_START source=` (T01), so it must never be
     written for a sound that only might play.
   - From then on a look every 2.5 s, as long as it rings. `isPlaying` false, or `currentPosition` the same as at the
     last look and still the same 200 ms later, or no answer 2 s after it was asked: `why=stopped` and
     `onPlaybackStopped()`. The second look keeps a short loop from being taken for a stopped one.
   - **The tone** is made on the thread of its attempt too. It plays once `startTone` has returned true: then
     `activeSource` is "tone" and `playing` is true. From there on no limit of 2 s and no look holds for it. It is
     repeated every 1.3 s as today. If `startTone` says false, at the first time or at a repeat, or making it throws:
     the old `ToneGenerator` is let go, `why=error`, and `onStageFailed()`. It is the last stage, so the chain tries it
     again after 5 s, as often as it takes, while the vibration goes on.
   - `start` while something plays keeps the old player until the new one plays. It never goes through `stop()`. T45
     puts audio focus and calls into `start` and `stop`, and nowhere else.
   - `playing` turns false when the sound that played has stopped and nothing has taken its place yet.
   - The vibration: `vibrateAgain()`, and the app's own repeat. "None" stays without. Nothing is cancelled before: a new
     vibration replaces the old one without a break.
   - `setVolume` before `start` counts for the first sound. Without it the volume is full, as today.
4. `app/src/main/kotlin/com/ultimatealarm/app/ring/RingingService.kt`
   - Order in `startRinging`: `p.setVolume(policy().first(…))`, `p.start(null, STANDARD)`, session, `volumeLoop()` at
     once in a coroutine of its own. Today the loop begins after the alarm, the history and the reschedule; that is the
     2 s of full volume of E-45.
   - `policy()` is made anew in each turn: `VolumePolicy.of(rampSeconds, state.activityIdleWindow)`. `rampSeconds` is
     null until the alarm has been read. The field `volumePolicy` goes.
   - The rise counts by `SystemClock.elapsedRealtime()`: at the start of the ring
     `base = elapsedRealtime − (now − startedAt)`, and in each turn `ringStartedAt = now − (elapsedRealtime − base)`. A
     ring that is carried on keeps its old start, so it begins at full volume.
   - The alarm's own sound: only `p.start(alarm.soundUri, alarm.vibration)`, without the `stop()` before it.
   - A coroutine collects `p.playing`. True: `CrashGuard.ringSounds()` (T02; it moves here from the line after `start`),
     and `Notifications.cancelFallback` with the condition that T02 has. So the audible notification goes only once the
     alarm itself is heard.
   - `private fun onDisplayOff()`, called by a receiver for `Intent.ACTION_SCREEN_OFF`, registered with
     `ContextCompat.registerReceiver(…, RECEIVER_NOT_EXPORTED)` when the ring begins, and taken back in `stopEverything`
     and `onDestroy`. It calls `player?.vibrateAgain()` at once and again after 500 ms, because Android ends the
     vibration on the same occasion and may be later than we are. It can't be in the manifest: Android doesn't deliver
     this one there.

Each thing that can happen in between:

| What happens | What follows |
|---|---|
| The sound hangs while it is opened | after 2 s the next one; at most 6 s until the app's own, with vibration all the time |
| All of Android's sound service restarts | the player reports an error or stops; the chain goes on, at the latest at the next look |
| A player that plays doesn't answer any more | the screen and the volume go on; after 2 s without an answer its sound is started anew, the second time the next one |
| Even the tone is refused | again every 5 s; the vibration goes on |
| A call comes in | the phone's vibration takes the alarm's place; ours is back within 10 s after the call |
| The power button | the vibration is back within a second |
| The screen is turned or another app opens | nothing: all of this is in the service |
| The ring ends while a sound is being opened | it never starts; its number is old |
| The app is killed | T02: the ring comes back at full volume, because its start is long ago |
| Before the first unlock | the same, with the phone's alarm sound or the app's own |

Provides:

- For T19, T28, T32, T36, T45, T51 and T56:

  ```kotlin
  // com.ultimatealarm.domain.audio
  data class VolumePolicy(rampUp: Duration = 30 s, rampStartFraction: Float = 0.2f, engagedFraction: Float = 0.3f,
      idleTimeout: Duration = 30 s, val riseBack: Duration = 4 s) {
      fun volume(ringStartedAt: Instant, now: Instant, lastInteraction: Instant?): Float
      fun first(ringStartedAt: Instant, now: Instant): Float                     // without input: what the player starts with
      fun quietLeft(now: Instant, lastInteraction: Instant?): Duration?          // from 30 s (20 s) down to 0; null: not quiet
      fun isRisingBack(now: Instant, lastInteraction: Instant?): Boolean         // the 4 s after it: "Getting louder"
      companion object { const val MIN_FRACTION: Float;  fun forActivity(base: VolumePolicy): VolumePolicy
          fun of(rampSeconds: Int?, activityIdleWindow: Boolean): VolumePolicy } // null: 30 s
  }
  AlarmOutputChain.onPlaybackStopped()
  // com.ultimatealarm.app.ring
  class AlarmPlayer(context: Context, prepare: (MediaPlayer) -> Unit = { it.prepare() },      // the last two only for tests
      beep: (ToneGenerator) -> Boolean = { it.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 1_000) }) {
      fun start(soundUri: String?, vibration: VibrationPattern, gentle: Boolean = false)
      fun setVolume(fraction: Float)
      fun stop(cancelVibration: Boolean = true)
      fun vibrateAgain()
      val activeSource: String                 // "none" until something plays, then "custom", "system", "bundled" or "tone"
      val playing: StateFlow<Boolean>          // it has been seen to play, just now
  }
  ```

- For T51: the screen makes the same policy as the service,
  `VolumePolicy.of(state.alarm?.rampSeconds, state.activityIdleWindow)`, and asks it with `state.lastInteraction`.
- For T28: a ring that should begin at 30 % has `rampUp = Duration.ZERO` and a touch at its start. Then 0.3 for 30 s,
  and full 4 s later.
- For T19: `playing` is what "the ring sounds" means. For T56: `onDisplayOff()` in RingingService is the one place that
  hears that the display went off.
- For T45: `setPreferredDevice` is a call to a player like the others. It goes through `onPlayer`, and what it gives back
  arrives later, on the main thread.
- Log: `PLAYER_START source=… volume=…`, `PLAYER_SOURCE_FAIL source=… why=late|error|stopped`, `PLAYER_TONE_FALLBACK` as
  today.

Leave alone:

- `RingingSession.kt`, `RingingActivity.kt`, `RingingScreen.kt`: T16 has them in this wave. `CameraEngagementTest.kt`:
  T10. `SoundFallbackTest.kt` (T01) stays as it is.
- What counts as input: as today, each `RingingSession.touch()`. T10 and T32 change who calls it.
- Music, phone calls and the sound of the gentle wake: T45. `PreAlarmService` stays; it uses the same player and has its
  checks from now on.
- The order at the start of a ring and the history row: T19.

Tests first:

- `domain/src/test/kotlin/com/ultimatealarm/domain/audio/VolumePolicyTest.kt`, `t0` and `p` as there; `slow` has
  `rampUp` 120 s:
  - `quieterWhileEngagedThenFullAfterIdle` becomes `quieterWhileEngagedThenLouderWithinFourSeconds`: `now` = t0 + 120 s.
    Touch 5 s ago: 0.3. 30 s: 0.3, today 1. 32 s: 0.65. 34 s: 1. Activity: 19 s 0.3, 20 s 0.3, 22 s 0.65, 24 s 1; today
    21 s is 1. (R-203)
  - `aTouchNeverMakesItLouder`: `slow`, touched one second before: 1 s 0.2067, 10 s 0.2667, 16 s 0.3. Today 0.3 each
    time. (R-203)
  - `afterTheQuietTimeItGoesToWhereTheRiseIs`: `slow`, touch at 50 s: at 80 s 0.3, at 82 s 0.5233, at 84 s 0.76.
  - `itNeverJumps`, as a property: any touch, steps of 0.5 s: two volumes next to each other differ by at most 0.1, and
    never by going down except by the touch itself.
  - `aClockSetBackIsNeverQuiet`: start an hour ahead of `now`: 1, today 0.2. Touch an hour ahead: 1, today 0.3. Start or
    touch 1 s ahead: as now. (R-404)
  - `howLongItStaysQuiet`: `quietLeft` at 0, 12 and 29.5 s after the touch: 30, 18 and 0.5 s; at 30 s null; without a
    touch null; Activity at 5 s: 15 s. `isRisingBack` at 29 s no, 30 s yes, 33.9 s yes, 34 s no.
  - `theFirstVolumeIsTheLowestStep`: `first(t0, t0)` is 0.2; `of(0, false)` 1; `of(null, false)` 0.2; a start 5 minutes
    ago 1.
  - Guards: `rampsUp`, `noRamp`, `neverSilent`, `rejectsSilentEngaged`.
- `domain/src/test/kotlin/com/ultimatealarm/domain/audio/AlarmOutputChainTest.kt`, with its `Recorder`:
  - `aStoppedSoundPlaysOnceMore`: two stages; `onPlaybackStopped()` gives `play0` again; the second time `play1`. Then
    the last: `play1` again, then `retry`. (R-143)
  - `aSoundThatStoppedOnceAndFailsGoesOn`: `onPlaybackStopped()` with stage 0 broken by now: `play1`.
    `afterStopNothingPlays`: nothing after `stop()`.
  - The seven tests that are there stay, as guards.
- `app/src/test/kotlin/com/ultimatealarm/app/ring/AlarmPlayerTest.kt`, new,
  `@RunWith(AndroidJUnit4::class) @Config(sdk = [35], application = Application::class)`. In `@Before`
  `ShadowMediaPlayer.setMediaInfoProvider` with 30 s of sound for every source. Without it Robolectric's player throws
  for each source, and every test would end at the tone. The player under test is caught with
  `ShadowMediaPlayer.setCreateListener`.
  - `theVibrationComesAgain`: `start(null, STANDARD)`, `ShadowVibrator` is cancelled by hand, 10 s later it vibrates.
    With `vibrateAgain()` at once. With NONE never. Today never. (R-143)
  - `aHangingSoundDoesntHoldUpTheCaller`: a `prepare` that waits for a latch at its **first** call only. `start` comes
    back at once, and a task posted to the main thread runs. `activeSource` is "none", `playing` false. After 2 s the
    second sound plays, and both say so. Then the latch opens: no other player starts, `activeSource` stays. Today
    `start` doesn't come back. (R-143)
  - `stoppedWhileItIsOpened`: the same latch, `stop` within the first second comes back at once; the latch opens: nothing
    starts, nothing plays, `playing` stays false.
  - `aSoundThatStopsIsStartedAgain` (R-143, E-49): a sound of the alarm's own plays. The test pauses the shadow player
    from outside: 2.5 s later the same source plays again. Paused once more: the next source. Today nobody looks again
    after the first 2.5 s. A second run with a shadow class of its own whose `getCurrentPosition` always says the same
    while `isPlaying` is true: the same two steps.
  - `aPlayerThatDoesntAnswerHoldsUpNothing`: a shadow class whose `isPlaying` waits for a latch from its second call on:
    `setVolume` comes back at once, the main thread goes on, and 2 s after the look the source is started anew.
  - `theToneIsTheEnd` (R-143): a `prepare` that always throws, and a sound of the alarm's own, so three sources: then
    `activeSource` is "tone" and `playing` is true. 10 s later `prepare` was still called three times, and it is still
    the tone.
    `aToneThatIsRefusedIsTriedAgain`: the same with a `beep` that says false once: `playing` is false, and 5 s later it
    is the tone.
  - `theFirstSoundHasTheFirstVolume`, a guard: `setVolume(0.2f)` before `start`: `ShadowMediaPlayer` has 0.2 at its
    `start`. AlarmPlayer does that today. What is wrong today is the order in the service, and `aRingIsHeard` below holds
    it. (R-404)
- `app/src/androidTest/kotlin/com/ultimatealarm/app/AlarmFiresTest.kt`, on all four versions:
  - `aSoundThatHangsIsReplaced`: a pipe made with `Os.mkfifo` in `filesDir`, and its `file:` address as the sound:
    nobody writes into it, so opening it waits for ever. `start` is posted to the main thread; a second post runs within
    a second; within 8 s `activeSource` is "system" or "bundled", and `activePlaybackConfigurations` has one with
    `USAGE_ALARM`. Today the main thread hangs: the second post never runs. At the end open the pipe for writing and
    close it, so that the thread can go. (R-143)
  - `aRingIsHeard` (R-404, E-45): a TEST ring in 5 s: `activePlaybackConfigurations` has `USAGE_ALARM` within 10 s of its
    start, and still 5 s later. And the first `PLAYER_START source=` in logcat after this `RING_START` has a
    `volume=` of 0.25 at most (`uiAutomation.executeShellCommand("logcat -d -v raw -s UltimateAlarm")`). Today that line has no
    volume, and the sound begins at full volume.

Check by hand:

1. **Ten minutes with a hanging sound.** `ctl alarm --ei minutes 3`. `adb shell run-as <app id> mkfifo files/hang`. As
   root with `sqlite3` on the app's database (its name is in `AppModule.database`):
   `update alarms set soundUri = 'file:///data/data/<app id>/files/hang'`. Let it ring, dark, untouched.
   `adb shell dumpsys audio` once every 10 s for ten minutes has a `state:started` line each time that fits
   `$ALARM_PLAYER` of `scripts/e2e-lib.sh` (T01, T02): `USAGE_ALARM`, on Android 8 `usage=4`. The log has
   `PLAYER_SOURCE_FAIL source=custom why=late` once.
2. In the middle of a ring `adb shell su 0 killall mediaserver`, then `… killall audioserver`: sound again within 5 s
   each time, looked for as in step 1.
3. The first `PLAYER_START` of a ring says `volume=0.20`, or up to 0.25 on a slow emulator, because the rise has
   begun by then. Listen to a whole ring once, with an emulator that has sound
   (without `-noaudio`): it starts low, rises without a step, gets quieter with the first tap or stays as low as it was,
   and goes up again softly 30 s after the last one. Write down that you did.
4. `adb shell input keyevent KEYCODE_POWER` during a ring: `adb shell dumpsys vibrator_manager` (Android 12 and later)
   shows a new vibration of the app within a second.
5. `adb emu gsm call 5551234` during a ring, then `adb emu gsm cancel 5551234`: within 10 s the same list shows one of
   the app.
6. `adb shell su 0 date` one hour back, in the first 10 s of a ring: full volume 30 s after the start, not later. Set
   the clock right afterwards.
7. Ring, emergency stop or `stop_ring` within the first second: silence, and no `PLAYER_START` comes after `RING_STOP`.

What an emulator can't show: how strong the vibration is, and whether a phone maker lets it go on with the display off.
Nobody can before 1.0 but the owner on a borrowed phone.

Documents: only this brief. For T58 to collect, `CHANGELOG.md`: "The alarm starts quietly, rises evenly and never gets
louder because you touch it." and "If a sound can't be played or stops, the next one takes over, and the vibration comes
back after a call or the power button."

Done when:

- `dumpsys audio` was looked at for ten minutes as in step 1, and the lines of the alarm's player (`USAGE_ALARM`, on
  Android 8 `usage=4`) from the first and the last look are in the pull request.
- `aSoundThatHangsIsReplaced` is green on API 26, 31, 34 and 37.
- Each test above was seen to fail for the reason it gives, or is named here as a guard.
- `grep -n "prepare\|setDataSource\|isPlaying\|currentPosition\|setVolume(\|release()" app/src/main/kotlin/com/ultimatealarm/app/ring/AlarmPlayer.kt`
  finds only lines that run on the thread of an attempt, and the function `setVolume` of AlarmPlayer itself.
- The order of the chain is unchanged: own sound, the phone's alarm sound, the app's own, the tone.

Found on the way:
