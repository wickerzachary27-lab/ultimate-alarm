# Session 5: second review

Decide whether the redesigned app is ready for 1.0. Form your own view from the app and the
code before you read what the builders wrote about it.

First run `git fetch origin` and `git merge --ff-only origin/main`. If a brief in
`docs/plan/tasks/` is still `open`, tell me which and stop.

Review everything on `main` since the commit that `docs/plan/plan.md` starts from. If
`docs/review/second-review.md` exists already, this is a repeat. Then review only what changed
since the commit it names, check that each fix I said yes to works, capture only the screens
that changed, let the release build ring once, and run only the finders those changes touch.

App code stays as it is in this session. Where an installed skill asks for other steps, follow
this file.

## Step 1: see the app for yourself

Capture and measure the app the way `docs/prompts/1-review.md` describes under "Running the app
on this Mac" and "Step 1". Start with every picture in `docs/design/screens/`, with the same
name and size, so everything can be compared. From the list in "Step 1", take only what those
don't show. "Pictures" in `docs/review/findings.md` says how to reach the harder states. If the
ringing screen has 3D, take it with 3D on and off, and take the frame times the way the trial
did.

Before you put the debug build back, let the release build ring again with motion on, record it
(`adb shell screenrecord`), and look at that and at the design's other movements. CI never
rings this build and runs with animations off. Do the same on Android 8.0, the oldest version
the app supports. Its image is on this Mac, only the device is missing:

```bash
$ANDROID_HOME/cmdline-tools/latest/bin/avdmanager create avd -n UltimateAlarm_26 -k 'system-images;android-26;default;arm64-v8a' -d pixel
```

Start it with the usual line and this name. It rings when `adb shell dumpsys audio` has a line
with `state:started` and `usage=4`.

## Step 2: the workflow

Run this step as a workflow with up to 25 agents. Only finder 4 uses the emulator. The others
work from your pictures and the code, and return the exact steps for anything only the emulator
can settle. You run those afterwards, on a freshly started emulator.

**Thirteen finders, one topic each:**

1. **Findings.** Is every finding marked `do` in `docs/review/findings.md` really solved? One
   whose briefs are all `dropped` was my choice.
2. **Tasks.** Is every line under "Done when" true in the app today, in every brief in
   `docs/plan/tasks/` that isn't `dropped`? Collect what the builders left under "Found on the
   way", and from their pull requests what they did differently and what I still have to try on
   a phone.
3. **Setting an alarm.** Everything that changed on first launch, in the permissions, the list,
   the editor, registering a code or a text, undo, the nap timer, backup and restore, the
   settings, statistics, widget, tile and notifications, and in updating over the old version.
   What could make an alarm late, missing, lost or shown wrong.
4. **The alarm itself.** Everything that changed from the pre-alarm and the sunrise to the
   moment after the last right answer, snooze and the wake-up check included. Try to make it go
   quiet, get stuck or stop without its challenge: a killed process, a crash while drawing, two
   crashes in a row, a turned phone, a locked phone, one not unlocked since `adb reboot` (set a
   PIN first, and choose Cobalt, which has to show; a moved clock resets), no camera, 200 % font
   size, two alarms at once, a phone in Arabic (06:30 must not read 03:60).
5. **The design.** The app against `docs/design/spec.md`, motion included, and your pictures
   next to `docs/design/screens/`, screen by screen.
6. **Accessibility.** TalkBack, switch access, 200 % font size, motion turned off, states told
   by colour alone, and the contrast of every screen in light and dark, measured from the
   pictures against the rule and the table in `docs/design/spec.md`. Where a colour set has no
   picture, compare the app's values with the spec's.
7. **Speed, size, battery, privacy and security.** Today's numbers against the ones in
   `docs/review/findings.md`; a worse one needs a good reason. What the new motion drains, and
   what changed in permissions, exported components, backups and logs.
8. **Architecture.** Two themes or two versions of a component still living side by side, dead
   code, decisions that slipped from `:domain` into `:app`.
9. **Tests.** For the tests that matter most, break what they protect in a throwaway worktree
   and see whether they fail.
10. **Documents.** `README.md`, `CHANGELOG.md`, `PRIVACY.md`, `CLAUDE.md` and every file
    directly in `docs/` against the app.
11. to 13. **The changes themselves.** Three agents split the merged pull requests and read
    every changed line.

Every finder also checks its topic against `docs/SPEC.md` and "Worth keeping" in
`docs/review/findings.md`, because no picture shows what got lost.

**Seven verifiers, two finders' results each,** try to prove each finding wrong, by the rules
in step 2 of `docs/prompts/1-review.md`. What `docs/review/findings.md` or an earlier second
review marks `later` or `no`, or an ADR keeps on purpose, counts only if it got worse. **One
last agent** names what nobody looked at, and up to four more follow it up.

## Step 3: write `docs/review/second-review.md`

1. **The verdict first:** ready, ready after these fixes, or not ready. Ready needs CI and the
   emulator tests green on the reviewed commit (`gh run list --commit <full SHA>`), because a
   restart, Doze and most older Androids are tested only there.
2. The findings, in the shape session 1 used, with their pictures in
   `docs/review/pictures/second/`.
3. The numbers, before and after.
4. The commit you reviewed.
5. What you couldn't check, and why.
6. What only I can do before the `v1.0.0` tag, in order, and what can wait: the list under
   "Needs a human" in `docs/ROADMAP.md`, and what the pull requests ask me to try on a phone.
   The demo pictures end up in this public repo, so say how to keep my home, notifications and
   names out of them.

On a repeat, replace the verdict and the commit, and keep point 6 and the earlier findings,
each with my decision and what became of it.

Each confirmed finding of medium severity or worse gets a brief, `docs/plan/tasks/F01-….md`, in
the format of `docs/prompts/3-plan.md` and by its rules on waves and ADR numbers. It lists
every document its change touches, because no later task updates them. Finding IDs and `F`
numbers continue after the highest ones already used. Where only a document is wrong, correct
it yourself in this pull request.

The repo is public. A security hole that someone could use goes in the chat, not in a file,
with a prompt for a session that fixes it.

## Step 4: stop and ask me

Give me the verdict, what you couldn't check and the fixes you'd insist on, in plain words,
then every other finding in one line. Ask which ones to do. Put my answers in the files: a
brief for each one I choose, `dropped` on the other briefs, and what waits until after 1.0
under "Deferred" in `docs/ROADMAP.md`. Commit, and open a pull request with the documents only.

A fix I turned down no longer holds up the verdict, but name it there. If nothing is left to
build and every check is green, change the verdict to ready.

If the verdict is ready, end with the list in point 6.
