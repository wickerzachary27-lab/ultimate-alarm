# The design of every screen

How Ultimate Alarm looks and behaves from 1.0 on, in the look "Get up" (ADR-035). Session 3 onwards builds from this
file. The pictures are in [screens/](screens/), at 2 px per dp, in Daybreak unless the name says otherwise. The code that
draws them is in [assets/code/](assets/code/): `page.html` opens any screen in any state, and its first lines say how.

**Where it stands:** the first four screens are drawn in all three sets: the list, the editor, Color Hunt and Activity.
The rest of the list below has names and no pictures yet. Values, shared parts and motion cover what those four use.

## Every screen and state

A name in bold has its picture. `-light` and `-dark` only appear where a screen has both; ringing, sunrise and "You're up"
have one version, whatever the phone is set to.

<!-- list:start -->
159 screens and states, 37 drawn.

**Alarm list**

- **[list-light](screens/list-light.png)**: Light mode, before the first successful test
- **[list-dark](screens/list-dark.png)**: Dark mode
- **[list-tested-light](screens/list-tested-light.png)**: After the first successful test: one button, “New alarm”
- list-empty-light: No alarm yet
- list-empty-dark: The same in the dark
- list-all-off-light: Every alarm is off
- list-all-off-dark: The same in the dark
- list-skipped-light: The next alarm skips tomorrow
- list-snoozed-light: An alarm is snoozed
- nap-running-light: A nap is running
- nap-running-dark: The same in the dark
- list-permission-missing-light: Alarms can’t ring: a needed permission is missing
- list-permission-missing-dark: The same in the dark
- list-two-permissions-missing-light: Two are missing
- list-ringing-channel-blocked-light: The notification type is switched off in Android
- list-alarm-problem-light: One alarm can’t use its camera; another used its replacement this morning
- list-deleted-light: An alarm was deleted, with “Undo”
- list-saved-light: An alarm was saved and switched on

**Alarm editor**

- **[editor-edit-light](screens/editor-edit-light.png)**: Editing an alarm
- **[editor-edit-dark](screens/editor-edit-dark.png)**: The same in the dark
- **[editor-edit-light-2](screens/editor-edit-light-2.png)**: Scrolled: challenge and difficulty
- **[editor-edit-dark-2](screens/editor-edit-dark-2.png)**: The same in the dark
- **[editor-edit-light-end](screens/editor-edit-light-end.png)**: Scrolled to the end: the rows that open
- **[editor-edit-dark-end](screens/editor-edit-dark-end.png)**: The same in the dark
- **[editor-time-dark](screens/editor-time-dark.png)**: Setting the time with the app’s own keys
- **[editor-time-light](screens/editor-time-light.png)**: The same in light mode
- **[editor-12-hour-light](screens/editor-12-hour-light.png)**: Phone on 12-hour time
- **[editor-keyboard-light](screens/editor-keyboard-light.png)**: Typing the label
- **[editor-keyboard-dark](screens/editor-keyboard-dark.png)**: The same in the dark
- **[editor-snooze-light](screens/editor-snooze-light.png)**: Snooze opened
- **[editor-snooze-dark](screens/editor-snooze-dark.png)**: The same in the dark
- **[editor-sound-light](screens/editor-sound-light.png)**: Sound and vibration opened
- **[editor-gentle-wake-light](screens/editor-gentle-wake-light.png)**: Gentle wake opened
- **[editor-wake-up-check-light](screens/editor-wake-up-check-light.png)**: Wake-up check opened
- **[editor-replacement-light](screens/editor-replacement-light.png)**: Replacement challenge opened
- **[editor-camera-missing-light](screens/editor-camera-missing-light.png)**: A chosen challenge needs the camera
- **[editor-camera-missing-dark](screens/editor-camera-missing-dark.png)**: The same in the dark
- editor-new-light: A new alarm: no days yet
- editor-skipped-light: An alarm that skips its next day
- editor-choose-challenge-light: Choosing a challenge
- editor-choose-challenge-dark: The same in the dark
- editor-random-light: One of several, at random
- editor-activity-light: Activity: kind and number of steps
- editor-scan-text-light: Scan text: a word or your own label
- editor-qr-barcode-light: QR / barcode: no code scanned yet
- editor-qr-barcode-scanned-light: A code is scanned
- editor-cannot-save-light: Saving isn’t possible yet, and why
- editor-save-changes-light: “Save changes?”
- editor-save-changes-dark: The same in the dark

