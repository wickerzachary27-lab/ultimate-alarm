# T14 Shared parts: page, sheet, problem card, messages, and the launcher icon

Status: open · Wave: 2 · Depends on: T04, T07 · Size: medium

Goal: the app has its new icon on the home screen and in every notification: a 0 that has fallen over and a 7 that stands. Everything else here is for
later: every page gets the same frame, every question the same sheet, and whatever moves or vibrates asks one place whether it may.

Answers:
- V-06, V-19, R-147, R-171 (sheets and messages; switches, choices and opening rows are T13's), R-172, R-173.
- Partly: V-18 (the last row of the motion table comes in T58), U-64 (title and headings exist; T33, T34, T35, T41, T42 and T54 use them), A-20 (T58 deletes the old frames), V-20 (600 dp and two columns; T33 is the
  first page with them), V-05 (the light and the dark start screen; T18 gives it to the pages).
- Parts P12, P13, P14, movements M20 (the sheet half), M22, M23.

Design:
- `docs/design/spec.md`: "Type", "Space and shape", "Icons" (the launcher icon), "Shared parts", "Motion".
- `docs/design/assets/code/look.css`: `.top`, `.tap`, `.foot`, `.body`, `.cols`, `.scrim`, `.sheet`, `.snack`, `.problem`; `docs/design/assets/icons/launcher-background.svg`, `launcher-foreground.svg`, `launcher-one-colour.svg`.
- Pictures in `docs/design/screens/`: `launcher-icon.png`, `start-screen-light.png`, `start-screen-dark.png`; for the parts `list-permission-missing-light.png`, `list-low-volume-light.png`,
  `list-deleted-light.png`, `list-snoozed-switch-off-light.png`, `editor-save-changes-dark.png`, `editor-choose-challenge-light.png`, `large-text-small-phone-editor-save-changes-light.png`, `turned-nap-dark.png`.
- `docs/DECISIONS.md`: ADR-035, ADR-037, ADR-040 (its last line is about the sheet), ADR-050.

Decided here:
- **The heading of a problem card is 20 sp**, as in the "Type" table and in the pictures. One line of the table "Shared parts" may still say 24.
- **`LookPage` keeps clear of the bars, the camera hole and the keyboard itself.** If pages added insets too, they would be counted twice. A test can't see insets, so they are checked by hand.
- **The small buttons of sheet and card are drawn here**, not taken from T13, which is built at the same time. It is one private composable and one private modifier; no screen uses them.
- **The haptic rule once more inside the sheet.** A `Dialog` is a window of its own and brings Android's own feedback back, so a tap in a sheet above a ring would vibrate. `LookSheet` puts `LookTheme` around its content again, with the same
  set, ground and colours (ADR-037).
- (seen) A sheet comes up within 0.25 s and goes away at once. It is shown as long as the page calls it, so it is gone in the moment of the answer, and nobody can tap it twice while it slides away.
- (seen) While a sheet comes up, a tap beside it does nothing. Otherwise the second tap of a double tap would close what the first one opened.
- (seen) From 130 % text a problem card scrolls with the page. On a small phone it would otherwise fill the window, and nothing below it could be reached.
- (seen) The new small icon appears at once in every notification and on the tile, because all of them use `ic_alarm`. That is one picture instead of a mix over six waves.
- (seen) The start screen of the ringing screen stays dark in light mode, as today: no bright flash at night. Only the new `Theme.UltimateAlarm.Pages` has a light one.
- **A short message shows until its time is over, however often the page is drawn again.** After the phone was turned it gets its full time once more if its host lives in a view model, and doesn't vibrate a second time.
- "Undo" works until the message goes. What it undoes, and that the deletion stands if the app is killed meanwhile, is the page's job (T53).
- The time of a message follows only the two cases of R-172. Android's "Time to take action" isn't added, because then no test and no person could say how long it is.
- `BarIcons` finds out by itself: dark icons where `ink` is darker than `ground`. So a new ground needs no table.

Change (the Kotlin files are new; folder `app/src/main/kotlin/com/ultimatealarm/app/ui/look/parts/`, package `com.ultimatealarm.app.ui.look.parts`):
- **`LookPage.kt`**
  - A column over the whole window in `ground`, with the insets `WindowInsets.safeDrawing` (it includes the keyboard). `semantics { paneTitle = title }`, so that a new page is announced.
  - Bar: at least 56 dp (48 with `Look.window.low`), padding 24 left and 8 right, 8 and 8 with an arrow, gap 4. Title `text20Heavy`, with `bigText` `text16Heavy` with a line height of 1.12 em; a heading; it takes as many lines as it needs. Arrow:
    48 × 48, corner 16, `icon_back`, "Back"; with `closes` `icon_close`, "Close".
  - `notice` below the bar; with `bigText` the first item of what scrolls, if `scroll` isn't null. `snack` above `bottom`. `bottom`: padding 10 above, 16 at the sides, 8 below (low: 6, 16, 4), gap 10, on `ground`.
  - Content at most 600 dp wide, in the middle.
  - `stage` in a tall window: a small `Layout` measures the content first and gives the stage the rest of the height, at least 130 dp. With `bigText` exactly 130 dp, as the first thing that scrolls.
  - `stage` in a wide window: left, half the width, at most 400 dp, in the three shapes under "Provides".
  - `BarIcons`: finds the activity's window through `LocalContext`, sets `isAppearanceLightStatusBars` and `isAppearanceLightNavigationBars` of `WindowInsetsControllerCompat`, and gives back the old values in `onDispose`. Without an activity (a
    test, a preview) it does nothing.
