# Plan: the redesigned 1.0

Approved by the owner on 1 January 2027, with the decisions at the end.

The plan starts from `main` at **f8c8e10**. The second review (session 5) looks at everything that was merged after
it. 59 tasks in 10 waves, each task one pull request and one session: 1 small, 32 medium, 26 large (about 400 new
lines, or up to 600 for a whole screen, without tests, pictures, documents, texts and code that only moves).

Each task has a brief in `tasks/`, which says everything a builder needs and holds the task's status (`open`, `done`
or `dropped`). This file is the map: what comes when, and why. `choices.md` lists what the briefs decided where the
design says nothing, as far as someone would see or hear it.

## How to work through it

- **One wave after the other.** A wave starts once every pull request of the wave before is merged and `main` is
  green. Tasks of one wave touch different files, so two or three sessions can build at the same time. Under each wave
  stands the order to start them in.
- **T01 is merged first, alone.** It makes the checks trustworthy that every later merge relies on.
- **T02 is merged before anything changes on the ringing screen.** Nothing of wave 2 starts without it.
- **T17 counts as built once its pull request is merged,** although its status stays `open` until the trial on a
  phone. Only T57 and T58 wait for the answer.
- **Every merge leaves an app that could be shipped.** From wave 4 to wave 8 old and new looks stand side by side: an
  old challenge inside the new ringing screen, or old sections inside the new editor. There is never a second ringing
  screen.
- **What changes how alarms are saved or armed comes alone,** apart from the new look: T03, T08, T19, T20, T28, T29,
  T36 and T44.
- **Shared documents wait for T58.** README, CHANGELOG, ROADMAP, DECISIONS, STRINGS and DEMO are updated there, for
  all tasks at once. Until then this is the exception to the rule in CLAUDE.md that ROADMAP and DECISIONS are kept
  current with every change. An ADR that a builder has to write has its number already, in the brief.
- **Texts of the app have curly apostrophes and quotation marks.** Where this plan, a brief or a requirement quotes
  one with a straight one, the curly one is meant, in the texts and in the tests that compare them.
- **A sounding alarm** is a line of `adb shell dumpsys audio` with `state:started` and `USAGE_ALARM`. Android 8 writes
  `usage=4` in its place.
- **A changed part changes every picture that shows it.** Those pictures are recorded anew and looked at, also where
  the brief doesn't name each one; only that part may differ. If another task of the wave records the same pictures,
  `main` is merged in first.
- **A new file instead of a shared one.** Each screen has its own `strings_<area>.xml`, with names that start with the
  area, and its own screenshot test. Each kind of notification has its own file. Each end-to-end check is its own
  script in `scripts/e2e/`.

## The order

| Wave | What is true afterwards | Tasks |
|---|---|---|
| 1 | The alarm survives crashes and closed apps; the base of the new look exists | T01 to T07 |
| 2 | Nothing silences an alarm without a warning; the shared parts | T08 to T16 |
| 3 | Rings start and end cleanly; the 3D trial is ready for a phone | T17 to T22 |
| 4 | The ringing screen changes; snooze is no longer a way out | T23 to T29 |
| 5 | Math, Phrase, Memory, the list, settings, statistics and "Are you up?" | T30 to T37 |
| 6 | The camera and movement challenges, the editor, the first launch | T38 to T45 |
| 7 | The rest of the editor, the settings and the list; what comes after a ring | T46 to T53, T59 |
| 8 | Sunrise, notifications, and a whole morning on the emulator | T54 to T56 |
| 9 | 3D, if the trial said yes | T57 |
| 10 | The old look goes, and the documents | T58 |

## Every task

| Task | Title | Wave | Depends on | Size |
|---|---|---|---|---|
| T01 | The alarm test is stable, and the checks hear the alarm | 1 | none | small |
| T02 | Two crashes in a row no longer silence the alarm | 1 | none | large |
| T03 | Saving finishes even if you leave, and says so if it fails | 1 | none | medium |
| T04 | The values of the new look: three colour sets, type, sizes and icons | 1 | none | medium |
| T05 | The digits as shapes, poses and springs | 1 | none | medium |
| T06 | An alarm keeps everything: stored, updated or edited | 1 | none | medium |
| T07 | One test rig for pictures and behaviour, and one place for times and words | 1 | none | medium |
| T08 | A second alarm clock stands behind every ring | 2 | T01, T02, T03, T06 | medium |
| T09 | Test builds live beside the real app, and a release waits for green checks | 2 | T01, T02, T04, T07 | medium |
| T10 | No challenge solves itself, and walking is no squat | 2 | T02 | medium |
| T11 | The app says what could keep your alarm silent | 2 | T02, T03, T07 | medium |
| T12 | The sound and the vibration keep going, start low and never jump | 2 | T01, T02 | medium |
| T13 | Shared parts: buttons, switch, segments, days, field, rows, steps | 2 | T04, T07 | large |
| T14 | Shared parts: page, sheet, problem card, messages, and the launcher icon | 2 | T04, T07 | medium |
| T15 | The digits, drawn flat | 2 | T04, T05, T07 | medium |
| T16 | The ringing screen is held by tests before it changes | 2 | T02, T07 | medium |
| T17 | Trial: the 3D digits on a real phone | 3 | T02, T04, T05, T09, T15, T16 | large |
| T18 | One route file for each page, and the chosen colour set is stored | 3 | T03, T04, T07, T09, T11, T14 | large |
| T19 | A ring begins and ends cleanly, whatever fails | 3 | T01, T03, T06, T08, T12, T16 | large |
| T20 | A skipped day stays skipped, and a deleted alarm can come back | 3 | T03, T06, T08, T09, T11 | medium |
| T21 | Shared parts for the ringing screen | 3 | T13, T14 | large |
| T22 | All challenges share one signature and keep their progress | 3 | T10, T16 | large |
| T23 | Each page has its own view model, and the nap in the new look | 4 | T03, T07, T09, T13, T14, T15, T18 | large |
| T24 | The editor keeps what you entered when the phone is turned | 4 | T03, T06, T07, T11, T18, T20 | medium |
| T25 | The ringing screen in the new look: frame, clock, digits, two ways out | 4 | T02, T07, T14, T15, T16, T17, T18, T21, T22 | large |
| T26 | Color Hunt: camera and rules apart from the drawing | 4 | T04, T10, T22 | medium |
| T27 | Scan text and QR: camera and rules apart from the drawing | 4 | T10, T22 | medium |
| T28 | A snoozed alarm ends only with its challenge, and an alarm can ring now | 4 | T03, T11, T16, T18, T19, T20 | large |
| T29 | Are you up? is asked once, and audibly | 4 | T02, T07, T08, T11, T16, T20 | medium |
| T30 | Math in the new look | 5 | T02, T22, T25 | medium |
| T31 | Type a phrase and Memory in the new look | 5 | T22, T25 | large |
| T32 | The emergency stop in the new look | 5 | T01, T12, T19, T25 | large |
| T33 | The alarm list in the new look | 5 | T07, T11, T13, T14, T15, T18, T23, T24, T28 | large |
| T34 | Settings in the new look, with the three colour sets | 5 | T04, T07, T09, T11, T13, T14, T15, T18, T23 | large |
| T35 | Statistics in the new look | 5 | T07, T09, T13, T14, T15, T18, T23 | large |
| T36 | A locked phone knows the whole schedule, not just one time | 5 | T03, T06, T08, T09, T19, T20, T28 | medium |
| T37 | Are you up? as a full screen | 5 | T04, T07, T13, T14, T15, T18, T29 | medium |
| T38 | Activity and Shake in the new look | 6 | T10, T22, T25 | large |
| T39 | Color Hunt in the new look | 6 | T25, T26 | large |
| T40 | Scan text and QR in the new look | 6 | T25, T26, T27, T32 | large |
| T41 | Editor: time, days, name and save in the new look | 6 | T03, T06, T07, T09, T13, T14, T15, T18, T20, T21, T23, T24, T28 | large |
| T42 | First launch and permissions in the new look | 6 | T07, T09, T11, T13, T14, T15, T18, T23, T33, T34 | large |
| T43 | The ringing screen says why it rings, and is never empty | 6 | T02, T19, T25, T28, T36 | medium |
| T44 | Rings that never happened are made up for, or reported | 6 | T01, T08, T19, T28, T29, T32, T35, T36 | medium |
| T45 | Gentle wake has its own soft sound, music pauses, and a call doesn't swallow the alarm | 6 | T12, T19, T28, T29, T36 | large |
| T46 | Editor: choosing challenges in the new look | 7 | T04, T07, T09, T11, T13, T14, T24, T27, T31, T41 | large |
| T47 | Registering a label or a code in the new look | 7 | T11, T13, T14, T18, T24, T27, T40 | large |
| T48 | The bedtime reminder comes on time and says what for | 7 | T08, T29, T33, T34, T44, T45 | medium |
| T49 | Your alarms as a file | 7 | T03, T06, T14, T23, T28, T33, T34 | medium |
| T50 | Widget and tile in the chosen colours | 7 | T04, T07, T09, T11, T14, T15, T18, T34, T42, T44 | medium |
| T51 | Ways out: the replacement, snooze, and quieter while you work | 7 | T12, T19, T21, T25, T27, T32, T38, T39, T40, T43 | medium |
| T52 | When it's over: You're up, Snoozed, and the others | 7 | T07, T13, T15, T19, T32, T33, T34, T35, T38, T43, T45 | large |
| T53 | List: undo, a running nap, what was missed, and messages | 7 | T06, T11, T14, T20, T23, T24, T33, T36, T41, T42, T43, T44 | medium |
| T54 | Editor: snooze, sound, gentle wake, check and replacement in the new look | 8 | T06, T07, T09, T13, T14, T24, T41, T46, T47 | large |
| T55 | The sunrise in the new look, with a way to say you are up | 8 | T07, T15, T18, T20, T28, T43, T45 | medium |
| T56 | The ringing screen comes back, notifications say what they are, and the emulator runs a whole morning | 8 | T02, T09, T29, T36, T37, T42, T43, T44, T45, T48, T50, T51, T52 | medium |
| T57 | 3D for good: while the alarm rings, on the list, in the editor and after the ring | 9 | T02, T17, T25, T29, T33, T37, T41, T51, T52, T53, T54, T55, T56 | large |
| T58 | The old look goes, documents and last counts | 10 | T30, T31, T32, T35, T37, T38, T39, T40, T42, T46, T47, T48, T49, T50, T51, T52, T53, T54, T55, T56, T57, T59 | medium |
| T59 | The alarms come back if their file was damaged | 7 | T03, T06, T20, T36 | medium |

