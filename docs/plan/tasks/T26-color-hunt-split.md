# T26 Color Hunt: camera and rules apart from the drawing

Status: open · Wave: 4 · Depends on: T04, T10, T22 · Size: medium

Goal: Color Hunt measures the light again when it gets brighter, so the right object is no longer marked down because the phone lay face down when the alarm began. The colour to find and the best try stay when the phone is turned. Otherwise the screen looks as before; T39 draws it anew.

Answers: E-24, E-25, E-38, E-50, E-52, Q-08.
Requirements: R-210 for Color Hunt, R-307, R-308, R-309 (its last sentence), R-005.
Partly:
- A-02: Color Hunt now reports real progress; the last old screens are T38.
- A-09: the hunt's clock and camera come from outside here; the movement sensors are T38, the ringing screen's clock is T16.
- A-10, U-11, U-88: Color Hunt here, scanning in T27, movement in T38.
- R-308: that the message takes the place of the match, and that a bright moment of less than 3 s doesn't start the 20 s again, is T39. The lower limit for dark targets is T10.

Design: `docs/design/spec.md`, "Color Hunt", only for the rules: it measures again when it gets lighter and each time the camera comes back; the flashlight button shows what the light really does and isn't there without a flash. No picture has to match yet.

Decided here:
- The rules live in `HuntState`, which `ChallengeRun` keeps (T22). The camera is handed in with each `run(source)`, because what the ring keeps may hold no Activity, no View and no camera.
- All times come from the picture's own time, not from a timer. So a slow camera can't lock before it has delivered a picture with the new brightness. If that time jumps back (the phone's clock was changed), the second starts afresh.
- When it gets dark, the lock goes at once and not only when it is light again. Otherwise the camera could not open up in a darker room, and the picture would stay too dark.
- Turning the phone never sets a new starting scene. It would be a way to start over at a better place.
- A hunt is stored once, when it is really over: solved and reported, replaced by another challenge, or the ring has ended. Leaving the screen doesn't count, because from T32 on the question of the emergency stop takes the challenge off the screen for a while. Storing then would write "not found", and "found" again a minute later.
- If the process is killed, nothing is stored for that hunt, and the colour may come again within 7 days. Storing at the start would count colours that nobody saw.
- (seen) Without a flash on the phone there is no flashlight button. Today it is there and does nothing.
- (seen) After a refused try ("That looks like a screen") the result card shows only the target's colour. Today it repeats the colour of an older try beside it. T39 takes the card away.
- The result of a try stays until the next one, as today.
- The green of today's ring around the square moves to CameraParts.kt, because `ColorLiteralTest` (T04) allows no colour literal in any other new file.

Change:

Three commits. The first two change nothing for the person.

1. **The drawing alone, with pictures of today.** `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ColorHuntUi.kt` becomes `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ColorHuntTask.kt`. Everything inside the outer `Column` of `ColorHuntContent` moves into `HuntView`, which takes plain values and the picture as a slot. Then record the pictures (see "Tests first").
2. **The rules into `HuntState`, still doing what the old code did:** lock 1,000 ms after the start whatever the picture shows, starting scene right after it, nothing unlocked on leaving, stored each time the screen is left, and `HuntState` itself still made with `remember`. Now the tests below compile, and those not called a guard fail. "Today" in the list of tests means this commit.
3. **The repairs,** until they pass.

`app/src/main/kotlin/com/ultimatealarm/app/camera/ColorCamera.kt`
- Gets `interface CameraSource` and implements it (see "Provides"). `onFrame` moves from the constructor to `start`, `preview` the other way round.
- `lockBrightness(true)` sets `CONTROL_AE_LOCK` and `CONTROL_AWB_LOCK` as `setExposureLocked` does today. `lockBrightness(false)` calls `clearCaptureRequestOptions()`.
- `torchOn` follows `cameraInfo.torchState`, observed from the end of `start` until `stop`.
- `stop()`, in this order: lock off, torch off, observer gone, `unbindAll()`, executor shut down. The lock goes first because CameraX keeps it for the camera, and the next camera challenge would begin with it (E-50). A second call does nothing.
- There is still no `ImageCapture`, and each frame still gets a fresh array; the two comments that say why stay. `METERING_MILLIS` moves to HuntState.kt.

`domain/src/main/kotlin/com/ultimatealarm/domain/color/ColorHuntEngine.kt`
- New `fun pause()`: forgets the latest picture, its sample and the steady aim. Session, starting scene and "has the picture moved since the last try" (T10) stay. Afterwards `lockIn()` is `NoFrame`.

`app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/HuntState.kt`, new. It has no Android import and writes nothing to `LocalLog`, so it runs in plain unit tests; the screen does the logging.
- One lock around every use of the engine: pictures come on the camera's thread, the tap on the main thread.
- `run(source)` starts the watch and the camera side by side in one `coroutineScope`. The watch makes a `CameraWatchdog(clock.millis())` and asks it every `CHECK_INTERVAL_MS`; `STALLED` throws `CameraStalledException`. It runs beside `start` because `start` itself can hang. In `finally`, whatever happened: `source.lockBrightness(false)`, `source.stop()`, `engine.pause()`, `hold` back to 0. A picture that arrives after that is ignored. So no picture outlives the camera (R-005).
- Once the color is found it grades nothing more and the watch ends, but the camera stays on until `run` is cancelled, so that the picture doesn't turn black while the result stands. A `run` that begins with a found color returns at once.
- The brightness follows this table. `lockBrightness` is called only when it changes something, because opening while open would restart the camera's own adjustment.

| What happens | Brightness |
|---|---|
| `run` begins | open; it has to be measured |
| a picture is too dark (`ColorReading.tooDark`) | open; has to be measured; the second starts over |
| `torchOn` changes | open; has to be measured; the second starts over |
| it has to be measured, `awake.isAwake`, and the picture isn't too dark | the second starts with this picture |
| a picture at least 1,000 ms later, none dark in between | locked; the first time in this step also `engine.markStartScene()`, and never again in it |
| `run` ends | open |

- Every picture is graded. `reading` gets a new value when 100 ms have passed since the last one, when a try was made, or when dark or light begins. Only then is `Palette.nearest` asked for the name.
- `state` (T22): `progress` = `share`, `failures` = `session.failedTries` (T10), `succeeded()` once the session has passed.
- `internal suspend fun pickTarget(difficulty: Difficulty, clock: Clock, random: Random, history: suspend () -> Map<String, Instant>): NamedColor` waits at most 1,000 ms for the history and then goes on with an empty one. `difficulty` is `ColorParams.paletteDifficulty`.
- `internal suspend fun recordWhenOver(hunt: HuntState, inStep: StateFlow<Challenge?>, ringOver: suspend () -> Unit, record: (HuntState) -> Unit)` waits for the first of these, then calls `record` once: `hunt.reported` is true; `inStep` holds another challenge (not null, and not this hunt); `ringOver` returns.

`app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ColorHuntTask.kt`
- `ColorHuntTask(args)` stays in `RingingTheme` until T39. It makes the `PreviewView` (`FILL_CENTER`) and calls `@Composable internal fun HuntTask(args: TaskArgs, clock: Clock = Clock.systemDefaultZone(), openCamera: () -> CameraSource, picture: @Composable (Modifier) -> Unit)`. Tests call `HuntTask` with the fake camera.
- The hunt: after a rebuild `args.run.challenge(args.step).value` has it already. Otherwise today's spinner for at most a second; the target is `args.run.colorTarget(step)`, or else `pickTarget(…, args.run.random, services::colorHistory)`, kept with `keepColorTarget`; then `args.run.challenge(args.step, COLOR_HUNT) { HuntState(…, args.run.awake, clock) }`. `services` is `LocalChallengeServices.current`, as today. Inside that block, so once for each hunt, `recordWhenOver` starts in a scope of this file that lives as long as the process. It holds the hunt, the step's flow and the services, nothing of the screen.
- The camera: `LocalLifecycleOwner.current.repeatOnLifecycle(STARTED) { hunt.run(openCamera()) }`. Each time the screen comes back there is a new camera and a new measuring.
- `CameraStalledException` → `LocalLog.w("COLOR_HUNT", "camera stalled")` and `args.onUseReplacement(NO_PICTURE)`. Any other exception → `"camera unavailable: <class name>"` and `NO_CAMERA`. A `CancellationException` goes through. No log line names a color or a pixel.
- Solved: when `hunt.state` says so, wait 1,200 ms, `args.onDone()`, then `hunt.markReported()`. It waits on the flow, not on a redraw, so it also works while the display is off. A screen rebuilt in that pause does it again; the chain counts a step once (ADR-036).
- Once a second it reads `hunt.darkSince`; after more than 20 s `offer` is there, as today. Equal black pictures change nothing in `reading`, so waiting for a redraw would mean waiting for ever.
- "Lock in" and the flashlight call `args.onInteract()` first, then `hunt.lockIn()` or `hunt.setTorch(…)`. The picture keeps `reportsTouch(stringResource(R.string.camera_start)) { args.onInteract() }` and the rest `reportsTouch { args.onInteract() }` (T10).

`app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/CameraParts.kt`, new: see "Provides". `HuntView` uses `CameraBox` with `corner = 12.dp` and today's square.

`app/src/main/res/values/strings_camera.xml` (from T10): new `camera_flashlight` "Flashlight". Today's other texts of Color Hunt move as they are; T39 gives them a file.

`app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ChallengeServices.kt` and `app/src/main/kotlin/com/ultimatealarm/app/ring/StatsChallengeServices.kt`
- `fun recordColor(target: NamedColor, best: Attempt?, at: Instant)` is no longer `suspend`: it returns at once. New `suspend fun ringOver()`; `None` never returns from it.
- `class StatsChallengeServices(stats: StatsRecorder, scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO))`. `colorHistory()` reads inside `scope` and only waits for it, so giving up after a second works even when the storage blocks its thread. `recordColor` starts in `scope` and swallows errors, as today.
- `ringOver()` waits until `RingingSession.state` is null or has another `startedAt` than when it was called.

`domain/src/main/kotlin/com/ultimatealarm/domain/color/Palette.kt`: `nearest` compares with Lab values that are worked out once.

Deleted: `ColorHuntUi.kt`, `app/src/androidTest/kotlin/com/ultimatealarm/app/CameraPreviewBoundsTest.kt`. Afterwards no Kotlin file says either name.

What comes in between: a second tap on "Lock in" is a second try, as today, and does nothing once the color is found. Turning the phone, unfolding it, dark mode, and the display going off and on end `run` and start a new one with the same hunt. Another alarm or a snooze is a new ring with a new hunt. After a killed process the rescued ring begins a new hunt. Without the camera permission and before the first unlock Color Hunt doesn't run at all, as today.

Provides:

Package `com.ultimatealarm.app.camera`, for T39:

    interface CameraSource {
        val hasFlash: Boolean                 // false until start() has returned
        val torchOn: StateFlow<Boolean>       // what the light really does, not the last tap
        val lastFrameAt: Long                 // wall time in ms of the latest picture, 0 before the first
        suspend fun start(onFrame: (Frame, Long) -> Unit)      // main thread; throws without a usable back camera; onFrame comes on a background thread
        fun lockBrightness(locked: Boolean)   // exposure and white balance together
        fun setTorch(on: Boolean)
        fun stop()
    }
    class ColorCamera(context: Context, owner: LifecycleOwner, preview: Preview.SurfaceProvider) : CameraSource      // one for each stay on the screen

Package `com.ultimatealarm.app.ui.challenge`, for T39:

    class HuntState(val target: NamedColor, val passPercent: Int, engine: ColorHuntEngine, awake: AwakeRule, clock: java.time.Clock) : Challenge {
        val reading: StateFlow<HuntReading>
        val darkSince: Long?                  // time of the first picture in the dark; null while there is light
        val best: Attempt?
        val reported: StateFlow<Boolean>;  fun markReported()
        suspend fun run(source: CameraSource)
        fun lockIn();  fun setTorch(on: Boolean)          // nothing happens while no camera runs, or once the color is found
    }
    data class HuntReading(
        val seen: Rgb? = null, val seenName: String? = null,      // null before the first picture
        val match: Int = 0, val best: Int = 0, val tooDark: Boolean = false,      // whole percent, rounded down
        val hold: Float = 0f, val result: LockResult? = null,     // 0..1 while the aim is steady; the last try, until the next one
        val torch: Boolean? = null, val done: Boolean = false)    // torch null: this phone has no light
    class CameraStalledException : Exception
    @Composable fun ColorHuntTask(args: TaskArgs)                 // from T22, now here
    @Composable internal fun HuntView(target: NamedColor, passPercent: Int, reading: HuntReading, onLockIn: () -> Unit, onTorch: (Boolean) -> Unit,
                                      offer: (() -> Unit)?, picture: @Composable (Modifier) -> Unit)

`share` is best ÷ needed percent, at most 1, and never falls: the digits of T25 follow it.

The same package, CameraParts.kt, for T39, T40 and T47:

    @Composable fun CameraBox(picture: @Composable (Modifier) -> Unit, modifier: Modifier = Modifier, corner: Dp = 20.dp, overlay: @Composable BoxScope.() -> Unit = {})
    @Composable fun FlashlightButton(on: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier)
    object OnPicture { val light: Color /* #f4f4f4 */;  val dark: Color /* #121212 */ }
    @Composable internal fun MatchScale(now: Int, need: Int, modifier: Modifier = Modifier, best: Int = 0)      // whole percent
    internal val OldHoldRing: Color /* #7cffb2 */                 // T39 deletes it

- `CameraBox` clips picture and overlay to its own box (ADR-033: the camera's 4:3 picture is larger than the box), is black behind it, is described with `camera_picture` and takes its size from `modifier`. Nobody else puts a camera's `AndroidView` on a screen.
- `FlashlightButton`: 56 x 56 dp, corner 20, `R.drawable.icon_torch` (T04) at 28 dp, role switch, always named "Flashlight", state on or off. Off: `dark` with a 2 dp line of `light`. On: `light` with 2 dp `dark` and 2 dp `light` around it. Nobody uses it before T39 and T40.
- `MatchScale`: over the full width, 18 dp high, corner 9, outline 2 dp in `ink`. Inside it a bar in `ink` from the left up to `now`, at least 18 dp wide; `need` as an upright line 4 dp wide that reaches 7 dp above and below, with 2 dp of `ground` around it; `best` as a dot of 8 dp, only if it lies more than 3 above `now`. Hidden from screen readers, because the texts beside it say the same. Colours from `Look.colors` (T04). Nobody uses it before T39 and T40.

For tests, in `app/src/test/kotlin/com/ultimatealarm/app/ui/challenge/HuntStateTest.kt` (T39): `internal class FakeCameraSource(override val hasFlash: Boolean = true, val failOnStart: Exception? = null, val torchWorks: Boolean = true) : CameraSource` with `fun send(frame: Frame, at: Long)`, `val locks: List<Boolean>`, `val stopped: Boolean`; `internal fun solid(rgb: Rgb): Frame` (320 x 240); `internal fun TestScope.testClock(): Clock`, which follows `currentTime`.
In `app/src/androidTest/kotlin/com/ultimatealarm/app/HuntPreviewBoundsTest.kt` (T39, T40, T47): `internal class PictureInItsBox(compose: ComposeContentTestRule)`, with what the deleted test has under these names: `closeSystemDialogs()`, `setScreen(content)`, `addPicture(create)`, `assertShownOnlyInTheBox(color)`, `previewView()`, `PICTURE`.

Leave alone:
- `CameraWatchdog`: 5 s without a picture stays the limit. `SteadyHold`, `AntiCheat`, `LightLevel`, `AwakeRule`: T10.
- Words, layout and colours of Color Hunt, and the 3 s rule for darkness: T39. `ScanCamera.kt` and `ScanChallenges.kt`: T27, in the same wave.
- `RingingActivity.kt` and `ChallengeHost.kt` need no change: the new parameter has a default, and `ColorHuntTask` keeps its name.

Tests first:

Pictures, first commit, `app/src/test/kotlin/com/ultimatealarm/app/ui/challenge/ColorHuntScreenshotTest.kt`, with `ScreenRig` (T07) and `HuntView` in `RingingTheme`, a painted box (wood brown with a red circle) as picture: `hunt_start` (also SMALL and TURNED), `hunt_wrong` (42 %, sample #8A5C33), `hunt_too_dark`. Guards: neither of the next two commits may change them. T39 records the same names anew.

`HuntStateTest.kt`, plain JUnit with `runTest`. Target Tomato red #D7322B, `AwakeRule` already touched unless it says otherwise, a picture every 100 ms from 0 on. Colours: dark (18, 10, 10), bedroom (90, 85, 80), wall (180, 175, 170), brick (178, 62, 50) = 83 %, exact (215, 50, 43) = 100 %.
- `theDarkIsNeverLockedIn` (E-24, R-308): dark until 4,900, wall from 5,000. `locks` is empty until 5,900 and `[true]` at 6,000. Today: `[true]` at 1,000.
- `nobodyThereNothingLocked` (R-308): a fresh `AwakeRule`, wall for 3 s: `locks` is empty. `touched()`, and 1,000 ms after the next picture `[true]`. Today: at 1,000.
- `itMeasuresAgainWhenItGetsLight` (R-308): locked; one dark picture: `[true, false]`; wall again: still two entries after 900 ms, a third, `true`, after 1,000. Today: one entry.
- `theFlashlightMeasuresAgain` (R-308): the same through `setTorch(true)`, and `reading.torch` is true. With `torchWorks = false` it stays false and nothing is opened. With `hasFlash = false` it is null. Today `torch` shows the tap.
- `theLockGoesWithTheCamera` (E-50, R-308): locked, `run` cancelled: the last entry is false and `stopped` is true. A second `run` with a new source locks only after its own second. Today the lock stays.
- `aBlackPictureIsNoStartingScene` (E-25, R-309), Hard, 93 %: dark until 1,900, exact from 2,000, tap at 2,100: `Rejected(SAME_SCENE)`. Guard: it holds T10's rule against this task.
- `theStartIsTakenOnceMoreAfterTheFirstMeasuring` (R-309), Hard: bedroom until 800, wall from 900, tap at 1,200: `SAME_SCENE`. Guard: today the scene is taken after the first second too. Without `markStartScene()` it would be a graded try, because the two differ by 35 in lightness.
- `turningKeepsBestTargetAndStart` (U-11, R-210), Hard: wall until 1,000, brick from 1,100 and a tap: best 83, and `state.value.failures` 1 (E-38). `run` cancelled, a new one with exact from 3,000: best is still 83, `share` 0.90, `failures` still 1. Tap at 4,100: found. Today the second `run` sets a new starting scene after its first second, and the tap gives `SAME_SCENE`.
- `theScreenHearsTenTimesASecond` (Q-08, R-302): 30 pictures a second for 3 s, each other than the last: at most 31 values of `reading`. With a steady picture the result is there in the very picture that completes the 1.5 s. Today: 90 values.
- `noPictureIsLeftBehind` (R-005): after `run` has ended, the engine's `lockIn()` is `NoFrame`, and a late `send` changes nothing. Today it grades the old picture.
- `aCameraWithoutPicturesIsReported`, guard: no picture at all, and a `start` that never returns: `CameraStalledException` after 6 s at the latest, `stopped` is true. `failOnStart`: `run` throws that exception.
- `slowStorageDoesNotHoldUpTheHunt` (E-52, R-307): `pickTarget` with a history that never comes returns an Easy colour after 1,000 ms. Today it waits for ever. And `StatsChallengeServices` with a `StatsDao` whose `colors()` blocks its thread: `withTimeoutOrNull(200) { colorHistory() }` is back within 2 s of real time. That R-307's other sentences still hold is guarded by `PaletteAndHuntTest`.
- `aHuntIsStoredOnceWhenItIsOver` (R-307): nothing while it only left the screen; once after `markReported()`, and not again when the ring ends; once when another challenge is in the step; once when the ring ends. Today: each time the screen is left.
- `noCodeCanKeepAPicture` (R-005), guard: no Kotlin file in `camera/` and `ui/` under `app/src/main/kotlin/com/ultimatealarm/app/` contains `ImageCapture(`, `ImageCapture.Builder`, `.compress(` or `FileOutputStream`. See it fail once with one of them added.

In ColorHuntScreenshotTest.kt, with `rig.show`, `taskArgs(COLOR_HUNT, …)` (T22), `HuntTask` and the fake camera:
- `turnedItGoesOnWithANewCamera` (R-210): one failed try, then `rig.recreate(Shape.TURNED)`: the same target and best try, `openCamera` was called twice, the first source is stopped. Today the best try is gone.
- `foundIsReportedOnceAndThenStored` (R-307): exact and a tap: `onDone` 1,200 ms later, not before, and stored only after it. Today it is stored first.
- `theOfferComesInABlackRoom` (R-308): equal dark pictures: no offer at 19 s, "Too dark? Do the backup challenge instead" by 22 s. Today it never comes, because nothing is redrawn.
- `aCameraThatFailsGivesTheReplacement` (R-205), guard: `failOnStart` gives `NO_CAMERA`, and never `onDone`.

In `domain/src/test/kotlin/com/ultimatealarm/domain/color/ColorHuntEngineTest.kt`: `afterAPauseThereIsNothingToLockIn`. `nearestPaletteName` there is the guard for Palette.kt.

Device: `HuntPreviewBoundsTest` gets `colorHuntPictureStaysInItsBox` (now `HuntView` with a real `PreviewView` in the slot), and `app/src/androidTest/kotlin/com/ultimatealarm/app/ScanPreviewBoundsTest.kt` the three scan tests, unchanged in what they check. Guards for ADR-033. Comment the clip in `CameraBox` out once and see the first one fail.

Check by hand, on an emulator started with `-camera-back imagefile:scene.png` ("Running the app on this Mac" in `docs/prompts/1-review.md`). This paints a picture in one colour:

    python3 - D7322B scene.png <<'E'
    import sys, zlib, struct
    rgb, path = bytes.fromhex(sys.argv[1]), sys.argv[2]
    part = lambda name, data: struct.pack('>I', len(data)) + name + data + struct.pack('>I', zlib.crc32(name + data))
    head = struct.pack('>IIBBBBB', 1280, 960, 8, 2, 0, 0, 0)
    open(path, 'wb').write(b'\x89PNG\r\n\x1a\n' + part(b'IHDR', head) + part(b'IDAT', zlib.compress((b'\0' + rgb * 1280) * 960)) + part(b'IEND', b''))
    E

1. An alarm with Color Hunt on Easy rings, scene 120A0A: "Too dark to grade", and after 20 s the offer appears by itself, although nobody touches the screen.
2. Scene B4AFAA (wall), screen off for four seconds and on again, one tap on "Lock in": a failed try. `adb shell settings put system accelerometer_rotation 0 && adb shell settings put system user_rotation 1` turns the phone: same target, same "Best so far". `adb shell cmd uimode night yes` the same.
3. Read the target's name from `adb shell uiautomator dump`, paint its hex from `Palette.kt`, screen off and on, tap the picture: found within about five seconds, and the alarm ends.
4. A chain of Color Hunt and Scan text: `adb shell dumpsys media.camera | grep -i -A1 aeLock` says ON during the hunt and OFF during the scan. If this emulator doesn't report the value, write that into the pull request; the unit test holds the order.
5. `adb shell run-as com.ultimatealarm.app.debug find . -type f` before and after a ring: no new file but those of the database and the log (R-005). `adb logcat -d -s UltimateAlarm` names no color and no pixel.

An emulator can't show a real camera adjusting its brightness, what the lock does to it, a real flash, or a dark room. That stays unproven until the final demo on a borrowed phone ("Color Hunt", steps 1 to 4 of `docs/DEMO.md`, after T58). Until then nobody can be locked out by it: every try is still graded, and the replacement and the emergency stop are there.

Documents: this brief. For T58 to collect: the two lines "(seen)"; step 4 of `docs/DEMO.md` (no flashlight button without a flash); `CameraPreviewBoundsTest` is named in `docs/ROADMAP.md` and `docs/DECISIONS.md`, and `ColorHuntUi` in `docs/STRINGS.md` and `docs/DECISIONS.md`, and both have new names now. The reasons for the measuring are in ADR-058.

Done when:
- All tests above are green, and each one that isn't called a guard was seen to fail after the second commit for the reason given.
- `hunt_start`, `hunt_wrong` and `hunt_too_dark` are the same after the last commit as after the first.
- `grep -rn "ColorHuntUi\|CameraPreviewBoundsTest" --include='*.kt' app domain` finds nothing.
- The number of inline texts in `HardcodedTextTest` hasn't grown.
- Steps 1 to 5 by hand were done, and the pull request says what each one showed.

Found on the way: (filled in by the builder)
