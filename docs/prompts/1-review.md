# Session 1: review the app

Review Ultimate Alarm from end to end and write down everything that should change before
1.0: the code and its architecture, the engine that runs on the phone (there is no server,
and the app stays offline), and the UI and UX, from layout and wording to motion and
accessibility.

The result is one file, `docs/review/findings.md`. The design and planning sessions work
from it and won't go back to the code to fill gaps, so it has to stand on its own. App code
stays as it is in this session.

Where an installed skill asks for other steps, such as brainstorming or its own review format,
follow this file.

First run `git fetch origin` and `git merge --ff-only origin/main`.

## What we know already

**Earlier reviews.** ADR-027 and ADR-029 in `docs/DECISIONS.md` record two reviews of
reliability, challenges, accessibility, platform behaviour and the build. Nobody has reviewed
how the app looks and moves, how the UI code is structured, or speed and battery. Put most of
the effort there. In the engine, look for what those reviews missed. What ADR-021 to ADR-029
kept on purpose is settled unless you bring new evidence; most of it is in ADR-028.

**The look will be replaced.** The new one is "Get up": digits in 3D that lie in a heap and
stand up as you solve the challenge, with a new font and three colour sets to choose from in
the settings. So findings about today's exact colours and fonts are wasted. Say what any look
has to get right here: what should stand out, which states look alike, what competes for
attention.

**Confirmed on an emulator.** Include these in the findings unless `main` has a fix by now, and
use your time to find others:

1. Text without a colour of its own, the Math problem above all, is black on near-black while
   ringing. Pull request #50 fixes it, and #60 fixes point 9. If they aren't merged yet, don't
   wait for me: merge both into a throwaway clone outside this folder, and read, run and
   measure that instead of `main`. Push nothing from it, and say so in the findings.
2. When the phone is unlocked, the "Tap to open the challenge" banner covers the clock on the
   ringing screen, and was still there a minute later. After a crash on an unlocked phone only
   the banner comes back.
3. In light mode the status bar icons are white on white on every screen in `MainActivity`, and
   the window behind the app is near-black, which shows while it starts. Both come from
   `res/values/themes.xml`. The ringing screen is always dark and needs its icons white.
4. Turning the phone in the alarm editor loses everything you entered except the time.
5. One tap on "Delete" removes an alarm, with no question and no undo.
6. The editor opens with the keyboard over half the form, and "Save" is at the very end.
7. After the last right answer the ringing screen just closes. Only Color Hunt says you did it,
   for about a second.
8. The app answers a tap with no motion or vibration of its own: what moves comes with the
   libraries, such as ripples and a fade between screens. Nothing checks whether the phone asks
   for reduced motion.
9. The camera picture is drawn larger than its box and hides what's above it.
10. In Color Hunt, "Snooze" and the emergency stop slide off the bottom edge as soon as a result
    or a hint appears.
11. The theme sets eight colours and Material fills in the rest. So pale and outlined buttons,
    chips, the time field, keys, tiles and empty progress bars stand out by only 1.06 to 2.05
    to 1, light or dark. Chosen chips and Memory's tiles need 3 to 1, because nothing else
    marks them.
12. What's drawn over the camera picture, the aiming square and the frames around words, has no
    outline and disappears on white paper.
13. On the sunrise screen "Good morning" fades into the background as it gets lighter.
14. In the statistics the bars hang from the top, snoozes and wake-ups look alike, and only the
    colour red marks an emergency stop.
15. Seen on an overloaded emulator, so find out whether a slow phone gets there. When loading
    the alarm takes longer than 2 seconds, it rings with Math instead of its own challenge and
    without its snooze (`LOAD_TIMEOUT_MS` in `RingingService.kt`, `LOAD_WAIT_MS` in
    `RingingActivity.kt`). And when Android's media service hangs, `AlarmPlayer` blocks the
    main thread, and with it the watchdog that should switch to the next sound.
16. In the dark, Color Hunt should offer the backup challenge after 20 seconds. But the time is
    only checked when the camera picture changes (`tooDarkTooLong` in `ColorHuntUi.kt`), and in
    a completely dark room it may not: on the emulator the offer stayed away for 45 seconds.
