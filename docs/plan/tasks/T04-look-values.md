# T04 The values of the new look: three colour sets, type, sizes and icons

Status: open · Wave: 1 · Depends on: none · Size: medium

Goal: nothing to see yet. Every later screen takes its colours, letters, sizes and icons from one place, and a test holds every pair of
colours to the contrast rule, in all three sets and on every ground.

Answers:
- A-07, V-14, V-32, R-207 (its sentences on contrast; names and sizes to tap are held by T09's checks, 200 % text by each screen's pictures).
- Partly: V-33 (the values for tiles are here and tested; T31 draws them), V-22 (line heights are in the text styles; T25, T30, T31 and
  T38 to T40 use them), A-04 (contrast is tested here; spoken names come with T09, T58 finishes), A-05 (the sets and the test that guards them are here;
  T58 takes out the last old colours), A-06 (`LookSet` is here; T18 stores the choice, T34 lets people make it).

Design:
- `docs/design/spec.md`: "Values" with "Colours", "Every Material 3 role", "Type", "Space and shape", "Icons"; "Motion", first and last paragraph; "Contrast", first paragraph.
- `docs/design/assets/code/tokens.js` (the colours of the digits stand only there), `docs/design/assets/icons/`, `docs/design/assets/fonts/`.
- `docs/DECISIONS.md`: ADR-035, ADR-037, ADR-040.

Decided here:
- **Beside the old theme.** `app/src/main/kotlin/com/ultimatealarm/app/ui/theme/Theme.kt` and `ui/ringing/RingingTheme.kt` stay untouched until T58, because
  every screen of today still uses them.
- **Six grounds, not three.** DARK and LIGHT for pages, RINGING for the alarm, and three more so that no screen mixes colours of its own: NEUTRAL (the grey
  around a camera picture, the same in every set), DAWN (the bright first seconds after a sunrise) and UP ("You're up" and "Are you up?", always light).
- **No role is ever missing.** The design leaves some cells empty ("–"). There `lit` = `main`, `litInk` = `mainInk`, `idle` = `soft`, `idleInk` = `quiet`; UP takes
  `pad`, `padInk`, `hot`, `hotInk` from LIGHT; `awake` = `digits`; NEUTRAL has the digits of RINGING (the strip with the digits keeps the
  set's own ground, so they never really stand on the grey). A missing role would be a crash or an invisible button in the middle of a ring.
- **Without a `LookTheme` above it, `Look` answers with Daybreak DARK instead of throwing.** A forgotten theme must never crash a ringing screen.
- **The theme keeps the phone still while ringing.** `LookTheme` hands out its own `LocalHapticFeedback`. Under RINGING, NEUTRAL and DAWN it does nothing, so a
  shared part can vibrate without knowing where it stands. With a parameter on each part, one forgotten call would break the rule (ADR-037).
- (heard) Felt, not heard: elsewhere it plays Android's own patterns through `ViewCompat`, which takes the nearest older one where a phone doesn't know the
  new one. Compose's own haptics do nothing on such phones.
- **`LocalMotion`** is read from `Settings.Global.ANIMATOR_DURATION_SCALE` and observed, so "Remove animations" works without leaving the screen. 0 means
  still; any other value moves.
- **`LookTheme` paints no background and reads no stored choice.** So it works before the first unlock, in a test with a plain `Application`, and inside itself.
- **"AM" and "PM"** are 0.42 of the size, at least 16 sp, and hang on a no-break space of their own small size. That space stands for the design's 0.22 em,
  and it keeps "AM" on the line of its time.
- (seen) On a phone set to a right-to-left language the icons `back`, `next` and `arrow` are mirrored, because Android mirrors the rows around them.
  From T18 on the whole app reads left to right until there is a translation (ADR-053), so until then nobody sees it.
- The design's text says the fonts hold "⌫". They don't, and nothing needs it: the delete key uses `icon_erase`. Letters the files lack (Cyrillic,
  Greek, Arabic) come from Android's own font, in one line with ours.
- The test against colours in screens lets a fixed list of files pass, not a number of colours, because Color Hunt's colours move to another file in
  T26 while others disappear.
- One picture, `look_values.png`, shows every text style and icon, because nothing else in this task can be looked at. It uses Roborazzi directly: the
  test rig of T07 is built in the same wave.

Change (all new except `baseline-prof.txt`; package `com.ultimatealarm.app.ui.look`, folder `app/src/main/kotlin/com/ultimatealarm/app/ui/look/`):
- **`LookColors.kt`**: `LookColors`, `DigitColors` and `lerp`, which goes through every role, both digit lists and `key`.
- **`LookSets.kt`**: every value below, `LookSets.colors`, `materialColors`. Build each of the 18 lists once and keep it, so that `colors(…)` returns the same
  object for the same pair and a recomposition costs nothing. `materialColors` names every parameter of `darkColorScheme` or `lightColorScheme`, as the table "Every
  Material 3 role" says; `scrim` is `#000000`. This is the only file with colour literals of the new look.
- **`LookType.kt`**: `LookType`, `clockText`, and the font family from the three files (500 medium, 700 bold, 800 extrabold). Every style has `includeFontPadding = false`,
  `LineHeightStyle(Alignment.Center, Trim.None)` and no colour. `lineBreak` is `LineBreak.Heading` from 20 sp up (it balances the lines), `LineBreak.Paragraph` at 16.

  | Style | sp | Weight | Line height | Letter spacing |
  |---|---|---|---|---|
  | `text16`, `text16Bold`, `text16Heavy` | 16 | 500, 700, 800 | 1.35 em | −0.01 em |
  | `text20`, `text20Heavy` | 20 | 700, 800 | 1.25 em | −0.01 em |
  | `text24` | 24 | 800 | 1.2 em | −0.01 em |
  | `text36` | 36 | 800 | 1.1 em | −0.03 em |
  | `text50` | 50 | 800 | 1.1 em | −0.035 em |
  | `text62` | 62 | 800 | 1 em | −0.045 em |
  | `text78` | 78 | 800 | 1 em | −0.05 em |
  | `count104`, `count120`, `count164`, `count200` | 104, 120, 164, 200 | 800 | 1 em | −0.05 em |

- **`LookShapes.kt`**: `LookShapes`, `LookSizes`, `LookWindow` and `internal fun lookWindow(width: Dp, height: Dp, fontScale: Float): LookWindow`.
- **`LookTheme.kt`**: `LookSet`, `LookGround`, `LookTheme`, `pageGround`, `Look`, `LocalMotion`. `LookTheme` provides its values and wraps `MaterialTheme`, with our colours, our
  corners and Material's text styles set to ours (display and headline `text36` and `text24`, title `text20`, body `text16`, label `text16Heavy`). Inside it
  sets `LocalContentColor` to `ink` and `LocalTextStyle` to `text16`. Window size from `LocalWindowInfo.current.containerSize`, font scale from `LocalDensity.current.fontScale`. Keep the
  colours in `compositionLocalOf`, not in the static form: the sunrise (T55) hands over new ones all the time, and then only what uses them is drawn again.
- **`app/src/main/res/font/mplus_rounded_medium.ttf`, `mplus_rounded_bold.ttf`, `mplus_rounded_extrabold.ttf`**: copied from `docs/design/assets/fonts/`, unchanged.
- **`app/src/main/res/raw/licence_mplus.txt`**: copied from `docs/design/assets/fonts/OFL.txt`. The licence has to travel with the font; T34 shows it.
- **`app/src/main/res/drawable/icon_<name>.xml`**: 41 files, one for each SVG in `docs/design/assets/icons/` whose name doesn't start with `launcher-`. 24 × 24 dp, viewport 24. Each
  `<path d="…">` becomes `android:pathData` with the same text, `strokeWidth` 2.4, round caps and joins, colour `#FFFFFFFF`; a path with `fill="currentColor"` gets
  `fillColor` and no stroke. `back`, `next` and `arrow` get `android:autoMirrored="true"`. Write them with a small script that isn't committed, not by hand.
- **`app/src/main/baseline-prof.txt`**: under "App start", `Lcom/ultimatealarm/app/ui/look/**;` and `HSPLcom/ultimatealarm/app/ui/look/**;->**(**)**`. They also cover what T07, T13
  to T18 and T57 put below that folder, so none of them touches this file.
- Four test files, see "Tests first".

Provides (to T13, T14, T15, T17, T18, T34, T37, T50 and, through them, every later screen):

```kotlin
enum class LookSet { DAYBREAK, COBALT, GRAPHITE }                 // T18 stores the name; the settings show Daybreak, Graphite, Cobalt (T34)
enum class LookGround { DARK, LIGHT, RINGING, NEUTRAL, DAWN, UP }
@Composable fun LookTheme(set: LookSet, ground: LookGround, colors: LookColors = LookSets.colors(set, ground), content: @Composable () -> Unit)
@Composable fun pageGround(): LookGround                          // DARK or LIGHT, as the phone is set
object Look {                                                     // every getter is @Composable
    val set: LookSet; val ground: LookGround; val colors: LookColors; val type: LookType
    val shapes: LookShapes; val sizes: LookSizes; val window: LookWindow
}
val LocalMotion: ProvidableCompositionLocal<Boolean>              // true: things may move. Nobody else reads the phone's setting

@Immutable data class LookColors(
    val ground: Color, val ink: Color, val quiet: Color, val accent: Color, val soft: Color, val line: Color, val edge: Color,
    val main: Color, val mainInk: Color, val chosen: Color, val chosenInk: Color, val on: Color, val off: Color,
    val error: Color, val errorInk: Color, val pad: Color, val padInk: Color, val hot: Color, val hotInk: Color,
    val lit: Color, val litInk: Color, val idle: Color, val idleInk: Color, val digits: DigitColors, val awake: DigitColors,
)
@Immutable data class DigitColors(val flat: Color, val shade: Color, val dig: Color, val deep: Color, val rim: Color, val key: Float)
object LookSets { fun colors(set: LookSet, ground: LookGround): LookColors }        // a plain function: widget (T50), cards (T34)
fun materialColors(colors: LookColors, dark: Boolean): ColorScheme                  // every Material 3 role, also for Glance (T50)
fun lerp(from: LookColors, to: LookColors, share: Float): LookColors                // from dawn to the ring's own colours (T43)

@Immutable class LookType {
    val text16: TextStyle; val text16Bold: TextStyle; val text16Heavy: TextStyle; val text20: TextStyle; val text20Heavy: TextStyle
    val text24: TextStyle; val text36: TextStyle; val text50: TextStyle; val text62: TextStyle; val text78: TextStyle
    val count104: TextStyle; val count120: TextStyle; val count164: TextStyle; val count200: TextStyle
}
fun clockText(text: String, half: String?, size: TextUnit): AnnotatedString         // "6:30" with a small "AM"; half is null on 24 hours

@Immutable class LookShapes {   // corners in dp
    val main: Shape /* 26 */; val button: Shape /* 22 */; val field: Shape /* 18, also segments and small buttons */; val message: Shape /* 16 */
    val picture: Shape /* 20 */; val snack: Shape /* 20 */; val card: Shape /* 26 */; val keys: Shape /* 34 */; val sheet: Shape /* 34, top corners only */
}
@Immutable class LookSizes {
    val margin: Dp /* 24, or 16 with big text */; val edgeMargin: Dp /* 16: pinned buttons, camera */
    val gap4: Dp; val gap8: Dp; val gap12: Dp; val gap18: Dp; val gap30: Dp; val outline: Dp /* 2 */; val outlineStrong: Dp /* 3 */
    val touch: Dp /* 48 */; val icon: Dp /* 24 */; val rowIcon: Dp /* 28 */; val page: Dp /* 600 */; val sheet: Dp /* 560 */; val keys: Dp /* 360 */
}                               // page, sheet and keys are greatest widths
data class LookWindow(val wide: Boolean, val low: Boolean, val bigText: Boolean)
```

- `LookWindow`: `wide` from 600 dp width when wider than high, or from 840 dp width; `low` under 480 dp height; `bigText` from a font scale of 1.3. It is for pages and
  sheets. The ringing screen asks `LocalFrameShape` (T25), because there a keyboard must not change the shape.
- `R.drawable.icon_<name>`: access, activity, arrow, ask, back, battery, bell, camera, check, close, code, cross, drag, erase, file, hand, hint, hunt, lock, math,
  memory, minus, nap, next, open, phrase, play, plus, quiet, settings, shake, snooze, sound, stats, sun, swap, text, torch, trash, undo, warn. Draw them with
  `Icon(painterResource(…), contentDescription)`. `hint` is the (i), `open` the arrow down, `next` the small arrow right, `arrow` the long one, `cross` the ✕ of a wrong answer,
  `close` the one that closes a page.
- `R.font.mplus_rounded_medium`, `mplus_rounded_bold`, `mplus_rounded_extrabold`, used only through `Look.type`; `R.raw.licence_mplus` (T34).
- A count is one line: `count200` for two digits, `count164` for three, `count120` with the phone turned, `count104` at 200 % text.
- Who takes which colour: `ink` text · `quiet` second lines · `accent` icons in rows, group headings · `soft` plates · `line` between rows, never the only sign of anything ·
  `edge` outlines · `main` the one main button · `chosen` the picked segment or day · `on`, `off` the switch · `error` with an icon and words, while ringing only as a plate with
  `errorInk` on it · `pad` number keys, `hot` a key being pressed · `lit`, `idle` "Submit" when it can and can't be used · `digits` lying and ringing, `awake` the editor and first launch.
- A screen with colours of its own (the sunrise, T55) hands a copy to the theme: `LookTheme(set, DAWN, LookSets.colors(set, DAWN).copy(ground = …)) { }`.
- A task that brings a new pair of colours adds its line to `LookContrastTest`.

The values of the roles:

| Role | Daybreak DARK | LIGHT | RINGING | Graphite DARK | LIGHT | RINGING | Cobalt DARK | LIGHT | RINGING | NEUTRAL, every set |
|---|---|---|---|---|---|---|---|---|---|---|
| ground | #0a1824 | #cde6e3 | #ff9440 | #131517 | #e4e6e4 | #ffd21a | #0b1020 | #e1e9fc | #2456f5 | #c4c4c4 |
| ink | #f3f8f6 | #0b2530 | #0a1c28 | #f2f2ee | #131517 | #131517 | #edf1fc | #0c1740 | #ffffff | #121212 |
| quiet | #9dbcc0 | #31545d | #0a1c28 | #a7adb2 | #4b5157 | #131517 | #a6b1d0 | #414e7c | #ffffff | #3a3a3a |
| accent | #ffb45c | #8f3a00 | #0a1c28 | #ffd21a | #131517 | #131517 | #8fb0ff | #1c44cf | #ffffff | #121212 |
| soft | #16303f | #b2d3d0 | #ffb273 | #272b2f | #c9cccb | #ffe26b | #1b2443 | #c1cfef | #1a45d1 | #adadad |
| line | #1d3a49 | #afd0cd | #e37c2c | #2b2f33 | #c6c9c8 | #dfb400 | #1f2948 | #becced | #1a45d1 | #9d9d9d |
| edge | #6a8e99 | #4a7079 | #0a1c28 | #7f878e | #6b7177 | #131517 | #6f7fae | #5f6da0 | #ffffff | #4f4f4f |
| main | #ffb45c | #0f2a3a | #0f2a3a | #ffd21a | #131517 | #1b1e21 | #5b86ff | #0c1740 | #0c1740 | #121212 |
| mainInk | #1a0f06 | #f3f8f6 | #f3f8f6 | #131517 | #f2f2ee | #f2f2ee | #070b18 | #edf1fc | #edf1fc | #f4f4f4 |
| chosen | #ffb45c | #0f2a3a | #0f2a3a | #ffd21a | #131517 | #1b1e21 | #5b86ff | #0c1740 | #ffffff | #121212 |
| chosenInk | #1a0f06 | #f3f8f6 | #f3f8f6 | #131517 | #f2f2ee | #f2f2ee | #070b18 | #edf1fc | #0a1233 | #f4f4f4 |
| on | #ffb45c | #b84c05 | #0a1c28 | #ffd21a | #131517 | #131517 | #5b86ff | #2456f5 | #ffffff | #121212 |
| off | #5f828d | #5d828a | #8a4511 | #727a81 | #757b81 | #7d6500 | #66749e | #6b79a8 | #b3c4ff | #666666 |
| error | #ff8087 | #a50f2d | #0a1c28 | #ff7f7a | #ad1220 | #131517 | #ff8a8a | #a80f2b | #0a1233 | #121212 |
| errorInk | #2b0508 | #fff1f1 | #fff3e2 | #2b0606 | #fff1f1 | #ffffff | #2b0606 | #fff1f1 | #ffffff | #f4f4f4 |
| pad | #16303f | #0f2a3a | #0f2a3a | #272b2f | #1b1e21 | #1b1e21 | #1b2443 | #0c1740 | #0c1740 | #1e1e1e |
| padInk | #f3f8f6 | #f3f8f6 | #f3f8f6 | #f2f2ee | #f2f2ee | #f2f2ee | #edf1fc | #edf1fc | #edf1fc | #f4f4f4 |
| hot | #ffb45c | #ffb45c | #ffb45c | #ffd21a | #ffd21a | #ffd21a | #5b86ff | #ffffff | #ffffff | #f4f4f4 |
| hotInk | #1a0f06 | #1a0f06 | #1a0f06 | #131517 | #131517 | #131517 | #070b18 | #0a1233 | #0a1233 | #121212 |
| lit | = main | = main | #fff6e9 | = main | = main | #ffffff | = main | = main | #ffffff | #f6f6f6 |
| litInk | = mainInk | = mainInk | #0a1c28 | = mainInk | = mainInk | #131517 | = mainInk | = mainInk | #0a1233 | #121212 |
| idle | = soft | = soft | #0f2a3a | = soft | = soft | #1b1e21 | = soft | = soft | #0c1740 | #adadad |
| idleInk | = quiet | = quiet | #9dbcc0 | = quiet | = quiet | #a7adb2 | = quiet | = quiet | #a6b1d0 | #3a3a3a |

- UP is LIGHT in all 23 roles. Only the `key` of its digits differs, so that 3D digits are lit more brightly.
- DAWN is the RINGING column of Daybreak in every set, but `ground` #ffe9cb, `ink` #0a1c28, `soft` #ffd49c, `lit` #ffffff; `main`, `pad`, `hot`, `hotInk`, `idle`, `idleInk` come
  from the set's own RINGING, and `digits` from the set's own LIGHT.

| Digits | flat | shade | dig | deep | rim | key |
|---|---|---|---|---|---|---|
| Daybreak DARK `digits` | #33626d | #040c13 | #3a7683 | #08202e | #8cc6cf | 0.36 |
| Daybreak DARK `awake` | #ffb45c | #040c13 | #ffa94a | #8a3c0a | #ffd9a8 | 0.62 |
| Daybreak LIGHT `digits` | #f5792b | #8fb6b7 | #ff8a30 | #b83a0c | #ffb67a | 0.7 (UP 0.8) |
| Daybreak LIGHT `awake` | #12384a | #8fb6b7 | #1b4d64 | #04141f | #ffb67a | 0.7 |
| Daybreak RINGING `digits` | #12384a | #c95f1b | #17475e | #03101a | #ffb67a | 0.9 |
| Graphite DARK `digits` | #555b62 | #070809 | #666d75 | #14171a | #c3cad1 | 0.42 |
| Graphite DARK `awake` | #ffd21a | #070809 | #ffc814 | #8a5200 | #ffe79a | 0.7 |
| Graphite LIGHT `digits` | #f7bd00 | #a6aaa8 | #ffc814 | #a85f00 | #ffdf70 | 0.75 (UP 0.85) |
| Graphite LIGHT `awake` | #1f2326 | #a6aaa8 | #33383d | #060708 | #ffe27a | 0.8 |
| Graphite RINGING `digits` | #1f2326 | #cfa200 | #33383d | #060708 | #ffe27a | 1 |
| Cobalt DARK `digits` | #2b3f86 | #04060d | #3a55b0 | #080f2c | #93adff | 0.38 |
| Cobalt DARK `awake` | #6d94ff | #04060d | #6a92ff | #14248a | #c3d3ff | 0.7 |
| Cobalt LIGHT `digits` | #2f61ff | #a9b9e6 | #2f60fb | #08186e | #9db8ff | 0.8 (UP 0.85) |
| Cobalt LIGHT `awake` | #1c44cf | #a9b9e6 | #1e4be0 | #061253 | #9db8ff | 0.55 |
| Cobalt RINGING `digits` | #e9effd | #123bbd | #f1f5ff | #7690e6 | #ffffff | 0.5 |

- `flat` and `shade` are for the flat drawing (T15), the rest for 3D (T17). UP has no `awake` of its own: take `digits` there too. Several `digits` reach less than 3 to 1 on their
  ground. That is allowed, because they decorate: time and progress always stand beside them as text or bars.

Leave alone:
- `ui/theme/Theme.kt`, `ui/ringing/RingingTheme.kt` and every screen: T18, T23, T25 and later tasks move them, T58 deletes the old theme.
- `app/src/main/res/values/colors.xml`, `themes.xml`, `ic_alarm.xml` and the launcher icon: T14.
- Storing and choosing the set: T18, T34. Times and words: T07. Parts that draw: T13, T14. Digits: T05, T15.
- The two colours for lines on a camera picture (`OnPicture`): T26.

Tests first (give the names empty bodies first, every colour magenta and every style the default, so that the tests compile):
- **`app/src/test/kotlin/com/ultimatealarm/app/ui/look/LookContrastTest.kt`**, plain JUnit, every set on every ground. Ratio as in WCAG, (L1 + 0.05) / (L2 + 0.05), with
  `Color.luminance()`. A failure names set, ground, pair and value.
  - `textCanBeRead` (R-207), at least 4.5: ink, quiet, accent on ground; ink, quiet, accent on soft; mainInk on main; chosenInk on chosen; errorInk on error; padInk on pad; hotInk on
    hot; litInk on lit; idleInk on idle; ground on ink (short messages). error on ground only on DARK, LIGHT and UP. Fails now: magenta on magenta is 1.
  - `controlsStandOut` (R-207, V-14), at least 3: edge, main, chosen, on, off, error on ground; edge on soft; hot on pad. On RINGING, NEUTRAL and DAWN also pad on ground and lit on
    pad (Memory's tiles, V-33). Fails now. The tightest pairs are Graphite LIGHT, edge on soft, with 3.05, and Cobalt RINGING, main and pad on ground, with 3.07.
  - `theRolesAreTheDesigns`: reads the tables between `<!-- colours:start -->` and `<!-- colours:end -->` in `../docs/design/spec.md` and compares each cell that isn't "–". Fails now.
  - `theDigitsAreTheDesigns`: takes the 18 `scene:` and `awake:` lists from `../docs/design/assets/code/tokens.js` in their order there (Daybreak, Graphite, Cobalt; dark, light, ring, up). Fails now.
  - `nothingIsMissing`: no role is unspecified or transparent, and `colors(set, UP)` equals `colors(set, LIGHT)` except for the digits' `key`, which has to be higher in UP,
    and `awake`. Fails now: with one colour and one `key` for everything the two are equal.
- **`app/src/test/kotlin/com/ultimatealarm/app/ColorLiteralTest.kt`** (V-32), built like `app/src/test/kotlin/com/ultimatealarm/app/HardcodedTextTest.kt`.
  - `coloursStayInTheLook`: searches every `.kt` under `src/main/kotlin` for `\bColor\(0x` and `\bColor\.(White|Black|Red|Green|Blue|Yellow|Cyan|Magenta|Gray|LightGray|DarkGray)\b`. Allowed are
    `LookSets.kt` and a list of file names with a reason each: `Theme.kt`, `ColorHuntUi.kt`, `ScanPreview.kt`, `SunriseActivity.kt` (today's), `ColorHuntTask.kt` and `CameraParts.kt` (T26 moves
    them there), `SunriseScreen.kt` (T55: black or white on a calculated sky), `PlainRingingActivity.kt` (T02: has nothing of the look on purpose). A name that
    doesn't exist is no error. Passes today: it guards screens against new colours. T58 shortens the list; no other task touches it.
  - `findsWhatItShould`: finds `Color(0xFF7CFFB2)` and `Color.White`, and not `Color(argb)`, `Color.Transparent` or `Color.WHITE`. Fails until the patterns are there.
- **`app/src/test/kotlin/com/ultimatealarm/app/ui/look/IconsTest.kt`**, Robolectric, `@Config(sdk = [35], application = Application::class)`.
  - `everyIconOfTheDesignIsThere`: the names of `../docs/design/assets/icons/*.svg` without `launcher-` equal the fields of `R.drawable` that start with `icon_`, 41 of them; each opens and is
    24 dp wide. Fails now: there is none.
  - `everyIconIsDrawnAsInTheDesign`: the `d="…"` texts of each SVG equal the `android:pathData` texts of `src/main/res/drawable/icon_<name>.xml`, in order. Fails now.
- **`app/src/test/kotlin/com/ultimatealarm/app/ui/look/LookThemeTest.kt`**, Robolectric, `@GraphicsMode(GraphicsMode.Mode.NATIVE)`, `@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi", application = Application::class)`.
  - `vibratesOnPagesAndNeverWhileRinging` (V-19): six `LookTheme`s side by side in one composition. `Confirm` on DARK reaches the view (`shadowOf(view).lastHapticFeedbackPerformed()` is
    `HapticFeedbackConstants.CONFIRM`). Then `Reject` on RINGING, NEUTRAL and DAWN leaves that value alone, and on UP it changes it. Fails now: Compose's own haptics vibrate everywhere.
  - `motionFollowsThePhone`: with `ANIMATOR_DURATION_SCALE` at 0, `LocalMotion` is false; after setting it to 1 and `contentResolver.notifyChange(…)` for its address, it is true on the
    same screen. Fails now.
  - `noMaterialColourIsLeft`: for every set and ground each colour of `materialColors(…)` (reflection over the getters without parameters that return `long`) is one of our roles or black. Fails now.
  - `theWindowHasAShape`: 390 × 844 and 673 × 841 nothing; 844 × 390 wide and low; 1280 × 800 and 900 × 1000 wide; 320 × 400 low; font scale 1.3 bigText, 1.29 not. Fails now.
  - `halfADayIsSmall`: `clockText("6:30", "AM", 62.sp)` reads "6:30", a no-break space and "AM", the last two at 26.04 sp; at 24 sp they have 16 sp; with null the text is plain. Fails now.
  - `worksWithoutATheme`: `Look.colors.ground` outside a `LookTheme` is `Color(0xFF0A1824)`, the ground of Daybreak DARK. The value is written in the test, because compared with `LookSets.colors(…)` magenta would equal magenta. Fails now.
  - `values`: the picture `app/src/test/screenshots/look_values.png`, Daybreak DARK, clock held (ADR-034): one line for each style ("06:30 Zoë"), one line "Подъём · Ξύπνα · نهوض" in `text20`, and
    the 41 icons in `accent`.
- `app/src/test/kotlin/com/ultimatealarm/app/BaselineProfileTest.kt` is a guard: a rule that points at a folder without code fails it.

Check by hand (no screen uses the values, so there is no new screen to start):
- Look at `look_values.png`: round letter ends, digits on one line, no letter shown as a box, every icon as in its SVG, and no two lines of text touching.
- Install the debug build over the one from `main` and let an alarm ring once: it looks and sounds as before.
- Write down the size of the three fonts in the debug APK (`unzip -v app/build/outputs/apk/debug/app-debug.apk | grep mplus`) for the ADR. The release build hardly grows yet,
  because R8 takes out what nobody uses; the fonts come into it with T18.

Documents:
- This brief. Into the pull request for T58: the text of ADR-075, "M PLUS Rounded 1c in the app" (the number is kept free for it): three weights instead of one variable file, the measured size, the licence text in
  the app, Android's font for letters outside Latin, and why not a downloadable font (the app has no internet access).
- README, CHANGELOG, SPEC, DECISIONS and STRINGS stay as they are.

Done when:
- The full check from `CLAUDE.md`, `:app:detektDebug` and `:app:assembleRelease` are green.
- All tests above exist and pass; each one that isn't called a guard was seen failing first, and the pull request says so.
- `git diff --stat origin/main...HEAD` shows no file under `ui/theme`, `ui/main`, `ui/ringing`, `ui/challenge`, `ring` or `wake`.
- `look_values.png` is the only new picture and no old one has changed.

Found on the way:
