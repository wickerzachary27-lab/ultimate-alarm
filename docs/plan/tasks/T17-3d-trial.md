# T17 Trial: the 3D digits on a real phone

Status: open · Wave: 3 · Depends on: T02, T04, T05, T09, T15, T16 · Size: large

Goal: Everything is ready to find out on a borrowed phone whether the digits can be drawn in 3D while an alarm rings,
without harm. Nobody who uses the app sees 3D: it can only be switched on over a cable.

Answers: partly A-01 (the scene, its marker and its fallback exist and are tried; when it runs for everybody is T57) and
Q-19 (whether moving digits cost too much is measured here; that 3D digits rest on every screen is T57). No requirement in
`docs/SPEC.md` belongs to this task. Decision: ADR-051 in `docs/DECISIONS.md`; ADR-035 and ADR-037 come before it.

**How this task ends.** The pull request is merged without numbers from a phone, because 3D stays behind the cable switch.
T17 counts as built once its pull request is merged; its status stays `open` until the trial. Then the numbers and the answer
go into `docs/TRIAL-3D.md`. Only T57 and T58 wait for that.

Design:

- `docs/design/spec.md`, "3D" and, under "Motion", "The digits rest"; `docs/plan/plan.md`, "3D: the trial and what follows".
- `docs/design/assets/code/scene.js`: `SHADER`, `atlas` and `open`. It is the newest complete scene, and it is what is built.
- Pictures to compare with: `docs/design/look/pictures/daybreak.png` (3D) and `docs/design/look/pictures/without-3d.png`.

Decided here:

- **The digits move the same way, flat and in 3D.** Digits that rest cost next to nothing in either version, so two rings could
  not be compared. While the switch is on they hop every 4 s and are drawn for one full second each time. That is about five
  times as much as in a real ring, and it is measured first.
- **The movement of a real ring is a hop every 20 s,** for the second measurement. It stands for a step that is done: a step
  rests within a second as well, and the whole picture is drawn anew however many digits move, so a hop costs the same. 20 s
  is faster than most people solve a sum, so it is still on the strict side.
- **Beside a camera picture the digits never move** (T15, `moves = false`). There the same picture is drawn again and again for
  that one second. It costs the graphics chip the same, and nothing on the screen moves.
- **A frame counts twice.** `digits` is the time for one 3D picture, from the first drawing command until the graphics chip has
  finished it. `window` is what Android reports for the whole window (`FrameMetrics`), with the keys and the text. `gfxinfo`
  doesn't see what OpenGL draws. Both have to meet the limit. If they don't, and the window of the *flat* ring misses it as
  well, the phone is slow without 3D and its numbers say nothing about 3D. Then the trial has no answer: `Answer:` stays `open`,
  and the owner decides with both numbers.
- **The app measures battery and warmth itself,** because the cable has to be out: it would charge and warm the phone.
- **In the trial the scene waits longer than T57 will.** The first picture may take 5 s and a later one 5 s, so that a slow
  phone gives numbers instead of nothing. The real wait of one second comes with T57, and the line in the file says how long it took.
- **The marker stays until the next update of the app,** not only for the next ring: a driver that crashed once may crash
  again. An empty battery or a forced stop with 3D open can't be told from a crash, so those phones stay flat too. Flat harms
  nobody.
- **Some phones let every log tag through.** There `Log.isLoggable` would say yes to the switch although nobody set it. So a
  second tag that nobody sets is asked too, and if that one is on, the trial is off.
- The scene has no sway of the camera (`uSway` is 0), because the digits have to rest.
- One more test file than in the plan: `DigitAtlasTest.kt`. What the shader reads can be checked without a phone.
- Nothing here is seen or heard by anybody who didn't set the switch.

Change:

1. New folder `app/src/main/kotlin/com/ultimatealarm/app/ui/look/scene/`, package `com.ultimatealarm.app.ui.look.scene`.
   No library and no change in Gradle. `baseline-prof.txt` covers the folder already (T04).

   **`DigitAtlas.kt`**: `internal object DigitAtlas { const val WIDTH = 640; const val HEIGHT = 104; val distances: FloatArray }`.
   As `atlas()` in `scene.js`: ten digits side by side, 64 × 104 texels each, over x from −48 to 48 and y from −78 to 78, row 0 at
   y = −78. Each value is how far the texel's centre is from the nearest line of `DigitShapes.lines(digit)` (T05). Made once per
   process (`by lazy`), on the scene's thread.

   **`DigitRenderer.kt`**: everything that calls `EGL14` and `GLES30`, and nothing else does.
   ```kotlin
   internal class ScenePicture(val poses: List<DigitPose>, val field: DigitField, val ground: Color, val colors: DigitColors)
   internal class DigitRenderer {
       fun open(surface: Surface)                                       // throws SceneError(text) if any step fails
       fun draw(picture: ScenePicture, width: Int, height: Int): Float  // milliseconds until the graphics chip was done
       fun close()                                                      // never throws
   }
   ```
   - Context: OpenGL ES 3, RGBA 8888, no depth, no stencil (`EGL_OPENGL_ES3_BIT_KHR`, 0x40). One triangle covers the picture, as in
     `open`. The atlas is `GL_R16F` / `GL_RED` / `GL_FLOAT`, `LINEAR`, `CLAMP_TO_EDGE`. Clear to 0, blending off: the shader gives
     premultiplied colours, and the ground stays the screen's own.
   - The shader is `SHADER` from `scene.js`, word for word, with `${ORDER.length}` written as `10`. The uniforms are set as in
     `open`: `uP[i]` = x, y, z and the digit (0 to 9, or 0 if the pose has none), `uR` the nine numbers made from `rz`, `ry`, `rx`
     in the order of `rows`, `uQ` = `stretch`, `uDot` = bodies 5 and 6, `uFloor` and `uUnits` from the field, `uSway` = 0, 0. Colours
     are the plain sRGB values of `ground`, `shade`, `dig`, `deep`, `rim`; `uKey` = `key`.
   - `draw`: note the time, draw, `glFenceSync`, `glClientWaitSync` with the flush bit, note the time, then `glGetError`, then
     `eglSwapBuffers`. The wait comes before the swap; after it, waiting for a free buffer would count as drawing. Any error, a
     failed swap or a wait over 5 s throws `SceneError`.
   - `close` deletes its objects, lets go of context and surface and calls `eglReleaseThread`. It never calls `eglTerminate`:
     Android draws the rest of the app through the same display.

   **`SceneGuard.kt`**
   ```kotlin
   enum class SceneEnd { CRASHED_BEFORE, NO_MARKER, NO_GL, ERROR, SLOW_START, SLOW_FRAMES }
   class SceneGuard internal constructor(private val dir: File, private val updatedAt: Long) {
       fun whyNot(): SceneEnd?          // null: 3D may start
       fun started(): Boolean           // false: the marker couldn't be written, so nothing may be drawn
       fun closed()
       fun giveUp(why: SceneEnd)        // off until the process ends
       companion object { fun of(context: Context): SceneGuard }      // one for the whole process
   }
   ```
   - The marker is an empty file `scene-open-<lastUpdateTime>` in `filesDir` of device-protected storage, so it can be read before
     the first unlock. `lastUpdateTime` comes from `PackageInfo`; the version code won't do, because builds made on one computer
     all have code 1. The file is in no backup, because the backup rules name only what they take.
   - The folder is read once per process, at the first call of `whyNot` or `started`, so the app never takes its own open marker for a
     crash. A marker with this `updatedAt` means `CRASHED_BEFORE`, for as long as the process lives. Markers with another number are
     deleted. If the folder can't be listed: `NO_MARKER`. After `giveUp` it answers that reason.
   - `started` writes the file and calls `fd.sync()`. `closed` deletes it. Both count: when the phone is turned, the old scene may
     still be closing while the new one opens, and the file goes only with the last one.
   - `whyNot`, `started` and `closed` are `@Synchronized` and called on a scene's thread only, because they touch the disk. `giveUp` only
     sets a `@Volatile` field and takes no lock, because the main thread calls it too. None of the four ever throws.
   - It is a file of its own. `ring-marks.json` (T02) belongs to the rescue, and neither reads the other.

   **`DigitScene.kt`**
   ```kotlin
   @Composable internal fun DigitScene(
       state: DigitsState, least: Int, colors: DigitColors, beat: () -> Int,
       onShown: () -> Unit, onEnd: (SceneEnd) -> Unit, modifier: Modifier = Modifier)
   ```
   - A `TextureView` in an `AndroidView`: `isOpaque = false`, not clickable, not important for accessibility. Its buffer is as
     large as the view, at most 2 pixels per unit (`field.units`); set it again whenever the size changes.
   - Before there is a view it asks for OpenGL ES 3.0 (`ActivityManager.deviceConfigurationInfo.reqGlEsVersion >= 0x30000`, read
     once per process). Less: `SCENE_OFF why=NO_GL`, `onEnd(NO_GL)`.
   - The field is `DigitField.of(width, height, least.toFloat())` (T05), the ground `Look.colors.ground`.
   - `snapshotFlow` over `state.poses`, field, colours and `beat()` hands each new picture to the scene's thread. Only the newest
     waits, there is no queue. Nothing new means nothing is drawn.
   - The thread is a plain `Thread` at normal priority: the sound matters more than a picture. In this order: `whyNot()`; `started()`;
     log `SCENE_OPEN`; `open`; first picture; then one picture after the other until it is told to stop; `close`; release the
     `SurfaceTexture`; `closed()`; log `SCENE_CLOSED`. If `whyNot()` gives a reason, or `started()` is false (`NO_MARKER`): log
     `SCENE_OFF why=<reason>`, `onEnd(<reason>)`, and no OpenGL call at all.
   - `SCENE_CLOSED` is logged each time `closed()` has run, also after an error, and when a slow thread comes back at last. So in the
     log a `SCENE_OPEN` without its `SCENE_CLOSED` is a marker that is still there.
   - `onShown` comes on the main thread, once, from the first `onSurfaceTextureUpdated` after a picture without an error. Log
     `SCENE_SHOWN ms=<since SCENE_OPEN>`.
   - Whatever the thread throws is caught there, `OutOfMemoryError` too: `close`, `giveUp(ERROR)`, `closed()`, log `SCENE_CLOSED` and
     `SCENE_OFF why=ERROR <text of the error>`, `onEnd(ERROR)`. So CrashGuard (T02) never hears of it. Nobody sets a default
     handler for uncaught errors here.
   - The main thread watches the clock, because a driver that hangs can't say so: no first picture 5 s after `SCENE_OPEN` is
     `SLOW_START`, a later picture that isn't done after 5 s is `SLOW_FRAMES`. Both do the same as an error, but nobody waits for
     the thread. If it never comes back, the marker stays, and the phone stays flat after the process ends. That is meant.
   - It leaves the tree on `ON_PAUSE` (screen off, another app in front) and may start again on `ON_RESUME`. Android may end an app
     in the background without a word, and an open marker would look like a crash. `onSurfaceTextureDestroyed` returns false; the
     main thread never waits for the scene's thread.
   - `onEnd` comes at most once and never for a plain close.

   **`SceneTrial.kt`**: the switch, the movement and the measuring. T57 deletes this file.
   ```kotlin
   enum class SceneTrial { OFF, FLAT, SCENE; companion object { fun current(): SceneTrial; fun everySeconds(): Int } }
   ```
   - `current()`: `Log.isLoggable("UaScene", Log.VERBOSE)` → `SCENE`; `Log.DEBUG` → `FLAT`; otherwise `OFF`. `OFF` too if
     `Log.isLoggable("UaSceneOther", Log.DEBUG)`. `everySeconds()`: 20 if `UaSceneStep` is loggable at `VERBOSE`, otherwise 4.
   - `@Composable internal fun SceneBeat(state: DigitsState, seconds: Int, onFrame: () -> Unit)`: every `seconds` it calls
     `state.rep()` and then `onFrame` with each `withFrameNanos` for 1000 ms.
   - `@Composable internal fun SceneMeter(…)` measures from the moment the digits are `lively` for 600 s, or until the ring or the
     scene ends, and then writes one line. It takes: each value of `draw`; `TOTAL_DURATION` of each window frame
     (`window.addOnFrameMetricsAvailableListener` on a thread of its own, values copied at once); for each finger that goes up the time
     from its `eventTime` to the end of the first frame whose `INTENDED_VSYNC_TIMESTAMP` lies after `dispatchTouchEvent` has returned
     (`window.callback` is wrapped and put back at the end); battery and warmth at start and end. Level and charge come from
     `BatteryManager` (`BATTERY_PROPERTY_CAPACITY`, `BATTERY_PROPERTY_CHARGE_COUNTER`), temperature and cable from the sticky
     `ACTION_BATTERY_CHANGED`.
   - Measuring never disturbs the ring: whatever of it fails is caught and stands as `-` in the line.
   - Plain functions, so that they can be tested: `percentile(values, share)` (nearest rank; null if empty),
     `pointsUsed(startLevel, endLevel, startCharge, endCharge)`, and `line()` of `SceneRun`, a data class that holds what the line says.
   - Points: `(startCharge − endCharge) ÷ (startCharge ÷ startLevel)`, marked `counter`. If a charge is 0 or less, or the phone has
     no counter (`Long.MIN_VALUE`), the difference of the levels, marked `level`.
   - The line is added to `trial-3d.txt` in `context.getExternalFilesDir(null)`, which is
     `/sdcard/Android/data/<app id>/files/`, and goes into the log as `SCENE_TRIAL <line>` in case that folder can't be read. Before the
     first unlock there is no such folder (`null`), then the line goes only into the log.
     Nothing of it is written while the switch is off. Form (`-` where there is no value):
     ```text
     2027-02-03 19:14 | 3D | 411x180 dp | every 4 s | 600 s | 60 Hz | pictures 9012 | digits 5.8 / 9.6 ms | window 6.1 / 11.9 ms | key 71 ms of 24 | battery 2.1 points (counter) | 31.2 to 33.4 C | first 212 ms | cable no | ended no
     ```
     `digits` and `window`: median / 95 %. `key`: the slowest, and how many. `ended`: the `SceneEnd`, or `no`.