17. **The most serious one:** a crash while ringing can silence the alarm for good. After a
    first crash it sounds again within seconds. What a second one within two minutes does
    depends on where it happens:
    - *In the app's own code* (`adb shell am crash com.ultimatealarm.app`): Android shows
      "Ultimate Alarm keeps stopping", and the alarm plays on behind that. But the rescue
      alarm, due after 90 seconds, goes to the crashed process and is lost. "Close app" then
      ends the sound, and nothing brings it back. On Android 8.0 the message comes at the first
      crash.
    - *In a graphics driver*, which 3D could cause
      (`adb shell "su 0 sh -c 'kill -SEGV \$(pidof com.ultimatealarm.app)'"`): silent at once,
      until the rescue alarm rings about 80 seconds later. Android itself would wait half an
      hour before it starts the ringing service again.

    The rescue alarm is armed only once that service runs, about a quarter of a second after
    Android's wake-up call. An app that died before that had nothing armed at all (seen once,
    when the emulator was overloaded). No crash is known today, but a redesign is where one
    could come from.
18. An alarm can be in the list, switched on, and never ring, if someone leaves at the wrong
    moment: the app right after "Save", or the settings right after importing a backup. Storing
    and scheduling run in the view model's scope, which ends with the screen. A test that
    cancels `AlarmCoordinator.save` in between showed it; the import is only read in the code.
19. **A restart in the middle of a ring can silence the alarm for good.** Seen on Android 17
    without a PIN, with the app's widget or tile in use and the battery exception not granted:
    it rings again, Android mutes it within 50 seconds, then stops the service.
    `RingingService.onDestroy` leaves `RingingSession` set, so the rescue alarm and all later
    ones join that dead ring and make no sound.
20. Two fingers lifted together on Memory's last tile skip the next challenge of a chain (seen
    in a unit test), because `RingingScreen` moves on each time a step reports success.
21. Other settings can silence it too, and the app doesn't warn: Do Not Disturb that blocks
    alarms (seen), and battery use "Restricted" on Android 10 to 13 (only read in the code).
22. Small things: the switch of an alarm that's off is still called "enabled" for TalkBack, the
    pre-alarm's notification ("Gentle wake-up") doesn't say which alarm is coming and appears
    twice with the sunrise on, the clock in the launcher icon sits above and left of the
    middle, and the widget has no preview in Android's widget list.

## Running the app on this Mac