**Registering a code or text**

- register-text-light: Pointing at a label
- register-text-dark: The same in the dark
- register-text-nothing-light: No text found for a while
- register-code-light: Pointing at a code
- register-code-found-light: A code was read
- register-no-camera-light: The camera isn’t allowed

**First launch and permissions**

- first-launch-light: The first screen
- first-launch-dark: The same in the dark
- permissions-light: What alarms need, and what some challenges need
- permissions-dark: The same in the dark
- permissions-light-end: Scrolled to the end
- permissions-refused-light: Refused for good: the way goes through Android’s settings
- permissions-ready-light: Everything needed is there: “Set your first alarm”
- permissions-ready-dark: The same in the dark

**Nap timer**

- nap-light: Choosing a length
- nap-dark: The same in the dark
- nap-open-running-light: Opened while a nap runs

**Statistics**

- statistics-light: Streak, averages, last 14 days
- statistics-dark: The same in the dark
- statistics-light-end: Scrolled: colours and days
- statistics-dark-end: The same in the dark
- statistics-empty-light: Nothing to show yet
- statistics-empty-dark: The same in the dark

**Settings**

- settings-light: Settings
- settings-dark: The same in the dark
- settings-light-end: Scrolled to the end
- settings-colors-light: Choosing a colour set, with a preview
- settings-colors-dark: The same in the dark
- settings-bedtime-light: Bedtime reminder on
- settings-saved-file-light: Alarms saved to a file
- settings-loaded-partly-light: A file loaded, one alarm skipped
- settings-file-error-light: The wrong file

**Ringing with Math**

- ringing-loading: The first moment, before the alarm is read
- ringing-math-start: The first sum
- ringing-math-typed: An answer typed
- ringing-math-right: Right
- ringing-math-wrong: Wrong
- ringing-math-nearly-done: One to go
- ringing-math-3d-not-yet: Before 3D has started
- ringing-math-3d-dropped-out: After 3D has stopped
- ringing-math-getting-louder: Nobody has touched it for 20 seconds

**Ringing with the other challenges**

- ringing-phrase-start: Type a phrase, keyboard open
- ringing-phrase-typing: Halfway
- ringing-phrase-wrong: A mistake
- ringing-phrase-paste: Pasting isn’t allowed
- ringing-memory-watch: Memory: watch
- ringing-memory-tap: Memory: your turn
- ringing-memory-wrong: Memory: wrong tile
- ringing-shake-start: Shake
- ringing-shake-nearly-done: Shake, nearly done
- **[ringing-activity-squats-start](screens/ringing-activity-squats-start.png)**: Squats
- **[ringing-activity-squats-nearly-done](screens/ringing-activity-squats-nearly-done.png)**: Squats, nearly done
- **[ringing-activity-steps-start](screens/ringing-activity-steps-start.png)**: Steps
- **[ringing-activity-steps-500](screens/ringing-activity-steps-500.png)**: 500 steps, a third of the way
- **[ringing-activity-jumping-jacks](screens/ringing-activity-jumping-jacks.png)**: Jumping jacks
- **[ringing-activity-rejected](screens/ringing-activity-rejected.png)**: Shaking instead of walking
- **[ringing-activity-done](screens/ringing-activity-done.png)**: All done
- **[ringing-activity-offer](screens/ringing-activity-offer.png)**: After 2 minutes without success: the replacement
- **[ringing-color-hunt-start](screens/ringing-color-hunt-start.png)**: Color Hunt
- **[ringing-color-hunt-wrong](screens/ringing-color-hunt-wrong.png)**: Locked in, but not close enough
- **[ringing-color-hunt-hold](screens/ringing-color-hunt-hold.png)**: Close enough, holding still
- **[ringing-color-hunt-done](screens/ringing-color-hunt-done.png)**: Found
- **[ringing-color-hunt-too-dark](screens/ringing-color-hunt-too-dark.png)**: Too dark to grade
- **[ringing-color-hunt-too-dark-offer](screens/ringing-color-hunt-too-dark-offer.png)**: Still too dark after 20 seconds
- **[ringing-color-hunt-flashlight](screens/ringing-color-hunt-flashlight.png)**: Flashlight on
- ringing-ocr-word-hunt-start: Scan text: find a word
- ringing-ocr-word-hunt-wrong: Words found, none fits
- ringing-ocr-registered-text: Scan text: your own label
- ringing-ocr-done: The word was found
- ringing-qr-start: QR / barcode
- ringing-qr-wrong-code: Another code
- ringing-qr-done: The right code

