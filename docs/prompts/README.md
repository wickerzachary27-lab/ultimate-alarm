# Prompts for the 1.0 redesign

Five prompts that take Ultimate Alarm from today's app to a redesigned and reviewed 1.0. Run
them in order, each in a new Claude Code session on this repo. Each starts from the files the
earlier ones left.

| | Session | Say this | Effort | What you decide |
|---|---|---|---|---|
| 1 | Review | `ultracode: read docs/prompts/1-review.md and do what it says` | High | Which findings to fix |
| 2 | Design | `Read docs/prompts/2-design.md and do what it says` | High | Whether the screens look right. It asks you something first, then stops twice: after four screens, and after the rest |
| 3 | Plan | `ultracode: read docs/prompts/3-plan.md and do what it says` | Extra high | Whether the plan is right. It stops halfway, then writes the task briefs |
| 4 | Build | `Read docs/prompts/4-build.md and build task T01` | High | Whether to merge. Runs once per task |
| 5 | Second review | `ultracode: read docs/prompts/5-second-review.md and do what it says` | High | Which last fixes to make, and whether it's ready |

Before you type the line, pick Opus 5.6 and the effort in the model picker under the prompt
box, because a new session starts at medium. Leave the mode beside it on Auto, or the agents
wait at every permission prompt.

Start every session in its own worktree, from `main`, so it sees what you merged and stays out
of the others' way. Archive a session once its pull request is merged (session 1 only after
session 2, which uses its pictures). The app can then delete its worktree, which takes up to 1
GB.

These lines work once this folder is on `main`.

Type the word `ultracode` by hand: it only counts in what you type yourself, and only for that
one message. So start your answer with it when session 3 shows you its plan, or when a session
asks something before its agents start: `ultracode: yes`.

## Before you start

- **Merge pull requests [50](https://github.com/wickerzachary27-lab/ultimate-alarm/pull/50) and
  [60](https://github.com/wickerzachary27-lab/ultimate-alarm/pull/60) before session 2.** 50
  makes the text on the ringing screen readable, and 60 keeps the camera picture inside its box.
  Session 1 doesn't wait for them: it reviews a copy that has both.
- **Merge the eight Dependabot pull requests now or after the `v1.0.0` tag, and new ones only
  after it.** An update in the middle can change the test pictures of every screen while
  builders are working. For 30 days after opening one, Dependabot solves its conflicts by
  itself.
- **Session 2 needs the look you picked, "Get up" with 3D digits,** in `docs/design/look/`,
  with its three colour sets: Daybreak, Graphite and Cobalt. Session 1 works without it.
- **You'll need a real Android phone twice:** for the 3D trial once the first wave is merged,
  because 3D stays off until it has passed, and for the demos before the `v1.0.0` tag. No phone
  at the trial? Merge its pull request anyway and have prompt 4 finish that task once you have
  one. Take the app off a borrowed phone, or its alarms go on ringing.

## Between sessions

Sessions 1, 2, 3 and 5 end in a pull request with documents only: their results, in
`docs/review/`, `docs/design/` and `docs/plan/`. Merge it before you start the next session.

## Building

The plan, `docs/plan/plan.md`, sorts the tasks into waves. Tasks in the same wave touch
different files, so you can run two or three at the same time. More is too much for this Mac:
each needs an emulator with about 9 GB of memory. Name the task in each session, or two may
pick the same one.

Merge a whole wave and wait for green checks on the last commit on `main` before you start the
next, because each pull request was only checked against an older `main`. If they turn red, ask
any session to repair `main` first.

If you change your mind about a task, ask any session for a small pull request that sets its
brief to `dropped`, along with the briefs that can't do without it, and takes what only they
needed out of `docs/SPEC.md` and `docs/DECISIONS.md`.

If session 5 finds problems, build each fix with prompt 4 (`build task F01`) and run prompt 5
again. It then checks only what changed. When it says ready, work through the list it ends
with. If that turns up a bug, ask any session for a brief, build it and run prompt 5 again.

## What ultracode changes

Ultracode lets one session run many agents at once. It changes how many sessions you need, not
which jobs get done:

- **Reviews** take one session instead of one per topic: 13 agents take a topic each, and
  others try to prove them wrong. The second review is always a new session, so it doesn't
  inherit the builders' blind spots.
- **The plan and the briefs** share one session: four rival plans are judged and combined, and
  after your yes it writes the briefs.
- **Building** stays at one session per task. It's step-by-step work in shared files, so more
  agents mostly cost more.

Ultracode uses up your plan's limits faster. To spend less, add this to the line for sessions 1
and 5: `Use at most 12 agents with several topics each, whatever the file says.` For session 3:
`Use at most 12 agents in the second workflow.`

If a limit or a restart stops a session, open that same session and type `go on` (in sessions
1, 3 and 5: `ultracode: go on`). Agents that had finished keep their results. A new session
would start over.
