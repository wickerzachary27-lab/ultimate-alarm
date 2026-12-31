# Session 4: build one task

Build the task I named and open a pull request for it. Its brief is in `docs/plan/tasks/`. If I
named none, take the first open one in `docs/plan/plan.md` that has no pull request yet, once
every earlier wave is merged.

Where an installed skill asks for brainstorming or a new plan, follow this file: the design and
the plan are approved. Test-driven development applies.

How to build, run and ring the app on this Mac is in `docs/prompts/1-review.md`, under "Running
the app on this Mac".

1. **Start:** run `git fetch origin` and make a new branch from `origin/main`. If your task
   depends on one that's still `open` there, stop and tell me.
2. **Read** the brief, the design pages it names, the code it touches, and "The alarm" in
   `docs/prompts/3-plan.md`, whose rules always hold. If the code has moved on since the brief
   was written, adapt, and correct the brief in the same pull request. If that changes what I'd
   get, stop and ask.
3. **Write the tests first,** from the brief, and see each one fail for the reason it gives.
   Add the names they need first, still without what they do, because a test that doesn't
   compile proves nothing. One that guards what works today passes before and after. If any
   other passes, the problem isn't there: drop it if it was your own idea, or else stop and
   tell me.
4. **Build it.** Stay inside the brief. Other problems go under "Found on the way" in the
   brief. If one could keep an alarm from ringing, tell me in the chat too. A security hole
   that someone could use goes only in the chat, because the repo is public. Both come with a
   prompt for the fix.
5. **Read your own diff as someone who wants to reject it.** Look for a way the alarm could go
   quiet, leftovers of the old version, text outside `res/values/`, colours outside the theme,
   and states the design doesn't show.
6. **Use it** on the emulator and do everything under "Check by hand".
   - *A screen:* give the emulator the design's size and put your capture next to the design's
     picture: in light, in dark, with the phone turned, with motion turned off, and at 200 %
     font size on the small phone. Look at it once in each of the other two colour sets too.
     Measure the contrast in your captures against the rule and the table in
     `docs/design/spec.md`. Record what moves or is in 3D
     (`adb shell screenrecord`) and look at single frames, because CI shows neither. Compare
     the labels in `uiautomator dump` with what the spec wants TalkBack to say. List the
     differences, and fix them until you could defend each one that's left.
   - *Anything that saves or schedules an alarm, or is in `ring/`, `wake/`, the ringing screen
     or a challenge:* set a PIN, turn the screen off and let an alarm you saved ring. If you
     changed saving or scheduling, take one that went through your change, and don't move the
     clock. Give one wrong answer, then solve it. You can't hear the emulator, so look in
     `adb shell dumpsys audio` for the `AudioPlaybackConfiguration` line with `USAGE_ALARM`. It
     has to say `state:started` and `mutedState:none` until the last right answer, and be gone
     after. If you changed the ringing screen, snooze too, with and without its challenge,
     until it rings again.
7. **Run the full check** from `CLAUDE.md`, plus `:app:detektDebug` and `:app:assembleRelease`,
   which CI runs too. Then:
   - Run `:app:connectedDebugAndroidTest` the way CI does: phone awake and unlocked,
     `adb shell wm size 320x640 && adb shell wm density 160` (`reset` undoes both), and all
     three animation scales at 0, afterwards at 1 again. The tests take two minutes.
   - If the task adds a library, ring the release build too (step 1 of
     `docs/prompts/1-review.md`), because CI never does.
   - Record new reference screenshots only for changes the brief asks for, with
     `:app:verifyAndRecordRoborazziDebug --tests '*Name'`. It fails once when it records
     something. `:app:recordRoborazziDebug` would rewrite every picture. Look at each new one:
     it shows the first frame, so for what fades or slides in, move the test's clock (ADR-034).
8. **Update** only the documents the brief lists, even where `CLAUDE.md` asks for more, because
   other builders are working at the same time. What belongs in the others, such as the text of
   an ADR, goes in the pull request. Set the brief's status to `done`; a trial stays `open`
   until its numbers from a phone are in it. If a trial says no or I drop a task, set the
   briefs this cancels to `dropped`, and take what only they needed out of `docs/SPEC.md` and
   `docs/DECISIONS.md`.
9. **Open the pull request,** titled `T07: Ringing screen in the new look`. Say what changes
   for the person, how you checked it, where you departed from the brief or the design and why,
   and which states you had to design yourself. Get the checks green. If `main` has moved on
   and yours conflicts, merge `main` in and run the full check again. Merging the pull request
   is up to me, so show me each changed screen in the chat: your capture beside the design's
   picture, and the recording of what moves.

You're done when every line under "Done when" is true and you've seen it yourself. Where a
challenge needs a real object or real movement, check it as far as the emulator goes, and list
in the pull request what I have to try on a phone.
