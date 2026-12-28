# Prompts for the 1.0 redesign

Five prompts that take Ultimate Alarm from today's app to a redesigned and reviewed 1.0.
Run them in order, each in a new Claude Code session on this repo with Opus 5.6. Every
session writes its result to a file, so the next one starts from that file instead of a
long chat.

| | Session | Say this | Effort | What you decide |
|---|---|---|---|---|
| 1 | Review | `ultracode: read docs/prompts/1-review.md and do what it says` | High | Which findings to fix |
| 2 | Design | `Read docs/prompts/2-design.md and do what it says` | High | Whether the screens look right. It stops twice: after four screens, and after the rest |
| 3 | Plan | `ultracode: read docs/prompts/3-plan.md and do what it says` | Extra high | Whether the plan is right. It stops halfway, then writes the task briefs |
| 4 | Build | `Read docs/prompts/4-build.md and build task T01` | High | Whether to merge. Runs once per task |
| 5 | Second review | `ultracode: read docs/prompts/5-second-review.md and do what it says` | High | Which last fixes to make, and whether it's ready |

Start every session in its own worktree, from `main`. Then it sees what you merged, and
sessions that run at the same time stay out of each other's way.

These lines work once this folder is on `main`. To start session 1 before that, copy the
whole of `1-review.md` into a new session and put `ultracode:` in front of it.

Type the word `ultracode` by hand. Claude Code's documentation promises that it works in what
you type, and says nothing about pasted text.

## Before you start

- **Merge [pull request 50](https://github.com/wickerzachary27-lab/ultimate-alarm/pull/50)
  first.** It makes the text on the ringing screen readable, and every later session looks at
  that screen.
- **Merge the eight Dependabot pull requests now, or leave them until after the `v1.0.0`
  tag.** A library update in the middle can change every reference screenshot while builders
  are working. Each one passed its checks on its own, and Dependabot solves conflicts between
  them by itself. Leave new ones until after the tag.
- **Session 2 needs the look you picked** in `docs/design/look/`. Session 1 doesn't, so it
  can start right away.

## What each session leaves behind

| Session | Files |
|---|---|
| 1 Review | `docs/review/findings.md` and `docs/review/pictures/` |
| 2 Design | `docs/design/spec.md`, `docs/design/screens/` and `docs/design/assets/` |
| 3 Plan | `docs/plan/plan.md` and a brief per task in `docs/plan/tasks/` |
| 4 Build | one pull request per task |
| 5 Second review | `docs/review/second-review.md`, and a brief per fix (`F01`, `F02`…) in `docs/plan/tasks/` |

Sessions 1, 2, 3 and 5 end in a pull request with documents only. Merge it before you start
the next session.

## Building

The plan sorts the tasks into waves. Tasks in the same wave touch different files, so you
can run them at the same time. Merge a whole wave before you start the next.

If you change your mind about a task, ask any session to set its brief to `dropped`.

If session 5 finds problems, build each fix with prompt 4 (`build task F01`) and run prompt
5 again. It then checks only what changed. You're done when it says ready.

## What ultracode changes

Ultracode lets one session run many agents at once. It changes how many sessions you need,
not which jobs get done.

| Job | Without ultracode | With ultracode |
|---|---|---|
| Reviewer | A session per topic, and one more to merge them | One session: 13 agents take a topic each, others try to prove them wrong |
| Planner | One session, one plan | One session: four rival plans, judged and combined |
| Implementation writer | A session of its own | The second half of the planning session |
| Builder | One session per task | The same. Building is step-by-step work in shared files, so more agents mostly cost more |
| Second review | Several sessions | One, and always a new one, so it doesn't inherit the builders' blind spots |

A running workflow can't stop to ask you something. That's why the work is cut where you
have to say yes, and why session 3 pauses in the middle.

Ultracode uses up your plan's limits faster. To spend less, add this to the line for
sessions 1, 3 and 5: `Use at most 12 agents and give each one several topics.`