## Wave 1: the alarm survives crashes and closed apps; the base of the new look exists

Start in this order, up to three at a time: T01, T02, T03; then T04, T06, T07; then T05.

**T01 The alarm test is stable, and the checks hear the alarm**

A green check means that the alarm was heard. Today a silent alarm, or a ringing screen that never opens, passes.

Answers Q-02, Q-14.

Risk: None for the alarm. A check that fails without a reason costs more than it gives, so the first run is looked at
on all four Android versions. Merged before every other task, because all of them need green checks.

**T02 Two crashes in a row no longer silence the alarm**

If the app breaks while the alarm rings, it sounds again within about ten seconds, every time, and the ring goes on
with a small plain screen: Math and the emergency stop. No 'keeps stopping' window covers it.

Answers E-14, E-73; partly A-01.

Stored data: A small new file in device-protected storage (time and ring of the last crash, 'screen open' with its
ring). Never in the backup. Missing or unreadable means: normal screen.

Risk: It touches the path every alarm takes. The handler ends the process in a finally block, so a fault in it can't
keep a dead app alive; a wrong mark costs the look, never the sound; the plain screen still asks for a challenge, so a
crash is no way out.

**T03 Saving finishes even if you leave, and says so if it fails**

An alarm you saved is armed, even if you close the app in that second. If storing fails, the editor stays open and
says 'Saving didn't work. Try again.' instead of crashing.

Answers E-04, E-41, Q-20.

Risk: This is how alarms are stored and armed, so it comes alone, without any new look. Guarded by the cancelled-save
test and by an alarm saved and rung on the emulator.

**T04 The values of the new look: three colour sets, type, sizes and icons**

Nothing to see yet. Every later screen takes its colours, letters and sizes from one place, and a test holds every
pair of colours to the contrast rule in all three sets.

Answers A-07, V-14, V-32; partly V-33, V-22, A-04, A-05, A-06.

Risk: None for the alarm: no screen uses it yet. The fonts add about 0.5 MB, which the size check in T09 sees.

**T05 The digits as shapes, poses and springs**

Nothing to see yet. The digits that sleep, get up and stand are described once, as numbers, for the flat and the 3D
drawing alike.

Partly V-21, Q-19.

Risk: None: pure numbers, no caller yet. Kover's 90 % applies.

**T06 An alarm keeps everything: stored, updated or edited**

One unreadable alarm no longer stops the others from ringing, an update can't turn a stored challenge into Math
without a word, and saving an alarm you didn't change keeps every one of its settings.

Answers Q-05, E-33, E-69; partly A-03, U-44, U-115, U-02.

Stored data: Nothing changes in the stored form. Old rows and files are read as before; the samples prove it.

Risk: A wrong name would turn stored challenges into Math; the samples from the app before the change guard that.
AlarmDraft has no caller yet.

**T07 One test rig for pictures and behaviour, and one place for times and words**

Nothing to see. Every later screen can be drawn by a test in any size, text size, colour set and with motion off, with
a clock that stands still, and every time, duration and name is written one way.

Answers Q-29, Q-30; partly Q-07, Q-01, Q-45, A-04, U-21, U-127, U-128, U-137, U-51.

Risk: None: tests, and code without a caller. The six pictures have to stay the same to the pixel.

## Wave 2: nothing silences an alarm without a warning; the shared parts

Start in this order, up to three at a time: T08, T10, T12; then T11, T16, T09; then T13, T14, T15.

**T08 A second alarm clock stands behind every ring**

An alarm that Android drops, for example during its nightly backup, rings 90 seconds later instead of never.

Answers E-03; partly E-06.

Stored data: The mirror holds one more kind of event. Entries are read one by one from now on. An older mirror has no
second call; the first reschedule after the update adds it.

Risk: It could ring a second time after a solved alarm. One rule in one place, a test for every way a ring can end,
and the emulator run that waits two minutes after a stop.

**T09 Test builds live beside the real app, and a release waits for green checks**

A test build no longer replaces the real app and its alarms, the checks run the code that ships, and a release can't
go out with red checks.

Answers Q-03, Q-15, Q-26, Q-31, Q-32, Q-33, Q-34, Q-39, Q-11, Q-16, Q-43, U-74; partly Q-35, Q-45.

Stored data: Alarms in a test build installed before stay with the old id; the real app is untouched.

Risk: The release build changes, so the builder also rings it. The release's own id must stay the same: a test reads
it. The first run of the real release code may show faults that were hidden; small ones are fixed here, others are
reported.

**T10 No challenge solves itself, and walking is no squat**

A phone that lies on the table can no longer pass Color Hunt or a word hunt by itself, and walking no longer counts as
squats or jumping jacks.

Answers E-07, E-09, E-10, E-51, E-53, U-68, U-153; partly E-25, E-38.

Risk: Too strict, and someone who is up cannot finish. One touch is always enough, and the tests solve every colour
and every recorded movement.

**T11 The app says what could keep your alarm silent**

The list warns before the night when Do Not Disturb, a paused app, restricted battery use, a switched-off notification
type or a very low alarm volume would silence the alarm.

Answers E-05, E-06, E-12, E-17, E-19, E-21, U-17, U-40; partly E-42, U-34, U-36, U-39, U-151, U-28.

