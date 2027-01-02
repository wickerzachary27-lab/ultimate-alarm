# T47 Registering a label or a code in the new look

Status: open · Wave: 7 · Depends on: T11, T13, T14, T18, T24, T27, T40 · Size: large

Goal: A label or code is scanned twice, once to register it and once to prove that it works, so it can't fail on the first morning. If something is in the way, the page says what and what helps.

Answers: E-29, U-05, U-47, U-79, U-118, U-119, Q-36.
Requirements: R-320 (what is stored and when), R-328, R-329, R-363 (the nearest code, the second scan, never shown in full), R-005.
Partly: of U-79 the note while registering is here, the one in the editor is T46's.

Design:
- `docs/design/screens/`: `register-text-light.png`, `register-text-dark.png`, `register-text-nothing-light.png`, `register-text-too-short-light.png`, `register-text-found-light.png`, `register-text-test-light.png`, `register-text-works-light.png`, `register-code-light.png`, `register-code-found-light.png`, `register-no-camera-light.png`, `turned-register-text-light.png`, `large-text-small-phone-register-text-light.png`, `large-text-small-phone-register-text-found-light.png`.
- `docs/design/spec.md`, "Registering". Page code: `UA.screens.register` in `docs/design/assets/code/screens-home.js`.
- ADR-069 in `docs/DECISIONS.md`: why twice, and why whole lines.

Decided here:
- (seen) The picture stands still at "Use this?" and at "It works", so the frames stay on the words they belong to. It is a copy of what the screen shows, in memory only, and it is gone with the next step.
- (seen) After the phone was turned at "Use this?" the question is still there, but over the live picture and without frames. Keeping the picture would mean writing it into Android's saved state, and camera frames are never stored or logged.
- While the question stands, nothing new is read. Today the suggestion changes under the finger.
- (seen) After "Use this" or "Scan again" nothing counts for 1.5 s. There is time to read what comes next and to point elsewhere; otherwise the same label would be back after half a second.
- (seen) If the second scan hasn't worked after 10 s: "It can’t be read again yet. Move closer, or scan another label.", with "Scan again". The design has no way back there except the X. The app goes on trying.
- A label has to reach 90 % in three pictures in a row, a code has to be the same in two. That is what the alarm asks for on Hard, so changing the difficulty later breaks nothing.
- (seen) For two or three characters: "“1L” is only 2 characters. Choose a text with at least 4 letters." The design shows only the case of one.
- (seen) For a code after 10 s: "No code found yet", "Move closer or switch on the flashlight." On a phone without a light both kinds say "turn on a light" instead.
- (seen) A camera that fails or gives no picture for 5 s: "The camera gave no picture", "Close other apps that use it, then try again.", with "Try again". The design has no picture of it.
- (seen) After a final no to the camera the button says "Open settings", as in the editor (T46).
- (seen) A long label is cut after 60 characters with "…" on this page. All of it is stored.
- (seen) "It works" confirms with a short vibration, "This text is too short" with the one for a mistake. Both are Android's own, once per step, and not again after turning.
- The X and Back give up what was scanned on every step, at "It works" too. Only "Done" takes it over.
- On a tablet and an unfolded phone the picture takes what is left, as on a phone, but the page is at most 600 dp wide (T14).

Change:

Three commits. First `RegisterScreenshotTest.kt` with pictures of today's window (`register_old_text`, `register_old_code`, `Shape.PHONE` and `Shape.SMALL`, without the permission), so that the pull request can show before and after; they go again with the third commit. Then the rules with their tests, then the page.

`app/src/main/kotlin/com/ultimatealarm/app/camera/RegistrationText.kt`: `fromBoxes` and `MAX_WORDS` go. New:

    object RegistrationText { const val MIN_CHARS: Int = 4;  fun pick(scan: TextScan): Pick? }      // null: nothing in the middle
    data class Pick(val text: String, val boxes: Set<TextBox>) { val tooShort: Boolean }            // fewer than MIN_CHARS letters and digits

- A printed line is all boxes with the same `line` and `block` (`TextBox`, T27). Boxes without a letter or digit don't count and aren't stored.
- Only lines that come at least as near to the middle as a quarter of the picture's width and height count, measured from the edge of the line, 0 if the middle lies in it. Of those, the nearest; if two are equally near, the first.
- Then its neighbours in the same block, `line` one less or one more, the nearer one first, until there are 12 letters or digits, at most three lines.
- The text is those lines in the order of `line`, the words of a line with a space between them, the lines with `\n`. `RegisteredTextMatcher` treats it as a space, so the comparison doesn't change.

`app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ScanState.kt`
- `ScanHandle` and `rememberScanPreview` go.
- What `ScanState.run` does around its rule becomes one function for both: `internal suspend fun <T> ScanSource<T>.runWatched(clock: Clock, watching: () -> Boolean, onTorch: (Boolean?) -> Unit, onScan: (T) -> Unit)`. It starts the camera and the watch side by side, throws `ScanStoppedException` only while `watching()`, follows the light (null without one), and calls `stop()` in `finally`. It runs until it is cancelled. `ScanState` behaves as before; all tests in `ScanStateTest.kt` stay green unchanged.

`app/src/main/kotlin/com/ultimatealarm/app/ui/challenge/ScanPreview.kt`: the old function with `previewView` goes. Nobody calls it any more.

`app/src/main/kotlin/com/ultimatealarm/app/ui/main/RegisterState.kt`, new, package `com.ultimatealarm.app.ui.main`. No Compose, no log.

    internal enum class RegisterStep { LOOK, NOTHING, TOO_SHORT, FOUND, TEST, STUCK, WORKS, NO_CAMERA, NO_PICTURE }
    internal data class RegisterPage(val kind: ScanKind, val step: RegisterStep = RegisterStep.LOOK,
        val found: Registered? = null,            // from FOUND on
        val short: String? = null,                // only with TOO_SHORT
        val scan: TextScan? = null, val hits: Set<TextBox> = emptySet(),      // what gets a frame, what a thick one
        val torch: Boolean? = null,               // null: this phone has no light
        val canAsk: Boolean = true)               // NO_CAMERA: false after a final no
    internal sealed interface Sight { data object Nothing : Sight;  data class TooShort(val text: String, val boxes: Set<TextBox>) : Sight;  data class Fits(val what: Registered, val boxes: Set<TextBox>) : Sight }
    internal interface Finder<S> {
        val kind: ScanKind
        val proofs: Int                                             // 3 for a label, 2 for a code
        fun boxes(scan: S): TextScan?                               // one box for each word or code
        fun look(scan: S): Sight
        fun check(scan: S, what: Registered): Set<TextBox>?         // null: this picture doesn't prove it
    }
    internal class LabelFinder : Finder<TextScan>
    internal class CodeFinder : Finder<List<CodeScan>>
    internal class RegisterState<S>(private val finder: Finder<S>, private val clock: Clock, kept: List<String> = emptyList()) {
        val page: StateFlow<RegisterPage>
        suspend fun run(source: ScanSource<S>)                      // throws like ScanState.run
        fun setTorch(on: Boolean);  fun use();  fun again();  fun broken()
        fun kept(): List<String>                                    // for rememberSaveable
    }

| Step | Goes on to | When |
|---|---|---|
| LOOK, NOTHING, TOO_SHORT | FOUND | the same label (compared after `TextNormalizer.normalize`) or the same code in three pictures in a row |
| LOOK, NOTHING | TOO_SHORT | the same short text in three pictures in a row |
| LOOK | NOTHING | 10 s since the first picture of this step |
| TOO_SHORT | LOOK | no short text for 2 s |
| FOUND | TEST, LOOK | `use()`, `again()` |
| TEST, STUCK | WORKS | `check` isn't null in `proofs` pictures in a row |
| TEST | STUCK | 10 s since the first picture of this step |
| STUCK | LOOK | `again()` |

- `use()` and `again()` do nothing in any other step, so a second tap is harmless. For 1,500 ms after either, pictures are only drawn and count for nothing.
- Frames: LOOK, TEST and STUCK everything that was read, TOO_SHORT only the short text, NOTHING none, FOUND and WORKS only what was found, as `hits`.
- `LabelFinder.check`: `RegisteredTextMatcher.bestSimilarity(label, scan.text)` is at least `DifficultyPresets.ocr(Difficulty.HARD).similarity`; the boxes are those whose words all stand in the label. `CodeFinder.look`: the code whose box is nearest the middle of the picture, 0 if the middle lies in it, a code without a box last; an empty value doesn't count. `CodeFinder.check`: `CodeMatcher.matches`.
- `run` uses `runWatched`, with `watching` false in FOUND and WORKS: those steps need no new picture. A new `run`, after the display was off or the phone was turned, goes on with the same step and begins to count anew.
- `broken()` shows NO_PICTURE until the next `run`, which goes back to the step before.
- `kept()` is empty before FOUND. From then on: the step (STUCK as TEST), then the label, or the code's value and its format as a number. A list that can't be read gives LOOK. It never holds a picture.

`app/src/main/kotlin/com/ultimatealarm/app/ui/main/RegisterRoute.kt` (T24), same signature
- `enum class ScanKind { TEXT, CODE }` moves here from `app/src/main/kotlin/com/ultimatealarm/app/ui/main/ScanRegistrationDialog.kt`, which goes.
- It draws `ChosenLookTheme { … }` (T18) around a second function of the same name, which tests use: `@Composable internal fun RegisterRoute(kind: ScanKind, onDone: (Registered?) -> Unit, clock: Clock, camera: RegisterCamera)` with `internal class RegisterCamera(val text: () -> ScanSource<TextScan>, val code: () -> ScanSource<List<CodeScan>>, val picture: @Composable (stands: Boolean, Modifier) -> Unit)`.
- The state: `rememberSaveable(saver = …) { RegisterState(…) }`, saved as `kept()`.
- The camera permission: `Permissions.isGranted(context, AppPermission.CAMERA)`, asked again with each `LifecycleResumeEffect`. Without it the page is NO_CAMERA and no camera is opened. The button as in today's window: `PermissionFlow.buttonAction`, `showRationale` and `onResult` with `rememberLauncherForActivityResult(RequestPermission())`; for OPEN_SETTINGS `SettingsPages.open(context, AppPermission.CAMERA.systemPage)` (T11).
- With it: `LifecycleOwner.repeatOnLifecycle(STARTED) { state.run(…) }`, started anew by "Try again". Any exception but a `CancellationException`: the log line `"REGISTER"`, `"stopped: <reason>"` or `"camera unavailable: <class name>"`, and `state.broken()`. Nothing that was read ever stands in the log.
- The real picture is one remembered `PreviewView` (`FILL_CENTER`). While `stands`, its copy covers it: `previewView.bitmap`, taken two frames (`withFrameNanos`) after the step began, because the box gets a new height when the buttons come, and drawn to fill the box. It is held in a plain `remember`, never in `rememberSaveable`, and dropped as soon as `stands` is false. If `bitmap` is null, the live picture stays.
- `BackHandler` and the X: `onDone(null)`. "Done": `onDone(found)`. After the first call nothing is passed on any more.
- `rememberFeedback()` (T14): `confirm()` when the step turns into WORKS, `reject()` when it turns into TOO_SHORT; the last step is kept in `rememberSaveable`, so that turning doesn't repeat it.

`app/src/main/kotlin/com/ultimatealarm/app/ui/main/RegisterScreen.kt`, new: `@Composable internal fun RegisterScreen(page: RegisterPage, actions: RegisterActions, picture: @Composable (Modifier) -> Unit)`, with `internal class RegisterActions(val onUse: () -> Unit, val onAgain: () -> Unit, val onDone: () -> Unit, val onClose: () -> Unit, val onAllow: () -> Unit, val onRetry: () -> Unit, val onTorch: (Boolean) -> Unit)` and `internal object RegisterTags { const val PICTURE = "register_picture"; const val MESSAGE = "register_message" }`.
- `LookPage(title, onBack = onClose, closes = true, wide = WideShape.FULL_HEIGHT, …)` (T14), the buttons in `bottom`:

| Window | Picture | Scrolls |
|---|---|---|
| wide | `stage`: left, over the full height | the message |
| upright | in the content with `weight(1f)`, margin 16 | nothing (`scroll = null`) |
| upright with `Look.window.bigText` | 200 dp high, margin 16 | picture and message, above the buttons |
| upright and `Look.window.low` (split screen) | 160 dp high, margin 16 | picture and message |

- Picture: `ScanPreview(picture, page.scan, modifier, page.hits, tick = page.step == WORKS)` (T40), and as its sibling over the lower right corner, 12 dp from the edges, `FlashlightButton` (T26), if `page.torch` isn't null.
- NO_CAMERA and NO_PICTURE: in its place a box with corner 20, a 2 dp line in `edge`, at least 160 dp high, `icon_camera` at 72 dp in the middle, hidden from the screen reader. No flashlight.
- Message: 16 dp above, 10 below, margin 16; upright without `bigText` and not `low` at least 118 dp high, so that the picture doesn't jump between steps. Heading in `text24`, before it at 28 dp `icon_hint` (NOTHING, TOO_SHORT, NO_PICTURE) or `icon_check` (WORKS), gap 10; 4 dp below it the text in `text16Bold`. Heading and text are one node and one polite live region.
- Buttons: `MainButton` and `SecondButton(tall = true)` (T13), one below the other.

`app/src/main/res/values/strings_register.xml`, new. `%1$s` of a label is `register_quoted` with `oneLine(label)` (T27), cut after 60 characters; of a code it is `codeName(resources, code)` (T27).

| Step | Heading | Text | Buttons |
|---|---|---|---|
| title | "Your own label" · "Your own code" | | the X, "Close" (T14) |
| LOOK, label | "Point at a printed label" | "Choose something far from your bed. Reads Latin letters and numbers only." | |
| LOOK, code | "Point at a barcode or QR code" | "Choose one far from your bed, for example in the kitchen." | |
| NOTHING, label | "No text found yet" | "Reads Latin letters and numbers only. Move closer or switch on the flashlight." Without a light: "Reads Latin letters and numbers only. Move closer or turn on a light." | |
| NOTHING, code | "No code found yet" | "Move closer or switch on the flashlight." Without a light: "Move closer or turn on a light." | |
| TOO_SHORT | "This text is too short" | "“%1$s” is only one character. Choose a text with at least 4 letters." From two on: "“%1$s” is only %2$d characters. Choose a text with at least 4 letters." Letters and digits are counted. | |
| FOUND | "Use this?" | "%1$s" | "Use this", "Scan again" |
| TEST | "Scan it once more" | "So you know it works in the morning: %1$s" | |
| STUCK | "Scan it once more" | "It can’t be read again yet. Move closer, or scan another label." · "… another code." | "Scan again" (second) |
| WORKS | "It works" | "%1$s is what you scan in the morning." | "Done" |
| NO_CAMERA | "The camera isn’t allowed" | "It’s needed to read your label. Pictures are never saved." · "… your code. …" | "Allow camera", or "Open settings" |
| NO_PICTURE | "The camera gave no picture" | "Close other apps that use it, then try again." | "Try again" |

Names: `register_title_…`, then `register_<step>` for the heading and `register_<step>_text` for the text, with `_label`, `_code`, `_dark` (without a light), `_one` and `_some` where there are two; the buttons `register_use`, `register_again`, `register_done`, `register_allow`, `register_settings`, `register_retry`; `register_quoted` "“%1$s”".

What comes in between: turning, unfolding, dark mode, large text, and Android closing the app in the background keep the step and what was found (R-329); before "Use this?" the search starts again. Display off and on: the same step. An alarm that rings in the meantime takes the camera; afterwards the page goes on. The permission taken away in the settings: Android ends the app, and the page comes back with "The camera isn’t allowed" and, once it is allowed, at its step. Before the first unlock the app's pages can't be opened.

Provides:
- Nothing new for others. `RegisterRoute(kind, onDone)`, `ScanKind` and `Registered` keep their names and their package (T24). The editor's "Scan a label" and "Scan a code" are T46's, in this same wave; until both are merged, today's buttons open the new page.
- Stored: `Alarm.registeredText` holds the printed lines joined by `\n`, `Alarm.registeredCode` value and format as before. No new column, no new version of the database or of the backup. Whoever shows a label uses `oneLine`.

Leave alone:
- `app/src/test/kotlin/com/ultimatealarm/app/ui/challenge/ScanStateTest.kt` and `TextScanTask.kt`: T51 changes them in this wave. Everything this task tests on its own stands in `RegisterStateTest.kt`, with a fake camera of its own.
- How the alarm compares: `domain/src/main/kotlin/com/ultimatealarm/domain/ocr/TextMatching.kt`.
- `PermissionAction.labelFor` in `app/src/main/kotlin/com/ultimatealarm/app/core/PermissionFlow.kt` has no caller left afterwards. T58 takes it out.

