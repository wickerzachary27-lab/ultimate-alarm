# The look: "Get up"

Four soft digits show the time. At home they lie in a heap and sleep. While the alarm rings they
tumble about, and each right answer makes more of them stand up. Once you're up, all four stand
and wave. At home they show the next alarm (06:30), while it rings the current time (06:31).

This is the look for 1.0, picked from three (ADR-032). It is a direction and not a finished
design: session 2 (`docs/prompts/2-design.md`) draws every screen from it.

![Daybreak: home, ringing, you're up](pictures/daybreak.png)
![Graphite: home, ringing, you're up](pictures/graphite.png)
![Cobalt: home, ringing, you're up](pictures/cobalt.png)

Without 3D the same digits are flat:

![Ringing without 3D in all three sets](pictures/without-3d.png)

## The files

- `mockup.html`: the three moments to try out. Open it in a browser and use the switches for the
  colour set, the moment, 3D and motion. The address can set them too, and with `at` it draws the
  same picture every time: `mockup.html?bare&set=cobalt&screen=ring&solved=1&at=3.6`, at 390 ×
  844.
- `colors.js`: every colour of the three sets
- `scene.js`: the shapes of the digits, how they move, the shader, and the flat version

## Three colour sets

People choose one in the settings. The app starts with Daybreak.

| | Home | Ringing | You're up |
|---|---|---|---|
| **Daybreak** | night blue with amber | orange | pale sea green, orange digits |
| **Graphite** | almost black with yellow | yellow | light grey, yellow digits |
| **Cobalt** | navy with blue | bright blue, white digits | pale blue, blue digits |

What the owner asked for: masculine or unisex, no pink on red, and no white background, because
it was hard to read.

A set only fills these names, so no screen knows which one is on:

- **Everywhere:** `ground` and `ink`, the background and its text
- **Home:** `quiet` second lines, `count` the time left, `on` and `off` the switch, `test` the
  second button, `add` and `addInk` the main button
- **Ringing:** `field` the answer, `pad` the keypad, `hot` a key while it's pressed, `lit` and
  `idle` "Submit" when it can and can't be used, each with its text colour (`…Ink`)
- **You're up:** `done` the button, `doneInk` its text
- **The digits (`scene`):** `dig` in the light, `deep` in the dark, `rim` at the edge, `key` how
  bright the lamps are, `shade` the shadow on the ground, `flat` without 3D

All text has at least 5.6 to 1 against what's behind it, in every set. A switch that's off has 3.4
to 3.6. Two edges stay under 3 to 1, and only the text in them marks the button: "Test my alarm"
(1.2 to 1.3) and "Submit" when it's lit, in Daybreak (2.1) and Graphite (1.5).

## Type

M PLUS Rounded 1c in 500, 700 and 800. In px on a phone 390 wide: next alarm 62, other alarms
36, title 20, "Test my alarm" 19, other text 16 to 18; clock while ringing 34, problem 50, keys
36, "Submit" 24; "You're up" 78, its lines 19 and 21, "Done" 26.

Google Fonts lists it under the SIL Open Font License, but its folder there has no licence text,
so find that before the font ships. Each file has about 3.5 MB because of its Japanese
characters, so it has to be cut down.

## Layout, on 390 × 844

- The scene is 390 × 352 at the top. The digits stand on a floor at y = 314.
- Ringing: message at 334, problem at 360, keypad 432 to 680, "Submit" 690 to 754, snooze and
  emergency stop 762 to 824.
- Everything you can tap is at least 48 × 48.

## Motion

- **The digits** hang on springs: stiffness 46 and damping 9.5 at home, 210 and 15 everywhere
  else.
- **A right answer:** the first makes one digit stand up, the second another, and the third the
  last two. "You're up" follows 1.9 seconds later.
- **A wrong one:** nothing falls down. The message says "Not quite. Try this one".
- **A key** glows for 190 ms. A switch stands up when it's on and lies down when it's off, in 450
  ms with `cubic-bezier(.3, 1.7, .5, 1)`.
- **Between moments** the background fades in 450 ms, and the digits' colours follow with
  1 − e^(−7t), t in seconds.
- **With motion off** the digits go straight to their pose and stay still.

## How the 3D works

One fragment shader over the whole scene follows a ray for every pixel until it meets a digit.
There is no 3D library and there are no model files. It's GLSL ES 3.00, which Android's OpenGL ES
3.0 runs without changes; that was tried in the emulator.

- **Going in:** one small texture (320 × 104, `R16F`) with the distance to each digit's line, and
  for each picture the position, rotation and stretch of the four digits and the two dots, the
  colours, and a slight sway of the camera. The names stand beside the uniforms in `scene.js`.
- **Coming out:** only the digits and their shadows, on a transparent background with
  premultiplied alpha. The screen paints the ground, so that colour exists in one place only.
- **Cost:** about 4 ms a picture at 1080 × 974 in the emulator, which uses the Mac's graphics
  chip. A phone will be slower, and none has been measured. Two pixels per unit are sharp enough.

## What's missing

- The digits 4, 5, 7, 8 and 9, times with three digits, and a place for AM and PM
- Every other screen and state, light mode, text at 200 %, and the phone turned
- What the digits do in the other challenges, and when the minute changes
- A smaller scene, for challenges with a camera picture and for phones of 360 × 640
- A colour for mistakes and one for warnings, in each set
- Digits that keep out of each other's way: while tumbling, the 3 and the 1 run into each other
- What TalkBack says about the digits. Here they're hidden from it, because the time also stands
  there as text