Risk: A wrong warning teaches people to ignore warnings, so what an Android version can't answer counts as no problem.
A failing check must not stop the list. The new receiver isn't exported; ManifestExposureTest holds that. How alarms
are armed doesn't change.

**T12 The sound and the vibration keep going, start low and never jump**

The alarm keeps sounding if its sound file hangs or fails, keeps vibrating after the power button or a call, starts at
its lowest step, and never gets louder because you touch it.

Answers E-20, E-46, E-49, E-55, E-45, E-67; partly E-47, V-11; movement, sound, 3D and parts: S01, S02, S04.

Risk: This is the sound itself. The chain's order stays; every new step ends at the app's own sound; without input
full volume is always reached at the end of the rise, whatever the clock does. The emulator check looks at 'dumpsys
audio' for ten minutes with a hanging sound source.

**T13 Shared parts: buttons, switch, segments, days, field, rows, steps**

Nothing to see yet. Every button, switch and choice of the new look exists once, with its name for the screen reader.

Partly A-20, U-14, U-56, U-65, V-17; movement, sound, 3D and parts: P01, P02, P03, P04, P05, P06, P07, P08, P09, P10,
P11, M16, M17, M18, M19.

Risk: None: no caller yet.

**T14 Shared parts: page, sheet, problem card, messages, and the launcher icon**

The app has its new icon on the home screen, a 0 that has fallen over and a 7 that stands. Everything else here is for
later: every page has the same frame, and everything that moves or vibrates asks one place whether it may.

Answers V-19, V-06; partly V-18, U-64, A-20, V-20, V-05; movement, sound, 3D and parts: P12, P13, P14, M20, M22, M23.

Risk: No page uses the parts yet. The small icon is looked at in a notification on the oldest and the newest Android.

**T15 The digits, drawn flat**

Nothing to see yet. The digits that sleep, get up and stand can be placed on any screen, in every size, without 3D.

Partly Q-19, V-21; movement, sound, 3D and parts: D03, D04, D05.

Risk: None: no caller yet.

**T16 The ringing screen is held by tests before it changes**

Nothing changes on the screen. From now on a test fails if a wrong answer could end the alarm, or a right one could
not.

Answers Q-04, Q-12, Q-41, A-14; partly A-09, Q-01.

Risk: The first change on the ringing screen after T02. Behaviour stays; the pictures of the first commit must not
change in the second.

## Wave 3: rings start and end cleanly; the 3D trial is ready for a phone

Start in this order, up to three at a time: T19, T20, T17; then T22, T21, T18.

**T17 Trial: the 3D digits on a real phone**

The riskiest guess is answered early: can the digits be drawn in 3D while an alarm rings, on an ordinary phone,
without harm? Nobody sees 3D yet.

Partly A-01, Q-19.

Stored data: A marker file for the scene in device-protected storage. Unreadable means flat.

Risk: 3D runs in the process that makes the sound. It is off in every build until someone switches it on over a cable,
T02 is merged before, and the crash run is part of the trial. A crash in a real phone's graphics driver can't be
provoked, only on the emulator; that stays untested, and the document says so.

**T18 One route file for each page, and the chosen colour set is stored**

Tapping Save or Back twice no longer empties the app or stores an alarm twice, and no page is mirrored while every
word is English. The app can also remember one of three colour sets, though nobody can choose one yet.

Answers U-01, A-16, V-04, U-73, V-05; partly V-05, A-06; movement, sound, 3D and parts: M21.

Stored data: One new setting, 'look_set', in settings and in the backup file, and a copy in device-protected storage.
Missing means Daybreak. Older versions ignore it.

Risk: The jump to a ringing alarm must survive the move: RingRouteTest and MainActivityRingRouteTest keep what they
check. Reading settings before the first unlock throws, so the ring path only ever calls ChosenLook.current, which
asks first and can't throw.

**T19 A ring begins and ends cleanly, whatever fails**

After the last right answer it is quiet at once. If the alarms can't be read right then, tomorrow's ring is set all
the same.

Answers E-11, E-23, E-37, E-72; partly E-16, E-28; movement, sound, 3D and parts: S05.

Stored data: One more value in device-protected storage, the 'ended' mark. Missing means: as today.

Risk: The heart of the app. Silence before saved means: if the process dies in between, the pending dismissal on disk
has to hold. That order is a test, the emulator run kills the app in that moment, and the pull request changes nothing
else.

**T20 A skipped day stays skipped, and a deleted alarm can come back**

An alarm you skipped for tomorrow doesn't ring after all when you fly west. And the app can bring back a deleted
alarm, though the button for it comes in T53.

Answers E-57; partly U-04, E-68.

Stored data: Database 2 to 3: new column skip_date, filled from skipUntilMillis. The old column stays in AlarmEntity,
unused, because Room refuses a table with a column the entity doesn't name. The backup file holds no skip and doesn't
change. A restored row has its old id, so history and widget still fit.

Risk: A failed migration would stop every alarm. MigrationTest runs 1 to 3 and 2 to 3 with filled tables, and the
mirror still holds the next ring while the app updates. An alarm that comes back but isn't armed would be silent, so
UndoTest cancels the view model between storing and arming.

**T21 Shared parts for the ringing screen**

Nothing to see yet. Number keys, message line, hold buttons and progress of the ringing screen exist once, with a
fixed place for everything.

Partly V-09, V-10, V-26, V-31, U-71, A-20; movement, sound, 3D and parts: P15, P16, P17, P18, P19, P20, P21, M09, M10,
M11.

Risk: None: no caller yet.

**T22 All challenges share one signature and keep their progress**

In Math, Memory and Type a phrase nothing is lost any more when the phone is turned, unfolded or switches to dark mode
while the alarm rings.

Answers A-19; partly A-02, A-09, A-10, U-11, U-88.

Risk: A kept challenge must never be kept as solved: the chain advances once per step, which ChainStepOnceTest and the
tests of T16 hold.

## Wave 4: the ringing screen changes; snooze is no longer a way out

Start in this order, up to three at a time: T28, T25, T29; then T24, T26, T27; then T23.

**T23 Each page has its own view model, and the nap in the new look**

Starting a nap is two taps on a sheet that fits every window, a running nap shows when it rings, and once it has rung
the sheet offers a new one. It is the first page in the new look.

Answers A-21, U-101, U-77; partly U-20.

Risk: Import and nap arm alarms: both keep running in the AppScope of T03, and its tests move along.

**T24 The editor keeps what you entered when the phone is turned**

Turning the phone while setting up an alarm no longer throws the changes away.

Answers A-03, A-08, U-09; partly A-18, Q-01, U-44, U-03, U-147.

Risk: Saving still goes through MainViewModel's path of T03. An alarm saved without a change must stay the same, which
AlarmDraftTest holds.

**T25 The ringing screen in the new look: frame, clock, digits, two ways out**

While the alarm rings, the time, the sleeping digits and the two ways out always stand in the same place, in every
challenge, upright, turned and with large text.

Answers V-01, V-02, V-21, V-22, V-27, V-28, U-10, U-32, U-67, U-84, U-150, U-152; partly V-09, V-26, V-31, E-16, Q-19;
movement, sound, 3D and parts: M03, M04, M07.

Risk: The largest change on the ringing screen. All tests of T16 stay and must pass unchanged in what they check; the
end-to-end run rings it on four Android versions; T02 catches a crash in it. It is one pull request, so taking it back
is one revert.

**T26 Color Hunt: camera and rules apart from the drawing**

Color Hunt measures the light again when it gets brighter, and keeps its best try when the phone is turned.

Answers E-24, E-25, E-38, E-50, E-52, Q-08; partly A-02, A-09, A-10, U-11, U-88.

Stored data: Colour results stay as they are; only tries that really were tries are written from now on.

Risk: If 'picked up' never fires on some phone, a tap on the screen or on Lock in still counts. CameraWatchdog stays
as it is, and the timer for darkness runs on.

**T27 Scan text and QR: camera and rules apart from the drawing**

Scanning goes on where it was when the phone is turned or unfolded, and the app's own words on the screen never count.

Answers E-75; partly A-02, A-09, A-10, U-11, U-88.

Risk: A registered label must still match: OcrTest keeps every old sample of registered text and only adds cases for
word hunt.

**T28 A snoozed alarm ends only with its challenge, and an alarm can ring now**

Snoozing and then switching the alarm off, editing or deleting it is no longer a way out without the challenge.

Answers E-01, E-68; partly U-45, U-85.

Stored data: The mirror gets one optional entry: what to do after this ring. Missing means nothing.

Risk: Someone could be locked out of their own list: the emergency stop is there too, and a snooze that is over no
longer counts. Two steps could fail one by one: if the early start fails, the planned ring stays; if taking it back
fails, it rings once more. Never silent.

**T29 Are you up? is asked once, and audibly**

The question 'Are you up?' can be heard on a silent phone, one answer counts for all, and nobody is asked while
another alarm rings.

Answers E-32, E-34, E-39, E-40, U-58; movement, sound, 3D and parts: S07.

Stored data: A new channel id. What someone had set for the old channel (off, silent) is lost once.

Risk: A check that waits must not be forgotten: it stays armed a minute ahead until asked. Missing the answer still
rings the alarm again, which a test holds.

## Wave 5: math, Phrase, Memory, the list, settings, statistics and "Are you up?"

Start in this order, up to three at a time: T36, T33, T30; then T32, T31, T34; then T37, T35.

**T30 Math in the new look**

The sum stands large over the keys, and the answer itself shows whether it was right, while the next digit gets up.

Answers U-08, U-60, U-71, U-83, U-95, V-12, Q-45; movement, sound, 3D and parts: M06.

Risk: It is drawn inside the frame of T25 and reports only done, share and message, so the alarm's own logic isn't
touched. PlainRingingActivity uses MathChallenge too; its pictures must not change.

**T31 Type a phrase and Memory in the new look**

Phrase: the sentence is the field, what is right turns light, and the first wrong letter is marked. Memory: you can
see all nine tiles in every position of the phone, and whether you should watch or tap.

Answers U-61, U-80, U-99, U-108, U-143, U-145, U-07, U-25, V-30, V-33; movement, sound, 3D and parts: M13.

Stored data: The last five sentences are kept in a small file of their own, outside the backup, so that they don't
come again. It holds only the app's own sentences.

Risk: Both are drawn inside the frame of T25 and report only done, share and message, so the alarm's own logic isn't
touched. A keyboard that sends unusual letters could make a sentence unsolvable; the emergency stop is the way out
then, because the replacement is only for challenges with camera or movement (R-213).

**T32 The emergency stop in the new look**

The emergency stop fills while you hold it, asks its sum with the app's own keys, and the alarm is quieter from that
moment.

Answers U-57, U-76, U-104, U-112, U-141, U-142, U-144, V-09, V-26, V-31, E-47; partly U-11.

Risk: The one way out when everything else fails. The old behaviour tests stay, PlainRingingActivity of T02 keeps
using the old functions of EscapePolicy, which stay as they are, and the device test stops a real ring with it.

**T33 The alarm list in the new look**

The list shows at a glance what rings next, which alarms are on, off, skipped or snoozed, and one clear card if
something could keep an alarm silent.

Answers A-12, U-03, U-16, U-22, U-36, U-45, U-54, U-63, U-110, U-120, U-147, V-03, V-20, V-25; partly U-35, U-100,
E-42, U-21, U-64; movement, sound, 3D and parts: M01, D01.

Stored data: One new setting, 'test_passed'. Until T52 sets it, the test button stays, as today. The usual bedtime is
one more setting, empty until someone sets it; older versions ignore it.

Risk: Switching on and off goes through MainViewModel as before. A test requires that the line says 'Won't ring'
whenever exact alarms aren't allowed.

**T34 Settings in the new look, with the three colour sets**

You can choose Daybreak, Cobalt or Graphite, and the whole app, also the ringing screen, changes at once. Whoever
reads the privacy text learns what the phone's own backup may copy.

Answers A-06, E-66, Q-06, U-103, Q-09, Q-10, Q-28; partly U-49, U-128, U-14, U-64, Q-18, E-05.

Risk: A set that can't be read falls back to Daybreak (T18). Picking one never touches an alarm; a test counts that
rescheduleAll isn't called.

**T35 Statistics in the new look**

The statistics say what each bar means, which day it is and what keeps a streak, and read well with large text.

Answers U-23, U-50, U-72, U-78, U-125, U-126, U-129, U-130, V-08, V-29; partly U-127, U-128, U-64.

Risk: None for the alarm: it only reads.

**T36 A locked phone knows the whole schedule, not just one time**

A phone that restarts in the night and isn't unlocked rings on Monday, Tuesday and every day after, not just once.

Answers E-13, Q-13; partly U-107.

Stored data: One more entry in device-protected storage. If it is missing, as right after the update, the events that
are there today are used; the first rescheduleAll writes it. Alarm names are then readable before the first unlock,
which the privacy text of T34 says.

Risk: Two sources for the next ring could differ. After the unlock the database always wins and rescheduleAll replaces
everything; a test compares both for 1,000 random schedules.

**T37 Are you up? as a full screen**

The question fills the screen like the alarm does, counts down, and 'I'm up' is the biggest button in the app.

Answers U-86; movement, sound, 3D and parts: M15, D07.

Risk: If the screen can't open, the notification and the ring after it work as before; the activity only confirms and
never cancels on closing.

## Wave 6: the camera and movement challenges, the editor, the first launch

Start in this order, up to three at a time: T44, T43, T45; then T41, T39, T38; then T40, T42.

**T38 Activity and Shake in the new look**

From two metres away you can read how many squats or steps are still to go, the pocket doesn't press any button, and
turning the phone no longer sets the count back to zero.

Answers U-15, U-70, U-109, A-02, A-09, A-10, U-11, U-88; movement, sound, 3D and parts: M05.

Risk: A count that restarts or never ends would trap someone: every recorded trace runs to the end in a test, and
replacement and emergency stop stay as they are. A proximity sensor stuck on 'covered' would lock the screen, so after
30 s without a counted movement touches work again.

**T39 Color Hunt in the new look**

The colour to find and the colour the camera sees stand side by side, large and without a gap, with one scale, one
message and the picture below.

Answers U-06, U-33, U-52, U-55, U-59, U-75, U-96, U-128, U-139, U-149, V-15; partly V-07, V-10; movement, sound, 3D
and parts: M12.

Risk: It is drawn inside the frame of T25 and reports only done, share and message, so the alarm's own logic isn't
touched. The square on the screen has to be the one that is graded: the device test on a real camera picture checks it
upright and turned.

**T40 Scan text and QR in the new look**

You see what the camera has read, a tick at what fits, and a clear message at what doesn't.

Answers V-07, V-10.

Risk: It is drawn inside the frame of T25 and reports only done, share and message, so the alarm's own logic isn't
touched.

**T41 Editor: time, days, name and save in the new look**

Setting an alarm starts with the time, says in one sentence when it will ring, and never loses or changes something
without asking.

Answers U-18, U-41, U-42, U-43, U-44; partly U-19, U-21, U-114, U-115, U-64, U-136; movement, sound, 3D and parts:
M02, D02.

Risk: A wrong time is the worst this screen can do: AlarmDraft.type is tested with every digit in every position, in
12 and 24 hours. Saving itself doesn't change. ChallengeResolver decides what is shown when the alarm rings. Every
case of today's test stays; only 'nothing registered' now gives the replacement.

**T42 First launch and permissions in the new look**

The first screen says what kind of alarm this is and how the emergency stop works, asks for what every alarm needs,
and ends in setting the first alarm.