Tests first. Each one fails until the new code is there, for the reason given, unless it is called a guard. Give new names a body first that does what today's window did.

`app/src/test/kotlin/com/ultimatealarm/app/camera/RegistrationTextTest.kt`. A picture of 720 × 1280, its middle at (360, 640). A helper sets lines one below the other in one block: 40 high, one every 60, each letter 18 wide, 14 between words, centred at x = 360.
- `wholeLinesAreKept` (E-29, R-320): "Ingredients: water, sugar, salt", "May contain nuts and milk", "Store in a cool dry place", "Shake well before use", "Made in Spain", the first at y = 500: "Store in a cool dry place", and `bestSimilarity` with the whole label is 1.0. Today: "nuts a cool dry well before", 0.52.
- `aShortLineTakesItsNeighbour`: "MILK" at y = 590, "WHOLE 1 LITRE" below: "MILK\nWHOLE 1 LITRE". "FRESH" in the same block at 710: not taken. Today: "MILK WHOLE 1 LITRE FRESH".
- `atMostThreeLines`: "A1", "B2", "C3", "D4" from y = 560: "A1\nB2\nC3".
- `neverFromAnotherBlock`: "MILK" with "FRESH" below it in a block of its own: "MILK".
- `onlyTheMiddleCounts`, guard, was `nothingCentral`: a word at (0, 0) and an empty list: null.
- `tooLittleTextIsTooShort` (U-119, R-328), was `tooLittleTextIsNotRegistered`: "A", and "1L" with "-": `tooShort`, with that text. "MILK": not. Today: null, as if there were nothing.
- `aLineBreakCountsAsASpace`, guard (ADR-069, R-320): `bestSimilarity("MILK\nWHOLE 1 LITRE", "MILK WHOLE 1 LITRE")` and the other way round are 1.0, so labels from before stay valid.
- `takesCentralWordsInReadingOrder` and `capsWordCountKeepingTheNearest` go: the words they expect are no longer chosen.

`app/src/test/kotlin/com/ultimatealarm/app/ui/main/RegisterStateTest.kt`, plain JUnit with `runTest`; the clock shows the test's virtual time. A private fake `ScanSource` gives a picture every 200 ms, the first at 0.
- `aLabelIsScannedTwice` (R-320): "MILK" / "WHOLE 1 LITRE": LOOK at 200, FOUND at 400 with "MILK\nWHOLE 1 LITRE". `use()`; the reader gives "MILK WH0LE I LITRE FRESH" (0.889) for 5 s: TEST. Then "MILK WH0LE 1 LITRE FRESH" (0.944): WORKS with the third picture, not with the second. Today: one look is enough.
- `theQuestionStandsStill` (U-47): FOUND, then 20 pictures of another label: `page` is the same object content as before. Today: the suggestion changes.
- `anotherTextStartsTheCountAgain`: A, A, B, A, A: LOOK; one more A: FOUND. "MILK" and "Milk" count as the same.
- `nothingForTenSeconds` (R-328, U-79): empty pictures: LOOK at 9,800, NOTHING at 10,000, no frames. Then a label: FOUND with the third picture. The same for codes.
- `tooShortSaysSo` (U-119, R-328): "1": TOO_SHORT at 400, `short` "1", one frame. Gone from 600 on: still TOO_SHORT at 2,200, LOOK at 2,400.
- `theCodeInTheMiddleCounts` (U-47, R-363): two codes, the second nearer to the middle: the second. A code without a box beside one with a box: the one with the box. Today: the first.
- `aCodeHasToBeTheSame` (R-363): in TEST the same value in another format, and another value: 5 s TEST. The same one in two pictures: WORKS. In one picture, then none, then one: TEST.
- `aTapGivesTimeToRead`: `use()` at 600, the label still in every picture: TEST at 2,400, WORKS at 2,600 (2,200, 2,400 and 2,600 count). `again()`: FOUND not before three pictures after 1,500 ms.
- `itCanBeScannedAgain`: TEST without the label: STUCK 10 s after the first picture. The label again: WORKS. In another run `again()` in STUCK: LOOK, `found` null.
- `aSecondTapDoesNothing`: `use()` twice; `use()` in LOOK and WORKS; `again()` in TEST and WORKS: no change.
- `theStepIsKept` (R-329): a second `RegisterState` from `kept()`: FOUND, TEST and WORKS with the same `found`, for a label with a line break and for a code; STUCK as TEST; LOOK, NOTHING and TOO_SHORT as LOOK. `listOf("FOUND")` and `listOf("X", "Y")`: LOOK.
- `onlyWordsAreKept`, guard (R-005): `kept()` holds only what was found, in every step. Nothing else of this page outlives it.
- `aCameraThatFails` (R-328): `start` throws: `run` throws, `broken()`: NO_PICTURE; a new `run`: the step before. Pictures stop in LOOK: `ScanStoppedException` within 6 s. They stop in FOUND or WORKS: nothing for a minute.
- `theCameraIsGivenBack`: `run` cancelled in each step: the fake's `stopped` is true.