Your shell forgets exports between commands, so start every Gradle, emulator and `adb` command
with this line. When you pipe Gradle into `tail`, add `set -o pipefail`, or a failed check
looks like a passed one.

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ANDROID_HOME=$HOME/Library/Android/sdk ANDROID_SERIAL=emulator-5580
```

Other sessions may have emulators running. If `adb devices` already lists `emulator-5580`, use
another even number from 5554 to 5584, both in this line and as the `-port` below.

A busy Mac gives wrong results: Math instead of the alarm's own challenge, a camera that gives
up, a start that takes ten seconds. When `uptime` shows a load above 50, repeat whatever went
wrong before you believe it, and measure times only once it's quiet.

After session 1, `docs/review/tools/` has small scripts for this: tap by text, solve Math,
measure contrast.

Start the emulator in the background:

```bash
$ANDROID_HOME/emulator/emulator -avd UltimateAlarm_Pixel -port 5580 -read-only -camera-back emulated -no-window -no-audio -no-boot-anim -no-snapshot -gpu host
```

Keep `-camera-back`. Without it the app sees through this Mac's webcam, and your pictures end
up in a public repo. To hold something in front of the camera, start it with
`-camera-back imagefile:<picture.png>` instead. Make the picture 1280 × 960 and put what
matters around the point 360 × 480, because the app sees only the left 720 pixels. You can
replace the file while the emulator runs: the camera reads it again each time it opens. While
an alarm rings, turning the screen off for four seconds and on again makes it reopen.

Build and install. `-g` grants the permissions, and the second line the battery exception. To
see the first launch and the permission screens, run `adb uninstall com.ultimatealarm.app` first
and leave both out:

```bash
./gradlew :app:assembleDebug && adb install -r -g app/build/outputs/apk/debug/app-debug.apk
adb shell dumpsys deviceidle whitelist +com.ultimatealarm.app
```

Open the app and make it ring in five seconds:

```bash
adb shell am start -n com.ultimatealarm.app/.MainActivity
adb shell am broadcast -a com.ultimatealarm.app.debug.CONTROL -p com.ultimatealarm.app --es cmd test --ei seconds 5
```

This always rings with Math and has no snooze. With `--es cmd alarm --ei minutes 2` instead,
you get a saved alarm with Math and snooze. For everything else, save an alarm in the editor
(press Back once its keyboard is up, or your taps type digits), then move the emulator's clock
to just before it. Switch the other alarms off first, because each one the clock jumps over
rings too. This makes an alarm set for 07:00 on 23 December ring in ten seconds:

```bash
adb root && adb wait-for-device shell settings put global auto_time 0 && adb shell date 122306592026.50
```

Turn the screen off before it rings (`adb shell input keyevent KEYCODE_SLEEP`), or the banner
covers the clock. The emulator has a lock screen only once you set a PIN:
`adb shell locksettings set-pin 1234`. To unlock it, run `adb shell wm dismiss-keyguard`,
`adb shell input text 1234` and `adb shell input keyevent KEYCODE_ENTER`.
`adb shell locksettings clear --old 1234` takes the PIN away again.

For a ring before the phone was first unlocked, set a PIN, save an alarm three minutes ahead,
run `adb reboot`, and don't unlock. The restart puts a moved clock back, so leave the clock
alone here.

Moving the clock schedules every alarm again, and so does saving one. To test the scheduling
itself, set an alarm a few minutes ahead and wait.

`docs/DEMO.md` shows how to reach every challenge, and `DebugControlReceiver.kt` has the other
commands. For the ones that need movement, repeat these with
`adb emu sensor set acceleration <x:y:z>`:

- Shake: `38:9.8:0`, `0:9.8:0`, `-38:9.8:0`, `0:9.8:0`, 80 ms apart
- Steps: `0:13.5:0`, `0:6.5:0`, 170 ms apart
- Squats: `0:6:0`, `0:13.5:0`, 500 ms each, then `0:9.8:0` for 250 ms
- Jumping jacks: `0:24:0` for 120 ms, `0:9.8:0` for 550 ms

What helps with pictures. Switch first and open the screen afterwards: changing dark, size or
font rebuilds it, which closes dialogs, empties the editor and puts the challenge back to the
start.

- `adb shell cmd uimode night yes` switches to dark.
- Before you open the app, set the design's size, 390 × 844 dp: `adb shell wm density 320` and
  `adb shell wm size 780x1688`. With `720x1280` it's the small phone (360 × 640 dp).
  `wm size reset` and `wm density reset` undo it.
- `adb shell settings put system font_scale 2.0` sets the font size. To turn the phone, set
  `accelerometer_rotation` to 0 and then `user_rotation` to 1 the same way. To turn motion off,
  use `adb shell settings put global animator_duration_scale 0`.
- `adb shell screenrecord --time-limit 9 /sdcard/x.mp4` records what moves.
  `ffmpeg -i x.mp4 -vf fps=5,scale=270:-1,tile=9x5 -frames:v 1 sheet.png` puts it on one sheet.
- Fill the list by importing a file in the settings (`Backup.kt` has its format), and the
  statistics through `adb root` and `sqlite3`, table `wake_events`.
- `uiautomator dump` waits until the screen is still, so run it just before `screencap`. It
  also tells you where to tap, and where the text is when you measure contrast. `ffmpeg` turns
  a picture into raw pixels; Pillow isn't installed.

Because of `-read-only`, each new start of the emulator brings back the same state: no alarms,
first launch, and an old build of the app. Install yours before you open it. When you're
finished, stop your own emulator with `adb emu kill`.

## Step 1: see the app for yourself

Agents can't share one emulator, so you capture the app once, before the workflow, for all of
them.

Capture:

- every screen in `MainActivity`'s `NavHost`, scrolled to the end, with its dialogs, empty and
  filled, in light and in dark; also a permission missing or refused, an alarm skipped and one
  switched off, a nap running, the editor's options for each challenge, and the messages in the
  settings
- the ringing screen with each of the eight challenge types, OCR and Activity in each mode: at
  the start, after a wrong answer, and nearly done; also Color Hunt in front of something
  white, a chain, a snooze that asks for a challenge, no snooze left, the emergency stop held,
  asking, after a wrong answer and after 15 minutes, too dark, the backup challenge taking over
  from the start and halfway, a second alarm, and a ring before the first unlock. It looks the
  same in light and dark, so once is enough
- what shows outside the app: notifications, the sunrise screen at its start, middle and end,
  the wake-up check, the widget, the quick settings tile and the launcher icon
- the list, the editor, and ringing with Math, Color Hunt and Type a phrase once more at 200 %
  font size on the small phone, and once more with the phone turned

Keep the pictures in `captures/` in your worktree, which git ignores, with names an agent can
choose from, such as `list-dark.png` and `ringing-color-hunt.png`. Keep the `uiautomator dump`
of each beside it: only that has the labels, their order and the real size of what you can tap.
This step is done when every item has a picture, or a line that says why it couldn't be taken.

Then measure today's numbers, so session 5 can compare. Do it while nothing else is running, on
the release build signed for testing (not on `r8Test`, because R8 doesn't optimise a debuggable
build):

```bash
RELEASE_DEBUG_SIGNED_DRY_RUN=true ./gradlew :app:assembleRelease && adb install -r -g app/build/outputs/apk/release/app-release.apk
```

Take these, and note the load from `uptime` beside each:

- the cold start: the median `TotalTime` of five runs of
  `adb shell am start -S -W -n com.ultimatealarm.app/.MainActivity`
- the APK size
- the slow frames on the list and the ringing screen:
  `adb shell dumpsys gfxinfo com.ultimatealarm.app reset`, scroll ten times or solve the
  problems, then the same without `reset`. This build has no debug commands, so ring it with
  "Test my alarm"
- the full check from `CLAUDE.md`: its result

Then install the debug build again, because the steps the verifiers send back need its commands.

## Step 2: the workflow

Run this step, and only this one, as a workflow with up to 25 agents.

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
   Every colour that doesn't come from the theme, because the new look has three sets of them.
5. **Tests and build.** What would break without a test noticing if every screen were rebuilt,
   and what is fragile in the workflows, `scripts/` and the release build.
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
12. **Accessibility.** TalkBack order and labels, switch access, target sizes, time limits,
    states told by colour alone, and contrast where new colours won't fix it by themselves.
13. **Speed, battery, privacy and security.** Start-up, needless redrawing, camera and sensor
    use, drain overnight, exported components, what goes into backups and logs, and whether
    `PRIVACY.md`, `docs/PLAY_POLICY.md` and `docs/STORE.md` say the same.

Finders 6 to 12 start from the pictures, then go to the code to explain what they see. Every
finder also checks its topic against `docs/SPEC.md`, because no picture shows what's missing.
It reports all it can back up, small points included, and what works well, what it looked at
and what it couldn't check. Filtering comes next.

**Seven verifiers, two finders' results each:** try to prove each finding wrong. Read the code
around it, look at the picture, run a test in a throwaway worktree if that settles it, and
remove that afterwards. A finding stands when the evidence given is enough for someone else to
confirm it. If only the emulator can settle it, the verifier returns the exact steps, and you
run them after the workflow. A finding without a verdict is marked unverified and stays in.

**One last agent** gets the findings that stand, what each finder looked at and the list of
pictures, and names what nobody looked at. Send up to four more agents into those gaps, and
verify what they bring back yourself.

## Step 3: write `docs/review/findings.md`

1. **Where the app stands**, in one paragraph.
2. **Findings**, by area and worst first, all in this shape:

   ```markdown
   ### U-07 Turning the phone in the editor loses everything but the time
   Severity: high · Size: small · Checked: seen on API 37 · Decision: do
   What happens, and what it means for someone setting or stopping an alarm.
   Evidence: file and line, picture, or the steps that show it.
   Suggestion: what to change, and which SPEC or ADR entry that touches.
   ```

   - **ID:** E engine; A architecture; Q tests, build, speed, privacy; U using the app; V look
     and motion
   - **Severity:** `critical` means an alarm might be silent or stop without its challenge, or
     data is lost. `high` means someone can't do what they came for, or loses work. `medium` is
     slow, confusing or inconsistent. `low` is polish.
   - **Size:** `small` is one or two files, `medium` one screen or package, `large` several
     pull requests
   - **Decision:** `do`, `later` or `no`. Fill in your own suggestion, so I only have to name
     the ones I'd change.
3. **Worth keeping:** what works well and a redesign should protect.
4. **What a redesign touches:** for each screen, its composables, where its state lives, and
   the tests and documents that depend on it.
5. **Today's numbers**, each with the commands and steps that gave it.
6. **Pictures:** the name of each one you took and, where it took more than opening a screen,
   how you got there. Session 5 takes them again under the same names.
7. **Not checked**, and why.

Keep each point tight, but leave no confirmed one out: this is the full record. Put the
pictures that findings refer to in `docs/review/pictures/`, 540 px wide, and the small scripts
you wrote to tap, solve and measure in `docs/review/tools/`, each with how to call it in its
first lines.

The repo is public, so keep a security hole that someone could use out of the file. Tell me in
the chat, with a prompt for a session that fixes it.

## Step 4: stop and ask me

Show me the ten findings that matter most, in plain words, with pictures where they help.
Then every other finding in one line with your suggested decision, `later` and `no` first,
and what you couldn't check. Ask which decisions I'd change. Put my answers in the file,
commit, and open a pull request that changes nothing outside `docs/`.