Answers U-13, U-26, U-34, U-37, U-38, U-39, U-82, U-97, U-111, U-151; partly U-16, U-64.

Stored data: The setup note moves to a file that Android's backup leaves out. If it is missing on an updated phone,
the old one is read once, so nobody sees setup again.

Risk: Someone could be kept out of their alarms: 'Continue without notifications' always works.

**T43 The ringing screen says why it rings, and is never empty**

From the first moment you see the time, the alarm's name and why it rings, and if the challenge had to be replaced,
why.

Answers E-28, A-15, U-27, U-105, U-107, U-113, U-148, V-13; partly U-98; movement, sound, 3D and parts: M14.

Stored data: The last replacement per alarm in a small settings file; missing means none.

Risk: Changing the challenge during a ring must not undo something solved: a test lets the alarm arrive after each
step.

**T44 Rings that never happened are made up for, or reported**

An alarm that Android dropped during an update rings a few seconds later, and one that was missed for good says so:
'Missed alarm 07:15 - Class. The phone was switched off.'

Answers E-18, E-26, E-27, E-70.

Stored data: wake_events can hold one more reason as text. Older rows are read as before; an older version that reads
the new one treats it as unknown, as its code already does. A small file in device-protected storage, outside the
backup, holds the missed alarms that still have to be told.

Risk: An alarm that did ring could ring again. Every ring start leaves the mirror, and a test drives 'rang, solved,
app updated' and 'rang, snoozed, app updated'.

**T45 Gentle wake has its own soft sound, music pauses, and a call doesn't swallow the alarm**

The gentle wake plays a soft sound that rises from silence and can be stopped with one tap; the alarm after it stays
set. A podcast pauses while the alarm rings, and an alarm during a phone call comes from the loudspeaker and vibrates.

Answers E-22, E-74, U-121, E-30, E-48; partly U-134; movement, sound, 3D and parts: S06, S08, S09.

Stored data: One new notification channel. The old one stays for the sounds that used it before.

Risk: AlarmPlayer makes the alarm's own sound: the soft path is a separate function and the chain's tests stay
untouched. Audio focus could silence the alarm when another app takes it, so the listener never pauses or lowers.

## Wave 7: the rest of the editor, the settings and the list; what comes after a ring

Start in this order, up to three at a time: T51, T52, T53; then T46, T47, T49; then T48, T50.

**T46 Editor: choosing challenges in the new look**

Each challenge is explained where you choose it: what it is, whether it gets you up, and what its difficulty means.

Answers U-02, U-28, U-29, U-46, U-51, U-69, U-115, U-116, U-117; partly U-79, V-17, U-65, V-16.

Risk: A challenge that can't run in the morning must not come as a surprise. The page says what each one needs, and
what really rings is still decided by the resolver of T41, which doesn't change here.

**T47 Registering a label or a code in the new look**

A label or code is scanned twice, once to register it and once to prove that it works, so it can't fail on the first
morning.

Answers E-29, U-05, U-47, U-79, U-118, U-119, Q-36.

Stored data: New labels are stored line by line. Labels stored earlier stay as they are and match as before.

Risk: A label that can't be matched traps nobody, since the replacement is offered; the second scan makes it rare.

**T48 The bedtime reminder comes on time and says what for**

The reminder names both times, 'Asleep by 22:30 gives you 8 h before your 06:30 alarm', and the settings say when it
comes.

Answers E-36, E-44, E-71, U-49, U-124.

Risk: AlarmScheduler also sets the alarms: the reminder gets a function of its own, and the ring's call isn't touched.

**T49 Your alarms as a file**

Loading a file says exactly what happened: how many alarms were added, were already here, couldn't be read, and
whether they are on.

Answers E-35, U-127, U-131, U-132, Q-27; partly U-133.

Stored data: The form of the file doesn't change. Files from 1.0.0 stay readable; their samples come from T06.

Risk: Taking the file's version could switch off an alarm: the sheet says so, and nothing is replaced without that
answer.

**T50 Widget and tile in the chosen colours**

The widget says 'Tomorrow 06:30' in the colours you chose, never shows an old alarm, and says if the alarm won't ring.

Answers E-42, E-43, A-13, U-21, U-48, U-102, U-122, U-123; movement, sound, 3D and parts: D08.

Risk: None for the ring. A widget that fails must not stop rescheduleAll: the refresh is already caught, and a test
holds it.

**T51 Ways out: the replacement, snooze, and quieter while you work**

If a challenge can't be done, its replacement is offered in time; Snooze says how many are left, and you see when the
alarm will get louder again.

Answers E-16, U-12, U-24, U-53, U-62, U-87, U-140, U-146, V-11; movement, sound, 3D and parts: S03.

Risk: An offer that comes too early would be an easy way out: the replacement is a challenge too, and the two minutes
start again with every bit of progress.

**T52 When it's over: You're up, Snoozed, and the others**

After the last right answer the sound stops, the digits stand and wave, and one sentence says what comes next; after
Snooze you see when it rings again.

Answers U-30, U-31, U-81, U-100, U-106; movement, sound, 3D and parts: M08, D06.

Stored data: The length of a running nap, as `nap_minutes` in the app's own small settings, so that the last screen
can name it. Older versions ignore it.

Risk: A screen after the ring could hide a second ring: a new ring replaces it at once. Two alarms one second apart
are a test, and the builder rings them on the emulator.

**T53 List: undo, a running nap, what was missed, and messages**

A deleted alarm comes back with one tap, a running nap shows on top, a missed or cut-off alarm is named, and saving
tells you when it rings.

Answers U-04, U-19, U-20, U-35, U-98, U-114, E-54, E-58.

Risk: How alarms are stored and armed doesn't change here: T20 did that. A test taps Undo and requires the alarm in
the list and armed.

**T59 The alarms come back if their file was damaged**

If the file with the alarms is damaged, for example after a power loss, every alarm is there again and rings, in place
of an empty list.

Answers E-15.

Stored data: After damage the database is filled from the copies, once, while it is being created. Statistics and
colour history are in no copy and start over.

Risk: It must not bring back what someone deleted. So it runs only while the file is being created, and a test deletes
the last alarm, starts again and requires an empty list.

## Wave 8: sunrise, notifications, and a whole morning on the emulator

**T54 Editor: snooze, sound, gentle wake, check and replacement in the new look**

Five rows say what is set, and open to change it. With this the old editor is gone.

Answers U-14, U-56, U-64, U-65, U-136, V-16, V-17; partly U-133, U-137.

Risk: A setting that is lost here would show only in the morning: the round trip of T06 runs through the screen once,
with every setting changed.

**T55 The sunrise in the new look, with a way to say you are up**

The light fills the whole screen, shows the time and when the alarm rings, and 'I'm up' leads to the challenge early.

Answers E-31, A-17, U-85, V-23, V-24, V-34.

Risk: The screen never stops or moves an alarm itself. If it fails to open, the alarm rings at its time as before.

**T56 The ringing screen comes back, notifications say what they are, and the emulator runs a whole morning**

If you leave the ringing screen, it opens again after 20 seconds, and no banner covers the clock while it is in front.
What no test on a device ever ran, such as a missed 'Are you up?', is checked from now on.

Answers E-56, U-66, U-133, U-134, U-135, Q-17, Q-21, Q-23.

Stored data: Channel names and sentences can change without a new id; the quiet one while the screen is in front is a
new channel.

Risk: Android opens the screen only for a new notification, so the service moves between two notification ids without
ever leaving the foreground. The builder measures that first on Android 8, 12, 14 and the newest; if it stops the
service or the sound anywhere, the way is changed before anything else is built.

## Wave 9: 3D, if the trial said yes

**T57 3D for good: while the alarm rings, on the list, in the editor and after the ring**

The digits sleep, tumble and get up in 3D on phones that can, and stay flat in the same place on all others.

Answers A-01, Q-19; movement, sound, 3D and parts: D01, D02, D06, D07.