`app/src/test/kotlin/com/ultimatealarm/app/ui/main/RegisterScreenshotTest.kt`, `ScreenRig(checkAccessibility = true)` (T09), `LookTheme(LookSet.DAYBREAK, LookGround.LIGHT)` unless another is named. The picture is a painted box: light grey with "MILK", "WHOLE 1 LITRE", "FRESH", or with black bars.

| Picture | Shapes | Compare with |
|---|---|---|
| `register_look` | ALL | `register-text-light`, `large-text-small-phone-register-text-light` |
| `register_look_dark` (`LookGround.DARK`) | PHONE | `register-text-dark` |
| `register_nothing`, `register_short`, `register_test`, `register_works` | PHONE | `register-text-nothing-light`, `…-too-short-light`, `…-test-light`, `…-works-light` |
| `register_found` | PHONE, SMALL, TURNED | `register-text-found-light`, `large-text-…-found-light`, `turned-register-text-light` |
| `register_code_look`, `register_code_found`, `register_code_no_camera` | PHONE | `register-code-light`, `register-code-found-light`, `register-no-camera-light` |
| `register_stuck`, `register_no_picture` | PHONE | no design picture |
| `register_found_cobalt`, `register_found_graphite` | PHONE | only colours differ |

- `everyStepSaysWhatToDo` (R-328): each row of the table, for both kinds: heading, text and exactly those buttons, each of which calls its own action once. With `torch = null` the two texts without a light.
- `nothingLiesOnTopOfSomethingElse` (U-05, Q-36): `Shape.ALL`, `Shape("half", 411, 450)` and `Shape("narrow", 320, 640, fontScale = 2f)`, each with LOOK, FOUND and WORKS: title, picture, message and buttons don't overlap. The buttons lie in the window in full, at least 48 dp high. The picture is at least 200 dp high in PHONE, TURNED, UNFOLDED and TABLET; elsewhere picture and message can be scrolled to. Today: turned, both buttons have a height of 0.
- `theFlashlightIsThere` (U-118): a switch "Flashlight", on or off as `torch` says, within the picture and at least 48 dp; none with null and with NO_CAMERA. Today: there is none.
- `aCodeIsNeverShownInFull` (R-363): a QR code "WIFI:S:home;P:secret12;;": in every step the texts of the semantics tree together don't contain "secret" or "WIFI"; "QR code ending in 12;;" is there from FOUND on. Today: up to 40 characters.
- `whatWasFoundIsFramed`: FOUND: thick frames and no ✓. WORKS: one ✓. LOOK: thin frames.
- `aLongLabelIsCut`: 90 characters: 60 and "…"; a label with a line break stands on the page with a space.
- `theMessageIsSaidOnce`: MESSAGE is a polite live region and one node; 20 new pictures in LOOK leave its text as it is.
- `withoutThePermission` (R-328): `RegisterRoute` without `CAMERA`: "Allow camera", and the fake camera was never started. After `PermissionFlow.onResult(context, CAMERA, granted = false, rationaleBefore = true)`: "Open settings", and a tap starts `ACTION_APPLICATION_DETAILS_SETTINGS`. Granted, then `rig.away()`: the camera runs.
- `leavingEarlyGivesNothing` (R-329): the X, and Back, in LOOK, FOUND and WORKS: `onDone(null)` once. "Done" twice in a row: `onDone` once, with what was found.
- `turningKeepsTheQuestion` (R-329): the route with the fake camera until "Use this?", `rig.recreate(Shape.TURNED)`: "Use this?" with the same text, and `onDone` was never called. Today: the window starts from the beginning.
- `thePictureStandsOnlyWhileAsked`: `RegisterCamera.picture` gets `stands` true in FOUND and WORKS, false in every other step.