**Ringing, whatever the challenge**

- ringing-chain-start: First of several
- ringing-chain-second: The second one
- ringing-backup-from-start: The replacement from the start, and why
- ringing-backup-halfway: The replacement takes over halfway
- ringing-snooze-needs-challenge: Solving for a snooze
- ringing-no-snooze-left: No snoozes left
- ringing-snooze-failed: The snooze couldn’t be stored: it keeps ringing
- ringing-emergency-short-tap: Emergency stop tapped: “Keep holding”
- ringing-emergency-holding: Held for two seconds
- ringing-emergency-asking: The question
- ringing-emergency-wrong: A wrong answer there
- ringing-emergency-after-15-min: After 15 minutes one tap is enough
- ringing-screen-reader: Shake with a screen reader on: Math instead
- ringing-before-first-unlock: After a restart, before the phone is unlocked
- ringing-after-sunrise: Right after the sunrise screen
- ringing-why: Why it rings: “Snooze is over”

**When it’s over**

- up-solved: You’re up
- up-wake-up-check: You’re up, a wake-up check follows
- up-snoozed: Snoozed
- up-emergency: After the emergency stop
- up-nap: After a nap
- up-test: After a test
- up-next-alarm: A second alarm rings in two seconds

**Before and after the alarm**

- sunrise-start: Sunrise, start
- sunrise-middle: Sunrise, middle
- sunrise-end: Sunrise, end
- wake-check: “Are you up?”
- wake-check-last-seconds: The last ten seconds

**Outside the app**

- notifications-light: All notifications, light
- notifications-dark: All notifications, dark
- notification-ringing-popup: The ringing notification over another app
- widget-light: Widget in two sizes, light
- widget-dark: Widget, dark
- widget-no-alarm: Widget without an alarm
- tile: Quick settings tile, on and off
- launcher-icon: Launcher icon: circle, square, one colour
- start-screen-light: Start screen, light
- start-screen-dark: Start screen, dark

**Once more, for what changes**

- **[large-text-small-phone-list-light](screens/large-text-small-phone-list-light.png)**
- **[large-text-small-phone-list-light-end](screens/large-text-small-phone-list-light-end.png)**
- **[large-text-small-phone-editor-dark](screens/large-text-small-phone-editor-dark.png)**
- **[large-text-small-phone-editor-dark-2](screens/large-text-small-phone-editor-dark-2.png)**
- **[large-text-small-phone-editor-dark-end](screens/large-text-small-phone-editor-dark-end.png)**
- **[large-text-small-phone-ringing-color-hunt](screens/large-text-small-phone-ringing-color-hunt.png)**
- **[large-text-small-phone-ringing-color-hunt-end](screens/large-text-small-phone-ringing-color-hunt-end.png)**
- **[large-text-small-phone-ringing-activity](screens/large-text-small-phone-ringing-activity.png)**
- **[large-text-small-phone-ringing-activity-end](screens/large-text-small-phone-ringing-activity-end.png)**
- **[turned-list-light](screens/turned-list-light.png)**
- **[turned-editor-dark](screens/turned-editor-dark.png)**
- **[turned-editor-time-light](screens/turned-editor-time-light.png)**
- **[turned-ringing-color-hunt](screens/turned-ringing-color-hunt.png)**
- **[turned-ringing-activity](screens/turned-ringing-activity.png)**
- **[still-list-dark](screens/still-list-dark.png)**
- **[still-editor-light](screens/still-editor-light.png)**
- **[still-ringing-color-hunt](screens/still-ringing-color-hunt.png)**
- **[still-ringing-activity](screens/still-ringing-activity.png)**
- **[without-3d-list-light](screens/without-3d-list-light.png)**
- **[without-3d-editor-dark](screens/without-3d-editor-dark.png)**
- **[without-3d-ringing-color-hunt](screens/without-3d-ringing-color-hunt.png)**
- **[without-3d-ringing-activity](screens/without-3d-ringing-activity.png)**
<!-- list:end -->

