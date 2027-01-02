# T45 Gentle wake has its own soft sound, music pauses, and a call doesn't swallow the alarm

Status: open · Wave: 6 · Depends on: T12, T19, T28, T29, T36 · Size: large

Goal: The gentle wake plays a soft sound of its own that rises from silence and can be stopped with one tap; the alarm after it stays set. Music pauses while an alarm rings.
An alarm during a phone call comes from the loudspeaker and vibrates.

Answers: E-22, E-30, E-48, E-74, U-121. Sounds S06, S08, S09. Requirements: R-159, R-160, R-401. Decision: ADR-068.
Partly: U-134 (gentle wake gets its own type with its sentence; the other types are T56's). The sunrise screen is T55's.

Design: `docs/design/spec.md`, "Sound and volume", rows "Gentle wake", "Music or a podcast is playing", "During a phone call"; "Outside the app", row "Gentle wake, with or without sunrise". No picture.

Decided here:

- (heard) The sound: four soft tones like struck glass bowls, 3 s apart, A, C sharp, E, C sharp, over and over. It rises evenly for 20 s and then stays. It can't be taken for the alarm, whose tone is a beep.
- (heard) If a second gentle wake comes while one plays, the sound goes on as it is and its 60 s start again.
- (heard) If the soft sound can't be played, there is only the vibration. Never the emergency tone: it isn't the alarm, which comes at its own time.
- (heard) Before the first unlock the app can't know that an alarm has the vibration "None", so the gentle wake vibrates lightly.
- (heard) After the ring, music goes on by itself, also after "Snooze". Android tells the other app so.
- (heard) During a call through a headset the alarm comes from the phone's loudspeaker only. Whoever fell asleep in a call may have lost the headset.
- (heard) A phone that is only being called isn't in a call yet. The alarm sounds as always.
- (seen) A tap on the notification opens the app, with a sunrise too. Today that one opens the sunrise, which is already open.
- (heard) Swiping the notification away stops the sound too. Otherwise nothing could stop it any more.
- (seen) Without the permission for notifications there is no button. The sound ends after 60 s by itself.
- The sound is a WAV, like the two others: 190 KB, no encoder needed, and a unit test can read it.
- During a call the app doesn't ask for the audio focus. Android refuses it then anyway, and an internet call could be put on hold. It asks once the call is over.

Change:

1. New: `app/src/main/res/raw/gentle_wake.wav`, mono, 16 bit, 8,000 Hz (nothing in it is above 2,000 Hz), 12 s. Made from the repo root with ffmpeg:

   ```bash
   n() { u="mod(t+12-$1\,12)"; echo "0.6*(1-exp(-4*$u))*exp(-0.6*$u)*(sin(2*PI*$2*t)+0.22*sin(4*PI*$2*t)+0.05*sin(6*PI*$2*t))"; }
   ffmpeg -y -f lavfi -i "aevalsrc=exprs='$(n 0 440)+$(n 3 554.25)+$(n 6 659.25)+$(n 9 554.25)':s=8000:d=12" -ac 1 -c:a pcm_s16le -bitexact app/src/main/res/raw/gentle_wake.wav
   ```

   Each tone fades over the end into the beginning and has whole waves in 12 s, so the loop has no gap and no click. Licence: nothing in it comes from anywhere else. It is the app's own, under the licence of the repo (MIT).

2. `domain/src/main/kotlin/com/ultimatealarm/domain/wake/PreAlarmPolicy.kt`: `const val MAX_VOLUME = 0.15f`, `const val RISE_MS = 20_000L`, `const val LENGTH_MS = 60_000L` and `fun volume(sinceStartMs: Long): Float`: 0 at the start, evenly up to 0.15 after 20 s,
   then 0.15. Never outside 0 to 0.15, for a negative time 0.

3. `app/src/main/kotlin/com/ultimatealarm/app/ring/AlarmPlayer.kt`
   - `playSoft`, as under "Provides". It has nothing to do with the chain: no stage, no watchdog, no second try. The player is opened on a thread of its own with a number, like the attempts of `play(stage)` (T12), with `attributes` (USAGE_ALARM), `isLooping`, volume 0.
     It counts as the current player, so `onPlayer` (T12) and `stop()` reach it, and every call to it runs on its thread, as T12 has it for all players.
     From its `start()` on, the volume is set every 250 ms from `PreAlarmPolicy.volume`, by `SystemClock.elapsedRealtime()`: with `onPlayer`, only if the last one is done, and read when the call runs. Not through `setVolume`: that has a floor of 5 %. Log `SOFT_START`, or `SOFT_FAIL`.
   - The vibration is `VibrationPattern.GENTLE`, repeated as T12 does. NONE: none.
   - The parameter `gentle` of `start` goes, and with it the two places that ask for it.
   - **Audio focus.** One `AudioFocusRequest` with `AUDIOFOCUS_GAIN_TRANSIENT`, `attributes`, `setWillPauseWhenDucked(true)` and a listener that only logs `FOCUS change=…`. `setWillPauseWhenDucked` looks wrong in an alarm that never pauses, but it has to be there: without it Android itself turns
     the alarm down when a navigation app speaks. With it Android leaves that to the app, and the app does nothing. Step 3 by hand checks it.
   - Asked in `start`, in `runCatching`, after the vibration and the first attempt have been set going, so that nothing waits for it. Once in a ring: another `start` (the alarm's own sound) doesn't ask again. Refused: `FOCUS refused`, nothing else. `stop` gives it back. `playSoft` never asks.
   - **Calls.** `private val calls = CallWatch(context) { onCall(it) }`, started in `start`, ended in `stop`. Not in `playSoft`.
   - `onCall(inCall)`, on the main thread, waits for nothing. `vibrateAgain()` at once. After the call an alarm with NONE gets its vibration cancelled. Then `chooseSpeaker()`.
   - `private fun chooseSpeaker()`: from Android 9 on, `onPlayer { it.setPreferredDevice(…) }`: the loudspeaker during a call, `null` after it. `AudioManager.getDevices` is asked inside that call too, on the player's thread: it goes to the same service of Android as the player and can hang like it. Whether a call is on is read when it runs
     (`inCall` is `@Volatile`), so two changes in a row end with the right one. What `setPreferredDevice` gives back arrives later, on the main thread, and only there the log line is written: `CALL on=true speaker=true`. Without a player, for the tone and below Android 9 there is no answer to wait for: `speaker=none`, at once.
   - A new player gets it too: `chooseSpeaker()` where it becomes the current one and its volume is set once more, if a call is on. If the player hangs, T12's look replaces it after 2 s, and the new one gets it.
   - The pattern that vibrates is STANDARD instead of NONE while `calls.inCall`, and otherwise the alarm's. `vibrateAgain()` and the app's own repeat (T12) both ask for it in one place.
   - The tone of last resort can't choose its loudspeaker. It stays as it is.

4. New: `app/src/main/kotlin/com/ultimatealarm/app/ring/CallWatch.kt`. `inCall` is `AudioManager.mode` being `MODE_IN_CALL` or `MODE_IN_COMMUNICATION` (an internet call). It looks at `start()` and then each second on the main thread, and calls `onChange` only on a change; if a call is under way at `start()`, at once. It never touches a player; AlarmPlayer does that, on the player's thread. No listener: that exists
   only since Android 12 and would need this way beside it. A mode that can't be read is no call. Also `internal fun loudspeaker(devices: List<AudioDeviceInfo>): AudioDeviceInfo?`: the first `TYPE_BUILTIN_SPEAKER`.

5. New: `app/src/main/kotlin/com/ultimatealarm/app/wake/GentleWakeNotification.kt`, as under "Provides".
   - `build` creates the type first: `IMPORTANCE_HIGH`, name `gentle_type`, description `gentle_type_why`, `setSound(null, null)`, no vibration, `VISIBILITY_PUBLIC`. High, because Android opens a full-screen intent only then.
   - `setCategory(CATEGORY_ALARM)`, `setOngoing(true)`, `setOnlyAlertOnce(true)`, `setForegroundServiceBehavior(FOREGROUND_SERVICE_IMMEDIATE)`, public. Title `gentle_title`; text `gentle_text`, without a name `gentle_text_no_name`, without `ringsAt` none. Tap: MainActivity. One action, `gentle_stop`; it and the `deleteIntent` are
     `PendingIntent.getService` to PreAlarmService with `ACTION_STOP`, immutable. Texts through `context.inEnglish()` (T09), the time with `Times.of(context, Clock.systemDefaultZone()).say(ringsAt)` (T07).
   - With `sunrise`: `setFullScreenIntent(sunrise, true)`, and **never** `setSilent(true)`, which suppresses it (the comment in `Notifications.sunrise` says why; take it along). Without: `setSilent(true)`, so no banner comes.

6. New: `app/src/main/res/values/strings_gentle_wake.xml`

   | Name | Text |
   |---|---|
   | `gentle_title` | Gentle wake-up |
   | `gentle_text`, `gentle_text_no_name` | %1$s rings at %2$s · The alarm rings at %1$s |
   | `gentle_stop` | Stop the soft sound |
   | `gentle_type`, `gentle_type_why` | Gentle wake · Shows the soft sound before an alarm, so you can stop it. |

7. `app/src/main/kotlin/com/ultimatealarm/app/wake/PreAlarmService.kt`, `open`, without `@AndroidEntryPoint`. The repository comes from an `@EntryPoint` in this file, in `protected open suspend fun read(alarmId: Long): Alarm?`, which is open only for the tests.
   - `onStartCommand`, for a gentle wake:
     1. The coroutine of the one before is cancelled, and with it its 60 s. Its player stays. A partial wake lock for 65 s.
     2. Does something ring: `end()`, log `PRE_ALARM_SKIPPED` as today.
     3. Name and time: the earliest MAIN of this alarm after now in `DirectBootStore(this).read()`. That is what is really set, and it can be read before the unlock.
     4. `read(alarmId)`, for the vibration and the sunrise: not before the first unlock, at most 2 s, and an error counts as null. Only then the foreground, with the finished notification. One that gets its full-screen intent later doesn't open it: Android looks at that only when a notification is new. 2 s are well within the 5 s that Android allows.
     5. Sunrise, as today: if the alarm has one and a time is known, the PendingIntent for SunriseActivity with `EXTRA_MINUTES` goes into the notification, and the direct `startActivity` stays. No second notification.
     6. Does something ring by now: `end()`. No player yet: `AlarmPlayer(this).playSoft(alarm?.vibration ?: GENTLE)`. `PRE_ALARM_START`, 60 s, `end()`.
   - `ACTION_STOP`: `end()`. It doesn't touch the alarm, its clock, or an open sunrise.
   - `end()`: a start that isn't in the foreground yet goes there first, with `build(this, "", null, null)`: Android kills an app whose service stops before that. Then the sound, the notification, and `stopSelf` with the number of the last start, so that a gentle wake that is just arriving isn't lost.
   - From `onCreate` on a coroutine listens to `RingingSession.state` and to `stops`, a `MutableSharedFlow<Unit>` in the companion: a ring, or `stop(context)`: `end()`. `stop` no longer calls `stopService`, for the reason in `end()`. AlarmReceiver goes on calling it.
   - `onDestroy`: `player?.stop(cancelVibration = PreAlarmPolicy.mayCancelVibration(RingingSession.isRinging))` as today, the wake lock.

What happens in between:

| What | What follows |
|---|---|
| "Stop the soft sound" twice, or after the 60 s | the second one starts nothing and stops nothing |
| The ring comes, by its clock or early (T28) | the soft sound ends, and the ring's vibration isn't cancelled |
| The app is killed | no soft sound any more. It isn't made up for; the alarm stands |
| A ring that is killed and comes back | it asks for the focus again and looks for a call again |
| The ringing screen plays by itself, because the service couldn't start | the same player, so the same focus and calls |
| The phone is turned, another app opens, large text | nothing: all of this is in services, and Android draws the notification |
| A call begins or ends during a ring | within a second the loudspeaker and the vibration follow |

Provides:

```kotlin
// com.ultimatealarm.app.wake
object GentleWakeNotification { const val CHANNEL = "gentle_wake";  const val ID = 1010
    fun build(context: Context, label: String, ringsAt: Instant?, sunrise: PendingIntent?): Notification }     // sunrise: its full-screen intent; null: none, and no banner
PreAlarmService.start(context: Context, alarmId: Long);  PreAlarmService.stop(context: Context)                 // as today
// com.ultimatealarm.app.ring
class AlarmPlayer { fun start(soundUri: String?, vibration: VibrationPattern)
    fun playSoft(vibration: VibrationPattern = VibrationPattern.GENTLE) }                                       // ended with stop(), like everything
class CallWatch(context: Context, private val onChange: (inCall: Boolean) -> Unit) { val inCall: Boolean;  fun start();  fun stop() }
```

- For T55: `PreAlarmService` has one place that makes the PendingIntent and one that starts the activity; both take another intent there. `GentleWakeNotification.kt` needs no change.
- For T56: `Notifications.sunrise`, `CHANNEL_SUNRISE` and `ID_SUNRISE` have no caller any more, and the gentle wake no longer uses "reminders". `theSunriseNotificationCanOpenTheSunriseScreenFromTheBackground` already asks `GentleWakeNotification`.
- For T52 and T56: whoever stops the player has given back the focus and ended the look for calls.

Leave alone: `app/src/main/kotlin/com/ultimatealarm/app/ring/RingingService.kt` (nothing to do there), `Notifications.kt` and `strings.xml` (T56 clears up), `app/src/main/kotlin/com/ultimatealarm/app/wake/SunriseActivity.kt` (T43 in this wave, T55), when the gentle wake comes (T20), the chain and the volume of the alarm (T12), and
`app/src/androidTest/kotlin/com/ultimatealarm/app/SoundFallbackTest.kt` (T01), which stays as it is.

Tests first:

- `domain/src/test/kotlin/com/ultimatealarm/domain/wake/PreAlarmPolicyTest.kt`: `theSoftSoundRisesFromSilence`: 0 at 0 s, 0.075 at 10 s, 0.15 at 20 and 60 s, 0 at −5 s; two values 250 ms apart differ by less than 0.002. (R-401)
- New: `app/src/test/kotlin/com/ultimatealarm/app/wake/PreAlarmServiceTest.kt`, `@Config(sdk = [26, 35], application = Application::class)`. A subclass in the test overrides `read`; `Robolectric.buildService`. The MAIN events are written with `DirectBootStore`. Players are collected with `ShadowMediaPlayer.setCreateListener`, and waited for as in
  `AlarmPlayerTest` (T12).
  - `twoGentleWakesLeaveNoPlayerBehind` (E-22): alarm 1, 10 s later alarm 2: one player, the notification names alarm 2. At 65 s it still plays, at 70 s nothing plays and the service has stopped. Today two players, the first plays on for ever, and the service ends at 60 s.
  - `itStartsInSilence` (E-74, R-401): at its `start()` the volume is 0, after 20 s 0.15, and the source is `gentle_wake`. Today 1, and `fallback_alarm`.
  - `stoppingLeavesTheAlarmSet`: MAIN is set with `AndroidAlarmScheduler`. The intent of the button: no player, no notification, no vibration, service stopped; MAIN stands in the list and in `ShadowAlarmManager`. Sent twice: the same.
  - `aRingEndsIt`: `RingingSession` begins a ring: it ends, and `ShadowVibrator` still vibrates. `stop(context)` while `read` hangs: the service was in the foreground before it stopped. `aRingThatIsThereKeepsItAway`: no player at all.
  - `oneNotification` (U-121): with a sunrise one notification, id 1010, with a full-screen intent, no group. Without: none, and silent. "Gentle wake-up", "Work rings at 06:30", "6:30 AM" with 12 hours, "The alarm rings at 06:30" without a name. Before the first unlock (`ShadowUserManager.setUserUnlocked(false)`) the same with name, and `read` wasn't asked.
    Today two lines "Gentle wake-up".
  - `noneStaysStill`: NONE: no vibration. A `read` that throws or hangs: after 2 s it plays, with GENTLE.
- `app/src/test/kotlin/com/ultimatealarm/app/ring/AlarmPlayerTest.kt` (T12), new tests:
  - `itAsksForTheFocusOnce` (R-159, E-48): after `start`, `ShadowAudioManager.lastAudioFocusRequest` has GAIN_TRANSIENT, USAGE_ALARM, `willPauseWhenDucked()`. A second `start`: the same request. `stop`: given back. `playSoft`: none. Today none at all.
  - `aLostFocusChangesNothing`: the listener gets LOSS, LOSS_TRANSIENT and CAN_DUCK; refused with `setNextFocusRequestResponse`: it plays, with the same volume, and doesn't ask again.
  - `aCallMakesNoneVibrate` (R-160, E-30): `start(null, NONE)`; `AudioManager.mode` = IN_COMMUNICATION: after 1 s it vibrates with STANDARD, and still after 20 s; NORMAL: within 1 s it is still, and the focus is asked for. With mode RINGTONE: nothing.
  - `aCallTakesTheLoudspeaker` (R-160, E-30): `ShadowAudioManager.setOutputDevices` with an earpiece and a loudspeaker, and a shadow class of its own whose `setPreferredDevice` notes the device and the thread and says true. IN_COMMUNICATION: the loudspeaker, not on the main thread, and then `CALL on=true speaker=true` in `ShadowLog`.
    A second `start` during the call: the new player gets it too. NORMAL: null. Today nobody asks for a device. `playSoft` during a call: none.
  - `aCallWaitsForNoPlayer`: the same shadow class, whose `setPreferredDevice` waits for a latch. It vibrates at once, a task posted to the main thread runs, and there is no `CALL` line until the latch opens.
  - `theSoftSoundFile`: `src/main/res/raw/gentle_wake.wav` from its `data` chunk: mono, 16 bit, 96,000 samples, none above 20,000, and the step from the last to the first isn't larger than the largest inside.
- New: `app/src/test/kotlin/com/ultimatealarm/app/ring/CallWatchTest.kt`: `eachMode`: for 0 to 6 what counts; `onlyChangesAreTold`; `aCallThatIsThereIsToldAtOnce`; `afterStopNothing`; `theLoudspeaker`: from earpiece, Bluetooth and loudspeaker (`AudioDeviceInfoBuilder`) the last, without one null.
- `app/src/androidTest/kotlin/com/ultimatealarm/app/RingFallbackTest.kt`, on all four versions:
  - `theSunriseNotificationCanOpenTheSunriseScreenFromTheBackground` asks the same of `GentleWakeNotification.build(context, "Work", Instant.now(), sunrise)`. A guard.
  - `anotherAppTakesTheSoundAndTheAlarmGoesOn` (R-159): during a TEST ring the test itself asks for `AUDIOFOCUS_GAIN`: 3 s later `alarmIsPlaying()`. Guard: today nobody asks, so nobody loses.
  - `theSoftSoundCanBePlayed`: `AlarmPlayer(context).playSoft()` on the main thread: `alarmIsPlaying()` within 5 s, and not any more after `stop()`. It holds that Android's player takes the file.

Check by hand. `PKG=com.ultimatealarm.app.debug`.

1. **Gentle wake.** In the editor an alarm 7 minutes from now, "Work", gentle wake 5 min, without and with sunrise; also with the phone locked, and after a restart before the PIN. One notification, name and time right. "Stop the soft sound" on the lock screen: quiet, and `adb shell dumpsys alarm | grep $PKG` still has the alarm. It rings on time. (R-401)
2. Two alarms with the same gentle wake a minute apart: one sound, `adb shell dumpsys audio | grep USAGE_ALARM` shows one player, and none 60 s after the second.
3. **Music.** Play a page or file with sound for some minutes in another app, such as Chrome. An alarm in 1 min: `adb shell dumpsys media_session` shows it paused, and playing again after the alarm. During the ring start the music again: both are heard, the alarm as loud as before. Then, on a page in Chrome, a sound of less than 5 s: such a one normally asks others to be quieter
   (`GAIN_TRANSIENT_MAY_DUCK` in the focus stack of `adb shell dumpsys audio`). In the same output no player of the app stands under "ducked players". (R-159)
4. **A call.** An alarm with vibration "None" in 2 min. `adb emu gsm call 5551234`, `adb shell input keyevent KEYCODE_CALL`. When it rings: the log has `CALL on=true speaker=true` (on API 26 `speaker=none`; a line with `none` may come first, before a player is there); write down the device of the USAGE_ALARM player from `dumpsys audio`, its volume from `adb shell dumpsys media.audio_flinger`, and the vibration from
   `dumpsys vibrator_manager`. `adb emu gsm cancel 5551234`: `CALL on=false`, no vibration. The same with the call coming during the ring. On API 26 (no choice of loudspeaker before Android 9), 31, 34 and 37. (R-160)
5. Measure 4 once without `setPreferredDevice` as well, so that it is known whether it makes a difference.

What an emulator can't show: the earpiece of a real phone, and how loud the alarm is there. Android probably keeps every sound near the volume of the call, and an app can't lift that. It is on the plan's list for the borrowed phone: call it from another phone, leave the call open, an alarm in 2 min with vibration "None".

Documents: this brief. For T58, in the pull request: what steps 4 and 5 showed, for ADR-068, and what is left for the borrowed phone. For `CHANGELOG.md`: "Gentle wake has its own soft sound that can be stopped with one tap.", "Music pauses while an alarm rings." and "During a call the alarm comes from the loudspeaker and vibrates."

Before merging: the owner has listened to the new sound of the gentle wake and said yes. No Android phone is needed: the file is `app/src/main/res/raw/gentle_wake.wav` in the pull request's branch and plays on any computer, on a Mac with `afplay app/src/main/res/raw/gentle_wake.wav`. The whole minute as it will be, rising from silence, is the file `gentle-wake-minute.wav`, attached to the pull request.

The builder makes that second file and doesn't commit it: `ffmpeg -stream_loop 4 -i app/src/main/res/raw/gentle_wake.wav -af "afade=t=in:d=20:curve=tri" -t 60 gentle-wake-minute.wav`. If the owner says no, only the file changes: other tones in the command of step 1.

Done when:

- All tests are green, and `twoGentleWakesLeaveNoPlayerBehind`, `itStartsInSilence`, `oneNotification`, `itAsksForTheFocusOnce`, `aCallMakesNoneVibrate` and `aCallTakesTheLoudspeaker` were seen to fail first.
- `grep -n "setPreferredDevice\|getDevices" app/src/main/kotlin/com/ultimatealarm/app/ring/AlarmPlayer.kt` finds them only in the call that goes through `onPlayer`.
- `grep -rn "gentle = \|gentle:" app/src/main/kotlin/com/ultimatealarm/app/ring` finds nothing, and `grep -n "pause()\|setVolume" app/src/main/kotlin/com/ultimatealarm/app/ring/AlarmPlayer.kt` nothing inside the listener of the focus.
- The tests of the chain, `AlarmOutputChainTest` and `SoundFallbackTest`, are unchanged.
- The pull request has the results of steps 3 to 5 for each version.

Found on the way:
