# T27 Scan text and QR: camera and rules apart from the drawing

Status: open · Wave: 4 · Depends on: T10, T22 · Size: medium

Goal: Scanning goes on where it was when the phone is turned or unfolded: the same word to find, the same best match. The app's own words on the screen never count. Otherwise the screens look as before; T40 draws them anew.

Answers: E-75.
Requirements: R-210 for scanning, R-324, R-005.
Partly:
- A-02: scanning now reports real progress; the last old screens are T38.
- A-09: the scan's clock and camera come from outside here; the movement sensors are T38, the ringing screen's clock is T16.
- A-10, U-11, U-88: scanning here, Color Hunt in T26, movement in T38.
- R-324: here the texts of the scan itself, the rule, the alarm's name and the clock come from where the screen takes them. The texts of the frame around it stand in a list by hand until T40 reads them from their files, because T25 makes those files in this same wave.

Design: none. No picture has to match yet.

Decided here:
- The rules live in `ScanState`, which `ChallengeRun` keeps (T22). The camera is handed in with each `run(source)`, because what the ring keeps may hold no Activity, no View and no camera.
- Each time the screen comes back there is a new camera and a new reader. Today one camera lives as long as the screen and CameraX pauses it; a second way to start would be a second way to fail.
- If the camera gives pictures but the reader fails ten times in a row, the reason is `CANT_SCAN`, not `NO_PICTURE`. T43 has a sentence of its own for it.
- A word is the app's own if it stands in any of its texts, in any place. So "camera" and "text" on a package don't count any more. A test makes sure that enough is left to find.
- (seen) A number directly before "min", "minute", "minutes", "s", "second", "seconds" or "left" never counts in a word hunt, on a package neither: "Bake 12 min" doesn't solve the digit 1, but "75 ml" solves the 7. The ringing screen itself shows such numbers ("Snooze 10 min", "10 left", "in 15 min", "42 s"), and they change while it rings, so no list of own words could hold them.
- Placeholders in the texts ("%1$s") are taken out before the words are collected. Otherwise the single characters "1" and "s" would count as the app's own.
- (seen) The flashlight button's words follow the light itself and not the last tap. After the display was off, the light is off and the button says so.
- (seen) Once T40, T46 and T47 name a code, it is "Barcode ending in 3457" or "QR code ending in k9Zp". A code of four characters or fewer is only "Barcode" or "QR code", because it must never stand there in full: a QR code can hold a password.
- The offer "Can't scan it? …" comes after 60 s, as today. T40 makes it 2 minutes.

Change:

Three commits. The first two change nothing for the person.

1. **The drawing alone, with pictures of today.** `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ScanChallenges.kt` is split into `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/TextScanTask.kt` and `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/CodeScanTask.kt`; what both share goes into `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ScanState.kt`. What `OcrUi` and `CodeUi` draw becomes `TextScanView` and `CodeScanView`, which take plain values and the picture as a slot. Record the pictures.
2. **The new names below, still doing what the old code did:** `ScanState` made with `remember`, the old list of own words, `torch` after the tap. Now the tests compile, and those not called a guard fail. "Today" in the list of tests means this commit.
3. **The repairs,** until they pass.

`app/src/main/kotlin/com/ultimatealarm/app/camera/ScanCamera.kt`
- `TextBox` gets `line` and `block`, `CodeScan` gets its place in the picture, `interface ScanSource<T>` with `TextSource` and `CodeSource` is new (see "Provides"). Both sources are `ScanCamera` with its scanner; `stop()` turns the light off, unbinds, and closes the reader; a second call does nothing.
- `TextFrameScanner` counts `line` and `block` through the whole picture, from 0, in the order the reader gives them. `boxes` keeps today's order.
- `CodeFrameScanner` fills `box` from `boundingBox` and the picture's size, width and height swapped as `TextFrameScanner` does for a turned picture.
- `torchOn` follows `cameraInfo.torchState`, observed from the end of `start` until `stop`.
- `ScanCamera`, `FrameScanner`, `TextFrameScanner`, `CodeFrameScanner` and `TextScan` keep name and parameters. Each picture is closed as soon as it has been read. There is still no `ImageCapture`, and no line in the log says what was read (R-005).

`ScanState.kt`. `ScanState` and the rules write nothing to `LocalLog`; the screens do, and only the name of an error.
- `run(source)` starts the watch and the camera side by side in one `coroutineScope`, because `start` itself can hang. The watch makes a new `CameraWatchdog(clock.millis())`, gets each `onAnalysis(ok)`, and looks every `CHECK_INTERVAL_MS`: `isFailing()` throws `ScanStoppedException(CANT_SCAN)`, `STALLED` throws `ScanStoppedException(NO_PICTURE)`. In `finally`: `source.stop()`, and the count of pictures in a row starts over.
- It returns when something was found, and at once if it already was. Scans that arrive after that, or after `run` has ended, are ignored.
- Each scan goes to `rule.read(scan)`. What comes back with `settled = true` ends it: `done`, `succeeded()`.
- `best` and `share` only rise. `offer` turns true 60 s after the first `run` began and stays.
- `ScanHandle` and `rememberScanPreview` stand here unchanged, only for `ScanRegistrationDialog`; `ScanControls` goes, because its two buttons are drawn in the two views now. T47 deletes both while T51 changes ScanStateTest.kt in the same wave, so **no test uses them**; say so in a comment above them.

The three rules, in the same file:
- `WordScanRule`: first it takes the numbers of a time out of what was read: in `TextNormalizer.normalize(scan.text)` each number of its own that stands directly before one of the words min, minute, minutes, s, second, seconds, left, with a space between them or written together ("10min", "42s"). The word itself stays. Then `WordHunt.findMatches(rule, <that text>, ownWords())` (T10) into `StabilityTracker(3, awake)`. `Words` below names only what is left in that text. Fits: `Word(tracker.leading ?: first match, settled)`, and the hits are the boxes whose words contain it. Nothing fits: `Words`, up to four different words that aren't the app's own, nearest to the middle of the picture first. No words: `Nothing`.
- `LabelScanRule`: `RegisteredTextMatcher.bestSimilarity(label, scan.text)`. It fits when that value is at least `needPercent / 100.0`; compare the exact value, not the rounded one. `StabilityTracker(3, awake)` with one key.
- `CodeScanRule`: `CodeMatcher.matches` for any of the codes, `StabilityTracker(2, awake)`. Codes but not the right one: `OtherCode`.
- The numbers 3 and the needed similarity come from `DifficultyPresets.ocr(args.difficulty)`, as today.

`TextScanTask.kt`, `CodeScanTask.kt`. Both stay in `RingingTheme` until T40.
- `TextScanTask(args)` makes the `PreviewView` (`FILL_CENTER`) and calls a second function of the same name, which tests use: `@Composable internal fun TextScanTask(args: TaskArgs, clock: Clock, openCamera: () -> ScanSource<TextScan>, picture: @Composable (ScanReading) -> Unit)`. The real picture is today's `ScanPreview(previewView, it.scan) { box -> box in it.hits }`. `CodeScanTask` the same with `List<CodeScan>` and `ScanPreview(previewView, null)`.
- The state: `args.run.challenge(args.step, OCR) { ScanState(rule, clock) }`, for a code `QR_BARCODE`. The word rule comes from `WordHunt.rule(args.difficulty, args.run.random)`. After a rebuild the screen takes the rule's words from the kept state.
- The camera: `LocalLifecycleOwner.current.repeatOnLifecycle(STARTED) { state.run(openCamera()) }`. `ScanStoppedException` → log line `"OCR"` or `"CODE"`, `"stopped: <reason>"`, and `args.onUseReplacement(it.reason)`. Any other exception → `"camera unavailable: <class name>"` and `NO_CAMERA`. A `CancellationException` goes through.
- `FinishWhenSolved(args, state)` (T22).
- Touches: the box around the picture keeps `reportsTouch(stringResource(R.string.camera_start)) { args.onInteract() }`, the rest `reportsTouch { args.onInteract() }` (T10). The flashlight calls `args.onInteract()` first. What the camera reads never does.
- `reading.tapFirst` shows `camera_tap_first` "Tap the picture first" (T10) in place of "Hold steady…".
- `CodeScanTask` without a code calls `args.onUseReplacement(NO_CODE)`, as today. A missing label still gives a word hunt, as today; T41 changes that in the resolver.
- `OWN_TEXTS` and `ownWords` in TextScanTask.kt: see "Provides". `also` is the alarm's name, the rule's words, and the time as `Times.of(context, clock).at(clock.instant())` gives it (`text` and `half`, T07). `ownWords` is asked anew for each scan, because the minute changes. The kept rule may only hold the application's resources.
- `private val RINGING_WORDS` beside it: the words of the frame that aren't in a file this task may rely on. Put in every text that `RingingScreen.kt` and `ChallengeHost.kt` can show on the day you build, and these of T25: "Alarm ringing", "Snooze", "solve first", "Hold 3 s for emergency stop", "Emergency stop", "min", "of", "done", "Do", "instead", and the names of all eight challenges. T40 cuts the list down to what still stands in code then, and T51 deletes it.