## The idea

**A digit that stands is done. A digit that lies down is still to do.** That holds on every screen:

| Where | What the digits show |
|---|---|
| List | The next alarm, asleep in a heap. With no alarm on there is nobody to wake. |
| Editor | The time being set, standing. |
| Math, Type a phrase, Memory | Each right answer stands up its share of the four. |
| 15 squats, 70 shakes, 500 steps | Count ÷ total × 4 stand. The next one gets up slowly as the count grows, so the picture changes even within 125 steps. Every rep makes all of them hop. |
| Color Hunt | Best match so far ÷ match needed. A worse match never lays one down again. |
| Scanning a code or a text | Nothing to count: all four tumble until the scan fits, then all stand up at once. |
| A mistake | All shiver once. Nobody falls over: a mistake costs nothing. |
| The minute changes | The digit that changed turns round once and comes back as the new one. |
| You're up | All stand and wave. |

The current time is always there as plain text too, because a heap of digits can't be read.

## Time

Every time in the app follows the phone's own 12- or 24-hour setting. 24-hour: `06:30`. 12-hour: `6:30` with a smaller
`AM` or `PM` after it; the heap then has three digits for 1:00 to 9:59. In the editor, AM and PM are two buttons.

## Values

### Colours

Screens use the names only. `dark` and `light` are the ordinary screens, `ring` is ringing, `up` is "You're up", `hunt` is
the neutral grey around a camera picture, the same in every set, so that no colour next to the target misleads the eye.

<!-- colours:start -->
**Daybreak**

| | dark | light | ring | up |
|---|---|---|---|---|
| ground | `#0a1824` | `#cde6e3` | `#ff9440` | `#cde6e3` |
| ink | `#f3f8f6` | `#0b2530` | `#0a1c28` | `#0b2530` |
| quiet | `#9dbcc0` | `#31545d` | `#0a1c28` | `#31545d` |
| accent | `#ffb45c` | `#8f3a00` | `#0a1c28` | `#8f3a00` |
| soft | `#16303f` | `#b2d3d0` | `#ffb273` | `#b2d3d0` |
| line | `#1d3a49` | `#afd0cd` | `#e37c2c` | `#afd0cd` |
| edge | `#6a8e99` | `#4a7079` | `#0a1c28` | `#4a7079` |
| main | `#ffb45c` | `#0f2a3a` | `#0f2a3a` | `#0f2a3a` |
| mainInk | `#1a0f06` | `#f3f8f6` | `#f3f8f6` | `#f3f8f6` |
| chosen | `#ffb45c` | `#0f2a3a` | `#0f2a3a` | `#0f2a3a` |
| chosenInk | `#1a0f06` | `#f3f8f6` | `#f3f8f6` | `#f3f8f6` |
| on | `#ffb45c` | `#b84c05` | `#0a1c28` | `#b84c05` |
| off | `#5f828d` | `#5d828a` | `#8a4511` | `#5d828a` |
| error | `#ff8087` | `#a50f2d` | `#0a1c28` | `#a50f2d` |
| errorInk | `#2b0508` | `#fff1f1` | `#fff3e2` | `#fff1f1` |
| pad | `#16303f` | `#0f2a3a` | `#0f2a3a` | – |
| padInk | `#f3f8f6` | `#f3f8f6` | `#f3f8f6` | – |
| hot | `#ffb45c` | `#ffb45c` | `#ffb45c` | – |
| hotInk | `#1a0f06` | `#1a0f06` | `#1a0f06` | – |
| lit | – | – | `#fff6e9` | – |
| litInk | – | – | `#0a1c28` | – |
| idle | – | – | `#0f2a3a` | – |
| idleInk | – | – | `#9dbcc0` | – |

**Graphite**

| | dark | light | ring | up |
|---|---|---|---|---|
| ground | `#131517` | `#e4e6e4` | `#ffd21a` | `#e4e6e4` |
| ink | `#f2f2ee` | `#131517` | `#131517` | `#131517` |
| quiet | `#a7adb2` | `#4b5157` | `#131517` | `#4b5157` |
| accent | `#ffd21a` | `#131517` | `#131517` | `#131517` |
| soft | `#272b2f` | `#c9cccb` | `#ffe26b` | `#c9cccb` |
| line | `#2b2f33` | `#c6c9c8` | `#dfb400` | `#c6c9c8` |
| edge | `#7f878e` | `#6b7177` | `#131517` | `#6b7177` |
| main | `#ffd21a` | `#131517` | `#1b1e21` | `#131517` |
| mainInk | `#131517` | `#f2f2ee` | `#f2f2ee` | `#f2f2ee` |
| chosen | `#ffd21a` | `#131517` | `#1b1e21` | `#131517` |
| chosenInk | `#131517` | `#f2f2ee` | `#f2f2ee` | `#f2f2ee` |
| on | `#ffd21a` | `#131517` | `#131517` | `#131517` |
| off | `#727a81` | `#757b81` | `#7d6500` | `#757b81` |
| error | `#ff7f7a` | `#ad1220` | `#131517` | `#ad1220` |
| errorInk | `#2b0606` | `#fff1f1` | `#ffffff` | `#fff1f1` |
| pad | `#272b2f` | `#1b1e21` | `#1b1e21` | – |
| padInk | `#f2f2ee` | `#f2f2ee` | `#f2f2ee` | – |
| hot | `#ffd21a` | `#ffd21a` | `#ffd21a` | – |
| hotInk | `#131517` | `#131517` | `#131517` | – |
| lit | – | – | `#ffffff` | – |
| litInk | – | – | `#131517` | – |
| idle | – | – | `#1b1e21` | – |
| idleInk | – | – | `#a7adb2` | – |

**Cobalt**

| | dark | light | ring | up |
|---|---|---|---|---|
| ground | `#0b1020` | `#e1e9fc` | `#2456f5` | `#e1e9fc` |
| ink | `#edf1fc` | `#0c1740` | `#ffffff` | `#0c1740` |
| quiet | `#a6b1d0` | `#414e7c` | `#ffffff` | `#414e7c` |
| accent | `#8fb0ff` | `#1c44cf` | `#ffffff` | `#1c44cf` |
| soft | `#1b2443` | `#c1cfef` | `#1a45d1` | `#c1cfef` |
| line | `#1f2948` | `#becced` | `#1a45d1` | `#becced` |
| edge | `#6f7fae` | `#5f6da0` | `#ffffff` | `#5f6da0` |
| main | `#5b86ff` | `#0c1740` | `#0c1740` | `#0c1740` |
| mainInk | `#070b18` | `#edf1fc` | `#edf1fc` | `#edf1fc` |
| chosen | `#5b86ff` | `#0c1740` | `#ffffff` | `#0c1740` |
| chosenInk | `#070b18` | `#edf1fc` | `#0a1233` | `#edf1fc` |
| on | `#5b86ff` | `#2456f5` | `#ffffff` | `#2456f5` |
| off | `#66749e` | `#6b79a8` | `#b3c4ff` | `#6b79a8` |
| error | `#ff8a8a` | `#a80f2b` | `#0a1233` | `#a80f2b` |
| errorInk | `#2b0606` | `#fff1f1` | `#ffffff` | `#fff1f1` |
| pad | `#1b2443` | `#0c1740` | `#0c1740` | – |
| padInk | `#edf1fc` | `#edf1fc` | `#edf1fc` | – |
| hot | `#5b86ff` | `#ffffff` | `#ffffff` | – |
| hotInk | `#070b18` | `#0a1233` | `#0a1233` | – |
| lit | – | – | `#ffffff` | – |
| litInk | – | – | `#0a1233` | – |
| idle | – | – | `#0c1740` | – |
| idleInk | – | – | `#a6b1d0` | – |

