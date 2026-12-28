# Session 1: review the app

Review Ultimate Alarm from end to end and write down everything that should change before
1.0: the code and its architecture, the engine that runs on the phone (there is no server,
and the app stays offline), and the UI and UX, from layout and wording to motion and
accessibility.

The result is one file, `docs/review/findings.md`. The design and planning sessions work
from it and won't go back to the code to fill gaps, so it has to stand on its own. App code
stays as it is in this session.

This file is the agreed process. Where an installed skill asks for other steps, such as
brainstorming or its own review format, follow this file.

## What we know already

**Earlier reviews.** ADR-027 and ADR-029 in `docs/DECISIONS.md` record two reviews of
reliability, challenges, accessibility, platform behaviour and the build, where a second
agent attacked every finding. Nobody has reviewed how the app looks and moves, how the UI
code is structured, or speed and battery. Put most of the effort there. In the engine, look
for what those reviews missed. What ADR-021 to ADR-029 kept on purpose is settled unless you
bring new evidence; most of it is in ADR-028.

**The look will be replaced.** I'm picking a new one from three mock-ups, so findings about
today's exact colours and fonts are wasted. Say what any look has to get right here: what
should stand out, which states look alike, what competes for attention.

**Confirmed on an emulator.** Include these in the findings unless `main` has a fix by now, and
use your time to find others:

1. Text without a colour of its own, the Math problem above all, is black on near-black while
   ringing. Pull request #50 fixes it. If that isn't merged yet, ask me to do it before you
   take pictures.
2. When the phone is unlocked, the "Tap to open the challenge" banner covers the clock on
   the ringing screen, and was still there 20 seconds later.
3. In light mode the status bar icons are white on white on every screen.
4. Turning the phone in the alarm editor loses everything you entered.
5. One tap on "Delete" removes an alarm, with no question and no undo.
6. The editor opens with the keyboard over half the form, and "Save" is at the very end.
7. After the last right answer the ringing screen just closes. Nothing says you did it.
8. Nothing in the app moves or vibrates in response to a tap, and nothing checks whether
   the phone asks for reduced motion.
9. The camera picture is drawn larger than its box. In Color Hunt it hides the colour you're
   asked to find, and where you register a text or a code it covers part of the button.

## Running the app on this Mac

