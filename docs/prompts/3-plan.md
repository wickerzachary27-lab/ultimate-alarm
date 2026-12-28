# Session 3: plan the work and write the briefs

Turn the approved findings and the approved design into a series of small pull requests, and
write a brief for each. The brief is all a builder gets. A new session with that brief and the
repo has to be able to build it without asking anyone.

Work in two workflows with a stop between them, because I approve the plan before any brief is
written. Where an installed skill asks for other steps or formats, such as brainstorming or its
own kind of plan, follow this file. App code stays as it is in this session.

## Read first

- `docs/review/findings.md`: the findings marked `do`, and "What a redesign touches"
- `docs/design/spec.md`, `docs/design/screens/` and `docs/design/assets/`
- `docs/design/look/`, if the design uses 3D
- `docs/SPEC.md` and `docs/DECISIONS.md`

If a file is missing, or the findings have no decisions yet, tell me and stop.

## What the plan has to respect

**The alarm**

- **The sound comes first.** `RingingService` plays the alarm, and the ringing screen runs in
  the same process. If the screen crashes, the sound stops until the ring is started again. So
  whatever is new on that screen has to be able to fail without taking the process with it.
- **3D can crash where Kotlin can't catch it,** inside the phone's graphics driver. If the
  design uses 3D, it starts only once the alarm is sounding and the challenge can be used. A
  marker is on disk, in device-protected storage, before the first frame, and is cleared only
  when the scene closes. If it's still there the next time a scene would start, on any screen
  or in the same ring after a crash, that phone stays on the flat version until the next app
  update. It also stays flat with reduced motion, in battery saver, without OpenGL ES 3.0, and
  when frames come too slowly.
- **The first 3D task is a trial on a real phone.** The frame times in `docs/design/look/` come
  from an emulator that uses this Mac's graphics chip, so a phone will be slower. The brief
  sets beforehand which numbers mean yes: frame time at the size shown, keys that respond at
  once, app size, and heat and battery over a ten-minute ring. It also says what gets built on
  a no. If `adb devices` shows no phone, the builder gives me the steps, and 3D stays off, with
  no further 3D task, until I report the numbers.

**The order**

- **Every merge leaves an app I could ship.** Old and new screens live side by side until the
  last one is done.
- **Pictures before changes.** Only Math, Memory and Type a phrase have reference screenshots
  today. A screen gets its references in a pull request before the one that changes it, so the
  second one shows before and after. Where a screen opens the camera, a sensor or its view
  model itself, that first pull request also splits off the part that only draws.
- **Tasks in the same wave touch different files, documents included.** So each screen gets its
  own strings file (such as `strings_ringing.xml`) and its own screenshot test. One small task
  at the end of each wave updates what they share: the count in `HardcodedTextTest`,
  `docs/STRINGS.md`, `docs/DEMO.md`, `docs/DECISIONS.md`, `docs/ROADMAP.md` and `CHANGELOG.md`.
  A task's status lives in its own brief. A task that needs an ADR gets its number now, counting
  on from the last one in `docs/DECISIONS.md` (ADR-031 on 23 December 2026).
- **I can review each pull request in one sitting:** about 400 changed lines, not counting
  tests, pictures and documents.
- **The repo has its own tripwires:** `HardcodedTextTest` (the number of inline texts may only
  go down), `BaselineProfileTest`, the checks against network permissions, `docs/DEMO.md`, which
  quotes button labels, and `app/src/androidTest`, which looks for texts on the ringing screen
  and runs only in CI.
- **1.0 comes after this work.** Store pictures and the demos on a real phone need the final
  screens. What `docs/ROADMAP.md` lists under "Needs a human" stays with me.

## Stage 1: the plan

Run this as a workflow with up to 12 agents.

**Four planners** work alone, each with one priority:

1. **Safety:** order the work by what could stop an alarm.
2. **The person:** what makes tomorrow morning better soonest.
3. **Foundations:** theme, components, state and navigation first, screens after.
4. **Least work:** the shortest way to a 1.0 worth shipping, and what to leave out.

Each returns an ordered list of pull requests with their dependencies, what it leaves out and
why, and its biggest risk.

**Three judges** score all four plans. Is the alarm safe after every merge? Does each pull
request stand on its own? How early is the riskiest guess tested? How much can be built at the
same time? Build on the best plan and add what the others do better.

**One agent attacks the result.** It looks for a finding or a screen without a task, a pull
request that breaks the app until the next one lands, two tasks in one wave that share a file,
and stored data that needs migrating. Fix what it finds.

**Then write it to `docs/plan/plan.md`, stop, and show me the plan in plain words:** the order,
what's in and what's out, what can run at the same time, the three biggest risks, and each
decision you need from me, with what it changes for someone using the app and what you'd choose.
Wait for my yes.

## Stage 2: the briefs

Run this as a second workflow with up to 25 agents.

**One writer per area of the code,** so briefs that touch the same files come from one hand. The
briefs for shared parts come first, because the others use their names.

**One checker per writer,** who gets only the plan, the briefs and the repo, and builds each
brief on paper. Every path, name, text and ID exists, or is created by a brief this one depends
on. Every check can be run. Nothing is left to guess. The writer fixes what the checker found,
and the checker looks again, at most twice. Settle what's still open yourself, or ask me.

A brief is a file such as `docs/plan/tasks/T07-ringing-screen.md`:

```markdown
# T07 Ringing screen in the new look
Status: open · Wave: 3 · Depends on: T03, T05 · Size: medium
Goal: what is different for the person once this is merged
Answers: U-02, V-04, R-140
Design: docs/design/screens/ringing-math.png, spec section "Ringing"
Change: each file and what happens in it, down to names and exact wording
Provides: names that later tasks use
Leave alone: what looks related but belongs to another task
Tests first: each test, its file, and why it fails today
Check by hand: what to do on the emulator, what should happen, which pictures to compare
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
- `docs/SPEC.md`: an entry for every new behaviour
- `docs/DECISIONS.md`: an ADR for each decision made here
- `docs/ROADMAP.md`: a pointer to the plan

Commit, and open a pull request with the documents only.