`app/src/main/res/values/strings_scan.xml`, new, with today's texts:

| Name | Text |
|---|---|
| `scan_title_label` | "Scan the text you registered" |
| `scan_label` | "“%1$s”" |
| `scan_best` | "Best match %1$d %% · need %2$d %%" |
| `scan_hold` | "Hold steady…" |
| `scan_hint_word` | "Point the camera at printed text." |
| `scan_seeing` | "Seeing: %1$s" |
| `scan_seeing_none` | "Seeing: no text" |
| `scan_title_code` | "Scan your code" |
| `scan_hint_code` | "Point the camera at the code you registered." |
| `scan_got` | "Got it — hold steady…" |
| `scan_other_code` | "That's a different code." |
| `scan_light_off` | "Flashlight off" |
| `scan_light_on` | "Too dark? Flashlight on" |
| `scan_offer` | "Can't scan it? Do the backup challenge instead" |
| `scan_code_bar`, `scan_code_qr` | "Barcode ending in %1$s", "QR code ending in %1$s" |
| `scan_code_bar_short`, `scan_code_qr_short` | "Barcode", "QR code" |

`domain/src/main/kotlin/com/ultimatealarm/domain/ocr/TextMatching.kt`: new `fun oneLine(label: String): String`: each run of white space, line breaks too, becomes one space; the ends are trimmed. The comparison itself doesn't change.

Deleted: `ScanChallenges.kt`.

What comes in between: turning, unfolding, dark mode, and the display going off and on end `run` and start a new one with the same state; the count of pictures in a row starts over, best match and rule stay. A second tap on the flashlight switches it back. Another alarm or a snooze is a new ring with a new word. After a killed process the rescued ring draws a new word. Without the camera permission and before the first unlock no scan runs, as today.

Provides:

Package `com.ultimatealarm.app.camera` (T40, T47):

    data class TextBox(val text: String, val left: Float, val top: Float, val right: Float, val bottom: Float, val line: Int = 0, val block: Int = 0)
    data class CodeScan(val value: String, val format: Int, val box: TextBox? = null, val imageWidth: Int = 0, val imageHeight: Int = 0)
    interface ScanSource<T> {
        val hasFlash: Boolean                 // false until start() has returned
        val torchOn: StateFlow<Boolean>       // what the light really does
        val lastFrameAt: Long                 // wall time in ms of the latest picture, 0 before the first
        suspend fun start(onScan: (T) -> Unit, onAnalysis: (ok: Boolean) -> Unit)      // main thread, both callbacks too; throws without a usable back camera
        fun setTorch(on: Boolean)
        fun stop()
    }
    class TextSource(context: Context, owner: LifecycleOwner, preview: Preview.SurfaceProvider) : ScanSource<TextScan>
    class CodeSource(context: Context, owner: LifecycleOwner, preview: Preview.SurfaceProvider) : ScanSource<List<CodeScan>>

Words with the same `line` are one printed line; lines with the same `block` belong together. `CodeScan.box` is in the same upright picture coordinates as `TextBox`; its `text` is empty.

