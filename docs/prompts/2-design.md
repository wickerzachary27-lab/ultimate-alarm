# Session 2: design every screen

Take the look I picked and turn it into a finished design for the whole app: every screen and
every state, in light and in dark, with its motion. I approve it by looking at it. After that,
someone has to be able to build each screen from it without guessing.

The look is decided, so there's no need to explore other directions. Where an installed skill
asks for other steps, follow this file. App code stays as it is in this session.

## Read first

- `docs/design/look/`: the look I picked, with its colours, type, motion, pictures and, if it
  uses 3D, the code that draws the scene. The mock-ups are also on a design canvas in my Claude
  artifacts, called "Ultimate Alarm: three looks".
- `docs/review/findings.md`: every U and V finding marked `do` needs an answer in this design.
  Protect what it lists under "Worth keeping".
- `docs/review/pictures/`: today's app, where a finding needed a picture. For the rest, run the
  app as `docs/prompts/1-review.md` describes under "Running the app on this Mac".
- `docs/SPEC.md`, sections 3.2 to 8: what each screen has to do.

If the look or the findings are missing, or the findings have no decisions yet, stop and ask me.

## What there is, and what's missing

The mock-ups show three moments: the alarm list in the dark, ringing with Math, and "You're up".
That last one is new. Today the ringing screen just closes, also after a snooze, an emergency
stop, a nap or a test. Decide what each of those shows.

Draw these four first, because they decide whether the look holds:

1. the alarm editor
2. ringing with Color Hunt, where a live camera picture needs most of the screen, and the
   aiming mark shows exactly the area that gets graded (ADR-016)
3. ringing with Activity, where the phone is in someone's hand or pocket and barely looked at
4. the alarm list in light mode

Then the rest:

- the three moments from the mock-ups, finished to the same standard
- the list when it's empty, and when a permission is missing
- first launch and permissions, the nap timer, statistics, settings, registering a code or text
- ringing with Type a phrase, Memory, Shake, QR / barcode and OCR
- ringing after a wrong answer, in a chain, with a snooze that asks for a challenge, during an
  emergency stop, and when the backup challenge takes over
- the sunrise screen, the wake-up check (today only a notification), notifications, the widget,
  the quick settings tile and the launcher icon

These are the main states. Find the others in `ui/`, `wake/` and `surfaces/` in `:app` and in
`docs/DEMO.md`, such as too dark, no snooze left, not unlocked since restart, a skipped alarm
or a running nap, and draw those too.

## What a good answer looks like

- **Readable half asleep.** Someone looks at the ringing screen without glasses, at arm's
  length, seconds after waking up. The next thing to do is the biggest thing on it.
- **One idea everywhere.** In the mock-ups the look's main object shows how far you are with
  Math. Decide what it does for 15 squats, for 500 steps, for a colour hunt, and for scanning a
  code, where there is nothing to count.
- **Ringing has one version,** whatever the phone's light or dark setting, as it does today.
  The sunrise screen too.
- **Motion says something.** Each movement reports a change: right, wrong, time running out.
  For people who turn motion off, the same message arrives without movement.
- **3D is an extra layer.** If the look uses it, every screen is complete without it, because
  it will be off on older phones, in battery saver and with reduced motion.
- **R-207 holds.** Contrast is measured from the pictures, over the worst part of a moving
  background. At 200 % font size on a 360 × 640 dp phone nothing is cut off. TalkBack has
  something to say for every control and for the look's main object.
- **Wording stays** unless a finding changes it. `docs/DEMO.md` quotes button labels, so list
  every label you change.
- **Fonts ship inside the app,** which has no internet permission. Check the licence and the
  file size. A font with thousands of characters gets cut down, but keeps every accented Latin
  letter, because people type their own alarm labels.

Put real craft into this. The mock-ups set the direction, and the finished screens should look
better than they do. Avoid what makes an app look machine-made: Material's default purple,
cream backgrounds, cards inside cards, pills everywhere, gradient text, glass blur, italic
accent words, 01/02/03 labels, monospace labels. After each round, look at your own screens
and add what you catch yourself repeating to that list.

## How to work

1. Make a new design canvas (a Claude artifact) with phone screens of 390 × 844. Make the ones
   where motion matters playable. Draw the first four.
2. Take a picture of every screen, and one more at 360 × 640 with text at 200 %. Take the editor
   and the ringing screens with the phone turned and with motion off as well. Look at all of
   them before I do, and fix what you see.
3. **Stop and show me.** Say what you'd still change, and what the look can't do well.
4. After my yes, draw the rest and check it the same way. **Stop and show me** again.
5. After my second yes, write the files below, change the Decision in `findings.md` for anything
   I dropped or postponed, commit, and open a pull request with the documents only.

## Leave behind

`docs/design/spec.md`:

- **Values:** colours for light and dark as Material 3 roles plus the look's own, type sizes in
  sp, spacing, shapes, icons.
- **Motion:** for each movement what starts it, its duration or spring values, the vibration
  that goes with it (none while ringing, because the alarm is already vibrating and that must
  not stop), and what replaces it when motion is off.
- **Each screen:** layout in dp, every state, what TalkBack says, what changes at 200 % font size
  and when the phone is turned, changed wording, and the findings it answers.
- **3D,** if the look uses it: what it shows in each state, and what's there when it's off.
- **Contrast:** the measured value for each text style on its worst background.
- **Findings:** every U and V finding marked `do`, and where it's answered.

`docs/design/screens/`: the pictures, 780 px wide, named the way session 1 named its captures
(`list-dark.png`, `ringing-color-hunt.png`), so that they can be laid side by side.

`docs/design/assets/`: the font files with their licences, the icons and the launcher icon as
SVG, and the code of the playable screens.

This session is done when every screen and state has a picture I approved, and the findings
table has no gaps.
