# Session 2: design every screen

Take the look I picked and turn it into a finished design for the whole app: every screen and
every state, in light and in dark, with its motion. It comes in three colour sets, Daybreak,
Graphite and Cobalt, and people choose theirs in the settings. I approve it by looking at it.
After that, someone has to be able to build each screen from it without guessing.

The look and its three sets are decided, so don't explore others. Where an installed skill or
the canvas's own guide asks for other steps, follow this file. App code stays as it is in this
session.

## Read first

Run `git fetch origin` and `git merge --ff-only origin/main`.

- `docs/design/look/`: the look I picked, "Get up" with 3D digits: its three colour sets, type,
  motion and pictures, and the code that draws the scene. The mock-ups are also on a design
  canvas in my Claude artifacts, called "Ultimate Alarm: three looks".
- `docs/review/findings.md`: every finding marked `do` that changes what someone sees or hears
  needs an answer in this design, whatever its letter. Protect what it lists under "Worth
  keeping".
- `docs/review/pictures/`: today's app, where a finding needed a picture. The rest are in
  `captures/` in session 1's worktree. If that's gone, run the app as
  `docs/prompts/1-review.md` describes under "Running the app on this Mac".
- `docs/SPEC.md`, sections 3.2 to 8: what each screen has to do.

If the look or the findings are missing, or the findings have no decisions yet, stop and ask me.

## What there is, and what's missing

The mock-ups show three moments: the alarm list in the dark, ringing with Math, and "You're
up". That last one is new. Today the ringing screen just closes, also after a snooze, an
emergency stop, a nap or a test. Decide what each of those shows and when it closes by itself,
also when a second alarm rings two seconds later or a wake-up check follows. Color Hunt already
says "You're up!" at every match, even for a snooze, so change that line.

The mock-ups have only the digits 0, 1, 2, 3 and 6, and always four of them. Design the other
five. The list, the editor and the ringing screen always show 24-hour time today, while the
widget, the tile, the nap timer and the statistics go by the phone's language, not its 24-hour
switch. Ask me at the start whether the app keeps 24-hour time or follows that switch: 6:30 AM
needs three digits and a place for the AM.

**Three sets, drawn once.** Every screen takes its colours from named roles, and a set only
fills them, for light, dark, ringing and "You're up". So draw each screen in Daybreak, which the
app starts with, and build its page so that the set is a switch. Then the other two need another
run for pictures and contrast, but no more drawing. No mock-up is in light mode. Start each
set's light version from the ground of its "You're up" screen, because a white background felt
wrong to me and was hard to read. Decide where people choose their set, and let them see it
before they do. The launcher icon and the start screen are the same for all three, because
Android draws them before the app runs.

Draw these four first, because they decide whether the look holds:

1. the alarm editor
2. ringing with Color Hunt, where a live camera picture needs most of the screen. Around the
   picture and the target colour the ground is a neutral grey in every set, because a strong
   colour beside them changes how people see them. The aiming mark shows exactly the area that
   gets graded: a square as wide as 10 % of the picture's width or 7.5 % of its height,
   whichever is more (7.5 % and 10 % with the phone turned; ADR-016 covers only a square
   picture)
3. ringing with Activity, where the phone is in someone's hand or pocket and barely looked at
4. the alarm list in light mode

Then the rest:

- the three moments from the mock-ups, finished to the same standard
- the list when it's empty, when every alarm is off, and when a permission is missing
- first launch and permissions, the nap timer, statistics, settings, registering a code or text
- ringing with Type a phrase, Memory, Shake, QR / barcode and OCR
- ringing after a wrong answer, in a chain, with a snooze that asks for a challenge, during an
  emergency stop (a wrong answer there too), when the backup challenge takes over from the
  start, and when it does so halfway (today without a word)
- the sunrise screen, the wake-up check (today only a notification), notifications, the widget
  (system fonts only), the quick settings tile, the launcher icon, and the start screen Android
  shows it on (near-black today, in light mode too)

Find the remaining states in `ui/`, `ring/`, `wake/` and `surfaces/` in `:app` and in
`docs/DEMO.md`, such as too dark, no snooze left, not unlocked since restart, a skipped or
snoozed alarm or a running nap. Before you draw, list every screen and state with its picture's
name at the top of `docs/design/spec.md`, and show me that list at the first stop.

## What a good answer looks like

- **Readable half asleep.** Someone looks at the ringing screen without glasses, at arm's
  length, seconds after waking up. The next thing to do is the biggest thing on it.
- **One idea everywhere.** In the mock-ups the digits show the time and how far you are with
  Math: each right answer stands more of them up. Decide what they do when the minute changes,
  for 15 squats, for 500 steps, for a colour hunt, and for scanning a code, where there is
  nothing to count.
- **Ringing has one version,** whatever the phone's light or dark setting, as it does today.
  The sunrise screen too. It runs from almost black to almost white, and no single text colour
  can be read all the way, so draw its start, middle and end.
- **Motion says something.** Each movement reports a change: right, wrong, one step further.
  For people who turn motion off, the same message arrives without movement.
- **3D is an extra layer.** Every screen is complete without it, movement included: it comes
  last and is off on older phones, in battery saver and with reduced motion. While ringing it
  starts only once the challenge works, and it can drop out: draw both moments.
- **Contrast (R-207).** Measure it from the pictures, in all three sets and over the worst part
  of a moving background: at least 4.5 to 1 for text, and 3 to 1 for large text (from 24 sp, or
  bold from 19 sp), for icons, charts and every edge or fill that is the only sign of a
  control, its state or your progress. The status bar icons count too. Only what can't be used
  right now is exempt. What's drawn on a camera picture shows on white and on black. No state is
  told by colour alone, and a mistake never looks like the set's own orange, yellow or blue.
- **Access (R-207).** At 200 % font size on a 360 × 640 dp phone nothing is cut off. TalkBack
  has something to say for every control and for the look's main object. With a screen reader
  or switch access on, Shake and Activity become Math, with a line that says so: draw that too.
- **Wording stays** unless a finding changes it.
- **Fonts ship inside the app,** which has no internet permission. Check the licence and the
  file size. A font with thousands of characters gets cut down (`hb-subset` is on this Mac),
  but keeps every sign the app's texts use, such as − × → Δ ⌫, and every accented Latin letter,
  because people type their own alarm labels.

The mock-ups set the direction, and the finished screens should look better than they do. Avoid
what makes an app look machine-made: Material's default purple, cream backgrounds, cards inside
cards, pills everywhere, gradient text, glass blur, italic accent words, 01/02/03 labels,
monospace labels. After each round, look at your own screens and add what you catch yourself
repeating to that list.

## How to work

1. Make a new design canvas (a Claude artifact) with phone screens of 390 × 844. Make the ones
   where motion matters playable. Draw the first four.
2. Take a picture of every screen, and one more at 360 × 640 with text at 200 % (since Android
   14 big text grows less: 14 sp becomes 26, 24 becomes 36, 30 becomes 38, and 100 stays 100).
   Fill that one with the longest label, sentence, Math problem and chain the code allows. Take
   the list, the editor and the ringing screens with the phone turned as well, and everything
   that moves once more with motion off. In the editor, in Type a phrase and in the emergency
   stop, the keyboard covers about the lower 340 dp. All of this is in Daybreak. For each of the
   other two sets, one sheet with every screen small is enough. Look at all of them before I do,
   and fix what you see.

   The canvas can't export pictures for you. So keep each screen as a page that also opens
   outside it, and photograph that with Playwright and the installed Chrome
   (`channel: 'chrome'`).
3. **Stop and show me** these four, each in all three sets. Say what you'd still change, and what
   the look can't do well.
4. After my yes, draw the rest and check it the same way. **Stop and show me** again.
5. After my second yes, finish the files below, change the Decision in `findings.md` for
   anything I dropped or postponed, commit, and open a pull request with the documents only.

Keep `docs/design/spec.md` up to date while you draw, and commit before each stop, so a limit
or a restart costs nothing.

## Leave behind

`docs/design/spec.md`:

- **Values:** each set's colours for light, dark, ringing and "You're up", one for every
  Material 3 role, because Material fills gaps with its own purple, plus the look's own; type
  sizes in sp, spacing, shapes, icons.
- **Shared parts:** each button, switch, field, card, dialog and message once, with its name,
  sizes and states (pressed, selected, off, wrong).
- **Motion:** for each movement what starts it, its duration or spring values, the vibration
  that goes with it (none while ringing, because the alarm is already vibrating and that must
  not stop), and what replaces it when motion is off.
- **Each screen:** layout in dp, every state, what TalkBack says, what changes at 200 % font
  size and when the phone is turned, changes to wording and to `docs/SPEC.md`, and the findings
  it answers.
- **3D:** what it shows in each state, and what's there when it's off.
- **Contrast:** the contrast rule from above, then a table by screen, in light and in dark,
  with the value you measured in each set for each text style and everything else the rule
  covers. Sessions 4 and 5 check the app against both.
- **Findings:** each one that needs an answer here, and where it gets it.

`docs/design/screens/`: the pictures at 2 px per dp, named the way session 1 named its captures
(`list-dark.png`, `ringing-color-hunt.png`), so that they can be laid side by side. Those show
Daybreak. From each other set keep the first four and the three moments from the mock-ups, with
the set in the name (`list-dark-graphite.png`).

`docs/design/assets/`: the font files with their licences, the icons and the launcher icon as
SVG (the launcher icon in layers: background, foreground and a one-colour version), and the
code of every screen.

This session is done when everything on the list in `spec.md` has a picture I approved, and the
tables for contrast and findings have no gaps.