Risk: 3D in the process that makes the sound. Crash safety (T02), the marker and the fallback are in place and tested
before the second commit turns it on; taking it out is one line for each screen.

## Wave 10: the old look goes, and the documents

**T58 The old look goes, documents and last counts**

Nothing to see. The old theme, its helpers and every colour written outside the new one are gone, and whoever reads
the guides finds the app as it is.

Answers A-04, A-05, A-18, A-20, V-18, Q-01, Q-07, Q-42, A-11, Q-18, Q-35, Q-37, Q-38, Q-40, Q-44, U-137, U-138.

Risk: A deleted text that is still used wouldn't compile. It waits for T57. If the user decides to ship flat before a
phone was found, it runs without T57, keeps the scene switched off, and T57 follows later.

## 3D: the trial and what follows

T17 builds the trial in wave 3. It is switched off in every build and can only be switched on over a cable, so it can
be merged without a phone and tried at any time before wave 9.

**Yes** means, on an ordinary Android phone of the last three or four years with a 60 Hz screen, measured on a release
build signed for testing:

| What | Limit |
|---|---|
| 95 % of the frames with Math | within 16 ms |
| 95 % of the frames beside the camera | within 24 ms |
| A key press shows | within 100 ms |
| App size | at most 0.5 MB more than flat |
| Battery over a ten-minute ring | at most 2 percentage points more than flat |
| Warmth over a ten-minute ring | at most 3 °C more than flat |
| After each of two crashes in the app's own code | sound within 10 s, screen flat |

- **Yes:** T57 switches the digits to 3D, on phones that can.
- **Only the camera numbers fail:** challenges with a camera stay flat, the rest is 3D.
- **Only battery or warmth fails:** in the trial the digits move all the time, which is harder than a real ring, where
  they rest. So both are measured once more with the movement of a real ring, and that result decides. Nothing else
  gets a second try.
- **The flat ring with Math misses the limit for the frames too:** then the phone is slow without 3D, and its numbers
  say nothing about it. The answer stays `open`, and the owner decides with both numbers: another phone, or flat.
- **No:** the digits stay flat everywhere. T57 is dropped, and T58 deletes the 3D code. Every screen is built flat
  anyway.
- **No phone yet:** the trial's brief stays `open`. Only T57 and T58 wait.
- **The app for the trial:** built from `main` of the day. Only while T25 is merged and T39 isn't, it is built from
  the last commit before T25, because in between the digits beside the camera don't have their final size.

After a crash while a 3D scene was open, that phone stays flat until the next update of the app, not only for the next
ring. `docs/design/spec.md` said the latter; the stricter rule is the one that holds.

## For the borrowed phone

One visit is enough if it comes after wave 8, but then 3D waits for it. The trial alone can be done from the end of
wave 3, which is better.

1. The 3D trial with the steps in `docs/TRIAL-3D.md`: two rings of ten minutes in 3D, two flat, two crashes. If only
   battery or warmth fails, those rings once more with a real ring's movement.
2. An alarm during a real phone call (T45): loudspeaker or earpiece, and does it vibrate?
3. A real label and a real code: register, then solve (T47).
4. What the phone's maker does with battery use and background apps (T11).
5. Squats, steps and shaking with a real body (T38), and the phone in a pocket.
6. How loud the sound of "Are you up?" is on a phone set to silent (T29), and the sunrise in a dark room (T55).
7. Leave the ringing screen with the home gesture and with the power key: the sound goes on and the screen comes back
   (T56).
8. The final demo with `docs/DEMO.md`, after T58.

An emulator can't show the camera's real light, heat, battery, the earpiece, or how fast a phone's own graphics chip
draws. A crash inside a real graphics driver can't be provoked on a phone; it is only tried on the emulator.

## The biggest risks

1. **The crash fix leans on something Android doesn't promise.** After two crashes Android blocks an app. The plan
   gets through with a small second process that wakes the alarm again. T02 begins by measuring that on the oldest and
   the newest Android version, before anything is built on it. If one version refuses, the builder stops and reports.
2. **The ring itself is rebuilt while it has to keep working.** Eight tasks change how an alarm is armed, starts or
   ends. Those that touch the same code come one after the other, each in its own pull request, each with its failing
   test first, and the checks listen for the sound from T01 on.
3. **3D may be too slow or too warm on a real phone, and nobody knows before someone tries.** That is why it is tried
   in wave 3, sits behind one element, and costs only one task and the clean-up if the answer is no.

## Decisions

The owner decided these on 1 January 2027.

1. **Switching off a snoozed alarm makes it ring again.** It rings at 30 %, on the normal ringing screen, and is
   switched off once the challenge is solved. There is then only one way to end an alarm, with the same rules and the
   same emergency stop; solving it in silence would have been a second way out (T28).
2. **The limits of the 3D trial are the ones in the table under "3D",** measured on any ordinary borrowed phone of the
   last three or four years, at any time between waves 3 and 9. On a no the digits stay flat (T17).
3. **If no phone turns up by the time everything else is done, 1.0 comes out with flat digits,** and 3D follows in an
   update. T58 then runs without T57.
4. **After a restart, before the phone was unlocked, the ringing screen offers "Unlock to snooze"** in place of
   Snooze. Solving Math and the emergency stop work without unlocking, so nobody is stuck with a ringing phone they
   can't unlock. A snooze kept beside the alarms until the unlock was turned down: if it got lost, the alarm would
   stay silent (T36, T51).
5. **If the alarm file is damaged, the alarms come back** from the small copy of T36, with time, days, name and sound,
   and ring with Math until their challenges are chosen again. The list says so. The review had put this off until
   after 1.0; the copy makes it small enough to do now (E-15; T53, T59).
6. **With no alarm on, the list shows the current time and how long it is until the next bedtime.** The bedtime is a
   usual one, set in the settings. Working it out from alarms that are off was turned down (T33, T48, T53).

## How this plan was made

Four planners worked alone, each with one priority: safety (83 tasks in 16 waves), the person (65 in 17), foundations
(74 in 11) and least work (29 in 7). Three judges scored them. Each judge preferred another plan: the person for what
it does for an alarm early, foundations for how cleanly its tasks can be built side by side, least work for how few
sessions it needs.

This plan stands on the foundations plan. From the person's plan come the rescue in a process of its own, the warnings
on today's list, and the challenges that no longer solve themselves; from the safety plan the checks that hear the
alarm, the end of a ring, and the rule that a snoozed alarm rings again; from least work the grouping of small
neighbours, which took 16 pull requests out. Then one agent attacked the result. It found 9 serious gaps and 39
smaller ones, most of them where the rescue after a crash, the second alarm clock and the end of a ring meet; all are
repaired in the tasks.

## Left out

- **Q-22** (Three steps to version 1.0 have never been done): Needs a person: a rehearsal release with the real
  signing key and a demo on a real phone. T09 prepares the first, T58 the second; both stand in docs/ROADMAP.md under
  'Needs a human'.
- The other 80 findings marked `later` in `docs/review/findings.md`, and the two with the decision `no`. Nothing else
  was postponed: every other finding with the decision `do` is in a task.

## Where each finding is answered

The task that finishes it, with the tasks that prepare it in brackets.

**Structure:** A-01 T57 (T02, T17) · A-02 T38 (T22, T26, T27) · A-03 T24 (T06) · A-04 T58 (T04, T07) · A-05 T58 (T04)
· A-06 T34 (T04, T18) · A-07 T04 · A-08 T24 · A-09 T38 (T16, T22, T26, T27) · A-10 T38 (T22, T26, T27) · A-11 T58 ·
A-12 T33 · A-13 T50 · A-14 T16 · A-15 T43 · A-16 T18 · A-17 T55 · A-18 T58 (T24) · A-19 T22 · A-20 T58 (T13, T14, T21)
· A-21 T23