2. `app/src/main/kotlin/com/ultimatealarm/app/ui/look/digits/Digits.kt` (T15): `lively: Boolean = false` as the last parameter.
   - Not `lively`, or `SceneTrial.current()` is `OFF`: exactly the tree of T15, no box more. `current()` is read once, in
     `remember`, when the digits appear.
   - `FLAT`: the flat drawing, `SceneBeat`, `SceneMeter`. The flat drawing reads the beat while it draws, so it is drawn as often.
   - `SCENE`: the same, and `DigitScene` in the same place above it. The flat digits are drawn until `onShown`, then left out in
     the same frame, without a fade. They come back with `onEnd`, and before the scene leaves the tree on `ON_PAUSE`.
   - With `LocalMotion` false (T04) there is no scene, and the state doesn't move by itself (T15).

3. `app/src/main/kotlin/com/ultimatealarm/app/ui/ringing/RingingRoot.kt` (T16): `@Composable private fun TrialPlace(run: ChallengeRun,
   clock: Clock, content: @Composable () -> Unit)` around its one call of `RingingScreen`. T25 deletes the function and the call.
   - Switch `OFF`: only `content()`.
   - On: a column with the digits at the top, below the status bar, on the ground of `LookTheme(LookSet.DAYBREAK, LookGround.RINGING)`, and
     `content()` in the rest. Size: full width × 180 dp, or 172 × 84 dp in the middle when the first step is COLOR_HUNT, OCR or
     QR_BARCODE. Test tag `trial_digits`.
   - `Digits(rememberDigits(digits, CrowdPose.RINGING, moves = !camera), …, lively = ready)`, with `digits` from
     `Times.of(context, clock).at(clock.instant()).digits` (T07), read again each second. `ready` turns true 2 s after the place appears:
     by then the alarm sounds, because the service plays before it opens the screen, and the challenge is there.

4. New `scripts/e2e/scene-crash.sh`. Line 2 `# API: 34 37`, line 3 `# MINUTES: 20`. It sources `scripts/e2e-lib.sh` (T02, T09) and
   runs on debug and r8Test. It knows the scene by its log events alone. `trap` puts everything back: both tags to `INFO`, the animator
   scale as found, no ring open.
   - First `settings put global animator_duration_scale 1`. CI turns animations off, and then there would be no scene.
   - Then the app is installed again, as in step 4, so that no marker from an earlier run is left.
   - Before each ring that needs a scene: `sleep_phone`, and then, if `pids` names a process, `kill_app` (T09 lets it fail when the app
     isn't running). The emulator on GitHub draws with the processor, and a slow start is remembered until the process ends. Never
     while a scene is open, or its marker would be left: wait up to 60 s for the `SCENE_CLOSED` of the last `SCENE_OPEN`. Only the newest
     `SCENE_OPEN` counts, and not if a crash or an installation came after it: that one never gets its `SCENE_CLOSED`.
   - **A ring without a crash,** as in T01: `sleep_phone`, count, `ctl test --ei seconds 15`, `wait_for "RING_START"`, `wait_for_sound`,
     `wait_for_ringing_screen`.
   - **A ring with a crash** goes another way, because the crash comes about two seconds after the start, and `wait_for` looks only
     every 5 s: by then the normal screen is gone. `sleep_phone`; `crash_when_open java|native` in the background; `ctl test --ei seconds
     15`; `wait` for that background command; `sounds=$(count "$PLAYING")` at once; `wait_for_sound "$sounds" 10` (`native`: 25);
     `wait_for_plain_screen`. No `wait_for "RING_START"` and no `wait_for_ringing_screen`.
   - `crash_when_open`, a function of this script, is *one* command line on the phone: `timeout 90 logcat -T 1 -m 1 -e SCENE_OPEN
     UltimateAlarm:I '*:S' > /dev/null &&` and then the command that `crash_app` of T02 sends. Waiting on the computer would take longer
     than some scenes live.
   - A ring with a crash proved nothing if the 90 s ran out, or if `SCENE_CLOSED` came before the crash. Then `stop_ring` and try
     again, three times at most, then fail.
   1. Switch off: a ring of 8 s, no line with `SCENE_`. The same ring is then run with the switch on and has to give `SCENE_OPEN`; that
      proves the first half can fail. `SCENE_OFF why=ERROR`, `NO_GL` or `NO_MARKER` fails the script. It prints whether `SCENE_SHOWN` or
      `SCENE_OFF why=SLOW_START` came; both are right here. `stop_ring`, then `SCENE_CLOSED` within 60 s.
   2. `java`: a ring with a crash. Then `crash_app java` once more in the same ring, count again right after it: sound within 10 s,
      plain screen. `stop_ring`.
   3. The next ring has the normal screen, sound, one more `SCENE_OFF why=CRASHED_BEFORE` and no new `SCENE_OPEN`. `stop_ring`.
   4. The app is installed again: `adb shell pm path "$PKG"`, `adb pull`, `adb install -r -g`. The next ring has `SCENE_OPEN` again.
      `stop_ring`, then `SCENE_CLOSED` within 60 s.
   5. Steps 2 and 3 with `native`, sound within 25 s. This is what a crash in a graphics driver looks like from outside.

5. New `docs/TRIAL-3D.md` with the text below. It is written for somebody who has never used `adb`. Change only what turns out
   to be different when you walk through it on the emulator.

The text of `docs/TRIAL-3D.md`:

````markdown
# 3D on a real phone: the trial

Answer: open

Phone: · Android: · Screen (Hz): · Day: · App built from commit:

The digits of the ringing screen can be drawn in 3D. Before anybody gets to see that, it has to be measured on an ordinary
phone. This page says how, and which numbers mean yes. They were fixed before anyone measured.

## What you need

- **A phone to borrow for about three hours.** An ordinary Android phone, bought in the last three or four years, charged to
  60 to 90 %, without Ultimate Alarm on it. Its owner should know that it will ring loudly several times, that you turn on a
  developer setting and turn it off again, and that you look at nothing on it.
- A USB cable that carries data, this Mac, a second clock or phone as a timer, and a room where noise disturbs nobody.
- The trial app. Ask a Claude Code session in this project the day before: "Build the trial app for docs/TRIAL-3D.md." It puts
  `app-release.apk` and `commit.txt` into a folder `trial-3d` on your desktop.

How long it takes: getting ready 20 minutes, four rings with a first look at the numbers and the breaks between them 100, crashes 15,
putting the phone back 10. That is almost two and a half hours. A second measurement, if it is needed, takes about 55 minutes for
each pair of rings.

For the session that builds the app: not every commit will do. Once T25 is merged and until T39 is, Color Hunt has large digits that
hop, and the trial would measure the wrong thing. Then the app is built from the last commit on `main` before T25, otherwise from the
newest one. This prints the right one:

```
git fetch origin
t25=$(git log -1 --first-parent --diff-filter=A --format=%H origin/main -- app/src/main/kotlin/com/ultimatealarm/app/ui/ringing/RingingFrame.kt)
if [ -n "$t25" ] && ! git grep -q "FrameLayout.CAMERA" origin/main -- app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ColorHuntTask.kt
then git rev-parse "$t25^1"; else git rev-parse origin/main; fi
```

Check that commit out in a worktree of its own (`git worktree add --detach <folder> <commit>`), run
`./gradlew :app:assembleRelease -PsignForTesting=true` there, copy `app/build/outputs/apk/release/app-release.apk` into the folder on the
desktop, and write the full commit into `commit.txt` beside it. Then remove that worktree again.

## Get the Mac ready

Open the app Terminal. Copy each grey line into it and press Return.

1. ```
   export PATH="$HOME/Library/Android/sdk/platform-tools:$PATH"
   adb version
   ```
   You see `Android Debug Bridge version` and a number. If it says `command not found`, download "SDK Platform-Tools for Mac" from
   developer.android.com/tools/releases/platform-tools, unpack it on your desktop, and use
   `export PATH="$HOME/Desktop/platform-tools:$PATH"`. Each new Terminal window needs the `export` line again.

## Get the phone ready

Write down how each setting was before you change it. You need that list at the end.

2. Settings, About phone: tap "Build number" seven times. On Samsung it is under "Software information". The phone says that you are
   a developer. Some phones ask for their PIN; the owner types it.
3. Settings, search for "USB debugging", turn it on.
4. Plug the cable in. The phone asks "Allow USB debugging?". Tap Allow, without "Always allow". Then, on the Mac:
   ```
   adb devices
   ```
   Below `List of devices attached` you see one line with letters and numbers and the word `device`. `unauthorized`: look at the phone,
   the question is still there. Nothing: try another cable. If another line begins with `emulator-`, type `export ANDROID_SERIAL=` and
   directly behind it, without a space, the letters and numbers from the phone's line, and press Return. Each new Terminal window
   needs this line again too.
5. In the phone's settings: battery saver off, "Remove animations" off, automatic brightness off and brightness at the middle,
   Do Not Disturb off, alarm volume two steps above the lowest. If there is a setting for smooth motion or a high refresh rate,
   choose 60 Hz or "Standard".
6. Install the app:
   ```
   adb install -g ~/Desktop/trial-3d/app-release.apk
   ```
   After up to a minute you see `Success`. If the phone asks whether to install it, say yes. If you see anything else, copy it and
   ask the session.
7. Note which phone it is:
   ```
   adb shell getprop ro.product.model > ~/Desktop/trial-3d/phone.txt
   adb shell getprop ro.build.version.release >> ~/Desktop/trial-3d/phone.txt
   ```
   You see nothing. That's right.
8. Open Ultimate Alarm on the phone and allow what it asks for, until it no longer asks.

## One ring

Do this four times, with the switch line and the challenge from the table.

| Ring | Switch line | Challenge |
|---|---|---|
| 1 | `adb shell setprop log.tag.UaScene VERBOSE` | Math |
| 2 | `adb shell setprop log.tag.UaScene DEBUG` | Math |
| 3 | `adb shell setprop log.tag.UaScene DEBUG` | Color Hunt |
| 4 | `adb shell setprop log.tag.UaScene VERBOSE` | Color Hunt |

- **a.** Cable in. The phone may ask "Allow USB debugging?" again, here and each time later: tap Allow. Type the switch
  line. You see nothing. Check it with `adb shell getprop log.tag.UaScene`: the word appears.
- **b.** Take the cable out. It stays out until the ring is over.
- **c.** In the app make a new alarm, three minutes from now, with the challenge from the table, and save it. All other alarms
  are off. Turn the screen off and lay the phone on a table. For Color Hunt lean it against a cup, so that the camera on its back
  sees the room and not the colour it asks for.
- **d.** It rings. Start the timer: 11 minutes. In rings 1 and 4 the digits are round and shaded, in 2 and 3 flat. With Math they are
  large and hop every four seconds; with Color Hunt they are small and stand still. If ring 1 is flat, or the digits hop with Color
  Hunt, something is wrong: stop, and tell the session.
- **e.** Math only, in the first minute: press a number, then the delete key, twelve times each, about once a second. Don't send an
  answer. Then leave the phone alone. Don't touch it with Color Hunt at all.
- **f.** After 11 minutes solve the challenge, or hold the emergency stop for 3 seconds and answer the sum.
- **g.** After ring 1 only, and it takes five minutes: cable in, do steps 9 and 10 below with the one line that is there, cable out. If
  something is wrong with it, put that right and do ring 1 again. Otherwise the same mistake would be in all four.
- **h.** Screen off, cable out, 10 minutes' break before the next ring, so that the phone is as cool as before.

## Look at the numbers

9. Cable in:
   ```
   adb pull /sdcard/Android/data/com.ultimatealarm.app/files/trial-3d.txt ~/Desktop/trial-3d/
   cat ~/Desktop/trial-3d/trial-3d.txt
   ```
   You see `1 file pulled`, and then one line for each ring. If it says that the file isn't there:
   `adb logcat -d -s UltimateAlarm | grep SCENE_TRIAL`. Then use this line after each ring and copy what it shows into a text file
   `trial-3d.txt` in the folder `trial-3d`, because the phone soon forgets it.
10. Each line must say `600 s` and `cable no`. If one doesn't, or if two rings with the same challenge started more than 2 degrees
    apart, do the later one again. The line of a ring with Color Hunt must show the small size, about `172x84 dp`. If it shows a larger
    one, the app was built from the wrong commit: stop, and tell the session.
11. **Is a second measurement needed?** Look at Math and at Color Hunt one after the other. Take the 3D line and subtract the flat
    line: `battery`, and how much warmer the phone got. If battery is more than 2.0 higher, or warmth more than 3.0, that challenge
    needs a second measurement. There is one exception: if its `digits` or `window` (the second number) or its `key` is over the limit
    in the table below, measuring again changes nothing. If that is Math, go on with the crashes.
12. Only if it is needed: type `adb shell setprop log.tag.UaSceneStep VERBOSE`, take a break of 10 minutes, and do both rings
    of that challenge again, 3D first. The digits now hop every 20 seconds, as often as in a real ring. Then step 9 again.

## Two crashes

These come last, because the phone stays flat afterwards.

13. Cable in, and this time it stays in. `adb shell setprop log.tag.UaScene VERBOSE`. Make an alarm with Math, two minutes from now, turn
    the screen off. It rings, the digits are round.
14. Have a clock with seconds ready and type:
    ```
    adb shell 'am crash $(pidof com.ultimatealarm.app)'
    ```
    The sound stops. Within ten seconds it must ring again, with a plain screen: a clock, a sum, number keys. Write the seconds down.
    If Terminal prints a line and the sound goes on, copy the line for the session, solve the alarm and leave out 15 and 16.
15. As soon as it sounds, press the arrow key up and Return, which sends the same line again. Again it must ring within ten seconds,
    with the plain screen. Write the seconds down. Solve the sums.
16. Make one more alarm with Math, two minutes from now. It must ring with the normal screen and *flat* digits. Write down yes or
    no. Solve it.

If it doesn't ring again within a minute, that is the most important result of the day. Write it down.

## Give the phone back

17. Delete the alarms. Then:
    ```
    adb shell setprop log.tag.UaScene INFO
    adb shell setprop log.tag.UaSceneStep INFO
    adb uninstall com.ultimatealarm.app
    ```
    The last one says `Success`. The app's folder on the phone is gone with it.
18. Put back everything on your list: alarm volume, brightness, automatic brightness, refresh rate, battery saver, "Remove animations",
    Do Not Disturb.
19. Settings, Developer options: "Revoke USB debugging authorizations", then USB debugging off. Turn the developer options off at the
    top of that page if they were off before. Take the cable out and restart the phone.

## Hand it in

Start a Claude Code session in this project and write: "The 3D trial is done. The files are in the folder trial-3d on my desktop.
The crashes took … and … seconds. The digits were flat afterwards: yes or no. Fill in docs/TRIAL-3D.md." If the phone refused the
crash command, write that in place of the seconds. The session works out the answer.

For the session: phone and Android version are in `phone.txt`, the commit is in `commit.txt`, and the Hz of the screen and the day are in
the app's lines.

## The limits and the numbers

| What | Limit | 3D | Flat | Holds |
|---|---|---|---|---|
| 95 % of the frames with Math, digits and window | within 16 ms | | | |
| 95 % of the frames beside the camera, digits and window | within 24 ms | | | |
| The slowest key press | within 100 ms | | | |
| App size | at most 0.5 MB more than flat | | | |
| Battery over ten minutes, Math | at most 2 points more than flat | | | |
| Battery over ten minutes, camera | at most 2 points more than flat | | | |
| Warmth over ten minutes, Math | at most 3 °C more than flat | | | |
| Warmth over ten minutes, camera | at most 3 °C more than flat | | | |
| First crash | sound within 10 s, flat | | | |
| Second crash | sound within 10 s, flat | | | |

How the answer comes about, in this order:

1. A crash limit or the size fails: **no**.
2. The frames with Math miss their limit in 3D, and the `window` of the flat ring with Math misses it too: the answer stays **open**.
   This phone is slow without 3D, so its numbers say nothing about 3D. The session shows the owner both numbers, and the owner
   decides: the trial once more on another phone, or flat digits, which makes the answer **no**. Beside the camera this step isn't
   needed: there the digits stay flat (5).
3. The frames with Math or the key press fail: **no**.
4. Battery or warmth fails with Math: both are measured again with a hop every 20 s. That result replaces the first. Still
   over: **no**.
5. Only numbers beside the camera fail (battery and warmth after their second measurement, if there was one): **yes, flat beside a
   camera**.
6. Everything holds: **yes**.

Nothing but battery and warmth gets a second try.

If the phone refused the crash command (step 14), both crash rows say "refused". The run of `scripts/e2e/scene-crash.sh` on the emulator
counts for them instead, and the session tells the owner. That alone makes the answer neither **no** nor **open**.

The lines as the app wrote them:

## What this trial can't show

- **A crash inside the graphics driver** can't be provoked on a real phone. On the emulator the process is killed from outside in
  the same moment (`scripts/e2e/scene-crash.sh`). Real drivers stay untested.
- One phone is one phone. Slower ones fall back to flat by themselves (T57).
- If `first` is above 1000 ms, T57 would stay flat on this phone, because it waits one second only. That is no limit; say so to the
  owner together with the answer.
````

Provides:

- For T25: the last parameter of `Digits`, `lively: Boolean = false`, in
  `app/src/main/kotlin/com/ultimatealarm/app/ui/look/digits/Digits.kt`. It says "here the digits may be 3D, now", and is never a promise. Without the
  cable switch it changes nothing. T25 passes it in its one call of `Digits`, for the stage and the strip alike: true once
  `run.challenge(0)` (T22) isn't null, then for the rest of the ring. T25 also deletes `TrialPlace` and its call from `RingingRoot.kt`.
  The trial works before T25 and from T39 on. In between Color Hunt has no small digits that stand still, so the app for the trial is
  then built from the last commit before T25; `docs/TRIAL-3D.md` has the command that finds it.
- All other screens leave `lively` out until T57.
- For T57: `DigitScene`, `DigitRenderer`, `DigitAtlas`, `SceneGuard`, `SceneEnd` as above; the marker `scene-open-<lastUpdateTime>`; the log
  events `SCENE_OPEN`, `SCENE_SHOWN ms=`, `SCENE_CLOSED`, `SCENE_OFF why=`; `scripts/e2e/scene-crash.sh`; and the line
  `Answer: open | yes | yes, flat beside a camera | no` in `docs/TRIAL-3D.md`.
- For T58, if the answer is no: delete `app/src/main/kotlin/com/ultimatealarm/app/ui/look/scene/`,
  `app/src/test/kotlin/com/ultimatealarm/app/ui/look/scene/` and `scripts/e2e/scene-crash.sh`; in `Digits.kt` the parameter `lively` and everything that
  names the scene; in `app/src/main/kotlin/com/ultimatealarm/app/ui/ringing/RingingScreen.kt` the argument `lively`. `docs/TRIAL-3D.md` stays. If the
  answer is still `open`: leave all of it.

Leave alone:

- How the digits move and when they rest: T05 and T15. A mistake there is reported, not repaired here.
- When 3D runs for everybody, battery saver, the wait of one second, slow frames: T57.
- `ring-marks.json`, `CrashGuard`, `PlainRingingActivity`: T02. `app/src/main/kotlin/com/ultimatealarm/app/ring/RingingActivity.kt` isn't needed.
- `RingingScreen.kt`: T22 changes it in this wave.
- Sound, vibration, volume and the two ways out. Nothing in the scene's package may touch them.

Tests first: all in `app/src/test/kotlin/com/ultimatealarm/app/ui/look/scene/`. Add the names first, doing nothing: `whyNot()` = null, `started()` = true,
`distances` all 0, `current()` = `OFF`, `line()` = "", `percentile` and `pointsUsed` = null.

1. `SceneGuardTest.kt` (plain JUnit, `TemporaryFolder`, `updatedAt` = 1000):
   - `aCrashWithAnOpenSceneKeepsTheDigitsFlat`: one guard `started()`; a second guard on the same folder with 1000 answers
     `CRASHED_BEFORE`. Fails: null.
   - `anUpdateGivesItANewTry`: the folder holds `scene-open-900`; `whyNot()` is null and the file is gone. Fails: the file stays.
   - `closedTakesTheMarkerAway`: after `started()` the folder holds exactly `scene-open-1000`, after `closed()` nothing. Fails: no file.
   - `turningThePhoneIsNoCrash`: `started()`, `started()`, `closed()`: the file is there and `whyNot()` is null; second `closed()`: gone.
   - `withoutStorageThereIsNo3d`: the folder is a plain file; `started()` is false, `whyNot()` is `NO_MARKER`, nothing throws.
   - `giveUpLastsUntilTheProcessEnds`: after `giveUp(SLOW_START)` it answers `SLOW_START`; a new guard on the same folder answers null.
2. `DigitAtlasTest.kt` (plain JUnit): the texel in column 35, row 52 of a digit lies at x = 5.25, y = 0.75. For the 1, whose line
   runs down at x = 5, it holds 0.25 (± 0.01). Column 32, row 52 of the 0 lies at x = 0.75 and holds 19.25, more than half the
   thickness of 33.6, so the hole stays open. Index: `row * 640 + digit * 64 + column`. Fails: 0.
3. `SceneTrialTest.kt` (Robolectric, `ScreenRig`, class header as in T07):
   - `percentile`: of 1 to 100 the median is 50 and the 95 % value 95; of 1 to 20 it is 10 and 19; of nothing null.
   - `pointsUsed`: 80 % to 77 %, charge 3,200,000 to 3,100,000 gives 2.5 `counter`; with charge 0, and with `Long.MIN_VALUE`, 3.0 `level`.
   - `line`: the example above from its values, character for character, with the default language set to German (no decimal commas).
   - `theSwitch`: `ShadowLog.setLoggable("UaScene", Log.VERBOSE)` gives `SCENE`, `Log.DEBUG` gives `FLAT`, `Log.INFO` `OFF`. With `UaScene` and
     `UaSceneOther` both at `VERBOSE`: `OFF`. `UaSceneStep` at `VERBOSE`: 20, otherwise 4.
   - `withoutTheSwitchNothingIsThere`: `RingingRoot` with `ringState(rig.clock)` and `runOf(MATH)` (T16) has no node `trial_digits`, and after 3 s no log line
     with `SCENE_`. With `UaScene` at `VERBOSE` the node is there and the log has one `SCENE_OFF why=NO_GL`, because Robolectric has no
     OpenGL ES 3.0. The second half fails today.
   - `theAlarmCanBeSolvedWithTheSwitchOn`: as above with the switch on; a wrong answer gives no `onSolved`, `answerMath()` gives exactly one.
     A guard: the trial must not stand in the way of the challenge (R-204).
4. Guards, unchanged and green: `RingingScreenBehaviourTest`, every picture of `RingingFrameScreenshotTest` and T15's tests. Not one picture
   is recorded anew.

The shader and the thread can't be tested without a graphics chip. The script proves that the shader compiles on Android 14 and the
newest version; "Check by hand" shows that it draws the right thing.

Check by hand: debug build of this branch on an emulator with `-gpu host`, app id `com.ultimatealarm.app.debug` (T09), animations on.

1. Switch off, and a test ring. Today's screen, and no `SCENE_` in `adb logcat -d -s UltimateAlarm`.
   ```
   adb shell am broadcast -a com.ultimatealarm.app.debug.CONTROL -p com.ultimatealarm.app.debug --es cmd test --ei seconds 5
   ```
2. `adb shell setprop log.tag.UaScene VERBOSE`, ring: record it. Put single frames beside `docs/design/look/pictures/daybreak.png`: round edges,
   light from the upper left, shadow on the ground, seam around each digit, no dark fringe where digit and orange meet, no box
   around them. At the change from flat to 3D every digit keeps its place.
3. `DEBUG`: the same hops, flat. `log.tag.UaSceneStep VERBOSE`: a hop every 20 s.
4. During a 3D ring: turn the phone; screen off for 5 s and on; Home and back to the ring. Each time `SCENE_CLOSED`, then `SCENE_OPEN`, one
   marker at most, and the sound never stops (`dumpsys audio`, `state:started`). Afterwards the next ring is 3D again.
5. Battery saver on: the ring works, nothing hops. "Remove animations": the same, and no `SCENE_OPEN`.
6. One ring of 11 minutes each with Math and Color Hunt, `adb emu power ac off` first. Two lines in
   `/sdcard/Android/data/com.ultimatealarm.app.debug/files/trial-3d.txt`, each with `600 s` and `cable no`. The numbers mean nothing on an emulator.
7. Run `scripts/e2e/scene-crash.sh` on Android 14 and on the newest version.
8. Walk through `docs/TRIAL-3D.md` from step 1 to 19 on an emulator with the release build signed for testing, copying each line from the
   document, and correct what reads differently. What only a phone has (USB question, maker's menus) stays as written.
9. Run the command under "What you need" in `docs/TRIAL-3D.md` that finds the commit for the trial. Today it prints the newest commit of
   `origin/main`. With `RingRoute.kt` (in `app/src/main/kotlin/com/ultimatealarm/app/`) in place of `ui/ringing/RingingFrame.kt` it prints the commit on
   `main` before the one that brought that file.
10. Size: build `:app:assembleRelease -PsignForTesting=true` on `origin/main` and on this branch. Write both sizes and the difference into the table of
   `docs/TRIAL-3D.md`. More than 500,000 bytes: stop and report.

An emulator shows no frame times of a phone, no warmth and no battery. The owner checks those with `docs/TRIAL-3D.md`, at any time between
waves 3 and 9. If T25 is merged by then and T39 isn't, the app is built from the last commit on `main` before T25.
If `adb devices` shows a phone while you build, still don't use it without being asked.

Documents: this brief and `docs/TRIAL-3D.md`. For T58, in the pull request: nothing for README, CHANGELOG or STRINGS, because nobody sees anything. The
sentence for `docs/ROADMAP.md`: "3D trial ready, waiting for a phone."

**After the trial** a session fills `docs/TRIAL-3D.md` from the files the owner names: the head, the table, the app's lines word for word, and
the `Answer:` line by the rules there. Only the phone's model and Android version go in, never whose it is. Then this brief gets
`done`, unless the answer stays `open`. On a no, in the same pull request: T57 gets `dropped`, and the requirements and ADR lines that only T57 needs go out of
`docs/SPEC.md` and `docs/DECISIONS.md`. The code goes with T58.

Done when:

True at the merge:

- All tests above pass, and no reference picture has changed.
- With the switch off a ring writes no `SCENE_` line, on the debug build and on r8Test (`scripts/e2e/scene-crash.sh`).
- `scripts/e2e/scene-crash.sh` passes on Android 14 (debug and r8Test) and on the newest version: two crashes of each kind in one ring, sound
  within 10 s and 25 s, next ring flat, 3D again after the app is installed again.
- On the emulator the digits are 3D with the switch on, and all points under "Check by hand" are done, with a recording in the pull
  request.
- The release build is at most 500,000 bytes larger than without this task, and both sizes stand in `docs/TRIAL-3D.md`.
- `docs/TRIAL-3D.md` says `Answer: open`, and every command in it has been run once as it stands there.
- The status of this brief is still `open`. T17 counts as built all the same once its pull request is merged, so T25 can start.

True only after the trial on the borrowed phone, and then the status becomes `done`:

- Every row of the table in `docs/TRIAL-3D.md` has its numbers, with the app's own lines below it. The crash rows may say "refused".
- The `Answer:` line is `yes`, `yes, flat beside a camera` or `no`, and follows from the numbers by the rules in that document.

Found on the way: (filled in by the builder)