Your shell forgets what you export as soon as a command ends. So start every Gradle, emulator
and `adb` command with this line:

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ANDROID_HOME=$HOME/Library/Android/sdk ANDROID_SERIAL=emulator-5580
```

Other sessions may have emulators running. If `adb devices` already lists `emulator-5580`, use
another even number from 5554 to 5682, both in this line and as the `-port` below.

Start the emulator in the background:

```bash
$ANDROID_HOME/emulator/emulator -avd UltimateAlarm_Pixel -port 5580 -read-only -camera-back emulated -no-window -no-audio -no-boot-anim -no-snapshot -gpu host
```

Keep `-camera-back`. Without it the app sees through this Mac's webcam, and your pictures end
up in a public repo. To hold something in front of the camera, start it with
`-camera-back imagefile:<picture.png>` instead (tested with a QR code and with a plain colour).
Make the picture 1280 × 960 and put what matters around the point 360 × 480, because the app
sees only the left 720 pixels. You can replace the file while the emulator runs: the camera
reads it again each time it opens.

Build and install. `-g` grants the permissions. To see the first launch and the permission
screens, run `adb uninstall com.ultimatealarm.app` first and leave `-g` out:

```bash
./gradlew :app:assembleDebug && adb install -r -g app/build/outputs/apk/debug/app-debug.apk
```

Open the app and make it ring in five seconds:

```bash
adb shell am start -n com.ultimatealarm.app/.MainActivity
adb shell am broadcast -a com.ultimatealarm.app.debug.CONTROL -p com.ultimatealarm.app --es cmd test --ei seconds 5
```

This always rings with Math and has no snooze. For everything else, save an alarm in the
editor, then move the emulator's clock to just before it. This makes an alarm set for 07:00
on 23 December ring in ten seconds:

```bash
adb root && adb wait-for-device shell settings put global auto_time 0 && adb shell date 122306592026.50
```

`docs/DEMO.md` shows how to reach every challenge, and `DebugControlReceiver.kt` has the other
commands. Lock the phone before it rings, or the banner covers the clock.

Because of `-read-only`, a restarted emulator is a new phone: no app, no alarms, first launch.
When you're finished, stop your own emulator with `adb emu kill`.

## Step 1: see the app for yourself

Agents can't share one emulator. So you capture the app once, before the workflow, and they
all work from the same pictures.

Capture:

- every screen in `MainActivity`'s `NavHost`, with its dialogs, empty and filled, in light and
  in dark
- the ringing screen with each of the eight challenge types: at the start, after a wrong
  answer, and nearly done; also a chain, a snooze that asks for a challenge, and the
  emergency stop. It looks the same in light and dark, so once is enough
- what shows outside the app: notifications, the sunrise screen, the wake-up check, the
  widget and the quick settings tile
- the list, the editor and the ringing screen once more at 200 % font size, and once more
  with the phone turned

Keep the pictures in one folder outside the repo, with names an agent can choose from, such
as `list-dark.png` and `ringing-color-hunt.png`. This step is done when every item has a
picture, or a line that says why it couldn't be taken.

Then measure today's numbers, so session 5 can compare. Do it while nothing else is running,
on the release build signed for testing (`r8Test` is debuggable, which makes it slower):

```bash
RELEASE_DEBUG_SIGNED_DRY_RUN=true ./gradlew :app:assembleRelease && adb install -r -g app/build/outputs/apk/release/app-release.apk
```

Take the cold start (the median of five runs of `am start -W`), the APK size, and the slow
frames on the list and the ringing screen (`dumpsys gfxinfo`). This build has no debug
commands, so ring it with "Test my alarm". Also run the full check from `CLAUDE.md` and note
its result and time.

## Step 2: the workflow

Run this step as a workflow with up to 25 agents.

**Thirteen finders, one topic each:**

1. **Alarm delivery and storage.** `schedule/` and `backup/` in `:domain`, `scheduling/` and
   `data/` in `:app`. What could make an alarm late, missing or lost.
2. **Ringing and sound.** `audio/`, `model/` and `wake/` in `:domain`, `ring/` and `wake/` in
   `:app`. What could make a ringing alarm go quiet, get stuck or disappear.
3. **Challenges.** `challenge/`, `color/`, `ocr/` and `activity/` in `:domain`, `camera/`,
   `sensors/` and `ui/challenge/` in `:app`. Could someone who just woke up get stuck in one?
   Could someone finish one from bed?
4. **Architecture.** Where logic sits, how screens hold their state, navigation, injection.
   What rebuilding every screen would touch, and what to change first so that it goes well.
5. **Tests and build.** What would break without a test noticing if every screen were rebuilt.
6. **Getting started.** First launch, permissions, the first alarm.
7. **Setting alarms.** The list, the editor, the nap timer, registering a code or a text.
8. **Waking up.** The ringing screen, all eight challenges, snooze, emergency stop, sunrise,
   the wake-up check, and the moment after.
9. **Everything around it.** Statistics, settings, widget, tile, notifications, and the
   wording of the whole app.
10. **Visual design.** Hierarchy, spacing, consistency, icons, light and dark, judged over
    all pictures as one set.
11. **Motion, touch and sound feedback.** Where something changes and the app doesn't show
    it, and what showing it would cost in battery.
12. **Accessibility.** TalkBack order and labels, switch access, contrast measured from the
    pictures, target sizes, time limits.
13. **Speed, battery, privacy and security.** Start-up, needless redrawing, camera and sensor
    use, drain overnight, exported components, what goes into backups and logs.

Finders 6 to 12 start from the pictures, then go to the code to explain what they see. Every
finder reports all it can back up, small points included. Filtering comes next.

**Seven verifiers, two finders' results each:** try to prove each finding wrong. Read the
code around it, look at the picture, run a test in a throwaway worktree if that settles it. A
finding stands when someone else could confirm it in a minute from the evidence given. If only
the emulator can settle it, the verifier returns the exact steps, and you run them after the
workflow. A finding without a verdict is marked unverified and stays in.

**One last agent** gets the findings that stand and the list of pictures, and names what
nobody looked at. Send up to four more agents into those gaps, and verify what they bring
back yourself.

## Step 3: write `docs/review/findings.md`

1. **Where the app stands**, in one paragraph.
2. **Findings**, by area and worst first, all in this shape:

   ```markdown
   ### U-07 Turning the phone in the editor loses everything you entered
   Severity: high · Size: small · Checked: seen on API 37 · Decision: do
   What happens, and what it means for someone setting or stopping an alarm.
   Evidence: file and line, picture, or the steps that show it.
   Suggestion: what to change, and which SPEC or ADR entry that touches.
   ```

   - **ID:** E engine, A architecture, Q tests, build, speed, privacy, U using the app, V look
     and motion
   - **Severity:** `critical` means an alarm might not ring, go quiet or stop without its
     challenge, or data is lost. `high` means someone can't do what they came for, or loses
     work. `medium` is slow, confusing or inconsistent. `low` is polish.
   - **Size:** `small` is one or two files, `medium` one screen or package, `large` several
     pull requests
   - **Decision:** `do`, `later` or `no`. Fill in your own suggestion, so I only have to name
     the ones I'd change.
3. **Worth keeping:** what works well and a redesign should protect.
4. **What a redesign touches:** for each screen, its composables, where its state lives, and
   the tests and documents that depend on it.
5. **Today's numbers**, each with the command that gave it.
6. **Not checked**, and why.

Set yourself no length target. Keep each point tight, and leave no confirmed point out,
because this is the full record. Put the pictures that findings refer to in
`docs/review/pictures/`, 540 px wide.

The repo is public. If you find a security hole that someone could use, tell me in the chat
and keep it out of the file.

## Step 4: stop and ask me

Show me the ten findings that matter most, in plain words, with pictures where they help.
Then every other finding in one line with your suggested decision, `later` and `no` first,
and what you couldn't check. Ask which decisions I'd change. Put my answers in the file,
commit, and open a pull request with the documents only.