**Robustness:** E-01 T28 · E-03 T08 · E-04 T03 · E-05 T11 (T34) · E-06 T11 (T08) · E-07 T10 · E-09 T10 · E-10 T10 ·
E-11 T19 · E-12 T11 · E-13 T36 · E-14 T02 · E-15 T59 · E-16 T51 (T19, T25) · E-17 T11 · E-18 T44 · E-19 T11 · E-20 T12
· E-21 T11 · E-22 T45 · E-23 T19 · E-24 T26 · E-25 T26 (T10) · E-26 T44 · E-27 T44 · E-28 T43 (T19) · E-29 T47 · E-30
T45 · E-31 T55 · E-32 T29 · E-33 T06 · E-34 T29 · E-35 T49 · E-36 T48 · E-37 T19 · E-38 T26 (T10) · E-39 T29 · E-40
T29 · E-41 T03 · E-42 T50 (T11, T33) · E-43 T50 · E-44 T48 · E-45 T12 · E-46 T12 · E-47 T32 (T12) · E-48 T45 · E-49
T12 · E-50 T26 · E-51 T10 · E-52 T26 · E-53 T10 · E-54 T53 · E-55 T12 · E-56 T56 · E-57 T20 · E-58 T53 · E-66 T34 ·
E-67 T12 · E-68 T28 (T20) · E-69 T06 · E-70 T44 · E-71 T48 · E-72 T19 · E-73 T02 · E-74 T45 · E-75 T27

**Quality:** Q-01 T58 (T07, T16, T24) · Q-02 T01 · Q-03 T09 · Q-04 T16 · Q-05 T06 · Q-06 T34 · Q-07 T58 (T07) · Q-08
T26 · Q-09 T34 · Q-10 T34 · Q-11 T09 · Q-12 T16 · Q-13 T36 · Q-14 T01 · Q-15 T09 · Q-16 T09 · Q-17 T56 · Q-18 T58
(T34) · Q-19 T57 (T05, T15, T17, T25) · Q-20 T03 · Q-21 T56 · Q-23 T56 · Q-26 T09 · Q-27 T49 · Q-28 T34 · Q-29 T07 ·
Q-30 T07 · Q-31 T09 · Q-32 T09 · Q-33 T09 · Q-34 T09 · Q-35 T58 (T09) · Q-36 T47 · Q-37 T58 · Q-38 T58 · Q-39 T09 ·
Q-40 T58 · Q-41 T16 · Q-42 T58 · Q-43 T09 · Q-44 T58 · Q-45 T30 (T07, T09)

**Use:** U-01 T18 · U-02 T46 (T06) · U-03 T33 (T24) · U-04 T53 (T20) · U-05 T47 · U-06 T39 · U-07 T31 · U-08 T30 ·
U-09 T24 · U-10 T25 · U-11 T38 (T22, T26, T27, T32) · U-12 T51 · U-13 T42 · U-14 T54 (T13, T34) · U-15 T38 · U-16 T33
(T42) · U-17 T11 · U-18 T41 · U-19 T53 (T41) · U-20 T53 (T23) · U-21 T50 (T07, T33, T41) · U-22 T33 · U-23 T35 · U-24
T51 · U-25 T31 · U-26 T42 · U-27 T43 · U-28 T46 (T11) · U-29 T46 · U-30 T52 · U-31 T52 · U-32 T25 · U-33 T39 · U-34
T42 (T11) · U-35 T53 (T33) · U-36 T33 (T11) · U-37 T42 · U-38 T42 · U-39 T42 (T11) · U-40 T11 · U-41 T41 · U-42 T41 ·
U-43 T41 · U-44 T41 (T06, T24) · U-45 T33 (T28) · U-46 T46 · U-47 T47 · U-48 T50 · U-49 T48 (T34) · U-50 T35 · U-51
T46 (T07) · U-52 T39 · U-53 T51 · U-54 T33 · U-55 T39 · U-56 T54 (T13) · U-57 T32 · U-58 T29 · U-59 T39 · U-60 T30 ·
U-61 T31 · U-62 T51 · U-63 T33 · U-64 T54 (T14, T33, T34, T35, T41, T42) · U-65 T54 (T13, T46) · U-66 T56 · U-67 T25 ·
U-68 T10 · U-69 T46 · U-70 T38 · U-71 T30 (T21) · U-72 T35 · U-73 T18 · U-74 T09 · U-75 T39 · U-76 T32 · U-77 T23 ·
U-78 T35 · U-79 T47 (T46) · U-80 T31 · U-81 T52 · U-82 T42 · U-83 T30 · U-84 T25 · U-85 T55 (T28) · U-86 T37 · U-87
T51 · U-88 T38 (T22, T26, T27) · U-95 T30 · U-96 T39 · U-97 T42 · U-98 T53 (T43) · U-99 T31 · U-100 T52 (T33) · U-101
T23 · U-102 T50 · U-103 T34 · U-104 T32 · U-105 T43 · U-106 T52 · U-107 T43 (T36) · U-108 T31 · U-109 T38 · U-110 T33
· U-111 T42 · U-112 T32 · U-113 T43 · U-114 T53 (T41) · U-115 T46 (T06, T41) · U-116 T46 · U-117 T46 · U-118 T47 ·
U-119 T47 · U-120 T33 · U-121 T45 · U-122 T50 · U-123 T50 · U-124 T48 · U-125 T35 · U-126 T35 · U-127 T49 (T07, T35) ·
U-128 T39 (T07, T34, T35) · U-129 T35 · U-130 T35 · U-131 T49 · U-132 T49 · U-133 T56 (T49, T54) · U-134 T56 (T45) ·
U-135 T56 · U-136 T54 (T41) · U-137 T58 (T07, T54) · U-138 T58 · U-139 T39 · U-140 T51 · U-141 T32 · U-142 T32 · U-143
T31 · U-144 T32 · U-145 T31 · U-146 T51 · U-147 T33 (T24) · U-148 T43 · U-149 T39 · U-150 T25 · U-151 T42 (T11) ·
U-152 T25 · U-153 T10

**Look:** V-01 T25 · V-02 T25 · V-03 T33 · V-04 T18 · V-05 T18 (T14, T18) · V-06 T14 · V-07 T40 (T39) · V-08 T35 ·
V-09 T32 (T21, T25) · V-10 T40 (T21, T39) · V-11 T51 (T12) · V-12 T30 · V-13 T43 · V-14 T04 · V-15 T39 · V-16 T54
(T46) · V-17 T54 (T13, T46) · V-18 T58 (T14) · V-19 T14 · V-20 T33 (T14) · V-21 T25 (T05, T15) · V-22 T25 (T04) · V-23
T55 · V-24 T55 · V-25 T33 · V-26 T32 (T21, T25) · V-27 T25 · V-28 T25 · V-29 T35 · V-30 T31 · V-31 T32 (T21, T25) ·
V-32 T04 · V-33 T31 (T04) · V-34 T55

## Where each picture is built

- **T14** (3): launcher-icon, start-screen-dark, start-screen-light
- **T23** (8): large-text-small-phone-nap-light-end, large-text-small-phone-nap-light, nap-dark, nap-light,
  nap-open-running-light, still-nap-light, turned-nap-dark, without-3d-nap-light
- **T25** (2): ringing-chain-second, ringing-chain-start
- **T30** (12): large-text-small-phone-ringing-math-end, large-text-small-phone-ringing-math,
  ringing-math-nearly-done, ringing-math-right, ringing-math-start-cobalt, ringing-math-start-graphite,
  ringing-math-start, ringing-math-typed, ringing-math-wrong, still-ringing-math-wrong, turned-ringing-math,
  twelve-hour-clock-ringing-math
- **T31** (15): large-text-small-phone-ringing-memory-end, large-text-small-phone-ringing-memory,
  large-text-small-phone-ringing-phrase-wrong, large-text-small-phone-ringing-phrase, ringing-memory-tap,
  ringing-memory-watch, ringing-memory-wrong, ringing-phrase-paste, ringing-phrase-start, ringing-phrase-typing,
  ringing-phrase-wrong, still-ringing-memory-watch, still-ringing-phrase, turned-ringing-memory, turned-ringing-phrase