`app/src/androidTest/kotlin/com/ultimatealarm/app/RegisterPreviewBoundsTest.kt`, guards for ADR-033, with `PictureInItsBox` (T26): `RegisterScreen` with a real `PreviewView`, in the whole window and in a box 450 dp high: `assertShownOnlyInTheBox`, so the picture covers neither the title nor the buttons (Q-36). Comment the clip in `CameraBox` out once and see it fail. The turned page is checked without a camera in `nothingLiesOnTopOfSomethingElse`, because the rule of this test loses its content when the phone is turned.

T26's `noCodeCanKeepAPicture` in `HuntStateTest.kt` stays green: camera frames are never stored or logged (R-005).

Check by hand, on an emulator started with `-camera-back imagefile:<picture.png>` ("Running the app on this Mac" in `docs/prompts/1-review.md`): 1280 × 960, white, large black print around 360 × 480. Four files: a label "MILK", "WHOLE 1 LITRE", "FRESH"; one with five lines of smaller print; one with two barcodes, one of them in the middle; an empty one. The file is read again each time the camera opens: display off for four seconds, then on.
1. Editor, Scan text, your own label: "Use this?" comes, the frames lie on the words. Now put the empty file in place, display off and on: the picture with the label still stands there. "Use this": now the empty one is seen, and after 10 s "Scan again".
2. The label again: "It works", "Done". The editor shows it. Save, ring it now: the match is at least 90 %.
3. The same with five lines. Then the barcodes: the one in the middle, by its last four characters.
4. Turn the phone at each step, and switch dark mode: the step stays.
5. `adb shell settings put system font_scale 2.0`: everything can be reached. Back to 1.0. Then the app in split screen.
6. An alarm with a label: open its scan, go as far as "It works", then the X: the old label is still there.
7. `adb shell pm revoke com.ultimatealarm.app.debug android.permission.CAMERA`, open the page again: "The camera isn’t allowed". Refuse twice: "Open settings", allow it there, come back: the picture is there.
8. `adb shell run-as com.ultimatealarm.app.debug find . -type f` before and after a scan: no new file but those of the database and the log. `adb logcat -d -s UltimateAlarm | grep -i "milk\|litre"` finds nothing (R-005).

What an emulator can't show: reading a round bottle, small print or a shiny label by hand, whether the frames still fit when the hand shakes, a real flash, the two vibrations, and how it sounds with TalkBack. The owner has no Android phone. Point 3 under "For the borrowed phone" in `docs/plan/plan.md` is exactly this: register a real label and a real code, then solve them; the rest is looked at in the final demo after T58. Until then a label that can't be matched traps nobody, because the alarm offers another challenge after two minutes.

Documents: this brief. In the pull request, for T58 to collect: the text of ADR-076, "How the picture stands still while the app asks “Use this?”": a copy from `PreviewView.getBitmap()` lies over the live picture, in memory, until the next step; what was measured (how long the copy takes, whether the frames fit); turned down: releasing the camera (the preview can turn black, and the next step waits for it to start) and letting the frames follow the live picture (the design says it stops). Also the lines "(seen)", the two sections on registering in `docs/DEMO.md`, and `labelFor`.

Done when:
- All tests above are green, and each one that isn't called a guard was seen to fail for its own reason.
- The pull request shows today's window beside the new page, and every new picture beside its design picture. Every difference is named: the buttons are 68 dp high instead of 60 (T13), the picture of a turned phone at most 400 dp wide instead of 420 (T14).
- `grep -rn "ScanRegistrationDialog\|rememberScanPreview\|ScanHandle\|fromBoxes" app/src` finds nothing.
- `git diff origin/main...HEAD -- app/src/test/kotlin/com/ultimatealarm/app/ui/challenge domain/src/main` is empty.
- Steps 1 to 8 by hand were done, and the pull request says what each one showed.

Found on the way: (filled in by the builder)