- **`LookSheet.kt`**: `Dialog` with `usePlatformDefaultWidth = false` and `decorFitsSystemWindows = false`. Its window gets no dimming and no animation of its own (`DialogWindowProvider`, `setDimAmount(0f)`, `setWindowAnimations(0)`).
  - `scrim` of the colour scheme at 55 % over everything; a tap on it is `onClose`. It has no name for the screen reader, which uses Back.
  - Sheet: at the bottom, at most 560 dp wide, `ground`, `shapes.sheet`, a 2 dp line in `edge` along its top, 20 dp above the title. Highest: the window less 32 dp. Title `text24`, heading and `paneTitle`, padding 0, 24, 8. `text` and `content`: padding 0, 24, 10,
    they scroll, the buttons don't. Buttons: full width, at least 60 dp, corner 26, `text24`, gap 10, padding as in `bottom`; `main` filled, the others with an outline in `edge`.
  - `high`: window less 44 dp, with a 48 dp button `icon_close`, "Close", right of the title.
  - Comes up by its own height in 0.25 s (`FastOutSlowInEasing`); without `LocalMotion` it is there at once.
- **`ProblemCard.kt`**: margins 4, 16, 12; padding 14, 16, 16; gap 10; `shapes.card`; icon 28. Heading `text20Heavy`, sentence `text16Bold`, button 48 dp, full width, corner 18, `text16Heavy`, `main`. The card is one button for the screen reader: heading, sentence,
  button text. `onClose` is a second one: 48 dp, `icon_close`, "Close", at the top right. NEEDS_ACTION is a polite live region.
- **`LookSnack.kt`**: margins 8, 16, 0; padding 8, 8, 8, 16; at least 56 dp; gap 12; `shapes.snack`; `ink` with text and icon in `ground`; "Undo" 48 dp high, `text16Heavy`, underlined. A polite live region. The host holds the current message and
  whether it has vibrated; `LookSnack` counts its time and takes it away. `undo` is taken out of the host before it runs, so a second tap finds nothing. It appears and goes at once.
- **`Feedback.kt`**: wraps `LocalHapticFeedback`: `tick` = `SegmentTick`, `confirm` = `Confirm`, `reject` = `Reject`, `toggle` = `ToggleOn` or `ToggleOff`, `key` = `KeyboardTap`. `screenReaderOn(context)` = `AccessibilityManager.isTouchExplorationEnabled`; the composable form
  follows changes.

Resources, all in `app/src/main/res/`:
- New `values/strings_sheets.xml`: `sheets_back` "Back" · `sheets_close` "Close" · `sheets_undo` "Undo".
- New `drawable/ic_launcher_background.xml`, `drawable/ic_launcher_one_colour.xml`; `drawable/ic_launcher_foreground.xml` gets new content. Each is the SVG of the same name: 108 × 108 dp, each `transform="translate(a b) rotate(c) scale(d)"`
  one `<group>` with `translateX`, `translateY`, `rotation`, `scaleX` and `scaleY`, `fill-rule="evenodd"` becomes `android:fillType="evenOdd"`. Copy the path texts unchanged.
