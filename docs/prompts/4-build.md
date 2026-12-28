# Session 4: build one task

Build the task I named and open a pull request for it. Its brief is in `docs/plan/tasks/`. If I
named none, take the first open one in `docs/plan/plan.md` that has no pull request yet, once
every earlier wave is merged.

The design and the plan are approved, so go straight to building. Where an installed skill asks
for brainstorming or a new plan, follow this file. Test-driven development applies.

How to build, run and ring the app on this Mac is in `docs/prompts/1-review.md`, under "Running
the app on this Mac". The rest of that file is for another session.

1. **Start** a new branch from the latest `origin/main`. If a task yours depends on isn't there
   yet, stop and tell me.
2. **Read** the brief, the design pages it names and the code it touches. If the code has moved
   on since the brief was written, adapt, and correct the brief in the same pull request. If
   that changes what I'd get, stop and ask.
3. **Write the failing tests** from the brief, and see each one fail for the reason it gives.
4. **Build it.** Stay inside the brief. Other problems go under "Found on the way" in the brief.
5. **Use it** on the emulator and do everything under "Check by hand".
   - *A screen:* put your capture next to the design's picture, in light, in dark, at 200 % font
     size and with motion turned off. List the differences, and fix them until you could defend
     each one that's left.
   - *Anything in `ring/`, on the ringing screen or in a challenge:* lock the phone and let an
     alarm you saved ring. Give one wrong answer, then solve it. You can't hear the emulator, so
     look in `adb shell dumpsys audio` for the `AudioPlaybackConfiguration` line with
     `USAGE_ALARM`. It has to say `state:started` until the last right answer, and be gone after.
6. **Run the full check** from `CLAUDE.md`, plus `:app:detektDebug` and
   `:app:assembleDebugAndroidTest`, which CI runs too. If you changed a text on the ringing
   screen, also run `:app:connectedDebugAndroidTest`. Record new reference screenshots only for
   changes the brief asks for.
7. **Read your own diff as someone who wants to reject it.** Look for a way the alarm could go
   quiet, leftovers of the old version, text outside `res/values/`, and states the design
   doesn't show.
8. **Update** only the documents the brief lists, even where `CLAUDE.md` asks for more, because
   other builders are working at the same time. Set the brief's status to `done`. If a trial
   says no or I drop a task, set the briefs that cancels to `dropped`.
9. **Open the pull request,** titled `T07: Ringing screen in the new look`. Say what changes for
   the person, how you checked it, and where you left the brief. Get the checks green. If `main`
   has moved on and yours conflicts, merge `main` in and run the full check again. Merging the
   pull request is up to me.

You're done when every line under "Done when" is true and you've seen it yourself. Where a
challenge needs a real object or real movement, check it as far as the emulator goes, and list
in the pull request what I have to try on a phone.