Package `com.ultimatealarm.app.ui.challenge` (T40, T47):

    class ScanState<T>(val rule: ScanRule<T>, clock: java.time.Clock) : Challenge {
        val reading: StateFlow<ScanReading>
        suspend fun run(source: ScanSource<T>)
        fun setTorch(on: Boolean)
    }
    interface ScanRule<T> {
        fun read(scan: T): Read               // one picture in, what it means out
        fun startOver()                       // the count of pictures in a row, not the best match
    }
    data class Read(val found: Found, val scan: TextScan?, val hits: Set<TextBox> = emptySet())      // for codes `scan` has one box for each code
    class WordScanRule(val rule: WordRule, ownWords: () -> List<String>, awake: AwakeRule) : ScanRule<TextScan>
    class LabelScanRule(val label: String, val needPercent: Int, awake: AwakeRule) : ScanRule<TextScan>
    class CodeScanRule(val code: RegisteredCode, awake: AwakeRule) : ScanRule<List<CodeScan>>
    data class ScanReading(
        val scan: TextScan? = null, val hits: Set<TextBox> = emptySet(), val found: Found = Found.Nothing,
        val best: Int = 0,                    // own label: the best match so far, whole percent, rounded down
        val tapFirst: Boolean = false,        // something fits, but nobody has shown that they are there (T10)
        val torch: Boolean? = null,           // null: this phone has no light
        val offer: Boolean = false, val done: Boolean = false)
    sealed interface Found {
        data object Nothing : Found
        data class Words(val words: List<String>) : Found                                    // none fits; up to four
        data class Word(val word: String, val settled: Boolean) : Found
        data class Label(val match: Int, val need: Int, val settled: Boolean) : Found        // of this picture
        data object OtherCode : Found
        data class Code(val settled: Boolean) : Found
    }
    class ScanStoppedException(val reason: ReplacementReason) : Exception                    // NO_PICTURE or CANT_SCAN
    @Composable fun TextScanTask(args: TaskArgs);   @Composable fun CodeScanTask(args: TaskArgs)      // from T22, now in files of their own
    internal val OWN_TEXTS: List<Int>         // TextScanTask.kt: R.string and R.plurals ids of every text that can be on the screen while words are looked for
    internal fun ownWords(res: Resources, also: List<String>): List<String>                  // those texts without placeholders, a plural for 1 and for 2, and `also`
    fun codeName(res: Resources, code: RegisteredCode): String                               // CodeScanTask.kt (T40, T46, T47)

- `share`: word and code 0, then 1 when found. Own label: best ÷ need, at most 1.
- `codeName`: the last four characters; "QR code" for `Barcode.FORMAT_QR_CODE`, "Barcode" for everything else. Whoever shows a code calls it. The content of a code is never shown or logged beyond that.
- `oneLine` (package `com.ultimatealarm.domain.ocr`): from T47 on `Alarm.registeredText` can hold line breaks, and whoever shows it calls `oneLine` (T40, T46, T47).
- **Whoever puts a new text on the ringing screen that can show during Scan text adds its id to `OWN_TEXTS`** (T40, T51). `everyTextOfTheScreenIsListed` in ScanStateTest.kt has a list of resource files, `FILES`, and fails if one of their texts is missing. Here it is `strings_scan.xml` alone: T26 adds a text to `strings_camera.xml` in this same wave.

For tests, in `app/src/test/kotlin/com/ultimatealarm/app/ui/challenge/ScanStateTest.kt` (T40): `internal class FakeScanSource<T>(override val hasFlash: Boolean = true, val failOnStart: Exception? = null, val torchWorks: Boolean = true) : ScanSource<T>` with `fun send(scan: T)`, `fun failRead()`, `val stopped: Boolean`. Every other helper in this file is private or has "scan" in its name, because T26 adds helpers to the same package in this wave.