- **T32** (7): large-text-small-phone-ringing-emergency-asking, ringing-emergency-after-15-min,
  ringing-emergency-asking, ringing-emergency-holding, ringing-emergency-short-tap, ringing-emergency-wrong,
  turned-ringing-emergency-asking
- **T33** (31): large-text-small-phone-list-empty-dark, large-text-small-phone-list-light-end,
  large-text-small-phone-list-light, large-text-small-phone-list-permission-missing-light,
  large-text-small-phone-list-snoozed-switch-off-light, list-all-off-dark, list-all-off-light, list-dark-cobalt,
  list-dark-graphite, list-dark, list-do-not-disturb-dark, list-empty-dark, list-empty-light, list-light-cobalt,
  list-light-graphite, list-light, list-low-volume-light, list-missed-light, list-permission-missing-dark,
  list-permission-missing-light, list-ringing-channel-blocked-light, list-skipped-light, list-snoozed-light,
  list-snoozed-switch-off-light, list-tested-light, list-two-permissions-missing-light, still-list-dark,
  turned-list-empty-light, turned-list-light, twelve-hour-clock-list-light, without-3d-list-light
- **T34** (10): large-text-small-phone-settings-colors-light, large-text-small-phone-settings-light,
  settings-bedtime-light, settings-colors-dark, settings-colors-light, settings-dark, settings-light-end,
  settings-light, turned-settings-colors-light, without-3d-settings-colors-light
- **T35** (8): large-text-small-phone-statistics-dark-middle, large-text-small-phone-statistics-light,
  statistics-dark-end, statistics-dark, statistics-empty-dark, statistics-empty-light, statistics-light-end,
  statistics-light
- **T37** (6): large-text-small-phone-wake-check, still-wake-check, turned-wake-check, wake-check-last-seconds,
  wake-check, without-3d-wake-check
- **T38** (20): large-text-small-phone-ringing-activity-end, large-text-small-phone-ringing-activity,
  large-text-small-phone-ringing-shake, ringing-activity-done, ringing-activity-jumping-jacks, ringing-activity-offer,
  ringing-activity-rejected, ringing-activity-squats-nearly-done-cobalt, ringing-activity-squats-nearly-done-graphite,
  ringing-activity-squats-nearly-done, ringing-activity-squats-start, ringing-activity-steps-500,
  ringing-activity-steps-start, ringing-shake-nearly-done, ringing-shake-start, still-ringing-activity,
  still-ringing-shake, turned-ringing-activity, turned-ringing-shake, without-3d-ringing-activity
- **T39** (16): large-text-small-phone-ringing-color-hunt-end, large-text-small-phone-ringing-color-hunt,
  ringing-color-hunt-done-cobalt, ringing-color-hunt-done-graphite, ringing-color-hunt-done,
  ringing-color-hunt-flashlight, ringing-color-hunt-hold, ringing-color-hunt-start, ringing-color-hunt-too-dark-offer,
  ringing-color-hunt-too-dark, ringing-color-hunt-wrong-cobalt, ringing-color-hunt-wrong-graphite,
  ringing-color-hunt-wrong, still-ringing-color-hunt, turned-ringing-color-hunt, without-3d-ringing-color-hunt
- **T40** (12): large-text-small-phone-ringing-qr, large-text-small-phone-ringing-scan-text-end,
  large-text-small-phone-ringing-scan-text, ringing-ocr-done, ringing-ocr-registered-text,
  ringing-ocr-word-hunt-start, ringing-ocr-word-hunt-wrong, ringing-qr-done, ringing-qr-start, ringing-qr-wrong-code,
  still-ringing-scan-text, turned-ringing-scan-text
- **T41** (24): editor-12-hour-light, editor-cannot-save-light, editor-edit-dark-2, editor-edit-dark-cobalt,
  editor-edit-dark-end, editor-edit-dark-graphite, editor-edit-dark, editor-edit-light-2, editor-edit-light-cobalt,
  editor-edit-light-end, editor-edit-light-graphite, editor-edit-light, editor-keyboard-dark, editor-keyboard-light,
  editor-new-light, editor-save-changes-dark, editor-save-changes-light, editor-skipped-light, editor-time-dark,
  editor-time-light, large-text-small-phone-editor-cannot-save-light,
  large-text-small-phone-editor-save-changes-light, still-editor-light, turned-editor-time-light
- **T42** (14): first-launch-dark, first-launch-light, large-text-small-phone-first-launch-light-end,
  large-text-small-phone-first-launch-light, large-text-small-phone-permissions-light-end,
  large-text-small-phone-permissions-light, permissions-dark, permissions-light-end, permissions-light,
  permissions-ready-dark, permissions-ready-light, permissions-refused-light, still-first-launch-light,
  turned-first-launch-light
- **T43** (7): large-text-small-phone-ringing-loading, ringing-after-sunrise, ringing-backup-halfway,
  ringing-before-first-unlock, ringing-loading, ringing-screen-reader, ringing-why
- **T46** (11): editor-activity-light, editor-camera-missing-dark, editor-camera-missing-light,
  editor-choose-challenge-dark, editor-choose-challenge-light, editor-qr-barcode-light,
  editor-qr-barcode-scanned-light, editor-random-light, editor-scan-text-light,
  large-text-small-phone-editor-activity-light, large-text-small-phone-editor-choose-challenge-light
- **T47** (13): large-text-small-phone-register-text-found-light, large-text-small-phone-register-text-light,
  register-code-found-light, register-code-light, register-no-camera-light, register-text-dark,
  register-text-found-light, register-text-light, register-text-nothing-light, register-text-test-light,
  register-text-too-short-light, register-text-works-light, turned-register-text-light
- **T49** (3): settings-file-error-light, settings-loaded-partly-light, settings-saved-file-light
- **T50** (6): large-text-small-phone-widget-light, tile, twelve-hour-clock-widget-light, widget-dark, widget-light,
  widget-no-alarm
- **T51** (6): ringing-backup-from-start, ringing-before-first-unlock, ringing-math-getting-louder,
  ringing-no-snooze-left, ringing-snooze-failed, ringing-snooze-needs-challenge
- **T52** (19): large-text-small-phone-up-emergency, large-text-small-phone-up-snoozed,
  large-text-small-phone-up-test, large-text-small-phone-up-wake-up-check, still-up-snoozed, still-up-solved,
  turned-up-solved, twelve-hour-clock-up-solved, up-emergency, up-nap, up-next-alarm, up-snoozed, up-solved-cobalt,
  up-solved-graphite, up-solved, up-test, up-wake-up-check, without-3d-up-snoozed, without-3d-up-solved
- **T53** (7): large-text-small-phone-list-saved-light, list-alarm-problem-light, list-deleted-light,
  list-missed-light, list-saved-light, nap-running-dark, nap-running-light
- **T54** (21): editor-edit-dark-2, editor-edit-dark-cobalt, editor-edit-dark-end, editor-edit-dark-graphite,
  editor-edit-dark, editor-edit-light-2, editor-edit-light-cobalt, editor-edit-light-end, editor-edit-light-graphite,
  editor-edit-light, editor-gentle-wake-light, editor-replacement-light, editor-snooze-dark, editor-snooze-light,
  editor-sound-light, editor-wake-up-check-light, large-text-small-phone-editor-dark-2,
  large-text-small-phone-editor-dark-end, large-text-small-phone-editor-dark, turned-editor-dark,
  without-3d-editor-dark
- **T55** (7): large-text-small-phone-sunrise, still-sunrise, sunrise-end, sunrise-middle, sunrise-start,
  turned-sunrise, without-3d-sunrise
- **T56** (3): notification-ringing-popup, notifications-dark, notifications-light
- **T57** (2): ringing-math-3d-dropped-out, ringing-math-3d-not-yet
