# Session 5: second review

Decide whether the redesigned app is ready for 1.0. You didn't build it, and that's the point.
Form your own view from the app and the code before you read what the builders wrote about it.

Review everything on `main` since the commit that `docs/plan/plan.md` starts from. If
`docs/review/second-review.md` exists already, this is a repeat. Then review only what changed
since the commit it names, check that each fix I said yes to works, capture only the screens
that changed, and run only the finders those changes touch.

App code stays as it is in this session. Where an installed skill asks for other steps, follow
this file.

## Step 1: see the app for yourself

Capture and measure the app the way `docs/prompts/1-review.md` describes under "Running the app
on this Mac" and "Step 1", with the same commands and picture names, so everything can be
compared. Add the states the design introduced, and the ringing screen with 3D on and off if it
has 3D.

Then let the `r8Test` build ring once with motion on. CI runs with animations off, so nobody
sees the new motion there. If you couldn't see it on an older Android, say so next to the
verdict.

## Step 2: the workflow

Run this step as a workflow with up to 25 agents. Only finder 4 uses the emulator. The others
work from your pictures and the code, and return the exact steps for anything only the emulator
can settle. You run those afterwards.

**Thirteen finders, one topic each:**

1. **Findings.** Is every finding marked `do` in `docs/review/findings.md` really solved?
2. **Tasks.** Is every line under "Done when" true in the app today, in every brief in
   `docs/plan/tasks/` that isn't `dropped`? Collect what the builders left under "Found on the
   way".
3. **Setting an alarm.** Everything that changed in the list, the editor, undo, the nap timer
   and in updating over the old version. What could make an alarm late, missing or lost.
4. **The alarm itself.** Everything that changed from the alarm firing to the moment after the
   last right answer, snooze and the wake-up check included. Try to make it go quiet, get stuck
   or stop without its challenge: a killed process, a crash while drawing, a turned phone, a
   locked phone, no camera, 200 % font size, two alarms at once.
5. **The design.** Your pictures next to `docs/design/screens/`, screen by screen.
6. **Accessibility.** TalkBack, switch access, 200 % font size, motion turned off, contrast
   measured from the pictures.
7. **Speed, size, battery, privacy and security.** Today's numbers against the ones in
   `docs/review/findings.md`; a worse one needs a good reason. What the new motion drains, and
   what changed in permissions, exported components, backups and logs.
8. **Architecture.** Two themes or two versions of a component still living side by side, dead
   code, decisions that slipped from `:domain` into `:app`.
9. **Tests.** For the tests that matter most, break what they protect in a throwaway worktree
   and see whether they fail.
10. **Documents.** `docs/DEMO.md`, `docs/STRINGS.md`, `docs/STORE.md`, `docs/SPEC.md`,
    `README.md` and `CHANGELOG.md` against the app.
11. to 13. **The changes themselves.** Three agents split the merged pull requests and read
    every changed line.

**Seven verifiers, two finders' results each,** try to prove each finding wrong, by the rules in
step 2 of `docs/prompts/1-review.md`. **One last agent** names what nobody looked at, and up to
four more follow it up.

## Step 3: write `docs/review/second-review.md`

1. **The verdict first:** ready, ready after these fixes, or not ready.
2. The findings, in the shape session 1 used, with their pictures in
   `docs/review/pictures/second/`.
3. The numbers, before and after.
4. The commit you reviewed.

Each confirmed finding of medium severity or worse gets a brief, `docs/plan/tasks/F01-….md`, in
the format of `docs/prompts/3-plan.md`, so session 4 can build it. Finding IDs and `F` numbers
continue after the highest ones already used.

The repo is public. A security hole that someone could use goes in the chat, not in a file.

## Step 4: stop and ask me

Give me the verdict and the fixes you'd insist on, in plain words, and ask which ones to do. Put
my answers in the files, set the briefs I turn down to `dropped`, commit, and open a pull
request with the documents only.

If the verdict is ready, end with what only I can do before the `v1.0.0` tag, in the order to do
it. `docs/ROADMAP.md` has the list under "Needs a human".