Leave alone:
- `app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ScanPreview.kt`: T40. `app/src/main/kotlin/com/ultimatealarm/app/ui/main/ScanRegistrationDialog.kt` and `RegistrationText.kt`: T47; they must go on working unchanged.
- `CameraParts.kt`, `strings_camera.xml` and the split of `CameraPreviewBoundsTest.kt`: T26, in the same wave.
- `RegisteredTextMatcher` and `TextNormalizer`: a label that was registered years ago must go on matching.
- `ChallengeHost.kt`: the two tasks keep their names.

Tests first:

Pictures, first commit, `app/src/test/kotlin/com/ultimatealarm/app/ui/challenge/ScanScreenshotTest.kt`, with `ScreenRig` (T07) in `RingingTheme`; the picture is today's `ScanPreview` with a `PreviewView` that has no camera (black) and boxes from the test: `scan_word` ("Find a word with at least 7 letters", nothing read; also SMALL and TURNED), `scan_word_hit` (three boxes, "breakfast" fits), `scan_label` (72 %, need 85 %), `scan_code`, `scan_code_other`. Guards: neither of the next two commits may change them. T40 records them anew.

ScanStateTest.kt, `@RunWith(AndroidJUnit4::class)`, `runTest`, a clock that follows `testScheduler.currentTime`, `AwakeRule` touched unless it says otherwise:
- `everyTextOfTheScreenIsListed` (E-75, R-324): every `<string>` and `<plurals>` of the files in `FILES` is in `OWN_TEXTS`, and so is `camera_tap_first`. The test reads `src/main/res/values/` as `HardcodedTextTest` reads the code. Today the list doesn't exist.
- `theAppsOwnWordsNeverCount` (E-75, R-324): the camera sees all texts of `OWN_TEXTS` and `RINGING_WORDS` at once. Nothing fits for "at least 7 letters", "at least 9 letters", a double letter, and a start with each of the letters p, f, t, s. Today "printed", "flashlight" and "too" fit.
- `nameClockAndRuleDoNotCount` (R-324): alarm "Breakfast club", 06:30: "Breakfast" doesn't fit "at least 7 letters", "06:30" doesn't fit the digit 3, with the rule "Find a word starting with “S” and with at least 5 letters" its own word "starting" doesn't fit. At 06:31 "30" fits the digit 3. Today the name and the time fit.
- `placeholdersAreNoWords`: with the rule "digit 1" the picture "1 litre" fits, although "%1$s" and "%1$d" stand in the texts. Today it fits too, because no text with a placeholder is in the list: guard.
- `numbersOfATimeDoNotCount` (R-324): "Snooze 10 min", "wait 15 minutes", "in 1 minute", "42 s", "30 seconds", "1 second", "10 left", "10min" and "42s" fit none of the digits 1 to 5, and `Words` doesn't name the numbers. "75 ml" fits the 7, "468 g" the 4, "Snooze 10 min, 100 g" the 1, with "100". Today "10", "15", "42" and "30" fit.
- `enoughIsLeftToFind`, guard: for each difficulty 200 rules from `Random(7)`, the everyday text of `OcrTest.generatedRulesAreFindableInEverydayText` with "330 ml" and "468 g" added, and the real `ownWords`: every rule finds a word. (A single digit is always one of the app's own words, because it stands in the rule: "… the digit 4".)
- `threePicturesInARow` (R-323): "milk" twice, a picture without it, then three times: `done` only after the last. A code: two pictures. Guard for T10's rule.
- `nobodyThereNothingFound` (R-208): a fresh `AwakeRule`, the right word for 100 pictures: `tapFirst` is true, `done` false. After `touched()` the third picture ends it. Guard.
- `theBestMatchStays` (R-210): label "Organic Whole Milk", need 85; seen "organic whole" → `Label(72, 85, false)`, `best` 72, `share` 0.84 to 0.85; then "orange juice" → `best` still 72. `run` cancelled, a new one: still 72. Three pictures of "organic wh0le milk" (94 %) → found.
- `namesWhatItReads`: rule "at least 9 letters", boxes "milk" in the middle, "whole", "litre", "fresh", "eco" further and further out → `Words(milk, whole, litre, fresh)`. Today there is nothing but "no match".
- `aDifferentCode`: another payload, and the same payload with another format → `OtherCode`; no code → `Nothing`.
- `theButtonShowsTheLight`: `torchWorks = false` and `setTorch(true)`: `torch` stays false. `hasFlash = false`: null. Today it shows the tap.
- `itStopsWhenTheCameraDoes`, guard except for `CANT_SCAN`: no picture for 5 s, also when `start` never returns → `NO_PICTURE` after 6 s at the latest; ten `failRead()` with pictures coming → `CANT_SCAN` (today the same reason as no picture); `failOnStart` → that exception. `stopped` is true each time.
- `theOfferComesAfterAMinute`, guard: false at 59 s, true by 61 s, and still true after a new `run`.
- `aCodeIsNeverShownInFull` (R-363): (4006381333931, EAN_13) → "Barcode ending in 3931"; a QR code "WIFI:S:home;T:WPA;P:secret7890;;" → "QR code ending in 90;;"; "1234" as a QR code → "QR code".

In ScanScreenshotTest.kt, with `rig.show` and `taskArgs(OCR, …)` (T22):
- `turnedItLooksForTheSameWord` (R-210, U-11): `rig.recreate(Shape.TURNED)` → the same `ScanState` object in `run.challenge(0)`, the same title, `openCamera` called twice, the first source stopped. Today a new word.
- `foundIsReportedOnce`: three pictures with a fitting word → `onDone` once. Guard.
- `aCameraThatFailsGivesTheReplacement` (R-205), guard: `failOnStart` gives `NO_CAMERA`, and never `onDone`.

In `domain/src/test/kotlin/com/ultimatealarm/domain/ocr/OcrTest.kt`: `aLabelOnOneLine`: "Milk  whole\n1 litre\n" → "Milk whole 1 litre". `lineBreaksDoNotMatter`, guard for labels of T47: registered "Organic\nWhole Milk", seen "organic whole milk" → 1.0. All older cases stay as they are: they hold the labels people have registered.

Check by hand, on an emulator started with `-camera-back imagefile:<picture.png>` ("Running the app on this Mac" in `docs/prompts/1-review.md`), a picture with "MILK COFFEE BREAD 123 456 789" and "WHISTLE TOGETHER PAPER" in large black print around 360 × 480:
1. An alarm with Scan text, word hunt. Turn the phone while it rings (`adb shell settings put system accelerometer_rotation 0 && adb shell settings put system user_rotation 1`), then `adb shell cmd uimode night yes`: each time the same "Find a word …", and the picture comes back. Tap the picture: it ends.
2. An alarm with your own label: register it with today's window in the editor (it has to look and work as before), let it ring, scan it.
3. A QR code in the picture: the same.
4. Word hunt with a rule about letters: take a screenshot of the phone, put its upper half into the left 720 pixels of the camera's picture, screen off and on, tap the picture: the boxes show that it reads its own screen, and it goes on ringing for two minutes.
5. `adb shell run-as com.ultimatealarm.app.debug find . -type f` before and after: no new file but those of the database and the log. `adb logcat -d -s UltimateAlarm | grep -i "milk\|coffee"` and the content of your QR code find nothing (R-005).

An emulator reads a clean picture that doesn't move. Reading a real label by hand, in bad light and at a distance, stays unproven until point 3 under "For the borrowed phone" in `docs/plan/plan.md`. Until then the offer after 60 s and the emergency stop are the ways out.

Documents: this brief. For T58 to collect: the lines "(seen)"; `ScanChallenges.kt` is named in `docs/STRINGS.md` with its number of inline texts, which is now 0.

Done when:
- All tests above are green, and each one that isn't called a guard was seen to fail after the second commit for the reason given.
- The five pictures are the same after the last commit as after the first.
- `grep -rn "ScanChallenges\|OcrUi\|CodeUi" --include='*.kt' app domain` finds nothing.
- `git diff origin/main...HEAD -- app/src/main/kotlin/com/ultimatealarm/app/ui/main` is empty.
- Steps 1 to 5 by hand were done, and the pull request says what each one showed.

Found on the way: (filled in by the builder)