**Around a camera picture, in every set**

| ground | ink | quiet | accent | soft | line | edge | main | mainInk | chosen | chosenInk | on | off | error | errorInk | pad | padInk | hot | hotInk | lit | litInk | idle | idleInk |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| `#c4c4c4` | `#121212` | `#3a3a3a` | `#121212` | `#adadad` | `#9d9d9d` | `#4f4f4f` | `#121212` | `#f4f4f4` | `#121212` | `#f4f4f4` | `#121212` | `#666666` | `#121212` | `#f4f4f4` | `#1e1e1e` | `#f4f4f4` | `#f4f4f4` | `#121212` | `#f6f6f6` | `#121212` | `#adadad` | `#3a3a3a` |
<!-- colours:end -->

What each name is for: `ground`/`ink` background and text · `quiet` second lines · `accent` the one line that matters most,
and icons · `soft` a plate · `line` between rows, never the only sign of anything · `edge` the outline of a button or field
· `main` the one main button · `chosen` the picked segment or day · `on`/`off` the switch · `error` always with an icon and
words · `pad` number keys, `hot` a key being pressed · `lit`/`idle` "Submit" when it can and can't be used · `…Ink` the text
on it. `scene` colours the digits, `awake` colours them where they stand on an ordinary screen (the editor).

### Type

M PLUS Rounded 1c, 500, 700 and 800, in the app as [three files](assets/fonts/) of about 160 KB each (SIL Open Font
License 1.1, cut down with `hb-subset`; they keep all Latin letters with accents and − × ÷ → Δ ⌫ · … “ ”). Status bar and
keyboard belong to Android.

| sp | Weight | For |
|---|---|---|
| 200, 164 | 800 | the count in Activity, two and three digits; 120 with the phone turned, 104 at 200 % text |
| 62 | 800 | the next alarm in the list |
| 36 | 800 | other alarms, the clock while ringing, number keys |
| 24 | 800 | headings, what to do, big buttons |
| 20 | 700, 800 | screen titles, second buttons, messages |
| 16 | 500, 700, 800 | everything else. Nothing is smaller. |

Above 20 sp letters stand 2 % closer. Lines that could leave one word alone are balanced, and a number stays with its unit.

### Space and shape

Side margin 24 dp, 16 dp for pinned buttons and around a camera picture. Steps of 4, 8, 12, 18 and 30 dp. Corners: main
buttons 26, buttons 22, fields and segments 18, messages 16, camera picture 20, number keys 34. Outlines 2 dp. Nothing
casts a shadow except the digits. Widest content 600 dp, widest keypad 360 dp, both centred (V-20).

Three window shapes (V-01): **tall**; **wide**, when it's wider than high: two columns, digits left, things to do right; and
**big text**, from 130 % font size: digits shrink into the strip beside the clock, buttons stack, segments become a list.

### Icons

24 × 24 dp, lines 2.4 dp with round ends, drawn for this app (`icons.js`).

## Shared parts

| Part | Size | States |
|---|---|---|
| Main button | at least 68 dp high, full width, pinned at the bottom | pressed: 97 % size; not available: outline only, with a line that says why |
| Second button | at least 56 dp, outline `edge` | pressed: 97 % size |
| Icon button | 48 × 48 dp | pressed: filled with `soft` |
| Switch | 56 × 56 dp to tap | on: a bar standing up, `on`; off: a bar lying down, `off`. The shape says it without the colour. |
| Segments | at least 48 dp, outline | picked: filled `chosen`; more than four wrap to a second line |
| Days | seven circles of 46 dp, 52 dp to tap | on: filled; off: outline |
| Field | at least 60 dp, outline, name above the text | typing: outline 3 dp in `accent` |
| Row that opens | at least 64 dp, icon, name, what's set | open: the arrow turns, the controls appear below it |
| Number keys | 3 × 4, 62 dp high | pressed: `hot` for 0.19 s |
| Message while ringing | icon and text, one place under the task | wrong: dark plate and ✕; right: light plate, outline and ✓; hint: no plate |
| Two ways out | outlined, side by side, always at the bottom while ringing | see below |
| Progress | four segments, one for each digit | empty: outline; done: filled; the current one fills from the left |

**Two ways out.** "Snooze 10 min, 2 left" and "Hold 3 s for emergency stop, or just tap, in 15 min". Holding fills the whole
button from the left and the words become "Keep holding". In challenges that need movement, snooze is held too, so that a
hand in a pocket can't press it. With no snoozes left the button loses its outline and says so.

## Motion

Nothing vibrates on its own while the alarm rings: the alarm is already vibrating and that must not stop.

| What starts it | Movement | With motion off |
|---|---|---|
| List or editor opens | digits breathe, 1.8 % in size | they lie or stand still |
| Alarm rings | digits that are still to do tumble and hop, without an end | each keeps its own lying pose |
| A step is done | the next digit gets up, spring, about 0.6 s | it stands |
| A rep counts | all hop once; the number changes | the number changes, the segment grows |
| A mistake | all shiver; the message appears | the message appears |
| The minute changes | the digit turns round once, 0.6 s | it is replaced |
| Hold for emergency stop | the button fills, 3 s | the same: it shows time and isn't decoration |
| Color Hunt holds still | a ring closes around the square, 1.5 s | the same |
| A switch is tapped | the bar stands up or lies down, 0.25 s | it is replaced |
| A key is pressed | it lights up, 0.19 s | the same |

## 3D

The digits are one shader (`scene.js`). They rest whenever nothing moves (Q-19). Without 3D the same digits are drawn flat, in the same
places, with the same movement. While ringing, the flat digits come first; 3D replaces them once the challenge works, and
if it fails the flat ones are back in the next picture. Nothing else on the screen moves when that happens.

## Each screen

### Alarm list

Top bar 56 dp with nap, statistics and settings. Then "Next: tomorrow, in 7 h 12 min", the heap (390 × 262 dp), the next
alarm large with its challenges and "Skip next", and the others in rows of 74 dp. Until the first successful test, "Test my alarm" stands beside +;
afterwards there's only "New alarm". Tapping an alarm opens it. Deleting moves into the editor, skipping an alarm
that isn't next as well.

TalkBack: the heap is one picture, "Next alarm 06:30, asleep". Each row reads as one: time, label, days, challenges,
then the switch. Wide: heap left, alarms right. Big text: label below the time.

### Editor

The time stands on top. Tapping the hour or the minute opens the app's own number keys, and the line under it marks which one is
being set. Below it, one sentence says what will happen: "Rings every weekday, next tomorrow at 06:30, in 7 h 12 min".
Then days, label, challenge, difficulty with what it means for the chosen challenges, and five rows that open: Snooze, Sound and
vibration, Gentle wake, Wake-up check, Replacement challenge. Each row already says what's set. Each challenge says "Gets
you up" or "Can be done in bed". Save is always in reach, and so is the label while typing.

### Color Hunt

The strip on top keeps the set's colour: clock, label and small digits. Below it everything is neutral: the target and what the camera sees,
half and half without a gap; the match with the mark it has to reach and a dot for the best so far; one message; and the camera picture, which
gets the rest. The square is exactly the graded area: 10 % of the picture's width or 7.5 % of its height, whichever is more. It has a white and a black line, so it
shows on anything. Turned: picture left.

Message when found: "Found it: 96 %", not "You're up!", because a chain may go on.

### Activity

Made to be read from two metres: the number still to go is the biggest thing in the app. Below it, four segments. Above it, what to do and
where the phone should be. "Quieter while you work" says why the alarm got softer.
