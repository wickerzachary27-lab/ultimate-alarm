# T57 3D for good: while the alarm rings, on the list, in the editor and after the ring

Status: open · Wave: 9 · Depends on: T02, T17, T25, T29, T33, T37, T41, T51, T52, T53, T54, T55, T56 · Size: large

Goal: The digits sleep, tumble and get up in 3D on phones that can. On every other phone, and whenever something speaks
against it, the same digits stand flat in the same place.

**Before anything else, look at `docs/TRIAL-3D.md`.** Its third line gives the answer of the trial, and the table below it the
numbers:

| `Answer:` | What you do |
|---|---|
| `yes` | Build this brief. |
| `yes, flat beside a camera` | Build it, and keep the strip flat where "Change" says so. |
| `open`, no numbers from a phone | Stop and tell the owner that the trial is still missing. T58 doesn't wait if the owner decides to ship flat. |
| `open`, with numbers from a phone | The phone was too slow even with flat digits, so the trial has no answer. Stop, show the owner the frames of the 3D and the flat ring, and let them decide: another phone, or flat. |
| `no` | Don't build it. This brief should already say `dropped`; if it doesn't, tell the owner. |

The answer counts only if the table is filled in and T17 is `done`. Otherwise treat it as `open`.

Answers: A-01, Q-19. Requirements: R-166, R-167, R-168, R-169. They hold R-143 and R-204 as well: nothing here may touch sound or
challenge. Movement, sound, 3D and parts: D01, D02, D06, D07. Decisions: ADR-035, ADR-037 and ADR-051 in `docs/DECISIONS.md`; yours
is ADR-077.

Design:

- `docs/design/spec.md`, "3D", and under "Motion" the table and "The digits rest". `docs/design/look/README.md`, "How the 3D works".
- `docs/design/screens/ringing-math-3d-not-yet.png` (flat, before it starts) and
  `docs/design/screens/ringing-math-3d-dropped-out.png` (flat again, after it dropped out).
- `docs/design/look/pictures/daybreak.png`, `docs/design/look/pictures/cobalt.png`, `docs/design/look/pictures/graphite.png`: the 3D itself.

Decided here:

- **While ringing, 3D waits for the sound too,** not only for the challenge. `RingState.sounding` (T19) turns true once the player has
  been seen to play. If only the last-resort tone plays, the digits stay flat. The sound comes before every picture.
- (seen) 3D takes the place of the flat digits at once, without a fade. A fade would show both for a moment, with two edges.
- (seen) After an error, a slow start or slow pictures the digits stay flat until the app's process ends, on every screen, not
  only in this ring. That is often the rest of the day. Trying again a minute later would bring the same jerk again.
- (seen) A phone that runs empty or is forced off while 3D is open stays flat until the next update, because that looks like a
  crash. Flat harms nobody, and a crash in a driver would silence the alarm for seconds at every second ring.
- (seen) When you come back to a page, or scroll the heap back into view, the digits are flat for a moment and then 3D again.
- (seen) The first launch, the nap, the statistics, the page Colors and the plain ringing screen after a crash stay flat, as do widget,
  notifications and icon. The spec names 3D only for the screens below.
- (seen) With "flat beside a camera" every strip is flat, also the small one with Math in a low window. One rule by place, which
  nobody has to look up.
- **One second for the first picture** is the spec's number. It counts from the moment the scene is asked for.
- **Too slow** means: of the last 30 pictures more than half took longer than 32 ms. That is two pictures of a 60 Hz screen and
  lies above both limits of the trial (16 and 24 ms), so a phone as good as the trial's never meets it. The first picture doesn't
  count, because the driver is still translating the shader then.
- **Tests and pictures draw flat by themselves:** Robolectric has no OpenGL ES 3.0. What happens around the scene is tested with a
  painted one that a test hands in through `LocalSceneMaker`.
- `RingingFrame.kt`, `DigitRenderer.kt`, `SceneGuard.kt` and its test don't have to change. `docs/TRIAL-3D.md` gets one line.

Change: three commits. After each of them the app could be shipped.

**First commit: the rules, and nothing to see.** All in `app/src/main/kotlin/com/ultimatealarm/app/ui/look/scene/`, package
`com.ultimatealarm.app.ui.look.scene`, and in `Digits.kt`.

1. New `SceneHost.kt`: the one place that knows when 3D runs.
   ```kotlin
   internal enum class SceneStage { FLAT, STARTING, SHOWN }
   @Stable internal class SceneHost(private val giveUp: (SceneEnd) -> Unit) {
       val stage: SceneStage                       // SHOWN: the flat digits are left out. Otherwise they are drawn
       fun want(on: Boolean)                       // false closes the scene without a word
       fun shown()
       fun ended(why: SceneEnd)
   }
   @Composable internal fun rememberSceneHost(lively: Boolean): SceneHost
   internal interface SceneMaker {
       @Composable fun Scene(picture: () -> ScenePicture, onShown: () -> Unit, onEnd: (SceneEnd) -> Unit, modifier: Modifier)
   }
   internal val LocalSceneMaker: ProvidableCompositionLocal<SceneMaker>      // the real one: DigitScene
   internal val InThreeD: SemanticsPropertyKey<Boolean>                      // for tests: true while SHOWN. No screen reader gets it
   internal class SlowPictures { fun add(ms: Float): Boolean }               // true: too slow
   ```
   | Stage | What happens | Next stage |
   |---|---|---|
   | FLAT | `want(true)`, and never `ended` in these digits | STARTING |
   | STARTING | `shown()` | SHOWN |
   | STARTING | 1000 ms without `shown()` | FLAT for good, `giveUp(SLOW_START)` |
   | STARTING, SHOWN | `want(false)` | FLAT; `want(true)` may start it again |
   | STARTING, SHOWN | `ended(why)` | FLAT for good |
   | FLAT for good | anything, `shown()` that comes late included | stays |

   - "For good" is for as long as these digits are on the screen. `SceneGuard` (T17) remembers it for the whole process.
   - `rememberSceneHost` wants a scene while all of this is true: `lively`; the digits have been drawn once (two `withFrameNanos`);
     `LocalMotion` (T04); not `batterySaverOn()` (T15, `DigitsState.kt`), which follows the phone by itself, so no second receiver; the
     lifecycle is at least `RESUMED`. Screen off and another app in front both end `RESUMED`.
   - Leaving the screen, and a turned phone, close the scene like `want(false)`.
   - The host logs `SCENE_OFF why=SLOW_START`. Every other reason is logged by `DigitScene`, as in T17.

2. `DigitScene.kt` (T17) becomes the real `SceneMaker`: `DigitScene(picture, onShown, onEnd, modifier)`.
   - State, `least`, colours and `beat` go; `picture()` gives the finished `ScenePicture`, built in `Digits.kt` once its size is known. `ScenePicture` becomes a
     data class, and `snapshotFlow` leaves out a picture that equals the one before. So nothing is drawn while the digits rest.
   - Its two waits of 5 s go. The first picture is the host's second. A later picture that isn't done after 1 s is `SLOW_FRAMES`.
     The thread hands each time of `draw` except the first to `SlowPictures`; true: `SLOW_FRAMES`.
   - Everything else stays as T17 has it: own thread, `TextureView`, order of marker and OpenGL, catching every error, never waiting
     on the main thread, `ON_PAUSE`.
3. `SceneGuard.kt` stays as it is: file name, counting, log events. The host calls only `giveUp`, which takes no lock (T17); the rest
   belongs to the scene's thread.
4. `app/src/main/kotlin/com/ultimatealarm/app/ui/look/digits/Digits.kt`: `lively` keeps its place and its default `false`. It asks
   `rememberSceneHost(lively)`; from STARTING on the scene lies over the flat digits in the same place; the flat drawing is left out while
   SHOWN and comes back in the same frame in which the scene goes. `InThreeD` stands on the box of the digits. Not `lively`: the tree of T15.
5. `SceneTrial.kt` and `SceneTrialTest.kt` are deleted, with `SceneBeat`, `SceneMeter`, the two log tags and `trial-3d.txt`. `grep -rn "UaScene\|trial-3d.txt"
   app scripts` finds nothing. Add to `docs/TRIAL-3D.md`, below its `Answer:` line: "The switch and the measuring were taken out with T57. To
   measure again, use the app built from the commit named here."
6. In this commit no screen passes `lively` except the ringing screen, which has done so since T25. In this commit
   `app/src/main/kotlin/com/ultimatealarm/app/ui/ringing/RingingScreen.kt` therefore gets `lively = false`.

**Second commit: while ringing.** `app/src/main/kotlin/com/ultimatealarm/app/ui/ringing/RingingScreen.kt`, its one call of `Digits`:
`lively = state.sounding && opened`, where `opened` is what T25 has there (`run.challenge(0)` isn't null). With the answer "flat beside a
camera": `&& place == DigitsPlace.STAGE`. Nothing else in the file changes.

- A chain keeps its scene between two steps, and after the last right answer, until the screen changes.
- `opened` never turns false again in the same ring (T25). So the scene goes on when the alarm is read late and its own challenge takes
  Math's place (T43). While `loading` is true no task is open, so `opened` is still false.
- After a crash the ring goes on with `PlainRingingActivity` (T02), which has no such digits.

**Third commit: the other screens.** `lively = true` in the one call of `Digits` in each of these, and nothing else:

| File | Digits |
|---|---|
| `app/src/main/kotlin/com/ultimatealarm/app/ui/main/ListScreen.kt`, in `Heap` (T33) | asleep; the heap breathes once, 6 s, then rests. With no alarm on it shows the current time (R-179): at a new minute the digit that changed turns round within 1 s, then it rests again |
| `app/src/main/kotlin/com/ultimatealarm/app/ui/main/edit/EditTime.kt` (T41) | standing, in the colours of `awake` |
| `app/src/main/kotlin/com/ultimatealarm/app/ui/ringing/OverScreen.kt` (T52) | standing, they wave for 2 s; after a snooze asleep |
| `app/src/main/kotlin/com/ultimatealarm/app/wake/SunriseScreen.kt` (T55) | getting up with the time |
| `app/src/main/kotlin/com/ultimatealarm/app/wake/WakeCheckScreen.kt` (T37) | lying down with the time |

To switch one screen back to flat, take out its `lively = true`.

`scripts/e2e/scene-crash.sh` changes with the second commit, its part about the list with the third. No tag is set any more; the
animator scale is still set to 1 and put back. Line 3 becomes `# MINUTES: 30`, because steps 2 to 4 run twice with a restart each;
`scripts/emulator-ci.sh --plan` (T09) has to pass with it. From T17 it keeps: the app is installed again at the start; `sleep_phone`
and then `kill_app` before each ring that needs a scene, but only if `pids` names a process and the newest `SCENE_OPEN` has its
`SCENE_CLOSED`. Only the newest `SCENE_OPEN` counts, and not if a crash or an installation came after it. `sleep_phone` comes first because
the screen after a test ring (T52) has a scene of its own from the third commit on, and never closes by itself. Also kept: the order of a
ring with a crash, and three tries at most. Right after an installation there is often no process, and none is needed: a new one
remembers no slow start.

1. A ring: in `log` the line `PLAYER_START source=` comes before `SCENE_OPEN`. `SCENE_OFF why=ERROR` or `NO_GL` fails; `SLOW_START` is allowed
   and printed. Then `KEYCODE_SLEEP`: `SCENE_CLOSED` within 3 s, after a slow start within 60 s, and the alarm still sounds.
2. `java`: two crashes in one ring, the first at `SCENE_OPEN`, as T17 has them: sound within 10 s each time, plain screen.
3. The next ring: normal screen, sound, `SCENE_OFF why=CRASHED_BEFORE`, no `SCENE_OPEN`. `stop_ring`. Then the list: `ctl alarm --ei minutes
   120`, `KEYCODE_WAKEUP`, `adb shell wm dismiss-keyguard`, 3 s. Then count the lines `SCENE_OFF why=CRASHED_BEFORE` and `SCENE_OPEN`, right before
   `adb shell am start -n "$PKG/$CODE.MainActivity"`: the screen after the test ring writes the first one too. As long as the setup isn't done, the app
   starts with the page for the permissions (T42), and an installation with `-g` doesn't give all of them. So a function of this script
   looks for the button with the resource id `setup_next` (`uiautomator dump`, up to five tries, the middle of its bounds, `input tap`) and
   taps it if it is there. With an alarm stored it leads straight to the list; no Back, that would leave the app. The list gives
   one more `SCENE_OFF why=CRASHED_BEFORE` and no `SCENE_OPEN`. After `reboot_phone 300` the list once more, counted in the same way and with
   the same result.
4. The app is installed again: `SCENE_OPEN` comes back in the next ring.
5. Steps 2 to 4 with `native`, sound within 25 s.

Provides: for T58, nothing that it has to call. `ui/look/scene` is no old look and stays; it holds no colour of its own, so `ColorLiteralTest`
has nothing to find there. Pictures and `ScreensTest` draw flat without a special case. The four requirements stay in `docs/SPEC.md`.
The guides may say "in 3D on phones that can", and `docs/DEMO.md` names a real phone for it.

Leave alone:

- How the digits move, and when they rest: T05, T15. If a screen doesn't come to rest in `RestingTest`, find out which state it gives
  the digits, and report it if the mistake is in `:domain`.
- The shader, its light and its colours: they are approved. Values stand in `LookSets.kt` (T04).
- `CrashGuard`, `ring-marks.json`, `PlainRingingActivity` (T02); order of a ring's start and end (T19).
- `RingingRoot.kt`: `TrialPlace` went with T25. If it is still there, tell the owner.
- Old screens and helpers: T58.

Tests first: `SceneHostTest.kt` also holds, for the other two, `internal class PaintedMaker : SceneMaker { val asked: Int; val closed: Int; val pictures: Int;
fun show(); fun end(why: SceneEnd) }`: `asked` and `closed` count how often a scene came and went, `pictures` what `snapshotFlow(picture)` gave it.
Class headers as in T07. Every test that expects nothing to happen has a second half in which it does.

1. `app/src/test/kotlin/com/ultimatealarm/app/ui/look/scene/SceneHostTest.kt`. They fail before the first commit's code, because nobody asks the maker.
   - `flatFirst` (R-166): `Digits(lively = true)`. In the first frame `asked` = 0 and `InThreeD` false; soon after `asked` = 1, still
     false; after `show()` true.
   - `onlyWhereAllowed`: `lively = false` for 3 s: `asked` = 0. Then `lively = true`: 1.
   - `oneSecond` (R-167): 950 ms after `asked` = 1 the scene is still there. At 1050 ms `closed` = 1 and `giveUp` got
     `SLOW_START`. A late `show()` changes nothing.
   - `anErrorIsFinal` (same): `show()`, `end(ERROR)`: false at once. After 60 s, and after `lively` false and true again, `asked` is still 1.
   - `slowPictures` (same): 30 times 31 ms: false. 14 times 40 and 16 times 20 ms: false. 16 times 40 and 14 times 20 ms: true.
   - `screenOffAndBack` (R-169): activity paused: `closed` = 1, flat; resumed: `asked` = 2.
   - `batterySaver` (same): `shadowOf(powerManager).setIsPowerSaveMode(true)` and the broadcast, as in T15: `closed` = 1; off again: `asked` = 2.
   - `removeAnimations` (same): `Phone(noAnimations = true)`: `asked` = 0 after 3 s; without it 1.
   - `noOpenGl` (same): the real maker under Robolectric: no `TextureView`, `InThreeD` false, `SCENE_OFF why=NO_GL` in the log, no `SCENE_OPEN`.
2. `app/src/test/kotlin/com/ultimatealarm/app/ui/ringing/SceneFallbackTest.kt`: `RingingRoot` with `PaintedMaker`, `ringState(…)`, `runOf(MATH)`, `Recorded` and the
   helpers of T16. They fail before the second commit.
   - `soundFirst` (R-166): `sounding = false`: `asked` = 0 after 3 s. True: 1.
   - `challengeFirst` (same): `loading = true` (T43): the first frame has the time as text in `FrameTags.CLOCK`, `asked` = 0 after 3 s. With the challenge: 1.
   - `nothingElseMoves` (same): the bounds of `FrameTags.CLOCK`, `FrameTags.NAME`, `FrameTags.DIGITS`, `RingingTags.QUESTION`, `RingingTags.SNOOZE` and
     `RingingTags.EMERGENCY_STOP` are the same before `show()`, after it, and after `end(ERROR)`.
   - `goesOnFlat` (R-167), for `ERROR`, `SLOW_START` and `SLOW_FRAMES`: after `end(why)` a wrong answer gives no `onSolved`, and
     `answerMath()` until done gives one. In a new ring each: Snooze still counts once, `holdEmergencyStop()` still asks its question.
   - `turned`: `rig.recreate(Shape.TURNED)` while SHOWN: `closed` = 1, `asked` = 2, the solved sum still counts.
   - `chainKeepsIt`: `runOf(MATH, MATH)`: after the first step `asked` is still 1.
   - Only with "flat beside a camera": a strip gives `asked` = 0, the stage 1.
3. `app/src/test/kotlin/com/ultimatealarm/app/ui/look/scene/RestingTest.kt` (R-169; Q-19): one test for each screen. `pictures` has to grow in the
   first span and must not grow at all in the 40 s after it. The clock starts at 06:30:00, so no minute changes.
   Only the list with no alarm on goes on after that, past 06:31:00: `pictures` grows once more, and not at all from 06:31:02 to 06:31:40.

   | Screen | First span |
   |---|---|
   | `RingingRoot`, Math | 5 s, with one right sum after 3 s |
   | `ListScreen` with an alarm | 8 s |
   | `ListScreen` with no alarm on, so with the current time | 8 s |
   | `EditTime` | 2 s |
   | `OverScreen`, SOLVED, `staysOpen = true` | 4 s |
   | `SunriseScreen`, state unchanged | 2 s |
   | `WakeCheckScreen`, state unchanged | 2 s |

   They fail before the second and third commit, because nothing is drawn in the first span.
4. `app/src/test/kotlin/com/ultimatealarm/app/ui/ringing/RingingFrameScreenshotTest.kt`, two new pictures: `ringing_math_3d_not_yet` (three sums to go, scene asked for
   and never shown) and `ringing_math_3d_dropped_out` (one sum to go, shown, then `end(ERROR)`). For both the clock is moved on 2500 ms, so
   that the digits rest as in the design. By then the host has given up on the first one; that looks the same as "not yet", and a
   comment beside the test says so. They look like the two pictures of the design, apart from the sums.
5. Guards: `SceneGuardTest` (T17) holds R-168: after a crash, and without storage, no scene until an update. Since every
   screen asks the same guard, one test of it is enough; the script shows it on two screens. All other pictures stay as they are.

Check by hand: on an emulator with `-gpu host`, animations on, app id `com.ultimatealarm.app.debug`. Record each screen and look at single frames.

1. The ring with Math, in Daybreak: flat first, then 3D in the same place, a digit gets up with each sum. Beside `docs/design/look/pictures/daybreak.png`.
   Then once in Graphite and once in Cobalt. Then Color Hunt: 3D in the strip, or flat, as the answer says.
2. The list, the editor, "You're up" after a solved ring, Snoozed, a sunrise, "Are you up?": each in light, and the first two in dark. In the
   editor the buttons for hour and minute under your finger work over the 3D digits. Scroll the list away and back.
   Switch every alarm off and watch a minute change on the list: one digit turns round in 3D, and then everything rests.
3. Rest: with the ring untouched for 10 s, `adb shell dumpsys gfxinfo com.ultimatealarm.app.debug reset`, wait 30 s, then the same without `reset`: about 30 to
   40 frames in all. More than 60: something doesn't rest.
4. `dumpsys audio` shows `state:started` and, where Android names it, `mutedState:none` at each of these moments of a ring: 3D comes; screen off; Home; phone
   turned; battery saver on (`adb shell settings put global low_power 1`, with `adb shell dumpsys battery unplug` first).
5. Battery saver, "Remove animations", and 200 % text on the small phone: flat or strip, everything can be reached.
6. A phone locked with a PIN, restarted and not unlocked: the ring is 3D too, because the marker lies in device-protected storage.
7. `scripts/e2e/scene-crash.sh` on Android 14 (debug and r8Test) and on the newest version.
8. `scripts/check-apk-size.sh app/build/outputs/apk/release/app-release.apk` passes.

Heat, battery and speed of a real phone were measured in the trial. After this task nobody can measure them again before the last demo on a
borrowed phone (`docs/plan/plan.md`, "For the borrowed phone"). A crash inside a real graphics driver stays untested; on the emulator `native`
stands for it.

Documents: this brief, and the one line in `docs/TRIAL-3D.md`. In the pull request, for T58:

- The text of ADR-077: kind of phone and Android version (never whose), the numbers beside the limits, the
  answer, 32 ms for slow pictures and why, one second for the first, and that a slow start counts until the process ends.
- For `CHANGELOG.md`: "The digits are in 3D on phones that can. Everywhere else they are flat." For `README.md` the same sentence.
- For `docs/DEMO.md`: on a real phone the digits are 3D; an emulator may show them flat.
- If T58 is merged already because 1.0 came out flat, write these into the documents yourself.

Done when:

- `docs/TRIAL-3D.md` says `yes` or `yes, flat beside a camera`, its table is filled in, and T17 is `done`.
- All tests above pass; no picture has changed, and the two new ones are there.
- On the emulator all six screens show 3D, each with its recording in the pull request; on "flat beside a camera" the strip is flat.
- On each of the six screens 40 untouched seconds draw no 3D picture (`RestingTest`), on the list apart from the turn at a new minute, and the 30 s of point 3 stay at 60 frames or fewer.
- `scripts/e2e/scene-crash.sh` passes on Android 14 (debug and r8Test) and on the newest version.
- `dumpsys audio` showed the alarm playing at each moment of point 4.
- No `UaScene`, `SceneTrial` or `trial-3d.txt` is left in `app/` and `scripts/`.

Found on the way: (filled in by the builder)