- `mipmap-anydpi-v26/ic_launcher.xml`: the three layers `ic_launcher_background`, `ic_launcher_foreground`, and `monochrome` `ic_launcher_one_colour`.
- `drawable/ic_alarm.xml`: keeps its name and 24 dp. Viewport 58 × 58, one group moved by −24.5 and −24.4, in it both paths of the one-colour layer in `#FFFFFFFF`. So the drawing is as large as the margins of a small icon allow.
- `values/colors.xml`: `icon_bg` and `icon_fg` go, because only the old icon used them. New: `start_ground` `#FFE3E8E9` and `<bool name="start_light">true</bool>`. New `values-night/colors.xml`: `start_ground` `#FF14181B`, `start_light` false.
- `values/themes.xml`: new style `Theme.UltimateAlarm.Pages`, parent `Theme.UltimateAlarm`: `android:windowBackground` `@color/start_ground`, `android:windowLightStatusBar` and `android:windowLightNavigationBar` (`tools:targetApi="27"`) `@bool/start_light`.
  New `values-v31/themes.xml`: the same style with the same items, plus `android:windowSplashScreenBackground` `@color/start_ground`. Android takes one file or the other, never both, so the items stand twice.
  `Theme.UltimateAlarm` stays as it is.

Provides (to T18, T21, T23, T25, T33, T34, T35, T37, T40, T41, T42, T46, T47, T49, T50, T52, T53, T55):

```kotlin
// LookPage.kt
enum class WideShape { UNDER_BAR, WITH_BARS, FULL_HEIGHT }
@Composable fun LookPage(title: String, modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null, closes: Boolean = false,              // null: no arrow (the list). closes: an X, "Close", in place of the arrow, "Back"
    actions: @Composable RowScope.() -> Unit = {},                      // IconButton48 (T13) at the right of the title
    notice: (@Composable () -> Unit)? = null,                           // ProblemCard, fixed under the bar; from 130 % text it scrolls with the content
    stage: (@Composable (Modifier) -> Unit)? = null, wide: WideShape = WideShape.UNDER_BAR,      // digits or a picture
    bottom: (@Composable ColumnScope.() -> Unit)? = null,               // pinned buttons, above keyboard and gesture bar
    snack: LookSnackHost? = null,                                       // drawn above `bottom`
    scroll: ScrollState? = rememberScrollState(),                       // null: the content scrolls itself (LazyColumn) or fills the free height (camera)
    content: @Composable ColumnScope.() -> Unit)
@Composable fun SectionHeading(text: String, modifier: Modifier = Modifier)       // 24 sp, a heading for the screen reader
@Composable fun GroupHeading(text: String, modifier: Modifier = Modifier)         // 16 sp, `accent`, a heading too
@Composable fun BarIcons()

// LookSheet.kt (P13; M20, the sheet half)
data class SheetButton(val text: String, val onClick: () -> Unit, val main: Boolean = false)
@Composable fun LookSheet(title: String, onClose: () -> Unit, modifier: Modifier = Modifier, text: String? = null, buttons: List<SheetButton> = emptyList(),
    high: Boolean = false, content: (@Composable ColumnScope.() -> Unit)? = null)

// ProblemCard.kt (P12)
enum class CardKind { NEEDS_ACTION, TO_KNOW }
@Composable fun ProblemCard(heading: String, sentence: String, button: String, onFix: () -> Unit, modifier: Modifier = Modifier,
    kind: CardKind = CardKind.NEEDS_ACTION, onClose: (() -> Unit)? = null)

// LookSnack.kt (P14; M22, M23)
enum class SnackKind { PLAIN, DONE, FAILED }
@Stable class LookSnackHost {
    fun show(text: String, @DrawableRes icon: Int, kind: SnackKind = SnackKind.PLAIN, undo: (() -> Unit)? = null)
    fun clear()
}
@Composable fun rememberLookSnackHost(): LookSnackHost
@Composable fun LookSnack(host: LookSnackHost, modifier: Modifier = Modifier)      // LookPage draws it for you

// Feedback.kt
class Feedback { val still: Boolean; fun tick(); fun confirm(); fun reject(); fun toggle(on: Boolean); fun key() }       // key: a number key, in the editor only
@Composable fun rememberFeedback(): Feedback
@Composable fun screenReaderOn(): Boolean
fun screenReaderOn(context: Context): Boolean                                      // TalkBack or another service that explores by touch
```

- **Page.** It adds all insets; the content adds none, and no side margin either: take `Look.sizes.margin`.
  - With `scroll = null` a tall window shows no `stage`: put it into your own list (T33) or column (T47). `notice` then always stays fixed; from 130 % text leave it out and make it the first item of your list.
  - Wide, with a `stage`: UNDER_BAR: the bar runs across (nap, colours). WITH_BARS: bar and bottom stand in the left column too, the right one is content only (list, editor). FULL_HEIGHT: bar, content and bottom right (registering). Without
    `stage`: one column.
  - `BarIcons` is for full screens without `LookPage`: the ring (T25), what comes after it (T52), "Are you up?" (T37), the sunrise (T55). On pages AppNav does it (T18).
- **Sheet.** The one form of every dialog. Shown while it is called. `onClose` is Back or a tap beside it, so give it the harmless answer. A button doesn't close the sheet; its `onClick` does, by changing the state that shows it. Keep
  that state in `rememberSaveable` or a view model, so that it survives a rotation. `high` is for long lists (T46). Focus stays inside, and afterwards goes back to where it was.
- **Card.** One card for one problem; the whole card is the button. NEEDS_ACTION: 3 dp `error` and `icon_warn`. TO_KNOW: 2 dp `edge` and `icon_hint` in `accent`. It brings its own margins of 16 dp. Its words come from `Problem` (T11).
- **Message.** 6 s, 10 s with `undo`, twice as long with a screen reader. A new one replaces the old one, whose `undo` is then gone. DONE vibrates with "confirm" (saved; scanned, and it works), FAILED with "reject", PLAIN not at all. The text is a finished
  string. Turning the phone keeps it only if the host lives in a view model. Never the only place for something a person must know to be woken.
- **Feedback.** `still` is the opposite of `LocalMotion` (T04). All of it is silent while an alarm rings. T13's switch, segments, days and choices vibrate by themselves, so never call it for them too; its `KeyButton` doesn't.
- `@style/Theme.UltimateAlarm.Pages`: T18 gives it to `MainActivity`. `@drawable/ic_alarm` keeps its name: no caller changes.

Leave alone:
- `AndroidManifest.xml` and `MainActivity.kt`: T18. So until then a cold start in light mode is still dark.
- Buttons, rows, fields: T13. The digits on a page: T15. Words of the problems: T11. Which page shows what: T23 and later.
- `app/src/main/res/values/colors.xml` `background` and the old theme: T58. Store pictures and `docs/STORE.md`: T58.
- Today's three dialogs: T23 deletes `app/src/main/kotlin/com/ultimatealarm/app/ui/extras/NapDialog.kt`, T32 the emergency question (today in `app/src/main/kotlin/com/ultimatealarm/app/ui/ringing/RingingScreen.kt`, T25 moves it to `EmergencyStop.kt` as it is), T47
  `app/src/main/kotlin/com/ultimatealarm/app/ui/main/ScanRegistrationDialog.kt`. Until then R-173 holds for new questions only.

Tests first (give the parts empty bodies first). Both files in `app/src/test/kotlin/com/ultimatealarm/app/ui/look/parts/`, with `ScreenRig`, `Shape`, `Phone` and the class header of T07. All fail now, because there is nothing to find.
- **`PagePartsBehaviourTest.kt`**
  - `aPageHasANameAndHeadings` (U-64): `paneTitle` is the title; title, `SectionHeading` and `GroupHeading` are headings; "Back" calls once; with `closes` it is "Close"; without `onBack` neither exists.
  - `theBottomStays` : `Shape.SMALL`, 40 lines of content: after scrolling to the end the button in `bottom` is where it was, and the last line is above it.
  - `aPageIsNotTooWide` (V-20): `Shape.TABLET`: content at most 600 dp wide and in the middle; with a `stage` at most 400 dp for it, left of the content, in all three `WideShape`s.
  - `theStageTakesWhatIsLeft`: `Shape.PHONE`: short content gives the stage more than 300 dp, long content 130 dp; `Shape.SMALL` always 130 dp.
  - `aSheetAsksAndNothingHappensByItself` (R-173): its lower edge is the window's. Back and a tap at the top of the window each call `onClose` once; a tap on its title calls nothing; a button calls its own `onClick` and the sheet is still there. A tap beside it 0.1 s after it
    appeared calls nothing.
  - `aSheetFitsASmallPhone`: `Shape.SMALL`, 40 lines: the buttons are in the window, the lines scroll; `high` leaves 44 dp and has "Close".
  - `nothingVibratesWhileRinging` (R-147, V-19): a recording view counts haptic calls. On RINGING, NEUTRAL and DAWN each function of `Feedback` and a message of each kind give none, **also inside a `LookSheet`**. On DARK they give the
    pattern named above. The sheet's part fails as long as `LookTheme` isn't put around its content again.
  - `aMessageStaysAsLongAsItSays` (R-172): clock held: gone at 6.1 s and there at 5.9 s; with `undo` 9.9 and 10.1; with touch exploration on (`shadowOf(AccessibilityManager).setTouchExplorationEnabled(true)`) 11.9 and 12.1, 19.9 and 20.1. A second message at
    5 s starts its own time.
  - `undoWorksOnce` (R-172): two quick taps run it once; after a newer message the old `undo` can't run any more.
  - `aMessageIsToldOnce`: with the host kept outside, `recreate(Shape.TURNED)` shows it again and doesn't vibrate again.
  - `aCardIsOneButton`: one node with heading, sentence and button text; a tap on the sentence calls `onFix` once; `onClose` is a node of its own.
  - `withoutAnimationsItIsThereAtOnce` (R-171): `Phone(noAnimations = true)`: the sheet is at its place in the first frame, the message too. With animations the sheet isn't yet at 0.1 s, and is at 0.3 s.
  - `theStartScreenFollowsThePhone` (V-05): in light mode `Theme.UltimateAlarm.Pages` has the `windowBackground` #E3E8E9 and `windowLightStatusBar` true, with the qualifier `night` #14181B and false, on API 26 and 35; on 35 `windowSplashScreenBackground` is
    the same colour. `Theme.UltimateAlarm` stays #101114 in both, which guards the ringing screen against a bright flash.
  - `theIconsAreTheDesigns` (V-06): the path texts of the three launcher files and of `ic_alarm.xml` equal the `d` texts of their SVG in `../docs/design/assets/icons/`, and `ic_launcher.xml` names three different drawings. Fails now: one drawing twice.
- **`PagePartsScreenshotTest.kt`**: new pictures in `app/src/test/screenshots/`.
  - `page_tall`, `page_stage` in `Shape.ALL`; `page_card` (both kinds), `page_snack` in `Shape.PHONE` and `Shape.SMALL`; `page_sheet`, `page_sheet_high` in `Shape.PHONE`, `Shape.SMALL`, `Shape.TURNED`. Daybreak LIGHT; `page_sheet_dark`, and `page_sheet_cobalt` once. Move the clock
    by 300 ms before a sheet's picture, its first frame is empty.
  - `launcher_icon`: the layers as a circle and as a square, the one-colour layer on grey, and `ic_alarm` at 24 dp in white on black.

Check by hand:
- Put `launcher_icon.png` beside `launcher-icon.png`. On an emulator with API 35: home screen, app list, and "Themed icons" in the launcher's settings.
- The small icon in a notification on API 26 and on API 37, in light and dark: let an alarm ring and pull the shade down. 0 and 7 can be told apart, nothing is cut off. The quick settings tile too.
- The start screen can't be seen before T18 uses the theme. For a moment give `MainActivity` the theme in the manifest, start the app cold in light and in dark (`adb shell am force-stop com.ultimatealarm.app.debug`, `adb shell screenrecord`), compare with `start-screen-light.png` and
  `start-screen-dark.png`, and take it out again.
- Insets: show a `LookPage` with a field and a `bottom` in place of the content of `app/src/main/kotlin/com/ultimatealarm/app/MainActivity.kt`, for a moment, and with it what T18 will add: `enableEdgeToEdge()` and, in the manifest, `android:windowSoftInputMode="adjustResize"`. Gesture bar and three buttons, keyboard open, turned with a camera hole (`adb shell cmd overlay
  enable com.android.internal.display.cutout.emulation.double`), API 26 and 37. Nothing lies under a bar; the button stands above the keyboard.
- The same page with a sheet: Back closes it, Tab stays inside it, and after closing the focus is where it was. TalkBack reads the title first. Nobody can hear or feel the vibrations on an emulator; `adb shell dumpsys vibrator_manager` lists them.

Documents:
- This brief. Nothing for T58: both decisions stand in `docs/DECISIONS.md` already, and `docs/STORE.md` exports the store icon from the adaptive icon, so it gets the new one.

Done when:
- The full check from `CLAUDE.md`, `:app:detektDebug` and `:app:assembleRelease` are green. Lint reports no unused colour, no missing `targetApi` and no icon warning.
- All tests above exist, pass and were seen failing first; `HardcodedTextTest` and `ColorLiteralTest` pass with their numbers and lists unchanged.
- An alarm rang on API 26 and API 37 with the new small icon, with sound and screen as before.
- `git diff --stat origin/main...HEAD` shows no change in `AndroidManifest.xml`, `MainActivity.kt` or any existing Kotlin file under `app/src/main`.

Found on the way:
