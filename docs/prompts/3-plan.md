# Session 3: plan the work and write the briefs

Turn the approved findings and the approved design into a series of small pull requests, and
write a brief for each. A new session with that brief and the repo has to be able to build it
without asking anyone.

Work in two workflows with a stop between them, because I approve the plan before any brief is
written. Where an installed skill asks for other steps or its own kind of plan, follow this
file. App code stays as it is in this session.

## Read first

Run `git fetch origin` and `git merge --ff-only origin/main`.

- `docs/review/findings.md`: the findings marked `do`, and "What a redesign touches"
- `docs/design/spec.md`, `docs/design/screens/` and `docs/design/assets/`
- `docs/design/look/`, for the 3D scene
- `docs/SPEC.md` and `docs/DECISIONS.md`
- `docs/prompts/4-build.md`: what a builder does with every brief, so leave that out of the
  briefs
- "Running the app on this Mac" in `docs/prompts/1-review.md`: what a check on the emulator can
  do. Step 1 of `docs/prompts/5-second-review.md` sets up one with Android 8.0

If a file is missing, or the findings have no decisions yet, tell me and stop.

## What the plan has to respect

**The alarm**

- **The sound comes first.** `RingingService` plays the alarm, and the ringing screen runs in
  the same process. If the screen crashes, the ring starts again within two seconds, with the
  challenge back at the start. But a second crash within two minutes can silence the alarm for
  good (point 17 in `docs/prompts/1-review.md`). So the fix for that is merged before anything
  changes on the ringing screen. That fix also adds a small plain ringing screen that stays for
  good, with Math and the emergency stop. After a crash the ring goes on with it, because
  Compose can't catch an error inside a screen. What can be caught, such as an error in the 3D
  scene, falls back to flat.
- **An alarm in the list is always armed.** Whatever saves, changes, imports or brings back an
  alarm also schedules it, even if someone leaves the app in between.
- **3D can crash where Kotlin can't catch it,** inside the phone's graphics driver. So on the
  ringing screen it starts only once the alarm is sounding and the challenge can be used. A
  marker is on disk, in device-protected storage, before the first frame, and is cleared only
  when the scene closes. The scene also closes when the phone's screen turns off or another app
  comes to the front, because Android can end an app in the background without telling it. If
  the marker is still there the next time a scene would start, on any screen or in the same
  ring after a crash, that phone stays on the flat version until the next app update (go by
  `lastUpdateTime`, because builds made on this Mac all have version code 1). It also stays
  flat with reduced motion, in battery saver, without OpenGL ES 3.0, and when frames come too
  slowly.
- **The first 3D task is a trial on a real phone.** The frame times in `docs/design/look/` come
  from an emulator that uses this Mac's graphics chip, so a phone will be slower. The brief
  sets beforehand which numbers mean yes, and what gets built on a no. They are measured on the
  release build signed for testing (step 1 of `docs/prompts/1-review.md`), once with Math and
  once with a camera challenge: frame time at the size shown, keys that respond at once, app
  size, and heat and battery over a ten-minute ring. `dumpsys gfxinfo` doesn't count what
  OpenGL draws, so the brief says how else to take the frame time. The trial also crashes the
  app twice in the middle of a ring, in each of the two ways that point 17 names (the driver's
  way only works on the emulator): each time the alarm has to sound again within seconds, with
  the screen flat.
- **The trial comes early, the other 3D tasks in the last waves,** so every screen is built
  flat first. If `adb devices` shows no phone, the builder gives me the steps and leaves the
  trial's brief `open`. Until my numbers are in it, 3D stays off, and only the other 3D tasks
  and the last clean-up wait for it.

**The order**

- **Every merge leaves an app I could ship.** A new screen's last pull request removes the old
  one, so for a while the app mixes both looks.
- **Pictures before changes.** Only Math, Memory and Type a phrase have reference screenshots
  today, without the ringing screen around them. The pull request that changes a screen records
  today's version in its first commit, so the second one shows before and after. Draw
  challenges in `RingingTheme`, the only place they appear. Where a screen opens the camera, a
  sensor or its view model itself, or takes the time or a random problem from the phone, that
  first commit also lets a test hand these in: through a parameter where that's enough, or else
  by splitting off the part that only draws.
- **Three colour sets, one theme.** A set is only a list of values for the same named roles, so
  no screen knows which one is on. A unit test holds every pair in the design's contrast table to
  the contrast rule, in all three. Reference screenshots show Daybreak, plus one screen in each
  other set. The set someone chose goes into the backup like the other settings. It's kept in
  device-protected storage, because an alarm can ring before the phone is first unlocked, and
  `SettingsStore` can't be read then. Whatever goes wrong with it, the alarm rings, in Daybreak.
- **Tasks in the same wave touch different files, documents included.** So each screen gets its
  own screenshot test and its own strings file for all its texts, such as
  `strings_ringing.xml`. Every name in it starts with `ringing_`, because the same name in two
  files stops the build. The new theme and the shared parts are built beside the old ones, so a
  screen's pictures change only when it moves over.
- **Shared files wait for the last wave.** One small task there reads every pull request and
  updates the count in `HardcodedTextTest`, `docs/STRINGS.md`, `docs/DEMO.md`,
  `docs/DECISIONS.md`, `docs/ROADMAP.md`, `README.md` and `CHANGELOG.md`. A task's status lives
  in its own brief. An ADR that a builder has to write gets its number now, counting on from
  the highest one in `docs/DECISIONS.md` and in open pull requests.
- **I can review each pull request in one sitting:** about 400 new lines, or 600 for a whole
  screen, not counting tests, pictures, documents, texts and code that only moves. What changes
  how alarms are saved or armed gets its own pull request, apart from the new look.
- **The repo has its own tripwires:** `HardcodedTextTest` (the number of inline texts may only
  go down, and it doesn't see the ones in `showSnackbar`), `BaselineProfileTest` (it doesn't
  notice a new package, which needs its own lines in `baseline-prof.txt`), the checks against
  network permissions, `docs/DEMO.md`, which quotes button labels, and `app/src/androidTest`,
  which needs an emulator and checks texts, positions and colours on the ringing screen.
  ADR-031 allows Robolectric only for screenshot tests, so decide once, in an ADR, whether
  tests of how a screen behaves may use it too.
- **1.0 comes after this work.** Store pictures and the demos on a real phone need the final
  screens. What `docs/ROADMAP.md` lists under "Needs a human" stays with me.

## Stage 1: the plan

Run this as a workflow with up to 12 agents.

**Four planners** work alone, each with one priority:

1. **Safety:** order the work by what could stop an alarm.
2. **The person:** what makes tomorrow morning better soonest.
3. **Foundations:** theme, components, state and navigation first, screens after.
4. **Least work:** the shortest way to a 1.0 worth shipping, and what to leave out.

Each returns an ordered list of pull requests with their files and dependencies, what it leaves
out and why, and its biggest risk.

**Three judges** score all four plans. Is the alarm safe after every merge? Does each pull
request stand on its own? How early is the riskiest guess tested? How few sessions do I have to
start, and how many can run at once? Build on the best plan and add what the others do better.

**One agent attacks the result.** It looks for a finding, a screen or a movement without a
task, a pull request that breaks the app until the next one lands, two tasks in one wave that
share a file or a name one of them changes, a file that uses what a task changes but isn't on
its list, and stored data that needs migrating. Fix what it finds.

**Then write it to `docs/plan/plan.md`, stop, and show me the plan in plain words:** the order,
what's in and what's out, what can run at the same time, the three biggest risks, and each
decision you need from me, with what it changes for someone using the app and what you'd
choose. Wait for my yes, which covers the second workflow too, and put my answers into the plan
before you go on.

## Stage 2: the briefs

Run this as a second workflow with up to 25 agents; repairs and second looks come on top.

**One writer per area of the code,** so briefs that touch the same files come from one hand.
Each first returns the new entries its briefs need in `docs/SPEC.md` and `docs/DECISIONS.md`,
and one agent numbers them and writes them in. Then come the briefs, those for shared parts
first, because the others use their names.

**One checker per writer,** who gets only the plan, the briefs and the repo, and builds each
brief on paper:

- Every path, name, text and ID exists, or is created by this brief or one it depends on.
- Every rule above that concerns its builder is in it.
- Each test, followed through today's code and then through the finished code with the brief's
  own values, fails and passes as the brief says. Every check by hand can be run.
- Each sentence of a new entry in `docs/SPEC.md` has a test or a check that fails without it.
- Nothing is left to guess, such as what happens when a second tap, another screen or another
  alarm comes while something is still running.

The writer fixes what the checker found, and the checker looks again, at most twice. Then
compare the briefs of each wave: no file may be in two of them. Where the design says nothing,
decide with the alarm's safety first, and show me at the end each such choice that someone
would see or hear. Settle what else is open yourself, or ask me.

A brief is a file such as `docs/plan/tasks/T07-ringing-screen.md`:

```markdown
# T07 Ringing screen in the new look
Status: open · Wave: 3 · Depends on: T03, T05 · Size: medium
Goal: what is different for the person once this is merged
Answers: U-02, V-04, R-140
Design: docs/design/screens/ringing-math.png, spec section "Ringing"
Decided here: what the design leaves open, what you chose, and why
Change: each file and what happens in it, down to names and exact wording
Provides: names that later tasks use
Leave alone: what looks related but belongs to another task
Tests first: each test, its file, and why it fails today, or what it guards if it passes
Check by hand: what to do beyond step 6 of 4-build, what should happen, which pictures to compare
Documents: what to update
Done when: statements that are either true or not
Found on the way: (filled in by the builder)
```

Status is `open`, `done` or `dropped`.

## Leave behind

- `docs/plan/plan.md`: every task with its ID, title, wave, dependencies and size; the commit
  on `main` the plan starts from, because session 5 reviews everything after it; what was left
  out, and why
- `docs/plan/tasks/`: a brief for each task
- `docs/review/findings.md`: the new Decision for every finding I postponed or dropped
- `docs/SPEC.md`: an entry for every new behaviour, and a correction where the design changes
  an old one
- `docs/DECISIONS.md`: an ADR for each decision made here
- `docs/ROADMAP.md`: a pointer to the plan, and under "Deferred" one to the findings marked
  `later`

Commit, and open a pull request with the documents only.
